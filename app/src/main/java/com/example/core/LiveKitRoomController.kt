package com.example.core

import android.content.Context
import android.util.Log
import com.example.data.repository.BackendBridgeClient
import io.livekit.android.LiveKit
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
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var room: Room? = null
    private var eventJob: Job? = null
    private var speakerMonitorJob: Job? = null
    private var currentRoomId: String? = null
    private var currentHostUid: String? = null
    private var currentLocalUid: String? = null
    private var currentCanPublish: Boolean = false
    private var lastAppliedMic: Boolean? = null
    private var lastAppliedCam: Boolean? = null
    private var lastReportedSpeakersFromEvent: Set<String> = emptySet()
    private val recentSpeakerTimestamps = HashMap<String, Long>()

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
        if (currentRoomId == roomId && currentCanPublish == canPublish) {
            if (_status.value == LiveKitStatus.CONNECTED) {
                syncMediaControls(canPublish, cameraEnabled, micEnabled)
                return
            }
            if (_status.value == LiveKitStatus.CONNECTING) {
                return
            }
        }

        disconnect()
        currentRoomId = roomId
        currentHostUid = hostUid
        currentLocalUid = localUid
        currentCanPublish = canPublish

        if (!backendBridge.isConfigured) {
            _status.value = LiveKitStatus.FALLBACK_LOCAL
            _statusMessage.value = "Local preview mode (configure HIRAYA_API_BASE_URL for LiveKit streaming)"
            return
        }

        _status.value = LiveKitStatus.CONNECTING
        _statusMessage.value = null

        val payload = JSONObject().apply {
            put("roomId", roomId)
            put("roomName", roomId)
            put("wantPublish", canPublish)
            put("canPublish", canPublish)
        }

        var tokenRes = backendBridge.postJson("/api/livekit/token", payload)
        if (tokenRes.isFailure) {
            val firstErr = tokenRes.exceptionOrNull()?.localizedMessage.orEmpty()
            if (firstErr.contains("does not exist", ignoreCase = true) ||
                firstErr.contains("HTTP 404", ignoreCase = true)
            ) {
                delay(1_000L)
                tokenRes = backendBridge.postJson("/api/livekit/token", payload)
            }
        }
        if (tokenRes.isFailure) {
            val err = tokenRes.exceptionOrNull()?.localizedMessage ?: "Failed to obtain LiveKit token."
            _status.value = LiveKitStatus.FALLBACK_LOCAL
            _statusMessage.value = err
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
            _status.value = LiveKitStatus.FALLBACK_LOCAL
            _statusMessage.value = "LiveKit URL or token missing (check HIRAYA backend & LIVEKIT_URL)."
            return
        }

        try {
            val roomOptions = RoomOptions(
                adaptiveStream = true,
                dynacast = true,
                videoTrackCaptureDefaults = LocalVideoTrackOptions(
                    position = if (useFrontCamera) CameraPosition.FRONT else CameraPosition.BACK,
                    captureParams = VideoCaptureParameter(
                        width = 720,
                        height = 1280,
                        maxFps = 30
                    )
                ),
                videoTrackPublishDefaults = VideoTrackPublishDefaults(
                    videoEncoding = VideoEncoding(
                        maxBitrate = 1_400_000,
                        maxFps = 30
                    ),
                    simulcast = false
                )
            )
            val lkRoom = LiveKit.create(appContext, options = roomOptions)
            room = lkRoom

            eventJob = scope.launch {
                lkRoom.events.collect { event ->
                    when (event) {
                        is RoomEvent.TrackSubscribed,
                        is RoomEvent.TrackUnsubscribed,
                        is RoomEvent.TrackPublished,
                        is RoomEvent.TrackUnpublished,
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
                            if (currentRoomId == roomId) {
                                _status.value = LiveKitStatus.ERROR
                                _statusMessage.value = "Disconnected from LiveKit room."
                            }
                        }

                        is RoomEvent.Reconnecting -> {
                            _status.value = LiveKitStatus.CONNECTING
                            _statusMessage.value = "Reconnecting LiveKit stream..."
                        }

                        is RoomEvent.Reconnected -> {
                            _status.value = LiveKitStatus.CONNECTED
                            _statusMessage.value = null
                            refreshVideoTracks()
                        }

                        else -> Unit
                    }
                }
            }

            lkRoom.connect(url = wsUrl, token = token)
            _status.value = LiveKitStatus.CONNECTED
            _statusMessage.value = null
            syncMediaControls(canPublish, cameraEnabled, micEnabled)
            refreshVideoTracks()
            startSpeakerMonitor(lkRoom)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("HirayaLiveKit", "LiveKit connection failed", e)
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
                delay(100L)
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
            } else if (now - entry.value <= 240L) {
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
        val lkRoom = room ?: return
        if (_status.value != LiveKitStatus.CONNECTED) return
        val effectiveMic = canPublish && micEnabled
        val effectiveCam = canPublish && cameraEnabled

        if (lastAppliedMic != effectiveMic) {
            lastAppliedMic = effectiveMic
            runCatching {
                lkRoom.localParticipant.setMicrophoneEnabled(effectiveMic)
            }.onFailure {
                lastAppliedMic = null
                Log.w("HirayaLiveKit", "Unable to sync microphone state", it)
            }
            if (!effectiveMic) {
                val localId = lkRoom.localParticipant.identity?.value ?: currentLocalUid
                if (!localId.isNullOrBlank()) {
                    recentSpeakerTimestamps.remove(localId)
                    _activeSpeakerUids.value = _activeSpeakerUids.value - localId
                }
            }
        }

        if (lastAppliedCam != effectiveCam) {
            lastAppliedCam = effectiveCam
            runCatching {
                lkRoom.localParticipant.setCameraEnabled(effectiveCam)
            }.onFailure {
                lastAppliedCam = null
                Log.w("HirayaLiveKit", "Unable to sync camera state", it)
            }
            runCatching { refreshVideoTracks() }
        }
    }

    fun switchCamera() {
        val lkRoom = room ?: return
        val localTrack = lkRoom.localParticipant
            .getTrackPublication(Track.Source.CAMERA)
            ?.track as? LocalVideoTrack
        runCatching { localTrack?.switchCamera() }
    }

    fun initRenderer(renderer: TextureViewRenderer): Boolean {
        val lkRoom = room ?: return false
        return runCatching {
            lkRoom.initVideoRenderer(renderer)
            true
        }.getOrElse { false }
    }

    fun disconnect() {
        speakerMonitorJob?.cancel()
        speakerMonitorJob = null
        eventJob?.cancel()
        eventJob = null
        currentRoomId = null
        currentHostUid = null
        currentLocalUid = null
        currentCanPublish = false
        lastAppliedMic = null
        lastAppliedCam = null
        lastReportedSpeakersFromEvent = emptySet()
        recentSpeakerTimestamps.clear()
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
            if (!id.isNullOrBlank() && remoteCam != null) {
                tracks[id] = remoteCam
            }
            val audioPub = participant.getTrackPublication(Track.Source.MICROPHONE)
            if (!id.isNullOrBlank() && (audioPub == null || audioPub.muted)) {
                mutedAudio.add(id)
            }
        }
        if (_videoTracksByUid.value != tracks) {
            _videoTracksByUid.value = tracks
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
