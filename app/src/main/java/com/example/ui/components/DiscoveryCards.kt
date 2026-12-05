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
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaChampagneGold
import com.example.ui.theme.HirayaCyan
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaInnerPanel
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaPink
import com.example.ui.theme.HirayaPinkSoft
import com.example.ui.theme.HirayaSkyBlue
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaVioletSoft
import com.example.ui.theme.HirayaVoid
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale
import kotlin.math.abs

enum class DiscoveryCardVariant {
    POPULAR,
    EXPLORE,
    NEARBY
}

private val ExploreScrimBrush = Brush.verticalGradient(
    0.0f to Color.Transparent,
    0.5f to Color.Black.copy(alpha = 0.35f),
    1.0f to Color.Black.copy(alpha = 0.82f)
)

private val CardBottomScrimBrush = Brush.verticalGradient(
    0.0f to Color.Transparent,
    0.48f to Color.Black.copy(alpha = 0.30f),
    1.0f to Color(0xCC0D0C0F)
)

private val VoiceJoinGoldBrush = Brush.horizontalGradient(listOf(Color(0xFFF3C35F), Color(0xFFC58A2A)))
private val VoiceJoinBlueBrush = Brush.horizontalGradient(listOf(Color(0xFF4B96EB), Color(0xFF28559A)))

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
        rankNumber != null &&
        rankNumber in 1..3

    val (countryCode, countryLabel) = remember(room.id, hostCountry, hostCity, room.category) {
        HirayaExploreCountries.inferCountryCode(
            "$hostCountry $hostCity ${room.category}"
        )
    }
    val locationLabel = hostCity.trim().ifBlank { countryLabel }

    val fallbackCoverRes = remember(room.id) {
        when (abs(room.id.hashCode()) % 4) {
            0 -> com.example.R.drawable.img_live_cover_1_1796155464852
            1 -> com.example.R.drawable.img_live_cover_2_1796155464963
            2 -> com.example.R.drawable.img_live_cover_3_1796155465182
            else -> com.example.R.drawable.img_live_cover_4_1796155466033
        }
    }

    if (variant == DiscoveryCardVariant.EXPLORE) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(1f / 1.05f)
                .clickable(onClick = onClick)
                .testTag("live_room_card_${room.id}"),
            color = HirayaSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                HirayaImage(
                    urlOrKey = room.coverUrl.ifBlank { room.hostAvatar },
                    contentDescription = room.title.ifBlank { room.hostName },
                    fallbackDrawableRes = fallbackCoverRes,
                    maxDecodePx = 420,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(56.dp)
                        .background(ExploreScrimBrush)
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
            .aspectRatio(1f / 1.09f)
            .clickable(onClick = onClick)
            .testTag("live_room_card_${room.id}"),
        color = HirayaSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            HirayaImage(
                urlOrKey = room.coverUrl.ifBlank { room.hostAvatar },
                contentDescription = room.title.ifBlank { room.hostName },
                fallbackDrawableRes = fallbackCoverRes,
                maxDecodePx = 540,
                modifier = Modifier.fillMaxSize()
            )

            // Subtle bottom contrast scrim for text readability
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.42f)
                    .background(CardBottomScrimBrush)
            )

            // Top row: Dual-Layer Obsidian Frosted Capsule + Circular Discover-Matched Icon Disc (Left) | Viewer Pill (Right)
            val useGoldTheme: Boolean
            val badgeText: String
            val badgeIcon: androidx.compose.ui.graphics.vector.ImageVector?

            when {
                isInPk -> {
                    useGoldTheme = true
                    badgeText = "PK"
                    badgeIcon = Icons.Rounded.Bolt
                }
                showRankBadge && rankNumber != null -> {
                    useGoldTheme = true
                    badgeText = if (rankNumber == 1) "Hour Top10" else "Top $rankNumber"
                    badgeIcon = Icons.Rounded.Schedule
                }
                room.typeEnum == LiveRoomType.VIDEO -> {
                    useGoldTheme = false
                    badgeText = "Video Room"
                    badgeIcon = Icons.Rounded.Videocam
                }
                isChannel && variant == DiscoveryCardVariant.POPULAR -> {
                    useGoldTheme = false
                    badgeText = "Channel"
                    badgeIcon = null
                }
                room.typeEnum == LiveRoomType.MULTI_GUEST || room.typeEnum == LiveRoomType.VOICE -> {
                    useGoldTheme = true
                    badgeText = roomLabel
                    badgeIcon = null
                }
                else -> {
                    useGoldTheme = abs(room.id.hashCode()) % 2 != 0
                    badgeText = if (room.typeEnum == LiveRoomType.GAME_LIVE) "Game LIVE" else "Live Room"
                    badgeIcon = null
                }
            }

            val badgeCapsuleColor = if (useGoldTheme) Color(0xCC1B160E) else Color(0xCC121722)
            val badgeCapsuleBorder = if (useGoldTheme) Color(0x7AE7C067) else Color(0x5A60A5FA)
            val badgeDiscColor = if (useGoldTheme) Color(0xFFD99A2E) else Color(0xFF3B82F6)

            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 7.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = badgeCapsuleColor,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(0.5.dp, badgeCapsuleBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 2.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(badgeDiscColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (badgeIcon != null) {
                                Icon(
                                    imageVector = badgeIcon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                            } else {
                                MiniEqualizerBars()
                            }
                        }
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    color = Color(0x7A0E121E),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.94f),
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = formatCompactCount(viewerCount),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }

            // Bottom overlay
            if (variant == DiscoveryCardVariant.NEARBY) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 9.dp, vertical = 8.dp),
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
                            .background(HirayaSkyBlue.copy(alpha = 0.90f))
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
                val isPrivate = room.accessMode.equals("private", true) || room.isRestricted
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 9.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isPrivate || showTrendingPill || showRisingPill || showCategoryPill) {
                        val pillIcon = when {
                            isPrivate -> Icons.Rounded.WorkspacePremium
                            showTrendingPill -> Icons.Rounded.TrendingUp
                            showRisingPill -> Icons.Rounded.Favorite
                            normCategory == "gaming" -> Icons.Rounded.SportsEsports
                            normCategory == "music" -> Icons.Rounded.MusicNote
                            else -> Icons.Rounded.Favorite
                        }
                        val pillTint = when {
                            isPrivate -> HirayaChampagneGold
                            showRisingPill -> HirayaSkyBlue
                            else -> Color(0xFFF3C35F)
                        }
                        val pillText = when {
                            isPrivate -> "Private party"
                            showTrendingPill -> "Trending"
                            showRisingPill -> "Rising"
                            rawCategory.equals("Music", true) -> "Singing"
                            else -> rawCategory
                        }
                        Surface(
                            color = Color(0x8F121624),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = pillIcon,
                                    contentDescription = null,
                                    tint = pillTint,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = pillText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color.White.copy(alpha = 0.94f),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    maxLines = 1
                                )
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
private fun MiniEqualizerBars() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(1.5.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(10.dp)
    ) {
        Box(
            Modifier
                .width(1.8.dp)
                .height(5.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(Color.White)
        )
        Box(
            Modifier
                .width(1.8.dp)
                .height(9.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(Color.White)
        )
        Box(
            Modifier
                .width(1.8.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(Color.White)
        )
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
        color = Color(0xFF111114),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color(0xFF28241C))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left circular avatar with subtle champagne gold ring and seat badge
            Box(
                modifier = Modifier.size(56.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, HirayaChampagneGold, CircleShape)
                        .background(Color.Black),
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
                    tint = HirayaChampagneGold,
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
                        .background(if (isGoldVariant) Color(0xFFE7B54F) else HirayaSkyBlue)
                        .border(1.5.dp, Color(0xFF111114), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = room.maxSeats.coerceAtLeast(1).toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isGoldVariant) Color(0xFF14110A) else Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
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
                        tint = if (isGoldVariant) HirayaSkyBlue else HirayaChampagneGold,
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
                            tint = HirayaTextSecondary,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "${room.maxSeats} seats",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = HirayaTextSecondary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isGoldVariant) VoiceJoinGoldBrush else VoiceJoinBlueBrush)
                            .padding(horizontal = 11.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Join Room",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (isGoldVariant) Color(0xFF14110A) else Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = if (isGoldVariant) Color(0xFF14110A) else Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
