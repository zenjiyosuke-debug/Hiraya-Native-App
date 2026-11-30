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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.Announcement
import com.example.data.model.LiveRoom
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.ModerationQueueItem
import com.example.data.model.ModerationReport
import com.example.ui.components.HirayaAppBackdrop
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.HirayaGradientButton
import com.example.ui.components.LiveBadge
import com.example.ui.components.NeonBorderCard
import com.example.ui.components.RoleBadge
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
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
    onDeleteAnnouncement: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Members", "Live Rooms", "Moderation", "Announcements")

    var annTitle by remember { mutableStateOf("") }
    var annBody by remember { mutableStateOf("") }
    var annPinned by remember { mutableStateOf(true) }

    Box(modifier = Modifier.fillMaxSize()) {
        HirayaAppBackdrop()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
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
