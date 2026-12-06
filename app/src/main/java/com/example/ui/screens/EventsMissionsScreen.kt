package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.catalog.HirayaCatalogs
import com.example.data.domain.GlobalRankingEngine
import com.example.data.model.FollowRelation
import com.example.data.model.GiftTransaction
import com.example.data.model.GlobalRankCategory
import com.example.data.model.GlobalRankEntry
import com.example.data.model.HirayaEvent
import com.example.data.model.LiveRoom
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.MissionItem
import com.example.data.model.RankingPeriod
import com.example.data.model.RankingRulesConfig
import com.example.data.model.RankingSnapshot
import com.example.data.model.RankingSyncState
import com.example.data.model.RoomTelemetrySnapshot
import com.example.data.model.UserAccount
import com.example.data.model.UserMissionProgress
import com.example.ui.components.GlobalRankingHistoryCard
import com.example.ui.components.GlobalRankingPodium
import com.example.ui.components.GlobalRankingRowCard
import com.example.ui.components.HirayaAppBackdrop
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.stableNavigationBarsPadding
import com.example.ui.components.HirayaImage
import com.example.ui.components.RankingSyncStatusBanner
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.HirayaAmber
import com.example.ui.theme.HirayaCardDark
import com.example.ui.theme.HirayaCyan
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaGoldDeep
import com.example.ui.theme.HirayaInnerPanel
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaPinkDeep
import com.example.ui.theme.HirayaSkyBlue
import com.example.ui.theme.HirayaSkyBlueDeep
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaSurfaceElevated
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletSoft
import com.example.ui.theme.HirayaVoid
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay

private val VIP_TIERS: List<Int> = (1..10).toList()

