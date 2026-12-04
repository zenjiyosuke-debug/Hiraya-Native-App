package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.core.LocalNetworkAppState
import com.example.core.LocationErrorKind
import com.example.core.LocationHelper
import com.example.core.NetworkLoadingPolicy
import com.example.core.PermissionUtils
import com.example.core.rememberDebouncedBlurredLoading
import com.example.data.catalog.HirayaCatalogs
import com.example.data.model.DiscoveryCategory
import com.example.data.model.DiscoveryRecommendationItem
import com.example.data.model.DiscoveryTab
import com.example.data.model.FollowRelation
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomType
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.UserAccount
import com.example.ui.components.ConnectionLostStateView
import com.example.ui.components.CountryFlagBadge
import com.example.ui.components.DiscoveryCardVariant
import com.example.ui.components.ExploreCountryOption
import com.example.ui.components.HirayaExploreCountries
import com.example.ui.components.HirayaImage
import com.example.ui.components.LiveStreamCard
import com.example.ui.components.NetworkBlurredLoadingOverlay
import com.example.ui.components.formatCompactCount
import com.example.ui.components.hirayaLoadingBlur
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaChampagneGold
import com.example.ui.theme.HirayaCyan
import com.example.ui.theme.HirayaFeaturedNavBackground
import com.example.ui.theme.HirayaPink
import com.example.ui.theme.HirayaPinkDeep
import com.example.ui.theme.HirayaPinkSoft
import com.example.ui.theme.HirayaSkyBlue
import com.example.ui.theme.HirayaSkyBlueDeep
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaSurfaceElevated
import com.example.ui.theme.HirayaTextPrimary
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaVoid
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun DiscoveryHomeScreen(
    account: UserAccount,
    activeTab: DiscoveryTab,
    activeCategory: DiscoveryCategory,
    selectedCountry: String,
    selectedCity: String,
    detectedCountryLabel: String = "Philippines",
    isDetectingLocation: Boolean = false,
    locationErrorKind: LocationErrorKind? = null,
    liveRooms: List<LiveRoom>,
    members: List<MemberDirectoryProfile>,
    follows: List<FollowRelation>,
    onSelectTab: (DiscoveryTab) -> Unit,
    onSelectCategory: (DiscoveryCategory) -> Unit,
    onSelectCountry: (String) -> Unit,
    onSelectCity: (String) -> Unit,
    onDetectGpsLocation: (applyCountryFilter: Boolean, silent: Boolean) -> Unit,
    onEnterRoom: (LiveRoom) -> Unit,
    onOpenLiveSetup: () -> Unit,
    onOpenEvents: () -> Unit,
    showInlineTabs: Boolean = false,
    nonFeaturedTopPadding: Dp = 0.dp,
    discoveryRecommendations: List<DiscoveryRecommendationItem> = emptyList(),
    isLoadingRooms: Boolean = false,
    isLocalGuestSession: Boolean = false,
    onRefreshNetwork: () -> Unit = {},
    onBlockedOfflineAction: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val tabs = DiscoveryTab.entries
    val pagerState = rememberPagerState(initialPage = activeTab.ordinal, pageCount = { tabs.size })

    LaunchedEffect(activeTab) {
        if (pagerState.currentPage != activeTab.ordinal && !pagerState.isScrollInProgress) {
            if (abs(pagerState.currentPage - activeTab.ordinal) > 1) {
                pagerState.scrollToPage(activeTab.ordinal)
            } else {
                pagerState.animateScrollToPage(activeTab.ordinal, animationSpec = tween(200))
            }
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
    val friendIds = remember(follows, account.uid, followingIds) {
        follows.filter { it.targetUid == account.uid && it.followerUid in followingIds }
            .map { it.followerUid }
            .toSet()
    }
    val followAndFriendIds = remember(followingIds, friendIds) {
        followingIds + friendIds
    }
    val followRoomTypes = remember {
        setOf(
            LiveRoomType.STANDARD_LIVE,
            LiveRoomType.MULTI_GUEST,
            LiveRoomType.VOICE,
            LiveRoomType.GAME_LIVE
        )
    }
    val memberByUid = remember(members) { members.associateBy { it.uid } }
    val recommendationByRoomId = remember(discoveryRecommendations) {
        discoveryRecommendations.associateBy { it.room.id }
    }

    val sortedRooms = remember(liveRooms, discoveryRecommendations) {
        if (discoveryRecommendations.isNotEmpty()) {
            val recommendedIds = discoveryRecommendations.map { it.room.id }.toSet()
            val recommended = discoveryRecommendations.map { it.room }
            val remainder = liveRooms.filter { it.isActive && it.id !in recommendedIds }
            (recommended + remainder).distinctBy { it.id }
        } else {
            liveRooms
                .distinctBy { it.id }
                .filter { it.isActive }
        }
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

    val discoverContext = LocalContext.current
    val discoverBgRequest = remember(discoverContext) {
        ImageRequest.Builder(discoverContext)
            .data(R.drawable.img_discover_bg)
            .memoryCacheKey("discover_bg_1080")
            .size(1080)
            .allowHardware(true)
            .crossfade(false)
            .build()
    }

    val networkState = LocalNetworkAppState.current
    val signalInfo = networkState.signalInfo
    val hideOnlineContent = !isLocalGuestSession && networkState.isContentHiddenForOffline
    val canExecuteOnline = isLocalGuestSession || networkState.canExecuteOnlineAction
    val guardedEnterRoom: (LiveRoom) -> Unit = { room ->
        if (canExecuteOnline) onEnterRoom(room) else onBlockedOfflineAction()
    }
    val guardedOpenLiveSetup: () -> Unit = {
        if (canExecuteOnline) onOpenLiveSetup() else onBlockedOfflineAction()
    }
    val guardedOpenEvents: () -> Unit = {
        if (canExecuteOnline) onOpenEvents() else onBlockedOfflineAction()
    }
    val showBlurredLoading = rememberDebouncedBlurredLoading(
        isPendingNetworkWork = isLoadingRooms && !hideOnlineContent && canExecuteOnline,
        hasLocalContentReady = liveRooms.isNotEmpty(),
        signalInfo = signalInfo,
        isLocalOrOfflinePreview = isLocalGuestSession,
        key = "discovery_rooms"
    )
    val loadingLabel = remember(signalInfo) {
        NetworkLoadingPolicy.loadingStatusLabel(signalInfo)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF141216))
    ) {
        if (activeTab != DiscoveryTab.FEATURED) {
            AsyncImage(
                model = discoverBgRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .hirayaLoadingBlur(showBlurredLoading)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hirayaLoadingBlur(showBlurredLoading)
        ) {
            if (showInlineTabs) {
                ScrollableTabRow(
                    selectedTabIndex = pagerState.currentPage,
                    containerColor = Color.Transparent,
                    contentColor = HirayaTextPrimary,
                    edgePadding = 12.dp,
                    divider = {},
                    modifier = Modifier.padding(top = nonFeaturedTopPadding)
                ) {
                    tabs.forEachIndexed { idx, tab ->
                        val selected = pagerState.currentPage == idx
                        Tab(
                            selected = selected,
                            onClick = {
                                scope.launch {
                                    if (abs(pagerState.currentPage - idx) > 1) {
                                        pagerState.scrollToPage(idx)
                                    } else {
                                        pagerState.animateScrollToPage(idx, animationSpec = tween(200))
                                    }
                                }
                            },
                            modifier = Modifier.testTag("discovery_tab_${tab.name.lowercase()}"),
                            text = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = when {
                                            activeTab == DiscoveryTab.FEATURED && selected -> HirayaPink
                                            activeTab == DiscoveryTab.FEATURED -> HirayaTextSecondary
                                            selected -> Color(0xFFFFF4DC)
                                            else -> Color(0xFFCBBFA9)
                                        }
                                    )
                                )
                            }
                        )
                    }
                }
            }

            if (hideOnlineContent) {
                val offlineTopPad = if (!showInlineTabs && activeTab != DiscoveryTab.FEATURED) {
                    nonFeaturedTopPadding
                } else {
                    0.dp
                }
                ConnectionLostStateView(
                    networkState = networkState,
                    onRefresh = onRefreshNetwork,
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = offlineTopPad)
                )
            } else {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .then(if (!canExecuteOnline) Modifier.testTag("discover_frozen_snapshot") else Modifier)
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
                            followingRooms = sortedRooms.filter {
                                it.hostUid in followAndFriendIds && it.typeEnum in followRoomTypes
                            },
                            memberByUid = memberByUid,
                            suppressEmptyState = isLoadingRooms && liveRooms.isEmpty(),
                            onEnterRoom = guardedEnterRoom,
                            onOpenLiveSetup = guardedOpenLiveSetup
                        )

                        DiscoveryTab.POPULAR -> PopularDiscoveryPage(
                            liveRooms = filteredRooms,
                            memberByUid = memberByUid,
                            recommendationByRoomId = recommendationByRoomId,
                            activeCategory = activeCategory,
                            suppressEmptyState = isLoadingRooms && liveRooms.isEmpty(),
                            onSelectCategory = onSelectCategory,
                            onEnterRoom = guardedEnterRoom,
                            onOpenEvents = guardedOpenEvents,
                            onOpenLiveSetup = guardedOpenLiveSetup
                        )

                        DiscoveryTab.FEATURED -> FeaturedSwipePage(
                            rooms = filteredRooms,
                            activeCategory = activeCategory,
                            topOverlayPadding = if (showInlineTabs) 10.dp else nonFeaturedTopPadding.coerceAtLeast(48.dp),
                            suppressEmptyState = isLoadingRooms && liveRooms.isEmpty(),
                            onSelectCategory = onSelectCategory,
                            onEnterRoom = guardedEnterRoom,
                            onOpenLiveSetup = guardedOpenLiveSetup
                        )

                        DiscoveryTab.PK -> PkDiscoveryPage(
                            pkRooms = sortedRooms.filter {
                                it.pkBattleId.isNotBlank() || it.category.equals("PK", true)
                            },
                            memberByUid = memberByUid,
                            suppressEmptyState = isLoadingRooms && liveRooms.isEmpty(),
                            onEnterRoom = guardedEnterRoom,
                            onOpenLiveSetup = guardedOpenLiveSetup
                        )

                        DiscoveryTab.EXPLORE -> ExploreDiscoveryPage(
                            selectedCountry = selectedCountry,
                            selectedCity = selectedCity,
                            detectedCountryLabel = detectedCountryLabel,
                            isDetectingLocation = isDetectingLocation,
                            locationErrorKind = locationErrorKind,
                            liveRooms = sortedRooms,
                            memberByUid = memberByUid,
                            onSelectCountry = onSelectCountry,
                            onDetectGps = { applyCountry, silent -> onDetectGpsLocation(applyCountry, silent) },
                            onEnterRoom = guardedEnterRoom,
                            onOpenLiveSetup = guardedOpenLiveSetup
                        )

                        DiscoveryTab.NEARBY -> NearbyDiscoveryPage(
                            selectedCity = selectedCity,
                            detectedCountryLabel = detectedCountryLabel,
                            isDetectingLocation = isDetectingLocation,
                            locationErrorKind = locationErrorKind,
                            liveRooms = sortedRooms,
                            memberByUid = memberByUid,
                            onSelectCity = onSelectCity,
                            onDetectGps = { silent -> onDetectGpsLocation(false, silent) },
                            onEnterRoom = guardedEnterRoom,
                            onOpenLiveSetup = guardedOpenLiveSetup
                        )
                    }
                }
            }
            }
        }

        // Circular Obsidian & Champagne-Gold Crown + Star Sparkle Go Live CTA matching the top artwork
        if (activeTab != DiscoveryTab.FEATURED) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 14.dp)
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFFFF2C8), Color(0xFFE7B54F), Color(0xFFB37B21))
                        )
                    )
                    .padding(2.4.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF2B2724), Color(0xFF131215))
                        )
                    )
                    .clickable(onClick = guardedOpenLiveSetup)
                    .semantics { contentDescription = "Go Live" }
                    .testTag("go_live_fab"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(26.dp)) {
                    val sx = size.width / 24f
                    val sy = size.height / 24f

                    val wingBrush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFFF6DA), Color(0xFFF3C35F), Color(0xFFC58A2A)),
                        start = Offset(3f * sx, 6f * sy),
                        end = Offset(21f * sx, 20f * sy)
                    )

                    // Upper golden butterfly wings echoing the glowing butterflies in the Discover artwork
                    val upperLeftWing = Path().apply {
                        moveTo(11.5f * sx, 12.6f * sy)
                        cubicTo(8.0f * sx, 6.4f * sy, 2.2f * sx, 7.2f * sy, 3.4f * sx, 12.0f * sy)
                        cubicTo(4.0f * sx, 14.4f * sy, 8.2f * sx, 14.4f * sy, 11.5f * sx, 13.2f * sy)
                        close()
                    }
                    drawPath(upperLeftWing, brush = wingBrush)

                    val upperRightWing = Path().apply {
                        moveTo(12.5f * sx, 12.6f * sy)
                        cubicTo(16.0f * sx, 6.4f * sy, 21.8f * sx, 7.2f * sy, 20.6f * sx, 12.0f * sy)
                        cubicTo(20.0f * sx, 14.4f * sy, 15.8f * sx, 14.4f * sy, 12.5f * sx, 13.2f * sy)
                        close()
                    }
                    drawPath(upperRightWing, brush = wingBrush)

                    // Lower butterfly wings
                    val lowerLeftWing = Path().apply {
                        moveTo(11.5f * sx, 13.6f * sy)
                        cubicTo(7.4f * sx, 14.2f * sy, 5.0f * sx, 17.2f * sy, 7.2f * sx, 19.4f * sy)
                        cubicTo(9.0f * sx, 20.8f * sy, 11.2f * sx, 17.8f * sy, 11.5f * sx, 14.2f * sy)
                        close()
                    }
                    drawPath(lowerLeftWing, color = Color(0xFFE7B34E))

                    val lowerRightWing = Path().apply {
                        moveTo(12.5f * sx, 13.6f * sy)
                        cubicTo(16.6f * sx, 14.2f * sy, 19.0f * sx, 17.2f * sy, 16.8f * sx, 19.4f * sy)
                        cubicTo(15.0f * sx, 20.8f * sy, 12.8f * sx, 17.8f * sy, 12.5f * sx, 14.2f * sy)
                        close()
                    }
                    drawPath(lowerRightWing, color = Color(0xFFE7B34E))

                    // Delicate golden butterfly body
                    drawLine(
                        color = Color(0xFFFFF4D2),
                        start = Offset(12f * sx, 10.2f * sy),
                        end = Offset(12f * sx, 17.6f * sy),
                        strokeWidth = 1.6f * sx,
                        cap = StrokeCap.Round
                    )

                    // 4-point golden star sparkle above butterfly
                    val sparkle = Path().apply {
                        moveTo(12f * sx, 2.8f * sy)
                        lineTo(12.8f * sx, 5.1f * sy)
                        lineTo(15.1f * sx, 5.9f * sy)
                        lineTo(12.8f * sx, 6.7f * sy)
                        lineTo(12f * sx, 9.0f * sy)
                        lineTo(11.2f * sx, 6.7f * sy)
                        lineTo(8.9f * sx, 5.9f * sy)
                        lineTo(11.2f * sx, 5.1f * sy)
                        close()
                    }
                    drawPath(sparkle, color = Color(0xFFFFF4D2))
                }
            }
        }

        NetworkBlurredLoadingOverlay(
            visible = showBlurredLoading,
            label = loadingLabel,
            scrimColors = listOf(
                Color(0x9E16131D),
                Color(0xB8121019),
                Color(0xC80D0B12)
            ),
            testTag = "discovery_network_loading_overlay"
        )
    }
}

