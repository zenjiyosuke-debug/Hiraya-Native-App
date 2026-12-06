package com.example

import android.os.Build
import com.example.core.ApiServiceBucket
import com.example.core.AppConnectionState
import com.example.core.BackendHealthState
import com.example.core.CameraPipelineConfig
import com.example.core.HttpRequestTimingSample
import com.example.core.InternetConnectivityState
import com.example.core.LiveKitHealthState
import com.example.core.LiveKitStatus
import com.example.core.NetworkAppState
import com.example.core.NetworkConnectivityTier
import com.example.core.NetworkPhase
import com.example.core.PerformanceMetricTracker
import com.example.core.RealtimeConnectionManager
import com.example.core.RtcStatEntry
import com.example.core.ServiceBucketClassifier
import com.example.core.VoiceConnectionState
import com.example.core.YouTubeServiceState
import com.example.data.repository.extractYouTubeVideoId
import com.example.data.repository.normalizeYouTubeThumbnailUrl
import com.example.ui.screens.buildYouTubeEmbedHtml
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Targeted regression suite covering:
 * 1. Independent Internet / Backend / LiveKit / YouTube health state machines
 * 2. False-positive guards for "Slow server response" (outlier trimming, consecutive hysteresis,
 *    staleness decay, offline isolation, third-party/YouTube/Firestore REST bucket isolation)
 * 3. WebRTC transport quality stats parsing (RTT, packet loss %, jitter)
 * 4. Non-mirrored CameraX & LiveKit orientation policy
 * 5. YouTube URL extraction, `mqdefault.jpg` thumbnail normalization, and `iframe_api` error bridge
 * 6. Sanitized performance telemetry (no tokens, JWTs, emails, or passwords)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.VANILLA_ICE_CREAM], application = HirayaApplication::class)
class CriticalNetworkCameraYouTubeFixTest {

    @Before
    fun setUp() {
        PerformanceMetricTracker.clearForTesting()
    }

    @After
    fun tearDown() {
        PerformanceMetricTracker.clearForTesting()
    }

    private fun strongOnline() = NetworkAppState(
        phase = NetworkPhase.CONNECTED,
        tier = NetworkConnectivityTier.ONLINE_STRONG,
        hasTransport = true,
        hasInternetAccess = true
    )

    private fun weakOnline() = NetworkAppState(
        phase = NetworkPhase.WEAK_CONNECTION,
        tier = NetworkConnectivityTier.ONLINE_WEAK,
        hasTransport = true,
        hasInternetAccess = true
    )

    private fun offline() = NetworkAppState(
        phase = NetworkPhase.FULLY_OFFLINE,
        tier = NetworkConnectivityTier.OFFLINE_NO_TRANSPORT,
        hasTransport = false,
        hasInternetAccess = false
    )

    @Test
    fun internetState_tracksOnlineDegradedAndOfflineIndependently() {
        val manager = RealtimeConnectionManager(clockMs = { 1_000L })

        manager.updateNetworkState(strongOnline())
        assertEquals(InternetConnectivityState.ONLINE, manager.currentSnapshot.internetState)
        assertEquals(BackendHealthState.SERVER_CONNECTED, manager.currentSnapshot.backendState)

        manager.updateNetworkState(weakOnline())
        assertEquals(InternetConnectivityState.DEGRADED, manager.currentSnapshot.internetState)
        assertEquals(BackendHealthState.SERVER_CONNECTED, manager.currentSnapshot.backendState)

        manager.updateNetworkState(offline())
        assertEquals(InternetConnectivityState.OFFLINE, manager.currentSnapshot.internetState)
        assertEquals(AppConnectionState.OFFLINE, manager.currentSnapshot.overallState)
    }

