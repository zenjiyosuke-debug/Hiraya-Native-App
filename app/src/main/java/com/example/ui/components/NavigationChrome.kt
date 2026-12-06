package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.TimeUtils
import com.example.data.model.DiscoveryCategory
import com.example.data.model.DiscoveryTab
import com.example.data.model.LiveRoom
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.NotificationItem
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaChampagneGold
import com.example.ui.theme.HirayaFeaturedNavBackground
import com.example.ui.theme.HirayaNavBackground
import com.example.ui.theme.HirayaObsidian
import com.example.ui.theme.HirayaPink
import com.example.ui.theme.HirayaPinkDeep
import com.example.ui.theme.HirayaPinkSoft
import com.example.ui.theme.HirayaRose
import com.example.ui.theme.HirayaSkyBlue
import com.example.ui.theme.HirayaSkyBlueDeep
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaSurfaceElevated
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextPrimary
import com.example.ui.theme.HirayaTextSecondary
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
    onSelectDiscoveryTab: (DiscoveryTab) -> Unit = {},
    onOpenEvents: () -> Unit = {},
    activeCategory: DiscoveryCategory = DiscoveryCategory.ALL,
    onSelectCategory: (DiscoveryCategory) -> Unit = {}
) {
    var featuredMenuOpen by remember { mutableStateOf(false) }

    if (isDiscoveryHome && !isFeaturedMode && !useRail) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .background(Color.Transparent)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .stableStatusBarsPadding()
            ) {
                // Top-right Search / Notification obsidian-gold glass circles letting img_discover_bg art shine
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 8.dp, top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        HeaderCircleActionButton(
                            onClick = onOpenSearch,
                            goldDarkSurface = true,
                            modifier = Modifier.testTag("topbar_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search creators and rooms",
                                tint = Color(0xFFFFF3D6),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        HeaderCircleActionButton(
                            onClick = onOpenNotifications,
                            goldDarkSurface = true,
                            modifier = Modifier.testTag("topbar_notifications_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = "Notifications",
                                    tint = Color(0xFFFFF3D6),
                                    modifier = Modifier.size(19.dp)
                                )
                                if (unreadNotifications > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 3.dp, y = (-3).dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFF4C869))
                                            .border(1.dp, Color(0xFF141216), CircleShape)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(62.dp))

                // Transparent floating navigation tabs directly over the obsidian & gold-silk sky background
                DiscoveryNavTabBar(
                    activeDiscoveryTab = activeDiscoveryTab,
                    featuredMenuOpen = featuredMenuOpen,
                    activeCategory = activeCategory,
                    onToggleFeaturedMenu = { featuredMenuOpen = !featuredMenuOpen },
                    onDismissFeaturedMenu = { featuredMenuOpen = false },
                    onSelectDiscoveryTab = onSelectDiscoveryTab,
                    onSelectCategory = onSelectCategory,
                    onOpenEvents = onOpenEvents,
                    useGoldDarkSurfaceInk = true
                )
            }
        }
    } else {
        val headerModifier = modifier
            .fillMaxWidth()
            .then(
                if (isFeaturedMode) {
                    Modifier.background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.88f),
                                Color.Black.copy(alpha = 0.45f),
                                Color.Transparent
                            )
                        )
                    )
                } else {
                    Modifier.background(Color.Black)
                }
            )

        Column(modifier = headerModifier) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .stableStatusBarsPadding()
                    .height(50.dp)
                    .padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (isDiscoveryHome && !useRail) {
                    DiscoveryNavTabBar(
                        activeDiscoveryTab = activeDiscoveryTab,
                        featuredMenuOpen = featuredMenuOpen,
                        activeCategory = activeCategory,
                        onToggleFeaturedMenu = { featuredMenuOpen = !featuredMenuOpen },
                        onDismissFeaturedMenu = { featuredMenuOpen = false },
                        onSelectDiscoveryTab = onSelectDiscoveryTab,
                        onSelectCategory = onSelectCategory,
                        onOpenEvents = onOpenEvents,
                        modifier = Modifier.weight(1f)
                    )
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
                            tint = HirayaTextPrimary,
                            modifier = Modifier.size(20.dp)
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
                                    Badge(containerColor = Color(0xFFE7B54F)) {
                                        Text(
                                            text = if (unreadNotifications > 99) "99+" else unreadNotifications.toString(),
                                            color = Color(0xFF14110A),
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
                                tint = HirayaTextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (!isFeaturedMode) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = Color(0xFF1F1F26)
                )
            }
        }
    }
}

