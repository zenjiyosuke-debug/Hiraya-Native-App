package com.example.core

import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.UUID

/**
 * Authoritative client-tracked lifecycle of a virtual gift / diamond transaction.
 *
 * Strictly distinguishes:
 * - [SUBMITTING]: Request sent to backend/Firestore with a unique idempotency key; awaiting reply.
 * - [CONFIRMED_SUCCESS]: Authoritative server/Firestore confirmation received. Only now may
 *   celebration animations or success feedback play (diamond balance comes from server stream).
 * - [CONFIRMED_FAILURE]: Authoritative rejection (e.g., insufficient diamonds, muted account,
 *   pre-flight network block). Safe for explicit user retry with a fresh transaction intent.
 * - [PENDING_UNKNOWN]: Request timed out or network dropped mid-flight after dispatch.
 *   Outcome on the server is uncertain — MUST be reconciled against the server before allowing
 *   another submission of the same gift intent so diamonds are never double-deducted.
 */
enum class GiftTransactionStatus {
    SUBMITTING,
    CONFIRMED_SUCCESS,
    CONFIRMED_FAILURE,
    PENDING_UNKNOWN
}

/**
 * Immutable snapshot of a single gift transaction attempt tracked by [GiftTransactionCoordinator].
 */
data class GiftTransactionRecord(
    val idempotencyKey: String,
    val intentSignature: String,
    val senderUid: String,
    val receiverUid: String,
    val roomId: String,
    val giftId: String,
    val giftName: String,
    val giftIcon: String,
    val quantity: Int,
    val totalDiamonds: Int,
    val status: GiftTransactionStatus,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val serverTxId: String = "",
    val message: String = ""
)

/**
 * Server lookup outcome when reconciling a [GiftTransactionStatus.PENDING_UNKNOWN] transaction.
 */
sealed class GiftReconciliationResult {
    data class ConfirmedSuccess(val serverTxId: String, val message: String = "Gift confirmed on server.") : GiftReconciliationResult()
    data class ConfirmedNotApplied(val reason: String = "Previous gift was not processed. You may try again.") : GiftReconciliationResult()
    data class StillUncertain(val reason: String = "Unable to verify gift status yet. Please check your connection and try again.") : GiftReconciliationResult()
}

/**
 * Outcome returned by [GiftTransactionCoordinator.submitGift] describing whether the gift
 * succeeded, was blocked safely without queuing/replaying, failed authoritatively, or is pending
 * server reconciliation.
 */
sealed class GiftExecutionOutcome<out T> {
    data class ConfirmedSuccess<T>(val record: GiftTransactionRecord, val payload: T) : GiftExecutionOutcome<T>()
    data class BlockedNetwork(val message: String, val isWeakConnection: Boolean) : GiftExecutionOutcome<Nothing>()
    data class BlockedDuplicateInFlight(val existing: GiftTransactionRecord) : GiftExecutionOutcome<Nothing>()
    data class BlockedPendingReconciliation(val existing: GiftTransactionRecord) : GiftExecutionOutcome<Nothing>()
    data class ConfirmedFailure(val record: GiftTransactionRecord, val message: String) : GiftExecutionOutcome<Nothing>()
    data class PendingUnknown(val record: GiftTransactionRecord, val message: String) : GiftExecutionOutcome<Nothing>()
}

/**
 * Dedicated transaction-safety coordinator for virtual gift sending & diamond spending.
 *
 * Safety guarantees:
 * 1. Pre-flight check rejects gifts when offline, in grace period, reconnecting, OR on weak
 *    connections (returning [OnlineActionGuard.DEFAULT_WEAK_GIFT_MESSAGE]).
 * 2. Blocked gifts are NEVER queued or auto-replayed when internet connectivity returns.
 * 3. Every submission carries a unique Firestore-rule-safe idempotency key (`gift_<ts>_<hex>`)
 *    satisfying `isValidId()` (`^[a-zA-Z0-9_\-]+$`, <= 128 chars).
 * 4. Duplicate rapid taps for the same sender/receiver/room/gift/qty are rejected while an
 *    attempt is [GiftTransactionStatus.SUBMITTING] or [GiftTransactionStatus.PENDING_UNKNOWN].
 * 5. Mid-flight timeouts or ambiguous IO errors transition to [GiftTransactionStatus.PENDING_UNKNOWN]
 *    — NEVER blindly re-submitting or assuming local deduction.
 * 6. Explicit reconciliation queries authoritative server status before unlocking retries.
 */
