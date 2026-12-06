package com.example.core

import androidx.compose.runtime.compositionLocalOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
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
 * Independent internet connectivity health (device transport & reachability only).
 * Never flipped by a single slow backend endpoint or YouTube thumbnail/search failure.
 */
enum class InternetConnectivityState {
    ONLINE,
    DEGRADED,
    OFFLINE
}

/**
 * Independent HIRAYA core backend health measured strictly from real core API responses
 * with consecutive-sample hysteresis and staleness recovery decay.
 */
enum class BackendHealthState {
    SERVER_CONNECTED,
    SERVER_SLOW,
    SERVER_UNAVAILABLE
}

/**
 * Independent LiveKit real-time room & WebRTC transport health.
 */
enum class LiveKitHealthState {
    CONNECTED,
    CONNECTING,
    RECONNECTING,
    CONNECTION_DEGRADED,
    DISCONNECTED
}

/**
 * Independent YouTube Watch Together search, thumbnail, and player health.
 */
enum class YouTubeServiceState {
    IDLE,
    SEARCHING,
    SEARCH_READY,
    THUMBNAILS_LOADING,
    PLAYBACK_LOADING,
    PLAYBACK_READY,
    PROVIDER_ERROR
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
 * Observed real-time core HIRAYA API backend health metrics gathered strictly from actual
 * core HTTP responses (excluding third-party providers like YouTube and PayMongo).
 */
data class ApiHealthSnapshot(
    val isAvailable: Boolean = true,
    val consecutiveFailures: Int = 0,
    val consecutiveSlowSamples: Int = 0,
    val consecutiveFastSamples: Int = 0,
    val timeoutCountInWindow: Int = 0,
    val lastLatencyMs: Long = 0L,
    val averageLatencyMs: Long = 0L,
    val lastDnsMs: Long = 0L,
    val lastConnectMs: Long = 0L,
    val lastTtfbMs: Long = 0L,
    val lastThroughputKbps: Int = 0,
    val isSlow: Boolean = false,
    val slowSinceAtMs: Long = 0L,
    val lastHttpStatus: Int? = null,
    val lastErrorReason: String = "",
    val lastUpdatedAtMs: Long = 0L
) {
    val state: BackendHealthState
        get() = when {
            !isAvailable -> BackendHealthState.SERVER_UNAVAILABLE
            isSlow -> BackendHealthState.SERVER_SLOW
            else -> BackendHealthState.SERVER_CONNECTED
        }
}

/**
 * Observed real-time LiveKit WebRTC transport metrics (from PeerConnection.getStats() when active).
 */
data class LiveKitHealthSnapshot(
    val state: LiveKitHealthState = LiveKitHealthState.DISCONNECTED,
    val rttMs: Int = 0,
    val packetLossPercent: Float = 0f,
    val jitterMs: Int = 0,
    val consecutiveDegradedSamples: Int = 0,
    val lastUpdatedAtMs: Long = 0L
)

/**
 * Observed real-time YouTube service metrics isolated from HIRAYA backend & internet health.
 */
data class YouTubeHealthSnapshot(
    val state: YouTubeServiceState = YouTubeServiceState.IDLE,
    val lastSearchLatencyMs: Long = 0L,
    val lastSearchCacheHit: Boolean = false,
    val thumbnailsInFlight: Int = 0,
    val lastThumbnailLatencyMs: Long = 0L,
    val averageThumbnailLatencyMs: Long = 0L,
    val lastPlaybackStartupMs: Long = 0L,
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
 * Unified snapshot combining independent internet connectivity, core HIRAYA backend health,
 * LiveKit WebRTC/room health, YouTube service health, voice connection status, message delivery
 * queue counts, and active real-time loading operations.
 */
data class RealtimeConnectionSnapshot(
    val overallState: AppConnectionState = AppConnectionState.CONNECTED,
    val internetState: InternetConnectivityState = InternetConnectivityState.ONLINE,
    val backendState: BackendHealthState = BackendHealthState.SERVER_CONNECTED,
    val liveKitHealthState: LiveKitHealthState = LiveKitHealthState.DISCONNECTED,
    val youtubeState: YouTubeServiceState = YouTubeServiceState.IDLE,
    val networkState: NetworkAppState = NetworkAppState(),
    val apiHealth: ApiHealthSnapshot = ApiHealthSnapshot(),
    val liveKitHealth: LiveKitHealthSnapshot = LiveKitHealthSnapshot(),
    val youtubeHealth: YouTubeHealthSnapshot = YouTubeHealthSnapshot(),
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
        get() = backendState == BackendHealthState.SERVER_UNAVAILABLE &&
            internetState != InternetConnectivityState.OFFLINE

    val isServerSlow: Boolean
        get() = backendState == BackendHealthState.SERVER_SLOW &&
            overallState == AppConnectionState.CONNECTED &&
            internetState != InternetConnectivityState.OFFLINE

    val isLiveKitDegraded: Boolean
        get() = liveKitHealthState == LiveKitHealthState.CONNECTION_DEGRADED &&
            internetState != InternetConnectivityState.OFFLINE
}

val LocalRealtimeConnectionSnapshot = compositionLocalOf { RealtimeConnectionSnapshot() }

/**
 * Centralized real-time connection & global loading manager with strictly separated health state
 * machines for Internet connectivity, HIRAYA core backend, LiveKit WebRTC, and YouTube service.
 *
 * Key false-positive guards:
 * - Never triggers `SERVER_SLOW` from a single isolated slow request (cold start / TLS spike).
 * - Requires sustained consecutive slow responses (or repeated timeouts) to enter `SERVER_SLOW`.
 * - Uses hysteresis to prevent rapid flapping near the latency threshold and clears promptly on
 *   fast recovery responses or after an idle staleness window (`SLOW_SERVER_STALE_WINDOW_MS`).
 * - Isolates third-party providers (`/api/youtube`, `/api/paymongo`, `/api/moderation`) and
 *   Firestore REST fallback requests so they never taint core backend or internet status.
 */
class RealtimeConnectionManager(
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val lock = Any()
    private val activeOps = LinkedHashMap<String, ActiveLoadingOperation>()
    private val recentCoreLatencies = ArrayDeque<Long>(LATENCY_WINDOW_SIZE)
    private val recentTimeoutFlags = ArrayDeque<Boolean>(LATENCY_WINDOW_SIZE)
    private val recentThumbLatencies = ArrayDeque<Long>(THUMBNAIL_WINDOW_SIZE)
    private val inFlightDeferreds = ConcurrentHashMap<String, Deferred<Any?>>()

    private val _snapshot = MutableStateFlow(RealtimeConnectionSnapshot())
    val snapshot: StateFlow<RealtimeConnectionSnapshot> = _snapshot.asStateFlow()

    val currentSnapshot: RealtimeConnectionSnapshot
        get() = _snapshot.value

    fun updateNetworkState(networkState: NetworkAppState) {
        val now = clockMs()
        synchronized(lock) {
            val prev = _snapshot.value
            val recovered = networkState.hasInternetAccess &&
                (networkState.reloadGeneration > prev.networkState.reloadGeneration ||
                    networkState.reconnectionGeneration > prev.networkState.reconnectionGeneration)
            val nextApi = when {
                recovered -> {
                    recentCoreLatencies.clear()
                    recentTimeoutFlags.clear()
                    prev.apiHealth.copy(
                        isAvailable = true,
                        isSlow = false,
                        slowSinceAtMs = 0L,
                        consecutiveFailures = 0,
                        consecutiveSlowSamples = 0,
                        consecutiveFastSamples = 0,
                        timeoutCountInWindow = 0,
                        lastErrorReason = "",
                        lastUpdatedAtMs = now
                    )
                }
                else -> decayStaleSlowFlagLocked(prev.apiHealth, now)
            }
            publishLocked(
                prev.copy(
                    networkState = networkState,
                    apiHealth = nextApi
                )
            )
        }
    }

    /**
     * Clears an aged `SERVER_SLOW` indicator when no core backend requests have been observed for
     * [SLOW_SERVER_STALE_WINDOW_MS] (for example, while streaming peacefully inside a Live Room).
     */
    fun refreshStaleStates() {
        val now = clockMs()
        synchronized(lock) {
            val prev = _snapshot.value
            val decayedApi = decayStaleSlowFlagLocked(prev.apiHealth, now)
            val decayedLk = if (
                prev.liveKitHealth.state == LiveKitHealthState.CONNECTION_DEGRADED &&
                prev.liveKitHealth.lastUpdatedAtMs > 0L &&
                now - prev.liveKitHealth.lastUpdatedAtMs >= LIVEKIT_DEGRADED_STALE_WINDOW_MS &&
                prev.liveKitStatus == LiveKitStatus.CONNECTED
            ) {
                prev.liveKitHealth.copy(
                    state = LiveKitHealthState.CONNECTED,
                    consecutiveDegradedSamples = 0
                )
            } else {
                prev.liveKitHealth
            }
            if (decayedApi != prev.apiHealth || decayedLk != prev.liveKitHealth) {
                publishLocked(prev.copy(apiHealth = decayedApi, liveKitHealth = decayedLk))
            }
        }
    }

    fun updateLiveKitState(
        status: LiveKitStatus,
        voiceState: VoiceConnectionState = _snapshot.value.voiceState,
        reconnectAttempt: Int = _snapshot.value.reconnectAttempt
    ) {
        val now = clockMs()
        synchronized(lock) {
            val prev = _snapshot.value
            val normalizedAttempt = if (status == LiveKitStatus.CONNECTED || status == LiveKitStatus.IDLE) {
                0
            } else {
                reconnectAttempt.coerceAtLeast(0)
            }
            val nextLkState = when {
                status == LiveKitStatus.CONNECTED &&
                    prev.liveKitHealth.state == LiveKitHealthState.CONNECTION_DEGRADED ->
                    LiveKitHealthState.CONNECTION_DEGRADED
                status == LiveKitStatus.CONNECTED -> LiveKitHealthState.CONNECTED
                status == LiveKitStatus.CONNECTING && normalizedAttempt > 0 -> LiveKitHealthState.RECONNECTING
                status == LiveKitStatus.CONNECTING -> LiveKitHealthState.CONNECTING
                else -> LiveKitHealthState.DISCONNECTED
            }
            val nextLkHealth = if (status == LiveKitStatus.CONNECTED) {
                prev.liveKitHealth.copy(state = nextLkState, lastUpdatedAtMs = now)
            } else {
                prev.liveKitHealth.copy(
                    state = nextLkState,
                    rttMs = 0,
                    packetLossPercent = 0f,
                    jitterMs = 0,
                    consecutiveDegradedSamples = 0,
                    lastUpdatedAtMs = now
                )
            }
            val decayedApi = decayStaleSlowFlagLocked(prev.apiHealth, now)
            publishLocked(
                prev.copy(
                    apiHealth = decayedApi,
                    liveKitStatus = status,
                    liveKitHealth = nextLkHealth,
                    voiceState = voiceState,
                    reconnectAttempt = normalizedAttempt
                )
            )
        }
    }

    /**
     * Records real WebRTC PeerConnection stats (RTT, packet loss %, jitter) for LiveKit health.
     * Requires consecutive degraded samples before entering [LiveKitHealthState.CONNECTION_DEGRADED].
     */
    fun updateLiveKitQualityMetrics(
        rttMs: Int,
        packetLossPercent: Float,
        jitterMs: Int = 0
    ) {
        val now = clockMs()
        val safeRtt = rttMs.coerceAtLeast(0)
        val safeLoss = packetLossPercent.coerceIn(0f, 100f)
        val safeJitter = jitterMs.coerceAtLeast(0)
        synchronized(lock) {
            val prev = _snapshot.value
            if (prev.liveKitStatus != LiveKitStatus.CONNECTED) return
            val sampleDegraded = safeRtt >= LIVEKIT_DEGRADED_RTT_MS ||
                safeLoss >= LIVEKIT_DEGRADED_LOSS_PERCENT ||
                safeJitter >= LIVEKIT_DEGRADED_JITTER_MS
            val sampleHealthy = safeRtt <= LIVEKIT_RECOVERY_RTT_MS &&
                safeLoss <= LIVEKIT_RECOVERY_LOSS_PERCENT &&
                safeJitter <= LIVEKIT_RECOVERY_JITTER_MS
            val streak = if (sampleDegraded) {
                (prev.liveKitHealth.consecutiveDegradedSamples + 1).coerceAtMost(10)
            } else if (sampleHealthy) {
                0
            } else {
                (prev.liveKitHealth.consecutiveDegradedSamples - 1).coerceAtLeast(0)
            }
            val nextState = when {
                streak >= LIVEKIT_DEGRADED_CONSECUTIVE_THRESHOLD -> LiveKitHealthState.CONNECTION_DEGRADED
                sampleHealthy -> LiveKitHealthState.CONNECTED
                prev.liveKitHealth.state == LiveKitHealthState.CONNECTION_DEGRADED ->
                    LiveKitHealthState.CONNECTION_DEGRADED
                else -> LiveKitHealthState.CONNECTED
            }
            val nextHealth = LiveKitHealthSnapshot(
                state = nextState,
                rttMs = safeRtt,
                packetLossPercent = safeLoss,
                jitterMs = safeJitter,
                consecutiveDegradedSamples = streak,
                lastUpdatedAtMs = now
            )
            val decayedApi = decayStaleSlowFlagLocked(prev.apiHealth, now)
            publishLocked(prev.copy(apiHealth = decayedApi, liveKitHealth = nextHealth))
        }
    }

    /**
     * Records low-level OkHttp transport phase timing (DNS / TCP connect / TLS / TTFB / throughput)
     * without affecting slow-server warning flags directly.
     */
    fun recordHttpTimingSample(sample: HttpRequestTimingSample) {
        if (sample.bucket != ApiServiceBucket.CORE_BACKEND) return
        synchronized(lock) {
            val prev = _snapshot.value
            val updated = prev.apiHealth.copy(
                lastDnsMs = if (sample.dnsMs > 0L) sample.dnsMs else prev.apiHealth.lastDnsMs,
                lastConnectMs = if (sample.connectMs > 0L) sample.connectMs else prev.apiHealth.lastConnectMs,
                lastTtfbMs = if (sample.ttfbMs > 0L) sample.ttfbMs else prev.apiHealth.lastTtfbMs,
                lastThroughputKbps = if (sample.throughputKbps > 0) sample.throughputKbps else prev.apiHealth.lastThroughputKbps
            )
            if (updated != prev.apiHealth) {
                _snapshot.value = prev.copy(apiHealth = updated)
            }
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

    /**
     * Records a successful HTTP response. Only [ApiServiceBucket.CORE_BACKEND] updates HIRAYA
     * backend `apiHealth`; YouTube and third-party provider requests stay isolated.
     */
    fun recordApiSuccess(
        latencyMs: Long,
        httpStatus: Int? = 200,
        serviceBucket: ApiServiceBucket = ApiServiceBucket.CORE_BACKEND
    ) {
        val safeLatency = latencyMs.coerceAtLeast(0L)
        if (serviceBucket == ApiServiceBucket.YOUTUBE) {
            recordYouTubeSearchResult(latencyMs = safeLatency, succeeded = true, cacheHit = false)
            return
        }
        if (serviceBucket != ApiServiceBucket.CORE_BACKEND) {
            return
        }
        val now = clockMs()
        synchronized(lock) {
            val prev = _snapshot.value
            val prevApi = decayStaleSlowFlagLocked(prev.apiHealth, now)
            // Drop stale latency samples after long idle gaps so an old cold start never drags avg up
            if (prevApi.lastUpdatedAtMs > 0L && now - prevApi.lastUpdatedAtMs >= LATENCY_WINDOW_RESET_IDLE_MS) {
                recentCoreLatencies.clear()
                recentTimeoutFlags.clear()
            }
            pushCoreLatencyLocked(safeLatency, wasTimeout = false)
            val avg = computeTrimmedAverageLocked(safeLatency)
            val timeoutsInWindow = recentTimeoutFlags.count { it }

            val isSampleSlow = safeLatency >= SLOW_SERVER_LATENCY_MS
            val isSampleVerySlow = safeLatency >= VERY_SLOW_REQUEST_MS
            val isSampleFastRecovery = safeLatency <= FAST_IMMEDIATE_RECOVERY_MS
            val isSampleBelowExit = safeLatency <= SLOW_SERVER_RECOVERY_LATENCY_MS

            val nextSlowStreak = when {
                isSampleVerySlow -> (prevApi.consecutiveSlowSamples + 1).coerceAtMost(10)
                isSampleSlow -> (prevApi.consecutiveSlowSamples + 1).coerceAtMost(10)
                isSampleBelowExit -> 0
                else -> (prevApi.consecutiveSlowSamples - 1).coerceAtLeast(0)
            }
            val nextFastStreak = when {
                isSampleBelowExit -> (prevApi.consecutiveFastSamples + 1).coerceAtMost(10)
                isSampleSlow -> 0
                else -> prevApi.consecutiveFastSamples
            }

            // Hysteresis:
            // - Enter SERVER_SLOW only on sustained consecutive slow responses (never a single spike!)
            //   Specifically: >= 3 consecutive slow requests (>= 2.4s) with rolling average >= 2.4s,
            //   OR >= 2 consecutive very slow responses (>= 5.0s) / recent timeout + slow response.
            // - Exit SERVER_SLOW promptly on 1 crisp fast response (<= 900ms),
            //   OR 2 consecutive normal responses (<= 1.5s), OR rolling average <= 1.5s.
            val enteredSlow = (nextSlowStreak >= SLOW_SERVER_CONSECUTIVE_THRESHOLD && avg >= SLOW_SERVER_LATENCY_MS) ||
                (isSampleVerySlow && nextSlowStreak >= VERY_SLOW_CONSECUTIVE_THRESHOLD) ||
                (isSampleSlow && timeoutsInWindow >= 1 && nextSlowStreak >= VERY_SLOW_CONSECUTIVE_THRESHOLD)
            val exitedSlow = isSampleFastRecovery ||
                nextFastStreak >= FAST_RECOVERY_CONSECUTIVE_THRESHOLD ||
                (avg <= SLOW_SERVER_RECOVERY_LATENCY_MS && !isSampleSlow)

            val nextIsSlow = when {
                prevApi.isSlow -> !exitedSlow
                else -> enteredSlow
            }
            val nextSlowSince = when {
                nextIsSlow && prevApi.slowSinceAtMs > 0L -> prevApi.slowSinceAtMs
                nextIsSlow -> now
                else -> 0L
            }

            val nextApi = prevApi.copy(
                isAvailable = true,
                consecutiveFailures = 0,
                consecutiveSlowSamples = if (nextIsSlow) nextSlowStreak else if (isSampleFastRecovery) 0 else nextSlowStreak,
                consecutiveFastSamples = nextFastStreak,
                timeoutCountInWindow = timeoutsInWindow,
                lastLatencyMs = safeLatency,
                averageLatencyMs = avg,
                isSlow = nextIsSlow,
                slowSinceAtMs = nextSlowSince,
                lastHttpStatus = httpStatus,
                lastErrorReason = "",
                lastUpdatedAtMs = now
            )
            publishLocked(prev.copy(apiHealth = nextApi))
        }
    }

    /**
     * Records an API request failure. Only [ApiServiceBucket.CORE_BACKEND] server-side 5xx,
     * repeated timeouts, and unreachable-host errors while the device actually has internet access
     * flip [ApiHealthSnapshot.isAvailable] to `false`.
     * - 4xx validation/auth errors prove the server IS reachable and keep it available.
     * - A single timeout does NOT immediately trigger `SERVER_SLOW` or `SERVER_UNAVAILABLE`.
     * - YouTube & third-party provider failures stay isolated from core backend health.
     */
    fun recordApiFailure(
        latencyMs: Long,
        httpStatus: Int? = null,
        isServerError: Boolean = false,
        isTimeout: Boolean = false,
        isTransportError: Boolean = false,
        reason: String = "",
        serviceBucket: ApiServiceBucket = ApiServiceBucket.CORE_BACKEND
    ) {
        val safeLatency = latencyMs.coerceAtLeast(0L)
        val cleanReason = StartupDiagnostics.sanitizeDiagnosticText(reason, maxLength = 140)
        if (serviceBucket == ApiServiceBucket.YOUTUBE) {
            recordYouTubeSearchResult(
                latencyMs = safeLatency,
                succeeded = false,
                cacheHit = false,
                errorReason = cleanReason
            )
            return
        }
        if (serviceBucket != ApiServiceBucket.CORE_BACKEND) {
            return
        }
        val now = clockMs()
        synchronized(lock) {
            val prev = _snapshot.value
            val prevApi = decayStaleSlowFlagLocked(prev.apiHealth, now)
            val isServerReachable4xx = httpStatus != null && httpStatus in 400..499
            if (isServerReachable4xx) {
                val clearedSlow = prevApi.isSlow && safeLatency <= FAST_IMMEDIATE_RECOVERY_MS
                val nextApi = prevApi.copy(
                    isAvailable = true,
                    consecutiveFailures = 0,
                    consecutiveSlowSamples = if (safeLatency <= SLOW_SERVER_RECOVERY_LATENCY_MS) 0 else prevApi.consecutiveSlowSamples,
                    isSlow = if (clearedSlow) false else prevApi.isSlow,
                    slowSinceAtMs = if (clearedSlow) 0L else prevApi.slowSinceAtMs,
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
            if (!prev.networkState.hasInternetAccess) {
                // Device itself is offline — do not blame HIRAYA backend server.
                return
            }
            if (isTimeout) {
                pushCoreLatencyLocked(safeLatency.coerceAtLeast(SLOW_SERVER_LATENCY_MS), wasTimeout = true)
            }
            val timeoutsInWindow = recentTimeoutFlags.count { it }
            val nextFailures = prevApi.consecutiveFailures + 1
            val nextSlowStreak = if (isTimeout) {
                (prevApi.consecutiveSlowSamples + 1).coerceAtMost(10)
            } else {
                prevApi.consecutiveSlowSamples
            }
            val markUnavailable = isServerError || nextFailures >= SERVER_UNAVAILABLE_FAILURE_THRESHOLD
            val markSlow = !markUnavailable && isTimeout && nextSlowStreak >= VERY_SLOW_CONSECUTIVE_THRESHOLD
            val nextIsSlow = when {
                markUnavailable -> false
                markSlow -> true
                else -> prevApi.isSlow
            }
            val nextApi = prevApi.copy(
                isAvailable = if (markUnavailable) false else prevApi.isAvailable,
                consecutiveFailures = nextFailures,
                consecutiveSlowSamples = nextSlowStreak,
                consecutiveFastSamples = 0,
                timeoutCountInWindow = timeoutsInWindow,
                lastLatencyMs = safeLatency,
                isSlow = nextIsSlow,
                slowSinceAtMs = if (nextIsSlow) (prevApi.slowSinceAtMs.takeIf { it > 0L } ?: now) else 0L,
                lastHttpStatus = httpStatus,
                lastErrorReason = cleanReason,
                lastUpdatedAtMs = now
            )
            publishLocked(prev.copy(apiHealth = nextApi))
        }
    }

    // --- Independent YouTube Service Health Tracking ---

    fun markYouTubeSearching() {
        val now = clockMs()
        synchronized(lock) {
            val prev = _snapshot.value
            publishLocked(
                prev.copy(
                    youtubeHealth = prev.youtubeHealth.copy(
                        state = YouTubeServiceState.SEARCHING,
                        lastErrorReason = "",
                        lastUpdatedAtMs = now
                    )
                )
            )
        }
    }

    fun recordYouTubeSearchResult(
        latencyMs: Long,
        succeeded: Boolean,
        cacheHit: Boolean = false,
        errorReason: String = ""
    ) {
        val now = clockMs()
        val safeLatency = latencyMs.coerceAtLeast(0L)
        synchronized(lock) {
            val prev = _snapshot.value
            val cleanErr = if (succeeded) "" else StartupDiagnostics.sanitizeDiagnosticText(errorReason, 140)
            val nextState = when {
                !succeeded -> YouTubeServiceState.PROVIDER_ERROR
                prev.youtubeHealth.thumbnailsInFlight > 0 -> YouTubeServiceState.THUMBNAILS_LOADING
                else -> YouTubeServiceState.SEARCH_READY
            }
            publishLocked(
                prev.copy(
                    youtubeHealth = prev.youtubeHealth.copy(
                        state = nextState,
                        lastSearchLatencyMs = safeLatency,
                        lastSearchCacheHit = cacheHit,
                        lastErrorReason = cleanErr,
                        lastUpdatedAtMs = now
                    )
                )
            )
        }
    }

    fun onYouTubeThumbnailStarted() {
        val now = clockMs()
        synchronized(lock) {
            val prev = _snapshot.value
            val inFlight = prev.youtubeHealth.thumbnailsInFlight + 1
            val nextState = if (
                prev.youtubeHealth.state == YouTubeServiceState.SEARCH_READY ||
                prev.youtubeHealth.state == YouTubeServiceState.IDLE
            ) {
                YouTubeServiceState.THUMBNAILS_LOADING
            } else {
                prev.youtubeHealth.state
            }
            publishLocked(
                prev.copy(
                    youtubeHealth = prev.youtubeHealth.copy(
                        state = nextState,
                        thumbnailsInFlight = inFlight,
                        lastUpdatedAtMs = now
                    )
                )
            )
        }
    }

    fun onYouTubeThumbnailFinished(latencyMs: Long, succeeded: Boolean) {
        val now = clockMs()
        val safeLatency = latencyMs.coerceAtLeast(0L)
        synchronized(lock) {
            val prev = _snapshot.value
            val inFlight = (prev.youtubeHealth.thumbnailsInFlight - 1).coerceAtLeast(0)
            if (succeeded && safeLatency > 0L) {
                if (recentThumbLatencies.size >= THUMBNAIL_WINDOW_SIZE) {
                    recentThumbLatencies.removeFirst()
                }
                recentThumbLatencies.addLast(safeLatency)
            }
            val avgThumb = if (recentThumbLatencies.isEmpty()) {
                prev.youtubeHealth.averageThumbnailLatencyMs
            } else {
                recentThumbLatencies.sum() / recentThumbLatencies.size
            }
            val nextState = if (
                inFlight == 0 &&
                prev.youtubeHealth.state == YouTubeServiceState.THUMBNAILS_LOADING
            ) {
                YouTubeServiceState.SEARCH_READY
            } else {
                prev.youtubeHealth.state
            }
            publishLocked(
                prev.copy(
                    youtubeHealth = prev.youtubeHealth.copy(
                        state = nextState,
                        thumbnailsInFlight = inFlight,
                        lastThumbnailLatencyMs = if (succeeded) safeLatency else prev.youtubeHealth.lastThumbnailLatencyMs,
                        averageThumbnailLatencyMs = avgThumb,
                        lastUpdatedAtMs = now
                    )
                )
            )
        }
    }

    fun updateYouTubePlaybackState(
        state: YouTubeServiceState,
        startupMs: Long? = null,
        errorReason: String = ""
    ) {
        val now = clockMs()
        synchronized(lock) {
            val prev = _snapshot.value
            val cleanErr = if (state == YouTubeServiceState.PROVIDER_ERROR) {
                StartupDiagnostics.sanitizeDiagnosticText(errorReason, 140)
            } else {
                ""
            }
            publishLocked(
                prev.copy(
                    youtubeHealth = prev.youtubeHealth.copy(
                        state = state,
                        lastPlaybackStartupMs = startupMs?.coerceAtLeast(0L)
                            ?: prev.youtubeHealth.lastPlaybackStartupMs,
                        lastErrorReason = cleanErr,
                        lastUpdatedAtMs = now
                    )
                )
            )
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

    private fun pushCoreLatencyLocked(latencyMs: Long, wasTimeout: Boolean) {
        if (recentCoreLatencies.size >= LATENCY_WINDOW_SIZE) {
            recentCoreLatencies.removeFirst()
        }
        recentCoreLatencies.addLast(latencyMs)
        if (recentTimeoutFlags.size >= LATENCY_WINDOW_SIZE) {
            recentTimeoutFlags.removeFirst()
        }
        recentTimeoutFlags.addLast(wasTimeout)
    }

    /**
     * When >= 4 samples are collected, trims the single highest outlier spike so one cold-start
     * TLS negotiation or serverless wake-up cannot skew the rolling average falsely high.
     */
    private fun computeTrimmedAverageLocked(fallbackMs: Long): Long {
        val count = recentCoreLatencies.size
        if (count == 0) return fallbackMs
        if (count < 4) return recentCoreLatencies.sum() / count
        var sum = 0L
        var maxVal = Long.MIN_VALUE
        for (v in recentCoreLatencies) {
            sum += v
            if (v > maxVal) maxVal = v
        }
        return (sum - maxVal) / (count - 1)
    }

    private fun decayStaleSlowFlagLocked(api: ApiHealthSnapshot, nowMs: Long): ApiHealthSnapshot {
        if (!api.isSlow) return api
        val refMs = maxOf(api.lastUpdatedAtMs, api.slowSinceAtMs)
        if (refMs > 0L && nowMs - refMs >= SLOW_SERVER_STALE_WINDOW_MS) {
            return api.copy(
                isSlow = false,
                slowSinceAtMs = 0L,
                consecutiveSlowSamples = 0
            )
        }
        return api
    }

    private fun publishLocked(candidate: RealtimeConnectionSnapshot) {
        val internet = computeInternetState(candidate.networkState)
        val backend = candidate.apiHealth.state
        val lkHealthState = candidate.liveKitHealth.state
        val ytState = candidate.youtubeHealth.state
        val overall = computeOverallState(
            networkState = candidate.networkState,
            apiHealth = candidate.apiHealth,
            liveKitStatus = candidate.liveKitStatus,
            reconnectAttempt = candidate.reconnectAttempt
        )
        _snapshot.value = candidate.copy(
            overallState = overall,
            internetState = internet,
            backendState = backend,
            liveKitHealthState = lkHealthState,
            youtubeState = ytState
        )
    }

    companion object {
        private const val LATENCY_WINDOW_SIZE = 8
        private const val THUMBNAIL_WINDOW_SIZE = 12

        // Hysteresis thresholds for core HIRAYA backend latency
        const val SLOW_SERVER_LATENCY_MS = 2_400L
        const val SLOW_SERVER_RECOVERY_LATENCY_MS = 1_500L
        const val FAST_IMMEDIATE_RECOVERY_MS = 900L
        const val VERY_SLOW_REQUEST_MS = 5_000L
        const val SLOW_SERVER_CONSECUTIVE_THRESHOLD = 3
        const val VERY_SLOW_CONSECUTIVE_THRESHOLD = 2
        const val FAST_RECOVERY_CONSECUTIVE_THRESHOLD = 2
        const val SLOW_SERVER_STALE_WINDOW_MS = 25_000L
        const val LATENCY_WINDOW_RESET_IDLE_MS = 90_000L
        const val SERVER_UNAVAILABLE_FAILURE_THRESHOLD = 2

        // LiveKit WebRTC transport quality thresholds
        const val LIVEKIT_DEGRADED_RTT_MS = 450
        const val LIVEKIT_RECOVERY_RTT_MS = 250
        const val LIVEKIT_DEGRADED_LOSS_PERCENT = 6.0f
        const val LIVEKIT_RECOVERY_LOSS_PERCENT = 2.0f
        const val LIVEKIT_DEGRADED_JITTER_MS = 80
        const val LIVEKIT_RECOVERY_JITTER_MS = 40
        const val LIVEKIT_DEGRADED_CONSECUTIVE_THRESHOLD = 3
        const val LIVEKIT_DEGRADED_STALE_WINDOW_MS = 15_000L

        const val DEFAULT_BACKOFF_BASE_MS = 1_000L
        const val DEFAULT_BACKOFF_MAX_MS = 15_000L

        fun computeInternetState(networkState: NetworkAppState): InternetConnectivityState = when {
            networkState.isOffline || !networkState.hasInternetAccess -> InternetConnectivityState.OFFLINE
            networkState.phase == NetworkPhase.WEAK_CONNECTION ||
                networkState.tier == NetworkConnectivityTier.ONLINE_WEAK -> InternetConnectivityState.DEGRADED
            else -> InternetConnectivityState.ONLINE
        }

        /**
         * Classifies the single authoritative [AppConnectionState]:
         * - [AppConnectionState.OFFLINE]: No verified internet connectivity.
         * - [AppConnectionState.RECONNECTING]: Transport returned and internet/LiveKit recovery is in progress.
         * - [AppConnectionState.SERVER_UNAVAILABLE]: Device HAS verified internet access, yet the
         *   HIRAYA core API server is returning 5xx or repeatedly timing out / failing to connect.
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
