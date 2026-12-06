package com.example.core

import com.example.data.model.HostInitialLiveMedia
import com.example.data.model.LiveParticipantMediaState
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomMessage
import com.example.data.model.LiveRoomSeat
import com.example.data.model.LiveRoomViewer
import com.example.data.model.LiveSeatReaction
import com.example.data.model.LiveSeatRequest
import java.util.concurrent.atomic.AtomicLong

data class InitialLiveKitJoinPolicy(
    val canPublish: Boolean,
    val cameraEnabled: Boolean,
    val micEnabled: Boolean,
    val useFrontCamera: Boolean
)

/**
 * Six explicit, real-time stages for entering a Live Room (plus IDLE / FAILED), driven strictly
 * by actual token, socket, voice, and participant synchronization callbacks — never fake timers.
 */
enum class LiveRoomJoinStage(val stepNumber: Int, val label: String) {
    IDLE(0, ""),
    PREPARING_ROOM(1, "Preparing room information..."),
    CONNECTING_SERVER(2, "Connecting to Live server..."),
    JOINING_ROOM(3, "Joining the room..."),
    INITIALIZING_VOICE(4, "Initializing voice connection..."),
    SYNCHRONIZING_PARTICIPANTS(5, "Synchronizing participants..."),
    CONNECTED(6, "Connected"),
    FAILED(0, "Connection failed");

    val isInProgress: Boolean
        get() = stepNumber in 1..5
}

data class LiveRoomJoinProgress(
    val roomId: String? = null,
    val stage: LiveRoomJoinStage = LiveRoomJoinStage.IDLE,
    val detail: String = "",
    val startedAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
    val attempt: Int = 0
)

/**
 * Explicit priority-ordered rendering phases for entering a Live Room:
 * 1. [SHELL_AND_MEDIA] — Immediate room shell, LiveKit connect/restore, audio priority.
 * 2. [ACTIVE_CAMERAS] — Attach/display already-active camera streams independently as frames arrive.
 * 3. [COMPLETE_SEAT_GRID] — Progressively populate remaining seat grid slots & async metadata.
 * 4. [SECONDARY_UI] — Chat history stream, gifts, banners, supporter leaderboard, effects & warmers.
 */
enum class LiveRoomRenderPhase(val order: Int) {
    SHELL_AND_MEDIA(1),
    ACTIVE_CAMERAS(2),
    COMPLETE_SEAT_GRID(3),
    SECONDARY_UI(4);

    fun isAtLeast(target: LiveRoomRenderPhase): Boolean = order >= target.order
}

data class ProgressiveRenderBudget(
    val seatGridDelayMs: Long,
    val secondaryUiMaxDelayMs: Long,
    val youtubePrewarmDelayMs: Long,
    val coldLoadingCoverMaxMs: Long = 260L,
    val wallpaperFadeDelayMs: Long = 90L
)

enum class MediaSubscriptionKind {
    AUDIO,
    VIDEO
}

data class ParticipantMediaCandidate(
    val uid: String,
    val trackSid: String,
    val kind: MediaSubscriptionKind,
    val isMuted: Boolean,
    val isSubscribed: Boolean
)

/**
 * Room-scoped subscription deduplicator preventing redundant [setSubscribed(true)] calls
 * across overlapping LiveKit events (e.g. connect + TrackPublished + Reconnected).
 */
class TrackSubscriptionDeduplicator {
    private var activeRoomId: String? = null
    private val trackedSids = LinkedHashSet<String>()

    @Synchronized
    fun resetForRoom(roomId: String?) {
        activeRoomId = roomId?.takeIf { it.isNotBlank() }
        trackedSids.clear()
    }

    @Synchronized
    fun markRoomReconnected(roomId: String) {
        if (activeRoomId == roomId) {
            trackedSids.clear()
        } else {
            resetForRoom(roomId)
        }
    }

