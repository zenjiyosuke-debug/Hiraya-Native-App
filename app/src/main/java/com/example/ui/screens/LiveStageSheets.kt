package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import androidx.compose.material3.BottomSheetDefaults
import com.example.core.TimeUtils
import com.example.data.catalog.HirayaCatalogs
import com.example.data.domain.RoomDailyTaskEngine
import com.example.data.model.BeautyAdjustState
import com.example.data.model.GiftTransaction
import com.example.data.model.HirayaEvent
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomSeat
import com.example.ui.components.BeautyFilterControlPanel
import com.example.data.model.LiveRoomSetupConfig
import com.example.data.model.LiveRoomViewer
import com.example.data.model.LiveSeatRequest
import com.example.data.model.MysteryPackRevealResult
import com.example.data.model.RoomDailyTaskClaim
import com.example.data.model.RoomDailyTaskConfig
import com.example.data.model.RoomDailyTaskContributor
import com.example.data.model.RoomDailyTaskCycle
import com.example.data.model.RoomDailyTaskDoc
import com.example.data.model.RoomRegularTaskDef
import com.example.data.model.RoomTaskMilestoneConfig
import com.example.data.model.RoomTaskRarity
import com.example.data.model.RoomTaskRewardHistoryEntry
import com.example.data.model.RoomTaskRewardTypes
import com.example.data.model.UserAccount
import com.example.data.repository.YouTubeSearchResult
import com.example.ui.components.AnimatedWebpEmoji
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.HirayaImage
import com.example.ui.components.NeonBorderCard
import com.example.ui.components.SEAT_ANIMATED_EMOJIS
import com.example.ui.components.SeatAnimatedEmojiPreset
import com.example.ui.components.SyncImmersiveDialogWindow
import com.example.ui.components.immersiveDialogProperties
import com.example.ui.components.stableModalBottomSheetWindowInsets
import com.example.R
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaCardDark
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaCyan
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaGoldLight
import com.example.ui.theme.HirayaInnerPanel
import com.example.ui.theme.HirayaLiveCtaCyan
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaObsidian
import com.example.ui.theme.HirayaPink
import com.example.ui.theme.HirayaSkyBlue
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextPrimary
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletBright
import com.example.ui.theme.HirayaVioletMid
import com.example.ui.theme.HirayaVioletSoft
import com.example.ui.theme.HirayaVoid
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.sin

