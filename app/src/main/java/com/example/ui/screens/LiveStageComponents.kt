package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.LiveKitStatus
import com.example.data.model.GiftTransaction
import com.example.data.model.HirayaEvent
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomMessage
import com.example.data.model.LiveRoomSeat
import com.example.data.model.LiveRoomViewer
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.RoomDailyTaskDoc
import com.example.data.model.UserAccount
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.HirayaImage
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaChampagneGold
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaCyan
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaGoldLight
import com.example.ui.theme.HirayaLiveCtaCyan
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaPkPink
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletBright
import com.example.ui.theme.HirayaVioletSoft
import com.example.ui.theme.JetBrainsMonoFamily
import io.livekit.android.renderer.TextureViewRenderer
import io.livekit.android.room.track.VideoTrack
import kotlinx.coroutines.delay

internal data class TopRoomSupporter(
    val uid: String,
    val displayName: String,
    val avatarUrl: String,
    val totalDiamonds: Int,
    val rank: Int
)

internal fun computeRoomSupporters(
    roomId: String,
    giftTransactions: List<GiftTransaction>,
    members: List<MemberDirectoryProfile>,
    viewers: List<LiveRoomViewer>
): List<TopRoomSupporter> {
    val memberMap = members.associateBy { it.uid }
    val viewerMap = viewers.associateBy { it.uid }
    return giftTransactions
        .asSequence()
        .filter { it.roomId == roomId && it.senderUid.isNotBlank() }
        .groupBy { it.senderUid }
        .map { (uid, txs) ->
            val m = memberMap[uid]
            val v = viewerMap[uid]
            val total = txs.sumOf { it.diamondCost }
            Triple(
                uid,
                m?.displayName?.ifBlank { v?.displayName } ?: txs.first().senderName.ifBlank { "Supporter" },
                m?.profilePicture?.ifBlank { v?.avatarUrl } ?: v?.avatarUrl.orEmpty()
            ) to total
        }
        .sortedByDescending { it.second }
        .take(3)
        .mapIndexed { idx, (info, total) ->
            TopRoomSupporter(
                uid = info.first,
                displayName = info.second,
                avatarUrl = info.third,
                totalDiamonds = total,
                rank = idx + 1
            )
        }
        .toList()
}

internal fun formatCompactLiveCount(value: Int): String {
    return when {
        value >= 1_000_000 -> String.format("%.1fM", value / 1_000_000f)
        value >= 1_000 -> String.format("%.1fK", value / 1_000f)
        else -> value.toString()
    }
}

