package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.TimeUtils
import com.example.data.model.DiscoveryTab
import com.example.data.model.LiveRoom
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.NotificationItem
import com.example.ui.theme.HirayaAmber
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaCyan
import com.example.ui.theme.HirayaFeaturedNavBackground
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaGoldLight
import com.example.ui.theme.HirayaGoldPale
import com.example.ui.theme.HirayaLiveRed
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaNavBackground
import com.example.ui.theme.HirayaObsidian
import com.example.ui.theme.HirayaRose
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaSurfaceElevated
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextPrimary
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletSoft
import com.example.ui.theme.HirayaVoid

enum class HirayaMainTab(val label: String, val icon: ImageVector) {
    LIVE("Live", Icons.Rounded.LiveTv),
    PARTY("Party", Icons.Rounded.Groups),
    FEED("Feed", Icons.Rounded.AutoAwesome),
    CHATS("Chats", Icons.Rounded.ChatBubble),
    ME("Me", Icons.Rounded.Person)
}

@Composable
fun HirayaTopBar(
    diamonds: Int,
    unreadNotifications: Int,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenWallet: () -> Unit,
    modifier: Modifier = Modifier,
    isDiscoveryHome: Boolean = false,
    isFeaturedMode: Boolean = false,
    useRail: Boolean = false,
    activeDiscoveryTab: DiscoveryTab = DiscoveryTab.POPULAR,
    onSelectDiscoveryTab: (DiscoveryTab) -> Unit = {}
) {
    val headerModifier = modifier
        .fillMaxWidth()
        .then(
            if (isFeaturedMode) {
                Modifier.background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.78f),
                            Color.Black.copy(alpha = 0.40f),
                            Color.Transparent
                        )
                    )
                )
            } else {
                Modifier.background(HirayaVoid)
            }
        )

    Column(modifier = headerModifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(48.dp)
                .padding(start = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (isDiscoveryHome && !useRail) {
                // Single-row Mobile Discovery Tabs matching original website header
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                        .padding(end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    DiscoveryTab.entries.forEach { tab ->
                        val active = tab == activeDiscoveryTab
                        val isFeaturedTab = tab == DiscoveryTab.FEATURED
                        val textColor = if (active) Color.White else Color.White.copy(alpha = 0.68f)
                        Column(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Tab) { onSelectDiscoveryTab(tab) }
                                .padding(horizontal = 3.dp)
                                .testTag("discovery_tab_${tab.name.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = tab.label,
                                    fontSize = if (active) 16.sp else 14.5.sp,
                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = textColor,
                                    maxLines = 1
                                )
                                if (isFeaturedTab) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = textColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .width(if (active) 20.dp else 0.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (active) {
                                            Brush.horizontalGradient(listOf(HirayaCyan, Color.White))
                                        } else {
                                            Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                        }
                                    )
                            )
                        }
                    }
                }
            } else {
                HirayaLogoWordmark(
                    fontSizeSp = 22,
                    vibrantCompact = true
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (useRail) {
                    DiamondPill(
                        amount = diamonds,
                        onClick = onOpenWallet,
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .testTag("topbar_wallet_pill")
                    )
                }
                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("topbar_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search creators and rooms",
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("topbar_notifications_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadNotifications > 0) {
                                Badge(containerColor = HirayaRose) {
                                    Text(
                                        text = if (unreadNotifications > 99) "99+" else unreadNotifications.toString(),
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = "Notifications",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }

        if (!isFeaturedMode) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = Color.White.copy(alpha = 0.08f)
            )
        }
    }
}

@Composable
fun HirayaBottomNavBar(
    activeTab: HirayaMainTab,
    unreadChatsCount: Int,
    onSelectTab: (HirayaMainTab) -> Unit,
    modifier: Modifier = Modifier,
    isFeaturedMode: Boolean = false,
    hasActiveLiveRoom: Boolean = false
) {
    val barColor = if (isFeaturedMode) {
        HirayaFeaturedNavBackground.copy(alpha = 0.92f)
    } else {
        HirayaNavBackground.copy(alpha = 0.96f)
    }
    val barBgSolid = if (isFeaturedMode) HirayaFeaturedNavBackground else HirayaNavBackground

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(barColor)
    ) {
        HorizontalDivider(
            thickness = 0.75.dp,
            color = Color.White.copy(alpha = 0.10f)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(60.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // 1. Live (House)
            BottomNavTabItem(
                label = "Live",
                selected = activeTab == HirayaMainTab.LIVE,
                labelColor = when {
                    activeTab == HirayaMainTab.LIVE && isFeaturedMode -> Color.White
                    activeTab == HirayaMainTab.LIVE -> HirayaGold
                    else -> HirayaTextMuted
                },
                onClick = { onSelectTab(HirayaMainTab.LIVE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bottom_nav_live")
            ) {
                LiveHouseVectorIcon(
                    isActive = activeTab == HirayaMainTab.LIVE,
                    isFeaturedMode = isFeaturedMode,
                    cutoutFill = when {
                        activeTab == HirayaMainTab.LIVE && isFeaturedMode -> barBgSolid
                        activeTab == HirayaMainTab.LIVE -> Color(0xFF78350F)
                        else -> barBgSolid
                    }
                )
            }

            // 2. Party (Confetti Popper)
            BottomNavTabItem(
                label = "Party",
                selected = activeTab == HirayaMainTab.PARTY,
                labelColor = if (activeTab == HirayaMainTab.PARTY) Color.White else HirayaTextMuted,
                onClick = { onSelectTab(HirayaMainTab.PARTY) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bottom_nav_party")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    PartyPopperVectorIcon(isActive = activeTab == HirayaMainTab.PARTY)
                    if (hasActiveLiveRoom) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 3.dp, y = (-1).dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(HirayaMagenta)
                        )
                    }
                }
            }

            // 3. Center Emblem -> Media Feed (no text label)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clickable(
                        role = Role.Tab,
                        onClickLabel = "Media Feed"
                    ) { onSelectTab(HirayaMainTab.FEED) }
                    .testTag("bottom_nav_feed"),
                contentAlignment = Alignment.Center
            ) {
                CenterMediaEmblem(
                    isActive = activeTab == HirayaMainTab.FEED,
                    isFeaturedMode = isFeaturedMode,
                    modifier = Modifier.offset(y = (-4).dp)
                )
            }

            // 4. Chats (Gold speech bubble + unread rose pill)
            BottomNavTabItem(
                label = "Chats",
                selected = activeTab == HirayaMainTab.CHATS,
                labelColor = if (activeTab == HirayaMainTab.CHATS) Color.White else HirayaTextMuted,
                onClick = { onSelectTab(HirayaMainTab.CHATS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bottom_nav_chats")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    ChatsBubbleVectorIcon(
                        isActive = activeTab == HirayaMainTab.CHATS,
                        dotColor = HirayaNavBackground
                    )
                    if (unreadChatsCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 9.dp, y = (-4).dp)
                                .defaultMinSize(minWidth = 17.dp)
                                .height(15.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Brush.horizontalGradient(listOf(HirayaMagenta, HirayaRose)))
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (unreadChatsCount > 99) "99+" else unreadChatsCount.toString(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                lineHeight = 10.sp
                            )
                        }
                    }
                }
            }

            // 5. Me (Gold Crown)
            BottomNavTabItem(
                label = "Me",
                selected = activeTab == HirayaMainTab.ME,
                labelColor = if (activeTab == HirayaMainTab.ME) Color.White else HirayaTextMuted,
                onClick = { onSelectTab(HirayaMainTab.ME) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bottom_nav_me")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    MeCrownVectorIcon(isActive = activeTab == HirayaMainTab.ME)
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 3.dp, y = (-1).dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(HirayaMagenta)
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomNavTabItem(
    label: String,
    selected: Boolean,
    labelColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        icon()
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = labelColor,
            lineHeight = 12.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun LiveHouseVectorIcon(
    isActive: Boolean,
    isFeaturedMode: Boolean,
    cutoutFill: Color
) {
    Canvas(modifier = Modifier.size(24.dp)) {
        val sx = size.width / 28f
        val sy = size.height / 28f
        val topColor = when {
            isActive && isFeaturedMode -> Color.White
            isActive -> HirayaGoldPale
            else -> Color(0xFFC4BECE)
        }
        val midColor = when {
            isActive && isFeaturedMode -> Color(0xFFE2E8F0)
            isActive -> HirayaGold
            else -> Color(0xFF908AA3)
        }
        val botColor = when {
            isActive && isFeaturedMode -> Color(0xFF94A3B8)
            isActive -> Color(0xFFD97706)
            else -> Color(0xFF65607A)
        }
        val brush = Brush.linearGradient(
            colors = listOf(topColor, midColor, botColor),
            start = Offset(4f * sx, 3f * sy),
            end = Offset(24f * sx, 25f * sy)
        )
        val housePath = Path().apply {
            moveTo(14f * sx, 3.2f * sy)
            lineTo(3.5f * sx, 12f * sy)
            lineTo(4.0f * sx, 13.2f * sy)
            lineTo(6f * sx, 13.2f * sy)
            lineTo(6f * sx, 22.5f * sy)
            quadraticTo(6f * sx, 24.5f * sy, 8f * sx, 24.5f * sy)
            lineTo(20f * sx, 24.5f * sy)
            quadraticTo(22f * sx, 24.5f * sy, 22f * sx, 22.5f * sy)
            lineTo(22f * sx, 13.2f * sy)
            lineTo(24f * sx, 13.2f * sy)
            lineTo(24.5f * sx, 12f * sy)
            close()
        }
        drawPath(housePath, brush = brush)
        drawRoundRect(
            color = cutoutFill,
            topLeft = Offset(11f * sx, 15f * sy),
            size = Size(6f * sx, 9.5f * sy),
            cornerRadius = CornerRadius(2.5f * sx, 2.5f * sy)
        )
    }
}

@Composable
private fun PartyPopperVectorIcon(isActive: Boolean) {
    Canvas(modifier = Modifier.size(24.dp)) {
        val sx = size.width / 28f
        val sy = size.height / 28f
        val coneBrush = Brush.linearGradient(
            colors = if (isActive) listOf(HirayaAmber, HirayaGoldLight) else listOf(Color(0xFFB49A67), Color(0xFFE2D2A8)),
            start = Offset(4f * sx, 22f * sy),
            end = Offset(20f * sx, 8f * sy)
        )
        val conePath = Path().apply {
            moveTo(5f * sx, 23f * sy)
            lineTo(9.5f * sx, 10f * sy)
            lineTo(18f * sx, 18.5f * sy)
            close()
        }
        drawPath(conePath, brush = coneBrush)

        val pinkRibbon = Path().apply {
            moveTo(14f * sx, 7.5f * sy)
            quadraticTo(16.5f * sx, 5.5f * sy, 19f * sx, 7.5f * sy)
        }
        drawPath(
            pinkRibbon,
            color = HirayaMagenta,
            style = Stroke(width = 2f * sx, cap = StrokeCap.Round)
        )

        val goldRibbon = Path().apply {
            moveTo(19.5f * sx, 11.5f * sy)
            quadraticTo(22f * sx, 10.8f * sy, 23.5f * sx, 14f * sy)
        }
        drawPath(
            goldRibbon,
            color = HirayaGoldLight,
            style = Stroke(width = 2f * sx, cap = StrokeCap.Round)
        )

        drawCircle(
            color = Color(0xFFC084FC),
            radius = 1.6f * sx,
            center = Offset(21f * sx, 7f * sy)
        )
    }
}

@Composable
private fun CenterMediaEmblem(
    isActive: Boolean,
    isFeaturedMode: Boolean,
    modifier: Modifier = Modifier
) {
    if (isFeaturedMode) {
        Box(
            modifier = modifier
                .size(if (isActive) 46.dp else 44.dp)
                .shadow(10.dp, CircleShape, ambientColor = HirayaCyan, spotColor = HirayaCyan)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(listOf(HirayaCyan, Color(0xFF06B6D4), Color(0xFF0284C7)))
                )
                .padding(3.dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(18.dp)) {
                val sx = size.width / 24f
                val sy = size.height / 24f
                val playPath = Path().apply {
                    moveTo(8f * sx, 5.8f * sy)
                    lineTo(18.5f * sx, 12f * sy)
                    lineTo(8f * sx, 18.2f * sy)
                    close()
                }
                drawPath(playPath, color = Color(0xFF0EA5E9))
            }
        }
    } else {
        Box(
            modifier = modifier
                .size(if (isActive) 48.dp else 46.dp)
                .shadow(10.dp, CircleShape, ambientColor = HirayaAmber, spotColor = HirayaAmber)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(listOf(HirayaGoldPale, HirayaAmber, Color(0xFF92400E)))
                )
                .padding(2.5.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF3B2667), Color(0xFF27184A), Color(0xFF170D30)))
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(22.dp)) {
                val sx = size.width / 24f
                val sy = size.height / 24f
                val boxBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFFF5D0FE), Color(0xFFC084FC), HirayaViolet),
                    start = Offset(4f * sx, 4f * sy),
                    end = Offset(20f * sx, 20f * sy)
                )
                drawRoundRect(
                    brush = boxBrush,
                    topLeft = Offset(4f * sx, 10f * sy),
                    size = Size(16f * sx, 10f * sy),
                    cornerRadius = CornerRadius(2f * sx, 2f * sy)
                )
                drawRoundRect(
                    color = Color(0xFFE879F9),
                    topLeft = Offset(3f * sx, 7f * sy),
                    size = Size(18f * sx, 3.5f * sy),
                    cornerRadius = CornerRadius(1.2f * sx, 1.2f * sy)
                )
                drawRect(
                    color = HirayaGoldLight,
                    topLeft = Offset(10.8f * sx, 7f * sy),
                    size = Size(2.4f * sx, 13f * sy)
                )
                val bowPath = Path().apply {
                    moveTo(12f * sx, 7f * sy)
                    cubicTo(9.5f * sx, 4.2f * sy, 7f * sx, 5.2f * sy, 8.2f * sx, 7f * sy)
                    close()
                    moveTo(12f * sx, 7f * sy)
                    cubicTo(14.5f * sx, 4.2f * sy, 17f * sx, 5.2f * sy, 15.8f * sx, 7f * sy)
                    close()
                }
                drawPath(bowPath, color = HirayaGoldLight)
            }
        }
    }
}

