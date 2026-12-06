package com.example.data.repository

import com.example.core.SecretsConfig
import com.example.core.StartupDiagnostics
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import org.json.JSONArray
import org.json.JSONObject
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.URI
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

enum class BackendFailureCategory(val code: String) {
    CONFIG_MISSING("config_missing"),
    AUTH_REQUIRED("auth_required"),
    VALIDATION_400("http_400_validation"),
    AUTHENTICATION_401("http_401_authentication"),
    ACCESS_DENIED_403("http_403_deployment_access"),
    NOT_FOUND_404("http_404_not_found"),
    CONFLICT_409("http_409_conflict"),
    CLIENT_4XX("http_4xx_client"),
    SERVER_5XX("http_5xx_server"),
    TIMEOUT("network_timeout"),
    NETWORK("network_error"),
    RESPONSE_PARSE("response_parse_error")
}

data class BackendFailureDetails(
    val category: BackendFailureCategory,
    val path: String,
    val httpStatus: Int? = null,
    val backendErrorCode: String? = null,
    val sanitizedDetail: String = "",
    val isHtmlResponse: Boolean = false,
    val isDeploymentProtection: Boolean = false
)

class BackendBridgeException(
    val failure: BackendFailureDetails,
    message: String,
    cause: Throwable? = null
) : IllegalStateException(message, cause)

data class ApiTelemetryEvent(
    val path: String,
    val latencyMs: Long,
    val httpStatus: Int? = null,
    val succeeded: Boolean,
    val failureCategory: BackendFailureCategory? = null,
    val reason: String = ""
)

