package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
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
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material.icons.rounded.WorkspacePremium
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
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
import com.example.core.NetworkKind
import com.example.core.NetworkSignalInfo
import com.example.core.TimeUtils
import com.example.core.rememberNetworkSignalInfo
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
import kotlin.math.cos
import kotlin.math.sin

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

internal data class LiveDailyTaskMetrics(
    val beansReceived: Int,
    val uniqueGivers: Int,
    val seatedGuests: Int,
    val starLevel: Int
)

internal fun computeLiveDailyTaskMetrics(
    room: LiveRoom,
    dailyTask: RoomDailyTaskDoc?,
    giftTransactions: List<GiftTransaction>,
    seatedGuestCount: Int
): LiveDailyTaskMetrics {
    val startMs = TimeUtils.getDailyMissionStartMs()
    val roomGiftTxsToday = giftTransactions.filter { tx ->
        tx.roomId == room.id && TimeUtils.parseIsoMillis(tx.createdAtIso) >= startMs
    }
    val txsBeans = roomGiftTxsToday.sumOf { if (it.creatorShare > 0) it.creatorShare else it.diamondCost }
    val txsGivers = roomGiftTxsToday
        .mapNotNull { it.senderUid.takeIf { uid -> uid.isNotBlank() } }
        .distinct()
        .size

    val beans = maxOf(dailyTask?.beansReceived ?: 0, txsBeans)
    val givers = maxOf(dailyTask?.uniqueGiversCount ?: 0, txsGivers)
    val guests = maxOf(dailyTask?.uniqueGuestsCount ?: 0, seatedGuestCount)

    val completedCount = (if (beans >= 50) 1 else 0) +
        (if (givers >= 3) 1 else 0) +
        (if (guests >= 20) 1 else 0)
    val level = when {
        completedCount >= 3 -> 5
        completedCount == 2 -> 4
        completedCount == 1 -> 2
        else -> 1
    }.coerceIn(1, 5)

    return LiveDailyTaskMetrics(
        beansReceived = beans,
        uniqueGivers = givers,
        seatedGuests = guests,
        starLevel = level
    )
}