private data class MenuToolItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val active: Boolean = false,
    val badge: String? = null,
    val testTagName: String? = null,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ThreeLineMenuBottomSheet(
    room: LiveRoom,
    isHost: Boolean,
    isRoomAdmin: Boolean = false,
    isSeatedGuest: Boolean,
    canManageYouTube: Boolean,
    micEnabled: Boolean,
    cameraEnabled: Boolean,
    pendingRequestsCount: Int,
    hasActiveBeautyOrEffect: Boolean,
    onDismiss: () -> Unit,
    onToggleMic: () -> Unit,
    onToggleCamera: () -> Unit,
    onFlipCamera: () -> Unit,
    onOpenSeats: () -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenStickers: () -> Unit,
    onOpenYouTube: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenRankings: () -> Unit,
    onOpenViewers: () -> Unit,
    onMinimize: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val roomTools = buildList {
        if (isHost || isSeatedGuest) {
            add(
                MenuToolItem(
                    id = "mic",
                    label = if (micEnabled) "Mic On" else "Muted",
                    icon = if (micEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                    active = micEnabled,
                    onClick = { onToggleMic(); onDismiss() }
                )
            )
            if (!room.typeEnum.isVoiceOnly) {
                add(
                    MenuToolItem(
                        id = "cam",
                        label = if (cameraEnabled) "Cam On" else "Cam Off",
                        icon = if (cameraEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                        active = cameraEnabled,
                        onClick = { onToggleCamera(); onDismiss() }
                    )
                )
                if (cameraEnabled) {
                    add(
                        MenuToolItem(
                            id = "flip",
                            label = "Flip Cam",
                            icon = Icons.Rounded.Cameraswitch,
                            onClick = { onFlipCamera(); onDismiss() }
                        )
                    )
                }
            }
        }
        if (room.maxSeats > 0 && (isHost || isRoomAdmin)) {
            add(
                MenuToolItem(
                    id = "seats",
                    label = "Seats",
                    icon = Icons.Rounded.Group,
                    badge = if (pendingRequestsCount > 0) "$pendingRequestsCount" else null,
                    onClick = { onDismiss(); onOpenSeats() }
                )
            )
        }
        if (!room.typeEnum.isVoiceOnly) {
            add(
                MenuToolItem(
                    id = "beauty",
                    label = "Filter & FX",
                    icon = Icons.Rounded.AutoFixHigh,
                    active = hasActiveBeautyOrEffect,
                    onClick = { onDismiss(); onOpenCustomize() }
                )
            )
        } else {
            add(
                MenuToolItem(
                    id = "effects",
                    label = "Stage FX",
                    icon = Icons.Rounded.AutoAwesome,
                    active = hasActiveBeautyOrEffect,
                    onClick = { onDismiss(); onOpenCustomize() }
                )
            )
        }
        add(
            MenuToolItem(
                id = "stickers",
                label = "Stickers",
                icon = Icons.Rounded.SentimentSatisfiedAlt,
                onClick = { onDismiss(); onOpenStickers() }
            )
        )
    }

    val otherTools = buildList {
        if (canManageYouTube) {
            add(
                MenuToolItem(
                    id = "youtube",
                    label = "YouTube",
                    icon = Icons.Rounded.PlayCircle,
                    testTagName = "live_youtube_button",
                    onClick = { onDismiss(); onOpenYouTube() }
                )
            )
        }
        add(
            MenuToolItem(
                id = "tasks",
                label = "Daily Tasks",
                icon = Icons.Rounded.Star,
                onClick = { onDismiss(); onOpenTasks() }
            )
        )
        add(
            MenuToolItem(
                id = "rankings",
                label = "Rankings",
                icon = Icons.Rounded.Leaderboard,
                onClick = { onDismiss(); onOpenRankings() }
            )
        )
        add(
            MenuToolItem(
                id = "viewers",
                label = "Viewers",
                icon = Icons.Rounded.People,
                onClick = { onDismiss(); onOpenViewers() }
            )
        )
        add(
            MenuToolItem(
                id = "minimize",
                label = "Minimize",
                icon = Icons.Rounded.Minimize,
                onClick = { onDismiss(); onMinimize() }
            )
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        contentColor = Color(0xFF0F172A),
        dragHandle = null,
        contentWindowInsets = { stableModalBottomSheetWindowInsets() }
    ) {
        SyncImmersiveDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Stage Tools",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = room.title.ifBlank { room.hostName },
                        fontSize = 11.5.sp,
                        color = Color(0xFF64748B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close menu", tint = Color(0xFF475569))
                }
            }

            MenuToolSection("Room Tools", roomTools)
            MenuToolSection("Other & Stage Tools", otherTools)
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun MenuToolSection(
    title: String,
    itemsList: List<MenuToolItem>
) {
    if (itemsList.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF475569)
        )
        itemsList.chunked(5).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowItems.forEach { tool ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = tool.onClick)
                            .then(
                                if (tool.testTagName != null) Modifier.testTag(tool.testTagName) else Modifier
                            )
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box {
                            Surface(
                                color = if (tool.active) HirayaViolet.copy(alpha = 0.12f) else Color.White,
                                shape = CircleShape,
                                border = BorderStroke(
                                    1.dp,
                                    if (tool.active) HirayaViolet else Color(0xFFE2E8F0)
                                ),
                                shadowElevation = 1.dp,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = tool.icon,
                                        contentDescription = tool.label,
                                        tint = if (tool.active) HirayaViolet else Color(0xFF0F172A),
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                            if (!tool.badge.isNullOrBlank()) {
                                Surface(
                                    color = HirayaCrimson,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .align(Alignment.TopEnd)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = tool.badge,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = tool.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF334155),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                repeat(5 - rowItems.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GuestSeatSelfControlSheet(
    room: LiveRoom,
    seat: LiveRoomSeat,
    micEnabled: Boolean,
    cameraEnabled: Boolean,
    hasCameraPermission: Boolean,
    onDismiss: () -> Unit,
    onToggleMic: () -> Unit,
    onToggleCamera: () -> Unit,
    onFlipCamera: () -> Unit,
    onLeaveSeat: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val camActive = cameraEnabled && hasCameraPermission
    val seatTools = buildList {
        add(
            MenuToolItem(
                id = "guest_mic",
                label = if (micEnabled) "Mic On" else "Mic Off",
                icon = if (micEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                active = micEnabled,
                testTagName = "guest_seat_mic_toggle",
                onClick = { onToggleMic() }
            )
        )
        if (!room.typeEnum.isVoiceOnly) {
            add(
                MenuToolItem(
                    id = "guest_cam",
                    label = if (camActive) "Cam On" else "Cam Off",
                    icon = if (camActive) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                    active = camActive,
                    testTagName = "guest_seat_camera_toggle",
                    onClick = { onToggleCamera() }
                )
            )
            if (camActive) {
                add(
                    MenuToolItem(
                        id = "guest_flip_cam",
                        label = "Flip Cam",
                        icon = Icons.Rounded.Cameraswitch,
                        testTagName = "guest_seat_flip_camera",
                        onClick = { onFlipCamera() }
                    )
                )
            }
        }
        add(
            MenuToolItem(
                id = "guest_leave_seat",
                label = "Leave Seat",
                icon = Icons.AutoMirrored.Rounded.ExitToApp,
                active = false,
                testTagName = "guest_seat_leave_button",
                onClick = {
                    onDismiss()
                    onLeaveSeat()
                }
            )
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        contentColor = Color(0xFF0F172A),
        dragHandle = null,
        contentWindowInsets = { stableModalBottomSheetWindowInsets() }
    ) {
        SyncImmersiveDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "My Seat Controls",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = "Seat #${seat.seatIndex + 1} · ${seat.displayName}",
                        fontSize = 11.5.sp,
                        color = Color(0xFF64748B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close seat controls", tint = Color(0xFF475569))
                }
            }

            MenuToolSection("Mic & Camera", seatTools)
            Spacer(Modifier.height(4.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LiveStickersBottomSheet(
    onDismiss: () -> Unit,
    onPickSeatEmoji: (SeatAnimatedEmojiPreset) -> Unit = {}
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        contentColor = Color(0xFF0F172A),
        dragHandle = null,
        contentWindowInsets = { stableModalBottomSheetWindowInsets() }
    ) {
        SyncImmersiveDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(top = 10.dp, bottom = 16.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 4.dp)
                        .background(Color(0xFFCBD5E1), CircleShape)
                )
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(204.dp)
                    .background(Color.White)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(SEAT_ANIMATED_EMOJIS, key = { it.id }) { preset ->
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onPickSeatEmoji(preset)
                                onDismiss()
                            }
                            .testTag("seat_emoji_item_${preset.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedWebpEmoji(
                            resId = preset.drawableRes,
                            contentDescription = preset.label,
                            modifier = Modifier.size(36.dp),
                            animated = false
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RoomStageCustomizeSheet(
    isHost: Boolean = false,
    room: LiveRoom? = null,
    isVoiceOnly: Boolean,
    filterId: String,
    beautyAdjust: BeautyAdjustState = resolveBeautyPreset(filterId).defaultAdjustState(),
    fillLightMode: String,
    effectId: String,
    onSelectFilter: (String) -> Unit,
    onUpdateBeautyAdjust: (BeautyAdjustState) -> Unit = {},
    onSelectFillLight: (String) -> Unit,
    onSelectEffect: (String) -> Unit,
    onUpdateRoomSetup: (LiveRoom, LiveRoomSetupConfig) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    val activeSetup = room?.setupConfig ?: LiveRoomSetupConfig()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        contentColor = Color(0xFF0F172A),
        scrimColor = if (!isVoiceOnly) Color.Black.copy(alpha = 0.16f) else BottomSheetDefaults.ScrimColor,
        contentWindowInsets = { stableModalBottomSheetWindowInsets() }
    ) {
        SyncImmersiveDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Stage Customize & Effects", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0F172A))

            if (isHost && room != null && room.maxSeats > 0) {
                Text("Room Theme (Synced Live)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB45309))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HirayaCatalogs.LIVE_THEMES.forEach { preset ->
                        val active = activeSetup.baseThemeId == preset.id
                        ClickBouncePresetBox(
                            onClick = {
                                val updated = activeSetup.copy(
                                    backgroundId = preset.drawableKey,
                                    micDecorId = preset.defaultMicDecorId,
                                    audioLayout = if (isVoiceOnly) preset.defaultAudioLayout else activeSetup.audioLayout,
                                    voiceWaveId = preset.defaultVoiceWaveId
                                ).withThemeAndPartner(preset.id, preset.defaultPartnerSeatStyle)
                                onUpdateRoomSetup(room, updated)
                            }
                        ) {
                            Surface(
                                color = if (active) HirayaViolet else Color(0xFFF8FAFC),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (active) HirayaViolet else Color(0xFFE2E8F0))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MicDecorSlotIcon(decorId = preset.defaultMicDecorId, isLocked = false, size = 18.dp)
                                    Text(
                                        preset.name,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) Color.White else Color(0xFF0F172A)
                                    )
                                }
                            }
                        }
                    }
                }

                if (isVoiceOnly) {
                    Text("Stage Layout (Synced Live)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HirayaCatalogs.VOICE_LAYOUTS.forEach { (layoutId, label) ->
                            val active = activeSetup.audioLayout == layoutId
                            ClickBouncePresetBox(
                                onClick = {
                                    onUpdateRoomSetup(room, activeSetup.copy(audioLayout = layoutId))
                                }
                            ) {
                                Surface(
                                    color = if (active) HirayaViolet else Color(0xFFF8FAFC),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (active) HirayaViolet else Color(0xFFE2E8F0))
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) Color.White else Color(0xFF0F172A),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text("Partner Seat", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            "none" to "Off",
                            "pink_heart" to "Pink Heartbeat",
                            "white_ecg" to "White ECG"
                        ).forEach { (styleId, label) ->
                            val active = activeSetup.partnerSeatStyle == styleId
                            ClickBouncePresetBox(
                                onClick = {
                                    val targetLayout = if (styleId != "none" &&
                                        activeSetup.audioLayout != "audio_9_pyramid" &&
                                        activeSetup.audioLayout != "audio_9_circle"
                                    ) {
                                        "audio_9_pyramid"
                                    } else {
                                        activeSetup.audioLayout
                                    }
                                    onUpdateRoomSetup(
                                        room,
                                        activeSetup.copy(audioLayout = targetLayout).withThemeAndPartner(newPartnerStyle = styleId)
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    color = if (active) HirayaViolet else Color(0xFFF8FAFC),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (active) HirayaViolet else Color(0xFFE2E8F0)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        PartnerHeartbeatConnector(
                                            style = styleId,
                                            modifier = Modifier.width(30.dp).height(16.dp)
                                        )
                                        Text(
                                            label,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (active) Color.White else Color(0xFF0F172A),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Text("Mic Decor (Circle+, Sofa+, Heart+)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    HirayaCatalogs.MIC_DECORS.forEach { (id, label) ->
                        val active = activeSetup.micDecorId == id
                        ClickBouncePresetBox(
                            onClick = {
                                onUpdateRoomSetup(room, activeSetup.copy(micDecorId = id))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                color = if (active) HirayaViolet else Color(0xFFF8FAFC),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (active) HirayaViolet else Color(0xFFE2E8F0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    MicDecorSlotIcon(decorId = id, isLocked = false, size = 28.dp)
                                    Text(
                                        label,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) Color.White else Color(0xFF0F172A)
                                    )
                                }
                            }
                        }
                    }
                }

                Text("Voice Waves", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HirayaCatalogs.VOICE_WAVES.forEach { (id, label) ->
                        val active = activeSetup.voiceWaveId == id
                        ClickBouncePresetBox(
                            onClick = {
                                onUpdateRoomSetup(room, activeSetup.copy(voiceWaveId = id))
                            }
                        ) {
                            Surface(
                                color = if (active) HirayaViolet else Color(0xFFF8FAFC),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (active) HirayaViolet else Color(0xFFE2E8F0))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    MicWaveAvatarRing(
                                        voiceWaveId = id,
                                        isSpeaking = active,
                                        size = 34.dp,
                                        animated = active
                                    ) {
                                        HirayaAvatar(
                                            imageUrl = room.hostAvatar,
                                            displayName = room.hostName,
                                            size = 26.dp,
                                            showRing = false
                                        )
                                    }
                                    Text(
                                        label,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) Color.White else Color(0xFF0F172A)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!isVoiceOnly) {
                BeautyFilterControlPanel(
                    filterId = filterId,
                    beautyAdjust = beautyAdjust,
                    fillLightMode = fillLightMode,
                    onSelectPreset = { preset ->
                        onSelectFilter(preset.id)
                        onUpdateBeautyAdjust(preset.defaultAdjustState())
                    },
                    onUpdateAdjust = onUpdateBeautyAdjust,
                    onSelectFillLight = onSelectFillLight,
                    title = "Beauty & Preset Filters",
                    lightTheme = true
                )
            }

            Text("Stage Effects", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LIVE_MAGIC_EFFECTS.forEach { preset ->
                    val active = effectId == preset.id
                    ClickBouncePresetBox(onClick = { onSelectEffect(preset.id) }) {
                        Surface(
                            color = if (active) HirayaViolet else Color(0xFFF8FAFC),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (active) preset.accentColor else Color(0xFFE2E8F0))
                        ) {
                            Text(
                                text = preset.label,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) Color.White else Color(0xFF0F172A)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LiveViewersSheet(
    viewers: List<LiveRoomViewer>,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        contentColor = Color(0xFF0F172A),
        contentWindowInsets = { stableModalBottomSheetWindowInsets() }
    ) {
        SyncImmersiveDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Room Viewers (${viewers.size})",
                style = MaterialTheme.typography.titleLarge.copy(color = Color(0xFF0F172A), fontWeight = FontWeight.Bold)
            )
            LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(viewers, key = { it.uid }) { v ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HirayaAvatar(v.avatarUrl, v.displayName, size = 40.dp, role = v.familyRole, isOnline = true)
                        Column {
                            Text(v.displayName, style = MaterialTheme.typography.titleSmall.copy(color = Color(0xFF0F172A)))
                            Text("Lv.${v.userLevel} · VIP ${v.vipLevel}", style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF64748B)))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LiveSeatRequestsSheet(
    room: LiveRoom,
    isHost: Boolean,
    canManageSeats: Boolean = isHost,
    seats: List<LiveRoomSeat>,
    seatRequests: List<LiveSeatRequest>,
    onToggleSeatLock: (LiveRoom, Int) -> Unit,
    onUpdateSeatCount: (LiveRoom, Int) -> Unit = { _, _ -> },
    onUpdateSeatJoinMode: (LiveRoom, String) -> Unit = { _, _ -> },
    onApproveSeatRequest: (LiveRoom, LiveSeatRequest) -> Unit = { _, _ -> },
    onDeclineSeatRequest: (String, LiveSeatRequest) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    val activeBoxPreset = when {
        room.maxSeats <= 3 -> 4
        room.maxSeats <= 5 -> 6
        room.maxSeats <= 8 -> 9
        else -> 12
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        contentColor = Color(0xFF0F172A),
        contentWindowInsets = { stableModalBottomSheetWindowInsets() }
    ) {
        SyncImmersiveDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Seats & Guest Requests (${seatRequests.size})",
                style = MaterialTheme.typography.titleLarge.copy(color = Color(0xFF0F172A), fontWeight = FontWeight.Bold)
            )

            if (canManageSeats && room.maxSeats > 0) {
                Text("Seat Join Mode", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("open" to "Open Mode (Auto Prompt)", "invitation" to "Invitation Mode (Approval)").forEach { (mode, label) ->
                        val selected = room.seatJoinMode == mode
                        Surface(
                            color = if (selected) HirayaViolet else Color(0xFFF8FAFC),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selected) HirayaViolet else Color(0xFFE2E8F0)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onUpdateSeatJoinMode(room, mode) }
                                .testTag("live_seat_mode_$mode")
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else Color(0xFF0F172A),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            if (isHost && (!room.typeEnum.isVoiceOnly || !room.youtubeVideo?.videoId.isNullOrBlank())) {
                Text("Seat Box Grid Slots", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(4, 6, 9, 12).forEach { totalBoxes ->
                        val selected = activeBoxPreset == totalBoxes
                        Surface(
                            color = if (selected) HirayaViolet else Color(0xFFF8FAFC),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selected) HirayaViolet else Color(0xFFE2E8F0)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clickable { onUpdateSeatCount(room, totalBoxes) }
                                .testTag("live_seat_count_$totalBoxes")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StudioSeatsArmchairIcon(
                                    tint = if (selected) Color.White else Color(0xFF334155),
                                    strokeDp = 1.5.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "$totalBoxes",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else Color(0xFF0F172A)
                                )
                            }
                        }
                    }
                }
            }

            if (canManageSeats && room.maxSeats > 0) {
                Text("Seat Locks (Tap to toggle)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (0 until room.maxSeats).forEach { idx ->
                        val locked = idx in room.lockedSeats
                        val occupied = seats.any { it.seatIndex == idx }
                        Surface(
                            color = if (locked) Color(0xFFFEF2F2) else Color(0xFFF8FAFC),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (locked) HirayaCrimson else Color(0xFFE2E8F0)),
                            modifier = Modifier.clickable(enabled = !occupied) { onToggleSeatLock(room, idx) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = null,
                                    tint = if (locked) HirayaCrimson else Color(0xFF059669),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (occupied) "Seat ${idx + 1} (Busy)" else "Seat ${idx + 1}",
                                    fontSize = 11.sp,
                                    color = if (locked) Color(0xFF991B1B) else Color(0xFF0F172A),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            if (seatRequests.isEmpty()) {
                Text("No pending guest requests.", style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF64748B)))
            } else {
                seatRequests.forEach { req ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HirayaAvatar(req.avatarUrl, req.displayName, size = 38.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(req.displayName, style = MaterialTheme.typography.titleSmall.copy(color = Color(0xFF0F172A)))
                            Text("Requested ${req.requestMode} seat", style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF64748B)))
                        }
                        if (canManageSeats) {
                            OutlinedButton(
                                onClick = { onDeclineSeatRequest(room.id, req) },
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                modifier = Modifier.testTag("decline_seat_req_${req.uid}")
                            ) {
                                Text("Reject", fontSize = 11.sp, color = Color(0xFF0F172A))
                            }
                            Button(
                                onClick = { onApproveSeatRequest(room, req) },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = HirayaEmerald, contentColor = Color(0xFF042216)),
                                modifier = Modifier.testTag("approve_seat_req_${req.uid}")
                            ) {
                                Text("Approve", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

private val WEEKLY_ROOM_REWARD_DAYS = listOf(
    "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
)

private fun currentManilaWeekdayIndex(): Int {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Manila"))
    return when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> 0
        Calendar.TUESDAY -> 1
        Calendar.WEDNESDAY -> 2
        Calendar.THURSDAY -> 3
        Calendar.FRIDAY -> 4
        Calendar.SATURDAY -> 5
        Calendar.SUNDAY -> 6
        else -> 0
    }
}

private fun formatDailyCountdown(remainingMs: Long): String {
    val totalSec = (remainingMs / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LiveDailyTasksSheet(
    room: LiveRoom,
    dailyTask: RoomDailyTaskDoc?,
    initialTab: Int = 1,
    seatsCount: Int = 0,
    giftTransactions: List<GiftTransaction> = emptyList(),
    otherLiveRooms: List<LiveRoom> = emptyList(),
    isHost: Boolean = false,
    isSeatedGuest: Boolean = false,
    account: UserAccount? = null,
    taskConfig: RoomDailyTaskConfig = RoomDailyTaskConfig(),
    taskCycle: RoomDailyTaskCycle? = null,
    historicalCycles: List<RoomDailyTaskCycle> = emptyList(),
    contributors: List<RoomDailyTaskContributor> = emptyList(),
    userClaims: List<RoomDailyTaskClaim> = emptyList(),
    rewardHistory: List<RoomTaskRewardHistoryEntry> = emptyList(),
    onOpenGift: () -> Unit = {},
    onJoinSeat: () -> Unit = {},
    onNavigateToRoom: (LiveRoom) -> Unit = {},
    onClaimContributorMilestone: (RoomDailyTaskCycle, RoomTaskMilestoneConfig) -> Unit = { _, _ -> },
    onClaimOwnerBonus: (RoomDailyTaskCycle, RoomTaskMilestoneConfig) -> Unit = { _, _ -> },
    onClaimRegularTask: (RoomDailyTaskCycle, RoomRegularTaskDef, Int) -> Unit = { _, _, _ -> },
    onLoadMoreContributors: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var showRulesNote by remember { mutableStateOf(false) }

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMs = System.currentTimeMillis()
        }
    }

    val cycleWindow = remember(
        nowMs / 1000L,
        taskConfig.timezoneId,
        taskConfig.resetHour,
        taskConfig.resetMinute,
        taskConfig.claimWindowHours
    ) {
        RoomDailyTaskEngine.computeCycleWindow(
            nowMs = nowMs,
            timezoneId = taskConfig.timezoneId,
            resetHour = taskConfig.resetHour,
            resetMinute = taskConfig.resetMinute,
            claimWindowHours = taskConfig.claimWindowHours
        )
    }

    val effectiveCycle = remember(taskCycle, room, dailyTask, cycleWindow, taskConfig) {
        taskCycle ?: RoomDailyTaskEngine.newEmptyCycle(
            roomId = room.id,
            hostUid = room.hostUid,
            roomType = room.roomType,
            window = cycleWindow,
            isDisabledByPunishment = room.isRestricted,
            punishmentReason = if (room.isRestricted) "Room restricted by moderation." else ""
        ).let { base ->
            val legacyBeans = dailyTask?.beansReceived ?: 0
            val legacyGivers = dailyTask?.uniqueGiversCount ?: 0
            val legacyGuests = dailyTask?.uniqueGuestsCount ?: 0
            val totalPts = legacyBeans * taskConfig.pointsPerBean +
                legacyGivers * taskConfig.giverPointPerUniqueUid +
                legacyGuests * taskConfig.micPointPerUniqueUid
            base.copy(
                beansReceived = legacyBeans,
                beansPoints = legacyBeans * taskConfig.pointsPerBean,
                uniqueGiversCount = legacyGivers,
                giverPoints = legacyGivers * taskConfig.giverPointPerUniqueUid,
                uniqueGuestsCount = legacyGuests,
                micPoints = legacyGuests * taskConfig.micPointPerUniqueUid,
                totalPoints = totalPts,
                currentLevel = taskConfig.milestones.count { totalPts >= it.threshold }
            )
        }
    }

    val currentUid = account?.uid.orEmpty()
    val claimedIds = remember(userClaims) { userClaims.map { it.id }.toSet() }

    val metrics = remember(room.id, dailyTask, giftTransactions, seatsCount, effectiveCycle, taskConfig, currentUid, claimedIds) {
        computeLiveDailyTaskMetrics(
            room = room,
            dailyTask = dailyTask,
            giftTransactions = giftTransactions,
            seatedGuestCount = seatsCount,
            taskCycle = effectiveCycle,
            taskConfig = taskConfig,
            currentUid = currentUid,
            claimedIds = claimedIds
        )
    }

    val sortedMilestones = remember(taskConfig.milestones) {
        taskConfig.milestones.sortedBy { it.level }
    }
    val nextMilestone = remember(effectiveCycle.totalPoints, taskConfig.milestones) {
        RoomDailyTaskEngine.nextMilestone(effectiveCycle, taskConfig)
    }
    val progressFraction by animateFloatAsState(
        targetValue = RoomDailyTaskEngine.progressFractionToNext(effectiveCycle, taskConfig),
        animationSpec = tween(durationMillis = 420),
        label = "room_task_progress"
    )

    val rankedHeatRooms = remember(room, otherLiveRooms) {
        (listOf(room) + otherLiveRooms)
            .distinctBy { it.id }
            .sortedByDescending { it.heatScore * 10L + it.diamondScore }
    }
    val currentRoomHeatRank = remember(rankedHeatRooms, room.id) {
        (rankedHeatRooms.indexOfFirst { it.id == room.id } + 1).coerceAtLeast(1)
    }

    val myContribution = remember(contributors, currentUid) {
        contributors.firstOrNull { it.uid == currentUid }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        contentColor = Color(0xFF0F172A),
        dragHandle = null,
        contentWindowInsets = { stableModalBottomSheetWindowInsets() }
    ) {
        SyncImmersiveDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
        ) {
            // Top Sheet Navigation Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("Showdown", "Daily Task", "Real-time Heat List").forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable {
                                    selectedTab = idx
                                    showRulesNote = false
                                }
                                .padding(vertical = 4.dp)
                                .testTag("live_tasks_tab_$idx")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 14.5.sp,
                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (active) Color(0xFFB45309) else Color(0xFF64748B),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (idx == 1 && metrics.hasUnclaimedReward) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFD97706))
                                    )
                                }
                                if (idx == 2 && active) {
                                    HeatEqualizerBarsIcon(modifier = Modifier.size(width = 13.dp, height = 13.dp))
                                }
                            }
                            Spacer(Modifier.height(5.dp))
                            Box(
                                modifier = Modifier
                                    .width(22.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (active) Color(0xFFD97706) else Color.Transparent)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("live_tasks_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = Color(0xFF0F172A),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 1.dp)

            when (selectedTab) {
                // TAB 0: Showdown
                0 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 560.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                HirayaViolet.copy(alpha = 0.08f),
                                                Color.White,
                                                Color(0xFFFEF3C7).copy(alpha = 0.7f)
                                            )
                                        )
                                    )
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = room.activeEventTitle.ifBlank { "Room Contribution Showdown" },
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF0F172A)
                                    )
                                    Text(
                                        text = "Send gifts and join active mic seats to unlock room milestone rewards and Mystery Gift Packs.",
                                        fontSize = 12.sp,
                                        color = Color(0xFF475569)
                                    )
                                }
                                DailyTaskHexEmblem(modifier = Modifier.size(56.dp))
                            }
                        }

                        Surface(
                            color = Color(0xFFF8FAFC),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        HirayaAvatar(
                                            imageUrl = room.hostAvatar,
                                            displayName = room.hostName,
                                            size = 42.dp,
                                            showRing = false
                                        )
                                        Column {
                                            Text(
                                                text = room.hostName,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF0F172A)
                                            )
                                            Text(
                                                text = "Room Rank #$currentRoomHeatRank · ${room.typeEnum.label}",
                                                fontSize = 11.5.sp,
                                                color = Color(0xFFB45309),
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    Surface(
                                        color = Color.White,
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, Color(0xFFFDE68A))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            HeaderHeatFlameIcon(modifier = Modifier.size(14.dp))
                                            Text(
                                                text = formatCompactLiveCount(room.heatScore),
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFFB45309)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TaskMetricMini("Daily Points", formatCompactLiveCount(effectiveCycle.totalPoints), Modifier.weight(1f))
                                    TaskMetricMini("Beans", formatCompactLiveCount(effectiveCycle.beansReceived), Modifier.weight(1f))
                                    TaskMetricMini("Task Level", "Lv.${effectiveCycle.currentLevel}", Modifier.weight(1f))
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { selectedTab = 1 },
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, Color(0xFF0284C7)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "Daily Missions",
                                            color = Color(0xFF0284C7),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        )
                                    }
                                    Button(
                                        onClick = { selectedTab = 2 },
                                        shape = RoundedCornerShape(999.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = HirayaViolet),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "Heat Ranking",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }

                // TAB 1: Production Room Daily Tasks & Contribution Rewards
                1 -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 380.dp, max = 620.dp)
                            .padding(horizontal = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item { Spacer(Modifier.height(4.dp)) }

                        // Punishment / Restriction Warning Banner
                        if (effectiveCycle.isDisabledByPunishment || room.isRestricted) {
                            item {
                                Surface(
                                    color = Color(0xFFFEF2F2),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, HirayaCrimson.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("room_task_punishment_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Warning,
                                            contentDescription = "Restricted",
                                            tint = HirayaCrimson,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Room Daily Tasks Disabled",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF991B1B)
                                            )
                                            Text(
                                                text = effectiveCycle.punishmentReason.ifBlank {
                                                    "This room cycle is restricted due to moderation or policy violation."
                                                },
                                                fontSize = 11.5.sp,
                                                color = Color(0xFF7F1D1D)
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (!RoomDailyTaskEngine.isRoomEligible(room, taskConfig)) {
                            item {
                                Surface(
                                    color = Color(0xFFF8FAFC),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.Info, contentDescription = "Info", tint = Color(0xFF0284C7))
                                        Text(
                                            text = if (!taskConfig.isEnabled) "Room Daily Tasks are currently paused by platform admin."
                                            else "Room Daily Tasks are not enabled for room type '${room.roomType}'.",
                                            fontSize = 12.sp,
                                            color = Color(0xFF475569)
                                        )
                                    }
                                }
                            }
                        }

                        // Hero Progress Card
                        item {
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, HirayaViolet.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    HirayaViolet.copy(alpha = 0.08f),
                                                    Color(0xFFF8FAFC)
                                                )
                                            )
                                        )
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Surface(
                                                    color = Color(0xFFFEF3C7),
                                                    shape = RoundedCornerShape(999.dp),
                                                    border = BorderStroke(1.dp, Color(0xFFF59E0B))
                                                ) {
                                                    Text(
                                                        text = "Lv.${effectiveCycle.currentLevel}",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Color(0xFFB45309),
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                    )
                                                }
                                                Text(
                                                    text = "Room Contribution Points",
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFF475569)
                                                )
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = formatTaskNumber(effectiveCycle.totalPoints),
                                                fontSize = 28.sp,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF0F172A),
                                                modifier = Modifier.testTag("room_task_total_points")
                                            )
                                            Text(
                                                text = if (nextMilestone != null) {
                                                    val needed = (nextMilestone.threshold - effectiveCycle.totalPoints).coerceAtLeast(0)
                                                    "Next: Lv.${nextMilestone.level} (${formatTaskNumber(nextMilestone.threshold)} pts · ${formatTaskNumber(needed)} to go)"
                                                } else {
                                                    "All ${sortedMilestones.size} daily milestones unlocked!"
                                                },
                                                fontSize = 11.5.sp,
                                                color = Color(0xFF0284C7),
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            IconButton(
                                                onClick = { showRulesNote = !showRulesNote },
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .testTag("room_task_rules_toggle")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Info,
                                                    contentDescription = "Task rules",
                                                    tint = Color(0xFF475569)
                                                )
                                            }
                                            DailyTaskHexEmblem(modifier = Modifier.size(48.dp))
                                        }
                                    }

                                    LinearProgressIndicator(
                                        progress = { progressFraction },
                                        color = Color(0xFFD97706),
                                        trackColor = Color(0xFFE2E8F0),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(9.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Schedule,
                                                contentDescription = "Daily reset countdown",
                                                tint = Color(0xFFD97706),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Resets in ${formatDailyCountdown(cycleWindow.countdownMs)} (${taskConfig.timezoneId})",
                                                fontSize = 11.sp,
                                                fontFamily = JetBrainsMonoFamily,
                                                color = Color(0xFF475569)
                                            )
                                        }
                                        if (myContribution != null) {
                                            Text(
                                                text = "You: +${formatTaskNumber(myContribution.totalPoints)} pts",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF059669)
                                            )
                                        }
                                    }

                                    AnimatedVisibility(visible = showRulesNote) {
                                        Surface(
                                            color = Color.White,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "Contribution Formulas & Rules",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFB45309)
                                                )
                                                Text(
                                                    text = "• Completed Gift Beans: ${taskConfig.pointsPerBean} pt per Bean (failed/canceled/reversed excluded).\n" +
                                                        "• Mic Participation: +${taskConfig.micPointPerUniqueUid} pt per unique UID (${if (taskConfig.excludeHostFromMic) "host excluded" else "host included"}).\n" +
                                                        "• Unique Gift Givers: +${taskConfig.giverPointPerUniqueUid} pt per unique UID once per daily cycle.\n" +
                                                        "• Eligibility: Contributors active before milestone unlock (policy: ${taskConfig.postThresholdWindowPolicy}). Past-cycle rewards remain claimable for ${taskConfig.claimWindowHours}h.",
                                                    fontSize = 11.sp,
                                                    color = Color(0xFF475569),
                                                    lineHeight = 15.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Milestone Level Stepper (LV 1 -> LV 6)
                        item {
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Milestone Progression",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        sortedMilestones.forEachIndexed { idx, m ->
                                            val snap = effectiveCycle.milestoneStates[m.level.toString()]
                                            val completed = snap?.completed == true || effectiveCycle.totalPoints >= m.threshold
                                            val contribClaimed = RoomDailyTaskEngine.contributorClaimId(m.level, currentUid) in claimedIds
                                            val ownerClaimed = isHost && (snap?.ownerClaimed == true || RoomDailyTaskEngine.ownerClaimId(m.level, currentUid) in claimedIds)
                                            val isClaimable = completed && !effectiveCycle.isDisabledByPunishment && (
                                                (currentUid in snap?.eligibleContributorUids.orEmpty() && !contribClaimed) ||
                                                    (isHost && !ownerClaimed)
                                                )
                                            val isActiveNext = nextMilestone?.level == m.level

                                            val pillBorder = when {
                                                isClaimable -> Color(0xFFD97706)
                                                completed -> Color(0xFF059669)
                                                isActiveNext -> Color(0xFF0284C7)
                                                else -> Color(0xFFCBD5E1)
                                            }
                                            val pillBg = when {
                                                isClaimable -> Color(0xFFD97706).copy(alpha = 0.12f)
                                                completed -> Color(0xFFECFDF5)
                                                isActiveNext -> Color(0xFFF0F9FF)
                                                else -> Color(0xFFF8FAFC)
                                            }
                                            Surface(
                                                color = pillBg,
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.2.dp, pillBorder)
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        text = "LV.${m.level}",
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = if (completed) Color(0xFFB45309) else Color(0xFF0F172A)
                                                    )
                                                    Text(
                                                        text = formatCompactLiveCount(m.threshold),
                                                        fontSize = 10.sp,
                                                        fontFamily = JetBrainsMonoFamily,
                                                        color = Color(0xFF64748B)
                                                    )
                                                    Text(
                                                        text = when {
                                                            isClaimable -> "Claim!"
                                                            completed -> "Done"
                                                            isActiveNext -> "Active"
                                                            else -> "Locked"
                                                        },
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = pillBorder
                                                    )
                                                }
                                            }
                                            if (idx < sortedMilestones.lastIndex) {
                                                Text("→", color = Color(0xFF94A3B8), fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 3 Contribution Categories
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ContributionCategoryTile(
                                    title = "Beans",
                                    points = effectiveCycle.beansPoints,
                                    subtitle = "${formatCompactLiveCount(effectiveCycle.beansReceived)} Beans (1:1)",
                                    accent = Color(0xFFD97706),
                                    actionLabel = "Gift",
                                    onAction = onOpenGift,
                                    modifier = Modifier.weight(1f)
                                )
                                ContributionCategoryTile(
                                    title = "Mic Guests",
                                    points = effectiveCycle.micPoints,
                                    subtitle = "${effectiveCycle.uniqueGuestsCount} unique UIDs",
                                    accent = Color(0xFF0284C7),
                                    actionLabel = if (isHost || isSeatedGuest) "On Mic" else "Join",
                                    actionEnabled = !isHost && !isSeatedGuest,
                                    onAction = onJoinSeat,
                                    modifier = Modifier.weight(1f)
                                )
                                ContributionCategoryTile(
                                    title = "Givers",
                                    points = effectiveCycle.giverPoints,
                                    subtitle = "${effectiveCycle.uniqueGiversCount} unique UIDs",
                                    accent = Color(0xFFC026D3),
                                    actionLabel = "Send",
                                    onAction = onOpenGift,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Room Owner Special Bonus Header (visible to Host)
                        if (isHost) {
                            item {
                                val unlockedHostCount = sortedMilestones.count { m ->
                                    effectiveCycle.milestoneStates[m.level.toString()]?.completed == true
                                }
                                val claimedHostCount = sortedMilestones.count { m ->
                                    val snap = effectiveCycle.milestoneStates[m.level.toString()]
                                    snap?.ownerClaimed == true || RoomDailyTaskEngine.ownerClaimId(m.level, currentUid) in claimedIds
                                }
                                Surface(
                                    color = Color(0xFFFFFBEB),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WorkspacePremium,
                                            contentDescription = "Host Owner Bonus",
                                            tint = Color(0xFFD97706),
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Room Owner Special Rewards",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFFB45309)
                                            )
                                            Text(
                                                text = "Host bonuses unlocked: $unlockedHostCount/${sortedMilestones.size} · Claimed: $claimedHostCount",
                                                fontSize = 11.sp,
                                                color = Color(0xFF78350F)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Milestone Rewards Cards (Lv.1-6)
                        item {
                            Text(
                                text = "Milestone Rewards & Mystery Gift Packs",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0F172A)
                            )
                        }

                        items(sortedMilestones, key = { "ms_${it.level}" }) { milestone ->
                            val snap = effectiveCycle.milestoneStates[milestone.level.toString()]
                            val isCompleted = snap?.completed == true || effectiveCycle.totalPoints >= milestone.threshold
                            val contribClaimId = RoomDailyTaskEngine.contributorClaimId(milestone.level, currentUid)
                            val contribClaimed = contribClaimId in claimedIds
                            val isEligibleContributor = currentUid.isNotBlank() &&
                                currentUid in snap?.eligibleContributorUids.orEmpty()
                            val canClaimContrib = isCompleted &&
                                !effectiveCycle.isDisabledByPunishment &&
                                effectiveCycle.isClaimWindowOpen(nowMs) &&
                                isEligibleContributor &&
                                !contribClaimed

                            val ownerClaimId = RoomDailyTaskEngine.ownerClaimId(milestone.level, currentUid)
                            val ownerClaimed = snap?.ownerClaimed == true || ownerClaimId in claimedIds
                            val canClaimOwner = isHost &&
                                isCompleted &&
                                !effectiveCycle.isDisabledByPunishment &&
                                effectiveCycle.isClaimWindowOpen(nowMs) &&
                                !ownerClaimed

                            MilestoneRewardCard(
                                milestone = milestone,
                                completed = isCompleted,
                                completedAtMs = snap?.completedAtMs ?: 0L,
                                isHost = isHost,
                                isEligibleContributor = isEligibleContributor,
                                contributorClaimed = contribClaimed,
                                canClaimContributor = canClaimContrib,
                                ownerClaimed = ownerClaimed,
                                canClaimOwner = canClaimOwner,
                                disabledByPunishment = effectiveCycle.isDisabledByPunishment,
                                onClaimContributor = { onClaimContributorMilestone(effectiveCycle, milestone) },
                                onClaimOwner = { onClaimOwnerBonus(effectiveCycle, milestone) }
                            )
                        }

                        // Regular & Recurring Daily Tasks
                        val activeRegularTasks = taskConfig.regularTasks.filter { it.isEnabled }
                        if (activeRegularTasks.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Regular & Recurring Tasks",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF0F172A),
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            items(activeRegularTasks, key = { "reg_${it.id}" }) { regTask ->
                                val myContribPts = myContribution?.totalPoints ?: 0
                                val (claimCheck, nextOcc) = RoomDailyTaskEngine.validateRegularTaskClaim(
                                    cycle = effectiveCycle,
                                    task = regTask,
                                    uid = currentUid,
                                    contributorPoints = myContribPts,
                                    alreadyClaimedIds = claimedIds,
                                    nowMs = nowMs
                                )
                                RegularTaskCard(
                                    task = regTask,
                                    progress = effectiveCycle.regularTaskProgress[regTask.id] ?: 0,
                                    completions = effectiveCycle.regularTaskCompletions[regTask.id] ?: 0,
                                    canClaim = claimCheck.allowed,
                                    statusText = if (claimCheck.allowed) "Claim #$nextOcc" else claimCheck.reason,
                                    onClaim = { onClaimRegularTask(effectiveCycle, regTask, nextOcc) }
                                )
                            }
                        }

                        // Offline / Unclaimed Past Cycles (within claimWindowHours)
                        val pastClaimableCycles = historicalCycles.filter { past ->
                            !past.isDisabledByPunishment && past.isClaimWindowOpen(nowMs) &&
                                sortedMilestones.any { m ->
                                    val snap = past.milestoneStates[m.level.toString()]
                                    snap != null && snap.completed && (
                                        currentUid in snap.eligibleContributorUids ||
                                            (currentUid == past.hostUid && !snap.ownerClaimed)
                                        )
                                }
                        }
                        if (pastClaimableCycles.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Unclaimed Past Daily Cycles (Offline Claim)",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF0284C7),
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            items(pastClaimableCycles, key = { "past_${it.dateKey}" }) { pastCycle ->
                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, Color(0xFF38BDF8)),
                                    modifier = Modifier.fillMaxWidth()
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
                                            Text(
                                                text = "Cycle ${pastCycle.dateKey} · Lv.${pastCycle.currentLevel}",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF0F172A)
                                            )
                                            Text(
                                                text = "${formatTaskNumber(pastCycle.totalPoints)} pts",
                                                fontSize = 11.5.sp,
                                                fontFamily = JetBrainsMonoFamily,
                                                color = Color(0xFFB45309)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            sortedMilestones.forEach { m ->
                                                val snap = pastCycle.milestoneStates[m.level.toString()]
                                                if (snap?.completed == true && currentUid in snap.eligibleContributorUids) {
                                                    OutlinedButton(
                                                        onClick = { onClaimContributorMilestone(pastCycle, m) },
                                                        border = BorderStroke(1.dp, Color(0xFFD97706)),
                                                        shape = RoundedCornerShape(999.dp)
                                                    ) {
                                                        Text("Claim Lv.${m.level}", fontSize = 11.sp, color = Color(0xFFB45309))
                                                    }
                                                }
                                                if (snap?.completed == true && isHost && !snap.ownerClaimed) {
                                                    Button(
                                                        onClick = { onClaimOwnerBonus(pastCycle, m) },
                                                        colors = ButtonDefaults.buttonColors(containerColor = HirayaViolet),
                                                        shape = RoundedCornerShape(999.dp)
                                                    ) {
                                                        Text("Host Lv.${m.level}", fontSize = 11.sp, color = Color.White)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Contributor Leaderboard (Paginated)
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Room Contributors (${contributors.size})",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF0F172A)
                                )
                                Text(
                                    text = "By Points",
                                    fontSize = 11.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                        }

                        if (contributors.isEmpty()) {
                            item {
                                Surface(
                                    color = Color(0xFFF8FAFC),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "No contributions recorded in this daily cycle yet. Send a gift or join the mic to earn the first points!",
                                        fontSize = 12.sp,
                                        color = Color(0xFF475569),
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        } else {
                            items(contributors.size, key = { idx -> "contrib_${contributors[idx].uid}" }) { idx ->
                                val c = contributors[idx]
                                ContributorRowCard(rank = idx + 1, contributor = c)
                            }
                            if (contributors.size >= 25) {
                                item {
                                    OutlinedButton(
                                        onClick = onLoadMoreContributors,
                                        border = BorderStroke(1.dp, HirayaViolet),
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("load_more_contributors_button")
                                    ) {
                                        Text(
                                            text = "Load More Contributors",
                                            color = HirayaViolet,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // Recent Reward History Ledger
                        val roomHist = rewardHistory.filter { it.roomId == room.id }.take(5)
                        if (roomHist.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Your Recent Room Rewards",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            items(roomHist, key = { "rhist_${it.id}" }) { entry ->
                                Surface(
                                    color = Color(0xFFF8FAFC),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${entry.rewardTitle} x${entry.quantity}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF0F172A)
                                            )
                                            Text(
                                                text = "${entry.dateKey} · ${entry.rarity}",
                                                fontSize = 10.5.sp,
                                                color = Color(0xFF64748B)
                                            )
                                        }
                                        Text(
                                            text = entry.claimKind.replace("_", " ").uppercase(Locale.US),
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFB45309)
                                        )
                                    }
                                }
                            }
                        }

                        item { Spacer(Modifier.height(18.dp)) }
                    }
                }

                // TAB 2: Real-time Heat List
                else -> {
                    val topThree = rankedHeatRooms.take(3)
                    val restRooms = rankedHeatRooms.drop(3)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { showRulesNote = !showRulesNote }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, Color(0xFF64748B)),
                                    color = Color.Transparent,
                                    modifier = Modifier.size(14.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("?", fontSize = 9.sp, color = Color(0xFF475569), fontWeight = FontWeight.Bold)
                                    }
                                }
                                Text(
                                    text = "Rules",
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF475569),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        if (showRulesNote) {
                            Surface(
                                color = Color(0xFFFFFBEB),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Real-time Heat List ranks active live rooms by live heat, gifts, taps, and seated guest activity.",
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF92400E),
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 300.dp, max = 420.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    HeatPodiumCard(
                                        rank = 2,
                                        entry = topThree.getOrNull(1),
                                        isCurrentRoom = topThree.getOrNull(1)?.id == room.id,
                                        canNavigate = !isHost,
                                        onClickRoom = onNavigateToRoom,
                                        modifier = Modifier.weight(1f)
                                    )
                                    HeatPodiumCard(
                                        rank = 1,
                                        entry = topThree.getOrNull(0),
                                        isCurrentRoom = topThree.getOrNull(0)?.id == room.id,
                                        canNavigate = !isHost,
                                        onClickRoom = onNavigateToRoom,
                                        modifier = Modifier.weight(1.08f)
                                    )
                                    HeatPodiumCard(
                                        rank = 3,
                                        entry = topThree.getOrNull(2),
                                        isCurrentRoom = topThree.getOrNull(2)?.id == room.id,
                                        canNavigate = !isHost,
                                        onClickRoom = onNavigateToRoom,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            items(restRooms.size, key = { idx -> restRooms[idx].id }) { idx ->
                                val rankNum = idx + 4
                                val itemRoom = restRooms[idx]
                                HeatRankedRoomRow(
                                    rank = rankNum,
                                    entry = itemRoom,
                                    canNavigate = !isHost && itemRoom.id != room.id,
                                    onClick = { onNavigateToRoom(itemRoom) }
                                )
                            }
                        }

                        HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 1.dp)
                        Surface(
                            color = Color(0xFFF8FAFC),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = currentRoomHeatRank.toString(),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFB45309),
                                    modifier = Modifier.width(28.dp),
                                    textAlign = TextAlign.Center
                                )
                                HirayaAvatar(
                                    imageUrl = room.hostAvatar,
                                    displayName = room.hostName,
                                    size = 38.dp,
                                    showRing = false
                                )
                                Text(
                                    text = room.hostName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF0F172A),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    HeaderHeatFlameIcon(modifier = Modifier.size(14.dp))
                                    Text(
                                        text = room.heatScore.toString(),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFB45309)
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

private fun formatTaskNumber(n: Int): String = String.format(Locale.US, "%,d", n)

private fun formatShortTime(tsMs: Long): String {
    if (tsMs <= 0L) return ""
    return SimpleDateFormat("HH:mm", Locale.US).format(Date(tsMs))
}

@Composable
private fun ContributionCategoryTile(
    title: String,
    points: Int,
    subtitle: String,
    accent: Color,
    actionLabel: String,
    actionEnabled: Boolean = true,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFFF8FAFC),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = title,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = "+${formatCompactLiveCount(points)} pts",
                fontSize = 14.5.sp,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0F172A)
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = Color(0xFF64748B),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                onClick = onAction,
                enabled = actionEnabled,
                color = if (actionEnabled) accent else Color(0xFFE2E8F0),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, if (actionEnabled) accent else Color(0xFFCBD5E1)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = actionLabel,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (actionEnabled) Color.White else Color(0xFF64748B)
                    )
                }
            }
        }
    }
}

@Composable
private fun MilestoneRewardCard(
    milestone: RoomTaskMilestoneConfig,
    completed: Boolean,
    completedAtMs: Long,
    isHost: Boolean,
    isEligibleContributor: Boolean,
    contributorClaimed: Boolean,
    canClaimContributor: Boolean,
    ownerClaimed: Boolean,
    canClaimOwner: Boolean,
    disabledByPunishment: Boolean,
    onClaimContributor: () -> Unit,
    onClaimOwner: () -> Unit
) {
    val borderColor = when {
        canClaimContributor || canClaimOwner -> Color(0xFFD97706)
        completed -> Color(0xFF059669).copy(alpha = 0.65f)
        else -> Color(0xFFE2E8F0)
    }
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = if (completed) Color(0xFFFEF3C7) else Color(0xFFF8FAFC),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (completed) Color(0xFFF59E0B) else Color(0xFFE2E8F0))
                    ) {
                        Text(
                            text = "LV.${milestone.level}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (completed) Color(0xFFB45309) else Color(0xFF475569),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Column {
                        Text(
                            text = milestone.title,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "${formatTaskNumber(milestone.threshold)} pts required" +
                                if (completed && completedAtMs > 0L) " · Unlocked ${formatShortTime(completedAtMs)}" else "",
                            fontSize = 10.5.sp,
                            color = if (completed) Color(0xFF059669) else Color(0xFF64748B)
                        )
                    }
                }
                if (milestone.mysteryPackTier.isNotBlank()) {
                    Surface(
                        color = HirayaViolet.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, HirayaViolet.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = "Mystery Pack",
                                tint = Color(0xFFB45309),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = milestone.mysteryPackTier.replaceFirstChar { it.uppercase() },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = HirayaViolet
                            )
                        }
                    }
                }
            }

            // Contributor Reward Row
            Surface(
                color = Color(0xFFF8FAFC),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Contributor Reward: ${milestone.contributorRewardTitle}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = when {
                                disabledByPunishment -> "Blocked by restriction"
                                contributorClaimed -> "Reward claimed"
                                !completed -> "Reach ${formatTaskNumber(milestone.threshold)} pts"
                                isEligibleContributor -> "Eligible contributor — Ready to claim!"
                                else -> "Only contributors before unlock are eligible"
                            },
                            fontSize = 10.5.sp,
                            color = when {
                                canClaimContributor -> Color(0xFFD97706)
                                contributorClaimed -> Color(0xFF059669)
                                else -> Color(0xFF64748B)
                            }
                        )
                    }
                    Button(
                        onClick = onClaimContributor,
                        enabled = canClaimContributor,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF59E0B),
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFFE2E8F0),
                            disabledContentColor = Color(0xFF64748B)
                        ),
                        modifier = Modifier.testTag("claim_milestone_lv_${milestone.level}")
                    ) {
                        Text(
                            text = when {
                                contributorClaimed -> "Claimed"
                                canClaimContributor -> "Claim"
                                !completed -> "Locked"
                                else -> "Ineligible"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Room Owner Special Bonus Row (shown to host)
            if (isHost && milestone.ownerBonusTitle.isNotBlank()) {
                Surface(
                    color = Color(0xFFFFFBEB),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Owner Bonus: ${milestone.ownerBonusTitle}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB45309)
                            )
                            Text(
                                text = when {
                                    ownerClaimed -> "Owner bonus claimed"
                                    completed -> "Exclusive room owner bonus ready!"
                                    else -> "Unlocks at Lv.${milestone.level}"
                                },
                                fontSize = 10.5.sp,
                                color = Color(0xFF78350F)
                            )
                        }
                        Button(
                            onClick = onClaimOwner,
                            enabled = canClaimOwner,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HirayaViolet,
                                contentColor = Color.White,
                                disabledContainerColor = Color(0xFFE2E8F0),
                                disabledContentColor = Color(0xFF64748B)
                            ),
                            modifier = Modifier.testTag("claim_owner_lv_${milestone.level}")
                        ) {
                            Text(
                                text = when {
                                    ownerClaimed -> "Claimed"
                                    canClaimOwner -> "Host Claim"
                                    else -> "Locked"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RegularTaskCard(
    task: RoomRegularTaskDef,
    progress: Int,
    completions: Int,
    canClaim: Boolean,
    statusText: String,
    onClaim: () -> Unit
) {
    val target = task.targetCount.coerceAtLeast(1)
    val frac = (progress.toFloat() / target.toFloat()).coerceIn(0f, 1f)
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (canClaim) Color(0xFF0284C7) else Color(0xFFE2E8F0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = task.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    if (task.frequency == "recurring") {
                        Surface(
                            color = Color(0xFFE0F2FE),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "$completions/${task.maxCompletions}",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0284C7),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = task.description,
                    fontSize = 11.sp,
                    color = Color(0xFF475569)
                )
                LinearProgressIndicator(
                    progress = { frac },
                    color = Color(0xFF0284C7),
                    trackColor = Color(0xFFE2E8F0),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
                Text(
                    text = "${progress}/$target · Reward: ${task.rewardTitle}",
                    fontSize = 10.5.sp,
                    color = Color(0xFFB45309)
                )
            }
            Button(
                onClick = onClaim,
                enabled = canClaim,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF0284C7),
                    contentColor = Color.White,
                    disabledContainerColor = Color(0xFFE2E8F0),
                    disabledContentColor = Color(0xFF64748B)
                ),
                modifier = Modifier.testTag("claim_regular_task_${task.id}")
            ) {
                Text(
                    text = if (canClaim) statusText else if (completions > 0) "Done" else "Locked",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun ContributorRowCard(
    rank: Int,
    contributor: RoomDailyTaskContributor
) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (rank <= 3) Color(0xFFFDE68A) else Color(0xFFE2E8F0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "#$rank",
                fontSize = 12.5.sp,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.ExtraBold,
                color = when (rank) {
                    1 -> Color(0xFFB45309)
                    2 -> Color(0xFF0284C7)
                    3 -> Color(0xFFC026D3)
                    else -> Color(0xFF64748B)
                },
                modifier = Modifier.width(28.dp)
            )
            HirayaAvatar(
                imageUrl = contributor.avatarUrl,
                displayName = contributor.displayName,
                size = 36.dp,
                showRing = rank == 1
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = contributor.displayName.ifBlank { "Supporter" },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (contributor.isHost) {
                        Surface(
                            color = Color(0xFFFEF3C7),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "HOST",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFB45309),
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "Beans ${contributor.beansPoints} · Mic ${contributor.micPoints} · Giver ${contributor.giverPoints}",
                    fontSize = 10.5.sp,
                    color = Color(0xFF64748B)
                )
            }
            Text(
                text = "${formatTaskNumber(contributor.totalPoints)} pts",
                fontSize = 13.sp,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFB45309)
            )
        }
    }
}

@Composable
private fun HeatPodiumCard(
    rank: Int,
    entry: LiveRoom?,
    isCurrentRoom: Boolean,
    canNavigate: Boolean,
    onClickRoom: (LiveRoom) -> Unit,
    modifier: Modifier = Modifier
) {
    val cardHeight = if (rank == 1) 172.dp else 150.dp
    val avatarSize = if (rank == 1) 66.dp else 54.dp
    val gradientColors = when (rank) {
        1 -> listOf(Color(0xFFFEF3C7), Color.White, Color(0xFFF8FAFC))
        2 -> listOf(Color(0xFFE0F2FE), Color.White, Color(0xFFF8FAFC))
        else -> listOf(Color(0xFFFCE7F3), Color.White, Color(0xFFF8FAFC))
    }
    val ringColor = when (rank) {
        1 -> Color(0xFFD97706)
        2 -> Color(0xFF0284C7)
        else -> Color(0xFFC026D3)
    }

    Box(
        modifier = modifier
            .height(cardHeight + 12.dp)
            .clickable(enabled = entry != null && canNavigate && !isCurrentRoom) {
                entry?.let(onClickRoom)
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight)
                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 8.dp, bottomEnd = 8.dp))
                .background(Brush.verticalGradient(gradientColors))
                .border(
                    1.dp,
                    ringColor.copy(alpha = 0.45f),
                    RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
                )
                .padding(top = 24.dp, bottom = 10.dp, start = 6.dp, end = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(avatarSize + 6.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(2.5.dp, ringColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (entry != null) {
                    HirayaAvatar(
                        imageUrl = entry.hostAvatar,
                        displayName = entry.hostName,
                        size = avatarSize,
                        showRing = false
                    )
                } else {
                    Text(
                        text = "-",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF94A3B8)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = entry?.hostName ?: "Open Spot",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    HeaderHeatFlameIcon(modifier = Modifier.size(12.dp))
                    Text(
                        text = entry?.let { formatCompactLiveCount(it.heatScore) } ?: "0",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFB45309)
                    )
                }
            }
        }

        // Top Hexagon Rank Shield Badge
        PodiumHexRankBadge(
            rank = rank,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(width = if (rank == 1) 46.dp else 30.dp, height = 28.dp)
        )
    }
}

