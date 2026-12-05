package com.example

import android.os.Build
import com.example.core.LiveKitRoomController
import com.example.data.model.LiveSeatReaction
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.VANILLA_ICE_CREAM], application = HirayaApplication::class)
class LiveKitSeatReactionTest {

    @Test
    fun encodeAndDecodeSeatReaction_roundTripsAndUsesReceiverClockTimestamp() {
        val original = LiveSeatReaction(
            uid = "uid_zenji",
            roomId = "room_123",
            seatIndex = 2,
            emojiId = "peeking",
            displayName = "Zenji",
            nonce = 42L,
            updatedAt = Timestamp(1000L, 0)
        )
        val encoded = LiveKitRoomController.encodeSeatReactionPayload(original)
        val receiverNowMs = 1_760_000_000_500L
        val decoded = LiveKitRoomController.decodeSeatReactionPayload(
            bytes = encoded,
            expectedRoomId = "room_123",
            senderIdentity = "uid_zenji",
            receivedAtMs = receiverNowMs
        )

        assertNotNull(decoded)
        assertEquals("uid_zenji", decoded!!.uid)
        assertEquals("room_123", decoded.roomId)
        assertEquals(2, decoded.seatIndex)
        assertEquals("peeking", decoded.emojiId)
        assertEquals("Zenji", decoded.displayName)
        assertEquals(42L, decoded.nonce)
        assertEquals(receiverNowMs, decoded.updatedAt?.toDate()?.time)
    }

    @Test
    fun decodeSeatReaction_rejectsWrongRoomSpoofedSenderAndInvalidFields() {
        val validBytes = LiveKitRoomController.encodeSeatReactionPayload(
            LiveSeatReaction(
                uid = "uid_alice",
                roomId = "room_a",
                seatIndex = -1,
                emojiId = "fire",
                displayName = "Alice",
                nonce = 10L
            )
        )

        // Wrong room
        assertNull(
            LiveKitRoomController.decodeSeatReactionPayload(
                bytes = validBytes,
                expectedRoomId = "room_b",
                senderIdentity = "uid_alice"
            )
        )

        // Spoofed sender identity
        assertNull(
            LiveKitRoomController.decodeSeatReactionPayload(
                bytes = validBytes,
                expectedRoomId = "room_a",
                senderIdentity = "uid_bob"
            )
        )

        // Out-of-bounds seat index
        val badSeat = """{"uid":"uid_alice","roomId":"room_a","seatIndex":12,"emojiId":"fire","nonce":10}"""
            .toByteArray(Charsets.UTF_8)
        assertNull(
            LiveKitRoomController.decodeSeatReactionPayload(
                bytes = badSeat,
                expectedRoomId = "room_a",
                senderIdentity = "uid_alice"
            )
        )

        // Blank emojiId
        val blankEmoji = """{"uid":"uid_alice","roomId":"room_a","seatIndex":0,"emojiId":"  ","nonce":10}"""
            .toByteArray(Charsets.UTF_8)
        assertNull(
            LiveKitRoomController.decodeSeatReactionPayload(
                bytes = blankEmoji,
                expectedRoomId = "room_a",
                senderIdentity = "uid_alice"
            )
        )

        // Malformed JSON
        assertNull(
            LiveKitRoomController.decodeSeatReactionPayload(
                bytes = "not-json".toByteArray(Charsets.UTF_8),
                expectedRoomId = "room_a",
                senderIdentity = "uid_alice"
            )
        )
    }

    @Test
    fun mergeSeatReactions_preservesHighestNonceAndIsolatesRoom() {
        val older = LiveSeatReaction(
            uid = "u1",
            roomId = "room_a",
            seatIndex = 1,
            emojiId = "heart",
            nonce = 100L
        )
        val newer = LiveSeatReaction(
            uid = "u1",
            roomId = "room_a",
            seatIndex = 1,
            emojiId = "peeking",
            nonce = 101L
        )
        val otherRoom = LiveSeatReaction(
            uid = "u2",
            roomId = "room_b",
            seatIndex = 0,
            emojiId = "fire",
            nonce = 999L
        )

        val mergedOnce = LiveKitRoomController.mergeSeatReaction(emptyList(), newer)
        val mergedStale = LiveKitRoomController.mergeSeatReaction(mergedOnce, older)
        assertEquals(1, mergedStale.size)
        assertEquals("peeking", mergedStale.first().emojiId)

        val combined = LiveKitRoomController.mergeSeatReactionLists(
            roomId = "room_a",
            localReactions = listOf(newer),
            remoteReactions = listOf(older, otherRoom)
        )
        assertEquals(1, combined.size)
        assertEquals("peeking", combined.first().emojiId)
        assertEquals("u1", combined.first().uid)
    }
}
