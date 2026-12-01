package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.ImageUtils
import com.example.data.catalog.HirayaDrawables
import com.example.data.catalog.HirayaCatalogs
import com.example.data.model.CommunityRole
import com.example.data.model.GlobalRankCategory
import com.example.data.model.GlobalRankEntry
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.UserInventoryItem
import com.example.data.model.VirtualGiftItem
import com.example.ui.theme.CinzelFamily
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaChampagneGold
import com.example.ui.theme.HirayaCrimson
import com.example.ui.theme.HirayaCyan
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaGoldDeep
import com.example.ui.theme.HirayaGoldLight
import com.example.ui.theme.HirayaInnerPanel
import com.example.ui.theme.HirayaLiveRed
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaObsidian
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaSurfaceElevated
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextPrimary
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletBright
import com.example.ui.theme.HirayaVioletSoft
import com.example.ui.theme.HirayaVoid
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlayfairDisplayFamily

@Composable
fun HirayaAppBackdrop(
    modifier: Modifier = Modifier,
    scrimTopAlpha: Float = 0.72f,
    scrimBottomAlpha: Float = 0.90f
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HirayaVoid)
    ) {
        Image(
            painter = painterResource(id = com.example.R.drawable.hiraya_home_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            HirayaVoid.copy(alpha = scrimTopAlpha),
                            HirayaObsidian.copy(alpha = ((scrimTopAlpha + scrimBottomAlpha) / 2f).coerceIn(0f, 1f)),
                            HirayaVoid.copy(alpha = scrimBottomAlpha)
                        )
                    )
                )
        )
    }
}

@Composable
fun HirayaImage(
    urlOrKey: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    fallbackDrawableRes: Int? = null
) {
    val context = LocalContext.current
    val localRes = remember(urlOrKey) { HirayaDrawables.resolveLocalDrawable(urlOrKey) }
    val decodedBytes = remember(urlOrKey) { ImageUtils.decodeDataUrlToBytes(urlOrKey) }

    when {
        localRes != null -> {
            Image(
                painter = painterResource(id = localRes),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        }
        decodedBytes != null -> {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(decodedBytes)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        }
        urlOrKey.startsWith("http://") || urlOrKey.startsWith("https://") -> {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(urlOrKey)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        }
        fallbackDrawableRes != null -> {
            Image(
                painter = painterResource(id = fallbackDrawableRes),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        }
        else -> {
            Box(
                modifier = modifier.background(
                    Brush.linearGradient(listOf(Color(0xFF261C42), HirayaVoid))
                )
            )
        }
    }
}

@Composable
fun HirayaAvatar(
    imageUrl: String,
    displayName: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    role: String = "Member",
    isOnline: Boolean = false,
    showRing: Boolean = true,
    shape: Shape = CircleShape
) {
    val roleEnum = CommunityRole.fromString(role)
    val ringBrush = when (roleEnum) {
        CommunityRole.OWNER, CommunityRole.HEAD_FOUNDER ->
            Brush.linearGradient(listOf(HirayaGold, HirayaMagenta, HirayaGold))
        CommunityRole.FOUNDER, CommunityRole.MANAGER ->
            Brush.linearGradient(listOf(HirayaViolet, HirayaMagenta))
        else -> Brush.linearGradient(listOf(HirayaBorder, HirayaSurfaceElevated))
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (showRing) Modifier.border(2.dp, ringBrush, shape).padding(2.dp)
                    else Modifier
                )
                .clip(shape)
                .background(HirayaSurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            val hasMedia = imageUrl.isNotBlank() && (
                HirayaDrawables.resolveLocalDrawable(imageUrl) != null ||
                    imageUrl.startsWith("data:image/") ||
                    imageUrl.startsWith("http")
                )
            if (hasMedia) {
                HirayaImage(
                    urlOrKey = imageUrl,
                    contentDescription = "$displayName avatar",
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = displayName.trim().take(1).uppercase().ifBlank { "H" },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = CinzelFamily,
                        color = HirayaGold
                    )
                )
            }
        }
        if (isOnline) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size.value * 0.27f).dp.coerceIn(9.dp, 14.dp))
                    .clip(CircleShape)
                    .background(HirayaEmerald)
                    .border(1.5.dp, HirayaObsidian, CircleShape)
            )
        }
    }
}

