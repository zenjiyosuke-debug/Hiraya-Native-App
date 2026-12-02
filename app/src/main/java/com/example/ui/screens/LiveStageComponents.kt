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
import androidx.compose.runtime.key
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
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
import com.example.core.DevicePerformance
import com.example.core.LiveKitStatus
import com.example.core.NetworkKind
import com.example.core.NetworkSignalInfo
import com.example.core.TimeUtils
import com.example.core.rememberNetworkSignalInfo
import com.example.data.model.BeautyAdjustState
import com.example.data.model.GiftTransaction
import com.example.data.model.HirayaEvent
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomMessage
import com.example.data.model.LiveRoomSeat
import com.example.data.model.LiveRoomViewer
import com.example.data.model.LiveSeatReaction
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.RoomDailyTaskConfig
import com.example.data.model.RoomDailyTaskCycle
import com.example.data.model.RoomDailyTaskDoc
import com.example.data.model.UserAccount
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.HirayaImage
import com.example.ui.components.SeatReactionBurstOverlay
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
    val starLevel: Int,
    val totalPoints: Int = 0,
    val nextThreshold: Int = 1_000,
    val hasUnclaimedReward: Boolean = false,
    val isDisabledByPunishment: Boolean = false
)

internal fun computeLiveDailyTaskMetrics(
    room: LiveRoom,
    dailyTask: RoomDailyTaskDoc?,
    giftTransactions: List<GiftTransaction>,
    seatedGuestCount: Int,
    taskCycle: RoomDailyTaskCycle? = null,
    taskConfig: RoomDailyTaskConfig = RoomDailyTaskConfig(),
    currentUid: String = "",
    claimedIds: Set<String> = emptySet()
): LiveDailyTaskMetrics {
    val startMs = TimeUtils.getDailyMissionStartMs()
    val roomGiftTxsToday = giftTransactions.filter { tx ->
        tx.roomId == room.id &&
            tx.status.equals("completed", ignoreCase = true) &&
            TimeUtils.parseIsoMillis(tx.createdAtIso) >= startMs
    }
    val txsBeans = roomGiftTxsToday.sumOf { if (it.creatorShare > 0) it.creatorShare else it.diamondCost }
    val txsGivers = roomGiftTxsToday
        .mapNotNull { it.senderUid.takeIf { uid -> uid.isNotBlank() } }
        .distinct()
        .size

    val beans = maxOf(taskCycle?.beansReceived ?: 0, dailyTask?.beansReceived ?: 0, txsBeans)
    val givers = maxOf(taskCycle?.uniqueGiversCount ?: 0, dailyTask?.uniqueGiversCount ?: 0, txsGivers)
    val guests = maxOf(taskCycle?.uniqueGuestsCount ?: 0, dailyTask?.uniqueGuestsCount ?: 0, seatedGuestCount)

    val totalPts = taskCycle?.totalPoints ?: (beans * taskConfig.pointsPerBean + givers + guests)
    val sortedMilestones = taskConfig.milestones.sortedBy { it.level }
    val level = taskCycle?.currentLevel ?: sortedMilestones.count { totalPts >= it.threshold }
    val nextThreshold = sortedMilestones.firstOrNull { totalPts < it.threshold }?.threshold
        ?: sortedMilestones.lastOrNull()?.threshold
        ?: 1_000

    val hasUnclaimed = if (taskCycle != null && currentUid.isNotBlank() && !taskCycle.isDisabledByPunishment) {
        val contribUnclaimed = taskConfig.milestones.any { m ->
            val snap = taskCycle.milestoneStates[m.level.toString()]
            snap != null &&
                snap.completed &&
                currentUid in snap.eligibleContributorUids &&
                "contrib_lv${m.level}_$currentUid" !in claimedIds
        }
        val ownerUnclaimed = currentUid == room.hostUid && taskConfig.milestones.any { m ->
            val snap = taskCycle.milestoneStates[m.level.toString()]
            snap != null && snap.completed && !snap.ownerClaimed &&
                "owner_lv${m.level}_$currentUid" !in claimedIds
        }
        contribUnclaimed || ownerUnclaimed
    } else false

    return LiveDailyTaskMetrics(
        beansReceived = beans,
        uniqueGivers = givers,
        seatedGuests = guests,
        starLevel = level.coerceIn(0, 6),
        totalPoints = totalPts,
        nextThreshold = nextThreshold,
        hasUnclaimedReward = hasUnclaimed,
        isDisabledByPunishment = taskCycle?.isDisabledByPunishment == true || room.isRestricted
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
    taskCycle: RoomDailyTaskCycle? = null,
    taskConfig: RoomDailyTaskConfig = RoomDailyTaskConfig(),
    currentUid: String = "",
    claimedIds: Set<String> = emptySet(),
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
        // Row 1: Host Capsule (rounded-square avatar + title/ID + cyan halo "+") + 3 large 40dp action circles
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

            Surface(
                color = Color.Black.copy(alpha = 0.28f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f)),
                modifier = (
                    if (showFollowPlus) {
                        Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                    } else {
                        Modifier.widthIn(min = 184.dp, max = 212.dp)
                    }
                    )
                    .height(46.dp)
                    .clickable(onClick = onOpenMenu)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 4.dp, end = if (showFollowPlus) 3.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val hostAvatarShape = RoundedCornerShape(9.dp)
                    Box(modifier = Modifier.size(38.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(hostAvatarShape)
                                .then(
                                    if (isHostSpeaking) {
                                        Modifier.border(1.5.dp, HirayaEmerald, hostAvatarShape)
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            HirayaAvatar(
                                imageUrl = room.hostAvatar,
                                displayName = room.hostName,
                                size = 38.dp,
                                showRing = false,
                                shape = hostAvatarShape
                            )
                        }
                        if (hostVerified) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Verified Host",
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier
                                    .size(15.dp)
                                    .align(Alignment.BottomEnd)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.5.dp)
                    ) {
                        Text(
                            text = room.title.ifBlank { room.hostName },
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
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
                                        horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                                    ) {
                                        BeansMiniIcon(modifier = Modifier.size(11.5.dp))
                                        Text(
                                            text = formatCompactLiveCount(room.diamondScore),
                                            fontSize = 11.5.sp,
                                            color = Color.White.copy(alpha = 0.84f),
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "ID:$resolvedHostId",
                                        fontSize = 11.5.sp,
                                        color = Color.White.copy(alpha = 0.78f),
                                        fontWeight = FontWeight.Normal,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (animatedHeartTapProgress > 0.005f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .testTag("live_tap_heart_progress")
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
                        } else {
                            Spacer(
                                modifier = Modifier
                                    .height(0.dp)
                                    .testTag("live_tap_heart_progress")
                            )
                        }
                    }

                    // Cyan "+" Follow Circle with outer translucent cyan halo ring
                    AnimatedVisibility(
                        visible = showFollowPlus,
                        enter = fadeIn(tween(200)) + expandHorizontally(tween(220)),
                        exit = fadeOut(tween(180)) + shrinkHorizontally(tween(220))
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .border(1.2.dp, HirayaLiveCtaCyan.copy(alpha = 0.38f), CircleShape)
                                .padding(2.5.dp)
                                .clickable(onClick = onToggleFollowHost)
                                .testTag("live_follow_host_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(HirayaLiveCtaCyan),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Follow Host",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val signalIcon = if (signalInfo.kind == NetworkKind.OFFLINE) {
                    Icons.Rounded.WifiOff
                } else {
                    Icons.Rounded.Wifi
                }
                val signalTint = when {
                    signalInfo.kind == NetworkKind.OFFLINE || signalInfo.bars <= 1 || liveKitStatus == LiveKitStatus.ERROR -> HirayaCrimson
                    signalInfo.bars == 2 || liveKitStatus == LiveKitStatus.CONNECTING -> HirayaGold
                    else -> HirayaEmerald
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.28f),
                    shape = CircleShape,
                    modifier = Modifier
                        .size(40.dp)
                        .clickable(onClick = onToggleSignalPopover)
                        .testTag("live_signal_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = signalIcon,
                            contentDescription = "Network Signal",
                            tint = signalTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.28f),
                    shape = CircleShape,
                    modifier = Modifier
                        .size(40.dp)
                        .clickable(onClick = onMinimize)
                        .testTag("live_minimize_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MinimizeStagePipIcon(modifier = Modifier.size(20.dp))
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.28f),
                    shape = CircleShape,
                    modifier = Modifier
                        .size(40.dp)
                        .clickable(onClick = onCloseOrExit)
                        .testTag("live_exit_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (isHost) "End Room" else "Leave Room",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // Row 2: Static House Room Rank Pill + Animated Showdown / Heat / Daily Task Pill (Left) & Top 3 Avatars + Viewer Count (Right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.28f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .height(29.dp)
                        .clickable { onOpenRanking(LiveRankTab.ROOM) }
                        .testTag("live_rank_ticker_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HeaderHouseRankIcon(modifier = Modifier.size(15.dp))
                        Text(
                            text = "Room Rank",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 112.dp)
                        )
                    }
                }

                // Pill 2: Showdown / Real-time Heat / Daily Tasks Points & Milestone Ticker
                val showdownTitle = room.activeEventTitle.ifBlank { "Micro Seat Showdown" }
                val taskMetrics = remember(room.id, dailyTask, giftTransactions, seatedGuestCount, taskCycle, taskConfig, currentUid, claimedIds) {
                    computeLiveDailyTaskMetrics(
                        room = room,
                        dailyTask = dailyTask,
                        giftTransactions = giftTransactions,
                        seatedGuestCount = seatedGuestCount,
                        taskCycle = taskCycle,
                        taskConfig = taskConfig,
                        currentUid = currentUid,
                        claimedIds = claimedIds
                    )
                }
                val taskSlides = remember(showdownTitle, room.heatScore, taskMetrics) {
                    listOf(
                        showdownTitle,
                        formatCompactLiveCount(room.heatScore),
                        if (taskMetrics.isDisabledByPunishment) "Tasks Restricted"
                        else if (taskMetrics.hasUnclaimedReward) "Claim Lv.${taskMetrics.starLevel}!"
                        else "Lv.${taskMetrics.starLevel} ${formatCompactLiveCount(taskMetrics.totalPoints)}/${formatCompactLiveCount(taskMetrics.nextThreshold)}",
                        "${formatCompactLiveCount(taskMetrics.beansReceived)} Beans",
                        "${taskMetrics.uniqueGivers} Givers · ${taskMetrics.seatedGuests} Mic"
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
                    color = if (taskMetrics.hasUnclaimedReward && taskSlideIdx >= 2) Color(0xFF451A03).copy(alpha = 0.82f)
                    else Color.Black.copy(alpha = 0.28f),
                    shape = RoundedCornerShape(999.dp),
                    border = if (taskMetrics.hasUnclaimedReward) BorderStroke(1.dp, HirayaGold.copy(alpha = 0.85f)) else null,
                    modifier = Modifier
                        .height(29.dp)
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
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                0 -> HeaderShowdownTrophyIcon(modifier = Modifier.size(15.dp))
                                1 -> HeaderHeatFlameIcon(modifier = Modifier.size(15.5.dp))
                                2 -> Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    HeaderStarLevelBadge(
                                        level = taskMetrics.starLevel.coerceAtLeast(1),
                                        unlocked = taskMetrics.starLevel > 0,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                3 -> Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    BeansMiniIcon(modifier = Modifier.size(12.5.dp))
                                }
                                else -> Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    SofaSeatIcon(
                                        tint = Color(0xFFFDE68A),
                                        modifier = Modifier.size(13.5.dp)
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .widthIn(min = 48.dp, max = 112.dp)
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
                                    fontSize = 12.sp,
                                    fontWeight = if (taskMetrics.hasUnclaimedReward && idx == 2) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (taskMetrics.isDisabledByPunishment && idx == 2) Color(0xFFFCA5A5)
                                    else if (taskMetrics.hasUnclaimedReward && idx == 2) HirayaGoldLight
                                    else Color.White,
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
                        if (taskMetrics.hasUnclaimedReward) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(HirayaGold)
                            )
                        }
                    }
                }
            }

            // Right Side: Side-by-side Top-3 Supporter Avatars (30dp circles, 3dp gap) + Viewer Count Pill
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
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.clickable(onClick = onOpenRichRank)
                ) {
                    topAvatarSlots.forEachIndexed { idx, (avatarUrl, displayName) ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF140A29))
                                .border(1.2.dp, medalRingColors.getOrElse(idx) { Color.White }, CircleShape)
                        ) {
                            HirayaAvatar(
                                imageUrl = avatarUrl,
                                displayName = displayName,
                                size = 30.dp,
                                showRing = false
                            )
                        }
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.28f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .height(30.dp)
                        .widthIn(min = 38.dp)
                        .clickable(onClick = onOpenViewers)
                        .testTag("live_viewer_count_pill")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = formatCompactLiveCount(viewers.size.coerceAtLeast(1)),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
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
        val strokeW = 2.1.dp.toPx()

        // Top-right diagonal arrow pointing inward (bottom-left)
        drawLine(
            color = Color.White,
            start = Offset(w * 0.84f, h * 0.16f),
            end = Offset(w * 0.56f, h * 0.44f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        val topRightHead = Path().apply {
            moveTo(w * 0.56f, h * 0.22f)
            lineTo(w * 0.56f, h * 0.44f)
            lineTo(w * 0.78f, h * 0.44f)
        }
        drawPath(
            path = topRightHead,
            color = Color.White,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Bottom-left diagonal arrow pointing inward (top-right)
        drawLine(
            color = Color.White,
            start = Offset(w * 0.16f, h * 0.84f),
            end = Offset(w * 0.44f, h * 0.56f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        val bottomLeftHead = Path().apply {
            moveTo(w * 0.22f, h * 0.56f)
            lineTo(w * 0.44f, h * 0.56f)
            lineTo(w * 0.44f, h * 0.78f)
        }
        drawPath(
            path = bottomLeftHead,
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
internal fun StageMultiGuestGrid(
    room: LiveRoom,
    account: UserAccount,
    isHost: Boolean,
    seats: List<LiveRoomSeat>,
    seatReactionsByUid: Map<String, LiveSeatReaction> = emptyMap(),
    giftTransactions: List<GiftTransaction> = emptyList(),
    liveKitStatus: LiveKitStatus,
    liveKitTracks: Map<String, VideoTrack>,
    activeSpeakerUids: Set<String>,
    remoteMutedAudioUids: Set<String> = emptySet(),
    hostCameraEnabled: Boolean = true,
    hostMicEnabled: Boolean = true,
    localCameraEnabled: Boolean = true,
    localMicEnabled: Boolean = true,
    hasCameraPermission: Boolean = false,
    hasAudioPermission: Boolean = false,
    useFrontCamera: Boolean = true,
    filterId: String = "none",
    beautyAdjust: BeautyAdjustState = resolveBeautyPreset(filterId).defaultAdjustState(),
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
        val isHostSpeaking = hostMicEnabled && (room.hostUid in activeSpeakerUids)
        val audioLayout = room.setupConfig?.audioLayout ?: "audio_9_standard"
        val partnerSeatStyle = room.setupConfig?.partnerSeatStyle ?: "none"
        val isTwelve = room.maxSeats >= 10
        val guestCount = if (isTwelve) 11 else 8
        val row5CellW = 60.dp
        val row6CellW = 54.dp

        @Composable
        fun renderSeat(seatIdx: Int, cellWidth: Dp = 68.dp, compactSeat: Boolean = false) {
            val occupant = seats.firstOrNull { it.seatIndex == seatIdx }
            VoiceStageSeatCell(
                room = room,
                seatIdx = seatIdx,
                account = account,
                isHost = isHost,
                occupant = occupant,
                activeReaction = occupant?.uid?.let { seatReactionsByUid[it] },
                giftTransactions = giftTransactions,
                liveKitStatus = liveKitStatus,
                activeSpeakerUids = activeSpeakerUids,
                remoteMutedAudioUids = remoteMutedAudioUids,
                localMicEnabled = localMicEnabled,
                hasAudioPermission = hasAudioPermission,
                micDecorId = micDecorId,
                voiceWaveId = voiceWaveId,
                cellWidth = cellWidth,
                avatarSize = if (compactSeat) 36.dp else 42.dp,
                ringSize = if (compactSeat) 42.dp else 48.dp,
                decorSize = if (compactSeat) 38.dp else 44.dp,
                onToggleSeatLock = onToggleSeatLock,
                onJoinSeat = onJoinSeat,
                onTapOwnSeat = onTapOwnSeat,
                onTapGuestForGift = onTapGuestForGift
            )
        }

        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isTwelve) 10.dp else 14.dp)
        ) {
            when (audioLayout) {
                "audio_9_pyramid" -> {
                    // Partner Stage: Host + PartnerConnector + Seat 0; Row 2 = Seats 1..5; Row 3 = Seats 6..7 or 6..10
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        VoiceStageHostCell(
                            room = room,
                            hostMicEnabled = hostMicEnabled,
                            isHostSpeaking = isHostSpeaking,
                            voiceWaveId = voiceWaveId,
                            avatarSize = 54.dp,
                            ringSize = 64.dp,
                            activeReaction = seatReactionsByUid[room.hostUid]
                        )
                        PartnerHeartbeatConnector(
                            style = partnerSeatStyle,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        renderSeat(seatIdx = 0, cellWidth = 68.dp, compactSeat = false)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        (1..5).forEach { seatIdx ->
                            renderSeat(seatIdx = seatIdx, cellWidth = row5CellW, compactSeat = isTwelve)
                        }
                    }
                    if (isTwelve) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            (6..10).forEach { seatIdx ->
                                renderSeat(seatIdx = seatIdx, cellWidth = row5CellW, compactSeat = true)
                            }
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            renderSeat(seatIdx = 6, cellWidth = 68.dp)
                            renderSeat(seatIdx = 7, cellWidth = 68.dp)
                        }
                    }
                }
                "audio_9_circle" -> {
                    // Heart / Diamond Partner Formation
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(52.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        renderSeat(seatIdx = 0, cellWidth = 62.dp, compactSeat = isTwelve)
                        renderSeat(seatIdx = 1, cellWidth = 62.dp, compactSeat = isTwelve)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        renderSeat(seatIdx = 2, cellWidth = 58.dp, compactSeat = true)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            VoiceStageHostCell(
                                room = room,
                                hostMicEnabled = hostMicEnabled,
                                isHostSpeaking = isHostSpeaking,
                                voiceWaveId = voiceWaveId,
                                avatarSize = 44.dp,
                                ringSize = 54.dp,
                                activeReaction = seatReactionsByUid[room.hostUid]
                            )
                            PartnerHeartbeatConnector(
                                style = partnerSeatStyle,
                                modifier = Modifier.width(26.dp).height(18.dp)
                            )
                            renderSeat(seatIdx = 3, cellWidth = 58.dp, compactSeat = true)
                        }
                        renderSeat(seatIdx = 4, cellWidth = 58.dp, compactSeat = true)
                    }
                    if (isTwelve) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            (5..8).forEach { seatIdx ->
                                renderSeat(seatIdx = seatIdx, cellWidth = 60.dp, compactSeat = true)
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(26.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            renderSeat(seatIdx = 9, cellWidth = 60.dp, compactSeat = true)
                            renderSeat(seatIdx = 10, cellWidth = 60.dp, compactSeat = true)
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            (5..7).forEach { seatIdx ->
                                renderSeat(seatIdx = seatIdx, cellWidth = 64.dp, compactSeat = false)
                            }
                        }
                    }
                }
                "audio_12_classic" -> {
                    // Center Spotlight: Host alone on top; then 2 rows of guests below
                    VoiceStageHostCell(
                        room = room,
                        hostMicEnabled = hostMicEnabled,
                        isHostSpeaking = isHostSpeaking,
                        voiceWaveId = voiceWaveId,
                        avatarSize = 60.dp,
                        ringSize = 72.dp,
                        activeReaction = seatReactionsByUid[room.hostUid]
                    )
                    if (isTwelve) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            (0..5).forEach { seatIdx ->
                                renderSeat(seatIdx = seatIdx, cellWidth = row6CellW, compactSeat = true)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            (6..10).forEach { seatIdx ->
                                renderSeat(seatIdx = seatIdx, cellWidth = row5CellW, compactSeat = true)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            (0..3).forEach { seatIdx ->
                                renderSeat(seatIdx = seatIdx, cellWidth = 68.dp)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            (4..7).forEach { seatIdx ->
                                renderSeat(seatIdx = seatIdx, cellWidth = 68.dp)
                            }
                        }
                    }
                }
                else -> {
                    // Standard Grid: 9 total = 5 + 4 (left-aligned with 5th Spacer); 12 total = 6 + 6
                    val cols = if (isTwelve) 6 else 5
                    val cellW = if (isTwelve) row6CellW else row5CellW
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VoiceStageHostCell(
                            room = room,
                            hostMicEnabled = hostMicEnabled,
                            isHostSpeaking = isHostSpeaking,
                            voiceWaveId = voiceWaveId,
                            avatarSize = if (isTwelve) 38.dp else 44.dp,
                            ringSize = if (isTwelve) 46.dp else 54.dp,
                            cellWidth = cellW,
                            activeReaction = seatReactionsByUid[room.hostUid]
                        )
                        for (seatIdx in 0 until (cols - 1)) {
                            renderSeat(seatIdx = seatIdx, cellWidth = cellW, compactSeat = true)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val firstRowGuests = cols - 1
                        for (colIdx in 0 until cols) {
                            val seatIdx = firstRowGuests + colIdx
                            if (seatIdx < guestCount) {
                                renderSeat(seatIdx = seatIdx, cellWidth = cellW, compactSeat = true)
                            } else {
                                Spacer(Modifier.width(cellW))
                            }
                        }
                    }
                }
            }
        }
    } else {
        // Exact square-tile full-width Multi-Guest Stage Grid supporting 4 (2x2), 6 (1+5), 9 (3x3), and 12 (4x3)
        val totalBoxes = when {
            room.maxSeats <= 3 -> 4
            room.maxSeats <= 5 -> 6
            room.maxSeats <= 8 -> 9
            else -> 12
        }
        val sofaIconSize = when (totalBoxes) {
            4 -> 50.dp
            6 -> 40.dp
            9 -> 40.dp
            else -> 34.dp
        }
        val compactHostTile = totalBoxes >= 9
        val gridCols = when (totalBoxes) {
            4 -> 2
            6, 9 -> 3
            else -> 4
        }
        val gridRows = if (totalBoxes == 4) 2 else 3

        BoxWithConstraints(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            val idealHeight = maxWidth * (gridRows.toFloat() / gridCols.toFloat())
            val gridHeight = if (constraints.hasBoundedHeight) minOf(idealHeight, maxHeight) else idealHeight
            val gridWidth = gridHeight * (gridCols.toFloat() / gridRows.toFloat())
            Column(
                modifier = Modifier
                    .width(gridWidth)
                    .height(gridHeight)
                    .clipToBounds()
                    .background(Color(0xFF1A0F2E).copy(alpha = 0.24f))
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
                                beautyAdjust = beautyAdjust,
                                fillLightMode = fillLightMode,
                                hostLevel = hostLevel,
                                voiceWaveId = voiceWaveId,
                                compact = false,
                                activeReaction = seatReactionsByUid[room.hostUid],
                                onInitLiveKitRenderer = onInitLiveKitRenderer,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                            StageMultiGuestSeatCard(
                                room = room,
                                seatIdx = 0,
                                account = account,
                                isHost = isHost,
                                occupant = seats.firstOrNull { it.seatIndex == 0 },
                                seatReactionsByUid = seatReactionsByUid,
                                giftTransactions = giftTransactions,
                                isLocked = 0 in room.lockedSeats,
                                liveKitStatus = liveKitStatus,
                                liveKitTracks = liveKitTracks,
                                activeSpeakerUids = activeSpeakerUids,
                                remoteMutedAudioUids = remoteMutedAudioUids,
                                localCameraEnabled = localCameraEnabled,
                                localMicEnabled = localMicEnabled,
                                hasCameraPermission = hasCameraPermission,
                                hasAudioPermission = hasAudioPermission,
                                useFrontCamera = useFrontCamera,
                                filterId = filterId,
                                beautyAdjust = beautyAdjust,
                                fillLightMode = fillLightMode,
                                micDecorId = micDecorId,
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
                                    seatReactionsByUid = seatReactionsByUid,
                                    giftTransactions = giftTransactions,
                                    isLocked = seatIdx in room.lockedSeats,
                                    liveKitStatus = liveKitStatus,
                                    liveKitTracks = liveKitTracks,
                                    activeSpeakerUids = activeSpeakerUids,
                                    remoteMutedAudioUids = remoteMutedAudioUids,
                                    localCameraEnabled = localCameraEnabled,
                                    localMicEnabled = localMicEnabled,
                                    hasCameraPermission = hasCameraPermission,
                                    hasAudioPermission = hasAudioPermission,
                                    useFrontCamera = useFrontCamera,
                                    filterId = filterId,
                                    beautyAdjust = beautyAdjust,
                                    fillLightMode = fillLightMode,
                                    micDecorId = micDecorId,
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
                                beautyAdjust = beautyAdjust,
                                fillLightMode = fillLightMode,
                                hostLevel = hostLevel,
                                voiceWaveId = voiceWaveId,
                                compact = false,
                                activeReaction = seatReactionsByUid[room.hostUid],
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
                                        seatReactionsByUid = seatReactionsByUid,
                                        giftTransactions = giftTransactions,
                                        isLocked = seatIdx in room.lockedSeats,
                                        liveKitStatus = liveKitStatus,
                                        liveKitTracks = liveKitTracks,
                                        activeSpeakerUids = activeSpeakerUids,
                                        remoteMutedAudioUids = remoteMutedAudioUids,
                                        localCameraEnabled = localCameraEnabled,
                                        localMicEnabled = localMicEnabled,
                                        hasCameraPermission = hasCameraPermission,
                                        hasAudioPermission = hasAudioPermission,
                                        useFrontCamera = useFrontCamera,
                                        filterId = filterId,
                                        beautyAdjust = beautyAdjust,
                                        fillLightMode = fillLightMode,
                                        micDecorId = micDecorId,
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
                                    seatReactionsByUid = seatReactionsByUid,
                                    giftTransactions = giftTransactions,
                                    isLocked = seatIdx in room.lockedSeats,
                                    liveKitStatus = liveKitStatus,
                                    liveKitTracks = liveKitTracks,
                                    activeSpeakerUids = activeSpeakerUids,
                                    remoteMutedAudioUids = remoteMutedAudioUids,
                                    localCameraEnabled = localCameraEnabled,
                                    localMicEnabled = localMicEnabled,
                                    hasCameraPermission = hasCameraPermission,
                                    hasAudioPermission = hasAudioPermission,
                                    useFrontCamera = useFrontCamera,
                                    filterId = filterId,
                                    beautyAdjust = beautyAdjust,
                                    fillLightMode = fillLightMode,
                                    micDecorId = micDecorId,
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
                                            beautyAdjust = beautyAdjust,
                                            fillLightMode = fillLightMode,
                                            hostLevel = hostLevel,
                                            voiceWaveId = voiceWaveId,
                                            compact = compactHostTile,
                                            activeReaction = seatReactionsByUid[room.hostUid],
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
                                            seatReactionsByUid = seatReactionsByUid,
                                            giftTransactions = giftTransactions,
                                            isLocked = seatIdx in room.lockedSeats,
                                            liveKitStatus = liveKitStatus,
                                            liveKitTracks = liveKitTracks,
                                            activeSpeakerUids = activeSpeakerUids,
                                            remoteMutedAudioUids = remoteMutedAudioUids,
                                            localCameraEnabled = localCameraEnabled,
                                            localMicEnabled = localMicEnabled,
                                            hasCameraPermission = hasCameraPermission,
                                            hasAudioPermission = hasAudioPermission,
                                            useFrontCamera = useFrontCamera,
                                            filterId = filterId,
                                            beautyAdjust = beautyAdjust,
                                            fillLightMode = fillLightMode,
                                            micDecorId = micDecorId,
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
private fun VoiceStageHostCell(
    room: LiveRoom,
    hostMicEnabled: Boolean,
    isHostSpeaking: Boolean,
    voiceWaveId: String,
    avatarSize: Dp,
    ringSize: Dp,
    cellWidth: Dp? = null,
    activeReaction: LiveSeatReaction? = null
) {
    val colMod = if (cellWidth != null) Modifier.width(cellWidth) else Modifier
    Column(
        modifier = colMod,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            MicWaveAvatarRing(
                voiceWaveId = voiceWaveId,
                isSpeaking = isHostSpeaking,
                size = ringSize,
                animated = isHostSpeaking
            ) {
                HirayaAvatar(
                    imageUrl = room.hostAvatar,
                    displayName = room.hostName,
                    size = avatarSize,
                    showRing = false
                )
            }
            SeatReactionBurstOverlay(
                reaction = activeReaction,
                avatarSize = avatarSize
            )
        }
        Surface(
            color = Color.Black.copy(alpha = 0.65f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, HirayaGold.copy(alpha = 0.5f)),
            modifier = Modifier.offset(y = (-5).dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = if (hostMicEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                    contentDescription = if (hostMicEnabled) "Host Mic On" else "Host Mic Muted",
                    tint = if (hostMicEnabled) HirayaLiveCtaCyan else HirayaCrimson,
                    modifier = Modifier.size(9.dp)
                )
                Text(
                    text = room.hostName.substringBefore(" "),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun VoiceStageSeatCell(
    room: LiveRoom,
    seatIdx: Int,
    account: UserAccount,
    isHost: Boolean,
    occupant: LiveRoomSeat?,
    activeReaction: LiveSeatReaction? = null,
    giftTransactions: List<GiftTransaction>,
    liveKitStatus: LiveKitStatus,
    activeSpeakerUids: Set<String>,
    remoteMutedAudioUids: Set<String>,
    localMicEnabled: Boolean,
    hasAudioPermission: Boolean,
    micDecorId: String,
    voiceWaveId: String,
    cellWidth: Dp = 72.dp,
    avatarSize: Dp = 42.dp,
    ringSize: Dp = 46.dp,
    decorSize: Dp = 44.dp,
    onToggleSeatLock: (LiveRoom, Int) -> Unit,
    onJoinSeat: (LiveRoom, Int, Boolean) -> Unit,
    onTapOwnSeat: (LiveRoomSeat) -> Unit,
    onTapGuestForGift: (LiveRoomSeat) -> Unit
) {
    val isLocked = seatIdx in room.lockedSeats
    val isLocalGuest = occupant?.uid == account.uid
    val guestMicOn = when {
        occupant == null -> false
        isLocalGuest -> localMicEnabled && hasAudioPermission && occupant.isMicOn
        else -> occupant.isMicOn && !(liveKitStatus == LiveKitStatus.CONNECTED && occupant.uid in remoteMutedAudioUids)
    }
    val isSpeaking = occupant != null && guestMicOn && occupant.uid in activeSpeakerUids
    val guestBeans = rememberSeatSessionBeans(
        roomId = room.id,
        occupant = occupant,
        giftTransactions = giftTransactions
    )
    Box(modifier = Modifier.width(cellWidth)) {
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
                Spacer(Modifier.height(10.dp))
                Box(contentAlignment = Alignment.Center) {
                    MicWaveAvatarRing(
                        voiceWaveId = voiceWaveId,
                        isSpeaking = isSpeaking,
                        size = ringSize,
                        animated = isSpeaking
                    ) {
                        HirayaAvatar(
                            imageUrl = occupant.avatarUrl,
                            displayName = occupant.displayName,
                            size = avatarSize,
                            showRing = false
                        )
                    }
                    SeatReactionBurstOverlay(
                        reaction = activeReaction,
                        avatarSize = avatarSize
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = occupant.displayName.substringBefore(" "),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = if (guestMicOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                        contentDescription = if (guestMicOn) "Mic On" else "Mic Muted",
                        tint = if (guestMicOn) HirayaEmerald else HirayaCrimson,
                        modifier = Modifier.size(10.dp)
                    )
                }
            } else {
                MicDecorSlotIcon(
                    decorId = micDecorId,
                    isLocked = isLocked,
                    size = decorSize
                )
                Text(
                    text = if (isLocked) "Locked" else "${seatIdx + 1}",
                    fontSize = 9.sp,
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
                    .size(22.dp)
                    .clickable { onToggleSeatLock(room, seatIdx) },
                contentAlignment = Alignment.TopEnd
            ) {
                Icon(
                    imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    contentDescription = if (isLocked) "Unlock seat" else "Lock seat",
                    tint = if (isLocked) Color(0xFFFDA4AF) else Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.size(12.dp)
                )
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
    beautyAdjust: BeautyAdjustState = resolveBeautyPreset(filterId).defaultAdjustState(),
    fillLightMode: String,
    hostLevel: Int,
    voiceWaveId: String,
    compact: Boolean,
    activeReaction: LiveSeatReaction? = null,
    onInitLiveKitRenderer: (TextureViewRenderer) -> Boolean,
    modifier: Modifier = Modifier
) {
    val effectiveHostSpeaking = isHostSpeaking && hostMicEnabled
    val showHostLiveKitVideo = hostTrack != null && (
        liveKitStatus == LiveKitStatus.CONNECTED ||
            liveKitStatus == LiveKitStatus.CONNECTING
        )
    val showHostLocalCamera = isHost && hostCameraEnabled && hasCameraPermission &&
        !showHostLiveKitVideo &&
        (liveKitStatus == LiveKitStatus.FALLBACK_LOCAL || liveKitStatus == LiveKitStatus.ERROR)
    val isCameraActive = showHostLiveKitVideo || showHostLocalCamera

    Surface(
        color = Color.Black.copy(alpha = 0.42f),
        shape = RectangleShape,
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f)),
        modifier = modifier
            .clip(RectangleShape)
            .clipToBounds()
    ) {
        Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
            if (showHostLiveKitVideo && hostTrack != null) {
                key(room.hostUid) {
                    LiveKitVideoRendererView(
                        track = hostTrack,
                        mirror = isHost && useFrontCamera,
                        filterId = if (isHost) filterId else "none",
                        beautyAdjust = if (isHost) beautyAdjust else BeautyAdjustState(),
                        fillLightMode = if (isHost) fillLightMode else "off",
                        onInitRenderer = onInitLiveKitRenderer,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else if (showHostLocalCamera) {
                LiveCameraPreviewSurface(
                    useFrontCamera = useFrontCamera,
                    cameraEnabled = true,
                    hasCameraPermission = true,
                    filterId = filterId,
                    fillLightMode = fillLightMode,
                    effectId = "none",
                    beautyAdjust = beautyAdjust,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    MicWaveAvatarRing(
                        voiceWaveId = voiceWaveId,
                        isSpeaking = effectiveHostSpeaking,
                        size = if (compact) 46.dp else 64.dp,
                        animated = effectiveHostSpeaking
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
                    .padding(horizontal = if (compact) 4.dp else 8.dp, vertical = if (compact) 4.dp else 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.48f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = if (compact) 5.dp else 7.dp, vertical = 2.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = null,
                            tint = Color(0xFFFACC15),
                            modifier = Modifier.size(if (compact) 11.dp else 13.dp)
                        )
                        Text(
                            text = formatCompactLiveCount(room.diamondScore),
                            fontSize = if (compact) 9.sp else 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.48f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "Lv.$hostLevel",
                        fontSize = if (compact) 9.sp else 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = if (compact) 5.dp else 7.dp, vertical = 2.5.dp)
                    )
                }
            }

            // Bottom Host avatar voice badge (when camera on) + Host pill + display name + mic indicator
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f)))
                    )
                    .padding(horizontal = if (compact) 5.dp else 8.dp, vertical = if (compact) 4.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isCameraActive) {
                        MicWaveAvatarRing(
                            voiceWaveId = voiceWaveId,
                            isSpeaking = effectiveHostSpeaking,
                            size = if (compact) 20.dp else 26.dp,
                            animated = effectiveHostSpeaking
                        ) {
                            HirayaAvatar(
                                imageUrl = room.hostAvatar,
                                displayName = room.hostName,
                                size = if (compact) 18.dp else 23.dp,
                                showRing = false
                            )
                        }
                    }
                    Surface(
                        color = Color(0xFF14B8A6),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "Host",
                            fontSize = if (compact) 8.5.sp else 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = if (compact) 5.dp else 7.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = room.hostName,
                        fontSize = if (compact) 10.sp else 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (hostMicEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                    contentDescription = if (hostMicEnabled) "Host Mic On" else "Host Mic Muted",
                    tint = if (hostMicEnabled) HirayaEmerald else HirayaCrimson,
                    modifier = Modifier.size(if (compact) 12.dp else 14.dp)
                )
            }

            SeatReactionBurstOverlay(
                reaction = activeReaction,
                avatarSize = if (compact) 44.dp else 58.dp,
                modifier = Modifier.align(Alignment.Center)
            )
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
    Surface(
        color = Color.Black.copy(alpha = 0.42f),
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 5.dp else 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            BeansMiniIcon(
                modifier = Modifier.size(if (compact) 10.dp else 11.5.dp)
            )
            Text(
                text = formatCompactLiveCount(beans),
                fontSize = if (compact) 9.sp else 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = HirayaGoldLight,
                maxLines = 1
            )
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
    seatReactionsByUid: Map<String, LiveSeatReaction> = emptyMap(),
    giftTransactions: List<GiftTransaction>,
    isLocked: Boolean,
    liveKitStatus: LiveKitStatus,
    liveKitTracks: Map<String, VideoTrack>,
    activeSpeakerUids: Set<String>,
    remoteMutedAudioUids: Set<String>,
    localCameraEnabled: Boolean,
    localMicEnabled: Boolean,
    hasCameraPermission: Boolean,
    hasAudioPermission: Boolean,
    useFrontCamera: Boolean,
    filterId: String,
    beautyAdjust: BeautyAdjustState = resolveBeautyPreset(filterId).defaultAdjustState(),
    fillLightMode: String,
    micDecorId: String,
    voiceWaveId: String,
    sofaIconSize: Dp,
    onInitLiveKitRenderer: (TextureViewRenderer) -> Boolean,
    onToggleSeatLock: (LiveRoom, Int) -> Unit,
    onJoinSeat: (LiveRoom, Int, Boolean) -> Unit,
    onTapOwnSeat: (LiveRoomSeat) -> Unit,
    onTapGuestForGift: (LiveRoomSeat) -> Unit,
    modifier: Modifier = Modifier
) {
    val guestTrack = occupant?.uid?.let { liveKitTracks[it] }
    val guestBeans = rememberSeatSessionBeans(
        roomId = room.id,
        occupant = occupant,
        giftTransactions = giftTransactions
    )
    val isLocalGuest = occupant?.uid == account.uid
    val guestMicOn = when {
        occupant == null -> false
        isLocalGuest -> localMicEnabled && hasAudioPermission && occupant.isMicOn
        else -> occupant.isMicOn && !(liveKitStatus == LiveKitStatus.CONNECTED && occupant.uid in remoteMutedAudioUids)
    }
    val isSpeaking = occupant != null && guestMicOn && occupant.uid in activeSpeakerUids
    val guestWantsCamera = occupant != null && !room.typeEnum.isVoiceOnly &&
        if (isLocalGuest) localCameraEnabled else occupant.isCameraOn
    val showLiveKitVideo = guestWantsCamera && guestTrack != null && (
        liveKitStatus == LiveKitStatus.CONNECTED ||
            liveKitStatus == LiveKitStatus.CONNECTING
        )
    val showLocalFallbackCamera = guestWantsCamera && isLocalGuest && hasCameraPermission &&
        !showLiveKitVideo &&
        (liveKitStatus == LiveKitStatus.FALLBACK_LOCAL || liveKitStatus == LiveKitStatus.ERROR)
    val activeReaction = occupant?.uid?.let { seatReactionsByUid[it] }

    Surface(
        modifier = modifier
            .clip(RectangleShape)
            .clipToBounds()
            .clickable {
                when {
                    occupant?.uid == account.uid -> onTapOwnSeat(occupant)
                    occupant != null -> onTapGuestForGift(occupant)
                    occupant == null && !isLocked && !isHost -> onJoinSeat(room, seatIdx, !room.typeEnum.isVoiceOnly)
                }
            },
        color = Color.Black.copy(alpha = 0.20f),
        shape = RectangleShape,
        border = BorderStroke(
            width = 0.5.dp,
            color = if (isLocked) HirayaCrimson.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.16f)
        )
    ) {
        Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
        if (showLiveKitVideo || showLocalFallbackCamera) {
            Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
                if (showLiveKitVideo && guestTrack != null) {
                    key(occupant?.uid ?: seatIdx) {
                        LiveKitVideoRendererView(
                            track = guestTrack,
                            mirror = isLocalGuest && useFrontCamera,
                            filterId = if (isLocalGuest) filterId else "none",
                            beautyAdjust = if (isLocalGuest) beautyAdjust else BeautyAdjustState(),
                            fillLightMode = if (isLocalGuest) fillLightMode else "off",
                            onInitRenderer = onInitLiveKitRenderer,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    LiveCameraPreviewSurface(
                        useFrontCamera = useFrontCamera,
                        cameraEnabled = true,
                        hasCameraPermission = true,
                        filterId = filterId,
                        fillLightMode = fillLightMode,
                        effectId = "none",
                        beautyAdjust = beautyAdjust,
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
                    GuestSeatBeansPill(beans = guestBeans, compact = room.maxSeats > 5)
                    Text(
                        text = "${seatIdx + 1}",
                        fontSize = 10.5.sp,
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
                        .padding(horizontal = 5.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (occupant != null) {
                        MicWaveAvatarRing(
                            voiceWaveId = voiceWaveId,
                            isSpeaking = isSpeaking,
                            size = if (room.maxSeats > 5) 20.dp else 24.dp,
                            animated = isSpeaking
                        ) {
                            HirayaAvatar(
                                imageUrl = occupant.avatarUrl,
                                displayName = occupant.displayName,
                                size = if (room.maxSeats > 5) 18.dp else 21.dp,
                                showRing = false
                            )
                        }
                    }
                    Text(
                        text = occupant?.displayName?.substringBefore(" ").orEmpty(),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (guestMicOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                        contentDescription = if (guestMicOn) "Mic On" else "Mic Muted",
                        tint = if (guestMicOn) HirayaEmerald else HirayaCrimson,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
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
                        GuestSeatBeansPill(beans = guestBeans, compact = room.maxSeats > 5)
                        Text(
                            text = "${seatIdx + 1}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    } else {
                        Text(
                            text = "${seatIdx + 1}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.72f)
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
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                if (occupant != null) {
                    val isCompactSeat = room.maxSeats > 5
                    Box(modifier = Modifier.align(Alignment.Center)) {
                        MicWaveAvatarRing(
                            voiceWaveId = voiceWaveId,
                            isSpeaking = isSpeaking,
                            size = if (isCompactSeat) 42.dp else 62.dp,
                            animated = isSpeaking
                        ) {
                            HirayaAvatar(
                                imageUrl = occupant.avatarUrl,
                                displayName = occupant.displayName,
                                size = if (isCompactSeat) 38.dp else 56.dp,
                                showRing = false
                            )
                        }
                    }

                    // Bottom bar: Circular seat # + Name + Accurate Mic On/Off icon
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f)))
                            )
                            .padding(horizontal = 5.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = CircleShape,
                            modifier = Modifier.size(18.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${seatIdx + 1}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                        Text(
                            text = occupant.displayName.substringBefore(" "),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (guestMicOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                            contentDescription = if (guestMicOn) "Mic On" else "Mic Muted",
                            tint = if (guestMicOn) HirayaEmerald else HirayaCrimson,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                } else {
                    Box(modifier = Modifier.align(Alignment.Center)) {
                        MicDecorSlotIcon(
                            decorId = micDecorId,
                            isLocked = isLocked,
                            size = sofaIconSize
                        )
                    }
                }
            }
        }
        if (occupant != null) {
            val isCompactSeat = room.maxSeats > 5
            SeatReactionBurstOverlay(
                reaction = activeReaction,
                avatarSize = if (isCompactSeat) 40.dp else 56.dp,
                modifier = Modifier.align(Alignment.Center)
            )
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
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Bottom),
        contentPadding = PaddingValues(top = 22.dp, bottom = 4.dp)
    ) {
        val announcement = room.setupConfig?.announcement.orEmpty()
        val hashtags = room.setupConfig?.hashtags.orEmpty()
        if (announcement.isNotBlank() || hashtags.isNotEmpty()) {
            item(key = "room_setup_notice") {
                Surface(
                    color = Color(0xBD260D4D),
                    shape = RoundedCornerShape(15.dp),
                    border = BorderStroke(1.dp, HirayaLiveCtaCyan.copy(alpha = 0.55f)),
                    modifier = Modifier.widthIn(max = 284.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (announcement.isNotBlank()) {
                            Text(
                                text = "Notice: $announcement",
                                fontSize = 14.sp,
                                lineHeight = 18.5.sp,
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
                                        fontSize = 11.5.sp,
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
                Surface(
                    color = Color.Black.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(15.dp),
                    modifier = Modifier.widthIn(max = 284.dp)
                ) {
                    Text(
                        text = "Welcome to ${room.title.ifBlank { room.hostName }}!",
                        fontSize = 14.5.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Medium,
                        style = TextStyle(
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.72f),
                                offset = Offset(0f, 1f),
                                blurRadius = 3f
                            )
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                    )
                }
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
                val isGoldVipHighlight = vip > 0 || rank != null
                val bubbleTextShadow = Shadow(
                    color = Color.Black.copy(alpha = 0.75f),
                    offset = Offset(0f, 1f),
                    blurRadius = 3f
                )

                Surface(
                    color = when {
                        msg.type == "gift" -> Color(0x5C521C58)
                        isGoldVipHighlight -> Color(0x4F59421D)
                        else -> Color.Black.copy(alpha = 0.16f)
                    },
                    shape = RoundedCornerShape(15.dp),
                    border = when {
                        msg.type == "gift" -> BorderStroke(0.6.dp, HirayaGold.copy(alpha = 0.40f))
                        isGoldVipHighlight -> BorderStroke(0.5.dp, Color(0x3DFACC15))
                        else -> null
                    },
                    modifier = Modifier.widthIn(max = 284.dp)
                ) {
                    FlowRow(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isMsgHost) {
                            ChatInlineBadge(
                                label = "Host",
                                bg = Color(0xFF14B8A6),
                                fg = Color.White,
                                iconKind = ChatBadgeIconKind.HOST_CROWN
                            )
                        } else if (isMsgAdmin) {
                            ChatInlineBadge(
                                label = "Admin",
                                bg = HirayaViolet,
                                fg = Color.White,
                                iconKind = ChatBadgeIconKind.ADMIN_SHIELD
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
                                iconKind = ChatBadgeIconKind.RANK_TROPHY
                            )
                        }
                        ChatInlineBadge(
                            label = "$level",
                            bg = Color(0xFF3B82F6).copy(alpha = 0.86f),
                            fg = Color.White,
                            iconKind = ChatBadgeIconKind.LEVEL_DIAMOND
                        )
                        if (vip > 0) {
                            ChatInlineBadge(
                                label = "VIP $vip",
                                bg = HirayaGold,
                                fg = Color(0xFF1A0836),
                                iconKind = ChatBadgeIconKind.VIP_STAR
                            )
                        }
                        if (!familyTag.isNullOrBlank()) {
                            ChatInlineBadge(
                                label = familyTag.take(10),
                                bg = Color(0xFF7C3AED),
                                fg = Color.White,
                                iconKind = ChatBadgeIconKind.FAMILY_FLAME
                            )
                        }
                        Text(
                            text = "${msg.senderName} :",
                            fontSize = 14.5.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.Bold,
                            style = TextStyle(shadow = bubbleTextShadow),
                            color = if (msg.type == "gift") HirayaGoldLight else Color.White
                        )
                        if (msg.type == "gift") {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = null,
                                tint = HirayaGold,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = if (msg.type == "gift") msg.text.trim() else "${msg.giftIcon} ${msg.text}".trim(),
                            fontSize = 14.5.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = TextStyle(shadow = bubbleTextShadow),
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
    iconKind: ChatBadgeIconKind
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.5.dp, vertical = 2.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.5.dp)
        ) {
            when (iconKind) {
                ChatBadgeIconKind.LEVEL_DIAMOND -> {
                    Canvas(modifier = Modifier.size(12.dp)) {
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
                        modifier = Modifier.size(13.dp)
                    )
                }
                ChatBadgeIconKind.ADMIN_SHIELD -> {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = Color(0xFFE9D5FF),
                        modifier = Modifier.size(12.5.dp)
                    )
                }
                ChatBadgeIconKind.RANK_TROPHY -> {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = Color(0xFF78350F),
                        modifier = Modifier.size(13.dp)
                    )
                }
                ChatBadgeIconKind.VIP_STAR -> {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFF451A03),
                        modifier = Modifier.size(12.5.dp)
                    )
                }
                ChatBadgeIconKind.FAMILY_FLAME -> {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = Color(0xFFFDE047),
                        modifier = Modifier.size(12.5.dp)
                    )
                }
            }
            Text(
                text = label,
                fontSize = 11.sp,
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
        modifier = modifier.width(86.dp),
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
                    .width(84.dp)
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
                            .height(42.dp)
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
                        fontSize = 9.5.sp,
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
        // Screenshot-faithful circular frosted action icons + Join pill + right-side gift/sticker dock
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Comment Input Circle Icon (expands "Say Hi..." bar on tap)
            Surface(
                color = Color.Black.copy(alpha = 0.30f),
                shape = CircleShape,
                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier
                    .size(44.dp)
                    .clickable { onExpandComposer(true) }
                    .testTag("live_chat_input")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    LiveCommentBubbleIcon(modifier = Modifier.size(22.dp))
                }
            }

            // 2. Emoji / Stickers Circle Icon directly beside Comment Input
            Surface(
                color = Color.Black.copy(alpha = 0.30f),
                shape = CircleShape,
                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier
                    .size(44.dp)
                    .clickable(onClick = onOpenStickers)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.SentimentSatisfied,
                        contentDescription = "Open Stickers",
                        tint = Color.White,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }

            // 3. 3-Line Menu Circle Button directly beside Emoji Icon
            Box {
                Surface(
                    color = Color.Black.copy(alpha = 0.30f),
                    shape = CircleShape,
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier
                        .size(44.dp)
                        .clickable(onClick = onOpenMenu)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Open live menu",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                if (pendingRequestsCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 1.dp, end = 1.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444))
                    )
                }
            }

            // 4. Seat quick actions (Join for unseated viewer, Seats sofa for host; Mic & Camera icons removed from toolbar)
            if (!isHost && !isSeatedGuest && room.maxSeats > 0) {
                Surface(
                    color = Color.Black.copy(alpha = 0.30f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier
                        .height(44.dp)
                        .clickable(onClick = onJoinSeatRequest)
                        .testTag("live_join_seat_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        JoinRaiseHandIcon(modifier = Modifier.size(19.dp))
                        Text(
                            text = "Join",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            } else if (room.maxSeats > 0 && isHost) {
                Box {
                    Surface(
                        color = Color.Black.copy(alpha = 0.30f),
                        shape = CircleShape,
                        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier
                            .size(44.dp)
                            .clickable(onClick = onOpenSeatsOrRequests)
                            .testTag("live_seats_sofa_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            SofaSeatIcon(
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    if (pendingRequestsCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 1.dp, end = 1.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444))
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // 5. Animated Gift Box Icon
            Surface(
                color = Color.Black.copy(alpha = 0.30f),
                shape = CircleShape,
                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier
                    .size(46.dp)
                    .clickable(onClick = onOpenGift)
                    .testTag("live_gift_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AnimatedGiftBoxIcon(modifier = Modifier.size(40.dp))
                }
            }
        }
    }
}

@Composable
private fun LiveCommentBubbleIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = 1.9.dp.toPx()
        val bubble = Path().apply {
            moveTo(w * 0.50f, h * 0.12f)
            cubicTo(w * 0.80f, h * 0.12f, w * 0.90f, h * 0.28f, w * 0.90f, h * 0.48f)
            cubicTo(w * 0.90f, h * 0.69f, w * 0.78f, h * 0.83f, w * 0.50f, h * 0.83f)
            lineTo(w * 0.33f, h * 0.83f)
            lineTo(w * 0.14f, h * 0.91f)
            lineTo(w * 0.20f, h * 0.72f)
            cubicTo(w * 0.12f, h * 0.64f, w * 0.10f, h * 0.56f, w * 0.10f, h * 0.48f)
            cubicTo(w * 0.10f, h * 0.28f, w * 0.22f, h * 0.12f, w * 0.50f, h * 0.12f)
            close()
        }
        drawPath(
            path = bubble,
            color = Color.White,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawLine(
            color = Color.White,
            start = Offset(w * 0.32f, h * 0.42f),
            end = Offset(w * 0.68f, h * 0.42f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White,
            start = Offset(w * 0.32f, h * 0.58f),
            end = Offset(w * 0.57f, h * 0.58f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun JoinRaiseHandIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val handTint = Color.White
        // Four upright fingers (index, middle, ring, pinky)
        val fingerWidths = w * 0.135f
        val fingerRadius = CornerRadius(fingerWidths * 0.5f, fingerWidths * 0.5f)
        // Index
        drawRoundRect(
            color = handTint,
            topLeft = Offset(w * 0.24f, h * 0.17f),
            size = Size(fingerWidths, h * 0.42f),
            cornerRadius = fingerRadius
        )
        // Middle
        drawRoundRect(
            color = handTint,
            topLeft = Offset(w * 0.41f, h * 0.08f),
            size = Size(fingerWidths, h * 0.50f),
            cornerRadius = fingerRadius
        )
        // Ring
        drawRoundRect(
            color = handTint,
            topLeft = Offset(w * 0.58f, h * 0.14f),
            size = Size(fingerWidths, h * 0.44f),
            cornerRadius = fingerRadius
        )
        // Pinky
        drawRoundRect(
            color = handTint,
            topLeft = Offset(w * 0.74f, h * 0.26f),
            size = Size(fingerWidths * 0.92f, h * 0.36f),
            cornerRadius = fingerRadius
        )
        // Thumb on left
        rotate(degrees = -28f, pivot = Offset(w * 0.22f, h * 0.64f)) {
            drawRoundRect(
                color = handTint,
                topLeft = Offset(w * 0.13f, h * 0.44f),
                size = Size(fingerWidths, h * 0.30f),
                cornerRadius = fingerRadius
            )
        }
        // Palm body
        drawRoundRect(
            color = handTint,
            topLeft = Offset(w * 0.24f, h * 0.45f),
            size = Size(w * 0.62f, h * 0.45f),
            cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
        )
    }
}

@Composable
private fun AnimatedGiftBoxIcon(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isLowEnd = remember(context) { DevicePerformance.isLowEndDevice(context) }
    val density = LocalDensity.current
    val transition = rememberInfiniteTransition(label = "gift_box_3d")
    val bounce by transition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 920, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gift_scale"
    )
    val phase = if (isLowEnd) {
        0f
    } else {
        val animPhase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 6.2831855f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "gift_fireflies_phase"
        )
        animPhase
    }
    val lidPop = ((bounce - 0.95f) / 0.11f).coerceIn(0f, 1f)
    val zTilt = if (isLowEnd) 0f else sin(phase) * 4f

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        if (!isLowEnd) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val maxOrbit = size.minDimension * 0.42f
                val fireflyColors = listOf(
                    Color(0xFFFEF08A),
                    Color(0xFFFBCFE8),
                    Color(0xFFA5F3FC),
                    Color(0xFFFDE047)
                )
                val seedOffsets = floatArrayOf(0.4f, 1.95f, 3.3f, 4.85f)

                for (i in 0 until 4) {
                    val seed = seedOffsets[i]
                    val driftX = cos(phase + seed) * 0.72f
                    val driftY = sin(phase * 2f + seed * 1.3f) * 0.68f
                    val px = cx + driftX * maxOrbit
                    val py = cy + driftY * maxOrbit

                    val breath = ((sin(phase * 2f + seed * 2.1f) + 1f) * 0.5f).coerceIn(0f, 1f)
                    val fireflyAlpha = breath * breath
                    if (fireflyAlpha > 0.04f) {
                        val coreR = (0.75.dp.toPx() + (i % 2) * 0.25.dp.toPx()) * (0.7f + 0.3f * breath)
                        val col = fireflyColors[i]
                        drawCircle(
                            color = col.copy(alpha = fireflyAlpha * 0.34f),
                            radius = coreR * 2.4f,
                            center = Offset(px, py)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = fireflyAlpha * 0.92f),
                            radius = coreR * 0.85f,
                            center = Offset(px, py)
                        )
                    }
                }
            }
        }

        // 3D Isometric Animated Gift Box
        Canvas(
            modifier = Modifier
                .size(25.dp)
                .graphicsLayer(
                    scaleX = bounce,
                    scaleY = bounce,
                    rotationZ = zTilt,
                    translationY = -lidPop * 1.3f * density.density
                )
        ) {
            val w = size.width
            val h = size.height
            val cx = w * 0.50f
            val lift = lidPop * h * 0.08f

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
