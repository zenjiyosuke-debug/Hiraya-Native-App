package com.example.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.Group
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.TimeUtils
import com.example.data.model.GiftTransaction
import com.example.data.model.HirayaEvent
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomSeat
import com.example.data.model.LiveRoomViewer
import com.example.data.model.LiveSeatRequest
import com.example.data.model.RoomDailyTaskDoc
import com.example.data.repository.YouTubeSearchResult
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.HirayaImage
import com.example.ui.components.NeonBorderCard
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaInnerPanel
import com.example.ui.theme.HirayaLiveCtaCyan
import com.example.ui.theme.HirayaObsidian
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletBright
import com.example.ui.theme.HirayaVioletSoft
import com.example.ui.theme.HirayaVoid
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import java.util.Calendar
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
    onOpenPk: () -> Unit,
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
        if (isHost) {
            add(
                MenuToolItem(
                    id = "pk",
                    label = "PK Battle",
                    icon = Icons.Rounded.EmojiEvents,
                    onClick = { onDismiss(); onOpenPk() }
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
        containerColor = HirayaSurface,
        dragHandle = null
    ) {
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
                        color = Color.White
                    )
                    Text(
                        text = room.title.ifBlank { room.hostName },
                        fontSize = 11.5.sp,
                        color = HirayaTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close menu", tint = HirayaTextSecondary)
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
            color = HirayaTextSecondary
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
                                color = if (tool.active) HirayaViolet.copy(alpha = 0.28f) else HirayaInnerPanel,
                                shape = CircleShape,
                                border = BorderStroke(
                                    1.dp,
                                    if (tool.active) HirayaVioletBright else Color.White.copy(alpha = 0.12f)
                                ),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = tool.icon,
                                        contentDescription = tool.label,
                                        tint = if (tool.active) HirayaVioletSoft else Color.White.copy(alpha = 0.92f),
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
                            color = HirayaTextSecondary,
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
        containerColor = HirayaSurface,
        dragHandle = null
    ) {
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
                        color = Color.White
                    )
                    Text(
                        text = "Seat #${seat.seatIndex + 1} · ${seat.displayName}",
                        fontSize = 11.5.sp,
                        color = HirayaTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close seat controls", tint = HirayaTextSecondary)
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
    onPickSticker: (LiveStickerChoice) -> Unit
) {
    val tabs = listOf(
        "reactions" to "Reactions",
        "cute" to "Cute & Love",
        "party" to "Party & VIP",
        "moods" to "Moods"
    )
    var category by remember { mutableStateOf("reactions") }
    val items = remember(category) { LIVE_STAGE_STICKERS.filter { it.category == category } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = HirayaSurface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 18.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = HirayaViolet.copy(alpha = 0.25f),
                        shape = CircleShape,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFFC084FC), modifier = Modifier.size(15.dp))
                        }
                    }
                    Column {
                        Text("Stickers", fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Text("Tap a sticker to send it on stage", fontSize = 10.5.sp, color = HirayaTextMuted)
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close stickers", tint = HirayaTextSecondary)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                tabs.forEach { (id, label) ->
                    val active = category == id
                    Column(
                        modifier = Modifier.clickable { category = id },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (active) Color(0xFFC084FC) else HirayaTextMuted
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(24.dp)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) Color(0xFFC084FC) else Color.Transparent)
                        )
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .background(HirayaVoid)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items, key = { it.id }) { sticker ->
                    Surface(
                        color = HirayaSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                        modifier = Modifier.clickable {
                            onPickSticker(sticker)
                            onDismiss()
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(text = sticker.emoji, fontSize = 26.sp)
                            Text(
                                text = sticker.label,
                                fontSize = 10.sp,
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
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RoomStageCustomizeSheet(
    isVoiceOnly: Boolean,
    filterId: String,
    fillLightMode: String,
    effectId: String,
    onSelectFilter: (String) -> Unit,
    onSelectFillLight: (String) -> Unit,
    onSelectEffect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = HirayaSurface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Stage Filter & Magic Effects", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)

            if (!isVoiceOnly) {
                Text("Color Filter", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = HirayaTextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LIVE_BEAUTY_FILTERS.forEach { preset ->
                        val active = filterId == preset.id
                        Surface(
                            color = if (active) HirayaViolet.copy(alpha = 0.25f) else HirayaInnerPanel,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (active) HirayaLiveCtaCyan else Color.White.copy(alpha = 0.12f)),
                            modifier = Modifier.clickable { onSelectFilter(preset.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(preset.accentHex))
                                Text(preset.label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            }
                        }
                    }
                }

                Text("Ring Fill Light", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = HirayaTextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("off" to "Off", "soft" to "Soft", "warm" to "Warm").forEach { (id, label) ->
                        val active = fillLightMode == id
                        Surface(
                            color = if (active) HirayaViolet else HirayaInnerPanel,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (active) HirayaVioletBright else Color.White.copy(alpha = 0.12f)),
                            modifier = Modifier.weight(1f).clickable { onSelectFillLight(id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Flare, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            }
                        }
                    }
                }
            }

            Text("Stage Effects", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = HirayaTextSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LIVE_MAGIC_EFFECTS.forEach { preset ->
                    val active = effectId == preset.id
                    Surface(
                        color = if (active) HirayaViolet.copy(alpha = 0.28f) else HirayaInnerPanel,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (active) preset.accentColor else Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier.clickable { onSelectEffect(preset.id) }
                    ) {
                        Text(
                            text = preset.label,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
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
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = HirayaObsidian) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Room Viewers (${viewers.size})", style = MaterialTheme.typography.titleLarge)
            LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(viewers, key = { it.uid }) { v ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HirayaAvatar(v.avatarUrl, v.displayName, size = 40.dp, role = v.familyRole, isOnline = true)
                        Column {
                            Text(v.displayName, style = MaterialTheme.typography.titleSmall)
                            Text("Lv.${v.userLevel} · VIP ${v.vipLevel}", style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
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
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = HirayaObsidian) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Seats & Guest Requests (${seatRequests.size})", style = MaterialTheme.typography.titleLarge)

            if (canManageSeats && room.maxSeats > 0) {
                Text("Seat Join Mode", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = HirayaTextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("open" to "Open Mode (Auto Prompt)", "invitation" to "Invitation Mode (Approval)").forEach { (mode, label) ->
                        val selected = room.seatJoinMode == mode
                        Surface(
                            color = if (selected) HirayaViolet else HirayaSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selected) HirayaLiveCtaCyan else HirayaBorder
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
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            if (isHost && !room.typeEnum.isVoiceOnly) {
                Text("Seat Box Grid Slots", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = HirayaTextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(4, 6, 9, 12).forEach { totalBoxes ->
                        val selected = activeBoxPreset == totalBoxes
                        Surface(
                            color = if (selected) HirayaViolet else HirayaSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selected) HirayaLiveCtaCyan else HirayaBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onUpdateSeatCount(room, totalBoxes) }
                                .testTag("live_seat_count_$totalBoxes")
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$totalBoxes Slots",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            if (canManageSeats && room.maxSeats > 0) {
                Text("Seat Locks (Tap to toggle)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = HirayaTextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (0 until room.maxSeats).forEach { idx ->
                        val locked = idx in room.lockedSeats
                        val occupied = seats.any { it.seatIndex == idx }
                        Surface(
                            color = if (locked) Color(0xFF45121B) else HirayaSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (locked) HirayaCrimson else HirayaBorder),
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
                                    tint = if (locked) Color(0xFFFDA4AF) else HirayaEmerald,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (occupied) "Seat ${idx + 1} (Busy)" else "Seat ${idx + 1}",
                                    fontSize = 11.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            if (seatRequests.isEmpty()) {
                Text("No pending guest requests.", style = MaterialTheme.typography.bodyMedium.copy(color = HirayaTextMuted))
            } else {
                seatRequests.forEach { req ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HirayaAvatar(req.avatarUrl, req.displayName, size = 38.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(req.displayName, style = MaterialTheme.typography.titleSmall)
                            Text("Requested ${req.requestMode} seat", style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
                        }
                        if (canManageSeats) {
                            OutlinedButton(
                                onClick = { onDeclineSeatRequest(room.id, req) },
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, HirayaBorder),
                                modifier = Modifier.testTag("decline_seat_req_${req.uid}")
                            ) {
                                Text("Reject", fontSize = 11.sp, color = Color.White)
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
    onOpenGift: () -> Unit = {},
    onJoinSeat: () -> Unit = {},
    onNavigateToRoom: (LiveRoom) -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var selectedWeekday by remember { mutableIntStateOf(currentManilaWeekdayIndex()) }
    var showRulesNote by remember { mutableStateOf(false) }

    val metrics = remember(room.id, dailyTask, giftTransactions, seatsCount) {
        computeLiveDailyTaskMetrics(
            room = room,
            dailyTask = dailyTask,
            giftTransactions = giftTransactions,
            seatedGuestCount = seatsCount
        )
    }

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMs = System.currentTimeMillis()
        }
    }
    val remainingResetMs = remember(nowMs) {
        val nextMidnight = TimeUtils.getDailyMissionStartMs(nowMs) + 86_400_000L
        (nextMidnight - nowMs).coerceAtLeast(0L)
    }

    val rankedHeatRooms = remember(room, otherLiveRooms) {
        (listOf(room) + otherLiveRooms)
            .distinctBy { it.id }
            .sortedByDescending { it.heatScore * 10L + it.diamondScore }
    }
    val currentRoomHeatRank = remember(rankedHeatRooms, room.id) {
        (rankedHeatRooms.indexOfFirst { it.id == room.id } + 1).coerceAtLeast(1)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
        ) {
            // Top Sheet Navigation Bar matching Screenshot 1 & 2:
            // Showdown | Daily Task | Real-time Heat List [equalizer] + Close X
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
                                    color = if (active) Color(0xFF111827) else Color(0xFF6B7280),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (idx == 2 && active) {
                                    HeatEqualizerBarsIcon(modifier = Modifier.size(width = 13.dp, height = 13.dp))
                                }
                            }
                            Spacer(Modifier.height(5.dp))
                            Box(
                                modifier = Modifier
                                    .width(16.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (active) Color(0xFF111827) else Color.Transparent)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("live_tasks_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = Color(0xFF111827),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            when (selectedTab) {
                // TAB 0: Showdown
                0 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFFF59E0B), Color(0xFFFBBF24), Color(0xFFFEF3C7))
                                )
                            )
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = room.activeEventTitle.ifBlank { "Micro Seat Showdown" },
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Earn live heat and seat bonuses to unlock room badges!",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }
                            DailyTaskHexEmblem(modifier = Modifier.size(60.dp))
                        }

                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(16.dp),
                            shadowElevation = 2.dp,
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
                                                color = Color(0xFF111827)
                                            )
                                            Text(
                                                text = "Room Rank #$currentRoomHeatRank",
                                                fontSize = 11.5.sp,
                                                color = Color(0xFFD97706),
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    Surface(
                                        color = Color(0xFFFFF7ED),
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, Color(0xFFFED7AA))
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
                                                color = Color(0xFFEA580C)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TaskMetricMini("Room Beans", formatCompactLiveCount(room.diamondScore), Modifier.weight(1f))
                                    TaskMetricMini("Seated Guests", "$seatsCount/${room.maxSeats.coerceAtLeast(1)}", Modifier.weight(1f))
                                    TaskMetricMini("Task Star", "Lv.${metrics.starLevel}", Modifier.weight(1f))
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { selectedTab = 1 },
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "Daily Missions",
                                            color = Color(0xFFB45309),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        )
                                    }
                                    Button(
                                        onClick = { selectedTab = 2 },
                                        shape = RoundedCornerShape(999.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)),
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

                // TAB 1: Daily Task (Matches Screenshot 1)
                1 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFFF59E0B),
                                        Color(0xFFFBBF24),
                                        Color(0xFFFDE68A),
                                        Color(0xFFFEF3C7)
                                    )
                                )
                            )
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Top Orange Hero Row
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Complete missions to get\nroom rewards!",
                                    fontSize = 18.sp,
                                    lineHeight = 23.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                DailyTaskHexEmblem(modifier = Modifier.size(68.dp))
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.25f),
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(20.dp)
                                    .clickable { showRulesNote = !showRulesNote }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "?",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        if (showRulesNote) {
                            Surface(
                                color = Color.White.copy(alpha = 0.94f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Complete Beans (50), Gift-givers (3), and Guest seat (20) targets each day before midnight to level up Stars 1–5 and unlock weekly room rewards.",
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF78350F),
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        // White Mission Card
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(16.dp),
                            shadowElevation = 3.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // 1..5 Star Milestone Stepper + Treasure Chest
                                DailyTaskStarStepper(
                                    currentStarLevel = metrics.starLevel,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // Task 1: Receiving Beans
                                DailyTaskMissionRow(
                                    title = "Receiving Beans",
                                    current = metrics.beansReceived,
                                    target = 50,
                                    actionLabel = null,
                                    actionEnabled = false,
                                    onAction = {}
                                )

                                // Task 2: Number of gift-givers
                                DailyTaskMissionRow(
                                    title = "Number of gift-givers",
                                    current = metrics.uniqueGivers,
                                    target = 3,
                                    actionLabel = if (metrics.uniqueGivers >= 3) "Done" else "Send",
                                    actionEnabled = metrics.uniqueGivers < 3,
                                    onAction = onOpenGift
                                )

                                // Task 3: Number of guest
                                DailyTaskMissionRow(
                                    title = "Number of guest",
                                    current = metrics.seatedGuests,
                                    target = 20,
                                    actionLabel = when {
                                        isHost || isSeatedGuest -> "Joined"
                                        else -> "Join"
                                    },
                                    actionEnabled = !isHost && !isSeatedGuest,
                                    onAction = onJoinSeat
                                )

                                // Countdown Footer
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    Text(
                                        text = "Points cleared daily:",
                                        fontSize = 11.5.sp,
                                        color = Color(0xFF6B7280)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = Color(0xFF6B7280),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = formatDailyCountdown(remainingResetMs),
                                        fontSize = 11.5.sp,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = Color(0xFF4B5563),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        // Bottom Card: Task completion reward / Room Rewards
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(16.dp),
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(bottom = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(0xFFFFFBEB), Color(0xFFFFFFFF))
                                            )
                                        )
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Task completion reward",
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF9A3412)
                                    )
                                }

                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Room Rewards",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF111827)
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                                    ) {
                                        WEEKLY_ROOM_REWARD_DAYS.forEachIndexed { idx, day ->
                                            val active = selectedWeekday == idx
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier.clickable { selectedWeekday = idx }
                                            ) {
                                                Text(
                                                    text = day,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (active) Color(0xFF111827) else Color(0xFF6B7280)
                                                )
                                                Spacer(Modifier.height(4.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .width(44.dp)
                                                        .height(2.dp)
                                                        .background(if (active) Color(0xFF111827) else Color.Transparent)
                                                )
                                            }
                                        }
                                    }

                                    val rewardsForDay = remember(selectedWeekday) {
                                        when (selectedWeekday) {
                                            0 -> "Audio Live Circle\n5min" to "Sparkle Mic Ring\n10min"
                                            1 -> "Audio Live Circle\n5min" to "Avatar Frame of multi-guest 5min"
                                            2 -> "Golden Seat Aura\n10min" to "VIP Entry Banner\n5min"
                                            3 -> "Neon Stage Tag\n10min" to "Audio Live Circle\n10min"
                                            4 -> "Showdown Boost\n15min" to "Avatar Frame of multi-guest 10min"
                                            5 -> "Weekend Crown\n15min" to "Golden Heat Flare\n15min"
                                            else -> "Sunday Treasure\n20min" to "Royal Room Frame\n15min"
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        RoomRewardPreviewTile(
                                            label = rewardsForDay.first,
                                            accent = Color(0xFFF59E0B),
                                            modifier = Modifier.weight(1f)
                                        )
                                        RoomRewardPreviewTile(
                                            label = rewardsForDay.second,
                                            accent = Color(0xFF14B8A6),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }

                // TAB 2: Real-time Heat List (Matches Screenshot 2)
                else -> {
                    val topThree = rankedHeatRooms.take(3)
                    val restRooms = rankedHeatRooms.drop(3)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                    ) {
                        // Subtle "? Rules" top-right action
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
                                    border = BorderStroke(1.dp, Color(0xFF9CA3AF)),
                                    color = Color.Transparent,
                                    modifier = Modifier.size(14.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("?", fontSize = 9.sp, color = Color(0xFF6B7280), fontWeight = FontWeight.Bold)
                                    }
                                }
                                Text(
                                    text = "Rules",
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF6B7280),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        if (showRulesNote) {
                            Surface(
                                color = Color(0xFFFFF7ED),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color(0xFFFED7AA)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Real-time Heat List ranks active live rooms by live heat, gifts, taps, and seated guest activity.",
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF9A3412),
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
                                // Top-3 Podium: #2 Left | #1 Center (Taller) | #3 Right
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

                        // Sticky Current Room Footer (matches bottom row `582 [avatar] Vane 🔥 9993`)
                        HorizontalDivider(color = Color(0xFFF3F4F6), thickness = 1.dp)
                        Surface(
                            color = Color.White,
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
                                    color = Color(0xFF6B7280),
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
                                    color = Color(0xFF111827),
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
                                        color = Color(0xFF374151)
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

@Composable
private fun DailyTaskStarStepper(
    currentStarLevel: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.height(38.dp),
        contentAlignment = Alignment.Center
    ) {
        // Track bar connecting stars 1..5 to chest
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFFF3F4F6))
        ) {
            val fillFraction = ((currentStarLevel - 1).coerceIn(0, 4) / 5f).coerceIn(0.08f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fillFraction)
                    .background(
                        Brush.horizontalGradient(listOf(Color(0xFFFDE047), Color(0xFFF59E0B)))
                    )
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (step in 1..5) {
                val isCurrent = step == currentStarLevel
                val unlocked = step <= currentStarLevel
                HeaderStarLevelBadge(
                    level = step,
                    unlocked = unlocked,
                    modifier = Modifier.size(
                        when {
                            isCurrent -> 34.dp
                            unlocked -> 26.dp
                            else -> 24.dp
                        }
                    )
                )
            }
            DailyTaskChestIcon(
                unlocked = currentStarLevel >= 5,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
private fun DailyTaskMissionRow(
    title: String,
    current: Int,
    target: Int,
    actionLabel: String?,
    actionEnabled: Boolean,
    onAction: () -> Unit
) {
    val completed = current >= target
    val progress = (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF78350F)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFF3F4F6))
                ) {
                    if (progress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFFEA580C), Color(0xFFF59E0B), Color(0xFFFBBF24))
                                    )
                                )
                        )
                    }
                }
                if (completed && actionLabel == null) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF59E0B)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Completed",
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
                Text(
                    text = "$current/$target",
                    fontSize = 11.5.sp,
                    color = if (current > 0) Color(0xFF78350F) else Color(0xFF9CA3AF),
                    fontWeight = if (completed) FontWeight.Bold else FontWeight.Medium
                )
            }
        }

        if (actionLabel != null) {
            Box(
                modifier = Modifier
                    .width(74.dp)
                    .height(30.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (actionEnabled) {
                            Brush.horizontalGradient(listOf(Color(0xFFF59E0B), Color(0xFFEA580C)))
                        } else {
                            Brush.horizontalGradient(listOf(Color(0xFFF3F4F6), Color(0xFFF3F4F6)))
                        }
                    )
                    .clickable(enabled = actionEnabled, onClick = onAction),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = actionLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (actionEnabled) Color.White else Color(0xFF9CA3AF)
                )
            }
        }
    }
}

