package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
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
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.HirayaImage
import com.example.ui.components.NeonBorderCard
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HirayaVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("events_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("Events, Missions & Rankings", style = MaterialTheme.typography.titleLarge)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Missions", "VIP & Level", "Leaderboard").forEachIndexed { idx, label ->
                val selected = tab == idx
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clickable { tab = idx },
                    color = if (selected) HirayaViolet else HirayaSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (selected) HirayaGold else HirayaBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.labelMedium)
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
                    item {
                        Text("Active HIRAYA Events", style = MaterialTheme.typography.titleMedium)
                    }
                    items(events, key = { it.id }) { ev ->
                        NeonBorderCard {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (ev.bannerUrl.isNotBlank()) {
                                    HirayaImage(
                                        urlOrKey = ev.bannerUrl,
                                        contentDescription = ev.title,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(110.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(ev.badge.uppercase(), style = MaterialTheme.typography.labelSmall.copy(color = HirayaGold))
                                    Text("Ends: ${ev.endsAtLabel}", style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextMuted))
                                }
                                Text(ev.title, style = MaterialTheme.typography.titleMedium)
                                Text(ev.subtitle, style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
                                if (ev.rewardHighlight.isNotBlank()) {
                                    Text("Reward: ${ev.rewardHighlight}", style = MaterialTheme.typography.labelMedium.copy(color = HirayaEmerald))
                                }
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(4.dp))
                        Text("Daily & Creator Missions", style = MaterialTheme.typography.titleMedium)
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
                        val ratio = (progressCount.toFloat() / m.targetCount.toFloat()).coerceIn(0f, 1f)
                        val canClaim = !claimed && progressCount >= m.targetCount

                        Surface(color = HirayaSurface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, HirayaBorder)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(m.title, style = MaterialTheme.typography.titleSmall)
                                    Text("+${m.rewardDiamonds} \uD83D\uDC8E · +${m.rewardXp} XP", style = MaterialTheme.typography.labelSmall.copy(color = HirayaGold))
                                }
                                Text(m.description, style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    color = HirayaGold,
                                    trackColor = HirayaVoid,
                                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp))
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${progressCount.coerceAtMost(m.targetCount)} / ${m.targetCount}", style = MaterialTheme.typography.labelSmall)
                                    Button(
                                        onClick = { onClaimMission(m) },
                                        enabled = canClaim,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (claimed) HirayaSurface else HirayaViolet
                                        )
                                    ) {
                                        Text(if (claimed) "Claimed" else if (canClaim) "Claim" else "In Progress")
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        NeonBorderCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = HirayaGold)
                                    Text("Level ${account.userLevel} · VIP ${account.vipLevel}", style = MaterialTheme.typography.titleLarge)
                                }
                                Text("Total XP: ${account.xp}", style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily, color = HirayaVioletSoft))
                                Text("Earn XP by sending virtual gifts, completing missions, and hosting live broadcasts.", style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
                            }
                        }
                    }
                    items((1..10).toList()) { tier ->
                        val unlocked = account.vipLevel >= tier
                        Surface(
                            color = if (unlocked) Color(0xFF281C48) else HirayaSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (unlocked) HirayaGold else HirayaBorder)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("VIP Tier $tier", style = MaterialTheme.typography.titleSmall.copy(color = if (unlocked) HirayaGold else Color.White))
                                    Text("Custom entry aura, priority chat badge & gift multiplier", style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
                                }
                                Text(if (unlocked) "UNLOCKED" else "${tier * 1000} XP", style = MaterialTheme.typography.labelSmall.copy(color = HirayaGold))
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RankingPeriod.entries.forEach { p ->
                                val selected = p == rankPeriod
                                Surface(
                                    modifier = Modifier.weight(1f).height(36.dp).clickable { rankPeriod = p },
                                    color = if (selected) HirayaViolet else HirayaSurface,
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, if (selected) HirayaGold else HirayaBorder)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(p.label, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Top Creators", "Gift Senders", "Top Rooms").forEachIndexed { idx, label ->
                                val selected = rankCategory == idx
                                Surface(
                                    modifier = Modifier.weight(1f).height(36.dp).clickable { rankCategory = idx },
                                    color = if (selected) Color(0xFF331D58) else HirayaSurface,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (selected) HirayaGold else HirayaBorder)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(label, style = MaterialTheme.typography.labelSmall)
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
                        0 -> periodGifts.groupBy { it.receiverUid }.entries.mapIndexed { _, (uid, txs) ->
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
                            Text("No leaderboard entries for this window yet.", style = MaterialTheme.typography.bodyMedium.copy(color = HirayaTextMuted))
                        }
                    } else {
                        items(entries.take(25), key = { "${rankCategory}_${it.rank}_${it.uid}_${it.roomId}" }) { row ->
                            Surface(color = HirayaSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, HirayaBorder)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = when (row.rank) {
                                            1 -> HirayaGold
                                            2 -> Color(0xFFD6DCE8)
                                            3 -> Color(0xFFD99058)
                                            else -> HirayaTextMuted
                                        }
                                    )
                                    Text("#${row.rank}", style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily))
                                    HirayaAvatar(row.avatarUrl, row.displayName, size = 40.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(row.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text(row.secondaryLabel, style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
                                    }
                                    Text(row.score.toString(), style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily, color = HirayaGold))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