@Composable
private fun HeaderCircleActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    goldDarkSurface: Boolean = false,
    content: @Composable () -> Unit
) {
    val fill = if (goldDarkSurface) Color(0x8A151316) else Color(0x6B22293E)
    val border = if (goldDarkSurface) Color(0x88E7C067) else Color.White.copy(alpha = 0.20f)
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(37.dp)
                .clip(CircleShape)
                .background(fill)
                .border(0.75.dp, border, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
private fun DiscoveryNavTabBar(
    activeDiscoveryTab: DiscoveryTab,
    featuredMenuOpen: Boolean,
    activeCategory: DiscoveryCategory,
    onToggleFeaturedMenu: () -> Unit,
    onDismissFeaturedMenu: () -> Unit,
    onSelectDiscoveryTab: (DiscoveryTab) -> Unit,
    onSelectCategory: (DiscoveryCategory) -> Unit,
    onOpenEvents: () -> Unit,
    modifier: Modifier = Modifier,
    useGoldDarkSurfaceInk: Boolean = false
) {
    val isFeaturedGroupActive = activeDiscoveryTab == DiscoveryTab.FEATURED ||
        activeDiscoveryTab == DiscoveryTab.EXPLORE ||
        activeDiscoveryTab == DiscoveryTab.NEARBY
    val featuredLabel = when (activeDiscoveryTab) {
        DiscoveryTab.EXPLORE -> "Explore"
        DiscoveryTab.NEARBY -> "Nearby"
        else -> "Featured"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(start = 12.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DiscoveryTabPill(
                label = "Follow",
                active = activeDiscoveryTab == DiscoveryTab.FOLLOW,
                onClick = { onSelectDiscoveryTab(DiscoveryTab.FOLLOW) },
                useGoldDarkSurfaceInk = useGoldDarkSurfaceInk,
                modifier = Modifier.testTag("discovery_tab_follow")
            )
            DiscoveryTabPill(
                label = "Popular",
                active = activeDiscoveryTab == DiscoveryTab.POPULAR,
                onClick = { onSelectDiscoveryTab(DiscoveryTab.POPULAR) },
                useGoldDarkSurfaceInk = useGoldDarkSurfaceInk,
                modifier = Modifier.testTag("discovery_tab_popular")
            )

            Box {
                DiscoveryTabPill(
                    label = featuredLabel,
                    active = isFeaturedGroupActive,
                    showChevron = true,
                    onClick = {
                        if (isFeaturedGroupActive) {
                            onToggleFeaturedMenu()
                        } else {
                            onSelectDiscoveryTab(DiscoveryTab.FEATURED)
                        }
                    },
                    useGoldDarkSurfaceInk = useGoldDarkSurfaceInk,
                    modifier = Modifier.testTag("discovery_tab_featured")
                )
                DropdownMenu(
                    expanded = featuredMenuOpen,
                    onDismissRequest = onDismissFeaturedMenu,
                    containerColor = Color(0xFF121115)
                ) {
                    listOf(
                        DiscoveryTab.FEATURED to "Featured (Swipe Live)",
                        DiscoveryTab.EXPLORE to "Explore (Countries)",
                        DiscoveryTab.NEARBY to "Nearby (Your City)"
                    ).forEach { (tab, title) ->
                        val selected = activeDiscoveryTab == tab
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = title,
                                    color = if (selected) Color(0xFFF5CA69) else HirayaTextPrimary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                            },
                            trailingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color(0xFFF5CA69),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            onClick = {
                                onDismissFeaturedMenu()
                                onSelectDiscoveryTab(tab)
                            },
                            modifier = Modifier.testTag("discovery_tab_${tab.name.lowercase()}")
                        )
                    }
                    HorizontalDivider(color = HirayaBorder, thickness = 0.5.dp)
                    DiscoveryCategory.entries.forEach { cat ->
                        val catSelected = activeCategory == cat
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (cat == DiscoveryCategory.ALL) "Category: All" else "Filter: ${cat.label}",
                                    color = if (catSelected) HirayaSkyBlue else HirayaTextSecondary,
                                    fontWeight = if (catSelected) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 12.5.sp
                                )
                            },
                            onClick = {
                                onDismissFeaturedMenu()
                                onSelectCategory(cat)
                                if (activeDiscoveryTab == DiscoveryTab.EXPLORE || activeDiscoveryTab == DiscoveryTab.NEARBY) {
                                    onSelectDiscoveryTab(DiscoveryTab.POPULAR)
                                }
                            },
                            modifier = Modifier.testTag("category_chip_${cat.name.lowercase()}")
                        )
                    }
                }
            }

            DiscoveryTabPill(
                label = "PK",
                active = activeDiscoveryTab == DiscoveryTab.PK,
                onClick = { onSelectDiscoveryTab(DiscoveryTab.PK) },
                useGoldDarkSurfaceInk = useGoldDarkSurfaceInk,
                modifier = Modifier.testTag("discovery_tab_pk")
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (!useGoldDarkSurfaceInk) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(16.dp)
                        .background(Color.White.copy(alpha = 0.14f))
                )
            }
            IconButton(
                onClick = onOpenEvents,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("topbar_rankings_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xB80E0C10))
                        .border(0.85.dp, Color(0x99E7C067), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = "Rankings and Events",
                        tint = Color(0xFFF5CA69),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscoveryTabPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showChevron: Boolean = false,
    useGoldDarkSurfaceInk: Boolean = false
) {
    val pillFill = when {
        active -> Color(0xDE1D170E)
        useGoldDarkSurfaceInk -> Color(0xA80D0B10)
        else -> Color(0x99121216)
    }
    val pillBorder = when {
        active -> Color(0xDCF5CA69)
        useGoldDarkSurfaceInk -> Color(0x5CE7C067)
        else -> Color(0x38E7C067)
    }
    val textColor = when {
        active -> Color(0xFFFFF8E6)
        useGoldDarkSurfaceInk -> Color(0xFFF2E8D2)
        else -> Color(0xFFD6CFC2)
    }
    val textShadow = Shadow(
        color = Color.Black.copy(alpha = if (active) 0.90f else 0.78f),
        offset = Offset(0f, 1.2f),
        blurRadius = 6f
    )
    val indicatorBrush = Brush.horizontalGradient(
        listOf(Color(0xFFF7D57E), Color(0xFFFFF4D6), Color(0xFFD69F3A))
    )

    val textScale by animateFloatAsState(
        targetValue = if (active) 1.03f else 0.97f,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "discovery_pill_text_scale"
    )
    val indicatorAlpha by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "discovery_pill_indicator_alpha"
    )
    val indicatorScaleX by animateFloatAsState(
        targetValue = if (active) 1f else 0.4f,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "discovery_pill_indicator_scale"
    )
    val animatedTextColor by animateColorAsState(
        targetValue = textColor,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "discovery_pill_text_color"
    )

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(pillFill)
            .border(if (active) 1.dp else 0.75.dp, pillBorder, RoundedCornerShape(999.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier.graphicsLayer {
                scaleX = textScale
                scaleY = textScale
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = TextStyle(
                    fontSize = 13.5.sp,
                    lineHeight = 16.sp,
                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = animatedTextColor,
                    shadow = textShadow
                ),
                maxLines = 1
            )
            if (showChevron) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "More discovery modes",
                    tint = if (active) Color(0xFFF5CA69) else animatedTextColor,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .width(20.dp)
                .height(2.5.dp)
                .graphicsLayer {
                    alpha = indicatorAlpha
                    scaleX = indicatorScaleX
                }
                .clip(RoundedCornerShape(999.dp))
                .background(indicatorBrush)
        )
    }
}

@Composable
fun HirayaBottomNavBar(
    activeTab: HirayaMainTab,
    unreadChatsCount: Int,
    onSelectTab: (HirayaMainTab) -> Unit,
    modifier: Modifier = Modifier,
    isDiscoveryHome: Boolean = false,
    isFeaturedMode: Boolean = false,
    hasActiveLiveRoom: Boolean = false
) {
    val barColor = Color(0xFF070709)
    val dividerColor = Color(0x5CE7BF68)
    val activeLabelColor = Color(0xFFF5CA69)
    val inactiveLabelColor = Color(0xFFA9A091)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                if (isFeaturedMode) {
                    Brush.verticalGradient(
                        listOf(Color(0xED0E0D10), Color.Black)
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(Color(0xFA121114), Color.Black)
                    )
                }
            )
    ) {
        HorizontalDivider(
            thickness = 0.75.dp,
            color = dividerColor
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .stableNavigationBarsPadding()
                .height(62.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // 1. Live (Obsidian & Champagne-Gold Broadcast Stage Pavilion)
            BottomNavTabItem(
                label = "Live",
                selected = activeTab == HirayaMainTab.LIVE,
                showUnderline = activeTab == HirayaMainTab.LIVE,
                labelColor = if (activeTab == HirayaMainTab.LIVE) activeLabelColor else inactiveLabelColor,
                underlineColor = activeLabelColor,
                onClick = { onSelectTab(HirayaMainTab.LIVE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bottom_nav_live")
            ) {
                LiveHouseVectorIcon(
                    isActive = activeTab == HirayaMainTab.LIVE,
                    cutoutFill = barColor
                )
            }

            // 2. Party (Champagne-Gold Festive Confetti & Sparkle Popper)
            BottomNavTabItem(
                label = "Party",
                selected = activeTab == HirayaMainTab.PARTY,
                showUnderline = activeTab == HirayaMainTab.PARTY,
                labelColor = if (activeTab == HirayaMainTab.PARTY) activeLabelColor else inactiveLabelColor,
                underlineColor = activeLabelColor,
                onClick = { onSelectTab(HirayaMainTab.PARTY) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bottom_nav_party")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    PartyPopperVectorIcon(
                        isActive = activeTab == HirayaMainTab.PARTY
                    )
                    if (hasActiveLiveRoom) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 3.dp, y = (-1).dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF5CA69))
                        )
                    }
                }
            }

            // 3. Center Emblem -> Media Feed (Obsidian & Champagne-Gold Globe Medallion)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp)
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
                    modifier = Modifier.offset(y = (-5).dp)
                )
            }

            // 4. Chats (Champagne-Gold Dual Message Bubble)
            BottomNavTabItem(
                label = "Chats",
                selected = activeTab == HirayaMainTab.CHATS,
                showUnderline = activeTab == HirayaMainTab.CHATS,
                labelColor = if (activeTab == HirayaMainTab.CHATS) activeLabelColor else inactiveLabelColor,
                underlineColor = activeLabelColor,
                onClick = { onSelectTab(HirayaMainTab.CHATS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bottom_nav_chats")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    ChatsBubbleVectorIcon(
                        isActive = activeTab == HirayaMainTab.CHATS,
                        dotColor = barColor
                    )
                    if (unreadChatsCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 9.dp, y = (-4).dp)
                                .defaultMinSize(minWidth = 17.dp)
                                .height(15.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFFE7B54F))
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (unreadChatsCount > 99) "99+" else unreadChatsCount.toString(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF14110A),
                                lineHeight = 10.sp
                            )
                        }
                    }
                }
            }

            // 5. Me (Gold-Crowned Royal Silhouette)
            BottomNavTabItem(
                label = "Me",
                selected = activeTab == HirayaMainTab.ME,
                showUnderline = activeTab == HirayaMainTab.ME,
                labelColor = if (activeTab == HirayaMainTab.ME) activeLabelColor else inactiveLabelColor,
                underlineColor = activeLabelColor,
                onClick = { onSelectTab(HirayaMainTab.ME) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bottom_nav_me")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    MeProfileVectorIcon(
                        isActive = activeTab == HirayaMainTab.ME
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 3.dp, y = (-1).dp)
                            .size(5.5.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF5CA69))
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
    showUnderline: Boolean = false,
    underlineColor: Color = Color(0xFFF5CA69),
    icon: @Composable () -> Unit
) {
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1.0f,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "bottom_nav_icon_scale"
    )
    val underlineAlpha by animateFloatAsState(
        targetValue = if (showUnderline) 1f else 0f,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "bottom_nav_underline_alpha"
    )
    val underlineScaleX by animateFloatAsState(
        targetValue = if (showUnderline) 1f else 0.45f,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "bottom_nav_underline_scale"
    )
    val animatedLabelColor by animateColorAsState(
        targetValue = labelColor,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "bottom_nav_label_color"
    )

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                scaleX = iconScale
                scaleY = iconScale
            },
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = animatedLabelColor,
            lineHeight = 12.sp,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .width(16.dp)
                .height(2.dp)
                .graphicsLayer {
                    alpha = underlineAlpha
                    scaleX = underlineScaleX
                }
                .clip(RoundedCornerShape(999.dp))
                .background(underlineColor)
        )
    }
}

