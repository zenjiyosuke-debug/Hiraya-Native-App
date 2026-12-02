package com.example.data.catalog

import com.example.data.model.CountryItem
import com.example.data.model.DiamondPackage
import com.example.data.model.HirayaEvent
import com.example.data.model.MissionItem
import com.example.data.model.VirtualGiftItem

object HirayaCatalogs {
    val DEFAULT_DIAMOND_PACKAGES = listOf(
        DiamondPackage("pkg_70", "Starter Pack", 70, 0, 50, 5000),
        DiamondPackage("pkg_350", "Fan Pack", 350, 0, 200, 20000, "Popular"),
        DiamondPackage("pkg_700", "Creator Support", 700, 0, 350, 35000),
        DiamondPackage("pkg_1500", "Royal Pack", 1500, 0, 700, 70000, "Best Value"),
        DiamondPackage("pkg_3500", "Crown Elite", 3500, 0, 1500, 150000),
        DiamondPackage("pkg_7000", "HIRAYA Majesty", 7000, 0, 2500, 250000, "VIP Choice"),
    )

    val DEFAULT_VIRTUAL_GIFTS = listOf(
        VirtualGiftItem("gift_rose", "Pinoy Rose", "\uD83C\uDF39", 10, 7, "classic", "sparkle"),
        VirtualGiftItem("gift_heart", "Kilig Heart", "\uD83D\uDC9C", 25, 18, "classic", "sparkle"),
        VirtualGiftItem("gift_mic", "Golden Mic", "\uD83C\uDFA4", 50, 35, "classic", "burst"),
        VirtualGiftItem("gift_rose_bouquet", "Rose Bouquet", "\uD83D\uDC90", 99, 70, "premium", "burst"),
        VirtualGiftItem("gift_star", "Lucky Star", "\uD83C\uDF1F", 120, 85, "premium", "burst"),
        VirtualGiftItem("gift_perfume", "Manila Glam", "\u2728", 300, 210, "premium", "burst"),
        VirtualGiftItem("gift_crown", "HIRAYA Crown", "\uD83D\uDC51", 700, 500, "royal", "crown"),
        VirtualGiftItem("gift_castle", "Emerald Palace", "\uD83C\uDFF0", 1500, 1050, "royal", "crown"),
        VirtualGiftItem("gift_supercar", "Super Car", "\uD83C\uDFCE\uFE0F", 2500, 1750, "royal", "crown"),
    )

    val DEFAULT_MISSIONS = listOf(
        MissionItem(
            id = "daily_live_watch",
            title = "Watch Live for 30 min",
            description = "Join any HIRAYA Live, Voice, or Video Room and support local creators.",
            rewardDiamonds = 50,
            rewardXp = 120,
            targetCount = 30,
            category = "daily"
        ),
        MissionItem(
            id = "daily_send_gifts",
            title = "Send 3 Gifts",
            description = "Show love in any live room or creator profile by sending virtual gifts.",
            rewardDiamonds = 100,
            rewardXp = 250,
            targetCount = 3,
            category = "daily"
        ),
        MissionItem(
            id = "weekly_follow_creators",
            title = "Follow 5 Creators",
            description = "Build your HIRAYA feed by following rising Filipino hosts.",
            rewardDiamonds = 50,
            rewardXp = 150,
            targetCount = 5,
            category = "weekly"
        ),
        MissionItem(
            id = "creator_go_live",
            title = "Host a HIRAYA Room",
            description = "Start a Live, Multi-guest, Voice, or Video room to connect with viewers.",
            rewardDiamonds = 80,
            rewardXp = 300,
            targetCount = 1,
            category = "creator"
        ),
    )

    val DEFAULT_EVENTS = listOf(
        HirayaEvent(
            id = "evt_lucky_star",
            title = "Lucky Star Festival",
            subtitle = "Special Event · Win Big Rewards & Top Creator Spotlights",
            badge = "Special Event",
            endsAtLabel = "2d 12h 30m",
            rewardHighlight = "Lucky Star Badge + Diamond Bonus",
            active = true,
            bannerUrl = "drawable://hiraya_hero_banner_1",
            bannerUrls = listOf("drawable://hiraya_hero_banner_1", "drawable://hiraya_hero_banner_2")
        ),
        HirayaEvent(
            id = "evt_manila_voices",
            title = "Boses ng HIRAYA",
            subtitle = "Weekly Acoustic & Chill Voice Room Showcase",
            badge = "Voice Room",
            endsAtLabel = "5d 08h",
            rewardHighlight = "VIP 30-Day Crest + Homepage Pin",
            active = true,
            bannerUrl = "drawable://hiraya_hero_banner_3",
            bannerUrls = listOf("drawable://hiraya_hero_banner_3", "drawable://hiraya_hero_banner_4")
        ),
    )

