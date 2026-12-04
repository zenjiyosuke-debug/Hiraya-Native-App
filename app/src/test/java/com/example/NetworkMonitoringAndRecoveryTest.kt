package com.example

import com.example.core.ActionPermissionResult
import com.example.core.AdaptiveImageLoadingPolicy
import com.example.core.InternetAccessibilityProbe
import com.example.core.LiveKitConnectionGuard
import com.example.core.LiveKitStatus
import com.example.core.LiveRoomStageCoordinator
import com.example.core.ManualRefreshOutcome
import com.example.core.ManualRefreshState
import com.example.core.NetworkAppState
import com.example.core.NetworkConnectivityMonitor
import com.example.core.NetworkConnectivityTier
import com.example.core.NetworkKind
import com.example.core.NetworkPhase
import com.example.core.NetworkSignalInfo
import com.example.core.OnlineActionGuard
import com.example.core.RawNetworkSnapshot
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

/**
 * Automated unit test suite covering HIRAYA's progressive 5-state network intelligence system:
 * - NETWORK: grace period on sudden loss, duplicate onLost non-extension, temporary interruption
 *   recovery, sustained failure -> FULLY_OFFLINE, captive portal, Wi-Fi without internet,
 *   seamless Wi-Fi <-> cellular validated handoff, failed recovery probe fallback, cold-start offline.
 * - INTERACTION BLOCKING: OnlineActionGuard separation across standard vs gift actions.
 * - RECOVERY: manual Refresh while offline, single-flight concurrent Refresh, Refresh after recovery,
 *   LiveKitConnectionGuard duplicate-attempt prevention.
 * - WEAK CONNECTION: AdaptiveImageLoadingPolicy downscale, extended timeouts, frozen image
 *   retention during grace period, immediate new-fetch blocking & presence hiding, slow Live join.
 */
class NetworkMonitoringAndRecoveryTest {

    private fun strongWifiSnapshot() = RawNetworkSnapshot(
        hasTransport = true,
        hasValidatedCapability = true,
        hasCaptivePortal = false,
        signalInfo = NetworkSignalInfo(
            kind = NetworkKind.WIFI,
            networkLabel = "Wi-Fi",
            bars = 4,
            statusLabel = "Excellent",
            detailLabel = "4/4 bars"
        ),
        downstreamKbps = 50_000
    )

    private fun strongCellularSnapshot() = RawNetworkSnapshot(
        hasTransport = true,
        hasValidatedCapability = true,
        hasCaptivePortal = false,
        signalInfo = NetworkSignalInfo(
            kind = NetworkKind.CELLULAR,
            networkLabel = "5G",
            bars = 4,
            statusLabel = "Excellent",
            detailLabel = "4/4 bars"
        ),
        downstreamKbps = 45_000
    )

    private fun weakCellularSnapshot() = RawNetworkSnapshot(
        hasTransport = true,
        hasValidatedCapability = true,
        hasCaptivePortal = false,
        signalInfo = NetworkSignalInfo(
            kind = NetworkKind.CELLULAR,
            networkLabel = "4G LTE",
            bars = 1,
            statusLabel = "Weak",
            detailLabel = "1/4 bars"
        ),
        downstreamKbps = 800
    )

    private fun offlineNoTransportSnapshot() = RawNetworkSnapshot(
        hasTransport = false,
        hasValidatedCapability = false,
        hasCaptivePortal = false,
        signalInfo = NetworkSignalInfo(
            kind = NetworkKind.OFFLINE,
            networkLabel = "Offline",
            bars = 0,
            statusLabel = "Offline",
            detailLabel = "No active connection"
        ),
        downstreamKbps = 0
    )

    private fun wifiWithoutInternetSnapshot() = RawNetworkSnapshot(
        hasTransport = true,
        hasValidatedCapability = false,
        hasCaptivePortal = false,
        signalInfo = NetworkSignalInfo(
            kind = NetworkKind.WIFI,
            networkLabel = "Wi-Fi",
            bars = 3,
            statusLabel = "Good",
            detailLabel = "3/4 bars"
        ),
        downstreamKbps = 20_000
    )

