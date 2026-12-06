package com.example.ui.screens

import android.content.Context
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.TotalCaptureResult
import android.util.Range
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect as PlatformRenderEffect
import android.os.Build
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.Observer
import com.example.data.model.BeautyAdjustState
import com.example.core.CameraFrameSnapshotCache
import com.example.core.CameraPipelineConfig
import com.example.core.DevicePerformance
import com.example.core.DeviceTier
import com.example.core.LocalNetworkAppState
import com.example.core.VideoFpsSampleTracker
import com.example.ui.theme.HirayaChampagneGold
import com.example.ui.theme.HirayaCyan
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaLiveCtaCyan
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaPink
import com.example.ui.theme.HirayaRose
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletSoft
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun ClickBouncePresetBox(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .clickable {
                scope.launch {
                    scale.snapTo(0.93f)
                    scale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.55f,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
                onClick()
            },
        content = content
    )
}

data class BeautyFilterPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val overlayColor: Color,
    val accentHex: Color,
    val orbGradient: List<Color>,
    val badgeGlyph: String,
    val defaultSlimFace: Int = 0,
    val defaultNoseSlim: Int = 0,
    val defaultEyeEnlarge: Int = 0,
    val defaultSkinSmooth: Int = 0,
    val defaultSkinBright: Int = 0,
    val defaultLipstick: Int = 0,
    val warmth: Float = 0f,
    val saturationBoost: Float = 1f,
    val contrastBoost: Float = 1f,
    val lipTintColor: Color = Color(0xFFF472B6)
) {
    fun defaultAdjustState(): BeautyAdjustState = BeautyAdjustState(
        slimFace = defaultSlimFace,
        noseSlim = defaultNoseSlim,
        eyeEnlarge = defaultEyeEnlarge,
        skinSmooth = defaultSkinSmooth,
        skinBright = defaultSkinBright,
        lipstick = defaultLipstick
    )
}

val LIVE_BEAUTY_FILTERS = listOf(
    BeautyFilterPreset(
        id = "none",
        label = "Original",
        subtitle = "Natural",
        overlayColor = Color.Transparent,
        accentHex = Color(0xFF94A3B8),
        orbGradient = listOf(Color(0xFF475569), Color(0xFF1E293B)),
        badgeGlyph = "⊘"
    ),
    BeautyFilterPreset(
        id = "natural_v",
        label = "Natural V",
        subtitle = "Soft V",
        overlayColor = Color(0x14FFE4E6),
        accentHex = Color(0xFFF472B6),
        orbGradient = listOf(Color(0xFFFBCFE8), Color(0xFFF472B6)),
        badgeGlyph = "V",
        defaultSlimFace = 35,
        defaultNoseSlim = 25,
        defaultEyeEnlarge = 20,
        defaultSkinSmooth = 45,
        defaultSkinBright = 35,
        defaultLipstick = 35,
        warmth = 0.06f,
        saturationBoost = 1.05f,
        contrastBoost = 1.02f,
        lipTintColor = Color(0xFFF472B6)
    ),
    BeautyFilterPreset(
        id = "k_doll",
        label = "K-Doll",
        subtitle = "Doll Glow",
        overlayColor = Color(0x1AFDA4AF),
        accentHex = Color(0xFFFB7185),
        orbGradient = listOf(Color(0xFFFECDD3), Color(0xFFFB7185), Color(0xFFF43F5E)),
        badgeGlyph = "🎀",
        defaultSlimFace = 55,
        defaultNoseSlim = 42,
        defaultEyeEnlarge = 55,
        defaultSkinSmooth = 65,
        defaultSkinBright = 52,
        defaultLipstick = 62,
        warmth = 0.08f,
        saturationBoost = 1.10f,
        contrastBoost = 1.03f,
        lipTintColor = Color(0xFFFB7185)
    ),
    BeautyFilterPreset(
        id = "bigo_queen",
        label = "Bigo Queen",
        subtitle = "Studio Glam",
        overlayColor = Color(0x1CF59E0B),
        accentHex = Color(0xFFE6C27A),
        orbGradient = listOf(Color(0xFFFDE68A), Color(0xFFF472B6), Color(0xFF9333EA)),
        badgeGlyph = "👑",
        defaultSlimFace = 72,
        defaultNoseSlim = 58,
        defaultEyeEnlarge = 48,
        defaultSkinSmooth = 70,
        defaultSkinBright = 60,
        defaultLipstick = 80,
        warmth = 0.14f,
        saturationBoost = 1.14f,
        contrastBoost = 1.06f,
        lipTintColor = Color(0xFFE11D48)
    ),
    BeautyFilterPreset(
        id = "no_makeup_glow",
        label = "No-Makeup",
        subtitle = "Pure Glow",
        overlayColor = Color(0x16FEF3C7),
        accentHex = Color(0xFFFDE68A),
        orbGradient = listOf(Color(0xFFFEF9C3), Color(0xFFFDA4AF)),
        badgeGlyph = "✨",
        defaultSlimFace = 15,
        defaultNoseSlim = 10,
        defaultEyeEnlarge = 15,
        defaultSkinSmooth = 58,
        defaultSkinBright = 65,
        defaultLipstick = 28,
        warmth = 0.05f,
        saturationBoost = 1.03f,
        contrastBoost = 0.98f,
        lipTintColor = Color(0xFFFCA5A5)
    ),
    BeautyFilterPreset(
        id = "glow",
        label = "Sunlit Glow",
        subtitle = "Warm",
        overlayColor = Color(0x1CFDE68A),
        accentHex = Color(0xFFFDE047),
        orbGradient = listOf(Color(0xFFFEF08A), Color(0xFFF59E0B)),
        badgeGlyph = "☀",
        defaultSlimFace = 20,
        defaultNoseSlim = 15,
        defaultEyeEnlarge = 18,
        defaultSkinSmooth = 45,
        defaultSkinBright = 52,
        defaultLipstick = 30,
        warmth = 0.16f,
        saturationBoost = 1.08f,
        contrastBoost = 1.02f,
        lipTintColor = Color(0xFFFB923C)
    ),
    BeautyFilterPreset(
        id = "rosy",
        label = "Korean Rosy",
        subtitle = "Peach",
        overlayColor = Color(0x20F472B6),
        accentHex = Color(0xFFF472B6),
        orbGradient = listOf(Color(0xFFFBCFE8), Color(0xFFEC4899)),
        badgeGlyph = "🌸",
        defaultSlimFace = 30,
        defaultNoseSlim = 20,
        defaultEyeEnlarge = 28,
        defaultSkinSmooth = 55,
        defaultSkinBright = 44,
        defaultLipstick = 50,
        warmth = 0.07f,
        saturationBoost = 1.09f,
        contrastBoost = 1.01f,
        lipTintColor = Color(0xFFEC4899)
    ),
    BeautyFilterPreset(
        id = "violet",
        label = "Hiraya Violet",
        subtitle = "Stage Aura",
        overlayColor = Color(0x20A855F7),
        accentHex = Color(0xFFC084FC),
        orbGradient = listOf(Color(0xFFD8B4FE), Color(0xFF7C3AED)),
        badgeGlyph = "💜",
        defaultSlimFace = 32,
        defaultNoseSlim = 25,
        defaultEyeEnlarge = 24,
        defaultSkinSmooth = 48,
        defaultSkinBright = 42,
        defaultLipstick = 46,
        warmth = -0.04f,
        saturationBoost = 1.07f,
        contrastBoost = 1.04f,
        lipTintColor = Color(0xFFD946EF)
    ),
    BeautyFilterPreset(
        id = "warm",
        label = "Golden Sunset",
        subtitle = "Amber",
        overlayColor = Color(0x22FB923C),
        accentHex = Color(0xFFF59E0B),
        orbGradient = listOf(Color(0xFFFDBA74), Color(0xFFEA580C)),
        badgeGlyph = "🌅",
        defaultSlimFace = 25,
        defaultNoseSlim = 20,
        defaultEyeEnlarge = 20,
        defaultSkinSmooth = 38,
        defaultSkinBright = 40,
        defaultLipstick = 42,
        warmth = 0.22f,
        saturationBoost = 1.10f,
        contrastBoost = 1.04f,
        lipTintColor = Color(0xFFF97316)
    ),
    BeautyFilterPreset(
        id = "cool",
        label = "Crystal Cool",
        subtitle = "Crisp",
        overlayColor = Color(0x1C38BDF8),
        accentHex = Color(0xFF38BDF8),
        orbGradient = listOf(Color(0xFFBAE6FD), Color(0xFF0284C7)),
        badgeGlyph = "❄",
        defaultSlimFace = 28,
        defaultNoseSlim = 24,
        defaultEyeEnlarge = 22,
        defaultSkinSmooth = 42,
        defaultSkinBright = 46,
        defaultLipstick = 24,
        warmth = -0.14f,
        saturationBoost = 1.04f,
        contrastBoost = 1.05f,
        lipTintColor = Color(0xFFF472B6)
    )
)

