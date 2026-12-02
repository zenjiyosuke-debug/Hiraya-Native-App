package com.example.data.catalog

import com.example.R
import com.example.data.model.LiveRoom

object HirayaDrawables {
    fun resolveLocalDrawable(urlOrKey: String): Int? {
        val key = urlOrKey.lowercase()
        return when {
            "hero-banner-v2" in key || "hero_banner_1" in key -> R.drawable.img_live_cover_1_1796155464852
            "slide2" in key || "hero_banner_2" in key -> R.drawable.img_live_cover_2_1796155464963
            "slide3" in key || "hero_banner_3" in key -> R.drawable.img_live_cover_3_1796155465182
            "slide4" in key || "hero_banner_4" in key -> R.drawable.img_live_cover_4_1796155466033
            "login-hero" in key || "login_hero" in key -> R.drawable.img_header_art_1796155524328
            "home-bg" in key ||
                "home_bg" in key ||
                "hiraya_royal" in key ||
                "hiraya_stage" in key -> R.drawable.hiraya_home_bg
            "theme_twilight" in key || key == "twilight" -> R.drawable.theme_twilight
            "theme_harmony" in key || key == "harmony" -> R.drawable.theme_harmony
            "theme_olympic" in key || key == "olympic_games" -> R.drawable.theme_olympic_games
            "theme_date" in key || key == "date" -> R.drawable.theme_date
            "theme_mysterious" in key || key == "mysterious" -> R.drawable.theme_mysterious
            "theme_sing" in key || key == "sing" -> R.drawable.theme_sing
            else -> null
        }
    }

    fun resolveStageBackgroundKey(room: LiveRoom): String {
        val cover = room.coverUrl.trim()
        val isCustomUploadedCover = cover.startsWith("https://") ||
            cover.startsWith("http://") ||
            cover.startsWith("data:image/")
        if (isCustomUploadedCover) {
            return cover
        }
        val bg = room.setupConfig?.backgroundId.orEmpty().trim()
        if (bg.isNotBlank() && "hero_banner" !in bg.lowercase()) {
            return bg
        }
        val theme = room.setupConfig?.baseThemeId.orEmpty().trim()
        if (theme.isNotBlank() && "hero_banner" !in theme.lowercase()) {
            return theme
        }
        if (cover.isNotBlank() && "hero_banner" !in cover.lowercase() && "hero-banner" !in cover.lowercase()) {
            return cover
        }
        return "drawable://hiraya_home_bg"
    }
}