@Composable
private fun PopularDiscoveryPage(
    liveRooms: List<LiveRoom>,
    memberByUid: Map<String, MemberDirectoryProfile>,
    recommendationByRoomId: Map<String, DiscoveryRecommendationItem>,
    activeCategory: DiscoveryCategory,
    suppressEmptyState: Boolean = false,
    onSelectCategory: (DiscoveryCategory) -> Unit,
    onEnterRoom: (LiveRoom) -> Unit,
    onOpenEvents: () -> Unit,
    onOpenLiveSetup: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val gridCols = if (maxWidth >= 840.dp) 4 else if (maxWidth >= 600.dp) 3 else 2
        val rows = remember(liveRooms, gridCols) { liveRooms.chunked(gridCols) }
        val topRows = remember(rows) { rows.take(3) }
        val remainingRows = remember(rows) { if (rows.size > 3) rows.drop(3) else emptyList() }

        LazyColumn(
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Optional active category filter pill (appears only when user filters from Featured menu)
            if (activeCategory != DiscoveryCategory.ALL) {
                item(contentType = "filter_pill") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            color = HirayaSurface,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(0.75.dp, HirayaPink.copy(alpha = 0.55f)),
                            modifier = Modifier.clickable { onSelectCategory(DiscoveryCategory.ALL) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Category: ${activeCategory.label}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = HirayaPinkSoft,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.5.sp
                                    )
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear category filter",
                                    tint = HirayaPinkSoft,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Rank-Ordered Live Streams Grid (thumbnails lead immediately)
            if (liveRooms.isEmpty()) {
                if (!suppressEmptyState) {
                    item(contentType = "empty_card") {
                        EmptyLiveRoomsCard(
                            message = "No live streams available right now.",
                            ctaLabel = "Go Live Now",
                            onOpenLiveSetup = onOpenLiveSetup
                        )
                    }
                }
            } else {
                items(
                    items = topRows,
                    key = { row -> row.joinToString("|") { it.id } },
                    contentType = { "room_row" }
                ) { rowRooms ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowRooms.forEach { room ->
                            val hostProfile = memberByUid[room.hostUid]
                            val rec = recommendationByRoomId[room.id]
                            LiveStreamCard(
                                room = room,
                                variant = DiscoveryCardVariant.POPULAR,
                                rankNumber = rec?.rankPosition?.takeIf { it in 1..3 && rec.popularityScore > 0 },
                                hostCity = hostProfile?.city.orEmpty(),
                                hostCountry = hostProfile?.country.orEmpty(),
                                isTrending = rec?.isTrending == true,
                                reasonTag = rec?.reasonTag.orEmpty(),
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

            // Sleek Soft-Pink-to-Sky-Blue Real-time Hot List entry strip
            item(contentType = "hot_list_banner") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.50f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFFF6A5CE),
                                        Color(0xFFB3C7FA),
                                        Color(0xFF5FA8FA)
                                    )
                                )
                            )
                            .clickable(onClick = onOpenEvents)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("realtime_hot_list_banner")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Real-time",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = HirayaVoid,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        lineHeight = 15.sp
                                    )
                                )
                                Text(
                                    text = "Hot List",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = HirayaVoid,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.5.sp,
                                        lineHeight = 15.sp
                                    )
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Open Hot List",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (remainingRows.isNotEmpty()) {
                items(
                    items = remainingRows,
                    key = { row -> row.joinToString("|") { it.id } },
                    contentType = { "room_row" }
                ) { rowRooms ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowRooms.forEach { room ->
                            val hostProfile = memberByUid[room.hostUid]
                            val rec = recommendationByRoomId[room.id]
                            LiveStreamCard(
                                room = room,
                                variant = DiscoveryCardVariant.POPULAR,
                                rankNumber = rec?.rankPosition?.takeIf { it in 1..3 && rec.popularityScore > 0 },
                                hostCity = hostProfile?.city.orEmpty(),
                                hostCountry = hostProfile?.country.orEmpty(),
                                isTrending = rec?.isTrending == true,
                                reasonTag = rec?.reasonTag.orEmpty(),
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
private fun PkDiscoveryPage(
    pkRooms: List<LiveRoom>,
    memberByUid: Map<String, MemberDirectoryProfile>,
    suppressEmptyState: Boolean = false,
    onEnterRoom: (LiveRoom) -> Unit,
    onOpenLiveSetup: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val gridCols = if (maxWidth >= 840.dp) 4 else if (maxWidth >= 600.dp) 3 else 2
        val rows = remember(pkRooms, gridCols) { pkRooms.chunked(gridCols) }

        LazyColumn(
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (pkRooms.isEmpty()) {
                if (!suppressEmptyState) {
                    item(contentType = "empty_card") {
                        EmptyLiveRoomsCard(
                            message = "No live PK battles active right now.",
                            ctaLabel = "Start a PK LIVE",
                            onOpenLiveSetup = onOpenLiveSetup
                        )
                    }
                }
            } else {
                items(
                    items = rows,
                    key = { row -> row.joinToString("|") { it.id } },
                    contentType = { "room_row" }
                ) { rowRooms ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowRooms.forEach { room ->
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
    suppressEmptyState: Boolean = false,
    onEnterRoom: (LiveRoom) -> Unit,
    onOpenLiveSetup: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val gridCols = if (maxWidth >= 840.dp) 4 else if (maxWidth >= 600.dp) 3 else 2
        val rows = remember(followingRooms, gridCols) { followingRooms.chunked(gridCols) }

        LazyColumn(
            contentPadding = PaddingValues(10.dp, 8.dp, 10.dp, 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (followingRooms.isEmpty()) {
                if (!suppressEmptyState) {
                    item(contentType = "empty_card") {
                        EmptyLiveRoomsCard(
                            message = "None of your followed hosts or friends are live right now.",
                            ctaLabel = "Start Solo LIVE",
                            onOpenLiveSetup = onOpenLiveSetup
                        )
                    }
                }
            } else {
                items(
                    items = rows,
                    key = { row -> row.joinToString("|") { it.id } },
                    contentType = { "room_row" }
                ) { rowRooms ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowRooms.forEach { room ->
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
private fun FeaturedSwipePage(
    rooms: List<LiveRoom>,
    activeCategory: DiscoveryCategory,
    topOverlayPadding: Dp,
    suppressEmptyState: Boolean = false,
    onSelectCategory: (DiscoveryCategory) -> Unit,
    onEnterRoom: (LiveRoom) -> Unit,
    onOpenLiveSetup: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HirayaFeaturedNavBackground)
    ) {
        if (rooms.isEmpty()) {
            if (!suppressEmptyState) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyLiveRoomsCard(
                        message = "No featured live streams active right now.",
                        ctaLabel = "Start Solo LIVE",
                        onOpenLiveSetup = onOpenLiveSetup
                    )
                }
            }
        } else {
            val pager = rememberPagerState(pageCount = { rooms.size.coerceAtMost(20) })
            VerticalPager(
                state = pager,
                key = { idx -> rooms[idx].id },
                modifier = Modifier.fillMaxSize()
            ) { idx ->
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
                                    color = HirayaChampagneGold,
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
    selectedCity: String,
    detectedCountryLabel: String,
    isDetectingLocation: Boolean,
    locationErrorKind: LocationErrorKind?,
    liveRooms: List<LiveRoom>,
    memberByUid: Map<String, MemberDirectoryProfile>,
    onSelectCountry: (String) -> Unit,
    onDetectGps: (applyCountryFilter: Boolean, silent: Boolean) -> Unit,
    onEnterRoom: (LiveRoom) -> Unit,
    onOpenLiveSetup: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasLocationPermission by remember { mutableStateOf(PermissionUtils.hasLocationPermission(context)) }
    var locationServicesOn by remember { mutableStateOf(LocationHelper.isLocationServicesEnabled(context)) }
    var permissionDeniedExplicitly by remember { mutableStateOf(false) }

    val exploreLocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        hasLocationPermission = granted
        locationServicesOn = LocationHelper.isLocationServicesEnabled(context)
        if (granted) {
            permissionDeniedExplicitly = false
            onDetectGps(true, false)
        } else {
            permissionDeniedExplicitly = true
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowGranted = PermissionUtils.hasLocationPermission(context)
                val nowServices = LocationHelper.isLocationServicesEnabled(context)
                if (nowGranted && (!hasLocationPermission || nowServices != locationServicesOn)) {
                    onDetectGps(false, true)
                }
                hasLocationPermission = nowGranted
                locationServicesOn = nowServices
                if (nowGranted) permissionDeniedExplicitly = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(hasLocationPermission, locationServicesOn) {
        if (hasLocationPermission && locationServicesOn) {
            onDetectGps(false, true)
        }
    }

    var showAllCountries by remember { mutableStateOf(false) }
    val countryPager = rememberPagerState(pageCount = { 2 })

    val filteredRooms = remember(selectedCountry, liveRooms, memberByUid) {
        if (selectedCountry == "ALL") liveRooms
        else {
            liveRooms.filter { room ->
                val host = memberByUid[room.hostUid]
                HirayaExploreCountries.matchesCountry(
                    selectedCountryId = selectedCountry,
                    hostCountry = host?.country.orEmpty(),
                    hostCity = host?.city.orEmpty(),
                    roomTitle = room.title,
                    roomCategory = room.category
                )
            }
        }
    }

    val roomRows = remember(filteredRooms) { filteredRooms.take(24).chunked(3) }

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
                        text = "COUNTRIES & REGIONS",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = HirayaTextSecondary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            fontSize = 11.5.sp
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
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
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

        // Trending Header + active GPS/Country pills
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TRENDING",
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = HirayaTextSecondary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        fontSize = 11.5.sp
                    )
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                                        color = HirayaChampagneGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear country filter",
                                    tint = HirayaChampagneGold,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }

                    val pillLabel = when {
                        isDetectingLocation -> "Locating..."
                        !hasLocationPermission -> if (permissionDeniedExplicitly) "Enable GPS" else "Detect Country"
                        !locationServicesOn || locationErrorKind == LocationErrorKind.SERVICES_DISABLED -> "Turn On GPS"
                        else -> "${selectedCity.ifBlank { detectedCountryLabel }}, $detectedCountryLabel"
                    }
                    Surface(
                        color = Color(0xFF142136),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, HirayaCyan.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .clickable {
                                when {
                                    permissionDeniedExplicitly && !hasLocationPermission ->
                                        PermissionUtils.openAppSettings(context)
                                    !hasLocationPermission ->
                                        exploreLocLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                                Manifest.permission.ACCESS_FINE_LOCATION
                                            )
                                        )
                                    !LocationHelper.isLocationServicesEnabled(context) ->
                                        PermissionUtils.openLocationSettings(context)
                                    else -> onDetectGps(true, false)
                                }
                            }
                            .testTag("explore_gps_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isDetectingLocation) {
                                CircularProgressIndicator(
                                    color = HirayaCyan,
                                    strokeWidth = 1.5.dp,
                                    modifier = Modifier.size(11.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = "Detect Country via GPS",
                                    tint = HirayaCyan,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = pillLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = HirayaCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp
                                )
                            )
                        }
                    }
                }
            }
        }

        // 3-Column Trending Rooms Grid (Live streams only)
        if (filteredRooms.isEmpty()) {
            item(contentType = "empty_card") {
                val regionLabel = HirayaExploreCountries.all.firstOrNull { it.id == selectedCountry }?.label ?: "this region"
                EmptyLiveRoomsCard(
                    message = if (selectedCountry == "ALL") {
                        "No live streams available right now."
                    } else {
                        "No live streams in $regionLabel right now."
                    },
                    ctaLabel = "Go Live Now",
                    onOpenLiveSetup = onOpenLiveSetup
                )
            }
        } else {
            items(
                items = roomRows,
                key = { row -> row.joinToString("|") { it.id } },
                contentType = { "explore_room_row" }
            ) { rowRooms ->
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
                                    .border(2.dp, HirayaPink, RoundedCornerShape(7.dp))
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
                        color = if (selected) HirayaPink else Color.White.copy(alpha = 0.85f),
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
    detectedCountryLabel: String,
    isDetectingLocation: Boolean,
    locationErrorKind: LocationErrorKind?,
    liveRooms: List<LiveRoom>,
    memberByUid: Map<String, MemberDirectoryProfile>,
    onSelectCity: (String) -> Unit,
    onDetectGps: (silent: Boolean) -> Unit,
    onEnterRoom: (LiveRoom) -> Unit,
    onOpenLiveSetup: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var cityPickerOpen by remember { mutableStateOf(false) }
    var showAllWhenLocalEmpty by remember { mutableStateOf(false) }
    var hasLocationPermission by remember { mutableStateOf(PermissionUtils.hasLocationPermission(context)) }
    var locationServicesOn by remember { mutableStateOf(LocationHelper.isLocationServicesEnabled(context)) }
    var askedPermissionOnce by remember { mutableStateOf(false) }
    var deniedPermission by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        hasLocationPermission = granted
        locationServicesOn = LocationHelper.isLocationServicesEnabled(context)
        if (granted) {
            deniedPermission = false
            onDetectGps(false)
        } else {
            deniedPermission = true
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowGranted = PermissionUtils.hasLocationPermission(context)
                val nowServices = LocationHelper.isLocationServicesEnabled(context)
                if (nowGranted && (!hasLocationPermission || nowServices != locationServicesOn)) {
                    onDetectGps(true)
                }
                hasLocationPermission = nowGranted
                locationServicesOn = nowServices
                if (nowGranted) deniedPermission = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(hasLocationPermission, locationServicesOn) {
        if (hasLocationPermission) {
            if (locationServicesOn) {
                onDetectGps(true)
            }
        } else if (!askedPermissionOnce) {
            askedPermissionOnce = true
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    val matchedLocalRooms = remember(liveRooms, memberByUid, selectedCity) {
        liveRooms
            .map { room ->
                val host = memberByUid[room.hostUid]
                val score = HirayaExploreCountries.cityMatchScore(
                    selectedCity = selectedCity,
                    hostCity = host?.city.orEmpty(),
                    hostCountry = host?.country.orEmpty(),
                    roomTitle = room.title,
                    roomCategory = room.category
                )
                room to score
            }
            .filter { (_, score) -> score > 0 }
            .sortedByDescending { (_, score) -> score }
            .map { (room, _) -> room }
    }

    val displayedRooms = remember(matchedLocalRooms, liveRooms, showAllWhenLocalEmpty) {
        if (matchedLocalRooms.isNotEmpty() || !showAllWhenLocalEmpty) matchedLocalRooms else liveRooms
    }
    val nearbyRows = remember(displayedRooms) { displayedRooms.chunked(2) }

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
                        color = Color(0xFF101F33),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, HirayaCyan.copy(alpha = 0.48f)),
                        modifier = Modifier
                            .clickable {
                                when {
                                    deniedPermission && !hasLocationPermission ->
                                        PermissionUtils.openAppSettings(context)
                                    !hasLocationPermission ->
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                                Manifest.permission.ACCESS_FINE_LOCATION
                                            )
                                        )
                                    !LocationHelper.isLocationServicesEnabled(context) ->
                                        PermissionUtils.openLocationSettings(context)
                                    else -> onDetectGps(false)
                                }
                            }
                            .testTag("nearby_gps_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isDetectingLocation) {
                                CircularProgressIndicator(
                                    color = HirayaCyan,
                                    strokeWidth = 1.6.dp,
                                    modifier = Modifier.size(12.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = "Refresh GPS location",
                                    tint = HirayaCyan,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = when {
                                    isDetectingLocation -> "Locating..."
                                    !hasLocationPermission -> "Allow GPS"
                                    !locationServicesOn -> "GPS Off"
                                    else -> "GPS: $selectedCity"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = HirayaCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            )
                        }
                    }
                }

                if (!hasLocationPermission || !locationServicesOn || locationErrorKind == LocationErrorKind.SERVICES_DISABLED) {
                    Surface(
                        color = HirayaSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HirayaSkyBlue.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = when {
                                    !hasLocationPermission -> "Allow Location permission for accurate nearby streams & city."
                                    else -> "Turn on device Location/GPS to detect your exact city."
                                },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = Color.White.copy(alpha = 0.88f),
                                    fontSize = 11.5.sp
                                ),
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Surface(
                                color = HirayaCyan,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.clickable {
                                    if (!hasLocationPermission) {
                                        if (deniedPermission) PermissionUtils.openAppSettings(context)
                                        else locationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                                Manifest.permission.ACCESS_FINE_LOCATION
                                            )
                                        )
                                    } else {
                                        PermissionUtils.openLocationSettings(context)
                                    }
                                }
                            ) {
                                Text(
                                    text = if (!hasLocationPermission) {
                                        if (deniedPermission) "Settings" else "Allow"
                                    } else {
                                        "Turn On"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = HirayaVoid,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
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
                                color = if (selected) HirayaPink else HirayaSurfaceElevated,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = c,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = if (selected) Color.White else HirayaTextPrimary,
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

        if (matchedLocalRooms.isEmpty() && !showAllWhenLocalEmpty) {
            item(contentType = "empty_card") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    EmptyLiveRoomsCard(
                        message = "No live streams in $selectedCity right now.",
                        ctaLabel = "Start Solo LIVE",
                        onOpenLiveSetup = onOpenLiveSetup
                    )
                    if (liveRooms.isNotEmpty()) {
                        Surface(
                            color = HirayaSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, HirayaSkyBlue.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAllWhenLocalEmpty = true }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Show All Active Live Rooms (${liveRooms.size})",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = HirayaCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            }
        } else {
            if (matchedLocalRooms.isEmpty() && showAllWhenLocalEmpty) {
                item(contentType = "nearby_notice") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "No streams in $selectedCity · Showing all active ($detectedCountryLabel)",
                            style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextSecondary)
                        )
                        Text(
                            text = "Filter $selectedCity",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = HirayaCyan,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.clickable { showAllWhenLocalEmpty = false }
                        )
                    }
                }
            }
            items(
                items = nearbyRows,
                key = { pair -> pair.joinToString("|") { it.id } },
                contentType = { "room_row" }
            ) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { room ->
                        val host = memberByUid[room.hostUid]
                        LiveStreamCard(
                            room = room,
                            variant = DiscoveryCardVariant.NEARBY,
                            hostCity = host?.city?.ifBlank { host.country.ifBlank { selectedCity } } ?: selectedCity,
                            hostCountry = host?.country.orEmpty(),
                            onClick = { onEnterRoom(room) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun EmptyLiveRoomsCard(
    onOpenLiveSetup: () -> Unit,
    message: String = "No live streams available right now.",
    ctaLabel: String = "Go Live Now"
) {
    Surface(
        color = HirayaSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.75.dp, HirayaBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = HirayaTextSecondary,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp
                )
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.horizontalGradient(listOf(HirayaPinkDeep, HirayaSkyBlueDeep)))
                    .clickable(onClick = onOpenLiveSetup)
                    .heightIn(min = 40.dp)
                    .padding(horizontal = 20.dp, vertical = 9.dp)
                    .testTag("empty_go_live_cta"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ctaLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                )
            }
        }
    }
}
