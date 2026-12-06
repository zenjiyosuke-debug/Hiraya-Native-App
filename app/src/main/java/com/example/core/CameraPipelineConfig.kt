package com.example.core

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.SystemClock
import android.util.Range
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import livekit.org.webrtc.RTCStatsReport
import livekit.org.webrtc.RendererCommon
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Resolved hardware-safe capture and encoding profile for both local CameraX preview and
 * outgoing LiveKit WebRTC streams.
 *
 * Dimensions are ALWAYS expressed in **native landscape Camera2 sensor orientation**
 * (e.g. 1280x720, 960x540, 640x360) with [adaptOutputToDimensions] = `false` so WebRTC
 * selects a full uncropped 16:9 sensor format and preserves the host's exact field of view
 * via rotation metadata instead of center-cropping into a zoomed-in slice on viewer screens.
 */
data class CameraVideoProfile(
    val captureWidth: Int,
    val captureHeight: Int,
    val targetFps: Int,
    val maxBitrateBps: Int,
    val adaptOutputToDimensions: Boolean = false,
    val isHighFps60: Boolean = false,
    val label: String = "720p30"
) {
    val portraitWidth: Int get() = minOf(captureWidth, captureHeight)
    val portraitHeight: Int get() = maxOf(captureWidth, captureHeight)
}

/**
 * Live observed frame-rate & profile telemetry (all counters derive strictly from real
 * rendered/captured frame timestamps — never synthetic placeholder numbers).
 */
data class VideoPerformanceTelemetry(
    val activeProfile: CameraVideoProfile = CameraPipelineConfig.DEFAULT_PROFILE_720P30,
    val isHardware60FpsSupported: Boolean = false,
    val captureFps: Int = 0,
    val encodedTargetFps: Int = 30,
    val encodedFps: Int = 0,
    val encodedWidth: Int = 0,
    val encodedHeight: Int = 0,
    val encodedBitrateKbps: Int = 0,
    val qualityLimitationReason: String = "",
    val lastRtcStatsAtMs: Long = 0L,
    val renderedFpsByUid: Map<String, Int> = emptyMap(),
    val lastAdaptedAtMs: Long = 0L
)

/**
 * Lightweight normalized view of a single WebRTC `RTCStats` entry so outbound video stats parsing
 * can be unit-tested deterministically without initializing native WebRTC JNI libraries.
 */
data class RtcStatEntry(
    val type: String,
    val timestampUs: Double,
    val members: Map<String, Any?>
)

/**
 * Previous outbound-rtp video counter sample used for delta FPS & bitrate calculations when the
 * platform encoder omits instantaneous `framesPerSecond`.
 */
data class OutboundVideoStatsSample(
    val timestampUs: Double,
    val framesEncoded: Long,
    val bytesSent: Long
)

/**
 * Measured outbound encoded video metrics extracted from an actual LiveKit `RTCStatsReport`.
 */
data class ParsedOutboundVideoStats(
    val encodedFps: Int,
    val frameWidth: Int,
    val frameHeight: Int,
    val bitrateKbps: Int,
    val qualityLimitationReason: String,
    val nextSample: OutboundVideoStatsSample
)

/**
 * Measured WebRTC transport quality metrics extracted from `RTCStatsReport`
 * (`remote-inbound-rtp` and active `candidate-pair`) for independent LiveKit health tracking.
 */
data class ParsedLiveKitTransportStats(
    val rttMs: Int,
    val packetLossPercent: Float,
    val jitterMs: Int
)

/**
 * Lightweight lock-free-friendly sliding 1-second frame rate sampler for Camera2 capture
 * callbacks and WebRTC renderer sinks. Performs zero heap allocation per frame.
 */
