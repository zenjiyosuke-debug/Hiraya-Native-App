package com.example.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.runtime.compositionLocalOf
import kotlinx.coroutines.CancellationException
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
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Five explicit, progressive network intelligence states for HIRAYA:
 *
 * - [CONNECTED]: Verified internet accessibility with healthy throughput (strong or fair).
 * - [WEAK_CONNECTION]: Verified internet accessibility, but low signal/bandwidth. Adaptive image
 *   loading is enabled; high-risk diamond gift transactions are blocked with a clear warning.
 * - [CONNECTION_LOST_GRACE_PERIOD]: Sudden internet loss detected. Previously rendered UI snapshots
 *   and already-loaded images stay temporarily visible & scrollable, while ALL new online fetches,
 *   pagination, and network-dependent interactions are immediately blocked.
 * - [FULLY_OFFLINE]: Sustained disconnection past the configured grace period (or app cold-started
 *   offline). Transitions into full offline presentation with a manual Refresh button.
 * - [RECONNECTING]: Transport returned and actual internet accessibility is being verified.
 *   Interactions remain blocked until verification completes.
 */
enum class NetworkPhase {
    CONNECTED,
    WEAK_CONNECTION,
    CONNECTION_LOST_GRACE_PERIOD,
    FULLY_OFFLINE,
    RECONNECTING
}

/**
 * Distinct low-level connectivity tiers separating transport availability from verified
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
 * Result of evaluating whether an online-dependent interaction may execute under the current
 * [NetworkAppState]. Separates UI visibility from interaction permissions.
 */
sealed class ActionPermissionResult {
    data object Allowed : ActionPermissionResult()
    data class BlockedOffline(val message: String) : ActionPermissionResult()
    data class BlockedReconnecting(val message: String) : ActionPermissionResult()
    data class BlockedWeakConnection(val message: String) : ActionPermissionResult()

    val isAllowed: Boolean
        get() = this is Allowed

    fun blockedMessageOrNull(): String? = when (this) {
        Allowed -> null
        is BlockedOffline -> message
        is BlockedReconnecting -> message
        is BlockedWeakConnection -> message
    }
}

/**
 * Dedicated exception types thrown/returned by repository boundaries when connectivity drops
 * mid-action or before execution (closing race conditions between UI tap and repository call).
 */
class OfflineNetworkException(
    message: String = OnlineActionGuard.DEFAULT_OFFLINE_MESSAGE
) : IOException(message)

class WeakNetworkException(
    message: String = OnlineActionGuard.DEFAULT_WEAK_GIFT_MESSAGE
) : IOException(message)

/**
 * Shared permission evaluator used at UI handlers, ViewModel methods, Repository boundaries,
 * and Gift/Transaction submission layers.
 */
object OnlineActionGuard {
    const val DEFAULT_OFFLINE_MESSAGE = "No internet connection. Please check your internet and try again."
    const val DEFAULT_RECONNECTING_MESSAGE = "Reconnecting to the internet. Please wait a moment and try again."
    const val DEFAULT_WEAK_GIFT_MESSAGE = "Weak connection. Please check your internet and try again."
    const val DEFAULT_CAPTIVE_PORTAL_MESSAGE = "Network sign-in required. Connect to the internet and try again."

    fun evaluateStandardAction(
        state: NetworkAppState,
        isGuestPreview: Boolean = false
    ): ActionPermissionResult {
        if (isGuestPreview) return ActionPermissionResult.Allowed
        return when (state.phase) {
            NetworkPhase.CONNECTED,
            NetworkPhase.WEAK_CONNECTION -> {
                if (state.hasInternetAccess) ActionPermissionResult.Allowed
                else ActionPermissionResult.BlockedOffline(offlineReasonFor(state))
            }
            NetworkPhase.RECONNECTING -> ActionPermissionResult.BlockedReconnecting(DEFAULT_RECONNECTING_MESSAGE)
            NetworkPhase.CONNECTION_LOST_GRACE_PERIOD,
            NetworkPhase.FULLY_OFFLINE -> ActionPermissionResult.BlockedOffline(offlineReasonFor(state))
        }
    }

    /**
     * Gift sending is strictly blocked while offline, during grace period, while reconnecting,
     * AND while on a weak/unstable connection to protect diamond balances.
     */
    fun evaluateGiftAction(
        state: NetworkAppState,
        isGuestPreview: Boolean = false
    ): ActionPermissionResult {
        if (isGuestPreview) return ActionPermissionResult.Allowed
        return when (state.phase) {
            NetworkPhase.CONNECTED -> {
                if (state.hasInternetAccess) ActionPermissionResult.Allowed
                else ActionPermissionResult.BlockedOffline(offlineReasonFor(state))
            }
            NetworkPhase.WEAK_CONNECTION -> ActionPermissionResult.BlockedWeakConnection(DEFAULT_WEAK_GIFT_MESSAGE)
            NetworkPhase.RECONNECTING -> ActionPermissionResult.BlockedReconnecting(DEFAULT_RECONNECTING_MESSAGE)
            NetworkPhase.CONNECTION_LOST_GRACE_PERIOD,
            NetworkPhase.FULLY_OFFLINE -> ActionPermissionResult.BlockedOffline(offlineReasonFor(state))
        }
    }

    fun offlineReasonFor(state: NetworkAppState): String = when {
        state.hasCaptivePortal -> DEFAULT_CAPTIVE_PORTAL_MESSAGE
        state.hasTransport && !state.hasInternetAccess ->
            "Connected to ${state.signalInfo.networkLabel}, but no internet access."
        else -> DEFAULT_OFFLINE_MESSAGE
    }
}

/**
 * Lifecycle state for a single-flight manual Refresh operation.
 */
