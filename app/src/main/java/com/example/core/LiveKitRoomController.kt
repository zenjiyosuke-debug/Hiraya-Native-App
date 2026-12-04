package com.example.core

import android.content.Context
import android.util.Log
import com.example.data.repository.BackendBridgeClient
import com.example.ui.screens.resolveOptimalCameraMaxFps
import io.livekit.android.AudioOptions
import io.livekit.android.AudioType
import io.livekit.android.LiveKit
import io.livekit.android.LiveKitOverrides
import io.livekit.android.RoomOptions
import io.livekit.android.events.RoomEvent
import io.livekit.android.events.collect
import io.livekit.android.renderer.TextureViewRenderer
import io.livekit.android.room.Room
import io.livekit.android.room.participant.VideoTrackPublishDefaults
import io.livekit.android.room.track.CameraPosition
import io.livekit.android.room.track.LocalVideoTrack
import io.livekit.android.room.track.LocalVideoTrackOptions
import io.livekit.android.room.track.Track
import io.livekit.android.room.track.VideoCaptureParameter
import io.livekit.android.room.track.VideoEncoding
import io.livekit.android.room.track.VideoTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import livekit.org.webrtc.EglBase
import livekit.org.webrtc.RendererCommon

enum class LiveKitStatus {
    IDLE,
    CONNECTING,
    CONNECTED,
    FALLBACK_LOCAL,
    ERROR
}