class VideoFpsSampleTracker(
    private val windowMs: Long = 1_000L,
    private val clockMs: () -> Long = { SystemClock.elapsedRealtime() }
) {
    private val lock = Any()
    private var windowStartMs: Long = 0L
    private var frameCount: Int = 0
    @Volatile
    var currentFps: Int = 0
        private set

    /**
     * Records a single real frame arrival and returns the newly computed FPS when a window closes,
     * or `null` while still accumulating the current window.
     */
    fun onFrame(nowMs: Long = clockMs()): Int? = synchronized(lock) {
        if (windowStartMs == 0L) {
            windowStartMs = nowMs
            frameCount = 1
            return null
        }
        frameCount++
        val elapsed = nowMs - windowStartMs
        if (elapsed >= windowMs) {
            val fps = ((frameCount * 1_000L) / elapsed.coerceAtLeast(1L)).toInt().coerceIn(0, 120)
            currentFps = fps
            windowStartMs = nowMs
            frameCount = 0
            fps
        } else {
            null
        }
    }

    fun reset() = synchronized(lock) {
        windowStartMs = 0L
        frameCount = 0
        currentFps = 0
    }
}

/**
 * Global real-time camera orientation, POV/zoom matching, and adaptive 30/60 FPS policy.
 *
 * Ensures:
 * 1. **True non-mirrored camera experience** across Live Setup (CameraX), Solo/Multi-Guest
 *    host view (LiveKit), local guest view, cached frame snapshots, and all remote viewers.
 * 2. **Identical POV & zoom framing** between host preview and viewer video (no portrait/landscape
 *    dimension swap crop, no `adaptOutputToDimensions` center-crop, explicit 1.0x camera zoom,
 *    and aspect-mismatch scaling guard).
 * 3. **Safe 30 FPS default with verified 60 FPS uplift** only when hardware, thermal tier, and
 *    network throughput all support it smoothly.
 */
object CameraPipelineConfig {
    /** LiveKit WebRTC TextureViewRenderer outputs true non-mirrored frames when setMirror(false). */
    const val SHOULD_MIRROR_LIVEKIT_LOCAL_VIDEO = false

    /** Remote LiveKit video streams are already normalized on the sender side — never mirror. */
    const val SHOULD_MIRROR_LIVEKIT_REMOTE_VIDEO = false

    /** Default zoom ratio applied to CameraX after binding to eliminate unintended digital zoom. */
    const val DEFAULT_CAMERA_ZOOM_RATIO = 1.0f

    /** Aspect ratio mismatch threshold above which renderers switch from FILL to BALANCED. */
    const val MAX_FILL_ASPECT_RATIO_MISMATCH = 1.45f

    /** Minimum interval between automatic mid-stream video quality adaptations to avoid oscillation. */
    const val QUALITY_ADAPTATION_COOLDOWN_MS = 6_000L

    val DEFAULT_PROFILE_720P30 = CameraVideoProfile(
        captureWidth = 1280,
        captureHeight = 720,
        targetFps = 30,
        maxBitrateBps = 1_600_000,
        adaptOutputToDimensions = false,
        isHighFps60 = false,
        label = "720p30"
    )

    private val _telemetry = MutableStateFlow(VideoPerformanceTelemetry())
    val telemetry: StateFlow<VideoPerformanceTelemetry> = _telemetry.asStateFlow()

    /**
     * Authoritative LiveKit mirror setting for both local and remote video renderers.
     * WebRTC `Camera2Session` already applies horizontal flip to front-camera textures during
     * capture, so passing `setMirror(false)` produces true non-mirrored video everywhere.
     */
    fun resolveLiveKitMirror(isLocalParticipant: Boolean): Boolean =
        if (isLocalParticipant) SHOULD_MIRROR_LIVEKIT_LOCAL_VIDEO else SHOULD_MIRROR_LIVEKIT_REMOTE_VIDEO

    /**
     * CameraX [androidx.camera.view.PreviewView] automatically mirrors front-facing cameras
     * horizontally. Applying `scaleX = -1f` directly on the [PreviewView] instance cancels that
     * mirror so the host sees the exact true, non-mirrored orientation transmitted to viewers.
     */
    fun shouldUnmirrorCameraXPreview(useFrontCamera: Boolean): Boolean = useFrontCamera

    /**
     * Native `View.scaleX` value applied directly to [androidx.camera.view.PreviewView] (not on
     * Compose `graphicsLayer`, which OEM hardware composers may skip for surface-backed views).
     */
    fun cameraXPreviewScaleX(useFrontCamera: Boolean): Float =
        if (shouldUnmirrorCameraXPreview(useFrontCamera)) -1f else 1f

