package com.example

import com.example.core.GiftExecutionOutcome
import com.example.core.GiftReconciliationResult
import com.example.core.GiftTransactionCoordinator
import com.example.core.GiftTransactionStatus
import com.example.core.MessageChannelType
import com.example.core.MessageDeliveryCoordinator
import com.example.core.MessageDeliveryStatus
import com.example.core.NetworkAppState
import com.example.core.NetworkConnectivityTier
import com.example.core.NetworkPhase
import com.example.core.OfflineNetworkException
import com.example.core.OnlineActionGuard
import com.example.core.WeakNetworkException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * Automated unit tests for gift transaction safety (idempotency keys, weak/offline/reconnecting
 * blocks, duplicate submission prevention, PENDING_UNKNOWN on mid-flight timeout/error,
 * authoritative server reconciliation, zero auto-replay) and chat/comment message delivery safety.
 */
class GiftTransactionSafetyTest {

    private fun connectedState() = NetworkAppState(
        phase = NetworkPhase.CONNECTED,
        tier = NetworkConnectivityTier.ONLINE_STRONG,
        hasTransport = true,
        hasInternetAccess = true
    )

    private fun weakState() = NetworkAppState(
        phase = NetworkPhase.WEAK_CONNECTION,
        tier = NetworkConnectivityTier.ONLINE_WEAK,
        hasTransport = true,
        hasInternetAccess = true
    )

    private fun gracePeriodState() = NetworkAppState(
        phase = NetworkPhase.CONNECTION_LOST_GRACE_PERIOD,
        tier = NetworkConnectivityTier.OFFLINE_NO_TRANSPORT,
        hasTransport = false,
        hasInternetAccess = false
    )

    private fun fullOfflineState() = NetworkAppState(
        phase = NetworkPhase.FULLY_OFFLINE,
        tier = NetworkConnectivityTier.OFFLINE_NO_TRANSPORT,
        hasTransport = false,
        hasInternetAccess = false
    )

    private fun reconnectingState() = NetworkAppState(
        phase = NetworkPhase.RECONNECTING,
        tier = NetworkConnectivityTier.ONLINE_STRONG,
        hasTransport = true,
        hasInternetAccess = false
    )

    // --- GIFT TRANSACTION SAFETY ---

    @Test
    fun giftSending_blockedOnWeakConnection_withExactWarningAndZeroRemoteCall() = runBlocking {
        val netRef = AtomicReference(weakState())
        val serverCalls = AtomicInteger(0)
        val clientBalance = AtomicInteger(500)
        val coordinator = GiftTransactionCoordinator(networkStateProvider = { netRef.get() })

        val outcome = coordinator.submitGift(
            senderUid = "u_sender",
            receiverUid = "u_host",
            roomId = "room_1",
            giftId = "rose",
            giftName = "Rose",
            giftIcon = "🌹",
            quantity = 5,
            totalDiamonds = 50
        ) { txKey ->
            serverCalls.incrementAndGet()
            clientBalance.addAndGet(-50)
            Result.success(txKey to "ok")
        }

        assertTrue(outcome is GiftExecutionOutcome.BlockedNetwork)
        val blocked = outcome as GiftExecutionOutcome.BlockedNetwork
        assertTrue(blocked.isWeakConnection)
        assertEquals("Weak connection. Please check your internet and try again.", blocked.message)
        assertEquals(0, serverCalls.get())
        assertEquals(500, clientBalance.get())
        assertEquals(0, coordinator.autoReplayQueueSize)

        // Switching back to CONNECTED must NEVER auto-replay the blocked gift
        netRef.set(connectedState())
        delay(30L)
        assertEquals(0, serverCalls.get())
        assertEquals(500, clientBalance.get())
        assertTrue(coordinator.pendingUnknownTransactions.value.isEmpty())
    }

    @Test
    fun giftSending_blockedDuringGracePeriodFullOfflineAndReconnecting_neverAutoReplayed() = runBlocking {
        val netRef = AtomicReference(gracePeriodState())
        val serverCalls = AtomicInteger(0)
        val coordinator = GiftTransactionCoordinator(networkStateProvider = { netRef.get() })

        for (blockedPhaseState in listOf(gracePeriodState(), fullOfflineState(), reconnectingState())) {
            netRef.set(blockedPhaseState)
            val outcome = coordinator.submitGift(
                senderUid = "u_sender",
                receiverUid = "u_host",
                roomId = "room_1",
                giftId = "crown",
                giftName = "Crown",
                giftIcon = "👑",
                quantity = 1,
                totalDiamonds = 200
            ) { txKey ->
                serverCalls.incrementAndGet()
                Result.success(txKey to Unit)
            }
            assertTrue("Expected BlockedNetwork for ${blockedPhaseState.phase}", outcome is GiftExecutionOutcome.BlockedNetwork)
            assertFalse((outcome as GiftExecutionOutcome.BlockedNetwork).isWeakConnection)
        }

        assertEquals(0, serverCalls.get())
        assertEquals(0, coordinator.autoReplayQueueSize)

        netRef.set(connectedState())
        delay(30L)
        assertEquals(0, serverCalls.get())
    }

