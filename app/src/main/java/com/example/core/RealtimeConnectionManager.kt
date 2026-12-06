package com.example.core

import androidx.compose.runtime.compositionLocalOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.min

/**
 * Five explicit application-wide connection states separating internet connectivity from actual
 * HIRAYA backend / LiveKit server availability.
 */
enum class AppConnectionState {
    CONNECTED,
    CONNECTING,
    RECONNECTING,
    OFFLINE,
    SERVER_UNAVAILABLE
}

/**
 * Explicit real-time voice session status inside Live Rooms.
 */
enum class VoiceConnectionState {
    IDLE,
    INITIALIZING,
    ACTIVE,
    MUTED,
    RECOVERING,
    PERMISSION_REQUIRED,
    ERROR
}

/**
 * Observed real-time API backend health metrics gathered strictly from actual HTTP responses.
 */
data class ApiHealthSnapshot(
    val isAvailable: Boolean = true,
    val consecutiveFailures: Int = 0,
    val lastLatencyMs: Long = 0L,
    val averageLatencyMs: Long = 0L,
    val isSlow: Boolean = false,
    val lastHttpStatus: Int? = null,
    val lastErrorReason: String = "",
    val lastUpdatedAtMs: Long = 0L
)

/**
 * Real in-flight asynchronous operation tracked by [RealtimeConnectionManager].
 * Always added right before real work starts and cleared strictly in `finally`.
 */
data class ActiveLoadingOperation(
    val key: String,
    val label: String,
    val startedAtMs: Long,
    val isEssential: Boolean = false
)

/**
 * Unified snapshot combining transport/internet connectivity, API server availability & RTT,
 * LiveKit WebSocket/room state, voice connection status, message delivery queue counts, and
 * active real-time loading operations.
 */
data class RealtimeConnectionSnapshot(
    val overallState: AppConnectionState = AppConnectionState.CONNECTED,
    val networkState: NetworkAppState = NetworkAppState(),
    val apiHealth: ApiHealthSnapshot = ApiHealthSnapshot(),
    val liveKitStatus: LiveKitStatus = LiveKitStatus.IDLE,
    val voiceState: VoiceConnectionState = VoiceConnectionState.IDLE,
    val activeOperations: List<ActiveLoadingOperation> = emptyList(),
    val pendingMessageCount: Int = 0,
    val failedMessageCount: Int = 0,
    val reconnectAttempt: Int = 0
) {
    val isAnyEssentialLoading: Boolean
        get() = activeOperations.any { it.isEssential }

    val isAnyLoading: Boolean
        get() = activeOperations.isNotEmpty()

    val isServerUnavailable: Boolean
        get() = overallState == AppConnectionState.SERVER_UNAVAILABLE

    val isServerSlow: Boolean
        get() = apiHealth.isSlow && overallState == AppConnectionState.CONNECTED
}

val LocalRealtimeConnectionSnapshot = compositionLocalOf { RealtimeConnectionSnapshot() }

/**
 * Centralized real-time connection & global loading manager.
 *
 * Wraps the existing [NetworkConnectivityMonitor] without duplicating system callbacks, and adds:
 * - Actual API server reachability + rolling response-time latency (distinguishing active Wi-Fi
 *   from an unavailable or degraded backend server).
 * - LiveKit WebSocket/room & voice session state aggregation.
 * - Real-time operation loading registry (never driven by arbitrary timers or fake progress).
 * - Single-flight request deduplication (`runDeduplicated`) and exponential backoff calculation.
 */