@Composable
private fun RoomRewardPreviewTile(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFFF8FAFC),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.75.dp, Color(0xFFE5E7EB)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.5.dp, accent.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                color = Color(0xFF4B5563),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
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
        1 -> listOf(Color(0xFFFEF08A).copy(alpha = 0.72f), Color(0xFFFFFBEB), Color.White)
        2 -> listOf(Color(0xFFDBEAFE).copy(alpha = 0.85f), Color(0xFFF0F7FF), Color.White)
        else -> listOf(Color(0xFFFFE4D6).copy(alpha = 0.85f), Color(0xFFFFF5EE), Color.White)
    }
    val ringColor = when (rank) {
        1 -> Color(0xFFFACC15)
        2 -> Color(0xFFCBD5E1)
        else -> Color(0xFFFDBA74)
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
                        color = Color(0xFF9CA3AF)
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
                    color = Color(0xFF111827),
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
                        color = Color(0xFF374151)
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
                // Subtle wing flourishes on #1 badge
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
            color = Color.White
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
            color = Color(0xFF6B7280),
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
            color = Color(0xFF111827),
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
                color = Color(0xFF374151)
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
        val cyan = Color(0xFF22D3EE)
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

@Composable
internal fun LivePkChallengeDialog(
    currentRoomId: String,
    currentUid: String,
    otherLiveRooms: List<LiveRoom>,
    onChallenge: (LiveRoom) -> Unit,
    onDismiss: () -> Unit
) {
    val candidates = otherLiveRooms.filter { it.id != currentRoomId && it.hostUid != currentUid }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HirayaObsidian,
        title = { Text("Challenge Room to PK Battle") },
        text = {
            if (candidates.isEmpty()) {
                Text("No other live rooms are currently open to challenge.")
            } else {
                LazyColumn(modifier = Modifier.height(220.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(candidates, key = { it.id }) { target ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onChallenge(target) },
                            color = HirayaSurface,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HirayaAvatar(target.hostAvatar, target.hostName, size = 36.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(target.hostName, style = MaterialTheme.typography.titleSmall)
                                    Text(target.title, style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary), maxLines = 1)
                                }
                                Text("Challenge", style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LiveYouTubeSearchSheet(
    room: LiveRoom,
    youtubeQuery: String,
    youtubeResults: List<YouTubeSearchResult>,
    isSearchingYoutube: Boolean,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onStartYouTube: (YouTubeSearchResult) -> Unit,
    onStopYouTube: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = HirayaObsidian) {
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
                Text("Watch Together (YouTube)", style = MaterialTheme.typography.titleLarge)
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
                    onValueChange = onQueryChange,
                    placeholder = { Text("Search music videos, karaoke, OPM...") },
                    singleLine = true,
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

            if (isSearchingYoutube) {
                Box(modifier = Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = HirayaGold)
                }
            } else if (youtubeResults.isEmpty()) {
                Text(
                    "Search YouTube to play a synchronized video for everyone in this room.",
                    style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(youtubeResults, key = { it.videoId }) { item ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onStartYouTube(item); onDismiss() },
                            color = HirayaSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, HirayaBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AsyncImage(
                                    model = item.thumbnailUrl,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(88.dp)
                                        .height(52.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(item.channelTitle, style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextSecondary), maxLines = 1)
                                }
                                Icon(Icons.Rounded.PlayCircle, contentDescription = "Play", tint = HirayaGold)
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
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = HirayaSurface) {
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
            Text(event.title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            if (event.subtitle.isNotBlank()) {
                Text(event.subtitle, fontSize = 13.sp, color = HirayaTextSecondary)
            }
            if (event.rewardHighlight.isNotBlank()) {
                Text("Reward: ${event.rewardHighlight}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = HirayaGold)
            }
            if (event.endsAtLabel.isNotBlank()) {
                Text(event.endsAtLabel, fontSize = 11.5.sp, color = HirayaTextMuted)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