@Composable
private fun PodiumHexRankBadge(
    rank: Int,
    modifier: Modifier = Modifier
) {
    val fillColors = when (rank) {
        1 -> listOf(Color(0xFFFEF08A), Color(0xFFF59E0B))
        2 -> listOf(Color(0xFFE0E7FF), Color(0xFF94A3B8))
        else -> listOf(Color(0xFFFED7AA), Color(0xFFD97706))
    }
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val r = size.height * 0.46f
            if (rank == 1) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(fillColors),
                    topLeft = Offset(cx - r * 1.45f, cy - r * 0.28f),
                    size = Size(r * 2.90f, r * 0.50f),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
            val hex = Path().apply {
                for (i in 0 until 6) {
                    val angle = Math.toRadians(-90.0 + i * 60.0)
                    val px = cx + (r * cos(angle)).toFloat()
                    val py = cy + (r * sin(angle)).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(
                path = hex,
                brush = Brush.verticalGradient(fillColors)
            )
            drawPath(
                path = hex,
                color = Color.White.copy(alpha = 0.8f),
                style = Stroke(width = 1.4.dp.toPx(), join = StrokeJoin.Round)
            )
        }
        Text(
            text = rank.toString(),
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.Black
        )
    }
}

@Composable
private fun HeatRankedRoomRow(
    rank: Int,
    entry: LiveRoom,
    canNavigate: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = canNavigate, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = rank.toString(),
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF64748B),
            modifier = Modifier.width(28.dp),
            textAlign = TextAlign.Center
        )
        HirayaAvatar(
            imageUrl = entry.hostAvatar,
            displayName = entry.hostName,
            size = 40.dp,
            showRing = false
        )
        Text(
            text = entry.hostName,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF0F172A),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            HeaderHeatFlameIcon(modifier = Modifier.size(14.dp))
            Text(
                text = formatCompactLiveCount(entry.heatScore),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFB45309)
            )
        }
    }
}

