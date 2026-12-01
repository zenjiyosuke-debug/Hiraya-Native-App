package com.example.data.repository

import com.example.core.FirestoreErrorHandler
import com.example.core.OperationType
import com.example.core.TimeUtils
import com.example.data.model.DiscoveryWeights
import com.example.data.model.GlobalRankCategory
import com.example.data.model.GlobalRankEntry
import com.example.data.model.PopularityRankWeights
import com.example.data.model.RankingHistoryWinner
import com.example.data.model.RankingPeriod
import com.example.data.model.RankingPeriodDoc
import com.example.data.model.RankingRulesConfig
import com.example.data.model.RankingScoreBreakdown
import com.example.data.model.RankingSnapshot
import com.example.data.model.RoomRankWeights
import com.example.data.model.RoomTelemetrySnapshot
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

class GlobalRankingRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val backendBridge: BackendBridgeClient
) {
    private val _roomTelemetry = MutableStateFlow<Map<String, RoomTelemetrySnapshot>>(emptyMap())
    val roomTelemetry: StateFlow<Map<String, RoomTelemetrySnapshot>> = _roomTelemetry.asStateFlow()

    private val _backendEntries = MutableStateFlow<List<GlobalRankEntry>>(emptyList())
    val backendEntries: StateFlow<List<GlobalRankEntry>> = _backendEntries.asStateFlow()

    private val _backendSnapshots = MutableStateFlow<List<RankingSnapshot>>(emptyList())
    val backendSnapshots: StateFlow<List<RankingSnapshot>> = _backendSnapshots.asStateFlow()

    private val lastWatchEmitMs = ConcurrentHashMap<String, Long>()
    private val lastHeartEmitMs = ConcurrentHashMap<String, Long>()
    private val heartWindowCounts = ConcurrentHashMap<String, Pair<Long, Int>>()

    fun observeRulesConfig(): Flow<RankingRulesConfig> = callbackFlow {
        val reg = firestore.collection("rankingRulesConfig").document("global")
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handle(error, OperationType.GET, "rankingRulesConfig/global")
                    trySend(RankingRulesConfig())
                    return@addSnapshotListener
                }
                if (snap == null || !snap.exists()) {
                    trySend(RankingRulesConfig())
                    return@addSnapshotListener
                }
                trySend(mapRulesConfig(snap))
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(RankingRulesConfig())
    }

    fun observeActivePeriods(): Flow<List<RankingPeriodDoc>> = callbackFlow {
        val reg = firestore.collection("rankingPeriods")
            .whereEqualTo("status", "active")
            .limit(30)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handle(error, OperationType.LIST, "rankingPeriods")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    RankingPeriodDoc(
                        id = d.getString("id") ?: d.id,
                        category = GlobalRankCategory.fromId(d.getString("category")).id,
                        period = d.getString("period") ?: RankingPeriod.DAILY.value,
                        periodKey = d.getString("periodKey") ?: "",
                        startsAtMs = (d.get("startsAtMs") as? Number)?.toLong() ?: 0L,
                        endsAtMs = (d.get("endsAtMs") as? Number)?.toLong() ?: 0L,
                        status = d.getString("status") ?: "active",
                        finalizedAtIso = d.getString("finalizedAtIso") ?: "",
                        updatedAtIso = d.getString("updatedAtIso") ?: ""
                    )
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    fun observeServerRankingEntries(): Flow<List<GlobalRankEntry>> = callbackFlow {
        val reg = firestore.collection("rankingEntries")
            .orderBy("score", Query.Direction.DESCENDING)
            .limit(180)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handle(error, OperationType.LIST, "rankingEntries")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { mapRankEntry(it) }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    fun observeRankingSnapshots(): Flow<List<RankingSnapshot>> = callbackFlow {
        val reg = firestore.collection("rankingSnapshots")
            .orderBy("endsAtMs", Query.Direction.DESCENDING)
            .limit(60)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handle(error, OperationType.LIST, "rankingSnapshots")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { mapSnapshot(it) }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    suspend fun refreshFromBackendIfConfigured(
        category: GlobalRankCategory,
        period: RankingPeriod
    ): Result<Unit> {
        if (!backendBridge.isConfigured) return Result.success(Unit)
        return try {
            val lbRes = backendBridge.getJson(
                "/api/rankings/leaderboard?category=${category.id}&period=${period.value}",
                requireAuth = true
            )
            if (lbRes.isSuccess) {
                val parsed = parseEntriesJson(lbRes.getOrThrow(), category, period)
                if (parsed.isNotEmpty()) {
                    _backendEntries.update { existing ->
                        val others = existing.filterNot { it.category == category.id && it.period == period.value }
                        others + parsed
                    }
                }
            }
            val histRes = backendBridge.getJson(
                "/api/rankings/history?category=${category.id}&period=${period.value}",
                requireAuth = true
            )
            if (histRes.isSuccess) {
                val parsedHist = parseSnapshotsJson(histRes.getOrThrow(), category, period)
                if (parsedHist.isNotEmpty()) {
                    _backendSnapshots.update { existing ->
                        val incomingIds = parsedHist.map { it.id }.toSet()
                        (parsedHist + existing.filterNot { it.id in incomingIds })
                            .sortedByDescending { it.endsAtMs }
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun emitWatchMinuteTelemetry(roomId: String, uid: String) {
        if (roomId.isBlank() || uid.isBlank()) return
        val nowMs = System.currentTimeMillis()
        val key = "$roomId|$uid"
        val prev = lastWatchEmitMs[key] ?: 0L
        if (nowMs - prev < 50_000L) return
        lastWatchEmitMs[key] = nowMs

        _roomTelemetry.update { map ->
            val current = map[roomId] ?: RoomTelemetrySnapshot(roomId = roomId)
            val nextWatch = current.qualifiedWatchMinutes + 1
            map + (roomId to current.copy(
                qualifiedWatchMinutes = nextWatch,
                uniqueQualifiedViewers = maxOf(current.uniqueQualifiedViewers, 1),
                averageWatchMinutesPerViewer = (nextWatch.toDouble() / maxOf(1, current.uniqueQualifiedViewers))
            ))
        }

        if (backendBridge.isConfigured && auth.currentUser != null) {
            runCatching {
                backendBridge.postJson(
                    "/api/rankings/telemetry/watch",
                    JSONObject().apply {
                        put("roomId", roomId)
                        put("uid", uid)
                        put("seconds", 60)
                        put("timestampMs", nowMs)
                    }
                )
            }
        }
    }

    suspend fun emitHeartInteractionTelemetry(
        roomId: String,
        uid: String,
        maxPerMinute: Int = 18
    ) {
        if (roomId.isBlank() || uid.isBlank()) return
        val nowMs = System.currentTimeMillis()
        val key = "$roomId|$uid"
        val (windowStart, count) = heartWindowCounts[key] ?: (nowMs to 0)
        val inSameWindow = (nowMs - windowStart) < 60_000L
        val nextCount = if (inSameWindow) count + 1 else 1
        val nextStart = if (inSameWindow) windowStart else nowMs
        heartWindowCounts[key] = nextStart to nextCount

        val isBurstFlagged = nextCount > maxPerMinute
        _roomTelemetry.update { map ->
            val current = map[roomId] ?: RoomTelemetrySnapshot(roomId = roomId)
            map + (roomId to current.copy(
                genuineInteractions = if (isBurstFlagged) current.genuineInteractions else current.genuineInteractions + 1,
                suspiciousInteractionBursts = if (isBurstFlagged) current.suspiciousInteractionBursts + 1 else current.suspiciousInteractionBursts
            ))
        }

        // Throttle network telemetry calls to at most once every 3s per room/user
        val lastNet = lastHeartEmitMs[key] ?: 0L
        if (nowMs - lastNet < 3_000L) return
        lastHeartEmitMs[key] = nowMs

        if (backendBridge.isConfigured && auth.currentUser != null && !isBurstFlagged) {
            runCatching {
                backendBridge.postJson(
                    "/api/rankings/telemetry/interaction",
                    JSONObject().apply {
                        put("roomId", roomId)
                        put("uid", uid)
                        put("type", "heart")
                        put("timestampMs", nowMs)
                    }
                )
            }
        }
    }

    private fun mapRulesConfig(d: DocumentSnapshot): RankingRulesConfig {
        val roomMap = (d.get("roomRankWeights") as? Map<*, *>)
            ?: (d.get("regionRoomWeights") as? Map<*, *>)
        val popMap = d.get("popularityWeights") as? Map<*, *>
        val discMap = d.get("discoveryWeights") as? Map<*, *>

        val roomW = RoomRankWeights(
            viewerEngagement = (roomMap?.get("viewerEngagement") as? Number)?.toDouble() ?: 0.30,
            retentionWatchTime = (roomMap?.get("retentionWatchTime") as? Number)?.toDouble() ?: 0.25,
            giftActivity = (roomMap?.get("giftActivity") as? Number)?.toDouble() ?: 0.25,
            uniqueViewers = (roomMap?.get("uniqueViewers") as? Number)?.toDouble() ?: 0.15,
            liveConsistency = (roomMap?.get("liveConsistency") as? Number)?.toDouble() ?: 0.05,
            maxSingleSenderShareRatio = (roomMap?.get("maxSingleSenderShareRatio") as? Number)?.toDouble() ?: 0.45,
            spamInteractionCapPerMinute = (roomMap?.get("spamInteractionCapPerMinute") as? Number)?.toInt() ?: 18,
            minQualifiedWatchSeconds = (roomMap?.get("minQualifiedWatchSeconds") as? Number)?.toInt() ?: 60
        )
        val popW = PopularityRankWeights(
            retentionWatchTime = (popMap?.get("retentionWatchTime") as? Number)?.toDouble() ?: 0.35,
            engagementRate = (popMap?.get("engagementRate") as? Number)?.toDouble() ?: 0.25,
            uniqueValidViewers = (popMap?.get("uniqueValidViewers") as? Number)?.toDouble() ?: 0.20,
            trendingMomentum = (popMap?.get("trendingMomentum") as? Number)?.toDouble() ?: 0.10,
            giftActivity = (popMap?.get("giftActivity") as? Number)?.toDouble() ?: 0.10,
            minTrendingScore = (popMap?.get("minTrendingScore") as? Number)?.toInt() ?: 45,
            minMomentumDeltaRatio = (popMap?.get("minMomentumDeltaRatio") as? Number)?.toDouble() ?: 0.12
        )
        val discW = DiscoveryWeights(
            popularityWeight = (discMap?.get("popularityWeight") as? Number)?.toDouble() ?: 0.42,
            retentionWeight = (discMap?.get("retentionWeight") as? Number)?.toDouble() ?: 0.20,
            categoryAffinityWeight = (discMap?.get("categoryAffinityWeight") as? Number)?.toDouble() ?: 0.14,
            followBoost = (discMap?.get("followBoost") as? Number)?.toDouble() ?: 0.12,
            freshnessBoost = (discMap?.get("freshnessBoost") as? Number)?.toDouble() ?: 0.08,
            diversityNewHostBoost = (discMap?.get("diversityNewHostBoost") as? Number)?.toDouble() ?: 0.08,
            fairExposureRotationMinutes = (discMap?.get("fairExposureRotationMinutes") as? Number)?.toInt() ?: 15,
            explorationSlotInterval = (discMap?.get("explorationSlotInterval") as? Number)?.toInt() ?: 4,
            explorationSlotQuota = (discMap?.get("explorationSlotQuota") as? Number)?.toInt() ?: 2
        )
        return RankingRulesConfig(
            id = d.getString("id") ?: d.id,
            timezone = d.getString("timezone") ?: "UTC",
            roomRankWeights = roomW,
            popularityWeights = popW,
            discoveryWeights = discW,
            updatedAtIso = d.getString("updatedAtIso") ?: ""
        )
    }

    private fun mapRankEntry(d: DocumentSnapshot): GlobalRankEntry {
        val cat = GlobalRankCategory.fromId(d.getString("category")).id
        return GlobalRankEntry(
            id = d.getString("id") ?: d.id,
            periodDocId = d.getString("periodDocId") ?: "",
            category = cat,
            period = d.getString("period") ?: RankingPeriod.DAILY.value,
            periodKey = d.getString("periodKey") ?: "",
            roomId = d.getString("roomId") ?: "",
            entryType = d.getString("entryType") ?: if (cat == GlobalRankCategory.RICH.id) "user" else "room",
            uid = d.getString("uid") ?: "",
            username = d.getString("username") ?: "",
            displayName = d.getString("displayName") ?: "",
            avatarUrl = d.getString("avatarUrl") ?: "",
            roomName = d.getString("roomName") ?: "",
            roomThumbnail = d.getString("roomThumbnail") ?: "",
            hostUid = d.getString("hostUid") ?: "",
            hostName = d.getString("hostName") ?: "",
            roomIsActive = d.getBoolean("roomIsActive") ?: true,
            uniqueViewers = (d.get("uniqueViewers") as? Number)?.toInt() ?: 0,
            qualifiedWatchMinutes = (d.get("qualifiedWatchMinutes") as? Number)?.toInt() ?: 0,
            engagementActions = (d.get("engagementScore") as? Number)?.toInt() ?: 0,
            userLevel = (d.get("userLevel") as? Number)?.toInt() ?: 1,
            vipLevel = (d.get("vipLevel") as? Number)?.toInt() ?: 0,
            supporterTier = d.getString("supporterTier") ?: "",
            score = (d.get("score") as? Number)?.toInt() ?: 0,
            diamondsSpent = (d.get("diamondsSpent") as? Number)?.toInt()
                ?: (d.get("giftContributionDiamonds") as? Number)?.toInt() ?: 0,
            giftCount = (d.get("giftCount") as? Number)?.toInt() ?: 0,
            rank = (d.get("rank") as? Number)?.toInt() ?: 0,
            previousRank = (d.get("previousRank") as? Number)?.toInt() ?: 0,
            movement = d.getString("movement") ?: "same",
            rankDelta = (d.get("rankDelta") as? Number)?.toInt() ?: 0,
            isTrending = d.getBoolean("isTrending") ?: false,
            momentumScore = (d.get("momentumScore") as? Number)?.toDouble() ?: 0.0,
            breakdown = RankingScoreBreakdown(
                engagementPoints = (d.get("engagementScore") as? Number)?.toInt() ?: 0,
                giftActivityPoints = (d.get("giftContributionDiamonds") as? Number)?.toInt() ?: 0
            ),
            updatedAtIso = d.getString("updatedAtIso") ?: ""
        )
    }

    private fun mapSnapshot(d: DocumentSnapshot): RankingSnapshot {
        val rawWinners = (d.get("winners") as? List<*>)?.mapNotNull { it as? Map<*, *> }.orEmpty()
        val winners = rawWinners.mapIndexed { idx, m ->
            RankingHistoryWinner(
                rank = (m["rank"] as? Number)?.toInt() ?: (idx + 1),
                entryType = m["entryType"] as? String ?: "room",
                uid = m["uid"] as? String ?: "",
                username = m["username"] as? String ?: "",
                displayName = m["displayName"] as? String ?: "Winner",
                avatarUrl = m["avatarUrl"] as? String ?: "",
                roomId = m["roomId"] as? String ?: "",
                roomName = m["roomName"] as? String ?: "",
                roomThumbnail = m["roomThumbnail"] as? String ?: "",
                hostUid = m["hostUid"] as? String ?: "",
                hostName = m["hostName"] as? String ?: "",
                score = (m["score"] as? Number)?.toInt() ?: 0,
                diamondsSpent = (m["diamondsSpent"] as? Number)?.toInt() ?: 0
            )
        }
        val cat = GlobalRankCategory.fromId(d.getString("category")).id
        val periodVal = d.getString("period") ?: RankingPeriod.DAILY.value
        val periodKey = d.getString("periodKey") ?: ""
        return RankingSnapshot(
            id = d.getString("id") ?: d.id,
            periodDocId = d.getString("periodDocId") ?: "",
            category = cat,
            period = periodVal,
            periodKey = periodKey,
            periodLabel = d.getString("periodLabel") ?: periodKey,
            startsAtMs = (d.get("startsAtMs") as? Number)?.toLong() ?: 0L,
            endsAtMs = (d.get("endsAtMs") as? Number)?.toLong() ?: 0L,
            winners = winners,
            totalParticipants = (d.get("totalParticipants") as? Number)?.toInt() ?: winners.size,
            totalScore = (d.get("totalScore") as? Number)?.toInt() ?: winners.sumOf { it.score },
            finalizedAtIso = d.getString("finalizedAtIso") ?: ""
        )
    }

    private fun parseEntriesJson(
        json: JSONObject,
        category: GlobalRankCategory,
        period: RankingPeriod
    ): List<GlobalRankEntry> {
        val arr = json.optJSONArray("entries") ?: json.optJSONArray("items") ?: return emptyList()
        val window = TimeUtils.computeUtcRankingWindow(period.value)
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    GlobalRankEntry(
                        id = obj.optString("id").ifBlank { "${category.id}_${period.value}_${window.periodKey}_$i" },
                        periodDocId = obj.optString("periodDocId").ifBlank { "${category.id}_${period.value}_${window.periodKey}" },
                        category = GlobalRankCategory.fromId(obj.optString("category", category.id)).id,
                        period = obj.optString("period", period.value),
                        periodKey = obj.optString("periodKey", window.periodKey),
                        roomId = obj.optString("roomId"),
                        entryType = obj.optString("entryType", if (category == GlobalRankCategory.RICH) "user" else "room"),
                        uid = obj.optString("uid"),
                        username = obj.optString("username"),
                        displayName = obj.optString("displayName"),
                        avatarUrl = obj.optString("avatarUrl"),
                        roomName = obj.optString("roomName"),
                        roomThumbnail = obj.optString("roomThumbnail"),
                        hostUid = obj.optString("hostUid"),
                        hostName = obj.optString("hostName"),
                        roomIsActive = obj.optBoolean("roomIsActive", true),
                        uniqueViewers = obj.optInt("uniqueViewers", 0),
                        qualifiedWatchMinutes = obj.optInt("qualifiedWatchMinutes", 0),
                        userLevel = obj.optInt("userLevel", 1),
                        vipLevel = obj.optInt("vipLevel", 0),
                        score = obj.optInt("score", 0),
                        diamondsSpent = obj.optInt("diamondsSpent", 0),
                        giftCount = obj.optInt("giftCount", 0),
                        rank = obj.optInt("rank", i + 1),
                        previousRank = obj.optInt("previousRank", 0),
                        movement = obj.optString("movement", "same"),
                        isTrending = obj.optBoolean("isTrending", false)
                    )
                )
            }
        }
    }

    private fun parseSnapshotsJson(
        json: JSONObject,
        category: GlobalRankCategory,
        period: RankingPeriod
    ): List<RankingSnapshot> {
        val arr = json.optJSONArray("snapshots") ?: json.optJSONArray("items") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val winnersArr = obj.optJSONArray("winners")
                val winners = buildList {
                    if (winnersArr != null) {
                        for (j in 0 until winnersArr.length()) {
                            val w = winnersArr.optJSONObject(j) ?: continue
                            add(
                                RankingHistoryWinner(
                                    rank = w.optInt("rank", j + 1),
                                    entryType = w.optString("entryType", if (category == GlobalRankCategory.RICH) "user" else "room"),
                                    uid = w.optString("uid"),
                                    username = w.optString("username"),
                                    displayName = w.optString("displayName"),
                                    avatarUrl = w.optString("avatarUrl"),
                                    roomId = w.optString("roomId"),
                                    roomName = w.optString("roomName"),
                                    roomThumbnail = w.optString("roomThumbnail"),
                                    hostUid = w.optString("hostUid"),
                                    hostName = w.optString("hostName"),
                                    score = w.optInt("score", 0),
                                    diamondsSpent = w.optInt("diamondsSpent", 0)
                                )
                            )
                        }
                    }
                }
                add(
                    RankingSnapshot(
                        id = obj.optString("id").ifBlank { "${category.id}_${period.value}_hist_$i" },
                        periodDocId = obj.optString("periodDocId"),
                        category = GlobalRankCategory.fromId(obj.optString("category", category.id)).id,
                        period = obj.optString("period", period.value),
                        periodKey = obj.optString("periodKey"),
                        periodLabel = obj.optString("periodLabel", obj.optString("periodKey")),
                        startsAtMs = obj.optLong("startsAtMs", 0L),
                        endsAtMs = obj.optLong("endsAtMs", 0L),
                        winners = winners,
                        totalParticipants = obj.optInt("totalParticipants", winners.size),
                        totalScore = obj.optInt("totalScore", winners.sumOf { it.score }),
                        finalizedAtIso = obj.optString("finalizedAtIso")
                    )
                )
            }
        }
    }
}
