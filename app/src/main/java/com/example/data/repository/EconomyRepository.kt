package com.example.data.repository

import android.content.Context
import com.example.core.ActionPermissionResult
import com.example.core.FirestoreErrorHandler
import com.example.core.GiftReconciliationResult
import com.example.core.GiftTransactionCoordinator
import com.example.core.NetworkAppState
import com.example.core.OfflineNetworkException
import com.example.core.OnlineActionGuard
import com.example.core.OperationType
import com.example.core.TimeUtils
import com.example.core.WeakNetworkException
import com.example.data.catalog.HirayaCatalogs
import com.example.data.model.DiamondPackage
import com.example.data.model.GiftTransaction
import com.example.data.model.HirayaEvent
import com.example.data.model.MissionItem
import com.example.data.model.RechargeOrder
import com.example.data.model.UserAccount
import com.example.data.model.UserMissionProgress
import com.example.data.model.VirtualGiftItem
import com.example.data.model.WalletAccount
import com.example.data.model.WalletTransaction
import com.example.data.model.WithdrawalRequest
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.util.UUID

data class GiftSendResult(
    val message: String,
    val txId: String = "",
    val diamondCost: Int = 0,
    val creatorShare: Int = 0,
    val status: String = "completed"
)

class EconomyRepository(
    context: Context,
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val backendBridge: BackendBridgeClient,
    private val networkStateProvider: () -> NetworkAppState = { NetworkAppState() }
) {
    private val prefs = context.getSharedPreferences("hiraya_mission_progress", Context.MODE_PRIVATE)

    fun getWatchMinutesToday(uid: String): Int {
        val key = "watch_${uid}_${TimeUtils.getManilaDateKey()}"
        return prefs.getInt(key, 0)
    }

    fun recordWatchMinute(uid: String) {
        if (uid.isBlank()) return
        val key = "watch_${uid}_${TimeUtils.getManilaDateKey()}"
        prefs.edit().putInt(key, getWatchMinutesToday(uid) + 1).apply()
    }

    fun observeMyWallet(uid: String): Flow<WalletAccount> = callbackFlow {
        val empty = WalletAccount(uid = uid)
        if (uid.isBlank()) {
            trySend(empty)
            close()
            return@callbackFlow
        }
        val reg = firestore.collection("wallets").document(uid)
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null || !snap.exists()) {
                    trySend(empty)
                    return@addSnapshotListener
                }
                trySend(
                    WalletAccount(
                        uid = uid,
                        diamondBalance = (snap.get("diamondBalance") as? Number)?.toInt() ?: 0,
                        earningsDiamonds = (snap.get("earningsDiamonds") as? Number)?.toInt() ?: 0,
                        totalRecharged = (snap.get("totalRecharged") as? Number)?.toInt() ?: 0,
                        totalSpent = (snap.get("totalSpent") as? Number)?.toInt() ?: 0,
                        lastTxId = snap.getString("lastTxId") ?: "",
                        updatedAtIso = snap.getString("updatedAtIso") ?: ""
                    )
                )
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(WalletAccount(uid = uid))
    }

    fun observeWalletTransactions(uid: String): Flow<List<WalletTransaction>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = firestore.collection("walletTransactions")
            .whereEqualTo("uid", uid)
            .limit(60)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    WalletTransaction(
                        id = d.getString("id") ?: d.id,
                        uid = d.getString("uid") ?: uid,
                        type = d.getString("type") ?: "recharge",
                        amountDiamonds = (d.get("amountDiamonds") as? Number)?.toInt() ?: 0,
                        amountPhp = (d.get("amountPhp") as? Number)?.toInt(),
                        title = d.getString("title") ?: "Wallet Transaction",
                        referenceId = d.getString("referenceId") ?: "",
                        createdAtIso = d.getString("createdAtIso") ?: ""
                    )
                }?.sortedByDescending { it.createdAtIso }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    fun observeRechargeOrders(uid: String, isAdmin: Boolean): Flow<List<RechargeOrder>> = callbackFlow {
        if (uid.isBlank() && !isAdmin) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val q = if (isAdmin) {
            firestore.collection("rechargeOrders").limit(100)
        } else {
            firestore.collection("rechargeOrders").whereEqualTo("uid", uid).limit(50)
        }
        val reg = q.addSnapshotListener { snap, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.map { d ->
                RechargeOrder(
                    id = d.getString("id") ?: d.id,
                    uid = d.getString("uid") ?: "",
                    username = d.getString("username") ?: "",
                    displayName = d.getString("displayName") ?: "",
                    packageId = d.getString("packageId") ?: "",
                    diamonds = (d.get("diamonds") as? Number)?.toInt() ?: 0,
                    amountPhp = (d.get("amountPhp") as? Number)?.toInt() ?: 0,
                    amountCentavos = (d.get("amountCentavos") as? Number)?.toInt() ?: 0,
                    paymongoSessionId = d.getString("paymongoSessionId") ?: "",
                    paymongoPaymentId = d.getString("paymongoPaymentId") ?: "",
                    paymentMethod = d.getString("paymentMethod") ?: "gcash",
                    status = d.getString("status") ?: "pending",
                    createdAtIso = d.getString("createdAtIso") ?: "",
                    paidAtIso = d.getString("paidAtIso") ?: "",
                    updatedAtIso = d.getString("updatedAtIso") ?: ""
                )
            }?.sortedByDescending { it.createdAtIso }.orEmpty()
            trySend(list)
        }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    fun observeGiftTransactions(): Flow<List<GiftTransaction>> = callbackFlow {
        val reg = firestore.collection("giftTransactions")
            .orderBy("createdAtIso", Query.Direction.DESCENDING)
            .limit(200)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    GiftTransaction(
                        id = d.getString("id") ?: d.id,
                        senderUid = d.getString("senderUid") ?: "",
                        senderName = d.getString("senderName") ?: "Sender",
                        receiverUid = d.getString("receiverUid") ?: "",
                        receiverName = d.getString("receiverName") ?: "Creator",
                        roomId = d.getString("roomId") ?: "",
                        giftId = d.getString("giftId") ?: "",
                        giftName = d.getString("giftName") ?: "Gift",
                        giftIcon = d.getString("giftIcon") ?: "\uD83C\uDF81",
                        diamondCost = (d.get("diamondCost") as? Number)?.toInt() ?: 0,
                        creatorShare = (d.get("creatorShare") as? Number)?.toInt() ?: 0,
                        status = d.getString("status") ?: "",
                        txType = d.getString("txType") ?: "",
                        createdAtIso = d.getString("createdAtIso") ?: ""
                    )
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    fun observeWithdrawalRequests(uid: String, isAdmin: Boolean): Flow<List<WithdrawalRequest>> = callbackFlow {
        if (uid.isBlank() && !isAdmin) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val q = if (isAdmin) {
            firestore.collection("withdrawalRequests").limit(100)
        } else {
            firestore.collection("withdrawalRequests").whereEqualTo("uid", uid).limit(50)
        }
        val reg = q.addSnapshotListener { snap, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.map { d ->
                WithdrawalRequest(
                    id = d.getString("id") ?: d.id,
                    uid = d.getString("uid") ?: "",
                    username = d.getString("username") ?: "",
                    displayName = d.getString("displayName") ?: "",
                    diamonds = (d.get("diamonds") as? Number)?.toInt() ?: 0,
                    phpEstimate = (d.get("phpEstimate") as? Number)?.toInt() ?: 0,
                    gcashNumber = d.getString("gcashNumber") ?: "",
                    accountName = d.getString("accountName") ?: "",
                    status = d.getString("status") ?: "pending",
                    adminNote = d.getString("adminNote") ?: "",
                    createdAtIso = d.getString("createdAtIso") ?: "",
                    updatedAtIso = d.getString("updatedAtIso") ?: ""
                )
            }?.sortedByDescending { it.createdAtIso }.orEmpty()
            trySend(list)
        }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    suspend fun requestCreatorWithdrawal(
        account: UserAccount,
        diamonds: Int,
        gcashNumber: String,
        accountName: String,
        availableEarnings: Int
    ): Result<Unit> {
        if (diamonds < 500) {
            return Result.failure(IllegalArgumentException("Minimum creator withdrawal is 500 earned Beans."))
        }
        if (diamonds > availableEarnings) {
            return Result.failure(IllegalArgumentException("Amount exceeds available Beans ($availableEarnings)."))
        }
        val cleanGcash = gcashNumber.trim()
        if (!Regex("^(09|\\+?639)\\d{9}$").matches(cleanGcash)) {
            return Result.failure(IllegalArgumentException("Enter a valid PH GCash mobile number (e.g. 09171234567)."))
        }
        val cleanName = accountName.trim().take(80)
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Enter the GCash account holder name."))
        }
        val reqId = "wd_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}"
        val nowIso = TimeUtils.nowIso()
        return try {
            firestore.collection("withdrawalRequests").document(reqId).set(
                mapOf(
                    "id" to reqId,
                    "uid" to account.uid,
                    "username" to account.username,
                    "displayName" to account.displayName,
                    "diamonds" to diamonds,
                    "phpEstimate" to (diamonds * 0.45).toInt(),
                    "gcashNumber" to cleanGcash,
                    "accountName" to cleanName,
                    "status" to "pending",
                    "adminNote" to "",
                    "createdAtIso" to nowIso,
                    "updatedAtIso" to nowIso
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.CREATE, "withdrawalRequests/$reqId"), e))
        }
    }

    fun observeUserMissions(uid: String): Flow<List<UserMissionProgress>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = firestore.collection("userMissions")
            .whereEqualTo("uid", uid)
            .limit(100)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    UserMissionProgress(
                        id = d.id,
                        uid = d.getString("uid") ?: uid,
                        missionId = d.getString("missionId") ?: "",
                        progress = (d.get("progress") as? Number)?.toInt() ?: 0,
                        claimed = d.getBoolean("claimed") ?: false,
                        rewardXp = (d.get("rewardXp") as? Number)?.toInt() ?: 0,
                        claimedAtIso = d.getString("claimedAtIso") ?: ""
                    )
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    fun observeEvents(): Flow<List<HirayaEvent>> = callbackFlow {
        val reg = firestore.collection("events").limit(20)
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null || snap.isEmpty) {
                    trySend(HirayaCatalogs.DEFAULT_EVENTS)
                    return@addSnapshotListener
                }
                val list = snap.documents.map { d ->
                    val banners = (d.get("bannerUrls") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
                    val single = d.getString("bannerUrl") ?: banners.firstOrNull().orEmpty()
                    HirayaEvent(
                        id = d.id,
                        title = d.getString("title") ?: "HIRAYA Event",
                        subtitle = d.getString("subtitle") ?: "",
                        badge = d.getString("badge") ?: "Event",
                        endsAtLabel = d.getString("endsAtLabel") ?: "Limited Time",
                        rewardHighlight = d.getString("rewardHighlight") ?: "",
                        active = d.getBoolean("active") ?: true,
                        bannerUrl = single,
                        bannerUrls = banners.ifEmpty { if (single.isNotBlank()) listOf(single) else emptyList() }
                    )
                }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(HirayaCatalogs.DEFAULT_EVENTS)
    }

    suspend fun fetchDiamondPackages(): Result<List<DiamondPackage>> {
        if (!backendBridge.isConfigured) {
            return Result.success(HirayaCatalogs.DEFAULT_DIAMOND_PACKAGES)
        }
        return backendBridge.getJson("/api/paymongo/packages", requireAuth = false).map { json ->
            val arr = json.optJSONArray("packages")
                ?: json.optJSONArray("items")
                ?: json.optJSONArray("data")
                ?: return@map HirayaCatalogs.DEFAULT_DIAMOND_PACKAGES
            val parsed = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { continue }
                    val diamonds = obj.optInt("diamonds", 0)
                    val amountPhp = obj.optInt("amountPhp", obj.optInt("pricePhp", 0))
                    if (diamonds <= 0 || amountPhp <= 0) continue
                    add(
                        DiamondPackage(
                            id = id,
                            label = obj.optString("label").ifBlank { "$diamonds Diamonds" },
                            diamonds = diamonds,
                            bonusDiamonds = obj.optInt("bonusDiamonds", 0),
                            amountPhp = amountPhp,
                            amountCentavos = obj.optInt("amountCentavos", amountPhp * 100),
                            badge = obj.optString("badge").takeIf { it.isNotBlank() && it != "null" }
                        )
                    )
                }
            }
            parsed.ifEmpty { HirayaCatalogs.DEFAULT_DIAMOND_PACKAGES }
        }
    }

    suspend fun startPaymongoCheckout(packageId: String): Result<String> {
        val payload = JSONObject().apply { put("packageId", packageId) }
        return backendBridge.postJson("/api/paymongo/checkout", payload).map { json ->
            json.optString("checkoutUrl").takeIf { it.isNotBlank() }
                ?: error("PayMongo checkout URL missing from server response.")
        }
    }

    suspend fun verifyPaymongoSession(sessionId: String, orderId: String): Result<String> {
        val payload = JSONObject().apply {
            put("sessionId", sessionId)
            put("orderId", orderId)
        }
        return backendBridge.postJson("/api/paymongo/verify", payload).map { json ->
            val paid = json.optBoolean("paid", false)
            if (paid) "Payment verified (+${json.optInt("diamonds", 0)} diamonds)"
            else json.optString("message", "Awaiting GCash confirmation.")
        }
    }

    suspend fun sendVirtualGiftDetailed(
        receiverUid: String,
        gift: VirtualGiftItem,
        quantity: Int = 1,
        roomId: String = "",
        pkBattleId: String = "",
        idempotencyKey: String? = null
    ): Result<GiftSendResult> {
        // Repository-boundary network safety gate (prevents mid-action race conditions).
        when (val perm = OnlineActionGuard.evaluateGiftAction(networkStateProvider())) {
            is ActionPermissionResult.BlockedWeakConnection ->
                return Result.failure(WeakNetworkException(perm.message))
            is ActionPermissionResult.BlockedOffline ->
                return Result.failure(OfflineNetworkException(perm.message))
            is ActionPermissionResult.BlockedReconnecting ->
                return Result.failure(OfflineNetworkException(perm.message))
            ActionPermissionResult.Allowed -> Unit
        }

        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        if (uid == receiverUid) {
            return Result.failure(IllegalArgumentException("You cannot send a gift to yourself."))
        }
        val safeQty = quantity.coerceIn(1, 999)
        val safeTxId = GiftTransactionCoordinator.sanitizeFirestoreId(
            idempotencyKey?.takeIf { it.isNotBlank() }
                ?: GiftTransactionCoordinator.generateFirestoreSafeGiftTxId()
        )
        val payload = JSONObject().apply {
            put("receiverUid", receiverUid)
            put("giftId", gift.id)
            put("quantity", safeQty)
            put("roomId", roomId)
            put("pkBattleId", pkBattleId)
            put("idempotencyKey", safeTxId)
            put("clientTxId", safeTxId)
        }
        if (backendBridge.isConfigured) {
            val remote = backendBridge.postJson("/api/economy/send-gift", payload)
            if (remote.isSuccess) {
                val json = remote.getOrThrow()
                val txObj = json.optJSONObject("transaction")
                val txId = json.optString("txId")
                    .ifBlank { json.optString("transactionId") }
                    .ifBlank { txObj?.optString("id").orEmpty() }
                    .ifBlank { safeTxId }
                val fallbackCost = gift.diamonds * safeQty
                val fallbackShare = gift.creatorShare * safeQty
                val diamondCost = when {
                    json.has("diamondCost") -> json.optInt("diamondCost", fallbackCost)
                    txObj?.has("diamondCost") == true -> txObj.optInt("diamondCost", fallbackCost)
                    else -> fallbackCost
                }
                val creatorShare = when {
                    json.has("creatorShare") -> json.optInt("creatorShare", fallbackShare)
                    txObj?.has("creatorShare") == true -> txObj.optInt("creatorShare", fallbackShare)
                    else -> fallbackShare
                }
                val status = json.optString("status")
                    .ifBlank { txObj?.optString("status").orEmpty() }
                    .ifBlank { "completed" }
                return Result.success(
                    GiftSendResult(
                        message = "${gift.icon} Sent ${gift.name} x$safeQty!",
                        txId = txId,
                        diamondCost = diamondCost,
                        creatorShare = creatorShare,
                        status = status
                    )
                )
            }
            val err = remote.exceptionOrNull()
            val isMissingRoute = err?.message?.contains("HTTP 404") == true
            if (!isMissingRoute) {
                return Result.failure(err ?: IllegalStateException("Gift could not be sent."))
            }
        }
        return sendVirtualGiftViaFirestoreTransaction(
            senderUid = uid,
            receiverUid = receiverUid,
            gift = gift,
            quantity = safeQty,
            roomId = roomId,
            deterministicTxId = safeTxId
        )
    }

    /**
     * Authoritatively checks Firestore server state for a [idempotencyKey] that ended in
     * `PENDING_UNKNOWN` (e.g., timeout / sudden network loss mid-transaction).
     * Never writes or retries the transfer.
     */
    suspend fun reconcileGiftTransaction(idempotencyKey: String): GiftReconciliationResult {
        val perm = OnlineActionGuard.evaluateStandardAction(networkStateProvider())
        if (!perm.isAllowed) {
            return GiftReconciliationResult.StillUncertain(
                perm.blockedMessageOrNull() ?: OnlineActionGuard.DEFAULT_OFFLINE_MESSAGE
            )
        }
        val safeKey = GiftTransactionCoordinator.sanitizeFirestoreId(idempotencyKey)
        return try {
            val snap = firestore.collection("giftTransactions")
                .document(safeKey)
                .get(Source.SERVER)
                .await()
            if (snap.exists()) {
                val status = snap.getString("status").orEmpty()
                if (status.equals("completed", ignoreCase = true) || status.isBlank()) {
                    val giftName = snap.getString("giftName").orEmpty().ifBlank { "Gift" }
                    val giftIcon = snap.getString("giftIcon").orEmpty()
                    GiftReconciliationResult.ConfirmedSuccess(
                        serverTxId = snap.id,
                        message = "$giftIcon Confirmed: $giftName was already delivered."
                    )
                } else {
                    GiftReconciliationResult.ConfirmedNotApplied(
                        "Previous transaction status was '$status'. You may try again."
                    )
                }
            } else {
                GiftReconciliationResult.ConfirmedNotApplied(
                    "No server charge found for the interrupted gift. You may send again."
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            GiftReconciliationResult.StillUncertain(
                FirestoreErrorHandler.handle(e, OperationType.GET, "giftTransactions/$safeKey")
            )
        }
    }

    private suspend fun sendVirtualGiftViaFirestoreTransaction(
        senderUid: String,
        receiverUid: String,
        gift: VirtualGiftItem,
        quantity: Int,
        roomId: String,
        deterministicTxId: String
    ): Result<GiftSendResult> {
        val totalCost = (gift.diamonds * quantity).coerceAtLeast(1)
        val totalShare = (gift.creatorShare * quantity).coerceIn(0, totalCost)
        val cleanRoomId = roomId.trim().take(128)
        return try {
            val senderSnap = runCatching {
                firestore.collection("users").document(senderUid).get().await()
            }.getOrNull()
            if (senderSnap?.getBoolean("isMuted") == true) {
                return Result.failure(IllegalStateException("Your account is muted and cannot send gifts."))
            }
            val receiverDirSnap = runCatching {
                firestore.collection("memberDirectory").document(receiverUid).get().await()
            }.getOrNull()

            val senderName = (senderSnap?.getString("displayName")
                ?: senderSnap?.getString("username")
                ?: auth.currentUser?.displayName
                ?: "Sender")
                .trim()
                .ifBlank { "Sender" }
                .take(60)
            val senderAvatar = (senderSnap?.getString("profilePicture") ?: "").take(65536)
            val senderRole = (senderSnap?.getString("familyRole") ?: "Member")
                .trim()
                .ifBlank { "Member" }
                .take(32)
            val receiverName = (receiverDirSnap?.getString("displayName")
                ?: receiverDirSnap?.getString("username")
                ?: "Creator")
                .trim()
                .ifBlank { "Creator" }
                .take(60)

            val txId = deterministicTxId
            val nowIso = TimeUtils.nowIso()

            suspend fun runAtomicTransfer(createReceiverWallet: Boolean) {
                val senderWalletRef = firestore.collection("wallets").document(senderUid)
                val receiverWalletRef = firestore.collection("wallets").document(receiverUid)
                val giftTxRef = firestore.collection("giftTransactions").document(txId)
                val debitTxId = "wtx_out_$txId"
                val creditTxId = "wtx_in_$txId"
                val debitWalletTxRef = firestore.collection("walletTransactions").document(debitTxId)
                val creditWalletTxRef = firestore.collection("walletTransactions").document(creditTxId)
                val roomRef = if (cleanRoomId.isNotBlank()) firestore.collection("liveRooms").document(cleanRoomId) else null
                val roomMsgRef = roomRef?.collection("messages")?.document("gmsg_$txId")

                firestore.runTransaction { tx ->
                    // Server-side idempotency check: if this deterministic txId already exists,
                    // abort mutations without deducting diamonds a second time.
                    val existingGiftSnap = tx.get(giftTxRef)
                    if (existingGiftSnap.exists()) {
                        return@runTransaction
                    }
                    val senderWalletSnap = tx.get(senderWalletRef)
                    val roomSnap = if (roomRef != null) tx.get(roomRef) else null

                    val senderBalance = if (senderWalletSnap.exists()) {
                        (senderWalletSnap.get("diamondBalance") as? Number)?.toInt() ?: 0
                    } else 0
                    if (!senderWalletSnap.exists() || senderBalance < totalCost) {
                        throw IllegalArgumentException(
                            "Insufficient diamonds. Balance: $senderBalance, required: $totalCost."
                        )
                    }
                    val prevTotalSpent = (senderWalletSnap.get("totalSpent") as? Number)?.toInt() ?: 0

                    tx.update(
                        senderWalletRef,
                        mapOf(
                            "diamondBalance" to (senderBalance - totalCost),
                            "totalSpent" to (prevTotalSpent + totalCost),
                            "lastTxId" to txId,
                            "updatedAtIso" to nowIso
                        )
                    )

                    if (createReceiverWallet) {
                        tx.set(
                            receiverWalletRef,
                            mapOf(
                                "uid" to receiverUid,
                                "diamondBalance" to 0,
                                "earningsDiamonds" to totalShare,
                                "totalRecharged" to 0,
                                "totalSpent" to 0,
                                "lastTxId" to txId,
                                "updatedAtIso" to nowIso
                            )
                        )
                    } else {
                        tx.update(
                            receiverWalletRef,
                            mapOf(
                                "earningsDiamonds" to FieldValue.increment(totalShare.toLong()),
                                "lastTxId" to txId,
                                "updatedAtIso" to nowIso
                            )
                        )
                    }

                    tx.set(
                        giftTxRef,
                        mapOf(
                            "id" to txId,
                            "senderUid" to senderUid,
                            "senderName" to senderName,
                            "receiverUid" to receiverUid,
                            "receiverName" to receiverName,
                            "roomId" to cleanRoomId,
                            "giftId" to gift.id.take(64),
                            "giftName" to gift.name.take(64),
                            "giftIcon" to gift.icon.take(16),
                            "diamondCost" to totalCost,
                            "creatorShare" to totalShare,
                            "status" to "completed",
                            "txType" to "gift",
                            "createdAtIso" to nowIso
                        )
                    )

                    tx.set(
                        debitWalletTxRef,
                        mapOf(
                            "id" to debitTxId,
                            "uid" to senderUid,
                            "type" to "gift_sent",
                            "amountDiamonds" to -totalCost,
                            "title" to "Sent ${gift.name} x$quantity to $receiverName".take(160),
                            "referenceId" to txId,
                            "createdAtIso" to nowIso
                        )
                    )

                    tx.set(
                        creditWalletTxRef,
                        mapOf(
                            "id" to creditTxId,
                            "uid" to receiverUid,
                            "type" to "gift_received",
                            "amountDiamonds" to totalShare,
                            "title" to "Received ${gift.name} x$quantity from $senderName".take(160),
                            "referenceId" to txId,
                            "createdAtIso" to nowIso
                        )
                    )

                    if (roomRef != null && roomMsgRef != null && roomSnap != null && roomSnap.exists()) {
                        val prevDiamondScore = (roomSnap.get("diamondScore") as? Number)?.toInt() ?: 0
                        val prevHeatScore = (roomSnap.get("heat_score") as? Number)?.toInt() ?: 0
                        tx.update(
                            roomRef,
                            mapOf(
                                "diamondScore" to (prevDiamondScore + totalCost),
                                "heat_score" to (prevHeatScore + totalCost),
                                "lastGiftTxId" to txId,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.set(
                            roomMsgRef,
                            mapOf(
                                "roomId" to cleanRoomId,
                                "senderUid" to senderUid,
                                "senderName" to senderName,
                                "senderAvatar" to senderAvatar,
                                "senderRole" to senderRole,
                                "text" to "sent ${quantity}x ${gift.name}!".take(400),
                                "type" to "gift",
                                "giftId" to gift.id.take(64),
                                "giftIcon" to gift.icon.take(16),
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }.await()
            }

            try {
                runAtomicTransfer(createReceiverWallet = false)
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                    runAtomicTransfer(createReceiverWallet = true)
                } else {
                    throw e
                }
            }

            Result.success(
                GiftSendResult(
                    message = "${gift.icon} Sent ${gift.name} x$quantity!",
                    txId = txId,
                    diamondCost = totalCost,
                    creatorShare = totalShare,
                    status = "completed"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    FirestoreErrorHandler.handle(e, OperationType.WRITE, "giftTransactions"),
                    e
                )
            )
        }
    }

    suspend fun sendVirtualGift(
        receiverUid: String,
        gift: VirtualGiftItem,
        quantity: Int = 1,
        roomId: String = "",
        pkBattleId: String = ""
    ): Result<String> = sendVirtualGiftDetailed(
        receiverUid = receiverUid,
        gift = gift,
        quantity = quantity,
        roomId = roomId,
        pkBattleId = pkBattleId
    ).map { it.message }

    suspend fun claimMissionReward(mission: MissionItem): Result<String> {
        val perm = OnlineActionGuard.evaluateStandardAction(networkStateProvider())
        if (!perm.isAllowed) {
            return Result.failure(OfflineNetworkException(perm.blockedMessageOrNull() ?: OnlineActionGuard.DEFAULT_OFFLINE_MESSAGE))
        }
        val payload = JSONObject().apply { put("missionId", mission.id) }
        return backendBridge.postJson("/api/economy/claim-mission", payload).map {
            "+${mission.rewardDiamonds} Diamonds & +${mission.rewardXp} XP claimed!"
        }
    }
}
