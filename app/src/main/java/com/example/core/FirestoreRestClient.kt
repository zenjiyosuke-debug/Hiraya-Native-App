package com.example.core

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class FirestoreRestTelemetryEvent(
    val latencyMs: Long,
    val httpStatus: Int? = null,
    val succeeded: Boolean,
    val isServerError: Boolean = false,
    val isTimeout: Boolean = false,
    val isTransportError: Boolean = false,
    val reason: String = ""
)

data class FirestoreRestWrite(
    val documentPath: String,
    val fields: Map<String, Any?> = emptyMap(),
    val serverTimestampFields: List<String> = emptyList(),
    val requireExists: Boolean? = null,
    val updateMaskFields: List<String>? = null,
    val isDelete: Boolean = false
)

class FirestoreRestClient(
    private val context: Context,
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val httpClient: OkHttpClient,
    private val onTelemetry: ((FirestoreRestTelemetryEvent) -> Unit)? = null
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private suspend fun executeCancellable(req: Request): Response =
        suspendCancellableCoroutine { cont ->
            val call = httpClient.newCall(req)
            cont.invokeOnCancellation { runCatching { call.cancel() } }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) cont.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    if (cont.isActive) {
                        cont.resume(response)
                    } else {
                        runCatching { response.close() }
                    }
                }
            })
        }

    private val projectId: String
        get() = firestore.app.options.projectId.orEmpty().trim()

    private val databaseId: String
        get() = runCatching { context.getString(R.string.firestore_database_id).trim() }
            .getOrDefault("(default)")
            .ifBlank { "(default)" }

    suspend fun getDocument(documentPath: String): Result<Map<String, Any?>?> = withContext(Dispatchers.IO) {
        val user = auth.currentUser
            ?: return@withContext Result.failure(
                FirebaseFirestoreException(
                    "Sign in required.",
                    FirebaseFirestoreException.Code.UNAUTHENTICATED
                )
            )
        val pid = projectId
        if (pid.isBlank()) {
            return@withContext Result.failure(
                FirebaseFirestoreException(
                    "Firebase projectId is missing.",
                    FirebaseFirestoreException.Code.FAILED_PRECONDITION
                )
            )
        }
        try {
            val idToken = user.getIdToken(false).await().token
                ?: return@withContext Result.failure(
                    FirebaseFirestoreException(
                        "Unable to obtain auth token.",
                        FirebaseFirestoreException.Code.UNAUTHENTICATED
                    )
                )
            val safePath = encodeDocPath(documentPath)
            val url = "https://firestore.googleapis.com/v1/projects/${encodeSeg(pid)}/databases/${encodeSeg(databaseId)}/documents/$safePath"
            val req = Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer $idToken")
                .get()
                .build()
            val startedNs = System.nanoTime()
            try {
                executeCancellable(req).use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    val latencyMs = ((System.nanoTime() - startedNs) / 1_000_000L).coerceAtLeast(0L)
                    if (resp.code == 404) {
                        onTelemetry?.invoke(
                            FirestoreRestTelemetryEvent(
                                latencyMs = latencyMs,
                                httpStatus = resp.code,
                                succeeded = true
                            )
                        )
                        return@withContext Result.success(null)
                    }
                    if (!resp.isSuccessful) {
                        val ex = buildRestFirestoreException(resp.code, raw, documentPath)
                        onTelemetry?.invoke(
                            FirestoreRestTelemetryEvent(
                                latencyMs = latencyMs,
                                httpStatus = resp.code,
                                succeeded = false,
                                isServerError = resp.code in 500..599,
                                isTimeout = resp.code == 408 || resp.code == 504,
                                reason = ex.message.orEmpty()
                            )
                        )
                        Log.w(
                            TAG,
                            "REST getDocument failed (http=${resp.code}, fsCode=${ex.code.name}) project=$pid db=$databaseId path=$documentPath: ${ex.message}"
                        )
                        return@withContext Result.failure(ex)
                    }
                    onTelemetry?.invoke(
                        FirestoreRestTelemetryEvent(
                            latencyMs = latencyMs,
                            httpStatus = resp.code,
                            succeeded = true
                        )
                    )
                    val docJson = JSONObject(raw)
                    val fieldsObj = docJson.optJSONObject("fields") ?: return@withContext Result.success(emptyMap())
                    val out = linkedMapOf<String, Any?>()
                    val keys = fieldsObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        out[k] = decodeFirestoreValue(fieldsObj.optJSONObject(k))
                    }
                    Result.success(out)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                val latencyMs = ((System.nanoTime() - startedNs) / 1_000_000L).coerceAtLeast(0L)
                val isTimeout = e is SocketTimeoutException || e.cause is SocketTimeoutException
                onTelemetry?.invoke(
                    FirestoreRestTelemetryEvent(
                        latencyMs = latencyMs,
                        succeeded = false,
                        isTimeout = isTimeout,
                        isTransportError = !isTimeout,
                        reason = e.localizedMessage ?: "Network I/O error"
                    )
                )
                Log.w(TAG, "REST getDocument failed for $documentPath: ${e.message}", e)
                Result.failure(IllegalStateException(e.localizedMessage ?: "Database read failed.", e))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "REST getDocument failed for $documentPath: ${e.message}", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Database read failed.", e))
        }
    }

    suspend fun commit(writes: List<FirestoreRestWrite>): Result<Unit> = withContext(Dispatchers.IO) {
        if (writes.isEmpty()) return@withContext Result.success(Unit)
        val user = auth.currentUser
            ?: return@withContext Result.failure(
                FirebaseFirestoreException(
                    "Sign in required.",
                    FirebaseFirestoreException.Code.UNAUTHENTICATED
                )
            )
        val pid = projectId
        if (pid.isBlank()) {
            return@withContext Result.failure(
                FirebaseFirestoreException(
                    "Firebase projectId is missing.",
                    FirebaseFirestoreException.Code.FAILED_PRECONDITION
                )
            )
        }
        try {
            val idToken = user.getIdToken(false).await().token
                ?: return@withContext Result.failure(
                    FirebaseFirestoreException(
                        "Unable to obtain auth token.",
                        FirebaseFirestoreException.Code.UNAUTHENTICATED
                    )
                )

            val writesArray = JSONArray()
            writes.forEach { write ->
                val docName = "projects/$pid/databases/$databaseId/documents/${write.documentPath.trimStart('/')}"
                val writeObj = if (write.isDelete) {
                    JSONObject().apply {
                        put("delete", docName)
                        if (write.requireExists != null) {
                            put(
                                "currentDocument",
                                JSONObject().put("exists", write.requireExists)
                            )
                        }
                    }
                } else {
                    val encodedFields = JSONObject()
                    val detectedServerTimestamps = linkedSetOf<String>().apply {
                        addAll(write.serverTimestampFields)
                    }

                    write.fields.forEach { (k, v) ->
                        if (isServerTimestampSentinel(v)) {
                            detectedServerTimestamps.add(k)
                        } else if (v != null) {
                            encodedFields.put(k, encodeFirestoreValue(v))
                        }
                    }

                    val updateObj = JSONObject().apply {
                        put("name", docName)
                        put("fields", encodedFields)
                    }

                    JSONObject().apply {
                        put("update", updateObj)
                        if (!write.updateMaskFields.isNullOrEmpty()) {
                            val maskArr = JSONArray()
                            write.updateMaskFields.forEach { maskArr.put(it) }
                            put("updateMask", JSONObject().put("fieldPaths", maskArr))
                        }
                        if (detectedServerTimestamps.isNotEmpty()) {
                            val transforms = JSONArray()
                            detectedServerTimestamps.forEach { fieldPath ->
                                transforms.put(
                                    JSONObject().apply {
                                        put("fieldPath", fieldPath)
                                        put("setToServerValue", "REQUEST_TIME")
                                    }
                                )
                            }
                            put("updateTransforms", transforms)
                        }
                        if (write.requireExists != null) {
                            put(
                                "currentDocument",
                                JSONObject().put("exists", write.requireExists)
                            )
                        }
                    }
                }
                writesArray.put(writeObj)
            }

            val bodyJson = JSONObject().put("writes", writesArray).toString()
            val url = "https://firestore.googleapis.com/v1/projects/${encodeSeg(pid)}/databases/${encodeSeg(databaseId)}/documents:commit"
            val req = Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer $idToken")
                .addHeader("Content-Type", "application/json")
                .post(bodyJson.toRequestBody(jsonMediaType))
                .build()

            val startedNs = System.nanoTime()
            try {
                executeCancellable(req).use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    val latencyMs = ((System.nanoTime() - startedNs) / 1_000_000L).coerceAtLeast(0L)
                    if (!resp.isSuccessful) {
                        val ex = buildRestFirestoreException(resp.code, raw, writes.first().documentPath)
                        onTelemetry?.invoke(
                            FirestoreRestTelemetryEvent(
                                latencyMs = latencyMs,
                                httpStatus = resp.code,
                                succeeded = false,
                                isServerError = resp.code in 500..599,
                                isTimeout = resp.code == 408 || resp.code == 504,
                                reason = ex.message.orEmpty()
                            )
                        )
                        Log.e(
                            TAG,
                            "REST commit failed (http=${resp.code}, fsCode=${ex.code.name}) project=$pid db=$databaseId paths=${writes.map { it.documentPath }}: ${ex.message}"
                        )
                        return@withContext Result.failure(ex)
                    }
                    onTelemetry?.invoke(
                        FirestoreRestTelemetryEvent(
                            latencyMs = latencyMs,
                            httpStatus = resp.code,
                            succeeded = true
                        )
                    )
                    Log.i(TAG, "REST commit succeeded project=$pid db=$databaseId paths=${writes.map { it.documentPath }}")
                    Result.success(Unit)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                val latencyMs = ((System.nanoTime() - startedNs) / 1_000_000L).coerceAtLeast(0L)
                val isTimeout = e is SocketTimeoutException || e.cause is SocketTimeoutException
                onTelemetry?.invoke(
                    FirestoreRestTelemetryEvent(
                        latencyMs = latencyMs,
                        succeeded = false,
                        isTimeout = isTimeout,
                        isTransportError = !isTimeout,
                        reason = e.localizedMessage ?: "Network I/O error"
                    )
                )
                Log.e(TAG, "REST commit exception: ${e.message}", e)
                Result.failure(IllegalStateException(e.localizedMessage ?: "Database write failed.", e))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "REST commit exception: ${e.message}", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Database write failed.", e))
        }
    }

    private fun isServerTimestampSentinel(value: Any?): Boolean {
        if (value == null) return false
        return value.javaClass.name.contains("ServerTimestampFieldValue") ||
            (value is FieldValue && value.toString().contains("ServerTimestamp", ignoreCase = true))
    }

    private fun encodeFirestoreValue(value: Any?): JSONObject {
        return when (value) {
            null -> JSONObject().put("nullValue", JSONObject.NULL)
            is Boolean -> JSONObject().put("booleanValue", value)
            is Int -> JSONObject().put("integerValue", value.toString())
            is Long -> JSONObject().put("integerValue", value.toString())
            is Float -> JSONObject().put("doubleValue", value.toDouble())
            is Double -> JSONObject().put("doubleValue", value)
            is String -> JSONObject().put("stringValue", value)
            is Timestamp -> JSONObject().put("timestampValue", formatIso8601Utc(value.toDate()))
            is Date -> JSONObject().put("timestampValue", formatIso8601Utc(value))
            is List<*> -> {
                val arr = JSONArray()
                value.forEach { item -> arr.put(encodeFirestoreValue(item)) }
                val arrayVal = if (arr.length() == 0) JSONObject() else JSONObject().put("values", arr)
                JSONObject().put("arrayValue", arrayVal)
            }
            is Map<*, *> -> {
                val fields = JSONObject()
                value.forEach { (k, v) ->
                    if (k is String && v != null && !isServerTimestampSentinel(v)) {
                        fields.put(k, encodeFirestoreValue(v))
                    }
                }
                JSONObject().put("mapValue", JSONObject().put("fields", fields))
            }
            else -> JSONObject().put("stringValue", value.toString())
        }
    }

    private fun decodeFirestoreValue(raw: JSONObject?): Any? {
        if (raw == null) return null
        return when {
            raw.has("stringValue") -> raw.optString("stringValue")
            raw.has("booleanValue") -> raw.optBoolean("booleanValue")
            raw.has("integerValue") -> raw.optString("integerValue").toLongOrNull() ?: 0L
            raw.has("doubleValue") -> raw.optDouble("doubleValue")
            raw.has("timestampValue") -> raw.optString("timestampValue")
            raw.has("nullValue") -> null
            raw.has("arrayValue") -> {
                val values = raw.optJSONObject("arrayValue")?.optJSONArray("values") ?: return emptyList<Any?>()
                List(values.length()) { idx -> decodeFirestoreValue(values.optJSONObject(idx)) }
            }
            raw.has("mapValue") -> {
                val fields = raw.optJSONObject("mapValue")?.optJSONObject("fields") ?: return emptyMap<String, Any?>()
                val map = linkedMapOf<String, Any?>()
                val keys = fields.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    map[k] = decodeFirestoreValue(fields.optJSONObject(k))
                }
                map
            }
            else -> null
        }
    }

    private fun buildRestFirestoreException(
        httpCode: Int,
        raw: String,
        path: String
    ): FirebaseFirestoreException {
        val errObj = runCatching { JSONObject(raw).optJSONObject("error") }.getOrNull()
        val status = errObj?.optString("status").orEmpty().uppercase(Locale.US)
        val rawMsg = errObj?.optString("message").orEmpty()
        val fsCode = when {
            status == "PERMISSION_DENIED" || httpCode == 403 -> FirebaseFirestoreException.Code.PERMISSION_DENIED
            status == "UNAUTHENTICATED" || httpCode == 401 -> FirebaseFirestoreException.Code.UNAUTHENTICATED
            status == "NOT_FOUND" || httpCode == 404 -> FirebaseFirestoreException.Code.NOT_FOUND
            status == "ALREADY_EXISTS" || httpCode == 409 -> FirebaseFirestoreException.Code.ALREADY_EXISTS
            status == "INVALID_ARGUMENT" || httpCode == 400 -> FirebaseFirestoreException.Code.INVALID_ARGUMENT
            status == "FAILED_PRECONDITION" || httpCode == 412 -> FirebaseFirestoreException.Code.FAILED_PRECONDITION
            status == "DEADLINE_EXCEEDED" || httpCode == 504 -> FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
            status == "RESOURCE_EXHAUSTED" || httpCode == 429 -> FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED
            status == "UNAVAILABLE" || httpCode == 503 -> FirebaseFirestoreException.Code.UNAVAILABLE
            else -> FirebaseFirestoreException.Code.UNKNOWN
        }
        val msg = when {
            fsCode == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "PERMISSION_DENIED: Missing or insufficient permissions.${if (rawMsg.isNotBlank() && !rawMsg.equals("Missing or insufficient permissions.", ignoreCase = true)) " ($rawMsg)" else ""}"
            fsCode == FirebaseFirestoreException.Code.ALREADY_EXISTS ->
                "Record already exists for $path."
            rawMsg.isNotBlank() -> "$rawMsg [$path]"
            else -> "Firestore REST request failed (HTTP $httpCode) [$path]"
        }
        return FirebaseFirestoreException(msg, fsCode)
    }

    private fun encodeSeg(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun encodeDocPath(path: String): String =
        path.trimStart('/').split('/').joinToString("/") { encodeSeg(it) }

    private fun formatIso8601Utc(date: Date): String = TimeUtils.formatIsoMillisUtc(date.time)

    companion object {
        private const val TAG = "HirayaFirestoreRest"
    }
}
