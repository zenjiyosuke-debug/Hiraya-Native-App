package com.example

import android.graphics.Bitmap
import android.os.Build
import com.example.core.CameraFrameSnapshotCache
import com.example.core.LiveKitRoomController
import com.example.core.LiveKitStatus
import com.example.core.LiveRoomStageCoordinator
import com.example.core.NetworkKind
import com.example.core.NetworkSignalInfo
import com.example.data.model.LiveParticipantMediaState
import com.example.data.model.LiveRoomSeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.VANILLA_ICE_CREAM], application = HirayaApplication::class)
class LiveKitMediaStateSyncTest {

    @Test
    fun encodeAndDecodeMediaState_roundTripsAndSanitizesAvatar() {
        val original = LiveParticipantMediaState(
            uid = "uid_zenji",
            roomId = "room_123",
            seatIndex = 2,
            isCameraOn = true,
            isMicOn = false,
            displayName = "Zenji",
            avatarUrl = "https://cdn.example.com/avatar.webp",
            nonce = 77L,
            updatedAtMs = 1_000L
        )
        val encoded = LiveKitRoomController.encodeMediaStatePayload(original)
        val receiverNowMs = 1_760_000_000_250L
        val decoded = LiveKitRoomController.decodeMediaStatePayload(
            bytes = encoded,
            expectedRoomId = "room_123",
            senderIdentity = "uid_zenji",
            expectedHostUid = "uid_host",
            receivedAtMs = receiverNowMs
        )

        assertNotNull(decoded)
        assertEquals("uid_zenji", decoded!!.uid)
        assertEquals("room_123", decoded.roomId)
        assertEquals(2, decoded.seatIndex)
        assertTrue(decoded.isCameraOn)
        assertFalse(decoded.isMicOn)
        assertEquals("Zenji", decoded.displayName)
        assertEquals("https://cdn.example.com/avatar.webp", decoded.avatarUrl)
        assertEquals(77L, decoded.nonce)
        assertEquals(receiverNowMs, decoded.updatedAtMs)
        assertFalse(decoded.isHostOverride)

        // Non-HTTPS avatar URLs are stripped
        val unsafeAvatarJson = """
            {"uid":"uid_zenji","roomId":"room_123","seatIndex":1,"isCameraOn":true,"isMicOn":true,"avatarUrl":"http://insecure.example.com/a.png","nonce":80}
        """.trimIndent().toByteArray(Charsets.UTF_8)
        val sanitized = LiveKitRoomController.decodeMediaStatePayload(
            bytes = unsafeAvatarJson,
            expectedRoomId = "room_123",
            senderIdentity = "uid_zenji"
        )
        assertNotNull(sanitized)
        assertEquals("", sanitized!!.avatarUrl)
    }

    @Test
    fun decodeMediaState_rejectsWrongRoomSpoofedSenderAndAllowsHostOverride() {
        val guestPayload = LiveKitRoomController.encodeMediaStatePayload(
            LiveParticipantMediaState(
                uid = "uid_guest",
                roomId = "room_a",
                seatIndex = 0,
                isCameraOn = false,
                isMicOn = false,
                nonce = 15L,
                isHostOverride = true
            )
        )

        // Wrong room rejected
        assertNull(
            LiveKitRoomController.decodeMediaStatePayload(
                bytes = guestPayload,
                expectedRoomId = "room_b",
                senderIdentity = "uid_guest",
                expectedHostUid = "uid_host"
            )
        )

        // Spoofed sender (another non-host guest) rejected
        assertNull(
            LiveKitRoomController.decodeMediaStatePayload(
                bytes = guestPayload,
                expectedRoomId = "room_a",
                senderIdentity = "uid_other_guest",
                expectedHostUid = "uid_host"
            )
        )

        // Host overriding a seated guest accepted with isHostOverride = true
        val hostOverride = LiveKitRoomController.decodeMediaStatePayload(
            bytes = guestPayload,
            expectedRoomId = "room_a",
            senderIdentity = "uid_host",
            expectedHostUid = "uid_host"
        )
        assertNotNull(hostOverride)
        assertEquals("uid_guest", hostOverride!!.uid)
        assertTrue(hostOverride.isHostOverride)
        assertFalse(hostOverride.isCameraOn)
        assertFalse(hostOverride.isMicOn)

        // SEAT_INDEX_LEFT forces camera and mic off even if payload sent true
        val leftPayload = """
            {"uid":"uid_guest","roomId":"room_a","seatIndex":-2,"isCameraOn":true,"isMicOn":true,"nonce":16}
        """.trimIndent().toByteArray(Charsets.UTF_8)
        val decodedLeft = LiveKitRoomController.decodeMediaStatePayload(
            bytes = leftPayload,
            expectedRoomId = "room_a",
            senderIdentity = "uid_guest"
        )
        assertNotNull(decodedLeft)
        assertEquals(LiveKitRoomController.SEAT_INDEX_LEFT, decodedLeft!!.seatIndex)
        assertFalse(decodedLeft.isCameraOn)
        assertFalse(decodedLeft.isMicOn)

        // Out-of-bounds seat index rejected
        val invalidSeat = """
            {"uid":"uid_guest","roomId":"room_a","seatIndex":12,"isCameraOn":true,"isMicOn":true,"nonce":17}
        """.trimIndent().toByteArray(Charsets.UTF_8)
        assertNull(
            LiveKitRoomController.decodeMediaStatePayload(
                bytes = invalidSeat,
                expectedRoomId = "room_a",
                senderIdentity = "uid_guest"
            )
        )
    }