    @Synchronized
    fun shouldSubscribe(roomId: String, trackSid: String, alreadySubscribed: Boolean): Boolean {
        if (roomId.isBlank() || trackSid.isBlank()) return false
        if (activeRoomId != roomId) return false
        if (alreadySubscribed) {
            trackedSids.add(trackSid)
            return false
        }
        return trackedSids.add(trackSid)
    }

    @Synchronized
    fun markUnsubscribed(trackSid: String) {
        if (trackSid.isNotBlank()) {
            trackedSids.remove(trackSid)
        }
    }

    @Synchronized
    fun trackedCount(): Int = trackedSids.size

    @Synchronized
    fun currentRoomId(): String? = activeRoomId
}

/**
 * Monotonic generation tracker that ensures superseded LiveKit connect attempts
 * (e.g. rapid room switches or disconnects while a token/socket handshake is in flight)
 * abort cleanly before mutating active room state or leaking native WebRTC connections.
 */
class LiveKitAttemptTracker {
    private val sequence = AtomicLong(0L)

    fun beginAttempt(): Long = sequence.incrementAndGet()

    fun cancelAll(): Long = sequence.incrementAndGet()

    fun isCurrent(attemptId: Long): Boolean = attemptId > 0L && sequence.get() == attemptId

    fun currentGeneration(): Long = sequence.get()
}

object LiveRoomStageCoordinator {
    fun renderBudgetFor(tier: DeviceTier, isVoiceOnly: Boolean): ProgressiveRenderBudget =
        renderBudgetFor(tier = tier, isVoiceOnly = isVoiceOnly, isWarmReentry = false)

    /**
     * Device-tier adaptive progressive pacing supporting both cold room entry (camera first over
     * clean base gradient, then toolbar/viewer slots + wallpaper + seat grid, then chat/host header)
     * and warm re-entry (skips cold Loading veil and surfaces cached seats sooner).
     */
    fun renderBudgetFor(
        tier: DeviceTier,
        isVoiceOnly: Boolean,
        isWarmReentry: Boolean
    ): ProgressiveRenderBudget = renderBudgetFor(
        tier = tier,
        isVoiceOnly = isVoiceOnly,
        isWarmReentry = isWarmReentry,
        isFastNetwork = false
    )