sealed class ManualRefreshState {
    data object Idle : ManualRefreshState()
    data object Checking : ManualRefreshState()
    data object Reloading : ManualRefreshState()
    data class Succeeded(val message: String = "Connection restored. Content refreshed.") : ManualRefreshState()
    data class FailedOffline(val message: String = OnlineActionGuard.DEFAULT_OFFLINE_MESSAGE) : ManualRefreshState()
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
 *
 * Explicitly separates:
 * - Connectivity phase ([phase])
 * - Frozen snapshot preservation ([shouldPreserveFrozenSnapshot] vs [isContentHiddenForOffline])
 * - New remote loading & pagination permissions ([canLoadNewRemoteContent], [canPaginate])
 * - Online interaction permissions ([canExecuteOnlineAction], [canSendGift])
 */
data class NetworkAppState(
    val phase: NetworkPhase = NetworkPhase.CONNECTED,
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
    val hasCaptivePortal: Boolean = false,
    val wasDisconnected: Boolean = false,
    val requiresManualRefreshAfterRestore: Boolean = false,
    val showBackOnlineBanner: Boolean = false,
    val gracePeriodMs: Long = NetworkConnectivityMonitor.DEFAULT_OFFLINE_GRACE_PERIOD_MS,
    val gracePeriodStartedAtMs: Long? = null,
    val refreshState: ManualRefreshState = ManualRefreshState.Idle,
    val reloadGeneration: Long = 0L,
    val reconnectionGeneration: Long = 0L,
    val lastChangedAtMs: Long = 0L
) {
    val activeTransportKind: NetworkKind
        get() = signalInfo.kind

    val isInGracePeriod: Boolean
        get() = phase == NetworkPhase.CONNECTION_LOST_GRACE_PERIOD

    val isFullyOffline: Boolean
        get() = phase == NetworkPhase.FULLY_OFFLINE

    val isReconnecting: Boolean
        get() = phase == NetworkPhase.RECONNECTING

    /**
     * True whenever there is no verified internet accessibility (grace period or full offline).
     */
    val isOffline: Boolean
        get() = phase == NetworkPhase.CONNECTION_LOST_GRACE_PERIOD ||
            phase == NetworkPhase.FULLY_OFFLINE ||
            (!hasInternetAccess && phase != NetworkPhase.RECONNECTING)

    val isWeakOrSlow: Boolean
        get() = phase == NetworkPhase.WEAK_CONNECTION && hasInternetAccess

    val isFastAndStable: Boolean
        get() = phase == NetworkPhase.CONNECTED &&
            hasInternetAccess &&
            tier == NetworkConnectivityTier.ONLINE_STRONG

    /**
     * During grace period (and while verifying reconnection before going full offline),
     * previously rendered content and loaded images remain visible as a frozen snapshot.
     */
    val shouldPreserveFrozenSnapshot: Boolean
        get() = phase == NetworkPhase.CONNECTION_LOST_GRACE_PERIOD ||
            (phase == NetworkPhase.RECONNECTING && !requiresManualRefreshAfterRestore)

    /**
     * Full offline content hiding occurs ONLY once the app transitions into [NetworkPhase.FULLY_OFFLINE]
     * (after sustained connection failure past the grace period, or if launched cold offline).
     */
    val isContentHiddenForOffline: Boolean
        get() = phase == NetworkPhase.FULLY_OFFLINE

    /**
     * New remote content loading (Firestore listeners for new data, pagination, seat prefetch,
     * new remote image requests) stops IMMEDIATELY upon internet loss or while reconnecting.
     */
    val canLoadNewRemoteContent: Boolean
        get() = hasInternetAccess &&
            (phase == NetworkPhase.CONNECTED || phase == NetworkPhase.WEAK_CONNECTION)

    val canPaginate: Boolean
        get() = canLoadNewRemoteContent

    /**
     * Online-dependent user interactions (entering Live rooms, playing remote videos, like/follow,
     * commenting, sending chat messages) are immediately blocked when offline or reconnecting.
     * Visible frozen snapshot does NOT imply clickable.
     */
    val canExecuteOnlineAction: Boolean
        get() = hasInternetAccess &&
            (phase == NetworkPhase.CONNECTED || phase == NetworkPhase.WEAK_CONNECTION)

    /**
     * High-risk gift/diamond transactions require a verified healthy connection (blocked while
     * offline, in grace period, reconnecting, AND during weak/unstable connections).
     */
    val canSendGift: Boolean
        get() = hasInternetAccess && phase == NetworkPhase.CONNECTED

    val isRestoredAwaitingRefresh: Boolean
        get() = !isOffline && requiresManualRefreshAfterRestore

    fun gracePeriodRemainingMs(nowMs: Long): Long {
        if (!isInGracePeriod) return 0L
        val started = gracePeriodStartedAtMs ?: return gracePeriodMs.coerceAtLeast(0L)
        return (gracePeriodMs - (nowMs - started)).coerceAtLeast(0L)
    }
}

val LocalNetworkAppState = compositionLocalOf { NetworkAppState() }
val LocalIsGuestPreviewSession = compositionLocalOf { false }

/**
 * Lightweight, bounded reachability probe used ONLY on unvalidated transport transitions,
 * recovery verification, or explicit user-triggered Refresh taps — never polled in a background loop.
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
 *
 * Separates already-loaded images (frozen snapshot preserved during grace period) from
 * new unloaded remote image requests (stopped immediately on internet loss).
 */
object AdaptiveImageLoadingPolicy {
    const val NORMAL_LOAD_TIMEOUT_MS = 12_000L
    const val WEAK_LOAD_TIMEOUT_MS = 16_000L
    const val MAX_RETRY_ATTEMPTS = 1
    const val WEAK_RETRY_BACKOFF_MS = 450L