class RealtimeConnectionManager(
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val lock = Any()
    private val activeOps = LinkedHashMap<String, ActiveLoadingOperation>()
    private val recentLatencies = ArrayDeque<Long>(LATENCY_WINDOW_SIZE)
    private val inFlightDeferreds = ConcurrentHashMap<String, Deferred<Any?>>()

    private val _snapshot = MutableStateFlow(RealtimeConnectionSnapshot())
    val snapshot: StateFlow<RealtimeConnectionSnapshot> = _snapshot.asStateFlow()

    val currentSnapshot: RealtimeConnectionSnapshot
        get() = _snapshot.value

    fun updateNetworkState(networkState: NetworkAppState) {
        synchronized(lock) {
            val prev = _snapshot.value
            // If network just recovered, clear stale server-error lockout so recovery can re-verify cleanly
            val nextApi = if (
                networkState.hasInternetAccess &&
                (networkState.reloadGeneration > prev.networkState.reloadGeneration ||
                    networkState.reconnectionGeneration > prev.networkState.reconnectionGeneration)
            ) {
                prev.apiHealth.copy(isAvailable = true, consecutiveFailures = 0, lastErrorReason = "")
            } else {
                prev.apiHealth
            }
            publishLocked(
                prev.copy(
                    networkState = networkState,
                    apiHealth = nextApi
                )
            )
        }
    }

    fun updateLiveKitState(
        status: LiveKitStatus,
        voiceState: VoiceConnectionState = _snapshot.value.voiceState,
        reconnectAttempt: Int = _snapshot.value.reconnectAttempt
    ) {
        synchronized(lock) {
            val prev = _snapshot.value
            val normalizedAttempt = if (status == LiveKitStatus.CONNECTED || status == LiveKitStatus.IDLE) {
                0
            } else {
                reconnectAttempt.coerceAtLeast(0)
            }
            publishLocked(
                prev.copy(
                    liveKitStatus = status,
                    voiceState = voiceState,
                    reconnectAttempt = normalizedAttempt
                )
            )
        }
    }

    fun updateMessageDeliveryCounts(records: List<OutgoingMessageRecord>) {
        val pending = records.count { it.status == MessageDeliveryStatus.SENDING }
        val failed = records.count { it.status == MessageDeliveryStatus.FAILED }
        val cur = _snapshot.value
        if (cur.pendingMessageCount == pending && cur.failedMessageCount == failed) return
        synchronized(lock) {
            publishLocked(
                _snapshot.value.copy(
                    pendingMessageCount = pending,
                    failedMessageCount = failed
                )
            )
        }
    }

    fun recordApiSuccess(latencyMs: Long, httpStatus: Int? = 200) {
        val safeLatency = latencyMs.coerceAtLeast(0L)
        val now = clockMs()
        synchronized(lock) {
            if (recentLatencies.size >= LATENCY_WINDOW_SIZE) {
                recentLatencies.removeFirst()
            }
            recentLatencies.addLast(safeLatency)
            val avg = if (recentLatencies.isEmpty()) safeLatency else recentLatencies.sum() / recentLatencies.size
            val slow = avg >= SLOW_SERVER_LATENCY_MS || safeLatency >= VERY_SLOW_REQUEST_MS
            val nextApi = ApiHealthSnapshot(
                isAvailable = true,
                consecutiveFailures = 0,
                lastLatencyMs = safeLatency,
                averageLatencyMs = avg,
                isSlow = slow,
                lastHttpStatus = httpStatus,
                lastErrorReason = "",
                lastUpdatedAtMs = now
            )
            publishLocked(_snapshot.value.copy(apiHealth = nextApi))
        }
    }

    /**
     * Records an API request failure. Only server-side 5xx, timeouts, and unreachable-host errors
     * while the device actually has internet access flip [ApiHealthSnapshot.isAvailable] to `false`
     * (4xx validation/auth errors prove the server IS reachable and keep it available).
     */
    fun recordApiFailure(
        latencyMs: Long,
        httpStatus: Int? = null,
        isServerError: Boolean = false,
        isTimeout: Boolean = false,
        isTransportError: Boolean = false,
        reason: String = ""
    ) {
        val safeLatency = latencyMs.coerceAtLeast(0L)
        val now = clockMs()
        synchronized(lock) {
            val prev = _snapshot.value
            val isServerReachable4xx = httpStatus != null && httpStatus in 400..499
            if (isServerReachable4xx) {
                // Server responded quickly with a client/validation/auth status: server IS online.
                val nextApi = prev.apiHealth.copy(
                    isAvailable = true,
                    consecutiveFailures = 0,
                    lastLatencyMs = safeLatency,
                    lastHttpStatus = httpStatus,
                    lastErrorReason = "",
                    lastUpdatedAtMs = now
                )
                publishLocked(prev.copy(apiHealth = nextApi))
                return
            }

            if (!isServerError && !isTimeout && !isTransportError) {
                return
            }
            val nextFailures = prev.apiHealth.consecutiveFailures + 1
            val markUnavailable = prev.networkState.hasInternetAccess &&
                (isServerError || nextFailures >= SERVER_UNAVAILABLE_FAILURE_THRESHOLD)
            val nextApi = prev.apiHealth.copy(
                isAvailable = if (markUnavailable) false else prev.apiHealth.isAvailable,
                consecutiveFailures = nextFailures,
                lastLatencyMs = safeLatency,
                isSlow = isTimeout || prev.apiHealth.isSlow,
                lastHttpStatus = httpStatus,
                lastErrorReason = reason.take(140),
                lastUpdatedAtMs = now
            )
            publishLocked(prev.copy(apiHealth = nextApi))
        }
    }

    fun beginOperation(key: String, label: String, isEssential: Boolean = false) {
        if (key.isBlank()) return
        synchronized(lock) {
            activeOps[key] = ActiveLoadingOperation(
                key = key,
                label = label,
                startedAtMs = clockMs(),
                isEssential = isEssential
            )
            publishLocked(_snapshot.value.copy(activeOperations = activeOps.values.toList()))
        }
    }

    fun endOperation(key: String) {
        if (key.isBlank()) return
        synchronized(lock) {
            if (activeOps.remove(key) != null) {
                publishLocked(_snapshot.value.copy(activeOperations = activeOps.values.toList()))
            }
        }
    }

    fun isOperationActive(key: String): Boolean = synchronized(lock) {
        activeOps.containsKey(key)
    }

    /**
     * Executes [block] while tracking real operation loading state and deduplicating concurrent
     * calls with the same [key]. If the owning caller cancels while another caller is awaiting the
     * shared [Deferred], the still-active caller transparently retries instead of failing with a
     * foreign [CancellationException]. Completion always removes the loading entry inside `finally`.
     */
    @Suppress("UNCHECKED_CAST")
    suspend fun <T> runDeduplicated(
        key: String,
        label: String,
        isEssential: Boolean = false,
        block: suspend () -> T
    ): T {
        while (true) {
            val existing = inFlightDeferreds[key]
            if (existing != null && existing.isActive) {
                try {
                    return existing.await() as T
                } catch (e: CancellationException) {
                    if (!currentCoroutineContext().isActive) throw e
                    inFlightDeferreds.remove(key, existing)
                    continue
                }
            }
            var shouldRetryForeignCancel = false
            val outcome = coroutineScope {
                val created = async {
                    beginOperation(key = key, label = label, isEssential = isEssential)
                    try {
                        block() as Any?
                    } finally {
                        endOperation(key)
                    }
                }
                val raced = inFlightDeferreds.putIfAbsent(key, created)
                if (raced != null && raced.isActive) {
                    created.cancel()
                    try {
                        raced.await()
                    } catch (e: CancellationException) {
                        if (!currentCoroutineContext().isActive) throw e
                        inFlightDeferreds.remove(key, raced)
                        shouldRetryForeignCancel = true
                        null
                    }
                } else {
                    if (raced != null) {
                        inFlightDeferreds[key] = created
                    }
                    try {
                        created.await()
                    } catch (e: CancellationException) {
                        created.cancel(e)
                        throw e
                    } finally {
                        inFlightDeferreds.remove(key, created)
                    }
                }
            }
            if (!shouldRetryForeignCancel) {
                return outcome as T
            }
        }
    }

    private fun publishLocked(candidate: RealtimeConnectionSnapshot) {
        val overall = computeOverallState(
            networkState = candidate.networkState,
            apiHealth = candidate.apiHealth,
            liveKitStatus = candidate.liveKitStatus,
            reconnectAttempt = candidate.reconnectAttempt
        )
        _snapshot.value = candidate.copy(overallState = overall)
    }

    companion object {
        private const val LATENCY_WINDOW_SIZE = 8
        const val SLOW_SERVER_LATENCY_MS = 1_800L
        const val VERY_SLOW_REQUEST_MS = 3_500L
        const val SERVER_UNAVAILABLE_FAILURE_THRESHOLD = 2
        const val DEFAULT_BACKOFF_BASE_MS = 1_000L
        const val DEFAULT_BACKOFF_MAX_MS = 15_000L

        /**
         * Classifies the single authoritative [AppConnectionState]:
         * - [AppConnectionState.OFFLINE]: No verified internet connectivity.
         * - [AppConnectionState.RECONNECTING]: Transport returned and internet/LiveKit recovery is in progress.
         * - [AppConnectionState.SERVER_UNAVAILABLE]: Device HAS verified internet access, yet the
         *   HIRAYA API server is returning 5xx or repeatedly timing out / failing to connect.
         * - [AppConnectionState.CONNECTING]: Actively establishing initial LiveKit room connection.
         * - [AppConnectionState.CONNECTED]: Verified internet access and healthy backend services.
         */
        fun computeOverallState(
            networkState: NetworkAppState,
            apiHealth: ApiHealthSnapshot,
            liveKitStatus: LiveKitStatus,
            reconnectAttempt: Int = 0
        ): AppConnectionState = when {
            networkState.phase == NetworkPhase.RECONNECTING -> AppConnectionState.RECONNECTING
            networkState.isOffline || !networkState.hasInternetAccess -> AppConnectionState.OFFLINE
            !apiHealth.isAvailable -> AppConnectionState.SERVER_UNAVAILABLE
            liveKitStatus == LiveKitStatus.CONNECTING && reconnectAttempt > 0 -> AppConnectionState.RECONNECTING
            liveKitStatus == LiveKitStatus.CONNECTING -> AppConnectionState.CONNECTING
            else -> AppConnectionState.CONNECTED
        }

        /**
         * Deterministic capped exponential backoff (1s -> 2s -> 4s -> 8s -> 15s max).
         */
        fun computeBackoffDelayMs(
            attempt: Int,
            baseMs: Long = DEFAULT_BACKOFF_BASE_MS,
            maxMs: Long = DEFAULT_BACKOFF_MAX_MS
        ): Long {
            val safeBase = baseMs.coerceAtLeast(100L)
            val safeMax = maxMs.coerceAtLeast(safeBase)
            val exp = attempt.coerceIn(0, 10)
            val multiplier = 1L shl exp
            val raw = safeBase.saturatingMultiply(multiplier)
            return min(raw, safeMax)
        }

        private fun Long.saturatingMultiply(other: Long): Long {
            if (this == 0L || other == 0L) return 0L
            return if (this > Long.MAX_VALUE / other) Long.MAX_VALUE else this * other
        }
    }
}