    /**
     * Adaptive progressive rendering pacing:
     * - When [isFastNetwork] is true, eliminates artificial UI stagger delays so Live Room UI,
     *   seat grid, wallpaper, and chat render immediately right after Frame 1 with zero pause
     *   (keeping only background WebView prewarm deferred).
     * - Otherwise uses device-tier pacing that keeps active audio & camera first over slower links.
     */
    fun renderBudgetFor(
        tier: DeviceTier,
        isVoiceOnly: Boolean,
        isWarmReentry: Boolean,
        isFastNetwork: Boolean
    ): ProgressiveRenderBudget {
        if (isFastNetwork) {
            val prewarmDelay = when (tier) {
                DeviceTier.HIGH -> 1_400L
                DeviceTier.MID -> 1_800L
                DeviceTier.LOW -> 2_400L
            }
            return ProgressiveRenderBudget(
                seatGridDelayMs = 0L,
                secondaryUiMaxDelayMs = 0L,
                youtubePrewarmDelayMs = prewarmDelay,
                coldLoadingCoverMaxMs = 0L,
                wallpaperFadeDelayMs = 0L
            )
        }
        if (isWarmReentry) {
            return when (tier) {
                DeviceTier.HIGH -> ProgressiveRenderBudget(
                    seatGridDelayMs = 65L,
                    secondaryUiMaxDelayMs = if (isVoiceOnly) 85L else 115L,
                    youtubePrewarmDelayMs = 1_400L,
                    coldLoadingCoverMaxMs = 0L,
                    wallpaperFadeDelayMs = 60L
                )
                DeviceTier.MID -> ProgressiveRenderBudget(
                    seatGridDelayMs = 85L,
                    secondaryUiMaxDelayMs = if (isVoiceOnly) 105L else 145L,
                    youtubePrewarmDelayMs = 1_800L,
                    coldLoadingCoverMaxMs = 0L,
                    wallpaperFadeDelayMs = 75L
                )
                DeviceTier.LOW -> ProgressiveRenderBudget(
                    seatGridDelayMs = 110L,
                    secondaryUiMaxDelayMs = if (isVoiceOnly) 130L else 180L,
                    youtubePrewarmDelayMs = 2_400L,
                    coldLoadingCoverMaxMs = 0L,
                    wallpaperFadeDelayMs = 95L
                )
            }
        }
        return when (tier) {
            DeviceTier.HIGH -> ProgressiveRenderBudget(
                seatGridDelayMs = 120L,
                secondaryUiMaxDelayMs = if (isVoiceOnly) 130L else 185L,
                youtubePrewarmDelayMs = 1_600L,
                coldLoadingCoverMaxMs = 220L,
                wallpaperFadeDelayMs = 80L
            )
            DeviceTier.MID -> ProgressiveRenderBudget(
                seatGridDelayMs = 150L,
                secondaryUiMaxDelayMs = if (isVoiceOnly) 160L else 220L,
                youtubePrewarmDelayMs = 2_000L,
                coldLoadingCoverMaxMs = 260L,
                wallpaperFadeDelayMs = 100L
            )
            DeviceTier.LOW -> ProgressiveRenderBudget(
                seatGridDelayMs = 185L,
                secondaryUiMaxDelayMs = if (isVoiceOnly) 195L else 265L,
                youtubePrewarmDelayMs = 2_800L,
                coldLoadingCoverMaxMs = 310L,
                wallpaperFadeDelayMs = 120L
            )
        }
    }

    /**
     * Pure connection-driven blurred loading veil policy for Live Room entry, vertical room
     * swipes, and mid-stream reconnects:
     * - Strong/fast internet that connects before the grace window elapses: returns false (zero
     *   loading screen flash — goes straight into the live stream).
     * - Weak/offline internet (0–1 bar) or slow/congested link still connecting past the grace
     *   window: returns true and STAYS true until LiveKit connects (and for video rooms, delivers
     *   a track/first frame or settles that the host's camera is off).
     * - Hosts and local Debug Guest / unconfigured local preview sessions never block on loading.
     */
    fun shouldShowNetworkLoadingCover(
        isHost: Boolean,
        isVoiceOnly: Boolean,
        isLocalGuestSession: Boolean,
        liveKitStatus: LiveKitStatus,
        isConnectedToCurrentRoom: Boolean,
        signalInfo: NetworkSignalInfo,
        hasAnyVideoTrack: Boolean,
        hasFirstCameraFrame: Boolean,
        graceWindowElapsed: Boolean,
        hostCameraOffSettled: Boolean,
        hostExplicitlyCameraOff: Boolean = false
    ): Boolean {
        if (isHost || isLocalGuestSession) return false

        // Completely offline viewer on a real account must see the blurred reconnect cover,
        // even if the LiveKit token request fell back to FALLBACK_LOCAL due to no network.
        if (signalInfo.isOffline) return true

        // Local-preview fallback (e.g. LiveKit backend unconfigured) or unstarted IDLE state
        // on an online device does not wait on a remote WebRTC handshake.
        if (liveKitStatus == LiveKitStatus.FALLBACK_LOCAL || liveKitStatus == LiveKitStatus.IDLE) {
            return false
        }

        if (liveKitStatus == LiveKitStatus.CONNECTED && isConnectedToCurrentRoom) {
            if (isVoiceOnly) return false
            if (hasFirstCameraFrame || hasAnyVideoTrack || hostCameraOffSettled || hostExplicitlyCameraOff) return false
            return signalInfo.isUnstable || graceWindowElapsed
        }

        // Still CONNECTING, switching rooms (!isConnectedToCurrentRoom), or in ERROR/reconnecting.
        return signalInfo.isUnstable || graceWindowElapsed
    }