    @Test
    fun singleSlowSpikeOrVerySlowColdStart_doesNotTriggerFalseSlowServerWarning() {
        var now = 10_000L
        val manager = RealtimeConnectionManager(clockMs = { now })
        manager.updateNetworkState(strongOnline())

        // Single 2.8s request must NOT flip SERVER_SLOW
        manager.recordApiSuccess(latencyMs = 2_800L, httpStatus = 200)
        assertFalse(manager.currentSnapshot.isServerSlow)
        assertEquals(BackendHealthState.SERVER_CONNECTED, manager.currentSnapshot.backendState)

        // Single 6.2s cold-start spike followed by normal fast request stays healthy
        now += 1_000L
        manager.recordApiSuccess(latencyMs = 220L, httpStatus = 200)
        now += 1_000L
        manager.recordApiSuccess(latencyMs = 6_200L, httpStatus = 200)
        assertFalse(manager.currentSnapshot.isServerSlow)
        assertEquals(BackendHealthState.SERVER_CONNECTED, manager.currentSnapshot.backendState)

        // Trimmed average ignores the single 6.2s outlier once >= 4 samples exist
        now += 1_000L
        manager.recordApiSuccess(latencyMs = 300L, httpStatus = 200)
        assertTrue(
            "Trimmed avg should drop 6200ms outlier, got ${manager.currentSnapshot.apiHealth.averageLatencyMs}",
            manager.currentSnapshot.apiHealth.averageLatencyMs < 1_500L
        )
        assertFalse(manager.currentSnapshot.isServerSlow)
    }

    @Test
    fun sustainedSlowResponses_triggerSlowServerWithHysteresisAndFastRecovery() {
        var now = 20_000L
        val manager = RealtimeConnectionManager(clockMs = { now })
        manager.updateNetworkState(strongOnline())

        // 2 consecutive slow samples (< 3 threshold) stay connected
        manager.recordApiSuccess(latencyMs = 2_600L, httpStatus = 200)
        now += 500L
        manager.recordApiSuccess(latencyMs = 2_700L, httpStatus = 200)
        assertFalse(manager.currentSnapshot.isServerSlow)

        // 3rd consecutive slow sample flips SERVER_SLOW
        now += 500L
        manager.recordApiSuccess(latencyMs = 2_900L, httpStatus = 200)
        assertTrue(manager.currentSnapshot.isServerSlow)
        assertEquals(BackendHealthState.SERVER_SLOW, manager.currentSnapshot.backendState)

        // Mid-band hysteresis sample (1.9s, between 1.5s exit and 2.4s entry) keeps SERVER_SLOW
        now += 500L
        manager.recordApiSuccess(latencyMs = 1_900L, httpStatus = 200)
        assertTrue(manager.currentSnapshot.isServerSlow)

        // Two consecutive <= 1.5s samples exit SERVER_SLOW cleanly
        now += 500L
        manager.recordApiSuccess(latencyMs = 1_400L, httpStatus = 200)
        assertTrue(manager.currentSnapshot.isServerSlow)
        now += 500L
        manager.recordApiSuccess(latencyMs = 1_350L, httpStatus = 200)
        assertFalse(manager.currentSnapshot.isServerSlow)
        assertEquals(BackendHealthState.SERVER_CONNECTED, manager.currentSnapshot.backendState)

        // Two consecutive very slow (>= 5s) requests enter SERVER_SLOW; 1 crisp <= 900ms clears immediately
        now += 500L
        manager.recordApiSuccess(latencyMs = 5_200L, httpStatus = 200)
        assertFalse(manager.currentSnapshot.isServerSlow)
        now += 500L
        manager.recordApiSuccess(latencyMs = 5_400L, httpStatus = 200)
        assertTrue(manager.currentSnapshot.isServerSlow)
        now += 500L
        manager.recordApiSuccess(latencyMs = 450L, httpStatus = 200)
        assertFalse(manager.currentSnapshot.isServerSlow)
    }