@Composable
fun HirayaLogoWordmark(
    modifier: Modifier = Modifier,
    fontSizeSp: Int = 22,
    vibrantCompact: Boolean = false
) {
    if (vibrantCompact) {
        Text(
            text = "Hiraya",
            modifier = modifier.padding(end = 2.dp),
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = PlayfairDisplayFamily,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Black,
                fontSize = (fontSizeSp + 4).sp,
                letterSpacing = 0.2.sp,
                brush = Brush.horizontalGradient(
                    listOf(HirayaVioletBright, HirayaMagenta, Color(0xFFFB7185))
                )
            )
        )
    } else {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size((fontSizeSp + 6).dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(HirayaViolet, HirayaMagenta, HirayaGoldLight))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size((fontSizeSp * 0.72f).dp)
                )
            }
            Text(
                text = "HIRAYA",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = PlayfairDisplayFamily,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Black,
                    fontSize = fontSizeSp.sp,
                    letterSpacing = 1.5.sp,
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFFFFF7D6), HirayaChampagneGold, HirayaGoldDeep)
                    )
                )
            )
        }
    }
}

@Composable
fun RoleBadge(
    role: String,
    modifier: Modifier = Modifier
) {
    val bg: Color
    val fg: Color
    when (role.lowercase()) {
        "owner", "head founder" -> {
            bg = Color(0xFF3E2B10)
            fg = HirayaGold
        }
        "founder", "manager", "head admin", "admin" -> {
            bg = Color(0xFF331B5C)
            fg = HirayaVioletSoft
        }
        "editor", "bigo host", "official host" -> {
            bg = Color(0xFF471530)
            fg = Color(0xFFFF9CC2)
        }
        else -> {
            bg = HirayaSurfaceHighlightFallback
            fg = HirayaTextSecondary
        }
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(0.5.dp, fg.copy(alpha = 0.4f))
    ) {
        Text(
            text = role.uppercase(),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = CinzelFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = fg
            ),
            maxLines = 1
        )
    }
}

private val HirayaSurfaceHighlightFallback = Color(0xFF252036)

@Composable
fun LiveBadge(text: String = "LIVE", modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = HirayaLiveRed,
        shape = RoundedCornerShape(999.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            )
        }
    }
}

@Composable
fun DiamondPill(
    amount: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        color = Color(0xFF20183A),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, HirayaViolet.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Diamond,
                contentDescription = "Diamonds",
                tint = Color(0xFF6AE3FF),
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = amount.toString(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    color = HirayaTextPrimary,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
fun BeanPill(amount: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = Color(0xFF2D2211),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, HirayaGold.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = "\uD83E\uDED8", fontSize = 12.sp)
            Text(
                text = "$amount Beans",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    color = HirayaGold,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
fun NeonBorderCard(
    modifier: Modifier = Modifier,
    glowBrush: Brush = Brush.linearGradient(
        listOf(HirayaViolet.copy(alpha = 0.55f), HirayaMagenta.copy(alpha = 0.35f), HirayaBorder)
    ),
    containerColor: Color = HirayaSurface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        color = containerColor,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, glowBrush)
    ) {
        Column(content = content)
    }
}

@Composable
fun NeonCorners(
    modifier: Modifier = Modifier,
    goldTone: Boolean = false
) {
    val cornerColor = if (goldTone) {
        Color(0xFFD4AF37).copy(alpha = 0.78f)
    } else {
        Color(0xFFDC2626).copy(alpha = 0.68f)
    }
    Canvas(modifier = modifier.fillMaxSize()) {
        val inset = 8.dp.toPx()
        val arm = 11.dp.toPx()
        val strokePx = 1.5.dp.toPx()
        val radius = 4.dp.toPx()
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)

        // Top-left bracket
        drawPath(
            path = Path().apply {
                moveTo(inset, inset + arm)
                lineTo(inset, inset + radius)
                quadraticTo(inset, inset, inset + radius, inset)
                lineTo(inset + arm, inset)
            },
            color = cornerColor,
            style = stroke
        )
        // Top-right bracket
        drawPath(
            path = Path().apply {
                moveTo(size.width - inset - arm, inset)
                lineTo(size.width - inset - radius, inset)
                quadraticTo(size.width - inset, inset, size.width - inset, inset + radius)
                lineTo(size.width - inset, inset + arm)
            },
            color = cornerColor,
            style = stroke
        )
        // Bottom-left bracket
        drawPath(
            path = Path().apply {
                moveTo(inset, size.height - inset - arm)
                lineTo(inset, size.height - inset - radius)
                quadraticTo(inset, size.height - inset, inset + radius, size.height - inset)
                lineTo(inset + arm, size.height - inset)
            },
            color = cornerColor,
            style = stroke
        )
        // Bottom-right bracket
        drawPath(
            path = Path().apply {
                moveTo(size.width - inset - arm, size.height - inset)
                lineTo(size.width - inset - radius, size.height - inset)
                quadraticTo(
                    size.width - inset,
                    size.height - inset,
                    size.width - inset,
                    size.height - inset - radius
                )
                lineTo(size.width - inset, size.height - inset - arm)
            },
            color = cornerColor,
            style = stroke
        )
    }
}