    /**
     * Settle window after LiveKit reports CONNECTED with zero remote video tracks before concluding
     * the host intentionally turned their camera off and dismissing the blurred cover.
     */
    fun hostCameraOffSettleMs(signalInfo: NetworkSignalInfo): Long =
        if (signalInfo.isUnstable) 1_600L else 900L

    fun isWallpaperReadyForPhase(
        phase: LiveRoomRenderPhase,
        isFreshHostBroadcast: Boolean,
        countdownStep: Int
    ): Boolean {
        if (isFreshHostBroadcast && countdownStep >= 3) return false
        return phase.isAtLeast(LiveRoomRenderPhase.COMPLETE_SEAT_GRID)
    }

    fun isSeatSlotActiveForPhase(
        phase: LiveRoomRenderPhase,
        occupant: LiveRoomSeat?,
        hasActiveTrack: Boolean,
        isSpeaking: Boolean
    ): Boolean = when (phase) {
        LiveRoomRenderPhase.SHELL_AND_MEDIA -> hasActiveTrack
        LiveRoomRenderPhase.ACTIVE_CAMERAS -> occupant != null && (hasActiveTrack || occupant.isCameraOn || isSpeaking)
        LiveRoomRenderPhase.COMPLETE_SEAT_GRID,
        LiveRoomRenderPhase.SECONDARY_UI -> true
    }

    fun selectRoomsForSeatPrefetch(
        rooms: List<LiveRoom>,
        maxRooms: Int = 6
    ): List<String> {
        if (maxRooms <= 0) return emptyList()
        return rooms.asSequence()
            .filter { it.isActive && it.maxSeats > 0 && it.id.isNotBlank() }
            .map { it.id }
            .distinct()
            .take(maxRooms)
            .toList()
    }

    /**
     * Ensures UI rendering for [roomId] never displays stale seats from another room during
     * transitions, while immediately surfacing cached seats for [roomId] on Frame 1 before the
     * live Firestore listener delivers its initial snapshot.
     */
    fun resolveRoomScopedSeats(
        roomId: String,
        activeSeats: List<LiveRoomSeat>,
        cachedSeats: List<LiveRoomSeat>?
    ): List<LiveRoomSeat> {
        if (roomId.isBlank()) return emptyList()
        val roomCache = cachedSeats.orEmpty()
            .filter { it.roomId == roomId }
            .sortedBy { it.seatIndex }
        if (activeSeats.any { it.roomId != roomId }) {
            return roomCache
        }
        if (activeSeats.isNotEmpty()) {
            return activeSeats.sortedBy { it.seatIndex }
        }
        return roomCache
    }

    /**
     * Prevents stale video tracks from a previously opened LiveKit room from flashing inside
     * a newly opened room while the socket handshake switches rooms.
     */
    fun <T> resolveRoomScopedTracks(
        expectedRoomId: String,
        connectedRoomId: String?,
        rawTracks: Map<String, T>
    ): Map<String, T> {
        if (expectedRoomId.isBlank() || connectedRoomId.isNullOrBlank()) return emptyMap()
        if (connectedRoomId != expectedRoomId) return emptyMap()
        return rawTracks
    }

    fun resolveRoomScopedMessages(
        roomId: String,
        messages: List<LiveRoomMessage>
    ): List<LiveRoomMessage> {
        if (roomId.isBlank() || messages.isEmpty()) return emptyList()
        return if (messages.all { it.roomId.isBlank() || it.roomId == roomId }) {
            messages
        } else {
            messages.filter { it.roomId == roomId }
        }
    }

    fun resolveRoomScopedViewers(
        roomId: String,
        viewers: List<LiveRoomViewer>
    ): List<LiveRoomViewer> {
        if (roomId.isBlank() || viewers.isEmpty()) return emptyList()
        return if (viewers.all { it.roomId.isBlank() || it.roomId == roomId }) {
            viewers
        } else {
            viewers.filter { it.roomId == roomId }
        }
    }