@Composable
private fun LiveHouseVectorIcon(
    isActive: Boolean,
    cutoutFill: Color
) {
    Canvas(modifier = Modifier.size(23.dp)) {
        val sx = size.width / 28f
        val sy = size.height / 28f
        val brush = Brush.linearGradient(
            colors = if (isActive) {
                listOf(Color(0xFFFFF4D2), Color(0xFFF3C35F), Color(0xFFC58A2A))
            } else {
                listOf(Color(0xFFC8BFA9), Color(0xFF8E8577))
            },
            start = Offset(4f * sx, 3f * sy),
            end = Offset(24f * sx, 25f * sy)
        )
        val housePath = Path().apply {
            moveTo(14f * sx, 3.0f * sy)
            lineTo(2.8f * sx, 12.2f * sy)
            quadraticTo(2.4f * sx, 13.6f * sy, 4.2f * sx, 13.6f * sy)
            lineTo(6.2f * sx, 13.6f * sy)
            lineTo(6.2f * sx, 22.4f * sy)
            quadraticTo(6.2f * sx, 24.4f * sy, 8.2f * sx, 24.4f * sy)
            lineTo(19.8f * sx, 24.4f * sy)
            quadraticTo(21.8f * sx, 24.4f * sy, 21.8f * sx, 22.4f * sy)
            lineTo(21.8f * sx, 13.6f * sy)
            lineTo(23.8f * sx, 13.6f * sy)
            quadraticTo(25.6f * sx, 13.6f * sy, 25.2f * sx, 12.2f * sy)
            close()
        }
        drawPath(housePath, brush = brush)
        // Refined arched stage portal cutout
        drawRoundRect(
            color = cutoutFill,
            topLeft = Offset(10.8f * sx, 14.4f * sy),
            size = Size(6.4f * sx, 10.2f * sy),
            cornerRadius = CornerRadius(3.2f * sx, 3.2f * sy)
        )
        // Broadcast beacon spark inside arch
        drawCircle(
            color = if (isActive) Color(0xFFFFF4D2) else Color(0xFFB3AA9B),
            radius = 1.25f * sx,
            center = Offset(14f * sx, 9.6f * sy)
        )
    }
}

