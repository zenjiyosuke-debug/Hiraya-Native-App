package com.example.ui.components

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.ViewGroup
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.model.LiveSeatReaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer

data class SeatAnimatedEmojiPreset(
    val id: String,
    val label: String,
    @DrawableRes val drawableRes: Int,
    val fallbackEmoji: String = "😊"
)

val SEAT_ANIMATED_EMOJIS: List<SeatAnimatedEmojiPreset> = listOf(
    SeatAnimatedEmojiPreset(
        id = "squinting_tongue",
        label = "Bleeh",
        drawableRes = R.drawable.emoji_squinting_tongue,
        fallbackEmoji = "😝"
    ),
    SeatAnimatedEmojiPreset(
        id = "joy",
        label = "Haha",
        drawableRes = R.drawable.emoji_joy,
        fallbackEmoji = "😂"
    ),
    SeatAnimatedEmojiPreset(
        id = "partying_face",
        label = "Party",
        drawableRes = R.drawable.emoji_partying_face,
        fallbackEmoji = "🥳"
    ),
    SeatAnimatedEmojiPreset(
        id = "heart_face",
        label = "In Love",
        drawableRes = R.drawable.emoji_heart_face,
        fallbackEmoji = "🥰"
    ),
    SeatAnimatedEmojiPreset(
        id = "head_shake",
        label = "No Way",
        drawableRes = R.drawable.emoji_head_shake,
        fallbackEmoji = "😌"
    ),
    SeatAnimatedEmojiPreset(
        id = "grin",
        label = "Hehe",
        drawableRes = R.drawable.emoji_grin,
        fallbackEmoji = "😁"
    ),
    SeatAnimatedEmojiPreset(
        id = "loudly_crying",
        label = "Wahh",
        drawableRes = R.drawable.emoji_loudly_crying,
        fallbackEmoji = "😭"
    ),
    SeatAnimatedEmojiPreset(
        id = "holding_back_tears",
        label = "Aww",
        drawableRes = R.drawable.emoji_holding_back_tears,
        fallbackEmoji = "🥹"
    ),
    SeatAnimatedEmojiPreset(
        id = "triumph",
        label = "Hmph",
        drawableRes = R.drawable.emoji_triumph,
        fallbackEmoji = "😤"
    ),
    SeatAnimatedEmojiPreset(
        id = "rage",
        label = "Grrr",
        drawableRes = R.drawable.emoji_rage,
        fallbackEmoji = "😡"
    ),
    SeatAnimatedEmojiPreset(
        id = "yawn",
        label = "Sleepy",
        drawableRes = R.drawable.emoji_yawn,
        fallbackEmoji = "🥱"
    ),
    SeatAnimatedEmojiPreset(
        id = "giggle",
        label = "Teehee",
        drawableRes = R.drawable.emoji_giggle,
        fallbackEmoji = "🤭"
    ),
    SeatAnimatedEmojiPreset(
        id = "zipper_face",
        label = "Zipped",
        drawableRes = R.drawable.emoji_zipper_face,
        fallbackEmoji = "🤐"
    ),
    SeatAnimatedEmojiPreset(
        id = "raised_eyebrow",
        label = "Hmm?",
        drawableRes = R.drawable.emoji_raised_eyebrow,
        fallbackEmoji = "🤨"
    ),
    SeatAnimatedEmojiPreset(
        id = "peeking",
        label = "Peek",
        drawableRes = R.drawable.emoji_peeking,
        fallbackEmoji = "🫣"
    )
)

private val SEAT_EMOJI_BY_ID: Map<String, SeatAnimatedEmojiPreset> =
    SEAT_ANIMATED_EMOJIS.associateBy { it.id }

private val FALLBACK_GLYPH_BY_RES: Map<Int, String> =
    SEAT_ANIMATED_EMOJIS.associate { it.drawableRes to it.fallbackEmoji }

fun resolveSeatEmojiPreset(emojiId: String?): SeatAnimatedEmojiPreset? =
    if (emojiId.isNullOrBlank()) null else SEAT_EMOJI_BY_ID[emojiId]

private val STATIC_EMOJI_CACHE = android.util.LruCache<Int, ImageBitmap>(15)

private sealed interface DecodedEmojiState {
    data object Loading : DecodedEmojiState
    data class Ready(val drawable: Drawable) : DecodedEmojiState
    data object Failed : DecodedEmojiState
}

