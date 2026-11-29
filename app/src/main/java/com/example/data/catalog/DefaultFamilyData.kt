package com.example.data.catalog

import com.example.R
import com.example.data.model.AttendanceDay
import com.example.data.model.LeadershipRosterEntry
import com.example.data.model.OfficialRuleItem
import com.example.data.model.ViolationTier

object DefaultFamilyData {
    val OWNER_MEMBER = LeadershipRosterEntry(
        id = "member-owner-1",
        name = "Sakura",
        role = "Owner",
        specialty = "Platform Owner & Official Host",
        bio = "Platform Owner and Official Creator Host of HIRAYA.",
        avatarUrl = "drawable://leader_sakura",
        bigoId = "100250026",
        sortOrder = 0
    )

    val ROLE_HOLDERS = listOf(
        LeadershipRosterEntry(
            id = "member-headfounder-yuri",
            name = "Yuri",
            role = "Head Founder",
            specialty = "Head Founder & Official Host",
            bio = "Head Founder and Official Creator Host of HIRAYA.",
            avatarUrl = "drawable://leader_yuri",
            bigoId = "100140882",
            sortOrder = 1
        ),
        LeadershipRosterEntry(
            id = "member-founder-ken",
            name = "Ken",
            role = "Founder",
            specialty = "HIRAYA Community Founder",
            bio = "Founder of HIRAYA Community.",
            avatarUrl = "drawable://leader_ken",
            bigoId = "100391405",
            sortOrder = 2
        ),
        LeadershipRosterEntry(
            id = "member-manager-master",
            name = "Master",
            role = "Manager",
            specialty = "HIRAYA Talent Manager",
            bio = "Official Manager coordinating PK battles, creator schedules, and live host operations for HIRAYA.",
            avatarUrl = "drawable://leader_master",
            bigoId = "782614935",
            sortOrder = 3
        ),
        LeadershipRosterEntry(
            id = "member-admin-gaizer",
            name = "Gaizer",
            role = "Head Admin",
            specialty = "Head Admin & Official Host",
            bio = "Head Admin and Official Creator Host of HIRAYA.",
            avatarUrl = "drawable://leader_gaizer",
            bigoId = "100482719",
            sortOrder = 4
        ),
        LeadershipRosterEntry(
            id = "member-admin-zai",
            name = "Zai",
            role = "Admin",
            specialty = "HIRAYA Community Admin",
            bio = "Official Community Admin of HIRAYA.",
            avatarUrl = "drawable://leader_zai",
            bigoId = "100573624",
            sortOrder = 5
        ),
        LeadershipRosterEntry(
            id = "member-editor-kazuto",
            name = "Kazuto",
            role = "Editor",
            specialty = "Creative & Visual Designer",
            bio = "Official Creative Editor crafting custom overlays, banners, and avatars for HIRAYA.",
            avatarUrl = "drawable://leader_kazuto",
            bigoId = "100201018",
            sortOrder = 6
        ),
        LeadershipRosterEntry(
            id = "member-host-mac",
            name = "Mac",
            role = "Bigo Host",
            specialty = "Official HIRAYA Host",
            bio = "Official Live Creator & Host of HIRAYA.",
            avatarUrl = "drawable://leader_mac",
            bigoId = "100649203",
            sortOrder = 7
        ),
        LeadershipRosterEntry(
            id = "member-host-henyo",
            name = "Henyo",
            role = "Bigo Host",
            specialty = "Official HIRAYA Host",
            bio = "Official Live Creator & Host of HIRAYA.",
            avatarUrl = "drawable://leader_henyo",
            bigoId = "100720041",
            sortOrder = 8
        )
    )

