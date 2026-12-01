package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

data class ExploreCountryOption(
    val id: String,
    val label: String,
    val code: String,
    val keywords: List<String>
)

object HirayaExploreCountries {
    val page1 = listOf(
        ExploreCountryOption(
            "PH",
            "Philippines",
            "PH",
            listOf("ph", "philippines", "pilipinas", "manila", "ncr", "cebu", "davao", "quezon", "makati", "cavite", "laguna", "iloilo", "baguio", "bacolod", "pampanga")
        ),
        ExploreCountryOption("SA", "Saudi Arabia", "SA", listOf("sa", "saudi", "riyadh", "jeddah", "middle east")),
        ExploreCountryOption("JP", "Japan", "JP", listOf("jp", "japan", "tokyo", "osaka")),
        ExploreCountryOption("NZ", "New Zealand", "NZ", listOf("nz", "new zealand", "auckland")),
        ExploreCountryOption("TH", "Thailand", "TH", listOf("th", "thailand", "bangkok")),
        ExploreCountryOption("LA", "Laos", "LA", listOf("la", "laos", "vientiane")),
        ExploreCountryOption("KR", "Korea", "KR", listOf("kr", "korea", "seoul", "south korea")),
        ExploreCountryOption("KH", "Cambodia", "KH", listOf("kh", "cambodia", "phnom penh"))
    )

    val page2 = listOf(
        ExploreCountryOption("US", "USA", "US", listOf("us", "usa", "united states", "america", "new york", "california")),
        ExploreCountryOption("SG", "Singapore", "SG", listOf("sg", "singapore")),
        ExploreCountryOption("AE", "UAE", "AE", listOf("ae", "uae", "dubai", "abu dhabi")),
        ExploreCountryOption("AU", "Australia", "AU", listOf("au", "australia", "sydney", "melbourne")),
        ExploreCountryOption("MY", "Malaysia", "MY", listOf("my", "malaysia", "kuala lumpur")),
        ExploreCountryOption("CA", "Canada", "CA", listOf("ca", "canada", "toronto", "vancouver")),
        ExploreCountryOption("GB", "UK", "GB", listOf("gb", "uk", "london", "britain")),
        ExploreCountryOption("ALL", "Global", "GLOBAL", listOf("global", "all", "international"))
    )

    val all = page1 + page2

    fun resolveOptionId(countryCode: String?, countryName: String?): String {
        val cleanCode = countryCode.orEmpty().trim().uppercase()
        if (cleanCode.isNotBlank()) {
            all.firstOrNull { it.id.equals(cleanCode, true) || it.code.equals(cleanCode, true) }
                ?.let { return it.id }
            if (cleanCode == "GB" || cleanCode == "UK") return "GB"
        }
        val cleanName = countryName.orEmpty().trim().lowercase()
        if (cleanName.isNotBlank()) {
            all.firstOrNull { opt ->
                opt.id != "ALL" && (
                    opt.label.equals(cleanName, true) ||
                        opt.keywords.any { kw -> matchesToken(cleanName, kw) }
                    )
            }?.let { return it.id }
        }
        return "ALL"
    }

    fun matchesCountry(
        selectedCountryId: String,
        hostCountry: String,
        hostCity: String,
        roomTitle: String,
        roomCategory: String
    ): Boolean {
        if (selectedCountryId == "ALL") return true
        val opt = all.firstOrNull { it.id.equals(selectedCountryId, ignoreCase = true) }
            ?: return true
        val normalizedHostCountry = hostCountry.trim()
        if (normalizedHostCountry.isNotBlank()) {
            if (normalizedHostCountry.equals(opt.label, ignoreCase = true) ||
                normalizedHostCountry.equals(opt.code, ignoreCase = true) ||
                normalizedHostCountry.equals(opt.id, ignoreCase = true)
            ) {
                return true
            }
            if (opt.keywords.any { kw -> matchesToken(normalizedHostCountry, kw) }) {
                return true
            }
            // Host explicitly belongs to a different country; do not misclassify via room title/category
            return false
        }
        val hay = "$hostCity $roomCategory $roomTitle"
        return opt.keywords.any { kw -> matchesToken(hay, kw) }
    }

