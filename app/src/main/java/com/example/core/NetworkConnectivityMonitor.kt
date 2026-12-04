package com.example.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import androidx.compose.runtime.compositionLocalOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Distinct real-time connectivity states separating transport availability from verified
 * internet accessibility and weak/slow connectivity.
 */
enum class NetworkConnectivityTier {
    ONLINE_STRONG,
    ONLINE_FAIR,
    ONLINE_WEAK,
    OFFLINE_NO_INTERNET,
    OFFLINE_NO_TRANSPORT;

    val isOffline: Boolean
        get() = this == OFFLINE_NO_TRANSPORT || this == OFFLINE_NO_INTERNET

    val isWeak: Boolean
        get() = this == ONLINE_WEAK

    val isOnline: Boolean
        get() = !isOffline
}

/**
 * Lifecycle state for a single-flight manual Refresh operation.
 */
sealed class ManualRefreshState {
    data object Idle : ManualRefreshState()
    data object Checking : ManualRefreshState()
    data object Reloading : ManualRefreshState()
    data class Succeeded(val message: String = "Connection restored. Content refreshed.") : ManualRefreshState()
    data class FailedOffline(val message: String = "No internet connection. Check your network and try again.") : ManualRefreshState()
    data class FailedError(val message: String = "Unable to refresh right now. Please try again.") : ManualRefreshState()

    val isInProgress: Boolean
        get() = this is Checking || this is Reloading
}

/**
 * Result returned from [NetworkConnectivityMonitor.performManualRefresh].
 */
enum class ManualRefreshOutcome {
    IGNORED_IN_PROGRESS,
    STILL_OFFLINE,
    RELOADED,
    FAILED
}

/**
 * Low-level snapshot captured from Android [ConnectivityManager] and [NetworkCapabilities].
 */
data class RawNetworkSnapshot(
    val hasTransport: Boolean,
    val hasValidatedCapability: Boolean,
    val hasCaptivePortal: Boolean,
    val signalInfo: NetworkSignalInfo,
    val downstreamKbps: Int = 0
)

/**
 * Centralized application-wide network state collected once via StateFlow & CompositionLocal.
 */
data class NetworkAppState(
    val tier: NetworkConnectivityTier = NetworkConnectivityTier.ONLINE_STRONG,
    val signalInfo: NetworkSignalInfo = NetworkSignalInfo(
        kind = NetworkKind.WIFI,
        networkLabel = "Wi-Fi",
        bars = 4,
        statusLabel = "Excellent",
        detailLabel = "4/4 bars"
    ),
    val hasTransport: Boolean = true,
    val hasInternetAccess: Boolean = true,
    val wasDisconnected: Boolean = false,
    val requiresManualRefreshAfterRestore: Boolean = false,
    val refreshState: ManualRefreshState = ManualRefreshState.Idle,
    val reloadGeneration: Long = 0L,
    val lastChangedAtMs: Long = 0L
) {
    val isOffline: Boolean
        get() = !hasInternetAccess || tier.isOffline

    val isWeakOrSlow: Boolean
        get() = hasInternetAccess && tier == NetworkConnectivityTier.ONLINE_WEAK

    val isFastAndStable: Boolean
        get() = hasInternetAccess && tier == NetworkConnectivityTier.ONLINE_STRONG

    /**
     * When true, online/network-dependent content (live rooms, streams, remote avatars,
     * profile pictures, online indicators) must remain hidden — either because the device is
     * currently offline, or because internet just returned and is awaiting a controlled Refresh.
     */
    val isContentHiddenForOffline: Boolean
        get() = isOffline || requiresManualRefreshAfterRestore

    val isRestoredAwaitingRefresh: Boolean
        get() = !isOffline && requiresManualRefreshAfterRestore
}

val LocalNetworkAppState = compositionLocalOf { NetworkAppState() }
val LocalIsGuestPreviewSession = compositionLocalOf { false }

/**
 * Lightweight, bounded reachability probe used ONLY on unvalidated transport transitions or
 * explicit user-triggered Refresh taps — never polled in a background loop.
 */
fun interface InternetAccessibilityProbe {
    suspend fun isInternetReachable(): Boolean
}