    fun resolveRoomScopedSeatReactions(
        roomId: String,
        reactions: List<LiveSeatReaction>
    ): List<LiveSeatReaction> {
        if (roomId.isBlank() || reactions.isEmpty()) return emptyList()
        return if (reactions.all { it.roomId.isBlank() || it.roomId == roomId }) {
            reactions
        } else {
            reactions.filter { it.roomId == roomId }
        }
    }

    fun resolveRoomScopedSeatRequests(
        roomId: String,
        requests: List<LiveSeatRequest>
    ): List<LiveSeatRequest> {
        if (roomId.isBlank() || requests.isEmpty()) return emptyList()
        return if (requests.all { it.roomId.isBlank() || it.roomId == roomId }) {
            requests
        } else {
            requests.filter { it.roomId == roomId }
        }
    }

    fun resolveInitialJoinMediaPolicy(
        room: LiveRoom,
        localUid: String,
        cachedSeats: List<LiveRoomSeat>,
        initialHostMedia: HostInitialLiveMedia? = null
    ): InitialLiveKitJoinPolicy {
        if (localUid.isBlank()) {
            return InitialLiveKitJoinPolicy(
                canPublish = false,
                cameraEnabled = false,
                micEnabled = false,
                useFrontCamera = true
            )
        }
        if (room.hostUid == localUid) {
            return InitialLiveKitJoinPolicy(
                canPublish = true,
                cameraEnabled = !room.typeEnum.isVoiceOnly && (initialHostMedia?.cameraEnabled ?: true),
                micEnabled = initialHostMedia?.micEnabled ?: true,
                useFrontCamera = initialHostMedia?.useFrontCamera ?: true
            )
        }
        val existingSeat = cachedSeats.firstOrNull { it.roomId == room.id && it.uid == localUid }
        return if (existingSeat != null) {
            InitialLiveKitJoinPolicy(
                canPublish = true,
                cameraEnabled = !room.typeEnum.isVoiceOnly && existingSeat.isCameraOn,
                micEnabled = existingSeat.isMicOn,
                useFrontCamera = true
            )
        } else {
            InitialLiveKitJoinPolicy(
                canPublish = false,
                cameraEnabled = false,
                micEnabled = false,
                useFrontCamera = true
            )
        }
    }

    /**
     * Prioritizes already-active remote LiveKit camera tracks so an unmuted subscribed remote video
     * track renders immediately without waiting for seat-document media flags to catch up.
     */
    fun shouldRenderRemoteOrLocalGuestCamera(
        isVoiceOnly: Boolean,
        isLocalGuest: Boolean,
        localCameraEnabled: Boolean,
        seatCameraOn: Boolean,
        hasActiveTrack: Boolean
    ): Boolean {
        if (isVoiceOnly) return false
        return if (isLocalGuest) {
            localCameraEnabled
        } else {
            seatCameraOn || hasActiveTrack
        }
    }

    /**
     * Keeps the local CameraX preview active continuously during IDLE/CONNECTING handoff
     * (e.g. navigating from Live Setup Studio to Live Stage) as well as FALLBACK_LOCAL/ERROR,
     * then immediately releases CameraX as soon as LiveKit begins acquiring the hardware camera
     * or reports CONNECTED / delivers a live local WebRTC VideoTrack.
     */
    fun shouldShowLocalCameraBridge(
        isVoiceOnly: Boolean,
        isLocalPublisher: Boolean,
        localCameraEnabled: Boolean,
        hasCameraPermission: Boolean,
        hasLiveKitTrack: Boolean,
        isAcquiringLocalCamera: Boolean,
        liveKitStatus: LiveKitStatus
    ): Boolean {
        if (isVoiceOnly || !isLocalPublisher || !localCameraEnabled || !hasCameraPermission) return false
        if (hasLiveKitTrack || isAcquiringLocalCamera) return false
        return liveKitStatus == LiveKitStatus.IDLE ||
            liveKitStatus == LiveKitStatus.CONNECTING ||
            liveKitStatus == LiveKitStatus.FALLBACK_LOCAL ||
            liveKitStatus == LiveKitStatus.ERROR
    }