@Composable
private fun PartyPopperVectorIcon(
    isActive: Boolean
) {
    Canvas(modifier = Modifier.size(23.dp)) {
        val sx = size.width / 28f
        val sy = size.height / 28f
        val coneBrush = Brush.linearGradient(
            colors = if (isActive) {
                listOf(Color(0xFFFFF4D2), Color(0xFFF3C35F), Color(0xFFC58A2A))
            } else {
                listOf(Color(0xFFC8BFA9), Color(0xFF8E8577))
            },
            start = Offset(4f * sx, 23f * sy),
            end = Offset(18f * sx, 10f * sy)
        )
        val conePath = Path().apply {
            moveTo(4.5f * sx, 23.5f * sy)
            lineTo(9.2f * sx, 10.0f * sy)
            lineTo(18.0f * sx, 18.8f * sy)
            close()
        }
        drawPath(conePath, brush = coneBrush)

        // Inner festive stripe on popper
        drawLine(
            color = if (isActive) Color(0xFF14110A) else Color(0xFF1C1B1E),
            start = Offset(8.2f * sx, 14.6f * sy),
            end = Offset(13.4f * sx, 19.8f * sy),
            strokeWidth = 1.4f * sx,
            cap = StrokeCap.Round
        )

        val arcColor = if (isActive) Color(0xFFF5CA69) else Color(0xFFD6C59E)
        val goldSilkArc = Path().apply {
            moveTo(13.5f * sx, 8.6f * sy)
            quadraticTo(16.6f * sx, 5.4f * sy, 19.4f * sx, 7.6f * sy)
        }
        drawPath(
            goldSilkArc,
            color = arcColor,
            style = Stroke(width = 1.8f * sx, cap = StrokeCap.Round)
        )

        val pearlRibbon = Path().apply {
            moveTo(18.8f * sx, 12.6f * sy)
            quadraticTo(22.2f * sx, 11.4f * sy, 23.6f * sx, 14.6f * sy)
        }
        drawPath(
            pearlRibbon,
            color = if (isActive) Color(0xFFFFF2CA) else Color(0xFFC8BFA9),
            style = Stroke(width = 1.8f * sx, cap = StrokeCap.Round)
        )

        // 4-point star sparkle + confetti dot
        val star = Path().apply {
            moveTo(21.4f * sx, 3.6f * sy)
            lineTo(22.2f * sx, 5.7f * sy)
            lineTo(24.3f * sx, 6.5f * sy)
            lineTo(22.2f * sx, 7.3f * sy)
            lineTo(21.4f * sx, 9.4f * sy)
            lineTo(20.6f * sx, 7.3f * sy)
            lineTo(18.5f * sx, 6.5f * sy)
            lineTo(20.6f * sx, 5.7f * sy)
            close()
        }
        drawPath(star, color = if (isActive) Color(0xFFFFF4D2) else Color(0xFFE6D7B2))
        drawCircle(
            color = if (isActive) Color(0xFFF5CA69) else Color(0xFFA9A091),
            radius = 1.25f * sx,
            center = Offset(14.5f * sx, 4.4f * sy)
        )
    }
}

