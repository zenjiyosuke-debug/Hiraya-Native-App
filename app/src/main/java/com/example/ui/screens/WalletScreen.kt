package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.TimeUtils
import com.example.data.catalog.HirayaCatalogs
import com.example.data.model.DiamondPackage
import com.example.data.model.PlatformSettings
import com.example.data.model.RechargeOrder
import com.example.data.model.UserAccount
import com.example.data.model.WalletAccount
import com.example.data.model.WalletTransaction
import com.example.data.model.WithdrawalRequest
import com.example.ui.components.GoldButton
import com.example.ui.components.HirayaAppBackdrop
import com.example.ui.components.stableNavigationBarsPadding
import com.example.ui.theme.CinzelFamily
import com.example.ui.theme.HirayaCardDark
import com.example.ui.theme.HirayaCyan
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaGoldDeep
import com.example.ui.theme.HirayaGoldLight
import com.example.ui.theme.HirayaInnerPanel
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaPink
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaSurfaceElevated
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextPrimary
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVioletMid
import com.example.ui.theme.HirayaVioletSoft
import com.example.ui.theme.HirayaVoid
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WalletScreen(
    account: UserAccount,
    wallet: WalletAccount,
    diamondPackages: List<DiamondPackage>,
    transactions: List<WalletTransaction>,
    rechargeOrders: List<RechargeOrder>,
    withdrawalRequests: List<WithdrawalRequest>,
    platformSettings: PlatformSettings,
    isServerConfigured: Boolean,
    isBusy: Boolean,
    onBack: () -> Unit,
    onRefreshPackages: () -> Unit,
    onStartCheckout: (packageId: String, onUrl: (String) -> Unit) -> Unit,
    onVerifyOrder: (RechargeOrder) -> Unit,
    onVerifyLatestPending: () -> Unit,
    onSubmitWithdrawal: (diamonds: Int, gcashNumber: String, accountName: String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var tab by remember { mutableIntStateOf(0) } // 0=Recharge, 1=Transactions, 2=Creator Cashout
    var awaitingCheckoutReturn by remember { mutableStateOf(false) }

    val packages = remember(diamondPackages) {
        diamondPackages.ifEmpty { HirayaCatalogs.DEFAULT_DIAMOND_PACKAGES }
    }
    var selectedPkgId by remember(packages) {
        mutableStateOf(packages.firstOrNull()?.id ?: "")
    }
    val selectedPkg = remember(packages, selectedPkgId) {
        packages.firstOrNull { it.id == selectedPkgId } ?: packages.firstOrNull()
    }

    var withdrawAmount by remember { mutableStateOf("500") }
    var gcashNumber by remember { mutableStateOf("") }
    var gcashName by remember { mutableStateOf(account.displayName) }

    LaunchedEffect(Unit) {
        onRefreshPackages()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && awaitingCheckoutReturn) {
                awaitingCheckoutReturn = false
                onVerifyLatestPending()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("wallet_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text(
                text = "HIRAYA Wallet & Cashout",
                style = MaterialTheme.typography.titleLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val cols = if (maxWidth >= 600.dp) 3 else 2
            val packageRows = remember(packages, cols) { packages.chunked(cols) }

            LazyColumn(
                contentPadding = PaddingValues(14.dp, 6.dp, 14.dp, 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Wallet Balance Header matching Web WalletSection
                item {
                    Surface(
                        color = Color.Transparent,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                        shadowElevation = 8.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .background(
                                    Brush.linearGradient(
                                        listOf(HirayaSurface, HirayaCardDark, Color(0xFF281F36))
                                    )
                                )
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = HirayaVioletSoft,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "HIRAYA DIAMOND WALLET",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = HirayaVioletSoft,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.6.sp
                                    )
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = wallet.diamondBalance.toString(),
                                    style = TextStyle(
                                        brush = Brush.horizontalGradient(
                                            listOf(Color(0xFFFFF7D6), HirayaGoldLight, Color(0xFFD49635))
                                        ),
                                        fontFamily = CinzelFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 34.sp
                                    )
                                )
                                Text(
                                    text = "Diamonds",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = HirayaVioletSoft,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }

                            Text(
                                text = "Creator Earnings: \uD83E\uDED8 ${wallet.earningsDiamonds} Beans · Total Recharged: ${wallet.totalRecharged} \uD83D\uDC8E · Total Gifted: ${wallet.totalSpent} \uD83D\uDC8E",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = HirayaTextSecondary,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp
                                )
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                // Recharge Gold CTA Pill
                                val rechargeSelected = tab == 0
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .then(
                                            if (rechargeSelected) {
                                                Modifier.background(
                                                    Brush.horizontalGradient(
                                                        listOf(HirayaGold, HirayaGoldDeep)
                                                    )
                                                )
                                            } else {
                                                Modifier
                                                    .background(HirayaInnerPanel)
                                                    .clickable { tab = 0 }
                                            }
                                        )
                                        .clickable { tab = 0 }
                                        .padding(horizontal = 14.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = "Recharge via GCash",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = if (rechargeSelected) Color(0xFF1A1204) else Color(0xFFFCD34D),
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }

                                listOf(1 to "Transactions", 2 to "Creator Cashout").forEach { (idx, label) ->
                                    val selected = tab == idx
                                    Surface(
                                        onClick = { tab = idx },
                                        color = Color.Transparent,
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) Color.Transparent else Color.White.copy(alpha = 0.15f)
                                        )
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .then(
                                                    if (selected) {
                                                        Modifier.background(
                                                            Brush.horizontalGradient(listOf(Color(0xFFF3C35F), Color(0xFFC58A2A)))
                                                        )
                                                    } else {
                                                        Modifier.background(HirayaInnerPanel)
                                                    }
                                                )
                                                .padding(horizontal = 14.dp, vertical = 9.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    color = if (selected) Color(0xFF14110A) else HirayaTextSecondary,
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

                if (!isServerConfigured) {
                    item {
                        Surface(
                            color = Color(0xFF281D11),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, HirayaGold.copy(0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = HirayaGold)
                                Text(
                                    "GCash PayMongo checkout & atomic gift ledger require BuildConfig.HIRAYA_API_BASE_URL pointing to the HIRAYA API server.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                                )
                            }
                        }
                    }
                }

                when (tab) {
                    0 -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Recharge via GCash · PayMongo",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    Text(
                                        text = "Select a diamond bundle. Checkout opens PayMongo and credits diamonds once verified.",
                                        style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = HirayaCyan,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "PayMongo Secured",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = HirayaCyan,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                }
                            }
                        }

                        items(
                            items = packageRows,
                            key = { row -> row.joinToString("|") { it.id } },
                            contentType = { "diamond_pkg_row" }
                        ) { rowPkgs ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowPkgs.forEach { pkg ->
                                    val selected = pkg.id == selectedPkg?.id
                                    Surface(
                                        onClick = { selectedPkgId = pkg.id },
                                        color = if (selected) HirayaSurfaceElevated else HirayaSurface,
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(
                                            if (selected) 2.dp else 1.dp,
                                            if (selected) HirayaGold else Color.White.copy(alpha = 0.10f)
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Diamond,
                                                        contentDescription = null,
                                                        tint = HirayaVioletSoft,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Text(
                                                        text = pkg.diamonds.toString(),
                                                        style = MaterialTheme.typography.titleSmall.copy(
                                                            color = HirayaGold,
                                                            fontWeight = FontWeight.Bold,
                                                            fontFamily = JetBrainsMonoFamily
                                                        )
                                                    )
                                                }
                                                if (!pkg.badge.isNullOrBlank()) {
                                                    Text(
                                                        text = pkg.badge.uppercase(),
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            color = HirayaEmerald,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 10.sp
                                                        )
                                                    )
                                                }
                                            }
                                            Text(
                                                text = pkg.label,
                                                style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                                            )
                                            Text(
                                                text = "₱${pkg.amountPhp}",
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    color = Color.White,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = JetBrainsMonoFamily
                                                )
                                            )
                                        }
                                    }
                                }
                                repeat(cols - rowPkgs.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }

                        if (selectedPkg != null) {
                            item {
                                Surface(
                                    color = HirayaSurface,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "Selected Package",
                                                style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                                            )
                                            Text(
                                                text = "${selectedPkg.diamonds} Diamonds · ₱${selectedPkg.amountPhp} PHP",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = JetBrainsMonoFamily
                                                )
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(Color(0xFF0284C7), Color(0xFF2563EB))
                                                    )
                                                )
                                                .clickable(enabled = !isBusy) {
                                                    onStartCheckout(selectedPkg.id) { url ->
                                                        awaitingCheckoutReturn = true
                                                        runCatching {
                                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                                        }.onFailure {
                                                            awaitingCheckoutReturn = false
                                                        }
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isBusy) {
                                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                            } else {
                                                Text(
                                                    text = "Pay ₱${selectedPkg.amountPhp} with GCash",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        val pendingOrders = rechargeOrders.filter { it.status == "pending" }
                        if (pendingOrders.isNotEmpty()) {
                            item {
                                Text("Pending GCash Orders", style = MaterialTheme.typography.titleSmall.copy(color = Color.White))
                            }
                            items(pendingOrders, key = { it.id }) { order ->
                                Surface(
                                    color = HirayaSurface,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text("${order.diamonds} Diamonds · ₱${order.amountPhp}", style = MaterialTheme.typography.titleSmall.copy(color = Color.White))
                                            Text(TimeUtils.formatRelativeIso(order.createdAtIso), style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted))
                                        }
                                        Button(
                                            onClick = { onVerifyOrder(order) },
                                            enabled = !isBusy,
                                            colors = ButtonDefaults.buttonColors(containerColor = HirayaViolet)
                                        ) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text("Verify")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (transactions.isEmpty() && rechargeOrders.isEmpty()) {
                            item {
                                Surface(
                                    color = HirayaSurface,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "No wallet transactions recorded yet.",
                                        style = MaterialTheme.typography.bodyMedium.copy(color = HirayaTextMuted),
                                        modifier = Modifier.padding(18.dp)
                                    )
                                }
                            }
                        } else {
                            items(transactions, key = { it.id }) { tx ->
                                Surface(
                                    color = HirayaSurface,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(tx.title, style = MaterialTheme.typography.titleSmall.copy(color = Color.White))
                                            Text(TimeUtils.formatRelativeIso(tx.createdAtIso), style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted))
                                        }
                                        Text(
                                            text = "${if (tx.amountDiamonds >= 0) "+" else ""}${tx.amountDiamonds} \uD83D\uDC8E",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                color = if (tx.amountDiamonds >= 0) HirayaEmerald else HirayaGold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        item {
                            Surface(
                                color = HirayaSurface,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        "Creator Cashout via GCash",
                                        style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        "Minimum ${platformSettings.minWithdrawalDiamonds} Beans · Est. rate ₱${platformSettings.diamondToPhpRate}/Bean",
                                        style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary)
                                    )
                                    OutlinedTextField(
                                        value = withdrawAmount,
                                        onValueChange = { withdrawAmount = it.filter(Char::isDigit) },
                                        label = { Text("Beans to Withdraw") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = HirayaInnerPanel,
                                            unfocusedContainerColor = HirayaInnerPanel,
                                            focusedTextColor = HirayaTextPrimary,
                                            unfocusedTextColor = HirayaTextPrimary
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = gcashNumber,
                                        onValueChange = { gcashNumber = it },
                                        label = { Text("GCash Mobile Number (09XXXXXXXXX)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = HirayaInnerPanel,
                                            unfocusedContainerColor = HirayaInnerPanel,
                                            focusedTextColor = HirayaTextPrimary,
                                            unfocusedTextColor = HirayaTextPrimary
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = gcashName,
                                        onValueChange = { gcashName = it },
                                        label = { Text("GCash Account Name") },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = HirayaInnerPanel,
                                            unfocusedContainerColor = HirayaInnerPanel,
                                            focusedTextColor = HirayaTextPrimary,
                                            unfocusedTextColor = HirayaTextPrimary
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    GoldButton(
                                        text = "Submit Cashout Request",
                                        enabled = !isBusy,
                                        onClick = {
                                            val amt = withdrawAmount.toIntOrNull() ?: 0
                                            onSubmitWithdrawal(amt, gcashNumber, gcashName)
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("submit_withdrawal_button")
                                    )
                                }
                            }
                        }

                        items(withdrawalRequests, key = { it.id }) { wd ->
                            Surface(
                                color = HirayaSurface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("${wd.diamonds} Beans (₱${wd.phpEstimate})", style = MaterialTheme.typography.titleSmall.copy(color = Color.White))
                                        Text("GCash ${wd.gcashNumber} · ${wd.status.uppercase()}", style = MaterialTheme.typography.bodySmall.copy(color = HirayaGold))
                                    }
                                    Text(TimeUtils.formatRelativeIso(wd.createdAtIso), style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextMuted))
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
