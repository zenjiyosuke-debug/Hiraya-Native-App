package com.example

import android.os.Build
import android.util.Range
import com.example.core.AppConnectionState
import com.example.core.CameraPipelineConfig
import com.example.core.DeviceTier
import com.example.core.ImageUtils
import com.example.core.LiveKitStatus
import com.example.core.LiveRoomJoinStage
import com.example.core.MessageChannelType
import com.example.core.MessageDeliveryCoordinator
import com.example.core.MessageDeliveryStatus
import com.example.core.NetworkAppState
import com.example.core.NetworkConnectivityTier
import com.example.core.NetworkPhase
import com.example.core.OutboundVideoStatsSample
import com.example.core.RealtimeConnectionManager
import com.example.core.RtcStatEntry
import com.example.core.VideoFpsSampleTracker
import com.example.core.VoiceConnectionState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import livekit.org.webrtc.RendererCommon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.VANILLA_ICE_CREAM], application = HirayaApplication::class)
class RealtimeOptimizationAndCameraTest {

    private fun strongOnlineState() = NetworkAppState(
        phase = NetworkPhase.CONNECTED,
        tier = NetworkConnectivityTier.ONLINE_STRONG,
        hasTransport = true,
        hasInternetAccess = true
    )

    private fun fairOnlineState() = NetworkAppState(
        phase = NetworkPhase.CONNECTED,
        tier = NetworkConnectivityTier.ONLINE_FAIR,
        hasTransport = true,
        hasInternetAccess = true
    )

    private fun weakOnlineState() = NetworkAppState(
        phase = NetworkPhase.WEAK_CONNECTION,
        tier = NetworkConnectivityTier.ONLINE_WEAK,
        hasTransport = true,
        hasInternetAccess = true
    )

    private fun offlineState() = NetworkAppState(
        phase = NetworkPhase.FULLY_OFFLINE,
        tier = NetworkConnectivityTier.OFFLINE_NO_TRANSPORT,
        hasTransport = false,
        hasInternetAccess = false
    )

    private fun reconnectingState() = NetworkAppState(
        phase = NetworkPhase.RECONNECTING,
        tier = NetworkConnectivityTier.OFFLINE_NO_INTERNET,
        hasTransport = true,
        hasInternetAccess = false
    )

    @Test
    fun cameraMirroringPolicy_producesConsistentNonMirroredViewForHostAndViewers() {
        assertFalse(CameraPipelineConfig.SHOULD_MIRROR_LIVEKIT_LOCAL_VIDEO)
        assertTrue(CameraPipelineConfig.shouldUnmirrorCameraXPreview(useFrontCamera = true))
        assertFalse(CameraPipelineConfig.shouldUnmirrorCameraXPreview(useFrontCamera = false))
        assertTrue(CameraPipelineConfig.shouldFlipCameraXSnapshot(useFrontCamera = true))
        assertFalse(CameraPipelineConfig.shouldFlipCameraXSnapshot(useFrontCamera = false))
    }

    @Test
    fun videoProfiles_alwaysUseNativeLandscapeDimensionsAndDisableCropAdaptation() {
        val hw60Ranges = listOf(Range(15, 30), Range(30, 30), Range(30, 60), Range(60, 60))
        val states = listOf(strongOnlineState(), fairOnlineState(), weakOnlineState())
        for (tier in DeviceTier.entries) {
            for (state in states) {
                val profile = CameraPipelineConfig.resolveVideoProfile(
                    deviceTier = tier,
                    networkState = state,
                    supportedFpsRanges = hw60Ranges,
                    allow60Fps = true
                )
                assertTrue(
                    "Expected landscape captureWidth > captureHeight for $tier / ${state.phase}, got ${profile.captureWidth}x${profile.captureHeight}",
                    profile.captureWidth > profile.captureHeight
                )
                assertFalse(
                    "adaptOutputToDimensions must be false to prevent viewer POV zoom crop",
                    profile.adaptOutputToDimensions
                )
                assertEquals(profile.captureHeight, profile.portraitWidth)
                assertEquals(profile.captureWidth, profile.portraitHeight)
            }
        }
    }

