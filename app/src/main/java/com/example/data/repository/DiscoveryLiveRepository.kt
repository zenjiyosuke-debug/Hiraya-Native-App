package com.example.data.repository

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.text.HtmlCompat
import com.example.core.FirestoreErrorHandler
import com.example.core.FirestoreRestClient
import com.example.core.FirestoreRestWrite
import com.example.core.MessageDeliveryCoordinator
import com.example.core.NetworkAppState
import com.example.core.OfflineNetworkException
import com.example.core.OnlineActionGuard
import com.example.core.OperationType
import com.example.core.PerformanceMetricTracker
import com.example.core.RealtimeConnectionManager
import com.example.core.SecretsConfig
import com.example.core.StartupDiagnostics
import com.example.core.TimeUtils
import com.example.data.model.LiveRoom
import com.example.data.model.LiveRoomMessage
import com.example.data.model.LiveRoomSeat
import com.example.data.model.LiveRoomSetupConfig
import com.example.data.model.LiveRoomType
import com.example.data.model.LiveRoomViewer
import com.example.data.model.LiveRoomYouTubeState
import com.example.data.model.LiveSeatRequest
import com.example.data.model.PkBattle
import com.example.data.model.RoomDailyTaskDoc
import com.example.data.model.UserAccount
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class YouTubeSearchResult(
    val videoId: String,
    val title: String,
    val channelTitle: String,
    val thumbnailUrl: String
)

private val YOUTUBE_VIDEO_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{11}$")
private val YOUTUBE_URL_ID_PATTERNS = listOf(
    Regex("(?:https?://)?(?:www\\.|m\\.|music\\.)?youtube(?:-nocookie)?\\.com/watch\\?(?:[^#\\s]*&)?v=([a-zA-Z0-9_\\-]{11})(?:[&#?/\\s]|$)"),
    Regex("(?:https?://)?(?:www\\.)?youtu\\.be/([a-zA-Z0-9_\\-]{11})(?:[&#?/\\s]|$)"),
    Regex("(?:https?://)?(?:www\\.|m\\.)?youtube(?:-nocookie)?\\.com/(?:shorts|embed|live|v)/([a-zA-Z0-9_\\-]{11})(?:[&#?/\\s]|$)")
)

/**
 * Extracts a canonical 11-character YouTube video ID from common YouTube URL formats
 * (`watch?v=`, `youtu.be/`, `shorts/`, `embed/`, `live/`, `m.youtube.com`, `youtube-nocookie.com`)
 * or a bare 11-character video ID. Returns `null` for invalid or unsupported input.
 */
fun extractYouTubeVideoId(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    if (YOUTUBE_VIDEO_ID_REGEX.matches(trimmed)) return trimmed
    for (pattern in YOUTUBE_URL_ID_PATTERNS) {
        val match = pattern.find(trimmed)
        val candidate = match?.groupValues?.getOrNull(1)
        if (!candidate.isNullOrBlank() && YOUTUBE_VIDEO_ID_REGEX.matches(candidate)) {
            return candidate
        }
    }
    return null
}

/**
 * Normalizes a YouTube thumbnail URL to prefer lightweight `mqdefault.jpg` (320x180 clean 16:9)
 * for fast decoding and minimal bandwidth in compact 88x52 dp search rows.
 */
fun normalizeYouTubeThumbnailUrl(rawUrl: String?, videoId: String): String {
    val cleanId = videoId.trim()
    val fallback = "https://i.ytimg.com/vi/$cleanId/mqdefault.jpg"
    val candidate = rawUrl?.trim().orEmpty()
    if (candidate.isEmpty()) return fallback
    val normalized = candidate
        .replaceFirst("http://", "https://", ignoreCase = true)
    if (normalized.contains("ytimg.com/vi/", ignoreCase = true)) {
        return when {
            normalized.endsWith("/hqdefault.jpg", ignoreCase = true) ||
                normalized.endsWith("/sddefault.jpg", ignoreCase = true) ||
                normalized.endsWith("/maxresdefault.jpg", ignoreCase = true) ||
                normalized.endsWith("/0.jpg", ignoreCase = true) -> fallback
            else -> normalized
        }
    }
    return normalized
}

