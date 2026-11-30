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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.Weekend
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.Wifi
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
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
    isFullscreen: Boolean = false,
    onToggleFullscreen: () -> Unit = {},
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
    var showSignalPopover by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0x52160738), Color(0x18160738), Color.Transparent)
                )
            )
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Row 1: Host Capsule with Yellow Bolt (Left) + WiFi / Expand / Minimize / Close (Right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.42f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .widthIn(max = 216.dp)
                    .clickable(onClick = onOpenMenu)
            ) {
                Row(
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (isHostSpeaking) 1.5.dp else 1.dp,
                                    color = if (isHostSpeaking) HirayaEmerald else Color.White.copy(alpha = 0.28f),
                                    shape = CircleShape
                                )
                        ) {
                            HirayaAvatar(
                                imageUrl = room.hostAvatar,
                                displayName = room.hostName,
                                size = 32.dp,
                                showRing = false
                            )
                        }
                        if (hostVerified) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Verified Host",
                                tint = HirayaEmerald,
                                modifier = Modifier
                                    .size(11.dp)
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
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = formatCompactLiveCount(room.heartCount + localHeartBonus),
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.9f),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                text = "·",
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.55f)
                            )
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(HirayaEmerald)
                            )
                            Text(
                                text = elapsedLabel,
                                fontSize = 10.sp,
                                fontFamily = JetBrainsMonoFamily,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1
                            )
                        }
                    }

                    // Yellow Bolt Signal Circle inside capsule
                    Surface(
                        color = Color(0xFFFACC15),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(30.dp)
                            .clickable { showSignalPopover = !showSignalPopover }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = "Network Signal",
                                tint = Color(0xFF1A0836),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = { showSignalPopover = !showSignalPopover },
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.38f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Wifi,
                        contentDescription = "Signal Quality",
                        tint = when (liveKitStatus) {
                            LiveKitStatus.CONNECTING -> HirayaGold
                            LiveKitStatus.ERROR -> HirayaCrimson
                            else -> HirayaEmerald
                        },
                        modifier = Modifier.size(16.dp)
                    )
                }

                IconButton(
                    onClick = onToggleFullscreen,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.38f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                ) {
                    Icon(
                        imageVector = if (isFullscreen) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                        contentDescription = "Toggle Stage View",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }

                IconButton(
                    onClick = onMinimize,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.38f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        .testTag("live_minimize_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Minimize Room",
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }

                IconButton(
                    onClick = onCloseOrExit,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.38f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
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

        // Row 2: Top Rank + 0/50 Stars (Left) & Viewer Avatar + Count Badge (Right)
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
                    color = Color.Black.copy(alpha = 0.42f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)),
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
                            tint = Color(0xFFF97316),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Top 1 · Rank 1 Champion",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.42f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)),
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
                            tint = Color(0xFFFACC15),
                            modifier = Modifier.size(12.dp)
                        )
                        val beans = dailyTask?.beansReceived ?: 0
                        Text(
                            text = "$beans/50",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val leadSupporter = topSupporters.firstOrNull()
                val leadViewer = viewers.firstOrNull()
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                        .clickable(onClick = onOpenRichRank)
                ) {
                    HirayaAvatar(
                        imageUrl = leadSupporter?.avatarUrl ?: leadViewer?.avatarUrl ?: room.hostAvatar,
                        displayName = leadSupporter?.displayName ?: leadViewer?.displayName ?: room.hostName,
                        size = 26.dp,
                        showRing = false
                    )
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.42f),
                    shape = CircleShape,
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .size(26.dp)
                        .clickable(onClick = onOpenViewers)
                ) {
                    Box(contentAlignment = Alignment.Center) {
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

        if (showSignalPopover) {
            Surface(
                color = Color(0xEB150B2E),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFFFACC15).copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showSignalPopover = false }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(16.dp))
                        Column {
                            Text(
                                text = "Network Signal: ${if (liveKitStatus == LiveKitStatus.CONNECTED) "Good (HD)" else liveKitStatus.name}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Latency: ${if (liveKitStatus == LiveKitStatus.CONNECTED) "38 ms" else "Local"} · Video: 30 FPS",
                                fontSize = 10.sp,
                                color = HirayaTextSecondary
                            )
                        }
                    }
                    Text("Close", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = HirayaGoldLight)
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
    hostCameraEnabled: Boolean = true,
    hostMicEnabled: Boolean = true,
    hasCameraPermission: Boolean = false,
    useFrontCamera: Boolean = true,
    filterId: String = "none",
    fillLightMode: String = "off",
    hostLevel: Int = 1,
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
        // Fixed-size full-width Multi-Guest Stage Grid supporting 4, 6, 9, and 12 total boxes
        val totalBoxes = when {
            room.maxSeats <= 3 -> 4
            room.maxSeats <= 5 -> 6
            room.maxSeats <= 8 -> 9
            else -> 12
        }
        val sofaIconSize = when (totalBoxes) {
            4 -> 28.dp
            6 -> 24.dp
            9 -> 22.dp
            else -> 18.dp
        }
        val compactHostTile = totalBoxes >= 9

        BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
            val gridHeight = (maxWidth * 0.94f).coerceAtMost(368.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gridHeight)
                    .background(Color.Black.copy(alpha = 0.16f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.16f))
            ) {
                when (totalBoxes) {
                    4 -> {
                        // 2x2 grid: Host + 3 guest slots
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            StageHostVideoTile(
                                room = room,
                                isHost = isHost,
                                isHostSpeaking = room.hostUid in activeSpeakerUids,
                                hostTrack = liveKitTracks[room.hostUid],
                                liveKitStatus = liveKitStatus,
                                hostCameraEnabled = hostCameraEnabled,
                                hostMicEnabled = hostMicEnabled,
                                hasCameraPermission = hasCameraPermission,
                                useFrontCamera = useFrontCamera,
                                filterId = filterId,
                                fillLightMode = fillLightMode,
                                hostLevel = hostLevel,
                                voiceWaveId = voiceWaveId,
                                compact = false,
                                onInitLiveKitRenderer = onInitLiveKitRenderer,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                            StageMultiGuestSeatCard(
                                room = room,
                                seatIdx = 0,
                                account = account,
                                isHost = isHost,
                                occupant = seats.firstOrNull { it.seatIndex == 0 },
                                isLocked = 0 in room.lockedSeats,
                                liveKitStatus = liveKitStatus,
                                liveKitTracks = liveKitTracks,
                                activeSpeakerUids = activeSpeakerUids,
                                voiceWaveId = voiceWaveId,
                                sofaIconSize = sofaIconSize,
                                onInitLiveKitRenderer = onInitLiveKitRenderer,
                                onToggleSeatLock = onToggleSeatLock,
                                onJoinSeat = onJoinSeat,
                                onLeaveSeat = onLeaveSeat,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            (1..2).forEach { seatIdx ->
                                StageMultiGuestSeatCard(
                                    room = room,
                                    seatIdx = seatIdx,
                                    account = account,
                                    isHost = isHost,
                                    occupant = seats.firstOrNull { it.seatIndex == seatIdx },
                                    isLocked = seatIdx in room.lockedSeats,
                                    liveKitStatus = liveKitStatus,
                                    liveKitTracks = liveKitTracks,
                                    activeSpeakerUids = activeSpeakerUids,
                                    voiceWaveId = voiceWaveId,
                                    sofaIconSize = sofaIconSize,
                                    onInitLiveKitRenderer = onInitLiveKitRenderer,
                                    onToggleSeatLock = onToggleSeatLock,
                                    onJoinSeat = onJoinSeat,
                                    onLeaveSeat = onLeaveSeat,
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                        }
                    }

                    6 -> {
                        // Exact 6-box layout from screenshot: 2x2 Hero Host + Slots 1,2 right + Slots 3,4,5 bottom
                        Row(modifier = Modifier.weight(2f).fillMaxWidth()) {
                            StageHostVideoTile(
                                room = room,
                                isHost = isHost,
                                isHostSpeaking = room.hostUid in activeSpeakerUids,
                                hostTrack = liveKitTracks[room.hostUid],
                                liveKitStatus = liveKitStatus,
                                hostCameraEnabled = hostCameraEnabled,
                                hostMicEnabled = hostMicEnabled,
                                hasCameraPermission = hasCameraPermission,
                                useFrontCamera = useFrontCamera,
                                filterId = filterId,
                                fillLightMode = fillLightMode,
                                hostLevel = hostLevel,
                                voiceWaveId = voiceWaveId,
                                compact = false,
                                onInitLiveKitRenderer = onInitLiveKitRenderer,
                                modifier = Modifier.weight(2f).fillMaxHeight()
                            )
                            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                (0..1).forEach { seatIdx ->
                                    StageMultiGuestSeatCard(
                                        room = room,
                                        seatIdx = seatIdx,
                                        account = account,
                                        isHost = isHost,
                                        occupant = seats.firstOrNull { it.seatIndex == seatIdx },
                                        isLocked = seatIdx in room.lockedSeats,
                                        liveKitStatus = liveKitStatus,
                                        liveKitTracks = liveKitTracks,
                                        activeSpeakerUids = activeSpeakerUids,
                                        voiceWaveId = voiceWaveId,
                                        sofaIconSize = sofaIconSize,
                                        onInitLiveKitRenderer = onInitLiveKitRenderer,
                                        onToggleSeatLock = onToggleSeatLock,
                                        onJoinSeat = onJoinSeat,
                                        onLeaveSeat = onLeaveSeat,
                                        modifier = Modifier.weight(1f).fillMaxWidth()
                                    )
                                }
                            }
                        }
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            (2..4).forEach { seatIdx ->
                                StageMultiGuestSeatCard(
                                    room = room,
                                    seatIdx = seatIdx,
                                    account = account,
                                    isHost = isHost,
                                    occupant = seats.firstOrNull { it.seatIndex == seatIdx },
                                    isLocked = seatIdx in room.lockedSeats,
                                    liveKitStatus = liveKitStatus,
                                    liveKitTracks = liveKitTracks,
                                    activeSpeakerUids = activeSpeakerUids,
                                    voiceWaveId = voiceWaveId,
                                    sofaIconSize = sofaIconSize,
                                    onInitLiveKitRenderer = onInitLiveKitRenderer,
                                    onToggleSeatLock = onToggleSeatLock,
                                    onJoinSeat = onJoinSeat,
                                    onLeaveSeat = onLeaveSeat,
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                        }
                    }

                    else -> {
                        // 9 boxes (3x3) or 12 boxes (4x3), fitting identically inside the fixed stage grid
                        val cols = if (totalBoxes == 9) 3 else 4
                        val rows = 3
                        for (r in 0 until rows) {
                            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                for (c in 0 until cols) {
                                    val tileIdx = r * cols + c
                                    if (tileIdx == 0) {
                                        StageHostVideoTile(
                                            room = room,
                                            isHost = isHost,
                                            isHostSpeaking = room.hostUid in activeSpeakerUids,
                                            hostTrack = liveKitTracks[room.hostUid],
                                            liveKitStatus = liveKitStatus,
                                            hostCameraEnabled = hostCameraEnabled,
                                            hostMicEnabled = hostMicEnabled,
                                            hasCameraPermission = hasCameraPermission,
                                            useFrontCamera = useFrontCamera,
                                            filterId = filterId,
                                            fillLightMode = fillLightMode,
                                            hostLevel = hostLevel,
                                            voiceWaveId = voiceWaveId,
                                            compact = compactHostTile,
                                            onInitLiveKitRenderer = onInitLiveKitRenderer,
                                            modifier = Modifier.weight(1f).fillMaxHeight()
                                        )
                                    } else {
                                        val seatIdx = tileIdx - 1
                                        StageMultiGuestSeatCard(
                                            room = room,
                                            seatIdx = seatIdx,
                                            account = account,
                                            isHost = isHost,
                                            occupant = seats.firstOrNull { it.seatIndex == seatIdx },
                                            isLocked = seatIdx in room.lockedSeats,
                                            liveKitStatus = liveKitStatus,
                                            liveKitTracks = liveKitTracks,
                                            activeSpeakerUids = activeSpeakerUids,
                                            voiceWaveId = voiceWaveId,
                                            sofaIconSize = sofaIconSize,
                                            onInitLiveKitRenderer = onInitLiveKitRenderer,
                                            onToggleSeatLock = onToggleSeatLock,
                                            onJoinSeat = onJoinSeat,
                                            onLeaveSeat = onLeaveSeat,
                                            modifier = Modifier.weight(1f).fillMaxHeight()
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

@Composable
private fun StageHostVideoTile(
    room: LiveRoom,
    isHost: Boolean,
    isHostSpeaking: Boolean,
    hostTrack: VideoTrack?,
    liveKitStatus: LiveKitStatus,
    hostCameraEnabled: Boolean,
    hostMicEnabled: Boolean,
    hasCameraPermission: Boolean,
    useFrontCamera: Boolean,
    filterId: String,
    fillLightMode: String,
    hostLevel: Int,
    voiceWaveId: String,
    compact: Boolean,
    onInitLiveKitRenderer: (TextureViewRenderer) -> Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.Black.copy(alpha = 0.42f),
        border = BorderStroke(
            width = if (isHostSpeaking) 1.5.dp else 0.5.dp,
            color = if (isHostSpeaking) HirayaEmerald else Color.White.copy(alpha = 0.16f)
        ),
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (hostTrack != null && liveKitStatus == LiveKitStatus.CONNECTED) {
                LiveKitVideoRendererView(
                    track = hostTrack,
                    onInitRenderer = onInitLiveKitRenderer,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (isHost && hostCameraEnabled && hasCameraPermission) {
                LiveCameraPreviewSurface(
                    useFrontCamera = useFrontCamera,
                    cameraEnabled = true,
                    hasCameraPermission = true,
                    filterId = filterId,
                    fillLightMode = fillLightMode,
                    effectId = "none",
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    MicWaveAvatarRing(
                        voiceWaveId = voiceWaveId,
                        isSpeaking = isHostSpeaking,
                        size = if (compact) 46.dp else 64.dp
                    ) {
                        HirayaAvatar(
                            imageUrl = room.hostAvatar,
                            displayName = room.hostName,
                            size = if (compact) 42.dp else 58.dp,
                            showRing = false
                        )
                    }
                }
            }

            // Top-left Coin/Diamonds pill & Top-right Lv. badge
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = if (compact) 4.dp else 7.dp, vertical = if (compact) 4.dp else 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.54f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = if (compact) 5.dp else 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = null,
                            tint = Color(0xFFFACC15),
                            modifier = Modifier.size(if (compact) 10.dp else 12.dp)
                        )
                        Text(
                            text = formatCompactLiveCount(room.diamondScore),
                            fontSize = if (compact) 8.5.sp else 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.54f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "Lv.$hostLevel",
                        fontSize = if (compact) 8.5.sp else 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = if (compact) 5.dp else 7.dp, vertical = 2.dp)
                    )
                }
            }

            // Bottom Host pill + display name + mic indicator
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f)))
                    )
                    .padding(horizontal = if (compact) 4.dp else 7.dp, vertical = if (compact) 4.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        color = Color(0xFF14B8A6),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "Host",
                            fontSize = if (compact) 8.sp else 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = if (compact) 5.dp else 7.dp, vertical = 1.5.dp)
                        )
                    }
                    Text(
                        text = room.hostName,
                        fontSize = if (compact) 9.5.sp else 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (hostMicEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                    contentDescription = null,
                    tint = if (hostMicEnabled) HirayaEmerald else HirayaCrimson,
                    modifier = Modifier.size(if (compact) 11.dp else 13.dp)
                )
            }
        }
    }
}

