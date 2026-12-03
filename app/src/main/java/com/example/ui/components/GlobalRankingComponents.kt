package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GlobalRankCategory
import com.example.data.model.GlobalRankEntry
import com.example.data.model.RankingHistoryWinner
import com.example.data.model.RankingSnapshot
import com.example.data.model.RankingSyncState
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaCyan
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaInnerPanel
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletSoft
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.abs

val HirayaRankGold = Color(0xFFF59E0B)
val HirayaRankSilver = Color(0xFFE2E8F0)
val HirayaRankBronze = Color(0xFFFB923C)

fun medalColorForRank(rank: Int): Color = when (rank) {
    1 -> HirayaRankGold
    2 -> HirayaRankSilver
    else -> HirayaRankBronze
}

@Composable
fun RankingSyncStatusBanner(
    syncState: RankingSyncState,
    isEmpty: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    lightTheme: Boolean = false
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (syncState.isLoading || (syncState.isRefreshing && isEmpty)) {
            Surface(
                color = if (lightTheme) Color(0xFFF8FAFC) else HirayaInnerPanel,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (lightTheme) Color(0xFFE2E8F0) else HirayaViolet.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ranking_loading_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = if (lightTheme) Color(0xFF0284C7) else HirayaCyan
                    )
                    Text(
                        text = "Syncing global leaderboard...",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (lightTheme) Color(0xFF475569) else HirayaTextSecondary
                        )
                    )
                }
            }
        }

        if (!syncState.errorMessage.isNullOrBlank()) {
            Surface(
                color = if (lightTheme) Color(0xFFFEF2F2) else HirayaCrimson.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, HirayaCrimson.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ranking_error_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = "Ranking sync error",
                        tint = if (lightTheme) HirayaCrimson else Color(0xFFFCA5A5),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = syncState.errorMessage,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = if (lightTheme) Color(0xFF991B1B) else Color(0xFFFECACA)
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onRetry,
                        modifier = Modifier.testTag("ranking_retry_button")
                    ) {
                        val retryFg = if (lightTheme) HirayaCrimson else Color.White
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Retry ranking sync",
                            tint = retryFg,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Retry",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = retryFg,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        } else if (syncState.isOffline || syncState.isFromCache) {
            Surface(
                color = if (lightTheme) Color(0xFFFFFBEB) else HirayaInnerPanel,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, HirayaRankGold.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ranking_offline_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val goldFg = if (lightTheme) Color(0xFFB45309) else HirayaRankGold
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = "Cached ranking notice",
                        tint = goldFg,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (syncState.isOffline) {
                            "Offline · Showing cached rankings"
                        } else {
                            "Cached snapshot · Reconnecting for live updates"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = goldFg,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun GlobalRankingPodium(
    topThree: List<GlobalRankEntry>,
    category: GlobalRankCategory,
    scoreUnit: String,
    onEntryClick: (GlobalRankEntry) -> Unit,
    modifier: Modifier = Modifier,
    lightTheme: Boolean = false
) {
    val isRoom = category == GlobalRankCategory.ROOM
    val isRich = category == GlobalRankCategory.RICH
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(1, 0, 2).forEach { idx ->
            val entry = topThree.getOrNull(idx)
            val rank = idx + 1
            val accent = medalColorForRank(rank)
            val scoreColor = if (lightTheme) {
                when (rank) {
                    1 -> Color(0xFFB45309)
                    2 -> Color(0xFF475569)
                    else -> Color(0xFFC2410C)
                }
            } else {
                accent
            }
            val podiumHeight = if (rank == 1) 186.dp else 164.dp
            val title = entry?.let {
                when {
                    isRoom -> it.roomName.ifBlank { it.displayName }
                    isRich -> it.displayName.ifBlank { "Supporter" }
                    else -> it.hostName.ifBlank { it.displayName }
                }
            }.orEmpty()
            val primaryThumb = entry?.let {
                if (isRoom) it.roomThumbnail.ifBlank { it.avatarUrl } else it.avatarUrl
            }.orEmpty()
            val subText = entry?.let {
                when {
                    isRich -> "@${it.username.ifBlank { "supporter" }}"
                    isRoom -> it.hostName.ifBlank { it.displayName }
                    it.roomIsActive && it.roomName.isNotBlank() -> "LIVE · ${it.roomName}"
                    else -> "@${it.username.ifBlank { "creator" }}"
                }
            }.orEmpty()

            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 10.dp, bottomEnd = 10.dp),
                border = BorderStroke(1.dp, if (lightTheme) accent.copy(alpha = 0.55f) else accent.copy(alpha = 0.45f)),
                modifier = Modifier
                    .weight(1f)
                    .height(podiumHeight)
                    .clickable(enabled = entry != null) { entry?.let(onEntryClick) }
                    .testTag("ranking_podium_slot_$rank")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                if (lightTheme) {
                                    listOf(accent.copy(alpha = 0.16f), Color.White)
                                } else {
                                    listOf(accent.copy(alpha = 0.22f), HirayaSurface.copy(alpha = 0.92f))
                                }
                            )
                        )
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (entry == null) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Top $rank",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (lightTheme) Color(0xFF64748B) else HirayaTextMuted
                            )
                            Text(
                                text = "Open",
                                fontSize = 10.sp,
                                color = if (lightTheme) Color(0xFF64748B) else HirayaTextMuted
                            )
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (rank == 1) {
                                Icon(
                                    imageVector = Icons.Rounded.WorkspacePremium,
                                    contentDescription = "Rank 1",
                                    tint = if (lightTheme) Color(0xFFD97706) else HirayaRankGold,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Box(modifier = Modifier.size(if (rank == 1) 58.dp else 48.dp)) {
                                if (!isRoom) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .border(2.dp, accent, CircleShape)
                                    ) {
                                        HirayaAvatar(
                                            imageUrl = primaryThumb,
                                            displayName = title,
                                            size = if (rank == 1) 58.dp else 48.dp,
                                            showRing = false
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(14.dp))
                                            .border(2.dp, accent, RoundedCornerShape(14.dp))
                                    ) {
                                        HirayaImage(
                                            urlOrKey = primaryThumb,
                                            contentDescription = title,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(if (lightTheme) Color.White else HirayaSurface)
                                            .border(1.5.dp, accent, CircleShape)
                                    ) {
                                        HirayaAvatar(
                                            imageUrl = entry.avatarUrl,
                                            displayName = entry.hostName.ifBlank { title },
                                            size = 22.dp,
                                            showRing = false
                                        )
                                    }
                                }

                                Surface(
                                    color = accent,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(19.dp)
                                        .align(Alignment.TopEnd)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$rank",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFF140B24)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = title,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (lightTheme) Color(0xFF0F172A) else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            if (subText.isNotBlank()) {
                                Text(
                                    text = subText,
                                    fontSize = 9.5.sp,
                                    color = if (lightTheme) Color(0xFF475569) else HirayaTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (isRich) {
                                    Icon(
                                        imageVector = Icons.Rounded.Diamond,
                                        contentDescription = null,
                                        tint = if (lightTheme) Color(0xFF0284C7) else HirayaCyan,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                                Text(
                                    text = "${formatCompactCount(entry.score)} $scoreUnit",
                                    fontSize = 10.sp,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = scoreColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlobalRankingRowCard(
    entry: GlobalRankEntry,
    category: GlobalRankCategory,
    scoreUnit: String,
    isCurrentUser: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    lightTheme: Boolean = false
) {
    val isRoom = category == GlobalRankCategory.ROOM
    val isRich = category == GlobalRankCategory.RICH
    val title = when (category) {
        GlobalRankCategory.ROOM -> entry.roomName.ifBlank { entry.displayName }
        GlobalRankCategory.POPULARITY -> entry.hostName.ifBlank { entry.displayName }
        GlobalRankCategory.RICH -> entry.displayName.ifBlank { "Supporter" }
    }
    val subtitle = when (category) {
        GlobalRankCategory.RICH -> {
            val handle = if (entry.username.isNotBlank()) "@${entry.username} · " else ""
            "$handle${entry.supporterTier.ifBlank { "Supporter" }} · Lv.${entry.userLevel}"
        }
        GlobalRankCategory.ROOM -> {
            val liveState = if (entry.roomIsActive) "LIVE" else "Ended"
            "Host: ${entry.hostName.ifBlank { entry.displayName }} · $liveState · ${entry.giftCount} gifts"
        }
        GlobalRankCategory.POPULARITY -> {
            if (entry.roomIsActive && entry.roomName.isNotBlank()) {
                "Live: ${entry.roomName} · ${entry.giftCount} gifts"
            } else {
                val handle = if (entry.username.isNotBlank()) "@${entry.username} · " else ""
                "${handle}${entry.giftCount} gifts"
            }
        }
    }
    val borderColor = when {
        lightTheme && isCurrentUser -> HirayaGold.copy(alpha = 0.85f)
        lightTheme -> Color(0xFFE2E8F0)
        isCurrentUser -> HirayaGold.copy(alpha = 0.65f)
        else -> Color.White.copy(alpha = 0.08f)
    }
    val bgColor = when {
        lightTheme && isCurrentUser -> Color(0xFFFFFBEB)
        lightTheme -> Color(0xFFF8FAFC)
        isCurrentUser -> Color(0xFF231842)
        else -> HirayaInnerPanel
    }
    val goldAccent = if (lightTheme) Color(0xFFB45309) else HirayaGold

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.width(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${entry.rank}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCurrentUser) goldAccent else if (lightTheme) Color(0xFF475569) else HirayaTextSecondary
                )
                RankMovementTag(entry.movement, entry.rankDelta)
            }

            if (!isRoom) {
                HirayaAvatar(
                    imageUrl = entry.avatarUrl,
                    displayName = title,
                    size = 42.dp,
                    showRing = isCurrentUser
                )
            } else {
                Box(modifier = Modifier.size(44.dp)) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                1.dp,
                                if (lightTheme) Color(0xFFE2E8F0) else Color.White.copy(alpha = 0.14f),
                                RoundedCornerShape(12.dp)
                            )
                    ) {
                        HirayaImage(
                            urlOrKey = entry.roomThumbnail.ifBlank { entry.avatarUrl },
                            contentDescription = title,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(if (lightTheme) Color.White else HirayaSurface)
                            .border(1.5.dp, if (lightTheme) Color.White else HirayaSurface, CircleShape)
                    ) {
                        HirayaAvatar(
                            imageUrl = entry.avatarUrl,
                            displayName = entry.hostName.ifBlank { title },
                            size = 20.dp,
                            showRing = false
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (lightTheme) Color(0xFF0F172A) else Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isCurrentUser) {
                        Surface(
                            color = HirayaGold.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "YOU",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = goldAccent
                            )
                        }
                    }
                    if (entry.isTrending && !isRich) {
                        Surface(
                            color = HirayaMagenta.copy(alpha = if (lightTheme) 0.14f else 0.25f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                    contentDescription = null,
                                    tint = goldAccent,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = "Trending",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = goldAccent
                                )
                            }
                        }
                    }
                }
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = if (lightTheme) Color(0xFF475569) else HirayaTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isRich) {
                    Icon(
                        imageVector = Icons.Rounded.Diamond,
                        contentDescription = null,
                        tint = if (lightTheme) Color(0xFF0284C7) else HirayaCyan,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = "${formatCompactCount(entry.score)} $scoreUnit",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = goldAccent
                )
            }
        }
    }
}

@Composable
private fun RankMovementTag(movement: String, rankDelta: Int) {
    when (movement) {
        "up" -> Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.ArrowUpward,
                contentDescription = "Moved up",
                tint = HirayaEmerald,
                modifier = Modifier.size(10.dp)
            )
            if (rankDelta > 0) {
                Text(
                    text = "$rankDelta",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = HirayaEmerald
                )
            }
        }
        "down" -> Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.ArrowDownward,
                contentDescription = "Moved down",
                tint = HirayaCrimson,
                modifier = Modifier.size(10.dp)
            )
            if (rankDelta != 0) {
                Text(
                    text = "${abs(rankDelta)}",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = HirayaCrimson
                )
            }
        }
        "new" -> Text(
            text = "NEW",
            fontSize = 8.sp,
            fontWeight = FontWeight.ExtraBold,
            color = HirayaCyan
        )
        else -> Text(
            text = "·",
            fontSize = 9.sp,
            color = HirayaTextMuted
        )
    }
}