@Composable
internal fun CompactLiveHostHeader(
    room: LiveRoom,
    isHost: Boolean,
    isFollowingHost: Boolean = false,
    isHostSpeaking: Boolean,
    hostVerified: Boolean,
    hostBigoId: String = "",
    viewers: List<LiveRoomViewer>,
    seatedGuestCount: Int = 0,
    giftTransactions: List<GiftTransaction> = emptyList(),
    topSupporters: List<TopRoomSupporter>,
    dailyTask: RoomDailyTaskDoc?,
    localHeartBonus: Int = 0,
    heartTapProgress: Float = 0f,
    liveKitStatus: LiveKitStatus,
    isFullscreen: Boolean = false,
    onToggleFullscreen: () -> Unit = {},
    onToggleSignalPopover: () -> Unit = {},
    onToggleFollowHost: () -> Unit = {},
    onOpenMenu: () -> Unit,
    onOpenRanking: (LiveRankTab) -> Unit,
    onOpenRichRank: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenTasksTab: (Int) -> Unit = { onOpenTasks() },
    onOpenViewers: () -> Unit,
    onMinimize: () -> Unit,
    onCloseOrExit: () -> Unit
) {
    val signalInfo = rememberNetworkSignalInfo()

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
        // Row 1: Host Capsule + Cyan Follow "+" Icon (when unfollowed) + WiFi / PIP Minimize / Close
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val resolvedHostId = hostBigoId.ifBlank { room.hostBigoId }.ifBlank { room.hostUid.take(8) }
            var showHostId by remember(room.id) { mutableStateOf(false) }
            LaunchedEffect(room.id) {
                while (true) {
                    delay(7000L)
                    showHostId = !showHostId
                }
            }
            val animatedHeartTapProgress by animateFloatAsState(
                targetValue = heartTapProgress.coerceIn(0f, 1f),
                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                label = "tap_heart_progress"
            )
            val showFollowPlus = !isHost && !isFollowingHost
            val capsuleWidth by animateDpAsState(
                targetValue = if (showFollowPlus) 202.dp else 172.dp,
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                label = "host_capsule_width"
            )

            Surface(
                color = Color.Black.copy(alpha = 0.44f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .width(capsuleWidth)
                    .clickable(onClick = onOpenMenu)
            ) {
                Row(
                    modifier = Modifier.padding(start = 4.dp, end = if (showFollowPlus) 4.dp else 10.dp, top = 3.dp, bottom = 3.dp),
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

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = room.title.ifBlank { room.hostName },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clipToBounds(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            AnimatedContent(
                                targetState = showHostId,
                                transitionSpec = {
                                    (slideInVertically(
                                        animationSpec = tween(420, easing = FastOutSlowInEasing)
                                    ) { height -> -height } + fadeIn(tween(260)))
                                        .togetherWith(
                                            slideOutVertically(
                                                animationSpec = tween(420, easing = FastOutSlowInEasing)
                                            ) { height -> height } + fadeOut(tween(220))
                                        ) using SizeTransform(clip = true)
                                },
                                label = "host_beans_id_slide"
                            ) { showingId ->
                                if (!showingId) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        BeansMiniIcon(modifier = Modifier.size(10.dp))
                                        Text(
                                            text = formatCompactLiveCount(room.diamondScore),
                                            fontSize = 10.sp,
                                            color = HirayaGoldLight,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "ID:$resolvedHostId",
                                        fontSize = 9.5.sp,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = Color.White.copy(alpha = 0.92f),
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .testTag("live_tap_heart_progress")
                        ) {
                            if (animatedHeartTapProgress > 0.005f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White.copy(alpha = 0.16f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(animatedHeartTapProgress)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(HirayaPkPink, HirayaMagenta, HirayaGold)
                                                )
                                            )
                                    )
                                }
                            }
                        }
                    }

                    // Cyan "+" Follow Circle when viewer hasn't followed host yet
                    AnimatedVisibility(
                        visible = showFollowPlus,
                        enter = fadeIn(tween(200)) + expandHorizontally(tween(220)),
                        exit = fadeOut(tween(180)) + shrinkHorizontally(tween(220))
                    ) {
                        Surface(
                            color = HirayaLiveCtaCyan,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(28.dp)
                                .clickable(onClick = onToggleFollowHost)
                                .testTag("live_follow_host_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Follow Host",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onToggleSignalPopover,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("live_signal_button")
                ) {
                    AnimatedSignalBarsIcon(
                        signalInfo = signalInfo,
                        liveKitStatus = liveKitStatus,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onMinimize,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("live_minimize_button")
                ) {
                    MinimizeStagePipIcon(modifier = Modifier.size(18.dp))
                }

                IconButton(
                    onClick = onCloseOrExit,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("live_exit_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = if (isHost) "End Room" else "Leave Room",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Row 2: Static House Regional Room Pill + Animated Showdown / Heat / Daily Task Pill (Left) & Top 3 Avatars + Viewer Count (Right)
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
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.42f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .clickable { onOpenRanking(LiveRankTab.ROOM) }
                        .testTag("live_rank_ticker_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HeaderHouseRankIcon(modifier = Modifier.size(12.dp))
                        Text(
                            text = "Regional Room",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 86.dp)
                        )
                    }
                }

                // Pill 2: Showdown / Real-time Heat / Daily Tasks (30/50 beans, 1/3 givers, 14/20 guests)
                val showdownTitle = room.activeEventTitle.ifBlank { "Micro Seat Showdown" }
                val taskMetrics = remember(room.id, dailyTask, giftTransactions, seatedGuestCount) {
                    computeLiveDailyTaskMetrics(
                        room = room,
                        dailyTask = dailyTask,
                        giftTransactions = giftTransactions,
                        seatedGuestCount = seatedGuestCount
                    )
                }
                val taskSlides = remember(showdownTitle, room.heatScore, taskMetrics) {
                    listOf(
                        showdownTitle,
                        formatCompactLiveCount(room.heatScore),
                        "${taskMetrics.beansReceived}/50",
                        "${taskMetrics.uniqueGivers}/3",
                        "${taskMetrics.seatedGuests}/20"
                    )
                }
                var taskSlideIdx by remember(room.id) { mutableIntStateOf(0) }
                LaunchedEffect(room.id) {
                    while (true) {
                        delay(if (taskSlideIdx == 0) 5500L else 3200L)
                        taskSlideIdx = (taskSlideIdx + 1) % taskSlides.size
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.42f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .clickable {
                            val targetTab = when (taskSlideIdx) {
                                0 -> 0 // Showdown
                                1 -> 2 // Real-time Heat List
                                else -> 1 // Daily Task
                            }
                            onOpenTasksTab(targetTab)
                        }
                        .testTag("live_tasks_ticker_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AnimatedContent(
                            targetState = taskSlideIdx,
                            transitionSpec = {
                                (slideInVertically(
                                    animationSpec = tween(320, easing = FastOutSlowInEasing)
                                ) { height -> -height } + fadeIn(tween(220)))
                                    .togetherWith(
                                        slideOutVertically(
                                            animationSpec = tween(320, easing = FastOutSlowInEasing)
                                        ) { height -> height } + fadeOut(tween(180))
                                    )
                            },
                            label = "showdown_task_icon_swap"
                        ) { idx ->
                            when (idx) {
                                0 -> HeaderShowdownTrophyIcon(modifier = Modifier.size(12.dp))
                                1 -> HeaderHeatFlameIcon(modifier = Modifier.size(13.dp))
                                2 -> Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    HeaderStarLevelBadge(
                                        level = taskMetrics.starLevel,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    BeansMiniIcon(modifier = Modifier.size(11.dp))
                                }
                                3 -> Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    HeaderStarLevelBadge(
                                        level = taskMetrics.starLevel,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    HeaderGiftMiniIcon(modifier = Modifier.size(12.dp))
                                }
                                else -> Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    HeaderStarLevelBadge(
                                        level = taskMetrics.starLevel,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    SofaSeatIcon(
                                        tint = Color(0xFFFDE68A),
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .widthIn(min = 38.dp, max = 72.dp)
                                .clipToBounds(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            AnimatedContent(
                                targetState = taskSlideIdx,
                                transitionSpec = {
                                    (slideInVertically(
                                        animationSpec = tween(320, easing = FastOutSlowInEasing)
                                    ) { height -> -height } + fadeIn(tween(220)))
                                        .togetherWith(
                                            slideOutVertically(
                                                animationSpec = tween(320, easing = FastOutSlowInEasing)
                                            ) { height -> height } + fadeOut(tween(180))
                                        ) using SizeTransform(clip = true)
                                },
                                label = "showdown_task_text_swap"
                            ) { idx ->
                                val label = taskSlides.getOrElse(idx) { showdownTitle }
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = if (idx == 0) {
                                        Modifier.basicMarquee(
                                            iterations = Int.MAX_VALUE,
                                            velocity = 26.dp
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Right Side: Overlapping Top-3 Supporter Avatars (Gold/Silver/Bronze rings) + Viewer Count Pill
            val topAvatarSlots = remember(topSupporters, viewers, room.hostUid, room.hostAvatar, room.hostName) {
                val list = mutableListOf<Pair<String, String>>()
                topSupporters.take(3).forEach { s ->
                    list.add(s.avatarUrl to s.displayName)
                }
                if (list.size < 3) {
                    viewers
                        .filter { v -> v.uid != room.hostUid && list.none { it.second == v.displayName } }
                        .take(3 - list.size)
                        .forEach { v -> list.add(v.avatarUrl to v.displayName) }
                }
                if (list.isEmpty()) {
                    list.add(room.hostAvatar to room.hostName)
                }
                list.take(3)
            }
            val medalRingColors = remember {
                listOf(Color(0xFFFACC15), Color(0xFFCBD5E1), Color(0xFFD97706))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((-5).dp),
                    modifier = Modifier.clickable(onClick = onOpenRichRank)
                ) {
                    topAvatarSlots.forEachIndexed { idx, (avatarUrl, displayName) ->
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF140A29))
                                .border(1.3.dp, medalRingColors.getOrElse(idx) { Color.White }, CircleShape)
                        ) {
                            HirayaAvatar(
                                imageUrl = avatarUrl,
                                displayName = displayName,
                                size = 24.dp,
                                showRing = false
                            )
                        }
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.42f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .height(24.dp)
                        .widthIn(min = 30.dp)
                        .clickable(onClick = onOpenViewers)
                        .testTag("live_viewer_count_pill")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = formatCompactLiveCount(viewers.size.coerceAtLeast(1)),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderHouseRankIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val house = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            lineTo(w * 0.94f, h * 0.48f)
            lineTo(w * 0.82f, h * 0.48f)
            lineTo(w * 0.82f, h * 0.92f)
            lineTo(w * 0.18f, h * 0.92f)
            lineTo(w * 0.18f, h * 0.48f)
            lineTo(w * 0.06f, h * 0.48f)
            close()
        }
        drawPath(
            path = house,
            brush = Brush.verticalGradient(listOf(Color(0xFFFEF08A), Color(0xFFF59E0B)))
        )
        drawRoundRect(
            color = Color(0xFF78350F),
            topLeft = Offset(w * 0.40f, h * 0.56f),
            size = Size(w * 0.20f, h * 0.36f),
            cornerRadius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx())
        )
    }
}

@Composable
internal fun HeaderHeatFlameIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val outer = Path().apply {
            moveTo(w * 0.52f, h * 0.06f)
            cubicTo(w * 0.78f, h * 0.28f, w * 0.92f, h * 0.48f, w * 0.84f, h * 0.74f)
            cubicTo(w * 0.76f, h * 0.92f, w * 0.24f, h * 0.94f, w * 0.16f, h * 0.72f)
            cubicTo(w * 0.10f, h * 0.52f, w * 0.28f, h * 0.36f, w * 0.36f, h * 0.26f)
            cubicTo(w * 0.38f, h * 0.38f, w * 0.46f, h * 0.22f, w * 0.52f, h * 0.06f)
            close()
        }
        drawPath(
            path = outer,
            brush = Brush.verticalGradient(listOf(Color(0xFFFB923C), Color(0xFFEA580C), Color(0xFFDC2626)))
        )
        val inner = Path().apply {
            moveTo(w * 0.52f, h * 0.42f)
            cubicTo(w * 0.68f, h * 0.56f, w * 0.70f, h * 0.78f, w * 0.50f, h * 0.84f)
            cubicTo(w * 0.30f, h * 0.78f, w * 0.34f, h * 0.56f, w * 0.52f, h * 0.42f)
            close()
        }
        drawPath(
            path = inner,
            brush = Brush.verticalGradient(listOf(Color(0xFFFEF08A), Color(0xFFF59E0B)))
        )
    }
}

@Composable
internal fun HeaderStarLevelBadge(
    level: Int,
    unlocked: Boolean = true,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val outer = size.minDimension * 0.50f
            val inner = size.minDimension * 0.27f
            val star = Path().apply {
                for (i in 0 until 10) {
                    val angle = Math.toRadians(-90.0 + i * 36.0)
                    val rad = if (i % 2 == 0) outer else inner
                    val px = cx + (rad * cos(angle)).toFloat()
                    val py = cy + (rad * sin(angle)).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(
                path = star,
                brush = Brush.verticalGradient(
                    if (unlocked) {
                        listOf(Color(0xFFFEF08A), Color(0xFFFACC15), Color(0xFFD97706))
                    } else {
                        listOf(Color(0xFFFED7AA), Color(0xFFFDBA74))
                    }
                )
            )
            drawPath(
                path = star,
                color = if (unlocked) Color(0xFFB45309).copy(alpha = 0.45f) else Color(0xFFC2410C).copy(alpha = 0.25f),
                style = Stroke(width = 0.8.dp.toPx(), join = StrokeJoin.Round)
            )
        }
        Text(
            text = level.toString(),
            fontSize = 7.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (unlocked) Color(0xFF78350F) else Color(0xFF9A3412),
            lineHeight = 8.sp
        )
    }
}

@Composable
private fun HeaderGiftMiniIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Box base
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFB923C), Color(0xFFEA580C))),
            topLeft = Offset(w * 0.14f, h * 0.36f),
            size = Size(w * 0.72f, h * 0.56f),
            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
        )
        // Lid
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFEF08A), Color(0xFFF59E0B))),
            topLeft = Offset(w * 0.08f, h * 0.22f),
            size = Size(w * 0.84f, h * 0.18f),
            cornerRadius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx())
        )
        // Center ribbon
        drawRect(
            color = Color(0xFFFEF08A),
            topLeft = Offset(w * 0.44f, h * 0.22f),
            size = Size(w * 0.12f, h * 0.70f)
        )
    }
}