@Composable
fun EventsMissionsScreen(
    account: UserAccount,
    events: List<HirayaEvent>,
    userMissions: List<UserMissionProgress>,
    giftTransactions: List<GiftTransaction>,
    liveRooms: List<LiveRoom>,
    follows: List<FollowRelation>,
    members: List<MemberDirectoryProfile>,
    watchMinutesToday: Int,
    onBack: () -> Unit,
    onClaimMission: (MissionItem) -> Unit,
    rankingRulesConfig: RankingRulesConfig = RankingRulesConfig(),
    serverRankingEntries: List<GlobalRankEntry> = emptyList(),
    rankingSnapshots: List<RankingSnapshot> = emptyList(),
    rankingSyncState: RankingSyncState = RankingSyncState(),
    roomTelemetryByRoom: Map<String, RoomTelemetrySnapshot> = emptyMap(),
    onRefreshGlobalRankings: (GlobalRankCategory, RankingPeriod) -> Unit = { _, _ -> },
    onEnterRoom: (LiveRoom) -> Unit = {},
    onInspectMember: (MemberDirectoryProfile) -> Unit = {}
) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableIntStateOf(0) } // 0=Missions & Events, 1=VIP & Levels, 2=Global Rankings
    var rankPeriod by remember { mutableStateOf(RankingPeriod.DAILY) }
    var rankCategory by remember { mutableStateOf(GlobalRankCategory.ROOM) }
    var showHistoryArchive by remember { mutableStateOf(false) }

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(tab, rankPeriod) {
        if (tab == 2) {
            while (true) {
                nowMs = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }
    LaunchedEffect(tab, rankCategory, rankPeriod) {
        if (tab == 2) {
            onRefreshGlobalRankings(rankCategory, rankPeriod)
        }
    }

    val dailyStart = remember { TimeUtils.getDailyMissionStartMs() }
    val memberByUid = remember(members) { members.associateBy { it.uid } }
    val roomsById = remember(liveRooms) { liveRooms.associateBy { it.id } }

    val activeWindow = remember(rankPeriod, nowMs / 60_000L) {
        TimeUtils.computeUtcRankingWindow(rankPeriod.value, nowMs)
    }
    val countdownLabel = remember(activeWindow.endsAtMs, nowMs) {
        TimeUtils.formatUtcResetCountdown(activeWindow.endsAtMs - nowMs)
    }
    val scoreUnit = if (rankCategory == GlobalRankCategory.RICH) "Diamonds" else "Beans"

    val entries: List<GlobalRankEntry> = remember(
        rankCategory,
        rankPeriod,
        activeWindow.periodKey,
        liveRooms,
        giftTransactions,
        memberByUid,
        roomTelemetryByRoom,
        rankingRulesConfig,
        serverRankingEntries
    ) {
        val matchingServer = serverRankingEntries.filter {
            it.category == rankCategory.id &&
                it.period == rankPeriod.value &&
                (it.periodKey.isBlank() || it.periodKey == activeWindow.periodKey)
        }
        val fallback = when (rankCategory) {
            GlobalRankCategory.ROOM -> GlobalRankingEngine.computeRoomRankEntries(
                rooms = liveRooms,
                giftTransactions = giftTransactions,
                telemetryByRoom = roomTelemetryByRoom,
                memberByUid = memberByUid,
                rules = rankingRulesConfig,
                period = rankPeriod,
                nowMs = nowMs
            )
            GlobalRankCategory.POPULARITY -> GlobalRankingEngine.computePopularityRankEntries(
                rooms = liveRooms,
                giftTransactions = giftTransactions,
                telemetryByRoom = roomTelemetryByRoom,
                memberByUid = memberByUid,
                rules = rankingRulesConfig,
                period = rankPeriod,
                nowMs = nowMs
            )
            GlobalRankCategory.RICH -> GlobalRankingEngine.computeRichRankEntries(
                giftTransactions = giftTransactions,
                memberByUid = memberByUid,
                period = rankPeriod,
                nowMs = nowMs
            )
        }
        GlobalRankingEngine.mergeWithServerEntries(matchingServer, fallback, roomsById)
    }

    val myEntry = remember(entries, rankCategory, account.uid) {
        when (rankCategory) {
            GlobalRankCategory.RICH -> entries.firstOrNull { it.uid == account.uid }
            GlobalRankCategory.POPULARITY -> entries.firstOrNull { it.uid == account.uid || it.hostUid == account.uid }
            GlobalRankCategory.ROOM -> entries.firstOrNull { it.hostUid == account.uid }
        }
    }
    val topThreeEntries = remember(entries) { entries.take(3) }
    val restEntries = remember(entries) { if (entries.size > 3) entries.drop(3).take(25) else emptyList() }

    val historySnapshots = remember(rankingSnapshots, rankCategory, rankPeriod) {
        rankingSnapshots.filter {
            it.category == rankCategory.id && it.period == rankPeriod.value
        }
    }

    val onEntryClick: (GlobalRankEntry) -> Unit = { entry ->
        when (rankCategory) {
            GlobalRankCategory.RICH -> {
                val profile = memberByUid[entry.uid] ?: MemberDirectoryProfile(
                    uid = entry.uid,
                    username = entry.username.ifBlank { entry.displayName.lowercase().replace(" ", "_") },
                    displayName = entry.displayName.ifBlank { "Supporter" },
                    profilePicture = entry.avatarUrl,
                    userLevel = entry.userLevel,
                    vipLevel = entry.vipLevel
                )
                onInspectMember(profile)
            }
            GlobalRankCategory.ROOM -> {
                (entry.room ?: roomsById[entry.roomId])?.takeIf { it.isActive }?.let(onEnterRoom)
            }
            GlobalRankCategory.POPULARITY -> {
                val hostKey = entry.hostUid.ifBlank { entry.uid }
                val activeHostRoom = liveRooms.firstOrNull { it.hostUid == hostKey && it.isActive }
                    ?: (entry.room ?: roomsById[entry.roomId])?.takeIf { it.isActive }
                if (activeHostRoom != null) {
                    onEnterRoom(activeHostRoom)
                } else {
                    val profile = memberByUid[hostKey] ?: MemberDirectoryProfile(
                        uid = hostKey,
                        username = entry.username.ifBlank { entry.hostName.lowercase().replace(" ", "_") },
                        displayName = entry.hostName.ifBlank { entry.displayName },
                        profilePicture = entry.avatarUrl,
                        userLevel = entry.userLevel,
                        vipLevel = entry.vipLevel
                    )
                    onInspectMember(profile)
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HirayaAppBackdrop()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .stableNavigationBarsPadding()
        ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("events_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text(
                text = "Events, Missions & Rankings",
                style = MaterialTheme.typography.titleLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        // Pill Tabs Row matching Web EventsMissionsSection
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val tabItems = listOf(
                Triple(0, "Missions & Rewards", Icons.Rounded.TaskAlt),
                Triple(1, "VIP & Levels", Icons.Rounded.Star),
                Triple(2, "Global Rankings", Icons.Rounded.EmojiEvents)
            )
            tabItems.forEach { (idx, label, icon) ->
                val selected = tab == idx
                Surface(
                    onClick = { tab = idx },
                    color = Color.Transparent,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(
                        1.dp,
                        if (selected) Color.Transparent else Color.White.copy(alpha = 0.10f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .then(
                                if (selected) {
                                    Modifier.background(
                                        Brush.horizontalGradient(listOf(Color(0xFFF3C35F), Color(0xFFC58A2A)))
                                    )
                                } else {
                                    Modifier.background(Color(0xFF101014))
                                }
                            )
                            .padding(horizontal = 15.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) Color(0xFF14110A) else HirayaTextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (selected) Color(0xFF14110A) else HirayaTextSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(14.dp, 10.dp, 14.dp, 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tab) {
                0 -> {
                    if (events.isNotEmpty()) {
                        item {
                            Text(
                                "Active HIRAYA Events",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        items(events, key = { it.id }) { ev ->
                            Surface(
                                color = HirayaSurface,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (ev.bannerUrl.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(124.dp)
                                        ) {
                                            HirayaImage(
                                                urlOrKey = ev.bannerUrl,
                                                contentDescription = ev.title,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            listOf(Color.Transparent, HirayaSurface)
                                                        )
                                                    )
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.padding(
                                            start = 14.dp,
                                            end = 14.dp,
                                            top = if (ev.bannerUrl.isNotBlank()) 0.dp else 14.dp,
                                            bottom = 14.dp
                                        ),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                color = HirayaInnerPanel,
                                                shape = RoundedCornerShape(999.dp),
                                                border = BorderStroke(1.dp, HirayaGold.copy(alpha = 0.35f))
                                            ) {
                                                Text(
                                                    text = ev.badge.uppercase(),
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = HirayaGold,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                            }
                                            Text(
                                                "Ends: ${ev.endsAtLabel}",
                                                style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextMuted)
                                            )
                                        }
                                        Text(
                                            ev.title,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Text(
                                            ev.subtitle,
                                            style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                                        )
                                        if (ev.rewardHighlight.isNotBlank()) {
                                            Text(
                                                "Reward: ${ev.rewardHighlight}",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    color = HirayaEmerald,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Daily & Creator Missions",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    items(HirayaCatalogs.DEFAULT_MISSIONS, key = { it.id }) { m ->
                        val claimed = userMissions.any { it.missionId == m.id && it.claimed }
                        val progressCount = when (m.id) {
                            "daily_live_watch" -> watchMinutesToday
                            "daily_send_gifts" -> giftTransactions.count {
                                it.status.equals("completed", ignoreCase = true) &&
                                    it.senderUid == account.uid &&
                                    TimeUtils.parseIsoMillis(it.createdAtIso) >= dailyStart
                            }
                            "weekly_follow_creators" -> follows.count { it.followerUid == account.uid }
                            "creator_go_live" -> liveRooms.count { it.hostUid == account.uid }
                            else -> 0
                        }
                        val capped = progressCount.coerceAtMost(m.targetCount)
                        val ratio = if (claimed) 1f else (capped.toFloat() / m.targetCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        val isCompleted = capped >= m.targetCount
                        val canClaim = !claimed && isCompleted
                        val unit = if (m.id == "daily_live_watch") "m" else ""

                        Surface(
                            color = HirayaSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "${m.category.uppercase()} MISSION · +${m.rewardXp} XP",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = HirayaVioletSoft,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            letterSpacing = 0.6.sp
                                        )
                                    )
                                    Text(
                                        text = m.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    Text(
                                        text = m.description,
                                        style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Reward: +${m.rewardDiamonds} \uD83D\uDC8E",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = HirayaGold,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Text(
                                            text = "$capped$unit / ${m.targetCount}$unit",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (isCompleted) HirayaEmerald else HirayaVioletSoft,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }

                                    // Gradient Progress Track
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Color.White.copy(alpha = 0.10f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(ratio)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(
                                                    if (claimed || isCompleted) {
                                                        Brush.horizontalGradient(listOf(HirayaEmerald, Color(0xFF10B981)))
                                                    } else {
                                                        Brush.horizontalGradient(listOf(Color(0xFFF3C35F), Color(0xFFC58A2A)))
                                                    }
                                                )
                                        )
                                    }
                                }

                                // Right Pill Action Button
                                val btnModifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .then(
                                        when {
                                            claimed -> Modifier.background(Color(0xFF10B981).copy(alpha = 0.20f))
                                            canClaim -> Modifier
                                                .background(
                                                    Brush.horizontalGradient(listOf(HirayaGold, HirayaGoldDeep))
                                                )
                                                .clickable { onClaimMission(m) }
                                            else -> Modifier.background(HirayaInnerPanel)
                                        }
                                    )
                                    .padding(horizontal = 14.dp, vertical = 10.dp)

                                Box(
                                    modifier = btnModifier,
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = when {
                                            claimed -> "Claimed"
                                            canClaim -> "Claim"
                                            else -> "In Progress"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = when {
                                                claimed -> HirayaEmerald
                                                canClaim -> Color(0xFF1A1204)
                                                else -> HirayaTextMuted
                                            },
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Surface(
                            color = Color.Transparent,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(HirayaSurface, HirayaCardDark, Color(0xFF281F36))
                                        )
                                    )
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = HirayaGold)
                                    Text(
                                        "Your HIRAYA Standing",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            color = HirayaVioletSoft,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                                Text(
                                    "User Level ${account.userLevel} · VIP ${account.vipLevel} · ${account.xp} XP",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    "Earn XP by hosting Live/Voice/Video rooms, gifting creators, and completing missions.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                                )
                            }
                        }
                    }

                    items(
                        items = VIP_TIERS,
                        key = { "vip_tier_$it" },
                        contentType = { "vip_tier" }
                    ) { tier ->
                        val unlocked = account.vipLevel >= tier
                        Surface(
                            color = if (unlocked) HirayaSurfaceElevated else HirayaSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                1.dp,
                                if (unlocked) HirayaGold else Color.White.copy(alpha = 0.10f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = HirayaGold,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            "VIP Tier $tier",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                color = if (unlocked) HirayaGold else Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                    Text(
                                        "Custom entry aura, priority chat badge & gift multiplier",
                                        style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (unlocked) "UNLOCKED" else "${tier * 1000} XP",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = HirayaGold,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            GlobalRankCategory.entries.forEach { cat ->
                                val selected = rankCategory == cat
                                Surface(
                                    onClick = { rankCategory = cat },
                                    color = Color.Transparent,
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) Color.Transparent else Color.White.copy(alpha = 0.10f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("events_rank_cat_${cat.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .then(
                                                if (selected) {
                                                    Modifier.background(
                                                        Brush.horizontalGradient(listOf(Color(0xFFF3C35F), Color(0xFFC58A2A)))
                                                    )
                                                } else {
                                                    Modifier.background(Color(0xFF101014))
                                                }
                                            )
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = cat.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (selected) Color(0xFF14110A) else HirayaTextSecondary,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RankingPeriod.entries.forEach { p ->
                                val selected = p == rankPeriod
                                Surface(
                                    onClick = { rankPeriod = p },
                                    color = if (selected) HirayaAmber else HirayaSurface,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) HirayaAmber else Color.White.copy(alpha = 0.10f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("events_rank_period_${p.value}")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = p.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }
                            Surface(
                                onClick = { showHistoryArchive = !showHistoryArchive },
                                color = if (showHistoryArchive) HirayaGold.copy(alpha = 0.22f) else HirayaSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (showHistoryArchive) HirayaGold else Color.White.copy(alpha = 0.10f)
                                ),
                                modifier = Modifier.testTag("events_rank_history_toggle")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = "Ranking History",
                                        tint = if (showHistoryArchive) HirayaGold else HirayaTextSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (showHistoryArchive) "Live" else "History",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = if (showHistoryArchive) HirayaGold else HirayaTextSecondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // UTC Window & Reset Countdown
                    item {
                        Surface(
                            color = HirayaInnerPanel,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Global · ${activeWindow.dateRangeLabel}",
                                        style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextSecondary),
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
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Resets in $countdownLabel UTC",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                color = HirayaCyan,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                                Text(
                                    text = when (rankCategory) {
                                        GlobalRankCategory.ROOM -> "Ranked by actual Beans earned inside each room (${rankPeriod.label} UTC)"
                                        GlobalRankCategory.POPULARITY -> "Ranked by host Beans earned · Boosts Live & Discover visibility"
                                        GlobalRankCategory.RICH -> "Ranked by Diamonds spent on valid gifts (${rankPeriod.label} UTC)"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextMuted)
                                )
                            }
                        }
                    }

                    item {
                        RankingSyncStatusBanner(
                            syncState = rankingSyncState,
                            isEmpty = if (showHistoryArchive) historySnapshots.isEmpty() else entries.isEmpty(),
                            onRetry = { onRefreshGlobalRankings(rankCategory, rankPeriod) }
                        )
                    }

                    if (showHistoryArchive) {
                        if (historySnapshots.isEmpty()) {
                            item {
                                Surface(
                                    color = HirayaSurface,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "No archived ${rankPeriod.label.lowercase()} winners for ${rankCategory.label} yet.",
                                        style = MaterialTheme.typography.bodyMedium.copy(color = HirayaTextMuted),
                                        modifier = Modifier.padding(20.dp)
                                    )
                                }
                            }
                        } else {
                            items(historySnapshots, key = { it.id }) { snap ->
                                GlobalRankingHistoryCard(
                                    snapshot = snap,
                                    scoreUnit = scoreUnit,
                                    modifier = Modifier.animateItem(),
                                    onInspectWinner = { w ->
                                        when (rankCategory) {
                                            GlobalRankCategory.RICH -> {
                                                val profile = memberByUid[w.uid] ?: MemberDirectoryProfile(
                                                    uid = w.uid,
                                                    username = w.username.ifBlank { w.displayName.lowercase().replace(" ", "_") },
                                                    displayName = w.displayName,
                                                    profilePicture = w.avatarUrl
                                                )
                                                onInspectMember(profile)
                                            }
                                            GlobalRankCategory.ROOM -> {
                                                roomsById[w.roomId]?.takeIf { it.isActive }?.let(onEnterRoom)
                                            }
                                            GlobalRankCategory.POPULARITY -> {
                                                val hostKey = w.hostUid.ifBlank { w.uid }
                                                val activeRoom = roomsById[w.roomId]?.takeIf { it.isActive }
                                                    ?: liveRooms.firstOrNull { it.hostUid == hostKey && it.isActive }
                                                if (activeRoom != null) {
                                                    onEnterRoom(activeRoom)
                                                } else if (hostKey.isNotBlank()) {
                                                    val profile = memberByUid[hostKey] ?: MemberDirectoryProfile(
                                                        uid = hostKey,
                                                        username = w.username.ifBlank { w.hostName.lowercase().replace(" ", "_") },
                                                        displayName = w.hostName.ifBlank { w.displayName },
                                                        profilePicture = w.avatarUrl
                                                    )
                                                    onInspectMember(profile)
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    } else {
                        // Current User Standing Card
                        item {
                            Surface(
                                color = HirayaSurfaceElevated,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, HirayaSkyBlue.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("events_rank_my_standing")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = myEntry?.let { "#${it.rank}" } ?: "--",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            color = HirayaGold,
                                            fontWeight = FontWeight.Black
                                        )
                                    )
                                    HirayaAvatar(account.profilePicture, account.displayName, size = 34.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Your Global ${rankCategory.label}",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Text(
                                            text = myEntry?.let { "${formatCompactCount(it.score)} $scoreUnit" }
                                                ?: "Unranked in current ${rankPeriod.label.lowercase()} UTC window",
                                            style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                                        )
                                    }
                                }
                            }
                        }

                        if (entries.isEmpty() && !rankingSyncState.isLoading) {
                            item {
                                Surface(
                                    color = HirayaSurface,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "No ranking entries for this ${rankPeriod.label.lowercase()} UTC window yet.",
                                        style = MaterialTheme.typography.bodyMedium.copy(color = HirayaTextMuted),
                                        modifier = Modifier.padding(20.dp)
                                    )
                                }
                            }
                        } else if (entries.isNotEmpty()) {
                            item(
                                key = "events_podium_${rankCategory.id}_${rankPeriod.value}",
                                contentType = "rank_podium"
                            ) {
                                GlobalRankingPodium(
                                    topThree = topThreeEntries,
                                    category = rankCategory,
                                    scoreUnit = scoreUnit,
                                    onEntryClick = onEntryClick
                                )
                            }

                            items(
                                items = restEntries,
                                key = { "${rankCategory.id}_${rankPeriod.value}_${it.id}" },
                                contentType = { "rank_row" }
                            ) { row ->
                                val isMine = when (rankCategory) {
                                    GlobalRankCategory.RICH -> row.uid == account.uid
                                    GlobalRankCategory.POPULARITY -> row.uid == account.uid || row.hostUid == account.uid
                                    GlobalRankCategory.ROOM -> row.hostUid == account.uid
                                }
                                GlobalRankingRowCard(
                                    entry = row,
                                    category = rankCategory,
                                    scoreUnit = scoreUnit,
                                    isCurrentUser = isMine,
                                    onClick = { onEntryClick(row) },
                                    modifier = Modifier
                                        .animateItem()
                                        .testTag("events_rank_row_${row.rank}")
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