    val OFFICIAL_RULES = listOf(
        OfficialRuleItem(
            "01",
            "Respect",
            listOf(
                "Respect everyone — owner, admins, hosts, and members.",
                "No disrespect, backstabbing, or bringing drama inside HIRAYA."
            )
        ),
        OfficialRuleItem(
            "02",
            "Be Open (Communication Is Key)",
            listOf(
                "If there is an issue, speak directly to the owner or admin.",
                "Do not bottle up issues or spread negativity to others."
            )
        ),
        OfficialRuleItem(
            "03",
            "No to Sensitivity / Drama",
            listOf(
                "Do not get offended or sulk over minor matters.",
                "Be mature and learn how to handle feedback and corrections."
            )
        ),
        OfficialRuleItem(
            "04",
            "Consistency & Activeness",
            listOf(
                "Treat HIRAYA as a real community — stay consistent with your streams and commitments.",
                "Stay active in streams, group chats, and events."
            )
        ),
        OfficialRuleItem(
            "05",
            "No Unauthorized Changes",
            listOf(
                "Maintain your official HIRAYA badge, avatar frame, and verified profile integrity.",
                "Coordinate official role or tag updates with leadership."
            )
        ),
        OfficialRuleItem(
            "06",
            "Relationship Rule",
            listOf(
                "Do not enter a relationship if you cannot handle it properly.",
                "No drama, jealousy, or arguments that could affect the community."
            )
        ),
        OfficialRuleItem(
            "07",
            "Loyalty",
            listOf(
                "Be transparent and respectful with host schedules and community commitments.",
                "Respect the HIRAYA community you belong to."
            )
        ),
    )

    val VIOLATION_TIERS = listOf(
        ViolationTier("1st Offense", "Warning", "warning"),
        ViolationTier("2nd Offense", "Suspension", "suspension"),
        ViolationTier("3rd Offense", "Removal from HIRAYA", "removal")
    )

    const val QUOTA_POLICY_INTRO =
        "Please take your PKs and Quotas seriously. Not everyone will always be able to cover for PKs you miss. We all have responsibilities, so please do your part."

    val QUOTA_POLICY_POINTS = listOf(
        "Be active and make sure to complete your required live activity.",
        "Make sure to attend your assigned PKs.",
        "Ensure that you have a stable and reliable internet connection.",
        "Please cooperate and follow the arranged PK agreements. Do not be irresponsible when it is your turn."
    )

    val QUOTA_REMINDERS = listOf(
        "You may not realize how much effort and stress our manager goes through just to arrange and coordinate your PKs. It is unfair when the manager puts in the effort organizing everything, only for some hosts not to show up.",
        "Please understand that your absence does not just affect you; it also affects the manager and the entire team.",
        "Let us practice Responsibility, Cooperation, and Respect for everyone’s effort."
    )

    val ATTENDANCE_DAYS = listOf(
        AttendanceDay("MON", "Monday", false),
        AttendanceDay("TUE", "Tuesday", false),
        AttendanceDay("WED", "Wednesday", false),
        AttendanceDay("THU", "Thursday", false),
        AttendanceDay("FRI", "Friday", false),
        AttendanceDay("SAT", "Saturday", true),
        AttendanceDay("SUN", "Sunday", true),
    )

    fun resolveLocalDrawable(urlOrKey: String): Int? {
        val key = urlOrKey.lowercase()
        return when {
            "sakura" in key -> R.drawable.leader_sakura
            "yuri" in key -> R.drawable.leader_yuri
            "ken" in key -> R.drawable.leader_ken
            "master" in key -> R.drawable.leader_master
            "gaizer" in key -> R.drawable.leader_gaizer
            "zai" in key -> R.drawable.leader_zai
            "kazuto" in key -> R.drawable.leader_kazuto
            "mac" in key -> R.drawable.leader_mac
            "henyo" in key -> R.drawable.leader_henyo
            "hero-banner-v2" in key || "hero_banner_1" in key -> R.drawable.hiraya_hero_banner_1
            "slide2" in key || "hero_banner_2" in key -> R.drawable.hiraya_hero_banner_2
            "slide3" in key || "hero_banner_3" in key -> R.drawable.hiraya_hero_banner_3
            "slide4" in key || "hero_banner_4" in key -> R.drawable.hiraya_hero_banner_4
            "login-hero" in key || "login_hero" in key -> R.drawable.hiraya_login_hero
            "home-bg" in key || "home_bg" in key -> R.drawable.hiraya_home_bg
            "theme_date" in key || key == "date" -> R.drawable.theme_date
            "theme_harmony" in key || key == "harmony" -> R.drawable.theme_harmony
            "theme_mysterious" in key || key == "mysterious" -> R.drawable.theme_mysterious
            "theme_olympic" in key || key == "olympic_games" -> R.drawable.theme_olympic_games
            "theme_sing" in key || key == "sing" -> R.drawable.theme_sing
            "theme_twilight" in key || key == "twilight" -> R.drawable.theme_twilight
            else -> null
        }
    }
}