    @Test
    fun slowServerWarning_autoDecaysAfterStaleIdleWindow() {
        var now = 50_000L
        val manager = RealtimeConnectionManager(clockMs = { now })
        manager.updateNetworkState(strongOnline())

        repeat(3) {
            manager.recordApiSuccess(latencyMs = 3_000L, httpStatus = 200)
            now += 200L
        }
        assertTrue(manager.currentSnapshot.isServerSlow)

        // Still fresh just before staleness window expires
        now += RealtimeConnectionManager.SLOW_SERVER_STALE_WINDOW_MS - 1_000L
        manager.refreshStaleStates()
        assertTrue(manager.currentSnapshot.isServerSlow)

        // Automatically clears once idle window passes (no synthetic polling needed)
        now += 1_500L
        manager.refreshStaleStates()
        assertFalse(manager.currentSnapshot.isServerSlow)
        assertEquals(BackendHealthState.SERVER_CONNECTED, manager.currentSnapshot.backendState)
    }

    @Test
    fun singleTimeoutOrOfflineFailure_neverTriggersFalseBackendWarning() {
        var now = 100_000L
        val manager = RealtimeConnectionManager(clockMs = { now })
        manager.updateNetworkState(strongOnline())

        // Single timeout does NOT trigger SERVER_SLOW or SERVER_UNAVAILABLE
        manager.recordApiFailure(latencyMs = 8_000L, isTimeout = true, reason = "timeout")
        assertFalse(manager.currentSnapshot.isServerSlow)
        assertEquals(BackendHealthState.SERVER_CONNECTED, manager.currentSnapshot.backendState)

        // Offline errors never blame the HIRAYA backend server
        manager.updateNetworkState(offline())
        now += 500L
        manager.recordApiFailure(latencyMs = 5_000L, isServerError = true, reason = "offline")
        assertTrue(manager.currentSnapshot.apiHealth.isAvailable)
        assertEquals(AppConnectionState.OFFLINE, manager.currentSnapshot.overallState)
    }

    @Test
    fun serviceBucketIsolation_youtubeModerationPaymongoAndFirestoreRestNeverTaintCoreBackend() {
        assertEquals(ApiServiceBucket.YOUTUBE, ServiceBucketClassifier.classifyBackendPath("/api/youtube/search?q=opm"))
        assertEquals(ApiServiceBucket.EXTERNAL_PROVIDER, ServiceBucketClassifier.classifyBackendPath("/api/moderation/analyze"))
        assertEquals(ApiServiceBucket.EXTERNAL_PROVIDER, ServiceBucketClassifier.classifyBackendPath("/api/paymongo/checkout"))
        assertEquals(ApiServiceBucket.CORE_BACKEND, ServiceBucketClassifier.classifyBackendPath("/api/livekit/token"))
        assertEquals(
            ApiServiceBucket.FIRESTORE_REST,
            ServiceBucketClassifier.classifyHostAndPath("firestore.googleapis.com", "/v1/projects/p/databases/d/documents:commit")
        )
        assertEquals(
            ApiServiceBucket.YOUTUBE,
            ServiceBucketClassifier.classifyHostAndPath("i.ytimg.com", "/vi/dQw4w9WgXcQ/mqdefault.jpg")
        )

        val manager = RealtimeConnectionManager(clockMs = { 5_000L })
        manager.updateNetworkState(strongOnline())

        // Repeated slow / failing calls on non-core buckets leave core backend CONNECTED
        repeat(5) {
            manager.recordApiSuccess(latencyMs = 7_000L, httpStatus = 200, serviceBucket = ApiServiceBucket.YOUTUBE)
            manager.recordApiFailure(latencyMs = 9_000L, isServerError = true, serviceBucket = ApiServiceBucket.EXTERNAL_PROVIDER)
            manager.recordApiFailure(latencyMs = 9_000L, isTimeout = true, serviceBucket = ApiServiceBucket.FIRESTORE_REST)
        }
        assertEquals(BackendHealthState.SERVER_CONNECTED, manager.currentSnapshot.backendState)
        assertFalse(manager.currentSnapshot.isServerSlow)
        assertFalse(manager.currentSnapshot.isServerUnavailable)
        assertEquals(0L, manager.currentSnapshot.apiHealth.lastLatencyMs)

        // YouTube failure flips only YouTubeServiceState.PROVIDER_ERROR
        manager.recordApiFailure(
            latencyMs = 3_200L,
            httpStatus = 403,
            reason = "quotaExceeded",
            serviceBucket = ApiServiceBucket.YOUTUBE
        )
        assertEquals(YouTubeServiceState.PROVIDER_ERROR, manager.currentSnapshot.youtubeState)
        assertEquals(BackendHealthState.SERVER_CONNECTED, manager.currentSnapshot.backendState)
        assertEquals(InternetConnectivityState.ONLINE, manager.currentSnapshot.internetState)
    }