    @Test
    fun mergeMediaState_enforcesNonceMonotonicityRemovesLeftAndIsolatesRooms() {
        val initial = LiveParticipantMediaState(
            uid = "u1",
            roomId = "room_a",
            seatIndex = 1,
            isCameraOn = true,
            isMicOn = true,
            displayName = "Alice",
            avatarUrl = "https://cdn.example.com/alice.webp",
            nonce = 100L
        )
        val stale = initial.copy(isCameraOn = false, nonce = 99L)
        val mutedUpdate = LiveParticipantMediaState(
            uid = "u1",
            roomId = "room_a",
            seatIndex = 1,
            isCameraOn = true,
            isMicOn = false,
            displayName = "",
            avatarUrl = "",
            nonce = 101L
        )
        val leftUpdate = mutedUpdate.copy(
            seatIndex = LiveKitRoomController.SEAT_INDEX_LEFT,
            isCameraOn = false,
            isMicOn = false,
            nonce = 102L
        )
        val otherRoom = initial.copy(uid = "u2", roomId = "room_b", nonce = 500L)

        var stateMap = LiveKitRoomController.mergeMediaState(emptyMap(), initial)
        stateMap = LiveKitRoomController.mergeMediaState(stateMap, stale)
        assertTrue(stateMap["u1"]!!.isCameraOn)

        stateMap = LiveKitRoomController.mergeMediaState(stateMap, mutedUpdate)
        assertFalse(stateMap["u1"]!!.isMicOn)
        assertEquals("Alice", stateMap["u1"]!!.displayName)
        assertEquals("https://cdn.example.com/alice.webp", stateMap["u1"]!!.avatarUrl)

        val combined = LiveKitRoomController.mergeMediaStateMaps(
            roomId = "room_a",
            localStates = mapOf("u1" to mutedUpdate),
            remoteStates = mapOf("u1" to stale, "u2" to otherRoom)
        )
        assertEquals(setOf("u1"), combined.keys)
        assertFalse(combined["u1"]!!.isMicOn)

        val afterLeave = LiveKitRoomController.mergeMediaState(stateMap, leftUpdate)
        assertFalse("u1" in afterLeave)
    }

    @Test
    fun shouldShowLocalCameraBridge_keepsPreviewSeamlessUntilLiveKitAcquiresHardware() {
        // Active during IDLE, CONNECTING, FALLBACK_LOCAL, ERROR before track acquisition
        for (status in listOf(
            LiveKitStatus.IDLE,
            LiveKitStatus.CONNECTING,
            LiveKitStatus.FALLBACK_LOCAL,
            LiveKitStatus.ERROR
        )) {
            assertTrue(
                "Expected bridge active for $status",
                LiveRoomStageCoordinator.shouldShowLocalCameraBridge(
                    isVoiceOnly = false,
                    isLocalPublisher = true,
                    localCameraEnabled = true,
                    hasCameraPermission = true,
                    hasLiveKitTrack = false,
                    isAcquiringLocalCamera = false,
                    liveKitStatus = status
                )
            )
        }

        // Released as soon as LiveKit begins acquiring Camera2
        assertFalse(
            LiveRoomStageCoordinator.shouldShowLocalCameraBridge(
                isVoiceOnly = false,
                isLocalPublisher = true,
                localCameraEnabled = true,
                hasCameraPermission = true,
                hasLiveKitTrack = false,
                isAcquiringLocalCamera = true,
                liveKitStatus = LiveKitStatus.CONNECTING
            )
        )

        // Released when CONNECTED or LiveKit track exists or voice-only
        assertFalse(
            LiveRoomStageCoordinator.shouldShowLocalCameraBridge(
                isVoiceOnly = false,
                isLocalPublisher = true,
                localCameraEnabled = true,
                hasCameraPermission = true,
                hasLiveKitTrack = false,
                isAcquiringLocalCamera = false,
                liveKitStatus = LiveKitStatus.CONNECTED
            )
        )
        assertFalse(
            LiveRoomStageCoordinator.shouldShowLocalCameraBridge(
                isVoiceOnly = false,
                isLocalPublisher = true,
                localCameraEnabled = true,
                hasCameraPermission = true,
                hasLiveKitTrack = true,
                isAcquiringLocalCamera = false,
                liveKitStatus = LiveKitStatus.CONNECTING
            )
        )
        assertFalse(
            LiveRoomStageCoordinator.shouldShowLocalCameraBridge(
                isVoiceOnly = true,
                isLocalPublisher = true,
                localCameraEnabled = true,
                hasCameraPermission = true,
                hasLiveKitTrack = false,
                isAcquiringLocalCamera = false,
                liveKitStatus = LiveKitStatus.IDLE
            )
        )
    }

