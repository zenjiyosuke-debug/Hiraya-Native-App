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
                    .statusBarsPadding()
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
                                HirayaFeaturedNavBackground.copy(alpha = 0.85f),
                                HirayaFeaturedNavBackground.copy(alpha = 0.42f),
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
                                    Badge(containerColor = HirayaPink) {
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
                    color = HirayaBorder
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
            horizontalArrangement = Arrangement.spacedBy(18.dp)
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
                    containerColor = HirayaSurface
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
                                    color = if (selected) HirayaPink else HirayaTextPrimary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                            },
                            trailingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = HirayaPink,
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
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = "Rankings and Events",
                    tint = if (useGoldDarkSurfaceInk) Color(0xFFF5CA69) else HirayaChampagneGold,
                    modifier = Modifier.size(21.dp)
                )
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
    val textColor = when {
        useGoldDarkSurfaceInk && active -> Color(0xFFFFF5DF)
        useGoldDarkSurfaceInk -> Color(0xFFD3C9B6)
        active -> HirayaTextPrimary
        else -> HirayaTextSecondary
    }
    val textShadow = if (useGoldDarkSurfaceInk) {
        Shadow(
            color = Color.Black.copy(alpha = if (active) 0.85f else 0.75f),
            offset = Offset(0f, 1.2f),
            blurRadius = 6f
        )
    } else {
        null
    }
    val indicatorBrush = if (useGoldDarkSurfaceInk) {
        Brush.horizontalGradient(listOf(Color(0xFFF7D57E), Color(0xFFFFF2CF), Color(0xFFD69F3A)))
    } else {
        Brush.horizontalGradient(listOf(HirayaPink, HirayaPinkSoft))
    }

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = TextStyle(
                    fontSize = if (active) 16.sp else 14.5.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                    color = textColor,
                    shadow = textShadow
                ),
                maxLines = 1
            )
            if (showChevron) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "More discovery modes",
                    tint = textColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(if (active) 22.dp else 0.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(999.dp))
                .then(
                    if (active) Modifier.background(indicatorBrush)
                    else Modifier.background(Color.Transparent)
                )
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
    val isGoldObsidianBar = isDiscoveryHome && !isFeaturedMode
    val barColor = when {
        isFeaturedMode -> HirayaFeaturedNavBackground.copy(alpha = 0.94f)
        isGoldObsidianBar -> Color(0xFF1A191C)
        else -> Color(0xEB18191D)
    }
    val dividerColor = if (isGoldObsidianBar) Color(0x52E7BF68) else HirayaBorder
    val activeLabelColor = if (isGoldObsidianBar) Color(0xFFF5CA69) else HirayaPink
    val inactiveLabelColor = if (isGoldObsidianBar) Color(0xFFA9A091) else HirayaTextMuted

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isGoldObsidianBar) {
                    Modifier.background(
                        Brush.verticalGradient(
                            listOf(Color(0xEB232225), Color(0xFA141316))
                        )
                    )
                } else {
                    Modifier.background(barColor)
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
                .navigationBarsPadding()
                .height(62.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // 1. Live (Gold-arch Stage Pavilion)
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
                    cutoutFill = barColor,
                    isGoldTheme = isGoldObsidianBar
                )
            }

            // 2. Party (Gold Silk Ribbon & Star Sparkle Popper)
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
                        isActive = activeTab == HirayaMainTab.PARTY,
                        isGoldTheme = isGoldObsidianBar
                    )
                    if (hasActiveLiveRoom) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 3.dp, y = (-1).dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (isGoldObsidianBar) Color(0xFFF5CA69) else HirayaPink)
                        )
                    }
                }
            }

            // 3. Center Emblem -> Media Feed (Obsidian & Champagne-Gold Crown + Star Sparkle matching top logo)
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

            // 4. Chats (Champagne-Gold Speech Bubble)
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
                        dotColor = barColor,
                        isGoldTheme = isGoldObsidianBar
                    )
                    if (unreadChatsCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 9.dp, y = (-4).dp)
                                .defaultMinSize(minWidth = 17.dp)
                                .height(15.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFFD99A2E))
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (unreadChatsCount > 99) "99+" else unreadChatsCount.toString(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF141210),
                                lineHeight = 10.sp
                            )
                        }
                    }
                }
            }

            // 5. Me (Gold-Crowned Silhouette matching princess & crown motif)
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
                        isActive = activeTab == HirayaMainTab.ME,
                        isGoldTheme = isGoldObsidianBar
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 3.dp, y = (-1).dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (isGoldObsidianBar) Color(0xFFF5CA69) else HirayaPink)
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
    underlineColor: Color = HirayaPink,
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
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = labelColor,
            lineHeight = 12.sp,
            maxLines = 1
        )
        if (showUnderline) {
            Spacer(Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .width(16.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(underlineColor)
            )
        }
    }
}