@Composable
private fun HeaderShowdownTrophyIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cup = Path().apply {
            moveTo(w * 0.20f, h * 0.16f)
            lineTo(w * 0.80f, h * 0.16f)
            lineTo(w * 0.72f, h * 0.54f)
            lineTo(w * 0.56f, h * 0.64f)
            lineTo(w * 0.56f, h * 0.78f)
            lineTo(w * 0.72f, h * 0.86f)
            lineTo(w * 0.28f, h * 0.86f)
            lineTo(w * 0.44f, h * 0.78f)
            lineTo(w * 0.44f, h * 0.64f)
            lineTo(w * 0.28f, h * 0.54f)
            close()
        }
        drawPath(
            path = cup,
            brush = Brush.verticalGradient(listOf(Color(0xFFFEF08A), Color(0xFFF97316)))
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = w * 0.10f,
            center = Offset(w * 0.50f, h * 0.34f)
        )
    }
}

@Composable
private fun MinimizeStagePipIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = 1.6.dp.toPx()
        // Outer screen frame
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.12f, h * 0.14f),
            size = Size(w * 0.76f, h * 0.72f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(width = strokeW)
        )
        // Small inner PIP box bottom-right
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.52f, h * 0.52f),
            size = Size(w * 0.28f, h * 0.24f),
            cornerRadius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx())
        )
        // Diagonal arrow pointing toward bottom-right PIP
        drawLine(
            color = Color.White,
            start = Offset(w * 0.28f, h * 0.30f),
            end = Offset(w * 0.48f, h * 0.48f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        val arrowHead = Path().apply {
            moveTo(w * 0.48f, h * 0.34f)
            lineTo(w * 0.48f, h * 0.48f)
            lineTo(w * 0.34f, h * 0.48f)
        }
        drawPath(
            path = arrowHead,
            color = Color.White,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
internal fun LiveSignalStatusOverlayCard(
    signalInfo: NetworkSignalInfo,
    liveKitStatus: LiveKitStatus,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val signalAccent = when {
        signalInfo.kind == NetworkKind.OFFLINE || signalInfo.bars <= 1 || liveKitStatus == LiveKitStatus.ERROR -> HirayaCrimson
        signalInfo.bars == 2 || liveKitStatus == LiveKitStatus.CONNECTING -> HirayaGold
        else -> HirayaEmerald
    }
    val networkIcon = when (signalInfo.kind) {
        NetworkKind.WIFI -> Icons.Rounded.Wifi
        NetworkKind.OFFLINE -> Icons.Rounded.WifiOff
        else -> Icons.Rounded.SignalCellularAlt
    }
    Surface(
        color = Color(0xF0150B2E),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, signalAccent.copy(alpha = 0.72f)),
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onDismiss)
            .testTag("live_signal_overlay_card")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = networkIcon,
                    contentDescription = signalInfo.networkLabel,
                    tint = signalAccent,
                    modifier = Modifier.size(18.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Network: ${signalInfo.networkLabel} · Signal: ${signalInfo.statusLabel}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "${signalInfo.detailLabel} · Stream: ${
                            when (liveKitStatus) {
                                LiveKitStatus.CONNECTED -> "HD Connected"
                                LiveKitStatus.CONNECTING -> "Connecting"
                                LiveKitStatus.ERROR -> "Reconnecting"
                                LiveKitStatus.FALLBACK_LOCAL -> "Local Stage"
                                LiveKitStatus.IDLE -> "Standby"
                            }
                        }",
                        fontSize = 10.sp,
                        color = HirayaTextSecondary
                    )
                }
            }
            Text("Close", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = HirayaGoldLight)
        }
    }
}