@Composable
private fun StageMultiGuestSeatCard(
    room: LiveRoom,
    seatIdx: Int,
    account: UserAccount,
    isHost: Boolean,
    occupant: LiveRoomSeat?,
    isLocked: Boolean,
    liveKitStatus: LiveKitStatus,
    liveKitTracks: Map<String, VideoTrack>,
    activeSpeakerUids: Set<String>,
    voiceWaveId: String,
    sofaIconSize: Dp,
    onInitLiveKitRenderer: (TextureViewRenderer) -> Boolean,
    onToggleSeatLock: (LiveRoom, Int) -> Unit,
    onJoinSeat: (LiveRoom, Int, Boolean) -> Unit,
    onLeaveSeat: (String, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isSpeaking = occupant != null && occupant.uid in activeSpeakerUids
    val guestTrack = occupant?.uid?.let { liveKitTracks[it] }
    Surface(
        modifier = modifier.clickable {
            when {
                isHost -> onToggleSeatLock(room, seatIdx)
                occupant?.uid == account.uid -> onLeaveSeat(room.id, seatIdx)
                occupant == null && !isLocked -> onJoinSeat(room, seatIdx, true)
            }
        },
        color = Color.Black.copy(alpha = 0.20f),
        shape = RoundedCornerShape(0.dp),
        border = BorderStroke(
            width = if (isSpeaking) 1.5.dp else 0.5.dp,
            color = when {
                isSpeaking -> HirayaEmerald
                occupant != null -> HirayaVioletSoft.copy(alpha = 0.65f)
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
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = 5.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = occupant.displayName,
                        fontSize = 9.5.sp,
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
            Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                Text(
                    text = "${seatIdx + 1}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.align(Alignment.TopStart)
                )
                if (occupant == null) {
                    Icon(
                        imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Outlined.Lock,
                        contentDescription = if (isLocked) "Locked seat" else "Toggle seat lock",
                        tint = if (isLocked) Color(0xFFFDA4AF) else Color.White.copy(alpha = 0.42f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(12.dp)
                    )
                }
                if (occupant != null) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        MicWaveAvatarRing(
                            voiceWaveId = voiceWaveId,
                            isSpeaking = isSpeaking,
                            size = 38.dp
                        ) {
                            HirayaAvatar(
                                imageUrl = occupant.avatarUrl,
                                displayName = occupant.displayName,
                                size = 34.dp,
                                showRing = false
                            )
                        }
                        Text(
                            text = occupant.displayName.substringBefore(" "),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Icon(
                        imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Outlined.Weekend,
                        contentDescription = if (isLocked) "Seat Locked" else "Open Seat ${seatIdx + 1}",
                        tint = if (isLocked) Color(0xFFFDA4AF) else Color.White.copy(alpha = 0.92f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(sofaIconSize)
                    )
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
                        "gift" -> Color(0x88471A49)
                        else -> Color.Black.copy(alpha = 0.22f)
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = if (msg.type == "gift") BorderStroke(0.75.dp, HirayaGold.copy(alpha = 0.45f)) else null
                ) {
                    FlowRow(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (isMsgHost) {
                            ChatInlineBadge("\uD83D\uDC51 Host", Color(0xFF14B8A6), Color.White)
                        } else if (isMsgAdmin) {
                            ChatInlineBadge("Admin", HirayaViolet, Color.White)
                        }
                        if (rank != null) {
                            val rankBg = when (rank) {
                                1 -> Color(0xFFFACC15)
                                2 -> Color(0xFF93C5FD)
                                else -> Color(0xFFFDBA74)
                            }
                            ChatInlineBadge("\uD83C\uDFC6 #${rank} Wk", rankBg, Color(0xFF1A0836))
                        }
                        ChatInlineBadge("\uD83D\uDC8E $level", Color(0xFF3B82F6).copy(alpha = 0.78f), Color.White)
                        if (vip > 0) {
                            ChatInlineBadge("VIP $vip", HirayaGold, Color(0xFF1A0836))
                        }
                        if (!familyTag.isNullOrBlank()) {
                            ChatInlineBadge(familyTag.take(10), Color(0xFF7C3AED), Color.White)
                        }
                        Text(
                            text = "${msg.senderName} :",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (msg.type == "gift") HirayaGoldLight else Color.White.copy(alpha = 0.94f)
                        )
                        Text(
                            text = "${msg.giftIcon} ${msg.text}".trim(),
                            fontSize = 11.5.sp,
                            fontWeight = if (msg.type == "gift") FontWeight.SemiBold else FontWeight.Medium,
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
    modifier: Modifier = Modifier,
    showEventCard: Boolean = true
) {
    val activeEvents = remember(events, showEventCard) {
        if (!showEventCard) emptyList()
        else events.filter { it.active }.ifEmpty { events }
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
    val currentEvent = if (showEventCard) activeEvents.getOrNull(slideIndex) else null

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

        if (currentEvent != null) {
            Spacer(Modifier.height(6.dp))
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
        // Collapsed Say Hi... + Smiley + Menu + Sofa + PK + Gift matching Livestreamer POV
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.42f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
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
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1
                    )
                }
            }

            IconButton(
                onClick = onOpenStickers,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.42f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Outlined.SentimentSatisfied,
                    contentDescription = "Open Stickers",
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onOpenMenu,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.42f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = "Open live menu",
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(20.dp)
                )
            }

            if (room.maxSeats > 0) {
                Box {
                    IconButton(
                        onClick = {
                            if (isHost) onOpenSeatsOrRequests()
                            else if (!isSeatedGuest) onJoinSeatRequest()
                            else onOpenSeatsOrRequests()
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.42f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                            .testTag("live_seats_sofa_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Weekend,
                            contentDescription = "Seat Boxes & Requests",
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    if (isHost && pendingRequestsCount > 0) {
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
                    color = Color.Black.copy(alpha = 0.42f),
                    shape = CircleShape,
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .size(40.dp)
                        .clickable(onClick = onOpenPk)
                        .testTag("live_pk_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "PK",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontStyle = FontStyle.Italic,
                            color = Color.White
                        )
                    }
                }
            }

            IconButton(
                onClick = onOpenGift,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFC084FC), Color(0xFF9333EA), HirayaMagenta)
                        )
                    )
                    .testTag("live_gift_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.CardGiftcard,
                    contentDescription = "Send Gift",
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}
