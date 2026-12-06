package com.example.core

import android.content.Context
import android.util.Log
import com.example.data.model.LiveParticipantMediaState
import com.example.data.model.LiveRoomSeat
import com.example.data.model.LiveRoomYouTubeState
import com.example.data.model.LiveSeatReaction
import com.example.data.repository.BackendBridgeClient
import com.google.firebase.Timestamp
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
import io.livekit.android.room.track.DataPublishReliability
import io.livekit.android.room.track.LocalVideoTrack
import io.livekit.android.room.track.LocalVideoTrackOptions
import io.livekit.android.room.track.RemoteTrackPublication
import io.livekit.android.room.track.Track
import io.livekit.android.room.track.VideoCaptureParameter
import io.livekit.android.room.track.VideoEncoding
import io.livekit.android.room.track.VideoTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import livekit.org.webrtc.EglBase
import livekit.org.webrtc.RTCStatsReport
import livekit.org.webrtc.RendererCommon
import kotlin.coroutines.resume

enum class LiveKitStatus {
    IDLE,
    CONNECTING,
    CONNECTED,
    FALLBACK_LOCAL,
    ERROR
}

class LiveKitRoomController(
    private val appContext: Context,
    private val backendBridge: BackendBridgeClient,
    private val connectionManager: RealtimeConnectionManager? = null,
    private val networkStateProvider: () -> NetworkAppState = { NetworkAppState() }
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
    private var rtcStatsMonitorJob: Job? = null
    private var mediaEnsureJob: Job? = null
    private var lastOutboundVideoStatsSample: OutboundVideoStatsSample? = null
    private var lowEncodedFpsStreak: Int = 0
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
    private var currentRoomSeats: List<LiveRoomSeat> = emptyList()
    private val attemptTracker = LiveKitAttemptTracker()
    private val subscriptionDeduplicator = TrackSubscriptionDeduplicator()

    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomId: StateFlow<String?> = _activeRoomId.asStateFlow()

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

    private val _subscribedAudioUids = MutableStateFlow<Set<String>>(emptySet())
    val subscribedAudioUids: StateFlow<Set<String>> = _subscribedAudioUids.asStateFlow()

    private val _activeCameraParticipantUids = MutableStateFlow<Set<String>>(emptySet())
    val activeCameraParticipantUids: StateFlow<Set<String>> = _activeCameraParticipantUids.asStateFlow()

    private val _firstFrameRenderedUids = MutableStateFlow<Set<String>>(emptySet())
    val firstFrameRenderedUids: StateFlow<Set<String>> = _firstFrameRenderedUids.asStateFlow()

    private val _reconnectionGeneration = MutableStateFlow(0L)
    val reconnectionGeneration: StateFlow<Long> = _reconnectionGeneration.asStateFlow()

    private val _seatReactions = MutableStateFlow<List<LiveSeatReaction>>(emptyList())
    val seatReactions: StateFlow<List<LiveSeatReaction>> = _seatReactions.asStateFlow()

    private val _mediaStatesByUid = MutableStateFlow<Map<String, LiveParticipantMediaState>>(emptyMap())
    val mediaStatesByUid: StateFlow<Map<String, LiveParticipantMediaState>> = _mediaStatesByUid.asStateFlow()

    private val _isAcquiringLocalCamera = MutableStateFlow(false)
    val isAcquiringLocalCamera: StateFlow<Boolean> = _isAcquiringLocalCamera.asStateFlow()

    private val _youtubeStateByRoom = MutableStateFlow<Map<String, LiveRoomYouTubeState?>>(emptyMap())
    val youtubeStateByRoom: StateFlow<Map<String, LiveRoomYouTubeState?>> = _youtubeStateByRoom.asStateFlow()

    private var hostedYouTubeState: LiveRoomYouTubeState? = null
    private var hasExplicitHostedYouTubeUpdate: Boolean = false
    private var localPublishedMediaState: LiveParticipantMediaState? = null
    private val mediaStateNonceGen = java.util.concurrent.atomic.AtomicLong(System.currentTimeMillis() * 10L)

    private var autoReconnectJob: Job? = null
    private var reconnectAttemptCount: Int = 0
    private var activeVideoProfile: CameraVideoProfile = CameraPipelineConfig.DEFAULT_PROFILE_720P30
    private var lastQualityAdaptAtMs: Long = 0L

    private val _joinProgress = MutableStateFlow(LiveRoomJoinProgress())
    val joinProgress: StateFlow<LiveRoomJoinProgress> = _joinProgress.asStateFlow()

    private val _voiceState = MutableStateFlow(VoiceConnectionState.IDLE)
    val voiceState: StateFlow<VoiceConnectionState> = _voiceState.asStateFlow()

    val videoTelemetry: StateFlow<VideoPerformanceTelemetry> = CameraPipelineConfig.telemetry

    private val connectionGuard = LiveKitConnectionGuard()

    private fun updateJoinStage(
        roomId: String?,
        stage: LiveRoomJoinStage,
        detail: String = "",
        attempt: Int = reconnectAttemptCount
    ) {
        val now = System.currentTimeMillis()
        val prev = _joinProgress.value
        val started = if (stage == LiveRoomJoinStage.PREPARING_ROOM || prev.roomId != roomId || prev.startedAtMs == 0L) {
            if (stage == LiveRoomJoinStage.IDLE) 0L else now
        } else {
            prev.startedAtMs
        }
        _joinProgress.value = LiveRoomJoinProgress(
            roomId = if (stage == LiveRoomJoinStage.IDLE) null else roomId,
            stage = stage,
            detail = detail,
            startedAtMs = started,
            updatedAtMs = now,
            attempt = attempt.coerceAtLeast(0)
        )
    }

    private fun updateVoiceState(next: VoiceConnectionState) {
        if (_voiceState.value != next) {
            _voiceState.value = next
        }
        syncConnectionManager()
    }

    private fun setStatusAndNotify(next: LiveKitStatus, message: String? = null) {
        _status.value = next
        _statusMessage.value = message
        syncConnectionManager()
    }

    private fun syncConnectionManager() {
        connectionManager?.updateLiveKitState(
            status = _status.value,
            voiceState = _voiceState.value,
            reconnectAttempt = reconnectAttemptCount
        )
    }

    fun isConnectingToRoom(roomId: String): Boolean =
        connectionGuard.isConnectingTo(roomId) ||
            (currentRoomId == roomId && _status.value == LiveKitStatus.CONNECTING)

    fun disconnectForOffline() {
        val prevRoom = currentRoomId
        autoReconnectJob?.cancel()
        autoReconnectJob = null
        connectionGuard.release()
        disconnect()
        if (!prevRoom.isNullOrBlank()) {
            _voiceState.value = VoiceConnectionState.ERROR
            updateJoinStage(prevRoom, LiveRoomJoinStage.FAILED, detail = "No internet connection")
            setStatusAndNotify(LiveKitStatus.ERROR, "No internet connection. Tap Refresh after reconnecting.")
        }
    }

    fun prewarm() {
        runCatching { sharedEglBase }
    }

    fun updateRoomSeats(roomId: String, seats: List<LiveRoomSeat>) {
        if (roomId.isBlank()) return
        if (currentRoomId != null && currentRoomId != roomId) return
        val scoped = seats.asSequence()
            .filter { it.roomId.isBlank() || it.roomId == roomId }
            .sortedBy { it.seatIndex }
            .toList()
        if (currentRoomSeats == scoped) return
        currentRoomSeats = scoped
        val lkRoom = room
        if (lkRoom != null && currentRoomId == roomId && _status.value == LiveKitStatus.CONNECTED) {
            prioritizeRemoteSubscriptions(lkRoom)
            refreshVideoTracks()
        }
    }

    fun markFirstFrameRendered(roomId: String, uid: String) {
        if (roomId.isBlank() || uid.isBlank() || currentRoomId != roomId) return
        val existing = _firstFrameRenderedUids.value
        if (uid !in existing) {
            _firstFrameRenderedUids.value = existing + uid
            if (uid == currentLocalUid) {
                PerformanceMetricTracker.endSpan(
                    spanKey = "go_live_total",
                    category = "GO_LIVE",
                    name = "go_live_total",
                    detail = "first_local_frame=true",
                    context = appContext
                )
                PerformanceMetricTracker.endSpan(
                    spanKey = "livekit_local_cam_$roomId",
                    category = "CAMERA",
                    name = "first_local_camera_frame",
                    context = appContext
                )
            } else {
                PerformanceMetricTracker.peekSpanElapsedMs("livekit_join_$roomId")?.let { elapsed ->
                    PerformanceMetricTracker.record(
                        category = "CAMERA",
                        name = "first_remote_camera_frame",
                        durationMs = elapsed,
                        context = appContext
                    )
                }
            }
        }
    }

    suspend fun connectToRoom(
        roomId: String,
        hostUid: String,
        localUid: String,
        canPublish: Boolean,
        cameraEnabled: Boolean,
        micEnabled: Boolean,
        useFrontCamera: Boolean = true,
        forceRetry: Boolean = false
    ) {
        if (roomId.isBlank()) return
        desiredCanPublish = canPublish
        desiredCameraEnabled = cameraEnabled
        desiredMicEnabled = micEnabled
        currentUseFrontCamera = useFrontCamera

        if (currentRoomId == roomId && currentCanPublish == canPublish) {
            if (hostUid.isNotBlank()) currentHostUid = hostUid
            if (localUid.isNotBlank()) currentLocalUid = localUid
            if (_status.value == LiveKitStatus.CONNECTED && !forceRetry) {
                syncMediaControls(canPublish, cameraEnabled, micEnabled)
                return
            }
            if (_status.value == LiveKitStatus.CONNECTING) {
                return
            }
        }
        if (!connectionGuard.tryAcquire(roomId, canPublish)) {
            return
        }

        autoReconnectJob?.cancel()
        autoReconnectJob = null

        val attemptId = attemptTracker.beginAttempt()
        val isSameRoomRoleSwitch = currentRoomId == roomId &&
            room != null &&
            currentCanPublish != canPublish &&
            _status.value == LiveKitStatus.CONNECTED

        if (!isSameRoomRoleSwitch) {
            val retainedSeats = if (currentRoomId == roomId || currentRoomId == null) {
                currentRoomSeats.filter { it.roomId.isBlank() || it.roomId == roomId }
            } else {
                emptyList()
            }
            val retainedAttempt = if (currentRoomId == roomId && forceRetry) reconnectAttemptCount else 0
            disconnectInternal(cancelInFlight = false)
            reconnectAttemptCount = retainedAttempt
            currentRoomId = roomId
            _activeRoomId.value = roomId
            currentHostUid = hostUid
            currentLocalUid = localUid
            currentCanPublish = canPublish
            currentRoomSeats = retainedSeats
            subscriptionDeduplicator.resetForRoom(roomId)
        } else {
            currentHostUid = hostUid
            currentLocalUid = localUid
            _activeRoomId.value = roomId
        }

        if (!backendBridge.isConfigured) {
            if (isSameRoomRoleSwitch) disconnect()
            if (attemptTracker.isCurrent(attemptId)) {
                updateJoinStage(roomId, LiveRoomJoinStage.IDLE)
                _voiceState.value = VoiceConnectionState.IDLE
                setStatusAndNotify(
                    LiveKitStatus.FALLBACK_LOCAL,
                    "Local preview mode (configure HIRAYA_API_BASE_URL for LiveKit streaming)"
                )
            }
            connectionGuard.release(roomId)
            return
        }

        updateJoinStage(roomId, LiveRoomJoinStage.PREPARING_ROOM)
        if (!isSameRoomRoleSwitch) {
            _voiceState.value = VoiceConnectionState.INITIALIZING
            setStatusAndNotify(LiveKitStatus.CONNECTING, null)
        } else {
            _statusMessage.value = null
        }

        val payload = JSONObject().apply {
            put("roomId", roomId)
            put("roomName", roomId)
            put("wantPublish", canPublish)
            put("canPublish", canPublish)
        }

        PerformanceMetricTracker.beginSpan("livekit_join_$roomId")
        val tokenStartedNs = System.nanoTime()
        var tokenRes = backendBridge.postJson("/api/livekit/token", payload)
        if (!attemptTracker.isCurrent(attemptId) || currentRoomId != roomId) {
            connectionGuard.release(roomId)
            return
        }
        if (tokenRes.isFailure) {
            val firstErr = tokenRes.exceptionOrNull()?.localizedMessage.orEmpty()
            if (firstErr.contains("does not exist", ignoreCase = true) ||
                firstErr.contains("HTTP 404", ignoreCase = true)
            ) {
                // Fast progressive propagation retries instead of a single flat 1,000 ms stall
                for (waitMs in longArrayOf(300L, 550L)) {
                    delay(waitMs)
                    if (!attemptTracker.isCurrent(attemptId) || currentRoomId != roomId) {
                        connectionGuard.release(roomId)
                        return
                    }
                    tokenRes = backendBridge.postJson("/api/livekit/token", payload)
                    if (!attemptTracker.isCurrent(attemptId) || currentRoomId != roomId) {
                        connectionGuard.release(roomId)
                        return
                    }
                    if (tokenRes.isSuccess) break
                    val retryErr = tokenRes.exceptionOrNull()?.localizedMessage.orEmpty()
                    if (!retryErr.contains("does not exist", ignoreCase = true) &&
                        !retryErr.contains("HTTP 404", ignoreCase = true)
                    ) {
                        break
                    }
                }
            }
        }
        val tokenElapsedMs = ((System.nanoTime() - tokenStartedNs) / 1_000_000L).coerceAtLeast(0L)
        PerformanceMetricTracker.record(
            category = "GO_LIVE",
            name = "livekit_token",
            durationMs = tokenElapsedMs,
            detail = "ok=${tokenRes.isSuccess} publish=$canPublish",
            context = appContext
        )
        if (tokenRes.isFailure) {
            if (isSameRoomRoleSwitch) disconnect()
            if (attemptTracker.isCurrent(attemptId)) {
                val err = tokenRes.exceptionOrNull()?.localizedMessage ?: "Failed to obtain LiveKit token."
                _voiceState.value = VoiceConnectionState.ERROR
                updateJoinStage(roomId, LiveRoomJoinStage.FAILED, detail = err)
                setStatusAndNotify(LiveKitStatus.ERROR, err)
            }
            connectionGuard.release(roomId)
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
                updateJoinStage(roomId, LiveRoomJoinStage.IDLE)
                _voiceState.value = VoiceConnectionState.IDLE
                setStatusAndNotify(
                    LiveKitStatus.FALLBACK_LOCAL,
                    "LiveKit URL or token missing (check HIRAYA backend & LIVEKIT_URL)."
                )
            }
            connectionGuard.release(roomId)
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
            val supportedRanges = if (canPublish) {
                CameraPipelineConfig.querySupportedFpsRanges(appContext, useFrontCamera)
            } else {
                emptyList()
            }
            val hardware60Supported = CameraPipelineConfig.supportsHardware60Fps(supportedRanges)
            val profile = CameraPipelineConfig.resolveVideoProfile(
                deviceTier = deviceTier,
                networkState = networkStateProvider(),
                supportedFpsRanges = supportedRanges,
                allow60Fps = true
            )
            activeVideoProfile = profile
            lastQualityAdaptAtMs = System.currentTimeMillis()
            CameraPipelineConfig.recordActiveProfile(
                profile = profile,
                hardware60FpsSupported = hardware60Supported,
                nowMs = lastQualityAdaptAtMs
            )

            // Native landscape Camera2 sensor dimensions + adaptOutputToDimensions = false preserve
            // the host's exact uncropped 16:9 field of view via rotation metadata instead of
            // center-cropping into a zoomed-in portrait slice on viewer screens.
            val roomOptions = RoomOptions(
                adaptiveStream = false,
                dynacast = false,
                videoTrackCaptureDefaults = LocalVideoTrackOptions(
                    position = if (useFrontCamera) CameraPosition.FRONT else CameraPosition.BACK,
                    captureParams = VideoCaptureParameter(
                        width = profile.captureWidth,
                        height = profile.captureHeight,
                        maxFps = profile.targetFps,
                        adaptOutputToDimensions = profile.adaptOutputToDimensions
                    )
                ),
                videoTrackPublishDefaults = VideoTrackPublishDefaults(
                    videoEncoding = VideoEncoding(
                        maxBitrate = profile.maxBitrateBps,
                        maxFps = profile.targetFps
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
                connectionGuard.release(roomId)
                return
            }
            room = lkRoom

            eventJob = scope.launch {
                lkRoom.events.collect { event ->
                    if (!attemptTracker.isCurrent(attemptId) || room !== lkRoom) return@collect
                    when (event) {
                        is RoomEvent.ParticipantConnected -> {
                            prioritizeRemoteSubscriptions(lkRoom)
                            refreshVideoTracks()
                            if (currentRoomId == roomId && currentCanPublish) {
                                val ownState = buildCurrentLocalMediaState(roomId)
                                if (ownState != null) {
                                    scope.launch {
                                        lkRoom.localParticipant.publishData(
                                            data = encodeMediaStatePayload(ownState),
                                            reliability = DataPublishReliability.RELIABLE,
                                            topic = MEDIA_STATE_TOPIC
                                        )
                                    }
                                }
                            }
                            if (currentRoomId == roomId && !currentLocalUid.isNullOrBlank() && currentLocalUid == currentHostUid) {
                                val activeYt = hostedYouTubeState
                                if (activeYt != null) {
                                    val nowMs = System.currentTimeMillis()
                                    val elapsedMs = if (activeYt.isPlaying && activeYt.updatedAtMs > 0L) {
                                        (nowMs - activeYt.updatedAtMs).coerceIn(0L, 86_400_000L)
                                    } else 0L
                                    val syncedYt = activeYt.copy(
                                        positionMs = (activeYt.positionMs + elapsedMs).coerceIn(0L, 86_400_000L),
                                        updatedAtMs = nowMs
                                    )
                                    hostedYouTubeState = syncedYt
                                    scope.launch {
                                        lkRoom.localParticipant.publishData(
                                            data = encodeYouTubeSyncPayload(roomId, syncedYt),
                                            reliability = DataPublishReliability.RELIABLE,
                                            topic = YOUTUBE_SYNC_TOPIC
                                        )
                                    }
                                }
                            }
                        }

                        is RoomEvent.TrackPublished,
                        is RoomEvent.TrackUnmuted -> {
                            prioritizeRemoteSubscriptions(lkRoom)
                            refreshVideoTracks()
                        }

                        is RoomEvent.TrackUnsubscribed -> {
                            listOf(Track.Source.MICROPHONE, Track.Source.CAMERA).forEach { source ->
                                val pub = event.participant.getTrackPublication(source) as? RemoteTrackPublication
                                if (pub != null && !pub.subscribed && pub.sid.isNotBlank()) {
                                    subscriptionDeduplicator.markUnsubscribed(pub.sid)
                                }
                            }
                            val camPub = event.participant.getTrackPublication(Track.Source.CAMERA) as? RemoteTrackPublication
                            if (camPub == null || !camPub.subscribed) {
                                event.participant.identity?.value?.let { uid ->
                                    if (uid in _firstFrameRenderedUids.value) {
                                        _firstFrameRenderedUids.value = _firstFrameRenderedUids.value - uid
                                    }
                                }
                            }
                            refreshVideoTracks()
                        }

                        is RoomEvent.TrackUnpublished -> {
                            subscriptionDeduplicator.markUnsubscribed(event.publication.sid)
                            if (event.publication.source == Track.Source.CAMERA) {
                                event.participant.identity?.value?.let { uid ->
                                    if (uid in _firstFrameRenderedUids.value) {
                                        _firstFrameRenderedUids.value = _firstFrameRenderedUids.value - uid
                                    }
                                }
                            }
                            refreshVideoTracks()
                        }

                        is RoomEvent.ParticipantDisconnected -> {
                            val leftUid = event.participant.identity?.value?.trim()
                            if (!leftUid.isNullOrBlank()) {
                                CameraFrameSnapshotCache.clear(leftUid)
                                if (leftUid in _mediaStatesByUid.value) {
                                    _mediaStatesByUid.value = _mediaStatesByUid.value - leftUid
                                }
                            }
                            refreshVideoTracks()
                        }

                        is RoomEvent.TrackMuted -> {
                            if (event.publication.source == Track.Source.CAMERA) {
                                event.participant.identity?.value?.trim()?.let { uid ->
                                    CameraFrameSnapshotCache.clear(uid)
                                }
                            }
                            refreshVideoTracks()
                        }

                        is RoomEvent.TrackSubscribed,
                        is RoomEvent.TrackStreamStateChanged,
                        is RoomEvent.TrackSubscriptionPermissionChanged -> refreshVideoTracks()

                        is RoomEvent.ActiveSpeakersChanged -> {
                            lastReportedSpeakersFromEvent = event.speakers
                                .mapNotNull { it.identity?.value }
                                .toSet()
                            updateActiveSpeakersSnapshot(lkRoom)
                        }

                        is RoomEvent.Disconnected -> {
                            if (currentRoomId == roomId && room === lkRoom) {
                                stopRtcStatsMonitor()
                                _voiceState.value = VoiceConnectionState.RECOVERING
                                updateJoinStage(roomId, LiveRoomJoinStage.FAILED, detail = "Disconnected from Live server")
                                setStatusAndNotify(LiveKitStatus.ERROR, "Disconnected from LiveKit room.")
                                scheduleAutoReconnect(
                                    roomId = roomId,
                                    hostUid = currentHostUid.orEmpty(),
                                    localUid = currentLocalUid.orEmpty()
                                )
                            }
                        }

                        is RoomEvent.Reconnecting -> {
                            if (room === lkRoom) {
                                stopRtcStatsMonitor()
                                _voiceState.value = VoiceConnectionState.RECOVERING
                                updateJoinStage(roomId, LiveRoomJoinStage.CONNECTING_SERVER, detail = "Reconnecting stream...")
                                setStatusAndNotify(LiveKitStatus.CONNECTING, "Reconnecting LiveKit stream...")
                            }
                        }

                        is RoomEvent.Reconnected -> {
                            if (room === lkRoom) {
                                reconnectAttemptCount = 0
                                autoReconnectJob?.cancel()
                                autoReconnectJob = null
                                updateJoinStage(roomId, LiveRoomJoinStage.CONNECTED)
                                _voiceState.value = resolveLocalVoiceState(lkRoom)
                                setStatusAndNotify(LiveKitStatus.CONNECTED, null)
                                subscriptionDeduplicator.markRoomReconnected(roomId)
                                _reconnectionGeneration.value = _reconnectionGeneration.value + 1L
                                prioritizeRemoteSubscriptions(lkRoom)
                                refreshVideoTracks()
                                syncRtcStatsMonitor(lkRoom)
                            }
                        }

                        is RoomEvent.DataReceived -> {
                            if (currentRoomId == roomId) {
                                when (event.topic) {
                                    SEAT_REACTION_TOPIC -> {
                                        val decoded = decodeSeatReactionPayload(
                                            bytes = event.data,
                                            expectedRoomId = roomId,
                                            senderIdentity = event.participant?.identity?.value
                                        )
                                        if (decoded != null) {
                                            _seatReactions.value = mergeSeatReaction(_seatReactions.value, decoded)
                                        }
                                    }
                                    MEDIA_STATE_TOPIC -> {
                                        val decoded = decodeMediaStatePayload(
                                            bytes = event.data,
                                            expectedRoomId = roomId,
                                            senderIdentity = event.participant?.identity?.value,
                                            expectedHostUid = currentHostUid
                                        )
                                        if (decoded != null) {
                                            if (!decoded.isCameraOn || decoded.seatIndex == SEAT_INDEX_LEFT) {
                                                CameraFrameSnapshotCache.clear(decoded.uid)
                                            }
                                            _mediaStatesByUid.value = mergeMediaState(_mediaStatesByUid.value, decoded)
                                        }
                                    }
                                    YOUTUBE_SYNC_TOPIC -> {
                                        val senderId = event.participant?.identity?.value?.trim()
                                        val hostId = currentHostUid?.trim()
                                        if (!hostId.isNullOrBlank() && senderId == hostId) {
                                            val decoded = decodeYouTubeSyncPayload(
                                                bytes = event.data,
                                                expectedRoomId = roomId,
                                                expectedHostUid = hostId
                                            )
                                            if (decoded != null) {
                                                _youtubeStateByRoom.value = _youtubeStateByRoom.value + (roomId to decoded.state)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> Unit
                    }
                }
            }

            updateJoinStage(roomId, LiveRoomJoinStage.CONNECTING_SERVER)
            val connectStartedNs = System.nanoTime()
            withTimeout(LIVEKIT_CONNECT_TIMEOUT_MS) {
                lkRoom.connect(url = wsUrl, token = token)
            }
            val connectElapsedMs = ((System.nanoTime() - connectStartedNs) / 1_000_000L).coerceAtLeast(0L)
            PerformanceMetricTracker.record(
                category = "GO_LIVE",
                name = "livekit_connect",
                durationMs = connectElapsedMs,
                detail = "publish=$canPublish",
                context = appContext
            )
            if (!attemptTracker.isCurrent(attemptId) || room !== lkRoom || currentRoomId != roomId) {
                runCatching { lkRoom.disconnect() }
                runCatching { lkRoom.release() }
                if (room === lkRoom) {
                    room = null
                }
                connectionGuard.release(roomId)
                return
            }
            reconnectAttemptCount = 0
            updateJoinStage(roomId, LiveRoomJoinStage.JOINING_ROOM)
            setStatusAndNotify(LiveKitStatus.CONNECTED, null)
            connectionGuard.release(roomId)
            // Stage 4: Voice first — subscribe active speaker audio and enable local mic immediately
            updateJoinStage(roomId, LiveRoomJoinStage.INITIALIZING_VOICE)
            updateVoiceState(VoiceConnectionState.INITIALIZING)
            prioritizeRemoteSubscriptions(lkRoom)
            syncMediaControls(desiredCanPublish, desiredCameraEnabled, desiredMicEnabled)
            updateVoiceState(resolveLocalVoiceState(lkRoom))
            // Stage 5: Synchronize active camera tracks & participant media state snapshot
            updateJoinStage(roomId, LiveRoomJoinStage.SYNCHRONIZING_PARTICIPANTS)
            refreshVideoTracks()
            if (desiredCanPublish) {
                buildCurrentLocalMediaState(roomId)?.let { initialState ->
                    localPublishedMediaState = initialState
                    _mediaStatesByUid.value = mergeMediaState(_mediaStatesByUid.value, initialState)
                    scope.launch {
                        lkRoom.localParticipant.publishData(
                            data = encodeMediaStatePayload(initialState),
                            reliability = DataPublishReliability.RELIABLE,
                            topic = MEDIA_STATE_TOPIC
                        )
                    }
                }
            }
            // Stage 6: Essential connection requirements satisfied
            updateJoinStage(roomId, LiveRoomJoinStage.CONNECTED)
            startSpeakerMonitor(lkRoom)
            syncRtcStatsMonitor(lkRoom)
            if (hasExplicitHostedYouTubeUpdate && !currentLocalUid.isNullOrBlank() && currentLocalUid == currentHostUid) {
                val activeYt = hostedYouTubeState
                scope.launch {
                    lkRoom.localParticipant.publishData(
                        data = encodeYouTubeSyncPayload(roomId, activeYt),
                        reliability = DataPublishReliability.RELIABLE,
                        topic = YOUTUBE_SYNC_TOPIC
                    )
                }
            }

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
        } catch (e: TimeoutCancellationException) {
            Log.w("HirayaLiveKit", "LiveKit connection timed out for room=$roomId", e)
            swapFallbackTracks = emptyMap()
            previousRoomToRetire?.let { stale ->
                runCatching { stale.disconnect() }
                runCatching { stale.release() }
            }
            retiringRoom = null
            disconnect()
            if (attemptTracker.isCurrent(attemptId)) {
                _voiceState.value = VoiceConnectionState.ERROR
                updateJoinStage(roomId, LiveRoomJoinStage.FAILED, detail = "Connection timed out")
                setStatusAndNotify(LiveKitStatus.ERROR, "Live connection timed out. Check your connection and tap Retry.")
            }
            connectionGuard.release(roomId)
        } catch (e: CancellationException) {
            connectionGuard.release(roomId)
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
            if (attemptTracker.isCurrent(attemptId)) {
                val err = e.localizedMessage ?: "Live stream connection failed. Tap Retry to reconnect."
                _voiceState.value = VoiceConnectionState.ERROR
                updateJoinStage(roomId, LiveRoomJoinStage.FAILED, detail = err)
                setStatusAndNotify(LiveKitStatus.ERROR, err)
            }
            connectionGuard.release(roomId)
        }
    }

    suspend fun publishSeatReaction(reaction: LiveSeatReaction): Result<Unit> {
        if (reaction.roomId.isBlank() || reaction.emojiId.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid seat reaction."))
        }
        val lkRoom = room ?: return Result.success(Unit)
        if (currentRoomId != reaction.roomId || _status.value != LiveKitStatus.CONNECTED) {
            return Result.success(Unit)
        }
        val payload = encodeSeatReactionPayload(reaction)
        return lkRoom.localParticipant.publishData(
            data = payload,
            reliability = DataPublishReliability.RELIABLE,
            topic = SEAT_REACTION_TOPIC
        ).onFailure { err ->
            Log.w("HirayaLiveKit", "Unable to publish seat reaction over LiveKit data channel", err)
        }
    }

    private fun nextMediaStateNonce(): Long {
        val nowSeed = System.currentTimeMillis() * 10L
        return mediaStateNonceGen.updateAndGet { prev -> maxOf(prev + 1L, nowSeed) }
    }

    private fun buildCurrentLocalMediaState(roomId: String): LiveParticipantMediaState? {
        val localUid = currentLocalUid?.trim().orEmpty()
        if (roomId.isBlank() || localUid.isBlank()) return null
        val prev = localPublishedMediaState?.takeIf { it.roomId == roomId && it.uid == localUid }
        val resolvedSeatIdx = when {
            localUid == currentHostUid -> -1
            prev != null && prev.seatIndex in 0..11 -> prev.seatIndex
            else -> currentRoomSeats.firstOrNull { it.uid == localUid }?.seatIndex ?: return null
        }
        val effectiveCam = desiredCanPublish && desiredCameraEnabled
        val effectiveMic = desiredCanPublish && desiredMicEnabled
        return LiveParticipantMediaState(
            uid = localUid,
            roomId = roomId,
            seatIndex = resolvedSeatIdx,
            isCameraOn = effectiveCam,
            isMicOn = effectiveMic,
            displayName = prev?.displayName?.ifBlank {
                currentRoomSeats.firstOrNull { it.uid == localUid }?.displayName.orEmpty()
            }.orEmpty(),
            avatarUrl = prev?.avatarUrl?.ifBlank {
                currentRoomSeats.firstOrNull { it.uid == localUid }?.avatarUrl.orEmpty()
            }.orEmpty(),
            nonce = nextMediaStateNonce(),
            updatedAtMs = System.currentTimeMillis(),
            isHostOverride = false
        )
    }

    suspend fun publishMediaState(state: LiveParticipantMediaState): Result<Unit> {
        if (state.roomId.isBlank() || state.uid.isBlank() || state.seatIndex !in SEAT_INDEX_LEFT..11) {
            return Result.failure(IllegalArgumentException("Invalid participant media state."))
        }
        val stamped = state.copy(
            nonce = if (state.nonce > 0L) state.nonce else nextMediaStateNonce(),
            updatedAtMs = if (state.updatedAtMs > 0L) state.updatedAtMs else System.currentTimeMillis()
        )
        if (stamped.uid == currentLocalUid) {
            localPublishedMediaState = if (stamped.seatIndex == SEAT_INDEX_LEFT) null else stamped
        }
        if (currentRoomId == null || currentRoomId == stamped.roomId) {
            _mediaStatesByUid.value = mergeMediaState(_mediaStatesByUid.value, stamped)
        }
        val lkRoom = room ?: return Result.success(Unit)
        if (currentRoomId != stamped.roomId || _status.value != LiveKitStatus.CONNECTED) {
            return Result.success(Unit)
        }
        val payload = encodeMediaStatePayload(stamped)
        return lkRoom.localParticipant.publishData(
            data = payload,
            reliability = DataPublishReliability.RELIABLE,
            topic = MEDIA_STATE_TOPIC
        ).onFailure { err ->
            Log.w("HirayaLiveKit", "Unable to publish media state over LiveKit data channel", err)
        }
    }

    suspend fun publishYouTubeState(roomId: String, state: LiveRoomYouTubeState?): Result<Unit> {
        if (roomId.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid room ID."))
        }
        hostedYouTubeState = state
        hasExplicitHostedYouTubeUpdate = true
        _youtubeStateByRoom.value = _youtubeStateByRoom.value + (roomId to state)
        val lkRoom = room ?: return Result.success(Unit)
        if (currentRoomId != roomId || _status.value != LiveKitStatus.CONNECTED) {
            return Result.success(Unit)
        }
        val payload = encodeYouTubeSyncPayload(roomId, state)
        return lkRoom.localParticipant.publishData(
            data = payload,
            reliability = DataPublishReliability.RELIABLE,
            topic = YOUTUBE_SYNC_TOPIC
        ).onFailure { err ->
            Log.w("HirayaLiveKit", "Unable to publish YouTube sync over LiveKit data channel", err)
        }
    }

    companion object {
        const val LIVEKIT_CONNECT_TIMEOUT_MS = 15_000L
        const val MAX_AUTO_RECONNECT_ATTEMPTS = 4
        const val SEAT_REACTION_TOPIC = "hiraya.seat_reaction.v1"
        const val MEDIA_STATE_TOPIC = "hiraya.media_state.v1"
        const val YOUTUBE_SYNC_TOPIC = "hiraya.youtube_sync.v1"
        const val SEAT_INDEX_LEFT = -2
        const val SEAT_INDEX_HOST = -1

        internal data class DecodedYouTubeSyncPacket(
            val state: LiveRoomYouTubeState?
        )

        fun encodeYouTubeSyncPayload(roomId: String, state: LiveRoomYouTubeState?): ByteArray {
            return JSONObject().apply {
                put("roomId", roomId)
                if (state == null) {
                    put("action", "stop")
                } else {
                    put("action", "sync")
                    put("videoId", state.videoId.take(11))
                    put("title", state.title.take(160))
                    put("channelTitle", state.channelTitle.take(100))
                    put("thumbnailUrl", state.thumbnailUrl.take(512))
                    put("startedByUid", state.startedByUid)
                    put("isPlaying", state.isPlaying)
                    put("startedAtMs", state.startedAtMs.coerceAtLeast(0L))
                    put("positionMs", state.positionMs.coerceIn(0L, 86_400_000L))
                    put("updatedAtMs", state.updatedAtMs.coerceAtLeast(0L))
                }
            }.toString().toByteArray(Charsets.UTF_8)
        }

        internal fun decodeYouTubeSyncPayload(
            bytes: ByteArray,
            expectedRoomId: String,
            expectedHostUid: String
        ): DecodedYouTubeSyncPacket? {
            if (expectedRoomId.isBlank() || expectedHostUid.isBlank() || bytes.isEmpty()) return null
            return runCatching {
                val obj = JSONObject(String(bytes, Charsets.UTF_8))
                if (obj.optString("roomId").trim() != expectedRoomId) return@runCatching null
                val action = obj.optString("action").trim()
                if (action == "stop") {
                    return@runCatching DecodedYouTubeSyncPacket(state = null)
                }
                val videoId = obj.optString("videoId").replace(Regex("[^a-zA-Z0-9_-]"), "").take(11)
                if (videoId.length != 11) return@runCatching null
                val title = obj.optString("title").trim().ifBlank { "YouTube Video" }.take(160)
                val channelTitle = obj.optString("channelTitle").trim().take(100)
                val thumbnailUrl = obj.optString("thumbnailUrl").trim().take(512)
                val startedByUid = obj.optString("startedByUid").trim().ifBlank { expectedHostUid }
                val isPlaying = obj.optBoolean("isPlaying", true)
                val startedAtMs = obj.optLong("startedAtMs", 0L).coerceAtLeast(0L)
                val positionMs = obj.optLong("positionMs", 0L).coerceIn(0L, 86_400_000L)
                val updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis()).coerceAtLeast(0L)
                DecodedYouTubeSyncPacket(
                    state = LiveRoomYouTubeState(
                        videoId = videoId,
                        title = title,
                        channelTitle = channelTitle,
                        thumbnailUrl = thumbnailUrl,
                        startedByUid = startedByUid,
                        isPlaying = isPlaying,
                        startedAtMs = startedAtMs,
                        positionMs = positionMs,
                        updatedAtMs = updatedAtMs
                    )
                )
            }.getOrNull()
        }

        fun encodeSeatReactionPayload(reaction: LiveSeatReaction): ByteArray {
            return JSONObject().apply {
                put("uid", reaction.uid)
                put("roomId", reaction.roomId)
                put("seatIndex", reaction.seatIndex)
                put("emojiId", reaction.emojiId)
                put("displayName", reaction.displayName.take(60))
                put("nonce", reaction.nonce)
            }.toString().toByteArray(Charsets.UTF_8)
        }

        fun decodeSeatReactionPayload(
            bytes: ByteArray,
            expectedRoomId: String,
            senderIdentity: String?,
            receivedAtMs: Long = System.currentTimeMillis()
        ): LiveSeatReaction? {
            if (expectedRoomId.isBlank() || bytes.isEmpty()) return null
            return runCatching {
                val obj = JSONObject(String(bytes, Charsets.UTF_8))
                val roomId = obj.optString("roomId").trim()
                if (roomId != expectedRoomId) return@runCatching null

                val payloadUid = obj.optString("uid").trim()
                val authUid = senderIdentity?.trim().orEmpty()
                if (authUid.isNotEmpty() && payloadUid.isNotEmpty() && authUid != payloadUid) {
                    return@runCatching null
                }
                val resolvedUid = authUid.ifBlank { payloadUid }
                if (resolvedUid.isBlank()) return@runCatching null

                val emojiId = obj.optString("emojiId").trim()
                if (emojiId.isBlank()) return@runCatching null

                val seatIndex = obj.optInt("seatIndex", Int.MIN_VALUE)
                if (seatIndex !in -1..11) return@runCatching null

                val nonce = obj.optLong("nonce", 0L)
                if (nonce <= 0L) return@runCatching null

                val displayName = obj.optString("displayName")
                    .trim()
                    .ifBlank { "Member" }
                    .take(60)

                val clampedMs = receivedAtMs.coerceAtLeast(0L)
                val updatedAt = Timestamp(
                    clampedMs / 1000L,
                    ((clampedMs % 1000L) * 1_000_000L).toInt()
                )

                LiveSeatReaction(
                    uid = resolvedUid,
                    roomId = roomId,
                    seatIndex = seatIndex,
                    emojiId = emojiId,
                    displayName = displayName,
                    nonce = nonce,
                    updatedAt = updatedAt
                )
            }.getOrNull()
        }

        fun mergeSeatReaction(
            current: List<LiveSeatReaction>,
            incoming: LiveSeatReaction
        ): List<LiveSeatReaction> {
            val existingForUser = current.firstOrNull {
                it.roomId == incoming.roomId && it.uid == incoming.uid
            }
            if (existingForUser != null && existingForUser.nonce > incoming.nonce) {
                return current
            }
            return current.filterNot {
                it.roomId == incoming.roomId && it.uid == incoming.uid
            } + incoming
        }

        fun mergeSeatReactionLists(
            roomId: String,
            localReactions: List<LiveSeatReaction>,
            remoteReactions: List<LiveSeatReaction>
        ): List<LiveSeatReaction> {
            if (roomId.isBlank()) return emptyList()
            val byUid = linkedMapOf<String, LiveSeatReaction>()
            (remoteReactions + localReactions).forEach { reaction ->
                if (reaction.roomId == roomId && reaction.uid.isNotBlank() && reaction.emojiId.isNotBlank()) {
                    val prev = byUid[reaction.uid]
                    if (prev == null || reaction.nonce >= prev.nonce) {
                        byUid[reaction.uid] = reaction
                    }
                }
            }
            return byUid.values.toList()
        }

        fun encodeMediaStatePayload(state: LiveParticipantMediaState): ByteArray {
            return JSONObject().apply {
                put("uid", state.uid)
                put("roomId", state.roomId)
                put("seatIndex", state.seatIndex)
                put("isCameraOn", state.isCameraOn)
                put("isMicOn", state.isMicOn)
                if (state.displayName.isNotBlank()) {
                    put("displayName", state.displayName.trim().take(60))
                }
                if (state.avatarUrl.startsWith("https://")) {
                    put("avatarUrl", state.avatarUrl.trim().take(512))
                }
                put("nonce", state.nonce)
                if (state.isHostOverride) {
                    put("isHostOverride", true)
                }
            }.toString().toByteArray(Charsets.UTF_8)
        }

        fun decodeMediaStatePayload(
            bytes: ByteArray,
            expectedRoomId: String,
            senderIdentity: String?,
            expectedHostUid: String? = null,
            receivedAtMs: Long = System.currentTimeMillis()
        ): LiveParticipantMediaState? {
            if (expectedRoomId.isBlank() || bytes.isEmpty()) return null
            return runCatching {
                val obj = JSONObject(String(bytes, Charsets.UTF_8))
                val roomId = obj.optString("roomId").trim()
                if (roomId != expectedRoomId) return@runCatching null

                val payloadUid = obj.optString("uid").trim()
                val authUid = senderIdentity?.trim().orEmpty()
                val hostUid = expectedHostUid?.trim().orEmpty()
                val isHostTargetingGuest = hostUid.isNotEmpty() &&
                    authUid == hostUid &&
                    payloadUid.isNotEmpty() &&
                    payloadUid != hostUid

                if (authUid.isNotEmpty() && payloadUid.isNotEmpty() && authUid != payloadUid && !isHostTargetingGuest) {
                    return@runCatching null
                }
                val resolvedUid = if (isHostTargetingGuest) payloadUid else authUid.ifBlank { payloadUid }
                if (resolvedUid.isBlank()) return@runCatching null

                val seatIndex = obj.optInt("seatIndex", Int.MIN_VALUE)
                if (seatIndex !in SEAT_INDEX_LEFT..11) return@runCatching null

                val nonce = obj.optLong("nonce", 0L)
                if (nonce <= 0L) return@runCatching null

                val rawAvatar = obj.optString("avatarUrl").trim()
                val safeAvatar = if (rawAvatar.startsWith("https://")) rawAvatar.take(512) else ""
                val isCameraOn = if (seatIndex == SEAT_INDEX_LEFT) false else obj.optBoolean("isCameraOn", false)
                val isMicOn = if (seatIndex == SEAT_INDEX_LEFT) false else obj.optBoolean("isMicOn", false)

                LiveParticipantMediaState(
                    uid = resolvedUid,
                    roomId = roomId,
                    seatIndex = seatIndex,
                    isCameraOn = isCameraOn,
                    isMicOn = isMicOn,
                    displayName = obj.optString("displayName").trim().take(60),
                    avatarUrl = safeAvatar,
                    nonce = nonce,
                    updatedAtMs = receivedAtMs.coerceAtLeast(0L),
                    isHostOverride = isHostTargetingGuest || (obj.optBoolean("isHostOverride", false) && authUid == hostUid && hostUid.isNotEmpty())
                )
            }.getOrNull()
        }

        fun mergeMediaState(
            current: Map<String, LiveParticipantMediaState>,
            incoming: LiveParticipantMediaState
        ): Map<String, LiveParticipantMediaState> {
            if (incoming.uid.isBlank() || incoming.roomId.isBlank()) return current
            val existing = current[incoming.uid]
            if (existing != null && existing.roomId == incoming.roomId && existing.nonce > incoming.nonce) {
                return current
            }
            if (incoming.seatIndex == SEAT_INDEX_LEFT) {
                return if (incoming.uid in current) current - incoming.uid else current
            }
            val merged = if (existing != null && existing.roomId == incoming.roomId) {
                incoming.copy(
                    displayName = incoming.displayName.ifBlank { existing.displayName },
                    avatarUrl = incoming.avatarUrl.ifBlank { existing.avatarUrl }
                )
            } else {
                incoming
            }
            return current + (incoming.uid to merged)
        }

        fun mergeMediaStateMaps(
            roomId: String,
            localStates: Map<String, LiveParticipantMediaState>,
            remoteStates: Map<String, LiveParticipantMediaState>
        ): Map<String, LiveParticipantMediaState> {
            if (roomId.isBlank()) return emptyMap()
            var acc = linkedMapOf<String, LiveParticipantMediaState>()
            remoteStates.values.forEach { st ->
                if (st.roomId == roomId && st.uid.isNotBlank() && st.seatIndex != SEAT_INDEX_LEFT) {
                    acc = LinkedHashMap(mergeMediaState(acc, st))
                }
            }
            localStates.values.forEach { st ->
                if (st.roomId == roomId && st.uid.isNotBlank()) {
                    acc = LinkedHashMap(mergeMediaState(acc, st))
                }
            }
            return acc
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

    private fun stopRtcStatsMonitor() {
        rtcStatsMonitorJob?.cancel()
        rtcStatsMonitorJob = null
        lastOutboundVideoStatsSample = null
        lowEncodedFpsStreak = 0
        CameraPipelineConfig.clearEncodedVideoStats()
    }

    /**
     * Polls WebRTC `PeerConnection.getStats()` via LiveKit `LocalVideoTrack.getRTCStats(...)`
     * every 1.5s while actively publishing camera video to record real outbound encoded FPS,
     * resolution, bitrate, and encoder quality-limitation reason. Automatically cancels and clears
     * telemetry whenever camera stops, role drops to viewer, or room disconnects.
     */
    private fun syncRtcStatsMonitor(lkRoom: Room?) {
        if (lkRoom == null ||
            room !== lkRoom ||
            _status.value != LiveKitStatus.CONNECTED ||
            !desiredCanPublish ||
            !desiredCameraEnabled
        ) {
            stopRtcStatsMonitor()
            return
        }
        if (rtcStatsMonitorJob?.isActive == true) return

        lastOutboundVideoStatsSample = null
        lowEncodedFpsStreak = 0
        rtcStatsMonitorJob = scope.launch {
            while (isActive &&
                room === lkRoom &&
                _status.value == LiveKitStatus.CONNECTED &&
                desiredCanPublish &&
                desiredCameraEnabled
            ) {
                val localTrack = lkRoom.localParticipant
                    .getTrackPublication(Track.Source.CAMERA)
                    ?.takeIf { !it.muted }
                    ?.track as? LocalVideoTrack
                if (localTrack != null) {
                    val report = runCatching { queryLocalVideoRtcStats(localTrack) }.getOrNull()
                    if (report != null) {
                        val parsed = CameraPipelineConfig.extractOutboundVideoStats(
                            report = report,
                            previousSample = lastOutboundVideoStatsSample
                        )
                        if (parsed != null) {
                            lastOutboundVideoStatsSample = parsed.nextSample
                            CameraPipelineConfig.recordEncodedVideoStats(
                                encodedFps = parsed.encodedFps,
                                frameWidth = parsed.frameWidth,
                                frameHeight = parsed.frameHeight,
                                bitrateKbps = parsed.bitrateKbps,
                                qualityLimitationReason = parsed.qualityLimitationReason
                            )
                            maybeStepDownUnstable60Fps(lkRoom, localTrack, parsed)
                        }
                        CameraPipelineConfig.extractLiveKitTransportStats(report)?.let { transport ->
                            connectionManager?.updateLiveKitQualityMetrics(
                                rttMs = transport.rttMs,
                                packetLossPercent = transport.packetLossPercent,
                                jitterMs = transport.jitterMs
                            )
                        }
                    }
                } else {
                    lastOutboundVideoStatsSample = null
                    lowEncodedFpsStreak = 0
                    CameraPipelineConfig.clearEncodedVideoStats()
                }
                delay(1_500L)
            }
            lastOutboundVideoStatsSample = null
            lowEncodedFpsStreak = 0
            CameraPipelineConfig.clearEncodedVideoStats()
        }
    }

    private suspend fun queryLocalVideoRtcStats(localTrack: LocalVideoTrack): RTCStatsReport? =
        withTimeoutOrNull(1_200L) {
            suspendCancellableCoroutine { cont ->
                try {
                    localTrack.getRTCStats { report ->
                        if (cont.isActive) {
                            cont.resume(report)
                        }
                    }
                } catch (_: Throwable) {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }

    private fun maybeStepDownUnstable60Fps(
        lkRoom: Room,
        localTrack: LocalVideoTrack,
        parsed: ParsedOutboundVideoStats
    ) {
        if (!activeVideoProfile.isHighFps60 || parsed.encodedFps <= 0) {
            lowEncodedFpsStreak = 0
            return
        }
        val limited = parsed.qualityLimitationReason.equals("cpu", ignoreCase = true) ||
            parsed.qualityLimitationReason.equals("bandwidth", ignoreCase = true)
        if (parsed.encodedFps < 42 && limited) {
            lowEncodedFpsStreak++
        } else {
            lowEncodedFpsStreak = 0
        }
        if (lowEncodedFpsStreak < 3) return
        val now = System.currentTimeMillis()
        if (now - lastQualityAdaptAtMs < CameraPipelineConfig.QUALITY_ADAPTATION_COOLDOWN_MS) return
        if (room !== lkRoom || _status.value != LiveKitStatus.CONNECTED) return

        val supportedRanges = CameraPipelineConfig.querySupportedFpsRanges(appContext, currentUseFrontCamera)
        val hw60 = CameraPipelineConfig.supportsHardware60Fps(supportedRanges)
        val fallbackProfile = CameraPipelineConfig.resolveVideoProfile(
            deviceTier = DevicePerformance.tier(appContext),
            networkState = networkStateProvider(),
            supportedFpsRanges = supportedRanges,
            allow60Fps = false
        )
        lowEncodedFpsStreak = 0
        lastQualityAdaptAtMs = now
        activeVideoProfile = fallbackProfile
        CameraPipelineConfig.recordActiveProfile(
            profile = fallbackProfile,
            hardware60FpsSupported = hw60,
            nowMs = now
        )
        runCatching {
            localTrack.restartTrack(
                options = LocalVideoTrackOptions(
                    position = if (currentUseFrontCamera) CameraPosition.FRONT else CameraPosition.BACK,
                    captureParams = VideoCaptureParameter(
                        width = fallbackProfile.captureWidth,
                        height = fallbackProfile.captureHeight,
                        maxFps = fallbackProfile.targetFps,
                        adaptOutputToDimensions = fallbackProfile.adaptOutputToDimensions
                    )
                )
            )
        }.onFailure { err ->
            Log.w("HirayaLiveKit", "60fps->30fps RTCStats step-down skipped: ${err.localizedMessage}")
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
        val micNeedsUpdate = lastAppliedMic != effectiveMic || (effectiveMic && !isMicCurrentlyPublished)

        val currentCamPub = lkRoom.localParticipant.getTrackPublication(Track.Source.CAMERA)
        val isCamCurrentlyPublished = currentCamPub != null && !currentCamPub.muted && currentCamPub.track is VideoTrack
        val camNeedsUpdate = lastAppliedCam != effectiveCam || (effectiveCam && !isCamCurrentlyPublished)

        if (!micNeedsUpdate && !camNeedsUpdate) {
            return
        }

        if (micNeedsUpdate && effectiveMic && camNeedsUpdate && effectiveCam) {
            // Priority 1: initiate microphone first, then overlap camera capture after the brief
            // 35 ms Camera2 handoff yield so Go Live doesn't stall waiting on sequential mic SDP.
            val activeRoomKey = currentRoomId.orEmpty()
            if (activeRoomKey.isNotBlank()) {
                PerformanceMetricTracker.beginSpan("livekit_local_cam_$activeRoomKey")
            }
            coroutineScope {
                val micDeferred = async {
                    val applied = runCatching {
                        lkRoom.localParticipant.setMicrophoneEnabled(true)
                    }.getOrElse {
                        Log.w("HirayaLiveKit", "Unable to sync microphone state", it)
                        false
                    }
                    lastAppliedMic = if (applied) true else null
                    updateVoiceState(resolveLocalVoiceState(lkRoom))
                }
                val camDeferred = async {
                    val justStartedAcquiring = !_isAcquiringLocalCamera.value
                    _isAcquiringLocalCamera.value = true
                    if (justStartedAcquiring) {
                        delay(35L)
                        if (room !== lkRoom || _status.value != LiveKitStatus.CONNECTED) {
                            _isAcquiringLocalCamera.value = false
                            return@async
                        }
                    }
                    val applied = runCatching {
                        lkRoom.localParticipant.setCameraEnabled(true)
                    }.getOrElse {
                        Log.w("HirayaLiveKit", "Unable to sync camera state", it)
                        false
                    }
                    lastAppliedCam = if (applied) true else null
                    runCatching { refreshVideoTracks() }
                }
                micDeferred.await()
                camDeferred.await()
            }
        } else {
            // Priority 1: sync microphone/audio first so voice starts without waiting for camera capture
            if (micNeedsUpdate) {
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
                updateVoiceState(resolveLocalVoiceState(lkRoom))
            }

            if (camNeedsUpdate) {
                if (effectiveCam) {
                    val activeRoomKey = currentRoomId.orEmpty()
                    if (activeRoomKey.isNotBlank()) {
                        PerformanceMetricTracker.beginSpan("livekit_local_cam_$activeRoomKey")
                    }
                    val justStartedAcquiring = !_isAcquiringLocalCamera.value
                    _isAcquiringLocalCamera.value = true
                    if (justStartedAcquiring) {
                        // Brief handoff yield so Compose's local CameraX preview releases Camera2 cleanly before WebRTC opens it
                        delay(35L)
                        if (room !== lkRoom || _status.value != LiveKitStatus.CONNECTED) {
                            _isAcquiringLocalCamera.value = false
                            return
                        }
                    }
                } else {
                    _isAcquiringLocalCamera.value = false
                }
                val applied = runCatching {
                    lkRoom.localParticipant.setCameraEnabled(effectiveCam)
                }.getOrElse {
                    Log.w("HirayaLiveKit", "Unable to sync camera state", it)
                    false
                }
                lastAppliedCam = if (!effectiveCam || applied) effectiveCam else null
                runCatching { refreshVideoTracks() }
            } else if (!effectiveCam && _isAcquiringLocalCamera.value) {
                _isAcquiringLocalCamera.value = false
            }
        }

        val activeId = currentRoomId
        if (!activeId.isNullOrBlank() && canPublish) {
            buildCurrentLocalMediaState(activeId)?.let { syncedState ->
                val prev = localPublishedMediaState
                if (prev == null ||
                    prev.roomId != syncedState.roomId ||
                    prev.isCameraOn != syncedState.isCameraOn ||
                    prev.isMicOn != syncedState.isMicOn ||
                    prev.seatIndex != syncedState.seatIndex
                ) {
                    localPublishedMediaState = syncedState
                    _mediaStatesByUid.value = mergeMediaState(_mediaStatesByUid.value, syncedState)
                    scope.launch {
                        lkRoom.localParticipant.publishData(
                            data = encodeMediaStatePayload(syncedState),
                            reliability = DataPublishReliability.RELIABLE,
                            topic = MEDIA_STATE_TOPIC
                        )
                    }
                }
            }
        }

        val micPubAfter = lkRoom.localParticipant.getTrackPublication(Track.Source.MICROPHONE)
        val camPubAfter = lkRoom.localParticipant.getTrackPublication(Track.Source.CAMERA)
        val micPending = effectiveMic && (micPubAfter == null || micPubAfter.muted || micPubAfter.track == null)
        val camPending = effectiveCam && (camPubAfter == null || camPubAfter.muted || camPubAfter.track !is VideoTrack)
        if (micPending || camPending) {
            scheduleMediaEnsure(lkRoom)
        } else {
            mediaEnsureJob?.cancel()
            mediaEnsureJob = null
        }
        syncRtcStatsMonitor(lkRoom)
    }

    private fun scheduleMediaEnsure(lkRoom: Room) {
        mediaEnsureJob?.cancel()
        val needMic = desiredCanPublish && desiredMicEnabled
        val needCam = desiredCanPublish && desiredCameraEnabled
        if (!needMic && !needCam) return

        mediaEnsureJob = scope.launch {
            val delays = longArrayOf(90L, 190L, 360L, 700L, 1200L)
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
                updateVoiceState(resolveLocalVoiceState(lkRoom))
                syncRtcStatsMonitor(lkRoom)
                if (!anyPending) break
            }
        }
    }

    private fun resolveLocalVoiceState(lkRoom: Room): VoiceConnectionState {
        if (!desiredCanPublish) {
            return if (_subscribedAudioUids.value.isNotEmpty()) VoiceConnectionState.ACTIVE else VoiceConnectionState.IDLE
        }
        if (!desiredMicEnabled) return VoiceConnectionState.MUTED
        val micPub = lkRoom.localParticipant.getTrackPublication(Track.Source.MICROPHONE)
        return if (micPub != null && !micPub.muted && micPub.track != null) {
            VoiceConnectionState.ACTIVE
        } else {
            VoiceConnectionState.INITIALIZING
        }
    }

    /**
     * Dynamically adapts outgoing video resolution & FPS (24 / 30 / 60 FPS) when real network
     * conditions shift, guarded by a 6-second cooldown to prevent oscillation. Never interrupts
     * the active microphone/audio track.
     */
    fun adaptVideoQualityForNetwork(networkState: NetworkAppState) {
        val lkRoom = room ?: return
        if (_status.value != LiveKitStatus.CONNECTED) return
        if (!desiredCanPublish || !desiredCameraEnabled) return
        if (!networkState.canExecuteOnlineAction) return

        val now = System.currentTimeMillis()
        if (now - lastQualityAdaptAtMs < CameraPipelineConfig.QUALITY_ADAPTATION_COOLDOWN_MS) return

        val localTrack = lkRoom.localParticipant
            .getTrackPublication(Track.Source.CAMERA)
            ?.takeIf { !it.muted }
            ?.track as? LocalVideoTrack ?: return

        val deviceTier = DevicePerformance.tier(appContext)
        val supportedRanges = CameraPipelineConfig.querySupportedFpsRanges(appContext, currentUseFrontCamera)
        val hw60 = CameraPipelineConfig.supportsHardware60Fps(supportedRanges)
        val nextProfile = CameraPipelineConfig.resolveVideoProfile(
            deviceTier = deviceTier,
            networkState = networkState,
            supportedFpsRanges = supportedRanges,
            allow60Fps = true
        )
        val cur = activeVideoProfile
        if (cur.captureWidth == nextProfile.captureWidth &&
            cur.captureHeight == nextProfile.captureHeight &&
            cur.targetFps == nextProfile.targetFps
        ) {
            return
        }

        lastQualityAdaptAtMs = now
        activeVideoProfile = nextProfile
        CameraPipelineConfig.recordActiveProfile(
            profile = nextProfile,
            hardware60FpsSupported = hw60,
            nowMs = now
        )
        runCatching {
            localTrack.restartTrack(
                options = LocalVideoTrackOptions(
                    position = if (currentUseFrontCamera) CameraPosition.FRONT else CameraPosition.BACK,
                    captureParams = VideoCaptureParameter(
                        width = nextProfile.captureWidth,
                        height = nextProfile.captureHeight,
                        maxFps = nextProfile.targetFps,
                        adaptOutputToDimensions = nextProfile.adaptOutputToDimensions
                    )
                )
            )
        }.onFailure { err ->
            Log.w("HirayaLiveKit", "Adaptive video profile switch skipped: ${err.localizedMessage}")
        }
    }

    /**
     * Single-flight exponential backoff reconnection (1s -> 2s -> 4s -> 8s) triggered only on
     * unexpected LiveKit disconnects while verified internet connectivity is present.
     */
    private fun scheduleAutoReconnect(roomId: String, hostUid: String, localUid: String) {
        if (roomId.isBlank() || autoReconnectJob?.isActive == true) return
        if (reconnectAttemptCount >= MAX_AUTO_RECONNECT_ATTEMPTS) return
        val net = networkStateProvider()
        if (!net.canExecuteOnlineAction) return

        val nextAttempt = reconnectAttemptCount + 1
        reconnectAttemptCount = nextAttempt
        val waitMs = RealtimeConnectionManager.computeBackoffDelayMs(attempt = nextAttempt - 1)
        syncConnectionManager()

        autoReconnectJob = scope.launch {
            delay(waitMs)
            if (!isActive || currentRoomId != roomId || _status.value == LiveKitStatus.CONNECTED) {
                return@launch
            }
            if (!networkStateProvider().canExecuteOnlineAction) {
                return@launch
            }
            connectToRoom(
                roomId = roomId,
                hostUid = hostUid,
                localUid = localUid,
                canPublish = desiredCanPublish,
                cameraEnabled = desiredCameraEnabled,
                micEnabled = desiredMicEnabled,
                useFrontCamera = currentUseFrontCamera,
                forceRetry = true
            )
        }
    }

    fun switchCamera() {
        currentUseFrontCamera = !currentUseFrontCamera
        val lkRoom = room ?: return
        val localTrack = lkRoom.localParticipant
            .getTrackPublication(Track.Source.CAMERA)
            ?.track as? LocalVideoTrack
        runCatching { localTrack?.switchCamera() }
        val supportedRanges = CameraPipelineConfig.querySupportedFpsRanges(appContext, currentUseFrontCamera)
        val hw60 = CameraPipelineConfig.supportsHardware60Fps(supportedRanges)
        val lensProfile = CameraPipelineConfig.resolveVideoProfile(
            deviceTier = DevicePerformance.tier(appContext),
            networkState = networkStateProvider(),
            supportedFpsRanges = supportedRanges,
            allow60Fps = true
        )
        activeVideoProfile = lensProfile
        CameraPipelineConfig.recordActiveProfile(lensProfile, hw60)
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
            runCatching { renderer.setMirror(CameraPipelineConfig.SHOULD_MIRROR_LIVEKIT_LOCAL_VIDEO) }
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
        autoReconnectJob?.cancel()
        autoReconnectJob = null
        reconnectAttemptCount = 0
        swapCleanupJob?.cancel()
        swapCleanupJob = null
        swapFallbackTracks = emptyMap()
        mediaEnsureJob?.cancel()
        mediaEnsureJob = null
        stopRtcStatsMonitor()
        speakerMonitorJob?.cancel()
        speakerMonitorJob = null
        eventJob?.cancel()
        eventJob = null
        currentRoomId = null
        _activeRoomId.value = null
        currentHostUid = null
        currentLocalUid = null
        currentCanPublish = false
        currentRoomSeats = emptyList()
        subscriptionDeduplicator.resetForRoom(null)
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
        if (_subscribedAudioUids.value.isNotEmpty()) _subscribedAudioUids.value = emptySet()
        if (_activeCameraParticipantUids.value.isNotEmpty()) _activeCameraParticipantUids.value = emptySet()
        if (_firstFrameRenderedUids.value.isNotEmpty()) _firstFrameRenderedUids.value = emptySet()
        if (_seatReactions.value.isNotEmpty()) _seatReactions.value = emptyList()
        if (_mediaStatesByUid.value.isNotEmpty()) _mediaStatesByUid.value = emptyMap()
        if (_isAcquiringLocalCamera.value) _isAcquiringLocalCamera.value = false
        if (_youtubeStateByRoom.value.isNotEmpty()) _youtubeStateByRoom.value = emptyMap()
        if (cancelInFlight) {
            CameraFrameSnapshotCache.clearAll()
        } else {
            CameraFrameSnapshotCache.clearRemote()
        }
        hostedYouTubeState = null
        hasExplicitHostedYouTubeUpdate = false
        localPublishedMediaState = null
        activeVideoProfile = CameraPipelineConfig.DEFAULT_PROFILE_720P30
        lastQualityAdaptAtMs = 0L
        CameraPipelineConfig.clearRenderedFps()
        if (cancelInFlight) {
            updateJoinStage(null, LiveRoomJoinStage.IDLE)
        }
        _voiceState.value = VoiceConnectionState.IDLE
        setStatusAndNotify(LiveKitStatus.IDLE, null)
    }

    /**
     * Enforces audio-first, active-camera-next remote track subscription without issuing
     * duplicate subscription requests for already-subscribed or in-flight track SIDs.
     */
    private fun prioritizeRemoteSubscriptions(lkRoom: Room) {
        val roomId = currentRoomId ?: return
        val pubBySid = HashMap<String, RemoteTrackPublication>()
        val candidates = ArrayList<ParticipantMediaCandidate>()
        lkRoom.remoteParticipants.values.forEach { participant ->
            val uid = participant.identity?.value ?: return@forEach
            val audioPub = participant.getTrackPublication(Track.Source.MICROPHONE) as? RemoteTrackPublication
            if (audioPub != null && audioPub.sid.isNotBlank()) {
                pubBySid[audioPub.sid] = audioPub
                candidates.add(
                    ParticipantMediaCandidate(
                        uid = uid,
                        trackSid = audioPub.sid,
                        kind = MediaSubscriptionKind.AUDIO,
                        isMuted = audioPub.muted,
                        isSubscribed = audioPub.subscribed
                    )
                )
            }
            val camPub = participant.getTrackPublication(Track.Source.CAMERA) as? RemoteTrackPublication
            if (camPub != null && camPub.sid.isNotBlank()) {
                pubBySid[camPub.sid] = camPub
                candidates.add(
                    ParticipantMediaCandidate(
                        uid = uid,
                        trackSid = camPub.sid,
                        kind = MediaSubscriptionKind.VIDEO,
                        isMuted = camPub.muted,
                        isSubscribed = camPub.subscribed
                    )
                )
            }
        }
        val ordered = LiveRoomStageCoordinator.prioritizeRemoteSubscriptions(
            candidates = candidates,
            hostUid = currentHostUid,
            seats = currentRoomSeats,
            activeSpeakerUids = _activeSpeakerUids.value
        )
        ordered.forEach { candidate ->
            if (subscriptionDeduplicator.shouldSubscribe(roomId, candidate.trackSid, candidate.isSubscribed)) {
                runCatching { pubBySid[candidate.trackSid]?.setSubscribed(true) }
                    .onFailure { subscriptionDeduplicator.markUnsubscribed(candidate.trackSid) }
            }
        }
    }

    private fun refreshVideoTracks() {
        val lkRoom = room ?: return
        val tracks = linkedMapOf<String, VideoTrack>()
        val mutedAudio = linkedSetOf<String>()
        val subscribedAudio = linkedSetOf<String>()
        val activeCameras = linkedSetOf<String>()

        val localId = lkRoom.localParticipant.identity?.value ?: currentLocalUid
        val localCamPub = lkRoom.localParticipant.getTrackPublication(Track.Source.CAMERA)
        val localCam = if (localCamPub != null && !localCamPub.muted) {
            localCamPub.track as? VideoTrack
        } else {
            null
        }
        if (!localId.isNullOrBlank() && localCam != null) {
            tracks[localId] = localCam
            activeCameras.add(localId)
        }
        val localMicPub = lkRoom.localParticipant.getTrackPublication(Track.Source.MICROPHONE)
        if (!localId.isNullOrBlank() && localMicPub != null && !localMicPub.muted && localMicPub.track != null) {
            subscribedAudio.add(localId)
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
                if (remoteCamPub != null && !remoteCamPub.muted) {
                    activeCameras.add(id)
                }
                if (remoteCam != null) {
                    tracks[id] = remoteCam
                } else if (remoteCamPub == null && swapFallbackTracks.containsKey(id)) {
                    swapFallbackTracks[id]?.let { retained -> tracks[id] = retained }
                } else if (remoteCamPub?.muted == true && swapFallbackTracks.containsKey(id)) {
                    swapFallbackTracks = swapFallbackTracks - id
                }
            }
            val audioPub = participant.getTrackPublication(Track.Source.MICROPHONE)
            if (!id.isNullOrBlank()) {
                if (audioPub == null || audioPub.muted) {
                    mutedAudio.add(id)
                } else if (audioPub.track != null || (audioPub as? RemoteTrackPublication)?.subscribed == true) {
                    subscribedAudio.add(id)
                }
            }
        }

        if (swapFallbackTracks.isNotEmpty()) {
            val connectedRemoteIds = lkRoom.remoteParticipants.values
                .mapNotNull { it.identity?.value }
                .toSet()
            swapFallbackTracks.forEach { (uid, fallbackTrack) ->
                if (uid != localId && uid !in tracks && uid !in connectedRemoteIds) {
                    tracks[uid] = fallbackTrack
                    activeCameras.add(uid)
                }
            }
        }

        val prioritizedTracks = LiveRoomStageCoordinator.prioritizeVideoTracks(
            rawTracks = tracks,
            hostUid = currentHostUid,
            seats = currentRoomSeats,
            activeSpeakerUids = _activeSpeakerUids.value
        )
        if (_videoTracksByUid.value != prioritizedTracks) {
            _videoTracksByUid.value = prioritizedTracks
        }
        val prunedFirstFrames = _firstFrameRenderedUids.value.filterTo(LinkedHashSet()) { it in prioritizedTracks }
        if (_firstFrameRenderedUids.value != prunedFirstFrames) {
            _firstFrameRenderedUids.value = prunedFirstFrames
        }
        if (_subscribedAudioUids.value != subscribedAudio) {
            _subscribedAudioUids.value = subscribedAudio
            if (_status.value == LiveKitStatus.CONNECTED) {
                updateVoiceState(resolveLocalVoiceState(lkRoom))
            }
        }
        if (_activeCameraParticipantUids.value != activeCameras) {
            _activeCameraParticipantUids.value = activeCameras
        }
        CameraPipelineConfig.pruneRenderedFps(
            activeUids = prioritizedTracks.keys + if (localCam != null) setOf(CameraFrameSnapshotCache.LOCAL_KEY) else emptySet()
        )
        if (_remoteMutedAudioUids.value != mutedAudio) {
            _remoteMutedAudioUids.value = mutedAudio
            val filtered = _activeSpeakerUids.value.filterNot { it in mutedAudio }.toSet()
            if (_activeSpeakerUids.value != filtered) {
                _activeSpeakerUids.value = filtered
            }
        }
    }
}