@Composable
private fun HeatEqualizerBarsIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val barW = w * 0.22f
        val cyan = Color(0xFF0284C7)
        drawRoundRect(
            color = cyan,
            topLeft = Offset(w * 0.06f, h * 0.14f),
            size = Size(barW, h * 0.80f),
            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
        )
        drawRoundRect(
            color = cyan,
            topLeft = Offset(w * 0.40f, h * 0.36f),
            size = Size(barW, h * 0.58f),
            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
        )
        drawRoundRect(
            color = cyan,
            topLeft = Offset(w * 0.74f, h * 0.58f),
            size = Size(barW, h * 0.36f),
            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
        )
    }
}

@Composable
private fun DailyTaskHexEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val outerR = size.minDimension * 0.40f
        val innerR = size.minDimension * 0.29f

        val outerHex = Path().apply {
            for (i in 0 until 6) {
                val angle = Math.toRadians(-90.0 + i * 60.0)
                val px = cx + (outerR * cos(angle)).toFloat()
                val py = cy + (outerR * sin(angle)).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        drawPath(
            path = outerHex,
            brush = Brush.linearGradient(listOf(Color(0xFFFED7AA), Color(0xFFFB923C)))
        )
        val innerHex = Path().apply {
            for (i in 0 until 6) {
                val angle = Math.toRadians(-90.0 + i * 60.0)
                val px = cx + (innerR * cos(angle)).toFloat()
                val py = cy + (innerR * sin(angle)).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        drawPath(
            path = innerHex,
            brush = Brush.verticalGradient(listOf(Color(0xFFFFF7ED), Color(0xFFFDBA74)))
        )
        // Center 5-point star flower
        val star = Path().apply {
            val sOuter = innerR * 0.65f
            val sInner = innerR * 0.30f
            for (i in 0 until 10) {
                val angle = Math.toRadians(-90.0 + i * 36.0)
                val rad = if (i % 2 == 0) sOuter else sInner
                val px = cx + (rad * cos(angle)).toFloat()
                val py = cy + (rad * sin(angle)).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        drawPath(star, color = Color(0xFFEA580C).copy(alpha = 0.55f))
        // Orbiting ring arc
        drawArc(
            color = Color.White.copy(alpha = 0.65f),
            startAngle = 10f,
            sweepAngle = 155f,
            useCenter = false,
            topLeft = Offset(cx - outerR * 1.18f, cy - outerR * 0.42f),
            size = Size(outerR * 2.36f, outerR * 0.92f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun DailyTaskChestIcon(
    unlocked: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val lidColors = if (unlocked) {
            listOf(Color(0xFFFEF08A), Color(0xFFF59E0B))
        } else {
            listOf(Color(0xFFE5E7EB), Color(0xFF9CA3AF))
        }
        val bodyColors = if (unlocked) {
            listOf(Color(0xFFF59E0B), Color(0xFFB45309))
        } else {
            listOf(Color(0xFFD1D5DB), Color(0xFF6B7280))
        }
        // Lid
        drawRoundRect(
            brush = Brush.verticalGradient(lidColors),
            topLeft = Offset(w * 0.12f, h * 0.22f),
            size = Size(w * 0.76f, h * 0.28f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        // Base
        drawRoundRect(
            brush = Brush.verticalGradient(bodyColors),
            topLeft = Offset(w * 0.14f, h * 0.48f),
            size = Size(w * 0.72f, h * 0.36f),
            cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
        )
        // Clasp
        drawRoundRect(
            color = Color(0xFFFEF08A),
            topLeft = Offset(w * 0.43f, h * 0.42f),
            size = Size(w * 0.14f, h * 0.18f),
            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
        )
    }
}

@Composable
private fun TaskMetricMini(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = Color(0xFFFFFBEB),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color(0xFFFDE68A)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF78350F))
            Text(label, fontSize = 10.sp, color = Color(0xFF92400E))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LiveYouTubeSearchSheet(
    room: LiveRoom,
    youtubeQuery: String,
    youtubeResults: List<YouTubeSearchResult>,
    isSearchingYoutube: Boolean,
    youtubeError: String? = null,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onStartYouTube: (YouTubeSearchResult) -> Unit,
    onStopYouTube: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val thumbWidthPx = remember(density) { with(density) { 88.dp.roundToPx() }.coerceAtLeast(1) }
    val thumbHeightPx = remember(density) { with(density) { 52.dp.roundToPx() }.coerceAtLeast(1) }
    val connectionManager = remember(context) { com.example.core.AppContainer.getOrCreate(context).connectionManager }
    val latestOnSearch = androidx.compose.runtime.rememberUpdatedState(onSearch)
    var userEditedQuery by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        HirayaYouTubeWarmer.prewarm(context.applicationContext)
    }

    // Debounced search-as-you-type without delaying local typing or wiping visible results.
    LaunchedEffect(youtubeQuery, userEditedQuery) {
        if (!userEditedQuery) return@LaunchedEffect
        val trimmed = youtubeQuery.trim()
        if (trimmed.length < 2) return@LaunchedEffect
        kotlinx.coroutines.delay(360L)
        latestOnSearch.value.invoke(trimmed)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        contentColor = Color(0xFF0F172A),
        contentWindowInsets = { stableModalBottomSheetWindowInsets() }
    ) {
        SyncImmersiveDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Watch Together (YouTube)",
                    style = MaterialTheme.typography.titleLarge.copy(color = Color(0xFF0F172A), fontWeight = FontWeight.Bold)
                )
                if (room.youtubeVideo != null) {
                    TextButton(onClick = { onStopYouTube(); onDismiss() }) {
                        Text("Stop Current", color = HirayaCrimson)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = youtubeQuery,
                    onValueChange = { updated ->
                        userEditedQuery = true
                        onQueryChange(updated)
                    },
                    placeholder = {
                        Text(
                            "Search music videos, karaoke, OPM...",
                            color = Color(0xFF64748B)
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (youtubeQuery.isNotBlank()) onSearch(youtubeQuery)
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color(0xFF0F172A),
                        unfocusedTextColor = Color(0xFF0F172A),
                        focusedContainerColor = Color(0xFFF8FAFC),
                        unfocusedContainerColor = Color(0xFFF8FAFC),
                        focusedBorderColor = HirayaViolet,
                        unfocusedBorderColor = Color(0xFFCBD5E1),
                        cursorColor = HirayaViolet
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("youtube_search_input")
                )
                IconButton(
                    onClick = { if (youtubeQuery.isNotBlank()) onSearch(youtubeQuery) },
                    modifier = Modifier
                        .size(48.dp)
                        .background(HirayaViolet, CircleShape)
                        .testTag("youtube_search_button")
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search YouTube", tint = Color.White)
                }
            }

            if (!youtubeError.isNullOrBlank()) {
                Surface(
                    color = Color(0xFFFEF2F2),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, HirayaCrimson.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = youtubeError,
                            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF991B1B)),
                            modifier = Modifier.weight(1f)
                        )
                        if (youtubeQuery.trim().length >= 2) {
                            TextButton(
                                onClick = { onSearch(youtubeQuery) },
                                modifier = Modifier.testTag("youtube_search_retry_button")
                            ) {
                                Text("Retry", color = HirayaCrimson, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            if (isSearchingYoutube && youtubeResults.isNotEmpty()) {
                LinearProgressIndicator(
                    color = HirayaViolet,
                    trackColor = HirayaViolet.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }

            if (isSearchingYoutube && youtubeResults.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = HirayaViolet)
                }
            } else if (youtubeResults.isEmpty()) {
                Text(
                    "Search YouTube to play a synchronized video for everyone in this room.",
                    style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF64748B))
                )
            } else {
                LazyColumn(
                    modifier = Modifier.height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(youtubeResults, key = { it.videoId }) { item ->
                        val thumbRequest = remember(item.videoId, item.thumbnailUrl, thumbWidthPx, thumbHeightPx) {
                            val normalizedUrl = com.example.data.repository.normalizeYouTubeThumbnailUrl(
                                rawUrl = item.thumbnailUrl,
                                videoId = item.videoId
                            )
                            val cacheKey = "yt_thumb_${item.videoId}_mq"
                            var startedNs = 0L
                            coil.request.ImageRequest.Builder(context)
                                .data(normalizedUrl)
                                .size(thumbWidthPx, thumbHeightPx)
                                .memoryCacheKey(cacheKey)
                                .diskCacheKey(cacheKey)
                                .allowRgb565(true)
                                .crossfade(false)
                                .listener(
                                    onStart = {
                                        startedNs = System.nanoTime()
                                        connectionManager.onYouTubeThumbnailStarted()
                                    },
                                    onCancel = {
                                        if (startedNs > 0L) {
                                            connectionManager.onYouTubeThumbnailFinished(0L, succeeded = false)
                                            startedNs = 0L
                                        }
                                    },
                                    onSuccess = { _, result ->
                                        val elapsedMs = if (startedNs > 0L) {
                                            ((System.nanoTime() - startedNs) / 1_000_000L).coerceAtLeast(0L)
                                        } else 0L
                                        startedNs = 0L
                                        val isNetwork = result.dataSource == coil.decode.DataSource.NETWORK
                                        connectionManager.onYouTubeThumbnailFinished(
                                            latencyMs = if (isNetwork) elapsedMs else 0L,
                                            succeeded = true
                                        )
                                        if (isNetwork && elapsedMs >= 600L) {
                                            com.example.core.PerformanceMetricTracker.record(
                                                category = "YOUTUBE",
                                                name = "thumbnail",
                                                durationMs = elapsedMs,
                                                detail = "src=net",
                                                persistToTrace = false
                                            )
                                        }
                                    },
                                    onError = { _, _ ->
                                        val elapsedMs = if (startedNs > 0L) {
                                            ((System.nanoTime() - startedNs) / 1_000_000L).coerceAtLeast(0L)
                                        } else 0L
                                        startedNs = 0L
                                        connectionManager.onYouTubeThumbnailFinished(elapsedMs, succeeded = false)
                                    }
                                )
                                .build()
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onStartYouTube(item); onDismiss() },
                            color = Color(0xFFF8FAFC),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(88.dp)
                                        .height(52.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF0F172A))
                                ) {
                                    AsyncImage(
                                        model = thumbRequest,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        item.title,
                                        style = MaterialTheme.typography.labelLarge.copy(color = Color(0xFF0F172A)),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(item.channelTitle, style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF475569)), maxLines = 1)
                                }
                                Icon(Icons.Rounded.PlayCircle, contentDescription = "Play", tint = Color(0xFFD97706))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LiveEventInfoSheet(
    event: HirayaEvent,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        contentColor = Color(0xFF0F172A),
        contentWindowInsets = { stableModalBottomSheetWindowInsets() }
    ) {
        SyncImmersiveDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                HirayaImage(
                    urlOrKey = event.bannerUrl.ifBlank { event.badge },
                    contentDescription = event.title,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Text(event.title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0F172A))
            if (event.subtitle.isNotBlank()) {
                Text(event.subtitle, fontSize = 13.sp, color = Color(0xFF475569))
            }
            if (event.rewardHighlight.isNotBlank()) {
                Text("Reward: ${event.rewardHighlight}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB45309))
            }
            if (event.endsAtLabel.isNotBlank()) {
                Text(event.endsAtLabel, fontSize = 11.5.sp, color = Color(0xFF64748B))
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
internal fun MysteryPackRevealDialog(
    reveal: MysteryPackRevealResult,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val rarityColor = when (reveal.rarity) {
        RoomTaskRarity.MYTHIC -> HirayaCrimson
        RoomTaskRarity.LEGENDARY -> Color(0xFFD97706)
        RoomTaskRarity.EPIC -> Color(0xFF7C3AED)
        RoomTaskRarity.RARE -> Color(0xFF0284C7)
        else -> Color(0xFF059669)
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = immersiveDialogProperties()
    ) {
        SyncImmersiveDialogWindow()
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(2.dp, rarityColor),
            shadowElevation = 16.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(rarityColor.copy(alpha = 0.14f), Color.White)
                        )
                    )
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = rarityColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, rarityColor)
                ) {
                    Text(
                        text = "${reveal.rarity.uppercase(Locale.US)} DROP",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = rarityColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = reveal.packTitle,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF475569)
                )

                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF8FAFC))
                        .border(2.dp, rarityColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = reveal.icon.ifBlank { "\uD83C\uDF81" },
                        fontSize = 40.sp
                    )
                }

                Text(
                    text = "${reveal.wonItemName} x${reveal.quantity}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0F172A),
                    textAlign = TextAlign.Center
                )

                val detailText = buildString {
                    append(reveal.wonItemType.replace("_", " ").replaceFirstChar { it.uppercase() })
                    if (reveal.durationHours > 0) {
                        append(" · ${reveal.durationHours}h duration")
                    } else {
                        append(" · Added to your Bag")
                    }
                }
                Text(
                    text = detailText,
                    fontSize = 12.sp,
                    color = Color(0xFF475569),
                    textAlign = TextAlign.Center
                )

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = rarityColor,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mystery_pack_dismiss_button")
                ) {
                    Text(
                        text = "Awesome! Collect Reward",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp
                    )
                }
            }
        }
    }
}