    /**
     * Full hiding of even previously loaded remote images happens only in [NetworkPhase.FULLY_OFFLINE].
     */
    fun shouldHideRemoteImage(
        state: NetworkAppState,
        isGuestPreview: Boolean
    ): Boolean = !isGuestPreview && state.isFullyOffline

    /**
     * Whether a previously loaded bitmap/memory-cached image should stay visible on screen.
     */
    fun shouldKeepAlreadyRenderedImage(
        state: NetworkAppState,
        isGuestPreview: Boolean
    ): Boolean = isGuestPreview || !state.isFullyOffline

    /**
     * Whether a brand-new remote image fetch may hit the network.
     * Stopped immediately during grace period, full offline, and reconnecting.
     */
    fun shouldAllowNewRemoteFetch(
        state: NetworkAppState,
        isGuestPreview: Boolean
    ): Boolean = isGuestPreview || state.canLoadNewRemoteContent

    /**
     * Online presence indicators (green dots, "online now" labels) are hidden immediately
     * when internet is lost (including during grace period and reconnecting) so stale presence
     * is never misrepresented as live.
     */
    fun shouldHideOnlineIndicator(
        state: NetworkAppState,
        isGuestPreview: Boolean
    ): Boolean = !isGuestPreview && !state.canExecuteOnlineAction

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
 * Centralized, app-wide progressive network monitor backed by a single
 * [ConnectivityManager.NetworkCallback].
 *
 * State transition guarantees:
 * 1. Event-driven via `registerDefaultNetworkCallback` (no aggressive background polling).
 * 2. Distinguishes transport availability from verified internet accessibility and captive portals.
 * 3. On sudden loss while online: enters [NetworkPhase.CONNECTION_LOST_GRACE_PERIOD] first so
 *    previously rendered snapshots stay temporarily visible while new loads and online interactions
 *    stop immediately.
 * 4. Only after sustained failure across [offlineGracePeriodMs] does it enter [NetworkPhase.FULLY_OFFLINE].
 * 5. On seamless Wi-Fi ↔ cellular handoff with validated capability: stays online without false
 *    offline flicker or snapshot clearing.
 * 6. On recovery from grace period or full offline: transitions through [NetworkPhase.RECONNECTING],
 *    verifies real internet accessibility, restores online permissions cleanly, surfaces a brief
 *    "Back online" indicator, and increments [NetworkAppState.reloadGeneration] (from full offline)
 *    or [NetworkAppState.reconnectionGeneration] (from grace period) at most once per outage.
 * 7. Manual Refresh remains single-flight protected via [Mutex] and always verifies actual reachability.
 */
class NetworkConnectivityMonitor(
    private val snapshotProvider: () -> RawNetworkSnapshot,
    private val internetProbe: InternetAccessibilityProbe,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    val offlineGracePeriodMs: Long = DEFAULT_OFFLINE_GRACE_PERIOD_MS,
    private val minProbeCooldownMs: Long = DEFAULT_MIN_PROBE_COOLDOWN_MS,
    private val feedbackClearDelayMs: Long = DEFAULT_FEEDBACK_CLEAR_DELAY_MS,
    private val backOnlineBannerDurationMs: Long = DEFAULT_BACK_ONLINE_BANNER_MS,
    private val requireProbeOnRecovery: Boolean = false
) {
    private val _state = MutableStateFlow(buildInitialState(snapshotProvider(), clockMs(), offlineGracePeriodMs))
    val state: StateFlow<NetworkAppState> = _state.asStateFlow()

    val currentState: NetworkAppState
        get() = _state.value

    private val registered = AtomicBoolean(false)
    private val refreshMutex = Mutex()
    private val lastProbeAtMs = AtomicLong(0L)
    private var unvalidatedProbeJob: Job? = null
    private var recoveryVerificationJob: Job? = null
    private var gracePeriodJob: Job? = null
    private var feedbackResetJob: Job? = null
    private var backOnlineClearJob: Job? = null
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
        onSystemSnapshotChanged(snapshotProvider())
    }

    fun stopAndroidMonitoring() {
        val cb = registeredCallback ?: return
        runCatching { connectivityManager?.unregisterNetworkCallback(cb) }
        registeredCallback = null
        registered.set(false)
        cancelPendingJobs()
    }

    private fun cancelPendingJobs() {
        unvalidatedProbeJob?.cancel()
        recoveryVerificationJob?.cancel()
        gracePeriodJob?.cancel()
        feedbackResetJob?.cancel()
        backOnlineClearJob?.cancel()
    }

