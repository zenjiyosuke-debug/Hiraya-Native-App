package com.example.core

import com.example.BuildConfig

object SecretsConfig {
    private fun sanitize(raw: String): String {
        var trimmed = raw.trim()
        if ((trimmed.startsWith("\"") && trimmed.endsWith("\"") && trimmed.length >= 2) ||
            (trimmed.startsWith("'") && trimmed.endsWith("'") && trimmed.length >= 2)
        ) {
            trimmed = trimmed.substring(1, trimmed.length - 1).trim()
        }
        return if (trimmed.isBlank() || trimmed.startsWith("YOUR_")) "" else trimmed
    }

    val hirayaApiBaseUrl: String
        get() {
            val cleaned = sanitize(BuildConfig.HIRAYA_API_BASE_URL).trimEnd('/')
            if (cleaned.isEmpty()) return ""
            return if (cleaned.startsWith("http://", ignoreCase = true) ||
                cleaned.startsWith("https://", ignoreCase = true)
            ) {
                cleaned
            } else {
                "https://$cleaned"
            }
        }

    val livekitUrl: String
        get() {
            val cleaned = sanitize(BuildConfig.LIVEKIT_URL).trimEnd('/')
            if (cleaned.isEmpty()) return ""
            return when {
                cleaned.startsWith("wss://", ignoreCase = true) ||
                    cleaned.startsWith("ws://", ignoreCase = true) -> cleaned
                cleaned.startsWith("https://", ignoreCase = true) ->
                    "wss://" + cleaned.substring(8)
                cleaned.startsWith("http://", ignoreCase = true) ->
                    "ws://" + cleaned.substring(7)
                else -> "wss://$cleaned"
            }
        }

    val cloudinaryCloudName: String
        get() = sanitize(BuildConfig.CLOUDINARY_CLOUD_NAME)

    val cloudinaryUploadPreset: String
        get() = sanitize(BuildConfig.CLOUDINARY_UPLOAD_PRESET)

    val youtubeApiKey: String
        get() = sanitize(BuildConfig.YOUTUBE_API_KEY)
}
