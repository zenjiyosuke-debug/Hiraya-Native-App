package com.example.core

import com.example.BuildConfig

object SecretsConfig {
    private fun sanitize(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.isBlank() || trimmed.startsWith("YOUR_")) "" else trimmed
    }

    val hirayaApiBaseUrl: String
        get() = sanitize(BuildConfig.HIRAYA_API_BASE_URL).trimEnd('/')

    val livekitUrl: String
        get() = sanitize(BuildConfig.LIVEKIT_URL)

    val cloudinaryCloudName: String
        get() = sanitize(BuildConfig.CLOUDINARY_CLOUD_NAME)

    val cloudinaryUploadPreset: String
        get() = sanitize(BuildConfig.CLOUDINARY_UPLOAD_PRESET)

    val youtubeApiKey: String
        get() = sanitize(BuildConfig.YOUTUBE_API_KEY)
}