@Composable
private fun LiveHouseVectorIcon(
    isActive: Boolean,
    cutoutFill: Color,
    isGoldTheme: Boolean = false
) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val sx = size.width / 28f
        val sy = size.height / 28f
        val brush = when {
            isActive && isGoldTheme -> Brush.linearGradient(
                colors = listOf(Color(0xFFFFF2CA), Color(0xFFE0A43B)),
                start = Offset(4f * sx, 3f * sy),
                end = Offset(24f * sx, 25f * sy)
            )
            isActive -> Brush.linearGradient(
                colors = listOf(HirayaPinkSoft, HirayaPink),
                start = Offset(4f * sx, 3f * sy),
                end = Offset(24f * sx, 25f * sy)
            )
            isGoldTheme -> Brush.linearGradient(
                colors = listOf(Color(0xFFC2B9AA), Color(0xFF8E8577)),
                start = Offset(4f * sx, 3f * sy),
                end = Offset(24f * sx, 25f * sy)
            )
            else -> Brush.linearGradient(
                colors = listOf(HirayaTextSecondary, HirayaTextMuted),
                start = Offset(4f * sx, 3f * sy),
                end = Offset(24f * sx, 25f * sy)
            )
        }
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
private fun PartyPopperVectorIcon(
    isActive: Boolean,
    isGoldTheme: Boolean = false
) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val sx = size.width / 28f
        val sy = size.height / 28f
        val coneBrush = Brush.linearGradient(
            colors = when {
                isActive && isGoldTheme -> listOf(Color(0xFFFFF2CA), Color(0xFFE0A43B))
                isActive -> listOf(HirayaPinkSoft, HirayaPink)
                isGoldTheme -> listOf(Color(0xFFC2B9AA), Color(0xFF8E8577))
                else -> listOf(HirayaTextSecondary, HirayaTextMuted)
            },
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

        val goldSilkArc = Path().apply {
            moveTo(14f * sx, 7.5f * sy)
            quadraticTo(16.8f * sx, 5.2f * sy, 19.5f * sx, 7.6f * sy)
        }
        drawPath(
            goldSilkArc,
            color = if (isActive || isGoldTheme) Color(0xFFF4C869) else HirayaPink,
            style = Stroke(width = 2f * sx, cap = StrokeCap.Round)
        )

        val pearlRibbon = Path().apply {
            moveTo(19.5f * sx, 11.5f * sy)
            quadraticTo(22f * sx, 10.8f * sy, 23.5f * sx, 14f * sy)
        }
        drawPath(
            pearlRibbon,
            color = if (isGoldTheme) Color(0xFFFFF0C8) else HirayaSkyBlue,
            style = Stroke(width = 2f * sx, cap = StrokeCap.Round)
        )

        // 4-point star sparkle echoing top HIRAYA banner
        val star = Path().apply {
            moveTo(21.2f * sx, 4.2f * sy)
            lineTo(22.0f * sx, 6.2f * sy)
            lineTo(24.0f * sx, 7.0f * sy)
            lineTo(22.0f * sx, 7.8f * sy)
            lineTo(21.2f * sx, 9.8f * sy)
            lineTo(20.4f * sx, 7.8f * sy)
            lineTo(18.4f * sx, 7.0f * sy)
            lineTo(20.4f * sx, 6.2f * sy)
            close()
        }
        drawPath(star, color = Color(0xFFFFE7A1))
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
                .size(44.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(listOf(HirayaSkyBlue, HirayaPink))
                )
                .padding(2.dp)
                .clip(CircleShape)
                .background(HirayaSurface),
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
                drawPath(playPath, color = HirayaPinkSoft)
            }
        }
    } else {
        // Obsidian & Champagne-Gold Royal Crown + Shooting Star Sparkle Orb mirroring top HIRAYA logo
        Box(
            modifier = modifier
                .size(if (isActive) 54.dp else 51.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFFFFF2C8),
                            Color(0xFFE7B44D),
                            Color(0xFFA7711E)
                        )
                    )
                )
                .padding(2.2.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF282420),
                            Color(0xFF141316),
                            Color(0xFF0A090B)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(26.dp)) {
                val sx = size.width / 24f
                val sy = size.height / 24f

                val crownBrush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFF4D2),
                        Color(0xFFF3C35F),
                        Color(0xFFC58A2A)
                    ),
                    start = Offset(4f * sx, 8f * sy),
                    end = Offset(20f * sx, 20f * sy)
                )

                // 5-point royal crown matching top-left HIRAYA crown emblem
                val crownPath = Path().apply {
                    moveTo(4.4f * sx, 18.8f * sy)
                    lineTo(3.2f * sx, 10.6f * sy)
                    lineTo(7.4f * sx, 14.0f * sy)
                    lineTo(12.0f * sx, 8.2f * sy)
                    lineTo(16.6f * sx, 14.0f * sy)
                    lineTo(20.8f * sx, 10.6f * sy)
                    lineTo(19.6f * sx, 18.8f * sy)
                    close()
                }
                drawPath(crownPath, brush = crownBrush)

                // Inner center triangle/gemstone detail on crown
                val gemPath = Path().apply {
                    moveTo(12f * sx, 12.6f * sy)
                    lineTo(13.8f * sx, 15.6f * sy)
                    lineTo(10.2f * sx, 15.6f * sy)
                    close()
                }
                drawPath(gemPath, color = Color(0xFF161416))

                // Crown tip pearls
                drawCircle(color = Color(0xFFFFF2CA), radius = 1.0f * sx, center = Offset(3.2f * sx, 10.2f * sy))
                drawCircle(color = Color(0xFFFFF2CA), radius = 1.2f * sx, center = Offset(12.0f * sx, 7.6f * sy))
                drawCircle(color = Color(0xFFFFF2CA), radius = 1.0f * sx, center = Offset(20.8f * sx, 10.2f * sy))

                // Delicate golden arc & 4-point star sparkle above crown (echoing top-left HIRAYA star arc)
                val arcPath = Path().apply {
                    moveTo(6.4f * sx, 6.2f * sy)
                    quadraticTo(11.5f * sx, 3.6f * sy, 16.5f * sx, 5.2f * sy)
                }
                drawPath(
                    arcPath,
                    color = Color(0xFFF6CF76),
                    style = Stroke(width = 1.1f * sx, cap = StrokeCap.Round)
                )
                val star = Path().apply {
                    moveTo(17.5f * sx, 2.4f * sy)
                    lineTo(18.2f * sx, 4.4f * sy)
                    lineTo(20.2f * sx, 5.1f * sy)
                    lineTo(18.2f * sx, 5.8f * sy)
                    lineTo(17.5f * sx, 7.8f * sy)
                    lineTo(16.8f * sx, 5.8f * sy)
                    lineTo(14.8f * sx, 5.1f * sy)
                    lineTo(16.8f * sx, 4.4f * sy)
                    close()
                }
                drawPath(star, color = Color(0xFFFFF4D2))
            }
        }
    }
}

