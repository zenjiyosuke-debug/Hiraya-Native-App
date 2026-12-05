package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BeautyAdjustState
import com.example.ui.screens.BeautyFilterPreset
import com.example.ui.screens.ClickBouncePresetBox
import com.example.ui.screens.LIVE_BEAUTY_FILTERS
import com.example.ui.screens.resolveBeautyPreset
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaGoldLight
import com.example.ui.theme.HirayaInnerPanel
import com.example.ui.theme.HirayaLiveCtaCyan
import com.example.ui.theme.HirayaPink
import com.example.ui.theme.HirayaPinkDeep
import com.example.ui.theme.HirayaPinkSoft
import com.example.ui.theme.HirayaSurfaceElevated
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet

@Composable
fun BeautyFilterControlPanel(
    filterId: String,
    beautyAdjust: BeautyAdjustState,
    fillLightMode: String,
    onSelectPreset: (BeautyFilterPreset) -> Unit,
    onUpdateAdjust: (BeautyAdjustState) -> Unit,
    onSelectFillLight: (String) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Preset Filters & Beauty",
    showFillLight: Boolean = true,
    lightTheme: Boolean = false
) {
    val activePreset = remember(filterId) { resolveBeautyPreset(filterId) }
    val presetDefaults = remember(activePreset.id) { activePreset.defaultAdjustState() }
    val isModifiedFromPreset = beautyAdjust != presetDefaults
    var showAdjustDrawer by remember { mutableStateOf(false) }

    val primaryTextColor = if (lightTheme) Color(0xFF0F172A) else Color.White
    val secondaryTextColor = if (lightTheme) Color(0xFF475569) else HirayaTextSecondary
    val mutedTextColor = if (lightTheme) Color(0xFF64748B) else HirayaTextMuted
    val panelBgColor = if (lightTheme) Color(0xFFF8FAFC) else HirayaInnerPanel
    val panelBorderColor = if (lightTheme) Color(0xFFE2E8F0) else HirayaBorder
    val goldAccentColor = if (lightTheme) Color(0xFFB45309) else HirayaGold
    val cyanAccentColor = if (lightTheme) Color(0xFF0284C7) else HirayaLiveCtaCyan
    val activeSubtitleColor = if (lightTheme) Color(0xFFB45309) else HirayaGoldLight

    val activeRingBrush = remember {
        Brush.linearGradient(
            colors = listOf(HirayaGold, Color(0xFFF59E0B), HirayaLiveCtaCyan)
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Row: Title + Active Preset Chip + Adjust Toggle + Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = primaryTextColor,
                        fontWeight = FontWeight.ExtraBold
                    )
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (activePreset.id == "none" && !beautyAdjust.hasAnyAdjustment) {
                            "Original Camera"
                        } else if (isModifiedFromPreset) {
                            "${activePreset.label} · Custom"
                        } else {
                            "${activePreset.label} · ${activePreset.subtitle}"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (activePreset.id == "none" && !beautyAdjust.hasAnyAdjustment) {
                            secondaryTextColor
                        } else {
                            activeSubtitleColor
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (activePreset.id != "none" || beautyAdjust.hasAnyAdjustment) {
                    Surface(
                        color = if (lightTheme) Color.White else panelBgColor,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, panelBorderColor),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                onSelectPreset(resolveBeautyPreset("none"))
                            }
                            .testTag("beauty_reset_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = "Reset filter to Original",
                                tint = secondaryTextColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Reset",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = secondaryTextColor
                            )
                        }
                    }
                }

                Surface(
                    color = if (showAdjustDrawer) Color(0xFFB45309) else if (lightTheme) Color.White else panelBgColor,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (showAdjustDrawer) HirayaGoldLight else panelBorderColor
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { showAdjustDrawer = !showAdjustDrawer }
                        .testTag("beauty_adjust_toggle_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        val adjustFg = if (showAdjustDrawer || !lightTheme) Color.White else primaryTextColor
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Toggle Adjust beauty sliders",
                            tint = adjustFg,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (showAdjustDrawer) "Hide Adjust" else "Adjust",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = adjustFg
                        )
                    }
                }
            }
        }

        // Bigo/TikTok-style Horizontal Circular Preset Bar
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(LIVE_BEAUTY_FILTERS, key = { it.id }) { preset ->
                val selected = filterId == preset.id
                BeautyPresetOrbItem(
                    preset = preset,
                    selected = selected,
                    activeRingBrush = activeRingBrush,
                    lightTheme = lightTheme,
                    onClick = { onSelectPreset(preset) }
                )
            }
        }

        // Expandable Adjust Slider Drawer (0% - 100%)
        AnimatedVisibility(
            visible = showAdjustDrawer,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                color = panelBgColor,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, panelBorderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Fine-Tune Preset (0–100%)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = goldAccentColor
                        )
                        if (isModifiedFromPreset) {
                            Text(
                                text = "Restore Preset",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = cyanAccentColor,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onUpdateAdjust(presetDefaults) }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                    .testTag("beauty_restore_preset_defaults")
                            )
                        }
                    }

                    BeautyAdjustSliderRow(
                        label = "Slim Face",
                        value = beautyAdjust.slimFace,
                        icon = Icons.Rounded.FaceRetouchingNatural,
                        testTag = "beauty_slider_slim_face",
                        lightTheme = lightTheme,
                        onValueChange = { onUpdateAdjust(beautyAdjust.copy(slimFace = it)) }
                    )
                    BeautyAdjustSliderRow(
                        label = "Nose",
                        value = beautyAdjust.noseSlim,
                        icon = Icons.Rounded.AutoAwesome,
                        testTag = "beauty_slider_nose",
                        lightTheme = lightTheme,
                        onValueChange = { onUpdateAdjust(beautyAdjust.copy(noseSlim = it)) }
                    )
                    BeautyAdjustSliderRow(
                        label = "Eyes",
                        value = beautyAdjust.eyeEnlarge,
                        icon = Icons.Rounded.Visibility,
                        testTag = "beauty_slider_eyes",
                        lightTheme = lightTheme,
                        onValueChange = { onUpdateAdjust(beautyAdjust.copy(eyeEnlarge = it)) }
                    )
                    BeautyAdjustSliderRow(
                        label = "Lipstick",
                        value = beautyAdjust.lipstick,
                        icon = Icons.Rounded.Favorite,
                        testTag = "beauty_slider_lipstick",
                        lightTheme = lightTheme,
                        onValueChange = { onUpdateAdjust(beautyAdjust.copy(lipstick = it)) }
                    )
                    BeautyAdjustSliderRow(
                        label = "Skin Smooth",
                        value = beautyAdjust.skinSmooth,
                        icon = Icons.Rounded.AutoAwesome,
                        testTag = "beauty_slider_skin_smooth",
                        lightTheme = lightTheme,
                        onValueChange = { onUpdateAdjust(beautyAdjust.copy(skinSmooth = it)) }
                    )
                    BeautyAdjustSliderRow(
                        label = "Glow Bright",
                        value = beautyAdjust.skinBright,
                        icon = Icons.Rounded.Flare,
                        testTag = "beauty_slider_skin_bright",
                        lightTheme = lightTheme,
                        onValueChange = { onUpdateAdjust(beautyAdjust.copy(skinBright = it)) }
                    )
                }
            }
        }

        // Fill Light Rim Mode
        if (showFillLight) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Ring Fill Light",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = goldAccentColor,
                        fontWeight = FontWeight.Bold
                    )
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(
                        "off" to "Off",
                        "soft" to "Soft White",
                        "warm" to "Warm Halo"
                    ).forEach { (mode, label) ->
                        val selected = fillLightMode == mode
                        ClickBouncePresetBox(
                            onClick = { onSelectFillLight(mode) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("fill_light_mode_$mode")
                        ) {
                            Surface(
                                color = if (selected) HirayaViolet else if (lightTheme) Color.White else panelBgColor,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (selected) HirayaLiveCtaCyan else panelBorderColor
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 44.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val fg = if (selected || !lightTheme) Color.White else primaryTextColor
                                    Icon(
                                        imageVector = Icons.Rounded.Flare,
                                        contentDescription = null,
                                        tint = fg,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = label,
                                        color = fg,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BeautyPresetOrbItem(
    preset: BeautyFilterPreset,
    selected: Boolean,
    activeRingBrush: Brush,
    lightTheme: Boolean = false,
    onClick: () -> Unit
) {
    ClickBouncePresetBox(
        onClick = onClick,
        modifier = Modifier
            .width(66.dp)
            .testTag("beauty_preset_${preset.id}")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .then(
                        if (selected) {
                            Modifier.border(
                                width = 2.5.dp,
                                brush = activeRingBrush,
                                shape = CircleShape
                            )
                        } else {
                            Modifier.border(
                                width = 1.dp,
                                color = if (lightTheme) Color(0xFFCBD5E1) else Color.White.copy(alpha = 0.18f),
                                shape = CircleShape
                            )
                        }
                    )
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(preset.orbGradient)),
                    contentAlignment = Alignment.Center
                ) {
                    // Glossy highlight sheen
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(22.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.28f), Color.Transparent)
                                )
                            )
                    )
                    Text(
                        text = preset.badgeGlyph,
                        fontSize = if (preset.badgeGlyph.length == 1 && preset.badgeGlyph[0].isLetter()) 18.sp else 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }

                if (selected) {
                    Surface(
                        color = HirayaGold,
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, if (lightTheme) Color.White else Color(0xFF131726)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(18.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "${preset.label} active",
                                tint = Color(0xFF14110A),
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = preset.label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = when {
                    selected && lightTheme -> Color(0xFFB45309)
                    selected -> HirayaGoldLight
                    lightTheme -> Color(0xFF475569)
                    else -> HirayaTextSecondary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun BeautyAdjustSliderRow(
    label: String,
    value: Int,
    icon: ImageVector,
    testTag: String,
    lightTheme: Boolean = false,
    onValueChange: (Int) -> Unit
) {
    val activeAccent = if (lightTheme) Color(0xFFB45309) else HirayaGoldLight
    val mutedColor = if (lightTheme) Color(0xFF64748B) else HirayaTextMuted
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (value > 0) activeAccent else mutedColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (lightTheme) Color(0xFF0F172A) else Color.White
                )
            }
            Text(
                text = "$value%",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (value > 0) activeAccent else mutedColor
            )
        }

        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt().coerceIn(0, 100)) },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(
                thumbColor = if (lightTheme) Color(0xFFD97706) else Color.White,
                activeTrackColor = HirayaGold,
                inactiveTrackColor = if (lightTheme) Color(0xFFE2E8F0) else HirayaSurfaceElevated
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .testTag(testTag)
        )
    }
}
