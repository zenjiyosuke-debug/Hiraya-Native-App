package com.example.data.repository

import com.example.core.FirestoreErrorHandler
import com.example.core.OperationType
import com.example.core.TimeUtils
import com.example.data.model.HirayaEvent
import com.example.data.model.LeadershipRosterEntry
import com.example.data.model.ModerationQueueItem
import com.example.data.model.ModerationReport
import com.example.data.model.PlatformSettings
import com.example.data.model.ReportAppeal
import com.example.data.model.UserAccount
import com.example.data.model.UserWarning
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AdminRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) {
    fun observeReports(uid: String, isAdmin: Boolean): Flow<List<ModerationReport>> = callbackFlow {
        if (uid.isBlank() && !isAdmin) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val q = if (isAdmin) {
            firestore.collection("reports").limit(100)
        } else {
            firestore.collection("reports").whereEqualTo("reporterUid", uid).limit(40)
        }
        val reg = q.addSnapshotListener { snap, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.map { d ->
                ModerationReport(
                    id = d.id,
                    reporterUid = d.getString("reporterUid") ?: "",
                    reporterUsername = d.getString("reporterUsername") ?: "",
                    targetUid = d.getString("targetUid") ?: "",
                    targetLabel = d.getString("targetLabel") ?: "",
                    targetType = d.getString("targetType") ?: "member",
                    targetId = d.getString("targetId") ?: "",
                    reason = d.getString("reason") ?: "",
                    status = d.getString("status") ?: "open",
                    adminNote = d.getString("adminNote") ?: "",
                    createdAt = d.getTimestamp("createdAt"),
                    updatedAt = d.getTimestamp("updatedAt")
                )
            }?.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }.orEmpty()
            trySend(list)
        }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    fun observeModerationQueue(isAdmin: Boolean): Flow<List<ModerationQueueItem>> = callbackFlow {
        if (!isAdmin) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = firestore.collection("moderationQueue").limit(100)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    ModerationQueueItem(
                        id = d.getString("id") ?: d.id,
                        targetUid = d.getString("targetUid") ?: "",
                        targetName = d.getString("targetName") ?: "Member",
                        contextType = d.getString("contextType") ?: "post",
                        contentText = d.getString("contentText") ?: "",
                        decision = d.getString("decision") ?: "review",
                        reason = d.getString("reason") ?: "",
                        status = d.getString("status") ?: "pending_review",
                        reviewedByUid = d.getString("reviewedByUid") ?: "",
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

    fun observeUserWarnings(uid: String, isAdmin: Boolean): Flow<List<UserWarning>> = callbackFlow {
        if (uid.isBlank() && !isAdmin) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val q = if (isAdmin) {
            firestore.collection("userWarnings").limit(100)
        } else {
            firestore.collection("userWarnings").whereEqualTo("targetUid", uid).limit(40)
        }
        val reg = q.addSnapshotListener { snap, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.map { d ->
                UserWarning(
                    id = d.getString("id") ?: d.id,
                    targetUid = d.getString("targetUid") ?: "",
                    issuedByUid = d.getString("issuedByUid") ?: "",
                    issuedByName = d.getString("issuedByName") ?: "Admin",
                    reason = d.getString("reason") ?: "",
                    level = d.getString("level") ?: "warning",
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

    fun observeReportAppeals(uid: String, isAdmin: Boolean): Flow<List<ReportAppeal>> = callbackFlow {
        if (uid.isBlank() && !isAdmin) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val q = if (isAdmin) {
            firestore.collection("reportAppeals").limit(100)
        } else {
            firestore.collection("reportAppeals").whereEqualTo("uid", uid).limit(40)
        }
        val reg = q.addSnapshotListener { snap, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.map { d ->
                ReportAppeal(
                    id = d.getString("id") ?: d.id,
                    uid = d.getString("uid") ?: "",
                    username = d.getString("username") ?: "",
                    subject = d.getString("subject") ?: "",
                    message = d.getString("message") ?: "",
                    status = d.getString("status") ?: "open",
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

    fun observePlatformSettings(): Flow<PlatformSettings> = callbackFlow {
        val reg = firestore.collection("platformSettings").document("global")
            .addSnapshotListener { snap, _ ->
                if (snap == null || !snap.exists()) {
                    trySend(PlatformSettings())
                    return@addSnapshotListener
                }
                trySend(
                    PlatformSettings(
                        id = snap.id,
                        maintenanceMode = snap.getBoolean("maintenanceMode") ?: false,
                        allowNewRegistrations = snap.getBoolean("allowNewRegistrations") ?: true,
                        minWithdrawalDiamonds = (snap.get("minWithdrawalDiamonds") as? Number)?.toInt() ?: 500,
                        diamondToPhpRate = (snap.get("diamondToPhpRate") as? Number)?.toDouble() ?: 0.45,
                        featuredBannerMessage = snap.getString("featuredBannerMessage") ?: ""
                    )
                )
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(PlatformSettings())
    }

    suspend fun submitAppeal(account: UserAccount, subject: String, message: String): Result<Unit> {
        val cleanSub = subject.trim().take(120)
        val cleanMsg = message.trim().take(1000)
        if (cleanSub.length < 3 || cleanMsg.length < 5) {
            return Result.failure(IllegalArgumentException("Enter a subject and appeal details."))
        }
        val id = "app_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}"
        val nowIso = TimeUtils.nowIso()
        return try {
            firestore.collection("reportAppeals").document(id).set(
                mapOf(
                    "id" to id,
                    "uid" to account.uid,
                    "username" to account.username,
                    "subject" to cleanSub,
                    "message" to cleanMsg,
                    "status" to "open",
                    "adminNote" to "",
                    "createdAtIso" to nowIso,
                    "updatedAtIso" to nowIso
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.CREATE, "reportAppeals/$id"), e))
        }
    }

    suspend fun adminUpdateMember(
        targetUid: String,
        accountStatus: String,
        familyRole: String,
        isMuted: Boolean,
        isVerifiedBadge: Boolean,
        isCreatorBadge: Boolean
    ): Result<Unit> = try {
        val ts = FieldValue.serverTimestamp()
        val batch = firestore.batch()
        batch.update(
            firestore.collection("users").document(targetUid),
            mapOf(
                "accountStatus" to accountStatus,
                "familyRole" to familyRole,
                "isMuted" to isMuted,
                "isVerifiedBadge" to isVerifiedBadge,
                "isCreatorBadge" to isCreatorBadge,
                "updatedAt" to ts
            )
        )
        batch.update(
            firestore.collection("memberDirectory").document(targetUid),
            mapOf(
                "accountStatus" to accountStatus,
                "familyRole" to familyRole,
                "isMuted" to isMuted,
                "isVerifiedBadge" to isVerifiedBadge,
                "isCreatorBadge" to isCreatorBadge,
                "updatedAt" to ts
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.UPDATE, "users/$targetUid"), e))
    }

    suspend fun adminCreateAnnouncement(
        author: UserAccount,
        title: String,
        body: String,
        category: String,
        pinned: Boolean
    ): Result<Unit> {
        val cleanTitle = title.trim().take(140)
        val cleanBody = body.trim().take(4000)
        if (cleanTitle.length < 2 || cleanBody.length < 2) {
            return Result.failure(IllegalArgumentException("Title and body must be at least 2 characters."))
        }
        return try {
            val ts = FieldValue.serverTimestamp()
            firestore.collection("announcements").add(
                mapOf(
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "category" to if (category in setOf("general", "urgent", "event", "policy")) category else "general",
                    "pinned" to pinned,
                    "authorUid" to author.uid,
                    "authorName" to author.displayName.take(60),
                    "authorRole" to author.familyRole.take(32),
                    "createdAt" to ts,
                    "updatedAt" to ts
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.CREATE, "announcements"), e))
        }
    }

    suspend fun adminDeleteAnnouncement(id: String): Result<Unit> = try {
        firestore.collection("announcements").document(id).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.DELETE, "announcements/$id"), e))
    }

    suspend fun adminUpdateReportStatus(reportId: String, status: String, adminNote: String): Result<Unit> = try {
        firestore.collection("reports").document(reportId).update(
            mapOf(
                "status" to status,
                "adminNote" to adminNote.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.UPDATE, "reports/$reportId"), e))
    }

    suspend fun adminResolveModerationItem(itemId: String, status: String): Result<Unit> = try {
        val uid = auth.currentUser?.uid ?: ""
        firestore.collection("moderationQueue").document(itemId).update(
            mapOf("status" to status, "reviewedByUid" to uid)
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.UPDATE, "moderationQueue/$itemId"), e))
    }

    suspend fun adminSaveLeadershipMember(entry: LeadershipRosterEntry): Result<Unit> {
        val id = entry.id.ifBlank { "roster_${System.currentTimeMillis()}" }
        return try {
            firestore.collection("leadershipRoster").document(id).set(
                mapOf(
                    "id" to id,
                    "name" to entry.name.trim().take(80),
                    "role" to entry.role,
                    "specialty" to entry.specialty.trim().take(120),
                    "bio" to entry.bio.trim().take(600),
                    "avatarUrl" to entry.avatarUrl.take(131072),
                    "bigoId" to entry.bigoId.trim().take(64),
                    "sortOrder" to entry.sortOrder.coerceIn(0, 999),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.WRITE, "leadershipRoster/$id"), e))
        }
    }

    suspend fun adminSaveEvent(event: HirayaEvent): Result<Unit> {
        val id = event.id.ifBlank { "evt_${System.currentTimeMillis()}" }
        return try {
            firestore.collection("events").document(id).set(
                mapOf(
                    "id" to id,
                    "title" to event.title.trim(),
                    "subtitle" to event.subtitle.trim(),
                    "badge" to event.badge.trim(),
                    "endsAtLabel" to event.endsAtLabel.trim(),
                    "rewardHighlight" to event.rewardHighlight.trim(),
                    "active" to event.active,
                    "bannerUrl" to event.bannerUrl,
                    "bannerUrls" to event.bannerUrls
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.WRITE, "events/$id"), e))
        }
    }
}