    fun cityMatchScore(
        selectedCity: String,
        hostCity: String,
        hostCountry: String,
        roomTitle: String,
        roomCategory: String
    ): Int {
        val target = normalizeCityToken(selectedCity)
        if (target.isBlank()) return 1
        val cleanHostCity = normalizeCityToken(hostCity)
        if (cleanHostCity.isNotBlank()) {
            if (cleanHostCity == target) return 3
            if (cleanHostCity.contains(target) || target.contains(cleanHostCity)) return 2
            val metroCities = setOf(
                "metro manila", "manila", "ncr", "quezon city", "makati",
                "taguig", "bgc", "pasig", "mandaluyong", "pasay", "paranaque",
                "las pinas", "marikina", "caloocan", "muntinlupa", "san juan", "valenzuela"
            )
            if (target in metroCities && cleanHostCity in metroCities) return 1
            return 0
        }
        val fallbackHay = "$roomTitle $roomCategory $hostCountry".lowercase()
        return if (matchesToken(fallbackHay, target)) 1 else 0
    }

    private fun normalizeCityToken(raw: String): String = raw
        .trim()
        .removePrefix("City of ")
        .removePrefix("Municipality of ")
        .replace("/ BGC", "", ignoreCase = true)
        .replace(" City", "", ignoreCase = true)
        .trim()
        .lowercase()

    private fun matchesToken(text: String, keyword: String): Boolean {
        val lowerText = text.lowercase()
        val kw = keyword.trim().lowercase()
        if (kw.isEmpty()) return false
        return if (kw.length <= 3) {
            Regex("(^|[^a-z0-9])${Regex.escape(kw)}([^a-z0-9]|$)").containsMatchIn(lowerText)
        } else {
            lowerText.contains(kw)
        }
    }

    fun inferCountryCode(rawText: String?): Pair<String, String> {
        val raw = rawText.orEmpty().lowercase()
        return when {
            matchesToken(raw, "japan") || matchesToken(raw, "tokyo") || matchesToken(raw, "osaka") || matchesToken(raw, "jp") -> "JP" to "Japan"
            matchesToken(raw, "korea") || matchesToken(raw, "seoul") || matchesToken(raw, "kr") -> "KR" to "Korea"
            matchesToken(raw, "saudi") || matchesToken(raw, "riyadh") || matchesToken(raw, "jeddah") || matchesToken(raw, "sa") -> "SA" to "Saudi Arabia"
            matchesToken(raw, "singapore") || matchesToken(raw, "sg") -> "SG" to "Singapore"
            matchesToken(raw, "uae") || matchesToken(raw, "dubai") || matchesToken(raw, "abu dhabi") || matchesToken(raw, "ae") -> "AE" to "UAE"
            matchesToken(raw, "usa") || matchesToken(raw, "united states") || matchesToken(raw, "new york") || matchesToken(raw, "california") || matchesToken(raw, "us") -> "US" to "USA"
            matchesToken(raw, "australia") || matchesToken(raw, "sydney") || matchesToken(raw, "melbourne") || matchesToken(raw, "au") -> "AU" to "Australia"
            matchesToken(raw, "malaysia") || matchesToken(raw, "kuala lumpur") || matchesToken(raw, "my") -> "MY" to "Malaysia"
            matchesToken(raw, "canada") || matchesToken(raw, "toronto") || matchesToken(raw, "vancouver") || matchesToken(raw, "ca") -> "CA" to "Canada"
            matchesToken(raw, "uk") || matchesToken(raw, "london") || matchesToken(raw, "britain") || matchesToken(raw, "gb") -> "GB" to "UK"
            matchesToken(raw, "thailand") || matchesToken(raw, "bangkok") || matchesToken(raw, "th") -> "TH" to "Thailand"
            matchesToken(raw, "new zealand") || matchesToken(raw, "auckland") || matchesToken(raw, "nz") -> "NZ" to "New Zealand"
            matchesToken(raw, "laos") || matchesToken(raw, "vientiane") || matchesToken(raw, "la") -> "LA" to "Laos"
            matchesToken(raw, "cambodia") || matchesToken(raw, "phnom penh") || matchesToken(raw, "kh") -> "KH" to "Cambodia"
            matchesToken(raw, "global") || matchesToken(raw, "all") -> "GLOBAL" to "Global"
            else -> "PH" to "Philippines"
        }
    }
}

