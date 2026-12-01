package com.example.data.repository

import android.content.Context
import com.example.core.FirestoreErrorHandler
import com.example.core.OperationType
import com.example.core.TimeUtils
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
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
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
    private val backendBridge: BackendBridgeClient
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
        pkBattleId: String = ""
    ): Result<GiftSendResult> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        if (uid == receiverUid) {
            return Result.failure(IllegalArgumentException("You cannot send a gift to yourself."))
        }
        val safeQty = quantity.coerceIn(1, 999)
        val payload = JSONObject().apply {
            put("receiverUid", receiverUid)
            put("giftId", gift.id)
            put("quantity", safeQty)
            put("roomId", roomId)
            put("pkBattleId", pkBattleId)
        }
        return backendBridge.postJson("/api/economy/send-gift", payload).map { json ->
            val txObj = json.optJSONObject("transaction")
            val txId = json.optString("txId")
                .ifBlank { json.optString("transactionId") }
                .ifBlank { txObj?.optString("id").orEmpty() }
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
            GiftSendResult(
                message = "${gift.icon} Sent ${gift.name} x$safeQty!",
                txId = txId,
                diamondCost = diamondCost,
                creatorShare = creatorShare,
                status = status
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
        val payload = JSONObject().apply { put("missionId", mission.id) }
        return backendBridge.postJson("/api/economy/claim-mission", payload).map {
            "+${mission.rewardDiamonds} Diamonds & +${mission.rewardXp} XP claimed!"
        }
    }
}