    /**
     * [androidx.camera.view.PreviewView.getBitmap] reads the texture BEFORE `View.scaleX = -1f`
     * runs, so front snapshots must be flipped once horizontally to match the non-mirrored LiveKit
     * renderer seamlessly.
     */
    fun shouldFlipCameraXSnapshot(useFrontCamera: Boolean): Boolean = useFrontCamera

    /**
     * LiveKit renderer snapshots come from an already non-mirrored WebRTC `TextureViewRenderer`,
     * so they must never be flipped again.
     */
    fun shouldFlipLiveKitSnapshot(): Boolean = false

    /**
     * Clamps the desired zoom ratio cleanly within the hardware sensor's advertised zoom range.
     */
    fun resolveSafeZoomRatio(minZoomRatio: Float, maxZoomRatio: Float): Float {
        val safeMin = minZoomRatio.coerceAtLeast(0.5f)
        val safeMax = maxZoomRatio.coerceAtLeast(safeMin)
        return DEFAULT_CAMERA_ZOOM_RATIO.coerceIn(safeMin, safeMax)
    }

    /**
     * Reads supported Camera2 `CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES` for the requested lens.
     */
    fun querySupportedFpsRanges(context: Context, useFrontCamera: Boolean): List<Range<Int>> =
        runCatching<List<Range<Int>>> {
            val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                ?: return@runCatching emptyList()
            val targetFacing = if (useFrontCamera) {
                CameraCharacteristics.LENS_FACING_FRONT
            } else {
                CameraCharacteristics.LENS_FACING_BACK
            }
            for (id in manager.cameraIdList) {
                val chars = manager.getCameraCharacteristics(id)
                if (chars.get(CameraCharacteristics.LENS_FACING) != targetFacing) continue
                val ranges = chars.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
                if (ranges != null && ranges.isNotEmpty()) {
                    return@runCatching ranges.toList()
                }
            }
            emptyList()
        }.getOrDefault(emptyList())

    /**
     * Pure check determining whether the camera hardware actually supports smooth 60 FPS capture.
     */
    fun supportsHardware60Fps(ranges: List<Range<Int>>): Boolean =
        ranges.any { it.upper >= 60 && it.lower >= 24 }

    /**
     * Selects the steadiest Camera2 AE FPS range for [targetFps]:
     * prefers fixed `[target, target]` or the highest lower-bound ending at [targetFps] so dark
     * rooms don't collapse frame pacing to 7–15 FPS unnecessarily.
     */
    fun selectOptimalFpsRange(ranges: List<Range<Int>>, targetFps: Int): Range<Int>? {
        if (ranges.isEmpty()) return null
        val clampedTarget = targetFps.coerceIn(15, 60)
        val exactUpper = ranges
            .filter { it.upper == clampedTarget }
            .maxWithOrNull(compareBy<Range<Int>> { it.lower }.thenBy { it.upper })
        if (exactUpper != null) return exactUpper

        val withinTarget = ranges.filter { it.upper in 20..clampedTarget }
        return withinTarget
            .maxWithOrNull(compareBy<Range<Int>> { it.upper }.thenBy { it.lower })
            ?: ranges.minByOrNull { abs(it.upper - clampedTarget) }
    }