    @Test
    fun adaptiveFps_unlocks60OnlyOnHighTierFastNetworkAndVerifiedHardware() {
        val hw60Ranges = listOf(Range(15, 30), Range(30, 30), Range(30, 60))
        val hw30OnlyRanges = listOf(Range(15, 30), Range(30, 30))

        // Eligible: HIGH + strong + hardware 60 FPS -> 720p60
        val high60 = CameraPipelineConfig.resolveVideoProfile(
            deviceTier = DeviceTier.HIGH,
            networkState = strongOnlineState(),
            supportedFpsRanges = hw60Ranges,
            allow60Fps = true
        )
        assertEquals(60, high60.targetFps)
        assertTrue(high60.isHighFps60)
        assertEquals(1280, high60.captureWidth)
        assertEquals(720, high60.captureHeight)

        // Missing hardware 60 FPS -> stays at 30 FPS
        val high30NoHw = CameraPipelineConfig.resolveVideoProfile(
            deviceTier = DeviceTier.HIGH,
            networkState = strongOnlineState(),
            supportedFpsRanges = hw30OnlyRanges,
            allow60Fps = true
        )
        assertEquals(30, high30NoHw.targetFps)
        assertFalse(high30NoHw.isHighFps60)

        // MID tier -> stays at 30 FPS even with 60 FPS sensor
        val mid30 = CameraPipelineConfig.resolveVideoProfile(
            deviceTier = DeviceTier.MID,
            networkState = strongOnlineState(),
            supportedFpsRanges = hw60Ranges,
            allow60Fps = true
        )
        assertEquals(30, mid30.targetFps)
        assertFalse(mid30.isHighFps60)

        // Fair network (not strong) -> stays at 30 FPS
        val fair30 = CameraPipelineConfig.resolveVideoProfile(
            deviceTier = DeviceTier.HIGH,
            networkState = fairOnlineState(),
            supportedFpsRanges = hw60Ranges,
            allow60Fps = true
        )
        assertEquals(30, fair30.targetFps)

        // Weak network -> drops to 24 FPS and lower resolution/bitrate
        val weakHigh = CameraPipelineConfig.resolveVideoProfile(
            deviceTier = DeviceTier.HIGH,
            networkState = weakOnlineState(),
            supportedFpsRanges = listOf(Range(15, 24), Range(24, 24), Range(30, 60)),
            allow60Fps = true
        )
        assertEquals(24, weakHigh.targetFps)
        assertEquals(960, weakHigh.captureWidth)
        assertEquals(540, weakHigh.captureHeight)

        val weakLow = CameraPipelineConfig.resolveVideoProfile(
            deviceTier = DeviceTier.LOW,
            networkState = weakOnlineState(),
            supportedFpsRanges = listOf(Range(24, 24), Range(30, 30)),
            allow60Fps = true
        )
        assertEquals(24, weakLow.targetFps)
        assertEquals(640, weakLow.captureWidth)
        assertEquals(360, weakLow.captureHeight)
    }

    @Test
    fun selectOptimalFpsRange_prefersSteadiestHighestFloorForTarget() {
        val ranges = listOf(Range(7, 30), Range(15, 30), Range(30, 30), Range(24, 60), Range(60, 60))
        assertEquals(Range(30, 30), CameraPipelineConfig.selectOptimalFpsRange(ranges, 30))
        assertEquals(Range(60, 60), CameraPipelineConfig.selectOptimalFpsRange(ranges, 60))
    }

    @Test
    fun zoomRatio_clampsToDefault1xWithinHardwareBounds() {
        assertEquals(1.0f, CameraPipelineConfig.resolveSafeZoomRatio(0.6f, 8.0f), 0.001f)
        assertEquals(1.2f, CameraPipelineConfig.resolveSafeZoomRatio(1.2f, 4.0f), 0.001f)
        assertEquals(0.9f, CameraPipelineConfig.resolveSafeZoomRatio(0.5f, 0.9f), 0.001f)
    }