class GiftTransactionCoordinator(
    private val networkStateProvider: () -> NetworkAppState,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val submissionTimeoutMs: Long = DEFAULT_SUBMISSION_TIMEOUT_MS,
    private val idGenerator: () -> String = { generateFirestoreSafeGiftTxId(System.currentTimeMillis()) }
) {
    private val lock = Any()
    private val recordsByKey = LinkedHashMap<String, GiftTransactionRecord>()

    private val _latestTransaction = MutableStateFlow<GiftTransactionRecord?>(null)
    val latestTransaction: StateFlow<GiftTransactionRecord?> = _latestTransaction.asStateFlow()

    private val _pendingUnknownTransactions = MutableStateFlow<List<GiftTransactionRecord>>(emptyList())
    val pendingUnknownTransactions: StateFlow<List<GiftTransactionRecord>> = _pendingUnknownTransactions.asStateFlow()

    /**
     * Number of queued transactions awaiting automatic replay — always 0 by design because
     * blocked gifts must NEVER auto-replay upon reconnection.
     */
    val autoReplayQueueSize: Int = 0

    fun getRecord(idempotencyKey: String): GiftTransactionRecord? = synchronized(lock) {
        recordsByKey[idempotencyKey]
    }

    fun getPendingForIntent(intentSignature: String): GiftTransactionRecord? = synchronized(lock) {
        recordsByKey.values.lastOrNull {
            it.intentSignature == intentSignature &&
                (it.status == GiftTransactionStatus.SUBMITTING || it.status == GiftTransactionStatus.PENDING_UNKNOWN)
        }
    }

    suspend fun <T> submitGift(
        senderUid: String,
        receiverUid: String,
        roomId: String,
        giftId: String,
        giftName: String,
        giftIcon: String,
        quantity: Int,
        totalDiamonds: Int,
        isGuestPreview: Boolean = false,
        explicitIdempotencyKey: String? = null,
        executeRemote: suspend (idempotencyKey: String) -> Result<Pair<String, T>>
    ): GiftExecutionOutcome<T> {
        // 1. Strict network pre-check (blocks offline, grace period, reconnecting, AND weak connection).
        //    Blocked gifts are immediately discarded and NEVER queued for auto-replay.
        val permission = OnlineActionGuard.evaluateGiftAction(
            state = networkStateProvider(),
            isGuestPreview = isGuestPreview
        )
        when (permission) {
            is ActionPermissionResult.BlockedWeakConnection -> {
                return GiftExecutionOutcome.BlockedNetwork(
                    message = permission.message,
                    isWeakConnection = true
                )
            }
            is ActionPermissionResult.BlockedOffline -> {
                return GiftExecutionOutcome.BlockedNetwork(
                    message = permission.message,
                    isWeakConnection = false
                )
            }
            is ActionPermissionResult.BlockedReconnecting -> {
                return GiftExecutionOutcome.BlockedNetwork(
                    message = permission.message,
                    isWeakConnection = false
                )
            }
            ActionPermissionResult.Allowed -> Unit
        }

        val safeQty = quantity.coerceIn(1, 999)
        val safeCost = totalDiamonds.coerceAtLeast(1)
        val intentSig = buildIntentSignature(senderUid, receiverUid, roomId, giftId, safeQty)
        val now = clockMs()

        // 2. Single-flight / pending-reconciliation gate (prevents duplicate submissions & double debit)
        val record: GiftTransactionRecord = synchronized(lock) {
            val activeSameKey = explicitIdempotencyKey
                ?.takeIf { it.isNotBlank() }
                ?.let { recordsByKey[it] }
            if (activeSameKey != null) {
                when (activeSameKey.status) {
                    GiftTransactionStatus.SUBMITTING ->
                        return GiftExecutionOutcome.BlockedDuplicateInFlight(activeSameKey)
                    GiftTransactionStatus.PENDING_UNKNOWN ->
                        return GiftExecutionOutcome.BlockedPendingReconciliation(activeSameKey)
                    GiftTransactionStatus.CONFIRMED_SUCCESS ->
                        return GiftExecutionOutcome.BlockedDuplicateInFlight(activeSameKey)
                    GiftTransactionStatus.CONFIRMED_FAILURE -> Unit
                }
            }

            val existingForIntent = recordsByKey.values.lastOrNull {
                it.intentSignature == intentSig &&
                    (it.status == GiftTransactionStatus.SUBMITTING || it.status == GiftTransactionStatus.PENDING_UNKNOWN)
            }
            if (existingForIntent != null) {
                return if (existingForIntent.status == GiftTransactionStatus.SUBMITTING) {
                    GiftExecutionOutcome.BlockedDuplicateInFlight(existingForIntent)
                } else {
                    GiftExecutionOutcome.BlockedPendingReconciliation(existingForIntent)
                }
            }

            val key = sanitizeFirestoreId(explicitIdempotencyKey?.takeIf { it.isNotBlank() } ?: idGenerator())
            GiftTransactionRecord(
                idempotencyKey = key,
                intentSignature = intentSig,
                senderUid = senderUid,
                receiverUid = receiverUid,
                roomId = roomId.trim(),
                giftId = giftId,
                giftName = giftName,
                giftIcon = giftIcon,
                quantity = safeQty,
                totalDiamonds = safeCost,
                status = GiftTransactionStatus.SUBMITTING,
                createdAtMs = now,
                updatedAtMs = now,
                message = "Confirming gift transaction..."
            ).also { storeRecordLocked(it) }
        }

        // 3. Execute remote transaction under strict bounded timeout.
        //    Do NOT deduct diamonds locally or fire animations before authoritative server reply.
        val remoteResult: Result<Pair<String, T>> = try {
            withTimeout(submissionTimeoutMs) {
                executeRemote(record.idempotencyKey)
            }
        } catch (timeout: TimeoutCancellationException) {
            val pending = updateRecord(
                record.idempotencyKey,
                GiftTransactionStatus.PENDING_UNKNOWN,
                message = PENDING_UNKNOWN_MESSAGE
            )
            return GiftExecutionOutcome.PendingUnknown(pending, PENDING_UNKNOWN_MESSAGE)
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Throwable) {
            Result.failure(err)
        }

        return if (remoteResult.isSuccess) {
            val (serverTxId, payload) = remoteResult.getOrThrow()
            val confirmed = updateRecord(
                key = record.idempotencyKey,
                status = GiftTransactionStatus.CONFIRMED_SUCCESS,
                serverTxId = serverTxId.ifBlank { record.idempotencyKey },
                message = "$giftIcon Sent $giftName x$safeQty!"
            )
            GiftExecutionOutcome.ConfirmedSuccess(confirmed, payload)
        } else {
            val err = remoteResult.exceptionOrNull()
            if (isAmbiguousNetworkOutcome(err)) {
                val pending = updateRecord(
                    key = record.idempotencyKey,
                    status = GiftTransactionStatus.PENDING_UNKNOWN,
                    message = PENDING_UNKNOWN_MESSAGE
                )
                GiftExecutionOutcome.PendingUnknown(pending, PENDING_UNKNOWN_MESSAGE)
            } else {
                val reason = err?.message?.takeIf { it.isNotBlank() } ?: "Gift could not be sent."
                val failed = updateRecord(
                    key = record.idempotencyKey,
                    status = GiftTransactionStatus.CONFIRMED_FAILURE,
                    message = reason
                )
                GiftExecutionOutcome.ConfirmedFailure(failed, reason)
            }
        }
    }

    /**
     * Reconciles a [GiftTransactionStatus.PENDING_UNKNOWN] record against the authoritative
     * server/Firestore record. Transitions to [CONFIRMED_SUCCESS] (if server already processed it)
     * or [CONFIRMED_FAILURE] (if server definitively has no record — allowing explicit retry).
     * Never re-submits the gift transaction.
     */
    suspend fun reconcilePendingTransaction(
        idempotencyKey: String,
        serverLookup: suspend (idempotencyKey: String) -> GiftReconciliationResult
    ): GiftTransactionRecord? {
        val current = getRecord(idempotencyKey) ?: return null
        if (current.status != GiftTransactionStatus.PENDING_UNKNOWN) return current

        val permission = OnlineActionGuard.evaluateStandardAction(networkStateProvider())
        if (!permission.isAllowed) {
            return updateRecord(
                key = idempotencyKey,
                status = GiftTransactionStatus.PENDING_UNKNOWN,
                message = permission.blockedMessageOrNull() ?: OnlineActionGuard.DEFAULT_OFFLINE_MESSAGE
            )
        }

        val outcome = try {
            withTimeout(DEFAULT_RECONCILE_TIMEOUT_MS) {
                serverLookup(idempotencyKey)
            }
        } catch (ce: CancellationException) {
            if (ce is TimeoutCancellationException) {
                GiftReconciliationResult.StillUncertain()
            } else {
                throw ce
            }
        } catch (_: Exception) {
            GiftReconciliationResult.StillUncertain()
        }

        return when (outcome) {
            is GiftReconciliationResult.ConfirmedSuccess -> updateRecord(
                key = idempotencyKey,
                status = GiftTransactionStatus.CONFIRMED_SUCCESS,
                serverTxId = outcome.serverTxId.ifBlank { idempotencyKey },
                message = outcome.message
            )
            is GiftReconciliationResult.ConfirmedNotApplied -> updateRecord(
                key = idempotencyKey,
                status = GiftTransactionStatus.CONFIRMED_FAILURE,
                message = outcome.reason
            )
            is GiftReconciliationResult.StillUncertain -> updateRecord(
                key = idempotencyKey,
                status = GiftTransactionStatus.PENDING_UNKNOWN,
                message = outcome.reason
            )
        }
    }

    fun dismissLatestBanner() {
        val current = _latestTransaction.value ?: return
        if (current.status == GiftTransactionStatus.CONFIRMED_SUCCESS ||
            current.status == GiftTransactionStatus.CONFIRMED_FAILURE
        ) {
            _latestTransaction.value = null
        }
    }

    private fun updateRecord(
        key: String,
        status: GiftTransactionStatus,
        serverTxId: String? = null,
        message: String
    ): GiftTransactionRecord = synchronized(lock) {
        val prev = recordsByKey[key] ?: error("Unknown gift transaction key: $key")
        val updated = prev.copy(
            status = status,
            serverTxId = serverTxId ?: prev.serverTxId,
            message = message,
            updatedAtMs = clockMs()
        )
        storeRecordLocked(updated)
        updated
    }

    private fun storeRecordLocked(record: GiftTransactionRecord) {
        recordsByKey[record.idempotencyKey] = record
        while (recordsByKey.size > MAX_RETAINED_RECORDS) {
            val oldestKey = recordsByKey.entries.firstOrNull {
                it.value.status != GiftTransactionStatus.SUBMITTING &&
                    it.value.status != GiftTransactionStatus.PENDING_UNKNOWN
            }?.key ?: break
            recordsByKey.remove(oldestKey)
        }
        _latestTransaction.value = record
        _pendingUnknownTransactions.value = recordsByKey.values.filter {
            it.status == GiftTransactionStatus.PENDING_UNKNOWN
        }
    }

    companion object {
        const val DEFAULT_SUBMISSION_TIMEOUT_MS = 12_000L
        const val DEFAULT_RECONCILE_TIMEOUT_MS = 8_000L
        private const val MAX_RETAINED_RECORDS = 64

        const val PENDING_UNKNOWN_MESSAGE =
            "Gift status is pending confirmation due to a connection issue. Tap Check Status before sending again."

        fun buildIntentSignature(
            senderUid: String,
            receiverUid: String,
            roomId: String,
            giftId: String,
            quantity: Int
        ): String = "${senderUid.trim()}|${receiverUid.trim()}|${roomId.trim()}|${giftId.trim()}|$quantity"

        fun generateFirestoreSafeGiftTxId(timestampMs: Long = System.currentTimeMillis()): String {
            val randomHex = UUID.randomUUID().toString().replace("-", "").take(12)
            return "gift_${timestampMs}_$randomHex"
        }

        fun sanitizeFirestoreId(raw: String): String {
            val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(96)
            return cleaned.ifBlank { generateFirestoreSafeGiftTxId() }
        }

        /**
         * Determines whether a failure happened after dispatch with an uncertain server outcome
         * (timeout / socket drop / Firestore UNAVAILABLE or DEADLINE_EXCEEDED).
         *
         * Explicit pre-flight blocks ([OfflineNetworkException], [WeakNetworkException]),
         * validation errors ([IllegalArgumentException]), and authoritative permission/balance
         * rejections return `false` so they are classified as [GiftTransactionStatus.CONFIRMED_FAILURE].
         */
        fun isAmbiguousNetworkOutcome(error: Throwable?): Boolean {
            if (error == null) return false
            if (error is OfflineNetworkException || error is WeakNetworkException) return false
            if (error is IllegalArgumentException) return false

            var cursor: Throwable? = error
            var depth = 0
            while (cursor != null && depth < 8) {
                when (cursor) {
                    is OfflineNetworkException,
                    is WeakNetworkException,
                    is IllegalArgumentException -> return false
                    is TimeoutCancellationException,
                    is SocketTimeoutException -> return true
                    is UnknownHostException -> return true
                    is IOException -> return true
                    is FirebaseFirestoreException -> {
                        return cursor.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ||
                            cursor.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                            cursor.code == FirebaseFirestoreException.Code.UNKNOWN ||
                            cursor.code == FirebaseFirestoreException.Code.ABORTED
                    }
                }
                val msg = cursor.message.orEmpty().lowercase()
                if (msg.contains("timed out") ||
                    msg.contains("timeout") ||
                    msg.contains("deadline_exceeded") ||
                    msg.contains("connection reset") ||
                    msg.contains("broken pipe") ||
                    msg.contains("http 502") ||
                    msg.contains("http 503") ||
                    msg.contains("http 504")
                ) {
                    return true
                }
                cursor = cursor.cause
                depth++
            }
            return false
        }
    }
}