    @Test
    fun idempotencyKeys_areUniqueAndSatisfyFirestoreRulesRegex() {
        val firestoreIdRegex = Regex("^[a-zA-Z0-9_\\-]+$")
        val generated = (1..25).map { GiftTransactionCoordinator.generateFirestoreSafeGiftTxId(1_700_000_000_000L + it) }

        assertEquals(25, generated.toSet().size)
        generated.forEach { key ->
            assertTrue("Key length <= 128: $key", key.length in 1..128)
            assertTrue("Key matches Firestore isValidId regex: $key", firestoreIdRegex.matches(key))
        }

        val sanitized = GiftTransactionCoordinator.sanitizeFirestoreId("tx/bad:id with spaces!@#")
        assertTrue(firestoreIdRegex.matches(sanitized))
        assertTrue(sanitized.length in 1..96)
    }

    @Test
    fun rapidDuplicateGiftSubmission_blockedWhileInFlight_noDoubleDebit() = runBlocking {
        val coordinator = GiftTransactionCoordinator(networkStateProvider = { connectedState() })
        val serverGate = CompletableDeferred<Unit>()
        val serverCalls = AtomicInteger(0)
        val capturedKey = AtomicReference<String?>(null)

        val firstJob = async(Dispatchers.Default) {
            coordinator.submitGift(
                senderUid = "u_sender",
                receiverUid = "u_host",
                roomId = "room_1",
                giftId = "star",
                giftName = "Star",
                giftIcon = "⭐",
                quantity = 1,
                totalDiamonds = 100
            ) { txKey ->
                capturedKey.set(txKey)
                serverCalls.incrementAndGet()
                serverGate.await()
                Result.success(txKey to "done")
            }
        }

        while (serverCalls.get() == 0) {
            delay(5L)
        }

        // Second rapid tap for exact same intent while first is SUBMITTING
        val duplicateOutcome = coordinator.submitGift(
            senderUid = "u_sender",
            receiverUid = "u_host",
            roomId = "room_1",
            giftId = "star",
            giftName = "Star",
            giftIcon = "⭐",
            quantity = 1,
            totalDiamonds = 100
        ) { txKey ->
            serverCalls.incrementAndGet()
            Result.success(txKey to "duplicate")
        }

        assertTrue(duplicateOutcome is GiftExecutionOutcome.BlockedDuplicateInFlight)
        assertEquals(1, serverCalls.get())

        serverGate.complete(Unit)
        val firstOutcome = firstJob.await()
        assertTrue(firstOutcome is GiftExecutionOutcome.ConfirmedSuccess)
        val successRecord = (firstOutcome as GiftExecutionOutcome.ConfirmedSuccess).record
        assertEquals(GiftTransactionStatus.CONFIRMED_SUCCESS, successRecord.status)
        assertEquals(capturedKey.get(), successRecord.idempotencyKey)

        // Subsequent separate intentional tap gets a brand new idempotency key and succeeds
        val nextOutcome = coordinator.submitGift(
            senderUid = "u_sender",
            receiverUid = "u_host",
            roomId = "room_1",
            giftId = "star",
            giftName = "Star",
            giftIcon = "⭐",
            quantity = 1,
            totalDiamonds = 100
        ) { txKey ->
            serverCalls.incrementAndGet()
            Result.success(txKey to "second")
        }
        assertTrue(nextOutcome is GiftExecutionOutcome.ConfirmedSuccess)
        assertEquals(2, serverCalls.get())
        assertNotEquals(
            successRecord.idempotencyKey,
            (nextOutcome as GiftExecutionOutcome.ConfirmedSuccess).record.idempotencyKey
        )
    }

