package com.example.data.repository

import com.example.core.SecretsConfig
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.InetAddress
import java.net.URI
import java.util.concurrent.TimeUnit

class BackendBridgeClient(
    private val auth: FirebaseAuth,
    val httpClient: OkHttpClient = createDefaultHttpClient()
) {
    companion object {
        fun createDefaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectionPool(ConnectionPool(10, 5, TimeUnit.MINUTES))
            .dispatcher(
                Dispatcher().apply {
                    maxRequests = 48
                    maxRequestsPerHost = 16
                }
            )
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    val baseUrl: String
        get() = SecretsConfig.hirayaApiBaseUrl

    val isConfigured: Boolean
        get() = baseUrl.isNotBlank()

    suspend fun warmUpDns() {
        val targetBase = baseUrl
        withContext(Dispatchers.IO) {
            coroutineScope {
                val hosts = buildList {
                    if (targetBase.isNotBlank()) {
                        runCatching { URI(targetBase).host }.getOrNull()
                            ?.takeIf { it.isNotBlank() }
                            ?.let { add(it) }
                    }
                    add("firestore.googleapis.com")
                    add("www.youtube-nocookie.com")
                    add("www.youtube.com")
                    add("s.ytimg.com")
                    add("i.ytimg.com")
                    add("www.googleapis.com")
                }
                hosts.forEach { host ->
                    launch {
                        runCatching { InetAddress.getAllByName(host) }
                    }
                }
            }
        }
    }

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
                        val msg = extractErrorMessage(resp.code, raw, path)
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
        return getRaw(path, requireAuth).mapCatching { raw ->
            parseJsonPayload(raw, path)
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
                    if (!resp.isSuccessful) {
                        val msg = extractErrorMessage(resp.code, raw, path)
                        Result.failure(IllegalStateException(msg))
                    } else {
                        runCatching { parseJsonPayload(raw, path) }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(IllegalStateException(e.localizedMessage ?: "Network request failed.", e))
            }
        }
    }

    private fun extractErrorMessage(httpCode: Int, raw: String, path: String): String {
        val errJson = runCatching { JSONObject(raw) }.getOrNull()
        val rawErr = errJson?.optString("error").orEmpty().ifBlank {
            errJson?.optString("message").orEmpty()
        }
        if ((httpCode == 401 || httpCode == 403) &&
            (rawErr.contains("Protected deployment", ignoreCase = true) ||
                raw.contains("Protected deployment", ignoreCase = true) ||
                raw.contains("vercel.com/sso-api", ignoreCase = true))
        ) {
            return "Backend URL blocked by Vercel Deployment Protection (HTTP $httpCode). Disable Deployment Protection in Vercel Project Settings -> Deployment Protection for HIRAYA_API_BASE_URL."
        }
        if (rawErr.isNotBlank()) return rawErr
        return if (looksLikeHtml(raw)) {
            "Server returned HTTP $httpCode HTML page instead of JSON for $path. Verify HIRAYA_API_BASE_URL."
        } else {
            "Server returned HTTP $httpCode"
        }
    }

    private fun looksLikeHtml(raw: String): Boolean {
        val t = raw.trimStart()
        return t.startsWith("<!", ignoreCase = true) || t.startsWith("<html", ignoreCase = true)
    }

    private fun parseJsonPayload(raw: String, path: String): JSONObject {
        val trimmed = raw.trim()
        return when {
            trimmed.isEmpty() -> JSONObject()
            trimmed.startsWith("[") -> JSONObject().put("items", JSONArray(trimmed))
            trimmed.startsWith("{") -> JSONObject(trimmed)
            looksLikeHtml(trimmed) -> throw IllegalStateException(
                "HIRAYA_API_BASE_URL returned an HTML page instead of JSON for $path. Make sure HIRAYA_API_BASE_URL points to your deployed public API server (not an auth-protected preview URL)."
            )
            else -> throw IllegalStateException(
                "HIRAYA_API_BASE_URL returned unexpected non-JSON response for $path."
            )
        }
    }
}
