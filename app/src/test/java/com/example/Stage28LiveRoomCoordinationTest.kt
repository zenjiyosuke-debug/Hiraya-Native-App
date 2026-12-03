package com.example

import com.example.core.LiveKitAttemptTracker
import com.example.core.LiveRoomStageCoordinator
import com.example.data.model.HostInitialLiveMedia
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomSeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Stage28LiveRoomCoordinationTest {

    private fun seat(
        roomId: String,
        seatIndex: Int,
        uid: String,
        isCameraOn: Boolean = true,
        isMicOn: Boolean = true
    ) = LiveRoomSeat(
        id = seatIndex.toString(),
        roomId = roomId,
        seatIndex = seatIndex,
        uid = uid,
        displayName = "User_$uid",
        isCameraOn = isCameraOn,
        isMicOn = isMicOn
    )

    private fun room(
        id: String,
        hostUid: String = "host_1",
        maxSeats: Int = 8,
        roomType: String = "multi_guest",
        isActive: Boolean = true
    ) = LiveRoom(
        id = id,
        title = "Room $id",
        roomType = roomType,
        hostUid = hostUid,
        hostName = "Host",
        maxSeats = maxSeats,
        isActive = isActive
    )

    @Test
    fun resolveRoomScopedSeats_usesCachedSeatsImmediatelyOnEntry() {
        val cached = listOf(
            seat("room_b", seatIndex = 3, uid = "u3"),
            seat("room_b", seatIndex = 0, uid = "u0")
        )
        val resolved = LiveRoomStageCoordinator.resolveRoomScopedSeats(
            roomId = "room_b",
            activeSeats = emptyList(),
            cachedSeats = cached
        )
        assertEquals(listOf("u0", "u3"), resolved.map { it.uid })
        assertEquals(listOf(0, 3), resolved.map { it.seatIndex })
    }

    @Test
    fun resolveRoomScopedSeats_preventsCrossRoomSeatLeakOnRoomSwitch() {
        val staleFromRoomA = listOf(
            seat("room_a", seatIndex = 0, uid = "guest_a1"),
            seat("room_a", seatIndex = 1, uid = "guest_a2")
        )
        val cachedRoomB = listOf(
            seat("room_b", seatIndex = 2, uid = "guest_b1")
        )

        val switchedToBWithCache = LiveRoomStageCoordinator.resolveRoomScopedSeats(
            roomId = "room_b",
            activeSeats = staleFromRoomA,
            cachedSeats = cachedRoomB
        )
        assertEquals(listOf("guest_b1"), switchedToBWithCache.map { it.uid })

        val switchedToEmptyRoomC = LiveRoomStageCoordinator.resolveRoomScopedSeats(
            roomId = "room_c",
            activeSeats = staleFromRoomA,
            cachedSeats = null
        )
        assertTrue(switchedToEmptyRoomC.isEmpty())
    }

    @Test
    fun resolveInitialJoinMediaPolicy_preservesHostAndPreSeatedPublisherState() {
        val targetRoom = room(id = "room_1", hostUid = "host_1", roomType = "multi_guest")
        val cachedSeats = listOf(
            seat("room_1", seatIndex = 0, uid = "seated_cam_on", isCameraOn = true, isMicOn = true),
            seat("room_1", seatIndex = 1, uid = "seated_cam_off", isCameraOn = false, isMicOn = true)
        )

        val hostPolicy = LiveRoomStageCoordinator.resolveInitialJoinMediaPolicy(
            room = targetRoom,
            localUid = "host_1",
            cachedSeats = cachedSeats,
            initialHostMedia = HostInitialLiveMedia(cameraEnabled = true, micEnabled = false, useFrontCamera = false)
        )
        assertTrue(hostPolicy.canPublish)
        assertTrue(hostPolicy.cameraEnabled)
        assertFalse(hostPolicy.micEnabled)
        assertFalse(hostPolicy.useFrontCamera)

        val seatedPolicy = LiveRoomStageCoordinator.resolveInitialJoinMediaPolicy(
            room = targetRoom,
            localUid = "seated_cam_on",
            cachedSeats = cachedSeats
        )
        assertTrue(seatedPolicy.canPublish)
        assertTrue(seatedPolicy.cameraEnabled)
        assertTrue(seatedPolicy.micEnabled)

        val audioOnlySeatedPolicy = LiveRoomStageCoordinator.resolveInitialJoinMediaPolicy(
            room = targetRoom,
            localUid = "seated_cam_off",
            cachedSeats = cachedSeats
        )
        assertTrue(audioOnlySeatedPolicy.canPublish)
        assertFalse(audioOnlySeatedPolicy.cameraEnabled)
        assertTrue(audioOnlySeatedPolicy.micEnabled)

        val viewerPolicy = LiveRoomStageCoordinator.resolveInitialJoinMediaPolicy(
            room = targetRoom,
            localUid = "viewer_99",
            cachedSeats = cachedSeats
        )
        assertFalse(viewerPolicy.canPublish)
        assertFalse(viewerPolicy.cameraEnabled)
        assertFalse(viewerPolicy.micEnabled)
    }

    @Test
    fun shouldRenderRemoteOrLocalGuestCamera_prioritizesActiveRemoteTracksAndRespectsVoiceOnly() {
        assertTrue(
            LiveRoomStageCoordinator.shouldRenderRemoteOrLocalGuestCamera(
                isVoiceOnly = false,
                isLocalGuest = false,
                localCameraEnabled = false,
                seatCameraOn = false,
                hasActiveTrack = true
            )
        )
        assertFalse(
            LiveRoomStageCoordinator.shouldRenderRemoteOrLocalGuestCamera(
                isVoiceOnly = true,
                isLocalGuest = false,
                localCameraEnabled = false,
                seatCameraOn = true,
                hasActiveTrack = true
            )
        )
        assertFalse(
            LiveRoomStageCoordinator.shouldRenderRemoteOrLocalGuestCamera(
                isVoiceOnly = false,
                isLocalGuest = true,
                localCameraEnabled = false,
                seatCameraOn = true,
                hasActiveTrack = true
            )
        )
    }

    @Test
    fun prioritizeVideoTracks_ordersHostThenSeatedGuestsThenOthers() {
        val raw = linkedMapOf(
            "extra_1" to "track_extra",
            "guest_2" to "track_g2",
            "guest_0" to "track_g0",
            "host_1" to "track_host"
        )
        val seats = listOf(
            seat("room_1", seatIndex = 2, uid = "guest_2"),
            seat("room_1", seatIndex = 0, uid = "guest_0")
        )
        val prioritized = LiveRoomStageCoordinator.prioritizeVideoTracks(
            rawTracks = raw,
            hostUid = "host_1",
            seats = seats
        )
        assertEquals(
            listOf("host_1", "guest_0", "guest_2", "extra_1"),
            prioritized.keys.toList()
        )
    }

    @Test
    fun liveKitAttemptTracker_invalidatesSupersededAndDisconnectedAttempts() {
        val tracker = LiveKitAttemptTracker()
        val roomAAttempt = tracker.beginAttempt()
        assertTrue(tracker.isCurrent(roomAAttempt))

        val roomBAttempt = tracker.beginAttempt()
        assertFalse(tracker.isCurrent(roomAAttempt))
        assertTrue(tracker.isCurrent(roomBAttempt))

        tracker.cancelAll()
        assertFalse(tracker.isCurrent(roomBAttempt))
        assertFalse(tracker.isCurrent(0L))
    }

    @Test
    fun selectRoomsForSeatPrefetch_filtersActiveSeatedRoomsAndCapsCount() {
        val rooms = listOf(
            room("r1", maxSeats = 0, isActive = true),
            room("r2", maxSeats = 8, isActive = false),
            room("r3", maxSeats = 8, isActive = true),
            room("r4", maxSeats = 6, isActive = true),
            room("r4", maxSeats = 6, isActive = true),
            room("r5", maxSeats = 11, isActive = true),
            room("r6", maxSeats = 3, isActive = true),
            room("r7", maxSeats = 5, isActive = true),
            room("r8", maxSeats = 8, isActive = true),
            room("r9", maxSeats = 8, isActive = true)
        )
        val selected = LiveRoomStageCoordinator.selectRoomsForSeatPrefetch(rooms, maxRooms = 6)
        assertEquals(listOf("r3", "r4", "r5", "r6", "r7", "r8"), selected)
    }
}