fun resolveBeautyPreset(filterId: String): BeautyFilterPreset =
    LIVE_BEAUTY_FILTERS.firstOrNull { it.id == filterId } ?: LIVE_BEAUTY_FILTERS.first()

@Composable
fun rememberBeautyComposeRenderEffect(
    filterId: String,
    beautyAdjust: BeautyAdjustState
): ComposeRenderEffect? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val preset = remember(filterId) { resolveBeautyPreset(filterId) }
    val isNeutral = preset.id == "none" && !beautyAdjust.hasAnyAdjustment
    if (isNeutral) return null

    return remember(
        preset.id,
        beautyAdjust.skinSmooth,
        beautyAdjust.skinBright,
        beautyAdjust.lipstick,
        beautyAdjust.slimFace
    ) {
        val brightNorm = (beautyAdjust.skinBright / 100f).coerceIn(0f, 1f)
        val smoothNorm = (beautyAdjust.skinSmooth / 100f).coerceIn(0f, 1f)
        val lipNorm = (beautyAdjust.lipstick / 100f).coerceIn(0f, 1f)

        // Contrast gently softens with skinSmooth while keeping eyes/features crisp
        val contrast = (preset.contrastBoost - smoothNorm * 0.08f).coerceIn(0.88f, 1.12f)
        val translate = (1f - contrast) * 128f + brightNorm * 18f
        val sat = (preset.saturationBoost + lipNorm * 0.14f - smoothNorm * 0.04f).coerceIn(0.92f, 1.30f)

        val warmth = preset.warmth + lipNorm * 0.04f
        val rGain = (1f + warmth * 0.14f).coerceIn(0.88f, 1.18f)
        val gGain = (1f + brightNorm * 0.03f).coerceIn(0.95f, 1.08f)
        val bGain = (1f - warmth * 0.14f).coerceIn(0.85f, 1.16f)

        val satMatrix = ColorMatrix().apply { setSaturation(sat) }
        val toneMatrix = ColorMatrix(
            floatArrayOf(
                contrast * rGain, 0f, 0f, 0f, translate,
                0f, contrast * gGain, 0f, 0f, translate,
                0f, 0f, contrast * bGain, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        toneMatrix.preConcat(satMatrix)
        PlatformRenderEffect.createColorFilterEffect(ColorMatrixColorFilter(toneMatrix)).asComposeRenderEffect()
    }
}

@Composable
fun LiveBeautyFilterVisualLayer(
    filterId: String,
    beautyAdjust: BeautyAdjustState,
    fillLightMode: String,
    modifier: Modifier = Modifier
) {
    val preset = remember(filterId) { resolveBeautyPreset(filterId) }
    val brightNorm = (beautyAdjust.skinBright / 100f).coerceIn(0f, 1f)
    val smoothNorm = (beautyAdjust.skinSmooth / 100f).coerceIn(0f, 1f)
    val lipNorm = (beautyAdjust.lipstick / 100f).coerceIn(0f, 1f)
    val slimNorm = (beautyAdjust.slimFace / 100f).coerceIn(0f, 1f)
    val eyeNorm = (beautyAdjust.eyeEnlarge / 100f).coerceIn(0f, 1f)
    val noseNorm = (beautyAdjust.noseSlim / 100f).coerceIn(0f, 1f)

    Box(modifier = modifier) {
        if (preset.overlayColor != Color.Transparent) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(preset.overlayColor)
            )
        }

        if (beautyAdjust.hasAnyAdjustment || preset.id != "none") {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width * 0.5f, size.height * 0.43f)
                val faceRadius = size.minDimension * 0.58f

                // Soft Orton beauty glow + skin brightening halo
                val glowAlpha = (brightNorm * 0.16f + smoothNorm * 0.10f).coerceIn(0f, 0.24f)
                if (glowAlpha > 0.01f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = glowAlpha),
                                Color(0xFFFFF1F2).copy(alpha = glowAlpha * 0.55f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = faceRadius
                        ),
                        radius = faceRadius,
                        center = center
                    )
                }

                // Nose bridge & eye clarity subtle specular catchlight
                val featurePopAlpha = ((eyeNorm + noseNorm) * 0.05f).coerceIn(0f, 0.09f)
                if (featurePopAlpha > 0.01f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = featurePopAlpha),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.40f),
                            radius = size.minDimension * 0.26f
                        ),
                        radius = size.minDimension * 0.26f,
                        center = Offset(size.width * 0.5f, size.height * 0.40f)
                    )
                }

                // Rosy cheek & lip warmth aura
                if (lipNorm > 0.02f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                preset.lipTintColor.copy(alpha = lipNorm * 0.12f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.50f),
                            radius = size.minDimension * 0.42f
                        ),
                        radius = size.minDimension * 0.42f,
                        center = Offset(size.width * 0.5f, size.height * 0.50f)
                    )
                }

                // Subtle studio slimming side-contour vignette
                if (slimNorm > 0.05f) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = slimNorm * 0.18f),
                                Color.Transparent,
                                Color.Transparent,
                                Color.Black.copy(alpha = slimNorm * 0.18f)
                            )
                        )
                    )
                }
            }
        }

        if (fillLightMode != "off") {
            val fillColor = if (fillLightMode == "warm") Color(0x7AFDE047) else Color(0x88FFFFFF)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(14.dp, fillColor)
                    .background(fillColor.copy(alpha = 0.08f))
            )
        }
    }
}

