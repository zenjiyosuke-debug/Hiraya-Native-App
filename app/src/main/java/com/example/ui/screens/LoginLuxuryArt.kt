package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CinzelFamily
import com.example.ui.theme.HirayaCrimson
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal val LuxuryBlack = Color(0xFF030304)
internal val LuxuryGlassFillTop = Color(0xD40C0905)
internal val LuxuryGlassFillBottom = Color(0xC8050402)
internal val LuxuryInputFill = Color(0x9E070604)
internal val LuxuryGoldHighlight = Color(0xFFFFF4C8)
internal val LuxuryGoldBright = Color(0xFFF2C867)
internal val LuxuryGoldMid = Color(0xFFD69F3D)
internal val LuxuryGoldDeep = Color(0xFF8C621E)
internal val LuxuryGoldMuted = Color(0xFFB58937)
internal val LuxuryTextLight = Color(0xFFF5F2EA)
internal val LuxuryTextSubtitle = Color(0xFFD4CFC5)
internal val LuxuryTextPlaceholder = Color(0xFF8C877D)

/**
 * Full-screen deep-black luxury backdrop with subtle charcoal ambient depth,
 * flowing metallic-gold silk ribbons along outer edges & corners, and minimal gold bokeh.
 */
private data class CachedSilkRibbonBand(
    val topEdge: Path,
    val bottomEdge: Path,
    val topFillBrush: Brush,
    val bottomFillBrush: Brush,
    val topRimBrush: Brush,
    val bottomRimBrush: Brush
)

private data class CachedBokehParticle(
    val center: Offset,
    val glowRadius: Float,
    val coreRadius: Float,
    val glowBrush: Brush
)

private val LuxuryBokehSpecs = listOf(
    Triple(0.08f, 0.22f, 2.0f),
    Triple(0.24f, 0.14f, 1.4f),
    Triple(0.79f, 0.09f, 1.7f),
    Triple(0.92f, 0.24f, 1.8f),
    Triple(0.06f, 0.36f, 1.4f),
    Triple(0.94f, 0.44f, 1.6f),
    Triple(0.07f, 0.77f, 1.6f),
    Triple(0.92f, 0.80f, 1.8f),
    Triple(0.38f, 0.94f, 1.5f),
    Triple(0.76f, 0.92f, 2.0f),
    Triple(0.58f, 0.90f, 1.4f)
)

private val LuxuryAmbientVerticalBrush = Brush.verticalGradient(
    0.0f to Color(0xFF0A0805),
    0.28f to Color(0xFF060503),
    0.72f to Color(0xFF040302),
    1.0f to Color(0xFF090704)
)

private val LuxuryUpperGlowColors = listOf(
    LuxuryGoldBright.copy(alpha = 0.14f),
    LuxuryGoldMid.copy(alpha = 0.05f),
    Color.Transparent
)

private val LuxuryPanelGlowColors = listOf(
    LuxuryGoldMid.copy(alpha = 0.08f),
    Color.Transparent
)

private val LuxuryBokehGlowColors = listOf(
    LuxuryGoldHighlight.copy(alpha = 0.50f),
    LuxuryGoldBright.copy(alpha = 0.12f),
    Color.Transparent
)

private val LuxuryBokehCoreColor = LuxuryGoldHighlight.copy(alpha = 0.72f)

private fun buildSilkRibbonBand(
    topEdge: Path,
    bottomEdge: Path,
    fillAlpha: Float,
    rimAlpha: Float,
    w: Float
): CachedSilkRibbonBand {
    val startX = -w * 0.05f
    val endX = w * 1.05f
    return CachedSilkRibbonBand(
        topEdge = topEdge,
        bottomEdge = bottomEdge,
        topFillBrush = Brush.horizontalGradient(
            listOf(
                Color.Transparent,
                LuxuryGoldMid.copy(alpha = fillAlpha),
                LuxuryGoldBright.copy(alpha = fillAlpha * 1.1f),
                Color.Transparent
            ),
            startX = startX,
            endX = endX
        ),
        bottomFillBrush = Brush.horizontalGradient(
            listOf(
                Color.Transparent,
                LuxuryGoldDeep.copy(alpha = fillAlpha * 0.9f),
                LuxuryGoldMid.copy(alpha = fillAlpha),
                Color.Transparent
            ),
            startX = startX,
            endX = endX
        ),
        topRimBrush = Brush.horizontalGradient(
            listOf(
                Color.Transparent,
                LuxuryGoldHighlight.copy(alpha = rimAlpha),
                LuxuryGoldBright.copy(alpha = rimAlpha * 0.7f),
                Color.Transparent
            ),
            startX = startX,
            endX = endX
        ),
        bottomRimBrush = Brush.horizontalGradient(
            listOf(
                Color.Transparent,
                LuxuryGoldBright.copy(alpha = rimAlpha * 0.65f),
                LuxuryGoldMid.copy(alpha = rimAlpha * 0.45f),
                Color.Transparent
            ),
            startX = startX,
            endX = endX
        )
    )
}