@Composable
private fun AnimatedSignalBarsIcon(
    signalInfo: NetworkSignalInfo,
    liveKitStatus: LiveKitStatus,
    modifier: Modifier = Modifier
) {
    val activeBars = if (signalInfo.kind == NetworkKind.OFFLINE) 0 else signalInfo.bars.coerceIn(1, 4)
    val baseColor = when {
        activeBars <= 1 || liveKitStatus == LiveKitStatus.ERROR -> HirayaCrimson
        activeBars == 2 || liveKitStatus == LiveKitStatus.CONNECTING -> HirayaGold
        else -> HirayaEmerald
    }
    val waveTransition = rememberInfiniteTransition(label = "wifi_signal_wave")
    val wavePhase by waveTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wifi_wave_phase"
    )
    val arcScales = (1..4).map { level ->
        val isActive = level <= activeBars
        val targetScale = if (isActive) 1f else 0.78f
        animateFloatAsState(
            targetValue = targetScale,
            animationSpec = tween(durationMillis = 320),
            label = "wifi_arc_scale_$level"
        ).value
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val origin = Offset(w * 0.5f, h * 0.80f)
        val strokeW = (w * 0.105f).coerceAtLeast(1.5.dp.toPx())

        // Level 1: Center Wi-Fi dot
        val dotPhase = (1f - kotlin.math.abs(wavePhase - 0.12f) * 3.2f).coerceIn(0f, 1f)
        val dotActive = activeBars >= 1
        drawCircle(
            color = if (dotActive) baseColor.copy(alpha = 0.82f + 0.18f * dotPhase) else Color.White.copy(alpha = 0.30f),
            radius = strokeW * (if (dotActive) (0.85f + 0.22f * dotPhase) else 0.78f),
            center = origin
        )

        // Levels 2..4: 3 Concentric animated Wi-Fi arcs moving smoothly with signal
        val arcRadii = listOf(w * 0.24f, w * 0.42f, w * 0.60f)
        arcRadii.forEachIndexed { idx, baseRadius ->
            val level = idx + 2
            val isActive = level <= activeBars
            val centerWave = 0.28f + idx * 0.24f
            val dist = kotlin.math.abs(wavePhase - centerWave)
            val ripple = (1f - dist * 3.0f).coerceIn(0f, 1f)

            val dynamicRadius = baseRadius * arcScales[level - 1] +
                if (isActive) (ripple * 1.15.dp.toPx()) else 0f
            val dynamicSweep = if (isActive) 88f + ripple * 6f else 84f
            val dynamicStart = -90f - dynamicSweep / 2f
            val arcAlpha = when {
                !isActive -> 0.24f
                liveKitStatus == LiveKitStatus.CONNECTING -> 0.35f + 0.65f * ripple
                else -> 0.68f + 0.32f * ripple
            }

            drawArc(
                color = if (isActive) baseColor.copy(alpha = arcAlpha) else Color.White.copy(alpha = arcAlpha),
                startAngle = dynamicStart,
                sweepAngle = dynamicSweep,
                useCenter = false,
                topLeft = Offset(origin.x - dynamicRadius, origin.y - dynamicRadius),
                size = Size(dynamicRadius * 2f, dynamicRadius * 2f),
                style = Stroke(
                    width = strokeW * if (isActive && ripple > 0.35f) 1.16f else 1f,
                    cap = StrokeCap.Round
                )
            )
        }

        if (signalInfo.kind == NetworkKind.OFFLINE) {
            drawLine(
                color = HirayaCrimson,
                start = Offset(w * 0.18f, h * 0.84f),
                end = Offset(w * 0.82f, h * 0.18f),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
internal fun StageMultiGuestGrid(
    room: LiveRoom,
    account: UserAccount,
    isHost: Boolean,
    seats: List<LiveRoomSeat>,
    giftTransactions: List<GiftTransaction> = emptyList(),
    liveKitStatus: LiveKitStatus,
    liveKitTracks: Map<String, VideoTrack>,
    activeSpeakerUids: Set<String>,
    hostCameraEnabled: Boolean = true,
    hostMicEnabled: Boolean = true,
    localCameraEnabled: Boolean = true,
    hasCameraPermission: Boolean = false,
    useFrontCamera: Boolean = true,
    filterId: String = "none",
    fillLightMode: String = "off",
    hostLevel: Int = 1,
    onInitLiveKitRenderer: (TextureViewRenderer) -> Boolean,
    onToggleSeatLock: (LiveRoom, Int) -> Unit,
    onJoinSeat: (LiveRoom, Int, Boolean) -> Unit,
    onLeaveSeat: (String, Int) -> Unit,
    onTapOwnSeat: (LiveRoomSeat) -> Unit = { onLeaveSeat(room.id, it.seatIndex) },
    onTapGuestForGift: (LiveRoomSeat) -> Unit = {},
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
                                val guestBeans = rememberSeatSessionBeans(
                                    roomId = room.id,
                                    occupant = occupant,
                                    giftTransactions = giftTransactions
                                )
                                Box(modifier = Modifier.width(72.dp)) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                when {
                                                    occupant?.uid == account.uid -> onTapOwnSeat(occupant)
                                                    occupant != null -> onTapGuestForGift(occupant)
                                                    occupant == null && !isLocked && !isHost -> onJoinSeat(room, seatIdx, false)
                                                }
                                            },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        if (occupant != null) {
                                            Spacer(Modifier.height(12.dp))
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
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = occupant.displayName.substringBefore(" "),
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (occupant.isMicOn) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Mic,
                                                        contentDescription = "Mic On",
                                                        tint = HirayaEmerald,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                }
                                            }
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

                                    if (occupant != null) {
                                        GuestSeatBeansPill(
                                            beans = guestBeans,
                                            compact = true,
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(start = 2.dp)
                                        )
                                    }

                                    if (isHost && occupant == null) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(24.dp)
                                                .clickable { onToggleSeatLock(room, seatIdx) },
                                            contentAlignment = Alignment.TopEnd
                                        ) {
                                            Icon(
                                                imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                                contentDescription = if (isLocked) "Unlock seat" else "Lock seat",
                                                tint = if (isLocked) Color(0xFFFDA4AF) else Color.White.copy(alpha = 0.72f),
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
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
                                giftTransactions = giftTransactions,
                                isLocked = 0 in room.lockedSeats,
                                liveKitStatus = liveKitStatus,
                                liveKitTracks = liveKitTracks,
                                activeSpeakerUids = activeSpeakerUids,
                                localCameraEnabled = localCameraEnabled,
                                hasCameraPermission = hasCameraPermission,
                                useFrontCamera = useFrontCamera,
                                filterId = filterId,
                                fillLightMode = fillLightMode,
                                voiceWaveId = voiceWaveId,
                                sofaIconSize = sofaIconSize,
                                onInitLiveKitRenderer = onInitLiveKitRenderer,
                                onToggleSeatLock = onToggleSeatLock,
                                onJoinSeat = onJoinSeat,
                                onTapOwnSeat = onTapOwnSeat,
                                onTapGuestForGift = onTapGuestForGift,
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
                                    giftTransactions = giftTransactions,
                                    isLocked = seatIdx in room.lockedSeats,
                                    liveKitStatus = liveKitStatus,
                                    liveKitTracks = liveKitTracks,
                                    activeSpeakerUids = activeSpeakerUids,
                                    localCameraEnabled = localCameraEnabled,
                                    hasCameraPermission = hasCameraPermission,
                                    useFrontCamera = useFrontCamera,
                                    filterId = filterId,
                                    fillLightMode = fillLightMode,
                                    voiceWaveId = voiceWaveId,
                                    sofaIconSize = sofaIconSize,
                                    onInitLiveKitRenderer = onInitLiveKitRenderer,
                                    onToggleSeatLock = onToggleSeatLock,
                                    onJoinSeat = onJoinSeat,
                                    onTapOwnSeat = onTapOwnSeat,
                                    onTapGuestForGift = onTapGuestForGift,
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
                                        giftTransactions = giftTransactions,
                                        isLocked = seatIdx in room.lockedSeats,
                                        liveKitStatus = liveKitStatus,
                                        liveKitTracks = liveKitTracks,
                                        activeSpeakerUids = activeSpeakerUids,
                                        localCameraEnabled = localCameraEnabled,
                                        hasCameraPermission = hasCameraPermission,
                                        useFrontCamera = useFrontCamera,
                                        filterId = filterId,
                                        fillLightMode = fillLightMode,
                                        voiceWaveId = voiceWaveId,
                                        sofaIconSize = sofaIconSize,
                                        onInitLiveKitRenderer = onInitLiveKitRenderer,
                                        onToggleSeatLock = onToggleSeatLock,
                                        onJoinSeat = onJoinSeat,
                                        onTapOwnSeat = onTapOwnSeat,
                                        onTapGuestForGift = onTapGuestForGift,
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
                                    giftTransactions = giftTransactions,
                                    isLocked = seatIdx in room.lockedSeats,
                                    liveKitStatus = liveKitStatus,
                                    liveKitTracks = liveKitTracks,
                                    activeSpeakerUids = activeSpeakerUids,
                                    localCameraEnabled = localCameraEnabled,
                                    hasCameraPermission = hasCameraPermission,
                                    useFrontCamera = useFrontCamera,
                                    filterId = filterId,
                                    fillLightMode = fillLightMode,
                                    voiceWaveId = voiceWaveId,
                                    sofaIconSize = sofaIconSize,
                                    onInitLiveKitRenderer = onInitLiveKitRenderer,
                                    onToggleSeatLock = onToggleSeatLock,
                                    onJoinSeat = onJoinSeat,
                                    onTapOwnSeat = onTapOwnSeat,
                                    onTapGuestForGift = onTapGuestForGift,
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
                                            giftTransactions = giftTransactions,
                                            isLocked = seatIdx in room.lockedSeats,
                                            liveKitStatus = liveKitStatus,
                                            liveKitTracks = liveKitTracks,
                                            activeSpeakerUids = activeSpeakerUids,
                                            localCameraEnabled = localCameraEnabled,
                                            hasCameraPermission = hasCameraPermission,
                                            useFrontCamera = useFrontCamera,
                                            filterId = filterId,
                                            fillLightMode = fillLightMode,
                                            voiceWaveId = voiceWaveId,
                                            sofaIconSize = sofaIconSize,
                                            onInitLiveKitRenderer = onInitLiveKitRenderer,
                                            onToggleSeatLock = onToggleSeatLock,
                                            onJoinSeat = onJoinSeat,
                                            onTapOwnSeat = onTapOwnSeat,
                                            onTapGuestForGift = onTapGuestForGift,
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
private fun rememberSeatSessionBeans(
    roomId: String,
    occupant: LiveRoomSeat?,
    giftTransactions: List<GiftTransaction>
): Int {
    val fallbackJoinMs = remember(roomId, occupant?.uid, occupant?.seatIndex) {
        occupant?.joinedAt?.toDate()?.time ?: System.currentTimeMillis()
    }
    val sessionStartMs = occupant?.joinedAt?.toDate()?.time ?: fallbackJoinMs
    return remember(roomId, occupant?.uid, sessionStartMs, giftTransactions) {
        if (occupant == null) 0
        else {
            val cutoffMs = (sessionStartMs - 3_000L).coerceAtLeast(0L)
            giftTransactions
                .asSequence()
                .filter { tx ->
                    tx.roomId == roomId &&
                        tx.receiverUid == occupant.uid &&
                        TimeUtils.parseIsoMillis(tx.createdAtIso) >= cutoffMs
                }
                .sumOf { if (it.creatorShare > 0) it.creatorShare else it.diamondCost }
        }
    }
}

@Composable
private fun GuestSeatBeansPill(
    beans: Int,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        BeansMiniIcon(
            modifier = Modifier.size(if (compact) 10.dp else 11.dp)
        )
        Text(
            text = formatCompactLiveCount(beans),
            fontSize = if (compact) 8.5.sp else 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = HirayaGoldLight,
            style = TextStyle(
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.9f),
                    offset = Offset(0f, 1f),
                    blurRadius = 3f
                )
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun StageMultiGuestSeatCard(
    room: LiveRoom,
    seatIdx: Int,
    account: UserAccount,
    isHost: Boolean,
    occupant: LiveRoomSeat?,
    giftTransactions: List<GiftTransaction>,
    isLocked: Boolean,
    liveKitStatus: LiveKitStatus,
    liveKitTracks: Map<String, VideoTrack>,
    activeSpeakerUids: Set<String>,
    localCameraEnabled: Boolean,
    hasCameraPermission: Boolean,
    useFrontCamera: Boolean,
    filterId: String,
    fillLightMode: String,
    voiceWaveId: String,
    sofaIconSize: Dp,
    onInitLiveKitRenderer: (TextureViewRenderer) -> Boolean,
    onToggleSeatLock: (LiveRoom, Int) -> Unit,
    onJoinSeat: (LiveRoom, Int, Boolean) -> Unit,
    onTapOwnSeat: (LiveRoomSeat) -> Unit,
    onTapGuestForGift: (LiveRoomSeat) -> Unit,
    modifier: Modifier = Modifier
) {
    val isSpeaking = occupant != null && occupant.uid in activeSpeakerUids
    val guestTrack = occupant?.uid?.let { liveKitTracks[it] }
    val guestBeans = rememberSeatSessionBeans(
        roomId = room.id,
        occupant = occupant,
        giftTransactions = giftTransactions
    )
    val isLocalGuest = occupant?.uid == account.uid
    val guestWantsCamera = occupant != null && !room.typeEnum.isVoiceOnly &&
        if (isLocalGuest) localCameraEnabled else occupant.isCameraOn
    val showLiveKitVideo = guestWantsCamera && guestTrack != null && liveKitStatus == LiveKitStatus.CONNECTED
    val showLocalFallbackCamera = guestWantsCamera && isLocalGuest && hasCameraPermission && !showLiveKitVideo

    Surface(
        modifier = modifier.clickable {
            when {
                occupant?.uid == account.uid -> onTapOwnSeat(occupant)
                occupant != null -> onTapGuestForGift(occupant)
                occupant == null && !isLocked && !isHost -> onJoinSeat(room, seatIdx, !room.typeEnum.isVoiceOnly)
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
        if (showLiveKitVideo || showLocalFallbackCamera) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (showLiveKitVideo && guestTrack != null) {
                    LiveKitVideoRendererView(
                        track = guestTrack,
                        onInitRenderer = onInitLiveKitRenderer,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    LiveCameraPreviewSurface(
                        useFrontCamera = useFrontCamera,
                        cameraEnabled = true,
                        hasCameraPermission = true,
                        filterId = filterId,
                        fillLightMode = fillLightMode,
                        effectId = "none",
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 5.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GuestSeatBeansPill(beans = guestBeans)
                    Text(
                        text = "${seatIdx + 1}",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f)))
                        )
                        .padding(horizontal = 5.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = occupant?.displayName?.substringBefore(" ").orEmpty(),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (occupant?.isMicOn == true) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Mic On",
                            tint = HirayaEmerald,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top Row: Beans icon-only on LEFT when occupied, Seat # / Host lock on RIGHT
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 5.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (occupant != null) {
                        GuestSeatBeansPill(beans = guestBeans)
                        Text(
                            text = "${seatIdx + 1}",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.68f)
                        )
                    } else {
                        Text(
                            text = "${seatIdx + 1}",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.68f)
                        )
                        if (isHost) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clickable { onToggleSeatLock(room, seatIdx) },
                                contentAlignment = Alignment.TopEnd
                            ) {
                                Icon(
                                    imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = if (isLocked) "Unlock seat" else "Lock seat",
                                    tint = if (isLocked) Color(0xFFFDA4AF) else Color.White.copy(alpha = 0.72f),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }

                if (occupant != null) {
                    Box(modifier = Modifier.align(Alignment.Center)) {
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
                    }

                    // Bottom bar: Name at bottom only + Mic icon ONLY when mic is open
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f)))
                            )
                            .padding(horizontal = 5.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = occupant.displayName.substringBefore(" "),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (occupant.isMicOn) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Mic On",
                                tint = HirayaEmerald,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                } else if (isLocked) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Seat Locked",
                        tint = Color(0xFFFDA4AF),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(sofaIconSize)
                    )
                } else {
                    SofaSeatIcon(
                        tint = Color.White.copy(alpha = 0.90f),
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
    val badgeTransition = rememberInfiniteTransition(label = "chat_bubble_3d_icons")
    val badgeYaw by badgeTransition.animateFloat(
        initialValue = -18f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "chat_badge_yaw"
    )
    val badgePulse by badgeTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "chat_badge_pulse"
    )

    LazyColumn(
        state = chatScroll,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                // Top vertical fade
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.28f to Color.Black,
                        1.0f to Color.Black
                    ),
                    blendMode = BlendMode.DstIn
                )
                // Right-side horizontal fade
                drawRect(
                    brush = Brush.horizontalGradient(
                        0.0f to Color.Black,
                        0.84f to Color.Black,
                        1.0f to Color.Transparent
                    ),
                    blendMode = BlendMode.DstIn
                )
            },
        verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.Bottom),
        contentPadding = PaddingValues(top = 20.dp, bottom = 4.dp)
    ) {
        val announcement = room.setupConfig?.announcement.orEmpty()
        val hashtags = room.setupConfig?.hashtags.orEmpty()
        if (announcement.isNotBlank() || hashtags.isNotEmpty()) {
            item(key = "room_setup_notice") {
                Surface(
                    color = Color(0xBD260D4D),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HirayaLiveCtaCyan.copy(alpha = 0.55f)),
                    modifier = Modifier.widthIn(max = 248.dp)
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
                        else -> Color.Black.copy(alpha = 0.24f)
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = if (msg.type == "gift") BorderStroke(0.75.dp, HirayaGold.copy(alpha = 0.45f)) else null,
                    modifier = Modifier.widthIn(max = 232.dp)
                ) {
                    FlowRow(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (isMsgHost) {
                            ChatInlineBadge(
                                label = "Host",
                                bg = Color(0xFF14B8A6),
                                fg = Color.White,
                                iconKind = ChatBadgeIconKind.HOST_CROWN,
                                yaw3d = badgeYaw,
                                pulse = badgePulse
                            )
                        } else if (isMsgAdmin) {
                            ChatInlineBadge(
                                label = "Admin",
                                bg = HirayaViolet,
                                fg = Color.White,
                                iconKind = ChatBadgeIconKind.ADMIN_SHIELD,
                                yaw3d = badgeYaw,
                                pulse = badgePulse
                            )
                        }
                        if (rank != null) {
                            val rankBg = when (rank) {
                                1 -> Color(0xFFFACC15)
                                2 -> Color(0xFF93C5FD)
                                else -> Color(0xFFFDBA74)
                            }
                            ChatInlineBadge(
                                label = "#${rank} Wk",
                                bg = rankBg,
                                fg = Color(0xFF1A0836),
                                iconKind = ChatBadgeIconKind.RANK_TROPHY,
                                yaw3d = badgeYaw,
                                pulse = badgePulse
                            )
                        }
                        ChatInlineBadge(
                            label = "$level",
                            bg = Color(0xFF3B82F6).copy(alpha = 0.82f),
                            fg = Color.White,
                            iconKind = ChatBadgeIconKind.LEVEL_DIAMOND,
                            yaw3d = badgeYaw,
                            pulse = badgePulse
                        )
                        if (vip > 0) {
                            ChatInlineBadge(
                                label = "VIP $vip",
                                bg = HirayaGold,
                                fg = Color(0xFF1A0836),
                                iconKind = ChatBadgeIconKind.VIP_STAR,
                                yaw3d = badgeYaw,
                                pulse = badgePulse
                            )
                        }
                        if (!familyTag.isNullOrBlank()) {
                            ChatInlineBadge(
                                label = familyTag.take(10),
                                bg = Color(0xFF7C3AED),
                                fg = Color.White,
                                iconKind = ChatBadgeIconKind.FAMILY_FLAME,
                                yaw3d = badgeYaw,
                                pulse = badgePulse
                            )
                        }
                        Text(
                            text = "${msg.senderName} :",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (msg.type == "gift") HirayaGoldLight else Color.White.copy(alpha = 0.94f)
                        )
                        if (msg.type == "gift") {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = null,
                                tint = HirayaGold,
                                modifier = Modifier
                                    .size(14.dp)
                                    .graphicsLayer(
                                        rotationY = badgeYaw,
                                        scaleX = badgePulse,
                                        scaleY = badgePulse
                                    )
                            )
                        }
                        Text(
                            text = if (msg.type == "gift") msg.text.trim() else "${msg.giftIcon} ${msg.text}".trim(),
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

private enum class ChatBadgeIconKind {
    HOST_CROWN,
    ADMIN_SHIELD,
    RANK_TROPHY,
    LEVEL_DIAMOND,
    VIP_STAR,
    FAMILY_FLAME
}

@Composable
private fun ChatInlineBadge(
    label: String,
    bg: Color,
    fg: Color,
    iconKind: ChatBadgeIconKind,
    yaw3d: Float,
    pulse: Float
) {
    val density = LocalDensity.current
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.5.dp)
        ) {
            when (iconKind) {
                ChatBadgeIconKind.LEVEL_DIAMOND -> {
                    Canvas(
                        modifier = Modifier
                            .size(9.dp)
                            .graphicsLayer(
                                cameraDistance = 8f * density.density,
                                rotationY = yaw3d * 1.4f,
                                scaleX = pulse,
                                scaleY = pulse
                            )
                    ) {
                        val w = size.width
                        val h = size.height
                        val topFacet = Path().apply {
                            moveTo(w * 0.22f, h * 0.14f)
                            lineTo(w * 0.78f, h * 0.14f)
                            lineTo(w * 0.96f, h * 0.42f)
                            lineTo(w * 0.04f, h * 0.42f)
                            close()
                        }
                        val leftBottom = Path().apply {
                            moveTo(w * 0.04f, h * 0.42f)
                            lineTo(w * 0.50f, h * 0.42f)
                            lineTo(w * 0.50f, h * 0.92f)
                            close()
                        }
                        val rightBottom = Path().apply {
                            moveTo(w * 0.50f, h * 0.42f)
                            lineTo(w * 0.96f, h * 0.42f)
                            lineTo(w * 0.50f, h * 0.92f)
                            close()
                        }
                        drawPath(topFacet, color = Color(0xFFBAE6FD))
                        drawPath(leftBottom, color = Color(0xFF7DD3FC))
                        drawPath(rightBottom, color = Color(0xFF38BDF8))
                    }
                }
                ChatBadgeIconKind.HOST_CROWN -> {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = Color(0xFFFEF08A),
                        modifier = Modifier
                            .size(10.dp)
                            .graphicsLayer(
                                cameraDistance = 8f * density.density,
                                rotationY = yaw3d,
                                scaleX = pulse,
                                scaleY = pulse
                            )
                    )
                }
                ChatBadgeIconKind.ADMIN_SHIELD -> {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = Color(0xFFE9D5FF),
                        modifier = Modifier
                            .size(9.5.dp)
                            .graphicsLayer(
                                cameraDistance = 8f * density.density,
                                rotationY = yaw3d * 0.8f
                            )
                    )
                }
                ChatBadgeIconKind.RANK_TROPHY -> {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = Color(0xFF78350F),
                        modifier = Modifier
                            .size(10.dp)
                            .graphicsLayer(
                                cameraDistance = 8f * density.density,
                                rotationY = yaw3d,
                                scaleX = pulse,
                                scaleY = pulse
                            )
                    )
                }
                ChatBadgeIconKind.VIP_STAR -> {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFF451A03),
                        modifier = Modifier
                            .size(9.5.dp)
                            .graphicsLayer(
                                rotationZ = yaw3d * 0.7f,
                                scaleX = pulse,
                                scaleY = pulse
                            )
                    )
                }
                ChatBadgeIconKind.FAMILY_FLAME -> {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = Color(0xFFFDE047),
                        modifier = Modifier
                            .size(9.5.dp)
                            .graphicsLayer(
                                scaleX = pulse,
                                scaleY = pulse
                            )
                    )
                }
            }
            Text(
                text = label,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                color = fg,
                maxLines = 1
            )
        }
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
    isRoomAdmin: Boolean = false,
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
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    var sawImeOpen by remember(showExpanded) { mutableStateOf(false) }

    val dismissComposer: () -> Unit = {
        onExpandComposer(false)
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    val sendAndCloseKeyboard: () -> Unit = {
        if (chatInput.isNotBlank()) {
            onSendChat()
            dismissComposer()
        }
    }

    LaunchedEffect(showExpanded) {
        if (showExpanded) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    LaunchedEffect(isImeVisible, showExpanded) {
        if (showExpanded && isImeVisible) {
            sawImeOpen = true
        } else if (showExpanded && sawImeOpen && !isImeVisible && chatInput.isBlank()) {
            onExpandComposer(false)
            focusManager.clearFocus(force = true)
        }
    }

    if (showExpanded) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                color = Color(0xF21B0840),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, HirayaVioletBright.copy(alpha = 0.55f)),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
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
                        textStyle = TextStyle(color = Color.White, fontSize = 13.5.sp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { sendAndCloseKeyboard() }),
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (chatInput.isEmpty()) {
                                    Text("Say Hi...", fontSize = 13.5.sp, color = Color(0xAAE9D5FF))
                                }
                                inner()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester)
                            .testTag("live_chat_input")
                    )

                    IconButton(
                        onClick = sendAndCloseKeyboard,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("live_send_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send chat",
                            tint = if (chatInput.isNotBlank()) HirayaLiveCtaCyan else Color.White.copy(alpha = 0.45f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = onOpenStickers,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SentimentSatisfiedAlt,
                    contentDescription = "Stickers",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            IconButton(
                onClick = dismissComposer,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close comment input",
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    } else {
        // Collapsed Say Hi... + Icon-Only Action Buttons (no circular enclosures)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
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
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.SentimentSatisfied,
                    contentDescription = "Open Stickers",
                    tint = Color.White.copy(alpha = 0.95f),
                    modifier = Modifier.size(21.dp)
                )
            }

            IconButton(
                onClick = onOpenMenu,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = "Open live menu",
                    tint = Color.White.copy(alpha = 0.95f),
                    modifier = Modifier.size(21.dp)
                )
            }

            if (room.maxSeats > 0 && isHost) {
                Box {
                    IconButton(
                        onClick = onOpenSeatsOrRequests,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("live_seats_sofa_button")
                    ) {
                        SofaSeatIcon(
                            tint = Color.White.copy(alpha = 0.95f),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    if (pendingRequestsCount > 0) {
                        Text(
                            text = "$pendingRequestsCount",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = HirayaCrimson,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 3.dp, end = 3.dp)
                        )
                    }
                }
            }

            if (isHost) {
                IconButton(
                    onClick = onOpenPk,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("live_pk_button")
                ) {
                    PkBattleBadgeIcon(modifier = Modifier.size(30.dp))
                }
            }

            IconButton(
                onClick = onOpenGift,
                modifier = Modifier
                    .size(42.dp)
                    .testTag("live_gift_button")
            ) {
                AnimatedGiftBoxIcon(modifier = Modifier.size(38.dp))
            }
        }
    }
}