    private fun captivePortalSnapshot() = RawNetworkSnapshot(
        hasTransport = true,
        hasValidatedCapability = false,
        hasCaptivePortal = true,
        signalInfo = NetworkSignalInfo(
            kind = NetworkKind.WIFI,
            networkLabel = "Hotel Wi-Fi",
            bars = 3,
            statusLabel = "No Internet",
            detailLabel = "Sign-in required"
        ),
        downstreamKbps = 10_000
    )

    // --- NETWORK ---

    @Test
    fun suddenInternetLoss_entersGracePeriodPreservingSnapshotAndBlockingNewActions() {
        val current = AtomicReference(strongWifiSnapshot())
        val clock = AtomicLong(1_000L)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val monitor = NetworkConnectivityMonitor(
                snapshotProvider = { current.get() },
                internetProbe = InternetAccessibilityProbe { false },
                scope = scope,
                clockMs = { clock.get() },
                offlineGracePeriodMs = 10_000L,
                feedbackClearDelayMs = 60_000L
            )
            assertEquals(NetworkPhase.CONNECTED, monitor.currentState.phase)
            assertTrue(monitor.currentState.canLoadNewRemoteContent)
            assertTrue(monitor.currentState.canExecuteOnlineAction)
            assertTrue(monitor.currentState.canSendGift)

            // Sudden drop -> CONNECTION_LOST_GRACE_PERIOD (NOT immediate FULLY_OFFLINE)
            clock.set(5_000L)
            val lost = offlineNoTransportSnapshot()
            current.set(lost)
            monitor.onSystemSnapshotChanged(lost)

            val grace = monitor.currentState
            assertEquals(NetworkPhase.CONNECTION_LOST_GRACE_PERIOD, grace.phase)
            assertEquals(NetworkConnectivityTier.OFFLINE_NO_TRANSPORT, grace.tier)
            assertTrue(grace.isInGracePeriod)
            assertFalse(grace.isFullyOffline)
            assertTrue(grace.isOffline)
            assertTrue(grace.shouldPreserveFrozenSnapshot)
            assertFalse(grace.isContentHiddenForOffline)
            assertFalse(grace.canLoadNewRemoteContent)
            assertFalse(grace.canPaginate)
            assertFalse(grace.canExecuteOnlineAction)
            assertFalse(grace.canSendGift)
            assertEquals(5_000L, grace.gracePeriodStartedAtMs)
            assertEquals(10_000L, grace.gracePeriodRemainingMs(5_000L))
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun duplicateOnLostCallbacks_doNotExtendGracePeriodTimer() {
        val current = AtomicReference(strongWifiSnapshot())
        val clock = AtomicLong(1_000L)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val monitor = NetworkConnectivityMonitor(
                snapshotProvider = { current.get() },
                internetProbe = InternetAccessibilityProbe { false },
                scope = scope,
                clockMs = { clock.get() },
                offlineGracePeriodMs = 10_000L
            )

            clock.set(2_000L)
            val lost = offlineNoTransportSnapshot()
            current.set(lost)
            monitor.onSystemSnapshotChanged(lost)
            val firstStart = monitor.currentState.gracePeriodStartedAtMs
            assertEquals(2_000L, firstStart)

            // Duplicate onLost 4 seconds later -> original start timestamp preserved
            clock.set(6_000L)
            monitor.onSystemSnapshotChanged(lost)
            assertEquals(NetworkPhase.CONNECTION_LOST_GRACE_PERIOD, monitor.currentState.phase)
            assertEquals(2_000L, monitor.currentState.gracePeriodStartedAtMs)
            assertEquals(6_000L, monitor.currentState.gracePeriodRemainingMs(6_000L))

            // Once elapsed >= offlineGracePeriodMs, next snapshot immediately enters FULLY_OFFLINE
            clock.set(12_000L)
            monitor.onSystemSnapshotChanged(lost)
            assertEquals(NetworkPhase.FULLY_OFFLINE, monitor.currentState.phase)
            assertTrue(monitor.currentState.isContentHiddenForOffline)
            assertNull(monitor.currentState.gracePeriodStartedAtMs)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun sustainedDisconnection_transitionsAutomaticallyToFullyOfflineAfterGraceWindow() = runBlocking {
        val current = AtomicReference(strongWifiSnapshot())
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val monitor = NetworkConnectivityMonitor(
                snapshotProvider = { current.get() },
                internetProbe = InternetAccessibilityProbe { false },
                scope = scope,
                offlineGracePeriodMs = 80L,
                feedbackClearDelayMs = 60_000L
            )

            val lost = offlineNoTransportSnapshot()
            current.set(lost)
            monitor.onSystemSnapshotChanged(lost)
            assertEquals(NetworkPhase.CONNECTION_LOST_GRACE_PERIOD, monitor.currentState.phase)
            assertFalse(monitor.currentState.isContentHiddenForOffline)

            // Wait past the configured 80ms grace window
            delay(200L)

            val offline = monitor.currentState
            assertEquals(NetworkPhase.FULLY_OFFLINE, offline.phase)
            assertTrue(offline.isFullyOffline)
            assertTrue(offline.isContentHiddenForOffline)
            assertFalse(offline.shouldPreserveFrozenSnapshot)
            assertFalse(offline.canExecuteOnlineAction)
            assertFalse(offline.canLoadNewRemoteContent)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun temporaryInterruptionRecoveringWithinGraceWindow_preservesSnapshotAndShowsBackOnline() {
        val current = AtomicReference(strongWifiSnapshot())
        val clock = AtomicLong(1_000L)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val monitor = NetworkConnectivityMonitor(
                snapshotProvider = { current.get() },
                internetProbe = InternetAccessibilityProbe { true },
                scope = scope,
                clockMs = { clock.get() },
                offlineGracePeriodMs = 10_000L,
                backOnlineBannerDurationMs = 60_000L
            )

            // Drop into grace period
            clock.set(2_000L)
            current.set(offlineNoTransportSnapshot())
            monitor.onSystemSnapshotChanged(current.get())
            assertEquals(NetworkPhase.CONNECTION_LOST_GRACE_PERIOD, monitor.currentState.phase)

            // Recover validated connection 3 seconds later (inside 10s grace window)
            clock.set(5_000L)
            current.set(strongWifiSnapshot())
            monitor.onSystemSnapshotChanged(current.get())

            val recovered = monitor.currentState
            assertEquals(NetworkPhase.CONNECTED, recovered.phase)
            assertTrue(recovered.hasInternetAccess)
            assertTrue(recovered.canExecuteOnlineAction)
            assertTrue(recovered.canSendGift)
            assertTrue(recovered.showBackOnlineBanner)
            // Recovering from grace period preserves frozen snapshot (reloadGeneration stays 0)
            assertEquals(0L, recovered.reloadGeneration)
            assertEquals(1L, recovered.reconnectionGeneration)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun recoveryVerificationWithProbe_transitionsThroughReconnectingBeforeConnected() = runBlocking {
        val current = AtomicReference(strongWifiSnapshot())
        val probeGate = CompletableDeferred<Boolean>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val monitor = NetworkConnectivityMonitor(
                snapshotProvider = { current.get() },
                internetProbe = InternetAccessibilityProbe { probeGate.await() },
                scope = scope,
                offlineGracePeriodMs = 10_000L,
                requireProbeOnRecovery = true,
                backOnlineBannerDurationMs = 60_000L
            )

            // Lose internet
            current.set(offlineNoTransportSnapshot())
            monitor.onSystemSnapshotChanged(current.get())
            assertEquals(NetworkPhase.CONNECTION_LOST_GRACE_PERIOD, monitor.currentState.phase)

            // Transport comes back -> RECONNECTING while probe is suspended
            current.set(strongWifiSnapshot())
            monitor.onSystemSnapshotChanged(current.get())

            val reconnecting = monitor.currentState
            assertEquals(NetworkPhase.RECONNECTING, reconnecting.phase)
            assertTrue(reconnecting.isReconnecting)
            assertFalse(reconnecting.hasInternetAccess)
            assertFalse(reconnecting.canExecuteOnlineAction)
            assertFalse(reconnecting.canSendGift)
            assertTrue(reconnecting.shouldPreserveFrozenSnapshot)
            assertTrue(monitor.checkStandardActionPermission() is ActionPermissionResult.BlockedReconnecting)

            // Complete probe successfully -> CONNECTED
            probeGate.complete(true)
            delay(60L)
            assertEquals(NetworkPhase.CONNECTED, monitor.currentState.phase)
            assertTrue(monitor.currentState.hasInternetAccess)
            assertTrue(monitor.currentState.showBackOnlineBanner)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun failedRecoveryProbe_resumesRemainingGracePeriodInsteadOfFalseOnline() = runBlocking {
        val current = AtomicReference(strongWifiSnapshot())
        val clock = AtomicLong(1_000L)
        val probeGate = CompletableDeferred<Boolean>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val monitor = NetworkConnectivityMonitor(
                snapshotProvider = { current.get() },
                internetProbe = InternetAccessibilityProbe { probeGate.await() },
                scope = scope,
                clockMs = { clock.get() },
                offlineGracePeriodMs = 10_000L,
                requireProbeOnRecovery = true
            )

            // Drop at t=2000
            clock.set(2_000L)
            current.set(offlineNoTransportSnapshot())
            monitor.onSystemSnapshotChanged(current.get())
            assertEquals(2_000L, monitor.currentState.gracePeriodStartedAtMs)

            // Unvalidated Wi-Fi appears at t=4000 -> RECONNECTING
            clock.set(4_000L)
            current.set(wifiWithoutInternetSnapshot())
            monitor.onSystemSnapshotChanged(current.get())
            assertEquals(NetworkPhase.RECONNECTING, monitor.currentState.phase)

            // Probe fails at t=5000 -> back to CONNECTION_LOST_GRACE_PERIOD preserving original t=2000 start
            clock.set(5_000L)
            probeGate.complete(false)
            delay(60L)

            val afterFail = monitor.currentState
            assertEquals(NetworkPhase.CONNECTION_LOST_GRACE_PERIOD, afterFail.phase)
            assertEquals(NetworkConnectivityTier.OFFLINE_NO_INTERNET, afterFail.tier)
            assertFalse(afterFail.hasInternetAccess)
            assertEquals(2_000L, afterFail.gracePeriodStartedAtMs)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun coldStartOffline_entersFullyOfflineDirectlyWithoutEmptyGraceDelay() {
        val current = AtomicReference(offlineNoTransportSnapshot())
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val monitor = NetworkConnectivityMonitor(
                snapshotProvider = { current.get() },
                internetProbe = InternetAccessibilityProbe { false },
                scope = scope,
                offlineGracePeriodMs = 10_000L
            )
            val state = monitor.currentState
            assertEquals(NetworkPhase.FULLY_OFFLINE, state.phase)
            assertTrue(state.isFullyOffline)
            assertTrue(state.isContentHiddenForOffline)
            assertFalse(state.canExecuteOnlineAction)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun seamlessWifiToCellularValidatedHandoff_staysConnectedWithoutOfflineFlicker() {
        val current = AtomicReference(strongWifiSnapshot())
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val monitor = NetworkConnectivityMonitor(
                snapshotProvider = { current.get() },
                internetProbe = InternetAccessibilityProbe { true },
                scope = scope,
                offlineGracePeriodMs = 10_000L
            )
            assertEquals(NetworkKind.WIFI, monitor.currentState.activeTransportKind)

            current.set(strongCellularSnapshot())
            monitor.onSystemSnapshotChanged(current.get())

            val state = monitor.currentState
            assertEquals(NetworkPhase.CONNECTED, state.phase)
            assertEquals(NetworkKind.CELLULAR, state.activeTransportKind)
            assertFalse(state.wasDisconnected)
            assertFalse(state.isInGracePeriod)
            assertFalse(state.isFullyOffline)
            assertEquals(0L, state.reloadGeneration)
            assertEquals(0L, state.reconnectionGeneration)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun transportWithoutInternetAndCaptivePortal_distinguishedAndDebounced() {
        val current = AtomicReference(strongWifiSnapshot())
        val probeCalls = AtomicInteger(0)
        val clock = AtomicLong(10_000L)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val monitor = NetworkConnectivityMonitor(
                snapshotProvider = { current.get() },
                internetProbe = InternetAccessibilityProbe {
                    probeCalls.incrementAndGet()
                    false
                },
                scope = scope,
                clockMs = { clock.get() },
                offlineGracePeriodMs = 10_000L,
                minProbeCooldownMs = 2_500L
            )

            // Unvalidated Wi-Fi where probe fails -> grace period with OFFLINE_NO_INTERNET
            val unvalidated = wifiWithoutInternetSnapshot()
            current.set(unvalidated)
            monitor.onSystemSnapshotChanged(unvalidated)

            assertEquals(1, probeCalls.get())
            assertEquals(NetworkPhase.CONNECTION_LOST_GRACE_PERIOD, monitor.currentState.phase)
            assertEquals(NetworkConnectivityTier.OFFLINE_NO_INTERNET, monitor.currentState.tier)
            assertTrue(monitor.currentState.hasTransport)
            assertFalse(monitor.currentState.hasInternetAccess)
            assertFalse(monitor.currentState.canExecuteOnlineAction)

            // Captive portal immediately flags hasCaptivePortal without extra HTTP probe
            val captive = captivePortalSnapshot()
            current.set(captive)
            monitor.onSystemSnapshotChanged(captive)
            assertTrue(monitor.currentState.hasCaptivePortal)
            assertEquals(NetworkConnectivityTier.OFFLINE_NO_INTERNET, monitor.currentState.tier)
            val perm = monitor.checkStandardActionPermission()
            assertTrue(perm is ActionPermissionResult.BlockedOffline)
            assertEquals(OnlineActionGuard.DEFAULT_CAPTIVE_PORTAL_MESSAGE, perm.blockedMessageOrNull())
            assertEquals(1, probeCalls.get())

            // Expire grace window -> FULLY_OFFLINE with captive portal preserved
            monitor.forceExpireGracePeriodForTesting()
            assertEquals(NetworkPhase.FULLY_OFFLINE, monitor.currentState.phase)
            assertTrue(monitor.currentState.isContentHiddenForOffline)
        } finally {
            scope.cancel()
        }
    }

    // --- RECOVERY ---

    @Test
    fun automaticRecoveryFromFullyOffline_incrementsReloadGenerationOnce() {
        val current = AtomicReference(offlineNoTransportSnapshot())
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val monitor = NetworkConnectivityMonitor(
                snapshotProvider = { current.get() },
                internetProbe = InternetAccessibilityProbe { true },
                scope = scope,
                offlineGracePeriodMs = 10_000L,
                backOnlineBannerDurationMs = 60_000L
            )
            assertEquals(NetworkPhase.FULLY_OFFLINE, monitor.currentState.phase)
            assertEquals(0L, monitor.currentState.reloadGeneration)

            current.set(strongWifiSnapshot())
            monitor.onSystemSnapshotChanged(current.get())

            val recovered = monitor.currentState
            assertEquals(NetworkPhase.CONNECTED, recovered.phase)
            assertTrue(recovered.hasInternetAccess)
            assertFalse(recovered.isContentHiddenForOffline)
            assertTrue(recovered.showBackOnlineBanner)
            assertEquals(1L, recovered.reloadGeneration)
            assertEquals(1L, recovered.reconnectionGeneration)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun refreshWhileOffline_showsOfflineMessageAndDoesNotReload() = runBlocking {
        val current = AtomicReference(offlineNoTransportSnapshot())
        val reloadCount = AtomicInteger(0)
        val probeCount = AtomicInteger(0)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val monitor = NetworkConnectivityMonitor(
                snapshotProvider = { current.get() },
                internetProbe = InternetAccessibilityProbe {
                    probeCount.incrementAndGet()
                    false
                },
                scope = scope,
                feedbackClearDelayMs = 60_000L
            )

            val outcome = monitor.performManualRefresh {
                reloadCount.incrementAndGet()
                Result.success(Unit)
            }

            assertEquals(ManualRefreshOutcome.STILL_OFFLINE, outcome)
            assertEquals(0, reloadCount.get())
            assertEquals(0, probeCount.get())
            assertEquals(0L, monitor.currentState.reloadGeneration)
            assertTrue(monitor.currentState.refreshState is ManualRefreshState.FailedOffline)
            assertEquals(NetworkPhase.FULLY_OFFLINE, monitor.currentState.phase)

            // Transport-present without internet verifies probe and remains offline
            current.set(wifiWithoutInternetSnapshot())
            val outcomeNoInternet = monitor.performManualRefresh {
                reloadCount.incrementAndGet()
                Result.success(Unit)
            }
            assertEquals(ManualRefreshOutcome.STILL_OFFLINE, outcomeNoInternet)
            assertEquals(1, probeCount.get())
            assertEquals(0, reloadCount.get())
            assertEquals(NetworkConnectivityTier.OFFLINE_NO_INTERNET, monitor.currentState.tier)
            assertTrue(monitor.currentState.refreshState is ManualRefreshState.FailedOffline)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun refreshAfterReconnection_verifiesInternetAndReloadsOnce() = runBlocking {
        val current = AtomicReference(offlineNoTransportSnapshot())
        val reloadCount = AtomicInteger(0)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val monitor = NetworkConnectivityMonitor(
                snapshotProvider = { current.get() },
                internetProbe = InternetAccessibilityProbe { true },
                scope = scope,
                feedbackClearDelayMs = 60_000L,
                backOnlineBannerDurationMs = 60_000L
            )
            assertEquals(NetworkPhase.FULLY_OFFLINE, monitor.currentState.phase)

            // Snapshot turns online before OS callback arrives, user taps Refresh
            current.set(strongWifiSnapshot())
            val outcome = monitor.performManualRefresh {
                reloadCount.incrementAndGet()
                Result.success(Unit)
            }

            assertEquals(ManualRefreshOutcome.RELOADED, outcome)
            assertEquals(1, reloadCount.get())
            assertEquals(1L, monitor.currentState.reloadGeneration)
            assertEquals(NetworkPhase.CONNECTED, monitor.currentState.phase)
            assertFalse(monitor.currentState.isContentHiddenForOffline)
            assertTrue(monitor.currentState.showBackOnlineBanner)
            assertTrue(monitor.currentState.refreshState is ManualRefreshState.Succeeded)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun repeatedConcurrentRefreshTaps_executeSingleFlightOnly() = runBlocking {
        val current = AtomicReference(offlineNoTransportSnapshot())
        val probeGate = CompletableDeferred<Boolean>()
        val probeCalls = AtomicInteger(0)
        val reloadCalls = AtomicInteger(0)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val monitor = NetworkConnectivityMonitor(
                snapshotProvider = { current.get() },
                internetProbe = InternetAccessibilityProbe {
                    probeCalls.incrementAndGet()
                    probeGate.await()
                },
                scope = scope,
                feedbackClearDelayMs = 60_000L
            )

            current.set(strongWifiSnapshot())

            val jobs = (1..10).map {
                async(Dispatchers.Default) {
                    monitor.performManualRefresh {
                        reloadCalls.incrementAndGet()
                        Result.success(Unit)
                    }
                }
            }

            while (probeCalls.get() == 0) {
                delay(5L)
            }
            delay(30L)
            assertEquals(1, probeCalls.get())
            probeGate.complete(true)

            val outcomes = jobs.awaitAll()
            assertEquals(1, outcomes.count { it == ManualRefreshOutcome.RELOADED })
            assertEquals(9, outcomes.count { it == ManualRefreshOutcome.IGNORED_IN_PROGRESS })
            assertEquals(1, reloadCalls.get())
            assertEquals(1L, monitor.currentState.reloadGeneration)
        } finally {
            scope.cancel()
        }
    }

    // --- WEAK CONNECTION & ADAPTIVE IMAGE POLICY ---

    @Test
    fun weakInternet_staysOnlineAllowsStandardActionsBlocksGiftsAndAdaptsImagePolicy() {
        val current = AtomicReference(weakCellularSnapshot())
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val monitor = NetworkConnectivityMonitor(
                snapshotProvider = { current.get() },
                internetProbe = InternetAccessibilityProbe { true },
                scope = scope
            )
            val weakState = monitor.currentState
            assertEquals(NetworkPhase.WEAK_CONNECTION, weakState.phase)
            assertEquals(NetworkConnectivityTier.ONLINE_WEAK, weakState.tier)
            assertFalse(weakState.isOffline)
            assertTrue(weakState.isWeakOrSlow)
            assertFalse(weakState.isContentHiddenForOffline)
            assertTrue(weakState.canExecuteOnlineAction)
            assertTrue(weakState.canLoadNewRemoteContent)
            // High-risk gift sending MUST be blocked on weak connections
            assertFalse(weakState.canSendGift)
            val giftPerm = monitor.checkGiftActionPermission()
            assertTrue(giftPerm is ActionPermissionResult.BlockedWeakConnection)
            assertEquals(
                "Weak connection. Please check your internet and try again.",
                giftPerm.blockedMessageOrNull()
            )
            assertTrue(monitor.checkStandardActionPermission().isAllowed)

            // Image loading policy assertions
            assertFalse(AdaptiveImageLoadingPolicy.shouldHideRemoteImage(weakState, isGuestPreview = false))
            assertTrue(AdaptiveImageLoadingPolicy.shouldAllowNewRemoteFetch(weakState, isGuestPreview = false))
            assertFalse(AdaptiveImageLoadingPolicy.shouldHideOnlineIndicator(weakState, isGuestPreview = false))
            assertEquals(1, AdaptiveImageLoadingPolicy.MAX_RETRY_ATTEMPTS)

            val strongState = NetworkAppState(phase = NetworkPhase.CONNECTED, tier = NetworkConnectivityTier.ONLINE_STRONG)
            assertTrue(
                AdaptiveImageLoadingPolicy.effectiveDecodePx(720, weakState) <
                    AdaptiveImageLoadingPolicy.effectiveDecodePx(720, strongState)
            )
            assertTrue(
                AdaptiveImageLoadingPolicy.readTimeoutSeconds(weakState) >
                    AdaptiveImageLoadingPolicy.readTimeoutSeconds(strongState)
            )
            assertTrue(
                AdaptiveImageLoadingPolicy.connectTimeoutSeconds(weakState) >
                    AdaptiveImageLoadingPolicy.connectTimeoutSeconds(strongState)
            )
            assertTrue(
                AdaptiveImageLoadingPolicy.skeletonTimeoutMs(weakState) >
                    AdaptiveImageLoadingPolicy.skeletonTimeoutMs(strongState)
            )

            // Grace period keeps already-loaded images rendered while blocking new fetches & online dots
            val graceState = weakState.copy(
                phase = NetworkPhase.CONNECTION_LOST_GRACE_PERIOD,
                tier = NetworkConnectivityTier.OFFLINE_NO_TRANSPORT,
                hasTransport = false,
                hasInternetAccess = false
            )
            assertTrue(AdaptiveImageLoadingPolicy.shouldKeepAlreadyRenderedImage(graceState, isGuestPreview = false))
            assertFalse(AdaptiveImageLoadingPolicy.shouldHideRemoteImage(graceState, isGuestPreview = false))
            assertFalse(AdaptiveImageLoadingPolicy.shouldAllowNewRemoteFetch(graceState, isGuestPreview = false))
            assertTrue(AdaptiveImageLoadingPolicy.shouldHideOnlineIndicator(graceState, isGuestPreview = false))
            assertNotNull(OnlineActionGuard.evaluateStandardAction(graceState).blockedMessageOrNull())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun slowLiveRoomJoining_showsCoverOnlyWhenUnstableOrPastGraceWindow() {
        val strongSignal = strongWifiSnapshot().signalInfo
        val weakSignal = weakCellularSnapshot().signalInfo

        assertFalse(
            LiveRoomStageCoordinator.shouldShowNetworkLoadingCover(
                isHost = false,
                isVoiceOnly = false,
                isLocalGuestSession = false,
                liveKitStatus = LiveKitStatus.CONNECTING,
                isConnectedToCurrentRoom = false,
                signalInfo = strongSignal,
                hasAnyVideoTrack = false,
                hasFirstCameraFrame = false,
                graceWindowElapsed = false,
                hostCameraOffSettled = false
            )
        )

        assertTrue(
            LiveRoomStageCoordinator.shouldShowNetworkLoadingCover(
                isHost = false,
                isVoiceOnly = false,
                isLocalGuestSession = false,
                liveKitStatus = LiveKitStatus.CONNECTING,
                isConnectedToCurrentRoom = false,
                signalInfo = strongSignal,
                hasAnyVideoTrack = false,
                hasFirstCameraFrame = false,
                graceWindowElapsed = true,
                hostCameraOffSettled = false
            )
        )

        assertEquals(0L, weakSignal.loadingOverlayGraceMs)
        assertTrue(
            LiveRoomStageCoordinator.shouldShowNetworkLoadingCover(
                isHost = false,
                isVoiceOnly = false,
                isLocalGuestSession = false,
                liveKitStatus = LiveKitStatus.CONNECTING,
                isConnectedToCurrentRoom = false,
                signalInfo = weakSignal,
                hasAnyVideoTrack = false,
                hasFirstCameraFrame = false,
                graceWindowElapsed = false,
                hostCameraOffSettled = false
            )
        )

        assertFalse(
            LiveRoomStageCoordinator.shouldShowNetworkLoadingCover(
                isHost = false,
                isVoiceOnly = false,
                isLocalGuestSession = false,
                liveKitStatus = LiveKitStatus.CONNECTED,
                isConnectedToCurrentRoom = true,
                signalInfo = weakSignal,
                hasAnyVideoTrack = true,
                hasFirstCameraFrame = true,
                graceWindowElapsed = true,
                hostCameraOffSettled = false
            )
        )
    }

    @Test
    fun liveKitConnectionGuard_preventsDuplicateAttemptsAndAllowsCleanRetry() {
        val guard = LiveKitConnectionGuard()

        assertTrue(guard.tryAcquire("room_1", canPublish = false))
        assertTrue(guard.isConnectingTo("room_1"))
        assertFalse(guard.tryAcquire("room_1", canPublish = false))
        assertTrue(guard.tryAcquire("room_1", canPublish = true))

        guard.release("room_other")
        assertTrue(guard.isConnectingTo("room_1"))

        guard.release("room_1")
        assertFalse(guard.isConnectingTo("room_1"))
        assertTrue(guard.tryAcquire("room_1", canPublish = false))
    }
}
