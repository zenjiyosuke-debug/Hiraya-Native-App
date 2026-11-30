package com.example.data.catalog

import com.example.R
import com.example.data.model.LiveRoom

object HirayaDrawables {
    fun resolveLocalDrawable(urlOrKey: String): Int? {
        val key = urlOrKey.lowercase()
        return when {
            "hero-banner-v2" in key || "hero_banner_1" in key -> R.drawable.hiraya_hero_banner_1
            "slide2" in key || "hero_banner_2" in key -> R.drawable.hiraya_hero_banner_2
            "slide3" in key || "hero_banner_3" in key -> R.drawable.hiraya_hero_banner_3
            "slide4" in key || "hero_banner_4" in key -> R.drawable.hiraya_hero_banner_4
            "login-hero" in key || "login_hero" in key -> R.drawable.hiraya_login_hero
            "home-bg" in key ||
                "home_bg" in key ||
                "hiraya_royal" in key ||
                "hiraya_stage" in key ||
                "theme_twilight" in key ||
                key == "twilight" ||
                "theme_harmony" in key ||
                key == "harmony" ||
                "theme_olympic" in key ||
                key == "olympic_games" -> R.drawable.hiraya_home_bg
            "theme_date" in key || key == "date" -> R.drawable.theme_date
            "theme_mysterious" in key || key == "mysterious" -> R.drawable.theme_mysterious
            "theme_sing" in key || key == "sing" -> R.drawable.theme_sing
            else -> null
        }
    }

    fun resolveStageBackgroundKey(room: LiveRoom): String {
        val bg = room.setupConfig?.backgroundId.orEmpty().trim()
        if (bg.isNotBlank() && "hero_banner" !in bg.lowercase()) {
            return bg
        }
        val theme = room.setupConfig?.themeId.orEmpty().trim()
        if (theme.isNotBlank() && "hero_banner" !in theme.lowercase()) {
            return theme
        }
        val cover = room.coverUrl.trim()
        if (cover.isNotBlank() && "hero_banner" !in cover.lowercase() && "hero-banner" !in cover.lowercase()) {
            return cover
        }
        return "drawable://hiraya_home_bg"
    }
}
