package com.example.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Applies a hardware-accelerated Gaussian blur on Android 12+ (API 31+) only while [active] is
 * true, adding zero rendering cost when internet is fast and pages render continuously.
 */
fun Modifier.hirayaLoadingBlur(
    active: Boolean,
    radius: Dp = 18.dp
): Modifier = if (active && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    this.blur(radius = radius, edgeTreatment = BlurredEdgeTreatment.Rectangle)
} else {
    this
}

/**
 * Minimal translucent frosted veil shown ONLY when a real network load/stream is pending over an
 * unstable, offline, or slow connection. Fast & stable connections never display this overlay.
 */
@Composable
fun NetworkBlurredLoadingOverlay(
    visible: Boolean,
    label: String,
    modifier: Modifier = Modifier,
    coverImageUrlOrKey: String = "",
    scrimColors: List<Color> = listOf(
        Color(0xB8181426),
        Color(0xCC120F1D),
        Color(0xD60D0B16)
    ),
    showSpinner: Boolean = true,
    testTag: String = "network_blurred_loading_overlay"
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)),
        exit = fadeOut(animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)),
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(scrimColors))
                .testTag(testTag),
            contentAlignment = Alignment.Center
        ) {
            if (coverImageUrlOrKey.isNotBlank()) {
                HirayaImage(
                    urlOrKey = coverImageUrlOrKey,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.36f)
                        .hirayaLoadingBlur(active = true, radius = 26.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.24f))
                )
            }
            Surface(
                color = Color.Black.copy(alpha = 0.42f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.16f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showSpinner) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White.copy(alpha = 0.92f),
                            trackColor = Color.White.copy(alpha = 0.20f)
                        )
                    }
                    Text(
                        text = label,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.94f)
                    )
                }
            }
        }
    }
}