@Composable
internal fun LoginLuxuryBackground() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LuxuryBlack)
            .drawWithCache {
                val w = size.width
                val h = size.height

                val upperCenter = Offset(w * 0.50f, h * 0.135f)
                val upperRadius = (w * 0.56f).coerceAtLeast(1f)
                val upperGlowBrush = Brush.radialGradient(
                    colors = LuxuryUpperGlowColors,
                    center = upperCenter,
                    radius = upperRadius
                )

                val panelCenter = Offset(w * 0.50f, h * 0.58f)
                val panelRadius = (w * 0.72f).coerceAtLeast(1f)
                val panelGlowBrush = Brush.radialGradient(
                    colors = LuxuryPanelGlowColors,
                    center = panelCenter,
                    radius = panelRadius
                )

                val topFillStroke = Stroke(width = 24.dp.toPx(), cap = StrokeCap.Round)
                val bottomFillStroke = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                val topRimStroke = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round)
                val bottomRimStroke = Stroke(width = 0.9.dp.toPx(), cap = StrokeCap.Round)

                val ribbons = listOf(
                    // Top-left sweeping golden silk ribbon
                    buildSilkRibbonBand(
                        topEdge = Path().apply {
                            moveTo(-w * 0.08f, h * 0.24f)
                            cubicTo(w * 0.14f, h * 0.16f, w * 0.24f, h * 0.06f, w * 0.42f, -h * 0.02f)
                        },
                        bottomEdge = Path().apply {
                            moveTo(-w * 0.08f, h * 0.285f)
                            cubicTo(w * 0.12f, h * 0.19f, w * 0.26f, h * 0.085f, w * 0.48f, -h * 0.02f)
                        },
                        fillAlpha = 0.18f,
                        rimAlpha = 0.76f,
                        w = w
                    ),
                    // Upper-left secondary silk sheen
                    buildSilkRibbonBand(
                        topEdge = Path().apply {
                            moveTo(-w * 0.05f, h * 0.16f)
                            cubicTo(w * 0.09f, h * 0.13f, w * 0.22f, h * 0.05f, w * 0.30f, -h * 0.01f)
                        },
                        bottomEdge = Path().apply {
                            moveTo(-w * 0.05f, h * 0.19f)
                            cubicTo(w * 0.11f, h * 0.155f, w * 0.25f, h * 0.07f, w * 0.34f, -h * 0.01f)
                        },
                        fillAlpha = 0.11f,
                        rimAlpha = 0.40f,
                        w = w
                    ),
                    // Top-right flowing ribbon curve
                    buildSilkRibbonBand(
                        topEdge = Path().apply {
                            moveTo(w * 0.68f, -h * 0.02f)
                            cubicTo(w * 0.80f, h * 0.07f, w * 0.90f, h * 0.12f, w * 1.08f, h * 0.10f)
                        },
                        bottomEdge = Path().apply {
                            moveTo(w * 0.62f, -h * 0.02f)
                            cubicTo(w * 0.76f, h * 0.095f, w * 0.90f, h * 0.155f, w * 1.08f, h * 0.145f)
                        },
                        fillAlpha = 0.12f,
                        rimAlpha = 0.44f,
                        w = w
                    ),
                    // Right edge sweeping silk wave
                    buildSilkRibbonBand(
                        topEdge = Path().apply {
                            moveTo(w * 0.74f, h * 0.31f)
                            cubicTo(w * 0.86f, h * 0.23f, w * 0.96f, h * 0.24f, w * 1.08f, h * 0.29f)
                        },
                        bottomEdge = Path().apply {
                            moveTo(w * 0.78f, h * 0.335f)
                            cubicTo(w * 0.90f, h * 0.28f, w * 0.98f, h * 0.30f, w * 1.08f, h * 0.36f)
                        },
                        fillAlpha = 0.18f,
                        rimAlpha = 0.66f,
                        w = w
                    ),
                    // Mid-left soft outer silk fold
                    buildSilkRibbonBand(
                        topEdge = Path().apply {
                            moveTo(-w * 0.06f, h * 0.41f)
                            cubicTo(w * 0.04f, h * 0.48f, w * 0.08f, h * 0.56f, -w * 0.04f, h * 0.66f)
                        },
                        bottomEdge = Path().apply {
                            moveTo(-w * 0.06f, h * 0.45f)
                            cubicTo(w * 0.06f, h * 0.51f, w * 0.10f, h * 0.60f, -w * 0.04f, h * 0.72f)
                        },
                        fillAlpha = 0.14f,
                        rimAlpha = 0.54f,
                        w = w
                    ),
                    // Mid-right soft outer silk fold
                    buildSilkRibbonBand(
                        topEdge = Path().apply {
                            moveTo(w * 1.06f, h * 0.54f)
                            cubicTo(w * 0.94f, h * 0.60f, w * 0.92f, h * 0.68f, w * 1.06f, h * 0.74f)
                        },
                        bottomEdge = Path().apply {
                            moveTo(w * 1.06f, h * 0.58f)
                            cubicTo(w * 0.96f, h * 0.64f, w * 0.94f, h * 0.72f, w * 1.06f, h * 0.79f)
                        },
                        fillAlpha = 0.13f,
                        rimAlpha = 0.48f,
                        w = w
                    ),
                    // Bottom sweeping layered silk ribbons
                    buildSilkRibbonBand(
                        topEdge = Path().apply {
                            moveTo(-w * 0.08f, h * 0.855f)
                            cubicTo(w * 0.28f, h * 0.96f, w * 0.64f, h * 0.91f, w * 1.08f, h * 0.835f)
                        },
                        bottomEdge = Path().apply {
                            moveTo(-w * 0.08f, h * 0.905f)
                            cubicTo(w * 0.28f, h * 1.01f, w * 0.66f, h * 0.955f, w * 1.08f, h * 0.885f)
                        },
                        fillAlpha = 0.20f,
                        rimAlpha = 0.74f,
                        w = w
                    ),
                    buildSilkRibbonBand(
                        topEdge = Path().apply {
                            moveTo(-w * 0.06f, h * 0.94f)
                            cubicTo(w * 0.26f, h * 0.885f, w * 0.68f, h * 0.94f, w * 1.08f, h * 0.99f)
                        },
                        bottomEdge = Path().apply {
                            moveTo(-w * 0.06f, h * 0.995f)
                            cubicTo(w * 0.26f, h * 0.935f, w * 0.68f, h * 0.985f, w * 1.08f, h * 1.04f)
                        },
                        fillAlpha = 0.17f,
                        rimAlpha = 0.62f,
                        w = w
                    )
                )

                val bokeh = LuxuryBokehSpecs.map { (px, py, radiusDp) ->
                    val center = Offset(w * px, h * py)
                    val r = radiusDp.dp.toPx()
                    val glowR = (r * 4.0f).coerceAtLeast(1f)
                    CachedBokehParticle(
                        center = center,
                        glowRadius = glowR,
                        coreRadius = r * 0.60f,
                        glowBrush = Brush.radialGradient(
                            colors = LuxuryBokehGlowColors,
                            center = center,
                            radius = glowR
                        )
                    )
                }

                onDrawBehind {
                    drawRect(brush = LuxuryAmbientVerticalBrush)
                    drawCircle(brush = upperGlowBrush, radius = upperRadius, center = upperCenter)
                    drawCircle(brush = panelGlowBrush, radius = panelRadius, center = panelCenter)

                    for (i in ribbons.indices) {
                        val band = ribbons[i]
                        drawPath(path = band.topEdge, brush = band.topFillBrush, style = topFillStroke)
                        drawPath(path = band.bottomEdge, brush = band.bottomFillBrush, style = bottomFillStroke)
                        drawPath(path = band.topEdge, brush = band.topRimBrush, style = topRimStroke)
                        drawPath(path = band.bottomEdge, brush = band.bottomRimBrush, style = bottomRimStroke)
                    }

                    for (i in bokeh.indices) {
                        val p = bokeh[i]
                        drawCircle(brush = p.glowBrush, radius = p.glowRadius, center = p.center)
                        drawCircle(color = LuxuryBokehCoreColor, radius = p.coreRadius, center = p.center)
                    }
                }
            }
    )
}

