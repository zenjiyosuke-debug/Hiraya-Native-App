package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Diversity3
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.TimeUtils
import com.example.data.model.FollowRelation
import com.example.data.model.GiftTransaction
import com.example.data.model.LiveRoom
import com.example.data.model.MediaPost
import com.example.data.model.ReportAppeal
import com.example.data.model.SocialLinks
import com.example.data.model.UserAccount
import com.example.data.model.UserWarning
import com.example.data.model.WalletAccount
import com.example.ui.components.BeanPill
import com.example.ui.components.DiamondPill
import com.example.ui.components.HirayaGradientButton
import com.example.ui.components.HirayaImage
import com.example.ui.components.RoleBadge
import com.example.ui.theme.CinzelFamily
import com.example.ui.theme.HirayaAmber
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaGoldLight
import com.example.ui.theme.HirayaInnerPanel
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletSoft
import com.example.ui.theme.HirayaVoid
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    account: UserAccount,
    wallet: WalletAccount,
    follows: List<FollowRelation>,
    myPosts: List<MediaPost>,
    myRooms: List<LiveRoom>,
    myGifts: List<GiftTransaction>,
    onOpenWallet: () -> Unit,
    onOpenEvents: () -> Unit,
    onOpenFamily: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAdmin: () -> Unit,
    onEnterRoom: (LiveRoom) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0=Posts, 1=Live, 2=Gifts
    var copiedBigoId by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(copiedBigoId) {
        if (copiedBigoId) {
            delay(1500L)
            copiedBigoId = false
        }
    }

    val followersCount = remember(follows, account.uid) { follows.count { it.targetUid == account.uid } }
    val followingCount = remember(follows, account.uid) { follows.count { it.followerUid == account.uid } }
    val likesCount = remember(myPosts) { myPosts.sumOf { it.reactions.size } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(HirayaVoid),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Main Web-Matched Profile Card
        item {
            Surface(
                color = HirayaSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Cover Banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp)
                            .background(HirayaInnerPanel)
                    ) {
                        if (account.coverPhoto.isNotBlank()) {
                            HirayaImage(
                                urlOrKey = account.coverPhoto,
                                contentDescription = "Profile Banner",
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                HirayaViolet.copy(alpha = 0.85f),
                                                Color(0xFFDB2777).copy(alpha = 0.85f),
                                                HirayaAmber.copy(alpha = 0.85f)
                                            )
                                        )
                                    )
                            )
                        }
                    }

                    // Body overlapping Cover Banner
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Rounded-square gradient-framed avatar matching Web ProfilePages
                            Box(
                                modifier = Modifier
                                    .offset(y = (-34).dp)
                                    .size(88.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(HirayaViolet, HirayaMagenta, HirayaAmber)
                                            )
                                        )
                                        .padding(2.5.dp)
                                        .clip(RoundedCornerShape(13.5.dp))
                                        .background(HirayaVoid),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (account.profilePicture.isNotBlank()) {
                                        HirayaImage(
                                            urlOrKey = account.profilePicture,
                                            contentDescription = "${account.displayName} avatar",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text(
                                            text = account.displayName.trim().take(1).uppercase().ifBlank { "H" },
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontFamily = CinzelFamily,
                                                color = HirayaGold
                                            )
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(2.dp)
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF10B981))
                                        .border(2.dp, HirayaSurface, CircleShape)
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .offset(y = (-8).dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = account.displayName,
                                        style = TextStyle(
                                            brush = Brush.horizontalGradient(
                                                listOf(Color(0xFFFFF7D6), HirayaGoldLight, HirayaMagenta)
                                            ),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 20.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (account.isVerifiedBadge) {
                                        Icon(
                                            imageVector = Icons.Rounded.Verified,
                                            contentDescription = "Verified",
                                            tint = HirayaGold,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = buildString {
                                        append("@${account.username}")
                                        val loc = listOf(account.city, account.country)
                                            .filter { it.isNotBlank() }
                                            .joinToString(", ")
                                        if (loc.isNotBlank()) append(" · $loc")
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = HirayaTextSecondary,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Badges + Wallet + Edit Profile Row
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.offset(y = (-12).dp)
                        ) {
                            RoleBadge(account.familyRole)
                            Surface(
                                color = HirayaInnerPanel,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                            ) {
                                Text(
                                    text = "Lv.${account.userLevel} · VIP ${account.vipLevel}",
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = HirayaVioletSoft,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            DiamondPill(wallet.diamondBalance, onClick = onOpenWallet)
                            BeanPill(wallet.earningsDiamonds)
                            Surface(
                                onClick = onOpenSettings,
                                color = Color.Transparent,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.testTag("profile_settings_button")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .background(
                                            Brush.horizontalGradient(listOf(HirayaViolet, HirayaMagenta))
                                        )
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit Profile & Settings",
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Edit Profile",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }

                        // Social Counters Row: Followers | Following | Likes
                        Surface(
                            color = HirayaInnerPanel,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatChip(followersCount.toString(), "Followers", Color.White, Modifier.weight(1f))
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(28.dp)
                                        .background(Color.White.copy(alpha = 0.10f))
                                )
                                StatChip(followingCount.toString(), "Following", Color.White, Modifier.weight(1f))
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(28.dp)
                                        .background(Color.White.copy(alpha = 0.10f))
                                )
                                StatChip(likesCount.toString(), "Likes", HirayaGold, Modifier.weight(1f))
                            }
                        }

                        // User ID Card with Copy Button
                        Surface(
                            color = HirayaInnerPanel,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "USER ID",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = HirayaTextMuted,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp
                                        )
                                    )
                                    Text(
                                        text = account.bigoId,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            color = HirayaVioletSoft,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                                Surface(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(account.bigoId))
                                        copiedBigoId = true
                                    },
                                    color = HirayaSurface,
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (copiedBigoId) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy User ID",
                                            tint = if (copiedBigoId) HirayaEmerald else HirayaVioletSoft,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = if (copiedBigoId) "Copied" else "Copy",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (copiedBigoId) HirayaEmerald else Color(0xFFDDD6FE),
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        // Bio & Creator Stage Intro Card
                        Surface(
                            color = HirayaInnerPanel,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "BIO & CREATOR STAGE INTRO",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = HirayaVioletSoft,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                        fontSize = 10.sp
                                    )
                                )
                                Text(
                                    text = account.bio.ifBlank {
                                        "No bio added yet. Open Edit Profile to introduce yourself to the HIRAYA community."
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = Color(0xFFE2DFF0),
                                        lineHeight = 18.sp
                                    )
                                )

                                val userAge = account.age ?: 0
                                val hasDetails = account.gender.isNotBlank() ||
                                    userAge > 0 ||
                                    account.height.isNotBlank() ||
                                    account.weight.isNotBlank() ||
                                    account.hobbies.isNotEmpty()
                                if (hasDetails) {
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (account.gender.isNotBlank()) DetailPill("Gender", account.gender)
                                        if (userAge > 0) DetailPill("Age", "$userAge yrs")
                                        if (account.height.isNotBlank()) DetailPill("Height", account.height)
                                        if (account.weight.isNotBlank()) DetailPill("Weight", account.weight)
                                        account.hobbies.forEach { hobby ->
                                            Surface(
                                                color = HirayaSurface,
                                                shape = RoundedCornerShape(999.dp),
                                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                                            ) {
                                                Text(
                                                    text = hobby,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                    style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFDDD6FE))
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

        // Shortcut Cards Grid (Wallet, Events, Family, Admin/Settings)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShortcutCard("Wallet", "Recharge & Cashout", Icons.Rounded.AccountBalanceWallet, onOpenWallet, Modifier.weight(1f).testTag("profile_wallet_card"))
                    ShortcutCard("Events", "Missions & VIP", Icons.Rounded.EmojiEvents, onOpenEvents, Modifier.weight(1f).testTag("profile_events_card"))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShortcutCard("HIRAYA Family", "Roster · 106+ · Rules", Icons.Rounded.Diversity3, onOpenFamily, Modifier.weight(1f).testTag("profile_family_card"))
                    if (account.roleEnum.isAdminRole) {
                        ShortcutCard("Admin Console", "Moderation & Roster", Icons.Rounded.AdminPanelSettings, onOpenAdmin, Modifier.weight(1f).testTag("profile_admin_card"))
                    } else {
                        ShortcutCard("Settings", "Profile & Privacy", Icons.Rounded.Settings, onOpenSettings, Modifier.weight(1f))
                    }
                }
            }
        }

        // Sub-Tabs Container (Posts · Live Rooms · Gifts)
        item {
            Surface(
                color = HirayaSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Posts (${myPosts.size})", "Live (${myRooms.size})", "Gifts (${myGifts.size})").forEachIndexed { idx, label ->
                            val selected = tab == idx
                            Surface(
                                onClick = { tab = idx },
                                color = Color.Transparent,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) Color.Transparent else Color.White.copy(alpha = 0.12f)
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .then(
                                            if (selected) {
                                                Modifier.background(
                                                    Brush.horizontalGradient(listOf(HirayaViolet, HirayaMagenta))
                                                )
                                            } else {
                                                Modifier.background(HirayaInnerPanel)
                                            }
                                        )
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (selected) Color.White else HirayaTextSecondary,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    when (tab) {
                        0 -> {
                            if (myPosts.isEmpty()) {
                                Text(
                                    "You haven't posted in the Media Feed yet.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted),
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                myPosts.take(15).forEach { p ->
                                    Surface(
                                        color = HirayaInnerPanel,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (p.caption.isNotBlank()) {
                                                Text(p.caption, style = MaterialTheme.typography.bodyMedium.copy(color = Color.White))
                                            }
                                            Text(
                                                TimeUtils.formatRelativeTime(p.createdAt),
                                                style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextMuted)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            if (myRooms.isEmpty()) {
                                Text(
                                    "No active live rooms hosted right now.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted),
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                myRooms.forEach { room ->
                                    Surface(
                                        onClick = { onEnterRoom(room) },
                                        color = HirayaInnerPanel,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(room.title, style = MaterialTheme.typography.titleSmall.copy(color = Color.White))
                                            Text("Rejoin", style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold, fontWeight = FontWeight.Bold))
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            if (myGifts.isEmpty()) {
                                Text(
                                    "No virtual gifts received or sent yet.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted),
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                myGifts.take(25).forEach { g ->
                                    Surface(
                                        color = HirayaInnerPanel,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "${g.giftIcon} ${g.giftName} · ${g.senderName} → ${g.receiverName}",
                                                style = MaterialTheme.typography.bodySmall.copy(color = Color.White),
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                "${g.diamondCost} \uD83D\uDC8E",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = HirayaGold,
                                                    fontFamily = JetBrainsMonoFamily
                                                )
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
}

@Composable
private fun DetailPill(label: String, value: String) {
    Surface(
        color = HirayaSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextMuted, fontSize = 9.sp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(color = Color.White, fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
private fun StatChip(value: String, label: String, valueColor: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor
            )
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                color = HirayaTextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp
            )
        )
    }
}

@Composable
private fun ShortcutCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = HirayaSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(HirayaInnerPanel),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = HirayaGold, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall.copy(color = Color.White, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SettingsScreen(
    account: UserAccount,
    warnings: List<UserWarning>,
    appeals: List<ReportAppeal>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSaveProfile: (
        displayName: String,
        bio: String,
        country: String,
        city: String,
        avatarUri: Uri?,
        coverUri: Uri?,
        socialLinks: SocialLinks,
        showOnlineStatus: Boolean,
        allowDmsFromEveryone: Boolean,
        showGiftsReceived: Boolean,
        notifGroupChat: Boolean,
        notifDms: Boolean,
        notifAnnouncements: Boolean,
        notifPushEnabled: Boolean
    ) -> Unit,
    onTogglePushNotifications: (Boolean) -> Unit,
    onSubmitAppeal: (subject: String, message: String) -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var displayName by remember { mutableStateOf(account.displayName) }
    var bio by remember { mutableStateOf(account.bio) }
    var city by remember { mutableStateOf(account.city) }
    var fb by remember { mutableStateOf(account.socialLinks.facebook) }
    var tiktok by remember { mutableStateOf(account.socialLinks.tiktok) }
    var ig by remember { mutableStateOf(account.socialLinks.instagram) }
    var bigo by remember { mutableStateOf(account.socialLinks.bigo) }

    var showOnline by remember { mutableStateOf(account.privacyPrefs.showOnlineStatus) }
    var allowDms by remember { mutableStateOf(account.privacyPrefs.allowDmsFromEveryone) }
    var showGifts by remember { mutableStateOf(account.privacyPrefs.showGiftsReceived) }
    var notifGroup by remember { mutableStateOf(account.notificationPrefs.groupChat) }
    var notifDm by remember { mutableStateOf(account.notificationPrefs.directMessages) }
    var notifAnn by remember { mutableStateOf(account.notificationPrefs.announcements) }
    var notifPush by remember(account.notificationPrefs.pushEnabled) {
        mutableStateOf(account.notificationPrefs.pushEnabled)
    }

    var avatarUri by remember { mutableStateOf<Uri?>(null) }
    var coverUri by remember { mutableStateOf<Uri?>(null) }
    var appealSubject by remember { mutableStateOf("") }
    var appealMessage by remember { mutableStateOf("") }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) avatarUri = uri
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) coverUri = uri
    }
    val pushPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifPush = granted
        onTogglePushNotifications(granted)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HirayaVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("Account & Settings", style = MaterialTheme.typography.titleLarge)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (avatarUri != null) "Avatar Selected" else "Change Avatar")
                }
                OutlinedButton(
                    onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (coverUri != null) "Cover Selected" else "Change Cover")
                }
            }

            OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Bio") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = fb, onValueChange = { fb = it }, label = { Text("Facebook Link") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = tiktok, onValueChange = { tiktok = it }, label = { Text("TikTok Link") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = ig, onValueChange = { ig = it }, label = { Text("Instagram Link") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = bigo, onValueChange = { bigo = it }, label = { Text("Bigo Profile Link") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Text("Privacy & Notifications", style = MaterialTheme.typography.titleSmall.copy(color = HirayaGold))
            ToggleRow("Show Online Status", showOnline) { showOnline = it }
            ToggleRow("Allow DMs from Everyone", allowDms) { allowDms = it }
            ToggleRow("Show Gifts Received", showGifts) { showGifts = it }
            ToggleRow("Group Chat Alerts", notifGroup) { notifGroup = it }
            ToggleRow("Direct Message Alerts", notifDm) { notifDm = it }
            ToggleRow("Announcement Alerts", notifAnn) { notifAnn = it }
            ToggleRow("Push Notifications (FCM)", notifPush) { enabled ->
                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    pushPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    notifPush = enabled
                    onTogglePushNotifications(enabled)
                }
            }

            HirayaGradientButton(
                text = "Save Profile & Settings",
                isLoading = isBusy,
                onClick = {
                    onSaveProfile(
                        displayName, bio, account.country, city, avatarUri, coverUri,
                        SocialLinks(fb, tiktok, ig, bigo),
                        showOnline, allowDms, showGifts, notifGroup, notifDm, notifAnn, notifPush
                    )
                },
                modifier = Modifier.fillMaxWidth().testTag("settings_save_button")
            )

            if (warnings.isNotEmpty()) {
                Text("Account Warnings (${warnings.size})", style = MaterialTheme.typography.titleSmall.copy(color = HirayaCrimson))
                warnings.forEach { w ->
                    Surface(color = Color(0xFF36131D), shape = RoundedCornerShape(12.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            Text(w.level.uppercase(), style = MaterialTheme.typography.labelSmall.copy(color = HirayaCrimson))
                            Text(w.reason, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            Text("Submit Moderation Appeal (${appeals.size})", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(value = appealSubject, onValueChange = { appealSubject = it }, label = { Text("Appeal Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = appealMessage, onValueChange = { appealMessage = it }, label = { Text("Appeal Details") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
            OutlinedButton(
                onClick = {
                    onSubmitAppeal(appealSubject, appealMessage)
                    appealSubject = ""
                    appealMessage = ""
                },
                enabled = appealSubject.length >= 3 && appealMessage.length >= 5,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Submit Appeal")
            }

            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onSignOut,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3E1520)),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = HirayaCrimson)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", color = Color.White)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Surface(color = HirayaSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, HirayaBorder)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
