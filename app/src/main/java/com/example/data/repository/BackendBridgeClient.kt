package com.example.data.repository

import com.example.core.SecretsConfig
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class BackendBridgeClient(private val auth: FirebaseAuth) {
    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    val baseUrl: String
        get() = SecretsConfig.hirayaApiBaseUrl

    val isConfigured: Boolean
        get() = baseUrl.isNotBlank()

    suspend fun getRaw(path: String, requireAuth: Boolean = true): Result<String> {
        val targetBase = baseUrl
        if (targetBase.isBlank()) {
            return Result.failure(
                IllegalStateException(
                    "External HIRAYA API server URL is not configured (HIRAYA_API_BASE_URL in Secrets panel)."
                )
            )
        }
        return withContext(Dispatchers.IO) {
            try {
                val builder = Request.Builder().url("$targetBase$path").get()
                if (requireAuth) {
                    val user = auth.currentUser
                        ?: return@withContext Result.failure(IllegalStateException("Sign in required."))
                    val idToken = user.getIdToken(false).await().token
                        ?: return@withContext Result.failure(IllegalStateException("Unable to obtain auth token."))
                    builder.addHeader("Authorization", "Bearer $idToken")
                } else {
                    auth.currentUser?.let { user ->
                        runCatching { user.getIdToken(false).await().token }.getOrNull()?.let { tok ->
                            builder.addHeader("Authorization", "Bearer $tok")
                        }
                    }
                }
                httpClient.newCall(builder.build()).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val errJson = runCatching { JSONObject(raw) }.getOrNull()
                        val msg = errJson?.optString("error").orEmpty().ifBlank {
                            "Server returned HTTP ${resp.code}"
                        }
                        Result.failure(IllegalStateException(msg))
                    } else {
                        Result.success(raw)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(IllegalStateException(e.localizedMessage ?: "Network request failed.", e))
            }
        }
    }

    suspend fun getJson(path: String, requireAuth: Boolean = true): Result<JSONObject> {
        return getRaw(path, requireAuth).map { raw ->
            val trimmed = raw.trim()
            when {
                trimmed.startsWith("[") -> JSONObject().put("items", JSONArray(trimmed))
                trimmed.startsWith("{") -> JSONObject(trimmed)
                else -> JSONObject()
            }
        }
    }

    suspend fun postJson(path: String, payload: JSONObject): Result<JSONObject> {
        val targetBase = baseUrl
        if (targetBase.isBlank()) {
            return Result.failure(
                IllegalStateException(
                    "External HIRAYA API server URL is not configured (HIRAYA_API_BASE_URL in Secrets panel). Configure the backend URL for PayMongo/LiveKit/Cloudinary/Server Economy actions."
                )
            )
        }
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Sign in required."))

        return withContext(Dispatchers.IO) {
            try {
                val idToken = user.getIdToken(false).await().token
                    ?: return@withContext Result.failure(IllegalStateException("Unable to obtain auth token."))
                val req = Request.Builder()
                    .url("$targetBase$path")
                    .addHeader("Authorization", "Bearer $idToken")
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    val json = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
                    if (!resp.isSuccessful) {
                        val msg = json.optString("error").ifBlank {
                            "Server returned HTTP ${resp.code}"
                        }
                        Result.failure(IllegalStateException(msg))
                    } else {
                        Result.success(json)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(IllegalStateException(e.localizedMessage ?: "Network request failed.", e))
            }
        }
    }
}
