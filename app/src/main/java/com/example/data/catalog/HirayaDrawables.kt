package com.example.data.catalog

import com.example.R

object HirayaDrawables {
    fun resolveLocalDrawable(urlOrKey: String): Int? {
        val key = urlOrKey.lowercase()
        return when {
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
