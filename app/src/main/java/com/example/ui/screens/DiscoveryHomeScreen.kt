package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.catalog.HirayaCatalogs
import com.example.data.model.DiscoveryCategory
import com.example.data.model.DiscoveryTab
import com.example.data.model.FollowRelation
import com.example.data.model.HirayaEvent
import com.example.data.model.LiveRoom
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.PkBattle
import com.example.data.model.UserAccount
import com.example.ui.components.CountryFlagBadge
import com.example.ui.components.DiscoveryCardVariant
import com.example.ui.components.ExploreCountryOption
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.HirayaExploreCountries
import com.example.ui.components.HirayaGradientButton
import com.example.ui.components.HirayaImage
import com.example.ui.components.LiveBadge
import com.example.ui.components.LiveStreamCard
import com.example.ui.components.NeonBorderCard
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaCyan
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextPrimary
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVoid
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DiscoveryHomeScreen(
    account: UserAccount,
    activeTab: DiscoveryTab,
    activeCategory: DiscoveryCategory,
    selectedCountry: String,
    selectedCity: String,
    liveRooms: List<LiveRoom>,
    members: List<MemberDirectoryProfile>,
    follows: List<FollowRelation>,
    events: List<HirayaEvent>,
    pkBattles: List<PkBattle>,
    onSelectTab: (DiscoveryTab) -> Unit,
    onSelectCategory: (DiscoveryCategory) -> Unit,
    onSelectCountry: (String) -> Unit,
    onSelectCity: (String) -> Unit,
    onDetectGpsLocation: () -> Unit,
    onEnterRoom: (LiveRoom) -> Unit,
    onOpenLiveSetup: () -> Unit,
    onOpenMemberProfile: (MemberDirectoryProfile) -> Unit,
    onOpenEvents: () -> Unit,
    onOpenFamilyDirectory: () -> Unit,
    showInlineTabs: Boolean = false,
    nonFeaturedTopPadding: Dp = 0.dp
) {
    val scope = rememberCoroutineScope()
    val tabs = DiscoveryTab.entries
    val pagerState = rememberPagerState(initialPage = activeTab.ordinal, pageCount = { tabs.size })

    LaunchedEffect(activeTab) {
        if (pagerState.currentPage != activeTab.ordinal && !pagerState.isScrollInProgress) {
            pagerState.animateScrollToPage(activeTab.ordinal)
        }
    }

    LaunchedEffect(pagerState.settledPage) {
        val settledTab = tabs[pagerState.settledPage]
        if (settledTab != activeTab) {
            onSelectTab(settledTab)
        }
    }

    val followingIds = remember(follows, account.uid) {
        follows.filter { it.followerUid == account.uid }.map { it.targetUid }.toSet()
    }
    val memberByUid = remember(members) { members.associateBy { it.uid } }

    val sortedRooms = remember(liveRooms) {
        liveRooms.sortedWith(
            compareByDescending<LiveRoom> { it.heatScore }
                .thenByDescending { it.diamondScore }
        )
    }

    val filteredRooms = remember(sortedRooms, activeCategory) {
        if (activeCategory == DiscoveryCategory.ALL) sortedRooms
        else if (activeCategory == DiscoveryCategory.PK) {
            sortedRooms.filter { it.pkBattleId.isNotBlank() || it.category.equals("PK", true) }
        } else {
            sortedRooms.filter {
                it.category.equals(activeCategory.label, true) ||
                    it.title.contains(activeCategory.label, true)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HirayaVoid)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (showInlineTabs) {
                ScrollableTabRow(
                    selectedTabIndex = pagerState.currentPage,
                    containerColor = HirayaVoid,
                    contentColor = HirayaTextPrimary,
                    edgePadding = 12.dp,
                    divider = {},
                    modifier = Modifier.padding(top = nonFeaturedTopPadding)
                ) {
                    tabs.forEachIndexed { idx, tab ->
                        val selected = pagerState.currentPage == idx
                        Tab(
                            selected = selected,
                            onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                            modifier = Modifier.testTag("discovery_tab_${tab.name.lowercase()}"),
                            text = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) HirayaGold else HirayaTextSecondary
                                    )
                                )
                            }
                        )
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { page ->
                val tabForPage = tabs[page]
                val pageTopModifier = if (!showInlineTabs && tabForPage != DiscoveryTab.FEATURED) {
                    Modifier.padding(top = nonFeaturedTopPadding)
                } else {
                    Modifier
                }

                Box(modifier = Modifier.fillMaxSize().then(pageTopModifier)) {
                    when (tabForPage) {
                        DiscoveryTab.FOLLOW -> FollowDiscoveryPage(
                            followingRooms = sortedRooms.filter { it.hostUid in followingIds },
                            memberByUid = memberByUid,
                            suggestedCreators = members.filter { it.uid != account.uid }.take(14),
                            onEnterRoom = onEnterRoom,
                            onOpenMember = onOpenMemberProfile,
                            onGoPopular = {
                                scope.launch { pagerState.animateScrollToPage(DiscoveryTab.POPULAR.ordinal) }
                            }
                        )

                        DiscoveryTab.POPULAR -> PopularDiscoveryPage(
                            liveRooms = filteredRooms,
                            memberByUid = memberByUid,
                            members = members,
                            events = events,
                            pkBattles = pkBattles,
                            activeCategory = activeCategory,
                            onSelectCategory = onSelectCategory,
                            onEnterRoom = onEnterRoom,
                            onOpenMember = onOpenMemberProfile,
                            onOpenEvents = onOpenEvents,
                            onOpenFamilyDirectory = onOpenFamilyDirectory,
                            onOpenLiveSetup = onOpenLiveSetup
                        )

                        DiscoveryTab.FEATURED -> FeaturedSwipePage(
                            rooms = filteredRooms,
                            activeCategory = activeCategory,
                            topOverlayPadding = if (showInlineTabs) 10.dp else nonFeaturedTopPadding.coerceAtLeast(48.dp),
                            onSelectCategory = onSelectCategory,
                            onEnterRoom = onEnterRoom,
                            onOpenLiveSetup = onOpenLiveSetup
                        )

                        DiscoveryTab.EXPLORE -> ExploreDiscoveryPage(
                            selectedCountry = selectedCountry,
                            liveRooms = sortedRooms,
                            memberByUid = memberByUid,
                            members = members,
                            onSelectCountry = onSelectCountry,
                            onEnterRoom = onEnterRoom,
                            onOpenMember = onOpenMemberProfile
                        )

                        DiscoveryTab.NEARBY -> NearbyDiscoveryPage(
                            selectedCity = selectedCity,
                            liveRooms = sortedRooms,
                            memberByUid = memberByUid,
                            members = members,
                            onSelectCity = onSelectCity,
                            onDetectGps = onDetectGpsLocation,
                            onEnterRoom = onEnterRoom,
                            onOpenMember = onOpenMemberProfile
                        )
                    }
                }
            }
        }

        // Single Floating Go Live Camera CTA (hidden during Featured immersive mode)
        if (activeTab != DiscoveryTab.FEATURED) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 14.dp)
                    .clickable(onClick = onOpenLiveSetup)
                    .testTag("go_live_fab"),
                shape = RoundedCornerShape(999.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.60f)),
                shadowElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                listOf(HirayaViolet, HirayaMagenta, Color(0xFFF59E0B))
                            )
                        )
                        .padding(start = 10.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f))
                            .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = "Go Live",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "Go Live",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun PopularDiscoveryPage(
    liveRooms: List<LiveRoom>,
    memberByUid: Map<String, MemberDirectoryProfile>,
    members: List<MemberDirectoryProfile>,
    events: List<HirayaEvent>,
    pkBattles: List<PkBattle>,
    activeCategory: DiscoveryCategory,
    onSelectCategory: (DiscoveryCategory) -> Unit,
    onEnterRoom: (LiveRoom) -> Unit,
    onOpenMember: (MemberDirectoryProfile) -> Unit,
    onOpenEvents: () -> Unit,
    onOpenFamilyDirectory: () -> Unit,
    onOpenLiveSetup: () -> Unit
) {
    val bannerKeys = remember {
        listOf(
            "drawable://hiraya_hero_banner_1",
            "drawable://hiraya_hero_banner_2",
            "drawable://hiraya_hero_banner_3",
            "drawable://hiraya_hero_banner_4"
        )
    }
    val bannerPager = rememberPagerState(pageCount = { bannerKeys.size })
    LaunchedEffect(Unit) {
        while (true) {
            delay(4800L)
            val next = (bannerPager.currentPage + 1) % bannerKeys.size
            bannerPager.animateScrollToPage(next)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val gridCols = if (maxWidth >= 840.dp) 4 else if (maxWidth >= 600.dp) 3 else 2

        LazyColumn(
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Slim Auto-Sliding Hero Banner Ribbon matching Web DiscoverHeroBanner.tsx
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(94.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenEvents)
                ) {
                    HorizontalPager(state = bannerPager, modifier = Modifier.fillMaxSize()) { idx ->
                        HirayaImage(
                            urlOrKey = bannerKeys[idx],
                            contentDescription = "HIRAYA Spotlight Banner ${idx + 1}",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF161423).copy(alpha = 0.72f),
                                        Color.Transparent,
                                        Color(0xFF161423).copy(alpha = 0.45f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(horizontal = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = events.firstOrNull()?.title?.uppercase() ?: "AGENCY EVENTS",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = HirayaGold,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.6.sp
                            )
                        )
                        Text(
                            text = events.firstOrNull()?.subtitle ?: "Join Now & Win Big · Daily Missions",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color.White.copy(alpha = 0.90f),
                                fontSize = 11.5.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    // Tiny Center Bottom Slide Indicator Dots
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        bannerKeys.indices.forEach { idx ->
                            val selected = bannerPager.currentPage == idx
                            Box(
                                modifier = Modifier
                                    .height(5.dp)
                                    .width(if (selected) 14.dp else 5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) Color.White else Color.White.copy(alpha = 0.45f))
                            )
                        }
                    }
                }
            }

            // Category Filter Pills
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(DiscoveryCategory.entries) { cat ->
                        val selected = cat == activeCategory
                        Surface(
                            modifier = Modifier
                                .height(34.dp)
                                .clickable { onSelectCategory(cat) }
                                .testTag("category_chip_${cat.name.lowercase()}"),
                            color = if (selected) HirayaViolet else HirayaSurface,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selected) HirayaGold.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.10f)
                            )
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (cat == DiscoveryCategory.PK) "\u2694 PK" else cat.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (selected) Color.White else HirayaTextSecondary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 12.sp
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Quick Creator Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "HIRAYA Stars",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable(onClick = onOpenFamilyDirectory)
                        ) {
                            Text(
                                text = "Family 106+",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = HirayaGold,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = HirayaGold,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(members.take(15), key = { it.uid }) { m ->
                            Column(
                                modifier = Modifier
                                    .width(62.dp)
                                    .clickable { onOpenMember(m) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                HirayaAvatar(
                                    imageUrl = m.profilePicture,
                                    displayName = m.displayName,
                                    size = 52.dp,
                                    role = m.familyRole,
                                    isOnline = m.isOnline
                                )
                                Text(
                                    text = m.displayName,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = HirayaTextPrimary,
                                        fontSize = 10.5.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Active PK Highlight Bar
            val activePk = pkBattles.firstOrNull { it.status == "active" }
            if (activePk != null) {
                item {
                    NeonBorderCard(
                        onClick = {
                            liveRooms.firstOrNull { it.id == activePk.challengerRoomId }?.let(onEnterRoom)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = HirayaGold)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "LIVE PK BATTLE",
                                    style = MaterialTheme.typography.labelSmall.copy(color = HirayaMagenta)
                                )
                                Text(
                                    "${activePk.challengerName} (${activePk.challengerScore}) vs ${activePk.opponentName} (${activePk.opponentScore})",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            LiveBadge("PK")
                        }
                    }
                }
            }

            // Trending Live Streams Grid
            if (liveRooms.isEmpty()) {
                item {
                    EmptyLiveRoomsCard(onOpenLiveSetup = onOpenLiveSetup)
                }
            } else {
                val rankedIds = liveRooms.take(3).mapIndexed { i, r -> r.id to (i + 1) }.toMap()
                val rows = liveRooms.chunked(gridCols)
                items(rows) { rowRooms ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowRooms.forEach { room ->
                            val hostProfile = memberByUid[room.hostUid]
                            LiveStreamCard(
                                room = room,
                                variant = DiscoveryCardVariant.POPULAR,
                                rankNumber = rankedIds[room.id],
                                hostCity = hostProfile?.city.orEmpty(),
                                hostCountry = hostProfile?.country.orEmpty(),
                                onClick = { onEnterRoom(room) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(gridCols - rowRooms.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FollowDiscoveryPage(
    followingRooms: List<LiveRoom>,
    memberByUid: Map<String, MemberDirectoryProfile>,
    suggestedCreators: List<MemberDirectoryProfile>,
    onEnterRoom: (LiveRoom) -> Unit,
    onOpenMember: (MemberDirectoryProfile) -> Unit,
    onGoPopular: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(10.dp, 8.dp, 10.dp, 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Following Live Now",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
        if (followingRooms.isEmpty()) {
            item {
                Surface(
                    color = HirayaSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "None of your followed hosts are live right now.",
                            style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFFE2DFF0))
                        )
                        Button(
                            onClick = onGoPopular,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = HirayaViolet)
                        ) {
                            Text("Explore Popular Streams", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            val rows = followingRooms.chunked(2)
            items(rows) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { room ->
                        val hostProfile = memberByUid[room.hostUid]
                        LiveStreamCard(
                            room = room,
                            variant = DiscoveryCardVariant.POPULAR,
                            hostCity = hostProfile?.city.orEmpty(),
                            hostCountry = hostProfile?.country.orEmpty(),
                            onClick = { onEnterRoom(room) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Recommended HIRAYA Creators",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
        items(suggestedCreators, key = { it.uid }) { m ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenMember(m) },
                color = HirayaSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HirayaAvatar(
                        m.profilePicture,
                        m.displayName,
                        size = 44.dp,
                        role = m.familyRole,
                        isOnline = m.isOnline
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(m.displayName, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "@${m.username} · ${m.familyRole}",
                            style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                        )
                    }
                    Text("View", style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold))
                }
            }
        }
    }
}

@Composable
private fun FeaturedSwipePage(
    rooms: List<LiveRoom>,
    activeCategory: DiscoveryCategory,
    topOverlayPadding: Dp,
    onSelectCategory: (DiscoveryCategory) -> Unit,
    onEnterRoom: (LiveRoom) -> Unit,
    onOpenLiveSetup: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E0D16))
    ) {
        if (rooms.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyLiveRoomsCard(onOpenLiveSetup = onOpenLiveSetup)
            }
        } else {
            val pager = rememberPagerState(pageCount = { rooms.size.coerceAtMost(20) })
            VerticalPager(state = pager, modifier = Modifier.fillMaxSize()) { idx ->
                val room = rooms[idx]
                val isPk = room.pkBattleId.isNotBlank() || room.category.equals("PK", true)
                val badgeText = when {
                    isPk -> "PK"
                    room.typeEnum.value == "game_live" -> "Game LIVE"
                    else -> "LIVE"
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { onEnterRoom(room) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 480.dp)
                    ) {
                        HirayaImage(
                            urlOrKey = room.coverUrl.ifBlank { room.hostAvatar },
                            contentDescription = room.title,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(130.dp)
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Black.copy(alpha = 0.65f),
                                        0.5f to Color.Black.copy(alpha = 0.25f),
                                        1.0f to Color.Transparent
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(220.dp)
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Transparent,
                                        0.45f to Color.Black.copy(alpha = 0.42f),
                                        1.0f to Color.Black.copy(alpha = 0.88f)
                                    )
                                )
                        )

                        // Center-Lower Glass CTA Pill: "Tap to watch LIVE"
                        Surface(
                            color = Color.Black.copy(alpha = 0.50f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 104.dp)
                                .clickable { onEnterRoom(room) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Box(Modifier.width(2.5.dp).height(8.dp).clip(RoundedCornerShape(99.dp)).background(Color.White))
                                    Box(Modifier.width(2.5.dp).height(14.dp).clip(RoundedCornerShape(99.dp)).background(Color.White))
                                    Box(Modifier.width(2.5.dp).height(10.dp).clip(RoundedCornerShape(99.dp)).background(Color.White))
                                }
                                Text(
                                    text = "Tap to watch LIVE",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                )
                            }
                        }

                        // Bottom-Left Host Badge, Name, Viewer Count & Room Title
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 22.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = Color(0xFFF59E0B),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = badgeText,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = HirayaVoid,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp
                                        )
                                    )
                                }
                                Text(
                                    text = room.hostName,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Group,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.92f),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = formatCompactCount(maxOf(1, room.peakViewers)),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = Color.White.copy(alpha = 0.95f),
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 12.sp
                                        )
                                    )
                                }
                            }
                            Text(
                                text = room.title.ifBlank { "${room.hostName}'s LIVE" },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color.White.copy(alpha = 0.92f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Top Floating Category Pills over Featured stream
        LazyRow(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = topOverlayPadding + 8.dp, start = 12.dp, end = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(DiscoveryCategory.entries) { cat ->
                val active = cat == activeCategory
                Surface(
                    modifier = Modifier
                        .height(32.dp)
                        .clickable { onSelectCategory(cat) },
                    color = if (active) Color.White else Color.Black.copy(alpha = 0.40f),
                    shape = RoundedCornerShape(999.dp),
                    border = if (active) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (cat == DiscoveryCategory.PK) "\u2694 PK" else cat.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (active) HirayaVoid else Color.White.copy(alpha = 0.92f),
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreDiscoveryPage(
    selectedCountry: String,
    liveRooms: List<LiveRoom>,
    memberByUid: Map<String, MemberDirectoryProfile>,
    members: List<MemberDirectoryProfile>,
    onSelectCountry: (String) -> Unit,
    onEnterRoom: (LiveRoom) -> Unit,
    onOpenMember: (MemberDirectoryProfile) -> Unit
) {
    var showAllCountries by remember { mutableStateOf(false) }
    val countryPager = rememberPagerState(pageCount = { 2 })

    val filteredRooms = remember(selectedCountry, liveRooms, memberByUid) {
        if (selectedCountry == "ALL") liveRooms
        else {
            val countryOpt = HirayaExploreCountries.all.firstOrNull { it.id == selectedCountry }
            val kws = countryOpt?.keywords ?: listOf(selectedCountry.lowercase())
            liveRooms.filter { room ->
                val host = memberByUid[room.hostUid]
                val hay = "${host?.country.orEmpty()} ${host?.city.orEmpty()} ${room.category} ${room.title}".lowercase()
                kws.any { hay.contains(it) }
            }
        }
    }
    val filteredMembers = remember(selectedCountry, members) {
        if (selectedCountry == "ALL") members
        else {
            val countryOpt = HirayaExploreCountries.all.firstOrNull { it.id == selectedCountry }
            val kws = countryOpt?.keywords ?: listOf(selectedCountry.lowercase())
            members.filter { m ->
                val hay = "${m.country} ${m.city}".lowercase()
                kws.any { hay.contains(it) }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Countries & regions header + MORE toggle
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Countries & regions",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { showAllCountries = !showAllCountries }
                    ) {
                        Text(
                            text = if (showAllCountries) "LESS" else "MORE",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = Color.White.copy(alpha = 0.78f),
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Icon(
                            imageVector = if (showAllCountries) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (showAllCountries) {
                    val rows = HirayaExploreCountries.all.chunked(4)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { rowItems ->
                            CountryFlagGridRow(
                                items = rowItems,
                                selectedCountry = selectedCountry,
                                onSelect = { code ->
                                    onSelectCountry(if (selectedCountry == code) "ALL" else code)
                                }
                            )
                        }
                    }
                } else {
                    HorizontalPager(
                        state = countryPager,
                        modifier = Modifier.fillMaxWidth()
                    ) { page ->
                        val items = if (page == 0) HirayaExploreCountries.page1 else HirayaExploreCountries.page2
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items.chunked(4).forEach { rowItems ->
                                CountryFlagGridRow(
                                    items = rowItems,
                                    selectedCountry = selectedCountry,
                                    onSelect = { code ->
                                        onSelectCountry(if (selectedCountry == code) "ALL" else code)
                                    }
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(2) { idx ->
                            val selected = countryPager.currentPage == idx
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .height(6.dp)
                                    .width(if (selected) 16.dp else 6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) HirayaCyan else Color.White.copy(alpha = 0.30f))
                            )
                        }
                    }
                }
            }
        }

        // Trending Header + active filter pill
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Trending",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                )
                if (selectedCountry != "ALL") {
                    val label = HirayaExploreCountries.all.firstOrNull { it.id == selectedCountry }?.label ?: selectedCountry
                    Surface(
                        color = Color.White.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.clickable { onSelectCountry("ALL") }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = HirayaGold,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear country filter",
                                tint = HirayaGold,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3-Column Trending Rooms Grid
        if (filteredRooms.isNotEmpty()) {
            val roomRows = filteredRooms.take(12).chunked(3)
            items(roomRows) { rowRooms ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowRooms.forEach { room ->
                        val host = memberByUid[room.hostUid]
                        LiveStreamCard(
                            room = room,
                            variant = DiscoveryCardVariant.EXPLORE,
                            hostCity = host?.city.orEmpty(),
                            hostCountry = host?.country.orEmpty(),
                            onClick = { onEnterRoom(room) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(3 - rowRooms.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // 3-Column Creators Grid matching Explore density
        val memberRows = filteredMembers.take(24).chunked(3)
        items(memberRows) { rowMembers ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowMembers.forEach { m ->
                    val (flagCode, countryName) = HirayaExploreCountries.inferCountryCode("${m.country} ${m.city}")
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenMember(m) },
                        color = HirayaSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            HirayaAvatar(
                                m.profilePicture,
                                m.displayName,
                                size = 48.dp,
                                role = m.familyRole,
                                isOnline = m.isOnline
                            )
                            Text(
                                text = m.displayName,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                CountryFlagBadge(
                                    code = flagCode,
                                    modifier = Modifier.size(width = 14.dp, height = 10.dp)
                                )
                                Text(
                                    text = m.city.ifBlank { countryName },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = HirayaTextMuted,
                                        fontSize = 10.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                repeat(3 - rowMembers.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CountryFlagGridRow(
    items: List<ExploreCountryOption>,
    selectedCountry: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { country ->
            val selected = selectedCountry == country.id
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelect(country.id) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .then(
                            if (selected) {
                                Modifier
                                    .border(2.dp, HirayaGold, RoundedCornerShape(7.dp))
                                    .padding(2.dp)
                            } else {
                                Modifier
                            }
                        )
                ) {
                    CountryFlagBadge(
                        code = country.code,
                        modifier = Modifier.size(width = 48.dp, height = 32.dp)
                    )
                }
                Text(
                    text = country.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (selected) HirayaGold else Color.White.copy(alpha = 0.85f),
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 11.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        repeat(4 - items.size) {
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun NearbyDiscoveryPage(
    selectedCity: String,
    liveRooms: List<LiveRoom>,
    memberByUid: Map<String, MemberDirectoryProfile>,
    members: List<MemberDirectoryProfile>,
    onSelectCity: (String) -> Unit,
    onDetectGps: () -> Unit,
    onEnterRoom: (LiveRoom) -> Unit,
    onOpenMember: (MemberDirectoryProfile) -> Unit
) {
    var cityPickerOpen by remember { mutableStateOf(false) }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        ) {
            onDetectGps()
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(10.dp, 8.dp, 10.dp, 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Web-matched compact Nearby Header: City Dropdown + GPS Pill
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.clickable { cityPickerOpen = !cityPickerOpen },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = HirayaCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = selectedCity,
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Choose city",
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Surface(
                        color = HirayaViolet,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .clickable {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    )
                                )
                            }
                            .testTag("nearby_gps_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Use My Location",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            )
                        }
                    }
                }

                if (cityPickerOpen) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(HirayaCatalogs.PH_CITIES) { c ->
                            val selected = selectedCity.equals(c, ignoreCase = true)
                            Surface(
                                modifier = Modifier
                                    .height(34.dp)
                                    .clickable {
                                        onSelectCity(c)
                                        cityPickerOpen = false
                                    },
                                color = if (selected) HirayaGold else Color(0xFF282438),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = c,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = if (selected) HirayaVoid else Color.White,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (liveRooms.isNotEmpty()) {
            val rows = liveRooms.chunked(2)
            items(rows) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { room ->
                        val host = memberByUid[room.hostUid]
                        LiveStreamCard(
                            room = room,
                            variant = DiscoveryCardVariant.NEARBY,
                            hostCity = host?.city?.ifBlank { selectedCity } ?: selectedCity,
                            hostCountry = host?.country.orEmpty(),
                            onClick = { onEnterRoom(room) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        val nearbyMembers = members.filter {
            it.city.contains(selectedCity.substringBefore(" "), ignoreCase = true) || it.city.isBlank()
        }
        items(nearbyMembers.take(20), key = { it.uid }) { m ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenMember(m) },
                color = HirayaSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HirayaAvatar(
                        m.profilePicture,
                        m.displayName,
                        size = 46.dp,
                        role = m.familyRole,
                        isOnline = m.isOnline
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(m.displayName, style = MaterialTheme.typography.titleSmall)
                        Text(
                            m.city.ifBlank { m.country },
                            style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                        )
                    }
                    Text(
                        text = if (m.isOnline) "Online" else "Nearby",
                        style = MaterialTheme.typography.labelSmall.copy(color = HirayaEmerald)
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyLiveRoomsCard(onOpenLiveSetup: () -> Unit) {
    Surface(
        color = HirayaSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayCircleFilled,
                contentDescription = null,
                tint = HirayaGold,
                modifier = Modifier.size(44.dp)
            )
            Text("No active live rooms yet", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Be the first to go live on HIRAYA — launch a Solo Live, Voice Party, or Multi-Guest stage.",
                style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
            )
            HirayaGradientButton(
                text = "Start a Live Room",
                onClick = onOpenLiveSetup,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
