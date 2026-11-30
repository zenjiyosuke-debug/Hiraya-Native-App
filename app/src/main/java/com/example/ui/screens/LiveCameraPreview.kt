package com.example.ui.screens

import android.view.ViewGroup
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.HirayaChampagneGold
import com.example.ui.theme.HirayaCyan
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaLiveCtaCyan
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaRose
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletSoft

data class BeautyFilterPreset(
    val id: String,
    val label: String,
    val overlayColor: Color,
    val accentHex: Color
)

val LIVE_BEAUTY_FILTERS = listOf(
    BeautyFilterPreset("none", "Normal", Color.Transparent, Color(0xFF94A3B8)),
    BeautyFilterPreset("glow", "Natural Glow", Color(0x1FFDE68A), Color(0xFFFDE047)),
    BeautyFilterPreset("rosy", "Korean Rosy", Color(0x22F472B6), Color(0xFFF472B6)),
    BeautyFilterPreset("violet", "Hiraya Violet", Color(0x22A855F7), Color(0xFFC084FC)),
    BeautyFilterPreset("warm", "Golden Sunset", Color(0x24FB923C), Color(0xFFF59E0B)),
    BeautyFilterPreset("cool", "Crystal Cool", Color(0x1E38BDF8), Color(0xFF38BDF8))
)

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

@Composable
fun LiveCameraPreviewSurface(
    useFrontCamera: Boolean,
    cameraEnabled: Boolean,
    hasCameraPermission: Boolean,
    filterId: String = "none",
    fillLightMode: String = "off",
    effectId: String = "none",
    onRequestCameraPermission: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    Box(modifier = modifier.background(Color(0xFF0E081D))) {
        if (cameraEnabled && hasCameraPermission) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        previewViewRef = this
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            DisposableEffect(previewViewRef, useFrontCamera, cameraEnabled, hasCameraPermission) {
                val view = previewViewRef
                if (view != null) {
                    val future = ProcessCameraProvider.getInstance(context)
                    future.addListener({
                        val provider = runCatching { future.get() }.getOrNull() ?: return@addListener
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = view.surfaceProvider
                        }
                        val selector = if (useFrontCamera) {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        } else {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        }
                        runCatching {
                            provider.unbindAll()
                            provider.bindToLifecycle(lifecycleOwner, selector, preview)
                        }
                    }, ContextCompat.getMainExecutor(context))
                }
                onDispose {
                    runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
                }
            }

            // Lightweight beauty filter tint overlay
            val preset = remember(filterId) { LIVE_BEAUTY_FILTERS.firstOrNull { it.id == filterId } }
            if (preset != null && preset.overlayColor != Color.Transparent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(preset.overlayColor)
                )
            }

            // Fill light perimeter glow
            if (fillLightMode != "off") {
                val fillColor = if (fillLightMode == "warm") Color(0x7AFDE047) else Color(0x88FFFFFF)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(14.dp, fillColor)
                        .background(fillColor.copy(alpha = 0.08f))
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
                val drift by infinite.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(2800, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "effect_drift"
                )
                Box(modifier = Modifier.fillMaxSize().padding(28.dp)) {
                    Text(
                        text = glyph,
                        fontSize = 18.sp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset(y = (drift * 14f).dp)
                    )
                    Text(
                        text = glyph,
                        fontSize = 22.sp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(y = ((1f - drift) * 16f).dp)
                    )
                    Text(
                        text = glyph,
                        fontSize = 16.sp,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset(y = ((0.5f - drift) * 14f).dp)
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
    content: @Composable BoxScope.() -> Unit
) {
    val waveColor = when (voiceWaveId) {
        "gold_halo", "gold_crown_halo" -> HirayaGold
        "aqua_ring" -> HirayaCyan
        "pink_neon" -> HirayaMagenta
        "none" -> if (isSpeaking) HirayaEmerald else Color.White.copy(alpha = 0.45f)
        else -> HirayaVioletSoft
    }

    val pulse = if (isSpeaking || voiceWaveId != "none") {
        val transition = rememberInfiniteTransition(label = "mic_wave")
        val anim by transition.animateFloat(
            initialValue = 1f,
            targetValue = if (isSpeaking) 1.18f else 1.07f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (isSpeaking) 750 else 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "wave_scale"
        )
        anim
    } else {
        1f
    }

    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                if (isSpeaking || voiceWaveId != "none") {
                    val baseR = this.size.minDimension / 2f
                    drawCircle(
                        color = waveColor.copy(alpha = if (isSpeaking) 0.48f else 0.25f),
                        radius = baseR * pulse,
                        style = Stroke(width = if (isSpeaking) 2.5.dp.toPx() else 1.5.dp.toPx())
                    )
                    if (isSpeaking) {
                        drawCircle(
                            color = waveColor.copy(alpha = 0.2f),
                            radius = baseR * (pulse + 0.09f),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }
            }
            .clip(CircleShape),
        contentAlignment = Alignment.Center,
        content = content
    )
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
fun MicDecorSlotIcon(
    decorId: String,
    isLocked: Boolean,
    size: Dp = 32.dp
) {
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (!isLocked && decorId == "sofa") {
            SofaSeatIcon(
                tint = HirayaVioletSoft,
                modifier = Modifier.size(size * 0.76f)
            )
        } else {
            val icon = when {
                isLocked -> Icons.Rounded.Lock
                decorId == "heart" -> Icons.Rounded.Favorite
                decorId == "crown" -> Icons.Rounded.WorkspacePremium
                else -> Icons.Rounded.Add
            }
            val tint = when {
                isLocked -> Color(0xFFFDA4AF)
                decorId == "heart" -> Color(0xFFF472B6)
                decorId == "crown" -> HirayaGold
                else -> Color.White.copy(alpha = 0.92f)
            }
            Icon(
                imageVector = icon,
                contentDescription = if (isLocked) "Locked seat" else "Open seat",
                tint = tint,
                modifier = Modifier.size(size * 0.72f)
            )
        }
    }
}