@Composable
fun CountryFlagBadge(
    code: String,
    modifier: Modifier = Modifier
) {
    val upper = code.uppercase()
    Canvas(modifier = modifier.clip(RoundedCornerShape(5.dp))) {
        val w = size.width
        val h = size.height
        when (upper) {
            "PH" -> {
                drawRect(Color(0xFF0038A8), size = Size(w, h * 0.5f))
                drawRect(Color(0xFFCE1126), topLeft = Offset(0f, h * 0.5f), size = Size(w, h * 0.5f))
                val tri = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w * 0.46f, h * 0.5f)
                    lineTo(0f, h)
                    close()
                }
                drawPath(tri, Color.White)
                val sun = Color(0xFFFCD116)
                drawCircle(sun, radius = h * 0.11f, center = Offset(w * 0.17f, h * 0.5f))
                drawCircle(sun, radius = h * 0.036f, center = Offset(w * 0.07f, h * 0.22f))
                drawCircle(sun, radius = h * 0.036f, center = Offset(w * 0.07f, h * 0.78f))
                drawCircle(sun, radius = h * 0.036f, center = Offset(w * 0.35f, h * 0.5f))
            }
            "SA" -> {
                drawRect(Color(0xFF006C35), size = size)
                drawLine(Color.White, Offset(w * 0.26f, h * 0.38f), Offset(w * 0.74f, h * 0.38f), strokeWidth = h * 0.06f)
                drawLine(Color.White, Offset(w * 0.30f, h * 0.50f), Offset(w * 0.70f, h * 0.50f), strokeWidth = h * 0.05f)
                drawLine(Color.White, Offset(w * 0.24f, h * 0.68f), Offset(w * 0.76f, h * 0.68f), strokeWidth = h * 0.05f)
            }
            "JP" -> {
                drawRect(Color.White, size = size)
                drawCircle(Color(0xFFBC002D), radius = h * 0.26f, center = Offset(w * 0.5f, h * 0.5f))
            }
            "NZ", "AU" -> {
                drawRect(Color(0xFF012169), size = size)
                val cw = w * 0.46f
                val ch = h * 0.50f
                drawLine(Color.White, Offset(0f, 0f), Offset(cw, ch), strokeWidth = h * 0.09f)
                drawLine(Color.White, Offset(cw, 0f), Offset(0f, ch), strokeWidth = h * 0.09f)
                drawLine(Color(0xFFC8102E), Offset(0f, 0f), Offset(cw, ch), strokeWidth = h * 0.045f)
                drawLine(Color(0xFFC8102E), Offset(cw, 0f), Offset(0f, ch), strokeWidth = h * 0.045f)
                drawRect(Color.White, topLeft = Offset(cw * 0.40f, 0f), size = Size(cw * 0.20f, ch))
                drawRect(Color.White, topLeft = Offset(0f, ch * 0.38f), size = Size(cw, ch * 0.24f))
                drawRect(Color(0xFFC8102E), topLeft = Offset(cw * 0.44f, 0f), size = Size(cw * 0.12f, ch))
                drawRect(Color(0xFFC8102E), topLeft = Offset(0f, ch * 0.43f), size = Size(cw, ch * 0.14f))
                val starColor = if (upper == "NZ") Color(0xFFC8102E) else Color.White
                drawCircle(starColor, h * 0.045f, Offset(w * 0.75f, h * 0.27f))
                drawCircle(starColor, h * 0.04f, Offset(w * 0.87f, h * 0.45f))
                drawCircle(starColor, h * 0.04f, Offset(w * 0.65f, h * 0.48f))
                drawCircle(starColor, h * 0.05f, Offset(w * 0.75f, h * 0.75f))
            }
            "TH" -> {
                drawRect(Color(0xFFA51931), size = size)
                drawRect(Color(0xFFF4F5F8), topLeft = Offset(0f, h * 0.16f), size = Size(w, h * 0.68f))
                drawRect(Color(0xFF2D2A4A), topLeft = Offset(0f, h * 0.33f), size = Size(w, h * 0.34f))
            }
            "LA" -> {
                drawRect(Color(0xFFCE1126), size = size)
                drawRect(Color(0xFF002868), topLeft = Offset(0f, h * 0.25f), size = Size(w, h * 0.5f))
                drawCircle(Color.White, radius = h * 0.18f, center = Offset(w * 0.5f, h * 0.5f))
            }
            "KR" -> {
                drawRect(Color.White, size = size)
                drawCircle(Color(0xFFCD2E3A), radius = h * 0.22f, center = Offset(w * 0.5f, h * 0.46f))
                drawCircle(Color(0xFF0047A0), radius = h * 0.22f, center = Offset(w * 0.5f, h * 0.54f))
                drawLine(Color(0xFF111111), Offset(w * 0.2f, h * 0.24f), Offset(w * 0.28f, h * 0.16f), strokeWidth = h * 0.045f)
                drawLine(Color(0xFF111111), Offset(w * 0.72f, h * 0.16f), Offset(w * 0.8f, h * 0.24f), strokeWidth = h * 0.045f)
                drawLine(Color(0xFF111111), Offset(w * 0.2f, h * 0.76f), Offset(w * 0.28f, h * 0.84f), strokeWidth = h * 0.045f)
                drawLine(Color(0xFF111111), Offset(w * 0.72f, h * 0.84f), Offset(w * 0.8f, h * 0.76f), strokeWidth = h * 0.045f)
            }
            "KH" -> {
                drawRect(Color(0xFF032EA1), size = size)
                drawRect(Color(0xFFE00025), topLeft = Offset(0f, h * 0.25f), size = Size(w, h * 0.5f))
                drawRect(Color.White, topLeft = Offset(w * 0.34f, h * 0.44f), size = Size(w * 0.32f, h * 0.20f))
                drawRect(Color.White, topLeft = Offset(w * 0.45f, h * 0.32f), size = Size(w * 0.10f, h * 0.16f))
            }
            "US" -> {
                drawRect(Color.White, size = size)
                val stripeH = h / 7f
                for (i in 0..3) {
                    drawRect(Color(0xFFB22234), topLeft = Offset(0f, i * 2f * stripeH), size = Size(w, stripeH))
                }
                drawRect(Color(0xFF3C3B6E), size = Size(w * 0.44f, h * 0.57f))
                for (row in 0..2) {
                    for (col in 0..2) {
                        drawCircle(Color.White, h * 0.028f, Offset(w * (0.10f + col * 0.12f), h * (0.14f + row * 0.14f)))
                    }
                }
            }
            "SG" -> {
                drawRect(Color(0xFFEF3340), size = Size(w, h * 0.5f))
                drawRect(Color.White, topLeft = Offset(0f, h * 0.5f), size = Size(w, h * 0.5f))
                drawCircle(Color.White, h * 0.14f, Offset(w * 0.24f, h * 0.25f))
                drawCircle(Color(0xFFEF3340), h * 0.12f, Offset(w * 0.28f, h * 0.25f))
                drawCircle(Color.White, h * 0.028f, Offset(w * 0.36f, h * 0.18f))
                drawCircle(Color.White, h * 0.028f, Offset(w * 0.40f, h * 0.25f))
                drawCircle(Color.White, h * 0.028f, Offset(w * 0.36f, h * 0.32f))
            }
            "AE" -> {
                drawRect(Color(0xFF00732F), topLeft = Offset(w * 0.25f, 0f), size = Size(w * 0.75f, h * 0.333f))
                drawRect(Color.White, topLeft = Offset(w * 0.25f, h * 0.333f), size = Size(w * 0.75f, h * 0.334f))
                drawRect(Color.Black, topLeft = Offset(w * 0.25f, h * 0.667f), size = Size(w * 0.75f, h * 0.333f))
                drawRect(Color.Red, size = Size(w * 0.25f, h))
            }
            "MY" -> {
                drawRect(Color.White, size = size)
                val stripeH = h / 7f
                for (i in 0..3) {
                    drawRect(Color(0xFFCC0001), topLeft = Offset(0f, i * 2f * stripeH), size = Size(w, stripeH))
                }
                drawRect(Color(0xFF010066), size = Size(w * 0.47f, h * 0.57f))
                drawCircle(Color(0xFFFFCC00), h * 0.15f, Offset(w * 0.22f, h * 0.28f))
                drawCircle(Color(0xFF010066), h * 0.125f, Offset(w * 0.25f, h * 0.28f))
                drawCircle(Color(0xFFFFCC00), h * 0.055f, Offset(w * 0.33f, h * 0.28f))
            }
            "CA" -> {
                drawRect(Color.Red, size = size)
                drawRect(Color.White, topLeft = Offset(w * 0.25f, 0f), size = Size(w * 0.5f, h))
                drawCircle(Color.Red, h * 0.18f, Offset(w * 0.5f, h * 0.48f))
                drawRect(Color.Red, topLeft = Offset(w * 0.48f, h * 0.62f), size = Size(w * 0.04f, h * 0.18f))
            }
            "GB" -> {
                drawRect(Color(0xFF012169), size = size)
                drawLine(Color.White, Offset(0f, 0f), Offset(w, h), strokeWidth = h * 0.16f)
                drawLine(Color.White, Offset(w, 0f), Offset(0f, h), strokeWidth = h * 0.16f)
                drawLine(Color(0xFFC8102E), Offset(0f, 0f), Offset(w, h), strokeWidth = h * 0.08f)
                drawLine(Color(0xFFC8102E), Offset(w, 0f), Offset(0f, h), strokeWidth = h * 0.08f)
                drawRect(Color.White, topLeft = Offset(w * 0.42f, 0f), size = Size(w * 0.16f, h))
                drawRect(Color.White, topLeft = Offset(0f, h * 0.38f), size = Size(w, h * 0.24f))
                drawRect(Color(0xFFC8102E), topLeft = Offset(w * 0.45f, 0f), size = Size(w * 0.10f, h))
                drawRect(Color(0xFFC8102E), topLeft = Offset(0f, h * 0.43f), size = Size(w, h * 0.14f))
            }
            else -> {
                drawRect(
                    brush = Brush.linearGradient(listOf(Color(0xFF4F46E5), Color(0xFF0EA5E9))),
                    size = size
                )
                drawCircle(
                    Color.White,
                    radius = h * 0.28f,
                    center = Offset(w * 0.5f, h * 0.5f),
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawLine(
                    Color.White,
                    Offset(w * 0.5f - h * 0.28f, h * 0.5f),
                    Offset(w * 0.5f + h * 0.28f, h * 0.5f),
                    strokeWidth = 1.2.dp.toPx()
                )
                drawLine(
                    Color.White,
                    Offset(w * 0.5f, h * 0.22f),
                    Offset(w * 0.5f, h * 0.78f),
                    strokeWidth = 1.2.dp.toPx()
                )
            }
        }
    }
}