    /**
     * Resolves an adaptive, hardware-verified capture & encoding profile:
     * - Weak/slow network -> 24 FPS reduced bitrate (`960x540` HIGH/MID, `640x360` LOW)
     * - High-tier thermally healthy device + fast stable network + verified 60 FPS camera range
     *   -> `1280x720` @ **60 FPS** (`2.4 Mbps`) when [allow60Fps] is true
     * - Default baseline -> **30 FPS** (`1280x720` @ `1.6 Mbps` HIGH, `960x540` @ `1.15 Mbps` MID,
     *   `960x540` @ `850 Kbps` LOW).
     *
     * Always sets `adaptOutputToDimensions = false` to preserve full native sensor FOV.
     */
    fun resolveVideoProfile(
        deviceTier: DeviceTier,
        networkState: NetworkAppState,
        supportedFpsRanges: List<Range<Int>> = emptyList(),
        allow60Fps: Boolean = true
    ): CameraVideoProfile {
        val hw60 = supportsHardware60Fps(supportedFpsRanges)

        if (networkState.isWeakOrSlow) {
            val weakFps = selectOptimalFpsRange(supportedFpsRanges, 24)?.upper?.coerceIn(20, 24) ?: 24
            return when (deviceTier) {
                DeviceTier.LOW -> CameraVideoProfile(
                    captureWidth = 640,
                    captureHeight = 360,
                    targetFps = weakFps,
                    maxBitrateBps = 450_000,
                    adaptOutputToDimensions = false,
                    isHighFps60 = false,
                    label = "360p$weakFps"
                )
                DeviceTier.MID, DeviceTier.HIGH -> CameraVideoProfile(
                    captureWidth = 960,
                    captureHeight = 540,
                    targetFps = weakFps,
                    maxBitrateBps = 650_000,
                    adaptOutputToDimensions = false,
                    isHighFps60 = false,
                    label = "540p$weakFps"
                )
            }
        }

        if (allow60Fps && deviceTier == DeviceTier.HIGH && networkState.isFastAndStable && hw60) {
            return CameraVideoProfile(
                captureWidth = 1280,
                captureHeight = 720,
                targetFps = 60,
                maxBitrateBps = 2_400_000,
                adaptOutputToDimensions = false,
                isHighFps60 = true,
                label = "720p60"
            )
        }

        val effective30 = selectOptimalFpsRange(supportedFpsRanges, 30)?.upper?.coerceIn(24, 30) ?: 30
        return when (deviceTier) {
            DeviceTier.LOW -> CameraVideoProfile(
                captureWidth = 960,
                captureHeight = 540,
                targetFps = effective30,
                maxBitrateBps = 850_000,
                adaptOutputToDimensions = false,
                isHighFps60 = false,
                label = "540p$effective30"
            )
            DeviceTier.MID -> CameraVideoProfile(
                captureWidth = 960,
                captureHeight = 540,
                targetFps = effective30,
                maxBitrateBps = 1_150_000,
                adaptOutputToDimensions = false,
                isHighFps60 = false,
                label = "540p$effective30"
            )
            DeviceTier.HIGH -> CameraVideoProfile(
                captureWidth = 1280,
                captureHeight = 720,
                targetFps = effective30,
                maxBitrateBps = 1_600_000,
                adaptOutputToDimensions = false,
                isHighFps60 = false,
                label = "720p$effective30"
            )
        }
    }

    /**
     * Resolves WebRTC [RendererCommon.ScalingType] for a container and incoming frame so:
     * - Matching portrait-in-portrait (or square-ish) frames use [SCALE_ASPECT_FILL], matching
     *   CameraX [PreviewView.ScaleType.FILL_CENTER] with consistent framing and zero black bars.
     * - Sharply mismatched aspect ratios (> [MAX_FILL_ASPECT_RATIO_MISMATCH], e.g. wide multi-guest
     *   strip or rotated stream) automatically drop to [SCALE_ASPECT_BALANCED] to prevent extreme
     *   zoomed-in face cropping.
     */
    fun resolveRendererScalingType(
        viewWidth: Int,
        viewHeight: Int,
        frameWidth: Int,
        frameHeight: Int,
        frameRotation: Int
    ): RendererCommon.ScalingType {
        if (viewWidth <= 0 || viewHeight <= 0 || frameWidth <= 0 || frameHeight <= 0) {
            return RendererCommon.ScalingType.SCALE_ASPECT_FILL
        }
        val rotated = (frameRotation % 180) != 0
        val effectiveFrameW = if (rotated) frameHeight else frameWidth
        val effectiveFrameH = if (rotated) frameWidth else frameHeight
        val viewAspect = viewWidth.toFloat() / viewHeight.toFloat()
        val frameAspect = effectiveFrameW.toFloat() / effectiveFrameH.toFloat()
        val mismatch = maxOf(viewAspect / frameAspect, frameAspect / viewAspect)
        return if (mismatch > MAX_FILL_ASPECT_RATIO_MISMATCH) {
            RendererCommon.ScalingType.SCALE_ASPECT_BALANCED
        } else {
            RendererCommon.ScalingType.SCALE_ASPECT_FILL
        }
    }

