package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties

enum class ShowcaseFamilyRole(val value: String, val sortOrder: Int) {
    OWNER("Owner", 0),
    HEAD_FOUNDER("Head Founder", 1),
    FOUNDER("Founder", 2),
    MANAGER("Manager", 3),
    HEAD_ADMIN("Head Admin", 4),
    ADMIN("Admin", 5),
    EDITOR("Editor", 6),
    BIGO_HOST("Bigo Host", 7);

    val displayLabel: String
        get() = if (this == BIGO_HOST) "Official Host" else value

    companion object {
        fun fromString(raw: String?): ShowcaseFamilyRole =
            entries.firstOrNull { it.value.equals(raw, ignoreCase = true) } ?: BIGO_HOST
    }
}

@Keep
@IgnoreExtraProperties
data class LeadershipRosterEntry(
    val id: String = "",
    val name: String = "",
    val role: String = "Bigo Host",
    val specialty: String = "",
    val bio: String = "",
    val avatarUrl: String = "",
    val bigoId: String = "",
    val sortOrder: Int = 99,
    val updatedAt: Timestamp? = null
)

data class OfficialRuleItem(
    val number: String,
    val title: String,
    val points: List<String>
)

data class ViolationTier(
    val offense: String,
    val penalty: String,
    val tone: String
)

data class AttendanceDay(
    val shortLabel: String,
    val fullLabel: String,
    val isFreeDay: Boolean
)

data class FamilyRosterMember(
    val id: String,
    val rankIndex: Int,
    val name: String,
    val displayIgn: String,
    val roleOverline: String = "",
    val badge: String = "",
    val combatPoints: Int = 0,
    val crestLevel: Int = 1
)