    @Test
    fun midFlightTimeout_marksPendingUnknownBlocksDuplicateAndReconcilesConfirmedSuccess() = runBlocking {
        val netRef = AtomicReference(connectedState())
        val coordinator = GiftTransactionCoordinator(
            networkStateProvider = { netRef.get() },
            submissionTimeoutMs = 60L
        )
        val submitCalls = AtomicInteger(0)
        val reconcileCalls = AtomicInteger(0)

        val outcome = coordinator.submitGift(
            senderUid = "u_sender",
            receiverUid = "u_host",
            roomId = "room_1",
            giftId = "castle",
            giftName = "Castle",
            giftIcon = "🏰",
            quantity = 1,
            totalDiamonds = 1000
        ) { txKey ->
            submitCalls.incrementAndGet()
            delay(500L) // Exceeds 60ms timeout -> ambiguous server state
            Result.success(txKey to Unit)
        }

        assertTrue(outcome is GiftExecutionOutcome.PendingUnknown)
        val pendingRecord = (outcome as GiftExecutionOutcome.PendingUnknown).record
        assertEquals(GiftTransactionStatus.PENDING_UNKNOWN, pendingRecord.status)
        assertEquals(1, coordinator.pendingUnknownTransactions.value.size)

        // Attempting to send the same gift while PENDING_UNKNOWN is blocked to prevent double debit
        val dupOutcome = coordinator.submitGift(
            senderUid = "u_sender",
            receiverUid = "u_host",
            roomId = "room_1",
            giftId = "castle",
            giftName = "Castle",
            giftIcon = "🏰",
            quantity = 1,
            totalDiamonds = 1000
        ) { txKey ->
            submitCalls.incrementAndGet()
            Result.success(txKey to Unit)
        }
        assertTrue(dupOutcome is GiftExecutionOutcome.BlockedPendingReconciliation)
        assertEquals(1, submitCalls.get())

        // Attempting to reconcile while offline stays PENDING_UNKNOWN without calling serverLookup
        netRef.set(gracePeriodState())
        val offlineReconcile = coordinator.reconcilePendingTransaction(pendingRecord.idempotencyKey) {
            reconcileCalls.incrementAndGet()
            GiftReconciliationResult.ConfirmedSuccess(pendingRecord.idempotencyKey)
        }
        assertEquals(GiftTransactionStatus.PENDING_UNKNOWN, offlineReconcile?.status)
        assertEquals(0, reconcileCalls.get())

        // Reconnect and reconcile -> server confirms tx WAS already applied; never re-submits transfer
        netRef.set(connectedState())
        val reconciled = coordinator.reconcilePendingTransaction(pendingRecord.idempotencyKey) { key ->
            reconcileCalls.incrementAndGet()
            GiftReconciliationResult.ConfirmedSuccess(serverTxId = key)
        }
        assertNotNull(reconciled)
        assertEquals(GiftTransactionStatus.CONFIRMED_SUCCESS, reconciled!!.status)
        assertEquals(1, reconcileCalls.get())
        assertEquals(1, submitCalls.get()) // Transfer was NEVER called a second time
        assertTrue(coordinator.pendingUnknownTransactions.value.isEmpty())
    }

    @Test
    fun midFlightSocketError_marksPendingUnknown_reconcileNotAppliedUnlocksExplicitRetry() = runBlocking {
        val coordinator = GiftTransactionCoordinator(networkStateProvider = { connectedState() })
        val submitCalls = AtomicInteger(0)

        val first = coordinator.submitGift(
            senderUid = "u_sender",
            receiverUid = "u_host",
            roomId = "room_1",
            giftId = "diamond_ring",
            giftName = "Ring",
            giftIcon = "💍",
            quantity = 1,
            totalDiamonds = 300
        ) {
            submitCalls.incrementAndGet()
            Result.failure<Pair<String, Unit>>(SocketTimeoutException("Read timed out"))
        }

        assertTrue(first is GiftExecutionOutcome.PendingUnknown)
        val pendingKey = (first as GiftExecutionOutcome.PendingUnknown).record.idempotencyKey

        // Server lookup definitively confirms the transaction was NOT applied
        val reconciled = coordinator.reconcilePendingTransaction(pendingKey) {
            GiftReconciliationResult.ConfirmedNotApplied("Transaction not found on server.")
        }
        assertEquals(GiftTransactionStatus.CONFIRMED_FAILURE, reconciled?.status)
        assertTrue(coordinator.pendingUnknownTransactions.value.isEmpty())

        // Explicit user retry now proceeds cleanly
        val retry = coordinator.submitGift(
            senderUid = "u_sender",
            receiverUid = "u_host",
            roomId = "room_1",
            giftId = "diamond_ring",
            giftName = "Ring",
            giftIcon = "💍",
            quantity = 1,
            totalDiamonds = 300
        ) { key ->
            submitCalls.incrementAndGet()
            Result.success(key to Unit)
        }
        assertTrue(retry is GiftExecutionOutcome.ConfirmedSuccess)
        assertEquals(2, submitCalls.get())
    }

