package com.example.core

import com.example.data.model.HostInitialLiveMedia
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
    val youtubePrewarmDelayMs: Long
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
    fun renderBudgetFor(tier: DeviceTier, isVoiceOnly: Boolean): ProgressiveRenderBudget = when (tier) {
        DeviceTier.HIGH -> ProgressiveRenderBudget(
            seatGridDelayMs = 0L,
            secondaryUiMaxDelayMs = if (isVoiceOnly) 45L else 90L,
            youtubePrewarmDelayMs = 1_600L
        )
        DeviceTier.MID -> ProgressiveRenderBudget(
            seatGridDelayMs = 16L,
            secondaryUiMaxDelayMs = if (isVoiceOnly) 60L else 120L,
            youtubePrewarmDelayMs = 2_000L
        )
        DeviceTier.LOW -> ProgressiveRenderBudget(
            seatGridDelayMs = 32L,
            secondaryUiMaxDelayMs = if (isVoiceOnly) 90L else 180L,
            youtubePrewarmDelayMs = 2_800L
        )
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
