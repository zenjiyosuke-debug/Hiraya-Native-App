package com.example.data.repository

import com.example.core.FirestoreErrorHandler
import com.example.core.OperationType
import com.example.data.domain.RoomDailyTaskEngine
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomSeat
import com.example.data.model.MysteryPackPoolItem
import com.example.data.model.MysteryPackRevealResult
import com.example.data.model.RoomDailyTaskClaim
import com.example.data.model.RoomDailyTaskConfig
import com.example.data.model.RoomDailyTaskContributor
import com.example.data.model.RoomDailyTaskCycle
import com.example.data.model.RoomDailyTaskMilestoneSnapshot
import com.example.data.model.RoomRegularTaskDef
import com.example.data.model.RoomTaskAuditLog
import com.example.data.model.RoomTaskMilestoneConfig
import com.example.data.model.RoomTaskRarity
import com.example.data.model.RoomTaskRewardHistoryEntry
import com.example.data.model.RoomTaskRewardTypes
import com.example.data.model.UserAccount
import com.example.data.model.UserInventoryItem
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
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

class RoomDailyTaskRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val backendBridge: BackendBridgeClient
) {

    fun observeConfig(): Flow<RoomDailyTaskConfig> = callbackFlow {
        val reg = firestore.collection("roomTaskConfig").document("global")
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null || !snap.exists()) {
                    trySend(RoomDailyTaskConfig())
                    return@addSnapshotListener
                }
                trySend(mapConfig(snap))
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(RoomDailyTaskConfig())
    }

    fun observeRoomCycle(roomId: String, dateKey: String): Flow<RoomDailyTaskCycle?> = callbackFlow {
        if (roomId.isBlank() || dateKey.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val reg = firestore.collection("liveRooms").document(roomId)
            .collection("daily_tasks").document(dateKey)
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null || !snap.exists()) {
                    trySend(null)
                    return@addSnapshotListener
                }
                trySend(mapCycle(snap, roomId, dateKey))
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(null)
    }

    fun observeRoomHistoricalCycles(roomId: String): Flow<List<RoomDailyTaskCycle>> = callbackFlow {
        if (roomId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = firestore.collection("liveRooms").document(roomId)
            .collection("daily_tasks")
            .orderBy("dateKey", Query.Direction.DESCENDING)
            .limit(7)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    mapCycle(d, roomId, d.getString("dateKey") ?: d.id)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    fun observeContributors(roomId: String, dateKey: String, limit: Int = 25): Flow<List<RoomDailyTaskContributor>> = callbackFlow {
        if (roomId.isBlank() || dateKey.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = firestore.collection("liveRooms").document(roomId)
            .collection("daily_tasks").document(dateKey)
            .collection("contributors")
            .orderBy("totalPoints", Query.Direction.DESCENDING)
            .limit(limit.coerceIn(5, 100).toLong())
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map(::mapContributor).orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    fun observeUserClaimsForCycle(roomId: String, dateKey: String, uid: String): Flow<List<RoomDailyTaskClaim>> = callbackFlow {
        if (roomId.isBlank() || dateKey.isBlank() || uid.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = firestore.collection("liveRooms").document(roomId)
            .collection("daily_tasks").document(dateKey)
            .collection("claims")
            .whereEqualTo("uid", uid)
            .limit(50)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map(::mapClaim).orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    fun observeUserInventory(uid: String): Flow<List<UserInventoryItem>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = firestore.collection("users").document(uid)
            .collection("inventory")
            .limit(120)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map(::mapInventoryItem)
                    ?.filter { it.quantity > 0 }
                    ?.sortedByDescending { it.acquiredAtMs }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    fun observeRewardHistory(uid: String): Flow<List<RoomTaskRewardHistoryEntry>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = firestore.collection("roomTaskRewardHistory")
            .whereEqualTo("uid", uid)
            .orderBy("claimedAtMs", Query.Direction.DESCENDING)
            .limit(60)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    RoomTaskRewardHistoryEntry(
                        id = d.getString("id") ?: d.id,
                        uid = d.getString("uid") ?: uid,
                        roomId = d.getString("roomId") ?: "",
                        roomTitle = d.getString("roomTitle") ?: "",
                        dateKey = d.getString("dateKey") ?: "",
                        claimKind = d.getString("claimKind") ?: "contributor_milestone",
                        milestoneLevel = (d.get("milestoneLevel") as? Number)?.toInt() ?: 0,
                        taskId = d.getString("taskId") ?: "",
                        rewardTitle = d.getString("rewardTitle") ?: "",
                        rewardType = d.getString("rewardType") ?: "",
                        rarity = d.getString("rarity") ?: RoomTaskRarity.COMMON,
                        mysteryPackTier = d.getString("mysteryPackTier") ?: "",
                        quantity = (d.get("quantity") as? Number)?.toInt() ?: 1,
                        claimedAtMs = (d.get("claimedAtMs") as? Number)?.toLong() ?: 0L
                    )
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    fun observeAuditLogs(isAdmin: Boolean): Flow<List<RoomTaskAuditLog>> = callbackFlow {
        if (!isAdmin) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = firestore.collection("roomTaskAuditLogs")
            .orderBy("createdAtMs", Query.Direction.DESCENDING)
            .limit(80)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    RoomTaskAuditLog(
                        id = d.getString("id") ?: d.id,
                        action = d.getString("action") ?: "",
                        roomId = d.getString("roomId") ?: "",
                        dateKey = d.getString("dateKey") ?: "",
                        targetUid = d.getString("targetUid") ?: "",
                        txId = d.getString("txId") ?: "",
                        deltaBeans = (d.get("deltaBeans") as? Number)?.toInt() ?: 0,
                        deltaPoints = (d.get("deltaPoints") as? Number)?.toInt() ?: 0,
                        reason = d.getString("reason") ?: "",
                        actorUid = d.getString("actorUid") ?: "",
                        actorName = d.getString("actorName") ?: "",
                        createdAtMs = (d.get("createdAtMs") as? Number)?.toLong() ?: 0L
                    )
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    suspend fun recordGiftContribution(
        room: LiveRoom,
        sender: UserAccount,
        txId: String,
        diamondCost: Int,
        creatorShare: Int,
        txStatus: String,
        config: RoomDailyTaskConfig
    ): Result<List<Int>> {
        if (!RoomDailyTaskEngine.isRoomEligible(room, config)) {
            return Result.success(emptyList())
        }
        val actorUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        if (backendBridge.isConfigured) {
            val payload = JSONObject().apply {
                put("roomId", room.id)
                put("txId", txId)
                put("diamondCost", diamondCost)
                put("creatorShare", creatorShare)
                put("status", txStatus)
            }
            val remote = backendBridge.postJson("/api/room-tasks/record-gift", payload)
            if (remote.isSuccess) {
                val arr = remote.getOrThrow().optJSONArray("newlyUnlockedLevels")
                val levels = buildList {
                    if (arr != null) {
                        for (i in 0 until arr.length()) add(arr.optInt(i))
                    }
                }
                return Result.success(levels)
            }
        }

        val nowMs = System.currentTimeMillis()
        val window = RoomDailyTaskEngine.computeCycleWindow(
            nowMs = nowMs,
            timezoneId = config.timezoneId,
            resetHour = config.resetHour,
            resetMinute = config.resetMinute,
            claimWindowHours = config.claimWindowHours
        )
        val safeTxId = txId.ifBlank { "gift_${nowMs}_${UUID.randomUUID().toString().take(6)}" }
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .take(100)

        return try {
            val cycleRef = firestore.collection("liveRooms").document(room.id)
                .collection("daily_tasks").document(window.dateKey)
            val contribRef = cycleRef.collection("contributors").document(sender.uid)
            val giverMarkerRef = cycleRef.collection("givers").document(sender.uid)
            val eventMarkerRef = cycleRef.collection("eventMarkers").document("gift_$safeTxId")

            val existingContributorsSnap = cycleRef.collection("contributors").get().await()
            val cachedContributors = existingContributorsSnap.documents.map(::mapContributor)

            val unlocked = firestore.runTransaction { tx ->
                val eventSnap = tx.get(eventMarkerRef)
                if (eventSnap.exists()) {
                    return@runTransaction emptyList<Int>()
                }
                val cycleSnap = tx.get(cycleRef)
                val contribSnap = tx.get(contribRef)
                val giverSnap = tx.get(giverMarkerRef)

                val currentCycle = if (cycleSnap.exists()) {
                    mapCycle(cycleSnap, room.id, window.dateKey)
                } else {
                    RoomDailyTaskEngine.newEmptyCycle(room.id, room.hostUid, room.roomType, window)
                }
                val existingContrib = if (contribSnap.exists()) {
                    mapContributor(contribSnap)
                } else null

                val outcome = RoomDailyTaskEngine.applyGiftContribution(
                    cycle = currentCycle,
                    existingContributor = existingContrib,
                    existingContributors = cachedContributors,
                    senderUid = sender.uid,
                    senderName = sender.displayName,
                    senderAvatar = sender.profilePicture,
                    diamondCost = diamondCost,
                    creatorShare = creatorShare,
                    txStatus = txStatus,
                    config = config,
                    nowMs = nowMs
                ).getOrThrow()

                val serverTs = FieldValue.serverTimestamp()
                tx.set(
                    eventMarkerRef,
                    mapOf(
                        "eventKey" to "gift_$safeTxId",
                        "actorUid" to actorUid,
                        "dateKey" to window.dateKey,
                        "updatedAt" to serverTs
                    )
                )
                if (outcome.isNewUniqueGiver && !giverSnap.exists()) {
                    tx.set(
                        giverMarkerRef,
                        mapOf(
                            "uid" to sender.uid,
                            "dateKey" to window.dateKey,
                            "updatedAt" to serverTs
                        )
                    )
                }
                tx.set(contribRef, contributorToMap(outcome.contributor, serverTs))
                tx.set(cycleRef, cycleToMap(outcome.cycle, serverTs))
                outcome.newlyUnlockedLevels
            }.await()

            Result.success(unlocked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    FirestoreErrorHandler.handle(e, OperationType.WRITE, "liveRooms/${room.id}/daily_tasks/${window.dateKey}"),
                    e
                )
            )
        }
    }

    suspend fun recordMicParticipation(
        room: LiveRoom,
        participantUid: String,
        displayName: String,
        avatarUrl: String,
        micActivated: Boolean,
        config: RoomDailyTaskConfig
    ): Result<List<Int>> {
        if (!micActivated || !RoomDailyTaskEngine.isRoomEligible(room, config)) {
            return Result.success(emptyList())
        }
        val isHost = participantUid == room.hostUid
        if (config.excludeHostFromMic && isHost) {
            return Result.success(emptyList())
        }
        if (backendBridge.isConfigured) {
            val payload = JSONObject().apply {
                put("roomId", room.id)
                put("participantUid", participantUid)
                put("micActivated", micActivated)
            }
            val remote = backendBridge.postJson("/api/room-tasks/record-mic", payload)
            if (remote.isSuccess) {
                val arr = remote.getOrThrow().optJSONArray("newlyUnlockedLevels")
                val levels = buildList {
                    if (arr != null) for (i in 0 until arr.length()) add(arr.optInt(i))
                }
                return Result.success(levels)
            }
        }

        val nowMs = System.currentTimeMillis()
        val window = RoomDailyTaskEngine.computeCycleWindow(
            nowMs = nowMs,
            timezoneId = config.timezoneId,
            resetHour = config.resetHour,
            resetMinute = config.resetMinute,
            claimWindowHours = config.claimWindowHours
        )

        return try {
            val cycleRef = firestore.collection("liveRooms").document(room.id)
                .collection("daily_tasks").document(window.dateKey)
            val contribRef = cycleRef.collection("contributors").document(participantUid)
            val guestMarkerRef = cycleRef.collection("guests").document(participantUid)

            val existingContributorsSnap = cycleRef.collection("contributors").get().await()
            val cachedContributors = existingContributorsSnap.documents.map(::mapContributor)

            val unlocked = firestore.runTransaction { tx ->
                val guestSnap = tx.get(guestMarkerRef)
                if (guestSnap.exists()) {
                    return@runTransaction emptyList<Int>()
                }
                val cycleSnap = tx.get(cycleRef)
                val contribSnap = tx.get(contribRef)

                val currentCycle = if (cycleSnap.exists()) {
                    mapCycle(cycleSnap, room.id, window.dateKey)
                } else {
                    RoomDailyTaskEngine.newEmptyCycle(room.id, room.hostUid, room.roomType, window)
                }
                val existingContrib = if (contribSnap.exists()) {
                    mapContributor(contribSnap)
                } else null

                val outcome = RoomDailyTaskEngine.applyMicParticipation(
                    cycle = currentCycle,
                    existingContributor = existingContrib,
                    existingContributors = cachedContributors,
                    uid = participantUid,
                    displayName = displayName,
                    avatarUrl = avatarUrl,
                    isHost = isHost,
                    micActivated = true,
                    config = config,
                    nowMs = nowMs
                )
                if (!outcome.awarded) {
                    return@runTransaction emptyList<Int>()
                }

                val serverTs = FieldValue.serverTimestamp()
                tx.set(
                    guestMarkerRef,
                    mapOf(
                        "uid" to participantUid,
                        "dateKey" to window.dateKey,
                        "micActivated" to true,
                        "updatedAt" to serverTs
                    )
                )
                tx.set(contribRef, contributorToMap(outcome.contributor, serverTs))
                tx.set(cycleRef, cycleToMap(outcome.cycle, serverTs))
                outcome.newlyUnlockedLevels
            }.await()

            Result.success(unlocked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    FirestoreErrorHandler.handle(e, OperationType.WRITE, "liveRooms/${room.id}/daily_tasks/${window.dateKey}/guests/$participantUid"),
                    e
                )
            )
        }
    }

    suspend fun claimContributorMilestoneReward(
        room: LiveRoom,
        cycle: RoomDailyTaskCycle,
        milestoneCfg: RoomTaskMilestoneConfig,
        account: UserAccount,
        config: RoomDailyTaskConfig
    ): Result<Pair<RoomDailyTaskClaim, MysteryPackRevealResult?>> {
        val nowMs = System.currentTimeMillis()
        if (backendBridge.isConfigured) {
            val payload = JSONObject().apply {
                put("roomId", room.id)
                put("dateKey", cycle.dateKey)
                put("milestoneLevel", milestoneCfg.level)
            }
            val remote = backendBridge.postJson("/api/room-tasks/claim-milestone", payload)
            if (remote.isSuccess) {
                val json = remote.getOrThrow()
                val claim = RoomDailyTaskClaim(
                    id = json.optString("claimId", RoomDailyTaskEngine.contributorClaimId(milestoneCfg.level, account.uid)),
                    uid = account.uid,
                    roomId = room.id,
                    dateKey = cycle.dateKey,
                    claimKind = "contributor_milestone",
                    milestoneLevel = milestoneCfg.level,
                    rewardType = milestoneCfg.contributorRewardType,
                    rewardId = milestoneCfg.contributorRewardId,
                    rewardTitle = milestoneCfg.contributorRewardTitle,
                    rewardQty = milestoneCfg.contributorRewardQty,
                    claimedAtMs = nowMs
                )
                return Result.success(claim to null)
            }
        }

        val claimId = RoomDailyTaskEngine.contributorClaimId(milestoneCfg.level, account.uid)
        return try {
            val cycleRef = firestore.collection("liveRooms").document(room.id)
                .collection("daily_tasks").document(cycle.dateKey)
            val claimRef = cycleRef.collection("claims").document(claimId)

            val mysteryReveal = if (milestoneCfg.contributorRewardType == RoomTaskRewardTypes.MYSTERY_PACK || milestoneCfg.mysteryPackTier.isNotBlank()) {
                RoomDailyTaskEngine.rollMysteryPack(
                    tier = milestoneCfg.mysteryPackTier.ifBlank { "bronze" },
                    pools = config.mysteryPackPools,
                    nowMs = nowMs
                )
            } else null

            val grantedItemId = mysteryReveal?.wonItemId ?: milestoneCfg.contributorRewardId.ifBlank { "reward_lv${milestoneCfg.level}" }
            val grantedItemName = mysteryReveal?.wonItemName ?: milestoneCfg.contributorRewardTitle
            val grantedItemType = mysteryReveal?.wonItemType ?: milestoneCfg.contributorRewardType
            val grantedQty = mysteryReveal?.quantity ?: milestoneCfg.contributorRewardQty.coerceAtLeast(1)
            val grantedRarity = mysteryReveal?.rarity ?: RoomTaskRarity.RARE
            val grantedIcon = mysteryReveal?.icon ?: defaultIconForRewardType(grantedItemType)
            val grantedDurationHours = mysteryReveal?.durationHours ?: milestoneCfg.contributorDurationHours

            val invDocId = grantedItemId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100)
            val invRef = firestore.collection("users").document(account.uid)
                .collection("inventory").document(invDocId)
            val historyId = "hist_${room.id.take(24)}_${cycle.dateKey}_${claimId}".take(120)
            val historyRef = firestore.collection("roomTaskRewardHistory").document(historyId)

            val resultClaim = firestore.runTransaction { tx ->
                val existingClaim = tx.get(claimRef)
                if (existingClaim.exists()) {
                    throw IllegalStateException("Milestone Level ${milestoneCfg.level} already claimed.")
                }
                val cycleSnap = tx.get(cycleRef)
                val latestCycle = if (cycleSnap.exists()) mapCycle(cycleSnap, room.id, cycle.dateKey) else cycle
                val validation = RoomDailyTaskEngine.validateContributorClaim(
                    cycle = latestCycle,
                    level = milestoneCfg.level,
                    uid = account.uid,
                    alreadyClaimedIds = emptySet(),
                    nowMs = nowMs
                )
                if (!validation.allowed) {
                    throw IllegalStateException(validation.reason)
                }

                val existingInvSnap = tx.get(invRef)
                val existingInv = if (existingInvSnap.exists()) mapInventoryItem(existingInvSnap) else null

                val serverTs = FieldValue.serverTimestamp()
                val claim = RoomDailyTaskClaim(
                    id = claimId,
                    uid = account.uid,
                    roomId = room.id,
                    dateKey = cycle.dateKey,
                    claimKind = "contributor_milestone",
                    milestoneLevel = milestoneCfg.level,
                    rewardType = grantedItemType,
                    rewardId = grantedItemId,
                    rewardTitle = grantedItemName,
                    rewardQty = grantedQty,
                    mysteryPackResult = mysteryReveal,
                    claimedAtMs = nowMs
                )

                val updatedCycle = latestCycle.copy(
                    participantClaimsCount = latestCycle.participantClaimsCount + 1,
                    updatedAtMs = nowMs
                )

                tx.set(claimRef, claimToMap(claim, serverTs))
                tx.set(cycleRef, cycleToMap(updatedCycle, serverTs))
                tx.set(
                    invRef,
                    buildInventoryPayload(
                        existing = existingInv,
                        docId = invDocId,
                        uid = account.uid,
                        itemId = grantedItemId,
                        name = grantedItemName,
                        itemType = grantedItemType,
                        rarity = grantedRarity,
                        icon = grantedIcon,
                        addQty = grantedQty,
                        durationHours = grantedDurationHours,
                        roomId = room.id,
                        dateKey = cycle.dateKey,
                        claimId = claimId,
                        sourceLabel = "Lv.${milestoneCfg.level} ${room.title}",
                        nowMs = nowMs
                    )
                )
                tx.set(
                    historyRef,
                    mapOf(
                        "id" to historyId,
                        "uid" to account.uid,
                        "roomId" to room.id,
                        "roomTitle" to room.title.take(100),
                        "dateKey" to cycle.dateKey,
                        "claimKind" to "contributor_milestone",
                        "milestoneLevel" to milestoneCfg.level,
                        "taskId" to "",
                        "rewardTitle" to grantedItemName,
                        "rewardType" to grantedItemType,
                        "rarity" to grantedRarity,
                        "mysteryPackTier" to (mysteryReveal?.packTier ?: ""),
                        "quantity" to grantedQty,
                        "claimedAtMs" to nowMs
                    )
                )
                claim
            }.await()

            Result.success(resultClaim to mysteryReveal)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.message ?: "Unable to claim milestone reward.", e))
        }
    }

    suspend fun claimOwnerMilestoneBonus(
        room: LiveRoom,
        cycle: RoomDailyTaskCycle,
        milestoneCfg: RoomTaskMilestoneConfig,
        account: UserAccount,
        config: RoomDailyTaskConfig
    ): Result<Pair<RoomDailyTaskClaim, MysteryPackRevealResult?>> {
        val nowMs = System.currentTimeMillis()
        val claimId = RoomDailyTaskEngine.ownerClaimId(milestoneCfg.level, account.uid)
        return try {
            val cycleRef = firestore.collection("liveRooms").document(room.id)
                .collection("daily_tasks").document(cycle.dateKey)
            val claimRef = cycleRef.collection("claims").document(claimId)

            val mysteryReveal = if (milestoneCfg.ownerBonusType == RoomTaskRewardTypes.MYSTERY_PACK || milestoneCfg.ownerBonusMysteryTier.isNotBlank()) {
                RoomDailyTaskEngine.rollMysteryPack(
                    tier = milestoneCfg.ownerBonusMysteryTier.ifBlank { "silver" },
                    pools = config.mysteryPackPools,
                    nowMs = nowMs
                )
            } else null

            val grantedItemId = mysteryReveal?.wonItemId ?: milestoneCfg.ownerBonusId.ifBlank { "owner_lv${milestoneCfg.level}" }
            val grantedItemName = mysteryReveal?.wonItemName ?: milestoneCfg.ownerBonusTitle
            val grantedItemType = mysteryReveal?.wonItemType ?: milestoneCfg.ownerBonusType
            val grantedQty = mysteryReveal?.quantity ?: milestoneCfg.ownerBonusQty.coerceAtLeast(1)
            val grantedRarity = mysteryReveal?.rarity ?: RoomTaskRarity.EPIC
            val grantedIcon = mysteryReveal?.icon ?: defaultIconForRewardType(grantedItemType)
            val grantedDurationHours = mysteryReveal?.durationHours ?: milestoneCfg.ownerBonusDurationHours

            val invDocId = grantedItemId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100)
            val invRef = firestore.collection("users").document(account.uid)
                .collection("inventory").document(invDocId)
            val historyId = "hist_${room.id.take(24)}_${cycle.dateKey}_${claimId}".take(120)
            val historyRef = firestore.collection("roomTaskRewardHistory").document(historyId)

            val claim = firestore.runTransaction { tx ->
                if (tx.get(claimRef).exists()) {
                    throw IllegalStateException("Owner bonus for Level ${milestoneCfg.level} already claimed.")
                }
                val cycleSnap = tx.get(cycleRef)
                val latestCycle = if (cycleSnap.exists()) mapCycle(cycleSnap, room.id, cycle.dateKey) else cycle
                val validation = RoomDailyTaskEngine.validateOwnerClaim(
                    cycle = latestCycle,
                    level = milestoneCfg.level,
                    uid = account.uid,
                    alreadyClaimedIds = emptySet(),
                    nowMs = nowMs
                )
                if (!validation.allowed) {
                    throw IllegalStateException(validation.reason)
                }
                val existingInvSnap = tx.get(invRef)
                val existingInv = if (existingInvSnap.exists()) mapInventoryItem(existingInvSnap) else null

                val serverTs = FieldValue.serverTimestamp()
                val claimObj = RoomDailyTaskClaim(
                    id = claimId,
                    uid = account.uid,
                    roomId = room.id,
                    dateKey = cycle.dateKey,
                    claimKind = "owner_milestone",
                    milestoneLevel = milestoneCfg.level,
                    rewardType = grantedItemType,
                    rewardId = grantedItemId,
                    rewardTitle = grantedItemName,
                    rewardQty = grantedQty,
                    mysteryPackResult = mysteryReveal,
                    claimedAtMs = nowMs
                )

                val key = milestoneCfg.level.toString()
                val prevSnap = latestCycle.milestoneStates[key] ?: RoomDailyTaskMilestoneSnapshot(level = milestoneCfg.level, threshold = milestoneCfg.threshold, completed = true)
                val nextMilestones = latestCycle.milestoneStates + (key to prevSnap.copy(ownerClaimed = true, ownerClaimedAtMs = nowMs))
                val updatedCycle = latestCycle.copy(
                    milestoneStates = nextMilestones,
                    hostRewardClaimed = true,
                    updatedAtMs = nowMs
                )

                tx.set(claimRef, claimToMap(claimObj, serverTs))
                tx.set(cycleRef, cycleToMap(updatedCycle, serverTs))
                tx.set(
                    invRef,
                    buildInventoryPayload(
                        existing = existingInv,
                        docId = invDocId,
                        uid = account.uid,
                        itemId = grantedItemId,
                        name = grantedItemName,
                        itemType = grantedItemType,
                        rarity = grantedRarity,
                        icon = grantedIcon,
                        addQty = grantedQty,
                        durationHours = grantedDurationHours,
                        roomId = room.id,
                        dateKey = cycle.dateKey,
                        claimId = claimId,
                        sourceLabel = "Owner Bonus Lv.${milestoneCfg.level}",
                        nowMs = nowMs
                    )
                )
                tx.set(
                    historyRef,
                    mapOf(
                        "id" to historyId,
                        "uid" to account.uid,
                        "roomId" to room.id,
                        "roomTitle" to room.title.take(100),
                        "dateKey" to cycle.dateKey,
                        "claimKind" to "owner_milestone",
                        "milestoneLevel" to milestoneCfg.level,
                        "taskId" to "",
                        "rewardTitle" to grantedItemName,
                        "rewardType" to grantedItemType,
                        "rarity" to grantedRarity,
                        "mysteryPackTier" to (mysteryReveal?.packTier ?: ""),
                        "quantity" to grantedQty,
                        "claimedAtMs" to nowMs
                    )
                )
                claimObj
            }.await()

            Result.success(claim to mysteryReveal)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.message ?: "Unable to claim owner bonus.", e))
        }
    }

    suspend fun claimRegularTaskReward(
        room: LiveRoom,
        cycle: RoomDailyTaskCycle,
        task: RoomRegularTaskDef,
        occurrence: Int,
        account: UserAccount
    ): Result<RoomDailyTaskClaim> {
        val nowMs = System.currentTimeMillis()
        val claimId = RoomDailyTaskEngine.regularTaskClaimId(task.id, occurrence, account.uid)
        val grantedId = task.rewardId.ifBlank { "task_${task.id}" }
        val invDocId = grantedId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100)
        return try {
            val cycleRef = firestore.collection("liveRooms").document(room.id)
                .collection("daily_tasks").document(cycle.dateKey)
            val claimRef = cycleRef.collection("claims").document(claimId)
            val invRef = firestore.collection("users").document(account.uid)
                .collection("inventory").document(invDocId)
            val historyId = "hist_${room.id.take(24)}_${cycle.dateKey}_${claimId}".take(120)
            val historyRef = firestore.collection("roomTaskRewardHistory").document(historyId)

            val claim = firestore.runTransaction { tx ->
                if (tx.get(claimRef).exists()) {
                    throw IllegalStateException("Task reward already claimed.")
                }
                val cycleSnap = tx.get(cycleRef)
                val latestCycle = if (cycleSnap.exists()) mapCycle(cycleSnap, room.id, cycle.dateKey) else cycle
                val contribSnap = tx.get(cycleRef.collection("contributors").document(account.uid))
                val contribPoints = if (contribSnap.exists()) ((contribSnap.get("totalPoints") as? Number)?.toInt() ?: 0) else 0
                val (validation, _) = RoomDailyTaskEngine.validateRegularTaskClaim(
                    cycle = latestCycle,
                    task = task,
                    uid = account.uid,
                    contributorPoints = contribPoints,
                    alreadyClaimedIds = emptySet(),
                    nowMs = nowMs
                )
                if (!validation.allowed) {
                    throw IllegalStateException(validation.reason)
                }

                val existingInvSnap = tx.get(invRef)
                val existingInv = if (existingInvSnap.exists()) mapInventoryItem(existingInvSnap) else null
                val serverTs = FieldValue.serverTimestamp()

                val claimObj = RoomDailyTaskClaim(
                    id = claimId,
                    uid = account.uid,
                    roomId = room.id,
                    dateKey = cycle.dateKey,
                    claimKind = "regular_task",
                    taskId = task.id,
                    occurrence = occurrence,
                    rewardType = task.rewardType,
                    rewardId = grantedId,
                    rewardTitle = task.rewardTitle,
                    rewardQty = task.rewardQty,
                    claimedAtMs = nowMs
                )

                val updatedCycle = latestCycle.copy(
                    participantClaimsCount = latestCycle.participantClaimsCount + 1,
                    updatedAtMs = nowMs
                )

                tx.set(claimRef, claimToMap(claimObj, serverTs))
                tx.set(cycleRef, cycleToMap(updatedCycle, serverTs))
                tx.set(
                    invRef,
                    buildInventoryPayload(
                        existing = existingInv,
                        docId = invDocId,
                        uid = account.uid,
                        itemId = grantedId,
                        name = task.rewardTitle,
                        itemType = task.rewardType,
                        rarity = RoomTaskRarity.RARE,
                        icon = defaultIconForRewardType(task.rewardType),
                        addQty = task.rewardQty.coerceAtLeast(1),
                        durationHours = task.rewardDurationHours,
                        roomId = room.id,
                        dateKey = cycle.dateKey,
                        claimId = claimId,
                        sourceLabel = task.title,
                        nowMs = nowMs
                    )
                )
                tx.set(
                    historyRef,
                    mapOf(
                        "id" to historyId,
                        "uid" to account.uid,
                        "roomId" to room.id,
                        "roomTitle" to room.title.take(100),
                        "dateKey" to cycle.dateKey,
                        "claimKind" to "regular_task",
                        "milestoneLevel" to 0,
                        "taskId" to task.id,
                        "rewardTitle" to task.rewardTitle,
                        "rewardType" to task.rewardType,
                        "rarity" to RoomTaskRarity.RARE,
                        "mysteryPackTier" to "",
                        "quantity" to task.rewardQty.coerceAtLeast(1),
                        "claimedAtMs" to nowMs
                    )
                )
                claimObj
            }.await()
            Result.success(claim)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.message ?: "Unable to claim task reward.", e))
        }
    }

    suspend fun consumeFreeHeatGift(
        room: LiveRoom,
        item: UserInventoryItem,
        account: UserAccount,
        dateKey: String
    ): Result<String> {
        if (item.itemType != RoomTaskRewardTypes.FREE_HEAT_GIFT || item.quantity <= 0) {
            return Result.failure(IllegalArgumentException("No Free Heat Gifts left."))
        }
        val nowMs = System.currentTimeMillis()
        return try {
            val invRef = firestore.collection("users").document(account.uid)
                .collection("inventory").document(item.id)
            val msgRef = firestore.collection("liveRooms").document(room.id)
                .collection("messages").document()
            val cycleRef = firestore.collection("liveRooms").document(room.id)
                .collection("daily_tasks").document(dateKey)

            firestore.runTransaction { tx ->
                val invSnap = tx.get(invRef)
                val curQty = (invSnap.get("quantity") as? Number)?.toInt() ?: 0
                if (!invSnap.exists() || curQty <= 0) {
                    throw IllegalStateException("Free Heat Gift already consumed.")
                }
                val cycleSnap = tx.get(cycleRef)

                tx.update(
                    invRef,
                    mapOf(
                        "quantity" to (curQty - 1),
                        "updatedAtMs" to nowMs
                    )
                )
                tx.set(
                    msgRef,
                    mapOf(
                        "roomId" to room.id,
                        "senderUid" to account.uid,
                        "senderName" to account.displayName.take(60),
                        "senderAvatar" to account.profilePicture.take(65536),
                        "senderRole" to account.familyRole.take(32),
                        "text" to "sent Free Heat Gift: ${item.name}!",
                        "type" to "gift",
                        "giftId" to item.itemId,
                        "giftIcon" to item.icon.ifBlank { "\uD83D\uDD25" },
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                if (cycleSnap.exists()) {
                    val prevHearts = (cycleSnap.get("heart_count") as? Number)?.toInt() ?: 0
                    tx.update(
                        cycleRef,
                        mapOf(
                            "heart_count" to prevHearts + 10,
                            "updatedAtMs" to nowMs,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success("${item.icon} Sent ${item.name} (+10 Room Heat)!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.message ?: "Unable to send Free Heat Gift.", e))
        }
    }

    suspend fun equipInventoryItem(
        uid: String,
        targetItem: UserInventoryItem,
        equip: Boolean
    ): Result<Unit> {
        val nowMs = System.currentTimeMillis()
        if (equip && targetItem.isExpired(nowMs)) {
            return Result.failure(IllegalStateException("This temporary item has expired."))
        }
        return try {
            val col = firestore.collection("users").document(uid).collection("inventory")
            val allSameType = col.whereEqualTo("itemType", targetItem.itemType).get().await()
            val batch = firestore.batch()
            allSameType.documents.forEach { d ->
                val shouldBeEquipped = equip && d.id == targetItem.id
                batch.update(
                    d.reference,
                    mapOf("isEquipped" to shouldBeEquipped, "updatedAtMs" to nowMs)
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.message ?: "Unable to update cosmetic equip state.", e))
        }
    }

    suspend fun adminSaveConfig(
        config: RoomDailyTaskConfig,
        admin: UserAccount,
        note: String = "Updated room daily task rules"
    ): Result<Unit> {
        val nowMs = System.currentTimeMillis()
        val updated = config.copy(updatedAtMs = nowMs, updatedByUid = admin.uid)
        val logId = "rtlog_${nowMs}_${UUID.randomUUID().toString().take(5)}"
        return try {
            val batch = firestore.batch()
            batch.set(firestore.collection("roomTaskConfig").document("global"), updated.toMap())
            batch.set(
                firestore.collection("roomTaskAuditLogs").document(logId),
                mapOf(
                    "id" to logId,
                    "action" to "config_update",
                    "roomId" to "",
                    "dateKey" to "",
                    "targetUid" to "",
                    "txId" to "",
                    "deltaBeans" to 0,
                    "deltaPoints" to 0,
                    "reason" to note.take(400),
                    "actorUid" to admin.uid,
                    "actorName" to admin.displayName.take(60),
                    "createdAtMs" to nowMs
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.WRITE, "roomTaskConfig/global"), e))
        }
    }

    suspend fun adminTogglePunishmentDisable(
        room: LiveRoom,
        dateKey: String,
        disabled: Boolean,
        reason: String,
        admin: UserAccount
    ): Result<Unit> {
        val nowMs = System.currentTimeMillis()
        val logId = "rtlog_${nowMs}_${UUID.randomUUID().toString().take(5)}"
        return try {
            val cycleRef = firestore.collection("liveRooms").document(room.id)
                .collection("daily_tasks").document(dateKey)
            val logRef = firestore.collection("roomTaskAuditLogs").document(logId)
            firestore.runTransaction { tx ->
                val snap = tx.get(cycleRef)
                val serverTs = FieldValue.serverTimestamp()
                if (snap.exists()) {
                    tx.update(
                        cycleRef,
                        mapOf(
                            "isDisabledByPunishment" to disabled,
                            "punishmentReason" to reason.take(400),
                            "updatedAtMs" to nowMs,
                            "updatedAt" to serverTs
                        )
                    )
                } else {
                    val window = RoomDailyTaskEngine.computeCycleWindow(nowMs = nowMs)
                    val empty = RoomDailyTaskEngine.newEmptyCycle(
                        roomId = room.id,
                        hostUid = room.hostUid,
                        roomType = room.roomType,
                        window = window,
                        isDisabledByPunishment = disabled,
                        punishmentReason = reason.take(400)
                    )
                    tx.set(cycleRef, cycleToMap(empty, serverTs))
                }
                tx.set(
                    logRef,
                    mapOf(
                        "id" to logId,
                        "action" to if (disabled) "cycle_disable" else "cycle_enable",
                        "roomId" to room.id,
                        "dateKey" to dateKey,
                        "targetUid" to room.hostUid,
                        "txId" to "",
                        "deltaBeans" to 0,
                        "deltaPoints" to 0,
                        "reason" to reason.ifBlank { if (disabled) "Disabled by admin" else "Re-enabled by admin" }.take(400),
                        "actorUid" to admin.uid,
                        "actorName" to admin.displayName.take(60),
                        "createdAtMs" to nowMs
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.UPDATE, "liveRooms/${room.id}/daily_tasks/$dateKey"), e))
        }
    }

    suspend fun adminReverseGiftContribution(
        roomId: String,
        dateKey: String,
        contributorUid: String,
        txId: String,
        beansToDeduct: Int,
        reason: String,
        config: RoomDailyTaskConfig,
        admin: UserAccount
    ): Result<Unit> {
        val nowMs = System.currentTimeMillis()
        val logId = "rtlog_${nowMs}_${UUID.randomUUID().toString().take(5)}"
        return try {
            val cycleRef = firestore.collection("liveRooms").document(roomId)
                .collection("daily_tasks").document(dateKey)
            val contribRef = cycleRef.collection("contributors").document(contributorUid)
            val logRef = firestore.collection("roomTaskAuditLogs").document(logId)

            firestore.runTransaction { tx ->
                val cycleSnap = tx.get(cycleRef)
                if (!cycleSnap.exists()) throw IllegalStateException("Cycle $dateKey not found.")
                val contribSnap = tx.get(contribRef)
                val cycle = mapCycle(cycleSnap, roomId, dateKey)
                val contrib = if (contribSnap.exists()) mapContributor(contribSnap) else null

                val (nextCycle, nextContrib) = RoomDailyTaskEngine.reverseGiftContribution(
                    cycle = cycle,
                    contributor = contrib,
                    beansToDeduct = beansToDeduct,
                    milestones = config.milestones,
                    pointsPerBean = config.pointsPerBean,
                    nowMs = nowMs
                )
                val serverTs = FieldValue.serverTimestamp()
                tx.set(cycleRef, cycleToMap(nextCycle, serverTs))
                if (nextContrib != null) {
                    tx.set(contribRef, contributorToMap(nextContrib, serverTs))
                }
                val safeDeductBeans = beansToDeduct.coerceAtLeast(0)
                val safeDeductPoints = safeDeductBeans * config.pointsPerBean.coerceAtLeast(1)
                tx.set(
                    logRef,
                    mapOf(
                        "id" to logId,
                        "action" to "gift_reverse",
                        "roomId" to roomId,
                        "dateKey" to dateKey,
                        "targetUid" to contributorUid,
                        "txId" to txId,
                        "deltaBeans" to -safeDeductBeans,
                        "deltaPoints" to -safeDeductPoints,
                        "reason" to reason.ifBlank { "Reversed fraudulent/canceled gift transaction" }.take(400),
                        "actorUid" to admin.uid,
                        "actorName" to admin.displayName.take(60),
                        "createdAtMs" to nowMs
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.message ?: "Unable to reverse gift contribution.", e))
        }
    }

    private fun buildInventoryPayload(
        existing: UserInventoryItem?,
        docId: String,
        uid: String,
        itemId: String,
        name: String,
        itemType: String,
        rarity: String,
        icon: String,
        addQty: Int,
        durationHours: Int,
        roomId: String,
        dateKey: String,
        claimId: String,
        sourceLabel: String,
        nowMs: Long
    ): Map<String, Any> {
        val isTemp = durationHours > 0
        val baseExpires = if (existing != null && existing.expiresAtMs > nowMs) existing.expiresAtMs else nowMs
        val newExpiresAtMs = if (isTemp) baseExpires + durationHours * 3_600_000L else (existing?.expiresAtMs ?: 0L)
        val nextQty = (existing?.quantity ?: 0) + addQty.coerceAtLeast(1)
        return mapOf(
            "id" to docId,
            "uid" to uid,
            "itemId" to itemId,
            "name" to name,
            "itemType" to itemType,
            "rarity" to rarity,
            "icon" to icon,
            "quantity" to nextQty,
            "isEquipped" to (existing?.isEquipped ?: false),
            "isTemporary" to isTemp,
            "expiresAtMs" to newExpiresAtMs,
            "sourceRoomId" to roomId,
            "sourceDateKey" to dateKey,
            "lastClaimId" to claimId,
            "sourceLabel" to sourceLabel,
            "acquiredAtMs" to (existing?.acquiredAtMs?.takeIf { it > 0L } ?: nowMs),
            "updatedAtMs" to nowMs
        )
    }

    private fun defaultIconForRewardType(type: String): String = when (type) {
        RoomTaskRewardTypes.FREE_HEAT_GIFT -> "\uD83D\uDD25"
        RoomTaskRewardTypes.MYSTERY_PACK -> "\uD83C\uDF81"
        RoomTaskRewardTypes.AVATAR_FRAME -> "\uD83D\uDC51"
        RoomTaskRewardTypes.PENDANT -> "\uD83E\uDE99"
        RoomTaskRewardTypes.ENTRANCE_EFFECT -> "\u2728"
        RoomTaskRewardTypes.CHAT_BUBBLE -> "\uD83D\uDCAC"
        RoomTaskRewardTypes.MEDAL -> "\uD83C\uDFC5"
        RoomTaskRewardTypes.ROOM_THEME -> "\uD83C\uDFF0"
        RoomTaskRewardTypes.TEMP_PRIVILEGE -> "\uD83C\uDFAB"
        else -> "\uD83C\uDF1F"
    }

    private fun cycleToMap(c: RoomDailyTaskCycle, serverTs: FieldValue): Map<String, Any> = mapOf(
        "roomId" to c.roomId,
        "dateKey" to c.dateKey,
        "hostUid" to c.hostUid,
        "roomType" to c.roomType,
        "totalPoints" to c.totalPoints,
        "beansPoints" to c.beansPoints,
        "micPoints" to c.micPoints,
        "giverPoints" to c.giverPoints,
        "beans_received" to c.beansReceived,
        "unique_givers_count" to c.uniqueGiversCount,
        "unique_guests_count" to c.uniqueGuestsCount,
        "heart_count" to c.heartCount,
        "currentLevel" to c.currentLevel,
        "completedMilestones" to c.completedMilestones,
        "milestoneStates" to c.milestoneStates.mapValues { (_, snap) -> snap.toMap() },
        "regularTaskProgress" to c.regularTaskProgress,
        "regularTaskCompletions" to c.regularTaskCompletions,
        "isDisabledByPunishment" to c.isDisabledByPunishment,
        "punishmentReason" to c.punishmentReason,
        "hostRewardClaimed" to c.hostRewardClaimed,
        "participantClaimsCount" to c.participantClaimsCount,
        "cycleStartAtMs" to c.cycleStartAtMs,
        "cycleEndAtMs" to c.cycleEndAtMs,
        "expiresAtMs" to c.expiresAtMs,
        "updatedAtMs" to c.updatedAtMs,
        "updatedAt" to serverTs
    )

    private fun contributorToMap(c: RoomDailyTaskContributor, serverTs: FieldValue): Map<String, Any> = mapOf(
        "uid" to c.uid,
        "roomId" to c.roomId,
        "dateKey" to c.dateKey,
        "displayName" to c.displayName.take(60),
        "avatarUrl" to c.avatarUrl.take(65536),
        "beansSent" to c.beansSent,
        "beansPoints" to c.beansPoints,
        "micPoints" to c.micPoints,
        "giverPoints" to c.giverPoints,
        "totalPoints" to c.totalPoints,
        "joinedMic" to c.joinedMic,
        "sentGift" to c.sentGift,
        "isHost" to c.isHost,
        "lastContributionAtMs" to c.lastContributionAtMs,
        "updatedAt" to serverTs
    )

    private fun claimToMap(c: RoomDailyTaskClaim, serverTs: FieldValue): Map<String, Any> = buildMap {
        put("id", c.id)
        put("uid", c.uid)
        put("roomId", c.roomId)
        put("dateKey", c.dateKey)
        put("claimKind", c.claimKind)
        put("milestoneLevel", c.milestoneLevel)
        put("taskId", c.taskId)
        put("occurrence", c.occurrence)
        put("rewardType", c.rewardType)
        put("rewardId", c.rewardId)
        put("rewardTitle", c.rewardTitle)
        put("rewardQty", c.rewardQty)
        c.mysteryPackResult?.let { put("mysteryPackResult", it.toMap()) }
        put("claimedAtMs", c.claimedAtMs)
        put("updatedAt", serverTs)
    }

    private fun mapConfig(d: DocumentSnapshot): RoomDailyTaskConfig {
        val milestonesRaw = d.get("milestones") as? List<*>
        val milestones = milestonesRaw?.mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            RoomTaskMilestoneConfig(
                level = (m["level"] as? Number)?.toInt() ?: 1,
                threshold = (m["threshold"] as? Number)?.toInt() ?: 1000,
                title = m["title"] as? String ?: "Level",
                contributorRewardTitle = m["contributorRewardTitle"] as? String ?: "",
                contributorRewardType = m["contributorRewardType"] as? String ?: RoomTaskRewardTypes.FREE_HEAT_GIFT,
                contributorRewardId = m["contributorRewardId"] as? String ?: "",
                contributorRewardQty = (m["contributorRewardQty"] as? Number)?.toInt() ?: 1,
                contributorDurationHours = (m["contributorDurationHours"] as? Number)?.toInt() ?: 0,
                mysteryPackTier = m["mysteryPackTier"] as? String ?: "",
                ownerBonusTitle = m["ownerBonusTitle"] as? String ?: "",
                ownerBonusType = m["ownerBonusType"] as? String ?: RoomTaskRewardTypes.AVATAR_FRAME,
                ownerBonusId = m["ownerBonusId"] as? String ?: "",
                ownerBonusQty = (m["ownerBonusQty"] as? Number)?.toInt() ?: 1,
                ownerBonusDurationHours = (m["ownerBonusDurationHours"] as? Number)?.toInt() ?: 24,
                ownerBonusMysteryTier = m["ownerBonusMysteryTier"] as? String ?: ""
            )
        }?.takeIf { it.isNotEmpty() } ?: RoomDailyTaskConfig.DEFAULT_MILESTONES

        val regularRaw = d.get("regularTasks") as? List<*>
        val regularTasks = regularRaw?.mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            RoomRegularTaskDef(
                id = m["id"] as? String ?: return@mapNotNull null,
                title = m["title"] as? String ?: "",
                description = m["description"] as? String ?: "",
                category = m["category"] as? String ?: "beans",
                frequency = m["frequency"] as? String ?: "once_per_cycle",
                targetCount = (m["targetCount"] as? Number)?.toInt() ?: 1,
                maxCompletions = (m["maxCompletions"] as? Number)?.toInt() ?: 1,
                bonusPoints = (m["bonusPoints"] as? Number)?.toInt() ?: 0,
                rewardTitle = m["rewardTitle"] as? String ?: "",
                rewardType = m["rewardType"] as? String ?: RoomTaskRewardTypes.FREE_HEAT_GIFT,
                rewardId = m["rewardId"] as? String ?: "",
                rewardQty = (m["rewardQty"] as? Number)?.toInt() ?: 1,
                rewardDurationHours = (m["rewardDurationHours"] as? Number)?.toInt() ?: 0,
                isEnabled = m["isEnabled"] as? Boolean ?: true
            )
        }?.takeIf { it.isNotEmpty() } ?: RoomDailyTaskConfig.DEFAULT_REGULAR_TASKS

        val poolsRaw = d.get("mysteryPackPools") as? Map<*, *>
        val pools = poolsRaw?.mapNotNull { (k, v) ->
            val tier = k as? String ?: return@mapNotNull null
            val list = (v as? List<*>)?.mapNotNull { itemEntry ->
                val m = itemEntry as? Map<*, *> ?: return@mapNotNull null
                MysteryPackPoolItem(
                    id = m["id"] as? String ?: "",
                    name = m["name"] as? String ?: "",
                    rarity = m["rarity"] as? String ?: RoomTaskRarity.COMMON,
                    weight = (m["weight"] as? Number)?.toInt() ?: 10,
                    itemType = m["itemType"] as? String ?: RoomTaskRewardTypes.FREE_HEAT_GIFT,
                    itemId = m["itemId"] as? String ?: "",
                    quantity = (m["quantity"] as? Number)?.toInt() ?: 1,
                    durationHours = (m["durationHours"] as? Number)?.toInt() ?: 0,
                    icon = m["icon"] as? String ?: "\uD83C\uDF81"
                )
            }.orEmpty()
            tier to list
        }?.toMap()?.takeIf { it.isNotEmpty() } ?: RoomDailyTaskConfig.DEFAULT_MYSTERY_POOLS

        return RoomDailyTaskConfig(
            id = d.getString("id") ?: "global",
            isEnabled = d.getBoolean("isEnabled") ?: true,
            eligibleRoomTypes = (d.get("eligibleRoomTypes") as? List<*>)?.mapNotNull { it as? String }
                ?.takeIf { it.isNotEmpty() } ?: listOf("multi_guest", "voice", "video"),
            timezoneId = d.getString("timezoneId") ?: "Asia/Manila",
            resetHour = (d.get("resetHour") as? Number)?.toInt() ?: 0,
            resetMinute = (d.get("resetMinute") as? Number)?.toInt() ?: 0,
            claimWindowHours = (d.get("claimWindowHours") as? Number)?.toInt() ?: 48,
            pointsPerBean = (d.get("pointsPerBean") as? Number)?.toInt() ?: 1,
            micPointPerUniqueUid = (d.get("micPointPerUniqueUid") as? Number)?.toInt() ?: 1,
            giverPointPerUniqueUid = (d.get("giverPointPerUniqueUid") as? Number)?.toInt() ?: 1,
            excludeHostFromMic = d.getBoolean("excludeHostFromMic") ?: true,
            postThresholdWindowPolicy = d.getString("postThresholdWindowPolicy") ?: "grace_window",
            postThresholdGraceMinutes = (d.get("postThresholdGraceMinutes") as? Number)?.toInt() ?: 5,
            milestones = milestones,
            regularTasks = regularTasks,
            mysteryPackPools = pools,
            updatedAtMs = (d.get("updatedAtMs") as? Number)?.toLong() ?: 0L,
            updatedByUid = d.getString("updatedByUid") ?: ""
        )
    }

    private fun mapCycle(d: DocumentSnapshot, roomId: String, dateKey: String): RoomDailyTaskCycle {
        val rawStates = d.get("milestoneStates") as? Map<*, *>
        val states = rawStates?.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            val m = v as? Map<*, *> ?: return@mapNotNull null
            val eligible = (m["eligibleContributorUids"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
            key to RoomDailyTaskMilestoneSnapshot(
                level = (m["level"] as? Number)?.toInt() ?: key.toIntOrNull() ?: 1,
                threshold = (m["threshold"] as? Number)?.toInt() ?: 1000,
                completed = m["completed"] as? Boolean ?: false,
                completedAtMs = (m["completedAtMs"] as? Number)?.toLong() ?: 0L,
                eligibleContributorUids = eligible,
                ownerClaimed = m["ownerClaimed"] as? Boolean ?: false,
                ownerClaimedAtMs = (m["ownerClaimedAtMs"] as? Number)?.toLong() ?: 0L
            )
        }?.toMap().orEmpty()

        val regProg = (d.get("regularTaskProgress") as? Map<*, *>)?.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            val value = (v as? Number)?.toInt() ?: 0
            key to value
        }?.toMap().orEmpty()

        val regComp = (d.get("regularTaskCompletions") as? Map<*, *>)?.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            val value = (v as? Number)?.toInt() ?: 0
            key to value
        }?.toMap().orEmpty()

        val completedList = (d.get("completedMilestones") as? List<*>)?.mapNotNull { (it as? Number)?.toInt() }.orEmpty()

        val beans = (d.get("beans_received") as? Number)?.toInt() ?: 0
        val givers = (d.get("unique_givers_count") as? Number)?.toInt() ?: 0
        val guests = (d.get("unique_guests_count") as? Number)?.toInt() ?: 0

        return RoomDailyTaskCycle(
            roomId = d.getString("roomId") ?: roomId,
            dateKey = d.getString("dateKey") ?: dateKey,
            hostUid = d.getString("hostUid") ?: "",
            roomType = d.getString("roomType") ?: "multi_guest",
            totalPoints = (d.get("totalPoints") as? Number)?.toInt() ?: (beans + givers + guests),
            beansPoints = (d.get("beansPoints") as? Number)?.toInt() ?: beans,
            micPoints = (d.get("micPoints") as? Number)?.toInt() ?: guests,
            giverPoints = (d.get("giverPoints") as? Number)?.toInt() ?: givers,
            beansReceived = beans,
            uniqueGiversCount = givers,
            uniqueGuestsCount = guests,
            heartCount = (d.get("heart_count") as? Number)?.toInt() ?: 0,
            currentLevel = (d.get("currentLevel") as? Number)?.toInt() ?: 0,
            completedMilestones = completedList,
            milestoneStates = states,
            regularTaskProgress = regProg,
            regularTaskCompletions = regComp,
            isDisabledByPunishment = d.getBoolean("isDisabledByPunishment") ?: false,
            punishmentReason = d.getString("punishmentReason") ?: "",
            hostRewardClaimed = d.getBoolean("hostRewardClaimed") ?: false,
            participantClaimsCount = (d.get("participantClaimsCount") as? Number)?.toInt() ?: 0,
            cycleStartAtMs = (d.get("cycleStartAtMs") as? Number)?.toLong() ?: 0L,
            cycleEndAtMs = (d.get("cycleEndAtMs") as? Number)?.toLong() ?: 0L,
            expiresAtMs = (d.get("expiresAtMs") as? Number)?.toLong() ?: 0L,
            updatedAtMs = (d.get("updatedAtMs") as? Number)?.toLong() ?: 0L
        )
    }

    private fun mapContributor(d: DocumentSnapshot): RoomDailyTaskContributor = RoomDailyTaskContributor(
        uid = d.getString("uid") ?: d.id,
        roomId = d.getString("roomId") ?: "",
        dateKey = d.getString("dateKey") ?: "",
        displayName = d.getString("displayName") ?: "Contributor",
        avatarUrl = d.getString("avatarUrl") ?: "",
        beansSent = (d.get("beansSent") as? Number)?.toInt() ?: 0,
        beansPoints = (d.get("beansPoints") as? Number)?.toInt() ?: 0,
        micPoints = (d.get("micPoints") as? Number)?.toInt() ?: 0,
        giverPoints = (d.get("giverPoints") as? Number)?.toInt() ?: 0,
        totalPoints = (d.get("totalPoints") as? Number)?.toInt() ?: 0,
        joinedMic = d.getBoolean("joinedMic") ?: false,
        sentGift = d.getBoolean("sentGift") ?: false,
        isHost = d.getBoolean("isHost") ?: false,
        lastContributionAtMs = (d.get("lastContributionAtMs") as? Number)?.toLong() ?: 0L
    )

    private fun mapClaim(d: DocumentSnapshot): RoomDailyTaskClaim {
        val mpRaw = d.get("mysteryPackResult") as? Map<*, *>
        val mp = mpRaw?.let { m ->
            MysteryPackRevealResult(
                packTier = m["packTier"] as? String ?: "bronze",
                packTitle = m["packTitle"] as? String ?: "Mystery Pack",
                wonItemId = m["wonItemId"] as? String ?: "",
                wonItemName = m["wonItemName"] as? String ?: "",
                wonItemType = m["wonItemType"] as? String ?: RoomTaskRewardTypes.FREE_HEAT_GIFT,
                rarity = m["rarity"] as? String ?: RoomTaskRarity.COMMON,
                quantity = (m["quantity"] as? Number)?.toInt() ?: 1,
                durationHours = (m["durationHours"] as? Number)?.toInt() ?: 0,
                icon = m["icon"] as? String ?: "\uD83C\uDF81",
                rolledAtMs = (m["rolledAtMs"] as? Number)?.toLong() ?: 0L
            )
        }
        return RoomDailyTaskClaim(
            id = d.getString("id") ?: d.id,
            uid = d.getString("uid") ?: "",
            roomId = d.getString("roomId") ?: "",
            dateKey = d.getString("dateKey") ?: "",
            claimKind = d.getString("claimKind") ?: "contributor_milestone",
            milestoneLevel = (d.get("milestoneLevel") as? Number)?.toInt() ?: 0,
            taskId = d.getString("taskId") ?: "",
            occurrence = (d.get("occurrence") as? Number)?.toInt() ?: 1,
            rewardType = d.getString("rewardType") ?: "",
            rewardId = d.getString("rewardId") ?: "",
            rewardTitle = d.getString("rewardTitle") ?: "",
            rewardQty = (d.get("rewardQty") as? Number)?.toInt() ?: 1,
            mysteryPackResult = mp,
            claimedAtMs = (d.get("claimedAtMs") as? Number)?.toLong() ?: 0L
        )
    }

    private fun mapInventoryItem(d: DocumentSnapshot): UserInventoryItem = UserInventoryItem(
        id = d.getString("id") ?: d.id,
        uid = d.getString("uid") ?: "",
        itemId = d.getString("itemId") ?: "",
        name = d.getString("name") ?: "",
        itemType = d.getString("itemType") ?: RoomTaskRewardTypes.FREE_HEAT_GIFT,
        rarity = d.getString("rarity") ?: RoomTaskRarity.COMMON,
        icon = d.getString("icon") ?: "\uD83C\uDF81",
        quantity = (d.get("quantity") as? Number)?.toInt() ?: 0,
        isEquipped = d.getBoolean("isEquipped") ?: false,
        isTemporary = d.getBoolean("isTemporary") ?: false,
        expiresAtMs = (d.get("expiresAtMs") as? Number)?.toLong() ?: 0L,
        sourceRoomId = d.getString("sourceRoomId") ?: "",
        sourceDateKey = d.getString("sourceDateKey") ?: "",
        lastClaimId = d.getString("lastClaimId") ?: "",
        sourceLabel = d.getString("sourceLabel") ?: "",
        acquiredAtMs = (d.get("acquiredAtMs") as? Number)?.toLong() ?: 0L,
        updatedAtMs = (d.get("updatedAtMs") as? Number)?.toLong() ?: 0L
    )
}
