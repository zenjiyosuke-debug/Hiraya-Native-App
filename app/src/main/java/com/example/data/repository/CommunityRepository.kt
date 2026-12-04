package com.example.data.repository

import android.util.Log
import com.example.core.FirestoreErrorHandler
import com.example.core.FirestoreRestClient
import com.example.core.FirestoreRestWrite
import com.example.core.MessageDeliveryCoordinator
import com.example.core.NetworkAppState
import com.example.core.OfflineNetworkException
import com.example.core.OnlineActionGuard
import com.example.core.OperationType
import com.example.data.model.Announcement
import com.example.data.model.Conversation
import com.example.data.model.ConversationParticipantProfile
import com.example.data.model.DirectMessage
import com.example.data.model.FollowRelation
import com.example.data.model.GroupMessage
import com.example.data.model.MediaComment
import com.example.data.model.MediaPost
import com.example.data.model.MemberDirectoryProfile
import com.example.data.model.NotificationItem
import com.example.data.model.SocialLinks
import com.example.data.model.UserAccount
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class CommunityRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val restClient: FirestoreRestClient? = null,
    private val networkStateProvider: () -> NetworkAppState = { NetworkAppState() }
) {
    private fun checkOnlineOrFailure(): OfflineNetworkException? {
        val perm = OnlineActionGuard.evaluateStandardAction(networkStateProvider())
        return if (perm.isAllowed) null
        else OfflineNetworkException(perm.blockedMessageOrNull() ?: OnlineActionGuard.DEFAULT_OFFLINE_MESSAGE)
    }
    fun observeApprovedMembers(): Flow<List<MemberDirectoryProfile>> = callbackFlow {
        val q = firestore.collection("memberDirectory")
            .whereEqualTo("accountStatus", "approved")
            .limit(250)
        val reg = q.addSnapshotListener { snap, error ->
            if (error != null) {
                FirestoreErrorHandler.handle(error, OperationType.LIST, "memberDirectory")
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.map { doc -> mapDirectoryDoc(doc) }.orEmpty()
            trySend(list)
        }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    fun observeFollows(): Flow<List<FollowRelation>> = callbackFlow {
        val reg = firestore.collection("follows").limit(500).addSnapshotListener { snap, error ->
            if (error != null) {
                FirestoreErrorHandler.handle(error, OperationType.LIST, "follows")
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.map { d ->
                FollowRelation(
                    id = d.id,
                    followerUid = d.getString("followerUid") ?: "",
                    targetUid = d.getString("targetUid") ?: "",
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

    suspend fun toggleFollow(targetUid: String, account: UserAccount): Result<Boolean> {
        checkOnlineOrFailure()?.let { return Result.failure(it) }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        if (uid == targetUid) return Result.failure(IllegalArgumentException("Cannot follow yourself."))
        val followId = "${uid}_$targetUid"
        return try {
            val docRef = firestore.collection("follows").document(followId)
            val grpcSnap = runCatching {
                withTimeoutOrNull(4_000L) { docRef.get().await() }
            }.getOrNull()
            val exists = if (grpcSnap != null) {
                grpcSnap.exists()
            } else {
                restClient?.getDocument("follows/$followId")?.getOrNull() != null
            }

            if (exists) {
                val acked = runCatching {
                    withTimeoutOrNull(4_000L) {
                        docRef.delete().await()
                        true
                    } ?: false
                }.getOrDefault(false)
                if (!acked && restClient != null) {
                    val restRes = restClient.commit(
                        listOf(
                            FirestoreRestWrite(
                                documentPath = "follows/$followId",
                                isDelete = true
                            )
                        )
                    )
                    if (restRes.isFailure) {
                        return Result.failure(restRes.exceptionOrNull() ?: IllegalStateException("Unable to unfollow."))
                    }
                }
                Result.success(false)
            } else {
                val payload = mapOf(
                    "followerUid" to uid,
                    "targetUid" to targetUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                val acked = try {
                    withTimeoutOrNull(4_000L) {
                        docRef.set(payload).await()
                        true
                    } ?: false
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val fs = FirestoreErrorHandler.unwrapFirestoreException(e)
                    val isTransient = fs?.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                        fs?.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                    if (!isTransient) throw e
                    false
                }
                if (!acked && restClient != null) {
                    val restRes = restClient.commit(
                        listOf(
                            FirestoreRestWrite(
                                documentPath = "follows/$followId",
                                fields = payload,
                                serverTimestampFields = listOf("createdAt"),
                                requireExists = false
                            )
                        )
                    )
                    if (restRes.isFailure) {
                        return Result.failure(restRes.exceptionOrNull() ?: IllegalStateException("Unable to follow."))
                    }
                }
                createNotification(
                    recipientUid = targetUid,
                    type = "follow",
                    title = "New Follower",
                    body = "${account.displayName} started following you on HIRAYA.",
                    linkSection = "profile",
                    linkTargetId = uid
                )
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.WRITE, "follows/$followId"), e))
        }
    }

    fun observeMediaPosts(): Flow<List<MediaPost>> = callbackFlow {
        val reg = firestore.collection("mediaPosts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(60)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handle(error, OperationType.LIST, "mediaPosts")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    val rawReactions = (d.get("reactions") as? Map<*, *>)
                        ?.entries
                        ?.mapNotNull { (k, v) ->
                            val key = k as? String
                            val value = v as? String
                            if (key != null && value != null) key to value else null
                        }?.toMap().orEmpty()
                    MediaPost(
                        id = d.id,
                        authorUid = d.getString("authorUid") ?: "",
                        authorUsername = d.getString("authorUsername") ?: "",
                        authorDisplayName = d.getString("authorDisplayName") ?: "Member",
                        authorAvatar = d.getString("authorAvatar") ?: "",
                        authorRole = d.getString("authorRole") ?: "Member",
                        caption = d.getString("caption") ?: "",
                        imageUrl = d.getString("imageUrl") ?: "",
                        videoUrl = d.getString("videoUrl") ?: "",
                        reactions = rawReactions,
                        commentCount = (d.get("commentCount") as? Number)?.toInt() ?: 0,
                        createdAt = d.getTimestamp("createdAt"),
                        updatedAt = d.getTimestamp("updatedAt")
                    )
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    suspend fun createMediaPost(
        account: UserAccount,
        caption: String,
        imageDataUrl: String,
        videoUrl: String = ""
    ): Result<Unit> {
        checkOnlineOrFailure()?.let { return Result.failure(it) }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val cleanCaption = caption.trim().take(2000)
        val cleanImage = imageDataUrl.trim().take(262144)
        val cleanVideo = videoUrl.trim().take(680000)
        if (cleanCaption.isEmpty() && cleanImage.isEmpty() && cleanVideo.isEmpty()) {
            return Result.failure(IllegalArgumentException("Add a caption, photo, or video."))
        }
        return try {
            val ts = FieldValue.serverTimestamp()
            val payload = buildMap<String, Any> {
                put("authorUid", uid)
                put("authorUsername", account.username.take(32))
                put("authorDisplayName", account.displayName.take(60))
                put("authorAvatar", account.profilePicture.take(65536))
                put("authorRole", account.familyRole.take(32))
                put("caption", cleanCaption)
                put("imageUrl", cleanImage)
                if (cleanVideo.isNotBlank()) put("videoUrl", cleanVideo)
                put("reactions", emptyMap<String, String>())
                put("commentCount", 0)
                put("createdAt", ts)
                put("updatedAt", ts)
            }
            val postRef = firestore.collection("mediaPosts").document()
            val acked = try {
                withTimeoutOrNull(4_000L) {
                    postRef.set(payload).await()
                    true
                } ?: false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val fs = FirestoreErrorHandler.unwrapFirestoreException(e)
                val isTransient = fs?.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                    fs?.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                if (!isTransient) throw e
                false
            }
            if (!acked && restClient != null) {
                Log.w("HirayaCommunity", "mediaPosts/${postRef.id} gRPC timed out — committing via REST API.")
                val restRes = restClient.commit(
                    listOf(
                        FirestoreRestWrite(
                            documentPath = "mediaPosts/${postRef.id}",
                            fields = payload,
                            serverTimestampFields = listOf("createdAt", "updatedAt"),
                            requireExists = false
                        )
                    )
                )
                if (restRes.isFailure) {
                    return Result.failure(restRes.exceptionOrNull() ?: IllegalStateException("Failed to create post."))
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.CREATE, "mediaPosts"), e))
        }
    }

    suspend fun toggleMediaReaction(post: MediaPost, reactionKey: String): Result<Unit> {
        checkOnlineOrFailure()?.let { return Result.failure(it) }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        return try {
            val next = post.reactions.toMutableMap()
            if (next[uid] == reactionKey) {
                next.remove(uid)
            } else {
                next[uid] = reactionKey
            }
            firestore.collection("mediaPosts").document(post.id)
                .update("reactions", next)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.UPDATE, "mediaPosts/${post.id}"), e))
        }
    }

    fun observeMediaComments(postId: String): Flow<List<MediaComment>> = callbackFlow {
        if (postId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = firestore.collection("mediaPosts").document(postId)
            .collection("comments")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limit(80)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    MediaComment(
                        id = d.id,
                        postId = d.getString("postId") ?: postId,
                        authorUid = d.getString("authorUid") ?: "",
                        authorUsername = d.getString("authorUsername") ?: "",
                        authorDisplayName = d.getString("authorDisplayName") ?: "Member",
                        authorAvatar = d.getString("authorAvatar") ?: "",
                        authorRole = d.getString("authorRole") ?: "Member",
                        text = d.getString("text") ?: "",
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

    suspend fun addMediaComment(
        postId: String,
        account: UserAccount,
        text: String,
        clientMessageId: String? = null
    ): Result<Unit> {
        checkOnlineOrFailure()?.let { return Result.failure(it) }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val cleanText = text.trim().take(800)
        if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Comment cannot be empty."))
        return try {
            val postRef = firestore.collection("mediaPosts").document(postId)
            val commentRef = if (!clientMessageId.isNullOrBlank()) {
                postRef.collection("comments").document(MessageDeliveryCoordinator.sanitizeId(clientMessageId))
            } else {
                postRef.collection("comments").document()
            }
            val postSnap = postRef.get().await()
            val curCount = (postSnap.get("commentCount") as? Number)?.toInt() ?: 0

            val batch = firestore.batch()
            batch.set(
                commentRef,
                mapOf(
                    "postId" to postId,
                    "authorUid" to uid,
                    "authorUsername" to account.username.take(32),
                    "authorDisplayName" to account.displayName.take(60),
                    "authorAvatar" to account.profilePicture.take(65536),
                    "authorRole" to account.familyRole.take(32),
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(postRef, "commentCount", curCount + 1)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.CREATE, "mediaPosts/$postId/comments"), e))
        }
    }

    suspend fun deleteMediaPost(postId: String): Result<Unit> {
        checkOnlineOrFailure()?.let { return Result.failure(it) }
        return try {
            firestore.collection("mediaPosts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.DELETE, "mediaPosts/$postId"), e))
        }
    }

    fun observeGroupMessages(): Flow<List<GroupMessage>> = callbackFlow {
        val reg = firestore.collection("groupMessages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limitToLast(100)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handle(error, OperationType.LIST, "groupMessages")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    GroupMessage(
                        id = d.id,
                        senderUid = d.getString("senderUid") ?: "",
                        senderUsername = d.getString("senderUsername") ?: "",
                        senderDisplayName = d.getString("senderDisplayName") ?: "Member",
                        senderAvatar = d.getString("senderAvatar") ?: "",
                        senderRole = d.getString("senderRole") ?: "Member",
                        text = d.getString("text") ?: "",
                        imageUrl = d.getString("imageUrl") ?: "",
                        videoUrl = d.getString("videoUrl") ?: "",
                        replyToId = d.getString("replyToId") ?: "",
                        replyToSender = d.getString("replyToSender") ?: "",
                        replyToText = d.getString("replyToText") ?: "",
                        isDeleted = d.getBoolean("isDeleted") ?: false,
                        createdAt = d.getTimestamp("createdAt"),
                        updatedAt = d.getTimestamp("updatedAt")
                    )
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    suspend fun sendGroupMessage(
        account: UserAccount,
        text: String,
        imageDataUrl: String = "",
        replyTo: GroupMessage? = null,
        clientMessageId: String? = null
    ): Result<Unit> {
        checkOnlineOrFailure()?.let { return Result.failure(it) }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val cleanText = text.trim().take(2000)
        val cleanImage = imageDataUrl.trim().take(262144)
        if (cleanText.isEmpty() && cleanImage.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a message or attach a photo."))
        }
        return try {
            val ts = FieldValue.serverTimestamp()
            val payload = mapOf(
                "senderUid" to uid,
                "senderUsername" to account.username.take(32),
                "senderDisplayName" to account.displayName.take(60),
                "senderAvatar" to account.profilePicture.take(65536),
                "senderRole" to account.familyRole.take(32),
                "text" to cleanText,
                "imageUrl" to cleanImage,
                "replyToId" to (replyTo?.id ?: "").take(128),
                "replyToSender" to (replyTo?.senderDisplayName ?: "").take(60),
                "replyToText" to (replyTo?.text ?: "").take(240),
                "isDeleted" to false,
                "createdAt" to ts,
                "updatedAt" to ts
            )
            val docRef = if (!clientMessageId.isNullOrBlank()) {
                firestore.collection("groupMessages").document(MessageDeliveryCoordinator.sanitizeId(clientMessageId))
            } else {
                firestore.collection("groupMessages").document()
            }
            val acked = try {
                withTimeoutOrNull(4_000L) {
                    docRef.set(payload).await()
                    true
                } ?: false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val fs = FirestoreErrorHandler.unwrapFirestoreException(e)
                val isTransient = fs?.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                    fs?.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                if (!isTransient) throw e
                false
            }
            if (!acked) {
                checkOnlineOrFailure()?.let { return Result.failure(it) }
                Log.w("HirayaCommunity", "groupMessages/${docRef.id} gRPC timed out — committing via REST API.")
                val rest = restClient
                if (rest != null) {
                    val restRes = rest.commit(
                        listOf(
                            FirestoreRestWrite(
                                documentPath = "groupMessages/${docRef.id}",
                                fields = payload,
                                serverTimestampFields = listOf("createdAt", "updatedAt"),
                                requireExists = false
                            )
                        )
                    )
                    if (restRes.isFailure) {
                        return Result.failure(restRes.exceptionOrNull() ?: IllegalStateException("Failed to send message."))
                    }
                } else {
                    return Result.failure(OfflineNetworkException("Message could not be confirmed. Tap Retry when connected."))
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.CREATE, "groupMessages"), e))
        }
    }

    suspend fun softDeleteGroupMessage(messageId: String): Result<Unit> = try {
        firestore.collection("groupMessages").document(messageId).update(
            mapOf(
                "isDeleted" to true,
                "text" to "[Message deleted]",
                "imageUrl" to "",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.UPDATE, "groupMessages/$messageId"), e))
    }

    fun deterministicConversationId(uidA: String, uidB: String): String {
        val pair = listOf(uidA, uidB).sorted()
        return "${pair[0]}_${pair[1]}"
    }

    fun observeConversations(uid: String): Flow<List<Conversation>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = firestore.collection("conversations")
            .whereArrayContains("participantUids", uid)
            .limit(60)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handle(error, OperationType.LIST, "conversations")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d -> mapConversation(d) }
                    ?.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    fun observeDirectMessages(conversationId: String, uid: String): Flow<List<DirectMessage>> = callbackFlow {
        if (conversationId.isBlank() || uid.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = firestore.collection("conversations").document(conversationId)
            .collection("messages")
            .whereArrayContains("participantUids", uid)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limitToLast(100)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handle(error, OperationType.LIST, "conversations/$conversationId/messages")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    DirectMessage(
                        id = d.id,
                        participantUids = (d.get("participantUids") as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                        senderUid = d.getString("senderUid") ?: "",
                        text = d.getString("text") ?: "",
                        imageUrl = d.getString("imageUrl") ?: "",
                        videoUrl = d.getString("videoUrl") ?: "",
                        isDeleted = d.getBoolean("isDeleted") ?: false,
                        createdAt = d.getTimestamp("createdAt"),
                        updatedAt = d.getTimestamp("updatedAt")
                    )
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    suspend fun sendDirectMessage(
        sender: UserAccount,
        peer: MemberDirectoryProfile,
        text: String,
        imageDataUrl: String = "",
        clientMessageId: String? = null
    ): Result<String> {
        checkOnlineOrFailure()?.let { return Result.failure(it) }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val cleanText = text.trim().take(2000)
        val cleanImg = imageDataUrl.trim().take(262144)
        if (cleanText.isEmpty() && cleanImg.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a message or attach a photo."))
        }
        val participants = listOf(uid, peer.uid).sorted()
        val convId = "${participants[0]}_${participants[1]}"
        return try {
            val convRef = firestore.collection("conversations").document(convId)
            val convSnap = runCatching {
                withTimeoutOrNull(4_000L) { convRef.get().await() }
            }.getOrNull()
            val restConvData = if (convSnap == null && restClient != null) {
                restClient.getDocument("conversations/$convId").getOrNull()
            } else {
                null
            }
            val convExists = convSnap?.exists() ?: (restConvData != null)
            val ts = FieldValue.serverTimestamp()
            val preview = cleanText.ifBlank { "[Photo]" }.take(400)
            val profilesMap = mapOf(
                uid to mapOf(
                    "uid" to uid,
                    "username" to sender.username,
                    "displayName" to sender.displayName,
                    "avatar" to sender.profilePicture.take(65536),
                    "role" to sender.familyRole
                ),
                peer.uid to mapOf(
                    "uid" to peer.uid,
                    "username" to peer.username,
                    "displayName" to peer.displayName,
                    "avatar" to peer.profilePicture.take(65536),
                    "role" to peer.familyRole
                )
            )
            val existingUnreadRaw = (convSnap?.get("unreadCounts") as? Map<*, *>)
                ?: (restConvData?.get("unreadCounts") as? Map<*, *>)
            val existingUnread = existingUnreadRaw
                ?.let { (it[peer.uid] as? Number)?.toInt() ?: 0 } ?: 0
            val unreadMap = mapOf(uid to 0, peer.uid to (existingUnread + 1))

            val msgRef = if (!clientMessageId.isNullOrBlank()) {
                convRef.collection("messages").document(MessageDeliveryCoordinator.sanitizeId(clientMessageId))
            } else {
                convRef.collection("messages").document()
            }
            val msgPayload = mapOf(
                "participantUids" to participants,
                "senderUid" to uid,
                "text" to cleanText,
                "imageUrl" to cleanImg,
                "isDeleted" to false,
                "createdAt" to ts,
                "updatedAt" to ts
            )
            val convCreatePayload = mapOf(
                "participantUids" to participants,
                "participantProfiles" to profilesMap,
                "lastMessage" to preview,
                "lastSenderUid" to uid,
                "unreadCounts" to unreadMap,
                "blockedBy" to emptyList<String>(),
                "createdAt" to ts,
                "updatedAt" to ts
            )
            val convUpdatePayload = mapOf(
                "participantProfiles" to profilesMap,
                "lastMessage" to preview,
                "lastSenderUid" to uid,
                "unreadCounts" to unreadMap,
                "updatedAt" to ts
            )

            val batch = firestore.batch()
            if (!convExists) {
                batch.set(convRef, convCreatePayload)
            } else {
                batch.update(convRef, convUpdatePayload)
            }
            batch.set(msgRef, msgPayload)

            val acked = try {
                withTimeoutOrNull(4_000L) {
                    batch.commit().await()
                    true
                } ?: false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val fs = FirestoreErrorHandler.unwrapFirestoreException(e)
                val isTransient = fs?.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                    fs?.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                if (!isTransient) throw e
                false
            }
            if (!acked) {
                Log.w("HirayaCommunity", "conversations/$convId DM gRPC timed out — committing via REST API.")
                val rest = restClient
                if (rest != null) {
                    val convWrite = if (!convExists) {
                        FirestoreRestWrite(
                            documentPath = "conversations/$convId",
                            fields = convCreatePayload,
                            serverTimestampFields = listOf("createdAt", "updatedAt"),
                            requireExists = false
                        )
                    } else {
                        FirestoreRestWrite(
                            documentPath = "conversations/$convId",
                            fields = convUpdatePayload,
                            serverTimestampFields = listOf("updatedAt"),
                            requireExists = true,
                            updateMaskFields = listOf("participantProfiles", "lastMessage", "lastSenderUid", "unreadCounts", "updatedAt")
                        )
                    }
                    val msgWrite = FirestoreRestWrite(
                        documentPath = "conversations/$convId/messages/${msgRef.id}",
                        fields = msgPayload,
                        serverTimestampFields = listOf("createdAt", "updatedAt"),
                        requireExists = false
                    )
                    val restRes = rest.commit(listOf(convWrite, msgWrite))
                    if (restRes.isFailure) {
                        return Result.failure(restRes.exceptionOrNull() ?: IllegalStateException("Failed to send DM."))
                    }
                }
            }
            withTimeoutOrNull(3_000L) {
                createNotification(
                    recipientUid = peer.uid,
                    type = "direct_message",
                    title = "Message from ${sender.displayName}",
                    body = preview.take(120),
                    linkSection = "messages",
                    linkTargetId = convId
                )
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.WRITE, "conversations/$convId"), e))
        }
    }

    suspend fun markConversationRead(conversation: Conversation) {
        val uid = auth.currentUser?.uid ?: return
        if ((conversation.unreadCounts[uid] ?: 0) == 0) return
        val nextUnread = conversation.unreadCounts.toMutableMap().apply { put(uid, 0) }
        runCatching {
            firestore.collection("conversations").document(conversation.id)
                .update(
                    mapOf(
                        "unreadCounts" to nextUnread,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }
    }

    fun observeAnnouncements(): Flow<List<Announcement>> = callbackFlow {
        val reg = firestore.collection("announcements")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(40)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    Announcement(
                        id = d.id,
                        title = d.getString("title") ?: "",
                        body = d.getString("body") ?: "",
                        category = d.getString("category") ?: "general",
                        pinned = d.getBoolean("pinned") ?: false,
                        authorUid = d.getString("authorUid") ?: "",
                        authorName = d.getString("authorName") ?: "HIRAYA",
                        authorRole = d.getString("authorRole") ?: "Owner",
                        createdAt = d.getTimestamp("createdAt"),
                        updatedAt = d.getTimestamp("updatedAt")
                    )
                }?.sortedWith(compareByDescending<Announcement> { it.pinned }.thenByDescending { it.createdAt?.toDate()?.time ?: 0L })
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    fun observeNotifications(uid: String): Flow<List<NotificationItem>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = firestore.collection("notifications")
            .whereEqualTo("recipientUid", uid)
            .limit(50)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    NotificationItem(
                        id = d.id,
                        recipientUid = d.getString("recipientUid") ?: uid,
                        senderUid = d.getString("senderUid") ?: "",
                        type = d.getString("type") ?: "announcement",
                        title = d.getString("title") ?: "",
                        body = d.getString("body") ?: "",
                        linkSection = d.getString("linkSection") ?: "",
                        linkTargetId = d.getString("linkTargetId") ?: "",
                        read = d.getBoolean("read") ?: false,
                        createdAt = d.getTimestamp("createdAt")
                    )
                }?.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { e ->
        if (FirestoreErrorHandler.shouldRethrowCancellation(e)) throw e
        emit(emptyList())
    }

    suspend fun markNotificationRead(notificationId: String) {
        if (notificationId.isBlank()) return
        runCatching {
            val acked = withTimeoutOrNull(4_000L) {
                runCatching {
                    firestore.collection("notifications").document(notificationId)
                        .update("read", true)
                        .await()
                    true
                }.getOrDefault(false)
            } == true
            if (!acked) {
                restClient?.commit(
                    listOf(
                        FirestoreRestWrite(
                            documentPath = "notifications/$notificationId",
                            fields = mapOf("read" to true),
                            requireExists = true,
                            updateMaskFields = listOf("read")
                        )
                    )
                )
            }
        }
    }

    suspend fun createNotification(
        recipientUid: String,
        type: String,
        title: String,
        body: String,
        linkSection: String = "",
        linkTargetId: String = ""
    ) {
        val senderUid = auth.currentUser?.uid ?: return
        if (recipientUid.isBlank() || recipientUid == senderUid) return
        runCatching {
            val docRef = firestore.collection("notifications").document()
            val payload = mapOf(
                "recipientUid" to recipientUid,
                "senderUid" to senderUid,
                "type" to type,
                "title" to title.take(140),
                "body" to body.take(400),
                "linkSection" to linkSection.take(40),
                "linkTargetId" to linkTargetId.take(128),
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            val acked = withTimeoutOrNull(4_000L) {
                runCatching {
                    docRef.set(payload).await()
                    true
                }.getOrDefault(false)
            } == true
            if (!acked) {
                restClient?.commit(
                    listOf(
                        FirestoreRestWrite(
                            documentPath = "notifications/${docRef.id}",
                            fields = payload,
                            serverTimestampFields = listOf("createdAt"),
                            requireExists = false
                        )
                    )
                )
            }
        }
    }

    suspend fun submitReport(
        reporter: UserAccount,
        targetUid: String,
        targetLabel: String,
        targetType: String,
        targetId: String,
        reason: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val cleanReason = reason.trim().take(1000)
        if (cleanReason.length < 3) {
            return Result.failure(IllegalArgumentException("Please enter at least 3 characters describing the issue."))
        }
        return try {
            val ts = FieldValue.serverTimestamp()
            firestore.collection("reports").add(
                mapOf(
                    "reporterUid" to uid,
                    "reporterUsername" to reporter.username.take(40),
                    "targetUid" to targetUid.take(128),
                    "targetLabel" to targetLabel.take(120),
                    "targetType" to targetType,
                    "targetId" to targetId.ifBlank { targetUid }.take(128),
                    "reason" to cleanReason,
                    "status" to "open",
                    "adminNote" to "",
                    "createdAt" to ts,
                    "updatedAt" to ts
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.CREATE, "reports"), e))
        }
    }

    suspend fun updateOwnProfile(
        account: UserAccount,
        displayName: String,
        bio: String,
        country: String,
        city: String,
        profilePicture: String,
        coverPhoto: String,
        socialLinks: SocialLinks,
        showOnlineStatus: Boolean,
        allowDmsFromEveryone: Boolean,
        showGiftsReceived: Boolean,
        notifGroupChat: Boolean,
        notifDms: Boolean,
        notifAnnouncements: Boolean,
        notifPushEnabled: Boolean = account.notificationPrefs.pushEnabled
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val cleanDisplayName = displayName.trim().take(60)
        if (cleanDisplayName.length < 2) {
            return Result.failure(IllegalArgumentException("Display name must be at least 2 characters."))
        }
        return try {
            val ts = FieldValue.serverTimestamp()
            val socialMap = socialLinks.toMap()
            val notifMap = mapOf(
                "groupChat" to notifGroupChat,
                "directMessages" to notifDms,
                "announcements" to notifAnnouncements,
                "pushEnabled" to notifPushEnabled
            )
            val privacyMap = mapOf(
                "showOnlineStatus" to showOnlineStatus,
                "allowDmsFromEveryone" to allowDmsFromEveryone,
                "showGiftsReceived" to showGiftsReceived
            )
            val userFields = mapOf(
                "displayName" to cleanDisplayName,
                "bio" to bio.trim().take(500),
                "country" to country.trim().ifBlank { "Philippines" }.take(80),
                "city" to city.trim().take(80),
                "profilePicture" to profilePicture.take(65536),
                "coverPhoto" to coverPhoto.take(204800),
                "socialLinks" to socialMap,
                "notificationPrefs" to notifMap,
                "privacyPrefs" to privacyMap,
                "updatedAt" to ts,
                "lastActive" to ts
            )
            val dirFields = mapOf(
                "displayName" to cleanDisplayName,
                "bio" to bio.trim().take(500),
                "country" to country.trim().ifBlank { "Philippines" }.take(80),
                "city" to city.trim().take(80),
                "profilePicture" to profilePicture.take(65536),
                "coverPhoto" to coverPhoto.take(204800),
                "socialLinks" to socialMap,
                "isOnline" to showOnlineStatus,
                "updatedAt" to ts,
                "lastActive" to ts
            )
            val batch = firestore.batch()
            batch.update(firestore.collection("users").document(uid), userFields)
            batch.update(firestore.collection("memberDirectory").document(uid), dirFields)
            val acked = try {
                withTimeoutOrNull(4_000L) {
                    batch.commit().await()
                    true
                } ?: false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val fs = FirestoreErrorHandler.unwrapFirestoreException(e)
                val isTransient = fs?.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                    fs?.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                if (!isTransient) throw e
                false
            }
            if (!acked && restClient != null) {
                val restRes = restClient.commit(
                    listOf(
                        FirestoreRestWrite(
                            documentPath = "users/$uid",
                            fields = userFields,
                            serverTimestampFields = listOf("updatedAt", "lastActive"),
                            requireExists = true,
                            updateMaskFields = listOf(
                                "displayName", "bio", "country", "city", "profilePicture",
                                "coverPhoto", "socialLinks", "notificationPrefs", "privacyPrefs",
                                "updatedAt", "lastActive"
                            )
                        ),
                        FirestoreRestWrite(
                            documentPath = "memberDirectory/$uid",
                            fields = dirFields,
                            serverTimestampFields = listOf("updatedAt", "lastActive"),
                            requireExists = true,
                            updateMaskFields = listOf(
                                "displayName", "bio", "country", "city", "profilePicture",
                                "coverPhoto", "socialLinks", "isOnline", "updatedAt", "lastActive"
                            )
                        )
                    )
                )
                if (restRes.isFailure) {
                    return Result.failure(restRes.exceptionOrNull() ?: IllegalStateException("Profile update failed."))
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.UPDATE, "users/$uid"), e))
        }
    }

    suspend fun updateUserLocation(city: String, country: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val cleanCity = city.trim().take(80)
        val cleanCountry = country.trim().ifBlank { "Philippines" }.take(80)
        if (cleanCity.isEmpty()) return Result.success(Unit)
        return try {
            val ts = FieldValue.serverTimestamp()
            val locFields = mapOf(
                "city" to cleanCity,
                "country" to cleanCountry,
                "updatedAt" to ts,
                "lastActive" to ts
            )
            val batch = firestore.batch()
            batch.update(firestore.collection("users").document(uid), locFields)
            batch.update(firestore.collection("memberDirectory").document(uid), locFields)
            val acked = try {
                withTimeoutOrNull(4_000L) {
                    batch.commit().await()
                    true
                } ?: false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val fs = FirestoreErrorHandler.unwrapFirestoreException(e)
                val isTransient = fs?.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                    fs?.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                if (!isTransient) throw e
                false
            }
            if (!acked && restClient != null) {
                val mask = listOf("city", "country", "updatedAt", "lastActive")
                val restRes = restClient.commit(
                    listOf(
                        FirestoreRestWrite(
                            documentPath = "users/$uid",
                            fields = locFields,
                            serverTimestampFields = listOf("updatedAt", "lastActive"),
                            requireExists = true,
                            updateMaskFields = mask
                        ),
                        FirestoreRestWrite(
                            documentPath = "memberDirectory/$uid",
                            fields = locFields,
                            serverTimestampFields = listOf("updatedAt", "lastActive"),
                            requireExists = true,
                            updateMaskFields = mask
                        )
                    )
                )
                if (restRes.isFailure) {
                    return Result.failure(restRes.exceptionOrNull() ?: IllegalStateException("Location sync failed."))
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(FirestoreErrorHandler.handle(e, OperationType.UPDATE, "users/$uid"), e))
        }
    }

    private fun mapDirectoryDoc(d: DocumentSnapshot): MemberDirectoryProfile {
        val social = d.get("socialLinks") as? Map<*, *> ?: emptyMap<Any, Any>()
        return MemberDirectoryProfile(
            uid = d.id,
            username = d.getString("username") ?: "",
            usernameLower = d.getString("usernameLower") ?: "",
            displayName = d.getString("displayName") ?: "Member",
            bigoId = d.getString("bigoId") ?: "",
            bigoIdLower = d.getString("bigoIdLower") ?: "",
            profilePicture = d.getString("profilePicture") ?: "",
            coverPhoto = d.getString("coverPhoto") ?: "",
            bio = d.getString("bio") ?: "",
            familyRole = d.getString("familyRole") ?: "Member",
            accountStatus = d.getString("accountStatus") ?: "approved",
            isMuted = d.getBoolean("isMuted") ?: false,
            socialLinks = SocialLinks(
                facebook = social["facebook"] as? String ?: "",
                tiktok = social["tiktok"] as? String ?: "",
                instagram = social["instagram"] as? String ?: "",
                bigo = social["bigo"] as? String ?: ""
            ),
            isOnline = d.getBoolean("isOnline") ?: false,
            vipLevel = (d.get("vipLevel") as? Number)?.toInt() ?: 0,
            userLevel = (d.get("userLevel") as? Number)?.toInt() ?: 1,
            xp = (d.get("xp") as? Number)?.toInt() ?: 0,
            isVerifiedBadge = d.getBoolean("isVerifiedBadge") ?: false,
            isCreatorBadge = d.getBoolean("isCreatorBadge") ?: false,
            country = d.getString("country") ?: "Philippines",
            city = d.getString("city") ?: "",
            familyName = d.getString("familyName") ?: "",
            gender = d.getString("gender") ?: "",
            age = (d.get("age") as? Number)?.toInt(),
            height = d.getString("height") ?: "",
            weight = d.getString("weight") ?: "",
            hobbies = (d.get("hobbies") as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
            createdAt = d.getTimestamp("createdAt"),
            updatedAt = d.getTimestamp("updatedAt"),
            lastActive = d.getTimestamp("lastActive")
        )
    }

    private fun mapConversation(d: DocumentSnapshot): Conversation {
        val participants = (d.get("participantUids") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val rawProfiles = d.get("participantProfiles") as? Map<*, *> ?: emptyMap<Any, Any>()
        val profiles = rawProfiles.entries.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            val m = v as? Map<*, *> ?: return@mapNotNull null
            key to ConversationParticipantProfile(
                uid = m["uid"] as? String ?: key,
                username = m["username"] as? String ?: "",
                displayName = m["displayName"] as? String ?: "Member",
                avatar = m["avatar"] as? String ?: "",
                role = m["role"] as? String ?: "Member"
            )
        }.toMap()
        val unreadRaw = d.get("unreadCounts") as? Map<*, *> ?: emptyMap<Any, Any>()
        val unread = unreadRaw.entries.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            key to ((v as? Number)?.toInt() ?: 0)
        }.toMap()
        return Conversation(
            id = d.id,
            participantUids = participants,
            participantProfiles = profiles,
            lastMessage = d.getString("lastMessage") ?: "",
            lastSenderUid = d.getString("lastSenderUid") ?: "",
            unreadCounts = unread,
            blockedBy = (d.get("blockedBy") as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
            createdAt = d.getTimestamp("createdAt"),
            updatedAt = d.getTimestamp("updatedAt")
        )
    }
}
