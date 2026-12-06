package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Schedule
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
import com.example.data.model.RankingPeriod
import com.example.data.model.RankingRulesConfig
import com.example.data.model.RankingSnapshot
import com.example.data.model.RankingSyncState
import com.example.data.model.RoomTelemetrySnapshot
import com.example.data.model.UserAccount
import com.example.ui.components.GlobalRankingHistoryCard
import com.example.ui.components.GlobalRankingPodium
import com.example.ui.components.GlobalRankingRowCard
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.RankingSyncStatusBanner
import com.example.ui.components.SyncImmersiveDialogWindow
import com.example.ui.components.stableModalBottomSheetWindowInsets
import com.example.ui.theme.HirayaChampagneGold
import com.example.ui.theme.HirayaCyan
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaInnerPanel
import com.example.ui.theme.HirayaLiveCtaCyan
import com.example.ui.theme.HirayaPink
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
    syncState: RankingSyncState = RankingSyncState(),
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
            LiveRankTab.POPULARITY -> entries.firstOrNull { it.uid == account.uid || it.hostUid == account.uid }
            LiveRankTab.ROOM -> entries.firstOrNull { it.roomId == currentRoom.id || it.hostUid == account.uid }
        }
    }
    val scoreUnit = if (selectedTab == LiveRankTab.RICH) "Diamonds" else "Beans"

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
            val activeHostRoom = if (selectedTab == LiveRankTab.POPULARITY) {
                val hostKey = entry.hostUid.ifBlank { entry.uid }
                allRooms.firstOrNull { it.hostUid == hostKey && it.isActive }
            } else {
                null
            }
            val targetRoom = activeHostRoom ?: entry.room ?: roomsById[entry.roomId]
            if (targetRoom != null && targetRoom.isActive) {
                if (isLiveHost && targetRoom.id != currentRoom.id) {
                    hostNavBlockedNote = "You are currently live. End your stream before visiting another live room."
                } else {
                    onDismiss()
                    if (targetRoom.id != currentRoom.id) {
                        onNavigateToRoom(targetRoom)
                    }
                }
            } else if (selectedTab == LiveRankTab.POPULARITY) {
                val hostKey = entry.hostUid.ifBlank { entry.uid }
                val profile = memberMap[hostKey] ?: MemberDirectoryProfile(
                    uid = hostKey,
                    username = entry.username.ifBlank { entry.hostName.lowercase().replace(" ", "_") },
                    displayName = entry.hostName.ifBlank { entry.displayName },
                    profilePicture = entry.avatarUrl,
                    userLevel = entry.userLevel,
                    vipLevel = entry.vipLevel
                )
                onDismiss()
                onInspectMember(profile)
            } else {
                hostNavBlockedNote = "This live stream has ended."
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        dragHandle = null,
        contentWindowInsets = { stableModalBottomSheetWindowInsets() }
    ) {
        SyncImmersiveDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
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
                                color = if (active) Color(0xFF0F172A) else Color(0xFF64748B),
                                maxLines = 1
                            )
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(18.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (active) Color(0xFFD97706) else Color.Transparent)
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
                    Icon(Icons.Rounded.Close, contentDescription = "Close rankings", tint = Color(0xFF475569))
                }
            }

            // Period Pills (Hours / Daily / Weekly) + Live/History Toggle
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
                            color = if (active) HirayaViolet else Color(0xFFF8FAFC),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, if (active) HirayaViolet else Color(0xFFE2E8F0)),
                            modifier = Modifier
                                .clickable { selectedPeriod = period }
                                .testTag("live_rank_period_${period.value}")
                        ) {
                            Text(
                                text = period.label,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                fontSize = 11.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else Color(0xFF334155)
                            )
                        }
                    }
                }

                Surface(
                    color = if (showHistoryMode) Color(0xFFFFFBEB) else Color(0xFFF8FAFC),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(
                        1.dp,
                        if (showHistoryMode) HirayaGold else Color(0xFFE2E8F0)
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
                            tint = if (showHistoryMode) Color(0xFFB45309) else Color(0xFF334155),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (showHistoryMode) "Live" else "History",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (showHistoryMode) Color(0xFFB45309) else Color(0xFF334155)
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
                    color = Color(0xFF64748B),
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
                        tint = Color(0xFF0284C7),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Resets in $countdownLabel UTC",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF0284C7)
                    )
                }
            }

            RankingSyncStatusBanner(
                syncState = syncState,
                isEmpty = if (showHistoryMode) historySnapshots.isEmpty() else entries.isEmpty(),
                onRetry = { onRefreshRankings(selectedTab.toCategory(), selectedPeriod) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                lightTheme = true
            )

            // Leaderboard Content (Live vs History)
            AnimatedContent(
                targetState = Triple(selectedTab, selectedPeriod, showHistoryMode),
                label = "live_rank_content_transition"
            ) { (_, _, historyVisible) ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(352.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (historyVisible) {
                        if (historySnapshots.isEmpty()) {
                            item(key = "empty_history") {
                                EmptyRankNoticeCard(
                                    title = "No archived ${selectedPeriod.label.lowercase()} winners yet",
                                    body = "Completed UTC ${selectedPeriod.label.lowercase()} windows are archived here without overwriting live records."
                                )
                            }
                        } else {
                            items(historySnapshots, key = { it.id }) { snapshot ->
                                GlobalRankingHistoryCard(
                                    snapshot = snapshot,
                                    scoreUnit = scoreUnit,
                                    modifier = Modifier.animateItem(),
                                    lightTheme = true,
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
                                            val hostKey = winner.hostUid.ifBlank { winner.uid }
                                            val activeRoom = roomsById[winner.roomId]?.takeIf { it.isActive }
                                                ?: if (selectedTab == LiveRankTab.POPULARITY) allRooms.firstOrNull { it.hostUid == hostKey && it.isActive } else null
                                            if (activeRoom != null) {
                                                if (isLiveHost && activeRoom.id != currentRoom.id) {
                                                    hostNavBlockedNote = "You are currently live. End your stream before visiting another live room."
                                                } else {
                                                    onDismiss()
                                                    if (activeRoom.id != currentRoom.id) onNavigateToRoom(activeRoom)
                                                }
                                            } else if (selectedTab == LiveRankTab.POPULARITY && hostKey.isNotBlank()) {
                                                val profile = memberMap[hostKey] ?: MemberDirectoryProfile(
                                                    uid = hostKey,
                                                    username = winner.username.ifBlank { winner.hostName.lowercase().replace(" ", "_") },
                                                    displayName = winner.hostName.ifBlank { winner.displayName },
                                                    profilePicture = winner.avatarUrl
                                                )
                                                onDismiss()
                                                onInspectMember(profile)
                                            } else {
                                                hostNavBlockedNote = "This live stream has ended."
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    } else {
                        if (topThree.isNotEmpty()) {
                            item(key = "podium_row") {
                                GlobalRankingPodium(
                                    topThree = topThree,
                                    category = selectedTab.toCategory(),
                                    scoreUnit = scoreUnit,
                                    onEntryClick = handleEntryClick,
                                    lightTheme = true
                                )
                            }
                        } else if (!syncState.isLoading) {
                            item(key = "empty_ranks") {
                                EmptyRankNoticeCard(
                                    title = "No ranking activity yet",
                                    body = when (selectedTab) {
                                        LiveRankTab.ROOM -> "Send or receive valid gifts inside live rooms to earn Beans for this period's Room Rank."
                                        LiveRankTab.POPULARITY -> "Hosts who earn Beans from valid gifts during this UTC period appear on Global Popularity Rank."
                                        LiveRankTab.RICH -> "Send completed gifts in live rooms to appear on the Global Rich Rank."
                                    }
                                )
                            }
                        }

                        items(restEntries, key = { "${selectedTab.id}_${selectedPeriod.value}_${it.id}" }) { row ->
                            val isMine = when (selectedTab) {
                                LiveRankTab.RICH -> row.uid == account.uid
                                LiveRankTab.POPULARITY -> row.uid == account.uid || row.hostUid == account.uid
                                LiveRankTab.ROOM ->
                                    row.hostUid == account.uid || (currentRoom.hostUid == account.uid && row.roomId == currentRoom.id)
                            }
                            GlobalRankingRowCard(
                                entry = row,
                                category = selectedTab.toCategory(),
                                scoreUnit = scoreUnit,
                                isCurrentUser = isMine,
                                onClick = { handleEntryClick(row) },
                                modifier = Modifier
                                    .animateItem()
                                    .testTag("live_rank_row_${row.rank}"),
                                lightTheme = true
                            )
                        }
                    }
                }
            }

            if (!hostNavBlockedNote.isNullOrBlank()) {
                Text(
                    text = hostNavBlockedNote.orEmpty(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFB45309),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            HorizontalDivider(color = Color(0xFFE2E8F0))

            // Sticky Bottom User Rank Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF8FAFC))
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
                        color = Color(0xFFB45309)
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
                            color = Color(0xFF0F172A),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currentUserEntry?.let {
                                "${formatCompactLiveCount(it.score)} $scoreUnit"
                            } ?: "Unranked in ${selectedTab.label}",
                            fontSize = 11.sp,
                            color = Color(0xFF475569),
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
        color = Color(0xFFF8FAFC),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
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
                color = Color(0xFF0F172A),
                textAlign = TextAlign.Center
            )
            Text(
                text = body,
                fontSize = 12.sp,
                color = Color(0xFF475569),
                textAlign = TextAlign.Center
            )
        }
    }
}