class LiveKitRoomController(
    private val appContext: Context,
    private val backendBridge: BackendBridgeClient
) {
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate +
            StartupDiagnostics.coroutineExceptionHandler("LiveKitRoomController", appContext)
    )
    private val sharedEglBase: EglBase by lazy { EglBase.create() }

    private var room: Room? = null
    private var retiringRoom: Room? = null
    private var swapCleanupJob: Job? = null
    private var eventJob: Job? = null
    private var speakerMonitorJob: Job? = null
    private var mediaEnsureJob: Job? = null
    private var currentRoomId: String? = null
    private var currentHostUid: String? = null
    private var currentLocalUid: String? = null
    private var currentCanPublish: Boolean = false
    private var currentUseFrontCamera: Boolean = true
    private var desiredCanPublish: Boolean = false
    private var desiredCameraEnabled: Boolean = false
    private var desiredMicEnabled: Boolean = false
    private var lastAppliedMic: Boolean? = null
    private var lastAppliedCam: Boolean? = null
    private var lastReportedSpeakersFromEvent: Set<String> = emptySet()
    private val recentSpeakerTimestamps = HashMap<String, Long>()
    private var swapFallbackTracks: Map<String, VideoTrack> = emptyMap()
    private val attemptTracker = LiveKitAttemptTracker()

    private val _status = MutableStateFlow(LiveKitStatus.IDLE)
    val status: StateFlow<LiveKitStatus> = _status.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _videoTracksByUid = MutableStateFlow<Map<String, VideoTrack>>(emptyMap())
    val videoTracksByUid: StateFlow<Map<String, VideoTrack>> = _videoTracksByUid.asStateFlow()

    private val _activeSpeakerUids = MutableStateFlow<Set<String>>(emptySet())
    val activeSpeakerUids: StateFlow<Set<String>> = _activeSpeakerUids.asStateFlow()

    private val _remoteMutedAudioUids = MutableStateFlow<Set<String>>(emptySet())
    val remoteMutedAudioUids: StateFlow<Set<String>> = _remoteMutedAudioUids.asStateFlow()

    fun prewarm() {
        runCatching { sharedEglBase }
    }

    suspend fun connectToRoom(
        roomId: String,
        hostUid: String,
        localUid: String,
        canPublish: Boolean,
        cameraEnabled: Boolean,
        micEnabled: Boolean,
        useFrontCamera: Boolean = true
    ) {
        if (roomId.isBlank()) return
        desiredCanPublish = canPublish
        desiredCameraEnabled = cameraEnabled
        desiredMicEnabled = micEnabled
        currentUseFrontCamera = useFrontCamera

        if (currentRoomId == roomId && currentCanPublish == canPublish) {
            if (_status.value == LiveKitStatus.CONNECTED) {
                syncMediaControls(canPublish, cameraEnabled, micEnabled)
                return
            }
            if (_status.value == LiveKitStatus.CONNECTING) {
                return
            }
        }

        val attemptId = attemptTracker.beginAttempt()
        val isSameRoomRoleSwitch = currentRoomId == roomId &&
            room != null &&
            currentCanPublish != canPublish &&
            _status.value == LiveKitStatus.CONNECTED

        if (!isSameRoomRoleSwitch) {
            disconnectInternal(cancelInFlight = false)
            currentRoomId = roomId
            currentHostUid = hostUid
            currentLocalUid = localUid
            currentCanPublish = canPublish
        } else {
            currentHostUid = hostUid
            currentLocalUid = localUid
        }

        if (!backendBridge.isConfigured) {
            if (isSameRoomRoleSwitch) disconnect()
            if (attemptTracker.isCurrent(attemptId)) {
                _status.value = LiveKitStatus.FALLBACK_LOCAL
                _statusMessage.value = "Local preview mode (configure HIRAYA_API_BASE_URL for LiveKit streaming)"
            }
            return
        }

        if (!isSameRoomRoleSwitch) {
            _status.value = LiveKitStatus.CONNECTING
        }
        _statusMessage.value = null

        val payload = JSONObject().apply {
            put("roomId", roomId)
            put("roomName", roomId)
            put("wantPublish", canPublish)
            put("canPublish", canPublish)
        }

        var tokenRes = backendBridge.postJson("/api/livekit/token", payload)
        if (!attemptTracker.isCurrent(attemptId) || currentRoomId != roomId) return
        if (tokenRes.isFailure) {
            val firstErr = tokenRes.exceptionOrNull()?.localizedMessage.orEmpty()
            if (firstErr.contains("does not exist", ignoreCase = true) ||
                firstErr.contains("HTTP 404", ignoreCase = true)
            ) {
                delay(1_000L)
                if (!attemptTracker.isCurrent(attemptId) || currentRoomId != roomId) return
                tokenRes = backendBridge.postJson("/api/livekit/token", payload)
                if (!attemptTracker.isCurrent(attemptId) || currentRoomId != roomId) return
            }
        }
        if (tokenRes.isFailure) {
            if (isSameRoomRoleSwitch) disconnect()
            if (attemptTracker.isCurrent(attemptId)) {
                val err = tokenRes.exceptionOrNull()?.localizedMessage ?: "Failed to obtain LiveKit token."
                _status.value = LiveKitStatus.FALLBACK_LOCAL
                _statusMessage.value = err
            }
            return
        }

        val json = tokenRes.getOrThrow()
        val token = json.optString("token")
        val rawWsUrl = json.optString("url")
            .ifBlank { json.optString("wsUrl") }
            .ifBlank { json.optString("serverUrl") }
            .ifBlank { SecretsConfig.livekitUrl }
            .trim()
        val wsUrl = rawWsUrl
            .replaceFirst(Regex("^https://", RegexOption.IGNORE_CASE), "wss://")
            .replaceFirst(Regex("^http://", RegexOption.IGNORE_CASE), "ws://")

        if (token.isBlank() || wsUrl.isBlank()) {
            if (isSameRoomRoleSwitch) disconnect()
            if (attemptTracker.isCurrent(attemptId)) {
                _status.value = LiveKitStatus.FALLBACK_LOCAL
                _statusMessage.value = "LiveKit URL or token missing (check HIRAYA backend & LIVEKIT_URL)."
            }
            return
        }

        var previousRoomToRetire: Room? = null
        try {
            if (isSameRoomRoleSwitch) {
                previousRoomToRetire = room
                swapCleanupJob?.cancel()
                retiringRoom?.let { stale ->
                    runCatching { stale.disconnect() }
                    runCatching { stale.release() }
                }
                retiringRoom = previousRoomToRetire
                swapFallbackTracks = _videoTracksByUid.value
                speakerMonitorJob?.cancel()
                speakerMonitorJob = null
                eventJob?.cancel()
                eventJob = null
                currentCanPublish = canPublish
                lastAppliedMic = null
                lastAppliedCam = null
            }

            val deviceTier = DevicePerformance.tier(appContext)
            val tierMaxFps = 30
            val targetFps = if (canPublish && cameraEnabled) {
                resolveOptimalCameraMaxFps(appContext, useFrontCamera, targetMaxFps = tierMaxFps)
            } else {
                tierMaxFps
            }
            val captureWidth = if (deviceTier == DeviceTier.HIGH) 720 else 540
            val captureHeight = if (deviceTier == DeviceTier.HIGH) 1280 else 960
            val targetBitrate = when (deviceTier) {
                DeviceTier.LOW -> 850_000
                DeviceTier.MID -> 1_100_000
                DeviceTier.HIGH -> 1_450_000
            }

            // Disable adaptiveStream & dynacast so joining viewers immediately receive every active camera track
            // without layout-size negotiation pauses or simulcast layer wake-up delays, and disable simulcast
            // so the mobile hardware encoder runs one crisp 30fps stream cleanly without lag.
            val roomOptions = RoomOptions(
                adaptiveStream = false,
                dynacast = false,
                videoTrackCaptureDefaults = LocalVideoTrackOptions(
                    position = if (useFrontCamera) CameraPosition.FRONT else CameraPosition.BACK,
                    captureParams = VideoCaptureParameter(
                        width = captureWidth,
                        height = captureHeight,
                        maxFps = targetFps
                    )
                ),
                videoTrackPublishDefaults = VideoTrackPublishDefaults(
                    videoEncoding = VideoEncoding(
                        maxBitrate = targetBitrate,
                        maxFps = targetFps
                    ),
                    simulcast = false
                )
            )
            val overrides = LiveKitOverrides(
                audioOptions = AudioOptions(
                    audioOutputType = AudioType.MediaAudioType()
                ),
                eglBase = sharedEglBase
            )
            val lkRoom = LiveKit.create(
                appContext = appContext,
                options = roomOptions,
                overrides = overrides
            )
            if (!attemptTracker.isCurrent(attemptId) || currentRoomId != roomId) {
                runCatching { lkRoom.release() }
                return
            }
            room = lkRoom

            eventJob = scope.launch {
                lkRoom.events.collect { event ->
                    if (!attemptTracker.isCurrent(attemptId) || room !== lkRoom) return@collect
                    when (event) {
                        is RoomEvent.ParticipantConnected,
                        is RoomEvent.TrackSubscribed,
                        is RoomEvent.TrackUnsubscribed,
                        is RoomEvent.TrackPublished,
                        is RoomEvent.TrackUnpublished,
                        is RoomEvent.TrackStreamStateChanged,
                        is RoomEvent.TrackSubscriptionPermissionChanged,
                        is RoomEvent.ParticipantDisconnected,
                        is RoomEvent.TrackMuted,
                        is RoomEvent.TrackUnmuted -> refreshVideoTracks()

                        is RoomEvent.ActiveSpeakersChanged -> {
                            lastReportedSpeakersFromEvent = event.speakers
                                .mapNotNull { it.identity?.value }
                                .toSet()
                            updateActiveSpeakersSnapshot(lkRoom)
                        }

                        is RoomEvent.Disconnected -> {
                            if (currentRoomId == roomId && room === lkRoom) {
                                _status.value = LiveKitStatus.ERROR
                                _statusMessage.value = "Disconnected from LiveKit room."
                            }
                        }

                        is RoomEvent.Reconnecting -> {
                            if (room === lkRoom) {
                                _status.value = LiveKitStatus.CONNECTING
                                _statusMessage.value = "Reconnecting LiveKit stream..."
                            }
                        }

                        is RoomEvent.Reconnected -> {
                            if (room === lkRoom) {
                                _status.value = LiveKitStatus.CONNECTED
                                _statusMessage.value = null
                                refreshVideoTracks()
                            }
                        }

                        else -> Unit
                    }
                }
            }

            lkRoom.connect(url = wsUrl, token = token)
            if (!attemptTracker.isCurrent(attemptId) || room !== lkRoom || currentRoomId != roomId) {
                runCatching { lkRoom.disconnect() }
                runCatching { lkRoom.release() }
                if (room === lkRoom) {
                    room = null
                }
                return
            }
            _status.value = LiveKitStatus.CONNECTED
            _statusMessage.value = null
            // Surface already-subscribed remote camera tracks immediately before local hardware capture setup
            refreshVideoTracks()
            syncMediaControls(desiredCanPublish, desiredCameraEnabled, desiredMicEnabled)
            startSpeakerMonitor(lkRoom)

            if (previousRoomToRetire != null) {
                val roomToClose = previousRoomToRetire
                swapCleanupJob = scope.launch {
                    val deadline = System.currentTimeMillis() + 2_000L
                    while (isActive && System.currentTimeMillis() < deadline && swapFallbackTracks.isNotEmpty()) {
                        val currentRemoteIds = lkRoom.remoteParticipants.values
                            .mapNotNull { participant ->
                                val id = participant.identity?.value ?: return@mapNotNull null
                                val pub = participant.getTrackPublication(Track.Source.CAMERA)
                                if (pub?.track is VideoTrack && !pub.muted) id else null
                            }
                            .toSet()
                        val remainingFallback = swapFallbackTracks.keys - currentRemoteIds - setOfNotNull(currentLocalUid)
                        if (remainingFallback.isEmpty()) break
                        delay(120L)
                    }
                    if (swapFallbackTracks.isNotEmpty()) {
                        swapFallbackTracks = emptyMap()
                        refreshVideoTracks()
                        // Brief delay so Compose DisposableEffect detaches old tracks before releasing native WebRTC room
                        delay(150L)
                    }
                    if (retiringRoom === roomToClose) {
                        retiringRoom = null
                    }
                    runCatching { roomToClose.disconnect() }
                    runCatching { roomToClose.release() }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("HirayaLiveKit", "LiveKit connection failed", e)
            swapFallbackTracks = emptyMap()
            previousRoomToRetire?.let { stale ->
                runCatching { stale.disconnect() }
                runCatching { stale.release() }
            }
            retiringRoom = null
            disconnect()
            _status.value = LiveKitStatus.FALLBACK_LOCAL
            _statusMessage.value = e.localizedMessage ?: "LiveKit connection failed; using local preview."
        }
    }

    private fun startSpeakerMonitor(lkRoom: Room) {
        speakerMonitorJob?.cancel()
        speakerMonitorJob = scope.launch {
            while (isActive && room === lkRoom) {
                if (_status.value == LiveKitStatus.CONNECTED) {
                    updateActiveSpeakersSnapshot(lkRoom)
                }
                delay(180L)
            }
        }
    }

    private fun updateActiveSpeakersSnapshot(lkRoom: Room) {
        val now = System.currentTimeMillis()
        val muted = _remoteMutedAudioUids.value
        val activeNow = linkedSetOf<String>()

        val localParticipant = lkRoom.localParticipant
        val localId = localParticipant.identity?.value ?: currentLocalUid
        val localMicActive = currentCanPublish && (lastAppliedMic == true)
        if (!localId.isNullOrBlank() && localMicActive) {
            if (localParticipant.isSpeaking || localParticipant.audioLevel > 0.012f || localId in lastReportedSpeakersFromEvent) {
                recentSpeakerTimestamps[localId] = now
            }
        } else if (!localId.isNullOrBlank()) {
            recentSpeakerTimestamps.remove(localId)
        }

        lkRoom.remoteParticipants.values.forEach { participant ->
            val id = participant.identity?.value ?: return@forEach
            if (id in muted) {
                recentSpeakerTimestamps.remove(id)
                return@forEach
            }
            if (participant.isSpeaking || participant.audioLevel > 0.012f || id in lastReportedSpeakersFromEvent) {
                recentSpeakerTimestamps[id] = now
            }
        }

        val iterator = recentSpeakerTimestamps.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (entry.key in muted || (!localMicActive && entry.key == localId)) {
                iterator.remove()
            } else if (now - entry.value <= 300L) {
                activeNow.add(entry.key)
            } else {
                iterator.remove()
            }
        }

        if (_activeSpeakerUids.value != activeNow) {
            _activeSpeakerUids.value = activeNow
        }
    }

    suspend fun syncMediaControls(
        canPublish: Boolean,
        cameraEnabled: Boolean,
        micEnabled: Boolean
    ) {
        desiredCanPublish = canPublish
        desiredCameraEnabled = cameraEnabled
        desiredMicEnabled = micEnabled

        val lkRoom = room ?: return
        if (_status.value != LiveKitStatus.CONNECTED) return
        val effectiveMic = canPublish && micEnabled
        val effectiveCam = canPublish && cameraEnabled

        val currentMicPub = lkRoom.localParticipant.getTrackPublication(Track.Source.MICROPHONE)
        val isMicCurrentlyPublished = currentMicPub != null && !currentMicPub.muted && currentMicPub.track != null
        if (lastAppliedMic != effectiveMic || (effectiveMic && !isMicCurrentlyPublished)) {
            val applied = runCatching {
                lkRoom.localParticipant.setMicrophoneEnabled(effectiveMic)
            }.getOrElse {
                Log.w("HirayaLiveKit", "Unable to sync microphone state", it)
                false
            }
            lastAppliedMic = if (!effectiveMic || applied) effectiveMic else null
            if (!effectiveMic) {
                val localId = lkRoom.localParticipant.identity?.value ?: currentLocalUid
                if (!localId.isNullOrBlank()) {
                    recentSpeakerTimestamps.remove(localId)
                    _activeSpeakerUids.value = _activeSpeakerUids.value - localId
                }
            }
        }

        val currentCamPub = lkRoom.localParticipant.getTrackPublication(Track.Source.CAMERA)
        val isCamCurrentlyPublished = currentCamPub != null && !currentCamPub.muted && currentCamPub.track is VideoTrack
        if (lastAppliedCam != effectiveCam || (effectiveCam && !isCamCurrentlyPublished)) {
            val applied = runCatching {
                lkRoom.localParticipant.setCameraEnabled(effectiveCam)
            }.getOrElse {
                Log.w("HirayaLiveKit", "Unable to sync camera state", it)
                false
            }
            lastAppliedCam = if (!effectiveCam || applied) effectiveCam else null
            runCatching { refreshVideoTracks() }
        }

        scheduleMediaEnsure(lkRoom)
    }

    private fun scheduleMediaEnsure(lkRoom: Room) {
        mediaEnsureJob?.cancel()
        val needMic = desiredCanPublish && desiredMicEnabled
        val needCam = desiredCanPublish && desiredCameraEnabled
        if (!needMic && !needCam) return

        mediaEnsureJob = scope.launch {
            val delays = longArrayOf(150L, 320L, 600L, 1000L, 1600L)
            for (waitMs in delays) {
                delay(waitMs)
                if (!isActive || room !== lkRoom || _status.value != LiveKitStatus.CONNECTED) return@launch
                var anyPending = false

                if (desiredCanPublish && desiredMicEnabled) {
                    val micPub = lkRoom.localParticipant.getTrackPublication(Track.Source.MICROPHONE)
                    if (micPub == null || micPub.muted || micPub.track == null) {
                        anyPending = true
                        val ok = runCatching {
                            lkRoom.localParticipant.setMicrophoneEnabled(true)
                        }.getOrDefault(false)
                        if (ok) lastAppliedMic = true
                    }
                }

                if (desiredCanPublish && desiredCameraEnabled) {
                    val camPub = lkRoom.localParticipant.getTrackPublication(Track.Source.CAMERA)
                    if (camPub == null || camPub.muted || camPub.track !is VideoTrack) {
                        anyPending = true
                        val ok = runCatching {
                            lkRoom.localParticipant.setCameraEnabled(true)
                        }.getOrDefault(false)
                        if (ok) lastAppliedCam = true
                    }
                }

                runCatching { refreshVideoTracks() }
                if (!anyPending) break
            }
        }
    }

    fun switchCamera() {
        currentUseFrontCamera = !currentUseFrontCamera
        val lkRoom = room ?: return
        val localTrack = lkRoom.localParticipant
            .getTrackPublication(Track.Source.CAMERA)
            ?.track as? LocalVideoTrack
        runCatching { localTrack?.switchCamera() }
    }

    fun initRenderer(
        renderer: TextureViewRenderer,
        rendererEvents: RendererCommon.RendererEvents? = null
    ): Boolean {
        val lkRoom = room
        return runCatching {
            if (rendererEvents != null) {
                renderer.init(sharedEglBase.eglBaseContext, rendererEvents)
            } else if (lkRoom != null) {
                lkRoom.initVideoRenderer(renderer)
            } else {
                renderer.init(sharedEglBase.eglBaseContext, null)
            }
            runCatching { renderer.disableFpsReduction() }
            true
        }.getOrElse { false }
    }

    fun disconnect() {
        disconnectInternal(cancelInFlight = true)
    }

    private fun disconnectInternal(cancelInFlight: Boolean) {
        if (cancelInFlight) {
            attemptTracker.cancelAll()
        }
        swapCleanupJob?.cancel()
        swapCleanupJob = null
        swapFallbackTracks = emptyMap()
        mediaEnsureJob?.cancel()
        mediaEnsureJob = null
        speakerMonitorJob?.cancel()
        speakerMonitorJob = null
        eventJob?.cancel()
        eventJob = null
        currentRoomId = null
        currentHostUid = null
        currentLocalUid = null
        currentCanPublish = false
        desiredCanPublish = false
        desiredCameraEnabled = false
        desiredMicEnabled = false
        lastAppliedMic = null
        lastAppliedCam = null
        lastReportedSpeakersFromEvent = emptySet()
        recentSpeakerTimestamps.clear()
        runCatching { retiringRoom?.disconnect() }
        runCatching { retiringRoom?.release() }
        retiringRoom = null
        runCatching { room?.disconnect() }
        runCatching { room?.release() }
        room = null
        if (_videoTracksByUid.value.isNotEmpty()) _videoTracksByUid.value = emptyMap()
        if (_activeSpeakerUids.value.isNotEmpty()) _activeSpeakerUids.value = emptySet()
        if (_remoteMutedAudioUids.value.isNotEmpty()) _remoteMutedAudioUids.value = emptySet()
        _status.value = LiveKitStatus.IDLE
        _statusMessage.value = null
    }

    private fun refreshVideoTracks() {
        val lkRoom = room ?: return
        val tracks = linkedMapOf<String, VideoTrack>()
        val mutedAudio = linkedSetOf<String>()

        val localId = lkRoom.localParticipant.identity?.value ?: currentLocalUid
        val localCamPub = lkRoom.localParticipant.getTrackPublication(Track.Source.CAMERA)
        val localCam = if (localCamPub != null && !localCamPub.muted) {
            localCamPub.track as? VideoTrack
        } else {
            null
        }
        if (!localId.isNullOrBlank() && localCam != null) {
            tracks[localId] = localCam
        }

        lkRoom.remoteParticipants.values.forEach { participant ->
            val id = participant.identity?.value
            val remoteCamPub = participant.getTrackPublication(Track.Source.CAMERA)
            val remoteCam = if (remoteCamPub != null && !remoteCamPub.muted) {
                remoteCamPub.track as? VideoTrack
            } else {
                null
            }
            if (!id.isNullOrBlank()) {
                if (remoteCam != null) {
                    tracks[id] = remoteCam
                } else if (remoteCamPub == null && swapFallbackTracks.containsKey(id)) {
                    swapFallbackTracks[id]?.let { retained -> tracks[id] = retained }
                } else if (remoteCamPub?.muted == true && swapFallbackTracks.containsKey(id)) {
                    swapFallbackTracks = swapFallbackTracks - id
                }
            }
            val audioPub = participant.getTrackPublication(Track.Source.MICROPHONE)
            if (!id.isNullOrBlank() && (audioPub == null || audioPub.muted)) {
                mutedAudio.add(id)
            }
        }

        if (swapFallbackTracks.isNotEmpty()) {
            val connectedRemoteIds = lkRoom.remoteParticipants.values
                .mapNotNull { it.identity?.value }
                .toSet()
            swapFallbackTracks.forEach { (uid, fallbackTrack) ->
                if (uid != localId && uid !in tracks && uid !in connectedRemoteIds) {
                    tracks[uid] = fallbackTrack
                }
            }
        }

        val prioritizedTracks = LiveRoomStageCoordinator.prioritizeVideoTracks(
            rawTracks = tracks,
            hostUid = currentHostUid,
            seats = emptyList()
        )
        if (_videoTracksByUid.value != prioritizedTracks) {
            _videoTracksByUid.value = prioritizedTracks
        }
        if (_remoteMutedAudioUids.value != mutedAudio) {
            _remoteMutedAudioUids.value = mutedAudio
            val filtered = _activeSpeakerUids.value.filterNot { it in mutedAudio }.toSet()
            if (_activeSpeakerUids.value != filtered) {
                _activeSpeakerUids.value = filtered
            }
        }
    }
}