    @Test
    fun rendererScalingType_usesFillForMatchingPortraitAndBalancedForExtremeMismatch() {
        // 1280x720 rotated 90 deg -> effective 720x1280 (9:16) inside 1080x1920 screen -> FILL
        val matched = CameraPipelineConfig.resolveRendererScalingType(
            viewWidth = 1080,
            viewHeight = 1920,
            frameWidth = 1280,
            frameHeight = 720,
            frameRotation = 90
        )
        assertEquals(RendererCommon.ScalingType.SCALE_ASPECT_FILL, matched)

        // 720x1280 portrait inside wide 900x400 strip (mismatch > 1.45) -> BALANCED (no heavy face zoom crop)
        val mismatched = CameraPipelineConfig.resolveRendererScalingType(
            viewWidth = 900,
            viewHeight = 400,
            frameWidth = 1280,
            frameHeight = 720,
            frameRotation = 90
        )
        assertEquals(RendererCommon.ScalingType.SCALE_ASPECT_BALANCED, mismatched)
    }

    @Test
    fun fpsSampleTracker_computesRealSlidingWindowFpsAndTelemetryClears() {
        var now = 1_000L
        val tracker = VideoFpsSampleTracker(windowMs = 1_000L, clockMs = { now })
        assertNull(tracker.onFrame())
        repeat(29) {
            now += 33L
            tracker.onFrame()
        }
        now = 2_000L
        val sample = tracker.onFrame()
        assertNotNull(sample)
        assertTrue("Expected ~30-31 fps, got $sample", sample!! in 29..32)

        CameraPipelineConfig.clearRenderedFps()
        CameraPipelineConfig.recordCaptureFps(30)
        CameraPipelineConfig.recordRenderedFps("host_1", sample)
        assertEquals(30, CameraPipelineConfig.telemetry.value.captureFps)
        assertEquals(sample, CameraPipelineConfig.telemetry.value.renderedFpsByUid["host_1"])

        CameraPipelineConfig.clearRenderedFps("host_1")
        assertFalse("host_1" in CameraPipelineConfig.telemetry.value.renderedFpsByUid)
        CameraPipelineConfig.clearRenderedFps()
        assertEquals(0, CameraPipelineConfig.telemetry.value.captureFps)
    }

    @Test
    fun connectionManager_distinguishesOfflineReconnectingConnectingAndServerUnavailable() {
        var now = 10_000L
        val manager = RealtimeConnectionManager(clockMs = { now })
        manager.updateNetworkState(strongOnlineState())
        assertEquals(AppConnectionState.CONNECTED, manager.currentSnapshot.overallState)

        // 4xx confirms backend server IS reachable
        manager.recordApiFailure(latencyMs = 95L, httpStatus = 404, reason = "Not found")
        assertEquals(AppConnectionState.CONNECTED, manager.currentSnapshot.overallState)
        assertTrue(manager.currentSnapshot.apiHealth.isAvailable)

        // 5xx while online flips to SERVER_UNAVAILABLE (not OFFLINE)
        manager.recordApiFailure(latencyMs = 210L, httpStatus = 503, isServerError = true, reason = "Service unavailable")
        assertEquals(AppConnectionState.SERVER_UNAVAILABLE, manager.currentSnapshot.overallState)
        assertFalse(manager.currentSnapshot.apiHealth.isAvailable)

        // Single isolated slow sample after recovery restores CONNECTED without false slow warning
        now += 500L
        manager.recordApiSuccess(latencyMs = 2_200L, httpStatus = 200)
        assertEquals(AppConnectionState.CONNECTED, manager.currentSnapshot.overallState)
        assertFalse(manager.currentSnapshot.isServerSlow)

        // Sustained consecutive slow core responses (>= 2.4s) trigger isServerSlow; fast response clears it
        now += 500L
        manager.recordApiSuccess(latencyMs = 2_600L, httpStatus = 200)
        now += 500L
        manager.recordApiSuccess(latencyMs = 2_700L, httpStatus = 200)
        now += 500L
        manager.recordApiSuccess(latencyMs = 2_800L, httpStatus = 200)
        assertTrue(manager.currentSnapshot.isServerSlow)
        now += 500L
        manager.recordApiSuccess(latencyMs = 350L, httpStatus = 200)
        assertFalse(manager.currentSnapshot.isServerSlow)

        // Initial LiveKit connect vs reconnect attempt
        manager.updateLiveKitState(LiveKitStatus.CONNECTING, VoiceConnectionState.INITIALIZING, reconnectAttempt = 0)
        assertEquals(AppConnectionState.CONNECTING, manager.currentSnapshot.overallState)
        manager.updateLiveKitState(LiveKitStatus.CONNECTING, VoiceConnectionState.RECOVERING, reconnectAttempt = 2)
        assertEquals(AppConnectionState.RECONNECTING, manager.currentSnapshot.overallState)

        // Offline dominates over healthy API state
        manager.updateNetworkState(offlineState())
        assertEquals(AppConnectionState.OFFLINE, manager.currentSnapshot.overallState)

        // Network reconnecting phase
        manager.updateNetworkState(reconnectingState())
        assertEquals(AppConnectionState.RECONNECTING, manager.currentSnapshot.overallState)
    }

