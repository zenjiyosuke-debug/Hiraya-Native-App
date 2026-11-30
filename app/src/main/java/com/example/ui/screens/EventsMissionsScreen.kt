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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.TimeUtils
import com.example.data.catalog.HirayaCatalogs
import com.example.data.model.FollowRelation
import com.example.data.model.GiftTransaction
import com.example.data.model.HirayaEvent
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LiveRoom
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.MissionItem
import com.example.data.model.RankingPeriod
import com.example.data.model.UserAccount
import com.example.data.model.UserMissionProgress
import com.example.ui.components.HirayaAppBackdrop
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.HirayaImage
import com.example.ui.theme.HirayaAmber
import com.example.ui.theme.HirayaCardDark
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
    onClaimMission: (MissionItem) -> Unit
) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableIntStateOf(0) } // 0=Missions & Events, 1=VIP & Levels, 2=Leaderboards
    var rankPeriod by remember { mutableStateOf(RankingPeriod.DAILY) }
    var rankCategory by remember { mutableIntStateOf(0) } // 0=Creators, 1=Senders, 2=Top Rooms

    val dailyStart = remember { TimeUtils.getDailyMissionStartMs() }
    val weeklyStart = remember { TimeUtils.getWeeklyMissionStartMs() }
    val memberByUid = remember(members) { members.associateBy { it.uid } }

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
                Triple(2, "Leaderboards", Icons.Rounded.EmojiEvents)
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
                                it.senderUid == account.uid && TimeUtils.parseIsoMillis(it.createdAtIso) >= dailyStart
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
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Top Creators", "Gift Senders", "Top Rooms").forEachIndexed { idx, label ->
                                val selected = rankCategory == idx
                                Surface(
                                    onClick = { rankCategory = idx },
                                    color = Color.Transparent,
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) Color.Transparent else Color.White.copy(alpha = 0.10f)
                                    ),
                                    modifier = Modifier.weight(1f)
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
                                            .padding(vertical = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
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
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 8.dp),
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
                        }
                    }

                    val periodStartMs = when (rankPeriod) {
                        RankingPeriod.HOURLY -> System.currentTimeMillis() - 3_600_000L
                        RankingPeriod.DAILY -> dailyStart
                        RankingPeriod.WEEKLY -> weeklyStart
                    }
                    val periodGifts = giftTransactions.filter { tx ->
                        val ts = TimeUtils.parseIsoMillis(tx.createdAtIso)
                        ts <= 0L || ts >= periodStartMs
                    }

                    val entries: List<LeaderboardEntry> = when (rankCategory) {
                        0 -> periodGifts.groupBy { it.receiverUid }.entries.map { (uid, txs) ->
                            val mem = memberByUid[uid]
                            LeaderboardEntry(
                                rank = 0,
                                uid = uid,
                                displayName = mem?.displayName ?: txs.first().receiverName,
                                avatarUrl = mem?.profilePicture.orEmpty(),
                                score = txs.sumOf { it.creatorShare },
                                secondaryLabel = "Beans Earned"
                            )
                        }.sortedByDescending { it.score }.mapIndexed { i, e -> e.copy(rank = i + 1) }

                        1 -> periodGifts.groupBy { it.senderUid }.entries.map { (uid, txs) ->
                            val mem = memberByUid[uid]
                            LeaderboardEntry(
                                rank = 0,
                                uid = uid,
                                displayName = mem?.displayName ?: txs.first().senderName,
                                avatarUrl = mem?.profilePicture.orEmpty(),
                                score = txs.sumOf { it.diamondCost },
                                secondaryLabel = "Diamonds Gifted"
                            )
                        }.sortedByDescending { it.score }.mapIndexed { i, e -> e.copy(rank = i + 1) }

                        else -> liveRooms.sortedByDescending { it.heatScore }.mapIndexed { i, r ->
                            LeaderboardEntry(
                                rank = i + 1,
                                uid = r.hostUid,
                                displayName = r.title,
                                avatarUrl = r.hostAvatar,
                                score = r.heatScore,
                                secondaryLabel = "Heat · ${r.hostName}",
                                roomId = r.id
                            )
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
                                    "No leaderboard entries for this ${rankPeriod.label.lowercase()} window yet.",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = HirayaTextMuted),
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    } else {
                        items(entries.take(25), key = { "${rankCategory}_${it.rank}_${it.uid}_${it.roomId}" }) { row ->
                            Surface(
                                color = HirayaInnerPanel,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (row.rank <= 3) HirayaGold.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.10f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (row.rank <= 3) {
                                        Icon(
                                            Icons.Rounded.EmojiEvents,
                                            contentDescription = null,
                                            tint = when (row.rank) {
                                                1 -> HirayaGold
                                                2 -> Color(0xFFD6DCE8)
                                                else -> Color(0xFFD99058)
                                            },
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Text(
                                        "#${row.rank}",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            color = HirayaGold,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    )
                                    HirayaAvatar(row.avatarUrl, row.displayName, size = 38.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            row.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(color = Color.White, fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            row.secondaryLabel,
                                            style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                                        )
                                    }
                                    Text(
                                        text = when (rankCategory) {
                                            0 -> "+${row.score} Beans"
                                            1 -> "${row.score} \uD83D\uDC8E"
                                            else -> "${row.score}"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            color = if (rankCategory == 0) HirayaEmerald else HirayaGold,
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