class DiscoveryLiveRepository(
    private val context: Context,
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val backendBridge: BackendBridgeClient,
    private val restClient: FirestoreRestClient? = null,
    private val networkStateProvider: () -> NetworkAppState = { NetworkAppState() },
    private val connectionManager: RealtimeConnectionManager? = null
) {
    private fun checkOnlineOrFailure(): OfflineNetworkException? {
        val perm = OnlineActionGuard.evaluateStandardAction(networkStateProvider())
        return if (perm.isAllowed) null
        else OfflineNetworkException(perm.blockedMessageOrNull() ?: OnlineActionGuard.DEFAULT_OFFLINE_MESSAGE)
    }
    private val backgroundScope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO +
            StartupDiagnostics.coroutineExceptionHandler("DiscoveryLiveRepository", context)
    )
    private val inFlightRoomFetches = ConcurrentHashMap<String, Deferred<Result<LiveRoom?>>>()
    private val androidCertSha1: String? by lazy {
        runCatching {
            val pm = context.packageManager
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo
                if (signingInfo == null) emptyArray()
                else if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners
                else signingInfo.signingCertificateHistory
            } else {
                @Suppress("DEPRECATION")
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                @Suppress("DEPRECATION")
                info.signatures ?: emptyArray()
            }
            val sig = signatures.firstOrNull() ?: return@runCatching null
            val digest = MessageDigest.getInstance("SHA-1").digest(sig.toByteArray())
            digest.joinToString("") { "%02X".format(it) }
        }.getOrNull()
    }
    fun observeActiveLiveRooms(): Flow<List<LiveRoom>> = callbackFlow {
        var lastValidRooms: List<LiveRoom>? = null
        val reg = firestore.collection("liveRooms")
            .whereEqualTo("isActive", true)
            .limit(80)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handle(error, OperationType.LIST, "liveRooms")
                    if (lastValidRooms == null) {
                        trySend(emptyList())
                    }
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { mapLiveRoom(it) }
                    ?.sortedWith(compareByDescending<LiveRoom> { it.heatScore }.thenByDescending { it.diamondScore })
                    .orEmpty()
                if (snap?.metadata?.isFromCache == true && list.isEmpty() && lastValidRooms != null) {
                    return@addSnapshotListener
                }
                lastValidRooms = list
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    private val youtubeSearchCache = ConcurrentHashMap<String, Pair<Long, List<YouTubeSearchResult>>>()
    private val inFlightYoutubeSearches = ConcurrentHashMap<String, Deferred<Result<List<YouTubeSearchResult>>>>()
    @Volatile
    private var youtubeBackendCooldownUntilMs: Long = 0L
    private val seatsCacheByRoom = ConcurrentHashMap<String, List<LiveRoomSeat>>()
    private val seatsCacheUpdatedAtMs = ConcurrentHashMap<String, Long>()
    private val seatsPrefetchInFlight = ConcurrentHashMap.newKeySet<String>()

    fun getCachedSeats(roomId: String): List<LiveRoomSeat>? {
        if (roomId.isBlank()) return null
        return seatsCacheByRoom[roomId]
    }

    fun clearRoomSeatsCache(roomId: String) {
        if (roomId.isBlank()) return
        seatsCacheByRoom.remove(roomId)
        seatsCacheUpdatedAtMs.remove(roomId)
    }

    private fun mapSeatDocument(d: DocumentSnapshot, fallbackRoomId: String): LiveRoomSeat {
        return LiveRoomSeat(
            id = d.id,
            roomId = d.getString("roomId") ?: fallbackRoomId,
            seatIndex = (d.get("seatIndex") as? Number)?.toInt() ?: 0,
            uid = d.getString("uid") ?: "",
            username = d.getString("username") ?: "",
            displayName = d.getString("displayName") ?: "Guest",
            avatarUrl = d.getString("avatarUrl") ?: "",
            bigoId = d.getString("bigoId") ?: "",
            familyRole = d.getString("familyRole") ?: "Member",
            isCameraOn = d.getBoolean("isCameraOn") ?: false,
            isMicOn = d.getBoolean("isMicOn") ?: true,
            networkStatus = d.getString("networkStatus") ?: "stable",
            joinedAt = d.getTimestamp("joinedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = d.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    fun prefetchSeatsForRooms(
        roomIds: Collection<String>,
        forceRefresh: Boolean = false
    ) {
        if (auth.currentUser == null) return
        val nowMs = System.currentTimeMillis()
        val targets = roomIds.asSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .filter { roomId ->
                val lastAt = seatsCacheUpdatedAtMs[roomId] ?: 0L
                forceRefresh || !seatsCacheByRoom.containsKey(roomId) || (nowMs - lastAt) >= SEAT_PREFETCH_TTL_MS
            }
            .take(6)
            .toList()
        if (targets.isEmpty()) return

        targets.forEach { roomId ->
            if (!seatsPrefetchInFlight.add(roomId)) return@forEach
            backgroundScope.launch {
                try {
                    if (auth.currentUser == null) return@launch
                    val seatsCol = firestore.collection("liveRooms").document(roomId).collection("seats")
                    if (!seatsCacheByRoom.containsKey(roomId)) {
                        val cacheSnap = runCatching {
                            withTimeoutOrNull(600L) {
                                seatsCol.get(Source.CACHE).await()
                            }
                        }.getOrNull()
                        if (cacheSnap != null && !cacheSnap.isEmpty) {
                            val cachedList = cacheSnap.documents
                                .map { mapSeatDocument(it, roomId) }
                                .sortedBy { it.seatIndex }
                            seatsCacheByRoom.putIfAbsent(roomId, cachedList)
                        }
                    }
                    val serverSnap = withTimeoutOrNull(3_000L) {
                        seatsCol.get().await()
                    }
                    if (serverSnap != null) {
                        val list = serverSnap.documents
                            .map { mapSeatDocument(it, roomId) }
                            .sortedBy { it.seatIndex }
                        seatsCacheByRoom[roomId] = list
                        seatsCacheUpdatedAtMs[roomId] = System.currentTimeMillis()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.d("HirayaLiveRepo", "Seat prefetch skipped for $roomId: ${e.localizedMessage}")
                } finally {
                    seatsPrefetchInFlight.remove(roomId)
                }
            }
        }
    }

    suspend fun fetchRoomOnceResult(roomId: String): Result<LiveRoom?> {
        if (roomId.isBlank()) return Result.success(null)
        while (true) {
            val existing = inFlightRoomFetches[roomId]
            if (existing != null && existing.isActive) {
                try {
                    return existing.await()
                } catch (e: CancellationException) {
                    if (!currentCoroutineContext().isActive) throw e
                    inFlightRoomFetches.remove(roomId, existing)
                    continue
                }
            }
            var retryForeignCancel = false
            val outcome: Result<LiveRoom?>? = coroutineScope {
                val created = async { executeFetchRoomOnceResult(roomId) }
                val raced = inFlightRoomFetches.putIfAbsent(roomId, created)
                if (raced != null && raced.isActive) {
                    created.cancel()
                    try {
                        raced.await()
                    } catch (e: CancellationException) {
                        if (!currentCoroutineContext().isActive) throw e
                        inFlightRoomFetches.remove(roomId, raced)
                        retryForeignCancel = true
                        null
                    }
                } else {
                    if (raced != null) {
                        inFlightRoomFetches[roomId] = created
                    }
                    try {
                        created.await()
                    } catch (e: CancellationException) {
                        created.cancel(e)
                        throw e
                    } finally {
                        inFlightRoomFetches.remove(roomId, created)
                    }
                }
            }
            if (!retryForeignCancel && outcome != null) {
                return outcome
            }
        }
    }

    private suspend fun executeFetchRoomOnceResult(roomId: String): Result<LiveRoom?> {
        val rest = restClient
        if (rest == null) {
            val serverSnap = try {
                withTimeoutOrNull(3_000L) {
                    firestore.collection("liveRooms").document(roomId).get(Source.SERVER).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            return if (serverSnap != null) {
                if (serverSnap.exists()) Result.success(mapLiveRoom(serverSnap)) else Result.success(null)
            } else {
                Result.failure(
                    FirebaseFirestoreException(
                        "Timed out fetching liveRooms/$roomId",
                        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                    )
                )
            }
        }

        // Race Firestore gRPC against Firestore REST so fast networks never stall on cold gRPC handshake
        return coroutineScope {
            val grpcDeferred = async {
                try {
                    val snap = withTimeoutOrNull(2_500L) {
                        firestore.collection("liveRooms").document(roomId).get(Source.SERVER).await()
                    }
                    if (snap != null) {
                        Result.success(if (snap.exists()) mapLiveRoom(snap) else null)
                    } else {
                        null
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            }
            val restDeferred = async {
                kotlinx.coroutines.delay(180L)
                rest.getDocument("liveRooms/$roomId").map { doc ->
                    doc?.let { mapLiveRoomFromMap(roomId, it) }
                }
            }

            val winner = select<Result<LiveRoom?>?> {
                grpcDeferred.onAwait { res -> res }
                restDeferred.onAwait { res -> if (res.isSuccess) res else null }
            }
            if (winner != null) {
                grpcDeferred.cancel()
                restDeferred.cancel()
                return@coroutineScope winner
            }
            val grpcRes = grpcDeferred.await()
            if (grpcRes != null) {
                restDeferred.cancel()
                return@coroutineScope grpcRes
            }
            val restRes = restDeferred.await()
            if (restRes.isSuccess) {
                return@coroutineScope restRes
            }
            Result.failure(
                restRes.exceptionOrNull() ?: FirebaseFirestoreException(
                    "Timed out fetching liveRooms/$roomId",
                    FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                )
            )
        }
    }

    fun observeRoom(roomId: String): Flow<LiveRoom?> = callbackFlow {
        if (roomId.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        var lastEmittedRoom: LiveRoom? = null
        var confirmedFromServer = false
        val initialFetchJob = launch {
            val res = fetchRoomOnceResult(roomId)
            if (res.isSuccess) {
                confirmedFromServer = true
                val room = res.getOrNull()
                lastEmittedRoom = room
                trySend(room)
            }
        }
        val reg = firestore.collection("liveRooms").document(roomId)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    val isTransient = error.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                        error.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                    if (isTransient) {
                        launch {
                            val res = fetchRoomOnceResult(roomId)
                            if (res.isSuccess) {
                                confirmedFromServer = true
                                val room = res.getOrNull()
                                lastEmittedRoom = room
                                trySend(room)
                            }
                        }
                    } else {
                        lastEmittedRoom = null
                        trySend(null)
                    }
                    return@addSnapshotListener
                }
                if (snap == null || !snap.exists()) {
                    if (snap?.metadata?.isFromCache == true) {
                        launch {
                            val res = fetchRoomOnceResult(roomId)
                            if (res.isSuccess) {
                                confirmedFromServer = true
                                val room = res.getOrNull()
                                lastEmittedRoom = room
                                trySend(room)
                            } else if (!confirmedFromServer && lastEmittedRoom == null) {
                                // Still unresolved while cache is empty; keep loading rather than declaring ended
                            }
                        }
                        return@addSnapshotListener
                    }
                    confirmedFromServer = true
                    lastEmittedRoom = null
                    trySend(null)
                    return@addSnapshotListener
                }
                if (!snap.metadata.isFromCache) {
                    confirmedFromServer = true
                }
                val mapped = mapLiveRoom(snap)
                lastEmittedRoom = mapped
                trySend(mapped)
            }
        awaitClose {
            initialFetchJob.cancel()
            reg.remove()
        }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(null)
    }

    private fun sanitizeRuleImage(raw: String, maxLen: Int): String {
        val trimmed = raw.trim().take(maxLen)
        return when {
            trimmed.isEmpty() -> ""
            trimmed.startsWith("https://") -> trimmed
            trimmed.startsWith("data:image/") && trimmed.length >= 22 -> trimmed
            else -> ""
        }
    }

    suspend fun createLiveRoom(
        account: UserAccount,
        title: String,
        roomType: LiveRoomType,
        maxSeats: Int,
        accessMode: String,
        category: String,
        coverUrl: String,
        setupConfig: LiveRoomSetupConfig,
        knownFollowerUids: List<String> = emptyList()
    ): Result<LiveRoom> {
        checkOnlineOrFailure()?.let { return Result.failure(it) }
        val firebaseUser = auth.currentUser
        if (firebaseUser == null) {
            Log.e(DIAG_TAG, "[createLiveRoom] Aborted: FirebaseAuth.currentUser is null (accountUid=${account.uid})")
            return Result.failure(IllegalStateException("Sign in with Google before starting a live room."))
        }
        val uid = firebaseUser.uid
        if (account.uid.isNotBlank() && account.uid != uid) {
            Log.e(
                DIAG_TAG,
                "[createLiveRoom] Aborted: account.uid (${account.uid}) != FirebaseAuth.currentUser.uid ($uid)"
            )
            return Result.failure(IllegalStateException("Active account session mismatch. Please sign in again."))
        }

        val createStartedNs = System.nanoTime()
        val tokenStartedNs = System.nanoTime()
        val tokenPresent = runCatching {
            withTimeoutOrNull(2_500L) { firebaseUser.getIdToken(false).await() }?.token?.isNotBlank() == true
        }.getOrDefault(false) || runCatching {
            withTimeoutOrNull(2_500L) { firebaseUser.getIdToken(true).await() }?.token?.isNotBlank() == true
        }.getOrDefault(false)
        val tokenElapsedMs = ((System.nanoTime() - tokenStartedNs) / 1_000_000L).coerceAtLeast(0L)
        PerformanceMetricTracker.record(
            category = "GO_LIVE",
            name = "auth_token",
            durationMs = tokenElapsedMs,
            detail = "ok=$tokenPresent",
            context = context
        )
        if (!tokenPresent) {
            Log.e(DIAG_TAG, "[createLiveRoom] Aborted: Firebase ID token unavailable for uid=$uid")
            return Result.failure(IllegalStateException("Your Google sign-in token expired. Please sign in again."))
        }

        val normalizedAccountStatus = account.accountStatus.trim().lowercase().ifBlank { "approved" }
        if (normalizedAccountStatus in setOf("suspended", "rejected")) {
            Log.w(DIAG_TAG, "[createLiveRoom] Blocked locally: uid=$uid accountStatus=$normalizedAccountStatus")
            return Result.failure(IllegalStateException("Your account status ($normalizedAccountStatus) does not permit going live."))
        }
        if (account.isMuted) {
            Log.w(DIAG_TAG, "[createLiveRoom] Blocked locally: uid=$uid isMuted=true")
            return Result.failure(IllegalStateException("Your account is currently muted from starting a live room."))
        }

        val cleanTitle = title.trim().ifBlank { "${account.displayName.ifBlank { "Creator" }}'s Live" }.take(100)
        if (cleanTitle.length < 2) {
            return Result.failure(IllegalArgumentException("Room title must be at least 2 characters."))
        }
        val roomId = "room_${uid.take(8)}_${System.currentTimeMillis()}"
        val effectiveSeats = maxSeats.coerceIn(0, 12)
        val cleanHostName = account.displayName.trim()
            .ifBlank { account.username.trim().ifBlank { "Creator" } }
            .take(60)
        val cleanHostAvatar = sanitizeRuleImage(account.profilePicture, 65536)
        val cleanCoverUrl = sanitizeRuleImage(coverUrl, 131072)
        val normalizedAccessMode = if (accessMode == "private") "private" else "public"
        val cleanCategory = category.trim().ifBlank { "Chat" }.take(64)
        val cleanHostBigoId = account.bigoId.trim().take(64)

        val projectId = firestore.app.options.projectId.orEmpty()
        val databaseId = runCatching {
            context.getString(com.example.R.string.firestore_database_id)
        }.getOrDefault("(default)")

        var lastWritePath = "gRPC"
        val grpcAckTimeoutMs = if (networkStateProvider().isFastAndStable) 1_600L else 2_400L

        suspend fun writeRoom(configMap: Map<String, Any>) {
            val ts = FieldValue.serverTimestamp()
            val payload = buildMap<String, Any> {
                put("id", roomId)
                put("title", cleanTitle)
                put("roomType", roomType.value)
                put("hostUid", uid)
                put("hostName", cleanHostName)
                put("hostAvatar", cleanHostAvatar)
                put("hostBigoId", cleanHostBigoId)
                put("maxSeats", effectiveSeats)
                put("lockedSeats", emptyList<Int>())
                put("accessMode", normalizedAccessMode)
                put("isRestricted", false)
                put("isActive", true)
                put("coverUrl", cleanCoverUrl)
                put("category", cleanCategory)
                put("setupConfig", configMap)
                put("diamondScore", 0)
                put("heat_score", 0)
                put("heartCount", 0)
                put("peakViewers", 1)
                put("adminIds", emptyList<String>())
                put("hostNetworkStatus", "stable")
                put("createdAt", ts)
                put("updatedAt", ts)
            }
            Log.i(
                DIAG_TAG,
                "[createLiveRoom] CREATE liveRooms/$roomId | projectId=$projectId | databaseId=$databaseId | authUid=$uid | emailVerified=${firebaseUser.isEmailVerified} | status=$normalizedAccountStatus | isMuted=${account.isMuted} | roomType=${roomType.value} | maxSeats=$effectiveSeats | accessMode=$normalizedAccessMode | setupKeys=${configMap.keys.sorted()} | payloadKeys=${payload.keys.sorted()}"
            )
            lastWritePath = "gRPC"
            val writeTask = firestore.collection("liveRooms").document(roomId).set(payload)
            val acked = try {
                withTimeoutOrNull(grpcAckTimeoutMs) {
                    writeTask.await()
                    true
                } ?: false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val fs = FirestoreErrorHandler.unwrapFirestoreException(e)
                Log.w(
                    DIAG_TAG,
                    "[createLiveRoom] gRPC write failed for liveRooms/$roomId: code=${fs?.code?.name ?: e.javaClass.simpleName}, msg=${e.message}"
                )
                val isTransient = fs?.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.UNAVAILABLE ||
                    fs?.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                if (!isTransient) throw e
                false
            }
            if (!acked) {
                lastWritePath = "REST"
                Log.w(DIAG_TAG, "[createLiveRoom] liveRooms/$roomId gRPC write did not ACK in ${grpcAckTimeoutMs}ms — committing via Firestore REST API (databaseId=$databaseId).")
                backgroundScope.launch {
                    runCatching { firestore.enableNetwork().await() }
                }
                val rest = restClient
                if (rest != null) {
                    val restRes = rest.commit(
                        listOf(
                            FirestoreRestWrite(
                                documentPath = "liveRooms/$roomId",
                                fields = payload,
                                serverTimestampFields = listOf("createdAt", "updatedAt"),
                                requireExists = false
                            )
                        )
                    )
                    if (restRes.isFailure) {
                        val restErr = restRes.exceptionOrNull()
                        val fsRest = restErr?.let { FirestoreErrorHandler.unwrapFirestoreException(it) }
                        val maybeAlreadyCreated = fsRest?.code == FirebaseFirestoreException.Code.ALREADY_EXISTS ||
                            fsRest?.code == FirebaseFirestoreException.Code.FAILED_PRECONDITION
                        if (maybeAlreadyCreated) {
                            val existing = fetchRoomOnceResult(roomId).getOrNull()
                            if (existing != null && existing.hostUid == uid && existing.isActive) {
                                Log.i(DIAG_TAG, "[createLiveRoom] liveRooms/$roomId confirmed created via concurrent gRPC write.")
                            } else {
                                throw (restErr ?: IllegalStateException("Unable to publish live room to server."))
                            }
                        } else {
                            throw (restErr ?: IllegalStateException("Unable to publish live room to server."))
                        }
                    }
                } else {
                    throw com.google.firebase.firestore.FirebaseFirestoreException(
                        "Timed out creating liveRooms/$roomId over gRPC.",
                        com.google.firebase.firestore.FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                    )
                }
            }
        }

        return try {
            val fullConfig = setupConfig.toMap()
            val coreConfig = setupConfig.toCoreMap()
            var effectiveConfig = setupConfig
            try {
                writeRoom(fullConfig)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val fs = FirestoreErrorHandler.unwrapFirestoreException(e)
                val isPermissionDenied = fs?.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                    e.message?.contains("PERMISSION_DENIED", ignoreCase = true) == true
                if (isPermissionDenied && fullConfig.size > coreConfig.size) {
                    Log.w(DIAG_TAG, "[createLiveRoom] liveRooms/$roomId denied with extended setupConfig; retrying with core setupConfig.")
                    writeRoom(coreConfig)
                    effectiveConfig = setupConfig.copy(
                        announcement = "",
                        hashtags = emptyList(),
                        selectedGame = ""
                    )
                } else {
                    throw e
                }
            }
            Log.i(DIAG_TAG, "[createLiveRoom] SUCCESS liveRooms/$roomId created via $lastWritePath (hostUid=$uid)")
            backgroundScope.launch {
                notifyFollowersLiveStarted(
                    hostUid = uid,
                    hostName = cleanHostName,
                    roomId = roomId,
                    roomTitle = cleanTitle,
                    knownFollowerUids = knownFollowerUids
                )
            }
            val createElapsedMs = ((System.nanoTime() - createStartedNs) / 1_000_000L).coerceAtLeast(0L)
            PerformanceMetricTracker.record(
                category = "GO_LIVE",
                name = "room_create",
                durationMs = createElapsedMs,
                detail = "path=$lastWritePath ok=true",
                context = context
            )
            val nowTs = Timestamp.now()
            Result.success(
                LiveRoom(
                    id = roomId,
                    title = cleanTitle,
                    roomType = roomType.value,
                    hostUid = uid,
                    hostName = cleanHostName,
                    hostAvatar = cleanHostAvatar,
                    hostBigoId = cleanHostBigoId,
                    maxSeats = effectiveSeats,
                    lockedSeats = emptyList(),
                    accessMode = normalizedAccessMode,
                    isRestricted = false,
                    isActive = true,
                    coverUrl = cleanCoverUrl,
                    category = cleanCategory,
                    setupConfig = effectiveConfig,
                    diamondScore = 0,
                    heatScore = 0,
                    heartCount = 0,
                    peakViewers = 1,
                    adminIds = emptyList(),
                    hostNetworkStatus = "stable",
                    createdAt = nowTs,
                    updatedAt = nowTs
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val fs = FirestoreErrorHandler.unwrapFirestoreException(e)
            val userDocDiag = runCatching {
                val snap = withTimeoutOrNull(2_000L) {
                    firestore.collection("users").document(uid).get().await()
                }
                if (snap != null) {
                    "exists=${snap.exists()},status=${snap.getString("accountStatus") ?: "<missing>"},muted=${snap.getBoolean("isMuted")},role=${snap.getString("familyRole") ?: "<missing>"}"
                } else {
                    "lookupTimedOut"
                }
            }.getOrElse { "lookupError=${it.javaClass.simpleName}" }
            Log.e(
                DIAG_TAG,
                "[createLiveRoom] FAILED CREATE liveRooms/$roomId | code=${fs?.code?.name ?: e.javaClass.simpleName} | transport=$lastWritePath | projectId=$projectId | databaseId=$databaseId | authUid=$uid | userDoc=($userDocDiag)"
            )
            Result.failure(
                IllegalStateException(
                    FirestoreErrorHandler.handle(
                        error = e,
                        operation = OperationType.CREATE,
                        path = "liveRooms/$roomId",
                        extraContext = mapOf(
                            "projectId" to projectId,
                            "databaseId" to databaseId,
                            "transport" to lastWritePath,
                            "roomType" to roomType.value,
                            "maxSeats" to effectiveSeats,
                            "accessMode" to normalizedAccessMode,
                            "userDoc" to userDocDiag
                        )
                    ),
                    e
                )
            )
        }
    }

    private suspend fun notifyFollowersLiveStarted(
        hostUid: String,
        hostName: String,
        roomId: String,
        roomTitle: String,
        knownFollowerUids: List<String> = emptyList()
    ) {
        runCatching {
            val queriedFollowers = withTimeoutOrNull(4_000L) {
                runCatching {
                    firestore.collection("follows")
                        .whereEqualTo("targetUid", hostUid)
                        .limit(200)
                        .get()
                        .await()
                        .documents
                        .mapNotNull { it.getString("followerUid") }
                }.getOrNull()
            }.orEmpty()
            val followerUids = (queriedFollowers + knownFollowerUids)
                .filter { it.isNotBlank() && it != hostUid }
                .distinct()
            if (followerUids.isEmpty()) return

            val ts = FieldValue.serverTimestamp()
            val cleanHost = hostName.take(60)
            val alertTitle = "$cleanHost is LIVE now!".take(140)
            val alertBody = roomTitle.take(400)
            followerUids.chunked(400).forEach { chunk ->
                val batch = firestore.batch()
                val restWrites = mutableListOf<FirestoreRestWrite>()
                chunk.forEach { recipientUid ->
                    val notifRef = firestore.collection("notifications").document()
                    val payload = mapOf(
                        "recipientUid" to recipientUid,
                        "senderUid" to hostUid,
                        "type" to "live_start",
                        "title" to alertTitle,
                        "body" to alertBody,
                        "linkSection" to "live",
                        "linkTargetId" to roomId,
                        "read" to false,
                        "createdAt" to ts
                    )
                    batch.set(notifRef, payload)
                    restWrites.add(
                        FirestoreRestWrite(
                            documentPath = "notifications/${notifRef.id}",
                            fields = payload,
                            serverTimestampFields = listOf("createdAt"),
                            requireExists = false
                        )
                    )
                }
                val acked = withTimeoutOrNull(4_000L) {
                    runCatching {
                        batch.commit().await()
                        true
                    }.getOrDefault(false)
                } == true
                if (!acked) {
                    restClient?.commit(restWrites)
                }
            }
        }
    }

    suspend fun endLiveRoom(roomId: String): Result<Unit> {
        return try {
            val acked = try {
                withTimeoutOrNull(4_000L) {
                    firestore.collection("liveRooms").document(roomId).update(
                        mapOf(
                            "isActive" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    true
                } ?: false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val fs = FirestoreErrorHandler.unwrapFirestoreException(e)
                val isTransient = fs?.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.UNAVAILABLE ||
                    fs?.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                if (!isTransient) throw e
                false
            }
            if (!acked && restClient != null) {
                val restRes = restClient.commit(
                    listOf(
                        FirestoreRestWrite(
                            documentPath = "liveRooms/$roomId",
                            fields = mapOf("isActive" to false),
                            serverTimestampFields = listOf("updatedAt"),
                            requireExists = true,
                            updateMaskFields = listOf("isActive", "updatedAt")
                        )
                    )
                )
                if (restRes.isFailure) {
                    return Result.failure(restRes.exceptionOrNull() ?: IllegalStateException("Failed to end room."))
                }
            }
            backgroundScope.launch {
                runCatching {
                    val seatsSnap = firestore.collection("liveRooms").document(roomId)
                        .collection("seats").get().await()
                    if (!seatsSnap.isEmpty) {
                        val batch = firestore.batch()
                        seatsSnap.documents.forEach { batch.delete(it.reference) }
                        batch.commit().await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.UPDATE, "liveRooms/$roomId"), e))
        }
    }

    suspend fun toggleSeatLock(room: LiveRoom, seatIndex: Int): Result<Unit> = try {
        val next = room.lockedSeats.toMutableList()
        if (seatIndex in next) next.remove(seatIndex) else next.add(seatIndex)
        firestore.collection("liveRooms").document(room.id).update(
            mapOf(
                "lockedSeats" to next.sorted(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.UPDATE, "liveRooms/${room.id}"), e))
    }

    suspend fun updateRoomSeatCount(room: LiveRoom, guestSeatsCount: Int): Result<Unit> = try {
        val clamped = guestSeatsCount.coerceIn(3, 11)
        val trimmedLocked = room.lockedSeats.filter { it < clamped }.sorted()
        firestore.collection("liveRooms").document(room.id).update(
            mapOf(
                "maxSeats" to clamped,
                "lockedSeats" to trimmedLocked,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.UPDATE, "liveRooms/${room.id}"), e))
    }

    suspend fun updateRoomSeatJoinMode(room: LiveRoom, seatJoinMode: String): Result<Unit> = try {
        val normalized = if (seatJoinMode == "invitation") "invitation" else "open"
        val updatedConfig = (room.setupConfig ?: LiveRoomSetupConfig()).copy(seatJoinMode = normalized).toMap()
        firestore.collection("liveRooms").document(room.id).update(
            mapOf(
                "setupConfig" to updatedConfig,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.UPDATE, "liveRooms/${room.id}"), e))
    }

    suspend fun updateRoomSetupConfig(room: LiveRoom, setupConfig: LiveRoomSetupConfig): Result<Unit> {
        val normalized = setupConfig.copy(
            themeId = setupConfig.themeId.trim().ifBlank { "hiraya_royal" },
            backgroundId = setupConfig.backgroundId.trim().ifBlank { "home_bg" },
            micDecorId = setupConfig.micDecorId.takeIf { it in setOf("plus", "sofa", "heart", "crown") } ?: "plus",
            voiceWaveId = setupConfig.voiceWaveId.trim().ifBlank { "violet_pulse" }
        )
        suspend fun write(cfgMap: Map<String, Any>) {
            firestore.collection("liveRooms").document(room.id).update(
                mapOf(
                    "setupConfig" to cfgMap,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        return try {
            val fullMap = normalized.toMap()
            val coreMap = normalized.toCoreMap()
            try {
                write(fullMap)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val fs = FirestoreErrorHandler.unwrapFirestoreException(e)
                val isPermissionDenied = fs?.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                    e.message?.contains("PERMISSION_DENIED", ignoreCase = true) == true
                if (isPermissionDenied && fullMap.size > coreMap.size) {
                    write(coreMap)
                } else {
                    throw e
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.UPDATE, "liveRooms/${room.id}"), e))
        }
    }

    suspend fun fetchSeatsOnceResult(roomId: String): Result<List<LiveRoomSeat>> {
        if (roomId.isBlank()) return Result.success(emptyList())
        if (auth.currentUser == null) {
            return Result.success(seatsCacheByRoom[roomId].orEmpty())
        }
        return try {
            val snap = withTimeoutOrNull(3_000L) {
                firestore.collection("liveRooms").document(roomId).collection("seats").get().await()
            }
            if (snap != null) {
                val list = snap.documents
                    .map { mapSeatDocument(it, roomId) }
                    .sortedBy { it.seatIndex }
                seatsCacheByRoom[roomId] = list
                seatsCacheUpdatedAtMs[roomId] = System.currentTimeMillis()
                Result.success(list)
            } else {
                Result.success(seatsCacheByRoom[roomId].orEmpty())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val cached = seatsCacheByRoom[roomId]
            if (cached != null) Result.success(cached) else Result.failure(e)
        }
    }

    fun observeSeats(roomId: String): Flow<List<LiveRoomSeat>> = callbackFlow {
        if (roomId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        var lastValidSeats: List<LiveRoomSeat>? = seatsCacheByRoom[roomId]
        if (lastValidSeats != null) {
            trySend(lastValidSeats)
        }
        val seatsCol = firestore.collection("liveRooms").document(roomId).collection("seats")
        val cacheWarmJob = if (lastValidSeats == null) {
            launch {
                val cachedSnap = runCatching {
                    withTimeoutOrNull(600L) { seatsCol.get(Source.CACHE).await() }
                }.getOrNull()
                if (cachedSnap != null && !cachedSnap.isEmpty && lastValidSeats == null) {
                    val cachedList = cachedSnap.documents
                        .map { mapSeatDocument(it, roomId) }
                        .sortedBy { it.seatIndex }
                    lastValidSeats = cachedList
                    seatsCacheByRoom.putIfAbsent(roomId, cachedList)
                    trySend(cachedList)
                }
            }
        } else {
            null
        }
        val reg = seatsCol.addSnapshotListener { snap, error ->
            if (error != null) {
                FirestoreErrorHandler.handle(error, OperationType.LIST, "liveRooms/$roomId/seats")
                if (lastValidSeats == null) {
                    trySend(emptyList())
                }
                return@addSnapshotListener
            }
            val list = snap?.documents
                ?.map { mapSeatDocument(it, roomId) }
                ?.sortedBy { it.seatIndex }
                .orEmpty()
            if (snap?.metadata?.isFromCache == true && list.isEmpty() && lastValidSeats != null) {
                return@addSnapshotListener
            }
            cacheWarmJob?.cancel()
            lastValidSeats = list
            seatsCacheByRoom[roomId] = list
            seatsCacheUpdatedAtMs[roomId] = System.currentTimeMillis()
            trySend(list)
        }
        awaitClose {
            cacheWarmJob?.cancel()
            reg.remove()
        }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(seatsCacheByRoom[roomId].orEmpty())
    }

    suspend fun joinSeat(
        room: LiveRoom,
        seatIndex: Int,
        account: UserAccount,
        isCameraOn: Boolean,
        isMicOn: Boolean
    ): Result<Unit> {
        checkOnlineOrFailure()?.let { return Result.failure(it) }
        if (account.uid == room.hostUid) {
            return Result.failure(IllegalArgumentException("Host already holds the main stage."))
        }
        return try {
            val ts = FieldValue.serverTimestamp()
            firestore.collection("liveRooms").document(room.id)
                .collection("seats").document(seatIndex.toString())
                .set(
                    mapOf(
                        "roomId" to room.id,
                        "seatIndex" to seatIndex,
                        "uid" to account.uid,
                        "username" to account.username.take(32),
                        "displayName" to account.displayName.take(60),
                        "avatarUrl" to account.profilePicture.take(65536),
                        "bigoId" to account.bigoId.take(64),
                        "familyRole" to account.familyRole.take(32),
                        "isCameraOn" to isCameraOn,
                        "isMicOn" to isMicOn,
                        "networkStatus" to "stable",
                        "joinedAt" to ts,
                        "updatedAt" to ts
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.CREATE, "liveRooms/${room.id}/seats/$seatIndex"), e))
        }
    }

    suspend fun moveSeat(
        room: LiveRoom,
        fromSeatIndex: Int,
        toSeatIndex: Int,
        account: UserAccount,
        isCameraOn: Boolean,
        isMicOn: Boolean
    ): Result<Unit> {
        checkOnlineOrFailure()?.let { return Result.failure(it) }
        if (account.uid == room.hostUid) {
            return Result.failure(IllegalArgumentException("Host already holds the main stage."))
        }
        if (fromSeatIndex == toSeatIndex) return Result.success(Unit)
        return try {
            val ts = FieldValue.serverTimestamp()
            val seatsCol = firestore.collection("liveRooms").document(room.id).collection("seats")
            val payload = buildMap<String, Any> {
                put("roomId", room.id)
                put("seatIndex", toSeatIndex)
                put("uid", account.uid)
                put("username", account.username.take(32))
                put("displayName", account.displayName.take(60))
                put("avatarUrl", account.profilePicture.take(65536))
                put("bigoId", account.bigoId.take(64))
                put("familyRole", account.familyRole.take(32))
                put("isCameraOn", isCameraOn)
                put("isMicOn", isMicOn)
                put("networkStatus", "stable")
                if (room.isInvitationMode) {
                    put("movedFromSeatIndex", fromSeatIndex)
                }
                put("joinedAt", ts)
                put("updatedAt", ts)
            }
            val batch = firestore.batch()
            batch.delete(seatsCol.document(fromSeatIndex.toString()))
            batch.set(seatsCol.document(toSeatIndex.toString()), payload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    FirestoreErrorHandler.handle(e, OperationType.WRITE, "liveRooms/${room.id}/seats/$toSeatIndex"),
                    e
                )
            )
        }
    }

    suspend fun toggleSeatMedia(
        roomId: String,
        seatIndex: Int,
        isCameraOn: Boolean,
        isMicOn: Boolean
    ): Result<Unit> = try {
        firestore.collection("liveRooms").document(roomId)
            .collection("seats").document(seatIndex.toString())
            .update(
                mapOf(
                    "isCameraOn" to isCameraOn,
                    "isMicOn" to isMicOn,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.UPDATE, "liveRooms/$roomId/seats/$seatIndex"), e))
    }

    suspend fun leaveSeat(roomId: String, seatIndex: Int): Result<Unit> = try {
        firestore.collection("liveRooms").document(roomId)
            .collection("seats").document(seatIndex.toString())
            .delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.DELETE, "liveRooms/$roomId/seats/$seatIndex"), e))
    }

    suspend fun removeUserFromAllSeatsInRoom(roomId: String, uid: String): Result<Unit> {
        if (roomId.isBlank() || uid.isBlank()) return Result.success(Unit)
        return try {
            val snap = firestore.collection("liveRooms").document(roomId)
                .collection("seats")
                .whereEqualTo("uid", uid)
                .get()
                .await()
            if (!snap.isEmpty) {
                val batch = firestore.batch()
                snap.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    FirestoreErrorHandler.handle(e, OperationType.DELETE, "liveRooms/$roomId/seats"),
                    e
                )
            )
        }
    }

    fun observeViewers(roomId: String): Flow<List<LiveRoomViewer>> = callbackFlow {
        if (roomId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = firestore.collection("liveRooms").document(roomId).collection("viewers")
            .limit(80)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    LiveRoomViewer(
                        uid = d.getString("uid") ?: d.id,
                        roomId = d.getString("roomId") ?: roomId,
                        username = d.getString("username") ?: "",
                        displayName = d.getString("displayName") ?: "Viewer",
                        avatarUrl = d.getString("avatarUrl") ?: "",
                        bigoId = d.getString("bigoId") ?: "",
                        familyRole = d.getString("familyRole") ?: "Member",
                        familyName = d.getString("familyName") ?: "",
                        userLevel = (d.get("userLevel") as? Number)?.toInt() ?: 1,
                        vipLevel = (d.get("vipLevel") as? Number)?.toInt() ?: 0,
                        isVerifiedBadge = d.getBoolean("isVerifiedBadge") ?: false,
                        joinedAt = d.getTimestamp("joinedAt"),
                        lastSeenAt = d.getTimestamp("lastSeenAt")
                    )
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    suspend fun joinViewer(roomId: String, account: UserAccount) {
        val uid = auth.currentUser?.uid ?: return
        runCatching {
            val ts = FieldValue.serverTimestamp()
            val ref = firestore.collection("liveRooms").document(roomId).collection("viewers").document(uid)
            val updated = runCatching {
                ref.update(
                    mapOf(
                        "displayName" to account.displayName.take(60),
                        "avatarUrl" to account.profilePicture.take(65536),
                        "userLevel" to account.userLevel.coerceIn(1, 999),
                        "vipLevel" to account.vipLevel.coerceIn(0, 99),
                        "lastSeenAt" to ts
                    )
                ).await()
                true
            }.getOrDefault(false)
            if (!updated) {
                val payload = mapOf(
                    "uid" to uid,
                    "roomId" to roomId,
                    "username" to account.username.take(32),
                    "displayName" to account.displayName.take(60),
                    "avatarUrl" to account.profilePicture.take(65536),
                    "bigoId" to account.bigoId.take(64),
                    "familyRole" to account.familyRole.take(32),
                    "familyName" to account.familyName.take(40),
                    "userLevel" to account.userLevel.coerceIn(1, 999),
                    "vipLevel" to account.vipLevel.coerceIn(0, 99),
                    "isVerifiedBadge" to account.isVerifiedBadge,
                    "joinedAt" to ts,
                    "lastSeenAt" to ts
                )
                ref.set(payload).await()
            }
        }
    }

    suspend fun leaveViewer(roomId: String, uid: String) {
        if (roomId.isBlank() || uid.isBlank()) return
        runCatching {
            firestore.collection("liveRooms").document(roomId)
                .collection("viewers").document(uid)
                .delete().await()
        }
    }

    suspend fun heartbeatViewer(roomId: String, uid: String) {
        if (roomId.isBlank() || uid.isBlank()) return
        runCatching {
            firestore.collection("liveRooms").document(roomId)
                .collection("viewers").document(uid)
                .update("lastSeenAt", FieldValue.serverTimestamp())
                .await()
        }
    }

    fun observeRoomMessages(roomId: String): Flow<List<LiveRoomMessage>> = callbackFlow {
        if (roomId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = firestore.collection("liveRooms").document(roomId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limitToLast(120)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    LiveRoomMessage(
                        id = d.id,
                        roomId = d.getString("roomId") ?: roomId,
                        senderUid = d.getString("senderUid") ?: "",
                        senderName = d.getString("senderName") ?: "Viewer",
                        senderAvatar = d.getString("senderAvatar") ?: "",
                        senderRole = d.getString("senderRole") ?: "Member",
                        text = d.getString("text") ?: "",
                        type = d.getString("type") ?: "chat",
                        giftId = d.getString("giftId") ?: "",
                        giftIcon = d.getString("giftIcon") ?: "",
                        createdAt = d.getTimestamp("createdAt")
                    )
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    suspend fun sendRoomMessage(
        roomId: String,
        account: UserAccount,
        text: String,
        type: String = "chat",
        giftId: String = "",
        giftIcon: String = "",
        clientMessageId: String? = null
    ): Result<Unit> {
        checkOnlineOrFailure()?.let { return Result.failure(it) }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val cleanText = text.trim().take(400)
        if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Message cannot be empty."))
        return try {
            val payload = buildMap<String, Any> {
                put("roomId", roomId)
                put("senderUid", uid)
                put("senderName", account.displayName.take(60))
                put("senderAvatar", account.profilePicture.take(65536))
                put("senderRole", account.familyRole.take(32))
                put("text", cleanText)
                put("type", if (type in setOf("chat", "gift", "system")) type else "chat")
                if (giftId.isNotBlank()) put("giftId", giftId)
                if (giftIcon.isNotBlank()) put("giftIcon", giftIcon)
                put("createdAt", FieldValue.serverTimestamp())
            }
            val col = firestore.collection("liveRooms").document(roomId).collection("messages")
            if (!clientMessageId.isNullOrBlank()) {
                col.document(MessageDeliveryCoordinator.sanitizeId(clientMessageId)).set(payload).await()
            } else {
                col.add(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.CREATE, "liveRooms/$roomId/messages"), e))
        }
    }

    fun observeSeatRequests(roomId: String): Flow<List<LiveSeatRequest>> = callbackFlow {
        if (roomId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = firestore.collection("liveRooms").document(roomId).collection("seatRequests")
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    LiveSeatRequest(
                        uid = d.getString("uid") ?: d.id,
                        roomId = d.getString("roomId") ?: roomId,
                        username = d.getString("username") ?: "",
                        displayName = d.getString("displayName") ?: "Viewer",
                        avatarUrl = d.getString("avatarUrl") ?: "",
                        requestMode = d.getString("requestMode") ?: "voice",
                        status = d.getString("status") ?: "pending",
                        createdAt = d.getTimestamp("createdAt")
                    )
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    suspend fun requestSeat(roomId: String, account: UserAccount, mode: String = "voice"): Result<Unit> {
        checkOnlineOrFailure()?.let { return Result.failure(it) }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        return try {
            firestore.collection("liveRooms").document(roomId)
                .collection("seatRequests").document(uid)
                .set(
                    mapOf(
                        "uid" to uid,
                        "roomId" to roomId,
                        "username" to account.username.take(32),
                        "displayName" to account.displayName.take(60),
                        "avatarUrl" to account.profilePicture.take(65536),
                        "requestMode" to if (mode == "video") "video" else "voice",
                        "status" to "pending",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.CREATE, "liveRooms/$roomId/seatRequests/$uid"), e))
        }
    }

    suspend fun approveSeatRequest(
        room: LiveRoom,
        request: LiveSeatRequest,
        seatIndex: Int,
        withCamera: Boolean
    ): Result<Unit> {
        if (request.uid == room.hostUid) {
            return Result.failure(IllegalArgumentException("Host already holds the main stage."))
        }
        return try {
            val memberDoc = runCatching {
                firestore.collection("memberDirectory").document(request.uid).get().await()
            }.getOrNull()
            val safeUsername = (request.username.ifBlank { memberDoc?.getString("username").orEmpty() }
                .ifBlank { "guest_${request.uid.take(6)}" })
                .let { if (it.length < 2) it.padEnd(2, 'x') else it.take(32) }
            val safeDisplayName = request.displayName
                .ifBlank { memberDoc?.getString("displayName").orEmpty() }
                .ifBlank { "Guest" }
                .take(60)
            val safeAvatar = request.avatarUrl
                .ifBlank { memberDoc?.getString("profilePicture").orEmpty() }
                .take(65536)
            val safeBigoId = (memberDoc?.getString("bigoId") ?: "").take(64)
            val safeFamilyRole = (memberDoc?.getString("familyRole") ?: "Member")
                .let { if (it.length < 2) "Member" else it.take(32) }

            val ts = FieldValue.serverTimestamp()
            val batch = firestore.batch()
            val seatRef = firestore.collection("liveRooms").document(room.id)
                .collection("seats").document(seatIndex.toString())
            val reqRef = firestore.collection("liveRooms").document(room.id)
                .collection("seatRequests").document(request.uid)

            batch.set(
                seatRef,
                mapOf(
                    "roomId" to room.id,
                    "seatIndex" to seatIndex,
                    "uid" to request.uid,
                    "username" to safeUsername,
                    "displayName" to safeDisplayName,
                    "avatarUrl" to safeAvatar,
                    "bigoId" to safeBigoId,
                    "familyRole" to safeFamilyRole,
                    "isCameraOn" to withCamera,
                    "isMicOn" to true,
                    "networkStatus" to "stable",
                    "joinedAt" to ts,
                    "updatedAt" to ts
                )
            )
            batch.delete(reqRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    FirestoreErrorHandler.handle(e, OperationType.WRITE, "liveRooms/${room.id}/seats/$seatIndex"),
                    e
                )
            )
        }
    }

    suspend fun removeSeatRequest(roomId: String, reqUid: String) {
        runCatching {
            firestore.collection("liveRooms").document(roomId)
                .collection("seatRequests").document(reqUid)
                .delete().await()
        }
    }

    fun observeRoomDailyTask(roomId: String): Flow<RoomDailyTaskDoc?> = callbackFlow {
        val dateKey = TimeUtils.getManilaDateKey()
        if (roomId.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val reg = firestore.collection("liveRooms").document(roomId)
            .collection("daily_tasks").document(dateKey)
            .addSnapshotListener { snap, _ ->
                if (snap == null || !snap.exists()) {
                    trySend(RoomDailyTaskDoc(dateKey = dateKey, roomId = roomId))
                    return@addSnapshotListener
                }
                trySend(
                    RoomDailyTaskDoc(
                        dateKey = snap.getString("dateKey") ?: dateKey,
                        roomId = snap.getString("roomId") ?: roomId,
                        hostUid = snap.getString("hostUid") ?: "",
                        beansReceived = (snap.get("beans_received") as? Number)?.toInt() ?: 0,
                        uniqueGiversCount = (snap.get("unique_givers_count") as? Number)?.toInt() ?: 0,
                        uniqueGuestsCount = (snap.get("unique_guests_count") as? Number)?.toInt() ?: 0,
                        heartCount = (snap.get("heart_count") as? Number)?.toInt() ?: 0,
                        hostRewardClaimed = snap.getBoolean("hostRewardClaimed") ?: false,
                        participantClaimsCount = (snap.get("participantClaimsCount") as? Number)?.toInt() ?: 0
                    )
                )
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(null)
    }

    fun observePkBattles(): Flow<List<PkBattle>> = callbackFlow {
        val reg = firestore.collection("pkBattles").limit(50)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    PkBattle(
                        id = d.getString("id") ?: d.id,
                        challengerRoomId = d.getString("challengerRoomId") ?: "",
                        challengerUid = d.getString("challengerUid") ?: "",
                        challengerName = d.getString("challengerName") ?: "",
                        challengerAvatar = d.getString("challengerAvatar") ?: "",
                        challengerScore = (d.get("challengerScore") as? Number)?.toInt() ?: 0,
                        opponentRoomId = d.getString("opponentRoomId") ?: "",
                        opponentUid = d.getString("opponentUid") ?: "",
                        opponentName = d.getString("opponentName") ?: "",
                        opponentAvatar = d.getString("opponentAvatar") ?: "",
                        opponentScore = (d.get("opponentScore") as? Number)?.toInt() ?: 0,
                        status = d.getString("status") ?: "pending",
                        durationSec = (d.get("durationSec") as? Number)?.toInt() ?: 180,
                        startedAtMs = (d.get("startedAtMs") as? Number)?.toLong() ?: 0L,
                        endsAtMs = (d.get("endsAtMs") as? Number)?.toLong() ?: 0L,
                        winnerUid = d.getString("winnerUid") ?: "",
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

    suspend fun createPkChallenge(
        challenger: UserAccount,
        challengerRoomId: String,
        opponentRoom: LiveRoom,
        durationSec: Int = 180
    ): Result<String> {
        checkOnlineOrFailure()?.let { return Result.failure(it) }
        val battleId = "pk_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}"
        return try {
            firestore.collection("pkBattles").document(battleId).set(
                mapOf(
                    "id" to battleId,
                    "challengerRoomId" to challengerRoomId,
                    "challengerUid" to challenger.uid,
                    "challengerName" to challenger.displayName.take(60),
                    "challengerAvatar" to challenger.profilePicture.take(65536),
                    "challengerScore" to 0,
                    "opponentRoomId" to opponentRoom.id,
                    "opponentUid" to opponentRoom.hostUid,
                    "opponentName" to opponentRoom.hostName.take(60),
                    "opponentAvatar" to opponentRoom.hostAvatar.take(65536),
                    "opponentScore" to 0,
                    "status" to "pending",
                    "durationSec" to durationSec,
                    "startedAtMs" to 0L,
                    "endsAtMs" to 0L,
                    "winnerUid" to "",
                    "createdAtIso" to TimeUtils.nowIso()
                )
            ).await()
            Result.success(battleId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.CREATE, "pkBattles/$battleId"), e))
        }
    }

    suspend fun respondToPkBattle(battle: PkBattle, accept: Boolean): Result<Unit> = try {
        if (!accept) {
            firestore.collection("pkBattles").document(battle.id)
                .update("status", "declined").await()
        } else {
            val nowMs = System.currentTimeMillis()
            val batch = firestore.batch()
            batch.update(
                firestore.collection("pkBattles").document(battle.id),
                mapOf(
                    "status" to "active",
                    "startedAtMs" to nowMs,
                    "endsAtMs" to (nowMs + battle.durationSec * 1000L)
                )
            )
            if (battle.challengerRoomId.isNotBlank()) {
                batch.update(
                    firestore.collection("liveRooms").document(battle.challengerRoomId),
                    mapOf("pkBattleId" to battle.id, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            if (battle.opponentRoomId.isNotBlank()) {
                batch.update(
                    firestore.collection("liveRooms").document(battle.opponentRoomId),
                    mapOf("pkBattleId" to battle.id, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.UPDATE, "pkBattles/${battle.id}"), e))
    }

    suspend fun endPkBattle(battle: PkBattle): Result<Unit> = try {
        val winner = when {
            battle.challengerScore > battle.opponentScore -> battle.challengerUid
            battle.opponentScore > battle.challengerScore -> battle.opponentUid
            else -> "draw"
        }
        firestore.collection("pkBattles").document(battle.id).update(
            mapOf("status" to "ended", "winnerUid" to winner)
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.UPDATE, "pkBattles/${battle.id}"), e))
    }

    private fun putYouTubeSearchCache(cacheKey: String, results: List<YouTubeSearchResult>) {
        if (results.isEmpty()) return
        val now = System.currentTimeMillis()
        youtubeSearchCache[cacheKey] = now to results
        if (youtubeSearchCache.size > 40) {
            val oldest = youtubeSearchCache.entries.minByOrNull { it.value.first }?.key
            if (oldest != null && oldest != cacheKey) {
                youtubeSearchCache.remove(oldest)
            }
        }
    }

    suspend fun searchYouTubeVideos(
        query: String,
        forceRefresh: Boolean = false
    ): Result<List<YouTubeSearchResult>> {
        val cleanQuery = query.trim()
        if (cleanQuery.length < 2) {
            return Result.failure(IllegalArgumentException("Enter at least 2 characters to search YouTube."))
        }
        val cacheKey = cleanQuery.lowercase(Locale.ROOT)
        val nowMs = System.currentTimeMillis()
        if (!forceRefresh) {
            youtubeSearchCache[cacheKey]?.let { (cachedAt, cachedItems) ->
                if (nowMs - cachedAt < 10 * 60_000L && cachedItems.isNotEmpty()) {
                    connectionManager?.recordYouTubeSearchResult(
                        latencyMs = 0L,
                        succeeded = true,
                        cacheHit = true
                    )
                    PerformanceMetricTracker.record(
                        category = "YOUTUBE",
                        name = "search",
                        durationMs = 0L,
                        detail = "cache=hit count=${cachedItems.size}",
                        context = context,
                        persistToTrace = false
                    )
                    return Result.success(cachedItems)
                }
            }
        }

        while (true) {
            val existing = inFlightYoutubeSearches[cacheKey]
            if (existing != null && existing.isActive && !forceRefresh) {
                try {
                    return existing.await()
                } catch (e: CancellationException) {
                    if (!currentCoroutineContext().isActive) throw e
                    inFlightYoutubeSearches.remove(cacheKey, existing)
                    continue
                }
            }
            var retryForeignCancel = false
            val outcome: Result<List<YouTubeSearchResult>>? = coroutineScope {
                val created = async(Dispatchers.IO) {
                    executeYouTubeSearchNetwork(cleanQuery = cleanQuery, cacheKey = cacheKey)
                }
                val raced = if (forceRefresh) {
                    inFlightYoutubeSearches.put(cacheKey, created)
                    null
                } else {
                    inFlightYoutubeSearches.putIfAbsent(cacheKey, created)
                }
                if (raced != null && raced.isActive) {
                    created.cancel()
                    try {
                        raced.await()
                    } catch (e: CancellationException) {
                        if (!currentCoroutineContext().isActive) throw e
                        inFlightYoutubeSearches.remove(cacheKey, raced)
                        retryForeignCancel = true
                        null
                    }
                } else {
                    if (raced != null) inFlightYoutubeSearches[cacheKey] = created
                    try {
                        created.await()
                    } catch (e: CancellationException) {
                        created.cancel(e)
                        throw e
                    } finally {
                        inFlightYoutubeSearches.remove(cacheKey, created)
                    }
                }
            }
            if (!retryForeignCancel && outcome != null) {
                return outcome
            }
        }
    }

    private suspend fun executeYouTubeSearchNetwork(
        cleanQuery: String,
        cacheKey: String
    ): Result<List<YouTubeSearchResult>> {
        val startedNs = System.nanoTime()
        connectionManager?.markYouTubeSearching()
        val encoded = URLEncoder.encode(cleanQuery, "UTF-8")

        var backendFailureMsg: String? = null
        val apiKey = SecretsConfig.youtubeApiKey
        val hasDirectKey = apiKey.isNotBlank()
        val nowMs = System.currentTimeMillis()
        val skipBackendDueToCooldown = hasDirectKey && nowMs < youtubeBackendCooldownUntilMs

        // 1. Prefer HIRAYA backend /api/youtube/search unless in soft cooldown with a direct key available
        if (backendBridge.isConfigured && !skipBackendDueToCooldown) {
            val backendRes = if (hasDirectKey) {
                withTimeoutOrNull(2_200L) {
                    backendBridge.getJson(
                        path = "/api/youtube/search?q=$encoded",
                        requireAuth = false,
                        readTimeoutMs = 2_500L
                    )
                } ?: Result.failure(IllegalStateException("Backend YouTube search timed out."))
            } else {
                backendBridge.getJson(
                    path = "/api/youtube/search?q=$encoded",
                    requireAuth = false,
                    readTimeoutMs = 9_000L
                )
            }
            if (backendRes.isSuccess) {
                youtubeBackendCooldownUntilMs = 0L
                val json = backendRes.getOrThrow()
                val arr = json.optJSONArray("videos")
                    ?: json.optJSONArray("results")
                    ?: json.optJSONArray("items")
                if (arr != null) {
                    val results = parseYouTubeSearchArray(arr)
                    if (results.isNotEmpty() || !hasDirectKey) {
                        putYouTubeSearchCache(cacheKey, results)
                        val elapsedMs = ((System.nanoTime() - startedNs) / 1_000_000L).coerceAtLeast(0L)
                        connectionManager?.recordYouTubeSearchResult(
                            latencyMs = elapsedMs,
                            succeeded = true,
                            cacheHit = false
                        )
                        PerformanceMetricTracker.record(
                            category = "YOUTUBE",
                            name = "search",
                            durationMs = elapsedMs,
                            detail = "source=backend count=${results.size}",
                            context = context
                        )
                        return Result.success(results)
                    }
                }
            } else {
                backendFailureMsg = backendRes.exceptionOrNull()?.message
                if (hasDirectKey) {
                    youtubeBackendCooldownUntilMs = System.currentTimeMillis() + 45_000L
                } else {
                    val elapsedMs = ((System.nanoTime() - startedNs) / 1_000_000L).coerceAtLeast(0L)
                    val msg = backendFailureMsg ?: "YouTube search failed."
                    connectionManager?.recordYouTubeSearchResult(
                        latencyMs = elapsedMs,
                        succeeded = false,
                        errorReason = msg
                    )
                    PerformanceMetricTracker.record(
                        category = "YOUTUBE",
                        name = "search",
                        durationMs = elapsedMs,
                        detail = "source=backend ok=false",
                        context = context
                    )
                    return Result.failure(IllegalStateException(msg))
                }
            }
        }

        // 2. Fallback to direct YouTube Data API v3 using cancellable OkHttp enqueue
        if (!hasDirectKey) {
            val msg = "YouTube search requires HIRAYA_API_BASE_URL (/api/youtube/search) or YOUTUBE_API_KEY in AI Studio Secrets."
            connectionManager?.recordYouTubeSearchResult(
                latencyMs = ((System.nanoTime() - startedNs) / 1_000_000L).coerceAtLeast(0L),
                succeeded = false,
                errorReason = "missing_config"
            )
            return Result.failure(IllegalStateException(msg))
        }
        return try {
            val url = "https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&maxResults=12&videoEmbeddable=true&fields=items(id/videoId,snippet(title,channelTitle,thumbnails(medium/url,default/url)))&q=$encoded&key=$apiKey"
            val reqBuilder = Request.Builder()
                .url(url)
                .get()
                .header("X-Android-Package", context.packageName)
            androidCertSha1?.let { cert ->
                reqBuilder.header("X-Android-Cert", cert)
            }
            backendBridge.executeCancellable(reqBuilder.build(), readTimeoutMs = 7_500L).use { resp ->
                val raw = resp.body?.string().orEmpty()
                val elapsedMs = ((System.nanoTime() - startedNs) / 1_000_000L).coerceAtLeast(0L)
                val json = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
                if (!resp.isSuccessful) {
                    val rawMsg = json.optJSONObject("error")?.optString("message")
                        ?.ifBlank { null }
                        ?: "YouTube API returned HTTP ${resp.code}"
                    val cleanMsg = rawMsg.replace(Regex("<[^>]*>"), "").trim()
                        .ifBlank { "YouTube API returned HTTP ${resp.code}" }
                    val guidance = if (resp.code == 403 || cleanMsg.contains("Permission denied", ignoreCase = true)) {
                        "YouTube Data API v3: $cleanMsg. Enable 'YouTube Data API v3' in Google Cloud Console for your YOUTUBE_API_KEY (and allow ${context.packageName} if Android-restricted)." +
                            (backendFailureMsg?.let { " Backend fallback also failed: $it" } ?: "")
                    } else {
                        cleanMsg
                    }
                    connectionManager?.recordYouTubeSearchResult(
                        latencyMs = elapsedMs,
                        succeeded = false,
                        errorReason = "http_${resp.code}"
                    )
                    PerformanceMetricTracker.record(
                        category = "YOUTUBE",
                        name = "search",
                        durationMs = elapsedMs,
                        detail = "source=direct status=${resp.code} ok=false",
                        context = context
                    )
                    return Result.failure(IllegalStateException(guidance))
                }
                val arr = json.optJSONArray("items")
                val results = if (arr != null) parseYouTubeSearchArray(arr) else emptyList()
                putYouTubeSearchCache(cacheKey, results)
                connectionManager?.recordYouTubeSearchResult(
                    latencyMs = elapsedMs,
                    succeeded = true,
                    cacheHit = false
                )
                PerformanceMetricTracker.record(
                    category = "YOUTUBE",
                    name = "search",
                    durationMs = elapsedMs,
                    detail = "source=direct count=${results.size}",
                    context = context
                )
                Result.success(results)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val elapsedMs = ((System.nanoTime() - startedNs) / 1_000_000L).coerceAtLeast(0L)
            val errMsg = e.localizedMessage ?: "YouTube search failed."
            connectionManager?.recordYouTubeSearchResult(
                latencyMs = elapsedMs,
                succeeded = false,
                errorReason = e.javaClass.simpleName
            )
            PerformanceMetricTracker.record(
                category = "YOUTUBE",
                name = "search",
                durationMs = elapsedMs,
                detail = "source=direct err=${e.javaClass.simpleName}",
                context = context
            )
            Result.failure(IllegalStateException(errMsg, e))
        }
    }

    private fun decodeHtmlText(raw: String): String {
        if (raw.isBlank() || (!raw.contains('&') && !raw.contains('<'))) return raw
        return runCatching {
            HtmlCompat.fromHtml(raw, HtmlCompat.FROM_HTML_MODE_LEGACY).toString().trim()
        }.getOrDefault(raw)
    }

    private fun parseYouTubeSearchArray(arr: org.json.JSONArray): List<YouTubeSearchResult> {
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val idObj = obj.optJSONObject("id")
                val snippet = obj.optJSONObject("snippet")
                val videoId = idObj?.optString("videoId")?.ifBlank { null }
                    ?: obj.optString("videoId").ifBlank { obj.optString("id") }
                if (!YOUTUBE_VIDEO_ID_REGEX.matches(videoId)) continue
                val rawTitle = snippet?.optString("title")?.ifBlank { null }
                    ?: obj.optString("title").ifBlank { "YouTube Video" }
                val rawChannel = snippet?.optString("channelTitle")?.ifBlank { null }
                    ?: obj.optString("channelTitle").orEmpty()
                val title = decodeHtmlText(rawTitle).ifBlank { "YouTube Video" }
                val channel = decodeHtmlText(rawChannel)
                val rawThumb = snippet?.optJSONObject("thumbnails")?.optJSONObject("medium")?.optString("url")
                    ?.ifBlank { snippet.optJSONObject("thumbnails")?.optJSONObject("default")?.optString("url") }
                    ?: obj.optString("thumbnailUrl").ifBlank { null }
                val thumb = normalizeYouTubeThumbnailUrl(rawThumb, videoId)
                add(
                    YouTubeSearchResult(
                        videoId = videoId,
                        title = title.take(160),
                        channelTitle = channel.take(100),
                        thumbnailUrl = thumb.take(512)
                    )
                )
            }
        }
    }

    suspend fun updateRoomYouTubeVideo(roomId: String, video: LiveRoomYouTubeState?): Result<Unit> {
        checkOnlineOrFailure()?.let { return Result.failure(it) }
        val cleanRoomId = roomId.trim()
        if (cleanRoomId.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid live room ID."))
        }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val ytValue: Map<String, Any>? = if (video != null) {
            val cleanVideoId = video.videoId.replace(Regex("[^a-zA-Z0-9_-]"), "").take(11)
            if (cleanVideoId.length != 11) {
                return Result.failure(IllegalArgumentException("Invalid YouTube video ID."))
            }
            val nowMs = System.currentTimeMillis()
            val cleanTitle = decodeHtmlText(video.title).trim().ifBlank { "YouTube Video" }.take(160)
            val cleanChannel = decodeHtmlText(video.channelTitle).trim().take(100)
            val rawThumb = video.thumbnailUrl.trim()
            val cleanThumb = (
                if (rawThumb.startsWith("https://") || rawThumb.isEmpty()) rawThumb
                else "https://i.ytimg.com/vi/$cleanVideoId/hqdefault.jpg"
            ).take(512)
            mapOf(
                "videoId" to cleanVideoId,
                "title" to cleanTitle,
                "channelTitle" to cleanChannel,
                "thumbnailUrl" to cleanThumb,
                "startedByUid" to uid,
                "isPlaying" to video.isPlaying,
                "startedAtMs" to video.startedAtMs.coerceAtLeast(0L),
                "positionMs" to video.positionMs.coerceIn(0L, 86_400_000L),
                "updatedAtMs" to if (video.updatedAtMs > 0L) video.updatedAtMs else nowMs
            )
        } else {
            null
        }

        val updateFields = mapOf<String, Any?>(
            "youtubeVideo" to ytValue,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val projectId = firestore.app.options.projectId.orEmpty()
        val databaseId = runCatching {
            context.getString(com.example.R.string.firestore_database_id)
        }.getOrDefault("(default)")

        return try {
            val acked = try {
                withTimeoutOrNull(4_000L) {
                    firestore.collection("liveRooms").document(cleanRoomId)
                        .update(updateFields)
                        .await()
                    true
                } ?: false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val fs = FirestoreErrorHandler.unwrapFirestoreException(e)
                val isTransient = fs?.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                    fs?.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                if (!isTransient) throw e
                Log.w(DIAG_TAG, "[updateRoomYouTubeVideo] gRPC transient failure (${fs?.code?.name}) for liveRooms/$cleanRoomId; retrying via REST.")
                false
            }
            if (!acked) {
                val rest = restClient ?: throw FirebaseFirestoreException(
                    "Timed out updating liveRooms/$cleanRoomId over gRPC.",
                    FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                )
                rest.commit(
                    listOf(
                        FirestoreRestWrite(
                            documentPath = "liveRooms/$cleanRoomId",
                            fields = updateFields,
                            updateMaskFields = listOf("youtubeVideo", "updatedAt"),
                            serverTimestampFields = listOf("updatedAt"),
                            requireExists = true
                        )
                    )
                ).getOrThrow()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val fs = FirestoreErrorHandler.unwrapFirestoreException(e)
            Log.e(
                DIAG_TAG,
                "[updateRoomYouTubeVideo] FAILED liveRooms/$cleanRoomId | code=${fs?.code?.name ?: e.javaClass.simpleName} | projectId=$projectId | databaseId=$databaseId | authUid=$uid | hasVideo=${ytValue != null} | msg=${e.message}"
            )
            Result.failure(
                IllegalStateException(
                    FirestoreErrorHandler.handle(
                        error = e,
                        operation = OperationType.UPDATE,
                        path = "liveRooms/$cleanRoomId",
                        extraContext = mapOf(
                            "projectId" to projectId,
                            "databaseId" to databaseId,
                            "authUid" to uid,
                            "hasVideo" to (ytValue != null)
                        )
                    ),
                    e
                )
            )
        }
    }

    suspend fun updateRoomYouTubePlayback(
        roomId: String,
        current: LiveRoomYouTubeState,
        isPlaying: Boolean,
        positionMs: Long
    ): Result<Unit> {
        val updated = current.copy(
            isPlaying = isPlaying,
            positionMs = positionMs.coerceIn(0L, 86_400_000L),
            updatedAtMs = System.currentTimeMillis()
        )
        return updateRoomYouTubeVideo(roomId, updated)
    }

    private fun mapLiveRoom(d: DocumentSnapshot): LiveRoom {
        return mapLiveRoomFromMap(d.id, d.data.orEmpty())
    }

    private fun mapLiveRoomFromMap(docId: String, d: Map<String, Any?>): LiveRoom {
        val cfgMap = d["setupConfig"] as? Map<*, *>
        val setup = cfgMap?.let {
            LiveRoomSetupConfig(
                themeId = it["themeId"] as? String ?: "hiraya_royal",
                backgroundId = it["backgroundId"] as? String ?: "home_bg",
                multiGuestLayout = it["multiGuestLayout"] as? String ?: "asymmetric",
                audioLayout = it["audioLayout"] as? String ?: "audio_9_standard",
                micDecorId = it["micDecorId"] as? String ?: "plus",
                voiceWaveId = it["voiceWaveId"] as? String ?: "violet_pulse",
                seatJoinMode = it["seatJoinMode"] as? String ?: "open",
                announcement = it["announcement"] as? String ?: "",
                hashtags = (it["hashtags"] as? List<*>)?.mapNotNull { h -> h as? String }.orEmpty(),
                selectedGame = it["selectedGame"] as? String ?: ""
            )
        }
        val ytMap = d["youtubeVideo"] as? Map<*, *>
        val ytState = ytMap?.let {
            LiveRoomYouTubeState(
                videoId = it["videoId"] as? String ?: "",
                title = it["title"] as? String ?: "",
                channelTitle = it["channelTitle"] as? String ?: "",
                thumbnailUrl = it["thumbnailUrl"] as? String ?: "",
                startedByUid = it["startedByUid"] as? String ?: "",
                isPlaying = it["isPlaying"] as? Boolean ?: true,
                startedAtMs = (it["startedAtMs"] as? Number)?.toLong() ?: 0L,
                positionMs = (it["positionMs"] as? Number)?.toLong() ?: 0L,
                updatedAtMs = (it["updatedAtMs"] as? Number)?.toLong() ?: 0L
            )
        }
        val locked = (d["lockedSeats"] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() }.orEmpty()
        return LiveRoom(
            id = (d["id"] as? String)?.takeIf { it.isNotBlank() } ?: docId,
            title = d["title"] as? String ?: "HIRAYA Live",
            roomType = d["roomType"] as? String ?: "standard_live",
            hostUid = d["hostUid"] as? String ?: "",
            hostName = d["hostName"] as? String ?: "Creator",
            hostAvatar = d["hostAvatar"] as? String ?: "",
            hostBigoId = d["hostBigoId"] as? String ?: "",
            maxSeats = (d["maxSeats"] as? Number)?.toInt() ?: 0,
            lockedSeats = locked,
            accessMode = d["accessMode"] as? String ?: "public",
            isRestricted = d["isRestricted"] as? Boolean ?: false,
            isActive = d["isActive"] as? Boolean ?: true,
            coverUrl = d["coverUrl"] as? String ?: "",
            category = d["category"] as? String ?: "All",
            activeEventTitle = d["activeEventTitle"] as? String ?: "",
            setupConfig = setup,
            pkBattleId = d["pkBattleId"] as? String ?: "",
            diamondScore = (d["diamondScore"] as? Number)?.toInt() ?: 0,
            heatScore = (d["heat_score"] as? Number)?.toInt() ?: 0,
            heartCount = (d["heartCount"] as? Number)?.toInt() ?: 0,
            peakViewers = (d["peakViewers"] as? Number)?.toInt() ?: 0,
            adminIds = (d["adminIds"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
            hostNetworkStatus = d["hostNetworkStatus"] as? String ?: "stable",
            youtubeVideo = ytState,
            createdAt = parseTimestampAny(d["createdAt"]),
            updatedAt = parseTimestampAny(d["updatedAt"])
        )
    }

    private fun parseTimestampAny(raw: Any?): Timestamp? {
        if (raw is Timestamp) return raw
        if (raw is String && raw.isNotBlank()) {
            val formatters = ISO_PARSERS.get().orEmpty()
            for (i in formatters.indices) {
                val parsed = runCatching { formatters[i].parse(raw) }.getOrNull()
                if (parsed != null) return Timestamp(parsed)
            }
        }
        return null
    }

    companion object {
        private const val DIAG_TAG = "HirayaLiveRepo"
        private const val SEAT_PREFETCH_TTL_MS = 12_000L
        private val UTC_TZ: TimeZone = TimeZone.getTimeZone("UTC")
        private val ISO_PARSERS: ThreadLocal<List<SimpleDateFormat>> = ThreadLocal.withInitial {
            listOf(
                "yyyy-MM-dd'T'HH:mm:ss.SSSSSSSSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'"
            ).map { pattern ->
                SimpleDateFormat(pattern, Locale.US).apply { timeZone = UTC_TZ }
            }
        }
    }
}