    val DISCOVERY_COUNTRIES = listOf(
        CountryItem("ALL", "All Regions", "\uD83C\uDF0F"),
        CountryItem("PH", "Philippines", "\uD83C\uDDF5\uD83C\uDDED"),
        CountryItem("SG", "Singapore", "\uD83C\uDDF8\uD83C\uDDEC"),
        CountryItem("MY", "Malaysia", "\uD83C\uDDF2\uD83C\uDDFE"),
        CountryItem("JP", "Japan", "\uD83C\uDDEF\uD83C\uDDF5"),
        CountryItem("KR", "South Korea", "\uD83C\uDDF0\uD83C\uDDF7"),
        CountryItem("US", "United States", "\uD83C\uDDFA\uD83C\uDDF8"),
        CountryItem("AE", "UAE", "\uD83C\uDDE6\uD83C\uDDEA"),
        CountryItem("CA", "Canada", "\uD83C\uDDE8\uD83C\uDDE6"),
        CountryItem("AU", "Australia", "\uD83C\uDDE6\uD83C\uDDFA"),
        CountryItem("TW", "Taiwan", "\uD83C\uDDF9\uD83C\uDDFC"),
        CountryItem("TH", "Thailand", "\uD83C\uDDF9\uD83C\uDDED"),
    )

    val PH_CITIES = listOf(
        "Metro Manila",
        "Quezon City",
        "Makati",
        "Taguig / BGC",
        "Cebu City",
        "Davao City",
        "Iloilo City",
        "Baguio",
        "Pampanga",
        "Cagayan de Oro",
        "Bacolod"
    )

    data class LiveThemePreset(
        val id: String,
        val name: String,
        val drawableKey: String,
        val defaultMicDecorId: String = "heart",
        val defaultAudioLayout: String = "audio_9_standard",
        val defaultVoiceWaveId: String = "violet_pulse",
        val defaultPartnerSeatStyle: String = "none"
    )

    val LIVE_THEMES = listOf(
        LiveThemePreset("hiraya_royal", "Default", "home_bg", "plus", "audio_9_standard", "aqua_ring", "none"),
        LiveThemePreset("olympic_games", "Olympic Games", "theme_olympic_games", "heart", "audio_9_standard", "sky_equalizer", "none"),
        LiveThemePreset("mysterious", "Mysterious", "theme_mysterious", "sofa", "audio_9_circle", "pink_neon", "white_ecg"),
        LiveThemePreset("harmony", "Harmony", "theme_harmony", "heart", "audio_9_pyramid", "gold_halo", "white_ecg"),
        LiveThemePreset("twilight", "Twilight", "theme_twilight", "heart", "audio_9_pyramid", "aqua_ring", "white_ecg"),
        LiveThemePreset("sing", "Sing", "theme_sing", "heart", "audio_12_classic", "violet_pulse", "none"),
        LiveThemePreset("date", "Date", "theme_date", "heart", "audio_9_pyramid", "pink_neon", "pink_heart"),
    )

    val VOICE_LAYOUTS = listOf(
        "audio_9_standard" to "Standard Grid",
        "audio_9_pyramid" to "Partner Stage",
        "audio_9_circle" to "Heart Diamond",
        "audio_12_classic" to "Center Stage"
    )

    val MIC_DECORS = listOf(
        "plus" to "Circle +",
        "sofa" to "Sofa +",
        "heart" to "Heart +"
    )

    val VOICE_WAVES = listOf(
        "aqua_ring" to "Aqua Ring",
        "sky_equalizer" to "Sky Equalizer",
        "violet_pulse" to "Violet Pulse",
        "amber_flame" to "Amber Flame",
        "gold_halo" to "Champagne Gold",
        "sunset_crimson" to "Sunset Crimson",
        "pink_neon" to "Pink Neon",
        "cosmic_star" to "Cosmic Star",
        "ruby_velvet" to "Ruby Velvet",
        "gold_crown_halo" to "Royal Crown"
    )

    val GAMES_LIST = listOf(
        "Mobile Legends: Bang Bang",
        "Valorant",
        "Call of Duty Mobile",
        "Honor of Kings",
        "Genshin Impact",
        "Roblox Hangout"
    )
}