    fun recordActiveProfile(
        profile: CameraVideoProfile,
        hardware60FpsSupported: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ) {
        _telemetry.update { prev ->
            prev.copy(
                activeProfile = profile,
                isHardware60FpsSupported = hardware60FpsSupported,
                encodedTargetFps = profile.targetFps,
                lastAdaptedAtMs = nowMs
            )
        }
    }

    fun recordCaptureFps(fps: Int) {
        val clamped = fps.coerceIn(0, 120)
        if (_telemetry.value.captureFps != clamped) {
            _telemetry.update { it.copy(captureFps = clamped) }
        }
    }

    fun recordRenderedFps(uid: String, fps: Int) {
        if (uid.isBlank()) return
        val clamped = fps.coerceIn(0, 120)
        val current = _telemetry.value.renderedFpsByUid[uid]
        if (current != clamped) {
            _telemetry.update { prev ->
                prev.copy(renderedFpsByUid = prev.renderedFpsByUid + (uid to clamped))
            }
        }
    }

    fun clearRenderedFps(uid: String? = null) {
        if (uid.isNullOrBlank()) {
            val cur = _telemetry.value
            if (cur.renderedFpsByUid.isNotEmpty() ||
                cur.captureFps != 0 ||
                cur.encodedFps != 0 ||
                cur.encodedBitrateKbps != 0 ||
                cur.encodedWidth != 0 ||
                cur.encodedHeight != 0 ||
                cur.qualityLimitationReason.isNotEmpty()
            ) {
                _telemetry.update {
                    it.copy(
                        captureFps = 0,
                        encodedFps = 0,
                        encodedWidth = 0,
                        encodedHeight = 0,
                        encodedBitrateKbps = 0,
                        qualityLimitationReason = "",
                        lastRtcStatsAtMs = 0L,
                        renderedFpsByUid = emptyMap()
                    )
                }
            }
        } else if (uid in _telemetry.value.renderedFpsByUid) {
            _telemetry.update { prev ->
                prev.copy(renderedFpsByUid = prev.renderedFpsByUid - uid)
            }
        }
    }

    fun pruneRenderedFps(activeUids: Set<String>) {
        val current = _telemetry.value.renderedFpsByUid
        if (current.isEmpty()) return
        val staleKeys = current.keys.filterNot { it in activeUids }
        if (staleKeys.isNotEmpty()) {
            _telemetry.update { prev ->
                prev.copy(renderedFpsByUid = prev.renderedFpsByUid - staleKeys.toSet())
            }
        }
    }

    fun recordEncodedVideoStats(
        encodedFps: Int,
        frameWidth: Int = 0,
        frameHeight: Int = 0,
        bitrateKbps: Int = 0,
        qualityLimitationReason: String = "",
        nowMs: Long = System.currentTimeMillis()
    ) {
        val clampedFps = encodedFps.coerceIn(0, 120)
        val clampedW = frameWidth.coerceAtLeast(0)
        val clampedH = frameHeight.coerceAtLeast(0)
        val clampedKbps = bitrateKbps.coerceAtLeast(0)
        val cleanReason = qualityLimitationReason.trim()
        val cur = _telemetry.value
        if (cur.encodedFps != clampedFps ||
            cur.encodedWidth != clampedW ||
            cur.encodedHeight != clampedH ||
            cur.encodedBitrateKbps != clampedKbps ||
            cur.qualityLimitationReason != cleanReason
        ) {
            _telemetry.update {
                it.copy(
                    encodedFps = clampedFps,
                    encodedWidth = clampedW,
                    encodedHeight = clampedH,
                    encodedBitrateKbps = clampedKbps,
                    qualityLimitationReason = cleanReason,
                    lastRtcStatsAtMs = nowMs
                )
            }
        }
    }

    fun clearEncodedVideoStats() {
        val cur = _telemetry.value
        if (cur.encodedFps != 0 ||
            cur.encodedWidth != 0 ||
            cur.encodedHeight != 0 ||
            cur.encodedBitrateKbps != 0 ||
            cur.qualityLimitationReason.isNotEmpty()
        ) {
            _telemetry.update {
                it.copy(
                    encodedFps = 0,
                    encodedWidth = 0,
                    encodedHeight = 0,
                    encodedBitrateKbps = 0,
                    qualityLimitationReason = "",
                    lastRtcStatsAtMs = 0L
                )
            }
        }
    }