class OkHttpInternetAccessibilityProbe(
    baseClient: OkHttpClient,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val probeUrls: List<String> = DEFAULT_PROBE_URLS
) : InternetAccessibilityProbe {
    private val probeClient: OkHttpClient = baseClient.newBuilder()
        .connectTimeout(3_000L, TimeUnit.MILLISECONDS)
        .readTimeout(3_000L, TimeUnit.MILLISECONDS)
        .callTimeout(3_500L, TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(false)
        .followRedirects(false)
        .build()

    override suspend fun isInternetReachable(): Boolean = withContext(ioDispatcher) {
        for (url in probeUrls) {
            val reachable = runCatching {
                val request = Request.Builder()
                    .url(url)
                    .head()
                    .header("Cache-Control", "no-cache")
                    .build()
                probeClient.newCall(request).execute().use { response ->
                    response.code in 200..399
                }
            }.getOrDefault(false)
            if (reachable) return@withContext true
        }
        false
    }

    companion object {
        val DEFAULT_PROBE_URLS = listOf(
            "https://connectivitycheck.gstatic.com/generate_204",
            "https://clients3.google.com/generate_204"
        )
    }
}

/**
 * Pure adaptive image-loading rules driven by [NetworkAppState].
 */
object AdaptiveImageLoadingPolicy {
    const val NORMAL_LOAD_TIMEOUT_MS = 12_000L
    const val WEAK_LOAD_TIMEOUT_MS = 16_000L
    const val MAX_RETRY_ATTEMPTS = 1
    const val WEAK_RETRY_BACKOFF_MS = 450L

    fun shouldHideRemoteImage(
        state: NetworkAppState,
        isGuestPreview: Boolean
    ): Boolean = !isGuestPreview && state.isContentHiddenForOffline

    fun shouldHideOnlineIndicator(
        state: NetworkAppState,
        isGuestPreview: Boolean
    ): Boolean = !isGuestPreview && state.isContentHiddenForOffline

    fun effectiveDecodePx(
        requestedMaxPx: Int,
        state: NetworkAppState
    ): Int {
        val clamped = requestedMaxPx.coerceAtLeast(64)
        return if (state.isWeakOrSlow) {
            (clamped * 0.65f).toInt().coerceIn(96, minOf(clamped, 360))
        } else {
            clamped
        }
    }

    fun skeletonTimeoutMs(state: NetworkAppState): Long =
        if (state.isWeakOrSlow) WEAK_LOAD_TIMEOUT_MS else NORMAL_LOAD_TIMEOUT_MS

    fun readTimeoutSeconds(state: NetworkAppState): Long =
        if (state.isWeakOrSlow) 25L else 12L

    fun connectTimeoutSeconds(state: NetworkAppState): Long =
        if (state.isWeakOrSlow) 10L else 7L
}

/**
 * Single-flight connection guard used to prevent duplicate concurrent LiveKit connection attempts
 * (e.g. rapid double-taps on Retry or overlapping lifecycle callbacks).
 */
class LiveKitConnectionGuard {
    private val inFlightRoomId = MutableStateFlow<String?>(null)
    private val inFlightCanPublish = MutableStateFlow<Boolean?>(null)
    private val active = AtomicBoolean(false)

    @Synchronized
    fun tryAcquire(roomId: String, canPublish: Boolean): Boolean {
        if (roomId.isBlank()) return false
        if (active.get() && inFlightRoomId.value == roomId && inFlightCanPublish.value == canPublish) {
            return false
        }
        inFlightRoomId.value = roomId
        inFlightCanPublish.value = canPublish
        active.set(true)
        return true
    }

    @Synchronized
    fun release(roomId: String? = null) {
        if (roomId == null || inFlightRoomId.value == roomId) {
            active.set(false)
            inFlightRoomId.value = null
            inFlightCanPublish.value = null
        }
    }

    @Synchronized
    fun isConnectingTo(roomId: String): Boolean = active.get() && inFlightRoomId.value == roomId
}

/**
 * Centralized, app-wide real-time network monitor backed by a single [ConnectivityManager.NetworkCallback].
 *
 * Design guarantees:
 * - Zero aggressive background polling; event-driven via `registerDefaultNetworkCallback`.
 * - Separates network transport availability from verified internet accessibility.
 * - Immediately hides stale online content when internet is lost anywhere in the app.
 * - On automatic recovery, updates state cleanly without bursting automatic unlimited reloads,
 *   allowing the user to tap Refresh for a controlled single-flight reload.
 */
class NetworkConnectivityMonitor(
    private val snapshotProvider: () -> RawNetworkSnapshot,
    private val internetProbe: InternetAccessibilityProbe,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val minProbeCooldownMs: Long = 2_500L,
    private val feedbackClearDelayMs: Long = 3_000L
) {
    private val _state = MutableStateFlow(buildInitialState(snapshotProvider(), clockMs()))
    val state: StateFlow<NetworkAppState> = _state.asStateFlow()

    val currentState: NetworkAppState
        get() = _state.value

    private val registered = AtomicBoolean(false)
    private val refreshMutex = Mutex()
    private val lastProbeAtMs = AtomicLong(0L)
    private var unvalidatedProbeJob: Job? = null
    private var feedbackResetJob: Job? = null
    private var registeredCallback: ConnectivityManager.NetworkCallback? = null
    private var connectivityManager: ConnectivityManager? = null

    fun startAndroidMonitoring(context: Context) {
        if (!registered.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        connectivityManager = cm
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                onSystemSnapshotChanged(snapshotProvider())
            }

            override fun onLost(network: Network) {
                onSystemSnapshotChanged(snapshotProvider())
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                onSystemSnapshotChanged(snapshotProvider())
            }
        }
        registeredCallback = callback
        runCatching { cm.registerDefaultNetworkCallback(callback) }
            .onFailure { registered.set(false) }
        // Sync initial state right after registering callback
        onSystemSnapshotChanged(snapshotProvider())
    }

    fun stopAndroidMonitoring() {
        val cb = registeredCallback ?: return
        runCatching { connectivityManager?.unregisterNetworkCallback(cb) }
        registeredCallback = null
        registered.set(false)
        unvalidatedProbeJob?.cancel()
        feedbackResetJob?.cancel()
    }

    /**
     * Handles a new [ConnectivityManager] snapshot with zero polling.
     */
    fun onSystemSnapshotChanged(snapshot: RawNetworkSnapshot) {
        val now = clockMs()
        if (!snapshot.hasTransport) {
            unvalidatedProbeJob?.cancel()
            applyOfflineState(
                tier = NetworkConnectivityTier.OFFLINE_NO_TRANSPORT,
                signalInfo = snapshot.signalInfo.copy(
                    kind = NetworkKind.OFFLINE,
                    bars = 0,
                    networkLabel = "Offline",
                    statusLabel = "Offline",
                    detailLabel = "No active connection"
                ),
                hasTransport = false,
                nowMs = now
            )
            return
        }

        if (snapshot.hasCaptivePortal) {
            unvalidatedProbeJob?.cancel()
            applyOfflineState(
                tier = NetworkConnectivityTier.OFFLINE_NO_INTERNET,
                signalInfo = snapshot.signalInfo.copy(
                    bars = 0,
                    statusLabel = "No Internet",
                    detailLabel = "Sign-in required"
                ),
                hasTransport = true,
                nowMs = now
            )
            return
        }

        if (snapshot.hasValidatedCapability) {
            unvalidatedProbeJob?.cancel()
            applyOnlineState(snapshot = snapshot, nowMs = now)
            return
        }

        // Transport exists, but Android hasn't marked NET_CAPABILITY_VALIDATED yet.
        // Run a single debounced probe to distinguish "still validating" from "no actual internet".
        scheduleUnvalidatedInternetProbe(snapshot)
    }

    private fun scheduleUnvalidatedInternetProbe(snapshot: RawNetworkSnapshot) {
        val now = clockMs()
        val last = lastProbeAtMs.get()
        if (unvalidatedProbeJob?.isActive == true) return
        if (now - last < minProbeCooldownMs) return
        lastProbeAtMs.set(now)

        unvalidatedProbeJob = scope.launch {
            val reachable = runCatching { internetProbe.isInternetReachable() }.getOrDefault(false)
            val probeNow = clockMs()
            val latest = snapshotProvider()
            if (!latest.hasTransport) {
                applyOfflineState(
                    tier = NetworkConnectivityTier.OFFLINE_NO_TRANSPORT,
                    signalInfo = latest.signalInfo.copy(kind = NetworkKind.OFFLINE, bars = 0, statusLabel = "Offline"),
                    hasTransport = false,
                    nowMs = probeNow
                )
            } else if (reachable || latest.hasValidatedCapability) {
                applyOnlineState(snapshot = latest, nowMs = probeNow)
            } else {
                applyOfflineState(
                    tier = NetworkConnectivityTier.OFFLINE_NO_INTERNET,
                    signalInfo = snapshot.signalInfo.copy(
                        bars = 0,
                        statusLabel = "No Internet",
                        detailLabel = "Connected without internet"
                    ),
                    hasTransport = true,
                    nowMs = probeNow
                )
            }
        }
    }

    private fun applyOfflineState(
        tier: NetworkConnectivityTier,
        signalInfo: NetworkSignalInfo,
        hasTransport: Boolean,
        nowMs: Long
    ) {
        _state.update { prev ->
            prev.copy(
                tier = tier,
                signalInfo = signalInfo,
                hasTransport = hasTransport,
                hasInternetAccess = false,
                wasDisconnected = true,
                requiresManualRefreshAfterRestore = true,
                lastChangedAtMs = nowMs
            )
        }
    }

    private fun applyOnlineState(
        snapshot: RawNetworkSnapshot,
        nowMs: Long
    ) {
        val onlineTier = classifyOnlineTier(snapshot.signalInfo, snapshot.downstreamKbps)
        _state.update { prev ->
            // If we were previously disconnected (or still awaiting manual refresh), mark online
            // automatically WITHOUT bursting uncontrolled background reloads.
            val keepManualRefreshPrompt = prev.isOffline || prev.requiresManualRefreshAfterRestore
            val nextRefreshState = if (prev.isOffline && prev.refreshState is ManualRefreshState.FailedOffline) {
                ManualRefreshState.Idle
            } else {
                prev.refreshState
            }
            prev.copy(
                tier = onlineTier,
                signalInfo = snapshot.signalInfo,
                hasTransport = true,
                hasInternetAccess = true,
                requiresManualRefreshAfterRestore = keepManualRefreshPrompt,
                refreshState = nextRefreshState,
                lastChangedAtMs = nowMs
            )
        }
    }

    /**
     * Controlled single-flight manual Refresh operation:
     * - Ignores repeated concurrent taps while a refresh is already active.
     * - Verifies actual internet accessibility (not just Wi-Fi/cellular transport).
     * - If offline: returns [ManualRefreshOutcome.STILL_OFFLINE] with a short feedback message
     *   and does NOT increment [NetworkAppState.reloadGeneration].
     * - If online: executes optional [onReload] callback, clears the offline gate, and increments
     *   [NetworkAppState.reloadGeneration] exactly once.
     */
    suspend fun performManualRefresh(
        onReload: suspend () -> Result<Unit> = { Result.success(Unit) }
    ): ManualRefreshOutcome {
        if (!refreshMutex.tryLock()) {
            return ManualRefreshOutcome.IGNORED_IN_PROGRESS
        }
        feedbackResetJob?.cancel()
        try {
            _state.update { it.copy(refreshState = ManualRefreshState.Checking) }
            val snapshot = snapshotProvider()
            val now = clockMs()
            if (!snapshot.hasTransport || snapshot.hasCaptivePortal) {
                val offlineTier = if (!snapshot.hasTransport) {
                    NetworkConnectivityTier.OFFLINE_NO_TRANSPORT
                } else {
                    NetworkConnectivityTier.OFFLINE_NO_INTERNET
                }
                val offlineMsg = if (snapshot.hasCaptivePortal) {
                    "Network sign-in required. Connect to the internet and try again."
                } else {
                    "No internet connection. Please check your network and try again."
                }
                _state.update { prev ->
                    prev.copy(
                        tier = offlineTier,
                        signalInfo = snapshot.signalInfo.copy(
                            kind = if (!snapshot.hasTransport) NetworkKind.OFFLINE else snapshot.signalInfo.kind,
                            bars = 0,
                            statusLabel = if (!snapshot.hasTransport) "Offline" else "No Internet"
                        ),
                        hasTransport = snapshot.hasTransport,
                        hasInternetAccess = false,
                        wasDisconnected = true,
                        requiresManualRefreshAfterRestore = true,
                        refreshState = ManualRefreshState.FailedOffline(offlineMsg),
                        lastChangedAtMs = now
                    )
                }
                scheduleFeedbackClear()
                return ManualRefreshOutcome.STILL_OFFLINE
            }

            // Always verify real internet accessibility on manual Refresh.
            lastProbeAtMs.set(now)
            val reachable = runCatching { internetProbe.isInternetReachable() }.getOrDefault(false)
            if (!reachable) {
                val msg = "Connected to ${snapshot.signalInfo.networkLabel}, but no internet access."
                _state.update { prev ->
                    prev.copy(
                        tier = NetworkConnectivityTier.OFFLINE_NO_INTERNET,
                        signalInfo = snapshot.signalInfo.copy(
                            bars = 0,
                            statusLabel = "No Internet",
                            detailLabel = "No internet access"
                        ),
                        hasTransport = true,
                        hasInternetAccess = false,
                        wasDisconnected = true,
                        requiresManualRefreshAfterRestore = true,
                        refreshState = ManualRefreshState.FailedOffline(msg),
                        lastChangedAtMs = clockMs()
                    )
                }
                scheduleFeedbackClear()
                return ManualRefreshOutcome.STILL_OFFLINE
            }

            val onlineTier = classifyOnlineTier(snapshot.signalInfo, snapshot.downstreamKbps)
            _state.update { prev ->
                prev.copy(
                    tier = onlineTier,
                    signalInfo = snapshot.signalInfo,
                    hasTransport = true,
                    hasInternetAccess = true,
                    refreshState = ManualRefreshState.Reloading,
                    lastChangedAtMs = clockMs()
                )
            }

            val reloadResult = runCatching { onReload() }.getOrElse { Result.failure(it) }
            return if (reloadResult.isSuccess) {
                _state.update { prev ->
                    prev.copy(
                        tier = onlineTier,
                        signalInfo = snapshot.signalInfo,
                        hasTransport = true,
                        hasInternetAccess = true,
                        requiresManualRefreshAfterRestore = false,
                        reloadGeneration = prev.reloadGeneration + 1L,
                        refreshState = ManualRefreshState.Succeeded("Content refreshed."),
                        lastChangedAtMs = clockMs()
                    )
                }
                scheduleFeedbackClear()
                ManualRefreshOutcome.RELOADED
            } else {
                val errMsg = reloadResult.exceptionOrNull()?.localizedMessage
                    ?.takeIf { it.isNotBlank() }
                    ?: "Could not reload content. Tap Refresh to try again."
                _state.update { prev ->
                    prev.copy(
                        refreshState = ManualRefreshState.FailedError(errMsg),
                        lastChangedAtMs = clockMs()
                    )
                }
                scheduleFeedbackClear()
                ManualRefreshOutcome.FAILED
            }
        } finally {
            refreshMutex.unlock()
        }
    }

    private fun scheduleFeedbackClear() {
        if (feedbackClearDelayMs <= 0L) return
        feedbackResetJob?.cancel()
        feedbackResetJob = scope.launch {
            delay(feedbackClearDelayMs)
            _state.update { prev ->
                if (prev.refreshState is ManualRefreshState.Succeeded ||
                    prev.refreshState is ManualRefreshState.FailedOffline ||
                    prev.refreshState is ManualRefreshState.FailedError
                ) {
                    prev.copy(refreshState = ManualRefreshState.Idle)
                } else {
                    prev
                }
            }
        }
    }

    fun clearRefreshFeedback() {
        feedbackResetJob?.cancel()
        _state.update { prev ->
            if (!prev.refreshState.isInProgress) prev.copy(refreshState = ManualRefreshState.Idle) else prev
        }
    }

    /**
     * Deterministically applies a verified state transition (used by tests to simulate real-time
     * connectivity drops, weak links, and recoveries without sleeping or real sockets).
     */
    fun updateStateForTesting(transform: (NetworkAppState) -> NetworkAppState) {
        _state.update(transform)
    }

    companion object {
        fun classifyOnlineTier(
            signalInfo: NetworkSignalInfo,
            downstreamKbps: Int = 0
        ): NetworkConnectivityTier = when {
            signalInfo.kind == NetworkKind.ETHERNET -> NetworkConnectivityTier.ONLINE_STRONG
            signalInfo.bars <= 1 || (downstreamKbps in 1..1_499) -> NetworkConnectivityTier.ONLINE_WEAK
            signalInfo.bars == 2 || (downstreamKbps in 1_500..7_999) -> NetworkConnectivityTier.ONLINE_FAIR
            else -> NetworkConnectivityTier.ONLINE_STRONG
        }

        private fun buildInitialState(snapshot: RawNetworkSnapshot, nowMs: Long): NetworkAppState {
            if (!snapshot.hasTransport) {
                return NetworkAppState(
                    tier = NetworkConnectivityTier.OFFLINE_NO_TRANSPORT,
                    signalInfo = snapshot.signalInfo,
                    hasTransport = false,
                    hasInternetAccess = false,
                    wasDisconnected = true,
                    requiresManualRefreshAfterRestore = true,
                    lastChangedAtMs = nowMs
                )
            }
            if (snapshot.hasCaptivePortal) {
                return NetworkAppState(
                    tier = NetworkConnectivityTier.OFFLINE_NO_INTERNET,
                    signalInfo = snapshot.signalInfo.copy(bars = 0, statusLabel = "No Internet"),
                    hasTransport = true,
                    hasInternetAccess = false,
                    wasDisconnected = true,
                    requiresManualRefreshAfterRestore = true,
                    lastChangedAtMs = nowMs
                )
            }
            val tier = classifyOnlineTier(snapshot.signalInfo, snapshot.downstreamKbps)
            return NetworkAppState(
                tier = tier,
                signalInfo = snapshot.signalInfo,
                hasTransport = true,
                hasInternetAccess = true,
                wasDisconnected = false,
                requiresManualRefreshAfterRestore = false,
                lastChangedAtMs = nowMs
            )
        }

        @Suppress("DEPRECATION")
        fun captureAndroidSnapshot(context: Context): RawNetworkSnapshot {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return RawNetworkSnapshot(
                    hasTransport = false,
                    hasValidatedCapability = false,
                    hasCaptivePortal = false,
                    signalInfo = NetworkSignalInfo()
                )
            val activeNetwork = cm.activeNetwork
                ?: return RawNetworkSnapshot(
                    hasTransport = false,
                    hasValidatedCapability = false,
                    hasCaptivePortal = false,
                    signalInfo = NetworkSignalInfo()
                )
            val caps = cm.getNetworkCapabilities(activeNetwork)
                ?: return RawNetworkSnapshot(
                    hasTransport = false,
                    hasValidatedCapability = false,
                    hasCaptivePortal = false,
                    signalInfo = NetworkSignalInfo()
                )

            val hasInternetCap = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            val hasValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            val hasCaptivePortal = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)
            val downKbps = caps.linkDownstreamBandwidthKbps.coerceAtLeast(0)
            val signalInfo = readNetworkSignalInfo(context)

            return RawNetworkSnapshot(
                hasTransport = hasInternetCap,
                hasValidatedCapability = hasValidated,
                hasCaptivePortal = hasCaptivePortal,
                signalInfo = signalInfo,
                downstreamKbps = downKbps
            )
        }

        fun createAndroidMonitor(
            appContext: Context,
            sharedHttpClient: OkHttpClient
        ): NetworkConnectivityMonitor {
            val ctx = appContext.applicationContext
            val probe = OkHttpInternetAccessibilityProbe(sharedHttpClient)
            return NetworkConnectivityMonitor(
                snapshotProvider = { captureAndroidSnapshot(ctx) },
                internetProbe = probe
            ).also { monitor ->
                monitor.startAndroidMonitoring(ctx)
            }
        }
    }
}