@Composable
private fun ChatsBubbleVectorIcon(
    isActive: Boolean,
    dotColor: Color,
    isGoldTheme: Boolean = false
) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val sx = size.width / 28f
        val sy = size.height / 28f
        val brush = Brush.linearGradient(
            colors = when {
                isActive && isGoldTheme -> listOf(Color(0xFFFFF2CA), Color(0xFFE0A43B))
                isActive -> listOf(HirayaPinkSoft, HirayaPink)
                isGoldTheme -> listOf(Color(0xFFC2B9AA), Color(0xFF8E8577))
                else -> listOf(HirayaTextSecondary, HirayaTextMuted)
            },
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
private fun MeProfileVectorIcon(
    isActive: Boolean,
    isGoldTheme: Boolean = false
) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val sx = size.width / 28f
        val sy = size.height / 28f
        val strokeColor = when {
            isActive && isGoldTheme -> Color(0xFFF5CA69)
            isActive -> HirayaPink
            isGoldTheme -> Color(0xFFB3AA9B)
            else -> HirayaTextSecondary
        }
        // Subtle gold 3-point royal crown crest above head matching top crown
        val tiaraPath = Path().apply {
            moveTo(9.8f * sx, 5.2f * sy)
            lineTo(11.3f * sx, 2.8f * sy)
            lineTo(14f * sx, 4.4f * sy)
            lineTo(16.7f * sx, 2.8f * sy)
            lineTo(18.2f * sx, 5.2f * sy)
        }
        drawPath(
            tiaraPath,
            color = if (isActive || isGoldTheme) Color(0xFFF4C869) else strokeColor.copy(alpha = 0.85f),
            style = Stroke(width = 1.6f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(
            color = strokeColor,
            radius = 4.2f * sx,
            center = Offset(14f * sx, 10.6f * sy),
            style = Stroke(width = 2.0f * sx)
        )
        val shoulderPath = Path().apply {
            moveTo(5.8f * sx, 23.2f * sy)
            cubicTo(6.4f * sx, 17.6f * sy, 21.6f * sx, 17.6f * sy, 22.2f * sx, 23.2f * sy)
        }
        drawPath(
            shoulderPath,
            color = strokeColor,
            style = Stroke(width = 2.0f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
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
                    selectedIconColor = HirayaPink,
                    selectedTextColor = HirayaPink,
                    indicatorColor = HirayaSurfaceElevated,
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
        color = HirayaSurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, HirayaSkyBlue.copy(alpha = 0.48f)),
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
                                style = MaterialTheme.typography.labelMedium.copy(color = HirayaChampagneGold)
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
                                style = MaterialTheme.typography.labelMedium.copy(color = HirayaSkyBlue)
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
                                if (item.read) HirayaBorder else HirayaPink.copy(alpha = 0.55f)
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