    /**
     * Extracts real outbound video encoder metrics from a LiveKit WebRTC [RTCStatsReport].
     */
    fun extractOutboundVideoStats(
        report: RTCStatsReport,
        previousSample: OutboundVideoStatsSample?
    ): ParsedOutboundVideoStats? {
        val entries = report.statsMap.values.map { stat ->
            RtcStatEntry(
                type = stat.type.orEmpty(),
                timestampUs = stat.timestampUs,
                members = stat.members
            )
        }
        return extractOutboundVideoStats(entries = entries, previousSample = previousSample)
    }

    /**
     * Pure parser for WebRTC `outbound-rtp` video stats entries.
     * - Ignores non-video (e.g. audio) and inbound stats.
     * - Uses `framesPerSecond` when reported (> 0), otherwise computes delta FPS from
     *   `(framesEncoded - prev.framesEncoded) / deltaSec` across windows >= 100 ms.
     * - Computes instantaneous outbound bitrate (kbps) from `bytesSent` delta.
     */
    fun extractOutboundVideoStats(
        entries: List<RtcStatEntry>,
        previousSample: OutboundVideoStatsSample?
    ): ParsedOutboundVideoStats? {
        val videoOutbound = entries.filter { entry ->
            if (!entry.type.equals("outbound-rtp", ignoreCase = true)) return@filter false
            val kind = (entry.members["kind"] ?: entry.members["mediaType"])?.toString()?.trim()
            kind.equals("video", ignoreCase = true)
        }
        if (videoOutbound.isEmpty()) return null

        val chosen = videoOutbound.maxWithOrNull(
            compareBy<RtcStatEntry>(
                { numberMember(it.members, "framesPerSecond") ?: 0.0 },
                { longMember(it.members, "framesEncoded") ?: 0L },
                { longMember(it.members, "bytesSent") ?: 0L }
            )
        ) ?: return null

        val directFps = numberMember(chosen.members, "framesPerSecond")
        val framesEncoded = longMember(chosen.members, "framesEncoded")
            ?: longMember(chosen.members, "framesSent")
            ?: 0L
        val bytesSent = longMember(chosen.members, "bytesSent") ?: 0L
        val frameWidth = longMember(chosen.members, "frameWidth")?.toInt()?.coerceAtLeast(0) ?: 0
        val frameHeight = longMember(chosen.members, "frameHeight")?.toInt()?.coerceAtLeast(0) ?: 0
        val limitation = chosen.members["qualityLimitationReason"]?.toString()?.trim().orEmpty()

        val deltaSec = if (previousSample != null && chosen.timestampUs > previousSample.timestampUs) {
            (chosen.timestampUs - previousSample.timestampUs) / 1_000_000.0
        } else {
            0.0
        }

        val resolvedFps = when {
            directFps != null && directFps.isFinite() && directFps > 0.0 -> {
                directFps.roundToInt().coerceIn(0, 120)
            }
            previousSample != null && deltaSec >= 0.1 && framesEncoded >= previousSample.framesEncoded -> {
                ((framesEncoded - previousSample.framesEncoded) / deltaSec)
                    .roundToInt()
                    .coerceIn(0, 120)
            }
            else -> 0
        }

        val bitrateKbps = if (previousSample != null && deltaSec >= 0.1 && bytesSent >= previousSample.bytesSent) {
            (((bytesSent - previousSample.bytesSent) * 8.0) / (deltaSec * 1_000.0))
                .roundToInt()
                .coerceAtLeast(0)
        } else {
            0
        }

        return ParsedOutboundVideoStats(
            encodedFps = resolvedFps,
            frameWidth = frameWidth,
            frameHeight = frameHeight,
            bitrateKbps = bitrateKbps,
            qualityLimitationReason = limitation,
            nextSample = OutboundVideoStatsSample(
                timestampUs = chosen.timestampUs,
                framesEncoded = framesEncoded,
                bytesSent = bytesSent
            )
        )
    }

