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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Diversity3
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import com.example.ui.components.HirayaAvatar
import com.example.ui.components.HirayaGradientButton
import com.example.ui.components.HirayaImage
import com.example.ui.components.NeonBorderCard
import com.example.ui.components.RoleBadge
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextPrimary
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletSoft
import com.example.ui.theme.HirayaVoid
import com.example.ui.theme.JetBrainsMonoFamily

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
    val followersCount = remember(follows, account.uid) { follows.count { it.targetUid == account.uid } }
    val followingCount = remember(follows, account.uid) { follows.count { it.followerUid == account.uid } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(HirayaVoid),
        contentPadding = PaddingValues(bottom = 90.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(modifier = Modifier.fillMaxWidth().height(170.dp)) {
                HirayaImage(
                    urlOrKey = account.coverPhoto.ifBlank { "drawable://hiraya_home_bg" },
                    contentDescription = "Profile Banner",
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(0.2f), HirayaVoid)))
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HirayaAvatar(
                        imageUrl = account.profilePicture,
                        displayName = account.displayName,
                        size = 72.dp,
                        role = account.familyRole,
                        isOnline = true
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(account.displayName, style = MaterialTheme.typography.titleLarge)
                            if (account.isVerifiedBadge) {
                                Icon(Icons.Rounded.Verified, contentDescription = "Verified", tint = HirayaGold, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(
                            "@${account.username} · ID ${account.bigoId}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily, color = HirayaTextSecondary)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RoleBadge(account.familyRole)
                            Surface(color = HirayaSurface, shape = RoundedCornerShape(999.dp)) {
                                Text(
                                    "Lv.${account.userLevel} · VIP ${account.vipLevel}",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(color = HirayaVioletSoft)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("profile_settings_button")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Account Settings", tint = HirayaGold)
                    }
                }
            }
        }

        if (account.bio.isNotBlank()) {
            item {
                Text(
                    text = account.bio,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    style = MaterialTheme.typography.bodyMedium.copy(color = HirayaTextSecondary)
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatChip(followersCount.toString(), "Followers", Modifier.weight(1f))
                StatChip(followingCount.toString(), "Following", Modifier.weight(1f))
                DiamondPill(wallet.diamondBalance, onClick = onOpenWallet)
                BeanPill(wallet.earningsDiamonds)
            }
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("My Posts (${myPosts.size})", "Rooms (${myRooms.size})", "Gifts (${myGifts.size})").forEachIndexed { idx, label ->
                    val selected = tab == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clickable { tab = idx },
                        color = if (selected) HirayaViolet else HirayaSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) HirayaGold else HirayaBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        when (tab) {
            0 -> {
                if (myPosts.isEmpty()) {
                    item {
                        Text(
                            "You haven't posted in the Media Feed yet.",
                            modifier = Modifier.padding(horizontal = 16.dp),
                            style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted)
                        )
                    }
                } else {
                    items(myPosts, key = { it.id }) { p ->
                        Surface(
                            modifier = Modifier.padding(horizontal = 14.dp).fillMaxWidth(),
                            color = HirayaSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, HirayaBorder)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (p.caption.isNotBlank()) Text(p.caption, style = MaterialTheme.typography.bodyMedium)
                                Text(TimeUtils.formatRelativeTime(p.createdAt), style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextMuted))
                            }
                        }
                    }
                }
            }

            1 -> {
                if (myRooms.isEmpty()) {
                    item {
                        Text(
                            "No active live rooms hosted right now.",
                            modifier = Modifier.padding(horizontal = 16.dp),
                            style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted)
                        )
                    }
                } else {
                    items(myRooms, key = { it.id }) { room ->
                        Surface(
                            modifier = Modifier
                                .padding(horizontal = 14.dp)
                                .fillMaxWidth()
                                .clickable { onEnterRoom(room) },
                            color = HirayaSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, HirayaBorder)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(room.title, style = MaterialTheme.typography.titleSmall)
                                Text("Rejoin", style = MaterialTheme.typography.labelMedium.copy(color = HirayaGold))
                            }
                        }
                    }
                }
            }

            2 -> {
                if (myGifts.isEmpty()) {
                    item {
                        Text(
                            "No virtual gifts received or sent yet.",
                            modifier = Modifier.padding(horizontal = 16.dp),
                            style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted)
                        )
                    }
                } else {
                    items(myGifts.take(25), key = { it.id }) { g ->
                        Surface(
                            modifier = Modifier.padding(horizontal = 14.dp).fillMaxWidth(),
                            color = HirayaSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, HirayaBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${g.giftIcon} ${g.giftName} · ${g.senderName} → ${g.receiverName}", style = MaterialTheme.typography.bodySmall)
                                Text("${g.diamondCost} \uD83D\uDC8E", style = MaterialTheme.typography.labelSmall.copy(color = HirayaGold))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatChip(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = HirayaSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, HirayaBorder)
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextMuted))
        }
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
    NeonBorderCard(modifier = modifier, onClick = onClick) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = HirayaGold, modifier = Modifier.size(22.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextSecondary))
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