@Composable
private fun CenterMediaEmblem(
    isActive: Boolean,
    isFeaturedMode: Boolean,
    modifier: Modifier = Modifier
) {
    // Obsidian & Champagne-Gold Globe Medallion (fixed layout slot + GPU scale so taps never shift bounds)
    val slotSize = if (isFeaturedMode) 48.dp else 54.dp
    val targetScale = when {
        isActive -> 1.0f
        isFeaturedMode -> 45f / 48f
        else -> 51f / 54f
    }
    val emblemScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "center_media_emblem_scale"
    )
    Box(
        modifier = modifier
            .size(slotSize)
            .graphicsLayer {
                scaleX = emblemScale
                scaleY = emblemScale
            }
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFFFFF4D2),
                        Color(0xFFE7B44D),
                        Color(0xFFA7711E)
                    )
                )
            )
            .padding(if (isFeaturedMode) 2.dp else 2.2.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFF23201B),
                        Color(0xFF121114),
                        Color(0xFF060608)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(if (isFeaturedMode) 23.dp else 27.dp)) {
            val sx = size.width / 24f
            val sy = size.height / 24f
            val cx = 12f * sx
            val cy = 12.2f * sy
            val r = 8.4f * sx

            val globeBrush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFFF6DA),
                    Color(0xFFF3C35F),
                    Color(0xFFC58A2A)
                ),
                start = Offset(4f * sx, 4f * sy),
                end = Offset(20f * sx, 20f * sy)
            )

            // Subtle warm gold inner sphere glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFF5CA69).copy(alpha = if (isActive) 0.28f else 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = r
                ),
                radius = r,
                center = Offset(cx, cy)
            )

            // Outer globe ring
            drawCircle(
                brush = globeBrush,
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = 1.65f * sx)
            )

            // Vertical meridian ellipse
            drawOval(
                brush = globeBrush,
                topLeft = Offset(cx - 3.9f * sx, cy - r),
                size = Size(7.8f * sx, r * 2f),
                style = Stroke(width = 1.25f * sx)
            )

            // Center vertical meridian axis
            drawLine(
                brush = globeBrush,
                start = Offset(cx, cy - r),
                end = Offset(cx, cy + r),
                strokeWidth = 1.0f * sx
            )

            // Horizontal equator line
            drawLine(
                brush = globeBrush,
                start = Offset(cx - r, cy),
                end = Offset(cx + r, cy),
                strokeWidth = 1.3f * sx
            )

            // Upper & lower latitude arcs
            val upperLat = Path().apply {
                moveTo(cx - 7.1f * sx, cy - 4.4f * sy)
                quadraticTo(cx, cy - 2.9f * sy, cx + 7.1f * sx, cy - 4.4f * sy)
            }
            drawPath(upperLat, brush = globeBrush, style = Stroke(width = 1.1f * sx, cap = StrokeCap.Round))

            val lowerLat = Path().apply {
                moveTo(cx - 7.1f * sx, cy + 4.4f * sy)
                quadraticTo(cx, cy + 2.9f * sy, cx + 7.1f * sx, cy + 4.4f * sy)
            }
            drawPath(lowerLat, brush = globeBrush, style = Stroke(width = 1.1f * sx, cap = StrokeCap.Round))

            // Signature HIRAYA 4-point star glint at upper-right rim
            val star = Path().apply {
                moveTo(18.6f * sx, 2.2f * sy)
                lineTo(19.2f * sx, 3.8f * sy)
                lineTo(20.8f * sx, 4.4f * sy)
                lineTo(19.2f * sx, 5.0f * sy)
                lineTo(18.6f * sx, 6.6f * sy)
                lineTo(18.0f * sx, 5.0f * sy)
                lineTo(16.4f * sx, 4.4f * sy)
                lineTo(18.0f * sx, 3.8f * sy)
                close()
            }
            drawPath(star, color = Color(0xFFFFF4D2))
        }
    }
}