@Composable
private fun PkBattleBadgeIcon(
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "pk_icon_pulse")
    val glowScale by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pk_scale"
    )
    Box(
        modifier = modifier.graphicsLayer(scaleX = glowScale, scaleY = glowScale),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Crossed swords blades behind PK crest
            drawLine(
                color = Color(0xFF38BDF8),
                start = Offset(w * 0.14f, h * 0.16f),
                end = Offset(w * 0.86f, h * 0.84f),
                strokeWidth = 2.1.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFF472B6),
                start = Offset(w * 0.86f, h * 0.16f),
                end = Offset(w * 0.14f, h * 0.84f),
                strokeWidth = 2.1.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Sword hilts
            drawLine(
                color = Color(0xFFFACC15),
                start = Offset(w * 0.16f, h * 0.72f),
                end = Offset(w * 0.30f, h * 0.86f),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFFACC15),
                start = Offset(w * 0.70f, h * 0.86f),
                end = Offset(w * 0.84f, h * 0.72f),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Center PK shield crest
            drawRoundRect(
                brush = Brush.linearGradient(
                    listOf(Color(0xFFEC4899), Color(0xFF7C3AED), Color(0xFF06B6D4))
                ),
                topLeft = Offset(w * 0.16f, h * 0.28f),
                size = Size(w * 0.68f, h * 0.44f),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFFFDE047),
                topLeft = Offset(w * 0.16f, h * 0.28f),
                size = Size(w * 0.68f, h * 0.44f),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )
        }
        Text(
            text = "PK",
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            color = Color.White
        )
    }
}