data class StageMagicEffectPreset(
    val id: String,
    val label: String,
    val accentColor: Color
)

val LIVE_MAGIC_EFFECTS = listOf(
    StageMagicEffectPreset("none", "Clean", Color(0xFF94A3B8)),
    StageMagicEffectPreset("soft_lighting", "Soft Aura", Color(0xFFE9D5FF)),
    StageMagicEffectPreset("golden_glow", "Golden Glow", Color(0xFFF4D06F)),
    StageMagicEffectPreset("pink_glow", "Pink Glow", Color(0xFFF472B6)),
    StageMagicEffectPreset("sparkles", "Sparkles", Color(0xFFFDE047)),
    StageMagicEffectPreset("floating_hearts", "Hearts", Color(0xFFEC4899))
)

data class LiveStickerChoice(
    val id: String,
    val category: String,
    val emoji: String,
    val label: String
)

val LIVE_STAGE_STICKERS = listOf(
    LiveStickerChoice("heart_eyes", "reactions", "😍", "Heart Eyes"),
    LiveStickerChoice("fire", "reactions", "🔥", "On Fire"),
    LiveStickerChoice("clap", "reactions", "👏", "Clap"),
    LiveStickerChoice("laugh", "reactions", "😂", "Haha"),
    LiveStickerChoice("cute_bow", "cute", "🎀", "Ribbon Bow"),
    LiveStickerChoice("star_wink", "cute", "🌟", "Star Wink"),
    LiveStickerChoice("love_cupid", "cute", "💘", "Love Aura"),
    LiveStickerChoice("hiraya_kiss", "cute", "💋", "HIRAYA Kiss"),
    LiveStickerChoice("crown", "party", "👑", "Royal Crown"),
    LiveStickerChoice("party", "party", "🎉", "Celebration"),
    LiveStickerChoice("diamond", "party", "💎", "Diamond"),
    LiveStickerChoice("sparkle", "party", "✨", "Sparkle"),
    LiveStickerChoice("mic", "moods", "🎤", "Singer"),
    LiveStickerChoice("gg", "moods", "🎮", "GG Play"),
    LiveStickerChoice("coffee", "moods", "☕", "Chill"),
    LiveStickerChoice("rose", "moods", "🌹", "Pinoy Rose")
)

@OptIn(ExperimentalCamera2Interop::class)
fun resolvePreferredHighFpsRange(
    context: Context,
    useFrontCamera: Boolean,
    targetMaxFps: Int = 30
): Range<Int>? = runCatching {
    val tier = DevicePerformance.tier(context)
    val tierCap = when (tier) {
        DeviceTier.HIGH -> 60
        DeviceTier.MID, DeviceTier.LOW -> 30
    }
    val effectiveMaxFps = targetMaxFps.coerceIn(15, tierCap)
    val ranges = CameraPipelineConfig.querySupportedFpsRanges(context, useFrontCamera)
    CameraPipelineConfig.selectOptimalFpsRange(ranges, effectiveMaxFps)
}.getOrNull()

fun resolveOptimalCameraMaxFps(
    context: Context,
    useFrontCamera: Boolean,
    targetMaxFps: Int = 30
): Int {
    val tier = DevicePerformance.tier(context)
    val tierCap = when (tier) {
        DeviceTier.HIGH -> 60
        DeviceTier.MID, DeviceTier.LOW -> 30
    }
    val effectiveMaxFps = targetMaxFps.coerceIn(15, tierCap)
    val rangeMax = resolvePreferredHighFpsRange(context, useFrontCamera, effectiveMaxFps)?.upper
    return (rangeMax ?: 30).coerceIn(24, effectiveMaxFps)
}