@Composable
fun HirayaGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = HirayaSurfaceElevated
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (enabled) {
                        Brush.horizontalGradient(listOf(HirayaViolet, HirayaMagenta))
                    } else {
                        Brush.horizontalGradient(listOf(HirayaSurfaceElevated, HirayaSurfaceElevated))
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isLoading) "Please wait..." else text,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
fun GoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(listOf(HirayaGold, HirayaGoldDeep))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = Color(0xFF1A1200),
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
fun StatusBanner(
    message: String?,
    isError: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        val bg = if (isError) Color(0xFF3E131D) else Color(0xFF13362A)
        val fg = if (isError) HirayaCrimson else HirayaEmerald
        Surface(
            color = bg,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, fg.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = message.orEmpty(),
                    style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextPrimary),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss banner",
                        tint = HirayaTextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GiftPickerSheet(
    recipientName: String,
    walletBalance: Int,
    onDismiss: () -> Unit,
    onSendGift: (VirtualGiftItem, Int) -> Unit,
    onOpenRecharge: () -> Unit,
    recipients: List<Pair<String, String>> = emptyList(),
    initialRecipientUid: String = "",
    onSelectRecipient: ((String) -> Unit)? = null,
    freeHeatGifts: List<UserInventoryItem> = emptyList(),
    onSendFreeHeatGift: ((UserInventoryItem) -> Unit)? = null
) {
    var selectedGift by remember { mutableStateOf(HirayaCatalogs.DEFAULT_VIRTUAL_GIFTS.first()) }
    var quantity by remember { mutableIntStateOf(1) }
    var selectedRecipientUid by remember(initialRecipientUid, recipients) {
        mutableStateOf(
            initialRecipientUid.takeIf { uid -> recipients.any { it.first == uid } }
                ?: recipients.firstOrNull()?.first.orEmpty()
        )
    }
    val activeRecipientName = recipients.firstOrNull { it.first == selectedRecipientUid }?.second ?: recipientName

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = HirayaObsidian
    ) {
        SyncImmersiveDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Send Gift to $activeRecipientName",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Balance: $walletBalance Diamonds",
                        style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                    )
                }
                TextButton(
                    onClick = {
                        onDismiss()
                        onOpenRecharge()
                    },
                    modifier = Modifier.testTag("gift_sheet_recharge_button")
                ) {
                    Text("Recharge", color = HirayaGold)
                }
            }

            if (recipients.size > 1) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(recipients.size) { idx ->
                        val (uid, name) = recipients[idx]
                        val selected = uid == selectedRecipientUid
                        Surface(
                            color = if (selected) HirayaViolet else HirayaSurface,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, if (selected) HirayaGold else HirayaBorder),
                            modifier = Modifier.clickable {
                                selectedRecipientUid = uid
                                onSelectRecipient?.invoke(uid)
                            }
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (selected) Color.White else HirayaTextSecondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            val usableFreeGifts = remember(freeHeatGifts) {
                freeHeatGifts.filter { it.quantity > 0 && !it.isExpired() }
            }
            if (usableFreeGifts.isNotEmpty() && onSendFreeHeatGift != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Free Heat Bag (From Room Daily Tasks)",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = HirayaCyan,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(usableFreeGifts.size) { idx ->
                            val item = usableFreeGifts[idx]
                            Surface(
                                onClick = { onSendFreeHeatGift(item) },
                                color = HirayaInnerPanel,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, HirayaCyan.copy(alpha = 0.65f)),
                                modifier = Modifier.testTag("free_heat_gift_${item.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = item.icon.ifBlank { "\uD83D\uDD25" }, fontSize = 18.sp)
                                    Column {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = HirayaTextPrimary,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "x${item.quantity} · Free Send",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = HirayaCyan,
                                                fontSize = 10.sp
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.height(270.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(HirayaCatalogs.DEFAULT_VIRTUAL_GIFTS, key = { it.id }) { gift ->
                    val isSelected = selectedGift.id == gift.id
                    Surface(
                        modifier = Modifier
                            .clickable { selectedGift = gift }
                            .testTag("gift_item_${gift.id}"),
                        color = if (isSelected) Color(0xFF2B1C4A) else HirayaSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) HirayaGold else HirayaBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(text = gift.icon, fontSize = 26.sp)
                            Text(
                                text = gift.name,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "${gift.diamonds} \uD83D\uDC8E",
                                style = MaterialTheme.typography.labelSmall.copy(color = HirayaGold)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(1, 5, 10, 99).forEach { q ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clickable { quantity = q },
                        color = if (quantity == q) HirayaViolet else HirayaSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (quantity == q) HirayaVioletSoft else HirayaBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "x$q",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (quantity == q) Color.White else HirayaTextSecondary
                                )
                            )
                        }
                    }
                }
            }

            val totalCost = selectedGift.diamonds * quantity
            HirayaGradientButton(
                text = "Send ${selectedGift.icon} ${selectedGift.name} x$quantity ($totalCost \uD83D\uDC8E)",
                onClick = { onSendGift(selectedGift, quantity) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("confirm_send_gift_button")
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun MemberProfileBottomSheet(
    member: MemberDirectoryProfile,
    isSelf: Boolean,
    isFollowing: Boolean,
    followerCount: Int,
    rankingStandings: List<GlobalRankEntry> = emptyList(),
    onDismiss: () -> Unit,
    onToggleFollow: () -> Unit,
    onMessage: () -> Unit,
    onReport: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = HirayaObsidian
    ) {
        SyncImmersiveDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                HirayaAvatar(
                    imageUrl = member.profilePicture,
                    displayName = member.displayName,
                    size = 72.dp,
                    role = member.familyRole,
                    isOnline = member.isOnline
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = member.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (member.isVerifiedBadge) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Verified",
                                tint = HirayaGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = "@${member.username} · ID ${member.bigoId}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = HirayaTextSecondary,
                            fontFamily = JetBrainsMonoFamily
                        )
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RoleBadge(role = member.familyRole)
                        Surface(
                            color = HirayaSurface,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "Lv.${member.userLevel} · VIP ${member.vipLevel}",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall.copy(color = HirayaVioletSoft)
                            )
                        }
                    }
                }
            }

            if (member.bio.isNotBlank()) {
                Text(
                    text = member.bio,
                    style = MaterialTheme.typography.bodyMedium.copy(color = HirayaTextSecondary)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    color = HirayaSurface,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(followerCount.toString(), style = MaterialTheme.typography.titleMedium)
                        Text("Followers", style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted))
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    color = HirayaSurface,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = member.city.ifBlank { member.country },
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text("Region", style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted))
                    }
                }
            }

            if (rankingStandings.isNotEmpty()) {
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rankingStandings.forEach { entry ->
                        val catLabel = GlobalRankCategory.fromId(entry.category).label
                        Surface(
                            color = HirayaGold.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, HirayaGold.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "$catLabel #${entry.rank}",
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

            if (!isSelf) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onToggleFollow,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sheet_follow_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isFollowing) HirayaSurfaceElevated else HirayaViolet
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = if (isFollowing) Icons.Rounded.PersonRemove else Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isFollowing) "Following" else "Follow")
                    }
                    OutlinedButton(
                        onClick = onMessage,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sheet_message_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HirayaBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Message")
                    }
                    IconButton(
                        onClick = onReport,
                        modifier = Modifier
                            .size(48.dp)
                            .border(1.dp, HirayaBorder, RoundedCornerShape(12.dp))
                            .testTag("sheet_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = "Report member",
                            tint = HirayaCrimson
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReportDialog(
    targetLabel: String,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HirayaObsidian,
        title = {
            SyncImmersiveDialogWindow()
            Text("Report $targetLabel")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Describe the violation so HIRAYA moderators can review it.",
                    style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(reason) },
                enabled = reason.trim().length >= 3
            ) {
                Text("Submit Report")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
