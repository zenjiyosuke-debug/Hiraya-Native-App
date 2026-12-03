package com.example.core

import com.example.data.model.HostInitialLiveMedia
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomSeat
import java.util.concurrent.atomic.AtomicLong

data class InitialLiveKitJoinPolicy(
    val canPublish: Boolean,
    val cameraEnabled: Boolean,
    val micEnabled: Boolean,
    val useFrontCamera: Boolean
)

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
    ): Map<String, T> {
        if (rawTracks.size <= 1) return rawTracks
        val ordered = LinkedHashMap<String, T>(rawTracks.size)
        if (!hostUid.isNullOrBlank()) {
            rawTracks[hostUid]?.let { ordered[hostUid] = it }
        }
        seats.sortedBy { it.seatIndex }.forEach { seat ->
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
}