    @Test
    fun resolveGuestMicEnabled_prefersLiveLocalAndLiveKitStatesOverStaleFirestore() {
        // Local guest reacts immediately even when Firestore seatMicOn is stale false
        assertTrue(
            LiveRoomStageCoordinator.resolveGuestMicEnabled(
                isLocalGuest = true,
                localMicEnabled = true,
                hasAudioPermission = true,
                seatMicOn = false,
                liveKitStatus = LiveKitStatus.CONNECTED,
                uid = "u_me"
            )
        )

        // Remote guest with subscribed audio shows mic ON even if Firestore still says false
        assertTrue(
            LiveRoomStageCoordinator.resolveGuestMicEnabled(
                isLocalGuest = false,
                localMicEnabled = false,
                hasAudioPermission = false,
                seatMicOn = false,
                liveKitStatus = LiveKitStatus.CONNECTED,
                uid = "u_remote",
                subscribedAudioUids = setOf("u_remote")
            )
        )

        // Remote guest explicitly muted over LiveKit data channel shows mic OFF immediately
        val mutedMedia = LiveParticipantMediaState(
            uid = "u_remote",
            roomId = "room_1",
            seatIndex = 0,
            isCameraOn = true,
            isMicOn = false,
            nonce = 10L
        )
        assertFalse(
            LiveRoomStageCoordinator.resolveGuestMicEnabled(
                isLocalGuest = false,
                localMicEnabled = false,
                hasAudioPermission = false,
                seatMicOn = true,
                liveKitStatus = LiveKitStatus.CONNECTED,
                uid = "u_remote",
                liveMediaState = mutedMedia
            )
        )
    }

    @Test
    fun mergeSeatsWithLiveKitMedia_synthesizesProvisionalSeatOverridesFlagsAndDropsLeftGuest() {
        val firestoreSeats = listOf(
            LiveRoomSeat(
                id = "0",
                roomId = "room_1",
                seatIndex = 0,
                uid = "u_guest_0",
                displayName = "Mina",
                isCameraOn = false,
                isMicOn = false
            ),
            LiveRoomSeat(
                id = "1",
                roomId = "room_1",
                seatIndex = 1,
                uid = "u_leaving",
                displayName = "Ken",
                isCameraOn = true,
                isMicOn = true
            )
        )
        val mediaStates = mapOf(
            "u_guest_0" to LiveParticipantMediaState(
                uid = "u_guest_0",
                roomId = "room_1",
                seatIndex = 0,
                isCameraOn = true,
                isMicOn = true,
                nonce = 20L
            ),
            "u_leaving" to LiveParticipantMediaState(
                uid = "u_leaving",
                roomId = "room_1",
                seatIndex = LiveKitRoomController.SEAT_INDEX_LEFT,
                nonce = 21L
            ),
            "u_provisional" to LiveParticipantMediaState(
                uid = "u_provisional",
                roomId = "room_1",
                seatIndex = 3,
                isCameraOn = true,
                isMicOn = false,
                displayName = "Luna",
                avatarUrl = "https://cdn.example.com/luna.webp",
                nonce = 22L
            )
        )

        val merged = LiveRoomStageCoordinator.mergeSeatsWithLiveKitMedia(
            roomId = "room_1",
            hostUid = "u_host",
            maxSeats = 5,
            isVoiceOnly = false,
            firestoreSeats = firestoreSeats,
            mediaStatesByUid = mediaStates,
            activeVideoTrackUids = setOf("u_guest_0", "u_provisional"),
            subscribedAudioUids = setOf("u_guest_0"),
            remoteMutedAudioUids = setOf("u_provisional"),
            liveKitConnected = true
        )

        assertEquals(listOf(0, 3), merged.map { it.seatIndex })
        assertTrue(merged[0].isCameraOn)
        assertTrue(merged[0].isMicOn)
        assertEquals("u_provisional", merged[1].uid)
        assertEquals("Luna", merged[1].displayName)
        assertTrue(merged[1].isCameraOn)
        assertFalse(merged[1].isMicOn)
    }