@Composable
fun CachedCameraFrameLayer(
    frame: ImageBitmap,
    filterId: String = "none",
    beautyAdjust: BeautyAdjustState = BeautyAdjustState(),
    fillLightMode: String = "off",
    modifier: Modifier = Modifier
) {
    val beautyRenderEffect = rememberBeautyComposeRenderEffect(filterId = filterId, beautyAdjust = beautyAdjust)
    Box(modifier = modifier.clipToBounds()) {
        Image(
            bitmap = frame,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (beautyRenderEffect != null) {
                        Modifier.graphicsLayer { renderEffect = beautyRenderEffect }
                    } else {
                        Modifier
                    }
                )
        )
        if (filterId != "none" || beautyAdjust.hasAnyAdjustment || fillLightMode != "off") {
            LiveBeautyFilterVisualLayer(
                filterId = filterId,
                beautyAdjust = beautyAdjust,
                fillLightMode = fillLightMode,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@OptIn(ExperimentalCamera2Interop::class)
@Composable
fun LiveCameraPreviewSurface(
    useFrontCamera: Boolean,
    cameraEnabled: Boolean,
    hasCameraPermission: Boolean,
    filterId: String = "none",
    fillLightMode: String = "off",
    effectId: String = "none",
    beautyAdjust: BeautyAdjustState = resolveBeautyPreset(filterId).defaultAdjustState(),
    snapshotKey: String = CameraFrameSnapshotCache.LOCAL_KEY,
    onRequestCameraPermission: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    val latestCameraEnabled = androidx.compose.runtime.rememberUpdatedState(cameraEnabled)
    val latestUseFrontCamera = androidx.compose.runtime.rememberUpdatedState(useFrontCamera)
    val lastLensRef = remember { booleanArrayOf(useFrontCamera) }
    var isStreamLive by remember(useFrontCamera, cameraEnabled, hasCameraPermission) { mutableStateOf(false) }
    val cachedBridgeFrame = remember(snapshotKey, useFrontCamera, cameraEnabled) {
        val lensChanged = lastLensRef[0] != useFrontCamera
        if (!cameraEnabled || lensChanged) {
            if (lensChanged) {
                CameraFrameSnapshotCache.clearLocal(snapshotKey.takeIf { it != CameraFrameSnapshotCache.LOCAL_KEY })
            }
            null
        } else {
            CameraFrameSnapshotCache.getForParticipant(snapshotKey, fallbackToLocal = true)
        }
    }
    androidx.compose.runtime.SideEffect {
        lastLensRef[0] = useFrontCamera
    }
    val beautyRenderEffect = rememberBeautyComposeRenderEffect(filterId = filterId, beautyAdjust = beautyAdjust)

    LaunchedEffect(cameraEnabled, snapshotKey) {
        if (!cameraEnabled) {
            CameraFrameSnapshotCache.clearLocal(snapshotKey.takeIf { it != CameraFrameSnapshotCache.LOCAL_KEY })
        }
    }

    LaunchedEffect(cameraEnabled, hasCameraPermission, useFrontCamera, isStreamLive) {
        if (cameraEnabled && hasCameraPermission && !isStreamLive && cachedBridgeFrame != null) {
            delay(280L)
            isStreamLive = true
        }
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .background(Color(0xFF0E081D))
    ) {
        if (cameraEnabled && hasCameraPermission) {
            val targetScaleX = CameraPipelineConfig.cameraXPreviewScaleX(useFrontCamera)
            val previewModifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .let { base ->
                    if (beautyRenderEffect != null) {
                        base.graphicsLayer { renderEffect = beautyRenderEffect }
                    } else {
                        base
                    }
                }
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        clipChildren = true
                        clipToPadding = true
                        clipToOutline = true
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        // Apply un-mirror transform directly on PreviewView (not Compose graphicsLayer)
                        // so OEM hardware composers honor horizontal flip reliably for front cameras.
                        scaleX = targetScaleX
                        addOnLayoutChangeListener { v, left, top, right, bottom, _, _, _, _ ->
                            val w = (right - left).coerceAtLeast(0)
                            val h = (bottom - top).coerceAtLeast(0)
                            if (w > 0 && h > 0) {
                                v.pivotX = w * 0.5f
                                v.pivotY = h * 0.5f
                            }
                            val expectedScale = CameraPipelineConfig.cameraXPreviewScaleX(latestUseFrontCamera.value)
                            if (v.scaleX != expectedScale) {
                                v.scaleX = expectedScale
                            }
                        }
                        previewViewRef = this
                    }
                },
                update = { view ->
                    if (view.width > 0 && view.height > 0) {
                        view.pivotX = view.width * 0.5f
                        view.pivotY = view.height * 0.5f
                    }
                    if (view.scaleX != targetScaleX) {
                        view.scaleX = targetScaleX
                    }
                    if (previewViewRef !== view) {
                        previewViewRef = view
                    }
                },
                modifier = previewModifier
            )

            val networkState = LocalNetworkAppState.current
            val latestNetworkState = androidx.compose.runtime.rememberUpdatedState(networkState)

            DisposableEffect(previewViewRef, useFrontCamera, cameraEnabled, hasCameraPermission) {
                val view = previewViewRef
                var boundPreview: Preview? = null
                var cameraProvider: ProcessCameraProvider? = null
                var disposed = false
                val bindStartedNs = System.nanoTime()
                var recordedFirstFrame = false
                val captureFpsTracker = VideoFpsSampleTracker()
                val streamObserver = Observer<PreviewView.StreamState> { state ->
                    if (!disposed && state == PreviewView.StreamState.STREAMING) {
                        if (view != null) {
                            if (view.width > 0 && view.height > 0) {
                                view.pivotX = view.width * 0.5f
                                view.pivotY = view.height * 0.5f
                            }
                            view.scaleX = CameraPipelineConfig.cameraXPreviewScaleX(useFrontCamera)
                        }
                        if (!recordedFirstFrame) {
                            recordedFirstFrame = true
                            val elapsedMs = ((System.nanoTime() - bindStartedNs) / 1_000_000L).coerceAtLeast(0L)
                            com.example.core.PerformanceMetricTracker.record(
                                category = "CAMERA",
                                name = "camerax_first_frame",
                                durationMs = elapsedMs,
                                detail = "lens=${if (useFrontCamera) "front" else "back"}",
                                context = context
                            )
                        }
                        isStreamLive = true
                    }
                }
                if (view != null) {
                    view.scaleX = CameraPipelineConfig.cameraXPreviewScaleX(useFrontCamera)
                    runCatching { view.previewStreamState.observeForever(streamObserver) }
                    val future = ProcessCameraProvider.getInstance(context)
                    future.addListener({
                        if (disposed) return@addListener
                        val provider = runCatching { future.get() }.getOrNull() ?: return@addListener
                        cameraProvider = provider

                        val deviceTier = DevicePerformance.tier(context)
                        val supportedRanges = CameraPipelineConfig.querySupportedFpsRanges(context, useFrontCamera)
                        val profile = CameraPipelineConfig.resolveVideoProfile(
                            deviceTier = deviceTier,
                            networkState = latestNetworkState.value,
                            supportedFpsRanges = supportedRanges,
                            allow60Fps = true
                        )
                        CameraPipelineConfig.recordActiveProfile(
                            profile = profile,
                            hardware60FpsSupported = CameraPipelineConfig.supportsHardware60Fps(supportedRanges)
                        )
                        // Lock CameraX to 16:9 (matching LiveKit's uncropped 16:9 sensor capture)
                        // instead of CameraX's default 4:3 so host Setup POV matches viewer POV.
                        val resolutionSelector = ResolutionSelector.Builder()
                            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY)
                            .setResolutionStrategy(
                                ResolutionStrategy(
                                    android.util.Size(profile.portraitWidth, profile.portraitHeight),
                                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER
                                )
                            )
                            .build()

                        val previewBuilder = Preview.Builder()
                            .setResolutionSelector(resolutionSelector)

                        val fpsRange = CameraPipelineConfig.selectOptimalFpsRange(supportedRanges, profile.targetFps)
                        runCatching {
                            val extender = Camera2Interop.Extender(previewBuilder)
                            if (fpsRange != null) {
                                extender.setCaptureRequestOption(
                                    CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,
                                    fpsRange
                                )
                            }
                            extender.setSessionCaptureCallback(
                                object : CameraCaptureSession.CaptureCallback() {
                                    override fun onCaptureCompleted(
                                        session: CameraCaptureSession,
                                        request: CaptureRequest,
                                        result: TotalCaptureResult
                                    ) {
                                        if (!disposed) {
                                            captureFpsTracker.onFrame()?.let { measured ->
                                                CameraPipelineConfig.recordCaptureFps(measured)
                                            }
                                        }
                                    }
                                }
                            )
                        }

                        val preview = previewBuilder.build().also {
                            it.surfaceProvider = view.surfaceProvider
                        }
                        val selector = if (useFrontCamera) {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        } else {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        }
                        val boundCamera = runCatching {
                            provider.bindToLifecycle(lifecycleOwner, selector, preview)
                        }.getOrElse {
                            runCatching {
                                provider.unbindAll()
                                val fallbackBuilder = Preview.Builder()
                                    .setResolutionSelector(resolutionSelector)
                                runCatching {
                                    val fallbackExt = Camera2Interop.Extender(fallbackBuilder)
                                    if (fpsRange != null) {
                                        fallbackExt.setCaptureRequestOption(
                                            CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,
                                            fpsRange
                                        )
                                    }
                                    fallbackExt.setSessionCaptureCallback(
                                        object : CameraCaptureSession.CaptureCallback() {
                                            override fun onCaptureCompleted(
                                                session: CameraCaptureSession,
                                                request: CaptureRequest,
                                                result: TotalCaptureResult
                                            ) {
                                                if (!disposed) {
                                                    captureFpsTracker.onFrame()?.let { measured ->
                                                        CameraPipelineConfig.recordCaptureFps(measured)
                                                    }
                                                }
                                            }
                                        }
                                    )
                                }
                                val fallbackPreview = fallbackBuilder
                                    .build().also { p -> p.surfaceProvider = view.surfaceProvider }
                                val cam = provider.bindToLifecycle(lifecycleOwner, selector, fallbackPreview)
                                boundPreview = fallbackPreview
                                cam
                            }.getOrNull()
                        }
                        if (boundCamera != null) {
                            // Explicitly lock zoom ratio to 1.0x so no unintended digital zoom is active
                            runCatching {
                                val zoomState = boundCamera.cameraInfo.zoomState.value
                                val targetZoom = if (zoomState != null) {
                                    CameraPipelineConfig.resolveSafeZoomRatio(
                                        minZoomRatio = zoomState.minZoomRatio,
                                        maxZoomRatio = zoomState.maxZoomRatio
                                    )
                                } else {
                                    CameraPipelineConfig.DEFAULT_CAMERA_ZOOM_RATIO
                                }
                                boundCamera.cameraControl.setZoomRatio(targetZoom)
                            }
                            if (boundPreview == null) {
                                boundPreview = preview
                            }
                        }
                        if (disposed && boundPreview != null) {
                            val stale = boundPreview
                            runCatching { stale?.surfaceProvider = null }
                            runCatching { if (stale != null) provider.unbind(stale) }
                            boundPreview = null
                        }
                    }, ContextCompat.getMainExecutor(context))
                }
                onDispose {
                    disposed = true
                    captureFpsTracker.reset()
                    CameraPipelineConfig.recordCaptureFps(0)
                    if (view != null) {
                        runCatching { view.previewStreamState.removeObserver(streamObserver) }
                        if (latestCameraEnabled.value && latestUseFrontCamera.value == useFrontCamera) {
                            runCatching {
                                CameraFrameSnapshotCache.putBitmap(
                                    key = snapshotKey,
                                    source = view.bitmap,
                                    flipHorizontal = CameraPipelineConfig.shouldFlipCameraXSnapshot(useFrontCamera),
                                    alsoStoreAsLocal = true
                                )
                            }
                        }
                    }
                    val previewToUnbind = boundPreview
                    val provider = cameraProvider
                    if (previewToUnbind != null) {
                        runCatching { previewToUnbind.surfaceProvider = null }
                        if (provider != null) {
                            runCatching { provider.unbind(previewToUnbind) }
                        }
                    }
                    boundPreview = null
                }
            }

            if (!isStreamLive && cachedBridgeFrame != null) {
                CachedCameraFrameLayer(
                    frame = cachedBridgeFrame,
                    filterId = filterId,
                    beautyAdjust = beautyAdjust,
                    fillLightMode = fillLightMode,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                LiveBeautyFilterVisualLayer(
                    filterId = filterId,
                    beautyAdjust = beautyAdjust,
                    fillLightMode = fillLightMode,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1F123A), Color(0xFF130B26), Color(0xFF0A0614))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.1f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .size(56.dp)
                            .then(
                                if (!hasCameraPermission && onRequestCameraPermission != null) {
                                    Modifier.clickable(onClick = onRequestCameraPermission)
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (!hasCameraPermission) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                                contentDescription = "Camera status",
                                tint = if (!hasCameraPermission) HirayaLiveCtaCyan else HirayaTextSecondary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Text(
                        text = if (!hasCameraPermission) "Tap to Allow Camera" else "Camera Off",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = Color.White.copy(alpha = 0.85f),
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }

        if (effectId != "none") {
            StageEffectOverlayLayer(effectId = effectId, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
fun StageEffectOverlayLayer(
    effectId: String,
    activeStickerEmoji: String? = null,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        when (effectId) {
            "soft_lighting" -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0x28E9D5FF), Color.Transparent)
                        )
                    )
            )
            "golden_glow" -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0x2CF4D06F), Color(0x12F59E0B), Color.Transparent)
                        )
                    )
            )
            "pink_glow" -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0x2AF472B6), Color(0x127C3AED), Color.Transparent)
                        )
                    )
            )
            "sparkles", "floating_hearts" -> {
                val glyph = if (effectId == "floating_hearts") "💗" else "✨"
                val infinite = rememberInfiniteTransition(label = "stage_effect")
                val driftState = infinite.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(2800, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "effect_drift"
                )
                val densityPx = LocalDensity.current.density
                Box(modifier = Modifier.fillMaxSize().padding(28.dp)) {
                    Text(
                        text = glyph,
                        fontSize = 18.sp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .graphicsLayer { translationY = driftState.value * 14f * densityPx }
                    )
                    Text(
                        text = glyph,
                        fontSize = 22.sp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .graphicsLayer { translationY = (1f - driftState.value) * 16f * densityPx }
                    )
                    Text(
                        text = glyph,
                        fontSize = 16.sp,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .graphicsLayer { translationY = (0.5f - driftState.value) * 14f * densityPx }
                    )
                }
            }
        }

        if (!activeStickerEmoji.isNullOrBlank()) {
            Surface(
                color = Color.Black.copy(alpha = 0.42f),
                shape = CircleShape,
                border = BorderStroke(1.dp, HirayaChampagneGold.copy(alpha = 0.65f)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 48.dp)
            ) {
                Text(
                    text = activeStickerEmoji,
                    fontSize = 44.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

@Composable
fun MicWaveAvatarRing(
    voiceWaveId: String,
    isSpeaking: Boolean,
    size: Dp,
    modifier: Modifier = Modifier,
    animated: Boolean = isSpeaking,
    content: @Composable BoxScope.() -> Unit
) {
    val palette: List<Color> = remember(voiceWaveId, isSpeaking) {
        when (voiceWaveId) {
            "gold_halo", "gold_crown_halo" -> listOf(
                Color(0xFFFDE047), Color(0xFFF59E0B), Color(0xFFFB7185), Color(0xFFFEF08A), Color(0xFFFDE047)
            )
            "aqua_ring", "sky_equalizer" -> listOf(
                Color(0xFF22D3EE), Color(0xFF3B82F6), Color(0xFF2DD4BF), Color(0xFFA855F7), Color(0xFF22D3EE)
            )
            "pink_neon" -> listOf(
                Color(0xFFFF2E93), Color(0xFFE879F9), Color(0xFF22D3EE), Color(0xFFFB7185), Color(0xFFFF2E93)
            )
            "ruby_velvet" -> listOf(
                Color(0xFFF43F5E), Color(0xFFEC4899), Color(0xFFC084FC), Color(0xFFFB923C), Color(0xFFF43F5E)
            )
            "amber_flame", "sunset_crimson" -> listOf(
                Color(0xFFFACC15), Color(0xFFFB923C), Color(0xFFF43F5E), Color(0xFFE879F9), Color(0xFFFACC15)
            )
            "cosmic_star" -> listOf(
                Color(0xFF60A5FA), Color(0xFFA855F7), Color(0xFF22D3EE), Color(0xFFF472B6), Color(0xFF60A5FA)
            )
            "none" -> if (isSpeaking) {
                listOf(Color(0xFF22D3EE), Color(0xFF34D399), Color(0xFFA855F7), Color(0xFFEC4899), Color(0xFF22D3EE))
            } else {
                listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.45f))
            }
            else -> listOf(
                Color(0xFF22D3EE), Color(0xFFA855F7), Color(0xFFFF2E93), Color(0xFFFACC15), Color(0xFF22D3EE)
            )
        }
    }

    val shouldAnimate = animated && isSpeaking
    val phaseState: androidx.compose.runtime.State<Float>
    val pulseState: androidx.compose.runtime.State<Float>
    if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "mic_neon_wave")
        phaseState = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_cycle"
        )
        pulseState = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 680, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "wave_pulse"
        )
    } else {
        val zeroState = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
        phaseState = zeroState
        pulseState = zeroState
    }

    Box(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val baseR = this.size.minDimension / 2f
                val innerR = baseR * 0.86f
                val maxExpand = (baseR * 0.34f).coerceAtLeast(3.dp.toPx())
                val compactScale = if (size <= 36.dp) 0.72f else 1f
                val neonBrush = Brush.sweepGradient(colors = palette, center = center)
                val softGlowStroke = Stroke(width = (5.0f * compactScale).dp.toPx())
                val innerStroke = Stroke(width = (2.1f * compactScale).dp.toPx())
                val idleStroke = Stroke(width = (1.5f * compactScale).dp.toPx())
                val outerGlowRadius = innerR + (1.4f * compactScale).dp.toPx()

                onDrawBehind {
                    if (shouldAnimate) {
                        val phaseA = phaseState.value
                        val pulseNorm = pulseState.value
                        val spinDeg = phaseA * 360f
                        val r1 = phaseA
                        val r2 = (phaseA + 0.5f) % 1f
                        val softAlpha = (0.28f + 0.14f * pulseNorm).coerceIn(0f, 1f)
                        val wave1Alpha = ((1f - r1) * 0.72f).coerceIn(0f, 1f)
                        val wave2Alpha = ((1f - r2) * 0.62f).coerceIn(0f, 1f)

                        rotate(degrees = spinDeg, pivot = center) {
                            drawCircle(
                                brush = neonBrush,
                                radius = outerGlowRadius,
                                center = center,
                                alpha = softAlpha,
                                style = softGlowStroke
                            )
                            drawCircle(
                                brush = neonBrush,
                                radius = innerR + maxExpand * (0.14f + r1 * 1.12f),
                                center = center,
                                alpha = wave1Alpha,
                                style = Stroke(width = (2.1f * compactScale * (1f - r1 * 0.35f)).dp.toPx())
                            )
                            drawCircle(
                                brush = neonBrush,
                                radius = innerR + maxExpand * (0.14f + r2 * 1.12f),
                                center = center,
                                alpha = wave2Alpha,
                                style = Stroke(width = (1.7f * compactScale * (1f - r2 * 0.35f)).dp.toPx())
                            )
                            drawCircle(
                                brush = neonBrush,
                                radius = innerR + (0.6f * pulseNorm * compactScale).dp.toPx(),
                                center = center,
                                style = innerStroke
                            )
                        }
                    } else if (voiceWaveId != "none") {
                        drawCircle(
                            brush = neonBrush,
                            radius = innerR * 1.02f,
                            center = center,
                            alpha = if (isSpeaking) 0.78f else 0.42f,
                            style = idleStroke
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun PartnerHeartbeatConnector(
    style: String,
    modifier: Modifier = Modifier
) {
    if (style != "pink_heart" && style != "white_ecg") {
        Spacer(modifier = modifier.size(width = 18.dp, height = 16.dp))
        return
    }
    val lineColor = if (style == "pink_heart") Color(0xFFF472B6) else Color.White.copy(alpha = 0.90f)
    Box(
        modifier = modifier.size(width = 36.dp, height = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cy = h * 0.50f
            val stroke = 1.5.dp.toPx()

            // Soft glowing backdrop line
            drawLine(
                color = lineColor.copy(alpha = 0.28f),
                start = Offset(0f, cy),
                end = Offset(w, cy),
                strokeWidth = stroke * 2.2f,
                cap = StrokeCap.Round
            )

            if (style == "white_ecg") {
                val ecg = Path().apply {
                    moveTo(w * 0.04f, cy)
                    lineTo(w * 0.28f, cy)
                    lineTo(w * 0.38f, h * 0.16f)
                    lineTo(w * 0.50f, h * 0.84f)
                    lineTo(w * 0.62f, h * 0.26f)
                    lineTo(w * 0.72f, cy)
                    lineTo(w * 0.96f, cy)
                }
                drawPath(
                    path = ecg,
                    color = lineColor,
                    style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            } else {
                drawLine(
                    color = lineColor.copy(alpha = 0.85f),
                    start = Offset(w * 0.04f, cy),
                    end = Offset(w * 0.96f, cy),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
        }
        if (style == "pink_heart") {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = "Partner seat bond",
                tint = Color(0xFFFF4D8D),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun SofaSeatIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = (w * 0.085f).coerceAtLeast(1.4.dp.toPx())

        // Backrest
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.21f, h * 0.14f),
            size = Size(w * 0.58f, h * 0.38f),
            cornerRadius = CornerRadius(w * 0.14f, h * 0.14f),
            style = Stroke(width = strokeWidth)
        )

        // Left armrest
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.09f, h * 0.36f),
            size = Size(w * 0.15f, h * 0.38f),
            cornerRadius = CornerRadius(w * 0.08f, h * 0.08f),
            style = Stroke(width = strokeWidth)
        )

        // Right armrest
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.76f, h * 0.36f),
            size = Size(w * 0.15f, h * 0.38f),
            cornerRadius = CornerRadius(w * 0.08f, h * 0.08f),
            style = Stroke(width = strokeWidth)
        )

        // Seat cushion
        drawRoundRect(
            color = tint.copy(alpha = 0.18f),
            topLeft = Offset(w * 0.24f, h * 0.49f),
            size = Size(w * 0.52f, h * 0.25f),
            cornerRadius = CornerRadius(w * 0.08f, h * 0.08f)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.24f, h * 0.49f),
            size = Size(w * 0.52f, h * 0.25f),
            cornerRadius = CornerRadius(w * 0.08f, h * 0.08f),
            style = Stroke(width = strokeWidth)
        )

        // Legs
        drawLine(
            color = tint,
            start = Offset(w * 0.20f, h * 0.74f),
            end = Offset(w * 0.20f, h * 0.87f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.80f, h * 0.74f),
            end = Offset(w * 0.80f, h * 0.87f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun BeansMiniIcon(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        rotate(degrees = -24f, pivot = Offset(w * 0.5f, h * 0.5f)) {
            drawOval(
                brush = Brush.linearGradient(
                    listOf(Color(0xFFFEF08A), Color(0xFFF59E0B), Color(0xFFD97706))
                ),
                topLeft = Offset(w * 0.16f, h * 0.08f),
                size = Size(w * 0.68f, h * 0.84f)
            )
            val crease = Path().apply {
                moveTo(w * 0.48f, h * 0.20f)
                quadraticTo(w * 0.36f, h * 0.50f, w * 0.52f, h * 0.80f)
            }
            drawPath(
                path = crease,
                color = Color(0xFF78350F),
                style = Stroke(width = (w * 0.10f).coerceAtLeast(1.dp.toPx()), cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun HeartPlusSeatIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithCache {
                val w = size.width
                val h = size.height
                val heartPath = Path().apply {
                    moveTo(w * 0.50f, h * 0.87f)
                    cubicTo(w * 0.22f, h * 0.69f, w * 0.06f, h * 0.49f, w * 0.08f, h * 0.30f)
                    cubicTo(w * 0.09f, h * 0.14f, w * 0.24f, h * 0.07f, w * 0.38f, h * 0.12f)
                    cubicTo(w * 0.44f, h * 0.14f, w * 0.48f, h * 0.19f, w * 0.50f, h * 0.24f)
                    cubicTo(w * 0.52f, h * 0.19f, w * 0.56f, h * 0.14f, w * 0.62f, h * 0.12f)
                    cubicTo(w * 0.76f, h * 0.07f, w * 0.91f, h * 0.14f, w * 0.92f, h * 0.30f)
                    cubicTo(w * 0.94f, h * 0.49f, w * 0.78f, h * 0.69f, w * 0.50f, h * 0.87f)
                    close()
                }
                val bodyBrush = Brush.verticalGradient(
                    listOf(tint.copy(alpha = 0.36f), tint.copy(alpha = 0.22f))
                )
                val rimStroke = Stroke(
                    width = (w * 0.03f).coerceAtLeast(1.dp.toPx()),
                    join = StrokeJoin.Round
                )
                val rimColor = tint.copy(alpha = 0.22f)
                val shimmerColor = tint.copy(alpha = 0.32f)
                val plusStroke = (w * 0.075f).coerceAtLeast(1.6.dp.toPx())
                val cy = h * 0.46f
                val arm = w * 0.16f

                onDrawBehind {
                    drawPath(path = heartPath, brush = bodyBrush)
                    drawPath(path = heartPath, color = rimColor, style = rimStroke)
                    drawLine(
                        color = Color.Transparent,
                        start = Offset(w * 0.50f - arm, cy),
                        end = Offset(w * 0.50f + arm, cy),
                        strokeWidth = plusStroke,
                        cap = StrokeCap.Round,
                        blendMode = BlendMode.Clear
                    )
                    drawLine(
                        color = Color.Transparent,
                        start = Offset(w * 0.50f, cy - arm),
                        end = Offset(w * 0.50f, cy + arm),
                        strokeWidth = plusStroke,
                        cap = StrokeCap.Round,
                        blendMode = BlendMode.Clear
                    )
                    drawLine(
                        color = shimmerColor,
                        start = Offset(w * 0.50f - arm, cy),
                        end = Offset(w * 0.50f + arm, cy),
                        strokeWidth = plusStroke * 0.72f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = shimmerColor,
                        start = Offset(w * 0.50f, cy - arm),
                        end = Offset(w * 0.50f, cy + arm),
                        strokeWidth = plusStroke * 0.72f,
                        cap = StrokeCap.Round
                    )
                }
            }
    )
}

@Composable
fun FilledSofaPlusSeatIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.graphicsLayer {
            compositingStrategy = CompositingStrategy.Offscreen
        }
    ) {
        val w = size.width
        val h = size.height
        val fillColor = tint.copy(alpha = 0.30f)

        // Backrest silhouette
        drawRoundRect(
            color = fillColor,
            topLeft = Offset(w * 0.18f, h * 0.15f),
            size = Size(w * 0.64f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.16f, h * 0.16f)
        )
        // Seat & armrests silhouette
        drawRoundRect(
            color = fillColor,
            topLeft = Offset(w * 0.08f, h * 0.38f),
            size = Size(w * 0.84f, h * 0.38f),
            cornerRadius = CornerRadius(w * 0.16f, h * 0.16f)
        )
        // Short tapered sofa feet
        val footStroke = (w * 0.09f).coerceAtLeast(1.8.dp.toPx())
        drawLine(
            color = fillColor,
            start = Offset(w * 0.22f, h * 0.74f),
            end = Offset(w * 0.20f, h * 0.86f),
            strokeWidth = footStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = fillColor,
            start = Offset(w * 0.78f, h * 0.74f),
            end = Offset(w * 0.80f, h * 0.86f),
            strokeWidth = footStroke,
            cap = StrokeCap.Round
        )

        // Cutout "+" in the center
        val plusStroke = (w * 0.075f).coerceAtLeast(1.6.dp.toPx())
        val cy = h * 0.45f
        val arm = w * 0.145f
        drawLine(
            color = Color.Transparent,
            start = Offset(w * 0.50f - arm, cy),
            end = Offset(w * 0.50f + arm, cy),
            strokeWidth = plusStroke,
            cap = StrokeCap.Round,
            blendMode = BlendMode.Clear
        )
        drawLine(
            color = Color.Transparent,
            start = Offset(w * 0.50f, cy - arm),
            end = Offset(w * 0.50f, cy + arm),
            strokeWidth = plusStroke,
            cap = StrokeCap.Round,
            blendMode = BlendMode.Clear
        )
        drawLine(
            color = tint.copy(alpha = 0.36f),
            start = Offset(w * 0.50f - arm, cy),
            end = Offset(w * 0.50f + arm, cy),
            strokeWidth = plusStroke * 0.72f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint.copy(alpha = 0.36f),
            start = Offset(w * 0.50f, cy - arm),
            end = Offset(w * 0.50f, cy + arm),
            strokeWidth = plusStroke * 0.72f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun CirclePlusSeatIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithCache {
                val w = size.width
                val h = size.height
                val radius = minOf(w, h) * 0.41f
                val center = Offset(w * 0.5f, h * 0.5f)
                val fillBrush = Brush.verticalGradient(
                    listOf(tint.copy(alpha = 0.30f), tint.copy(alpha = 0.18f))
                )
                val rimStroke = Stroke(width = (w * 0.052f).coerceAtLeast(1.3.dp.toPx()))
                val rimColor = tint.copy(alpha = 0.55f)
                val plusStroke = (w * 0.072f).coerceAtLeast(1.6.dp.toPx())
                val plusColor = tint.copy(alpha = 0.68f)
                val arm = w * 0.16f

                onDrawBehind {
                    drawCircle(brush = fillBrush, radius = radius, center = center)
                    drawCircle(color = rimColor, radius = radius, center = center, style = rimStroke)
                    drawLine(
                        color = Color.Transparent,
                        start = Offset(center.x - arm, center.y),
                        end = Offset(center.x + arm, center.y),
                        strokeWidth = plusStroke,
                        cap = StrokeCap.Round,
                        blendMode = BlendMode.Clear
                    )
                    drawLine(
                        color = Color.Transparent,
                        start = Offset(center.x, center.y - arm),
                        end = Offset(center.x, center.y + arm),
                        strokeWidth = plusStroke,
                        cap = StrokeCap.Round,
                        blendMode = BlendMode.Clear
                    )
                    drawLine(
                        color = plusColor,
                        start = Offset(center.x - arm, center.y),
                        end = Offset(center.x + arm, center.y),
                        strokeWidth = plusStroke * 0.75f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = plusColor,
                        start = Offset(center.x, center.y - arm),
                        end = Offset(center.x, center.y + arm),
                        strokeWidth = plusStroke * 0.75f,
                        cap = StrokeCap.Round
                    )
                }
            }
    )
}

@Composable
fun OutlinedSofaPlusSeatIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = (w * 0.068f).coerceAtLeast(1.3.dp.toPx())
        val lineColor = tint.copy(alpha = 0.62f)

        // Outer armchair outline path
        val sofaPath = Path().apply {
            // Top arch of backrest
            moveTo(w * 0.20f, h * 0.40f)
            lineTo(w * 0.20f, h * 0.28f)
            quadraticTo(w * 0.20f, h * 0.16f, w * 0.34f, h * 0.16f)
            lineTo(w * 0.66f, h * 0.16f)
            quadraticTo(w * 0.80f, h * 0.16f, w * 0.80f, h * 0.28f)
            lineTo(w * 0.80f, h * 0.40f)
            // Right armrest
            quadraticTo(w * 0.90f, h * 0.40f, w * 0.90f, h * 0.52f)
            lineTo(w * 0.90f, h * 0.66f)
            quadraticTo(w * 0.90f, h * 0.76f, w * 0.78f, h * 0.76f)
            lineTo(w * 0.22f, h * 0.76f)
            // Left armrest
            quadraticTo(w * 0.10f, h * 0.76f, w * 0.10f, h * 0.66f)
            lineTo(w * 0.10f, h * 0.52f)
            quadraticTo(w * 0.10f, h * 0.40f, w * 0.20f, h * 0.40f)
            close()
        }
        drawPath(
            path = sofaPath,
            color = tint.copy(alpha = 0.08f)
        )
        drawPath(
            path = sofaPath,
            color = lineColor,
            style = Stroke(width = strokeWidth, join = StrokeJoin.Round, cap = StrokeCap.Round)
        )
        // Feet
        drawLine(
            color = lineColor,
            start = Offset(w * 0.24f, h * 0.76f),
            end = Offset(w * 0.22f, h * 0.86f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = lineColor,
            start = Offset(w * 0.76f, h * 0.76f),
            end = Offset(w * 0.78f, h * 0.86f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        // Centered "+"
        val cy = h * 0.46f
        val arm = w * 0.13f
        drawLine(
            color = lineColor,
            start = Offset(w * 0.50f - arm, cy),
            end = Offset(w * 0.50f + arm, cy),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = lineColor,
            start = Offset(w * 0.50f, cy - arm),
            end = Offset(w * 0.50f, cy + arm),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun MicDecorSlotIcon(
    decorId: String,
    isLocked: Boolean,
    size: Dp = 32.dp
) {
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        when {
            isLocked -> {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Locked seat",
                    tint = Color(0xFFFDA4AF),
                    modifier = Modifier.size(size * 0.62f)
                )
            }
            decorId == "heart" -> {
                HeartPlusSeatIcon(
                    tint = Color.White,
                    modifier = Modifier.size(size)
                )
            }
            decorId == "sofa" -> {
                FilledSofaPlusSeatIcon(
                    tint = Color.White,
                    modifier = Modifier.size(size)
                )
            }
            decorId == "crown" -> {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = "Open seat",
                    tint = HirayaGold,
                    modifier = Modifier.size(size * 0.72f)
                )
            }
            decorId == "plus" || decorId == "circle" -> {
                CirclePlusSeatIcon(
                    tint = Color.White,
                    modifier = Modifier.size(size)
                )
            }
            else -> {
                CirclePlusSeatIcon(
                    tint = Color.White,
                    modifier = Modifier.size(size)
                )
            }
        }
    }
}
