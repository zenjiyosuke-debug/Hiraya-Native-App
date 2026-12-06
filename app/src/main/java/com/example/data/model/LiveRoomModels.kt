package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName

enum class LiveRoomType(val value: String, val label: String, val defaultMaxSeats: Int) {
    STANDARD_LIVE("standard_live", "Live", 0),
    MULTI_GUEST("multi_guest", "Multi-guest", 5),
    VOICE("voice", "Voice Room", 9),
    VIDEO("video", "Video Room", 4),
    GAME_LIVE("game_live", "Game Live", 0),
    CAMERA("camera", "Solo Camera", 0);

    val isVoiceOnly: Boolean get() = this == VOICE
    val isSolo: Boolean get() = this == STANDARD_LIVE || this == CAMERA || this == GAME_LIVE
    val isParty: Boolean get() = this == MULTI_GUEST || this == VOICE || this == VIDEO

    companion object {
        fun fromString(raw: String?): LiveRoomType =
            entries.firstOrNull { it.value == raw } ?: STANDARD_LIVE
    }
}

@Keep
@IgnoreExtraProperties
data class LiveRoomSetupConfig(
    val themeId: String = "hiraya_royal",
    val backgroundId: String = "home_bg",
    val multiGuestLayout: String = "asymmetric",
    val audioLayout: String = "audio_9_standard",
    val micDecorId: String = "plus",
    val voiceWaveId: String = "violet_pulse",
    val seatJoinMode: String = "open",
    val announcement: String = "",
    val hashtags: List<String> = emptyList(),
    val selectedGame: String = ""
) {
    val baseThemeId: String
        get() = themeId.substringBefore("|").ifBlank { "hiraya_royal" }

    val partnerSeatStyle: String
        get() = when (val explicit = themeId.substringAfter("|", "")) {
            "none", "pink_heart", "white_ecg" -> explicit
            else -> when (baseThemeId) {
                "mysterious", "date" -> "pink_heart"
                "harmony", "twilight" -> "white_ecg"
                else -> "none"
            }
        }

    fun withThemeAndPartner(newBaseThemeId: String = baseThemeId, newPartnerStyle: String = partnerSeatStyle): LiveRoomSetupConfig {
        val cleanBase = newBaseThemeId.substringBefore("|").ifBlank { "hiraya_royal" }.take(26)
        val cleanPartner = if (newPartnerStyle in setOf("none", "pink_heart", "white_ecg")) newPartnerStyle else "none"
        return copy(themeId = "$cleanBase|$cleanPartner")
    }

    fun toCoreMap(): Map<String, Any> = buildMap {
        put("themeId", themeId.take(40))
        put("backgroundId", backgroundId.take(48))
        put("multiGuestLayout", if (multiGuestLayout == "equal") "equal" else "asymmetric")
        put(
            "audioLayout",
            audioLayout.takeIf {
                it in setOf("audio_9_standard", "audio_9_pyramid", "audio_9_circle", "audio_12_classic")
            } ?: "audio_9_standard"
        )
        put("micDecorId", micDecorId.takeIf { it in setOf("plus", "sofa", "heart", "crown") } ?: "plus")
        put("voiceWaveId", voiceWaveId.take(40))
    }

    fun toMap(): Map<String, Any> = buildMap {
        putAll(toCoreMap())
        if (seatJoinMode == "invitation") put("seatJoinMode", "invitation")
        if (announcement.isNotBlank()) put("announcement", announcement.take(280))
        if (hashtags.isNotEmpty()) put("hashtags", hashtags.take(8).map { it.take(36) })
        if (selectedGame.isNotBlank()) put("selectedGame", selectedGame.take(80))
    }
}

@Keep
data class BeautyAdjustState(
    val slimFace: Int = 0,
    val noseSlim: Int = 0,
    val eyeEnlarge: Int = 0,
    val skinSmooth: Int = 0,
    val skinBright: Int = 0,
    val lipstick: Int = 0
) {
    val hasAnyAdjustment: Boolean
        get() = slimFace > 0 || noseSlim > 0 || eyeEnlarge > 0 || skinSmooth > 0 || skinBright > 0 || lipstick > 0
}

data class HostInitialLiveMedia(
    val cameraEnabled: Boolean = true,
    val micEnabled: Boolean = true,
    val useFrontCamera: Boolean = true,
    val filterId: String = "none",
    val fillLightMode: String = "off",
    val effectId: String = "none",
    val beautyAdjust: BeautyAdjustState = BeautyAdjustState()
)

