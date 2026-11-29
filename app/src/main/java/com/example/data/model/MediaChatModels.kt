package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName

enum class MediaReactionKey(val key: String, val emoji: String, val label: String) {
    FIRE("fire", "\uD83D\uDD25", "Fire"),
    HEART("heart", "\uD83D\uDC9C", "Love"),
    CROWN("crown", "\uD83D\uDC51", "Crown"),
    LAUGH("laugh", "\uD83D\uDE02", "Haha"),
    CLAP("clap", "\uD83D\uDC4F", "Clap");

    companion object {
        fun fromKey(raw: String?): MediaReactionKey? =
            entries.firstOrNull { it.key == raw }
    }
}

@Keep
@IgnoreExtraProperties
data class MediaPost(
    val id: String = "",
    val authorUid: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val authorAvatar: String = "",
    val authorRole: String = "Member",
    val caption: String = "",
    val imageUrl: String = "",
    val videoUrl: String = "",
    val reactions: Map<String, String> = emptyMap(),
    val commentCount: Int = 0,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MediaComment(
    val id: String = "",
    val postId: String = "",
    val authorUid: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val authorAvatar: String = "",
    val authorRole: String = "Member",
    val text: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroupMessage(
    val id: String = "",
    val senderUid: String = "",
    val senderUsername: String = "",
    val senderDisplayName: String = "",
    val senderAvatar: String = "",
    val senderRole: String = "Member",
    val text: String = "",
    val imageUrl: String = "",
    val videoUrl: String = "",
    val replyToId: String = "",
    val replyToSender: String = "",
    val replyToText: String = "",
    @get:PropertyName("isDeleted") @PropertyName("isDeleted")
    val isDeleted: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ConversationParticipantProfile(
    val uid: String = "",
    val username: String = "",
    val displayName: String = "",
    val avatar: String = "",
    val role: String = "Member"
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    val id: String = "",
    val participantUids: List<String> = emptyList(),
    val participantProfiles: Map<String, ConversationParticipantProfile> = emptyMap(),
    val lastMessage: String = "",
    val lastSenderUid: String = "",
    val unreadCounts: Map<String, Int> = emptyMap(),
    val blockedBy: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DirectMessage(
    val id: String = "",
    val participantUids: List<String> = emptyList(),
    val senderUid: String = "",
    val text: String = "",
    val imageUrl: String = "",
    val videoUrl: String = "",
    @get:PropertyName("isDeleted") @PropertyName("isDeleted")
    val isDeleted: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)
