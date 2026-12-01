package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomType
import com.example.ui.theme.HirayaCyan
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletSoft
import com.example.ui.theme.HirayaVoid
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale

enum class DiscoveryCardVariant {
    POPULAR,
    EXPLORE,
    NEARBY
}

fun formatCompactCount(value: Int): String {
    val safe = value.coerceAtLeast(0)
    return when {
        safe >= 1_000_000 -> String.format(Locale.US, "%.1fM", safe / 1_000_000f)
        safe >= 1_000 -> String.format(Locale.US, "%.1fK", safe / 1_000f)
        else -> safe.toString()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveStreamCard(
    room: LiveRoom,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: DiscoveryCardVariant = DiscoveryCardVariant.POPULAR,
    rankNumber: Int? = null,
    hostCity: String = "",
    hostCountry: String = "",
    showEventBadges: Boolean = true,
    isTrending: Boolean = false,
    reasonTag: String = ""
) {
    val roomLabel = when (room.typeEnum) {
        LiveRoomType.VOICE -> "Voice Room"
        LiveRoomType.GAME_LIVE -> "Game LIVE"
        LiveRoomType.MULTI_GUEST -> "Multi-Guest"
        LiveRoomType.VIDEO -> "Video Room"
        LiveRoomType.CAMERA -> "Camera Live"
        LiveRoomType.STANDARD_LIVE -> "LIVE"
    }
    val viewerCount = maxOf(1, room.peakViewers)
    val rawCategory = room.category.trim()
    val normCategory = rawCategory.lowercase()
    val isInPk = showEventBadges && (room.pkBattleId.isNotBlank() || normCategory == "pk")
    val isChannel = showEventBadges && (room.activeEventTitle.isNotBlank() || normCategory == "channel")
    val showTrendingPill = showEventBadges && isTrending
    val showRisingPill = showEventBadges && !isTrending && reasonTag == "Rising Host"
    val showCategoryPill = showEventBadges &&
        variant == DiscoveryCardVariant.POPULAR &&
        rawCategory.isNotBlank() &&
        normCategory != "all" &&
        normCategory != "chat" &&
        normCategory != "talk" &&
        !isInPk
    val showRankBadge = showEventBadges &&
        variant == DiscoveryCardVariant.POPULAR &&
        (room.diamondScore > 0 || room.heatScore > 0) &&
        rankNumber != null &&
        rankNumber in 1..3

    val (countryCode, countryLabel) = HirayaExploreCountries.inferCountryCode(
        "$hostCountry $hostCity ${room.category}"
    )
    val locationLabel = hostCity.trim().ifBlank { countryLabel }

    if (variant == DiscoveryCardVariant.EXPLORE) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(1f / 1.05f)
                .clickable(onClick = onClick)
                .testTag("live_room_card_${room.id}"),
            color = HirayaSurface,
            shape = RoundedCornerShape(10.dp),
            shadowElevation = 4.dp
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                HirayaImage(
                    urlOrKey = room.coverUrl.ifBlank { room.hostAvatar },
                    contentDescription = room.title.ifBlank { room.hostName },
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(56.dp)
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.5f to Color.Black.copy(alpha = 0.35f),
                                1.0f to Color.Black.copy(alpha = 0.82f)
                            )
                        )
                )
                if (isChannel) {
                    Surface(
                        color = Color(0xFF2563EB).copy(alpha = 0.92f),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "Channel",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CountryFlagBadge(
                        code = countryCode,
                        modifier = Modifier.size(width = 14.dp, height = 10.dp)
                    )
                    Text(
                        text = locationLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        return
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f / 1.06f)
            .clickable(onClick = onClick)
            .testTag("live_room_card_${room.id}"),
        color = HirayaSurface,
        shape = RoundedCornerShape(12.dp),
        shadowElevation = 6.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            HirayaImage(
                urlOrKey = room.coverUrl.ifBlank { room.hostAvatar },
                contentDescription = room.title.ifBlank { room.hostName },
                modifier = Modifier.fillMaxSize()
            )

            // Top contrast scrim
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.62f),
                            0.55f to Color.Black.copy(alpha = 0.22f),
                            1.0f to Color.Transparent
                        )
                    )
            )
            // Bottom contrast scrim
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.46f)
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.45f to Color.Black.copy(alpha = 0.38f),
                            1.0f to Color.Black.copy(alpha = 0.86f)
                        )
                    )
            )

            // Top row: Equalizer + room type OR Channel badge | Viewer count
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isChannel && variant == DiscoveryCardVariant.POPULAR) {
                    Surface(
                        color = Color(0xFF2563EB).copy(alpha = 0.92f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "Channel",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        MiniEqualizerBadge()
                        Text(
                            text = roomLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.95f),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = formatCompactCount(viewerCount),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color.White,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }

            // Bottom overlay
            if (variant == DiscoveryCardVariant.NEARBY) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = locationLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 10.5.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = room.hostName.ifBlank { room.title },
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF2DD4BF), Color(0xFF0EA5E9))
                                )
                            )
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "Hi",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (showRankBadge || showTrendingPill || showRisingPill || isInPk || showCategoryPill) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (showTrendingPill) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color(0xFFE11D48).copy(alpha = 0.92f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.TrendingUp,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Text(
                                            text = "Trending",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = Color.White,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        )
                                    }
                                }
                            } else if (showRisingPill) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(HirayaCyan.copy(alpha = 0.88f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Rising",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = HirayaVoid,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    )
                                }
                            }
                            if (showRankBadge && rankNumber != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color(0xFFFDE047), Color(0xFFF59E0B))
                                            )
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Top $rankNumber",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = HirayaVoid,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    )
                                }
                            }
                            if (isInPk) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(HirayaViolet)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bolt,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Text(
                                            text = "PK",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = Color.White,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }
                            if (showCategoryPill) {
                                val catIcon = if (normCategory == "gaming") {
                                    Icons.Rounded.SportsEsports
                                } else {
                                    Icons.Rounded.MusicNote
                                }
                                val catLabel = if (rawCategory.equals("Music", true)) {
                                    "Singing"
                                } else {
                                    rawCategory
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(HirayaMagenta, Color(0xFFE11D48))
                                            )
                                        )
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = catIcon,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Text(
                                            text = catLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = Color.White,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = room.title.ifBlank { "${room.hostName}'s Room" },
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniEqualizerBadge() {
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.40f)),
        contentAlignment = Alignment.BottomCenter
    ) {
        Row(
            modifier = Modifier.padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Box(
                Modifier
                    .width(2.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(HirayaCyan)
            )
            Box(
                Modifier
                    .width(2.dp)
                    .height(10.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color(0xFF2DD4BF))
            )
            Box(
                Modifier
                    .width(2.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(HirayaCyan)
            )
        }
    }
}

@Composable
fun VoiceRoomCard(
    room: LiveRoom,
    accentIndex: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isGoldVariant = accentIndex % 2 == 0
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("party_room_${room.id}"),
        color = HirayaSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left circular avatar with gold ring, top crown, and seat count badge
            Box(
                modifier = Modifier.size(56.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .border(2.dp, Color(0xFFF59E0B), CircleShape)
                        .background(HirayaVoid),
                    contentAlignment = Alignment.Center
                ) {
                    HirayaAvatar(
                        imageUrl = room.hostAvatar,
                        displayName = room.hostName,
                        size = 44.dp,
                        showRing = false
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-2).dp)
                        .size(14.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(HirayaViolet, HirayaMagenta)))
                        .border(1.5.dp, HirayaSurface, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = room.maxSeats.coerceAtLeast(1).toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = if (isGoldVariant) Icons.Rounded.GraphicEq else Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = if (isGoldVariant) HirayaVioletSoft else HirayaGold,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = room.category.ifBlank { "Host: ${room.hostName}" },
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = HirayaTextSecondary,
                        fontSize = 11.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Group,
                            contentDescription = null,
                            tint = HirayaVioletSoft,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "${room.maxSeats} seats",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = HirayaVioletSoft,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (isGoldVariant) {
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFFFDE047), Color(0xFFF59E0B), Color(0xFFD97706))
                                    )
                                } else {
                                    Brush.horizontalGradient(listOf(HirayaViolet, HirayaMagenta))
                                }
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Join Room",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (isGoldVariant) HirayaVoid else Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = if (isGoldVariant) HirayaVoid else Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
