package com.example.ui.screens

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.util.Range
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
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
import com.example.data.model.BeautyAdjustState
import com.example.core.DevicePerformance
import com.example.core.DeviceTier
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
    targetMaxFps: Int = 60
): Range<Int>? = runCatching {
    val tierCap = when (DevicePerformance.tier(context)) {
        DeviceTier.LOW, DeviceTier.MID -> 30
        DeviceTier.HIGH -> 60
    }
    val effectiveMaxFps = targetMaxFps.coerceAtMost(tierCap)
    val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return null
    val targetFacing = if (useFrontCamera) {
        CameraCharacteristics.LENS_FACING_FRONT
    } else {
        CameraCharacteristics.LENS_FACING_BACK
    }
    for (id in manager.cameraIdList) {
        val chars = manager.getCameraCharacteristics(id)
        if (chars.get(CameraCharacteristics.LENS_FACING) != targetFacing) continue
        val ranges = chars.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES) ?: continue
        val withinTarget = ranges.filter { it.upper in 30..effectiveMaxFps }
        val best = withinTarget
            .maxWithOrNull(compareBy<Range<Int>> { it.upper }.thenBy { it.lower })
            ?: ranges.maxWithOrNull(
                compareBy<Range<Int>> { it.upper.coerceAtMost(effectiveMaxFps) }.thenBy { it.lower }
            )
        if (best != null) return best
    }
    null
}.getOrNull()

