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
import com.example.data.model.RoomTelemetrySnapshot
import com.example.data.model.UserAccount
import com.example.data.model.UserMissionProgress
import com.example.ui.components.HirayaAppBackdrop
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.HirayaImage
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.HirayaAmber
import com.example.ui.theme.HirayaCardDark
import com.example.ui.theme.HirayaCyan
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaGoldDeep
import com.example.ui.theme.HirayaInnerPanel
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletSoft
import com.example.ui.theme.HirayaVoid
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay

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

    Box(modifier = Modifier.fillMaxSize()) {
        HirayaAppBackdrop()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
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
                                        Brush.horizontalGradient(listOf(HirayaViolet, HirayaMagenta))
                                    )
                                } else {
                                    Modifier.background(HirayaSurface)
                                }
                            )
                            .padding(horizontal = 15.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) Color.White else HirayaTextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (selected) Color.White else HirayaTextSecondary,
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
                                                        Brush.horizontalGradient(listOf(HirayaViolet, HirayaMagenta))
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

                    items((1..10).toList()) { tier ->
                        val unlocked = account.vipLevel >= tier
                        Surface(
                            color = if (unlocked) Color(0xFF281C48) else HirayaSurface,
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
                    val activeWindow = remember(rankPeriod, nowMs / 60_000L) {
                        TimeUtils.computeUtcRankingWindow(rankPeriod.value, nowMs)
                    }
                    val countdownLabel = remember(activeWindow.endsAtMs, nowMs) {
                        TimeUtils.formatUtcResetCountdown(activeWindow.endsAtMs - nowMs)
                    }
                    val scoreUnit = if (rankCategory == GlobalRankCategory.RICH) "Diamonds" else "pts"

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
                            GlobalRankCategory.ROOM, GlobalRankCategory.POPULARITY ->
                                entries.firstOrNull { it.hostUid == account.uid }
                        }
                    }

                    val historySnapshots = remember(rankingSnapshots, rankCategory, rankPeriod) {
                        rankingSnapshots.filter {
                            it.category == rankCategory.id && it.period == rankPeriod.value
                        }
                    }

                    val onEntryClick: (GlobalRankEntry) -> Unit = { entry ->
                        if (rankCategory == GlobalRankCategory.RICH) {
                            val profile = memberByUid[entry.uid] ?: MemberDirectoryProfile(
                                uid = entry.uid,
                                username = entry.username.ifBlank { entry.displayName.lowercase().replace(" ", "_") },
                                displayName = entry.displayName.ifBlank { "Supporter" },
                                profilePicture = entry.avatarUrl,
                                userLevel = entry.userLevel,
                                vipLevel = entry.vipLevel
                            )
                            onInspectMember(profile)
                        } else {
                            (entry.room ?: roomsById[entry.roomId])?.takeIf { it.isActive }?.let(onEnterRoom)
                        }
                    }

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
                                                        Brush.horizontalGradient(listOf(HirayaViolet, HirayaMagenta))
                                                    )
                                                } else {
                                                    Modifier.background(HirayaSurface)
                                                }
                                            )
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = cat.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (selected) Color.White else HirayaTextSecondary,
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
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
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
                        }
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
                                Surface(
                                    color = HirayaInnerPanel,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, HirayaGold.copy(alpha = 0.28f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Previous ${rankPeriod.label} Winners · ${snap.periodLabel}",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    color = HirayaGold,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                            Text(
                                                text = "${snap.totalParticipants} ranked",
                                                style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextMuted)
                                            )
                                        }
                                        snap.winners.take(3).forEach { w ->
                                            val wTitle = if (w.entryType == "room") w.roomName.ifBlank { w.displayName } else w.displayName
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        if (rankCategory == GlobalRankCategory.RICH) {
                                                            val profile = memberByUid[w.uid] ?: MemberDirectoryProfile(
                                                                uid = w.uid,
                                                                username = w.username.ifBlank { w.displayName.lowercase().replace(" ", "_") },
                                                                displayName = w.displayName,
                                                                profilePicture = w.avatarUrl
                                                            )
                                                            onInspectMember(profile)
                                                        } else {
                                                            roomsById[w.roomId]?.takeIf { it.isActive }?.let(onEnterRoom)
                                                        }
                                                    }
                                                    .padding(vertical = 4.dp, horizontal = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Text(
                                                    text = "#${w.rank}",
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontFamily = JetBrainsMonoFamily,
                                                        color = when (w.rank) {
                                                            1 -> HirayaGold
                                                            2 -> Color(0xFF93C5FD)
                                                            else -> Color(0xFFFB923C)
                                                        },
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                )
                                                HirayaAvatar(
                                                    imageUrl = if (w.entryType == "room") w.roomThumbnail.ifBlank { w.avatarUrl } else w.avatarUrl,
                                                    displayName = wTitle,
                                                    size = 34.dp
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = wTitle,
                                                        style = MaterialTheme.typography.titleSmall.copy(
                                                            color = Color.White,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (w.hostName.isNotBlank() && w.entryType == "room") {
                                                        Text(
                                                            text = "Host: ${w.hostName}",
                                                            style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary),
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = "${formatCompactCount(w.score)} $scoreUnit",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = JetBrainsMonoFamily,
                                                        color = HirayaGold,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Current User Standing Card
                        item {
                            Surface(
                                color = Color(0xFF21173C),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, HirayaVioletSoft.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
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

                        if (entries.isEmpty()) {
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
                        } else {
                            // Top 3 Podium (2 - 1 - 3)
                            val podium = entries.take(3)
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    listOf(1, 0, 2).forEach { idx ->
                                        val entry = podium.getOrNull(idx)
                                        val rank = idx + 1
                                        val accent = when (rank) {
                                            1 -> HirayaGold
                                            2 -> Color(0xFF93C5FD)
                                            else -> Color(0xFFFB923C)
                                        }
                                        val title = entry?.let {
                                            if (rankCategory == GlobalRankCategory.RICH) it.displayName else it.roomName.ifBlank { it.displayName }
                                        }.orEmpty()
                                        val thumb = entry?.let {
                                            if (rankCategory == GlobalRankCategory.RICH) it.avatarUrl else it.roomThumbnail.ifBlank { it.avatarUrl }
                                        }.orEmpty()
                                        Surface(
                                            color = HirayaInnerPanel,
                                            shape = RoundedCornerShape(16.dp),
                                            border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(if (rank == 1) 158.dp else 142.dp)
                                                .clickable(enabled = entry != null) { entry?.let(onEntryClick) }
                                        ) {
                                            if (entry == null) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "Top $rank",
                                                        style = MaterialTheme.typography.labelMedium.copy(color = HirayaTextMuted)
                                                    )
                                                }
                                            } else {
                                                Column(
                                                    modifier = Modifier.padding(8.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    if (rank == 1) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.WorkspacePremium,
                                                            contentDescription = "Rank 1",
                                                            tint = HirayaGold,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(if (rank == 1) 46.dp else 40.dp)
                                                            .clip(CircleShape)
                                                    ) {
                                                        HirayaAvatar(
                                                            imageUrl = thumb,
                                                            displayName = title,
                                                            size = if (rank == 1) 46.dp else 40.dp
                                                        )
                                                    }
                                                    Spacer(Modifier.height(4.dp))
                                                    Text(
                                                        text = "#$rank $title",
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            color = Color.White,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center
                                                    )
                                                    Text(
                                                        text = "${formatCompactCount(entry.score)} $scoreUnit",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = JetBrainsMonoFamily,
                                                            color = accent,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            items(entries.drop(3).take(25), key = { "${rankCategory.id}_${it.id}" }) { row ->
                                val title = if (rankCategory == GlobalRankCategory.RICH) {
                                    row.displayName.ifBlank { "Supporter" }
                                } else {
                                    row.roomName.ifBlank { row.displayName }
                                }
                                val subtitle = when (rankCategory) {
                                    GlobalRankCategory.RICH -> "${row.supporterTier.ifBlank { "Supporter" }} · Lv.${row.userLevel}"
                                    GlobalRankCategory.ROOM -> "Host: ${row.hostName} · ${row.uniqueViewers} viewers"
                                    GlobalRankCategory.POPULARITY -> "${row.hostName} · ${row.qualifiedWatchMinutes}m watch"
                                }
                                val thumb = if (rankCategory == GlobalRankCategory.RICH) {
                                    row.avatarUrl
                                } else {
                                    row.roomThumbnail.ifBlank { row.avatarUrl }
                                }

                                Surface(
                                    color = HirayaInnerPanel,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onEntryClick(row) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            "#${row.rank}",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                color = HirayaGold,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        )
                                        HirayaAvatar(thumb, title, size = 38.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    title,
                                                    style = MaterialTheme.typography.titleSmall.copy(color = Color.White, fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (row.isTrending && rankCategory != GlobalRankCategory.RICH) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.TrendingUp,
                                                        contentDescription = "Trending",
                                                        tint = HirayaGold,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                subtitle,
                                                style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (rankCategory == GlobalRankCategory.RICH) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Diamond,
                                                    contentDescription = null,
                                                    tint = HirayaCyan,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                            Text(
                                                text = "${formatCompactCount(row.score)} $scoreUnit",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                    color = HirayaGold,
                                                    fontWeight = FontWeight.Bold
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
    }
    }
}
