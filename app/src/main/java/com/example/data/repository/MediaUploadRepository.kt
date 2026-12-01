package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.example.core.ImageUtils
import com.example.core.SecretsConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

private const val TAG = "HirayaCloudinary"

class MediaUploadRepository(
    private val context: Context,
    private val backendBridge: BackendBridgeClient
) {
    /**
     * Uploads an image via Cloudinary (signed via /api/cloudinary/sign if configured,
     * unsigned preset fallback if CLOUDINARY_CLOUD_NAME + CLOUDINARY_UPLOAD_PRESET are set),
     * or compresses to a Firestore-safe Base64 data URL if Cloudinary is not yet configured.
     */
    suspend fun uploadImageOrCompressFallback(
        uri: Uri,
        folder: String,
        maxWidth: Int = 840,
        maxHeight: Int = 840,
        maxDataUrlLength: Int = ImageUtils.MAX_FEED_IMAGE_LEN
    ): Result<String> {
        val cloudinaryResult = tryCloudinaryUpload(
            uri = uri,
            folder = folder,
            resourceType = "image"
        )
        if (cloudinaryResult.isSuccess) {
            return cloudinaryResult
        }
        Log.w(
            TAG,
            "Cloudinary image upload unavailable (${cloudinaryResult.exceptionOrNull()?.message}); using compressed Base64 fallback."
        )
        return ImageUtils.compressUriToDataUrl(
            context = context,
            uri = uri,
            maxWidth = maxWidth,
            maxHeight = maxHeight,
            maxDataUrlLength = maxDataUrlLength
        )
    }

    /**
     * Uploads a video to Cloudinary (signed /api/cloudinary/sign or unsigned preset fallback).
     */
    suspend fun uploadVideo(
        uri: Uri,
        folder: String = "hiraya/media"
    ): Result<String> {
        return tryCloudinaryUpload(
            uri = uri,
            folder = folder,
            resourceType = "video"
        )
    }

    private fun normalizeAllowedFolder(folder: String): String = when (folder) {
        "hiraya/avatars", "hiraya/covers", "hiraya/media", "hiraya/chat", "hiraya/live-covers" -> folder
        else -> "hiraya/media"
    }

    private suspend fun tryCloudinaryUpload(
        uri: Uri,
        folder: String,
        resourceType: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val targetFolder = normalizeAllowedFolder(folder)
        val tempFile = copyUriToTempFile(uri, resourceType)
            ?: return@withContext Result.failure(IllegalStateException("Unable to read selected $resourceType file."))

        try {
            // 1. Try signed Cloudinary upload via HIRAYA backend
            if (backendBridge.isConfigured) {
                val signPayload = JSONObject().apply {
                    put("folder", targetFolder)
                    put("resourceType", resourceType)
                }
                val signRes = backendBridge.postJson("/api/cloudinary/sign", signPayload)
                if (signRes.isSuccess) {
                    val signJson = signRes.getOrThrow()
                    val cloudName = signJson.optString("cloudName").ifBlank { SecretsConfig.cloudinaryCloudName }
                    val apiKey = signJson.optString("apiKey")
                    val signature = signJson.optString("signature")
                    val timestamp = signJson.optString("timestamp")
                    val signedFolder = signJson.optString("folder", targetFolder)
                    val uploadPreset = signJson.optString("uploadPreset")

                    if (cloudName.isNotBlank() && signature.isNotBlank() && apiKey.isNotBlank()) {
                        val multipart = MultipartBody.Builder()
                            .setType(MultipartBody.FORM)
                            .addFormDataPart("api_key", apiKey)
                            .addFormDataPart("timestamp", timestamp)
                            .addFormDataPart("signature", signature)
                            .apply {
                                if (signedFolder.isNotBlank()) addFormDataPart("folder", signedFolder)
                                if (uploadPreset.isNotBlank()) addFormDataPart("upload_preset", uploadPreset)
                                val mime = context.contentResolver.getType(uri)
                                    ?: if (resourceType == "video") "video/mp4" else "image/jpeg"
                                addFormDataPart(
                                    "file",
                                    tempFile.name,
                                    tempFile.asRequestBody(mime.toMediaTypeOrNull())
                                )
                            }
                            .build()

                        val uploadUrl = "https://api.cloudinary.com/v1_1/$cloudName/$resourceType/upload"
                        val req = Request.Builder().url(uploadUrl).post(multipart).build()
                        backendBridge.httpClient.newCall(req).execute().use { resp ->
                            val raw = resp.body?.string().orEmpty()
                            val json = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
                            if (resp.isSuccessful) {
                                val secureUrl = json.optString("secure_url")
                                    .ifBlank { json.optString("url") }
                                if (secureUrl.startsWith("https://")) {
                                    return@withContext Result.success(secureUrl)
                                }
                            }
                            val err = json.optJSONObject("error")?.optString("message")
                                ?.ifBlank { null }
                                ?: "Cloudinary upload failed (HTTP ${resp.code})."
                            Log.e(TAG, "Signed Cloudinary upload failed ($resourceType): HTTP ${resp.code} - $err")
                            return@withContext Result.failure(IllegalStateException(err))
                        }
                    } else {
                        Log.w(TAG, "/api/cloudinary/sign response missing cloudName/apiKey/signature")
                    }
                } else {
                    Log.w(TAG, "/api/cloudinary/sign failed: ${signRes.exceptionOrNull()?.message}")
                }
            }

            // 2. Fallback to unsigned preset if configured in SecretsConfig
            val fallbackCloud = SecretsConfig.cloudinaryCloudName
            val fallbackPreset = SecretsConfig.cloudinaryUploadPreset
            if (fallbackCloud.isNotBlank() && fallbackPreset.isNotBlank()) {
                val mime = context.contentResolver.getType(uri)
                    ?: if (resourceType == "video") "video/mp4" else "image/jpeg"
                val multipart = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("upload_preset", fallbackPreset)
                    .addFormDataPart("folder", folder)
                    .addFormDataPart("file", tempFile.name, tempFile.asRequestBody(mime.toMediaTypeOrNull()))
                    .build()

                val uploadUrl = "https://api.cloudinary.com/v1_1/$fallbackCloud/$resourceType/upload"
                val req = Request.Builder().url(uploadUrl).post(multipart).build()
                backendBridge.httpClient.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    val json = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
                    if (resp.isSuccessful) {
                        val secureUrl = json.optString("secure_url")
                            .ifBlank { json.optString("url") }
                        if (secureUrl.startsWith("https://")) {
                            return@withContext Result.success(secureUrl)
                        }
                    }
                    val err = json.optJSONObject("error")?.optString("message")
                        ?.ifBlank { null }
                        ?: "Cloudinary upload failed (HTTP ${resp.code})."
                    Log.e(TAG, "Unsigned Cloudinary upload failed ($resourceType, preset=$fallbackPreset): HTTP ${resp.code} - $err")
                    return@withContext Result.failure(IllegalStateException(err))
                }
            }

            Log.w(TAG, "Cloudinary not configured (cloudNamePresent=${fallbackCloud.isNotBlank()}, presetPresent=${fallbackPreset.isNotBlank()}, apiBasePresent=${backendBridge.isConfigured})")
            Result.failure(
                IllegalStateException(
                    "Cloudinary upload requires HIRAYA_API_BASE_URL (/api/cloudinary/sign) or CLOUDINARY_CLOUD_NAME + CLOUDINARY_UPLOAD_PRESET in AI Studio Secrets."
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected Cloudinary upload exception ($resourceType)", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Cloudinary upload failed.", e))
        } finally {
            tempFile.delete()
        }
    }

    private fun copyUriToTempFile(uri: Uri, resourceType: String): File? {
        return runCatching {
            val fileName = queryDisplayName(uri)
                ?: if (resourceType == "video") "upload_${System.currentTimeMillis()}.mp4"
                else "upload_${System.currentTimeMillis()}.jpg"
            val tempDir = File(context.cacheDir, "hiraya_uploads").apply { mkdirs() }
            val outFile = File(tempDir, fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_"))
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                }
            } ?: return null
            if (outFile.length() <= 0L) {
                outFile.delete()
                null
            } else {
                outFile
            }
        }.getOrNull()
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }
}
