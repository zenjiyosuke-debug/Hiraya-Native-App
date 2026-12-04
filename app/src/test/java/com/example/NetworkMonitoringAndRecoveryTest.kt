package com.example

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
import com.example.core.NetworkSignalInfo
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
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

/**
 * Unit tests covering centralized real-time network monitoring, internet accessibility separation,
 * weak-connection adaptive image policy, slow Live Room joining rules, single-flight manual
 * Refresh behavior, and LiveKit duplicate-connection guards.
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

    @Test
    fun internetLost_noTransport_immediatelyHidesOnlineContent() {
        val current = AtomicReference(strongWifiSnapshot())
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val monitor = NetworkConnectivityMonitor(
                snapshotProvider = { current.get() },
                internetProbe = InternetAccessibilityProbe { false },
                scope = scope,
                feedbackClearDelayMs = 60_000L
            )
            assertFalse(monitor.currentState.isOffline)
            assertFalse(monitor.currentState.isContentHiddenForOffline)

            val lost = offlineNoTransportSnapshot()
            current.set(lost)
            monitor.onSystemSnapshotChanged(lost)

            val state = monitor.currentState
            assertEquals(NetworkConnectivityTier.OFFLINE_NO_TRANSPORT, state.tier)
            assertTrue(state.isOffline)
            assertFalse(state.hasTransport)
            assertFalse(state.hasInternetAccess)
            assertTrue(state.wasDisconnected)
            assertTrue(state.requiresManualRefreshAfterRestore)
            assertTrue(state.isContentHiddenForOffline)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun transportAvailableWithoutInternet_distinguishedViaProbeAndCaptivePortal() {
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
                minProbeCooldownMs = 2_500L,
                feedbackClearDelayMs = 60_000L
            )

            // Unvalidated Wi-Fi where HTTP probe fails -> OFFLINE_NO_INTERNET (not treated as online)
            val unvalidated = wifiWithoutInternetSnapshot()
            current.set(unvalidated)
            monitor.onSystemSnapshotChanged(unvalidated)

            assertEquals(1, probeCalls.get())
            assertEquals(NetworkConnectivityTier.OFFLINE_NO_INTERNET, monitor.currentState.tier)
            assertTrue(monitor.currentState.hasTransport)
            assertFalse(monitor.currentState.hasInternetAccess)
            assertTrue(monitor.currentState.isContentHiddenForOffline)

            // Rapid duplicate callback within cooldown window must NOT trigger excessive polling probes
            clock.addAndGet(500L)
            monitor.onSystemSnapshotChanged(unvalidated)
            assertEquals(1, probeCalls.get())

            // Captive portal immediately transitions to OFFLINE_NO_INTERNET without extra probe
            val captive = captivePortalSnapshot()
            current.set(captive)
            monitor.onSystemSnapshotChanged(captive)
            assertEquals(NetworkConnectivityTier.OFFLINE_NO_INTERNET, monitor.currentState.tier)
            assertTrue(monitor.currentState.isOffline)
            assertEquals(1, probeCalls.get())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun internetRestoredInsideApp_updatesStateWithoutUncontrolledAutoReload() {
        val current = AtomicReference(strongWifiSnapshot())
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val monitor = NetworkConnectivityMonitor(
                snapshotProvider = { current.get() },
                internetProbe = InternetAccessibilityProbe { true },
                scope = scope,
                feedbackClearDelayMs = 60_000L
            )

            // Drop connection
            current.set(offlineNoTransportSnapshot())
            monitor.onSystemSnapshotChanged(current.get())
            assertTrue(monitor.currentState.isOffline)
            assertEquals(0L, monitor.currentState.reloadGeneration)

            // Restore connection automatically
            current.set(strongWifiSnapshot())
            monitor.onSystemSnapshotChanged(current.get())

            val restored = monitor.currentState
            assertFalse(restored.isOffline)
            assertTrue(restored.hasInternetAccess)
            assertEquals(NetworkConnectivityTier.ONLINE_STRONG, restored.tier)
            // Must remain gated for controlled manual Refresh instead of firing unlimited auto reloads
            assertTrue(restored.requiresManualRefreshAfterRestore)
            assertTrue(restored.isRestoredAwaitingRefresh)
            assertEquals(0L, restored.reloadGeneration)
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
            assertTrue(monitor.currentState.isContentHiddenForOffline)

            // Also verify transport-present-but-no-internet case verifies probe and stays offline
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
        val current = AtomicReference(strongWifiSnapshot())
        val reloadCount = AtomicInteger(0)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val monitor = NetworkConnectivityMonitor(
                snapshotProvider = { current.get() },
                internetProbe = InternetAccessibilityProbe { true },
                scope = scope,
                feedbackClearDelayMs = 60_000L
            )

            // Lose internet then restore
            current.set(offlineNoTransportSnapshot())
            monitor.onSystemSnapshotChanged(current.get())
            current.set(strongWifiSnapshot())
            monitor.onSystemSnapshotChanged(current.get())
            assertTrue(monitor.currentState.isRestoredAwaitingRefresh)

            // User taps Refresh
            val outcome = monitor.performManualRefresh {
                reloadCount.incrementAndGet()
                Result.success(Unit)
            }

            assertEquals(ManualRefreshOutcome.RELOADED, outcome)
            assertEquals(1, reloadCount.get())
            assertEquals(1L, monitor.currentState.reloadGeneration)
            assertFalse(monitor.currentState.requiresManualRefreshAfterRestore)
            assertFalse(monitor.currentState.isContentHiddenForOffline)
            assertTrue(monitor.currentState.refreshState is ManualRefreshState.Succeeded)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun repeatedConcurrentRefreshTaps_executeSingleFlightOnly() = runBlocking {
        val current = AtomicReference(strongWifiSnapshot())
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

            current.set(offlineNoTransportSnapshot())
            monitor.onSystemSnapshotChanged(current.get())
            current.set(strongWifiSnapshot())
            monitor.onSystemSnapshotChanged(current.get())

            val jobs = (1..10).map {
                async(Dispatchers.Default) {
                    monitor.performManualRefresh {
                        reloadCalls.incrementAndGet()
                        Result.success(Unit)
                    }
                }
            }

            // Wait until the first probe enters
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

    @Test
    fun weakInternet_staysOnlineWithAdaptiveImageLoadingPolicy() {
        val current = AtomicReference(weakCellularSnapshot())
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val monitor = NetworkConnectivityMonitor(
                snapshotProvider = { current.get() },
                internetProbe = InternetAccessibilityProbe { true },
                scope = scope
            )
            val weakState = monitor.currentState
            assertEquals(NetworkConnectivityTier.ONLINE_WEAK, weakState.tier)
            assertFalse(weakState.isOffline)
            assertTrue(weakState.isWeakOrSlow)
            assertFalse(weakState.isContentHiddenForOffline)
            assertFalse(AdaptiveImageLoadingPolicy.shouldHideRemoteImage(weakState, isGuestPreview = false))
            assertFalse(AdaptiveImageLoadingPolicy.shouldHideOnlineIndicator(weakState, isGuestPreview = false))

            val strongState = NetworkAppState(tier = NetworkConnectivityTier.ONLINE_STRONG)
            assertTrue(
                AdaptiveImageLoadingPolicy.effectiveDecodePx(720, weakState) <
                    AdaptiveImageLoadingPolicy.effectiveDecodePx(720, strongState)
            )
            assertTrue(
                AdaptiveImageLoadingPolicy.readTimeoutSeconds(weakState) >
                    AdaptiveImageLoadingPolicy.readTimeoutSeconds(strongState)
            )
            assertTrue(
                AdaptiveImageLoadingPolicy.skeletonTimeoutMs(weakState) >
                    AdaptiveImageLoadingPolicy.skeletonTimeoutMs(strongState)
            )
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun slowLiveRoomJoining_showsCoverOnlyWhenUnstableOrPastGraceWindow() {
        val strongSignal = strongWifiSnapshot().signalInfo
        val weakSignal = weakCellularSnapshot().signalInfo

        // Fast network within grace window -> smooth entry with no loading overlay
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

        // Fast network stalled past grace window -> show joining cover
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

        // Weak network -> immediate joining cover (0 ms grace) until connected with frame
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

        // Once first camera frame arrives -> dismiss immediately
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

        // Duplicate concurrent attempt for same room & role is rejected
        assertFalse(guard.tryAcquire("room_1", canPublish = false))

        // Role switch (viewer -> publisher) is permitted
        assertTrue(guard.tryAcquire("room_1", canPublish = true))

        // Releasing a different room must not unlock current room
        guard.release("room_other")
        assertTrue(guard.isConnectingTo("room_1"))

        // Releasing room_1 unlocks retry cleanly
        guard.release("room_1")
        assertFalse(guard.isConnectingTo("room_1"))
        assertTrue(guard.tryAcquire("room_1", canPublish = false))
    }
}