    /**
     * Handles a new [ConnectivityManager] snapshot with zero polling.
     */
    fun onSystemSnapshotChanged(snapshot: RawNetworkSnapshot) {
        val now = clockMs()
        if (!snapshot.hasTransport) {
            unvalidatedProbeJob?.cancel()
            recoveryVerificationJob?.cancel()
            enterOfflineOrPreserveGrace(
                tier = NetworkConnectivityTier.OFFLINE_NO_TRANSPORT,
                signalInfo = snapshot.signalInfo.copy(
                    kind = NetworkKind.OFFLINE,
                    bars = 0,
                    networkLabel = "Offline",
                    statusLabel = "Offline",
                    detailLabel = "No active connection"
                ),
                hasTransport = false,
                hasCaptivePortal = false,
                nowMs = now
            )
            return
        }

        if (snapshot.hasCaptivePortal) {
            unvalidatedProbeJob?.cancel()
            recoveryVerificationJob?.cancel()
            enterOfflineOrPreserveGrace(
                tier = NetworkConnectivityTier.OFFLINE_NO_INTERNET,
                signalInfo = snapshot.signalInfo.copy(
                    bars = 0,
                    statusLabel = "No Internet",
                    detailLabel = "Sign-in required"
                ),
                hasTransport = true,
                hasCaptivePortal = true,
                nowMs = now
            )
            return
        }

        val current = _state.value
        val recoveringFromDisconnection =
            current.phase == NetworkPhase.CONNECTION_LOST_GRACE_PERIOD ||
                current.phase == NetworkPhase.FULLY_OFFLINE ||
                current.phase == NetworkPhase.RECONNECTING

        if (snapshot.hasValidatedCapability) {
            unvalidatedProbeJob?.cancel()
            if (recoveringFromDisconnection) {
                beginRecoveryVerification(
                    snapshot = snapshot,
                    trustValidatedCapability = !requireProbeOnRecovery,
                    nowMs = now
                )
            } else {
                // Seamless online update (including Wi-Fi <-> Cellular handoff or signal tier shift)
                applySteadyOnlineState(snapshot = snapshot, nowMs = now)
            }
            return
        }

        // Transport exists, but Android has not marked NET_CAPABILITY_VALIDATED yet.
        // If recovering from an outage, move to RECONNECTING while running a bounded reachability probe.
        if (recoveringFromDisconnection) {
            beginRecoveryVerification(
                snapshot = snapshot,
                trustValidatedCapability = false,
                nowMs = now
            )
            return
        }

        scheduleUnvalidatedInternetProbe(snapshot)
    }

    /**
     * Fast pre-check that callers may use before executing sensitive mutations.
     * Avoids polling; only probes if transport exists in an unvalidated/ambiguous state.
     */
    fun checkStandardActionPermission(isGuestPreview: Boolean = false): ActionPermissionResult =
        OnlineActionGuard.evaluateStandardAction(_state.value, isGuestPreview)

    fun checkGiftActionPermission(isGuestPreview: Boolean = false): ActionPermissionResult =
        OnlineActionGuard.evaluateGiftAction(_state.value, isGuestPreview)

    /**
     * Signals an observed network-layer failure (e.g., socket timeout/no route on a live request)
     * to trigger a single debounced reachability probe without aggressive loops.
     */
    fun reportObservedNetworkFailure() {
        val current = _state.value
        if (current.isOffline || current.isReconnecting) return
        val snapshot = snapshotProvider()
        if (!snapshot.hasTransport || snapshot.hasCaptivePortal) {
            onSystemSnapshotChanged(snapshot)
        } else {
            scheduleUnvalidatedInternetProbe(snapshot)
        }
    }

