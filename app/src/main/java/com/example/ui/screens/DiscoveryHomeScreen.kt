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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Videocam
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.HirayaGradientButton
import com.example.ui.components.HirayaImage
import com.example.ui.components.LiveBadge
import com.example.ui.components.NeonBorderCard
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaLiveRed
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaObsidian
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaSurfaceElevated
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextPrimary
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletSoft
import com.example.ui.theme.HirayaVoid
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
    onOpenFamilyDirectory: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val tabs = DiscoveryTab.entries
    val pagerState = rememberPagerState(initialPage = activeTab.ordinal, pageCount = { tabs.size })

    LaunchedEffect(pagerState.currentPage) {
        onSelectTab(tabs[pagerState.currentPage])
    }

    val followingIds = remember(follows, account.uid) {
        follows.filter { it.followerUid == account.uid }.map { it.targetUid }.toSet()
    }

    val filteredRooms = remember(liveRooms, activeCategory) {
        if (activeCategory == DiscoveryCategory.ALL) liveRooms
        else if (activeCategory == DiscoveryCategory.PK) liveRooms.filter { it.pkBattleId.isNotBlank() || it.category.equals("PK", true) }
        else liveRooms.filter { it.category.equals(activeCategory.label, true) || it.title.contains(activeCategory.label, true) }
    }

    Box(modifier = Modifier.fillMaxSize().background(HirayaVoid)) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScrollableTabRow(
                selectedTabIndex = pagerState.currentPage,
                containerColor = HirayaVoid,
                contentColor = HirayaTextPrimary,
                edgePadding = 12.dp,
                divider = {}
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

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { page ->
                when (tabs[page]) {
                    DiscoveryTab.FOLLOW -> FollowDiscoveryPage(
                        followingRooms = liveRooms.filter { it.hostUid in followingIds },
                        suggestedCreators = members.filter { it.uid != account.uid }.take(14),
                        onEnterRoom = onEnterRoom,
                        onOpenMember = onOpenMemberProfile,
                        onGoPopular = { scope.launch { pagerState.animateScrollToPage(DiscoveryTab.POPULAR.ordinal) } }
                    )

                    DiscoveryTab.POPULAR -> PopularDiscoveryPage(
                        liveRooms = filteredRooms,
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
                        onSelectCategory = onSelectCategory,
                        onEnterRoom = onEnterRoom,
                        onOpenLiveSetup = onOpenLiveSetup
                    )

                    DiscoveryTab.EXPLORE -> ExploreDiscoveryPage(
                        selectedCountry = selectedCountry,
                        liveRooms = liveRooms,
                        members = members,
                        onSelectCountry = onSelectCountry,
                        onEnterRoom = onEnterRoom,
                        onOpenMember = onOpenMemberProfile
                    )

                    DiscoveryTab.NEARBY -> NearbyDiscoveryPage(
                        selectedCity = selectedCity,
                        liveRooms = liveRooms,
                        members = members,
                        onSelectCity = onSelectCity,
                        onDetectGps = onDetectGpsLocation,
                        onEnterRoom = onEnterRoom,
                        onOpenMember = onOpenMemberProfile
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .clickable(onClick = onOpenLiveSetup)
                .testTag("go_live_fab"),
            shape = RoundedCornerShape(999.dp),
            color = Color.Transparent,
            shadowElevation = 10.dp
        ) {
            Row(
                modifier = Modifier
                    .background(Brush.horizontalGradient(listOf(HirayaViolet, HirayaMagenta)))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Videocam, contentDescription = "Go Live", tint = Color.White, modifier = Modifier.size(20.dp))
                Text(
                    text = "Go Live",
                    style = MaterialTheme.typography.labelLarge.copy(color = Color.White, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun PopularDiscoveryPage(
    liveRooms: List<LiveRoom>,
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
            delay(4500L)
            val next = (bannerPager.currentPage + 1) % bannerKeys.size
            bannerPager.animateScrollToPage(next)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Banner Carousel
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, HirayaBorder, RoundedCornerShape(20.dp))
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
                            Brush.verticalGradient(listOf(Color.Transparent, HirayaVoid.copy(alpha = 0.88f)))
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = events.firstOrNull()?.title ?: "Lucky Star Festival",
                            style = MaterialTheme.typography.titleMedium.copy(color = HirayaGold)
                        )
                        Text(
                            text = events.firstOrNull()?.subtitle ?: "Tap to join daily missions, VIP crests & rankings",
                            style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = HirayaViolet,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "Events",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White)
                        )
                    }
                }
            }
        }

        // Quick Creator Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("HIRAYA Stars", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Family 106+ →",
                        style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold),
                        modifier = Modifier.clickable(onClick = onOpenFamilyDirectory)
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(members.take(15), key = { it.uid }) { m ->
                        Column(
                            modifier = Modifier
                                .width(66.dp)
                                .clickable { onOpenMember(m) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            HirayaAvatar(
                                imageUrl = m.profilePicture,
                                displayName = m.displayName,
                                size = 56.dp,
                                role = m.familyRole,
                                isOnline = m.isOnline
                            )
                            Text(
                                text = m.displayName,
                                style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextPrimary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Category filter chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DiscoveryCategory.entries) { cat ->
                    val selected = cat == activeCategory
                    Surface(
                        modifier = Modifier
                            .height(38.dp)
                            .clickable { onSelectCategory(cat) }
                            .testTag("category_chip_${cat.name.lowercase()}"),
                        color = if (selected) HirayaViolet else HirayaSurface,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, if (selected) HirayaGold else HirayaBorder)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (selected) Color.White else HirayaTextSecondary
                                )
                            )
                        }
                    }
                }
            }
        }

        // Active PK highlight bar if any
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
                            Text("LIVE PK BATTLE", style = MaterialTheme.typography.labelSmall.copy(color = HirayaMagenta))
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

        // Live Room Grid (pairs)
        if (liveRooms.isEmpty()) {
            item {
                EmptyLiveRoomsCard(onOpenLiveSetup = onOpenLiveSetup)
            }
        } else {
            val rows = liveRooms.chunked(2)
            items(rows) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { room ->
                        LiveRoomGridCard(
                            room = room,
                            onClick = { onEnterRoom(room) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun LiveRoomGridCard(
    room: LiveRoom,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .aspectRatio(0.78f)
            .clickable(onClick = onClick)
            .testTag("live_room_card_${room.id}"),
        color = HirayaSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, HirayaBorder)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            HirayaImage(
                urlOrKey = room.coverUrl.ifBlank { room.hostAvatar },
                contentDescription = room.title,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.25f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.88f)
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiveBadge(text = room.typeEnum.label.uppercase())
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "\uD83D\uDD25 ${room.heatScore}",
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall.copy(color = HirayaGold)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = room.title,
                    style = MaterialTheme.typography.titleSmall.copy(color = Color.White),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HirayaAvatar(
                        imageUrl = room.hostAvatar,
                        displayName = room.hostName,
                        size = 22.dp,
                        showRing = false
                    )
                    Text(
                        text = room.hostName,
                        style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun FollowDiscoveryPage(
    followingRooms: List<LiveRoom>,
    suggestedCreators: List<MemberDirectoryProfile>,
    onEnterRoom: (LiveRoom) -> Unit,
    onOpenMember: (MemberDirectoryProfile) -> Unit,
    onGoPopular: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(14.dp, 10.dp, 14.dp, 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Following Live Now", style = MaterialTheme.typography.titleMedium)
        }
        if (followingRooms.isEmpty()) {
            item {
                NeonBorderCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "None of your followed creators are live right now.",
                            style = MaterialTheme.typography.bodyMedium.copy(color = HirayaTextSecondary)
                        )
                        Button(onClick = onGoPopular) {
                            Text("Explore Popular Streams")
                        }
                    }
                }
            }
        } else {
            items(followingRooms, key = { it.id }) { room ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEnterRoom(room) },
                    color = HirayaSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, HirayaBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HirayaAvatar(room.hostAvatar, room.hostName, size = 54.dp, isOnline = true)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(room.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                            Text(room.hostName, style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
                        }
                        LiveBadge()
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text("Recommended HIRAYA Creators", style = MaterialTheme.typography.titleMedium)
        }
        items(suggestedCreators, key = { it.uid }) { m ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenMember(m) },
                color = HirayaSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, HirayaBorder)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HirayaAvatar(m.profilePicture, m.displayName, size = 44.dp, role = m.familyRole, isOnline = m.isOnline)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(m.displayName, style = MaterialTheme.typography.titleSmall)
                        Text("@${m.username} · ${m.familyRole}", style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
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
    onSelectCategory: (DiscoveryCategory) -> Unit,
    onEnterRoom: (LiveRoom) -> Unit,
    onOpenLiveSetup: () -> Unit
) {
    if (rooms.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            EmptyLiveRoomsCard(onOpenLiveSetup = onOpenLiveSetup)
        }
        return
    }
    val pager = rememberPagerState(pageCount = { rooms.size })
    Box(modifier = Modifier.fillMaxSize()) {
        VerticalPager(state = pager, modifier = Modifier.fillMaxSize()) { idx ->
            val room = rooms[idx]
            Box(modifier = Modifier.fillMaxSize()) {
                HirayaImage(
                    urlOrKey = room.coverUrl.ifBlank { room.hostAvatar },
                    contentDescription = room.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(0.35f), Color.Black.copy(0.85f))))
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 90.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiveBadge("FEATURED · ${room.typeEnum.label.uppercase()}")
                    Text(room.title, style = MaterialTheme.typography.headlineMedium.copy(color = Color.White))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HirayaAvatar(room.hostAvatar, room.hostName, size = 44.dp, isOnline = true)
                        Column {
                            Text(room.hostName, style = MaterialTheme.typography.titleMedium.copy(color = Color.White))
                            Text("Heat ${room.heatScore} · ${room.diamondScore} Diamonds", style = MaterialTheme.typography.bodySmall.copy(color = HirayaGold))
                        }
                    }
                    HirayaGradientButton(
                        text = "Enter Stage",
                        onClick = { onEnterRoom(room) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun ExploreDiscoveryPage(
    selectedCountry: String,
    liveRooms: List<LiveRoom>,
    members: List<MemberDirectoryProfile>,
    onSelectCountry: (String) -> Unit,
    onEnterRoom: (LiveRoom) -> Unit,
    onOpenMember: (MemberDirectoryProfile) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(HirayaCatalogs.DISCOVERY_COUNTRIES, key = { it.code }) { country ->
                val selected = selectedCountry == country.code
                Surface(
                    modifier = Modifier
                        .height(40.dp)
                        .clickable { onSelectCountry(country.code) },
                    color = if (selected) HirayaViolet else HirayaSurface,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, if (selected) HirayaGold else HirayaBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(country.flagEmoji)
                        Text(country.name, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        val filteredMembers = remember(selectedCountry, members) {
            if (selectedCountry == "ALL") members
            else {
                val targetName = HirayaCatalogs.DISCOVERY_COUNTRIES.firstOrNull { it.code == selectedCountry }?.name.orEmpty()
                members.filter { it.country.equals(targetName, true) || it.country.equals(selectedCountry, true) }
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(bottom = 86.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(liveRooms.take(9), key = { "exp_room_${it.id}" }) { room ->
                LiveRoomGridCard(room = room, onClick = { onEnterRoom(room) })
            }
            items(filteredMembers.take(24), key = { "exp_mem_${it.uid}" }) { m ->
                Surface(
                    modifier = Modifier
                        .aspectRatio(0.82f)
                        .clickable { onOpenMember(m) },
                    color = HirayaSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, HirayaBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        HirayaAvatar(m.profilePicture, m.displayName, size = 50.dp, role = m.familyRole, isOnline = m.isOnline)
                        Spacer(Modifier.height(6.dp))
                        Text(m.displayName, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(m.country, style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextMuted), maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun NearbyDiscoveryPage(
    selectedCity: String,
    liveRooms: List<LiveRoom>,
    members: List<MemberDirectoryProfile>,
    onSelectCity: (String) -> Unit,
    onDetectGps: () -> Unit,
    onEnterRoom: (LiveRoom) -> Unit,
    onOpenMember: (MemberDirectoryProfile) -> Unit
) {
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
        contentPadding = PaddingValues(14.dp, 10.dp, 14.dp, 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NeonBorderCard {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = HirayaGold)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Current City: $selectedCity", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Discover Filipino hosts & community members nearby",
                            style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                        )
                    }
                    Button(
                        onClick = {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                )
                            )
                        },
                        modifier = Modifier.testTag("nearby_gps_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = HirayaViolet)
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("GPS")
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(HirayaCatalogs.PH_CITIES) { c ->
                    val selected = selectedCity.equals(c, ignoreCase = true)
                    Surface(
                        modifier = Modifier
                            .height(36.dp)
                            .clickable { onSelectCity(c) },
                        color = if (selected) HirayaViolet else HirayaSurface,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, if (selected) HirayaGold else HirayaBorder)
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            Text(c, style = MaterialTheme.typography.labelMedium)
                        }
                    }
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
                border = BorderStroke(1.dp, HirayaBorder)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HirayaAvatar(m.profilePicture, m.displayName, size = 46.dp, role = m.familyRole, isOnline = m.isOnline)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(m.displayName, style = MaterialTheme.typography.titleSmall)
                        Text(
                            m.city.ifBlank { m.country },
                            style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                        )
                    }
                    Text(if (m.isOnline) "Online" else "Nearby", style = MaterialTheme.typography.labelSmall.copy(color = HirayaEmerald))
                }
            }
        }
    }
}

@Composable
fun EmptyLiveRoomsCard(onOpenLiveSetup: () -> Unit) {
    NeonBorderCard {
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