    @Test
    fun youtubeServiceState_transitionsCleanlyAcrossSearchThumbnailsAndPlayback() {
        val manager = RealtimeConnectionManager(clockMs = { 10_000L })
        assertEquals(YouTubeServiceState.IDLE, manager.currentSnapshot.youtubeState)

        manager.markYouTubeSearching()
        assertEquals(YouTubeServiceState.SEARCHING, manager.currentSnapshot.youtubeState)

        manager.recordYouTubeSearchResult(latencyMs = 420L, succeeded = true, cacheHit = false)
        assertEquals(YouTubeServiceState.SEARCH_READY, manager.currentSnapshot.youtubeState)
        assertEquals(420L, manager.currentSnapshot.youtubeHealth.lastSearchLatencyMs)

        manager.onYouTubeThumbnailStarted()
        assertEquals(YouTubeServiceState.THUMBNAILS_LOADING, manager.currentSnapshot.youtubeState)
        manager.onYouTubeThumbnailFinished(latencyMs = 110L, succeeded = true)
        assertEquals(YouTubeServiceState.SEARCH_READY, manager.currentSnapshot.youtubeState)
        assertEquals(110L, manager.currentSnapshot.youtubeHealth.averageThumbnailLatencyMs)

        manager.updateYouTubePlaybackState(YouTubeServiceState.PLAYBACK_LOADING)
        assertEquals(YouTubeServiceState.PLAYBACK_LOADING, manager.currentSnapshot.youtubeState)
        manager.updateYouTubePlaybackState(YouTubeServiceState.PLAYBACK_READY, startupMs = 1_150L)
        assertEquals(YouTubeServiceState.PLAYBACK_READY, manager.currentSnapshot.youtubeState)
        assertEquals(1_150L, manager.currentSnapshot.youtubeHealth.lastPlaybackStartupMs)
    }

