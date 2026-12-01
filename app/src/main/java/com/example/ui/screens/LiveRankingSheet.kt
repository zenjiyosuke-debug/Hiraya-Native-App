package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.TimeUtils
import com.example.data.domain.GlobalRankingEngine
import com.example.data.model.GiftTransaction
import com.example.data.model.GlobalRankCategory
import com.example.data.model.GlobalRankEntry
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomViewer
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.RankingHistoryWinner
import com.example.data.model.RankingPeriod
import com.example.data.model.RankingRulesConfig
import com.example.data.model.RankingSnapshot
import com.example.data.model.RoomTelemetrySnapshot
import com.example.data.model.UserAccount
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.SyncImmersiveDialogWindow
import com.example.ui.theme.HirayaChampagneGold
import com.example.ui.theme.HirayaCyan
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaInnerPanel
import com.example.ui.theme.HirayaLiveCtaCyan
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletBright
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay

enum class LiveRankTab(val id: String, val label: String) {
    ROOM("room", "Room Rank"),
    POPULARITY("popularity", "Popularity Rank"),
    RICH("rich", "Rich Rank");

    fun toCategory(): GlobalRankCategory = when (this) {
        ROOM -> GlobalRankCategory.ROOM
        POPULARITY -> GlobalRankCategory.POPULARITY
        RICH -> GlobalRankCategory.RICH
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveRankingBottomSheet(
    initialTab: LiveRankTab,
    currentRoom: LiveRoom,
    account: UserAccount,
    liveRooms: List<LiveRoom>,
    members: List<MemberDirectoryProfile>,
    giftTransactions: List<GiftTransaction>,
    viewers: List<LiveRoomViewer> = emptyList(),
    roomTelemetry: Map<String, RoomTelemetrySnapshot> = emptyMap(),
    rulesConfig: RankingRulesConfig = RankingRulesConfig(),
    serverEntries: List<GlobalRankEntry> = emptyList(),
    rankingSnapshots: List<RankingSnapshot> = emptyList(),
    onRefreshRankings: (GlobalRankCategory, RankingPeriod) -> Unit = { _, _ -> },
    onInspectMember: (MemberDirectoryProfile) -> Unit = {},
    onDismiss: () -> Unit,
    onNavigateToRoom: (LiveRoom) -> Unit,
    onOpenGift: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var selectedPeriod by remember { mutableStateOf(RankingPeriod.DAILY) }
    var showHistoryMode by remember { mutableStateOf(false) }
    var hostNavBlockedNote by remember { mutableStateOf<String?>(null) }
    val isLiveHost = currentRoom.hostUid == account.uid

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(selectedPeriod) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    LaunchedEffect(selectedTab, selectedPeriod) {
        onRefreshRankings(selectedTab.toCategory(), selectedPeriod)
    }

    val activeWindow = remember(selectedPeriod, nowMs / 60_000L) {
        TimeUtils.computeUtcRankingWindow(selectedPeriod.value, nowMs)
    }
    val countdownLabel = remember(activeWindow.endsAtMs, nowMs) {
        TimeUtils.formatUtcResetCountdown(activeWindow.endsAtMs - nowMs)
    }

    val memberMap = remember(members) { members.associateBy { it.uid } }
    val allRooms = remember(currentRoom, liveRooms) { (listOf(currentRoom) + liveRooms).distinctBy { it.id } }
    val roomsById = remember(allRooms) { allRooms.associateBy { it.id } }
    val viewersByRoom = remember(currentRoom.id, viewers) { mapOf(currentRoom.id to viewers) }

    val entries: List<GlobalRankEntry> = remember(
        selectedTab,
        selectedPeriod,
        activeWindow.periodKey,
        allRooms,
        members,
        giftTransactions,
        viewersByRoom,
        roomTelemetry,
        rulesConfig,
        serverEntries
    ) {
        val matchingServer = serverEntries.filter {
            it.category == selectedTab.id &&
                it.period == selectedPeriod.value &&
                (it.periodKey.isBlank() || it.periodKey == activeWindow.periodKey)
        }
        val computedFallback = when (selectedTab) {
            LiveRankTab.ROOM -> GlobalRankingEngine.computeRoomRankEntries(
                rooms = allRooms,
                giftTransactions = giftTransactions,
                viewersByRoom = viewersByRoom,
                telemetryByRoom = roomTelemetry,
                memberByUid = memberMap,
                rules = rulesConfig,
                period = selectedPeriod,
                nowMs = nowMs
            )
            LiveRankTab.POPULARITY -> GlobalRankingEngine.computePopularityRankEntries(
                rooms = allRooms,
                giftTransactions = giftTransactions,
                viewersByRoom = viewersByRoom,
                telemetryByRoom = roomTelemetry,
                memberByUid = memberMap,
                rules = rulesConfig,
                period = selectedPeriod,
                nowMs = nowMs
            )
            LiveRankTab.RICH -> GlobalRankingEngine.computeRichRankEntries(
                giftTransactions = giftTransactions,
                memberByUid = memberMap,
                period = selectedPeriod,
                nowMs = nowMs
            )
        }
        GlobalRankingEngine.mergeWithServerEntries(matchingServer, computedFallback, roomsById)
    }

    val historySnapshots = remember(rankingSnapshots, selectedTab, selectedPeriod) {
        rankingSnapshots.filter {
            it.category == selectedTab.id && it.period == selectedPeriod.value
        }
    }

    val topThree = entries.take(3)
    val restEntries = entries.drop(3)
    val currentUserEntry = remember(entries, selectedTab, account.uid, currentRoom.id) {
        when (selectedTab) {
            LiveRankTab.RICH -> entries.firstOrNull { it.uid == account.uid }
            LiveRankTab.ROOM, LiveRankTab.POPULARITY ->
                entries.firstOrNull { it.hostUid == account.uid || (currentRoom.hostUid == account.uid && it.roomId == currentRoom.id) }
        }
    }
    val scoreUnit = if (selectedTab == LiveRankTab.RICH) "Diamonds" else "pts"

    val handleEntryClick: (GlobalRankEntry) -> Unit = { entry ->
        if (selectedTab == LiveRankTab.RICH) {
            val profile = memberMap[entry.uid] ?: MemberDirectoryProfile(
                uid = entry.uid,
                username = entry.username.ifBlank { entry.displayName.lowercase().replace(" ", "_") },
                displayName = entry.displayName.ifBlank { "Supporter" },
                profilePicture = entry.avatarUrl,
                userLevel = entry.userLevel,
                vipLevel = entry.vipLevel
            )
            onDismiss()
            onInspectMember(profile)
        } else {
            val targetRoom = entry.room ?: roomsById[entry.roomId]
            if (targetRoom != null) {
                if (isLiveHost && targetRoom.id != currentRoom.id) {
                    hostNavBlockedNote = "You are currently live. End your stream before visiting another live room."
                } else if (!targetRoom.isActive) {
                    hostNavBlockedNote = "This live stream has ended."
                } else {
                    onDismiss()
                    if (targetRoom.id != currentRoom.id) {
                        onNavigateToRoom(targetRoom)
                    }
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = HirayaSurface,
        dragHandle = null
    ) {
        SyncImmersiveDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(HirayaSurface)
        ) {
            // Top Global Category Tabs + Close X
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiveRankTab.entries.forEach { tab ->
                        val active = selectedTab == tab
                        Column(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { selectedTab = tab }
                                .testTag("live_rank_tab_${tab.id}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = tab.label,
                                fontSize = 14.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else HirayaTextMuted,
                                maxLines = 1
                            )
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(18.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (active) Color(0xFFC084FC) else Color.Transparent)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("live_rank_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close rankings", tint = HirayaTextSecondary)
                }
            }

            // Period Pills (Daily / Weekly / Monthly) + Live/History Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RankingPeriod.entries.forEach { period ->
                        val active = selectedPeriod == period
                        Surface(
                            color = if (active) HirayaViolet else HirayaInnerPanel,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, if (active) HirayaVioletBright else Color.White.copy(alpha = 0.1f)),
                            modifier = Modifier
                                .clickable { selectedPeriod = period }
                                .testTag("live_rank_period_${period.value}")
                        ) {
                            Text(
                                text = period.label,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                fontSize = 11.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else HirayaTextSecondary
                            )
                        }
                    }
                }

                Surface(
                    color = if (showHistoryMode) HirayaGold.copy(alpha = 0.2f) else HirayaInnerPanel,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(
                        1.dp,
                        if (showHistoryMode) HirayaGold else Color.White.copy(alpha = 0.12f)
                    ),
                    modifier = Modifier
                        .clickable { showHistoryMode = !showHistoryMode }
                        .testTag("live_rank_history_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = "Toggle Ranking History",
                            tint = if (showHistoryMode) HirayaGold else HirayaTextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (showHistoryMode) "Live" else "History",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (showHistoryMode) HirayaGold else HirayaTextSecondary
                        )
                    }
                }
            }

            // Authoritative UTC Window + Countdown Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Global · ${activeWindow.dateRangeLabel}",
                    fontSize = 11.sp,
                    color = HirayaTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = HirayaCyan,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Resets in $countdownLabel UTC",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HirayaCyan
                    )
                }
            }

            // Leaderboard Content (Live vs History)
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(352.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showHistoryMode) {
                    if (historySnapshots.isEmpty()) {
                        item(key = "empty_history") {
                            EmptyRankNoticeCard(
                                title = "No archived ${selectedPeriod.label.lowercase()} winners yet",
                                body = "Completed UTC ${selectedPeriod.label.lowercase()} windows are archived here without overwriting live records."
                            )
                        }
                    } else {
                        items(historySnapshots, key = { it.id }) { snapshot ->
                            RankingHistoryArchiveCard(
                                snapshot = snapshot,
                                scoreUnit = scoreUnit,
                                onInspectWinner = { winner ->
                                    if (selectedTab == LiveRankTab.RICH) {
                                        val profile = memberMap[winner.uid] ?: MemberDirectoryProfile(
                                            uid = winner.uid,
                                            username = winner.username.ifBlank { winner.displayName.lowercase().replace(" ", "_") },
                                            displayName = winner.displayName,
                                            profilePicture = winner.avatarUrl
                                        )
                                        onDismiss()
                                        onInspectMember(profile)
                                    } else {
                                        roomsById[winner.roomId]?.takeIf { it.isActive }?.let { active ->
                                            if (isLiveHost && active.id != currentRoom.id) {
                                                hostNavBlockedNote = "You are currently live. End your stream before visiting another live room."
                                            } else {
                                                onDismiss()
                                                if (active.id != currentRoom.id) onNavigateToRoom(active)
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                } else {
                    if (topThree.isNotEmpty()) {
                        item(key = "podium_row") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                listOf(1, 0, 2).forEach { idx ->
                                    val item = topThree.getOrNull(idx)
                                    val rank = idx + 1
                                    PodiumSlotCard(
                                        rank = rank,
                                        entry = item,
                                        isRichTab = selectedTab == LiveRankTab.RICH,
                                        scoreUnit = scoreUnit,
                                        onClick = { item?.let(handleEntryClick) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    } else {
                        item(key = "empty_ranks") {
                            EmptyRankNoticeCard(
                                title = "No ranking activity yet",
                                body = when (selectedTab) {
                                    LiveRankTab.ROOM -> "Host active live streams with genuine engagement, watch time, and gifts to enter Room Rank."
                                    LiveRankTab.POPULARITY -> "Build viewer retention and momentum to climb the Global Popularity Rank."
                                    LiveRankTab.RICH -> "Send completed gifts in live rooms to appear on the Global Rich Rank."
                                }
                            )
                        }
                    }

                    items(restEntries, key = { "${selectedTab.id}_${selectedPeriod.value}_${it.id}" }) { row ->
                        val title = if (selectedTab == LiveRankTab.RICH) {
                            row.displayName.ifBlank { "Supporter" }
                        } else {
                            row.roomName.ifBlank { row.displayName }
                        }
                        val subtitle = when (selectedTab) {
                            LiveRankTab.RICH -> "${row.supporterTier.ifBlank { "Supporter" }} · Lv.${row.userLevel}"
                            LiveRankTab.ROOM -> "Host: ${row.hostName.ifBlank { row.displayName }} · ${row.uniqueViewers} viewers"
                            LiveRankTab.POPULARITY -> "${row.hostName.ifBlank { row.displayName }} · ${row.qualifiedWatchMinutes}m watch"
                        }
                        val thumbUrl = if (selectedTab == LiveRankTab.RICH) {
                            row.avatarUrl
                        } else {
                            row.roomThumbnail.ifBlank { row.avatarUrl }
                        }
                        val canClick = selectedTab == LiveRankTab.RICH || row.room != null || roomsById[row.roomId] != null

                        Surface(
                            color = HirayaInnerPanel,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = canClick) { handleEntryClick(row) }
                                .testTag("live_rank_row_${row.rank}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "${row.rank}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = HirayaTextMuted,
                                    modifier = Modifier.width(24.dp)
                                )
                                HirayaAvatar(
                                    imageUrl = thumbUrl,
                                    displayName = title,
                                    size = 38.dp,
                                    showRing = false
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = title,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (row.isTrending && selectedTab != LiveRankTab.RICH) {
                                            Surface(
                                                color = HirayaMagenta.copy(alpha = 0.25f),
                                                shape = RoundedCornerShape(999.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.TrendingUp,
                                                        contentDescription = null,
                                                        tint = HirayaGold,
                                                        modifier = Modifier.size(10.dp)
                                                    )
                                                    Text(
                                                        text = "Trending",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = HirayaGold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = subtitle,
                                        fontSize = 11.sp,
                                        color = HirayaTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (selectedTab == LiveRankTab.RICH) {
                                        Icon(
                                            imageVector = Icons.Rounded.Diamond,
                                            contentDescription = null,
                                            tint = HirayaCyan,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Text(
                                        text = "${formatCompactLiveCount(row.score)} $scoreUnit",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = HirayaGold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!hostNavBlockedNote.isNullOrBlank()) {
                Text(
                    text = hostNavBlockedNote.orEmpty(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HirayaGold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            // Sticky Bottom User Rank Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HirayaInnerPanel)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = currentUserEntry?.let { "#${it.rank}" } ?: "--",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = HirayaChampagneGold
                    )
                    HirayaAvatar(
                        imageUrl = account.profilePicture,
                        displayName = account.displayName,
                        size = 36.dp,
                        showRing = false
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = account.displayName,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currentUserEntry?.let {
                                "${formatCompactLiveCount(it.score)} $scoreUnit"
                            } ?: "Unranked in ${selectedTab.label}",
                            fontSize = 11.sp,
                            color = HirayaTextSecondary,
                            maxLines = 1
                        )
                    }
                }

                Button(
                    onClick = {
                        onDismiss()
                        onOpenGift()
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HirayaLiveCtaCyan,
                        contentColor = Color(0xFF04131A)
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .testTag("live_rank_send_gift_button")
                ) {
                    Text("Send Gift", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun EmptyRankNoticeCard(title: String, body: String) {
    Surface(
        color = HirayaInnerPanel,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                text = body,
                fontSize = 12.sp,
                color = HirayaTextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun RankingHistoryArchiveCard(
    snapshot: RankingSnapshot,
    scoreUnit: String,
    onInspectWinner: (RankingHistoryWinner) -> Unit
) {
    Surface(
        color = HirayaInnerPanel,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, HirayaGold.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = snapshot.periodLabel.ifBlank { snapshot.periodKey },
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = HirayaGold
                )
                Text(
                    text = "Finalized",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HirayaCyan
                )
            }
            snapshot.winners.take(3).forEach { winner ->
                val title = if (winner.entryType == "room") {
                    winner.roomName.ifBlank { winner.displayName }
                } else {
                    winner.displayName
                }
                val subtitle = if (winner.entryType == "room") {
                    "Host: ${winner.hostName.ifBlank { winner.displayName }}"
                } else {
                    "@${winner.username.ifBlank { "supporter" }}"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onInspectWinner(winner) }
                        .padding(vertical = 4.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "#${winner.rank}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = when (winner.rank) {
                            1 -> Color(0xFFF59E0B)
                            2 -> Color(0xFF93C5FD)
                            else -> Color(0xFFFB923C)
                        }
                    )
                    HirayaAvatar(
                        imageUrl = if (winner.entryType == "room") winner.roomThumbnail.ifBlank { winner.avatarUrl } else winner.avatarUrl,
                        displayName = title,
                        size = 30.dp,
                        showRing = false
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            fontSize = 10.sp,
                            color = HirayaTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${formatCompactLiveCount(winner.score)} $scoreUnit",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = HirayaGold
                    )
                }
            }
        }
    }
}

@Composable
private fun PodiumSlotCard(
    rank: Int,
    entry: GlobalRankEntry?,
    isRichTab: Boolean,
    scoreUnit: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when (rank) {
        1 -> Color(0xFFF59E0B)
        2 -> Color(0xFF60A5FA)
        else -> Color(0xFFF97316)
    }
    val podiumHeight = if (rank == 1) 174.dp else 152.dp
    val title = entry?.let {
        if (isRichTab) it.displayName.ifBlank { "Supporter" } else it.roomName.ifBlank { it.displayName }
    }.orEmpty()
    val thumb = entry?.let {
        if (isRichTab) it.avatarUrl else it.roomThumbnail.ifBlank { it.avatarUrl }
    }.orEmpty()

    Box(
        modifier = modifier
            .height(podiumHeight)
            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 8.dp, bottomEnd = 8.dp))
            .background(
                Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.2f), HirayaSurface.copy(alpha = 0.1f))
                )
            )
            .border(
                1.dp,
                accent.copy(alpha = 0.35f),
                RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
            )
            .clickable(enabled = entry != null, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        if (entry == null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text("Top $rank", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = HirayaTextMuted)
                Text("Open", fontSize = 10.sp, color = HirayaTextMuted)
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (rank == 1) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = "Top 1",
                        tint = HirayaGold,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Box {
                    Box(
                        modifier = Modifier
                            .size(if (rank == 1) 54.dp else 46.dp)
                            .clip(CircleShape)
                            .border(2.dp, accent, CircleShape)
                    ) {
                        HirayaAvatar(
                            imageUrl = thumb,
                            displayName = title,
                            size = if (rank == 1) 54.dp else 46.dp,
                            showRing = false
                        )
                    }
                    Surface(
                        color = accent,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(18.dp)
                            .align(Alignment.TopEnd)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$rank",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF1A0836)
                            )
                        }
                    }
                }
                Text(
                    text = title,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                if (!isRichTab && entry.hostName.isNotBlank()) {
                    Text(
                        text = entry.hostName,
                        fontSize = 9.5.sp,
                        color = HirayaTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
                Text(
                    text = "${formatCompactLiveCount(entry.score)} $scoreUnit",
                    fontSize = 10.sp,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1
                )
            }
        }
    }
}