    private fun scheduleUnvalidatedInternetProbe(snapshot: RawNetworkSnapshot) {
        val now = clockMs()
        val last = lastProbeAtMs.get()
        if (unvalidatedProbeJob?.isActive == true) return
        if (now - last < minProbeCooldownMs) return
        lastProbeAtMs.set(now)

        unvalidatedProbeJob = scope.launch {
            val reachable = try {
                internetProbe.isInternetReachable()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
            val probeNow = clockMs()
            val latest = snapshotProvider()
            if (!latest.hasTransport) {
                enterOfflineOrPreserveGrace(
                    tier = NetworkConnectivityTier.OFFLINE_NO_TRANSPORT,
                    signalInfo = latest.signalInfo.copy(
                        kind = NetworkKind.OFFLINE,
                        bars = 0,
                        networkLabel = "Offline",
                        statusLabel = "Offline",
                        detailLabel = "No active connection"
                    ),
                    hasTransport = false,
                    hasCaptivePortal = false,
                    nowMs = probeNow
                )
            } else if (latest.hasCaptivePortal) {
                enterOfflineOrPreserveGrace(
                    tier = NetworkConnectivityTier.OFFLINE_NO_INTERNET,
                    signalInfo = latest.signalInfo.copy(
                        bars = 0,
                        statusLabel = "No Internet",
                        detailLabel = "Sign-in required"
                    ),
                    hasTransport = true,
                    hasCaptivePortal = true,
                    nowMs = probeNow
                )
            } else if (reachable || latest.hasValidatedCapability) {
                val cur = _state.value
                if (cur.isOffline || cur.isReconnecting) {
                    completeRecoveryToOnline(
                        snapshot = latest,
                        recoveredFromFullOffline = cur.isFullyOffline || cur.requiresManualRefreshAfterRestore,
                        nowMs = probeNow
                    )
                } else {
                    applySteadyOnlineState(snapshot = latest, nowMs = probeNow)
                }
            } else {
                enterOfflineOrPreserveGrace(
                    tier = NetworkConnectivityTier.OFFLINE_NO_INTERNET,
                    signalInfo = snapshot.signalInfo.copy(
                        bars = 0,
                        statusLabel = "No Internet",
                        detailLabel = "Connected without internet"
                    ),
                    hasTransport = true,
                    hasCaptivePortal = false,
                    nowMs = probeNow
                )
            }
        }
    }

    private fun enterOfflineOrPreserveGrace(
        tier: NetworkConnectivityTier,
        signalInfo: NetworkSignalInfo,
        hasTransport: Boolean,
        hasCaptivePortal: Boolean,
        nowMs: Long
    ) {
        backOnlineClearJob?.cancel()
        val prev = _state.value

        // If already FULLY_OFFLINE (or grace period is configured to 0), stay in FULLY_OFFLINE.
        if (prev.phase == NetworkPhase.FULLY_OFFLINE || offlineGracePeriodMs <= 0L) {
            gracePeriodJob?.cancel()
            _state.update {
                it.copy(
                    phase = NetworkPhase.FULLY_OFFLINE,
                    tier = tier,
                    signalInfo = signalInfo,
                    hasTransport = hasTransport,
                    hasInternetAccess = false,
                    hasCaptivePortal = hasCaptivePortal,
                    wasDisconnected = true,
                    requiresManualRefreshAfterRestore = true,
                    showBackOnlineBanner = false,
                    gracePeriodMs = offlineGracePeriodMs,
                    gracePeriodStartedAtMs = null,
                    lastChangedAtMs = nowMs
                )
            }
            return
        }

        // Preserve original outage start timestamp so duplicate callbacks never extend the grace timer.
        val startedAt = prev.gracePeriodStartedAtMs ?: nowMs
        val elapsed = (nowMs - startedAt).coerceAtLeast(0L)
        val remaining = (offlineGracePeriodMs - elapsed).coerceAtLeast(0L)

        if (remaining == 0L) {
            gracePeriodJob?.cancel()
            _state.update {
                it.copy(
                    phase = NetworkPhase.FULLY_OFFLINE,
                    tier = tier,
                    signalInfo = signalInfo,
                    hasTransport = hasTransport,
                    hasInternetAccess = false,
                    hasCaptivePortal = hasCaptivePortal,
                    wasDisconnected = true,
                    requiresManualRefreshAfterRestore = true,
                    showBackOnlineBanner = false,
                    gracePeriodMs = offlineGracePeriodMs,
                    gracePeriodStartedAtMs = null,
                    lastChangedAtMs = nowMs
                )
            }
            return
        }

        _state.update {
            it.copy(
                phase = NetworkPhase.CONNECTION_LOST_GRACE_PERIOD,
                tier = tier,
                signalInfo = signalInfo,
                hasTransport = hasTransport,
                hasInternetAccess = false,
                hasCaptivePortal = hasCaptivePortal,
                wasDisconnected = true,
                requiresManualRefreshAfterRestore = false,
                showBackOnlineBanner = false,
                gracePeriodMs = offlineGracePeriodMs,
                gracePeriodStartedAtMs = startedAt,
                lastChangedAtMs = nowMs
            )
        }

        if (gracePeriodJob?.isActive != true) {
            scheduleGracePeriodExpiration(remaining)
        }
    }

    private fun scheduleGracePeriodExpiration(delayMs: Long) {
        gracePeriodJob?.cancel()
        gracePeriodJob = scope.launch {
            delay(delayMs.coerceAtLeast(0L))
            val current = _state.value
            if (current.phase == NetworkPhase.CONNECTION_LOST_GRACE_PERIOD && !current.hasInternetAccess) {
                val now = clockMs()
                _state.update { prev ->
                    if (prev.phase == NetworkPhase.CONNECTION_LOST_GRACE_PERIOD && !prev.hasInternetAccess) {
                        prev.copy(
                            phase = NetworkPhase.FULLY_OFFLINE,
                            hasInternetAccess = false,
                            requiresManualRefreshAfterRestore = true,
                            showBackOnlineBanner = false,
                            gracePeriodStartedAtMs = null,
                            lastChangedAtMs = now
                        )
                    } else {
                        prev
                    }
                }
            }
        }
    }

    private fun beginRecoveryVerification(
        snapshot: RawNetworkSnapshot,
        trustValidatedCapability: Boolean,
        nowMs: Long
    ) {
        val prev = _state.value
        val wasFullOffline = prev.phase == NetworkPhase.FULLY_OFFLINE || prev.requiresManualRefreshAfterRestore
        val preservedGraceStart = prev.gracePeriodStartedAtMs

        // Always transition visibly through RECONNECTING while keeping interactions blocked.
        gracePeriodJob?.cancel()
        _state.update { cur ->
            cur.copy(
                phase = NetworkPhase.RECONNECTING,
                signalInfo = snapshot.signalInfo,
                hasTransport = true,
                hasInternetAccess = false,
                hasCaptivePortal = false,
                requiresManualRefreshAfterRestore = wasFullOffline,
                showBackOnlineBanner = false,
                gracePeriodStartedAtMs = preservedGraceStart,
                lastChangedAtMs = nowMs
            )
        }

        if (trustValidatedCapability && snapshot.hasValidatedCapability) {
            recoveryVerificationJob?.cancel()
            completeRecoveryToOnline(
                snapshot = snapshot,
                recoveredFromFullOffline = wasFullOffline,
                nowMs = clockMs()
            )
            return
        }

        if (recoveryVerificationJob?.isActive == true) return
        lastProbeAtMs.set(nowMs)
        recoveryVerificationJob = scope.launch {
            val reachable = try {
                internetProbe.isInternetReachable()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
            val verifyNow = clockMs()
            val latest = snapshotProvider()
            if (!latest.hasTransport) {
                resumeOfflineAfterFailedRecovery(
                    tier = NetworkConnectivityTier.OFFLINE_NO_TRANSPORT,
                    signalInfo = latest.signalInfo.copy(
                        kind = NetworkKind.OFFLINE,
                        bars = 0,
                        networkLabel = "Offline",
                        statusLabel = "Offline",
                        detailLabel = "No active connection"
                    ),
                    hasTransport = false,
                    hasCaptivePortal = false,
                    wasFullOffline = wasFullOffline,
                    preservedGraceStart = preservedGraceStart,
                    nowMs = verifyNow
                )
            } else if (latest.hasCaptivePortal) {
                resumeOfflineAfterFailedRecovery(
                    tier = NetworkConnectivityTier.OFFLINE_NO_INTERNET,
                    signalInfo = latest.signalInfo.copy(
                        bars = 0,
                        statusLabel = "No Internet",
                        detailLabel = "Sign-in required"
                    ),
                    hasTransport = true,
                    hasCaptivePortal = true,
                    wasFullOffline = wasFullOffline,
                    preservedGraceStart = preservedGraceStart,
                    nowMs = verifyNow
                )
            } else if (reachable || (latest.hasValidatedCapability && !requireProbeOnRecovery)) {
                completeRecoveryToOnline(
                    snapshot = latest,
                    recoveredFromFullOffline = wasFullOffline,
                    nowMs = verifyNow
                )
            } else {
                resumeOfflineAfterFailedRecovery(
                    tier = NetworkConnectivityTier.OFFLINE_NO_INTERNET,
                    signalInfo = latest.signalInfo.copy(
                        bars = 0,
                        statusLabel = "No Internet",
                        detailLabel = "Connected without internet"
                    ),
                    hasTransport = true,
                    hasCaptivePortal = false,
                    wasFullOffline = wasFullOffline,
                    preservedGraceStart = preservedGraceStart,
                    nowMs = verifyNow
                )
            }
        }
    }

    private fun resumeOfflineAfterFailedRecovery(
        tier: NetworkConnectivityTier,
        signalInfo: NetworkSignalInfo,
        hasTransport: Boolean,
        hasCaptivePortal: Boolean,
        wasFullOffline: Boolean,
        preservedGraceStart: Long?,
        nowMs: Long
    ) {
        if (wasFullOffline || preservedGraceStart == null || offlineGracePeriodMs <= 0L) {
            _state.update { prev ->
                prev.copy(
                    phase = NetworkPhase.FULLY_OFFLINE,
                    tier = tier,
                    signalInfo = signalInfo,
                    hasTransport = hasTransport,
                    hasInternetAccess = false,
                    hasCaptivePortal = hasCaptivePortal,
                    requiresManualRefreshAfterRestore = true,
                    gracePeriodStartedAtMs = null,
                    lastChangedAtMs = nowMs
                )
            }
            return
        }
        val remaining = (offlineGracePeriodMs - (nowMs - preservedGraceStart).coerceAtLeast(0L)).coerceAtLeast(0L)
        if (remaining == 0L) {
            _state.update { prev ->
                prev.copy(
                    phase = NetworkPhase.FULLY_OFFLINE,
                    tier = tier,
                    signalInfo = signalInfo,
                    hasTransport = hasTransport,
                    hasInternetAccess = false,
                    hasCaptivePortal = hasCaptivePortal,
                    requiresManualRefreshAfterRestore = true,
                    gracePeriodStartedAtMs = null,
                    lastChangedAtMs = nowMs
                )
            }
        } else {
            _state.update { prev ->
                prev.copy(
                    phase = NetworkPhase.CONNECTION_LOST_GRACE_PERIOD,
                    tier = tier,
                    signalInfo = signalInfo,
                    hasTransport = hasTransport,
                    hasInternetAccess = false,
                    hasCaptivePortal = hasCaptivePortal,
                    requiresManualRefreshAfterRestore = false,
                    gracePeriodStartedAtMs = preservedGraceStart,
                    lastChangedAtMs = nowMs
                )
            }
            scheduleGracePeriodExpiration(remaining)
        }
    }

    private fun completeRecoveryToOnline(
        snapshot: RawNetworkSnapshot,
        recoveredFromFullOffline: Boolean,
        nowMs: Long
    ) {
        gracePeriodJob?.cancel()
        val onlineTier = classifyOnlineTier(snapshot.signalInfo, snapshot.downstreamKbps)
        val onlinePhase = phaseForOnlineTier(onlineTier)
        _state.update { prev ->
            val nextRefresh = if (prev.refreshState is ManualRefreshState.FailedOffline) {
                ManualRefreshState.Idle
            } else {
                prev.refreshState
            }
            prev.copy(
                phase = onlinePhase,
                tier = onlineTier,
                signalInfo = snapshot.signalInfo,
                hasTransport = true,
                hasInternetAccess = true,
                hasCaptivePortal = false,
                requiresManualRefreshAfterRestore = false,
                showBackOnlineBanner = true,
                gracePeriodStartedAtMs = null,
                refreshState = nextRefresh,
                reloadGeneration = if (recoveredFromFullOffline) prev.reloadGeneration + 1L else prev.reloadGeneration,
                reconnectionGeneration = prev.reconnectionGeneration + 1L,
                lastChangedAtMs = nowMs
            )
        }
        scheduleBackOnlineBannerClear()
    }

    private fun applySteadyOnlineState(
        snapshot: RawNetworkSnapshot,
        nowMs: Long
    ) {
        val onlineTier = classifyOnlineTier(snapshot.signalInfo, snapshot.downstreamKbps)
        val onlinePhase = phaseForOnlineTier(onlineTier)
        _state.update { prev ->
            prev.copy(
                phase = onlinePhase,
                tier = onlineTier,
                signalInfo = snapshot.signalInfo,
                hasTransport = true,
                hasInternetAccess = true,
                hasCaptivePortal = false,
                requiresManualRefreshAfterRestore = false,
                gracePeriodStartedAtMs = null,
                lastChangedAtMs = nowMs
            )
        }
    }

    /**
     * Controlled single-flight manual Refresh operation:
     * - Ignores repeated concurrent taps while a refresh is already active.
     * - Verifies actual internet accessibility (not just Wi-Fi/cellular transport).
     * - If offline: returns [ManualRefreshOutcome.STILL_OFFLINE] with a clear feedback message
     *   and does NOT increment [NetworkAppState.reloadGeneration] or reset navigation.
     * - If online: transitions through [NetworkPhase.RECONNECTING], runs optional [onReload],
     *   restores online phase ([CONNECTED] or [WEAK_CONNECTION]), displays brief "Back online"
     *   indicator, and increments [NetworkAppState.reloadGeneration] exactly once.
     */
    suspend fun performManualRefresh(
        onReload: suspend () -> Result<Unit> = { Result.success(Unit) }
    ): ManualRefreshOutcome {
        if (!refreshMutex.tryLock()) {
            return ManualRefreshOutcome.IGNORED_IN_PROGRESS
        }
        feedbackResetJob?.cancel()
        try {
            val prevBeforeRefresh = _state.value
            val wasFullOffline = prevBeforeRefresh.phase == NetworkPhase.FULLY_OFFLINE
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
                    OnlineActionGuard.DEFAULT_CAPTIVE_PORTAL_MESSAGE
                } else {
                    OnlineActionGuard.DEFAULT_OFFLINE_MESSAGE
                }
                val nextPhase = if (wasFullOffline || offlineGracePeriodMs <= 0L) {
                    NetworkPhase.FULLY_OFFLINE
                } else {
                    prevBeforeRefresh.phase.takeIf {
                        it == NetworkPhase.CONNECTION_LOST_GRACE_PERIOD || it == NetworkPhase.FULLY_OFFLINE
                    } ?: NetworkPhase.FULLY_OFFLINE
                }
                _state.update { prev ->
                    prev.copy(
                        phase = nextPhase,
                        tier = offlineTier,
                        signalInfo = snapshot.signalInfo.copy(
                            kind = if (!snapshot.hasTransport) NetworkKind.OFFLINE else snapshot.signalInfo.kind,
                            bars = 0,
                            statusLabel = if (!snapshot.hasTransport) "Offline" else "No Internet"
                        ),
                        hasTransport = snapshot.hasTransport,
                        hasInternetAccess = false,
                        hasCaptivePortal = snapshot.hasCaptivePortal,
                        wasDisconnected = true,
                        requiresManualRefreshAfterRestore = nextPhase == NetworkPhase.FULLY_OFFLINE,
                        showBackOnlineBanner = false,
                        refreshState = ManualRefreshState.FailedOffline(offlineMsg),
                        lastChangedAtMs = now
                    )
                }
                scheduleFeedbackClear()
                return ManualRefreshOutcome.STILL_OFFLINE
            }

            // Always verify real internet accessibility on manual Refresh.
            lastProbeAtMs.set(now)
            val reachable = try {
                internetProbe.isInternetReachable()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
            if (!reachable) {
                val msg = "Connected to ${snapshot.signalInfo.networkLabel}, but no internet access."
                val nextPhase = if (wasFullOffline || offlineGracePeriodMs <= 0L) {
                    NetworkPhase.FULLY_OFFLINE
                } else {
                    prevBeforeRefresh.phase.takeIf {
                        it == NetworkPhase.CONNECTION_LOST_GRACE_PERIOD || it == NetworkPhase.FULLY_OFFLINE
                    } ?: NetworkPhase.FULLY_OFFLINE
                }
                _state.update { prev ->
                    prev.copy(
                        phase = nextPhase,
                        tier = NetworkConnectivityTier.OFFLINE_NO_INTERNET,
                        signalInfo = snapshot.signalInfo.copy(
                            bars = 0,
                            statusLabel = "No Internet",
                            detailLabel = "No internet access"
                        ),
                        hasTransport = true,
                        hasInternetAccess = false,
                        hasCaptivePortal = false,
                        wasDisconnected = true,
                        requiresManualRefreshAfterRestore = nextPhase == NetworkPhase.FULLY_OFFLINE,
                        showBackOnlineBanner = false,
                        refreshState = ManualRefreshState.FailedOffline(msg),
                        lastChangedAtMs = clockMs()
                    )
                }
                scheduleFeedbackClear()
                return ManualRefreshOutcome.STILL_OFFLINE
            }

            gracePeriodJob?.cancel()
            val onlineTier = classifyOnlineTier(snapshot.signalInfo, snapshot.downstreamKbps)
            val onlinePhase = phaseForOnlineTier(onlineTier)
            _state.update { prev ->
                prev.copy(
                    phase = NetworkPhase.RECONNECTING,
                    tier = onlineTier,
                    signalInfo = snapshot.signalInfo,
                    hasTransport = true,
                    hasInternetAccess = false,
                    hasCaptivePortal = false,
                    refreshState = ManualRefreshState.Reloading,
                    lastChangedAtMs = clockMs()
                )
            }

            val reloadResult = try {
                onReload()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
            return if (reloadResult.isSuccess) {
                _state.update { prev ->
                    prev.copy(
                        phase = onlinePhase,
                        tier = onlineTier,
                        signalInfo = snapshot.signalInfo,
                        hasTransport = true,
                        hasInternetAccess = true,
                        hasCaptivePortal = false,
                        requiresManualRefreshAfterRestore = false,
                        showBackOnlineBanner = true,
                        gracePeriodStartedAtMs = null,
                        reloadGeneration = prev.reloadGeneration + 1L,
                        reconnectionGeneration = prev.reconnectionGeneration + 1L,
                        refreshState = ManualRefreshState.Succeeded("Content refreshed."),
                        lastChangedAtMs = clockMs()
                    )
                }
                scheduleFeedbackClear()
                scheduleBackOnlineBannerClear()
                ManualRefreshOutcome.RELOADED
            } else {
                val errMsg = reloadResult.exceptionOrNull()?.localizedMessage
                    ?.takeIf { it.isNotBlank() }
                    ?: "Could not reload content. Tap Refresh to try again."
                _state.update { prev ->
                    prev.copy(
                        phase = if (wasFullOffline) NetworkPhase.FULLY_OFFLINE else onlinePhase,
                        hasInternetAccess = !wasFullOffline,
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

    private fun scheduleBackOnlineBannerClear() {
        if (backOnlineBannerDurationMs <= 0L) return
        backOnlineClearJob?.cancel()
        backOnlineClearJob = scope.launch {
            delay(backOnlineBannerDurationMs)
            _state.update { prev ->
                if (prev.showBackOnlineBanner) prev.copy(showBackOnlineBanner = false) else prev
            }
        }
    }

    fun dismissBackOnlineBanner() {
        backOnlineClearJob?.cancel()
        _state.update { if (it.showBackOnlineBanner) it.copy(showBackOnlineBanner = false) else it }
    }

    fun clearRefreshFeedback() {
        feedbackResetJob?.cancel()
        _state.update { prev ->
            if (!prev.refreshState.isInProgress) prev.copy(refreshState = ManualRefreshState.Idle) else prev
        }
    }

    /**
     * Deterministically forces an active grace period into [NetworkPhase.FULLY_OFFLINE] (used in tests).
     */
    fun forceExpireGracePeriodForTesting() {
        gracePeriodJob?.cancel()
        _state.update { prev ->
            if (prev.phase == NetworkPhase.CONNECTION_LOST_GRACE_PERIOD) {
                prev.copy(
                    phase = NetworkPhase.FULLY_OFFLINE,
                    hasInternetAccess = false,
                    requiresManualRefreshAfterRestore = true,
                    gracePeriodStartedAtMs = null,
                    lastChangedAtMs = clockMs()
                )
            } else {
                prev
            }
        }
    }

    /**
     * Deterministically applies a verified state transition (used by tests to simulate real-time
     * connectivity drops, grace periods, weak links, and recoveries without real sockets).
     */
    fun updateStateForTesting(transform: (NetworkAppState) -> NetworkAppState) {
        gracePeriodJob?.cancel()
        recoveryVerificationJob?.cancel()
        _state.update(transform)
    }

    companion object {
        const val DEFAULT_OFFLINE_GRACE_PERIOD_MS = 10_000L
        const val DEFAULT_MIN_PROBE_COOLDOWN_MS = 2_500L
        const val DEFAULT_FEEDBACK_CLEAR_DELAY_MS = 3_000L
        const val DEFAULT_BACK_ONLINE_BANNER_MS = 3_500L

        fun classifyOnlineTier(
            signalInfo: NetworkSignalInfo,
            downstreamKbps: Int = 0
        ): NetworkConnectivityTier = when {
            signalInfo.kind == NetworkKind.ETHERNET -> NetworkConnectivityTier.ONLINE_STRONG
            signalInfo.bars <= 1 || (downstreamKbps in 1..1_499) -> NetworkConnectivityTier.ONLINE_WEAK
            signalInfo.bars == 2 || (downstreamKbps in 1_500..7_999) -> NetworkConnectivityTier.ONLINE_FAIR
            else -> NetworkConnectivityTier.ONLINE_STRONG
        }

        fun phaseForOnlineTier(tier: NetworkConnectivityTier): NetworkPhase = when (tier) {
            NetworkConnectivityTier.ONLINE_WEAK -> NetworkPhase.WEAK_CONNECTION
            NetworkConnectivityTier.ONLINE_FAIR,
            NetworkConnectivityTier.ONLINE_STRONG -> NetworkPhase.CONNECTED
            NetworkConnectivityTier.OFFLINE_NO_INTERNET,
            NetworkConnectivityTier.OFFLINE_NO_TRANSPORT -> NetworkPhase.FULLY_OFFLINE
        }

        private fun buildInitialState(
            snapshot: RawNetworkSnapshot,
            nowMs: Long,
            gracePeriodMs: Long
        ): NetworkAppState {
            // Cold-starting without connectivity has no previously rendered snapshot to preserve,
            // so start directly in FULLY_OFFLINE.
            if (!snapshot.hasTransport) {
                return NetworkAppState(
                    phase = NetworkPhase.FULLY_OFFLINE,
                    tier = NetworkConnectivityTier.OFFLINE_NO_TRANSPORT,
                    signalInfo = snapshot.signalInfo,
                    hasTransport = false,
                    hasInternetAccess = false,
                    hasCaptivePortal = false,
                    wasDisconnected = true,
                    requiresManualRefreshAfterRestore = true,
                    gracePeriodMs = gracePeriodMs,
                    lastChangedAtMs = nowMs
                )
            }
            if (snapshot.hasCaptivePortal) {
                return NetworkAppState(
                    phase = NetworkPhase.FULLY_OFFLINE,
                    tier = NetworkConnectivityTier.OFFLINE_NO_INTERNET,
                    signalInfo = snapshot.signalInfo.copy(bars = 0, statusLabel = "No Internet"),
                    hasTransport = true,
                    hasInternetAccess = false,
                    hasCaptivePortal = true,
                    wasDisconnected = true,
                    requiresManualRefreshAfterRestore = true,
                    gracePeriodMs = gracePeriodMs,
                    lastChangedAtMs = nowMs
                )
            }
            val tier = classifyOnlineTier(snapshot.signalInfo, snapshot.downstreamKbps)
            return NetworkAppState(
                phase = phaseForOnlineTier(tier),
                tier = tier,
                signalInfo = snapshot.signalInfo,
                hasTransport = true,
                hasInternetAccess = true,
                hasCaptivePortal = false,
                wasDisconnected = false,
                requiresManualRefreshAfterRestore = false,
                gracePeriodMs = gracePeriodMs,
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
            sharedHttpClient: OkHttpClient,
            offlineGracePeriodMs: Long = DEFAULT_OFFLINE_GRACE_PERIOD_MS
        ): NetworkConnectivityMonitor {
            val ctx = appContext.applicationContext
            val probe = OkHttpInternetAccessibilityProbe(sharedHttpClient)
            return NetworkConnectivityMonitor(
                snapshotProvider = { captureAndroidSnapshot(ctx) },
                internetProbe = probe,
                offlineGracePeriodMs = offlineGracePeriodMs
            ).also { monitor ->
                monitor.startAndroidMonitoring(ctx)
            }
        }
    }
}