    /**
     * Resolves a seated guest's displayed mic ON/OFF state with LiveKit-first priority so toggles
     * and voice-wave animations react instantaneously without waiting on Firestore write round-trips.
     */
    fun resolveGuestMicEnabled(
        isLocalGuest: Boolean,
        localMicEnabled: Boolean,
        hasAudioPermission: Boolean,
        seatMicOn: Boolean,
        liveKitStatus: LiveKitStatus,
        uid: String,
        subscribedAudioUids: Set<String> = emptySet(),
        remoteMutedAudioUids: Set<String> = emptySet(),
        liveMediaState: LiveParticipantMediaState? = null
    ): Boolean {
        if (isLocalGuest) {
            return localMicEnabled && hasAudioPermission
        }
        if (liveKitStatus == LiveKitStatus.CONNECTED) {
            if (uid in subscribedAudioUids) return true
            if (liveMediaState != null && !liveMediaState.isMicOn) return false
            if (uid in remoteMutedAudioUids) return false
            if (liveMediaState != null) return liveMediaState.isMicOn
            return seatMicOn
        }
        return liveMediaState?.isMicOn ?: seatMicOn
    }

    /**
     * Combines authoritative Firestore seat documents with real-time LiveKit data-channel media
     * states and active WebRTC tracks. When a viewer joins a room and LiveKit delivers an active
     * guest before Firestore finishes loading the seats subcollection, a provisional seat is
     * synthesized immediately so their camera and voice indicators appear without waiting.
     */
    fun mergeSeatsWithLiveKitMedia(
        roomId: String,
        hostUid: String,
        maxSeats: Int,
        isVoiceOnly: Boolean,
        firestoreSeats: List<LiveRoomSeat>,
        mediaStatesByUid: Map<String, LiveParticipantMediaState>,
        activeVideoTrackUids: Set<String>,
        subscribedAudioUids: Set<String>,
        remoteMutedAudioUids: Set<String>,
        liveKitConnected: Boolean
    ): List<LiveRoomSeat> {
        if (roomId.isBlank()) return emptyList()
        val scopedStates = mediaStatesByUid.values.filter {
            it.roomId == roomId && it.uid.isNotBlank() && it.seatIndex != LiveKitRoomController.SEAT_INDEX_LEFT
        }
        val stateByUid = scopedStates.associateBy { it.uid }
        val leftUids = mediaStatesByUid.values
            .filter { it.roomId == roomId && it.seatIndex == LiveKitRoomController.SEAT_INDEX_LEFT }
            .mapTo(HashSet()) { it.uid }

        val resultBySeatIdx = linkedMapOf<Int, LiveRoomSeat>()
        val seenUids = HashSet<String>()

        firestoreSeats
            .filter { it.roomId.isBlank() || it.roomId == roomId }
            .sortedBy { it.seatIndex }
            .forEach { seat ->
                if (seat.uid in leftUids) return@forEach
                val lkState = stateByUid[seat.uid]
                val hasActiveCamTrack = !isVoiceOnly && seat.uid in activeVideoTrackUids
                val resolvedCam = when {
                    isVoiceOnly -> false
                    hasActiveCamTrack -> true
                    lkState != null -> lkState.isCameraOn
                    else -> seat.isCameraOn
                }
                val resolvedMic = when {
                    liveKitConnected && seat.uid in subscribedAudioUids -> true
                    lkState != null -> lkState.isMicOn
                    liveKitConnected && seat.uid in remoteMutedAudioUids -> false
                    else -> seat.isMicOn
                }
                val resolvedSeat = seat.copy(
                    roomId = roomId,
                    isCameraOn = resolvedCam,
                    isMicOn = resolvedMic
                )
                resultBySeatIdx[resolvedSeat.seatIndex] = resolvedSeat
                if (resolvedSeat.uid.isNotBlank()) {
                    seenUids.add(resolvedSeat.uid)
                }
            }

        if (maxSeats > 0) {
            scopedStates
                .filter { st ->
                    st.uid != hostUid &&
                        st.uid !in seenUids &&
                        st.seatIndex in 0 until maxSeats &&
                        !resultBySeatIdx.containsKey(st.seatIndex)
                }
                .sortedBy { it.seatIndex }
                .forEach { st ->
                    val hasActiveCamTrack = !isVoiceOnly && st.uid in activeVideoTrackUids
                    resultBySeatIdx[st.seatIndex] = LiveRoomSeat(
                        id = st.seatIndex.toString(),
                        roomId = roomId,
                        seatIndex = st.seatIndex,
                        uid = st.uid,
                        displayName = st.displayName.ifBlank { "Guest" },
                        avatarUrl = st.avatarUrl,
                        isCameraOn = if (isVoiceOnly) false else (hasActiveCamTrack || st.isCameraOn),
                        isMicOn = if (liveKitConnected && st.uid in subscribedAudioUids) true else st.isMicOn
                    )
                    seenUids.add(st.uid)
                }
        }

        return resultBySeatIdx.values.sortedBy { it.seatIndex }
    }

