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
                // Top-right Search / Notification glass circles letting img_discover_bg HIRAYA art shine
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
                            modifier = Modifier.testTag("topbar_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search creators and rooms",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        HeaderCircleActionButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("topbar_notifications_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = "Notifications",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                                if (unreadNotifications > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 3.dp, y = (-3).dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(HirayaPink)
                                            .border(1.dp, HirayaVoid, CircleShape)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(64.dp))

                // Translucent smoky band: Follow | Popular | Featured v | PK | Trophy
                DiscoveryNavTabBar(
                    activeDiscoveryTab = activeDiscoveryTab,
                    featuredMenuOpen = featuredMenuOpen,
                    activeCategory = activeCategory,
                    onToggleFeaturedMenu = { featuredMenuOpen = !featuredMenuOpen },
                    onDismissFeaturedMenu = { featuredMenuOpen = false },
                    onSelectDiscoveryTab = onSelectDiscoveryTab,
                    onSelectCategory = onSelectCategory,
                    onOpenEvents = onOpenEvents,
                    modifier = Modifier.background(Color(0x6E18191E))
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
    content: @Composable () -> Unit
) {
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
                .background(Color(0x6B22293E))
                .border(0.75.dp, Color.White.copy(alpha = 0.20f), CircleShape),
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
    modifier: Modifier = Modifier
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
                modifier = Modifier.testTag("discovery_tab_follow")
            )
            DiscoveryTabPill(
                label = "Popular",
                active = activeDiscoveryTab == DiscoveryTab.POPULAR,
                onClick = { onSelectDiscoveryTab(DiscoveryTab.POPULAR) },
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
                modifier = Modifier.testTag("discovery_tab_pk")
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(16.dp)
                    .background(Color.White.copy(alpha = 0.14f))
            )
            IconButton(
                onClick = onOpenEvents,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("topbar_rankings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = "Rankings and Events",
                    tint = HirayaChampagneGold,
                    modifier = Modifier.size(20.dp)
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
    showChevron: Boolean = false
) {
    val textColor = if (active) HirayaTextPrimary else HirayaTextSecondary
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
                fontSize = if (active) 16.sp else 14.5.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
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
                .background(if (active) HirayaPink else Color.Transparent)
        )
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
        HirayaFeaturedNavBackground.copy(alpha = 0.94f)
    } else {
        Color(0xEB18191D)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(barColor)
    ) {
        HorizontalDivider(
            thickness = 0.75.dp,
            color = HirayaBorder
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
            // 1. Live (House)
            BottomNavTabItem(
                label = "Live",
                selected = activeTab == HirayaMainTab.LIVE,
                showUnderline = activeTab == HirayaMainTab.LIVE,
                labelColor = if (activeTab == HirayaMainTab.LIVE) HirayaPink else HirayaTextMuted,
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

            // 2. Party (Confetti Popper)
            BottomNavTabItem(
                label = "Party",
                selected = activeTab == HirayaMainTab.PARTY,
                showUnderline = activeTab == HirayaMainTab.PARTY,
                labelColor = if (activeTab == HirayaMainTab.PARTY) HirayaPink else HirayaTextMuted,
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
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(HirayaPink)
                        )
                    }
                }
            }

            // 3. Center Emblem -> Media Feed (Raised Gift/Feed center emblem)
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

            // 4. Chats (Speech bubble + unread soft pink pill)
            BottomNavTabItem(
                label = "Chats",
                selected = activeTab == HirayaMainTab.CHATS,
                showUnderline = activeTab == HirayaMainTab.CHATS,
                labelColor = if (activeTab == HirayaMainTab.CHATS) HirayaPink else HirayaTextMuted,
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
                                .background(HirayaPinkDeep)
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (unreadChatsCount > 99) "99+" else unreadChatsCount.toString(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                lineHeight = 10.sp
                            )
                        }
                    }
                }
            }

            // 5. Me (Clean Person Silhouette)
            BottomNavTabItem(
                label = "Me",
                selected = activeTab == HirayaMainTab.ME,
                showUnderline = activeTab == HirayaMainTab.ME,
                labelColor = if (activeTab == HirayaMainTab.ME) HirayaPink else HirayaTextMuted,
                onClick = { onSelectTab(HirayaMainTab.ME) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bottom_nav_me")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    MeProfileVectorIcon(isActive = activeTab == HirayaMainTab.ME)
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 3.dp, y = (-1).dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(HirayaPink)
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
                    .background(HirayaPink)
            )
        }
    }
}