/**
 * Upright uppercase luxury serif HIRAYA wordmark with metallic gold gradient.
 */
@Composable
internal fun LuxuryGoldWordmark(
    text: String = "HIRAYA",
    fontSizeSp: Float = 40f
) {
    Text(
        text = text,
        style = TextStyle(
            fontFamily = CinzelFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSizeSp.sp,
            letterSpacing = 3.8.sp,
            brush = Brush.verticalGradient(
                0.0f to LuxuryGoldHighlight,
                0.42f to LuxuryGoldBright,
                0.78f to LuxuryGoldMid,
                1.0f to Color(0xFFA7711F)
            )
        ),
        textAlign = TextAlign.Center,
        maxLines = 1
    )
}

/**
 * Thin decorative gold horizontal divider with a centered 4-point diamond ornament.
 */
@Composable
internal fun LuxuryDiamondDivider(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(0.76f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, LuxuryGoldBright.copy(alpha = 0.85f))
                    )
                )
        )
        Spacer(Modifier.width(8.dp))
        Canvas(modifier = Modifier.size(16.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outer = size.minDimension * 0.48f
            val inner = outer * 0.28f
            val star = Path().apply {
                for (i in 0 until 8) {
                    val r = if (i % 2 == 0) outer else inner
                    val rad = (i * 45.0 - 90.0) * PI / 180.0
                    val x = cx + (r * cos(rad)).toFloat()
                    val y = cy + (r * sin(rad)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(LuxuryGoldHighlight.copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = outer * 1.4f
                ),
                radius = outer * 1.4f,
                center = Offset(cx, cy)
            )
            drawPath(
                path = star,
                brush = Brush.verticalGradient(listOf(LuxuryGoldHighlight, LuxuryGoldBright, LuxuryGoldMid))
            )
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(LuxuryGoldBright.copy(alpha = 0.85f), Color.Transparent)
                    )
                )
        )
    }
}