fun resolveOptimalCameraMaxFps(
    context: Context,
    useFrontCamera: Boolean,
    targetMaxFps: Int = 60
): Int {
    val tierCap = when (DevicePerformance.tier(context)) {
        DeviceTier.LOW, DeviceTier.MID -> 30
        DeviceTier.HIGH -> 60
    }
    val effectiveMaxFps = targetMaxFps.coerceAtMost(tierCap)
    val rangeMax = resolvePreferredHighFpsRange(context, useFrontCamera, effectiveMaxFps)?.upper
    return (rangeMax ?: 30).coerceIn(30, effectiveMaxFps)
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
    onRequestCameraPermission: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    val beautyRenderEffect = rememberBeautyComposeRenderEffect(filterId = filterId, beautyAdjust = beautyAdjust)

    Box(
        modifier = modifier
            .clipToBounds()
            .background(Color(0xFF0E081D))
    ) {
        if (cameraEnabled && hasCameraPermission) {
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
                        previewViewRef = this
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .graphicsLayer {
                        // Un-mirror front camera preview around center so orientation matches true non-mirrored video
                        scaleX = if (useFrontCamera) -1f else 1f
                        renderEffect = beautyRenderEffect
                    }
            )

            DisposableEffect(previewViewRef, useFrontCamera, cameraEnabled, hasCameraPermission) {
                val view = previewViewRef
                var boundPreview: Preview? = null
                var cameraProvider: ProcessCameraProvider? = null
                var disposed = false
                if (view != null) {
                    val future = ProcessCameraProvider.getInstance(context)
                    future.addListener({
                        if (disposed) return@addListener
                        val provider = runCatching { future.get() }.getOrNull() ?: return@addListener
                        cameraProvider = provider

                        val isLowEnd = DevicePerformance.isLowEndDevice(context)
                        val resolutionSelector = ResolutionSelector.Builder()
                            .setResolutionStrategy(
                                ResolutionStrategy(
                                    android.util.Size(
                                        if (isLowEnd) 540 else 720,
                                        if (isLowEnd) 960 else 1280
                                    ),
                                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER
                                )
                            )
                            .build()

                        val previewBuilder = Preview.Builder()
                            .setResolutionSelector(resolutionSelector)

                        val fpsRange = resolvePreferredHighFpsRange(context, useFrontCamera)
                        if (fpsRange != null) {
                            runCatching {
                                Camera2Interop.Extender(previewBuilder)
                                    .setCaptureRequestOption(
                                        CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,
                                        fpsRange
                                    )
                            }
                        }

                        val preview = previewBuilder.build().also {
                            it.surfaceProvider = view.surfaceProvider
                        }
                        val selector = if (useFrontCamera) {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        } else {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        }
                        val bound = runCatching {
                            provider.bindToLifecycle(lifecycleOwner, selector, preview)
                            true
                        }.getOrElse {
                            runCatching {
                                provider.unbindAll()
                                val fallbackPreview = Preview.Builder()
                                    .setResolutionSelector(resolutionSelector)
                                    .build().also { p -> p.surfaceProvider = view.surfaceProvider }
                                provider.bindToLifecycle(lifecycleOwner, selector, fallbackPreview)
                                boundPreview = fallbackPreview
                                true
                            }.getOrDefault(false)
                        }
                        if (bound && boundPreview == null) {
                            boundPreview = preview
                        }
                    }, ContextCompat.getMainExecutor(context))
                }
                onDispose {
                    disposed = true
                    val previewToUnbind = boundPreview
                    val provider = cameraProvider
                    if (previewToUnbind != null) {
                        runCatching { previewToUnbind.surfaceProvider = null }
                        if (provider != null) {
                            runCatching { provider.unbind(previewToUnbind) }
                        }
                    }
                }
            }

            LiveBeautyFilterVisualLayer(
                filterId = filterId,
                beautyAdjust = beautyAdjust,
                fillLightMode = fillLightMode,
                modifier = Modifier.fillMaxSize()
            )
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
                val drift by infinite.animateFloat(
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
                            .graphicsLayer { translationY = drift * 14f * densityPx }
                    )
                    Text(
                        text = glyph,
                        fontSize = 22.sp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .graphicsLayer { translationY = (1f - drift) * 16f * densityPx }
                    )
                    Text(
                        text = glyph,
                        fontSize = 16.sp,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .graphicsLayer { translationY = (0.5f - drift) * 14f * densityPx }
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
    val waveColor = when (voiceWaveId) {
        "gold_halo", "gold_crown_halo" -> HirayaGold
        "aqua_ring", "sky_equalizer" -> HirayaCyan
        "pink_neon" -> HirayaMagenta
        "ruby_velvet" -> Color(0xFFF43F5E)
        "amber_flame" -> Color(0xFFF59E0B)
        "sunset_crimson" -> Color(0xFFFB7185)
        "cosmic_star" -> Color(0xFF60A5FA)
        "none" -> if (isSpeaking) HirayaEmerald else Color.White.copy(alpha = 0.45f)
        else -> HirayaVioletSoft
    }
    val secondaryColor = when (voiceWaveId) {
        "gold_halo", "gold_crown_halo" -> Color(0xFFFEF08A)
        "aqua_ring", "sky_equalizer" -> HirayaLiveCtaCyan
        "pink_neon" -> Color(0xFFF472B6)
        "ruby_velvet" -> Color(0xFFFDA4AF)
        "amber_flame" -> Color(0xFFFACC15)
        "sunset_crimson" -> Color(0xFFF97316)
        "cosmic_star" -> Color(0xFFC084FC)
        "none" -> HirayaEmerald
        else -> HirayaLiveCtaCyan
    }

    val shouldAnimate = animated && isSpeaking
    val phaseA: Float
    val pulseNorm: Float
    if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "mic_spectrum")
        val a by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_cycle"
        )
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "wave_pulse"
        )
        phaseA = a
        pulseNorm = p
    } else {
        phaseA = 0f
        pulseNorm = 0.25f
    }

    val barCount = if (size <= 36.dp) 16 else 24
    val twoPi = (Math.PI * 2.0).toFloat()

    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val baseR = this.size.minDimension / 2f
                val innerR = baseR * 0.84f
                val maxBarLen = (baseR * 0.34f).coerceAtLeast(3.dp.toPx())
                val barStroke = if (size <= 36.dp) 1.4.dp.toPx() else 2.0.dp.toPx()

                fun drawFourPointStar(cx: Float, cy: Float, starR: Float, starColor: Color) {
                    val starPath = Path().apply {
                        moveTo(cx, cy - starR)
                        lineTo(cx + starR * 0.28f, cy - starR * 0.28f)
                        lineTo(cx + starR, cy)
                        lineTo(cx + starR * 0.28f, cy + starR * 0.28f)
                        lineTo(cx, cy + starR)
                        lineTo(cx - starR * 0.28f, cy + starR * 0.28f)
                        lineTo(cx - starR, cy)
                        lineTo(cx - starR * 0.28f, cy - starR * 0.28f)
                        close()
                    }
                    drawPath(starPath, color = starColor)
                }

                if (shouldAnimate) {
                    val radA = phaseA * twoPi
                    val radB = ((phaseA * 2f) % 1f) * twoPi

                    when (voiceWaveId) {
                        "aqua_ring" -> {
                            // Dual expanding aqua ripple rings + floating aqua bubble particles
                            val r1 = phaseA
                            val r2 = (phaseA + 0.5f) % 1f
                            drawCircle(
                                color = waveColor.copy(alpha = (1f - r1) * 0.72f),
                                radius = innerR + maxBarLen * (0.2f + r1 * 1.15f),
                                center = center,
                                style = Stroke(width = 2.0.dp.toPx())
                            )
                            drawCircle(
                                color = secondaryColor.copy(alpha = (1f - r2) * 0.65f),
                                radius = innerR + maxBarLen * (0.2f + r2 * 1.15f),
                                center = center,
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                            drawCircle(
                                color = waveColor.copy(alpha = 0.50f + 0.30f * pulseNorm),
                                radius = innerR,
                                center = center,
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                            for (p in 0 until 8) {
                                val life = (phaseA + p * 0.125f) % 1f
                                val ang = (p * 0.785398f) + kotlin.math.sin((radA + p).toDouble()).toFloat() * 0.24f
                                val dist = innerR + maxBarLen * (0.25f + life * 1.25f)
                                val px = center.x + kotlin.math.cos(ang.toDouble()).toFloat() * dist
                                val py = center.y + kotlin.math.sin(ang.toDouble()).toFloat() * dist
                                val pAlpha = (1f - life).coerceIn(0f, 1f) * 0.90f
                                val pR = (1.6f + (1f - life) * 1.6f).dp.toPx() * (if (size <= 36.dp) 0.72f else 1f)
                                drawCircle(
                                    color = if (p % 2 == 0) secondaryColor.copy(alpha = pAlpha) else Color.White.copy(alpha = pAlpha),
                                    radius = pR,
                                    center = Offset(px, py)
                                )
                            }
                        }

                        "amber_flame", "sunset_crimson" -> {
                            // Fiery radial bars + rising flame ember particles
                            drawCircle(
                                color = waveColor.copy(alpha = 0.40f + 0.35f * pulseNorm),
                                radius = innerR,
                                center = center,
                                style = Stroke(width = 1.8.dp.toPx())
                            )
                            for (i in 0 until barCount) {
                                val theta = (i.toFloat() / barCount) * twoPi
                                val w1 = kotlin.math.sin((theta * 4f + radA).toDouble()).toFloat()
                                val w2 = kotlin.math.cos((theta * 7f - radB).toDouble()).toFloat()
                                val amp = ((w1 * 0.55f + w2 * 0.45f) + 1f) * 0.5f
                                val len = maxBarLen * (0.22f + 0.85f * amp)
                                val c = kotlin.math.cos(theta.toDouble()).toFloat()
                                val s = kotlin.math.sin(theta.toDouble()).toFloat()
                                drawLine(
                                    color = if (i % 2 == 0) waveColor.copy(alpha = 0.75f + 0.25f * amp) else secondaryColor.copy(alpha = 0.82f),
                                    start = Offset(center.x + c * innerR, center.y + s * innerR),
                                    end = Offset(center.x + c * (innerR + len), center.y + s * (innerR + len)),
                                    strokeWidth = barStroke,
                                    cap = StrokeCap.Round
                                )
                            }
                            for (p in 0 until 8) {
                                val life = (phaseA + p * 0.125f) % 1f
                                val spreadAngle = -1.5708f + ((p - 3.5f) * 0.48f)
                                val driftX = kotlin.math.sin((radA * 2f + p).toDouble()).toFloat() * maxBarLen * 0.32f
                                val px = center.x + kotlin.math.cos(spreadAngle.toDouble()).toFloat() * (innerR * 0.85f) + driftX
                                val py = center.y + kotlin.math.sin(spreadAngle.toDouble()).toFloat() * (innerR * 0.75f) - life * maxBarLen * 1.65f
                                val pAlpha = (1f - life).coerceIn(0f, 1f)
                                val pR = (2.1f * (1f - life * 0.45f)).dp.toPx() * (if (size <= 36.dp) 0.75f else 1f)
                                drawCircle(
                                    color = if (p % 2 == 0) secondaryColor.copy(alpha = pAlpha) else waveColor.copy(alpha = pAlpha),
                                    radius = pR,
                                    center = Offset(px, py)
                                )
                            }
                        }

                        "cosmic_star", "gold_halo", "gold_crown_halo" -> {
                            // Orbiting arcs + twinkling 4-point star particles
                            val sweepDeg = 135f
                            val startDeg = phaseA * 360f
                            drawCircle(
                                color = waveColor.copy(alpha = 0.25f + 0.30f * pulseNorm),
                                radius = innerR,
                                center = center,
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                            drawArc(
                                color = waveColor.copy(alpha = 0.88f),
                                startAngle = startDeg,
                                sweepAngle = sweepDeg,
                                useCenter = false,
                                topLeft = Offset(center.x - innerR * 1.08f, center.y - innerR * 1.08f),
                                size = Size(innerR * 2.16f, innerR * 2.16f),
                                style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = secondaryColor.copy(alpha = 0.78f),
                                startAngle = startDeg + 180f,
                                sweepAngle = sweepDeg * 0.75f,
                                useCenter = false,
                                topLeft = Offset(center.x - innerR * 1.18f, center.y - innerR * 1.18f),
                                size = Size(innerR * 2.36f, innerR * 2.36f),
                                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                            )
                            val halfBars = barCount / 2
                            for (i in 0 until halfBars) {
                                val theta = (i.toFloat() / halfBars) * twoPi + radA * 0.4f
                                val amp = (kotlin.math.sin((theta * 3f + radB).toDouble()).toFloat() + 1f) * 0.5f
                                val len = maxBarLen * (0.20f + 0.65f * amp)
                                val c = kotlin.math.cos(theta.toDouble()).toFloat()
                                val s = kotlin.math.sin(theta.toDouble()).toFloat()
                                drawLine(
                                    color = waveColor.copy(alpha = 0.55f + 0.40f * amp),
                                    start = Offset(center.x + c * innerR, center.y + s * innerR),
                                    end = Offset(center.x + c * (innerR + len), center.y + s * (innerR + len)),
                                    strokeWidth = barStroke * 0.9f,
                                    cap = StrokeCap.Round
                                )
                            }
                            for (p in 0 until 7) {
                                val orbitAngle = (p.toFloat() / 7f) * twoPi + radA * (if (p % 2 == 0) 1f else -0.6f)
                                val twinkle = ((kotlin.math.sin((radB + p * 1.3f).toDouble()).toFloat() + 1f) * 0.5f)
                                val orbitR = innerR + maxBarLen * (0.55f + 0.55f * ((p % 3) / 2f))
                                val px = center.x + kotlin.math.cos(orbitAngle.toDouble()).toFloat() * orbitR
                                val py = center.y + kotlin.math.sin(orbitAngle.toDouble()).toFloat() * orbitR
                                val starR = (2.4f + twinkle * 2.2f).dp.toPx() * (if (size <= 36.dp) 0.68f else 1f)
                                drawFourPointStar(
                                    cx = px,
                                    cy = py,
                                    starR = starR,
                                    starColor = if (p % 2 == 0) Color.White.copy(alpha = 0.45f + 0.55f * twinkle)
                                    else secondaryColor.copy(alpha = 0.45f + 0.55f * twinkle)
                                )
                            }
                        }

                        "pink_neon", "ruby_velvet" -> {
                            // Neon pulse rings + outward floating sparkle/heart glints
                            val ringExpand = phaseA
                            drawCircle(
                                color = waveColor.copy(alpha = (1f - ringExpand) * 0.72f),
                                radius = innerR + maxBarLen * (0.15f + ringExpand * 1.1f),
                                center = center,
                                style = Stroke(width = 2.0.dp.toPx())
                            )
                            drawCircle(
                                color = secondaryColor.copy(alpha = 0.48f + 0.40f * pulseNorm),
                                radius = innerR,
                                center = center,
                                style = Stroke(width = 1.8.dp.toPx())
                            )
                            for (i in 0 until barCount) {
                                val theta = (i.toFloat() / barCount) * twoPi
                                val w1 = kotlin.math.sin((theta * 3f - radA).toDouble()).toFloat()
                                val w2 = kotlin.math.cos((theta * 5f + radB).toDouble()).toFloat()
                                val amp = ((w1 * 0.5f + w2 * 0.5f) + 1f) * 0.5f
                                val len = maxBarLen * (0.18f + 0.72f * amp)
                                val c = kotlin.math.cos(theta.toDouble()).toFloat()
                                val s = kotlin.math.sin(theta.toDouble()).toFloat()
                                drawLine(
                                    color = if (i % 2 == 0) waveColor.copy(alpha = 0.78f) else secondaryColor.copy(alpha = 0.85f),
                                    start = Offset(center.x + c * innerR, center.y + s * innerR),
                                    end = Offset(center.x + c * (innerR + len), center.y + s * (innerR + len)),
                                    strokeWidth = barStroke,
                                    cap = StrokeCap.Round
                                )
                            }
                            for (p in 0 until 6) {
                                val life = (phaseA + p * 0.166f) % 1f
                                val ang = (p.toFloat() / 6f) * twoPi + 0.35f
                                val dist = innerR + maxBarLen * (0.35f + life * 1.15f)
                                val px = center.x + kotlin.math.cos(ang.toDouble()).toFloat() * dist
                                val py = center.y + kotlin.math.sin(ang.toDouble()).toFloat() * dist
                                val pAlpha = (1f - life).coerceIn(0f, 1f)
                                val dotR = (2.1f * (1f - life * 0.35f)).dp.toPx() * (if (size <= 36.dp) 0.70f else 1f)
                                drawCircle(
                                    color = secondaryColor.copy(alpha = pAlpha),
                                    radius = dotR,
                                    center = Offset(px, py)
                                )
                            }
                        }

                        else -> {
                            // sky_equalizer, violet_pulse, default: reactive spectrum equalizer + orbiting motes
                            drawCircle(
                                color = waveColor.copy(alpha = 0.32f + pulseNorm * 0.35f),
                                radius = innerR,
                                center = center,
                                style = Stroke(width = 1.5.dp.toPx())
                            )
                            drawCircle(
                                color = secondaryColor.copy(alpha = 0.18f * pulseNorm),
                                radius = innerR + maxBarLen * 0.78f,
                                center = center,
                                style = Stroke(width = 2.4.dp.toPx())
                            )
                            for (i in 0 until barCount) {
                                val theta = (i.toFloat() / barCount) * twoPi
                                val w1 = kotlin.math.sin((theta * 3f + radA).toDouble()).toFloat()
                                val w2 = kotlin.math.cos((theta * 6f - radB).toDouble()).toFloat()
                                val w3 = kotlin.math.sin((theta * 2f - radA * 1.5f).toDouble()).toFloat()
                                val normAmp = ((w1 * 0.45f + w2 * 0.35f + w3 * 0.20f) + 1f) * 0.5f
                                val barLen = maxBarLen * (0.20f + 0.82f * normAmp.coerceIn(0f, 1f))
                                val cosT = kotlin.math.cos(theta.toDouble()).toFloat()
                                val sinT = kotlin.math.sin(theta.toDouble()).toFloat()
                                val startPt = Offset(center.x + cosT * innerR, center.y + sinT * innerR)
                                val endPt = Offset(
                                    center.x + cosT * (innerR + barLen),
                                    center.y + sinT * (innerR + barLen)
                                )
                                val barColor = if (i % 2 == 0) {
                                    waveColor.copy(alpha = 0.68f + 0.32f * normAmp)
                                } else {
                                    secondaryColor.copy(alpha = 0.62f + 0.38f * normAmp)
                                }
                                drawLine(
                                    color = barColor,
                                    start = startPt,
                                    end = endPt,
                                    strokeWidth = barStroke,
                                    cap = StrokeCap.Round
                                )
                            }
                            if (voiceWaveId == "violet_pulse" || voiceWaveId == "sky_equalizer") {
                                for (p in 0 until 6) {
                                    val ang = (p.toFloat() / 6f) * twoPi + radA
                                    val dist = innerR + maxBarLen * (0.75f + 0.35f * pulseNorm)
                                    val px = center.x + kotlin.math.cos(ang.toDouble()).toFloat() * dist
                                    val py = center.y + kotlin.math.sin(ang.toDouble()).toFloat() * dist
                                    drawCircle(
                                        color = secondaryColor.copy(alpha = 0.55f + 0.40f * pulseNorm),
                                        radius = (1.6f).dp.toPx() * (if (size <= 36.dp) 0.72f else 1f),
                                        center = Offset(px, py)
                                    )
                                }
                            }
                        }
                    }
                } else if (voiceWaveId != "none") {
                    // Clean zero-cost static ring & accent particles when idle / unselected preset
                    drawCircle(
                        color = waveColor.copy(alpha = if (isSpeaking) 0.65f else 0.38f),
                        radius = innerR * 1.03f,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    if (!animated && size >= 34.dp) {
                        val accentSpots = 4
                        val spotR = innerR + maxBarLen * 0.45f
                        for (p in 0 until accentSpots) {
                            val ang = (p.toFloat() / accentSpots) * twoPi + 0.4f
                            val px = center.x + kotlin.math.cos(ang.toDouble()).toFloat() * spotR
                            val py = center.y + kotlin.math.sin(ang.toDouble()).toFloat() * spotR
                            if (voiceWaveId in setOf("cosmic_star", "gold_halo", "gold_crown_halo")) {
                                drawFourPointStar(px, py, 2.2.dp.toPx(), secondaryColor.copy(alpha = 0.75f))
                            } else {
                                drawCircle(
                                    color = secondaryColor.copy(alpha = 0.70f),
                                    radius = 1.6.dp.toPx(),
                                    center = Offset(px, py)
                                )
                            }
                        }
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
    Canvas(
        modifier = modifier.graphicsLayer {
            compositingStrategy = CompositingStrategy.Offscreen
        }
    ) {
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
        // Soft frosted body
        drawPath(
            path = heartPath,
            brush = Brush.verticalGradient(
                listOf(
                    tint.copy(alpha = 0.36f),
                    tint.copy(alpha = 0.22f)
                )
            )
        )
        // Subtle crisp rim
        drawPath(
            path = heartPath,
            color = tint.copy(alpha = 0.22f),
            style = Stroke(width = (w * 0.03f).coerceAtLeast(1.dp.toPx()), join = StrokeJoin.Round)
        )
        // Cutout "+" in the center
        val plusStroke = (w * 0.075f).coerceAtLeast(1.6.dp.toPx())
        val cy = h * 0.46f
        val arm = w * 0.16f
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
        // Faint translucent "+" shimmer so it stays readable over bright themes too
        drawLine(
            color = tint.copy(alpha = 0.32f),
            start = Offset(w * 0.50f - arm, cy),
            end = Offset(w * 0.50f + arm, cy),
            strokeWidth = plusStroke * 0.72f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint.copy(alpha = 0.32f),
            start = Offset(w * 0.50f, cy - arm),
            end = Offset(w * 0.50f, cy + arm),
            strokeWidth = plusStroke * 0.72f,
            cap = StrokeCap.Round
        )
    }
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
    Canvas(
        modifier = modifier.graphicsLayer {
            compositingStrategy = CompositingStrategy.Offscreen
        }
    ) {
        val w = size.width
        val h = size.height
        val radius = minOf(w, h) * 0.41f
        val center = Offset(w * 0.5f, h * 0.5f)
        drawCircle(
            brush = Brush.verticalGradient(
                listOf(tint.copy(alpha = 0.30f), tint.copy(alpha = 0.18f))
            ),
            radius = radius,
            center = center
        )
        drawCircle(
            color = tint.copy(alpha = 0.55f),
            radius = radius,
            center = center,
            style = Stroke(width = (w * 0.052f).coerceAtLeast(1.3.dp.toPx()))
        )
        val plusStroke = (w * 0.072f).coerceAtLeast(1.6.dp.toPx())
        val arm = w * 0.16f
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
            color = tint.copy(alpha = 0.68f),
            start = Offset(center.x - arm, center.y),
            end = Offset(center.x + arm, center.y),
            strokeWidth = plusStroke * 0.75f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint.copy(alpha = 0.68f),
            start = Offset(center.x, center.y - arm),
            end = Offset(center.x, center.y + arm),
            strokeWidth = plusStroke * 0.75f,
            cap = StrokeCap.Round
        )
    }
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