class BackendBridgeClient(
    private val auth: FirebaseAuth,
    val httpClient: OkHttpClient = createDefaultHttpClient(),
    private val baseUrlProvider: () -> String = { SecretsConfig.hirayaApiBaseUrl },
    private val authTokenProvider: (suspend () -> String?)? = null,
    private val onApiTelemetry: ((ApiTelemetryEvent) -> Unit)? = null
) {
    companion object {
        private val CODE_SANITIZE_REGEX = Regex("[^A-Za-z0-9_.:-]")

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

        fun classifyHttpStatus(httpCode: Int): BackendFailureCategory = when (httpCode) {
            400 -> BackendFailureCategory.VALIDATION_400
            401 -> BackendFailureCategory.AUTHENTICATION_401
            403 -> BackendFailureCategory.ACCESS_DENIED_403
            404 -> BackendFailureCategory.NOT_FOUND_404
            409 -> BackendFailureCategory.CONFLICT_409
            in 400..499 -> BackendFailureCategory.CLIENT_4XX
            in 500..599 -> BackendFailureCategory.SERVER_5XX
            else -> BackendFailureCategory.CLIENT_4XX
        }

        fun sanitizeBackendErrorCode(rawCode: String?): String? {
            if (rawCode.isNullOrBlank()) return null
            val cleaned = CODE_SANITIZE_REGEX.replace(rawCode.trim(), "_").trim('_')
            return cleaned.take(48).takeIf { it.isNotBlank() }
        }

        fun classifyException(throwable: Throwable?, path: String): BackendBridgeException {
            if (throwable is BackendBridgeException) return throwable
            val cleanPath = path.substringBefore('?').ifBlank { "/" }
            val chain = generateSequence(throwable) { it.cause }.take(6).toList()
            val timeoutCause = chain.firstOrNull { ex ->
                ex is SocketTimeoutException ||
                    (ex is InterruptedIOException &&
                        (ex.message.orEmpty().contains("timeout", ignoreCase = true) ||
                            ex.message.orEmpty().contains("timed out", ignoreCase = true)))
            }
            if (timeoutCause != null) {
                val detail = StartupDiagnostics.sanitizeDiagnosticText(
                    timeoutCause.message.orEmpty().ifBlank { "Request timed out" },
                    maxLength = 140
                )
                return BackendBridgeException(
                    failure = BackendFailureDetails(
                        category = BackendFailureCategory.TIMEOUT,
                        path = cleanPath,
                        backendErrorCode = "TIMEOUT",
                        sanitizedDetail = detail
                    ),
                    message = "Request timed out while contacting HIRAYA server.",
                    cause = timeoutCause
                )
            }

            val networkTypeCode = when {
                chain.any { it is UnknownHostException } -> "DNS_UNRESOLVED"
                chain.any { it is ConnectException } -> "CONNECT_FAILED"
                chain.any { it is SSLException } -> "TLS_HANDSHAKE_FAILED"
                else -> sanitizeBackendErrorCode(throwable?.javaClass?.simpleName) ?: "NETWORK_ERROR"
            }
            val rawDetail = throwable?.localizedMessage
                ?: throwable?.message
                ?: "Network request failed."
            val cleanDetail = StartupDiagnostics.sanitizeDiagnosticText(rawDetail, maxLength = 160)
                .ifBlank { networkTypeCode }
            return BackendBridgeException(
                failure = BackendFailureDetails(
                    category = BackendFailureCategory.NETWORK,
                    path = cleanPath,
                    backendErrorCode = networkTypeCode,
                    sanitizedDetail = cleanDetail
                ),
                message = cleanDetail,
                cause = throwable
            )
        }
    }

    private data class ParsedHttpError(
        val failure: BackendFailureDetails,
        val userMessage: String
    )

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val inFlightGets = ConcurrentHashMap<String, Deferred<Result<String>>>()

    val baseUrl: String
        get() = baseUrlProvider()

    val isConfigured: Boolean
        get() = baseUrl.isNotBlank()

    internal suspend fun executeCancellable(
        request: Request,
        readTimeoutMs: Long? = null
    ): Response =
        suspendCancellableCoroutine { cont ->
            val client = if (readTimeoutMs != null && readTimeoutMs > 0L) {
                httpClient.newBuilder()
                    .readTimeout(readTimeoutMs, TimeUnit.MILLISECONDS)
                    .build()
            } else {
                httpClient
            }
            val call = client.newCall(request)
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

    suspend fun warmUpDns() {
        val targetBase = baseUrl
        val livekitUrl = SecretsConfig.livekitUrl
        withContext(Dispatchers.IO) {
            coroutineScope {
                val hosts = buildList {
                    if (targetBase.isNotBlank()) {
                        runCatching { URI(targetBase).host }.getOrNull()
                            ?.takeIf { it.isNotBlank() }
                            ?.let { add(it) }
                    }
                    if (livekitUrl.isNotBlank()) {
                        val normalizedLk = livekitUrl.trim()
                            .replaceFirst("wss://", "https://", ignoreCase = true)
                            .replaceFirst("ws://", "http://", ignoreCase = true)
                        runCatching { URI(normalizedLk).host }.getOrNull()
                            ?.takeIf { it.isNotBlank() }
                            ?.let { add(it) }
                    }
                    add("firestore.googleapis.com")
                    add("www.youtube-nocookie.com")
                    add("www.youtube.com")
                    add("s.ytimg.com")
                    add("i.ytimg.com")
                    add("www.googleapis.com")
                }.distinct()
                hosts.forEach { host ->
                    launch {
                        runCatching { InetAddress.getAllByName(host) }
                    }
                }
            }
        }
    }

    /**
     * Pre-warms the cached Firebase ID token before Go Live / LiveKit join so the first authenticated
     * call does not block waiting on an initial token IPC fetch.
     */
    suspend fun warmUpAuthToken() {
        withContext(Dispatchers.IO) {
            runCatching { resolveAuthToken(requireAuth = false) }
        }
    }

    private suspend fun resolveAuthToken(requireAuth: Boolean): Result<String?> {
        val provider = authTokenProvider
        if (provider != null) {
            val provided = runCatching { provider.invoke() }.getOrElse { err ->
                if (err is CancellationException) throw err
                return Result.failure(
                    BackendBridgeException(
                        failure = BackendFailureDetails(
                            category = BackendFailureCategory.AUTH_REQUIRED,
                            path = "/",
                            backendErrorCode = "AUTH_TOKEN_UNAVAILABLE",
                            sanitizedDetail = StartupDiagnostics.sanitizeDiagnosticText(
                                err.message ?: "Unable to obtain auth token.",
                                maxLength = 120
                            )
                        ),
                        message = "Unable to obtain auth token.",
                        cause = err
                    )
                )
            }
            if (requireAuth && provided.isNullOrBlank()) {
                return Result.failure(
                    BackendBridgeException(
                        failure = BackendFailureDetails(
                            category = BackendFailureCategory.AUTH_REQUIRED,
                            path = "/",
                            backendErrorCode = "AUTH_TOKEN_MISSING",
                            sanitizedDetail = "Auth token provider returned empty token"
                        ),
                        message = "Unable to obtain auth token."
                    )
                )
            }
            return Result.success(provided)
        }

        val user = auth.currentUser
        if (user == null) {
            return if (requireAuth) {
                Result.failure(
                    BackendBridgeException(
                        failure = BackendFailureDetails(
                            category = BackendFailureCategory.AUTH_REQUIRED,
                            path = "/",
                            backendErrorCode = "SIGN_IN_REQUIRED",
                            sanitizedDetail = "FirebaseAuth currentUser is null"
                        ),
                        message = "Sign in required."
                    )
                )
            } else {
                Result.success(null)
            }
        }
        val token = runCatching { user.getIdToken(false).await().token }.getOrElse { err ->
            if (err is CancellationException) throw err
            return if (requireAuth) {
                Result.failure(classifyException(err, "/"))
            } else {
                Result.success(null)
            }
        }
        if (requireAuth && token.isNullOrBlank()) {
            return Result.failure(
                BackendBridgeException(
                    failure = BackendFailureDetails(
                        category = BackendFailureCategory.AUTH_REQUIRED,
                        path = "/",
                        backendErrorCode = "AUTH_TOKEN_MISSING",
                        sanitizedDetail = "Firebase ID token is empty"
                    ),
                    message = "Unable to obtain auth token."
                )
            )
        }
        return Result.success(token)
    }

    suspend fun getRaw(
        path: String,
        requireAuth: Boolean = true,
        readTimeoutMs: Long? = null
    ): Result<String> {
        val cleanPath = path.substringBefore('?').ifBlank { "/" }
        val targetBase = baseUrl
        if (targetBase.isBlank()) {
            return Result.failure(
                BackendBridgeException(
                    failure = BackendFailureDetails(
                        category = BackendFailureCategory.CONFIG_MISSING,
                        path = cleanPath,
                        backendErrorCode = "HIRAYA_API_BASE_URL_MISSING",
                        sanitizedDetail = "HIRAYA_API_BASE_URL is blank or placeholder"
                    ),
                    message = "External HIRAYA API server URL is not configured (HIRAYA_API_BASE_URL in Secrets panel)."
                )
            )
        }
        val dedupKey = "${if (requireAuth) "auth" else "pub"}:$targetBase$path"
        while (true) {
            val existing = inFlightGets[dedupKey]
            if (existing != null && existing.isActive) {
                try {
                    return existing.await()
                } catch (e: CancellationException) {
                    if (!currentCoroutineContext().isActive) throw e
                    inFlightGets.remove(dedupKey, existing)
                    continue
                }
            }
            var retryForeignCancel = false
            val outcome: Result<String>? = coroutineScope {
                val created = async(Dispatchers.IO) {
                    val startedNs = System.nanoTime()
                    try {
                        val builder = Request.Builder().url("$targetBase$path").get()
                        val tokenRes = resolveAuthToken(requireAuth)
                        if (tokenRes.isFailure) {
                            return@async Result.failure(tokenRes.exceptionOrNull()!!)
                        }
                        tokenRes.getOrNull()?.takeIf { it.isNotBlank() }?.let { tok ->
                            builder.addHeader("Authorization", "Bearer $tok")
                        }
                        executeCancellable(builder.build(), readTimeoutMs = readTimeoutMs).use { resp ->
                            val raw = resp.body?.string().orEmpty()
                            val latencyMs = ((System.nanoTime() - startedNs) / 1_000_000L).coerceAtLeast(0L)
                            if (!resp.isSuccessful) {
                                val parsed = parseHttpError(resp.code, raw, cleanPath)
                                onApiTelemetry?.invoke(
                                    ApiTelemetryEvent(
                                        path = cleanPath,
                                        latencyMs = latencyMs,
                                        httpStatus = resp.code,
                                        succeeded = false,
                                        failureCategory = parsed.failure.category,
                                        reason = parsed.userMessage
                                    )
                                )
                                Result.failure(BackendBridgeException(parsed.failure, parsed.userMessage))
                            } else {
                                onApiTelemetry?.invoke(
                                    ApiTelemetryEvent(
                                        path = cleanPath,
                                        latencyMs = latencyMs,
                                        httpStatus = resp.code,
                                        succeeded = true
                                    )
                                )
                                Result.success(raw)
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        val latencyMs = ((System.nanoTime() - startedNs) / 1_000_000L).coerceAtLeast(0L)
                        val classified = classifyException(e, cleanPath)
                        onApiTelemetry?.invoke(
                            ApiTelemetryEvent(
                                path = cleanPath,
                                latencyMs = latencyMs,
                                httpStatus = classified.failure.httpStatus,
                                succeeded = false,
                                failureCategory = classified.failure.category,
                                reason = classified.message.orEmpty()
                            )
                        )
                        Result.failure(classified)
                    }
                }
                val raced = inFlightGets.putIfAbsent(dedupKey, created)
                if (raced != null && raced.isActive) {
                    created.cancel()
                    try {
                        raced.await()
                    } catch (e: CancellationException) {
                        if (!currentCoroutineContext().isActive) throw e
                        inFlightGets.remove(dedupKey, raced)
                        retryForeignCancel = true
                        null
                    }
                } else {
                    if (raced != null) inFlightGets[dedupKey] = created
                    try {
                        created.await()
                    } catch (e: CancellationException) {
                        created.cancel(e)
                        throw e
                    } finally {
                        inFlightGets.remove(dedupKey, created)
                    }
                }
            }
            if (!retryForeignCancel && outcome != null) {
                return outcome
            }
        }
    }

    suspend fun getJson(
        path: String,
        requireAuth: Boolean = true,
        readTimeoutMs: Long? = null
    ): Result<JSONObject> {
        val cleanPath = path.substringBefore('?').ifBlank { "/" }
        return getRaw(path, requireAuth, readTimeoutMs = readTimeoutMs).mapCatching { raw ->
            parseJsonPayload(raw, cleanPath)
        }
    }

    suspend fun postJson(path: String, payload: JSONObject): Result<JSONObject> {
        val cleanPath = path.substringBefore('?').ifBlank { "/" }
        val targetBase = baseUrl
        if (targetBase.isBlank()) {
            return Result.failure(
                BackendBridgeException(
                    failure = BackendFailureDetails(
                        category = BackendFailureCategory.CONFIG_MISSING,
                        path = cleanPath,
                        backendErrorCode = "HIRAYA_API_BASE_URL_MISSING",
                        sanitizedDetail = "HIRAYA_API_BASE_URL is blank or placeholder"
                    ),
                    message = "External HIRAYA API server URL is not configured (HIRAYA_API_BASE_URL in Secrets panel). Configure the backend URL for PayMongo/LiveKit/Cloudinary/Server Economy actions."
                )
            )
        }

        return withContext(Dispatchers.IO) {
            try {
                val tokenRes = resolveAuthToken(requireAuth = true)
                val idToken = tokenRes.getOrElse { err ->
                    val bridgeErr = if (err is BackendBridgeException) {
                        BackendBridgeException(
                            failure = err.failure.copy(path = cleanPath),
                            message = err.message ?: "Sign in required.",
                            cause = err.cause
                        )
                    } else {
                        classifyException(err, cleanPath)
                    }
                    return@withContext Result.failure(bridgeErr)
                }
                if (idToken.isNullOrBlank()) {
                    return@withContext Result.failure(
                        BackendBridgeException(
                            failure = BackendFailureDetails(
                                category = BackendFailureCategory.AUTH_REQUIRED,
                                path = cleanPath,
                                backendErrorCode = "AUTH_TOKEN_MISSING",
                                sanitizedDetail = "Unable to obtain Firebase ID token"
                            ),
                            message = "Unable to obtain auth token."
                        )
                    )
                }
                val startedNs = System.nanoTime()
                val req = Request.Builder()
                    .url("$targetBase$path")
                    .addHeader("Authorization", "Bearer $idToken")
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                try {
                    executeCancellable(req).use { resp ->
                        val raw = resp.body?.string().orEmpty()
                        val latencyMs = ((System.nanoTime() - startedNs) / 1_000_000L).coerceAtLeast(0L)
                        if (!resp.isSuccessful) {
                            val parsed = parseHttpError(resp.code, raw, cleanPath)
                            onApiTelemetry?.invoke(
                                ApiTelemetryEvent(
                                    path = cleanPath,
                                    latencyMs = latencyMs,
                                    httpStatus = resp.code,
                                    succeeded = false,
                                    failureCategory = parsed.failure.category,
                                    reason = parsed.userMessage
                                )
                            )
                            Result.failure(BackendBridgeException(parsed.failure, parsed.userMessage))
                        } else {
                            val parsedRes = runCatching { parseJsonPayload(raw, cleanPath, httpStatus = resp.code) }
                            onApiTelemetry?.invoke(
                                ApiTelemetryEvent(
                                    path = cleanPath,
                                    latencyMs = latencyMs,
                                    httpStatus = resp.code,
                                    succeeded = parsedRes.isSuccess,
                                    failureCategory = (parsedRes.exceptionOrNull() as? BackendBridgeException)?.failure?.category,
                                    reason = parsedRes.exceptionOrNull()?.message.orEmpty()
                                )
                            )
                            parsedRes
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val latencyMs = ((System.nanoTime() - startedNs) / 1_000_000L).coerceAtLeast(0L)
                    val classified = classifyException(e, cleanPath)
                    onApiTelemetry?.invoke(
                        ApiTelemetryEvent(
                            path = cleanPath,
                            latencyMs = latencyMs,
                            httpStatus = classified.failure.httpStatus,
                            succeeded = false,
                            failureCategory = classified.failure.category,
                            reason = classified.message.orEmpty()
                        )
                    )
                    Result.failure(classified)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(classifyException(e, cleanPath))
            }
        }
    }

    internal fun extractErrorMessage(httpCode: Int, raw: String, path: String): String =
        parseHttpError(httpCode, raw, path.substringBefore('?').ifBlank { "/" }).userMessage

    internal fun extractFailureDetails(httpCode: Int, raw: String, path: String): BackendFailureDetails =
        parseHttpError(httpCode, raw, path.substringBefore('?').ifBlank { "/" }).failure

    private fun parseHttpError(httpCode: Int, raw: String, cleanPath: String): ParsedHttpError {
        val errJson = runCatching { JSONObject(raw) }.getOrNull()
        val errorObj = errJson?.optJSONObject("error")
        val rawErr = when {
            errorObj != null -> errorObj.optString("message").ifBlank { errorObj.optString("error") }
            else -> errJson?.optString("error").orEmpty()
        }.ifBlank {
            errJson?.optString("message").orEmpty()
        }
        val rawCode = errJson?.optString("code")?.takeIf { it.isNotBlank() }
            ?: errJson?.optString("errorCode")?.takeIf { it.isNotBlank() }
            ?: errorObj?.optString("code")?.takeIf { it.isNotBlank() }

        val isHtml = looksLikeHtml(raw)
        val isDeploymentProtection = (httpCode == 401 || httpCode == 403) &&
            (rawErr.contains("Protected deployment", ignoreCase = true) ||
                raw.contains("Protected deployment", ignoreCase = true) ||
                raw.contains("vercel.com/sso-api", ignoreCase = true))

        val category = classifyHttpStatus(httpCode)
        val sanitizedCode = sanitizeBackendErrorCode(rawCode) ?: when {
            isDeploymentProtection -> "VERCEL_DEPLOYMENT_PROTECTION"
            isHtml -> "HTTP_${httpCode}_HTML"
            else -> "HTTP_$httpCode"
        }

        val cleanErrMsg = StartupDiagnostics.sanitizeDiagnosticText(rawErr, maxLength = 200)
        val userMessage = when {
            isDeploymentProtection ->
                "Backend URL blocked by Vercel Deployment Protection (HTTP $httpCode). Disable Deployment Protection in Vercel Project Settings -> Deployment Protection for HIRAYA_API_BASE_URL."
            cleanErrMsg.isNotBlank() -> cleanErrMsg
            isHtml ->
                "Server returned HTTP $httpCode HTML page instead of JSON for $cleanPath. Verify HIRAYA_API_BASE_URL."
            else ->
                "Server returned HTTP $httpCode"
        }

        val sanitizedDetail = when {
            isDeploymentProtection -> "Vercel Deployment Protection blocked request (SSO HTML)"
            cleanErrMsg.isNotBlank() -> cleanErrMsg.take(160)
            isHtml -> "HTML error page returned instead of JSON"
            raw.isNotBlank() -> StartupDiagnostics.sanitizeDiagnosticText(raw, maxLength = 160)
            else -> "Empty response body"
        }

        return ParsedHttpError(
            failure = BackendFailureDetails(
                category = category,
                path = cleanPath,
                httpStatus = httpCode,
                backendErrorCode = sanitizedCode,
                sanitizedDetail = sanitizedDetail,
                isHtmlResponse = isHtml,
                isDeploymentProtection = isDeploymentProtection
            ),
            userMessage = userMessage
        )
    }

    private fun looksLikeHtml(raw: String): Boolean {
        val t = raw.trimStart()
        return t.startsWith("<!", ignoreCase = true) || t.startsWith("<html", ignoreCase = true)
    }

    private fun parseJsonPayload(raw: String, path: String, httpStatus: Int? = null): JSONObject {
        val trimmed = raw.trim()
        val cleanPath = path.substringBefore('?').ifBlank { "/" }
        return when {
            trimmed.isEmpty() -> JSONObject()
            trimmed.startsWith("[") -> JSONObject().put("items", JSONArray(trimmed))
            trimmed.startsWith("{") -> JSONObject(trimmed)
            looksLikeHtml(trimmed) -> throw BackendBridgeException(
                failure = BackendFailureDetails(
                    category = BackendFailureCategory.RESPONSE_PARSE,
                    path = cleanPath,
                    httpStatus = httpStatus,
                    backendErrorCode = "UNEXPECTED_HTML_RESPONSE",
                    sanitizedDetail = "2xx response returned HTML instead of JSON",
                    isHtmlResponse = true
                ),
                message = "HIRAYA_API_BASE_URL returned an HTML page instead of JSON for $cleanPath. Make sure HIRAYA_API_BASE_URL points to your deployed public API server (not an auth-protected preview URL)."
            )
            else -> throw BackendBridgeException(
                failure = BackendFailureDetails(
                    category = BackendFailureCategory.RESPONSE_PARSE,
                    path = cleanPath,
                    httpStatus = httpStatus,
                    backendErrorCode = "NON_JSON_RESPONSE",
                    sanitizedDetail = "2xx response returned non-JSON payload"
                ),
                message = "HIRAYA_API_BASE_URL returned unexpected non-JSON response for $cleanPath."
            )
        }
    }
}
