package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName

enum class CommunityRole(val value: String, val priority: Int) {
    OWNER("Owner", 0),
    HEAD_FOUNDER("Head Founder", 1),
    FOUNDER("Founder", 2),
    MANAGER("Manager", 3),
    MEMBER("Member", 4);

    val isAdminRole: Boolean
        get() = this != MEMBER

    companion object {
        fun fromString(raw: String?): CommunityRole =
            entries.firstOrNull { it.value.equals(raw, ignoreCase = true) } ?: MEMBER
    }
}

enum class AccountStatus(val value: String) {
    PENDING("pending"),
    APPROVED("approved"),
    REJECTED("rejected"),
    SUSPENDED("suspended");

    companion object {
        fun fromString(raw: String?): AccountStatus =
            entries.firstOrNull { it.value.equals(raw, ignoreCase = true) } ?: APPROVED
    }
}

@Keep
@IgnoreExtraProperties
data class SocialLinks(
    val facebook: String = "",
    val tiktok: String = "",
    val instagram: String = "",
    val bigo: String = ""
) {
    fun toMap(): Map<String, Any> = buildMap {
        if (facebook.isNotBlank()) put("facebook", facebook.take(200))
        if (tiktok.isNotBlank()) put("tiktok", tiktok.take(200))
        if (instagram.isNotBlank()) put("instagram", instagram.take(200))
        if (bigo.isNotBlank()) put("bigo", bigo.take(200))
    }
}

@Keep
@IgnoreExtraProperties
data class NotificationPrefs(
    val groupChat: Boolean = true,
    val directMessages: Boolean = true,
    val announcements: Boolean = true,
    val pushEnabled: Boolean = false
) {
    fun toMap(): Map<String, Any> = mapOf(
        "groupChat" to groupChat,
        "directMessages" to directMessages,
        "announcements" to announcements,
        "pushEnabled" to pushEnabled
    )
}

@Keep
@IgnoreExtraProperties
data class PrivacyPrefs(
    val showOnlineStatus: Boolean = true,
    val allowDmsFromEveryone: Boolean = true,
    val showGiftsReceived: Boolean = true
) {
    fun toMap(): Map<String, Any> = mapOf(
        "showOnlineStatus" to showOnlineStatus,
        "allowDmsFromEveryone" to allowDmsFromEveryone,
        "showGiftsReceived" to showGiftsReceived
    )
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    val uid: String = "",
    val email: String = "",
    val username: String = "",
    val usernameLower: String = "",
    val displayName: String = "",
    val bigoId: String = "",
    val bigoIdLower: String = "",
    val hirayaId: String = "",
    val profilePicture: String = "",
    val coverPhoto: String = "",
    val bio: String = "",
    val familyRole: String = "Member",
    val accountStatus: String = "approved",
    @get:PropertyName("isMuted") @PropertyName("isMuted")
    val isMuted: Boolean = false,
    val socialLinks: SocialLinks = SocialLinks(),
    val notificationPrefs: NotificationPrefs = NotificationPrefs(),
    val fcmTokens: List<String> = emptyList(),
    val blockedUids: List<String> = emptyList(),
    val vipLevel: Int = 0,
    val userLevel: Int = 1,
    val xp: Int = 0,
    @get:PropertyName("isVerifiedBadge") @PropertyName("isVerifiedBadge")
    val isVerifiedBadge: Boolean = false,
    @get:PropertyName("isCreatorBadge") @PropertyName("isCreatorBadge")
    val isCreatorBadge: Boolean = false,
    val country: String = "Philippines",
    val city: String = "",
    val familyName: String = "",
    val gender: String = "",
    val birthdate: String = "",
    val age: Int? = null,
    val height: String = "",
    val weight: String = "",
    val hobbies: List<String> = emptyList(),
    val privacyPrefs: PrivacyPrefs = PrivacyPrefs(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
    val lastActive: Timestamp? = null
) {
    val roleEnum: CommunityRole get() = CommunityRole.fromString(familyRole)
    val statusEnum: AccountStatus get() = AccountStatus.fromString(accountStatus)
    val resolvedHirayaId: String get() = hirayaId.ifBlank { bigoId }
}

@Keep
@IgnoreExtraProperties
data class MemberDirectoryProfile(
    val uid: String = "",
    val username: String = "",
    val usernameLower: String = "",
    val displayName: String = "",
    val bigoId: String = "",
    val bigoIdLower: String = "",
    val hirayaId: String = "",
    val profilePicture: String = "",
    val coverPhoto: String = "",
    val bio: String = "",
    val familyRole: String = "Member",
    val accountStatus: String = "approved",
    @get:PropertyName("isMuted") @PropertyName("isMuted")
    val isMuted: Boolean = false,
    val socialLinks: SocialLinks = SocialLinks(),
    @get:PropertyName("isOnline") @PropertyName("isOnline")
    val isOnline: Boolean = false,
    val vipLevel: Int = 0,
    val userLevel: Int = 1,
    val xp: Int = 0,
    @get:PropertyName("isVerifiedBadge") @PropertyName("isVerifiedBadge")
    val isVerifiedBadge: Boolean = false,
    @get:PropertyName("isCreatorBadge") @PropertyName("isCreatorBadge")
    val isCreatorBadge: Boolean = false,
    val country: String = "Philippines",
    val city: String = "",
    val familyName: String = "",
    val gender: String = "",
    val age: Int? = null,
    val height: String = "",
    val weight: String = "",
    val hobbies: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
    val lastActive: Timestamp? = null
) {
    val roleEnum: CommunityRole get() = CommunityRole.fromString(familyRole)
    val resolvedHirayaId: String get() = hirayaId.ifBlank { bigoId }
}

@Keep
@IgnoreExtraProperties
data class FollowRelation(
    val id: String = "",
    val followerUid: String = "",
    val targetUid: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "general",
    val pinned: Boolean = false,
    val authorUid: String = "",
    val authorName: String = "",
    val authorRole: String = "Member",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    val id: String = "",
    val recipientUid: String = "",
    val senderUid: String = "",
    val type: String = "announcement",
    val title: String = "",
    val body: String = "",
    val linkSection: String = "",
    val linkTargetId: String = "",
    val read: Boolean = false,
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationReport(
    val id: String = "",
    val reporterUid: String = "",
    val reporterUsername: String = "",
    val targetUid: String = "",
    val targetLabel: String = "",
    val targetType: String = "member",
    val targetId: String = "",
    val reason: String = "",
    val status: String = "open",
    val adminNote: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)