    /**
     * Orders active video tracks deterministically: host first, then seated guests by seatIndex,
     * then any remaining published participants.
     */
    fun <T> prioritizeVideoTracks(
        rawTracks: Map<String, T>,
        hostUid: String?,
        seats: List<LiveRoomSeat>
    ): Map<String, T> = prioritizeVideoTracks(
        rawTracks = rawTracks,
        hostUid = hostUid,
        seats = seats,
        activeSpeakerUids = emptySet()
    )

    /**
     * Orders active video tracks deterministically with speaker priority:
     * host -> active speakers with camera -> seated guests by seatIndex -> remaining participants.
     */
    fun <T> prioritizeVideoTracks(
        rawTracks: Map<String, T>,
        hostUid: String?,
        seats: List<LiveRoomSeat>,
        activeSpeakerUids: Set<String>
    ): Map<String, T> {
        if (rawTracks.size <= 1) return rawTracks
        val ordered = LinkedHashMap<String, T>(rawTracks.size)
        if (!hostUid.isNullOrBlank()) {
            rawTracks[hostUid]?.let { ordered[hostUid] = it }
        }
        val sortedSeats = seats.sortedBy { it.seatIndex }
        if (activeSpeakerUids.isNotEmpty()) {
            sortedSeats.forEach { seat ->
                if (seat.uid.isNotBlank() && seat.uid in activeSpeakerUids && !ordered.containsKey(seat.uid)) {
                    rawTracks[seat.uid]?.let { ordered[seat.uid] = it }
                }
            }
            activeSpeakerUids.forEach { speakerUid ->
                if (speakerUid.isNotBlank() && !ordered.containsKey(speakerUid)) {
                    rawTracks[speakerUid]?.let { ordered[speakerUid] = it }
                }
            }
        }
        sortedSeats.forEach { seat ->
            if (seat.uid.isNotBlank() && !ordered.containsKey(seat.uid)) {
                rawTracks[seat.uid]?.let { ordered[seat.uid] = it }
            }
        }
        rawTracks.forEach { (uid, track) ->
            if (!ordered.containsKey(uid)) {
                ordered[uid] = track
            }
        }
        return ordered
    }

