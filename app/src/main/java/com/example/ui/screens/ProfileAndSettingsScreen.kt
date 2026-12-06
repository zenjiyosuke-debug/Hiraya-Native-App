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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Diamond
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.core.LocalIsGuestPreviewSession
import com.example.core.LocalNetworkAppState
import com.example.core.PermissionUtils
import com.example.core.TimeUtils
import com.example.data.model.FollowRelation
import com.example.data.model.GiftTransaction
import com.example.data.model.GlobalRankCategory
import com.example.data.model.GlobalRankEntry
import com.example.data.model.LiveRoom
import com.example.data.model.MediaPost
import com.example.data.model.RankingBadge
import com.example.data.model.ReportAppeal
import com.example.data.model.RoomTaskRarity
import com.example.data.model.RoomTaskRewardHistoryEntry
import com.example.data.model.RoomTaskRewardTypes
import com.example.data.model.SocialLinks
import com.example.data.model.UserAccount
import com.example.data.model.UserInventoryItem
import com.example.data.model.UserWarning
import com.example.data.model.WalletAccount
import com.example.ui.components.ConnectionLostBannerCard
import com.example.ui.components.HirayaAppBackdrop
import com.example.ui.components.HirayaGradientButton
import com.example.ui.components.HirayaImage
import com.example.ui.components.RoleBadge
import com.example.ui.components.StartupDiagnosticsDialog
import com.example.ui.components.formatCompactCount
import com.example.ui.components.stableNavigationBarsPadding
import com.example.ui.theme.CinzelFamily
import com.example.ui.theme.HirayaAmber
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaCyan
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaGoldLight
import com.example.ui.theme.HirayaInnerPanel
import com.example.ui.theme.HirayaLiveCtaCyan
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletBright
import com.example.ui.theme.HirayaVioletSoft
import com.example.ui.theme.HirayaVoid
import com.example.ui.theme.JetBrainsMonoFamily
import java.text.SimpleDateFormat
import java.util.Locale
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
    onOpenSettings: () -> Unit,
    onOpenAdmin: () -> Unit,
    onEnterRoom: (LiveRoom) -> Unit,
    onOpenMessages: () -> Unit = {},
    onSignOut: () -> Unit = {},
    inventory: List<UserInventoryItem> = emptyList(),
    rewardHistory: List<RoomTaskRewardHistoryEntry> = emptyList(),
    rankingBadges: List<RankingBadge> = emptyList(),
    rankingStandings: List<GlobalRankEntry> = emptyList(),
    onEquipInventoryItem: (UserInventoryItem, Boolean) -> Unit = { _, _ -> },
    isLocalGuestSession: Boolean = LocalIsGuestPreviewSession.current,
    onRefreshNetwork: () -> Unit = {},
    listState: androidx.compose.foundation.lazy.LazyListState = androidx.compose.foundation.lazy.rememberLazyListState()
) {
    val networkState = LocalNetworkAppState.current
    val hideOnlineContent = !isLocalGuestSession && networkState.isContentHiddenForOffline
    var tab by remember { mutableIntStateOf(0) } // 0=Posts, 1=Live, 2=Gifts, 3=Bag
    val equippedFrame = remember(inventory) {
        inventory.firstOrNull { it.isEquipped && !it.isExpired() && it.itemType == RoomTaskRewardTypes.AVATAR_FRAME }
    }
    val equippedAccessory = remember(inventory) {
        inventory.firstOrNull {
            it.isEquipped && !it.isExpired() && it.itemType in setOf(
                RoomTaskRewardTypes.MEDAL,
                RoomTaskRewardTypes.PENDANT,
                RoomTaskRewardTypes.ENTRANCE_EFFECT,
                RoomTaskRewardTypes.CHAT_BUBBLE
            )
        }
    }
    var copiedBigoId by remember { mutableStateOf(false) }
    var copiedUid by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(copiedBigoId) {
        if (copiedBigoId) {
            delay(1500L)
            copiedBigoId = false
        }
    }
    LaunchedEffect(copiedUid) {
        if (copiedUid) {
            delay(1500L)
            copiedUid = false
        }
    }

    val followersCount = remember(follows, account.uid) { follows.count { it.targetUid == account.uid } }
    val followingCount = remember(follows, account.uid) { follows.count { it.followerUid == account.uid } }
    val likesCount = remember(myPosts) { myPosts.sumOf { it.reactions.size } }
    val memberSinceText = remember(account.createdAt) {
        val dt = account.createdAt?.toDate()
        if (dt != null) TimeUtils.formatDayMonthYear(dt.time) else "Member"
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        HirayaAppBackdrop()
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        if (hideOnlineContent) {
            item(key = "profile_offline_recovery_banner") {
                ConnectionLostBannerCard(
                    networkState = networkState,
                    onRefresh = onRefreshNetwork
                )
            }
        }
        // Main Web-Matched Profile Card
        item {
            Surface(
                color = Color(0xFF0E0E12),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color(0x2AE7C067)),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Cover Banner with integrated Avatar & Identity matching Website Me Card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(144.dp)
                            .background(Color(0xFF121216))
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
                                                Color(0xFF18130B),
                                                Color(0xFF423015),
                                                Color(0xFF8F6224)
                                            )
                                        )
                                    )
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Black.copy(0.18f), Color.Black.copy(0.76f))
                                    )
                                )
                        )

                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(modifier = Modifier.size(68.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            Brush.linearGradient(
                                                if (equippedFrame != null) {
                                                    listOf(Color(0xFFFFF4D2), HirayaGold, HirayaCyan)
                                                } else {
                                                    listOf(Color(0xFFFFF4D2), HirayaGold, Color(0xFF8F6224))
                                                }
                                            )
                                        )
                                        .padding(if (equippedFrame != null) 3.dp else 2.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.Black),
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
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = CinzelFamily,
                                                color = HirayaGold
                                            )
                                        )
                                    }
                                }
                                if (isLocalGuestSession || networkState.canExecuteOnlineAction) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(13.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF10B981))
                                            .border(2.dp, Color(0xFF0E0E12), CircleShape)
                                            .testTag("profile_online_dot")
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = account.displayName,
                                        style = TextStyle(
                                            brush = Brush.horizontalGradient(
                                                listOf(Color(0xFFFFF7D6), HirayaGoldLight, Color(0xFFD99A2E))
                                            ),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 18.sp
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
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    RoleBadge(account.familyRole)
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                                    ) {
                                        Text(
                                            text = "Lv.${account.userLevel}",
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = HirayaGoldLight,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp
                                            )
                                        )
                                    }
                                    equippedAccessory?.let { eq ->
                                        Surface(
                                            color = HirayaGold.copy(alpha = 0.18f),
                                            shape = RoundedCornerShape(999.dp),
                                            border = BorderStroke(1.dp, HirayaGold.copy(alpha = 0.65f))
                                        ) {
                                            Text(
                                                text = "${eq.icon} ${eq.name}",
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = HirayaGold,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "@${account.username}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = Color.White.copy(alpha = 0.85f),
                                            fontSize = 11.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val loc = listOf(account.country, account.city)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" | ")
                                    if (loc.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocationOn,
                                                contentDescription = null,
                                                tint = HirayaGold,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = loc,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    color = HirayaTextSecondary,
                                                    fontSize = 11.sp
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Body Cards
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Row 1: Balance Pill | Messages Pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = onOpenWallet,
                                color = Color(0xFF141418),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, HirayaLiveCtaCyan.copy(alpha = 0.45f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Diamond,
                                        contentDescription = null,
                                        tint = HirayaLiveCtaCyan,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "${wallet.diamondBalance} Diamonds",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = Color.White,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                onClick = onOpenMessages,
                                color = Color(0xFF141418),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, HirayaGold.copy(alpha = 0.45f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChatBubbleOutline,
                                        contentDescription = null,
                                        tint = HirayaGoldLight,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Messages",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }

                        // Row 2: Quick Action Pills (Events, Wallet, Admin, Edit Profile, Sign Out)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ProfileQuickPill("Events", Icons.Rounded.EmojiEvents, HirayaGold, onOpenEvents)
                            ProfileQuickPill("Wallet", Icons.Rounded.AccountBalanceWallet, HirayaEmerald, onOpenWallet)
                            if (account.roleEnum.isAdminRole) {
                                ProfileQuickPill("Admin", Icons.Rounded.AdminPanelSettings, HirayaGold, onOpenAdmin)
                            }
                            Surface(
                                onClick = onOpenSettings,
                                color = Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("profile_settings_button")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .background(
                                            Brush.horizontalGradient(listOf(Color(0xFFF3C35F), Color(0xFFC58A2A)))
                                        )
                                        .padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit Profile & Settings",
                                        tint = Color(0xFF14110A),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Edit Profile",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = Color(0xFF14110A),
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    )
                                }
                            }
                            Surface(
                                onClick = onSignOut,
                                color = HirayaCrimson.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, HirayaCrimson.copy(alpha = 0.45f)),
                                modifier = Modifier.testTag("profile_sign_out_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                                        contentDescription = "Sign Out",
                                        tint = Color(0xFFFCA5A5),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Sign Out",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = Color(0xFFFCA5A5),
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }

                        // Social Counters Row: Followers | Following | Likes
                        Surface(
                            color = Color(0xFF141418),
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
                                StatChip(if (hideOnlineContent) "--" else followersCount.toString(), "Followers", Color.White, Modifier.weight(1f))
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(28.dp)
                                        .background(Color.White.copy(alpha = 0.10f))
                                )
                                StatChip(if (hideOnlineContent) "--" else followingCount.toString(), "Following", Color.White, Modifier.weight(1f))
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(28.dp)
                                        .background(Color.White.copy(alpha = 0.10f))
                                )
                                StatChip(if (hideOnlineContent) "--" else likesCount.toString(), "Likes", HirayaGold, Modifier.weight(1f))
                            }
                        }

                        // User ID Card with Copy Button
                        Surface(
                            color = Color(0xFF141418),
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
                                        text = account.bigoId.ifBlank { "HIRAYA-GUEST" },
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            color = HirayaGoldLight,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                                Surface(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(account.bigoId))
                                        copiedBigoId = true
                                    },
                                    color = Color(0xFF1C1C22),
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
                                            tint = if (copiedBigoId) HirayaEmerald else HirayaGoldLight,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = if (copiedBigoId) "Copied" else "Copy",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (copiedBigoId) HirayaEmerald else Color(0xFFF3E5AB),
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        // Account UID & Member Since Cards
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = {
                                    clipboard.setText(AnnotatedString(account.uid))
                                    copiedUid = true
                                },
                                color = Color(0xFF141418),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                                modifier = Modifier.weight(1.25f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "ACCOUNT UID",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = HirayaTextMuted,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.7.sp
                                            )
                                        )
                                        Text(
                                            text = if (copiedUid) "Copied" else "Copy",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (copiedUid) HirayaEmerald else HirayaGoldLight,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                    Text(
                                        text = account.uid.ifBlank { "guest-preview" },
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                color = Color(0xFF141418),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                                modifier = Modifier.weight(0.95f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "MEMBER SINCE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = HirayaTextMuted,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.7.sp
                                        )
                                    )
                                    Text(
                                        text = memberSinceText,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            color = HirayaGold,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Bio & Creator Stage Intro Card
                        Surface(
                            color = Color(0xFF141418),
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
                                        color = HirayaGoldLight,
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
                                        color = Color(0xFFEAE5D7),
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
                                                color = Color(0xFF1C1C22),
                                                shape = RoundedCornerShape(999.dp),
                                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                                            ) {
                                                Text(
                                                    text = hobby,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                    style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFF3E5AB))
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

        // Shortcut Cards Grid (Wallet, Events, Messages/Settings, Admin/Settings)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShortcutCard("Wallet", "Recharge & Cashout", Icons.Rounded.AccountBalanceWallet, onOpenWallet, Modifier.weight(1f).testTag("profile_wallet_card"))
                    ShortcutCard("Events", "Missions & VIP", Icons.Rounded.EmojiEvents, onOpenEvents, Modifier.weight(1f).testTag("profile_events_card"))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (account.roleEnum.isAdminRole) {
                        ShortcutCard("Settings", "Profile & Privacy", Icons.Rounded.Settings, onOpenSettings, Modifier.weight(1f))
                        ShortcutCard("Admin Console", "Moderation & Roster", Icons.Rounded.AdminPanelSettings, onOpenAdmin, Modifier.weight(1f).testTag("profile_admin_card"))
                    } else {
                        ShortcutCard("Messages", "Group & Direct Chats", Icons.Rounded.ChatBubbleOutline, onOpenMessages, Modifier.weight(1f))
                        ShortcutCard("Settings", "Profile & Privacy", Icons.Rounded.Settings, onOpenSettings, Modifier.weight(1f))
                    }
                }
            }
        }

        // Global Rankings & Badges Card (hidden while offline to avoid stale standings)
        if (!hideOnlineContent) {
        item {
            val activeBadges = remember(rankingBadges) { rankingBadges.filter { it.isActive() } }
            Surface(
                onClick = onOpenEvents,
                color = Color(0xFF0E0E12),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, HirayaGold.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_global_rankings_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = HirayaGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Global Rankings & Badges",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Text(
                            text = "Leaderboard →",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = HirayaGold,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlobalRankCategory.entries.forEach { cat ->
                            val match = rankingStandings.firstOrNull { it.category == cat.id }
                            Surface(
                                color = Color(0xFF141418),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (match != null) HirayaGold.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f)
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = match?.let { "#${it.rank}" } ?: "--",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            color = if (match != null) HirayaGold else HirayaTextMuted,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    )
                                    Text(
                                        text = cat.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = HirayaTextSecondary,
                                            fontSize = 10.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (match != null) {
                                        val unit = if (cat == GlobalRankCategory.RICH) "💎" else "Beans"
                                        Text(
                                            text = "${formatCompactCount(match.score)} $unit",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                color = HirayaCyan,
                                                fontSize = 9.5.sp
                                            ),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (activeBadges.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            activeBadges.forEach { badge ->
                                Surface(
                                    color = HirayaGold.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, HirayaGold.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = "🏆 ${badge.label}",
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = HirayaGold,
                                            fontWeight = FontWeight.Bold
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

        // Sub-Tabs Container (Posts · Live Rooms · Gifts) — hidden while offline to avoid stale cached records
        if (!hideOnlineContent) {
        item {
            Surface(
                color = Color(0xFF0E0E12),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color(0x28E7C067)),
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
                        listOf(
                            "Posts (${myPosts.size})",
                            "Live (${myRooms.size})",
                            "Gifts (${myGifts.size})",
                            "Bag (${inventory.size})"
                        ).forEachIndexed { idx, label ->
                            val selected = tab == idx
                            Surface(
                                onClick = { tab = idx },
                                color = Color.Transparent,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) Color.Transparent else Color.White.copy(alpha = 0.12f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .then(if (idx == 3) Modifier.testTag("profile_tab_bag") else Modifier)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .then(
                                            if (selected) {
                                                Modifier.background(
                                                    Brush.horizontalGradient(listOf(Color(0xFFF3C35F), Color(0xFFC58A2A)))
                                                )
                                            } else {
                                                Modifier.background(Color(0xFF141418))
                                            }
                                        )
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (selected) Color(0xFF14110A) else HirayaTextSecondary,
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
                                        color = Color(0xFF141418),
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
                                        color = Color(0xFF141418),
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
                                        color = Color(0xFF141418),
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

                        else -> {
                            if (inventory.isEmpty()) {
                                Text(
                                    "Your Bag is empty. Complete Room Daily Tasks or open Mystery Gift Packs to collect cosmetics & Free Heat Gifts!",
                                    style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted),
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                val nowMs = System.currentTimeMillis()
                                inventory.forEach { item ->
                                    val expired = item.isExpired(nowMs)
                                    val equipable = item.itemType in RoomTaskRewardTypes.EQUIPABLE_TYPES
                                    val rarityColor = when (item.rarity) {
                                        RoomTaskRarity.MYTHIC -> HirayaCrimson
                                        RoomTaskRarity.LEGENDARY -> HirayaGold
                                        RoomTaskRarity.EPIC -> Color(0xFF8B5CF6)
                                        RoomTaskRarity.RARE -> HirayaCyan
                                        else -> HirayaEmerald
                                    }
                                    val expiryLabel = when {
                                        expired -> "Expired"
                                        item.isTemporary && item.expiresAtMs > nowMs -> {
                                            val hrs = ((item.expiresAtMs - nowMs) / 3_600_000L).coerceAtLeast(1L)
                                            "${hrs}h left"
                                        }
                                        item.itemType == RoomTaskRewardTypes.FREE_HEAT_GIFT -> "Usable in Live Rooms"
                                        else -> "Permanent"
                                    }
                                    Surface(
                                        color = Color(0xFF141418),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (item.isEquipped && !expired) HirayaGold else rarityColor.copy(alpha = 0.4f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(text = item.icon.ifBlank { "\uD83C\uDF81" }, fontSize = 24.sp)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = "${item.name} x${item.quantity}",
                                                        style = MaterialTheme.typography.titleSmall.copy(color = Color.White),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Surface(
                                                        color = rarityColor.copy(alpha = 0.16f),
                                                        shape = RoundedCornerShape(999.dp)
                                                    ) {
                                                        Text(
                                                            text = item.rarity,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                color = rarityColor,
                                                                fontSize = 9.5.sp,
                                                                fontWeight = FontWeight.Bold
                                                            ),
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = "$expiryLabel · ${item.sourceLabel.ifBlank { item.sourceDateKey }}",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = if (expired) HirayaCrimson else HirayaTextSecondary
                                                    )
                                                )
                                            }
                                            if (equipable && !expired) {
                                                Button(
                                                    onClick = { onEquipInventoryItem(item, !item.isEquipped) },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = if (item.isEquipped) Color(0xFF1E1E24) else HirayaGold,
                                                        contentColor = if (item.isEquipped) Color.White else Color(0xFF14110A)
                                                    ),
                                                    shape = RoundedCornerShape(999.dp),
                                                    modifier = Modifier.testTag("equip_item_${item.id}")
                                                ) {
                                                    Text(
                                                        text = if (item.isEquipped) "Unequip" else "Equip",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (rewardHistory.isNotEmpty()) {
                                HorizontalDivider(
                                    color = Color.White.copy(alpha = 0.08f),
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                                Text(
                                    text = "Room Task Reward Ledger (${rewardHistory.size})",
                                    style = MaterialTheme.typography.labelLarge.copy(color = HirayaGold)
                                )
                                rewardHistory.take(15).forEach { hist ->
                                    Surface(
                                        color = Color(0xFF141418),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${hist.rewardTitle} x${hist.quantity}",
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        color = Color.White,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                )
                                                Text(
                                                    text = "${hist.roomTitle.ifBlank { hist.roomId }} · ${hist.dateKey}",
                                                    style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextMuted)
                                                )
                                            }
                                            Text(
                                                text = hist.rarity,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = HirayaCyan,
                                                    fontWeight = FontWeight.Bold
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
    }
}

@Composable
private fun ProfileQuickPill(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color(0xFF141418),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            )
        }
    }
}

@Composable
private fun DetailPill(label: String, value: String) {
    Surface(
        color = Color(0xFF1C1C22),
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
        color = Color(0xFF0E0E12),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0x28E7C067)),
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
                    .background(Color(0xFF16161C)),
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
    val lifecycleOwner = LocalLifecycleOwner.current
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
    var hasOsNotificationPerm by remember {
        mutableStateOf(PermissionUtils.hasNotificationPermission(context))
    }
    var notifDeniedInDialog by remember { mutableStateOf(false) }

    var avatarUri by remember { mutableStateOf<Uri?>(null) }
    var coverUri by remember { mutableStateOf<Uri?>(null) }
    var appealSubject by remember { mutableStateOf("") }
    var appealMessage by remember { mutableStateOf("") }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) avatarUri = uri
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) coverUri = uri
    }
    val pushPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasOsNotificationPerm = granted
        notifPush = granted
        notifDeniedInDialog = !granted
        onTogglePushNotifications(granted)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowGranted = PermissionUtils.hasNotificationPermission(context)
                if (nowGranted && !hasOsNotificationPerm) {
                    notifPush = true
                    notifDeniedInDialog = false
                    onTogglePushNotifications(true)
                }
                hasOsNotificationPerm = nowGranted
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        HirayaAppBackdrop()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .stableNavigationBarsPadding()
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
            ToggleRow("Push Notifications (FCM)", notifPush && hasOsNotificationPerm) { enabled ->
                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !PermissionUtils.hasNotificationPermission(context)
                ) {
                    if (notifDeniedInDialog) {
                        PermissionUtils.openNotificationSettings(context)
                    } else {
                        pushPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                } else {
                    notifPush = enabled
                    onTogglePushNotifications(enabled)
                }
            }
            if (!hasOsNotificationPerm) {
                Surface(
                    color = Color(0xFF14120D),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HirayaGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Android notification permission is off. Enable it to receive Live & DM alerts.",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.88f)),
                            modifier = Modifier.weight(1f).padding(end = 10.dp)
                        )
                        OutlinedButton(onClick = { PermissionUtils.openNotificationSettings(context) }) {
                            Text("Settings")
                        }
                    }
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

            Text("Diagnostics & Support", style = MaterialTheme.typography.titleSmall.copy(color = HirayaGold))
            OutlinedButton(
                onClick = { showDiagnosticsDialog = true },
                border = BorderStroke(1.dp, HirayaBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_export_diagnostics_button")
            ) {
                Icon(Icons.Rounded.BugReport, contentDescription = null, tint = HirayaGold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.startup_diagnostics_open_button))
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
    if (showDiagnosticsDialog) {
        StartupDiagnosticsDialog(onDismiss = { showDiagnosticsDialog = false })
    }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Surface(color = Color(0xFF101014), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Color(0x28E7C067))) {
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
