package com.example

import com.example.core.DeviceTier
import com.example.core.LiveKitAttemptTracker
import com.example.core.LiveRoomRenderPhase
import com.example.core.LiveRoomStageCoordinator
import com.example.core.MediaSubscriptionKind
import com.example.core.ParticipantMediaCandidate
import com.example.core.TrackSubscriptionDeduplicator
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomMessage
import com.example.data.model.LiveRoomSeat
import com.example.data.model.LiveRoomViewer
import com.example.data.model.LiveSeatReaction
import com.example.data.model.LiveSeatRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveRoomProgressiveRenderingTest {

    private fun sampleRoom(
        id: String = "room_alpha",
        hostUid: String = "host_1",
        roomType: String = "multi_guest",
        maxSeats: Int = 8
    ) = LiveRoom(
        id = id,
        hostUid = hostUid,
        hostName = "Host",
        title = "Live Stage",
        roomType = roomType,
        maxSeats = maxSeats,
        isActive = true
    )

    private fun sampleSeat(
        roomId: String,
        seatIndex: Int,
        uid: String,
        cameraOn: Boolean = false,
        micOn: Boolean = true
    ) = LiveRoomSeat(
        id = "${roomId}_$seatIndex",
        roomId = roomId,
        seatIndex = seatIndex,
        uid = uid,
        displayName = "User $uid",
        isCameraOn = cameraOn,
        isMicOn = micOn
    )

    @Test
    fun renderPhases_progressMonotonicallyFromShellToSecondaryUi() {
        val phases = listOf(
            LiveRoomRenderPhase.SHELL_AND_MEDIA,
            LiveRoomRenderPhase.ACTIVE_CAMERAS,
            LiveRoomRenderPhase.COMPLETE_SEAT_GRID,
            LiveRoomRenderPhase.SECONDARY_UI
        )
        for (i in phases.indices) {
            for (j in phases.indices) {
                assertEquals(
                    "Expected phase[${phases[i]}].isAtLeast(${phases[j]}) == ${i >= j}",
                    i >= j,
                    phases[i].isAtLeast(phases[j])
                )
            }
        }
    }

    @Test
    fun renderBudgetFor_respectsDeviceTierAndVoiceOnlyShortcuts() {
        val highVideo = LiveRoomStageCoordinator.renderBudgetFor(DeviceTier.HIGH, isVoiceOnly = false)
        val midVideo = LiveRoomStageCoordinator.renderBudgetFor(DeviceTier.MID, isVoiceOnly = false)
        val lowVideo = LiveRoomStageCoordinator.renderBudgetFor(DeviceTier.LOW, isVoiceOnly = false)
        val highVoice = LiveRoomStageCoordinator.renderBudgetFor(DeviceTier.HIGH, isVoiceOnly = true)

        assertTrue(highVideo.seatGridDelayMs <= midVideo.seatGridDelayMs)
        assertTrue(midVideo.seatGridDelayMs <= lowVideo.seatGridDelayMs)
        assertTrue(highVideo.secondaryUiMaxDelayMs <= midVideo.secondaryUiMaxDelayMs)
        assertTrue(midVideo.secondaryUiMaxDelayMs <= lowVideo.secondaryUiMaxDelayMs)
        assertTrue(highVoice.secondaryUiMaxDelayMs < highVideo.secondaryUiMaxDelayMs)
        assertTrue(
            "YouTube WebView prewarm must be deferred well past initial stage render",
            highVideo.youtubePrewarmDelayMs >= 1_000L && lowVideo.youtubePrewarmDelayMs > highVideo.youtubePrewarmDelayMs
        )
    }

    @Test
    fun prioritizeRemoteSubscriptions_placesActiveSpeakerAudioBeforeHostSeatedAndCameras() {
        val seats = listOf(
            sampleSeat("room_1", seatIndex = 0, uid = "guest_a", cameraOn = true),
            sampleSeat("room_1", seatIndex = 2, uid = "guest_speaker", cameraOn = true),
            sampleSeat("room_1", seatIndex = 1, uid = "guest_b", cameraOn = false)
        )
        val candidates = listOf(
            ParticipantMediaCandidate("other_1", "vid_other", MediaSubscriptionKind.VIDEO, isMuted = false, isSubscribed = false),
            ParticipantMediaCandidate("guest_a", "vid_a", MediaSubscriptionKind.VIDEO, isMuted = false, isSubscribed = false),
            ParticipantMediaCandidate("host_1", "vid_host", MediaSubscriptionKind.VIDEO, isMuted = false, isSubscribed = false),
            ParticipantMediaCandidate("guest_speaker", "vid_spk", MediaSubscriptionKind.VIDEO, isMuted = false, isSubscribed = false),
            ParticipantMediaCandidate("other_1", "aud_other", MediaSubscriptionKind.AUDIO, isMuted = false, isSubscribed = false),
            ParticipantMediaCandidate("guest_b", "aud_b", MediaSubscriptionKind.AUDIO, isMuted = false, isSubscribed = false),
            ParticipantMediaCandidate("guest_a", "aud_a", MediaSubscriptionKind.AUDIO, isMuted = false, isSubscribed = false),
            ParticipantMediaCandidate("host_1", "aud_host", MediaSubscriptionKind.AUDIO, isMuted = false, isSubscribed = false),
            ParticipantMediaCandidate("guest_speaker", "aud_spk", MediaSubscriptionKind.AUDIO, isMuted = false, isSubscribed = false)
        )

        val ordered = LiveRoomStageCoordinator.prioritizeRemoteSubscriptions(
            candidates = candidates,
            hostUid = "host_1",
            seats = seats,
            activeSpeakerUids = setOf("guest_speaker")
        )

        assertEquals(
            listOf(
                // Audio first: active speaker -> host -> seated guests by seatIndex -> other
                "aud_spk",
                "aud_host",
                "aud_a",
                "aud_b",
                "aud_other",
                // Active unmuted video next: host -> active speaker -> seated guests by seatIndex -> other
                "vid_host",
                "vid_spk",
                "vid_a",
                "vid_other"
            ),
            ordered.map { it.trackSid }
        )
    }

    @Test
    fun prioritizeRemoteSubscriptions_filtersAlreadySubscribedAndMutedCandidates() {
        val candidates = listOf(
            ParticipantMediaCandidate("host_1", "aud_host", MediaSubscriptionKind.AUDIO, isMuted = false, isSubscribed = true),
            ParticipantMediaCandidate("guest_1", "vid_muted", MediaSubscriptionKind.VIDEO, isMuted = true, isSubscribed = false),
            ParticipantMediaCandidate("guest_2", "vid_ready", MediaSubscriptionKind.VIDEO, isMuted = false, isSubscribed = false),
            ParticipantMediaCandidate("", "vid_blank_uid", MediaSubscriptionKind.VIDEO, isMuted = false, isSubscribed = false),
            ParticipantMediaCandidate("guest_3", "", MediaSubscriptionKind.AUDIO, isMuted = false, isSubscribed = false)
        )

        val ordered = LiveRoomStageCoordinator.prioritizeRemoteSubscriptions(
            candidates = candidates,
            hostUid = "host_1",
            seats = emptyList(),
            activeSpeakerUids = emptySet()
        )

        assertEquals(listOf("vid_ready"), ordered.map { it.trackSid })
    }

    @Test
    fun prioritizeVideoTracks_ordersHostThenActiveSpeakersThenSeatedGuestsThenOthers() {
        val rawTracks = linkedMapOf(
            "extra_viewer" to "T_extra",
            "guest_seat_3" to "T_g3",
            "guest_seat_0" to "T_g0",
            "guest_seat_2_speaking" to "T_g2",
            "host_1" to "T_host"
        )
        val seats = listOf(
            sampleSeat("room_1", seatIndex = 3, uid = "guest_seat_3", cameraOn = true),
            sampleSeat("room_1", seatIndex = 2, uid = "guest_seat_2_speaking", cameraOn = true),
            sampleSeat("room_1", seatIndex = 0, uid = "guest_seat_0", cameraOn = true)
        )

        val ordered = LiveRoomStageCoordinator.prioritizeVideoTracks(
            rawTracks = rawTracks,
            hostUid = "host_1",
            seats = seats,
            activeSpeakerUids = setOf("guest_seat_2_speaking")
        )

        assertEquals(
            listOf("host_1", "guest_seat_2_speaking", "guest_seat_0", "guest_seat_3", "extra_viewer"),
            ordered.keys.toList()
        )
    }

    @Test
    fun identifyActiveCameraParticipantUids_combinesHostCachedSeatsAndLiveTracksAndSkipsVoiceOnly() {
        val videoRoom = sampleRoom(id = "room_v", hostUid = "host_v", roomType = "multi_guest")
        val voiceRoom = sampleRoom(id = "room_a", hostUid = "host_a", roomType = "voice")
        val seats = listOf(
            sampleSeat("room_v", seatIndex = 2, uid = "g_cam_2", cameraOn = true),
            sampleSeat("room_v", seatIndex = 0, uid = "g_off_0", cameraOn = false),
            sampleSeat("room_v", seatIndex = 1, uid = "g_track_1", cameraOn = false),
            sampleSeat("room_other", seatIndex = 0, uid = "stale_guest", cameraOn = true)
        )

        val activeUids = LiveRoomStageCoordinator.identifyActiveCameraParticipantUids(
            room = videoRoom,
            seats = seats,
            activeVideoTrackUids = setOf("g_track_1", "unseated_cam"),
            hostCameraEnabled = true
        )

        assertEquals(
            listOf("host_v", "g_track_1", "g_cam_2", "unseated_cam"),
            activeUids.toList()
        )
        assertFalse("Stale seat from another room must be excluded", "stale_guest" in activeUids)
        assertTrue(
            "Voice-only rooms must report no active camera participants",
            LiveRoomStageCoordinator.identifyActiveCameraParticipantUids(
                room = voiceRoom,
                seats = seats,
                activeVideoTrackUids = setOf("host_a"),
                hostCameraEnabled = true
            ).isEmpty()
        )
    }

    @Test
    fun prioritizeSeatRenderOrder_prioritizesSpeakingCamerasWithoutMutatingSeatIndices() {
        val seats = listOf(
            sampleSeat("room_1", seatIndex = 0, uid = "idle_guest", cameraOn = false),
            sampleSeat("room_1", seatIndex = 1, uid = "voice_speaker", cameraOn = false),
            sampleSeat("room_1", seatIndex = 2, uid = "cam_guest", cameraOn = true),
            sampleSeat("room_1", seatIndex = 4, uid = "cam_speaker", cameraOn = true)
        )

        val prioritized = LiveRoomStageCoordinator.prioritizeSeatRenderOrder(
            seats = seats,
            activeSpeakerUids = setOf("voice_speaker", "cam_speaker"),
            activeVideoTrackUids = setOf("cam_guest", "cam_speaker")
        )

        assertEquals(
            listOf("cam_speaker", "cam_guest", "voice_speaker", "idle_guest"),
            prioritized.map { it.uid }
        )
        assertEquals(
            listOf(4, 2, 1, 0),
            prioritized.map { it.seatIndex }
        )
    }

    @Test
    fun shouldDisplayCameraImmediately_displaysFirstReadyCameraWithoutWaitingForOthers() {
        val availableTracks = setOf("host_1", "guest_1", "guest_2", "guest_3")
        val firstFramesSoFar = setOf("guest_2")

        assertTrue(
            "First available camera must render immediately without waiting for host or other guests",
            LiveRoomStageCoordinator.shouldDisplayCameraImmediately("guest_2", firstFramesSoFar, availableTracks)
        )
        assertFalse(
            LiveRoomStageCoordinator.shouldDisplayCameraImmediately("host_1", firstFramesSoFar, availableTracks)
        )
        assertFalse(
            LiveRoomStageCoordinator.shouldDisplayCameraImmediately("disconnected_uid", setOf("disconnected_uid"), availableTracks)
        )
    }

    @Test
    fun isSeatSlotActiveForPhase_defersEmptyAndInactiveSlotsUntilCompleteSeatGrid() {
        val camSeat = sampleSeat("room_1", 0, "g_cam", cameraOn = true)
        val idleSeat = sampleSeat("room_1", 1, "g_idle", cameraOn = false)
        val speakingSeat = sampleSeat("room_1", 2, "g_spk", cameraOn = false)

        // ACTIVE_CAMERAS phase: mount camera/speaking seats immediately, defer empty & idle slots
        assertTrue(LiveRoomStageCoordinator.isSeatSlotActiveForPhase(LiveRoomRenderPhase.ACTIVE_CAMERAS, camSeat, hasActiveTrack = false, isSpeaking = false))
        assertTrue(LiveRoomStageCoordinator.isSeatSlotActiveForPhase(LiveRoomRenderPhase.ACTIVE_CAMERAS, idleSeat, hasActiveTrack = true, isSpeaking = false))
        assertTrue(LiveRoomStageCoordinator.isSeatSlotActiveForPhase(LiveRoomRenderPhase.ACTIVE_CAMERAS, speakingSeat, hasActiveTrack = false, isSpeaking = true))
        assertFalse(LiveRoomStageCoordinator.isSeatSlotActiveForPhase(LiveRoomRenderPhase.ACTIVE_CAMERAS, idleSeat, hasActiveTrack = false, isSpeaking = false))
        assertFalse(LiveRoomStageCoordinator.isSeatSlotActiveForPhase(LiveRoomRenderPhase.ACTIVE_CAMERAS, occupant = null, hasActiveTrack = false, isSpeaking = false))

        // COMPLETE_SEAT_GRID phase: all slots render (including empty & idle)
        assertTrue(LiveRoomStageCoordinator.isSeatSlotActiveForPhase(LiveRoomRenderPhase.COMPLETE_SEAT_GRID, idleSeat, hasActiveTrack = false, isSpeaking = false))
        assertTrue(LiveRoomStageCoordinator.isSeatSlotActiveForPhase(LiveRoomRenderPhase.COMPLETE_SEAT_GRID, occupant = null, hasActiveTrack = false, isSpeaking = false))
    }

    @Test
    fun resolveRoomScopedTracks_blocksStaleTracksFromPreviousRoom() {
        val roomATracks = mapOf("host_a" to "track_a", "guest_a" to "track_ga")

        assertTrue(
            LiveRoomStageCoordinator.resolveRoomScopedTracks("room_b", "room_a", roomATracks).isEmpty()
        )
        assertTrue(
            LiveRoomStageCoordinator.resolveRoomScopedTracks("room_b", null, roomATracks).isEmpty()
        )
        assertEquals(
            roomATracks,
            LiveRoomStageCoordinator.resolveRoomScopedTracks("room_a", "room_a", roomATracks)
        )
    }

    @Test
    fun resolveRoomScopedSecondaryCollections_isolateMessagesViewersReactionsAndRequests() {
        val messages = listOf(
            LiveRoomMessage(id = "m1", roomId = "room_a", text = "old"),
            LiveRoomMessage(id = "m2", roomId = "room_b", text = "new")
        )
        val viewers = listOf(
            LiveRoomViewer(uid = "v1", roomId = "room_a"),
            LiveRoomViewer(uid = "v2", roomId = "room_b")
        )
        val reactions = listOf(
            LiveSeatReaction(uid = "u1", roomId = "room_a", emojiId = "fire"),
            LiveSeatReaction(uid = "u2", roomId = "room_b", emojiId = "heart")
        )
        val requests = listOf(
            LiveSeatRequest(uid = "r1", roomId = "room_a"),
            LiveSeatRequest(uid = "r2", roomId = "room_b")
        )

        assertEquals(listOf("m2"), LiveRoomStageCoordinator.resolveRoomScopedMessages("room_b", messages).map { it.id })
        assertEquals(listOf("v2"), LiveRoomStageCoordinator.resolveRoomScopedViewers("room_b", viewers).map { it.uid })
        assertEquals(listOf("u2"), LiveRoomStageCoordinator.resolveRoomScopedSeatReactions("room_b", reactions).map { it.uid })
        assertEquals(listOf("r2"), LiveRoomStageCoordinator.resolveRoomScopedSeatRequests("room_b", requests).map { it.uid })
    }

    @Test
    fun trackSubscriptionDeduplicator_preventsDuplicateSubscriptionsAndHandlesReconnectAndRoomSwitch() {
        val dedup = TrackSubscriptionDeduplicator()
        // Rejects attempts before room is bound
        assertFalse(dedup.shouldSubscribe("room_a", "TR_1", alreadySubscribed = false))

        dedup.resetForRoom("room_a")
        // First unsubscribed track proceeds
        assertTrue(dedup.shouldSubscribe("room_a", "TR_1", alreadySubscribed = false))
        // Duplicate subscribe call for same SID is suppressed
        assertFalse(dedup.shouldSubscribe("room_a", "TR_1", alreadySubscribed = false))
        // Already-subscribed track is recorded and not re-requested
        assertFalse(dedup.shouldSubscribe("room_a", "TR_2", alreadySubscribed = true))
        assertFalse(dedup.shouldSubscribe("room_a", "TR_2", alreadySubscribed = false))
        assertEquals(2, dedup.trackedCount())

        // Unsubscribe frees the SID for future re-subscription
        dedup.markUnsubscribed("TR_1")
        assertTrue(dedup.shouldSubscribe("room_a", "TR_1", alreadySubscribed = false))

        // Reconnect clears in-flight SIDs so regenerated publications subscribe cleanly
        dedup.markRoomReconnected("room_a")
        assertEquals(0, dedup.trackedCount())
        assertTrue(dedup.shouldSubscribe("room_a", "TR_1", alreadySubscribed = false))

        // Cross-room call is rejected; resetting for room_b clears room_a state
        assertFalse(dedup.shouldSubscribe("room_b", "TR_9", alreadySubscribed = false))
        dedup.resetForRoom("room_b")
        assertEquals("room_b", dedup.currentRoomId())
        assertEquals(0, dedup.trackedCount())
        assertTrue(dedup.shouldSubscribe("room_b", "TR_9", alreadySubscribed = false))
    }

    @Test
    fun liveKitAttemptTracker_supersedesRapidRoomJoins() {
        val tracker = LiveKitAttemptTracker()
        val first = tracker.beginAttempt()
        val second = tracker.beginAttempt()
        assertFalse(tracker.isCurrent(first))
        assertTrue(tracker.isCurrent(second))
        tracker.cancelAll()
        assertFalse(tracker.isCurrent(second))
    }
}
