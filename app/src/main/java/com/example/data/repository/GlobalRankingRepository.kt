package com.example.data.repository

import android.content.Context
import com.example.core.FirestoreErrorHandler
import com.example.core.NetworkKind
import com.example.core.OperationType
import com.example.core.TimeUtils
import com.example.core.readNetworkSignalInfo
import com.example.data.model.DiscoveryWeights
import com.example.data.model.GlobalRankCategory
import com.example.data.model.GlobalRankEntry
import com.example.data.model.PopularityRankWeights
import com.example.data.model.RankingAuditLog
import com.example.data.model.RankingBadge
import com.example.data.model.RankingHistoryWinner
import com.example.data.model.RankingPeriod
import com.example.data.model.RankingPeriodDoc
import com.example.data.model.RankingRulesConfig
import com.example.data.model.RankingScoreBreakdown
import com.example.data.model.RankingSnapshot
import com.example.data.model.RankingSyncState
import com.example.data.model.RoomRankWeights
import com.example.data.model.RoomTelemetrySnapshot
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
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
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

class GlobalRankingRepository(
    private val context: Context,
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

    private val _syncState = MutableStateFlow(RankingSyncState())
    val syncState: StateFlow<RankingSyncState> = _syncState.asStateFlow()

    private val lastWatchEmitMs = ConcurrentHashMap<String, Long>()
    private val lastHeartEmitMs = ConcurrentHashMap<String, Long>()
    private val heartWindowCounts = ConcurrentHashMap<String, Pair<Long, Int>>()

    private fun isDeviceOffline(): Boolean =
        runCatching { readNetworkSignalInfo(context).kind == NetworkKind.OFFLINE }.getOrDefault(false)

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
        _syncState.update { it.copy(isLoading = it.lastUpdatedMs == 0L, isOffline = isDeviceOffline()) }
        val reg = firestore.collection("rankingEntries")
            .orderBy("score", Query.Direction.DESCENDING)
            .limit(180)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handle(error, OperationType.LIST, "rankingEntries")
                    _syncState.update {
                        it.copy(
                            isLoading = false,
                            isOffline = isDeviceOffline(),
                            errorMessage = error.localizedMessage ?: "Unable to load live rankings."
                        )
                    }
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { mapRankEntry(it) }.orEmpty()
                val fromCache = snap?.metadata?.isFromCache == true
                _syncState.update {
                    it.copy(
                        isLoading = false,
                        isFromCache = fromCache,
                        isOffline = isDeviceOffline(),
                        errorMessage = null,
                        lastUpdatedMs = System.currentTimeMillis()
                    )
                }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        _syncState.update {
            it.copy(
                isLoading = false,
                isOffline = isDeviceOffline(),
                errorMessage = e.localizedMessage ?: "Unable to sync rankings."
            )
        }
        emit(emptyList())
    }

    fun observeScopedRankingEntries(
        category: GlobalRankCategory,
        period: RankingPeriod,
        periodKey: String
    ): Flow<List<GlobalRankEntry>> = callbackFlow {
        _syncState.update { it.copy(isLoading = it.lastUpdatedMs == 0L, isOffline = isDeviceOffline()) }
        val reg = firestore.collection("rankingEntries")
            .whereEqualTo("category", category.id)
            .whereEqualTo("period", period.value)
            .whereEqualTo("periodKey", periodKey)
            .orderBy("score", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handle(error, OperationType.LIST, "rankingEntries/${category.id}")
                    _syncState.update {
                        it.copy(
                            isLoading = false,
                            isOffline = isDeviceOffline(),
                            errorMessage = error.localizedMessage ?: "Unable to load ${category.label}."
                        )
                    }
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { mapRankEntry(it) }.orEmpty()
                val fromCache = snap?.metadata?.isFromCache == true
                _syncState.update {
                    it.copy(
                        isLoading = false,
                        isFromCache = fromCache,
                        isOffline = isDeviceOffline(),
                        errorMessage = null,
                        lastUpdatedMs = System.currentTimeMillis()
                    )
                }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        _syncState.update {
            it.copy(
                isLoading = false,
                isOffline = isDeviceOffline(),
                errorMessage = e.localizedMessage ?: "Unable to load scoped rankings."
            )
        }
        emit(emptyList())
    }

    fun observeRankingSnapshots(): Flow<List<RankingSnapshot>> = callbackFlow {
        val reg = firestore.collection("rankingSnapshots")
            .orderBy("endsAtMs", Query.Direction.DESCENDING)
            .limit(60)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snap, error ->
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

    fun observeUserRankingBadges(uid: String): Flow<List<RankingBadge>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }
        val reg = firestore.collection("rankingBadges")
            .whereEqualTo("uid", uid)
            .orderBy("expiresAtMs", Query.Direction.DESCENDING)
            .limit(20)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handle(error, OperationType.LIST, "rankingBadges/$uid")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    RankingBadge(
                        id = d.getString("id") ?: d.id,
                        uid = d.getString("uid") ?: uid,
                        badgeKey = d.getString("badgeKey") ?: "",
                        label = d.getString("label") ?: "",
                        category = GlobalRankCategory.fromId(d.getString("category")).id,
                        period = d.getString("period") ?: RankingPeriod.DAILY.value,
                        periodKey = d.getString("periodKey") ?: "",
                        rank = (d.get("rank") as? Number)?.toInt() ?: 1,
                        isPermanent = d.getBoolean("isPermanent") ?: false,
                        expiresAtMs = (d.get("expiresAtMs") as? Number)?.toLong() ?: 0L,
                        awardedAtIso = d.getString("awardedAtIso") ?: ""
                    )
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    fun observeRankingAuditLogs(isAdmin: Boolean): Flow<List<RankingAuditLog>> = callbackFlow {
        if (!isAdmin) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }
        val reg = firestore.collection("rankingAuditLogs")
            .orderBy("createdAtIso", Query.Direction.DESCENDING)
            .limit(40)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handle(error, OperationType.LIST, "rankingAuditLogs")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    RankingAuditLog(
                        id = d.getString("id") ?: d.id,
                        action = d.getString("action") ?: "",
                        category = GlobalRankCategory.fromId(d.getString("category")).id,
                        period = d.getString("period") ?: RankingPeriod.DAILY.value,
                        periodKey = d.getString("periodKey") ?: "",
                        targetId = d.getString("targetId") ?: "",
                        txId = d.getString("txId") ?: "",
                        deltaScore = (d.get("deltaScore") as? Number)?.toInt() ?: 0,
                        reason = d.getString("reason") ?: "",
                        actorUid = d.getString("actorUid") ?: "",
                        actorName = d.getString("actorName") ?: "",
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

    suspend fun refreshFromBackendIfConfigured(
        category: GlobalRankCategory,
        period: RankingPeriod
    ): Result<Unit> {
        val offline = isDeviceOffline()
        _syncState.update { it.copy(isOffline = offline) }
        if (!backendBridge.isConfigured) {
            return Result.success(Unit)
        }
        if (offline) {
            _syncState.update {
                it.copy(
                    isRefreshing = false,
                    isOffline = true,
                    isFromCache = true
                )
            }
            return Result.success(Unit)
        }
        _syncState.update { it.copy(isRefreshing = true, errorMessage = null) }
        return try {
            val lbRes = backendBridge.getJson(
                "/api/rankings/leaderboard?category=${category.id}&period=${period.value}",
                requireAuth = true
            )
            if (lbRes.isSuccess) {
                val parsed = parseEntriesJson(lbRes.getOrThrow(), category, period)
                _backendEntries.update { existing ->
                    val others = existing.filterNot { it.category == category.id && it.period == period.value }
                    others + parsed
                }
            }
            val histRes = backendBridge.getJson(
                "/api/rankings/history?category=${category.id}&period=${period.value}",
                requireAuth = true
            )
            if (histRes.isSuccess) {
                val parsedHist = parseSnapshotsJson(histRes.getOrThrow(), category, period)
                _backendSnapshots.update { existing ->
                    val others = existing.filterNot {
                        it.category == category.id && it.period == period.value
                    }
                    val incomingIds = parsedHist.map { it.id }.toSet()
                    (parsedHist + others.filterNot { it.id in incomingIds })
                        .sortedByDescending { it.endsAtMs }
                }
            }
            val rawErr = lbRes.exceptionOrNull() ?: histRes.exceptionOrNull()
            val isNotImplementedEndpoint =
                (rawErr as? BackendBridgeException)?.failure?.category == BackendFailureCategory.NOT_FOUND_404 ||
                    rawErr?.message?.contains("HTTP 404") == true
            val err = if (isNotImplementedEndpoint) null else rawErr
            _syncState.update {
                it.copy(
                    isRefreshing = false,
                    isFromCache = false,
                    isOffline = isDeviceOffline(),
                    errorMessage = err?.localizedMessage,
                    lastUpdatedMs = if (err == null) System.currentTimeMillis() else it.lastUpdatedMs
                )
            }
            if (err != null) Result.failure(err) else Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _syncState.update {
                it.copy(
                    isRefreshing = false,
                    isOffline = isDeviceOffline(),
                    errorMessage = e.localizedMessage ?: "Failed to refresh rankings."
                )
            }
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

        if (backendBridge.isConfigured && auth.currentUser != null && !isDeviceOffline()) {
            val minuteBucket = nowMs / 60_000L
            try {
                // Best-effort optional telemetry (backend may return 404 when unimplemented).
                backendBridge.postJson(
                    "/api/rankings/telemetry/watch",
                    JSONObject().apply {
                        put("eventId", "watch_${roomId}_${uid}_$minuteBucket")
                        put("roomId", roomId)
                        put("uid", uid)
                        put("seconds", 60)
                        put("timestampMs", nowMs)
                    }
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Keep ranking display, loading, and navigation resilient if telemetry fails.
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

        if (backendBridge.isConfigured && auth.currentUser != null && !isBurstFlagged && !isDeviceOffline()) {
            val bucket3s = nowMs / 3_000L
            try {
                // Best-effort optional telemetry (backend may return 404 when unimplemented).
                backendBridge.postJson(
                    "/api/rankings/telemetry/interaction",
                    JSONObject().apply {
                        put("eventId", "heart_${roomId}_${uid}_$bucket3s")
                        put("roomId", roomId)
                        put("uid", uid)
                        put("type", "heart")
                        put("timestampMs", nowMs)
                    }
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Keep ranking display, loading, and navigation resilient if telemetry fails.
            }
        }
    }

    private fun mapRulesConfig(d: DocumentSnapshot): RankingRulesConfig {
        val roomMap = d.get("roomRankWeights") as? Map<*, *>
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
        val breakdownMap = d.get("breakdown") as? Map<*, *>
        val engPts = (breakdownMap?.get("engagementPoints") as? Number)?.toInt()
            ?: (d.get("engagementPoints") as? Number)?.toInt()
            ?: (d.get("engagementScore") as? Number)?.toInt()
            ?: 0
        val retPts = (breakdownMap?.get("retentionWatchPoints") as? Number)?.toInt()
            ?: (d.get("retentionWatchPoints") as? Number)?.toInt()
            ?: 0
        val giftPts = (breakdownMap?.get("giftActivityPoints") as? Number)?.toInt()
            ?: (d.get("giftActivityPoints") as? Number)?.toInt()
            ?: (d.get("giftContributionDiamonds") as? Number)?.toInt()
            ?: 0
        val viewPts = (breakdownMap?.get("uniqueViewersPoints") as? Number)?.toInt()
            ?: (d.get("uniqueViewersPoints") as? Number)?.toInt()
            ?: 0
        val consPts = (breakdownMap?.get("consistencyOrMomentumPoints") as? Number)?.toInt()
            ?: (d.get("consistencyOrMomentumPoints") as? Number)?.toInt()
            ?: 0
        val damping = (breakdownMap?.get("antiCheatDampingFactor") as? Number)?.toDouble()
            ?: (d.get("antiCheatDampingFactor") as? Number)?.toDouble()
            ?: 1.0
        val diversity = (breakdownMap?.get("viewerDiversityScore") as? Number)?.toDouble()
            ?: (d.get("viewerDiversityScore") as? Number)?.toDouble()
            ?: 1.0
        val roomQuality = (breakdownMap?.get("roomQualityScore") as? Number)?.toDouble()
            ?: (d.get("roomQualityScore") as? Number)?.toDouble()
            ?: 0.0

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
            engagementActions = (d.get("engagementActions") as? Number)?.toInt()
                ?: (d.get("engagementScore") as? Number)?.toInt() ?: 0,
            userLevel = (d.get("userLevel") as? Number)?.toInt() ?: 1,
            vipLevel = (d.get("vipLevel") as? Number)?.toInt() ?: 0,
            supporterTier = d.getString("supporterTier") ?: "",
            score = (d.get("score") as? Number)?.toInt() ?: 0,
            beansEarned = (d.get("beansEarned") as? Number)?.toInt() ?: 0,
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
                engagementPoints = engPts,
                retentionWatchPoints = retPts,
                giftActivityPoints = giftPts,
                uniqueViewersPoints = viewPts,
                consistencyOrMomentumPoints = consPts,
                antiCheatDampingFactor = damping,
                viewerDiversityScore = diversity,
                roomQualityScore = roomQuality
            ),
            updatedAtIso = d.getString("updatedAtIso") ?: ""
        )
    }

    private fun mapHistoryWinners(raw: Any?): List<RankingHistoryWinner> {
        val list = (raw as? List<*>)?.mapNotNull { it as? Map<*, *> }.orEmpty()
        return list.mapIndexed { idx, m ->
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
                beansEarned = (m["beansEarned"] as? Number)?.toInt() ?: 0,
                diamondsSpent = (m["diamondsSpent"] as? Number)?.toInt() ?: 0
            )
        }
    }

    private fun mapSnapshot(d: DocumentSnapshot): RankingSnapshot {
        val winners = mapHistoryWinners(d.get("winners"))
        val allEntries = mapHistoryWinners(d.get("allEntries")).ifEmpty { winners }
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
            allEntries = allEntries,
            totalParticipants = (d.get("totalParticipants") as? Number)?.toInt()
                ?: maxOf(winners.size, allEntries.size),
            totalScore = (d.get("totalScore") as? Number)?.toInt()
                ?: allEntries.sumOf { it.score },
            finalizedAtIso = d.getString("finalizedAtIso") ?: ""
        )
    }

    private fun JSONObject.optNonBlankString(key: String, fallback: String = ""): String {
        if (!has(key) || isNull(key)) return fallback
        val value = optString(key, "").trim()
        return if (value.isEmpty() || value == "null") fallback else value
    }

    internal fun parseEntriesJson(
        json: JSONObject,
        category: GlobalRankCategory,
        period: RankingPeriod
    ): List<GlobalRankEntry> {
        if (json.has("ok") && !json.optBoolean("ok", true)) return emptyList()
        val arr = json.optJSONArray("entries")
            ?: json.optJSONArray("items")
            ?: json.optJSONArray("leaderboard")
            ?: return emptyList()
        val window = TimeUtils.computeUtcRankingWindow(period.value)
        val topLevelPeriodKey = json.optNonBlankString("periodKey", window.periodKey)
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val bd = obj.optJSONObject("breakdown")
                val entryPeriodKey = obj.optNonBlankString("periodKey", topLevelPeriodKey)
                val entryCategory = GlobalRankCategory.fromId(obj.optNonBlankString("category", category.id)).id
                val entryPeriod = obj.optNonBlankString("period", period.value)
                add(
                    GlobalRankEntry(
                        id = obj.optNonBlankString("id").ifBlank { "${entryCategory}_${entryPeriod}_${entryPeriodKey}_$i" },
                        periodDocId = obj.optNonBlankString("periodDocId").ifBlank { "${entryCategory}_${entryPeriod}_$entryPeriodKey" },
                        category = entryCategory,
                        period = entryPeriod,
                        periodKey = entryPeriodKey,
                        roomId = obj.optNonBlankString("roomId"),
                        entryType = obj.optNonBlankString("entryType", if (category == GlobalRankCategory.RICH) "user" else "room"),
                        uid = obj.optNonBlankString("uid"),
                        username = obj.optNonBlankString("username"),
                        displayName = obj.optNonBlankString("displayName"),
                        avatarUrl = obj.optNonBlankString("avatarUrl"),
                        roomName = obj.optNonBlankString("roomName"),
                        roomThumbnail = obj.optNonBlankString("roomThumbnail"),
                        hostUid = obj.optNonBlankString("hostUid"),
                        hostName = obj.optNonBlankString("hostName"),
                        roomIsActive = obj.optBoolean("roomIsActive", true),
                        uniqueViewers = obj.optInt("uniqueViewers", 0),
                        qualifiedWatchMinutes = obj.optInt("qualifiedWatchMinutes", 0),
                        engagementActions = obj.optInt("engagementActions", obj.optInt("engagementScore", 0)),
                        userLevel = obj.optInt("userLevel", 1),
                        vipLevel = obj.optInt("vipLevel", 0),
                        supporterTier = obj.optNonBlankString("supporterTier"),
                        score = obj.optInt("score", 0),
                        beansEarned = obj.optInt("beansEarned", 0),
                        diamondsSpent = obj.optInt("diamondsSpent", 0),
                        giftCount = obj.optInt("giftCount", 0),
                        rank = obj.optInt("rank", i + 1),
                        previousRank = obj.optInt("previousRank", 0),
                        movement = obj.optNonBlankString("movement", "same"),
                        rankDelta = obj.optInt("rankDelta", 0),
                        isTrending = obj.optBoolean("isTrending", false),
                        momentumScore = obj.optDouble("momentumScore", 0.0),
                        breakdown = RankingScoreBreakdown(
                            engagementPoints = bd?.optInt("engagementPoints", 0) ?: obj.optInt("engagementScore", 0),
                            retentionWatchPoints = bd?.optInt("retentionWatchPoints", 0) ?: 0,
                            giftActivityPoints = bd?.optInt("giftActivityPoints", 0) ?: obj.optInt("giftContributionDiamonds", 0),
                            uniqueViewersPoints = bd?.optInt("uniqueViewersPoints", 0) ?: 0,
                            consistencyOrMomentumPoints = bd?.optInt("consistencyOrMomentumPoints", 0) ?: 0,
                            antiCheatDampingFactor = bd?.optDouble("antiCheatDampingFactor", 1.0) ?: 1.0,
                            viewerDiversityScore = bd?.optDouble("viewerDiversityScore", 1.0) ?: 1.0,
                            roomQualityScore = bd?.optDouble("roomQualityScore", 0.0) ?: 0.0
                        ),
                        updatedAtIso = obj.optNonBlankString("updatedAtIso")
                    )
                )
            }
        }
    }

    private fun parseHistoryWinnersJson(
        arr: JSONArray?,
        defaultEntryType: String
    ): List<RankingHistoryWinner> {
        if (arr == null) return emptyList()
        return buildList {
            for (j in 0 until arr.length()) {
                val w = arr.optJSONObject(j) ?: continue
                add(
                    RankingHistoryWinner(
                        rank = w.optInt("rank", j + 1),
                        entryType = w.optNonBlankString("entryType", defaultEntryType),
                        uid = w.optNonBlankString("uid"),
                        username = w.optNonBlankString("username"),
                        displayName = w.optNonBlankString("displayName"),
                        avatarUrl = w.optNonBlankString("avatarUrl"),
                        roomId = w.optNonBlankString("roomId"),
                        roomName = w.optNonBlankString("roomName"),
                        roomThumbnail = w.optNonBlankString("roomThumbnail"),
                        hostUid = w.optNonBlankString("hostUid"),
                        hostName = w.optNonBlankString("hostName"),
                        score = w.optInt("score", 0),
                        beansEarned = w.optInt("beansEarned", 0),
                        diamondsSpent = w.optInt("diamondsSpent", 0)
                    )
                )
            }
        }
    }

    internal fun parseSnapshotsJson(
        json: JSONObject,
        category: GlobalRankCategory,
        period: RankingPeriod
    ): List<RankingSnapshot> {
        if (json.has("ok") && !json.optBoolean("ok", true)) return emptyList()
        val arr = json.optJSONArray("snapshots") ?: json.optJSONArray("items") ?: return emptyList()
        val defaultEntryType = if (category == GlobalRankCategory.RICH) "user" else "room"
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val explicitWinners = parseHistoryWinnersJson(obj.optJSONArray("winners"), defaultEntryType)
                val allEntries = parseHistoryWinnersJson(
                    obj.optJSONArray("allEntries") ?: obj.optJSONArray("entries"),
                    defaultEntryType
                ).ifEmpty { explicitWinners }
                val winners = explicitWinners.ifEmpty { allEntries.take(3) }
                val snapPeriodKey = obj.optNonBlankString("periodKey")
                val snapCategory = GlobalRankCategory.fromId(obj.optNonBlankString("category", category.id)).id
                val snapPeriod = obj.optNonBlankString("period", period.value)
                add(
                    RankingSnapshot(
                        id = obj.optNonBlankString("id").ifBlank { "${snapCategory}_${snapPeriod}_hist_$i" },
                        periodDocId = obj.optNonBlankString("periodDocId"),
                        category = snapCategory,
                        period = snapPeriod,
                        periodKey = snapPeriodKey,
                        periodLabel = obj.optNonBlankString("periodLabel", snapPeriodKey),
                        startsAtMs = obj.optLong("startsAtMs", 0L),
                        endsAtMs = obj.optLong("endsAtMs", 0L),
                        winners = winners,
                        allEntries = allEntries,
                        totalParticipants = obj.optInt("totalParticipants", maxOf(winners.size, allEntries.size)),
                        totalScore = obj.optInt("totalScore", allEntries.sumOf { it.score }),
                        finalizedAtIso = obj.optNonBlankString("finalizedAtIso")
                    )
                )
            }
        }
    }
}