    @Test
    fun connectionManager_singleFlightDeduplicatesConcurrentCallsAndClearsLoadingInFinally() = runBlocking {
        val manager = RealtimeConnectionManager()
        val executions = AtomicInteger(0)

        val results = (1..5).map {
            async {
                manager.runDeduplicated(key = "fetch_room_42", label = "Preparing room") {
                    executions.incrementAndGet()
                    assertTrue(manager.isOperationActive("fetch_room_42"))
                    delay(40L)
                    "room_payload"
                }
            }
        }.awaitAll()

        assertEquals(1, executions.get())
        assertTrue(results.all { it == "room_payload" })
        assertFalse(manager.isOperationActive("fetch_room_42"))
        assertFalse(manager.currentSnapshot.isAnyLoading)
    }

    @Test
    fun connectionManager_exponentialBackoffCapsCleanly() {
        assertEquals(1_000L, RealtimeConnectionManager.computeBackoffDelayMs(0))
        assertEquals(2_000L, RealtimeConnectionManager.computeBackoffDelayMs(1))
        assertEquals(4_000L, RealtimeConnectionManager.computeBackoffDelayMs(2))
        assertEquals(8_000L, RealtimeConnectionManager.computeBackoffDelayMs(3))
        assertEquals(15_000L, RealtimeConnectionManager.computeBackoffDelayMs(4))
        assertEquals(15_000L, RealtimeConnectionManager.computeBackoffDelayMs(9))
    }

    @Test
    fun liveRoomJoinStage_definesSixOrderedRealtimeStages() {
        val activeStages = listOf(
            LiveRoomJoinStage.PREPARING_ROOM,
            LiveRoomJoinStage.CONNECTING_SERVER,
            LiveRoomJoinStage.JOINING_ROOM,
            LiveRoomJoinStage.INITIALIZING_VOICE,
            LiveRoomJoinStage.SYNCHRONIZING_PARTICIPANTS,
            LiveRoomJoinStage.CONNECTED
        )
        assertEquals(listOf(1, 2, 3, 4, 5, 6), activeStages.map { it.stepNumber })
        assertTrue(activeStages.take(5).all { it.isInProgress && it.label.isNotBlank() })
        assertFalse(LiveRoomJoinStage.CONNECTED.isInProgress)
        assertFalse(LiveRoomJoinStage.FAILED.isInProgress)
        assertFalse(LiveRoomJoinStage.IDLE.isInProgress)
    }

    @Test
    fun messageDeliveryCoordinator_tracksSendingFailedDeduplicatedRetryAndSent() {
        val coordinator = MessageDeliveryCoordinator()
        val first = coordinator.beginSend(
            channelType = MessageChannelType.FAMILY_GROUP,
            targetId = "family",
            text = "Hello HIRAYA!"
        )
        assertNotNull(first)
        assertEquals(MessageDeliveryStatus.SENDING, first!!.status)

        // Duplicate while still SENDING is rejected
        val dupInFlight = coordinator.beginSend(
            channelType = MessageChannelType.FAMILY_GROUP,
            targetId = "family",
            text = "Hello HIRAYA!",
            existingClientMessageId = first.clientMessageId
        )
        assertNull(dupInFlight)

        // Failure exposes FAILED state and allows retry with exact same clientMessageId
        coordinator.markFailed(first.clientMessageId, "Timeout")
        assertEquals(1, coordinator.failedFor(MessageChannelType.FAMILY_GROUP, "family").size)

        val retried = coordinator.beginSend(
            channelType = MessageChannelType.FAMILY_GROUP,
            targetId = "family",
            text = "Hello HIRAYA!",
            existingClientMessageId = first.clientMessageId
        )
        assertNotNull(retried)
        assertEquals(first.clientMessageId, retried!!.clientMessageId)
        assertEquals(MessageDeliveryStatus.SENDING, retried.status)

        // Server acknowledgment marks SENT and blocks any further duplicate retry
        coordinator.markSent(first.clientMessageId)
        assertEquals(0, coordinator.failedFor(MessageChannelType.FAMILY_GROUP, "family").size)
        val dupAfterSent = coordinator.beginSend(
            channelType = MessageChannelType.FAMILY_GROUP,
            targetId = "family",
            text = "Hello HIRAYA!",
            existingClientMessageId = first.clientMessageId
        )
        assertNull(dupAfterSent)
    }