@Composable
private fun ChatsBubbleVectorIcon(
    isActive: Boolean,
    dotColor: Color
) {
    Canvas(modifier = Modifier.size(23.dp)) {
        val sx = size.width / 28f
        val sy = size.height / 28f
        val brush = Brush.linearGradient(
            colors = if (isActive) {
                listOf(Color(0xFFFFF4D2), Color(0xFFF3C35F), Color(0xFFC58A2A))
            } else {
                listOf(Color(0xFFC8BFA9), Color(0xFF8E8577))
            },
            start = Offset(4f * sx, 4f * sy),
            end = Offset(24f * sx, 22f * sy)
        )
        val bubble = Path().apply {
            moveTo(7.8f * sx, 4.2f * sy)
            lineTo(20.2f * sx, 4.2f * sy)
            quadraticTo(23.4f * sx, 4.2f * sy, 23.4f * sx, 7.4f * sy)
            lineTo(23.4f * sx, 16.2f * sy)
            quadraticTo(23.4f * sx, 19.4f * sy, 20.2f * sx, 19.4f * sy)
            lineTo(12.2f * sx, 19.4f * sy)
            lineTo(6.6f * sx, 23.4f * sy)
            quadraticTo(5.6f * sx, 24.0f * sy, 5.6f * sx, 22.3f * sy)
            lineTo(5.6f * sx, 19.2f * sy)
            quadraticTo(4.6f * sx, 18.4f * sy, 4.6f * sx, 16.2f * sy)
            lineTo(4.6f * sx, 7.4f * sy)
            quadraticTo(4.6f * sx, 4.2f * sy, 7.8f * sx, 4.2f * sy)
            close()
        }
        drawPath(bubble, brush = brush)
        drawCircle(dotColor, radius = 1.45f * sx, center = Offset(9.8f * sx, 11.8f * sy))
        drawCircle(dotColor, radius = 1.45f * sx, center = Offset(14.0f * sx, 11.8f * sy))
        drawCircle(dotColor, radius = 1.45f * sx, center = Offset(18.2f * sx, 11.8f * sy))
    }
}