@Composable
private fun ChatsBubbleVectorIcon(
    isActive: Boolean,
    dotColor: Color
) {
    Canvas(modifier = Modifier.size(24.dp)) {
        val sx = size.width / 28f
        val sy = size.height / 28f
        val brush = Brush.linearGradient(
            colors = if (isActive) listOf(HirayaGoldPale, HirayaAmber) else listOf(Color(0xFFE5D3A3), Color(0xFFA99260)),
            start = Offset(4f * sx, 4f * sy),
            end = Offset(24f * sx, 22f * sy)
        )
        val bubble = Path().apply {
            moveTo(7.5f * sx, 4f * sy)
            lineTo(20.5f * sx, 4f * sy)
            quadraticTo(23f * sx, 4f * sy, 23f * sx, 6.5f * sy)
            lineTo(23f * sx, 16.5f * sy)
            quadraticTo(23f * sx, 19f * sy, 20.5f * sx, 19f * sy)
            lineTo(12.2f * sx, 19f * sy)
            lineTo(6.8f * sx, 23.2f * sy)
            quadraticTo(5.8f * sx, 23.8f * sy, 5.8f * sx, 22.2f * sy)
            lineTo(5.8f * sx, 19f * sy)
            quadraticTo(5f * sx, 18.4f * sy, 5f * sx, 16.5f * sy)
            lineTo(5f * sx, 6.5f * sy)
            quadraticTo(5f * sx, 4f * sy, 7.5f * sx, 4f * sy)
            close()
        }
        drawPath(bubble, brush = brush)
        drawCircle(dotColor, radius = 1.4f * sx, center = Offset(10f * sx, 11.5f * sy))
        drawCircle(dotColor, radius = 1.4f * sx, center = Offset(14f * sx, 11.5f * sy))
        drawCircle(dotColor, radius = 1.4f * sx, center = Offset(18f * sx, 11.5f * sy))
    }
}