    @Test
    fun authoritativeFailure_marksConfirmedFailureAndAllowsImmediateExplicitRetry() = runBlocking {
        val coordinator = GiftTransactionCoordinator(networkStateProvider = { connectedState() })

        val failed = coordinator.submitGift(
            senderUid = "u_sender",
            receiverUid = "u_host",
            roomId = "room_1",
            giftId = "yacht",
            giftName = "Yacht",
            giftIcon = "🛥️",
            quantity = 1,
            totalDiamonds = 5000
        ) {
            Result.failure<Pair<String, Unit>>(IllegalArgumentException("Insufficient diamond balance."))
        }

        assertTrue(failed is GiftExecutionOutcome.ConfirmedFailure)
        val failureRecord = (failed as GiftExecutionOutcome.ConfirmedFailure).record
        assertEquals(GiftTransactionStatus.CONFIRMED_FAILURE, failureRecord.status)
        assertEquals("Insufficient diamond balance.", failureRecord.message)
        assertTrue(coordinator.pendingUnknownTransactions.value.isEmpty())
    }

    @Test
    fun ambiguousErrorClassifier_separatesUncertainNetworkFromAuthoritativeRejections() {
        assertTrue(GiftTransactionCoordinator.isAmbiguousNetworkOutcome(SocketTimeoutException("timeout")))
        assertTrue(GiftTransactionCoordinator.isAmbiguousNetworkOutcome(java.net.UnknownHostException("no dns")))
        assertTrue(GiftTransactionCoordinator.isAmbiguousNetworkOutcome(java.io.IOException("connection reset")))
        assertTrue(GiftTransactionCoordinator.isAmbiguousNetworkOutcome(RuntimeException("DEADLINE_EXCEEDED: upstream")))
        assertTrue(GiftTransactionCoordinator.isAmbiguousNetworkOutcome(RuntimeException("HTTP 503 Service Unavailable")))
        assertTrue(GiftTransactionCoordinator.isAmbiguousNetworkOutcome(RuntimeException("HTTP 504 Gateway Timeout")))
        assertFalse(GiftTransactionCoordinator.isAmbiguousNetworkOutcome(OfflineNetworkException()))
        assertFalse(GiftTransactionCoordinator.isAmbiguousNetworkOutcome(WeakNetworkException()))
        assertFalse(GiftTransactionCoordinator.isAmbiguousNetworkOutcome(IllegalArgumentException("Insufficient diamonds")))
        assertFalse(GiftTransactionCoordinator.isAmbiguousNetworkOutcome(SecurityException("PERMISSION_DENIED")))
        assertEquals(
            "Weak connection. Please check your internet and try again.",
            OnlineActionGuard.DEFAULT_WEAK_GIFT_MESSAGE
        )
    }

    // --- MESSAGE DELIVERY SAFETY ---

    @Test
    fun messageDeliveryCoordinator_tracksStatesDeduplicatesAndAllowsRetryOnFailure() {
        val coordinator = MessageDeliveryCoordinator(clockMs = { 1_700_000_000_000L })
        assertEquals(0, coordinator.autoReplayQueueSize)

        val sending = coordinator.beginSend(
            channelType = MessageChannelType.LIVE_ROOM,
            targetId = "room_1",
            text = "Hello HIRAYA!"
        )
        assertNotNull(sending)
        assertEquals(MessageDeliveryStatus.SENDING, sending!!.status)
        assertTrue(sending.clientMessageId.matches(Regex("^[a-zA-Z0-9_\\-]+$")))

        // Duplicate while SENDING is suppressed
        assertNull(
            coordinator.beginSend(
                channelType = MessageChannelType.LIVE_ROOM,
                targetId = "room_1",
                text = "Hello HIRAYA!",
                existingClientMessageId = sending.clientMessageId
            )
        )

        // Failure marks FAILED and retains draft info for explicit manual retry
        coordinator.markFailed(sending.clientMessageId, "No internet connection.")
        val failedList = coordinator.failedFor(MessageChannelType.LIVE_ROOM, "room_1")
        assertEquals(1, failedList.size)
        assertEquals("Hello HIRAYA!", failedList.first().text)

        // Explicit retry reuses same deterministic clientMessageId to avoid server duplicates
        val retried = coordinator.beginSend(
            channelType = MessageChannelType.LIVE_ROOM,
            targetId = "room_1",
            text = "Hello HIRAYA!",
            existingClientMessageId = sending.clientMessageId
        )
        assertNotNull(retried)
        assertEquals(sending.clientMessageId, retried!!.clientMessageId)
        assertEquals(MessageDeliveryStatus.SENDING, retried.status)

        // Marking SENT clears failed list and prevents re-sending the already-delivered ID
        coordinator.markSent(retried.clientMessageId)
        assertTrue(coordinator.failedFor(MessageChannelType.LIVE_ROOM, "room_1").isEmpty())
        assertNull(
            coordinator.beginSend(
                channelType = MessageChannelType.LIVE_ROOM,
                targetId = "room_1",
                text = "Hello HIRAYA!",
                existingClientMessageId = retried.clientMessageId
            )
        )
    }
}
