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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.drawWithCache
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
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DevicePerformance
import com.example.core.LiveKitStatus
import com.example.core.LiveRoomRenderPhase
import com.example.core.LiveRoomStageCoordinator
import com.example.core.NetworkKind
import com.example.core.NetworkSignalInfo
import com.example.core.TimeUtils
import com.example.core.LocalNetworkAppState
import com.example.data.model.BeautyAdjustState
import com.example.data.model.GiftTransaction
import com.example.data.model.HirayaEvent
import com.example.data.model.LiveParticipantMediaState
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
import livekit.org.webrtc.RendererCommon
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
    renderPhase: LiveRoomRenderPhase = LiveRoomRenderPhase.SECONDARY_UI,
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
    val signalInfo = LocalNetworkAppState.current.signalInfo
    val showViewerRow = renderPhase.isAtLeast(LiveRoomRenderPhase.COMPLETE_SEAT_GRID)
    val showFullHeaderChrome = renderPhase.isAtLeast(LiveRoomRenderPhase.SECONDARY_UI)
    val viewerMetaAlpha by animateFloatAsState(
        targetValue = if (showViewerRow) 1f else 0f,
        animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
        label = "header_viewer_meta_alpha"
    )
    val fullHeaderAlpha by animateFloatAsState(
        targetValue = if (showFullHeaderChrome) 1f else 0f,
        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
        label = "header_full_chrome_alpha"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.Black.copy(alpha = 0.20f * fullHeaderAlpha),
                        Color.Black.copy(alpha = 0.06f * fullHeaderAlpha),
                        Color.Transparent
                    )
                )
            )
            .padding(horizontal = 10.dp, vertical = 3.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Row 1: Compact Host Capsule (staged at SECONDARY_UI) + 3 sleek 32dp action circles (ALWAYS visible from Frame 1)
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
                color = Color.Black.copy(alpha = 0.34f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.14f)),
                modifier = (
                    if (showFollowPlus) {
                        Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    } else {
                        Modifier.widthIn(min = 162.dp, max = 196.dp)
                    }
                    )
                    .height(38.dp)
                    .graphicsLayer { alpha = fullHeaderAlpha }
                    .clickable(enabled = showFullHeaderChrome, onClick = onOpenMenu)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 3.dp, end = if (showFollowPlus) 3.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    val hostAvatarShape = RoundedCornerShape(7.dp)
                    Box(modifier = Modifier.size(31.dp)) {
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
                                size = 31.dp,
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
                                    .size(12.dp)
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
                            fontSize = 12.5.sp,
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
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        BeansMiniIcon(modifier = Modifier.size(10.dp))
                                        Text(
                                            text = formatCompactLiveCount(room.diamondScore),
                                            fontSize = 10.sp,
                                            color = Color.White.copy(alpha = 0.90f),
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "ID:$resolvedHostId",
                                        fontSize = 10.sp,
                                        color = Color.White.copy(alpha = 0.72f),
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
                                    .height(2.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .testTag("live_tap_heart_progress")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(animatedHeartTapProgress)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color(0xFFFFF4D2), HirayaGold, Color(0xFFD97706))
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
                                .size(30.dp)
                                .clip(CircleShape)
                                .border(1.dp, HirayaLiveCtaCyan.copy(alpha = 0.38f), CircleShape)
                                .padding(2.dp)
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
                                    modifier = Modifier.size(16.dp)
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
                    color = Color.Black.copy(alpha = 0.32f),
                    shape = CircleShape,
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .size(32.dp)
                        .clickable(onClick = onToggleSignalPopover)
                        .testTag("live_signal_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = signalIcon,
                            contentDescription = "Network Signal",
                            tint = signalTint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.32f),
                    shape = CircleShape,
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .size(32.dp)
                        .clickable(onClick = onMinimize)
                        .testTag("live_minimize_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MinimizeStagePipIcon(
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.32f),
                    shape = CircleShape,
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .size(32.dp)
                        .clickable(onClick = onCloseOrExit)
                        .testTag("live_exit_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (isHost) "End Room" else "Leave Room",
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }

        // Row 2: Compact Room Rank Pill + Showdown Pill (Left, staged at SECONDARY_UI) & Top 3 Avatars + Viewer Count (Right, placeholder circles at COMPLETE_SEAT_GRID -> real avatars at SECONDARY_UI)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp)
                    .graphicsLayer { alpha = fullHeaderAlpha }
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.32f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .height(24.dp)
                        .clickable { onOpenRanking(LiveRankTab.ROOM) }
                        .testTag("live_rank_ticker_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HeaderHouseRankIcon(modifier = Modifier.size(12.dp))
                        Text(
                            text = "Room Rank",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 96.dp)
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
                    color = if (taskMetrics.hasUnclaimedReward && taskSlideIdx >= 2) Color(0x66B45309)
                    else Color.Black.copy(alpha = 0.32f),
                    shape = RoundedCornerShape(999.dp),
                    border = if (taskMetrics.hasUnclaimedReward) {
                        BorderStroke(0.8.dp, HirayaGold.copy(alpha = 0.65f))
                    } else {
                        BorderStroke(0.6.dp, Color.White.copy(alpha = 0.14f))
                    },
                    modifier = Modifier
                        .height(24.dp)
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
                        modifier = Modifier.padding(horizontal = 8.dp),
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
                                1 -> HeaderHeatFlameIcon(modifier = Modifier.size(12.5.dp))
                                2 -> Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    HeaderStarLevelBadge(
                                        level = taskMetrics.starLevel.coerceAtLeast(1),
                                        unlocked = taskMetrics.starLevel > 0,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                3 -> Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    BeansMiniIcon(modifier = Modifier.size(10.5.dp))
                                }
                                else -> Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    SofaSeatIcon(
                                        tint = HirayaGoldLight,
                                        modifier = Modifier.size(11.5.dp)
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .widthIn(min = 38.dp, max = 94.dp)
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
                                    fontSize = 10.5.sp,
                                    fontWeight = if (taskMetrics.hasUnclaimedReward && idx == 2) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (taskMetrics.isDisabledByPunishment && idx == 2) Color(0xFFFBBF24)
                                    else if (taskMetrics.hasUnclaimedReward && idx == 2) HirayaGoldLight
                                    else Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (taskMetrics.hasUnclaimedReward) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(HirayaGold)
                            )
                        }
                    }
                }
            }

            // Right Side: Side-by-side Top-3 Supporter Avatars (24dp circles) + Viewer Count Pill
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
                modifier = Modifier.graphicsLayer { alpha = viewerMetaAlpha },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                    modifier = Modifier.clickable(enabled = showFullHeaderChrome, onClick = onOpenRichRank)
                ) {
                    if (!showFullHeaderChrome) {
                        val placeholderCount = topAvatarSlots.size.coerceIn(1, 3)
                        repeat(placeholderCount) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.24f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.36f), CircleShape)
                            )
                        }
                    } else {
                        topAvatarSlots.forEachIndexed { idx, (avatarUrl, displayName) ->
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.32f))
                                    .border(1.dp, medalRingColors.getOrElse(idx) { Color.White }, CircleShape)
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
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.32f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .height(24.dp)
                        .widthIn(min = 32.dp)
                        .clickable(enabled = showViewerRow, onClick = onOpenViewers)
                        .testTag("live_viewer_count_pill")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = formatCompactLiveCount(viewers.size.coerceAtLeast(1)),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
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
private fun MinimizeStagePipIcon(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = 2.1.dp.toPx()

        // Top-right diagonal arrow pointing inward (bottom-left)
        drawLine(
            color = tint,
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
            color = tint,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Bottom-left diagonal arrow pointing inward (top-right)
        drawLine(
            color = tint,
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
            color = tint,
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
        signalInfo.bars == 2 || liveKitStatus == LiveKitStatus.CONNECTING -> Color(0xFFD97706)
        else -> HirayaEmerald
    }
    val networkIcon = when (signalInfo.kind) {
        NetworkKind.WIFI -> Icons.Rounded.Wifi
        NetworkKind.OFFLINE -> Icons.Rounded.WifiOff
        else -> Icons.Rounded.SignalCellularAlt
    }
    Surface(
        color = Color.White,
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
                        color = Color(0xFF0F172A)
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
                        color = Color(0xFF475569)
                    )
                }
            }
            Text("Close", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB45309))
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
    subscribedAudioUids: Set<String> = emptySet(),
    remoteMutedAudioUids: Set<String> = emptySet(),
    isAcquiringLocalCamera: Boolean = false,
    liveMediaStatesByUid: Map<String, LiveParticipantMediaState> = emptyMap(),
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
    onInitLiveKitRenderer: (TextureViewRenderer, RendererCommon.RendererEvents?) -> Boolean,
    onToggleSeatLock: (LiveRoom, Int) -> Unit,
    onJoinSeat: (LiveRoom, Int, Boolean) -> Unit,
    onLeaveSeat: (String, Int) -> Unit,
    onTapOwnSeat: (LiveRoomSeat) -> Unit = { onLeaveSeat(room.id, it.seatIndex) },
    onTapGuestForGift: (LiveRoomSeat) -> Unit = {},
    isYouTubeOpen: Boolean = false,
    renderPhase: LiveRoomRenderPhase = LiveRoomRenderPhase.SECONDARY_UI,
    reconnectionGeneration: Long = 0L,
    onCameraFirstFrameRendered: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val micDecorId = room.setupConfig?.micDecorId ?: "plus"
    val voiceWaveId = room.setupConfig?.voiceWaveId ?: "violet_pulse"
    val seatByIndex = remember(room.id, seats) {
        seats.asSequence()
            .filter { it.roomId.isBlank() || it.roomId == room.id }
            .associateBy { it.seatIndex }
    }

    if (isYouTubeOpen && room.maxSeats > 0) {
        YouTubeStageSeatGrid(
            room = room,
            account = account,
            isHost = isHost,
            seats = seats,
            seatReactionsByUid = seatReactionsByUid,
            giftTransactions = giftTransactions,
            liveKitStatus = liveKitStatus,
            liveKitTracks = liveKitTracks,
            activeSpeakerUids = activeSpeakerUids,
            subscribedAudioUids = subscribedAudioUids,
            remoteMutedAudioUids = remoteMutedAudioUids,
            isAcquiringLocalCamera = isAcquiringLocalCamera,
            liveMediaStatesByUid = liveMediaStatesByUid,
            hostCameraEnabled = hostCameraEnabled,
            hostMicEnabled = hostMicEnabled,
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
            renderPhase = renderPhase,
            reconnectionGeneration = reconnectionGeneration,
            onInitLiveKitRenderer = onInitLiveKitRenderer,
            onCameraFirstFrameRendered = onCameraFirstFrameRendered,
            onToggleSeatLock = onToggleSeatLock,
            onJoinSeat = onJoinSeat,
            onTapOwnSeat = onTapOwnSeat,
            onTapGuestForGift = onTapGuestForGift,
            modifier = modifier
        )
        return
    }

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
            key(room.id, seatIdx) {
                val occupant = seatByIndex[seatIdx]
                val isSeatSpeaking = occupant != null && occupant.uid in activeSpeakerUids
                val isSlotActive = LiveRoomStageCoordinator.isSeatSlotActiveForPhase(
                    phase = renderPhase,
                    occupant = occupant,
                    hasActiveTrack = false,
                    isSpeaking = isSeatSpeaking
                )
                val circleSize = if (compactSeat) 38.dp else 44.dp
                when {
                    renderPhase == LiveRoomRenderPhase.SHELL_AND_MEDIA && !isSlotActive -> {
                        Spacer(
                            modifier = Modifier
                                .width(cellWidth)
                                .height(if (compactSeat) 58.dp else 66.dp)
                        )
                    }
                    !isSlotActive -> {
                        // Stage 1 (ACTIVE_CAMERAS on voice room): crisp minimal seat numbers over gradient (matches 00:52)
                        Column(
                            modifier = Modifier
                                .width(cellWidth)
                                .height(if (compactSeat) 58.dp else 66.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Spacer(modifier = Modifier.size(circleSize))
                            Text(
                                text = "${seatIdx + 1}",
                                fontSize = 9.sp,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1
                            )
                        }
                    }
                    occupant == null && renderPhase == LiveRoomRenderPhase.COMPLETE_SEAT_GRID -> {
                        // Stage 2 (COMPLETE_SEAT_GRID on voice room): soft circular shells + numbers (matches 00:53)
                        Column(
                            modifier = Modifier
                                .width(cellWidth)
                                .height(if (compactSeat) 58.dp else 66.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(circleSize)
                                    .background(Color.White.copy(alpha = 0.14f), CircleShape)
                                    .border(0.6.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                            )
                            Text(
                                text = "${seatIdx + 1}",
                                fontSize = 9.sp,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1
                            )
                        }
                    }
                    else -> {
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
                            subscribedAudioUids = subscribedAudioUids,
                            remoteMutedAudioUids = remoteMutedAudioUids,
                            liveMediaState = occupant?.uid?.let { liveMediaStatesByUid[it] },
                            localMicEnabled = localMicEnabled,
                            hasAudioPermission = hasAudioPermission,
                            micDecorId = micDecorId,
                            voiceWaveId = voiceWaveId,
                            cellWidth = cellWidth,
                            avatarSize = if (compactSeat) 36.dp else 42.dp,
                            ringSize = if (compactSeat) 42.dp else 48.dp,
                            decorSize = circleSize,
                            onToggleSeatLock = onToggleSeatLock,
                            onJoinSeat = onJoinSeat,
                            onTapOwnSeat = onTapOwnSeat,
                            onTapGuestForGift = onTapGuestForGift
                        )
                    }
                }
            }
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
                            activeReaction = seatReactionsByUid[room.hostUid],
                            renderPhase = renderPhase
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
                                activeReaction = seatReactionsByUid[room.hostUid],
                            renderPhase = renderPhase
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
                        activeReaction = seatReactionsByUid[room.hostUid],
                        renderPhase = renderPhase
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
                            activeReaction = seatReactionsByUid[room.hostUid],
                            renderPhase = renderPhase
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
            val showGridLines = renderPhase.isAtLeast(LiveRoomRenderPhase.COMPLETE_SEAT_GRID)
            val gridContainerAlpha by animateFloatAsState(
                targetValue = if (showGridLines) 1f else 0f,
                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                label = "multiguest_grid_chrome_alpha"
            )
            Column(
                modifier = Modifier
                    .width(gridWidth)
                    .height(gridHeight)
                    .clipToBounds()
                    .background(Color(0xFF1A0F2E).copy(alpha = 0.24f * gridContainerAlpha))
                    .border(0.5.dp, Color.White.copy(alpha = 0.16f * gridContainerAlpha))
            ) {
                @Composable
                fun renderHostVideo(compact: Boolean, tileModifier: Modifier) {
                    key(room.id, room.hostUid) {
                        StageHostVideoTile(
                            room = room,
                            isHost = isHost,
                            isHostSpeaking = room.hostUid in activeSpeakerUids,
                            hostTrack = liveKitTracks[room.hostUid],
                            liveKitStatus = liveKitStatus,
                            isAcquiringLocalCamera = isAcquiringLocalCamera,
                            hostExplicitlyCameraOff = !isHost && liveMediaStatesByUid[room.hostUid]?.isCameraOn == false,
                            hostCameraEnabled = hostCameraEnabled,
                            hostMicEnabled = hostMicEnabled,
                            hasCameraPermission = hasCameraPermission,
                            useFrontCamera = useFrontCamera,
                            filterId = filterId,
                            beautyAdjust = beautyAdjust,
                            fillLightMode = fillLightMode,
                            hostLevel = hostLevel,
                            voiceWaveId = voiceWaveId,
                            compact = compact,
                            activeReaction = seatReactionsByUid[room.hostUid],
                            renderPhase = renderPhase,
                            reconnectionGeneration = reconnectionGeneration,
                            onInitLiveKitRenderer = onInitLiveKitRenderer,
                            onCameraFirstFrameRendered = onCameraFirstFrameRendered,
                            modifier = tileModifier
                        )
                    }
                }

                @Composable
                fun renderGuestVideo(seatIdx: Int, tileModifier: Modifier) {
                    key(room.id, seatIdx) {
                        val occupant = seatByIndex[seatIdx]
                        val hasTrack = occupant?.uid?.let { liveKitTracks.containsKey(it) } == true
                        val isSpeaking = occupant != null && occupant.uid in activeSpeakerUids
                        val isSlotActive = LiveRoomStageCoordinator.isSeatSlotActiveForPhase(
                            phase = renderPhase,
                            occupant = occupant,
                            hasActiveTrack = hasTrack,
                            isSpeaking = isSpeaking
                        )
                        if (!isSlotActive) {
                            // Fully transparent layout-preserving slot while ONLY active cameras float over the clean base gradient
                            Box(modifier = tileModifier)
                        } else {
                            StageMultiGuestSeatCard(
                                room = room,
                                seatIdx = seatIdx,
                                account = account,
                                isHost = isHost,
                                occupant = occupant,
                                seatReactionsByUid = seatReactionsByUid,
                                giftTransactions = giftTransactions,
                                isLocked = seatIdx in room.lockedSeats,
                                liveKitStatus = liveKitStatus,
                                liveKitTracks = liveKitTracks,
                                activeSpeakerUids = activeSpeakerUids,
                                subscribedAudioUids = subscribedAudioUids,
                                remoteMutedAudioUids = remoteMutedAudioUids,
                                isAcquiringLocalCamera = isAcquiringLocalCamera,
                                liveMediaState = occupant?.uid?.let { liveMediaStatesByUid[it] },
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
                                renderPhase = renderPhase,
                                reconnectionGeneration = reconnectionGeneration,
                                onInitLiveKitRenderer = onInitLiveKitRenderer,
                                onCameraFirstFrameRendered = onCameraFirstFrameRendered,
                                onToggleSeatLock = onToggleSeatLock,
                                onJoinSeat = onJoinSeat,
                                onTapOwnSeat = onTapOwnSeat,
                                onTapGuestForGift = onTapGuestForGift,
                                modifier = tileModifier
                            )
                        }
                    }
                }

                when (totalBoxes) {
                    4 -> {
                        // 2x2 grid: Host + 3 guest slots
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            renderHostVideo(compact = false, tileModifier = Modifier.weight(1f).fillMaxHeight())
                            renderGuestVideo(seatIdx = 0, tileModifier = Modifier.weight(1f).fillMaxHeight())
                        }
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            (1..2).forEach { seatIdx ->
                                renderGuestVideo(seatIdx = seatIdx, tileModifier = Modifier.weight(1f).fillMaxHeight())
                            }
                        }
                    }

                    6 -> {
                        // Exact 6-box layout: 2x2 Hero Host + Slots 1,2 right + Slots 3,4,5 bottom
                        Row(modifier = Modifier.weight(2f).fillMaxWidth()) {
                            renderHostVideo(compact = false, tileModifier = Modifier.weight(2f).fillMaxHeight())
                            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                (0..1).forEach { seatIdx ->
                                    renderGuestVideo(seatIdx = seatIdx, tileModifier = Modifier.weight(1f).fillMaxWidth())
                                }
                            }
                        }
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            (2..4).forEach { seatIdx ->
                                renderGuestVideo(seatIdx = seatIdx, tileModifier = Modifier.weight(1f).fillMaxHeight())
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
                                        renderHostVideo(
                                            compact = compactHostTile,
                                            tileModifier = Modifier.weight(1f).fillMaxHeight()
                                        )
                                    } else {
                                        renderGuestVideo(
                                            seatIdx = tileIdx - 1,
                                            tileModifier = Modifier.weight(1f).fillMaxHeight()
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
private fun YouTubeStageSeatGrid(
    room: LiveRoom,
    account: UserAccount,
    isHost: Boolean,
    seats: List<LiveRoomSeat>,
    seatReactionsByUid: Map<String, LiveSeatReaction>,
    giftTransactions: List<GiftTransaction>,
    liveKitStatus: LiveKitStatus,
    liveKitTracks: Map<String, VideoTrack>,
    activeSpeakerUids: Set<String>,
    subscribedAudioUids: Set<String> = emptySet(),
    remoteMutedAudioUids: Set<String>,
    isAcquiringLocalCamera: Boolean = false,
    liveMediaStatesByUid: Map<String, LiveParticipantMediaState> = emptyMap(),
    hostCameraEnabled: Boolean,
    hostMicEnabled: Boolean,
    localCameraEnabled: Boolean,
    localMicEnabled: Boolean,
    hasCameraPermission: Boolean,
    hasAudioPermission: Boolean,
    useFrontCamera: Boolean,
    filterId: String,
    beautyAdjust: BeautyAdjustState,
    fillLightMode: String,
    micDecorId: String,
    voiceWaveId: String,
    renderPhase: LiveRoomRenderPhase = LiveRoomRenderPhase.SECONDARY_UI,
    reconnectionGeneration: Long = 0L,
    onInitLiveKitRenderer: (TextureViewRenderer, RendererCommon.RendererEvents?) -> Boolean,
    onCameraFirstFrameRendered: ((String) -> Unit)? = null,
    onToggleSeatLock: (LiveRoom, Int) -> Unit,
    onJoinSeat: (LiveRoom, Int, Boolean) -> Unit,
    onTapOwnSeat: (LiveRoomSeat) -> Unit,
    onTapGuestForGift: (LiveRoomSeat) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalBoxes = when {
        room.maxSeats <= 3 -> 4
        room.maxSeats <= 5 -> 6
        room.maxSeats <= 8 -> 9
        else -> 12
    }
    val row1Cols = when (totalBoxes) {
        4 -> 4
        6 -> 6
        9 -> 5
        else -> 6
    }
    val totalRows = if (totalBoxes <= 6) 1 else 2

    val seatByIndex = remember(seats) { seats.associateBy { it.seatIndex } }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("youtube_stage_seat_grid_$totalBoxes")
    ) {
        val maxTileByHeight = if (constraints.hasBoundedHeight) {
            (maxHeight / totalRows.toFloat()).coerceAtLeast(48.dp)
        } else {
            maxWidth / row1Cols.toFloat()
        }
        val tileSize = minOf(maxWidth / row1Cols.toFloat(), maxTileByHeight)

        @Composable
        fun renderGuestTile(seatIdx: Int) {
            key(room.id, seatIdx) {
                val occupant = seatByIndex[seatIdx]
                val hasTrack = occupant?.uid?.let { liveKitTracks.containsKey(it) } == true
                val isSpeaking = occupant != null && occupant.uid in activeSpeakerUids
                if (!LiveRoomStageCoordinator.isSeatSlotActiveForPhase(renderPhase, occupant, hasTrack, isSpeaking)) {
                    Box(
                        modifier = Modifier
                            .size(tileSize)
                            .background(Color.Black.copy(alpha = 0.20f))
                            .border(0.5.dp, Color.White.copy(alpha = 0.14f))
                    )
                } else {
                    YouTubeStageGuestTile(
                        room = room,
                        seatIdx = seatIdx,
                        account = account,
                        isHost = isHost,
                        occupant = occupant,
                        seatReactionsByUid = seatReactionsByUid,
                        giftTransactions = giftTransactions,
                        isLocked = seatIdx in room.lockedSeats,
                        liveKitStatus = liveKitStatus,
                        liveKitTracks = liveKitTracks,
                        activeSpeakerUids = activeSpeakerUids,
                        subscribedAudioUids = subscribedAudioUids,
                        remoteMutedAudioUids = remoteMutedAudioUids,
                        isAcquiringLocalCamera = isAcquiringLocalCamera,
                        liveMediaState = occupant?.uid?.let { liveMediaStatesByUid[it] },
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
                        tileSize = tileSize,
                        reconnectionGeneration = reconnectionGeneration,
                        onInitLiveKitRenderer = onInitLiveKitRenderer,
                        onCameraFirstFrameRendered = onCameraFirstFrameRendered,
                        onToggleSeatLock = onToggleSeatLock,
                        onJoinSeat = onJoinSeat,
                        onTapOwnSeat = onTapOwnSeat,
                        onTapGuestForGift = onTapGuestForGift
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Row 1: Host + first (row1Cols - 1) guest seats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                key(room.id, room.hostUid) {
                    YouTubeStageHostTile(
                        room = room,
                        isHost = isHost,
                        isHostSpeaking = room.hostUid in activeSpeakerUids,
                        hostTrack = liveKitTracks[room.hostUid],
                        liveKitStatus = liveKitStatus,
                        isAcquiringLocalCamera = isAcquiringLocalCamera,
                        hostExplicitlyCameraOff = !isHost && liveMediaStatesByUid[room.hostUid]?.isCameraOn == false,
                        hostCameraEnabled = hostCameraEnabled,
                        hostMicEnabled = hostMicEnabled,
                        hasCameraPermission = hasCameraPermission,
                        useFrontCamera = useFrontCamera,
                        filterId = filterId,
                        beautyAdjust = beautyAdjust,
                        fillLightMode = fillLightMode,
                        voiceWaveId = voiceWaveId,
                        tileSize = tileSize,
                        activeReaction = seatReactionsByUid[room.hostUid],
                        reconnectionGeneration = reconnectionGeneration,
                        onInitLiveKitRenderer = onInitLiveKitRenderer,
                        onCameraFirstFrameRendered = onCameraFirstFrameRendered
                    )
                }
                for (seatIdx in 0 until (row1Cols - 1)) {
                    renderGuestTile(seatIdx)
                }
            }

            // Row 2: Remaining guest seats for 9 (4 centered tiles) & 12 (6 full-width tiles)
            if (totalBoxes == 9) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (seatIdx in 4..7) {
                        renderGuestTile(seatIdx)
                    }
                }
            } else if (totalBoxes == 12) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (seatIdx in 5..10) {
                        renderGuestTile(seatIdx)
                    }
                }
            }
        }
    }
}