    /**
     * Extracts real WebRTC transport RTT, packet loss percentage, and jitter from an
     * [RTCStatsReport] for independent LiveKit health monitoring.
     */
    fun extractLiveKitTransportStats(report: RTCStatsReport): ParsedLiveKitTransportStats? {
        val entries = report.statsMap.values.map { stat ->
            RtcStatEntry(
                type = stat.type.orEmpty(),
                timestampUs = stat.timestampUs,
                members = stat.members
            )
        }
        return extractLiveKitTransportStats(entries)
    }

    /**
     * Pure parser for WebRTC `remote-inbound-rtp` and active `candidate-pair` stats entries.
     */
    fun extractLiveKitTransportStats(entries: List<RtcStatEntry>): ParsedLiveKitTransportStats? {
        if (entries.isEmpty()) return null
        var rttSec: Double? = null
        var maxLossPct = 0f
        var maxJitterSec = 0.0
        var hasAnyMetric = false

        val remoteInbound = entries.filter { it.type.equals("remote-inbound-rtp", ignoreCase = true) }
        for (entry in remoteInbound) {
            val rtt = numberMember(entry.members, "roundTripTime")
            if (rtt != null && rtt.isFinite() && rtt >= 0.0) {
                rttSec = if (rttSec == null) rtt else maxOf(rttSec, rtt)
                hasAnyMetric = true
            }
            val fractionLost = numberMember(entry.members, "fractionLost")
            if (fractionLost != null && fractionLost.isFinite() && fractionLost >= 0.0) {
                val pct = (fractionLost * 100.0).toFloat().coerceIn(0f, 100f)
                if (pct > maxLossPct) maxLossPct = pct
                hasAnyMetric = true
            } else {
                val lost = longMember(entry.members, "packetsLost")
                val received = longMember(entry.members, "packetsReceived")
                if (lost != null && received != null && (lost + received) > 0L) {
                    val pct = ((lost.coerceAtLeast(0L).toDouble() / (lost.coerceAtLeast(0L) + received)) * 100.0)
                        .toFloat()
                        .coerceIn(0f, 100f)
                    if (pct > maxLossPct) maxLossPct = pct
                    hasAnyMetric = true
                }
            }
            val jitter = numberMember(entry.members, "jitter")
            if (jitter != null && jitter.isFinite() && jitter >= 0.0) {
                if (jitter > maxJitterSec) maxJitterSec = jitter
                hasAnyMetric = true
            }
        }

        val activePair = entries.firstOrNull { entry ->
            if (!entry.type.equals("candidate-pair", ignoreCase = true)) return@firstOrNull false
            val state = entry.members["state"]?.toString()?.trim()
            val nominated = entry.members["nominated"] as? Boolean == true
            state.equals("succeeded", ignoreCase = true) && nominated
        } ?: entries.firstOrNull { entry ->
            entry.type.equals("candidate-pair", ignoreCase = true) &&
                entry.members["state"]?.toString()?.trim().equals("succeeded", ignoreCase = true)
        }

        if (activePair != null) {
            val pairRtt = numberMember(activePair.members, "currentRoundTripTime")
            if (pairRtt != null && pairRtt.isFinite() && pairRtt >= 0.0) {
                rttSec = if (rttSec == null) pairRtt else maxOf(rttSec, pairRtt)
                hasAnyMetric = true
            }
        }

        if (!hasAnyMetric) return null
        return ParsedLiveKitTransportStats(
            rttMs = ((rttSec ?: 0.0) * 1_000.0).roundToInt().coerceAtLeast(0),
            packetLossPercent = maxLossPct,
            jitterMs = (maxJitterSec * 1_000.0).roundToInt().coerceAtLeast(0)
        )
    }

    private fun numberMember(members: Map<String, Any?>, key: String): Double? {
        val raw = members[key] ?: return null
        return when (raw) {
            is Number -> raw.toDouble()
            is String -> raw.toDoubleOrNull()
            else -> null
        }
    }

    private fun longMember(members: Map<String, Any?>, key: String): Long? {
        val raw = members[key] ?: return null
        return when (raw) {
            is Number -> raw.toLong()
            is String -> raw.toLongOrNull()
            else -> null
        }
    }
}