@Composable
private fun MeCrownVectorIcon(isActive: Boolean) {
    Canvas(modifier = Modifier.size(24.dp)) {
        val sx = size.width / 28f
        val sy = size.height / 28f
        val crownBrush = Brush.linearGradient(
            colors = if (isActive) listOf(Color(0xFFFFF7D6), HirayaAmber) else listOf(Color(0xFFE5D3A3), Color(0xFFA99260)),
            start = Offset(4f * sx, 6f * sy),
            end = Offset(24f * sx, 22f * sy)
        )
        val crownPath = Path().apply {
            moveTo(4f * sx, 9.5f * sy)
            lineTo(9.5f * sx, 14f * sy)
            lineTo(14f * sx, 7f * sy)
            lineTo(18.5f * sx, 14f * sy)
            lineTo(24f * sx, 9.5f * sy)
            lineTo(21.5f * sx, 20.5f * sy)
            lineTo(6.5f * sx, 20.5f * sy)
            close()
        }
        drawPath(crownPath, brush = crownBrush)
        drawPath(
            crownPath,
            color = if (isActive) HirayaGoldLight else Color(0xFFCBB684),
            style = Stroke(width = 1f * sx, join = StrokeJoin.Round)
        )
        drawRoundRect(
            brush = crownBrush,
            topLeft = Offset(6.5f * sx, 21.5f * sy),
            size = Size(15f * sx, 2.2f * sy),
            cornerRadius = CornerRadius(1.1f * sx, 1.1f * sy)
        )
    }
}

