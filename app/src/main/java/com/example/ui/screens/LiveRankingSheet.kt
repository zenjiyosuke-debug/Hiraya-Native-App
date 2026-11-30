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
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GiftTransaction
import com.example.data.model.LiveRoom
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.UserAccount
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.SyncImmersiveDialogWindow
import com.example.ui.theme.HirayaChampagneGold
import com.example.ui.theme.HirayaCyan
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaInnerPanel
import com.example.ui.theme.HirayaLiveCtaCyan
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletBright
import com.example.ui.theme.JetBrainsMonoFamily

enum class LiveRankTab(val id: String, val label: String) {
    ROOM("region_room", "Region Room Rank"),
    POPULARITY("popularity", "Popularity Rank"),
    RICH("rich", "Rich Rank")
}

private data class LiveRankEntry(
    val rank: Int,
    val uid: String,
    val displayName: String,
    val subtitle: String,
    val avatarUrl: String,
    val score: Int,
    val room: LiveRoom? = null
)

private val RANK_REGIONS = listOf("Room", "PH", "NCR", "Luzon", "Visayas", "Mindanao")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveRankingBottomSheet(
    initialTab: LiveRankTab,
    currentRoom: LiveRoom,
    account: UserAccount,
    liveRooms: List<LiveRoom>,
    members: List<MemberDirectoryProfile>,
    giftTransactions: List<GiftTransaction>,
    onDismiss: () -> Unit,
    onNavigateToRoom: (LiveRoom) -> Unit,
    onOpenGift: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var selectedPeriod by remember { mutableStateOf("daily") }
    var selectedRegion by remember { mutableStateOf("PH") }
    var hostNavBlockedNote by remember { mutableStateOf<String?>(null) }
    val isLiveHost = currentRoom.hostUid == account.uid

    val memberMap = remember(members) { members.associateBy { it.uid } }

    val entries: List<LiveRankEntry> = remember(
        selectedTab,
        selectedRegion,
        currentRoom,
        liveRooms,
        members,
        giftTransactions
    ) {
        when (selectedTab) {
            LiveRankTab.ROOM -> {
                val allRooms = (listOf(currentRoom) + liveRooms).distinctBy { it.id }
                val filtered = when (selectedRegion) {
                    "Room" -> listOf(currentRoom)
                    "PH" -> allRooms
                    else -> allRooms.filter { r ->
                        val hostMember = memberMap[r.hostUid]
                        val regionHint = listOf(hostMember?.city.orEmpty(), hostMember?.country.orEmpty(), r.title)
                            .joinToString(" ")
                        regionHint.contains(selectedRegion, ignoreCase = true)
                    }.ifEmpty { allRooms }
                }
                filtered
                    .sortedByDescending { it.diamondScore * 10 + it.heatScore }
                    .mapIndexed { idx, r ->
                        LiveRankEntry(
                            rank = idx + 1,
                            uid = r.hostUid,
                            displayName = r.title.ifBlank { r.hostName },
                            subtitle = r.hostName,
                            avatarUrl = r.coverUrl.ifBlank { r.hostAvatar },
                            score = (r.diamondScore + (r.heatScore / 10)).coerceAtLeast(r.diamondScore),
                            room = r
                        )
                    }
            }
            LiveRankTab.POPULARITY -> {
                val roomByHost = (listOf(currentRoom) + liveRooms).associateBy { it.hostUid }
                val receivedByUid = giftTransactions.groupBy { it.receiverUid }
                val candidateUids = (roomByHost.keys + receivedByUid.keys + members.map { it.uid }).distinct()
                candidateUids
                    .map { uid ->
                        val m = memberMap[uid]
                        val r = roomByHost[uid]
                        val giftScore = receivedByUid[uid]?.sumOf { it.diamondCost } ?: 0
                        val score = maxOf(giftScore, r?.diamondScore ?: 0) + (r?.heartCount ?: 0)
                        Triple(
                            uid,
                            m?.displayName?.ifBlank { r?.hostName } ?: r?.hostName ?: "Creator",
                            m?.profilePicture?.ifBlank { r?.hostAvatar } ?: r?.hostAvatar.orEmpty()
                        ) to (score to r)
                    }
                    .filter { it.second.first > 0 || it.first.first == currentRoom.hostUid }
                    .sortedByDescending { it.second.first }
                    .mapIndexed { idx, (info, scoreAndRoom) ->
                        LiveRankEntry(
                            rank = idx + 1,
                            uid = info.first,
                            displayName = info.second,
                            subtitle = scoreAndRoom.second?.category ?: "Creator",
                            avatarUrl = info.third,
                            score = scoreAndRoom.first,
                            room = scoreAndRoom.second
                        )
                    }
            }
            LiveRankTab.RICH -> {
                giftTransactions
                    .asSequence()
                    .filter { it.senderUid.isNotBlank() }
                    .groupBy { it.senderUid }
                    .map { (uid, txs) ->
                        val m = memberMap[uid]
                        val total = txs.sumOf { it.diamondCost }
                        Triple(
                            uid,
                            m?.displayName ?: txs.first().senderName.ifBlank { "Supporter" },
                            m?.profilePicture.orEmpty()
                        ) to total
                    }
                    .sortedByDescending { it.second }
                    .mapIndexed { idx, (info, total) ->
                        LiveRankEntry(
                            rank = idx + 1,
                            uid = info.first,
                            displayName = info.second,
                            subtitle = memberMap[info.first]?.let { "Lv.${it.userLevel}" } ?: "Supporter",
                            avatarUrl = info.third,
                            score = total
                        )
                    }
                    .toList()
            }
        }
    }

    val topThree = entries.take(3)
    val restEntries = entries.drop(3)
    val currentUserEntry = entries.firstOrNull { it.uid == account.uid }
    val scoreUnit = if (selectedTab == LiveRankTab.RICH) "Diamonds" else "Beans"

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
            // Top Tabs + Close X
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
                            modifier = Modifier.clickable {
                                selectedTab = tab
                                if (tab == LiveRankTab.POPULARITY && selectedPeriod == "hourly") {
                                    selectedPeriod = "daily"
                                }
                            },
                            horizontalAlignment = Alignment.CenterHorizontally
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
                                    .width(16.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (active) Color(0xFFC084FC) else Color.Transparent)
                            )
                        }
                    }
                }

                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close rankings", tint = HirayaTextSecondary)
                }
            }

            // Period Pills
            val periods = when (selectedTab) {
                LiveRankTab.ROOM -> listOf("hourly" to "Hourly", "daily" to "Daily", "weekly" to "Weekly")
                LiveRankTab.POPULARITY -> listOf("daily" to "Daily", "weekly" to "Weekly")
                LiveRankTab.RICH -> listOf("daily" to "Daily", "weekly" to "Weekly", "all_time" to "All-Time")
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                periods.forEach { (id, label) ->
                    val active = selectedPeriod == id
                    Surface(
                        color = if (active) HirayaViolet else HirayaInnerPanel,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, if (active) HirayaVioletBright else Color.White.copy(alpha = 0.1f)),
                        modifier = Modifier.clickable { selectedPeriod = id }
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            fontSize = 11.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) Color.White else HirayaTextSecondary
                        )
                    }
                }
            }

            // PH Region Filter Strip (for Room Rank)
            if (selectedTab == LiveRankTab.ROOM) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = HirayaTextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    RANK_REGIONS.forEach { region ->
                        val active = selectedRegion == region
                        Surface(
                            color = if (active) HirayaViolet else HirayaInnerPanel,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, if (active) HirayaViolet else Color.White.copy(alpha = 0.1f)),
                            modifier = Modifier.clickable { selectedRegion = region }
                        ) {
                            Text(
                                text = region,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else HirayaTextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Top 3 Podium (2 - 1 - 3) + Rank 4+ List
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(350.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                                    scoreUnit = scoreUnit,
                                    onClick = {
                                        item?.room?.let { target ->
                                            if (isLiveHost && target.id != currentRoom.id) {
                                                hostNavBlockedNote = "You are currently live. End your stream before visiting another live room."
                                            } else {
                                                onDismiss()
                                                if (target.id != currentRoom.id) {
                                                    onNavigateToRoom(target)
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                } else {
                    item(key = "empty_ranks") {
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
                                    text = "No ranking activity yet",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Send gifts or host active streams to climb the HIRAYA leaderboard.",
                                    fontSize = 12.sp,
                                    color = HirayaTextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                items(restEntries, key = { "${selectedTab.id}_${it.rank}_${it.uid}" }) { row ->
                    Surface(
                        color = HirayaInnerPanel,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = row.room != null) {
                                row.room?.let { target ->
                                    if (isLiveHost && target.id != currentRoom.id) {
                                        hostNavBlockedNote = "You are currently live. End your stream before visiting another live room."
                                    } else {
                                        onDismiss()
                                        if (target.id != currentRoom.id) {
                                            onNavigateToRoom(target)
                                        }
                                    }
                                }
                            }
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
                                imageUrl = row.avatarUrl,
                                displayName = row.displayName,
                                size = 38.dp,
                                showRing = false
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = row.displayName,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = row.subtitle,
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
                            } ?: "Unranked in this board",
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
                    modifier = Modifier.height(34.dp)
                ) {
                    Text("Send Gift", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun PodiumSlotCard(
    rank: Int,
    entry: LiveRankEntry?,
    scoreUnit: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when (rank) {
        1 -> Color(0xFFF59E0B)
        2 -> Color(0xFF60A5FA)
        else -> Color(0xFFF97316)
    }
    val podiumHeight = if (rank == 1) 168.dp else 148.dp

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
            .clickable(enabled = entry?.room != null, onClick = onClick)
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
                verticalArrangement = Arrangement.spacedBy(5.dp)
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
                            .size(if (rank == 1) 56.dp else 48.dp)
                            .clip(CircleShape)
                            .border(2.dp, accent, CircleShape)
                    ) {
                        HirayaAvatar(
                            imageUrl = entry.avatarUrl,
                            displayName = entry.displayName,
                            size = if (rank == 1) 56.dp else 48.dp,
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
                    text = entry.displayName,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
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