private fun formatElapsedDuration(elapsedSec: Long): String {
    val safe = elapsedSec.coerceAtLeast(0L)
    val hrs = safe / 3600L
    val mins = (safe % 3600L) / 60L
    val secs = safe % 60L
    return if (hrs > 0L) {
        String.format("%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format("%02d:%02d", mins, secs)
    }
}

@Composable
internal fun CompactLiveHostHeader(
    room: LiveRoom,
    isHost: Boolean,
    isHostSpeaking: Boolean,
    hostVerified: Boolean,
    viewers: List<LiveRoomViewer>,
    topSupporters: List<TopRoomSupporter>,
    dailyTask: RoomDailyTaskDoc?,
    localHeartBonus: Int,
    liveKitStatus: LiveKitStatus,
    onOpenMenu: () -> Unit,
    onOpenRanking: () -> Unit,
    onOpenRichRank: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenViewers: () -> Unit,
    onMinimize: () -> Unit,
    onCloseOrExit: () -> Unit
) {
    val startMs = remember(room.id, room.createdAt) {
        room.createdAt?.toDate()?.time ?: System.currentTimeMillis()
    }
    var nowMs by remember(room.id) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(room.id) {
        while (true) {
            delay(1000L)
            nowMs = System.currentTimeMillis()
        }
    }
    val elapsedLabel = remember(nowMs, startMs) {
        formatElapsedDuration((nowMs - startMs) / 1000L)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0x52160738), Color(0x18160738), Color.Transparent)
                )
            )
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Row 1: Host Capsule (Left) + Signal / Minimize / Close (Right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                color = Color(0xA612052E),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .widthIn(max = 248.dp)
                    .clickable(onClick = onOpenMenu)
            ) {
                Row(
                    modifier = Modifier.padding(start = 4.dp, end = 6.dp, top = 3.dp, bottom = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .border(
                                    width = if (isHostSpeaking) 1.5.dp else 1.dp,
                                    color = if (isHostSpeaking) HirayaEmerald else Color.White.copy(alpha = 0.28f),
                                    shape = RoundedCornerShape(11.dp)
                                )
                        ) {
                            HirayaAvatar(
                                imageUrl = room.hostAvatar,
                                displayName = room.hostName,
                                size = 34.dp,
                                showRing = false
                            )
                        }
                        if (hostVerified) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Verified Host",
                                tint = HirayaEmerald,
                                modifier = Modifier
                                    .size(12.dp)
                                    .align(Alignment.BottomEnd)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = room.title.ifBlank { room.hostName },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "\uD83D\uDC8E ${formatCompactLiveCount(room.diamondScore)}",
                                fontSize = 9.5.sp,
                                color = HirayaGoldLight,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                text = "· \uD83D\uDD25 ${formatCompactLiveCount(room.heatScore)}",
                                fontSize = 9.5.sp,
                                color = Color.White.copy(alpha = 0.8f),
                                maxLines = 1
                            )
                            Text(
                                text = "· ❤️ ${formatCompactLiveCount(room.heartCount + localHeartBonus)}",
                                fontSize = 9.5.sp,
                                color = Color(0xFFFDA4AF),
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        color = Color.Black.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                        Text(
                            text = elapsedLabel,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 9.sp,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = HirayaChampagneGold
                        )
                    }

                    if (isHost) {
                        Surface(
                            color = HirayaGold,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(24.dp)
                                .clickable(onClick = onOpenMenu)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "Host Studio Tools",
                                    tint = Color(0xFF1A0836),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Surface(
                    color = when (liveKitStatus) {
                        LiveKitStatus.CONNECTED -> HirayaEmerald.copy(alpha = 0.22f)
                        LiveKitStatus.CONNECTING -> HirayaGold.copy(alpha = 0.22f)
                        LiveKitStatus.ERROR -> HirayaCrimson.copy(alpha = 0.24f)
                        else -> Color.Black.copy(alpha = 0.4f)
                    },
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(
                        0.75.dp,
                        when (liveKitStatus) {
                            LiveKitStatus.CONNECTED -> HirayaEmerald
                            LiveKitStatus.CONNECTING -> HirayaGold
                            LiveKitStatus.ERROR -> HirayaCrimson
                            else -> Color.White.copy(alpha = 0.18f)
                        }
                    )
                ) {
                    Text(
                        text = when (liveKitStatus) {
                            LiveKitStatus.CONNECTED -> "HD"
                            LiveKitStatus.CONNECTING -> "Sync"
                            LiveKitStatus.FALLBACK_LOCAL -> "Local"
                            LiveKitStatus.ERROR -> "Retry"
                            LiveKitStatus.IDLE -> "Live"
                        },
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = when (liveKitStatus) {
                            LiveKitStatus.CONNECTED -> HirayaEmerald
                            LiveKitStatus.CONNECTING -> HirayaGold
                            else -> Color.White
                        }
                    )
                }

                IconButton(
                    onClick = onMinimize,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.36f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        .testTag("live_minimize_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Minimize,
                        contentDescription = "Minimize Room",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }

                IconButton(
                    onClick = onCloseOrExit,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(if (isHost) HirayaCrimson.copy(alpha = 0.72f) else Color.Black.copy(alpha = 0.38f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        .testTag("live_exit_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = if (isHost) "End Room" else "Leave Room",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Row 2: Live Rank + Tasks + Category (Left) & Top Supporters + Viewer Count (Right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.36f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.clickable(onClick = onOpenRanking)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Live Rank",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.36f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.clickable(onClick = onOpenTasks)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = HirayaGold,
                            modifier = Modifier.size(11.dp)
                        )
                        val beans = dailyTask?.beansReceived ?: 0
                        Text(
                            text = "Tasks · $beans",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFFEF3C7)
                        )
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.28f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                    modifier = Modifier.clickable(onClick = onOpenMenu)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = null,
                            tint = HirayaGold,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = room.category.ifBlank { "Live Room" },
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (topSupporters.isNotEmpty()) {
                    Row(
                        modifier = Modifier.clickable(onClick = onOpenRichRank),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        topSupporters.forEach { sup ->
                            val ringColor = when (sup.rank) {
                                1 -> Color(0xFFFACC15)
                                2 -> Color(0xFF93C5FD)
                                else -> Color(0xFFFDBA74)
                            }
                            Box(modifier = Modifier.size(25.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, ringColor, CircleShape)
                                ) {
                                    HirayaAvatar(
                                        imageUrl = sup.avatarUrl,
                                        displayName = sup.displayName,
                                        size = 24.dp,
                                        showRing = false
                                    )
                                }
                                Surface(
                                    color = ringColor,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(12.dp)
                                        .align(Alignment.BottomCenter)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${sup.rank}",
                                            fontSize = 7.5.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFF1A0836)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (viewers.isNotEmpty()) {
                    Row(
                        modifier = Modifier.clickable(onClick = onOpenViewers),
                        horizontalArrangement = Arrangement.spacedBy((-6).dp)
                    ) {
                        viewers.take(3).forEach { v ->
                            Box(
                                modifier = Modifier
                                    .size(23.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                            ) {
                                HirayaAvatar(v.avatarUrl, v.displayName, size = 23.dp, showRing = false)
                            }
                        }
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.42f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier.clickable(onClick = onOpenViewers)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.People,
                            contentDescription = "Viewers",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = formatCompactLiveCount(viewers.size.coerceAtLeast(1)),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun StageMultiGuestGrid(
    room: LiveRoom,
    account: UserAccount,
    isHost: Boolean,
    seats: List<LiveRoomSeat>,
    liveKitStatus: LiveKitStatus,
    liveKitTracks: Map<String, VideoTrack>,
    activeSpeakerUids: Set<String>,
    onInitLiveKitRenderer: (TextureViewRenderer) -> Boolean,
    onToggleSeatLock: (LiveRoom, Int) -> Unit,
    onJoinSeat: (LiveRoom, Int, Boolean) -> Unit,
    onLeaveSeat: (String, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val micDecorId = room.setupConfig?.micDecorId ?: "plus"
    val voiceWaveId = room.setupConfig?.voiceWaveId ?: "violet_pulse"

    if (room.typeEnum.isVoiceOnly) {
        val isHostSpeaking = room.hostUid in activeSpeakerUids
        Column(
            modifier = modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                MicWaveAvatarRing(
                    voiceWaveId = voiceWaveId,
                    isSpeaking = isHostSpeaking,
                    size = 70.dp
                ) {
                    HirayaAvatar(
                        imageUrl = room.hostAvatar,
                        displayName = room.hostName,
                        size = 64.dp,
                        showRing = false
                    )
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, HirayaGold.copy(alpha = 0.5f)),
                    modifier = Modifier.offset(y = (-6).dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = HirayaLiveCtaCyan,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = room.hostName.substringBefore(" "),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }

            val cols = 4
            val rows = (room.maxSeats + cols - 1) / cols
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        for (c in 0 until cols) {
                            val seatIdx = r * cols + c
                            if (seatIdx < room.maxSeats) {
                                val occupant = seats.firstOrNull { it.seatIndex == seatIdx }
                                val isLocked = seatIdx in room.lockedSeats
                                val isSpeaking = occupant != null && occupant.uid in activeSpeakerUids
                                Column(
                                    modifier = Modifier
                                        .width(68.dp)
                                        .clickable {
                                            when {
                                                isHost -> onToggleSeatLock(room, seatIdx)
                                                occupant?.uid == account.uid -> onLeaveSeat(room.id, seatIdx)
                                                occupant == null && !isLocked -> onJoinSeat(room, seatIdx, false)
                                            }
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    if (occupant != null) {
                                        Box {
                                            MicWaveAvatarRing(
                                                voiceWaveId = voiceWaveId,
                                                isSpeaking = isSpeaking,
                                                size = 46.dp
                                            ) {
                                                HirayaAvatar(
                                                    imageUrl = occupant.avatarUrl,
                                                    displayName = occupant.displayName,
                                                    size = 42.dp,
                                                    showRing = false
                                                )
                                            }
                                            Surface(
                                                color = Color.Black.copy(alpha = 0.72f),
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .align(Alignment.BottomEnd)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = if (occupant.isMicOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                                                        contentDescription = null,
                                                        tint = if (occupant.isMicOn) HirayaEmerald else HirayaCrimson,
                                                        modifier = Modifier.size(10.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = occupant.displayName.substringBefore(" "),
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else {
                                        MicDecorSlotIcon(
                                            decorId = micDecorId,
                                            isLocked = isLocked,
                                            size = 44.dp
                                        )
                                        Text(
                                            text = if (isLocked) "Locked" else "${seatIdx + 1}",
                                            fontSize = 9.5.sp,
                                            color = if (isLocked) Color(0xFFFDA4AF) else Color.White.copy(alpha = 0.72f),
                                            maxLines = 1
                                        )
                                    }
                                }
                            } else {
                                Spacer(Modifier.width(68.dp))
                            }
                        }
                    }
                }
            }
        }
    } else {
        val cols = if (room.maxSeats >= 8) 4 else 3
        LazyVerticalGrid(
            columns = GridCells.Fixed(cols),
            modifier = modifier
                .fillMaxWidth()
                .heightIn(max = if (room.maxSeats >= 8) 232.dp else 176.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items((0 until room.maxSeats).toList()) { seatIdx ->
                val occupant = seats.firstOrNull { it.seatIndex == seatIdx }
                val isLocked = seatIdx in room.lockedSeats
                val isSpeaking = occupant != null && occupant.uid in activeSpeakerUids
                val guestTrack = occupant?.uid?.let { liveKitTracks[it] }

                Surface(
                    modifier = Modifier
                        .aspectRatio(0.96f)
                        .clickable {
                            when {
                                isHost -> onToggleSeatLock(room, seatIdx)
                                occupant?.uid == account.uid -> onLeaveSeat(room.id, seatIdx)
                                occupant == null && !isLocked -> onJoinSeat(room, seatIdx, true)
                            }
                        },
                    color = Color.Black.copy(alpha = 0.46f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        width = if (isSpeaking) 2.dp else 1.dp,
                        color = when {
                            isSpeaking -> HirayaEmerald
                            occupant != null -> HirayaVioletSoft
                            isLocked -> HirayaCrimson.copy(alpha = 0.55f)
                            else -> Color.White.copy(alpha = 0.16f)
                        }
                    )
                ) {
                    if (occupant != null && occupant.isCameraOn && guestTrack != null && liveKitStatus == LiveKitStatus.CONNECTED) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            LiveKitVideoRendererView(
                                track = guestTrack,
                                onInitRenderer = onInitLiveKitRenderer,
                                modifier = Modifier.fillMaxSize()
                            )
                            Text(
                                text = "${seatIdx + 1}",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = occupant.displayName,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = if (occupant.isMicOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                                    contentDescription = null,
                                    tint = if (occupant.isMicOn) HirayaEmerald else HirayaCrimson,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize().padding(5.dp)) {
                            Text(
                                text = "${seatIdx + 1}",
                                fontSize = 9.sp,
                                color = Color.White.copy(alpha = 0.6f),
                                modifier = Modifier.align(Alignment.TopStart)
                            )
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (occupant != null) {
                                    MicWaveAvatarRing(
                                        voiceWaveId = voiceWaveId,
                                        isSpeaking = isSpeaking,
                                        size = 42.dp
                                    ) {
                                        HirayaAvatar(
                                            imageUrl = occupant.avatarUrl,
                                            displayName = occupant.displayName,
                                            size = 38.dp,
                                            showRing = false
                                        )
                                    }
                                    Text(
                                        text = occupant.displayName.substringBefore(" "),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    MicDecorSlotIcon(
                                        decorId = micDecorId,
                                        isLocked = isLocked,
                                        size = 32.dp
                                    )
                                    Text(
                                        text = if (isLocked) "Locked" else "Seat ${seatIdx + 1}",
                                        fontSize = 9.5.sp,
                                        color = if (isLocked) Color(0xFFFDA4AF) else Color.White.copy(alpha = 0.7f)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LiveChatMessageList(
    room: LiveRoom,
    messages: List<LiveRoomMessage>,
    viewers: List<LiveRoomViewer>,
    members: List<MemberDirectoryProfile>,
    topSupporters: List<TopRoomSupporter>,
    chatScroll: LazyListState,
    modifier: Modifier = Modifier
) {
    val memberByUid = remember(members) { members.associateBy { it.uid } }
    val viewerByUid = remember(viewers) { viewers.associateBy { it.uid } }
    val supporterRankByUid = remember(topSupporters) { topSupporters.associate { it.uid to it.rank } }

    LazyColumn(
        state = chatScroll,
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        val announcement = room.setupConfig?.announcement.orEmpty()
        val hashtags = room.setupConfig?.hashtags.orEmpty()
        if (announcement.isNotBlank() || hashtags.isNotEmpty()) {
            item(key = "room_setup_notice") {
                Surface(
                    color = Color(0xBD260D4D),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HirayaLiveCtaCyan.copy(alpha = 0.55f)),
                    modifier = Modifier.widthIn(max = 310.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (announcement.isNotBlank()) {
                            Text(
                                text = "Notice: $announcement",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFF5F3FF)
                            )
                        }
                        if (hashtags.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                hashtags.take(4).forEach { tag ->
                                    Text(
                                        text = if (tag.startsWith("#")) tag else "#$tag",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = HirayaGoldLight
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (messages.isEmpty()) {
            item(key = "welcome_hint") {
                Text(
                    text = "Welcome to ${room.title.ifBlank { room.hostName }}!",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        } else {
            items(messages, key = { it.id }) { msg ->
                val member = memberByUid[msg.senderUid]
                val viewer = viewerByUid[msg.senderUid]
                val level = member?.userLevel ?: viewer?.userLevel ?: 1
                val vip = member?.vipLevel ?: viewer?.vipLevel ?: 0
                val rank = supporterRankByUid[msg.senderUid]
                val isMsgHost = msg.senderUid == room.hostUid
                val isMsgAdmin = msg.senderUid in room.adminIds
                val familyTag = (member?.familyName?.ifBlank { member.familyRole } ?: viewer?.familyRole ?: msg.senderRole)
                    .takeIf { it.isNotBlank() && it != "Member" && it != "Viewer" }

                Surface(
                    color = when (msg.type) {
                        "gift" -> Color(0xCF471A49)
                        "system" -> Color(0x991C0B36)
                        else -> Color(0x880B041B)
                    },
                    shape = RoundedCornerShape(13.dp),
                    border = if (msg.type == "gift") BorderStroke(0.75.dp, HirayaGold.copy(alpha = 0.45f)) else null
                ) {
                    FlowRow(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (isMsgHost) {
                            ChatInlineBadge("Host", Color(0xFFF59E0B), Color(0xFF1A0836))
                        } else if (isMsgAdmin) {
                            ChatInlineBadge("Admin", HirayaViolet, Color.White)
                        }
                        if (rank != null) {
                            val rankBg = when (rank) {
                                1 -> Color(0xFFFACC15)
                                2 -> Color(0xFF93C5FD)
                                else -> Color(0xFFFDBA74)
                            }
                            ChatInlineBadge("#$rank", rankBg, Color(0xFF1A0836))
                        }
                        ChatInlineBadge("💎 $level", HirayaViolet.copy(alpha = 0.72f), Color.White)
                        if (vip > 0) {
                            ChatInlineBadge("VIP $vip", HirayaGold, Color(0xFF1A0836))
                        }
                        if (!familyTag.isNullOrBlank()) {
                            ChatInlineBadge(familyTag.take(10), Color(0xFF471530), Color(0xFFFFB4D2))
                        }
                        Text(
                            text = "${msg.senderName}:",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (msg.type == "gift") HirayaGoldLight else HirayaVioletSoft
                        )
                        Text(
                            text = "${msg.giftIcon} ${msg.text}".trim(),
                            fontSize = 11.5.sp,
                            fontWeight = if (msg.type == "gift") FontWeight.SemiBold else FontWeight.Normal,
                            color = if (msg.type == "gift") Color(0xFFFEF08A) else Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatInlineBadge(
    label: String,
    bg: Color,
    fg: Color
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
internal fun LiveRightFloatingRail(
    isHost: Boolean,
    heartBurstNonce: Int,
    events: List<HirayaEvent>,
    onTapHeart: () -> Unit,
    onTapEvent: (HirayaEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeEvents = remember(events) {
        events.filter { it.active }.ifEmpty { events }
    }
    var slideIndex by remember(activeEvents.size) { mutableIntStateOf(0) }
    LaunchedEffect(activeEvents.size) {
        if (activeEvents.size > 1) {
            while (true) {
                delay(5500L)
                slideIndex = (slideIndex + 1) % activeEvents.size
            }
        }
    }
    val currentEvent = activeEvents.getOrNull(slideIndex)

    Column(
        modifier = modifier.width(74.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.Bottom
    ) {
        // Lightweight floating heart tap zone
        Box(
            modifier = Modifier
                .width(68.dp)
                .height(92.dp)
                .clickable(enabled = !isHost, onClick = onTapHeart),
            contentAlignment = Alignment.BottomEnd
        ) {
            if (heartBurstNonce > 0) {
                val progress = remember(heartBurstNonce) { Animatable(0f) }
                LaunchedEffect(heartBurstNonce) {
                    progress.snapTo(0f)
                    progress.animateTo(1f, animationSpec = tween(900, easing = LinearEasing))
                }
                if (progress.value < 0.99f) {
                    val shift = progress.value
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = HirayaMagenta,
                        modifier = Modifier
                            .offset(x = ((-12) + (shift * 6f)).dp, y = (-(shift * 72f)).dp)
                            .alpha(1f - shift)
                            .size(22.dp)
                    )
                }
            }
            if (!isHost) {
                Surface(
                    color = Color.Black.copy(alpha = 0.35f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, HirayaMagenta.copy(alpha = 0.45f)),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Tap Heart",
                            tint = HirayaPkPink,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        if (currentEvent != null) {
            Surface(
                color = Color(0xD91A0D35),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, HirayaGold.copy(alpha = 0.45f)),
                modifier = Modifier
                    .width(72.dp)
                    .clickable { onTapEvent(currentEvent) }
            ) {
                Column(
                    modifier = Modifier.padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(7.dp))
                    ) {
                        HirayaImage(
                            urlOrKey = currentEvent.bannerUrl.ifBlank { currentEvent.badge },
                            contentDescription = currentEvent.title,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Text(
                        text = currentEvent.title,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = HirayaGoldLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun LiveBottomInputToolbar(
    room: LiveRoom,
    isHost: Boolean,
    isSeatedGuest: Boolean,
    micEnabled: Boolean,
    cameraEnabled: Boolean,
    hasCameraPermission: Boolean,
    chatInput: String,
    isComposerExpanded: Boolean,
    pendingRequestsCount: Int,
    onChatInputChange: (String) -> Unit,
    onExpandComposer: (Boolean) -> Unit,
    onSendChat: () -> Unit,
    onToggleMic: () -> Unit,
    onToggleCamera: () -> Unit,
    onFlipCamera: () -> Unit,
    onOpenStickers: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenSeatsOrRequests: () -> Unit,
    onOpenPk: () -> Unit,
    onJoinSeatRequest: () -> Unit,
    onOpenGift: () -> Unit
) {
    val showExpanded = isComposerExpanded || chatInput.isNotBlank()

    if (showExpanded) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = Color(0xF21B0840),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, HirayaVioletBright.copy(alpha = 0.45f)),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 14.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BasicTextField(
                        value = chatInput,
                        onValueChange = { if (it.length <= 160) onChatInputChange(it) },
                        singleLine = true,
                        cursorBrush = SolidColor(HirayaLiveCtaCyan),
                        textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (chatInput.isNotBlank()) {
                                onSendChat()
                                onExpandComposer(false)
                            }
                        }),
                        decorationBox = { inner ->
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (chatInput.isEmpty()) {
                                    Text("Say Hi...", fontSize = 13.sp, color = Color(0xAAE9D5FF))
                                }
                                inner()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("live_chat_input")
                    )

                    IconButton(
                        onClick = {
                            if (chatInput.isNotBlank()) {
                                onSendChat()
                                onExpandComposer(false)
                            }
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(HirayaViolet, HirayaVioletBright)))
                            .testTag("live_send_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send chat",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = onOpenStickers,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xD21C0945))
                    .border(1.dp, HirayaVioletSoft.copy(alpha = 0.35f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SentimentSatisfiedAlt,
                    contentDescription = "Stickers",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }

            IconButton(
                onClick = { onExpandComposer(false) },
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xD21C0945))
                    .border(1.dp, HirayaVioletSoft.copy(alpha = 0.35f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close comment input",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    } else {
        // Original collapsed Say Hi... toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.36f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .widthIn(min = 84.dp, max = 132.dp)
                        .height(38.dp)
                        .clickable { onExpandComposer(true) }
                        .testTag("live_chat_input")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "Say Hi...",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.8f),
                            maxLines = 1
                        )
                    }
                }

                IconButton(
                    onClick = onOpenStickers,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.36f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SentimentSatisfiedAlt,
                        contentDescription = "Open Stickers",
                        tint = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.36f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Open live menu",
                        tint = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isHost || isSeatedGuest) {
                    IconButton(
                        onClick = onToggleMic,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.44f))
                            .border(
                                1.dp,
                                if (micEnabled) HirayaEmerald.copy(alpha = 0.5f) else HirayaCrimson.copy(alpha = 0.6f),
                                CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = if (micEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                            contentDescription = "Toggle Mic",
                            tint = if (micEnabled) HirayaEmerald else HirayaCrimson,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (!room.typeEnum.isVoiceOnly) {
                        IconButton(
                            onClick = onToggleCamera,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.44f))
                                .border(
                                    1.dp,
                                    if (cameraEnabled && hasCameraPermission) Color.White.copy(alpha = 0.2f) else HirayaCrimson.copy(alpha = 0.6f),
                                    CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = if (cameraEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                                contentDescription = "Toggle Camera",
                                tint = if (cameraEnabled) Color.White else HirayaCrimson,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (cameraEnabled && hasCameraPermission) {
                            IconButton(
                                onClick = onFlipCamera,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.44f))
                                    .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Cameraswitch,
                                    contentDescription = "Flip Camera",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (isHost && room.maxSeats > 0) {
                    Box {
                        IconButton(
                            onClick = onOpenSeatsOrRequests,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.44f))
                                .border(1.dp, HirayaGold.copy(alpha = 0.45f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.People,
                                contentDescription = "Seats & Requests",
                                tint = HirayaGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (pendingRequestsCount > 0) {
                            Surface(
                                color = HirayaCrimson,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(16.dp)
                                    .align(Alignment.TopEnd)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "$pendingRequestsCount",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                if (isHost) {
                    Surface(
                        color = Color(0xCC42152E),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, HirayaMagenta.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .height(38.dp)
                            .clickable(onClick = onOpenPk)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = "PK Battle",
                                tint = HirayaGoldLight,
                                modifier = Modifier.size(15.dp)
                            )
                            Text("PK", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        }
                    }
                } else if (!isSeatedGuest && room.maxSeats > 0) {
                    Button(
                        onClick = onJoinSeatRequest,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xCC221E32)),
                        border = BorderStroke(1.dp, HirayaVioletSoft.copy(alpha = 0.45f)),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Text("Join", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                IconButton(
                    onClick = onOpenGift,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(HirayaGold, HirayaMagenta)))
                        .testTag("live_gift_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CardGiftcard,
                        contentDescription = "Send Gift",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
