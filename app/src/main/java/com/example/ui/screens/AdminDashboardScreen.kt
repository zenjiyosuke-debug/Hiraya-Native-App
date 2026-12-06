package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.domain.RoomDailyTaskEngine
import com.example.data.model.Announcement
import com.example.data.model.GlobalRankCategory
import com.example.data.model.LiveRoom
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.ModerationQueueItem
import com.example.data.model.ModerationReport
import com.example.data.model.RankingAuditLog
import com.example.data.model.RankingPeriodDoc
import com.example.data.model.RankingRulesConfig
import com.example.data.model.RoomDailyTaskConfig
import com.example.data.model.RoomTaskAuditLog
import com.example.ui.components.HirayaAppBackdrop
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.HirayaGradientButton
import com.example.ui.components.LiveBadge
import com.example.ui.components.NeonBorderCard
import com.example.ui.components.RoleBadge
import com.example.ui.components.stableNavigationBarsPadding
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaCyan
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaInnerPanel
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVoid

@Composable
fun AdminDashboardScreen(
    members: List<MemberDirectoryProfile>,
    liveRooms: List<LiveRoom>,
    reports: List<ModerationReport>,
    moderationQueue: List<ModerationQueueItem>,
    announcements: List<Announcement>,
    onBack: () -> Unit,
    onUpdateMember: (uid: String, status: String, role: String, isMuted: Boolean, verified: Boolean, creator: Boolean) -> Unit,
    onEndLiveRoom: (String) -> Unit,
    onResolveModeration: (String, String) -> Unit,
    onResolveReport: (String, String, String) -> Unit,
    onCreateAnnouncement: (title: String, body: String, category: String, pinned: Boolean) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    roomTaskConfig: RoomDailyTaskConfig = RoomDailyTaskConfig(),
    roomTaskAuditLogs: List<RoomTaskAuditLog> = emptyList(),
    onSaveRoomTaskConfig: (RoomDailyTaskConfig, String) -> Unit = { _, _ -> },
    onToggleRoomTaskPunishment: (LiveRoom, String, Boolean, String) -> Unit = { _, _, _, _ -> },
    onReverseRoomGiftContribution: (roomId: String, dateKey: String, targetUid: String, txId: String, beansToDeduct: Int, reason: String) -> Unit = { _, _, _, _, _, _ -> },
    rankingRulesConfig: RankingRulesConfig = RankingRulesConfig(),
    activeRankingPeriods: List<RankingPeriodDoc> = emptyList(),
    rankingAuditLogs: List<RankingAuditLog> = emptyList()
) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Members", "Live Rooms", "Moderation", "Announcements", "Room Tasks", "Rankings")

    var annTitle by remember { mutableStateOf("") }
    var annBody by remember { mutableStateOf("") }
    var annPinned by remember { mutableStateOf(true) }

    // Room Tasks Governance State
    var taskEnabled by remember(roomTaskConfig) { mutableStateOf(roomTaskConfig.isEnabled) }
    var excludeHostMic by remember(roomTaskConfig) { mutableStateOf(roomTaskConfig.excludeHostFromMic) }
    var timezoneInput by remember(roomTaskConfig) { mutableStateOf(roomTaskConfig.timezoneId) }
    var claimWindowInput by remember(roomTaskConfig) { mutableStateOf(roomTaskConfig.claimWindowHours.toString()) }
    var pointsPerBeanInput by remember(roomTaskConfig) { mutableStateOf(roomTaskConfig.pointsPerBean.toString()) }
    var micPointInput by remember(roomTaskConfig) { mutableStateOf(roomTaskConfig.micPointPerUniqueUid.toString()) }
    var giverPointInput by remember(roomTaskConfig) { mutableStateOf(roomTaskConfig.giverPointPerUniqueUid.toString()) }
    var policySelected by remember(roomTaskConfig) { mutableStateOf(roomTaskConfig.postThresholdWindowPolicy) }
    var graceMinInput by remember(roomTaskConfig) { mutableStateOf(roomTaskConfig.postThresholdGraceMinutes.toString()) }
    var eligibleMultiGuest by remember(roomTaskConfig) { mutableStateOf("multi_guest" in roomTaskConfig.eligibleRoomTypes) }
    var eligibleVoice by remember(roomTaskConfig) { mutableStateOf("voice" in roomTaskConfig.eligibleRoomTypes) }
    var eligibleVideo by remember(roomTaskConfig) { mutableStateOf("video" in roomTaskConfig.eligibleRoomTypes) }
    val thresholdInputs = remember(roomTaskConfig) {
        mutableStateMapOf<Int, String>().apply {
            roomTaskConfig.milestones.forEach { put(it.level, it.threshold.toString()) }
        }
    }
    var configNote by remember { mutableStateOf("Admin threshold & rules update") }
    var revRoomId by remember(liveRooms) { mutableStateOf(liveRooms.firstOrNull()?.id.orEmpty()) }
    var revTargetUid by remember { mutableStateOf("") }
    var revTxId by remember { mutableStateOf("") }
    var revBeans by remember { mutableStateOf("") }
    var revReason by remember { mutableStateOf("Fraudulent / reversed gift transaction") }
    var punishmentReason by remember { mutableStateOf("Policy violation: suspended daily tasks") }
    val todayDateKey = remember(roomTaskConfig) {
        RoomDailyTaskEngine.computeCycleWindow(
            timezoneId = roomTaskConfig.timezoneId,
            resetHour = roomTaskConfig.resetHour,
            resetMinute = roomTaskConfig.resetMinute,
            claimWindowHours = roomTaskConfig.claimWindowHours
        ).dateKey
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HirayaAppBackdrop()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .stableNavigationBarsPadding()
        ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("HIRAYA Admin Console", style = MaterialTheme.typography.titleLarge)
        }

        ScrollableTabRow(
            selectedTabIndex = tab,
            containerColor = Color.Transparent,
            contentColor = HirayaGold,
            edgePadding = 12.dp,
            divider = {}
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = tab == idx,
                    onClick = { tab = idx },
                    modifier = when (idx) {
                        5 -> Modifier.testTag("admin_tab_room_tasks")
                        6 -> Modifier.testTag("admin_tab_rankings")
                        else -> Modifier
                    },
                    text = {
                        Text(label, style = MaterialTheme.typography.labelLarge.copy(color = if (tab == idx) HirayaGold else HirayaTextSecondary))
                    }
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(14.dp, 10.dp, 14.dp, 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (tab) {
                0 -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AdminStatTile("Members", members.size.toString(), Modifier.weight(1f))
                            AdminStatTile("Live Rooms", liveRooms.size.toString(), Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AdminStatTile("Open Reports", reports.count { it.status == "open" }.toString(), Modifier.weight(1f))
                            AdminStatTile("AI Queue", moderationQueue.count { it.status == "pending_review" }.toString(), Modifier.weight(1f))
                        }
                    }
                }

                1 -> {
                    items(members, key = { it.uid }) { m ->
                        Surface(color = HirayaSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, HirayaBorder)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    HirayaAvatar(m.profilePicture, m.displayName, size = 42.dp, role = m.familyRole)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(m.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text("@${m.username} · ${m.accountStatus}", style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
                                    }
                                    RoleBadge(m.familyRole)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            onUpdateMember(m.uid, m.accountStatus, m.familyRole, !m.isMuted, m.isVerifiedBadge, m.isCreatorBadge)
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (m.isMuted) "Unmute" else "Mute")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onUpdateMember(m.uid, m.accountStatus, m.familyRole, m.isMuted, !m.isVerifiedBadge, m.isCreatorBadge)
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (m.isVerifiedBadge) "Unverify" else "Verify")
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    if (liveRooms.isEmpty()) {
                        item { Text("No active live rooms.", style = MaterialTheme.typography.bodyMedium.copy(color = HirayaTextMuted)) }
                    } else {
                        items(liveRooms, key = { it.id }) { room ->
                            Surface(color = HirayaSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, HirayaBorder)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        LiveBadge(room.typeEnum.label.uppercase())
                                        Spacer(Modifier.height(4.dp))
                                        Text(room.title, style = MaterialTheme.typography.titleSmall)
                                        Text("Host: ${room.hostName}", style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
                                    }
                                    Button(
                                        onClick = { onEndLiveRoom(room.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = HirayaCrimson)
                                    ) {
                                        Text("End")
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    item { Text("AI Moderation Queue (${moderationQueue.size})", style = MaterialTheme.typography.titleSmall) }
                    items(moderationQueue, key = { it.id }) { item ->
                        Surface(color = HirayaSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, HirayaBorder)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${item.targetName} · ${item.decision.uppercase()} (${item.status})", style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold))
                                Text(item.contentText, style = MaterialTheme.typography.bodySmall)
                                Text(item.reason, style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
                                if (item.status == "pending_review") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { onResolveModeration(item.id, "approved") }, colors = ButtonDefaults.buttonColors(containerColor = HirayaEmerald)) {
                                            Text("Approve")
                                        }
                                        Button(onClick = { onResolveModeration(item.id, "blocked") }, colors = ButtonDefaults.buttonColors(containerColor = HirayaCrimson)) {
                                            Text("Block")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item { Text("User Reports (${reports.size})", style = MaterialTheme.typography.titleSmall) }
                    items(reports, key = { it.id }) { r ->
                        Surface(color = HirayaSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, HirayaBorder)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${r.targetLabel} (${r.status.uppercase()})", style = MaterialTheme.typography.titleSmall)
                                Text(r.reason, style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
                                if (r.status == "open") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { onResolveReport(r.id, "resolved", "Reviewed by admin") }) { Text("Resolve") }
                                        OutlinedButton(onClick = { onResolveReport(r.id, "dismissed", "No policy breach") }) { Text("Dismiss") }
                                    }
                                }
                            }
                        }
                    }
                }

                4 -> {
                    item {
                        NeonBorderCard {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Publish Announcement", style = MaterialTheme.typography.titleMedium)
                                OutlinedTextField(value = annTitle, onValueChange = { annTitle = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = annBody, onValueChange = { annBody = it }, label = { Text("Message Body") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Pin to top of Community Hub")
                                    Switch(checked = annPinned, onCheckedChange = { annPinned = it })
                                }
                                HirayaGradientButton(
                                    text = "Publish Announcement",
                                    enabled = annTitle.length >= 2 && annBody.length >= 2,
                                    onClick = {
                                        onCreateAnnouncement(annTitle, annBody, "general", annPinned)
                                        annTitle = ""
                                        annBody = ""
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    items(announcements, key = { it.id }) { a ->
                        Surface(color = HirayaSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, HirayaBorder)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(a.title, style = MaterialTheme.typography.titleSmall)
                                    Text(a.body, style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary), maxLines = 2)
                                }
                                IconButton(onClick = { onDeleteAnnouncement(a.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = HirayaCrimson)
                                }
                            }
                        }
                    }
                }

                5 -> {
                    item {
                        NeonBorderCard {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Room Daily Tasks Global Config", style = MaterialTheme.typography.titleMedium.copy(color = HirayaGold))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Enable Room Daily Tasks", style = MaterialTheme.typography.bodyMedium)
                                    Switch(checked = taskEnabled, onCheckedChange = { taskEnabled = it })
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Exclude Host From Mic Point", style = MaterialTheme.typography.bodyMedium)
                                    Switch(checked = excludeHostMic, onCheckedChange = { excludeHostMic = it })
                                }
                                Text("Eligible Room Types", style = MaterialTheme.typography.labelMedium.copy(color = HirayaTextSecondary))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        Triple("multi_guest", "Multi-Guest", eligibleMultiGuest to { v: Boolean -> eligibleMultiGuest = v }),
                                        Triple("voice", "Voice", eligibleVoice to { v: Boolean -> eligibleVoice = v }),
                                        Triple("video", "Video", eligibleVideo to { v: Boolean -> eligibleVideo = v })
                                    ).forEach { (_, title, pair) ->
                                        val (checked, setter) = pair
                                        OutlinedButton(
                                            onClick = { setter(!checked) },
                                            border = BorderStroke(1.dp, if (checked) HirayaCyan else HirayaBorder),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(title, fontSize = 11.sp, color = if (checked) HirayaCyan else HirayaTextMuted)
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = timezoneInput,
                                        onValueChange = { timezoneInput = it },
                                        label = { Text("Timezone") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1.3f)
                                    )
                                    OutlinedTextField(
                                        value = claimWindowInput,
                                        onValueChange = { claimWindowInput = it.filter(Char::isDigit) },
                                        label = { Text("Claim Hrs") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = pointsPerBeanInput,
                                        onValueChange = { pointsPerBeanInput = it.filter(Char::isDigit) },
                                        label = { Text("Pts/Bean") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = micPointInput,
                                        onValueChange = { micPointInput = it.filter(Char::isDigit) },
                                        label = { Text("Mic Pt") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = giverPointInput,
                                        onValueChange = { giverPointInput = it.filter(Char::isDigit) },
                                        label = { Text("Giver Pt") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Text("Post-Threshold Contributor Window Policy", style = MaterialTheme.typography.labelMedium.copy(color = HirayaTextSecondary))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        "snapshot_at_unlock" to "Snapshot",
                                        "grace_window" to "Grace",
                                        "same_cycle" to "Same Cycle"
                                    ).forEach { (key, label) ->
                                        val selected = policySelected == key
                                        OutlinedButton(
                                            onClick = { policySelected = key },
                                            border = BorderStroke(1.dp, if (selected) HirayaGold else HirayaBorder),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(label, fontSize = 11.sp, color = if (selected) HirayaGold else HirayaTextMuted)
                                        }
                                    }
                                }
                                if (policySelected == "grace_window") {
                                    OutlinedTextField(
                                        value = graceMinInput,
                                        onValueChange = { graceMinInput = it.filter(Char::isDigit) },
                                        label = { Text("Grace Window (minutes)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                Text("Milestone Point Thresholds (Lv.1–Lv.6)", style = MaterialTheme.typography.labelMedium.copy(color = HirayaTextSecondary))
                                roomTaskConfig.milestones.sortedBy { it.level }.chunked(2).forEach { pair ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        pair.forEach { m ->
                                            OutlinedTextField(
                                                value = thresholdInputs[m.level] ?: m.threshold.toString(),
                                                onValueChange = { thresholdInputs[m.level] = it.filter(Char::isDigit) },
                                                label = { Text("Lv.${m.level} (${m.title})") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = configNote,
                                    onValueChange = { configNote = it },
                                    label = { Text("Audit Note") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                HirayaGradientButton(
                                    text = "Save Room Task Config",
                                    onClick = {
                                        val types = buildList {
                                            if (eligibleMultiGuest) add("multi_guest")
                                            if (eligibleVoice) add("voice")
                                            if (eligibleVideo) add("video")
                                        }.ifEmpty { listOf("multi_guest", "voice") }
                                        val updatedMilestones = roomTaskConfig.milestones.map { m ->
                                            val parsed = thresholdInputs[m.level]?.toIntOrNull()?.coerceAtLeast(10) ?: m.threshold
                                            m.copy(threshold = parsed)
                                        }
                                        val nextCfg = roomTaskConfig.copy(
                                            isEnabled = taskEnabled,
                                            eligibleRoomTypes = types,
                                            timezoneId = timezoneInput.ifBlank { "Asia/Manila" },
                                            claimWindowHours = claimWindowInput.toIntOrNull()?.coerceIn(1, 168) ?: 48,
                                            pointsPerBean = pointsPerBeanInput.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                            micPointPerUniqueUid = micPointInput.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                            giverPointPerUniqueUid = giverPointInput.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                            excludeHostFromMic = excludeHostMic,
                                            postThresholdWindowPolicy = policySelected,
                                            postThresholdGraceMinutes = graceMinInput.toIntOrNull()?.coerceIn(0, 120) ?: 5,
                                            milestones = updatedMilestones
                                        )
                                        onSaveRoomTaskConfig(nextCfg, configNote.ifBlank { "Admin config update" })
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_save_room_task_config")
                                )
                            }
                        }
                    }

                    // Active Room Punishment / Disable Controls
                    item {
                        NeonBorderCard {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Cycle Punishment & Room Restriction ($todayDateKey)", style = MaterialTheme.typography.titleSmall.copy(color = HirayaCrimson))
                                OutlinedTextField(
                                    value = punishmentReason,
                                    onValueChange = { punishmentReason = it },
                                    label = { Text("Restriction / Restoration Reason") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (liveRooms.isEmpty()) {
                                    Text("No live rooms active right now.", style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted))
                                } else {
                                    liveRooms.forEach { room ->
                                        Surface(color = HirayaInnerPanel, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, HirayaBorder)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(room.title, style = MaterialTheme.typography.labelLarge)
                                                    Text("Host: ${room.hostName} · ${room.id}", style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextMuted))
                                                }
                                                Button(
                                                    onClick = { onToggleRoomTaskPunishment(room, todayDateKey, true, punishmentReason) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = HirayaCrimson)
                                                ) {
                                                    Text("Disable", fontSize = 11.sp)
                                                }
                                                OutlinedButton(
                                                    onClick = { onToggleRoomTaskPunishment(room, todayDateKey, false, punishmentReason) }
                                                ) {
                                                    Text("Enable", fontSize = 11.sp, color = HirayaEmerald)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Fraud / Canceled Gift Contribution Reversal
                    item {
                        NeonBorderCard {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Reverse Fraudulent / Canceled Gift Contribution", style = MaterialTheme.typography.titleSmall.copy(color = HirayaGold))
                                OutlinedTextField(value = revRoomId, onValueChange = { revRoomId = it }, label = { Text("Room ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = revTargetUid, onValueChange = { revTargetUid = it }, label = { Text("Sender UID") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = revTxId, onValueChange = { revTxId = it }, label = { Text("Gift Tx ID") }, singleLine = true, modifier = Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = revBeans,
                                        onValueChange = { revBeans = it.filter(Char::isDigit) },
                                        label = { Text("Beans to Deduct") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(value = revReason, onValueChange = { revReason = it }, label = { Text("Reason") }, singleLine = true, modifier = Modifier.weight(1.4f))
                                }
                                Button(
                                    onClick = {
                                        val beans = revBeans.toIntOrNull() ?: 0
                                        if (revRoomId.isNotBlank() && revTargetUid.isNotBlank() && beans > 0) {
                                            onReverseRoomGiftContribution(revRoomId.trim(), todayDateKey, revTargetUid.trim(), revTxId.trim(), beans, revReason)
                                            revBeans = ""
                                            revTxId = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = HirayaCrimson),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_reverse_gift_button")
                                ) {
                                    Text("Reverse Gift Points & Audit", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Immutable Audit Logs Feed
                    item {
                        Text("Room Task Audit Logs (${roomTaskAuditLogs.size})", style = MaterialTheme.typography.titleSmall.copy(color = HirayaCyan))
                    }
                    if (roomTaskAuditLogs.isEmpty()) {
                        item { Text("No Room Daily Task audit events yet.", style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted)) }
                    } else {
                        items(roomTaskAuditLogs, key = { it.id }) { log ->
                            Surface(color = HirayaSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, HirayaBorder)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "${log.action.uppercase()} · ${log.roomId.ifBlank { "global" }} (${log.dateKey.ifBlank { "-" }})",
                                        style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold, fontWeight = FontWeight.Bold)
                                    )
                                    Text(log.reason, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = "Actor: ${log.actorName.ifBlank { log.actorUid }} · ΔBeans ${log.deltaBeans} · ΔPts ${log.deltaPoints}",
                                        style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextSecondary)
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    item {
                        NeonBorderCard {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Global Ranking Governance (UTC)",
                                    style = MaterialTheme.typography.titleMedium.copy(color = HirayaGold)
                                )
                                Text(
                                    text = "Only 3 Global Categories: Room Rank, Popularity Rank, Rich Rank. No regional leaderboards and no score decay.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                                )
                                Text(
                                    text = "Room Rank: Verified Beans earned inside each live room (UTC Hours / Daily / Weekly · Independent of wallet withdrawals).",
                                    style = MaterialTheme.typography.labelSmall.copy(color = HirayaCyan)
                                )
                                Text(
                                    text = "Popularity Rank: Host total verified Beans earned across valid gifts (UTC Hours / Daily / Weekly · Powers Discover visibility).",
                                    style = MaterialTheme.typography.labelSmall.copy(color = HirayaEmerald)
                                )
                                Text(
                                    text = "Rich Rank: Total Diamonds spent sending verified gifts · Discovery Fair Exposure: Rotation every ${rankingRulesConfig.discoveryWeights.fairExposureRotationMinutes}m · Fair rotation slot every ${rankingRulesConfig.discoveryWeights.explorationSlotInterval} cards (quota ${rankingRulesConfig.discoveryWeights.explorationSlotQuota})",
                                    style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextSecondary)
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Active Server UTC Periods (${activeRankingPeriods.size})",
                            style = MaterialTheme.typography.titleSmall.copy(color = HirayaGold)
                        )
                    }
                    if (activeRankingPeriods.isEmpty()) {
                        item {
                            Text(
                                text = "Using deterministic client-synced UTC period windows until server period documents are provisioned.",
                                style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted)
                            )
                        }
                    } else {
                        items(activeRankingPeriods, key = { it.id }) { p ->
                            Surface(color = HirayaSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, HirayaBorder)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${GlobalRankCategory.fromId(p.category).label} · ${p.period.uppercase()}",
                                            style = MaterialTheme.typography.labelLarge.copy(color = Color.White, fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "Period Key: ${p.periodKey}",
                                            style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextSecondary)
                                        )
                                    }
                                    Text(
                                        text = p.status.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(color = HirayaCyan, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Ranking Anti-Cheat & Adjustment Logs (${rankingAuditLogs.size})",
                            style = MaterialTheme.typography.titleSmall.copy(color = HirayaCyan)
                        )
                    }
                    if (rankingAuditLogs.isEmpty()) {
                        item {
                            Text(
                                text = "No ranking anti-cheat or adjustment audit events logged yet.",
                                style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted)
                            )
                        }
                    } else {
                        items(rankingAuditLogs, key = { it.id }) { log ->
                            Surface(color = HirayaSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, HirayaBorder)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "${log.action.uppercase()} · ${GlobalRankCategory.fromId(log.category).label} (${log.periodKey.ifBlank { "-" }})",
                                        style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold, fontWeight = FontWeight.Bold)
                                    )
                                    Text(log.reason, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = "Target: ${log.targetId.ifBlank { "-" }} · ΔScore ${log.deltaScore} · Actor: ${log.actorName.ifBlank { log.actorUid }}",
                                        style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextSecondary)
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
private fun AdminStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    NeonBorderCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium.copy(color = HirayaGold))
            Text(label, style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
        }
    }
}
