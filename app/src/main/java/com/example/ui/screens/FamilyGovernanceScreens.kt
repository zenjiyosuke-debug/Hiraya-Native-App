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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.catalog.DefaultFamilyData
import com.example.data.catalog.MembersRosterData
import com.example.data.model.LeadershipRosterEntry
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.NeonBorderCard
import com.example.ui.components.RoleBadge
import com.example.ui.theme.CinzelFamily
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletSoft
import com.example.ui.theme.HirayaVoid
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun FamilyGovernanceScreen(
    leadershipRoster: List<LeadershipRosterEntry>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableIntStateOf(0) }
    var memberQuery by remember { mutableStateOf("") }
    var badgeFilter by remember { mutableStateOf("ALL") }

    val tabs = listOf("Leadership", "106+ Members", "Attendance", "Quota Policy", "Official Rules")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HirayaVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("family_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("HIRAYA Family Governance", style = MaterialTheme.typography.titleLarge)
        }

        ScrollableTabRow(
            selectedTabIndex = tab,
            containerColor = HirayaVoid,
            contentColor = HirayaGold,
            edgePadding = 12.dp,
            divider = {}
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = tab == idx,
                    onClick = { tab = idx },
                    text = {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = if (tab == idx) HirayaGold else HirayaTextSecondary
                            )
                        )
                    }
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(14.dp, 12.dp, 14.dp, 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (tab) {
                0 -> {
                    items(leadershipRoster, key = { it.id }) { leader ->
                        NeonBorderCard {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HirayaAvatar(
                                    imageUrl = leader.avatarUrl,
                                    displayName = leader.name,
                                    size = 60.dp,
                                    role = leader.role
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(leader.name, style = MaterialTheme.typography.titleMedium)
                                        RoleBadge(leader.role)
                                    }
                                    Text(leader.specialty, style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold))
                                    Text(leader.bio, style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
                                    if (leader.bigoId.isNotBlank()) {
                                        Text("ID: ${leader.bigoId}", style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextMuted))
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        OutlinedTextField(
                            value = memberQuery,
                            onValueChange = { memberQuery = it },
                            placeholder = { Text("Search ${MembersRosterData.ALL_MEMBERS.size} HIRAYA members...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("family_directory_search")
                        )
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("ALL", "Elite", "Senior", "Regular", "Newbie").forEach { b ->
                                val selected = badgeFilter == b
                                Surface(
                                    modifier = Modifier.weight(1f).height(34.dp).clickable { badgeFilter = b },
                                    color = if (selected) HirayaViolet else HirayaSurface,
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, if (selected) HirayaGold else HirayaBorder)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(b, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                    val filtered = MembersRosterData.ALL_MEMBERS.filter { m ->
                        val q = memberQuery.trim().lowercase()
                        val matchesQ = q.isBlank() || m.name.lowercase().contains(q) || m.displayIgn.lowercase().contains(q)
                        val matchesB = badgeFilter == "ALL" || m.badge.equals(badgeFilter, ignoreCase = true)
                        matchesQ && matchesB
                    }
                    items(filtered, key = { it.id }) { m ->
                        Surface(color = HirayaSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, HirayaBorder)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("#${m.rankIndex}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily, color = HirayaGold))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(m.name, style = MaterialTheme.typography.titleSmall)
                                        if (m.roleOverline.isNotBlank()) {
                                            RoleBadge(m.roleOverline)
                                        }
                                    }
                                    Text(m.displayIgn, style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    if (m.badge.isNotBlank()) {
                                        Text(m.badge, style = MaterialTheme.typography.labelSmall.copy(color = HirayaVioletSoft))
                                    }
                                    Text("${m.combatPoints} CP", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, color = HirayaGold))
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        NeonBorderCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = HirayaGold)
                                    Text("9:30 PM Manila Daily Attendance", style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    "Monday–Friday are mandatory Family Days. Saturday–Sunday are Free Days for personal rest or open streaming.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                                )
                            }
                        }
                    }
                    items(DefaultFamilyData.ATTENDANCE_DAYS) { day ->
                        Surface(
                            color = if (day.isFreeDay) Color(0xFF152D27) else HirayaSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (day.isFreeDay) HirayaEmerald.copy(0.5f) else HirayaBorder)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${day.shortLabel} · ${day.fullLabel}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (day.isFreeDay) "FREE DAY" else "9:30 PM MNL · FAMILY",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (day.isFreeDay) HirayaEmerald else HirayaGold
                                    )
                                )
                            }
                        }
                    }
                }

                3 -> {
                    item {
                        NeonBorderCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = HirayaGold)
                                    Text("PK & Quota Responsibility", style = MaterialTheme.typography.titleMedium)
                                }
                                Text(DefaultFamilyData.QUOTA_POLICY_INTRO, style = MaterialTheme.typography.bodyMedium)
                                DefaultFamilyData.QUOTA_POLICY_POINTS.forEachIndexed { idx, p ->
                                    Text("${idx + 1}. $p", style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
                                }
                                Spacer(Modifier.height(4.dp))
                                Text("Manager Reminder", style = MaterialTheme.typography.titleSmall.copy(color = HirayaGold))
                                DefaultFamilyData.QUOTA_REMINDERS.forEach { r ->
                                    Text("• $r", style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
                                }
                            }
                        }
                    }
                }

                4 -> {
                    items(DefaultFamilyData.OFFICIAL_RULES, key = { it.number }) { rule ->
                        Surface(color = HirayaSurface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, HirayaBorder)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(rule.number, style = MaterialTheme.typography.titleMedium.copy(fontFamily = CinzelFamily, color = HirayaGold))
                                    Text(rule.title, style = MaterialTheme.typography.titleMedium)
                                }
                                rule.points.forEach { pt ->
                                    Text("• $pt", style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
                                }
                            }
                        }
                    }
                    item {
                        NeonBorderCard {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Gavel, contentDescription = null, tint = HirayaCrimson)
                                    Text("3-Tier Violation Matrix", style = MaterialTheme.typography.titleMedium)
                                }
                                DefaultFamilyData.VIOLATION_TIERS.forEach { tier ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(tier.offense, style = MaterialTheme.typography.labelLarge)
                                        Text(tier.penalty, style = MaterialTheme.typography.labelLarge.copy(color = HirayaCrimson))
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