@Composable
private fun LiveHouseVectorIcon(
    isActive: Boolean,
    cutoutFill: Color
) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val sx = size.width / 28f
        val sy = size.height / 28f
        val brush = if (isActive) {
            Brush.linearGradient(
                colors = listOf(HirayaPinkSoft, HirayaPink),
                start = Offset(4f * sx, 3f * sy),
                end = Offset(24f * sx, 25f * sy)
            )
        } else {
            Brush.linearGradient(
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
private fun PartyPopperVectorIcon(isActive: Boolean) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val sx = size.width / 28f
        val sy = size.height / 28f
        val coneBrush = Brush.linearGradient(
            colors = if (isActive) listOf(HirayaPinkSoft, HirayaPink) else listOf(HirayaTextSecondary, HirayaTextMuted),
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
            color = if (isActive) HirayaPink else HirayaSkyBlue,
            style = Stroke(width = 2f * sx, cap = StrokeCap.Round)
        )

        val blueRibbon = Path().apply {
            moveTo(19.5f * sx, 11.5f * sy)
            quadraticTo(22f * sx, 10.8f * sy, 23.5f * sx, 14f * sy)
        }
        drawPath(
            blueRibbon,
            color = HirayaSkyBlue,
            style = Stroke(width = 2f * sx, cap = StrokeCap.Round)
        )

        drawCircle(
            color = HirayaPinkSoft,
            radius = 1.5f * sx,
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
        Box(
            modifier = modifier
                .size(if (isActive) 52.dp else 50.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(listOf(Color(0xFF81B9FF), Color(0xFFBAACFF), HirayaPinkSoft))
                )
                .padding(2.2.dp)
                .clip(CircleShape)
                .background(Color(0xFF282D56)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(23.dp)) {
                val sx = size.width / 24f
                val sy = size.height / 24f
                val boxBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFFA5D5), HirayaPink),
                    start = Offset(4f * sx, 8f * sy),
                    end = Offset(20f * sx, 20f * sy)
                )
                drawRoundRect(
                    brush = boxBrush,
                    topLeft = Offset(4f * sx, 10.2f * sy),
                    size = Size(16f * sx, 10.2f * sy),
                    cornerRadius = CornerRadius(2.4f * sx, 2.4f * sy)
                )
                drawRoundRect(
                    color = Color(0xFFFFCBE5),
                    topLeft = Offset(2.8f * sx, 6.8f * sy),
                    size = Size(18.4f * sx, 3.6f * sy),
                    cornerRadius = CornerRadius(1.4f * sx, 1.4f * sy)
                )
                drawRect(
                    color = Color(0xFFFFE5F2),
                    topLeft = Offset(10.7f * sx, 6.8f * sy),
                    size = Size(2.6f * sx, 13.6f * sy)
                )
                val bowPath = Path().apply {
                    moveTo(12f * sx, 6.8f * sy)
                    cubicTo(9.2f * sx, 3.6f * sy, 6.5f * sx, 4.8f * sy, 8.0f * sx, 6.8f * sy)
                    close()
                    moveTo(12f * sx, 6.8f * sy)
                    cubicTo(14.8f * sx, 3.6f * sy, 17.5f * sx, 4.8f * sy, 16.0f * sx, 6.8f * sy)
                    close()
                }
                drawPath(bowPath, color = Color(0xFFFFD8EC))
            }
        }
    }
}

@Composable
private fun ChatsBubbleVectorIcon(
    isActive: Boolean,
    dotColor: Color
) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val sx = size.width / 28f
        val sy = size.height / 28f
        val brush = Brush.linearGradient(
            colors = if (isActive) {
                listOf(HirayaPinkSoft, HirayaPink)
            } else {
                listOf(HirayaTextSecondary, HirayaTextMuted)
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
private fun MeProfileVectorIcon(isActive: Boolean) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val sx = size.width / 28f
        val sy = size.height / 28f
        val strokeColor = if (isActive) HirayaPink else HirayaTextSecondary
        drawCircle(
            color = strokeColor,
            radius = 4.5f * sx,
            center = Offset(14f * sx, 9f * sy),
            style = Stroke(width = 2.1f * sx)
        )
        val shoulderPath = Path().apply {
            moveTo(5.5f * sx, 22.5f * sy)
            cubicTo(6f * sx, 16.8f * sy, 22f * sx, 16.8f * sy, 22.5f * sx, 22.5f * sy)
        }
        drawPath(
            shoulderPath,
            color = strokeColor,
            style = Stroke(width = 2.1f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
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