    @Test
    fun shouldShowNetworkLoadingCover_dismissesImmediatelyWhenHostExplicitlyCameraOff() {
        val goodWifi = NetworkSignalInfo(
            kind = NetworkKind.WIFI,
            networkLabel = "Wi-Fi",
            bars = 3,
            statusLabel = "Good",
            detailLabel = "Stable"
        )
        // Without explicit camera-off state, grace elapsed + 0 tracks keeps cover up
        assertTrue(
            LiveRoomStageCoordinator.shouldShowNetworkLoadingCover(
                isHost = false,
                isVoiceOnly = false,
                isLocalGuestSession = false,
                liveKitStatus = LiveKitStatus.CONNECTED,
                isConnectedToCurrentRoom = true,
                signalInfo = goodWifi,
                hasAnyVideoTrack = false,
                hasFirstCameraFrame = false,
                graceWindowElapsed = true,
                hostCameraOffSettled = false,
                hostExplicitlyCameraOff = false
            )
        )
        // With explicit camera-off from LiveKit data channel, cover dismisses immediately
        assertFalse(
            LiveRoomStageCoordinator.shouldShowNetworkLoadingCover(
                isHost = false,
                isVoiceOnly = false,
                isLocalGuestSession = false,
                liveKitStatus = LiveKitStatus.CONNECTED,
                isConnectedToCurrentRoom = true,
                signalInfo = goodWifi,
                hasAnyVideoTrack = false,
                hasFirstCameraFrame = false,
                graceWindowElapsed = true,
                hostCameraOffSettled = false,
                hostExplicitlyCameraOff = true
            )
        )
    }

    @Test
    fun cameraFrameSnapshotCache_preservesLocalAcrossClearRemoteAndClearsOnDisable() {
        CameraFrameSnapshotCache.clearAll()
        try {
            val localBmp = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888)
            val remoteBmp = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888)

            CameraFrameSnapshotCache.putBitmap(
                key = "uid_me",
                source = localBmp,
                flipHorizontal = false,
                alsoStoreAsLocal = true
            )
            CameraFrameSnapshotCache.putBitmap(
                key = "uid_remote",
                source = remoteBmp,
                flipHorizontal = false,
                alsoStoreAsLocal = false
            )

            assertNotNull(CameraFrameSnapshotCache.get("uid_me"))
            assertNotNull(CameraFrameSnapshotCache.get(CameraFrameSnapshotCache.LOCAL_KEY))
            assertNotNull(CameraFrameSnapshotCache.get("uid_remote"))

            // New room connect clears remote frames while preserving LOCAL_KEY across Setup -> Go Live
            CameraFrameSnapshotCache.clearRemote()
            assertNull(CameraFrameSnapshotCache.get("uid_remote"))
            assertNull(CameraFrameSnapshotCache.get("uid_me"))
            assertNotNull(
                CameraFrameSnapshotCache.getForParticipant("uid_me", fallbackToLocal = true)
            )
            assertNull(
                CameraFrameSnapshotCache.getForParticipant("uid_remote", fallbackToLocal = false)
            )

            // Explicit camera OFF clears both LOCAL_KEY and local UID
            val reAddedLocal = Bitmap.createBitmap(32, 16, Bitmap.Config.ARGB_8888)
            CameraFrameSnapshotCache.putBitmap(
                key = "uid_me",
                source = reAddedLocal,
                flipHorizontal = true,
                alsoStoreAsLocal = true
            )
            CameraFrameSnapshotCache.clearLocal("uid_me")
            assertNull(CameraFrameSnapshotCache.get("uid_me"))
            assertNull(CameraFrameSnapshotCache.get(CameraFrameSnapshotCache.LOCAL_KEY))
            assertNull(
                CameraFrameSnapshotCache.getForParticipant("uid_me", fallbackToLocal = true)
            )
        } finally {
            CameraFrameSnapshotCache.clearAll()
        }
    }
}