    @Test
    fun liveKitTransportStats_parsesRtcStatsAndTracksConsecutiveDegradationAndRecovery() {
        val parsed = CameraPipelineConfig.extractLiveKitTransportStats(
            listOf(
                RtcStatEntry(
                    type = "remote-inbound-rtp",
                    timestampUs = 1_000_000.0,
                    members = mapOf(
                        "roundTripTime" to 0.52,
                        "fractionLost" to 0.085,
                        "jitter" to 0.095
                    )
                ),
                RtcStatEntry(
                    type = "candidate-pair",
                    timestampUs = 1_000_000.0,
                    members = mapOf(
                        "state" to "succeeded",
                        "nominated" to true,
                        "currentRoundTripTime" to 0.48
                    )
                )
            )
        )
        assertNotNull(parsed)
        assertEquals(520, parsed!!.rttMs)
        assertEquals(8.5f, parsed.packetLossPercent, 0.05f)
        assertEquals(95, parsed.jitterMs)

        var now = 1_000L
        val manager = RealtimeConnectionManager(clockMs = { now })
        manager.updateNetworkState(strongOnline())
        manager.updateLiveKitState(LiveKitStatus.CONNECTING, VoiceConnectionState.INITIALIZING, reconnectAttempt = 0)
        assertEquals(LiveKitHealthState.CONNECTING, manager.currentSnapshot.liveKitHealthState)

        manager.updateLiveKitState(LiveKitStatus.CONNECTED, VoiceConnectionState.ACTIVE, reconnectAttempt = 0)
        assertEquals(LiveKitHealthState.CONNECTED, manager.currentSnapshot.liveKitHealthState)

        // Single degraded sample does not flip CONNECTION_DEGRADED
        manager.updateLiveKitQualityMetrics(rttMs = 520, packetLossPercent = 8.5f, jitterMs = 95)
        assertEquals(LiveKitHealthState.CONNECTED, manager.currentSnapshot.liveKitHealthState)
        now += 1_500L
        manager.updateLiveKitQualityMetrics(rttMs = 540, packetLossPercent = 9.0f, jitterMs = 90)
        assertEquals(LiveKitHealthState.CONNECTED, manager.currentSnapshot.liveKitHealthState)

        // 3rd consecutive degraded sample enters CONNECTION_DEGRADED without tainting backend state
        now += 1_500L
        manager.updateLiveKitQualityMetrics(rttMs = 600, packetLossPercent = 10.0f, jitterMs = 100)
        assertEquals(LiveKitHealthState.CONNECTION_DEGRADED, manager.currentSnapshot.liveKitHealthState)
        assertTrue(manager.currentSnapshot.isLiveKitDegraded)
        assertEquals(BackendHealthState.SERVER_CONNECTED, manager.currentSnapshot.backendState)

        // Healthy sample recovers immediately
        now += 1_500L
        manager.updateLiveKitQualityMetrics(rttMs = 65, packetLossPercent = 0.2f, jitterMs = 12)
        assertEquals(LiveKitHealthState.CONNECTED, manager.currentSnapshot.liveKitHealthState)
        assertFalse(manager.currentSnapshot.isLiveKitDegraded)
    }

    @Test
    fun httpTimingSample_updatesCoreBackendPhaseMetricsOnly() {
        val manager = RealtimeConnectionManager(clockMs = { 5_000L })
        manager.recordHttpTimingSample(
            HttpRequestTimingSample(
                host = "api.hiraya.example",
                path = "/api/livekit/token",
                bucket = ApiServiceBucket.CORE_BACKEND,
                dnsMs = 18L,
                connectMs = 42L,
                tlsMs = 31L,
                ttfbMs = 95L,
                totalMs = 140L,
                throughputKbps = 4200,
                httpStatus = 200,
                succeeded = true
            )
        )
        manager.recordHttpTimingSample(
            HttpRequestTimingSample(
                host = "www.googleapis.com",
                path = "/youtube/v3/search",
                bucket = ApiServiceBucket.YOUTUBE,
                dnsMs = 999L,
                connectMs = 999L,
                ttfbMs = 999L,
                totalMs = 3500L,
                throughputKbps = 50,
                httpStatus = 200,
                succeeded = true
            )
        )
        val api = manager.currentSnapshot.apiHealth
        assertEquals(18L, api.lastDnsMs)
        assertEquals(42L, api.lastConnectMs)
        assertEquals(95L, api.lastTtfbMs)
        assertEquals(4200, api.lastThroughputKbps)
    }