@Composable
fun HirayaNavRail(
    activeTab: HirayaMainTab,
    unreadChatsCount: Int,
    onSelectTab: (HirayaMainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationRail(
        modifier = modifier,
        containerColor = HirayaObsidian,
        contentColor = HirayaTextPrimary
    ) {
        Spacer(Modifier.height(12.dp))
        HirayaMainTab.entries.forEach { tab ->
            NavigationRailItem(
                selected = tab == activeTab,
                onClick = { onSelectTab(tab) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = HirayaGold,
                    selectedTextColor = HirayaGold,
                    indicatorColor = Color(0xFF2B2444),
                    unselectedIconColor = HirayaTextMuted,
                    unselectedTextColor = HirayaTextMuted
                ),
                icon = {
                    BadgedBox(
                        badge = {
                            if (tab == HirayaMainTab.CHATS && unreadChatsCount > 0) {
                                Badge(containerColor = HirayaRose) {
                                    Text(unreadChatsCount.toString(), color = Color.White, fontSize = 9.sp)
                                }
                            }
                        }
                    ) {
                        Icon(tab.icon, contentDescription = tab.label)
                    }
                },
                label = { Text(tab.label) }
            )
        }
    }
}

@Composable
fun MinimizedRoomPipBar(
    room: LiveRoom,
    onRestore: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clickable(onClick = onRestore)
            .testTag("minimized_room_pip"),
        color = Color(0xFF23173D),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, HirayaViolet.copy(alpha = 0.7f)),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HirayaAvatar(
                imageUrl = room.hostAvatar,
                displayName = room.hostName,
                size = 38.dp,
                isOnline = true
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LiveBadge()
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "Tap to return to ${room.hostName}'s room",
                    style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Leave minimized room", tint = HirayaTextSecondary)
            }
        }
    }
}