    @Test
    fun rtcStatsExtractor_parsesDirectFpsDeltaFallbackBitrateAndIgnoresAudio() {
        val entriesDirect = listOf(
            RtcStatEntry(
                type = "outbound-rtp",
                timestampUs = 2_000_000.0,
                members = mapOf("kind" to "audio", "bytesSent" to 99_999L, "framesPerSecond" to 50.0)
            ),
            RtcStatEntry(
                type = "inbound-rtp",
                timestampUs = 2_000_000.0,
                members = mapOf("kind" to "video", "framesPerSecond" to 15.0)
            ),
            RtcStatEntry(
                type = "outbound-rtp",
                timestampUs = 2_000_000.0,
                members = mapOf(
                    "kind" to "video",
                    "framesPerSecond" to 59.6,
                    "framesEncoded" to 120L,
                    "bytesSent" to 450_000L,
                    "frameWidth" to 1280L,
                    "frameHeight" to 720L,
                    "qualityLimitationReason" to "none"
                )
            )
        )
        val prev = OutboundVideoStatsSample(timestampUs = 1_000_000.0, framesEncoded = 60L, bytesSent = 150_000L)
        val parsedDirect = CameraPipelineConfig.extractOutboundVideoStats(entriesDirect, prev)
        assertNotNull(parsedDirect)
        assertEquals(60, parsedDirect!!.encodedFps)
        assertEquals(1280, parsedDirect.frameWidth)
        assertEquals(720, parsedDirect.frameHeight)
        // (450_000 - 150_000) * 8 / 1000 = 2400 kbps over 1.0s
        assertEquals(2400, parsedDirect.bitrateKbps)
        assertEquals("none", parsedDirect.qualityLimitationReason)

        // When framesPerSecond is omitted, compute FPS from framesEncoded delta over 1.5s
        val entriesDeltaOnly = listOf(
            RtcStatEntry(
                type = "outbound-rtp",
                timestampUs = 3_500_000.0,
                members = mapOf(
                    "mediaType" to "video",
                    "framesEncoded" to 165L,
                    "bytesSent" to 637_500L,
                    "frameWidth" to 960L,
                    "frameHeight" to 540L,
                    "qualityLimitationReason" to "bandwidth"
                )
            )
        )
        val parsedDelta = CameraPipelineConfig.extractOutboundVideoStats(entriesDeltaOnly, parsedDirect.nextSample)
        assertNotNull(parsedDelta)
        // (165 - 120) / 1.5s = 30 fps
        assertEquals(30, parsedDelta!!.encodedFps)
        // (637_500 - 450_000) * 8 / (1.5 * 1000) = 1000 kbps
        assertEquals(1000, parsedDelta.bitrateKbps)
        assertEquals("bandwidth", parsedDelta.qualityLimitationReason)

        // Telemetry record + clear + rendered FPS prune
        CameraPipelineConfig.recordEncodedVideoStats(
            encodedFps = parsedDelta.encodedFps,
            frameWidth = parsedDelta.frameWidth,
            frameHeight = parsedDelta.frameHeight,
            bitrateKbps = parsedDelta.bitrateKbps,
            qualityLimitationReason = parsedDelta.qualityLimitationReason
        )
        CameraPipelineConfig.recordRenderedFps("uid_active", 30)
        CameraPipelineConfig.recordRenderedFps("uid_left", 28)
        CameraPipelineConfig.pruneRenderedFps(setOf("uid_active"))
        assertEquals(30, CameraPipelineConfig.telemetry.value.encodedFps)
        assertEquals(1000, CameraPipelineConfig.telemetry.value.encodedBitrateKbps)
        assertEquals(mapOf("uid_active" to 30), CameraPipelineConfig.telemetry.value.renderedFpsByUid)

        CameraPipelineConfig.clearRenderedFps()
        assertEquals(0, CameraPipelineConfig.telemetry.value.encodedFps)
        assertEquals(0, CameraPipelineConfig.telemetry.value.encodedBitrateKbps)
        assertEquals("", CameraPipelineConfig.telemetry.value.qualityLimitationReason)
        assertTrue(CameraPipelineConfig.telemetry.value.renderedFpsByUid.isEmpty())
    }