@Composable
private fun AnimatedGiftBoxIcon(
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val transition = rememberInfiniteTransition(label = "gift_box_3d")
    val bounce by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gift_scale"
    )
    val yawTilt by transition.animateFloat(
        initialValue = -16f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gift_3d_yaw"
    )
    val zTilt by transition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gift_tilt"
    )
    val lidPop by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gift_3d_lid_pop"
    )
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.2831855f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gift_fireflies_phase"
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // Slow, smoothly fading random-drifting firefly particles ("alitaptap") around the 3D gift box
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val maxOrbit = size.minDimension * 0.43f
            val fireflyColors = listOf(
                Color(0xFFFEF08A),
                Color(0xFFD9F99D),
                Color(0xFFFDE047),
                Color(0xFFFBCFE8),
                Color(0xFFA5F3FC),
                Color(0xFFFFFBEB)
            )
            val freqX1 = floatArrayOf(1f, 1f, 2f, 1f, 2f, 1f)
            val freqX2 = floatArrayOf(2f, 3f, 1f, 2f, 3f, 3f)
            val freqY1 = floatArrayOf(1f, 2f, 1f, 2f, 1f, 2f)
            val freqY2 = floatArrayOf(3f, 1f, 3f, 1f, 2f, 3f)
            val seedOffsets = floatArrayOf(0.4f, 1.85f, 3.1f, 4.45f, 5.2f, 2.55f)

            for (i in 0 until 6) {
                val seed = seedOffsets[i]
                val driftX = cos(phase * freqX1[i] + seed) * 0.58f +
                    sin(phase * freqX2[i] + seed * 1.7f) * 0.42f
                val driftY = sin(phase * freqY1[i] + seed * 1.3f) * 0.56f +
                    cos(phase * freqY2[i] + seed * 0.8f) * 0.44f
                val px = cx + driftX * maxOrbit
                val py = cy + driftY * maxOrbit

                // Smooth firefly fade-in / hold / complete fade-out cycle
                val breath = ((sin(phase * 2f + seed * 2.1f) + 1f) * 0.5f).coerceIn(0f, 1f)
                val fireflyAlpha = breath * breath * breath
                if (fireflyAlpha > 0.02f) {
                    val coreR = (0.75.dp.toPx() + (i % 2) * 0.25.dp.toPx()) * (0.65f + 0.35f * breath)
                    val col = fireflyColors[i % fireflyColors.size]
                    // Soft firefly outer halo
                    drawCircle(
                        color = col.copy(alpha = fireflyAlpha * 0.24f),
                        radius = coreR * 3.0f,
                        center = Offset(px, py)
                    )
                    // Mid warm glow
                    drawCircle(
                        color = col.copy(alpha = fireflyAlpha * 0.52f),
                        radius = coreR * 1.75f,
                        center = Offset(px, py)
                    )
                    // Crisp tiny firefly core
                    drawCircle(
                        color = Color.White.copy(alpha = fireflyAlpha * 0.95f),
                        radius = coreR * 0.78f,
                        center = Offset(px, py)
                    )
                }
            }
        }

        // 3D Isometric Animated Gift Box
        Canvas(
            modifier = Modifier
                .size(25.dp)
                .graphicsLayer(
                    cameraDistance = 12f * density.density,
                    scaleX = bounce,
                    scaleY = bounce,
                    rotationY = yawTilt,
                    rotationZ = zTilt,
                    translationY = -lidPop * 1.6f * density.density
                )
        ) {
            val w = size.width
            val h = size.height
            val cx = w * 0.50f
            val lift = lidPop * h * 0.08f

            // Inner golden light glow when 3D lid lifts slightly
            if (lidPop > 0.15f) {
                drawOval(
                    color = Color(0xFFFDE047).copy(alpha = 0.45f * lidPop),
                    topLeft = Offset(w * 0.22f, h * 0.34f - lift * 0.4f),
                    size = Size(w * 0.56f, h * 0.14f)
                )
            }

            // 3D Base Front-Left Face
            val frontFace = Path().apply {
                moveTo(w * 0.14f, h * 0.44f)
                lineTo(cx, h * 0.56f)
                lineTo(cx, h * 0.90f)
                lineTo(w * 0.14f, h * 0.77f)
                close()
            }
            drawPath(
                path = frontFace,
                brush = Brush.linearGradient(
                    listOf(Color(0xFFF43F5E), Color(0xFFDB2777), Color(0xFF9333EA))
                )
            )

            // 3D Base Right Side Face (darker for depth)
            val rightFace = Path().apply {
                moveTo(cx, h * 0.56f)
                lineTo(w * 0.86f, h * 0.44f)
                lineTo(w * 0.86f, h * 0.77f)
                lineTo(cx, h * 0.90f)
                close()
            }
            drawPath(
                path = rightFace,
                brush = Brush.linearGradient(
                    listOf(Color(0xFF9333EA), Color(0xFF6B21A8), Color(0xFF4C1D95))
                )
            )

            // Golden Vertical Ribbons on both 3D faces
            val leftRibbon = Path().apply {
                moveTo(w * 0.29f, h * 0.495f)
                lineTo(w * 0.36f, h * 0.517f)
                lineTo(w * 0.36f, h * 0.848f)
                lineTo(w * 0.29f, h * 0.822f)
                close()
            }
            drawPath(leftRibbon, color = Color(0xFFFDE047))

            val rightRibbon = Path().apply {
                moveTo(w * 0.64f, h * 0.517f)
                lineTo(w * 0.71f, h * 0.495f)
                lineTo(w * 0.71f, h * 0.822f)
                lineTo(w * 0.64f, h * 0.848f)
                close()
            }
            drawPath(rightRibbon, color = Color(0xFFF59E0B))

            // 3D Popping Lid (Top Diamond + Front Rim + Right Rim)
            val lidTopY = h * 0.25f - lift
            val lidMidY = h * 0.39f - lift
            val lidSideY = h * 0.32f - lift
            val rimDrop = h * 0.11f

            val lidFrontRim = Path().apply {
                moveTo(w * 0.10f, lidSideY)
                lineTo(cx, lidMidY)
                lineTo(cx, lidMidY + rimDrop)
                lineTo(w * 0.10f, lidSideY + rimDrop)
                close()
            }
            drawPath(
                path = lidFrontRim,
                brush = Brush.horizontalGradient(listOf(Color(0xFFFB7185), Color(0xFFEC4899)))
            )

            val lidRightRim = Path().apply {
                moveTo(cx, lidMidY)
                lineTo(w * 0.90f, lidSideY)
                lineTo(w * 0.90f, lidSideY + rimDrop)
                lineTo(cx, lidMidY + rimDrop)
                close()
            }
            drawPath(
                path = lidRightRim,
                brush = Brush.horizontalGradient(listOf(Color(0xFFA855F7), Color(0xFF7E22CE)))
            )

            val lidTopFace = Path().apply {
                moveTo(cx, lidTopY)
                lineTo(w * 0.90f, lidSideY)
                lineTo(cx, lidMidY)
                lineTo(w * 0.10f, lidSideY)
                close()
            }
            drawPath(
                path = lidTopFace,
                brush = Brush.linearGradient(
                    listOf(Color(0xFFFDA4AF), Color(0xFFE879F9), Color(0xFFC084FC))
                )
            )
            drawPath(
                path = lidTopFace,
                color = Color.White.copy(alpha = 0.45f),
                style = Stroke(width = 0.7.dp.toPx())
            )

            // Crossed Gold Ribbon on 3D Lid Top
            drawLine(
                color = Color(0xFFFEF08A),
                start = Offset(w * 0.30f, (lidTopY + lidSideY) * 0.5f),
                end = Offset(w * 0.70f, (lidSideY + lidMidY) * 0.5f),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFFACC15),
                start = Offset(w * 0.70f, (lidTopY + lidSideY) * 0.5f),
                end = Offset(w * 0.30f, (lidSideY + lidMidY) * 0.5f),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round
            )

            // 3D Ribbon Bow Loops on Top
            val bowBaseY = lidTopY + h * 0.05f
            val leftBow = Path().apply {
                moveTo(cx, bowBaseY)
                cubicTo(w * 0.25f, lidTopY - h * 0.16f, w * 0.23f, bowBaseY + h * 0.05f, cx, bowBaseY)
            }
            val rightBow = Path().apply {
                moveTo(cx, bowBaseY)
                cubicTo(w * 0.75f, lidTopY - h * 0.16f, w * 0.77f, bowBaseY + h * 0.05f, cx, bowBaseY)
            }
            drawPath(leftBow, color = Color(0xFFFDE047), style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round))
            drawPath(rightBow, color = Color(0xFFF59E0B), style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round))
            drawCircle(
                color = Color(0xFFFEF08A),
                radius = 1.8.dp.toPx(),
                center = Offset(cx, bowBaseY)
            )
        }
    }
}
