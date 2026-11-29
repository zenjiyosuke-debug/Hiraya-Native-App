package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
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
import com.example.ui.components.HirayaGradientButton
import com.example.ui.components.NeonBorderCard
import com.example.ui.theme.HirayaBorder
import com.example.ui.theme.HirayaEmerald
import com.example.ui.theme.HirayaGold
import com.example.ui.theme.HirayaMagenta
import com.example.ui.theme.HirayaSurface
import com.example.ui.theme.HirayaTextMuted
import com.example.ui.theme.HirayaTextPrimary
import com.example.ui.theme.HirayaTextSecondary
import com.example.ui.theme.HirayaViolet
import com.example.ui.theme.HirayaVoid
import com.example.ui.theme.JetBrainsMonoFamily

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
    var tab by remember { mutableIntStateOf(0) } // 0=Recharge, 1=History, 2=Cashout
    var awaitingCheckoutReturn by remember { mutableStateOf(false) }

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HirayaVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("wallet_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("HIRAYA Wallet & Cashout", style = MaterialTheme.typography.titleLarge)
        }

        LazyColumn(
            contentPadding = PaddingValues(14.dp, 8.dp, 14.dp, 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                NeonBorderCard(
                    glowBrush = Brush.linearGradient(listOf(HirayaViolet, HirayaGold, HirayaMagenta))
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = HirayaGold)
                            Text("Wallet Overview", style = MaterialTheme.typography.titleMedium)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Diamonds", style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextSecondary))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.Diamond, contentDescription = null, tint = Color(0xFF6AE3FF), modifier = Modifier.size(18.dp))
                                    Text(
                                        wallet.diamondBalance.toString(),
                                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFamily)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Earned Beans", style = MaterialTheme.typography.labelSmall.copy(color = HirayaTextSecondary))
                                Text(
                                    "\uD83E\uDED8 ${wallet.earningsDiamonds}",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        color = HirayaGold
                                    )
                                )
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

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Recharge GCash", "Ledger", "Cashout").forEachIndexed { idx, label ->
                        val selected = tab == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clickable { tab = idx },
                            color = if (selected) HirayaViolet else HirayaSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (selected) HirayaGold else HirayaBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(label, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            when (tab) {
                0 -> {
                    val packages = diamondPackages.ifEmpty { HirayaCatalogs.DEFAULT_DIAMOND_PACKAGES }
                    val pairs = packages.chunked(2)
                    items(pairs) { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { pkg ->
                                NeonBorderCard(
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onStartCheckout(pkg.id) { url ->
                                            awaitingCheckoutReturn = true
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                            }.onFailure {
                                                awaitingCheckoutReturn = false
                                            }
                                        }
                                    }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (pkg.badge != null) {
                                            Text(pkg.badge, style = MaterialTheme.typography.labelSmall.copy(color = HirayaGold))
                                        }
                                        Text("\uD83D\uDC8E ${pkg.diamonds}", style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily))
                                        Text(pkg.label, style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextSecondary))
                                        Text("₱${pkg.amountPhp} via GCash", style = MaterialTheme.typography.labelLarge.copy(color = HirayaEmerald))
                                    }
                                }
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }

                    val pendingOrders = rechargeOrders.filter { it.status == "pending" }
                    if (pendingOrders.isNotEmpty()) {
                        item {
                            Text("Pending GCash Orders", style = MaterialTheme.typography.titleSmall)
                        }
                        items(pendingOrders, key = { it.id }) { order ->
                            Surface(color = HirayaSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, HirayaBorder)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("${order.diamonds} Diamonds · ₱${order.amountPhp}", style = MaterialTheme.typography.titleSmall)
                                        Text(TimeUtils.formatRelativeIso(order.createdAtIso), style = MaterialTheme.typography.bodySmall.copy(color = HirayaTextMuted))
                                    }
                                    Button(onClick = { onVerifyOrder(order) }, enabled = !isBusy) {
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
                            Text("No wallet transactions recorded yet.", style = MaterialTheme.typography.bodyMedium.copy(color = HirayaTextMuted))
                        }
                    } else {
                        items(transactions, key = { it.id }) { tx ->
                            Surface(color = HirayaSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, HirayaBorder)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tx.title, style = MaterialTheme.typography.titleSmall)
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
                        NeonBorderCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Creator Cashout via GCash", style = MaterialTheme.typography.titleMedium)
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
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = gcashNumber,
                                    onValueChange = { gcashNumber = it },
                                    label = { Text("GCash Mobile Number (09XXXXXXXXX)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = gcashName,
                                    onValueChange = { gcashName = it },
                                    label = { Text("GCash Account Name") },
                                    singleLine = true,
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
                        Surface(color = HirayaSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, HirayaBorder)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("${wd.diamonds} Beans (₱${wd.phpEstimate})", style = MaterialTheme.typography.titleSmall)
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