@Composable
private fun YouTubeStageHostTile(
    room: LiveRoom,
    isHost: Boolean,
    isHostSpeaking: Boolean,
    hostTrack: VideoTrack?,
    liveKitStatus: LiveKitStatus,
    isAcquiringLocalCamera: Boolean = false,
    hostExplicitlyCameraOff: Boolean = false,
    hostCameraEnabled: Boolean,
    hostMicEnabled: Boolean,
    hasCameraPermission: Boolean,
    useFrontCamera: Boolean,
    filterId: String,
    beautyAdjust: BeautyAdjustState,
    fillLightMode: String,
    voiceWaveId: String,
    tileSize: Dp,
    activeReaction: LiveSeatReaction?,
    reconnectionGeneration: Long = 0L,
    onInitLiveKitRenderer: (TextureViewRenderer, RendererCommon.RendererEvents?) -> Boolean,
    onCameraFirstFrameRendered: ((String) -> Unit)? = null
) {
    val tileScale = (tileSize.value / 72f).coerceIn(0.68f, 1.24f)
    val effectiveHostSpeaking = isHostSpeaking && hostMicEnabled
    val showHostLiveKitVideo = !room.typeEnum.isVoiceOnly && hostTrack != null &&
        (!isHost || hostCameraEnabled) && (
        liveKitStatus == LiveKitStatus.CONNECTED ||
            liveKitStatus == LiveKitStatus.CONNECTING
        )
    val showHostLocalCamera = LiveRoomStageCoordinator.shouldShowLocalCameraBridge(
        isVoiceOnly = room.typeEnum.isVoiceOnly,
        isLocalPublisher = isHost,
        localCameraEnabled = hostCameraEnabled,
        hasCameraPermission = hasCameraPermission,
        hasLiveKitTrack = showHostLiveKitVideo,
        isAcquiringLocalCamera = isAcquiringLocalCamera,
        liveKitStatus = liveKitStatus
    )
    val avatarSize = (tileSize * 0.48f).coerceIn(24.dp, 50.dp)
    val ringSize = avatarSize + 6.dp
    val hostPillFont = (7.4f * tileScale).coerceIn(6.5f, 9f).sp
    val micCircleSize = (15f * tileScale).coerceIn(13f, 18f).dp
    val micIconSize = (9.5f * tileScale).coerceIn(8.5f, 11.5f).dp
    val nameFont = (8.8f * tileScale).coerceIn(7.8f, 10.5f).sp

    Surface(
        color = Color.Black.copy(alpha = 0.24f),
        shape = RectangleShape,
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f)),
        modifier = Modifier
            .size(tileSize)
            .clipToBounds()
    ) {
        Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
            if (showHostLiveKitVideo && hostTrack != null) {
                key(room.id, room.hostUid) {
                    LiveKitVideoRendererView(
                        track = hostTrack,
                        mirror = isHost && useFrontCamera,
                        filterId = if (isHost) filterId else "none",
                        beautyAdjust = if (isHost) beautyAdjust else BeautyAdjustState(),
                        fillLightMode = if (isHost) fillLightMode else "off",
                        participantUid = room.hostUid,
                        reconnectionGeneration = reconnectionGeneration,
                        onInitRenderer = onInitLiveKitRenderer,
                        onFirstFrameRendered = onCameraFirstFrameRendered,
                        placeholder = {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    MicWaveAvatarRing(
                                        voiceWaveId = voiceWaveId,
                                        isSpeaking = effectiveHostSpeaking,
                                        size = ringSize,
                                        animated = effectiveHostSpeaking
                                    ) {
                                        HirayaAvatar(
                                            imageUrl = room.hostAvatar,
                                            displayName = room.hostName,
                                            size = avatarSize,
                                            showRing = false
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(15.dp)
                                            .background(Color.Black.copy(alpha = 0.72f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(9.dp),
                                            strokeWidth = 1.5.dp,
                                            color = HirayaCyan
                                        )
                                    }
                                }
                            }
                        },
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
                val hostCamConnecting = !room.typeEnum.isVoiceOnly && !hostExplicitlyCameraOff && (
                    (!isHost && liveKitStatus == LiveKitStatus.CONNECTING) ||
                        (isHost && hostCameraEnabled && (liveKitStatus == LiveKitStatus.CONNECTED || isAcquiringLocalCamera))
                    )
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MicWaveAvatarRing(
                            voiceWaveId = voiceWaveId,
                            isSpeaking = effectiveHostSpeaking,
                            size = ringSize,
                            animated = effectiveHostSpeaking
                        ) {
                            HirayaAvatar(
                                imageUrl = room.hostAvatar,
                                displayName = room.hostName,
                                size = avatarSize,
                                showRing = false
                            )
                        }
                        if (hostCamConnecting) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(15.dp)
                                    .background(Color.Black.copy(alpha = 0.72f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(9.dp),
                                    strokeWidth = 1.5.dp,
                                    color = HirayaCyan
                                )
                            }
                        }
                    }
                }
            }

            // Top-left Host pill + Top-right Mic badge
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 3.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color(0xFF14B8A6),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "Host",
                        fontSize = hostPillFont,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(
                            horizontal = (4f * tileScale).coerceIn(3f, 5.5f).dp,
                            vertical = 1.dp
                        )
                    )
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.56f),
                    shape = CircleShape,
                    modifier = Modifier.size(micCircleSize)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (hostMicEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                            contentDescription = if (hostMicEnabled) "Host Mic On" else "Host Mic Muted",
                            tint = if (hostMicEnabled) HirayaEmerald else HirayaCrimson,
                            modifier = Modifier.size(micIconSize)
                        )
                    }
                }
            }

            // Bottom gradient + Host short name
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)))
                    )
                    .padding(horizontal = 3.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = room.hostName.substringBefore(" "),
                    fontSize = nameFont,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            SeatReactionBurstOverlay(
                reaction = activeReaction,
                avatarSize = avatarSize,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun YouTubeStageGuestTile(
    room: LiveRoom,
    seatIdx: Int,
    account: UserAccount,
    isHost: Boolean,
    occupant: LiveRoomSeat?,
    seatReactionsByUid: Map<String, LiveSeatReaction>,
    giftTransactions: List<GiftTransaction>,
    isLocked: Boolean,
    liveKitStatus: LiveKitStatus,
    liveKitTracks: Map<String, VideoTrack>,
    activeSpeakerUids: Set<String>,
    subscribedAudioUids: Set<String> = emptySet(),
    remoteMutedAudioUids: Set<String>,
    isAcquiringLocalCamera: Boolean = false,
    liveMediaState: LiveParticipantMediaState? = null,
    localCameraEnabled: Boolean,
    localMicEnabled: Boolean,
    hasCameraPermission: Boolean,
    hasAudioPermission: Boolean,
    useFrontCamera: Boolean,
    filterId: String,
    beautyAdjust: BeautyAdjustState,
    fillLightMode: String,
    micDecorId: String,
    voiceWaveId: String,
    tileSize: Dp,
    reconnectionGeneration: Long = 0L,
    onInitLiveKitRenderer: (TextureViewRenderer, RendererCommon.RendererEvents?) -> Boolean,
    onCameraFirstFrameRendered: ((String) -> Unit)? = null,
    onToggleSeatLock: (LiveRoom, Int) -> Unit,
    onJoinSeat: (LiveRoom, Int, Boolean) -> Unit,
    onTapOwnSeat: (LiveRoomSeat) -> Unit,
    onTapGuestForGift: (LiveRoomSeat) -> Unit
) {
    val tileScale = (tileSize.value / 72f).coerceIn(0.68f, 1.24f)
    val guestTrack = occupant?.uid?.let { liveKitTracks[it] }
    val guestBeans = rememberSeatSessionBeans(
        roomId = room.id,
        occupant = occupant,
        giftTransactions = giftTransactions
    )
    val isLocalGuest = occupant?.uid == account.uid
    val guestMicOn = if (occupant == null) {
        false
    } else {
        LiveRoomStageCoordinator.resolveGuestMicEnabled(
            isLocalGuest = isLocalGuest,
            localMicEnabled = localMicEnabled,
            hasAudioPermission = hasAudioPermission,
            seatMicOn = occupant.isMicOn,
            liveKitStatus = liveKitStatus,
            uid = occupant.uid,
            subscribedAudioUids = subscribedAudioUids,
            remoteMutedAudioUids = remoteMutedAudioUids,
            liveMediaState = liveMediaState
        )
    }
    val isSpeaking = occupant != null && guestMicOn && occupant.uid in activeSpeakerUids
    val guestWantsCamera = occupant != null && LiveRoomStageCoordinator.shouldRenderRemoteOrLocalGuestCamera(
        isVoiceOnly = room.typeEnum.isVoiceOnly,
        isLocalGuest = isLocalGuest,
        localCameraEnabled = localCameraEnabled,
        seatCameraOn = occupant.isCameraOn,
        hasActiveTrack = guestTrack != null
    )
    val showLiveKitVideo = guestWantsCamera && guestTrack != null && (
        liveKitStatus == LiveKitStatus.CONNECTED ||
            liveKitStatus == LiveKitStatus.CONNECTING
        )
    val showLocalFallbackCamera = LiveRoomStageCoordinator.shouldShowLocalCameraBridge(
        isVoiceOnly = room.typeEnum.isVoiceOnly,
        isLocalPublisher = isLocalGuest,
        localCameraEnabled = guestWantsCamera,
        hasCameraPermission = hasCameraPermission,
        hasLiveKitTrack = showLiveKitVideo,
        isAcquiringLocalCamera = isAcquiringLocalCamera,
        liveKitStatus = liveKitStatus
    )
    val activeReaction = occupant?.uid?.let { seatReactionsByUid[it] }
    val avatarSize = (tileSize * 0.46f).coerceIn(24.dp, 46.dp)
    val ringSize = avatarSize + 6.dp
    val emptyDecorSize = (tileSize * 0.40f).coerceIn(22.dp, 38.dp)
    val topLabelFont = (8.5f * tileScale).coerceIn(7.5f, 10f).sp
    val micCircleSize = (15f * tileScale).coerceIn(13f, 18f).dp
    val micIconSize = (9.5f * tileScale).coerceIn(8.5f, 11.5f).dp
    val nameFont = (8.8f * tileScale).coerceIn(7.8f, 10.5f).sp

    Surface(
        modifier = Modifier
            .size(tileSize)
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
            if (occupant != null) {
                if (showLiveKitVideo && guestTrack != null) {
                    key(room.id, occupant.uid) {
                        LiveKitVideoRendererView(
                            track = guestTrack,
                            mirror = isLocalGuest && useFrontCamera,
                            filterId = if (isLocalGuest) filterId else "none",
                            beautyAdjust = if (isLocalGuest) beautyAdjust else BeautyAdjustState(),
                            fillLightMode = if (isLocalGuest) fillLightMode else "off",
                            participantUid = occupant.uid,
                            reconnectionGeneration = reconnectionGeneration,
                            onInitRenderer = onInitLiveKitRenderer,
                            onFirstFrameRendered = onCameraFirstFrameRendered,
                            placeholder = {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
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
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(15.dp)
                                                .background(Color.Black.copy(alpha = 0.72f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(9.dp),
                                                strokeWidth = 1.5.dp,
                                                color = HirayaCyan
                                            )
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else if (showLocalFallbackCamera) {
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
                    val guestCamConnecting = guestWantsCamera && (
                        liveKitStatus == LiveKitStatus.CONNECTING ||
                            liveKitStatus == LiveKitStatus.CONNECTED
                        )
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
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
                            if (guestCamConnecting) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(15.dp)
                                        .background(Color.Black.copy(alpha = 0.72f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(9.dp),
                                        strokeWidth = 1.5.dp,
                                        color = HirayaCyan
                                    )
                                }
                            }
                        }
                    }
                }

                // Top row: Beans pill (if > 0) or seat # on left + Mic status on right
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 3.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (guestBeans > 0) {
                        GuestSeatBeansPill(
                            beans = guestBeans,
                            compact = true,
                            scale = tileScale,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    } else {
                        Text(
                            text = "${seatIdx + 1}",
                            fontSize = topLabelFont,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Surface(
                        color = Color.Black.copy(alpha = 0.56f),
                        shape = CircleShape,
                        modifier = Modifier.size(micCircleSize)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (guestMicOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                                contentDescription = if (guestMicOn) "Mic On" else "Mic Muted",
                                tint = if (guestMicOn) HirayaEmerald else HirayaCrimson,
                                modifier = Modifier.size(micIconSize)
                            )
                        }
                    }
                }

                // Bottom name bar
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)))
                        )
                        .padding(horizontal = 3.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = occupant.displayName.substringBefore(" "),
                        fontSize = nameFont,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                SeatReactionBurstOverlay(
                    reaction = activeReaction,
                    avatarSize = avatarSize,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                // Empty seat: translucent seat # top-left, optional host lock top-right, centered heart/decor icon
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 3.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${seatIdx + 1}",
                        fontSize = topLabelFont,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1,
                        softWrap = false
                    )
                    if (isHost) {
                        Box(
                            modifier = Modifier
                                .size((18f * tileScale).coerceIn(16f, 22f).dp)
                                .clickable { onToggleSeatLock(room, seatIdx) },
                            contentAlignment = Alignment.TopEnd
                        ) {
                            Icon(
                                imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = if (isLocked) "Unlock seat" else "Lock seat",
                                tint = if (isLocked) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.size((11f * tileScale).coerceIn(9.5f, 13f).dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .alpha(if (isLocked) 0.90f else 0.55f)
                ) {
                    MicDecorSlotIcon(
                        decorId = micDecorId,
                        isLocked = isLocked,
                        size = emptyDecorSize
                    )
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
    activeReaction: LiveSeatReaction? = null,
    renderPhase: LiveRoomRenderPhase = LiveRoomRenderPhase.SECONDARY_UI
) {
    val colMod = if (cellWidth != null) Modifier.width(cellWidth) else Modifier
    val showAvatar = renderPhase.isAtLeast(LiveRoomRenderPhase.COMPLETE_SEAT_GRID)
    val showMinimalHostTag = renderPhase == LiveRoomRenderPhase.ACTIVE_CAMERAS
    Column(
        modifier = colMod,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!showAvatar) {
            Box(
                modifier = Modifier.size(ringSize),
                contentAlignment = Alignment.Center
            ) {
                if (showMinimalHostTag) {
                    Surface(
                        color = Color(0xFF0EA5E9).copy(alpha = 0.78f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "Host",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            return@Column
        }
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
            color = Color(0xB8180D30),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(0.8.dp, HirayaGold.copy(alpha = 0.55f)),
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
                    tint = if (hostMicEnabled) HirayaCyan else Color(0xFFFBBF24),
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
    subscribedAudioUids: Set<String> = emptySet(),
    remoteMutedAudioUids: Set<String>,
    liveMediaState: LiveParticipantMediaState? = null,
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
    val guestMicOn = if (occupant == null) {
        false
    } else {
        LiveRoomStageCoordinator.resolveGuestMicEnabled(
            isLocalGuest = isLocalGuest,
            localMicEnabled = localMicEnabled,
            hasAudioPermission = hasAudioPermission,
            seatMicOn = occupant.isMicOn,
            liveKitStatus = liveKitStatus,
            uid = occupant.uid,
            subscribedAudioUids = subscribedAudioUids,
            remoteMutedAudioUids = remoteMutedAudioUids,
            liveMediaState = liveMediaState
        )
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
                    color = if (isLocked) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.72f),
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
                    tint = if (isLocked) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.72f),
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
    isAcquiringLocalCamera: Boolean = false,
    hostExplicitlyCameraOff: Boolean = false,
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
    renderPhase: LiveRoomRenderPhase = LiveRoomRenderPhase.SECONDARY_UI,
    reconnectionGeneration: Long = 0L,
    onInitLiveKitRenderer: (TextureViewRenderer, RendererCommon.RendererEvents?) -> Boolean,
    onCameraFirstFrameRendered: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val effectiveHostSpeaking = isHostSpeaking && hostMicEnabled
    val showHostLiveKitVideo = hostTrack != null &&
        (!isHost || hostCameraEnabled) && (
        liveKitStatus == LiveKitStatus.CONNECTED ||
            liveKitStatus == LiveKitStatus.CONNECTING
        )
    val showHostLocalCamera = LiveRoomStageCoordinator.shouldShowLocalCameraBridge(
        isVoiceOnly = room.typeEnum.isVoiceOnly,
        isLocalPublisher = isHost,
        localCameraEnabled = hostCameraEnabled,
        hasCameraPermission = hasCameraPermission,
        hasLiveKitTrack = showHostLiveKitVideo,
        isAcquiringLocalCamera = isAcquiringLocalCamera,
        liveKitStatus = liveKitStatus
    )
    val isCameraActive = showHostLiveKitVideo || showHostLocalCamera
    val showTileFrame = renderPhase.isAtLeast(LiveRoomRenderPhase.COMPLETE_SEAT_GRID)
    val showRichBadges = renderPhase.isAtLeast(LiveRoomRenderPhase.SECONDARY_UI)
    val tileFrameAlpha by animateFloatAsState(
        targetValue = if (showTileFrame) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "host_tile_frame_alpha"
    )
    val richBadgeAlpha by animateFloatAsState(
        targetValue = if (showRichBadges) 1f else 0f,
        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
        label = "host_tile_rich_alpha"
    )

    Surface(
        color = if (isCameraActive) Color.Black.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.42f * tileFrameAlpha),
        shape = RectangleShape,
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f * tileFrameAlpha)),
        modifier = modifier
            .clip(RectangleShape)
            .clipToBounds()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().clipToBounds()) {
            val tileMinDim = minOf(maxWidth, maxHeight)
            val tileScale = (tileMinDim.value / 116f).coerceIn(0.66f, 1.20f)
            val isTight = compact || tileMinDim < 108.dp
            val centerAvatarSize = (tileMinDim * 0.42f).coerceIn(30.dp, 62.dp)
            val centerRingSize = centerAvatarSize + 6.dp
            val topPadH = if (isTight) 4.dp else 7.dp
            val topPadV = if (isTight) 3.dp else 5.dp
            val pillFont = (9.8f * tileScale).coerceIn(8.0f, 11.2f).sp
            val coinIconSize = (11.5f * tileScale).coerceIn(9.5f, 13.5f).dp
            val bottomAvatarSize = (20f * tileScale).coerceIn(15f, 24f).dp
            val bottomRingSize = bottomAvatarSize + 3.dp
            val hostTagFont = (8.8f * tileScale).coerceIn(7.2f, 10.2f).sp
            val bottomNameFont = (10.8f * tileScale).coerceIn(8.8f, 12.2f).sp
            val micIconSize = (12.5f * tileScale).coerceIn(10f, 14.5f).dp

            if (showHostLiveKitVideo && hostTrack != null) {
                key(room.id, room.hostUid) {
                    LiveKitVideoRendererView(
                        track = hostTrack,
                        mirror = isHost && useFrontCamera,
                        filterId = if (isHost) filterId else "none",
                        beautyAdjust = if (isHost) beautyAdjust else BeautyAdjustState(),
                        fillLightMode = if (isHost) fillLightMode else "off",
                        participantUid = room.hostUid,
                        reconnectionGeneration = reconnectionGeneration,
                        onInitRenderer = onInitLiveKitRenderer,
                        onFirstFrameRendered = onCameraFirstFrameRendered,
                        placeholder = {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    MicWaveAvatarRing(
                                        voiceWaveId = voiceWaveId,
                                        isSpeaking = effectiveHostSpeaking,
                                        size = centerRingSize,
                                        animated = effectiveHostSpeaking
                                    ) {
                                        HirayaAvatar(
                                            imageUrl = room.hostAvatar,
                                            displayName = room.hostName,
                                            size = centerAvatarSize,
                                            showRing = false
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(16.dp)
                                            .background(Color.Black.copy(alpha = 0.72f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(10.dp),
                                            strokeWidth = 1.6.dp,
                                            color = HirayaCyan
                                        )
                                    }
                                }
                            }
                        },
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
            } else if (renderPhase.isAtLeast(LiveRoomRenderPhase.ACTIVE_CAMERAS)) {
                val hostCamConnecting = !room.typeEnum.isVoiceOnly && !hostExplicitlyCameraOff && (
                    (!isHost && liveKitStatus == LiveKitStatus.CONNECTING) ||
                        (isHost && hostCameraEnabled && (liveKitStatus == LiveKitStatus.CONNECTED || isAcquiringLocalCamera))
                    )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = if (showTileFrame) 1f else 0.85f },
                    contentAlignment = Alignment.Center
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MicWaveAvatarRing(
                            voiceWaveId = voiceWaveId,
                            isSpeaking = effectiveHostSpeaking,
                            size = centerRingSize,
                            animated = effectiveHostSpeaking
                        ) {
                            HirayaAvatar(
                                imageUrl = room.hostAvatar,
                                displayName = room.hostName,
                                size = centerAvatarSize,
                                showRing = false
                            )
                        }
                        if (hostCamConnecting) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(16.dp)
                                    .background(Color.Black.copy(alpha = 0.72f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(10.dp),
                                    strokeWidth = 1.6.dp,
                                    color = HirayaCyan
                                )
                            }
                        }
                    }
                }
            }

            // Top-left Coin/Diamonds pill & Top-right Lv. badge (deferred until SECONDARY_UI so raw camera loads clean)
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .graphicsLayer { alpha = richBadgeAlpha }
                    .padding(horizontal = topPadH, vertical = topPadV),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = if (isTight) 4.5.dp else 6.5.dp,
                            vertical = 2.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = null,
                            tint = HirayaGold,
                            modifier = Modifier.size(coinIconSize)
                        )
                        Text(
                            text = formatCompactLiveCount(room.diamondScore),
                            fontSize = pillFont,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "Lv.$hostLevel",
                        fontSize = pillFont,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(
                            horizontal = if (isTight) 4.5.dp else 6.5.dp,
                            vertical = 2.dp
                        )
                    )
                }
            }

            // Bottom Host avatar voice badge (when camera on) + Host pill (at COMPLETE_SEAT_GRID) + display name & mic (at SECONDARY_UI)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .graphicsLayer { alpha = tileFrameAlpha }
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f * richBadgeAlpha)))
                    )
                    .padding(horizontal = topPadH, vertical = if (isTight) 3.dp else 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isCameraActive && showRichBadges) {
                        MicWaveAvatarRing(
                            voiceWaveId = voiceWaveId,
                            isSpeaking = effectiveHostSpeaking,
                            size = bottomRingSize,
                            animated = effectiveHostSpeaking
                        ) {
                            HirayaAvatar(
                                imageUrl = room.hostAvatar,
                                displayName = room.hostName,
                                size = bottomAvatarSize,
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
                            fontSize = hostTagFont,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(
                                horizontal = if (isTight) 4.dp else 6.dp,
                                vertical = 1.5.dp
                            )
                        )
                    }
                    Text(
                        text = room.hostName,
                        fontSize = bottomNameFont,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .graphicsLayer { alpha = richBadgeAlpha }
                    )
                }
                Icon(
                    imageVector = if (hostMicEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                    contentDescription = if (hostMicEnabled) "Host Mic On" else "Host Mic Muted",
                    tint = if (hostMicEnabled) HirayaEmerald else HirayaCrimson,
                    modifier = Modifier
                        .size(micIconSize)
                        .graphicsLayer { alpha = richBadgeAlpha }
                )
            }

            SeatReactionBurstOverlay(
                reaction = activeReaction,
                avatarSize = centerAvatarSize,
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
    scale: Float = if (compact) 0.85f else 1f,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.Black.copy(alpha = 0.45f),
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = (5f * scale).coerceIn(3.5f, 6.5f).dp,
                vertical = (2f * scale).coerceIn(1f, 2.5f).dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.5.dp)
        ) {
            BeansMiniIcon(
                modifier = Modifier.size((11f * scale).coerceIn(8f, 12f).dp)
            )
            Text(
                text = formatCompactLiveCount(beans),
                fontSize = (9.8f * scale).coerceIn(7.5f, 10.8f).sp,
                fontWeight = FontWeight.Bold,
                color = HirayaGoldLight,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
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
    subscribedAudioUids: Set<String> = emptySet(),
    remoteMutedAudioUids: Set<String>,
    isAcquiringLocalCamera: Boolean = false,
    liveMediaState: LiveParticipantMediaState? = null,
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
    renderPhase: LiveRoomRenderPhase = LiveRoomRenderPhase.SECONDARY_UI,
    reconnectionGeneration: Long = 0L,
    onInitLiveKitRenderer: (TextureViewRenderer, RendererCommon.RendererEvents?) -> Boolean,
    onCameraFirstFrameRendered: ((String) -> Unit)? = null,
    onToggleSeatLock: (LiveRoom, Int) -> Unit,
    onJoinSeat: (LiveRoom, Int, Boolean) -> Unit,
    onTapOwnSeat: (LiveRoomSeat) -> Unit,
    onTapGuestForGift: (LiveRoomSeat) -> Unit,
    modifier: Modifier = Modifier
) {
    val showSeatDetails = renderPhase.isAtLeast(LiveRoomRenderPhase.SECONDARY_UI)
    val seatDetailAlpha by animateFloatAsState(
        targetValue = if (showSeatDetails) 1f else 0f,
        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
        label = "guest_seat_detail_alpha"
    )
    val guestTrack = occupant?.uid?.let { liveKitTracks[it] }
    val guestBeans = rememberSeatSessionBeans(
        roomId = room.id,
        occupant = occupant,
        giftTransactions = giftTransactions
    )
    val isLocalGuest = occupant?.uid == account.uid
    val guestMicOn = if (occupant == null) {
        false
    } else {
        LiveRoomStageCoordinator.resolveGuestMicEnabled(
            isLocalGuest = isLocalGuest,
            localMicEnabled = localMicEnabled,
            hasAudioPermission = hasAudioPermission,
            seatMicOn = occupant.isMicOn,
            liveKitStatus = liveKitStatus,
            uid = occupant.uid,
            subscribedAudioUids = subscribedAudioUids,
            remoteMutedAudioUids = remoteMutedAudioUids,
            liveMediaState = liveMediaState
        )
    }
    val isSpeaking = occupant != null && guestMicOn && occupant.uid in activeSpeakerUids
    val guestWantsCamera = occupant != null && LiveRoomStageCoordinator.shouldRenderRemoteOrLocalGuestCamera(
        isVoiceOnly = room.typeEnum.isVoiceOnly,
        isLocalGuest = isLocalGuest,
        localCameraEnabled = localCameraEnabled,
        seatCameraOn = occupant.isCameraOn,
        hasActiveTrack = guestTrack != null
    )
    val showLiveKitVideo = guestWantsCamera && guestTrack != null && (
        liveKitStatus == LiveKitStatus.CONNECTED ||
            liveKitStatus == LiveKitStatus.CONNECTING
        )
    val showLocalFallbackCamera = LiveRoomStageCoordinator.shouldShowLocalCameraBridge(
        isVoiceOnly = room.typeEnum.isVoiceOnly,
        isLocalPublisher = isLocalGuest,
        localCameraEnabled = guestWantsCamera,
        hasCameraPermission = hasCameraPermission,
        hasLiveKitTrack = showLiveKitVideo,
        isAcquiringLocalCamera = isAcquiringLocalCamera,
        liveKitStatus = liveKitStatus
    )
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
        BoxWithConstraints(modifier = Modifier.fillMaxSize().clipToBounds()) {
            val tileMinDim = minOf(maxWidth, maxHeight)
            val tileScale = (tileMinDim.value / 106f).coerceIn(0.68f, 1.18f)
            val isCompactTile = tileMinDim < 96.dp
            val padH = if (isCompactTile) 3.5.dp else 5.dp
            val padV = if (isCompactTile) 2.5.dp else 4.dp
            val centerAvatarSize = (tileMinDim * 0.42f).coerceIn(28.dp, 54.dp)
            val centerRingSize = centerAvatarSize + 6.dp
            val bottomAvatarSize = (19f * tileScale).coerceIn(14f, 22f).dp
            val bottomRingSize = bottomAvatarSize + 3.dp
            val seatIndexFont = (9.5f * tileScale).coerceIn(8.0f, 11f).sp
            val seatCircleSize = (16f * tileScale).coerceIn(13f, 18f).dp
            val seatCircleFont = (8.8f * tileScale).coerceIn(7.2f, 10f).sp
            val nameFont = (10.5f * tileScale).coerceIn(8.5f, 11.8f).sp
            val micIconSize = (11.5f * tileScale).coerceIn(9.5f, 13.5f).dp
            val emptyDecorSize = minOf(sofaIconSize, (tileMinDim * 0.44f).coerceAtLeast(22.dp))

            if (showLiveKitVideo || showLocalFallbackCamera) {
                Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
                    if (showLiveKitVideo && guestTrack != null) {
                        key(room.id, occupant?.uid ?: seatIdx) {
                            LiveKitVideoRendererView(
                                track = guestTrack,
                                mirror = isLocalGuest && useFrontCamera,
                                filterId = if (isLocalGuest) filterId else "none",
                                beautyAdjust = if (isLocalGuest) beautyAdjust else BeautyAdjustState(),
                                fillLightMode = if (isLocalGuest) fillLightMode else "off",
                                participantUid = occupant?.uid.orEmpty(),
                                reconnectionGeneration = reconnectionGeneration,
                                onInitRenderer = onInitLiveKitRenderer,
                                onFirstFrameRendered = onCameraFirstFrameRendered,
                                placeholder = if (occupant != null) {
                                    {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                MicWaveAvatarRing(
                                                    voiceWaveId = voiceWaveId,
                                                    isSpeaking = isSpeaking,
                                                    size = centerRingSize,
                                                    animated = isSpeaking
                                                ) {
                                                    HirayaAvatar(
                                                        imageUrl = occupant.avatarUrl,
                                                        displayName = occupant.displayName,
                                                        size = centerAvatarSize,
                                                        showRing = false
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .size(16.dp)
                                                        .background(Color.Black.copy(alpha = 0.72f), CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(10.dp),
                                                        strokeWidth = 1.6.dp,
                                                        color = HirayaCyan
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else null,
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
                            .padding(horizontal = padH, vertical = padV),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GuestSeatBeansPill(
                            beans = guestBeans,
                            compact = isCompactTile,
                            scale = tileScale,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text(
                            text = "${seatIdx + 1}",
                            fontSize = seatIndexFont,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f)))
                            )
                            .padding(horizontal = padH, vertical = padV),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                    ) {
                        if (occupant != null) {
                            MicWaveAvatarRing(
                                voiceWaveId = voiceWaveId,
                                isSpeaking = isSpeaking,
                                size = bottomRingSize,
                                animated = isSpeaking
                            ) {
                                HirayaAvatar(
                                    imageUrl = occupant.avatarUrl,
                                    displayName = occupant.displayName,
                                    size = bottomAvatarSize,
                                    showRing = false
                                )
                            }
                        }
                        Text(
                            text = occupant?.displayName?.substringBefore(" ").orEmpty(),
                            fontSize = nameFont,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (guestMicOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                            contentDescription = if (guestMicOn) "Mic On" else "Mic Muted",
                            tint = if (guestMicOn) HirayaEmerald else HirayaCrimson,
                            modifier = Modifier.size(micIconSize)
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
                            .padding(horizontal = padH, vertical = padV),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (occupant != null) {
                            GuestSeatBeansPill(
                                beans = guestBeans,
                                compact = isCompactTile,
                                scale = tileScale,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Text(
                                text = "${seatIdx + 1}",
                                fontSize = seatIndexFont,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                softWrap = false
                            )
                        } else {
                            Text(
                                text = "${seatIdx + 1}",
                                fontSize = seatIndexFont,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                softWrap = false
                            )
                            if (isHost) {
                                Box(
                                    modifier = Modifier
                                        .size((20f * tileScale).coerceIn(16f, 24f).dp)
                                        .clickable { onToggleSeatLock(room, seatIdx) },
                                    contentAlignment = Alignment.TopEnd
                                ) {
                                    Icon(
                                        imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                        contentDescription = if (isLocked) "Unlock seat" else "Lock seat",
                                        tint = if (isLocked) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.72f),
                                        modifier = Modifier.size((12f * tileScale).coerceIn(10f, 14f).dp)
                                    )
                                }
                            }
                        }
                    }

                    if (occupant != null) {
                        val guestCamConnecting = guestWantsCamera && (
                            liveKitStatus == LiveKitStatus.CONNECTING ||
                                liveKitStatus == LiveKitStatus.CONNECTED
                            )
                        Box(modifier = Modifier.align(Alignment.Center)) {
                            MicWaveAvatarRing(
                                voiceWaveId = voiceWaveId,
                                isSpeaking = isSpeaking,
                                size = centerRingSize,
                                animated = isSpeaking
                            ) {
                                HirayaAvatar(
                                    imageUrl = occupant.avatarUrl,
                                    displayName = occupant.displayName,
                                    size = centerAvatarSize,
                                    showRing = false
                                )
                            }
                            if (guestCamConnecting) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(16.dp)
                                        .background(Color.Black.copy(alpha = 0.72f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(10.dp),
                                        strokeWidth = 1.6.dp,
                                        color = HirayaCyan
                                    )
                                }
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
                                .padding(horizontal = padH, vertical = padV),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.22f),
                                shape = CircleShape,
                                modifier = Modifier.size(seatCircleSize)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${seatIdx + 1}",
                                        fontSize = seatCircleFont,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Text(
                                text = occupant.displayName.substringBefore(" "),
                                fontSize = nameFont,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (guestMicOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                                contentDescription = if (guestMicOn) "Mic On" else "Mic Muted",
                                tint = if (guestMicOn) HirayaEmerald else HirayaCrimson,
                                modifier = Modifier.size(micIconSize)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .graphicsLayer { alpha = seatDetailAlpha }
                        ) {
                            MicDecorSlotIcon(
                                decorId = micDecorId,
                                isLocked = isLocked,
                                size = emptyDecorSize
                            )
                        }
                    }
                }
            }
            if (occupant != null) {
                SeatReactionBurstOverlay(
                    reaction = activeReaction,
                    avatarSize = centerAvatarSize,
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
            .drawWithCache {
                val topFadeBrush = Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.28f to Color.Black,
                    1.0f to Color.Black
                )
                val rightFadeBrush = Brush.horizontalGradient(
                    0.0f to Color.Black,
                    0.84f to Color.Black,
                    1.0f to Color.Transparent
                )
                onDrawWithContent {
                    drawContent()
                    drawRect(brush = topFadeBrush, blendMode = BlendMode.DstIn)
                    drawRect(brush = rightFadeBrush, blendMode = BlendMode.DstIn)
                }
            },
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Bottom),
        contentPadding = PaddingValues(top = 18.dp, bottom = 2.dp)
    ) {
        item(key = "hiraya_safety_notice") {
            Surface(
                color = Color.Black.copy(alpha = 0.28f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.widthIn(max = 278.dp)
            ) {
                Text(
                    text = "Welcome to HIRAYA Live. Keep conversations respectful and safe. Please follow our community guidelines; our moderation team monitors live content to help protect everyone.",
                    fontSize = 11.5.sp,
                    lineHeight = 15.5.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFFFDE68A).copy(alpha = 0.94f),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                )
            }
        }
        val announcement = room.setupConfig?.announcement.orEmpty()
        val hashtags = room.setupConfig?.hashtags.orEmpty()
        if (announcement.isNotBlank() || hashtags.isNotEmpty()) {
            item(key = "room_setup_notice") {
                Surface(
                    color = Color.Black.copy(alpha = 0.26f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.widthIn(max = 278.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (announcement.isNotBlank()) {
                            Text(
                                text = "News: $announcement",
                                fontSize = 12.5.sp,
                                lineHeight = 16.5.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color.White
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
                                        fontSize = 11.sp,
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
                    color = Color.Black.copy(alpha = 0.24f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.widthIn(max = 278.dp)
                ) {
                    Text(
                        text = "News: Say hi to your viewers!",
                        fontSize = 12.5.sp,
                        lineHeight = 16.5.sp,
                        fontWeight = FontWeight.Normal,
                        style = TextStyle(
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.72f),
                                offset = Offset(0f, 1f),
                                blurRadius = 2.5f
                            )
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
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
                    color = Color.Black.copy(alpha = 0.72f),
                    offset = Offset(0f, 1f),
                    blurRadius = 2.5f
                )

                val inlineMap = remember(msg.id, level, vip, rank, isMsgHost, isMsgAdmin, familyTag, msg.type) {
                    buildMap<String, InlineTextContent> {
                        if (isMsgHost) {
                            put("badge_host", chatBadgeInlineContent("Host", Color(0xFF14B8A6), Color.White, ChatBadgeIconKind.HOST_CROWN))
                        } else if (isMsgAdmin) {
                            put("badge_admin", chatBadgeInlineContent("Admin", HirayaViolet, Color.White, ChatBadgeIconKind.ADMIN_SHIELD))
                        }
                        if (rank != null) {
                            val rankBg = when (rank) {
                                1 -> Color(0xFFFACC15)
                                2 -> Color(0xFF93C5FD)
                                else -> Color(0xFFFDBA74)
                            }
                            put("badge_rank", chatBadgeInlineContent("#${rank} Wk", rankBg, Color(0xFF1A0836), ChatBadgeIconKind.RANK_TROPHY))
                        }
                        put(
                            "badge_lvl",
                            chatBadgeInlineContent(
                                label = "$level",
                                bg = if (level >= 25) Color(0xFF2563EB).copy(alpha = 0.88f) else Color(0xFF334155).copy(alpha = 0.86f),
                                fg = Color.White,
                                iconKind = ChatBadgeIconKind.LEVEL_DIAMOND
                            )
                        )
                        if (vip > 0) {
                            put("badge_vip", chatBadgeInlineContent("VIP $vip", HirayaGold, Color(0xFF1A0836), ChatBadgeIconKind.VIP_STAR))
                        }
                        if (!familyTag.isNullOrBlank()) {
                            put("badge_family", chatBadgeInlineContent(familyTag.take(10), Color(0xFF7C3AED), Color.White, ChatBadgeIconKind.FAMILY_FLAME))
                        }
                        if (msg.type == "gift") {
                            put(
                                "gift_icon",
                                InlineTextContent(
                                    Placeholder(
                                        width = 16.sp,
                                        height = 15.sp,
                                        placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                                    )
                                ) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.CardGiftcard,
                                            contentDescription = null,
                                            tint = HirayaGold,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            )
                        }
                    }
                }

                val senderColor = when {
                    msg.type == "gift" -> HirayaGoldLight
                    isGoldVipHighlight -> Color(0xFFFDE68A)
                    else -> Color(0xFF9BE7F5)
                }
                val bodyText = if (msg.type == "gift") msg.text.trim() else "${msg.giftIcon} ${msg.text}".trim()
                val annotatedBody = buildAnnotatedString {
                    if (isMsgHost) {
                        appendInlineContent("badge_host", "[H]")
                        append(" ")
                    } else if (isMsgAdmin) {
                        appendInlineContent("badge_admin", "[A]")
                        append(" ")
                    }
                    if (rank != null) {
                        appendInlineContent("badge_rank", "[R]")
                        append(" ")
                    }
                    appendInlineContent("badge_lvl", "[L]")
                    append(" ")
                    if (vip > 0) {
                        appendInlineContent("badge_vip", "[V]")
                        append(" ")
                    }
                    if (!familyTag.isNullOrBlank()) {
                        appendInlineContent("badge_family", "[F]")
                        append(" ")
                    }
                    withStyle(SpanStyle(color = senderColor, fontWeight = FontWeight.SemiBold)) {
                        append("${msg.senderName} : ")
                    }
                    if (msg.type == "gift") {
                        appendInlineContent("gift_icon", "[G]")
                        append(" ")
                    }
                    withStyle(
                        SpanStyle(
                            color = if (msg.type == "gift") Color(0xFFFEF08A) else Color.White,
                            fontWeight = FontWeight.Normal
                        )
                    ) {
                        append(bodyText)
                    }
                }

                Surface(
                    color = when {
                        msg.type == "gift" -> Color(0x7A241B0D)
                        isGoldVipHighlight -> Color(0x4759421D)
                        else -> Color.Black.copy(alpha = 0.24f)
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = when {
                        msg.type == "gift" -> BorderStroke(0.5.dp, HirayaGold.copy(alpha = 0.36f))
                        isGoldVipHighlight -> BorderStroke(0.5.dp, Color(0x33FACC15))
                        else -> null
                    },
                    modifier = Modifier.widthIn(max = 278.dp)
                ) {
                    Text(
                        text = annotatedBody,
                        inlineContent = inlineMap,
                        fontSize = 12.5.sp,
                        lineHeight = 16.5.sp,
                        style = TextStyle(shadow = bubbleTextShadow),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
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

private fun chatBadgeInlineContent(
    label: String,
    bg: Color,
    fg: Color,
    iconKind: ChatBadgeIconKind
): InlineTextContent {
    val labelWidthSp = label.sumOf { ch ->
        when {
            ch in "MWOQGBRmw" -> 7.4
            ch in "il1Ijtfr.,:" -> 4.3
            ch.isUpperCase() -> 6.8
            else -> 6.1
        }
    }.toFloat()
    val estimatedWidthSp = (25f + labelWidthSp).coerceAtLeast(31f).sp
    return InlineTextContent(
        placeholder = Placeholder(
            width = estimatedWidthSp,
            height = 16.sp,
            placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.CenterStart
        ) {
            ChatInlineBadge(label = label, bg = bg, fg = fg, iconKind = iconKind)
        }
    }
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
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.5.dp)
        ) {
            when (iconKind) {
                ChatBadgeIconKind.LEVEL_DIAMOND -> {
                    Canvas(modifier = Modifier.size(9.5.dp)) {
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
                        modifier = Modifier.size(10.dp)
                    )
                }
                ChatBadgeIconKind.ADMIN_SHIELD -> {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = Color(0xFFE9D5FF),
                        modifier = Modifier.size(9.5.dp)
                    )
                }
                ChatBadgeIconKind.RANK_TROPHY -> {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = Color(0xFF78350F),
                        modifier = Modifier.size(10.dp)
                    )
                }
                ChatBadgeIconKind.VIP_STAR -> {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFF451A03),
                        modifier = Modifier.size(9.5.dp)
                    )
                }
                ChatBadgeIconKind.FAMILY_FLAME -> {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = Color(0xFFFDE047),
                        modifier = Modifier.size(9.5.dp)
                    )
                }
            }
            Text(
                text = label,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = fg,
                maxLines = 1,
                softWrap = false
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
                color = Color.Black.copy(alpha = 0.46f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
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
                        color = Color.White,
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
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.48f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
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
                                    Text("Say Hi...", fontSize = 13.5.sp, color = Color.White.copy(alpha = 0.62f))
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
                            tint = if (chatInput.isNotBlank()) HirayaLiveCtaCyan else Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Surface(
                color = Color.Black.copy(alpha = 0.42f),
                shape = CircleShape,
                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.18f)),
                modifier = Modifier
                    .size(40.dp)
                    .clickable(onClick = onOpenStickers)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.SentimentSatisfiedAlt,
                        contentDescription = "Stickers",
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Surface(
                color = Color.Black.copy(alpha = 0.42f),
                shape = CircleShape,
                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.18f)),
                modifier = Modifier
                    .size(40.dp)
                    .clickable(onClick = dismissComposer)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close comment input",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    } else {
        // Bigo-style dark translucent circular action icons + Join pill + right-side gift dock
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // 1. Comment Input Circle Icon (expands "Say Hi..." bar on tap)
            Surface(
                color = Color.Black.copy(alpha = 0.34f),
                shape = CircleShape,
                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier
                    .size(38.dp)
                    .clickable { onExpandComposer(true) }
                    .testTag("live_chat_input")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    LiveCommentBubbleIcon(
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // 2. Emoji / Stickers Circle Icon directly beside Comment Input
            Surface(
                color = Color.Black.copy(alpha = 0.34f),
                shape = CircleShape,
                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier
                    .size(38.dp)
                    .clickable(onClick = onOpenStickers)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.SentimentSatisfied,
                        contentDescription = "Open Stickers",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // 3. 3-Line Menu Circle Button directly beside Emoji Icon
            Box {
                Surface(
                    color = Color.Black.copy(alpha = 0.34f),
                    shape = CircleShape,
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .size(38.dp)
                        .clickable(onClick = onOpenMenu)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Open live menu",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                if (pendingRequestsCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 1.dp, end = 1.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444))
                    )
                }
            }

            // 4. Seat quick actions (Join for unseated viewer, Seats sofa for host)
            if (!isHost && !isSeatedGuest && room.maxSeats > 0) {
                Surface(
                    color = Color.Black.copy(alpha = 0.34f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .height(38.dp)
                        .clickable(onClick = onJoinSeatRequest)
                        .testTag("live_join_seat_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        JoinRaiseHandIcon(
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Join",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            } else if (room.maxSeats > 0 && isHost) {
                Box {
                    Surface(
                        color = Color.Black.copy(alpha = 0.34f),
                        shape = CircleShape,
                        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.16f)),
                        modifier = Modifier
                            .size(38.dp)
                            .clickable(onClick = onOpenSeatsOrRequests)
                            .testTag("live_seats_sofa_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            SofaSeatIcon(
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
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
            }

            Spacer(modifier = Modifier.weight(1f))

            // 5. Animated Gift Box Icon
            Surface(
                color = Color.Black.copy(alpha = 0.34f),
                shape = CircleShape,
                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier
                    .size(40.dp)
                    .clickable(onClick = onOpenGift)
                    .testTag("live_gift_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AnimatedGiftBoxIcon(modifier = Modifier.size(34.dp))
                }
            }
        }
    }
}

@Composable
private fun LiveCommentBubbleIcon(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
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
            color = tint,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.32f, h * 0.42f),
            end = Offset(w * 0.68f, h * 0.42f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.32f, h * 0.58f),
            end = Offset(w * 0.57f, h * 0.58f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun JoinRaiseHandIcon(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val handTint = tint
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
                    Color(0xFFF3C35F),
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
                .size(21.dp)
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
                    listOf(Color(0xFFF59E0B), Color(0xFFD97706), Color(0xFF92400E))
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
                    listOf(Color(0xFF78350F), Color(0xFF451A03), Color(0xFF1C1208))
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
                brush = Brush.horizontalGradient(listOf(Color(0xFFFDE047), Color(0xFFF59E0B)))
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
                brush = Brush.horizontalGradient(listOf(Color(0xFFB45309), Color(0xFF78350F)))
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
                    listOf(Color(0xFFFEF08A), Color(0xFFFACC15), Color(0xFFD97706))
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