    /**
     * Orders unsubscribed, unmuted remote track candidates so active speaker audio starts first,
     * followed by host/seated audio, then host/active-speaker/seated already-active cameras.
     */
    fun prioritizeRemoteSubscriptions(
        candidates: List<ParticipantMediaCandidate>,
        hostUid: String?,
        seats: List<LiveRoomSeat>,
        activeSpeakerUids: Set<String>
    ): List<ParticipantMediaCandidate> {
        if (candidates.isEmpty()) return emptyList()
        val seatIndexByUid = seats.asSequence()
            .filter { it.uid.isNotBlank() }
            .associate { it.uid to it.seatIndex }
        return candidates.asSequence()
            .filter { it.uid.isNotBlank() && it.trackSid.isNotBlank() && !it.isMuted && !it.isSubscribed }
            .sortedWith(
                compareBy<ParticipantMediaCandidate>(
                    { if (it.kind == MediaSubscriptionKind.AUDIO) 0 else 1 },
                    { candidate ->
                        when (candidate.kind) {
                            MediaSubscriptionKind.AUDIO -> when {
                                candidate.uid in activeSpeakerUids -> 0
                                !hostUid.isNullOrBlank() && candidate.uid == hostUid -> 1
                                candidate.uid in seatIndexByUid -> 2
                                else -> 3
                            }
                            MediaSubscriptionKind.VIDEO -> when {
                                !hostUid.isNullOrBlank() && candidate.uid == hostUid -> 0
                                candidate.uid in activeSpeakerUids -> 1
                                candidate.uid in seatIndexByUid -> 2
                                else -> 3
                            }
                        }
                    },
                    { seatIndexByUid[it.uid] ?: Int.MAX_VALUE },
                    { it.uid }
                )
            )
            .toList()
    }

    /**
     * Identifies participants whose cameras are already enabled (from cached/live seats or
     * active LiveKit video tracks) ordered by attachment priority.
     */
    fun identifyActiveCameraParticipantUids(
        room: LiveRoom,
        seats: List<LiveRoomSeat>,
        activeVideoTrackUids: Set<String>,
        hostCameraEnabled: Boolean = true
    ): Set<String> {
        if (room.typeEnum.isVoiceOnly) return emptySet()
        val ordered = LinkedHashSet<String>()
        if (room.hostUid.isNotBlank() && (hostCameraEnabled || room.hostUid in activeVideoTrackUids)) {
            ordered.add(room.hostUid)
        }
        seats.asSequence()
            .filter { (it.roomId.isBlank() || it.roomId == room.id) && it.uid.isNotBlank() }
            .filter { it.isCameraOn || it.uid in activeVideoTrackUids }
            .sortedBy { it.seatIndex }
            .forEach { ordered.add(it.uid) }
        activeVideoTrackUids.forEach { uid ->
            if (uid.isNotBlank()) ordered.add(uid)
        }
        return ordered
    }

    /**
     * Orders seats for progressive renderer/metadata priority without mutating each seat's visual
     * [LiveRoomSeat.seatIndex] in the stage grid.
     */
    fun prioritizeSeatRenderOrder(
        seats: List<LiveRoomSeat>,
        activeSpeakerUids: Set<String>,
        activeVideoTrackUids: Set<String>
    ): List<LiveRoomSeat> {
        if (seats.size <= 1) return seats
        return seats.sortedWith(
            compareBy<LiveRoomSeat>(
                { seat ->
                    val hasCam = seat.isCameraOn || seat.uid in activeVideoTrackUids
                    val isSpeaking = seat.uid in activeSpeakerUids
                    when {
                        hasCam && isSpeaking -> 0
                        hasCam -> 1
                        isSpeaking -> 2
                        else -> 3
                    }
                },
                { it.seatIndex }
            )
        )
    }

    /**
     * Evaluates camera frame readiness independently per participant so the first available
     * stream displays immediately without waiting for any other participant's stream.
     */
    fun shouldDisplayCameraImmediately(
        uid: String,
        firstFrameRenderedUids: Set<String>,
        availableTrackUids: Set<String>
    ): Boolean = uid.isNotBlank() && uid in availableTrackUids && uid in firstFrameRenderedUids
}