@Composable
fun SearchOverlayDialog(
    liveRooms: List<LiveRoom>,
    members: List<MemberDirectoryProfile>,
    onDismiss: () -> Unit,
    onSelectRoom: (LiveRoom) -> Unit,
    onSelectMember: (MemberDirectoryProfile) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val cleanQuery = query.trim().lowercase()

    val matchedRooms = remember(cleanQuery, liveRooms) {
        if (cleanQuery.isBlank()) liveRooms.take(6)
        else liveRooms.filter {
            it.title.lowercase().contains(cleanQuery) ||
                it.hostName.lowercase().contains(cleanQuery) ||
                it.hostBigoId.lowercase().contains(cleanQuery)
        }.take(12)
    }

    val matchedMembers = remember(cleanQuery, members) {
        if (cleanQuery.isBlank()) members.take(8)
        else members.filter {
            it.displayName.lowercase().contains(cleanQuery) ||
                it.username.lowercase().contains(cleanQuery) ||
                it.bigoId.lowercase().contains(cleanQuery)
        }.take(20)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        SyncImmersiveDialogWindow()
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            color = HirayaObsidian,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, HirayaBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Search HIRAYA", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close search")
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search creators, @username, rooms, ID...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_overlay_input")
                )

                LazyColumn(
                    modifier = Modifier.height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (matchedRooms.isNotEmpty()) {
                        item {
                            Text(
                                text = "Live & Party Rooms",
                                style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold)
                            )
                        }
                        items(matchedRooms, key = { "room_${it.id}" }) { room ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onDismiss()
                                        onSelectRoom(room)
                                    },
                                color = HirayaSurface,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HirayaAvatar(room.hostAvatar, room.hostName, size = 40.dp, isOnline = true)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(room.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                        Text(
                                            "${room.hostName} · ${room.typeEnum.label}",
                                            style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                                        )
                                    }
                                    LiveBadge()
                                }
                            }
                        }
                    }

                    if (matchedMembers.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "HIRAYA Members",
                                style = MaterialTheme.typography.labelMedium.copy(color = HirayaVioletSoft)
                            )
                        }
                        items(matchedMembers, key = { "mem_${it.uid}" }) { m ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onDismiss()
                                        onSelectMember(m)
                                    },
                                color = HirayaSurface,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HirayaAvatar(m.profilePicture, m.displayName, size = 40.dp, role = m.familyRole, isOnline = m.isOnline)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(m.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                        Text(
                                            "@${m.username} · ID ${m.bigoId}",
                                            style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                                        )
                                    }
                                    RoleBadge(role = m.familyRole)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationCenterSheet(
    notifications: List<NotificationItem>,
    onDismiss: () -> Unit,
    onNotificationClick: (NotificationItem) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = HirayaObsidian
    ) {
        SyncImmersiveDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Notifications", style = MaterialTheme.typography.titleLarge)
            if (notifications.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "You're all caught up on HIRAYA alerts.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = HirayaTextMuted)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(notifications, key = { it.id }) { item ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNotificationClick(item) },
                            color = if (item.read) HirayaSurface else HirayaSurfaceElevated,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (item.read) HirayaBorder else HirayaViolet.copy(alpha = 0.6f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = TimeUtils.formatRelativeTime(item.createdAt),
                                        style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextMuted)
                                    )
                                }
                                Text(
                                    text = item.body,
                                    style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