@Composable
private fun MeProfileVectorIcon(
    isActive: Boolean
) {
    Canvas(modifier = Modifier.size(23.dp)) {
        val sx = size.width / 28f
        val sy = size.height / 28f
        val strokeColor = if (isActive) Color(0xFFF5CA69) else Color(0xFFB8AF9F)
        val crownColor = if (isActive) Color(0xFFFFF2CA) else Color(0xFFD6C59E)

        // Refined 3-point HIRAYA crown crest with center jewel above head
        val tiaraPath = Path().apply {
            moveTo(9.4f * sx, 5.8f * sy)
            lineTo(11.0f * sx, 2.9f * sy)
            lineTo(14.0f * sx, 4.8f * sy)
            lineTo(17.0f * sx, 2.9f * sy)
            lineTo(18.6f * sx, 5.8f * sy)
            close()
        }
        drawPath(
            tiaraPath,
            color = crownColor,
            style = Stroke(width = 1.55f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(
            color = crownColor,
            radius = 0.9f * sx,
            center = Offset(14f * sx, 2.3f * sy)
        )

        drawCircle(
            color = strokeColor,
            radius = 4.1f * sx,
            center = Offset(14f * sx, 11.2f * sy),
            style = Stroke(width = 2.0f * sx)
        )
        val shoulderPath = Path().apply {
            moveTo(5.8f * sx, 23.4f * sy)
            cubicTo(6.5f * sx, 17.6f * sy, 21.5f * sx, 17.6f * sy, 22.2f * sx, 23.4f * sy)
        }
        drawPath(
            shoulderPath,
            color = strokeColor,
            style = Stroke(width = 2.05f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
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
        containerColor = Color.Black,
        contentColor = HirayaTextPrimary
    ) {
        Spacer(Modifier.height(12.dp))
        HirayaMainTab.entries.forEach { tab ->
            NavigationRailItem(
                selected = tab == activeTab,
                onClick = { onSelectTab(tab) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = Color(0xFFF5CA69),
                    selectedTextColor = Color(0xFFF5CA69),
                    indicatorColor = Color(0xFF1D1912),
                    unselectedIconColor = HirayaTextMuted,
                    unselectedTextColor = HirayaTextMuted
                ),
                icon = {
                    BadgedBox(
                        badge = {
                            if (tab == HirayaMainTab.CHATS && unreadChatsCount > 0) {
                                Badge(containerColor = Color(0xFFE7B54F)) {
                                    Text(unreadChatsCount.toString(), color = Color(0xFF14110A), fontSize = 9.sp)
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
        color = Color(0xFF141418),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, HirayaChampagneGold.copy(alpha = 0.48f)),
        shadowElevation = 4.dp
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
    var query by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf(query.trim()) }
    androidx.compose.runtime.LaunchedEffect(query) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            debouncedQuery = ""
        } else {
            kotlinx.coroutines.delay(100L)
            debouncedQuery = trimmed
        }
    }

    val matchedRooms = remember(debouncedQuery, liveRooms) {
        if (debouncedQuery.isEmpty()) liveRooms.take(6)
        else liveRooms.filter {
            it.title.contains(debouncedQuery, ignoreCase = true) ||
                it.hostName.contains(debouncedQuery, ignoreCase = true) ||
                it.hostBigoId.contains(debouncedQuery, ignoreCase = true)
        }.take(12)
    }

    val matchedMembers = remember(debouncedQuery, members) {
        if (debouncedQuery.isEmpty()) members.take(8)
        else members.filter {
            it.displayName.contains(debouncedQuery, ignoreCase = true) ||
                it.username.contains(debouncedQuery, ignoreCase = true) ||
                it.bigoId.contains(debouncedQuery, ignoreCase = true)
        }.take(20)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = immersiveDialogProperties(usePlatformDefaultWidth = false)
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
                                style = MaterialTheme.typography.labelMedium.copy(color = HirayaChampagneGold)
                            )
                        }
                        items(
                            items = matchedRooms,
                            key = { "room_${it.id}" },
                            contentType = { "search_room_row" }
                        ) { room ->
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
                                style = MaterialTheme.typography.labelMedium.copy(color = HirayaSkyBlue)
                            )
                        }
                        items(
                            items = matchedMembers,
                            key = { "mem_${it.uid}" },
                            contentType = { "search_member_row" }
                        ) { m ->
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
        containerColor = Color(0xFF0E0E11),
        contentWindowInsets = { stableModalBottomSheetWindowInsets() }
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
                    items(
                        items = notifications,
                        key = { it.id },
                        contentType = { "notification_row" }
                    ) { item ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNotificationClick(item) },
                            color = if (item.read) Color(0xFF141418) else Color(0xFF1B1914),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (item.read) Color(0xFF282830) else HirayaChampagneGold.copy(alpha = 0.60f)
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