@Keep
@IgnoreExtraProperties
data class LiveRoomYouTubeState(
    val videoId: String = "",
    val title: String = "",
    val channelTitle: String = "",
    val thumbnailUrl: String = "",
    val startedByUid: String = "",
    @get:PropertyName("isPlaying") @PropertyName("isPlaying")
    val isPlaying: Boolean = true,
    val startedAtMs: Long = 0L,
    val positionMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class LiveRoom(
    val id: String = "",
    val title: String = "",
    val roomType: String = "standard_live",
    val hostUid: String = "",
    val hostName: String = "",
    val hostAvatar: String = "",
    val hostBigoId: String = "",
    val maxSeats: Int = 0,
    val lockedSeats: List<Int> = emptyList(),
    val accessMode: String = "public",
    @get:PropertyName("isRestricted") @PropertyName("isRestricted")
    val isRestricted: Boolean = false,
    @get:PropertyName("isActive") @PropertyName("isActive")
    val isActive: Boolean = true,
    val coverUrl: String = "",
    val category: String = "All",
    val activeEventTitle: String = "",
    val setupConfig: LiveRoomSetupConfig? = null,
    val pkBattleId: String = "",
    val diamondScore: Int = 0,
    @get:PropertyName("heat_score") @PropertyName("heat_score")
    val heatScore: Int = 0,
    val heartCount: Int = 0,
    val peakViewers: Int = 0,
    val adminIds: List<String> = emptyList(),
    val hostNetworkStatus: String = "stable",
    val youtubeVideo: LiveRoomYouTubeState? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val typeEnum: LiveRoomType get() = LiveRoomType.fromString(roomType)
    val seatJoinMode: String get() = setupConfig?.seatJoinMode ?: "open"
    val isInvitationMode: Boolean get() = seatJoinMode == "invitation"
}

@Keep
@IgnoreExtraProperties
data class LiveRoomSeat(
    val id: String = "",
    val roomId: String = "",
    val seatIndex: Int = 0,
    val uid: String = "",
    val username: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val bigoId: String = "",
    val familyRole: String = "Member",
    @get:PropertyName("isCameraOn") @PropertyName("isCameraOn")
    val isCameraOn: Boolean = false,
    @get:PropertyName("isMicOn") @PropertyName("isMicOn")
    val isMicOn: Boolean = true,
    val networkStatus: String = "stable",
    val joinedAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveRoomViewer(
    val uid: String = "",
    val roomId: String = "",
    val username: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val bigoId: String = "",
    val familyRole: String = "Member",
    val familyName: String = "",
    val userLevel: Int = 1,
    val vipLevel: Int = 0,
    @get:PropertyName("isVerifiedBadge") @PropertyName("isVerifiedBadge")
    val isVerifiedBadge: Boolean = false,
    val joinedAt: Timestamp? = null,
    val lastSeenAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveRoomMessage(
    val id: String = "",
    val roomId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderAvatar: String = "",
    val senderRole: String = "Member",
    val text: String = "",
    val type: String = "chat",
    val giftId: String = "",
    val giftIcon: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveSeatRequest(
    val uid: String = "",
    val roomId: String = "",
    val username: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val requestMode: String = "voice",
    val status: String = "pending",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveSeatReaction(
    val uid: String = "",
    val roomId: String = "",
    val seatIndex: Int = -1,
    val emojiId: String = "",
    val displayName: String = "",
    val nonce: Long = 0L,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveParticipantMediaState(
    val uid: String = "",
    val roomId: String = "",
    val seatIndex: Int = -1,
    @get:PropertyName("isCameraOn") @PropertyName("isCameraOn")
    val isCameraOn: Boolean = false,
    @get:PropertyName("isMicOn") @PropertyName("isMicOn")
    val isMicOn: Boolean = false,
    val displayName: String = "",
    val avatarUrl: String = "",
    val nonce: Long = 0L,
    val updatedAtMs: Long = 0L,
    val isHostOverride: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class RoomDailyTaskDoc(
    val dateKey: String = "",
    val roomId: String = "",
    val hostUid: String = "",
    val beansReceived: Int = 0,
    val uniqueGiversCount: Int = 0,
    val uniqueGuestsCount: Int = 0,
    val heartCount: Int = 0,
    val hostRewardClaimed: Boolean = false,
    val participantClaimsCount: Int = 0
)

@Keep
@IgnoreExtraProperties
data class PkBattle(
    val id: String = "",
    val challengerRoomId: String = "",
    val challengerUid: String = "",
    val challengerName: String = "",
    val challengerAvatar: String = "",
    val challengerScore: Int = 0,
    val opponentRoomId: String = "",
    val opponentUid: String = "",
    val opponentName: String = "",
    val opponentAvatar: String = "",
    val opponentScore: Int = 0,
    val status: String = "pending",
    val durationSec: Int = 180,
    val startedAtMs: Long = 0L,
    val endsAtMs: Long = 0L,
    val winnerUid: String = "",
    val createdAtIso: String = ""
)

enum class DiscoveryTab(val label: String) {
    FOLLOW("Follow"),
    POPULAR("Popular"),
    FEATURED("Featured"),
    PK("PK"),
    EXPLORE("Explore"),
    NEARBY("Nearby")
}

enum class DiscoveryCategory(val label: String) {
    ALL("All"),
    MUSIC("Music"),
    CHAT("Chat"),
    GAMING("Gaming"),
    PK("PK")
}

data class CountryItem(
    val code: String,
    val name: String,
    val flagEmoji: String
)