    @Test
    fun cameraMirrorPolicy_disablesMirroringConsistentlyAcrossCameraXAndLiveKitWithZeroDoubleFlip() {
        assertEquals(-1f, CameraPipelineConfig.cameraXPreviewScaleX(useFrontCamera = true), 0f)
        assertEquals(1f, CameraPipelineConfig.cameraXPreviewScaleX(useFrontCamera = false), 0f)
        assertTrue(CameraPipelineConfig.shouldUnmirrorCameraXPreview(useFrontCamera = true))
        assertFalse(CameraPipelineConfig.shouldUnmirrorCameraXPreview(useFrontCamera = false))
        assertTrue(CameraPipelineConfig.shouldFlipCameraXSnapshot(useFrontCamera = true))
        assertFalse(CameraPipelineConfig.shouldFlipCameraXSnapshot(useFrontCamera = false))

        assertFalse(CameraPipelineConfig.SHOULD_MIRROR_LIVEKIT_LOCAL_VIDEO)
        assertFalse(CameraPipelineConfig.SHOULD_MIRROR_LIVEKIT_REMOTE_VIDEO)
        assertFalse(CameraPipelineConfig.resolveLiveKitMirror(isLocalParticipant = true))
        assertFalse(CameraPipelineConfig.resolveLiveKitMirror(isLocalParticipant = false))
        assertFalse(CameraPipelineConfig.shouldFlipLiveKitSnapshot())
    }

    @Test
    fun youtubeHelpers_extractVideoIdsNormalizeThumbnailsToMqDefaultAndIncludeScriptOnError() {
        assertEquals("dQw4w9WgXcQ", extractYouTubeVideoId("dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", extractYouTubeVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=42s"))
        assertEquals("dQw4w9WgXcQ", extractYouTubeVideoId("https://m.youtube.com/watch?feature=share&v=dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", extractYouTubeVideoId("https://youtu.be/dQw4w9WgXcQ?si=abc123"))
        assertEquals("dQw4w9WgXcQ", extractYouTubeVideoId("https://www.youtube.com/shorts/dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", extractYouTubeVideoId("https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ?autoplay=1"))
        assertEquals("dQw4w9WgXcQ", extractYouTubeVideoId("https://www.youtube.com/live/dQw4w9WgXcQ"))
        assertNull(extractYouTubeVideoId(""))
        assertNull(extractYouTubeVideoId("https://example.com/watch?v=short"))

        assertEquals(
            "https://i.ytimg.com/vi/dQw4w9WgXcQ/mqdefault.jpg",
            normalizeYouTubeThumbnailUrl(null, "dQw4w9WgXcQ")
        )
        assertEquals(
            "https://i.ytimg.com/vi/dQw4w9WgXcQ/mqdefault.jpg",
            normalizeYouTubeThumbnailUrl("http://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg", "dQw4w9WgXcQ")
        )
        assertEquals(
            "https://i.ytimg.com/vi/dQw4w9WgXcQ/mqdefault.jpg",
            normalizeYouTubeThumbnailUrl("https://i.ytimg.com/vi/dQw4w9WgXcQ/maxresdefault.jpg", "dQw4w9WgXcQ")
        )
        assertEquals(
            "https://i.ytimg.com/vi/dQw4w9WgXcQ/default.jpg",
            normalizeYouTubeThumbnailUrl("http://i.ytimg.com/vi/dQw4w9WgXcQ/default.jpg", "dQw4w9WgXcQ")
        )

        val html = buildYouTubeEmbedHtml(
            videoId = "dQw4w9WgXcQ",
            startSec = 0,
            shouldPlay = true,
            appOrigin = "https://com.aistudio.hirayalive.kmxqzp"
        )
        assertTrue(
            "iframe_api script must report load failure (-3) to AndroidYtBridge",
            html.contains("AndroidYtBridge.onPlayerError(-3)")
        )
    }

    @Test
    fun performanceMetricTracker_sanitizesSensitiveTokensAndEmails() {
        PerformanceMetricTracker.record(
            category = "HTTP",
            name = "/api/livekit/token",
            durationMs = 310L,
            detail = "Authorization: Bearer super_secret_token_12345 user=alice@example.com password=mySecretValue",
            persistToTrace = false
        )
        val latest = PerformanceMetricTracker.latest("HTTP", "/api/livekit/token")
        assertNotNull(latest)
        assertFalse(latest!!.detail.contains("super_secret_token_12345"))
        assertFalse(latest.detail.contains("alice@example.com"))
        assertFalse(latest.detail.contains("mySecretValue"))
    }
}
