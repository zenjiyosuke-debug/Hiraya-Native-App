package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.LocalNetworkAppState
import com.example.core.NetworkLoadingPolicy
import com.example.core.rememberDebouncedBlurredLoading
import com.example.data.model.DiscoveryRecommendationItem
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomType
import com.example.ui.components.ConnectionLostStateView
import com.example.ui.components.DiscoveryCardVariant
import com.example.ui.components.HirayaAppBackdrop
import com.example.ui.components.LiveStreamCard
import com.example.ui.components.NetworkBlurredLoadingOverlay
import com.example.ui.components.VoiceRoomCard
import com.example.ui.components.hirayaLoadingBlur
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVoid

private val PartyFilterTabs = listOf("All", "Multi-Guest", "Voice")
private val PartyGoldPillBrush = Brush.horizontalGradient(listOf(Color(0xFFF3C35F), Color(0xFFC58A2A)))

@Composable
fun PartyRoomsScreen(
    liveRooms: List<LiveRoom>,
    onEnterRoom: (LiveRoom) -> Unit,
    onStartPartyRoom: (LiveRoomType) -> Unit,
    discoveryRecommendations: List<DiscoveryRecommendationItem> = emptyList(),
    isLoadingRooms: Boolean = false,
    isLocalGuestSession: Boolean = false,
    onRefreshNetwork: () -> Unit = {},
    onBlockedOfflineAction: () -> Unit = {},
    listState: androidx.compose.foundation.lazy.LazyListState = androidx.compose.foundation.lazy.rememberLazyListState()
) {
    var filterTab by remember { mutableIntStateOf(0) } // 0=All, 1=Multi-Guest, 2=Voice

    val recIndexByRoomId = remember(discoveryRecommendations) {
        discoveryRecommendations.mapIndexed { index, item -> item.room.id to index }.toMap()
    }
    val recByRoomId = remember(discoveryRecommendations) {
        discoveryRecommendations.associateBy { it.room.id }
    }

    val multiGuestRooms = remember(liveRooms, recIndexByRoomId) {
        liveRooms
            .filter { it.isActive && it.typeEnum == LiveRoomType.MULTI_GUEST }
            .sortedWith(
                compareBy<LiveRoom> { recIndexByRoomId[it.id] ?: Int.MAX_VALUE }
                    .thenByDescending { it.heatScore }
            )
    }
    val voiceRooms = remember(liveRooms, recIndexByRoomId) {
        liveRooms
            .filter { it.isActive && it.typeEnum == LiveRoomType.VOICE }
            .sortedWith(
                compareBy<LiveRoom> { recIndexByRoomId[it.id] ?: Int.MAX_VALUE }
                    .thenByDescending { it.heatScore }
            )
    }

    val showMultiGuest = filterTab == 0 || filterTab == 1
    val showVoice = filterTab == 0 || filterTab == 2

    val networkState = LocalNetworkAppState.current
    val signalInfo = networkState.signalInfo
    val hideOnlineContent = !isLocalGuestSession && networkState.isContentHiddenForOffline
    val canExecuteOnline = isLocalGuestSession || networkState.canExecuteOnlineAction
    val guardedEnterRoom: (LiveRoom) -> Unit = remember(canExecuteOnline, onEnterRoom, onBlockedOfflineAction) {
        { room ->
            if (canExecuteOnline) onEnterRoom(room) else onBlockedOfflineAction()
        }
    }
    val guardedStartPartyRoom: (LiveRoomType) -> Unit = remember(canExecuteOnline, onStartPartyRoom, onBlockedOfflineAction) {
        { type ->
            if (canExecuteOnline) onStartPartyRoom(type) else onBlockedOfflineAction()
        }
    }
    val showBlurredLoading = rememberDebouncedBlurredLoading(
        isPendingNetworkWork = isLoadingRooms && !hideOnlineContent && canExecuteOnline,
        hasLocalContentReady = liveRooms.isNotEmpty(),
        signalInfo = signalInfo,
        isLocalOrOfflinePreview = isLocalGuestSession,
        key = "party_rooms"
    )
    val loadingLabel = remember(signalInfo) {
        NetworkLoadingPolicy.loadingStatusLabel(signalInfo)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        HirayaAppBackdrop()
        val multiGuestCols = if (maxWidth >= 840.dp) 4 else if (maxWidth >= 600.dp) 3 else 2
        val multiGuestRows = remember(multiGuestRooms, multiGuestCols) { multiGuestRooms.chunked(multiGuestCols) }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .hirayaLoadingBlur(showBlurredLoading),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Minimal Web Header: "Hiraya Party" + Pill Switcher (All | Multi-Guest | Voice)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "HIRAYA PARTY",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp,
                            brush = Brush.horizontalGradient(
                                listOf(Color(0xFFFFF7D6), Color(0xFFF5CA69), Color(0xFFC58A2A))
                            )
                        )
                    )

                    Surface(
                        color = Color(0xFF0A0A0D),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, Color(0x2EE7C067))
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PartyFilterTabs.forEachIndexed { idx, label ->
                                val active = filterTab == idx
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .then(
                                            if (active) {
                                                Modifier.background(PartyGoldPillBrush)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable { filterTab = idx }
                                        .padding(horizontal = 11.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (active) Color(0xFF14110A) else HirayaTextSecondary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (hideOnlineContent) {
                item(key = "party_offline_state") {
                    ConnectionLostStateView(
                        networkState = networkState,
                        onRefresh = onRefreshNetwork,
                        modifier = Modifier.heightIn(min = 380.dp)
                    )
                }
            } else {
            // Multi-Guest Grid or Empty State
            if (showMultiGuest) {
                if (multiGuestRooms.isNotEmpty()) {
                    items(
                        items = multiGuestRows,
                        key = { row -> row.joinToString("|") { it.id } },
                        contentType = { "multiguest_row" }
                    ) { rowRooms ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowRooms.forEach { room ->
                                val rec = recByRoomId[room.id]
                                LiveStreamCard(
                                    room = room,
                                    variant = DiscoveryCardVariant.POPULAR,
                                    rankNumber = rec?.rankPosition?.takeIf { it in 1..3 && rec.popularityScore > 0 },
                                    showEventBadges = true,
                                    isTrending = rec?.isTrending == true,
                                    reasonTag = rec?.reasonTag.orEmpty(),
                                    onClick = { guardedEnterRoom(room) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(multiGuestCols - rowRooms.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    item {
                        Surface(
                            color = Color(0xFF101014),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0x28E7C067)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 22.dp, horizontal = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "No active Multi-Guest rooms.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = HirayaTextSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(PartyGoldPillBrush)
                                        .clickable { guardedStartPartyRoom(LiveRoomType.MULTI_GUEST) }
                                        .heightIn(min = 40.dp)
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                        .testTag("party_start_multiguest_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Videocam,
                                            contentDescription = null,
                                            tint = Color(0xFF14110A),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Go Multi-Guest",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                color = Color(0xFF14110A),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Voice Rooms Cards or Empty State
            if (showVoice) {
                if (voiceRooms.isNotEmpty()) {
                    itemsIndexed(
                        items = voiceRooms,
                        key = { _, r -> r.id },
                        contentType = { _, _ -> "voice_room" }
                    ) { idx, room ->
                        VoiceRoomCard(
                            room = room,
                            accentIndex = idx,
                            onClick = { guardedEnterRoom(room) }
                        )
                    }
                } else {
                    item {
                        Surface(
                            color = Color(0xFF101014),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0x28E7C067)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 22.dp, horizontal = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "No active Voice rooms.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = HirayaTextSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(PartyGoldPillBrush)
                                        .clickable { guardedStartPartyRoom(LiveRoomType.VOICE) }
                                        .heightIn(min = 40.dp)
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                        .testTag("party_start_voice_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Mic,
                                            contentDescription = null,
                                            tint = Color(0xFF14110A),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Open Voice Room",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                color = Color(0xFF14110A),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp
                                            )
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

        NetworkBlurredLoadingOverlay(
            visible = showBlurredLoading,
            label = loadingLabel,
            scrimColors = listOf(
                Color(0xA6070709),
                Color(0xC0050507),
                Color(0xD2000000)
            ),
            testTag = "party_network_loading_overlay"
        )
    }
}