/**
 * Clean thin horizontal metallic-gold line divider without crown icons.
 */
@Composable
internal fun LuxuryCleanGoldDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth(0.72f)
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        LuxuryGoldBright.copy(alpha = 0.72f),
                        Color.Transparent
                    )
                )
            )
    )
}

/**
 * Centered dark glassmorphism auth container with thin metallic-gold border and soft golden glow.
 */
@Composable
internal fun LuxuryGlassAuthCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardShape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val cornerPx = 24.dp.toPx()
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            LuxuryGoldBright.copy(alpha = 0.14f),
                            LuxuryGoldMid.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.maxDimension * 0.65f
                    ),
                    cornerRadius = CornerRadius(cornerPx, cornerPx)
                )
            }
            .clip(cardShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(LuxuryGlassFillTop, LuxuryGlassFillBottom)
                ),
                shape = cardShape
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        LuxuryGoldHighlight.copy(alpha = 0.78f),
                        LuxuryGoldBright.copy(alpha = 0.65f),
                        LuxuryGoldDeep.copy(alpha = 0.70f),
                        LuxuryGoldBright.copy(alpha = 0.78f)
                    )
                ),
                shape = cardShape
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
    }
}

/**
 * Metallic gold gradient pill button with black bold text and subtle outer glow.
 */
@Composable
internal fun LuxuryGoldPillButton(
    text: String,
    loading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillShape = RoundedCornerShape(999.dp)
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = pillShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .heightIn(min = 52.dp)
            .drawBehind {
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            LuxuryGoldBright.copy(alpha = 0.28f),
                            Color.Transparent
                        ),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.width * 0.62f
                    ),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .background(
                    brush = Brush.verticalGradient(
                        0.0f to LuxuryGoldHighlight,
                        0.32f to LuxuryGoldBright,
                        0.72f to LuxuryGoldMid,
                        1.0f to Color(0xFFC28A28)
                    ),
                    shape = pillShape
                )
                .border(
                    width = 1.dp,
                    color = LuxuryGoldHighlight.copy(alpha = 0.80f),
                    shape = pillShape
                )
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = LuxuryBlack
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = LuxuryBlack,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                )
            }
        }
    }
}

@Composable
internal fun hirayaLuxuryAuthFieldColors(): TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = LuxuryGoldBright,
        unfocusedBorderColor = LuxuryGoldMuted.copy(alpha = 0.78f),
        errorBorderColor = HirayaCrimson,
        focusedContainerColor = LuxuryInputFill,
        unfocusedContainerColor = LuxuryInputFill,
        errorContainerColor = LuxuryInputFill,
        focusedTextColor = LuxuryTextLight,
        unfocusedTextColor = LuxuryTextLight,
        disabledTextColor = LuxuryTextSubtitle,
        focusedPlaceholderColor = LuxuryTextPlaceholder,
        unfocusedPlaceholderColor = LuxuryTextPlaceholder,
        cursorColor = LuxuryGoldBright
    )