    @Test
    fun imageUtils_matchesHashedDataUrlAndExactRemoteCoilCacheKeys() {
        val dataUrl = "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD="
        val hashed = ImageUtils.dataUrlCacheKey(dataUrl)
        assertTrue(ImageUtils.matchesCoilCacheKey("data_${hashed}_256", dataUrl))
        assertTrue(ImageUtils.matchesCoilCacheKey("${hashed}_512", dataUrl))
        assertTrue(ImageUtils.matchesCoilCacheKey(hashed, dataUrl))
        assertFalse(ImageUtils.matchesCoilCacheKey("data_data_999_12345_256", dataUrl))

        val avatarUrl = "https://cdn.hiraya.app/avatars/u1.jpg"
        assertTrue(ImageUtils.matchesCoilCacheKey(avatarUrl, avatarUrl))
        assertTrue(ImageUtils.matchesCoilCacheKey("url_${avatarUrl}_256", avatarUrl))
        // Must NOT over-evict a different user's URL sharing a prefix
        assertFalse(ImageUtils.matchesCoilCacheKey("url_${avatarUrl}2_256", avatarUrl))
        assertFalse(ImageUtils.matchesCoilCacheKey("https://cdn.hiraya.app/avatars/u1.jpg?v=2", avatarUrl))
    }

    @Test
    fun connectionManager_runDeduplicatedSurvivesOwningCallerCancellation() = runBlocking {
        val manager = RealtimeConnectionManager()
        val firstStarted = CompletableDeferred<Unit>()
        val releaseWork = CompletableDeferred<Unit>()
        val runs = AtomicInteger(0)

        val callerA = async {
            manager.runDeduplicated(key = "room_join_99", label = "Preparing room") {
                val n = runs.incrementAndGet()
                if (n == 1) {
                    firstStarted.complete(Unit)
                    releaseWork.await()
                }
                "ok_attempt_$n"
            }
        }
        firstStarted.await()

        val callerB = async {
            manager.runDeduplicated(key = "room_join_99", label = "Preparing room") {
                val n = runs.incrementAndGet()
                "ok_attempt_$n"
            }
        }
        delay(20L)
        // Cancel Caller A (the creator of the shared Deferred); Caller B must transparently recover!
        callerA.cancel()
        val bResult = callerB.await()

        assertEquals("ok_attempt_2", bResult)
        assertFalse(manager.isOperationActive("room_join_99"))
        assertFalse(manager.currentSnapshot.isAnyLoading)
    }

    @Test
    fun connectionManager_consecutiveTimeoutsFlipToServerUnavailableWhileOnline() {
        val manager = RealtimeConnectionManager()
        manager.updateNetworkState(strongOnlineState())

        // Single timeout does not immediately alarm server-unavailable
        manager.recordApiFailure(latencyMs = 4_000L, isTimeout = true, reason = "Read timeout")
        assertEquals(AppConnectionState.CONNECTED, manager.currentSnapshot.overallState)
        assertTrue(manager.currentSnapshot.apiHealth.isAvailable)

        // Second consecutive timeout flips to SERVER_UNAVAILABLE while internet stays online
        manager.recordApiFailure(latencyMs = 4_100L, isTimeout = true, reason = "Read timeout")
        assertEquals(AppConnectionState.SERVER_UNAVAILABLE, manager.currentSnapshot.overallState)
        assertFalse(manager.currentSnapshot.apiHealth.isAvailable)

        // Recovery clears flag immediately
        manager.recordApiSuccess(latencyMs = 180L, httpStatus = 200)
        assertEquals(AppConnectionState.CONNECTED, manager.currentSnapshot.overallState)
        assertTrue(manager.currentSnapshot.apiHealth.isAvailable)
    }
}