@Composable
fun AnimatedWebpEmoji(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    animated: Boolean = true
) {
    val fallbackGlyph = FALLBACK_GLYPH_BY_RES[resId] ?: "😊"
    if (!animated) {
        val context = LocalContext.current
        val cached = remember(resId) { STATIC_EMOJI_CACHE.get(resId) }
        val staticBitmap by produceState<ImageBitmap?>(initialValue = cached, resId) {
            if (value != null) return@produceState
            value = withContext(Dispatchers.IO) {
                STATIC_EMOJI_CACHE.get(resId) ?: runCatching {
                    val decoded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val source = runCatching {
                            ImageDecoder.createSource(context.resources, resId)
                        }.getOrElse {
                            val bytes = context.resources.openRawResource(resId).use { it.readBytes() }
                            ImageDecoder.createSource(ByteBuffer.wrap(bytes))
                        }
                        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                            if (info.size.width > 256 || info.size.height > 256) {
                                decoder.setTargetSampleSize(2)
                            }
                        }.asImageBitmap()
                    } else {
                        BitmapFactory.decodeResource(context.resources, resId)?.asImageBitmap()
                    }
                    if (decoded != null) {
                        STATIC_EMOJI_CACHE.put(resId, decoded)
                    }
                    decoded
                }.getOrNull()
            }
        }
        val bmp = staticBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = modifier
            )
        } else {
            FallbackEmojiGlyph(
                glyph = fallbackGlyph,
                contentDescription = contentDescription,
                modifier = modifier
            )
        }
        return
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val context = LocalContext.current
        val decodeState by produceState<DecodedEmojiState>(initialValue = DecodedEmojiState.Loading, resId) {
            val decoded = withContext(Dispatchers.IO) {
                runCatching {
                    val source = runCatching {
                        ImageDecoder.createSource(context.resources, resId)
                    }.getOrElse {
                        val bytes = context.resources.openRawResource(resId).use { it.readBytes() }
                        ImageDecoder.createSource(ByteBuffer.wrap(bytes))
                    }
                    ImageDecoder.decodeDrawable(source) { decoder, info, _ ->
                        if (info.size.width > 256 || info.size.height > 256) {
                            decoder.setTargetSampleSize(2)
                        }
                    }
                }.getOrNull()
            }
            value = if (decoded != null) {
                DecodedEmojiState.Ready(decoded)
            } else {
                DecodedEmojiState.Failed
            }
        }

        val readyDrawable = (decodeState as? DecodedEmojiState.Ready)?.drawable
        DisposableEffect(readyDrawable) {
            val anim = readyDrawable as? AnimatedImageDrawable
            anim?.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
            anim?.start()
            onDispose {
                anim?.stop()
            }
        }

        when (val state = decodeState) {
            is DecodedEmojiState.Ready -> {
                AndroidView(
                    factory = { ctx ->
                        ImageView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            scaleType = ImageView.ScaleType.FIT_CENTER
                            adjustViewBounds = true
                        }
                    },
                    update = { view ->
                        if (view.drawable !== state.drawable) {
                            view.setImageDrawable(state.drawable)
                        }
                        (state.drawable as? AnimatedImageDrawable)?.let { anim ->
                            if (!anim.isRunning) anim.start()
                        }
                    },
                    modifier = modifier.then(
                        if (!contentDescription.isNullOrBlank()) {
                            Modifier.semantics { this.contentDescription = contentDescription }
                        } else {
                            Modifier
                        }
                    )
                )
            }

            DecodedEmojiState.Loading -> {
                Box(
                    modifier = modifier.then(
                        if (!contentDescription.isNullOrBlank()) {
                            Modifier.semantics { this.contentDescription = contentDescription }
                        } else {
                            Modifier
                        }
                    )
                )
            }

            DecodedEmojiState.Failed -> {
                FallbackEmojiGlyph(
                    glyph = fallbackGlyph,
                    contentDescription = contentDescription,
                    modifier = modifier
                )
            }
        }
    } else {
        FallbackEmojiGlyph(
            glyph = fallbackGlyph,
            contentDescription = contentDescription,
            modifier = modifier
        )
    }
}

@Composable
private fun FallbackEmojiGlyph(
    glyph: String,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.then(
            if (!contentDescription.isNullOrBlank()) {
                Modifier.semantics { this.contentDescription = contentDescription }
            } else {
                Modifier
            }
        ),
        contentAlignment = Alignment.Center
    ) {
        val minDim = minOf(maxWidth.value, maxHeight.value)
        val sizeSp = if (minDim.isFinite() && minDim > 0f) {
            (minDim * 0.72f).coerceIn(14f, 64f).sp
        } else {
            24.sp
        }
        Text(
            text = glyph,
            fontSize = sizeSp
        )
    }
}

@Composable
fun SeatReactionBurstOverlay(
    reaction: LiveSeatReaction?,
    avatarSize: Dp,
    modifier: Modifier = Modifier
) {
    val preset = resolveSeatEmojiPreset(reaction?.emojiId)
    val emojiSize = (avatarSize * 1.35f).coerceAtLeast(50.dp)
    val popScale = remember { Animatable(0.55f) }

    LaunchedEffect(reaction?.uid, reaction?.nonce, reaction?.emojiId) {
        if (reaction != null && preset != null) {
            popScale.snapTo(0.45f)
            popScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    Box(
        modifier = modifier
            .wrapContentSize(unbounded = true)
            .zIndex(8f),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = reaction != null && preset != null,
            enter = fadeIn(tween(140)),
            exit = fadeOut(tween(220)) + scaleOut(targetScale = 0.72f, animationSpec = tween(220))
        ) {
            if (preset != null) {
                AnimatedWebpEmoji(
                    resId = preset.drawableRes,
                    contentDescription = "${reaction?.displayName.orEmpty()} reacted with ${preset.label}",
                    modifier = Modifier
                        .size(emojiSize)
                        .graphicsLayer {
                            scaleX = popScale.value
                            scaleY = popScale.value
                        }
                        .testTag("seat_emoji_reaction_${reaction?.seatIndex ?: -1}")
                )
            }
        }
    }
}