@Composable
fun GlobalRankingHistoryCard(
    snapshot: RankingSnapshot,
    scoreUnit: String,
    onInspectWinner: (RankingHistoryWinner) -> Unit,
    modifier: Modifier = Modifier,
    lightTheme: Boolean = false
) {
    var expanded by remember(snapshot.id) { mutableStateOf(false) }
    val fullList = remember(snapshot) { snapshot.allEntries.ifEmpty { snapshot.winners } }
    val hasMoreThanTopThree = fullList.size > 3
    val goldAccent = if (lightTheme) Color(0xFFB45309) else HirayaRankGold
    val cyanAccent = if (lightTheme) Color(0xFF0284C7) else HirayaCyan
    val violetAccent = if (lightTheme) HirayaViolet else HirayaVioletSoft

    Surface(
        color = if (lightTheme) Color(0xFFF8FAFC) else HirayaInnerPanel,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (lightTheme) Color(0xFFE2E8F0) else HirayaRankGold.copy(alpha = 0.28f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ranking_history_card_${snapshot.id}")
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = snapshot.periodLabel.ifBlank { snapshot.periodKey },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = goldAccent
                    )
                    if (snapshot.totalParticipants > 0 || snapshot.totalScore > 0) {
                        Text(
                            text = "${snapshot.totalParticipants} ranked · ${formatCompactCount(snapshot.totalScore)} total $scoreUnit",
                            fontSize = 10.sp,
                            color = if (lightTheme) Color(0xFF64748B) else HirayaTextMuted
                        )
                    }
                }
                Surface(
                    color = cyanAccent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "Archived",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = cyanAccent
                    )
                }
            }

            snapshot.winners.take(3).forEach { winner ->
                HistoryWinnerRow(
                    winner = winner,
                    scoreUnit = scoreUnit,
                    lightTheme = lightTheme,
                    onClick = { onInspectWinner(winner) }
                )
            }

            AnimatedVisibility(visible = expanded && hasMoreThanTopThree) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HorizontalDivider(color = if (lightTheme) Color(0xFFE2E8F0) else Color.White.copy(alpha = 0.08f))
                    fullList.drop(3).forEach { entry ->
                        HistoryWinnerRow(
                            winner = entry,
                            scoreUnit = scoreUnit,
                            lightTheme = lightTheme,
                            onClick = { onInspectWinner(entry) }
                        )
                    }
                }
            }

            if (hasMoreThanTopThree) {
                TextButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_expand_${snapshot.id}")
                ) {
                    Text(
                        text = if (expanded) "Hide Full Leaderboard" else "View Full Leaderboard (${fullList.size})",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = violetAccent,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = violetAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryWinnerRow(
    winner: RankingHistoryWinner,
    scoreUnit: String,
    lightTheme: Boolean = false,
    onClick: () -> Unit
) {
    val isRoom = winner.entryType == "room"
    val title = when (winner.entryType) {
        "room" -> winner.roomName.ifBlank { winner.displayName }
        "host" -> winner.hostName.ifBlank { winner.displayName }
        else -> winner.displayName
    }
    val subtitle = when (winner.entryType) {
        "room" -> "Host: ${winner.hostName.ifBlank { winner.displayName }}"
        "host" -> if (winner.username.isNotBlank()) "@${winner.username}" else "Top Host"
        else -> "@${winner.username.ifBlank { "supporter" }}"
    }
    val rankColor = if (winner.rank <= 3) {
        if (lightTheme && winner.rank == 2) Color(0xFF475569)
        else if (lightTheme && winner.rank == 1) Color(0xFFB45309)
        else medalColorForRank(winner.rank)
    } else {
        if (lightTheme) Color(0xFF475569) else HirayaTextSecondary
    }
    val scoreColor = if (lightTheme) Color(0xFFB45309) else HirayaRankGold

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "#${winner.rank}",
            fontFamily = JetBrainsMonoFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            color = rankColor,
            modifier = Modifier.width(28.dp)
        )
        if (isRoom) {
            Box(modifier = Modifier.size(32.dp)) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                ) {
                    HirayaImage(
                        urlOrKey = winner.roomThumbnail.ifBlank { winner.avatarUrl },
                        contentDescription = title,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(15.dp)
                        .clip(CircleShape)
                        .background(if (lightTheme) Color.White else HirayaSurface)
                        .border(1.dp, if (lightTheme) Color.White else HirayaSurface, CircleShape)
                ) {
                    HirayaAvatar(
                        imageUrl = winner.avatarUrl,
                        displayName = winner.hostName.ifBlank { title },
                        size = 15.dp,
                        showRing = false
                    )
                }
            }
        } else {
            HirayaAvatar(
                imageUrl = winner.avatarUrl,
                displayName = title,
                size = 30.dp,
                showRing = false
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (lightTheme) Color(0xFF0F172A) else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = if (lightTheme) Color(0xFF475569) else HirayaTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = "${formatCompactCount(winner.score)} $scoreUnit",
            fontFamily = JetBrainsMonoFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = scoreColor
        )
    }
}
