package com.example.core

import android.content.Context
import okhttp3.Call
import okhttp3.EventListener
import okhttp3.Handshake
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Independent service bucket classification so a slow third-party provider (e.g. YouTube search,
 * payment gateway, AI moderation) or a Firestore REST fallback never triggers a global HIRAYA
 * "Slow server response" warning.
 */
enum class ApiServiceBucket {
    CORE_BACKEND,
    YOUTUBE,
    LIVEKIT,
    FIRESTORE_REST,
    EXTERNAL_PROVIDER
}

/**
 * Sanitized HTTP phase timings captured strictly from real OkHttp requests via [EventListener].
 * Never carries query strings, auth headers, tokens, cookies, or PII.
 */
data class HttpRequestTimingSample(
    val host: String,
    val path: String,
    val bucket: ApiServiceBucket,
    val dnsMs: Long = 0L,
    val connectMs: Long = 0L,
    val tlsMs: Long = 0L,
    val ttfbMs: Long = 0L,
    val totalMs: Long = 0L,
    val responseBytes: Long = 0L,
    val throughputKbps: Int = 0,
    val httpStatus: Int? = null,
    val succeeded: Boolean = true,
    val recordedAtMs: Long = System.currentTimeMillis()
)

/**
 * Sanitized runtime performance metric entry stored in memory and optionally appended to the
 * background diagnostics trace file (never shown in production UI).
 */
data class PerformanceMetricEntry(
    val category: String,
    val name: String,
    val durationMs: Long,
    val detail: String = "",
    val recordedAtMs: Long = System.currentTimeMillis()
)

/**
 * Maps a HIRAYA backend route path to its isolated [ApiServiceBucket].
 */
object ServiceBucketClassifier {
    fun classifyBackendPath(rawPath: String): ApiServiceBucket {
        val clean = rawPath.substringBefore('?').trim().lowercase(Locale.ROOT)
        return when {
            clean.startsWith("/api/youtube") -> ApiServiceBucket.YOUTUBE
            clean.startsWith("/api/moderation") -> ApiServiceBucket.EXTERNAL_PROVIDER
            clean.startsWith("/api/paymongo") -> ApiServiceBucket.EXTERNAL_PROVIDER
            clean.startsWith("/api/livekit") -> ApiServiceBucket.CORE_BACKEND
            else -> ApiServiceBucket.CORE_BACKEND
        }
    }

    fun classifyHostAndPath(host: String, rawPath: String): ApiServiceBucket {
        val lowerHost = host.trim().lowercase(Locale.ROOT)
        return when {
            lowerHost.contains("youtube") ||
                lowerHost.contains("ytimg") ||
                lowerHost.contains("googlevideo") ||
                (lowerHost == "www.googleapis.com" && rawPath.startsWith("/youtube/")) ->
                ApiServiceBucket.YOUTUBE

            lowerHost == "firestore.googleapis.com" ->
                ApiServiceBucket.FIRESTORE_REST

            lowerHost.contains("livekit") ->
                ApiServiceBucket.LIVEKIT

            lowerHost.contains("cloudinary") || lowerHost.contains("paymongo") ->
                ApiServiceBucket.EXTERNAL_PROVIDER

            else -> classifyBackendPath(rawPath)
        }
    }
}

/**
 * Lightweight OkHttp [EventListener.Factory] that measures real DNS, TCP connect, TLS handshake,
 * TTFB, total RTT, and response throughput on actual in-flight app requests with zero synthetic
 * background speed tests.
 */
class HirayaHttpEventListenerFactory(
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val onSample: (HttpRequestTimingSample) -> Unit
) : EventListener.Factory {

    override fun create(call: Call): EventListener {
        val url = call.request().url
        val host = url.host
        val cleanPath = url.encodedPath.ifBlank { "/" }.take(96)
        val bucket = ServiceBucketClassifier.classifyHostAndPath(host, cleanPath)
        return CallTimingListener(
            host = host,
            path = cleanPath,
            bucket = bucket,
            clockMs = clockMs,
            onSample = onSample
        )
    }

    private class CallTimingListener(
        private val host: String,
        private val path: String,
        private val bucket: ApiServiceBucket,
        private val clockMs: () -> Long,
        private val onSample: (HttpRequestTimingSample) -> Unit
    ) : EventListener() {
        private var callStartNs: Long = 0L
        private var dnsStartNs: Long = 0L
        private var dnsMs: Long = 0L
        private var connectStartNs: Long = 0L
        private var connectMs: Long = 0L
        private var tlsStartNs: Long = 0L
        private var tlsMs: Long = 0L
        private var requestDoneNs: Long = 0L
        private var ttfbMs: Long = 0L
        private var bodyStartNs: Long = 0L
        private var responseBytes: Long = 0L
        private var bodyDurationMs: Long = 0L
        private var httpStatus: Int? = null
        private var emitted: Boolean = false

        private fun elapsedMs(startNs: Long, endNs: Long): Long {
            if (startNs <= 0L || endNs <= startNs) return 0L
            return ((endNs - startNs) / 1_000_000L).coerceAtLeast(0L)
        }

        override fun callStart(call: Call) {
            callStartNs = System.nanoTime()
        }

        override fun dnsStart(call: Call, domainName: String) {
            dnsStartNs = System.nanoTime()
        }

        override fun dnsEnd(call: Call, domainName: String, inetAddressList: List<InetAddress>) {
            dnsMs += elapsedMs(dnsStartNs, System.nanoTime())
            dnsStartNs = 0L
        }

        override fun connectStart(call: Call, inetSocketAddress: InetSocketAddress, proxy: Proxy) {
            connectStartNs = System.nanoTime()
        }

        override fun secureConnectStart(call: Call) {
            tlsStartNs = System.nanoTime()
        }

        override fun secureConnectEnd(call: Call, handshake: Handshake?) {
            tlsMs += elapsedMs(tlsStartNs, System.nanoTime())
            tlsStartNs = 0L
        }

        override fun connectEnd(
            call: Call,
            inetSocketAddress: InetSocketAddress,
            proxy: Proxy,
            protocol: Protocol?
        ) {
            connectMs += elapsedMs(connectStartNs, System.nanoTime())
            connectStartNs = 0L
        }

        override fun requestHeadersEnd(call: Call, request: Request) {
            requestDoneNs = System.nanoTime()
        }

        override fun requestBodyEnd(call: Call, byteCount: Long) {
            requestDoneNs = System.nanoTime()
        }

        override fun responseHeadersStart(call: Call) {
            if (requestDoneNs > 0L && ttfbMs == 0L) {
                ttfbMs = elapsedMs(requestDoneNs, System.nanoTime())
            }
        }

        override fun responseHeadersEnd(call: Call, response: Response) {
            httpStatus = response.code
        }

        override fun responseBodyStart(call: Call) {
            bodyStartNs = System.nanoTime()
        }

        override fun responseBodyEnd(call: Call, byteCount: Long) {
            responseBytes = byteCount.coerceAtLeast(0L)
            bodyDurationMs = elapsedMs(bodyStartNs, System.nanoTime())
        }

        override fun callEnd(call: Call) {
            emit(succeeded = true)
        }

        override fun callFailed(call: Call, ioe: IOException) {
            if (call.isCanceled()) return
            emit(succeeded = false)
        }

        override fun canceled(call: Call) {
            emitted = true
        }

        private fun emit(succeeded: Boolean) {
            if (emitted || callStartNs <= 0L) return
            emitted = true
            val totalMs = elapsedMs(callStartNs, System.nanoTime())
            val effectiveBodyMs = bodyDurationMs.coerceAtLeast(1L)
            val throughputKbps = if (responseBytes >= 1_024L) {
                ((responseBytes * 8L) / effectiveBodyMs).coerceIn(1L, 1_000_000L).toInt()
            } else {
                0
            }
            val code = httpStatus
            val isSuccess = succeeded && (code == null || code in 200..399)
            onSample(
                HttpRequestTimingSample(
                    host = host,
                    path = path,
                    bucket = bucket,
                    dnsMs = dnsMs,
                    connectMs = connectMs,
                    tlsMs = tlsMs,
                    ttfbMs = ttfbMs,
                    totalMs = totalMs,
                    responseBytes = responseBytes,
                    throughputKbps = throughputKbps,
                    httpStatus = code,
                    succeeded = isSuccess,
                    recordedAtMs = clockMs()
                )
            )
        }
    }
}

/**
 * Thread-safe, sanitized real-time performance telemetry store capturing Go Live milestones,
 * camera first-frame latency, LiveKit connection times, YouTube search/thumbnail/playback timings,
 * and backend request phases. Never exposes UI in production and strips secrets/PII on ingest.
 */
object PerformanceMetricTracker {
    private const val MAX_ENTRIES = 120
    private val lock = Any()
    private val ring = ArrayDeque<PerformanceMetricEntry>(MAX_ENTRIES)
    private val latestByKey = ConcurrentHashMap<String, PerformanceMetricEntry>()
    private val activeSpanStartsNs = ConcurrentHashMap<String, Long>()

    fun beginSpan(spanKey: String) {
        if (spanKey.isBlank()) return
        activeSpanStartsNs[spanKey] = System.nanoTime()
    }

    fun endSpan(
        spanKey: String,
        category: String,
        name: String,
        detail: String = "",
        context: Context? = null
    ): Long? {
        val started = activeSpanStartsNs.remove(spanKey) ?: return null
        val durationMs = ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(0L)
        record(
            category = category,
            name = name,
            durationMs = durationMs,
            detail = detail,
            context = context
        )
        return durationMs
    }

    fun peekSpanElapsedMs(spanKey: String): Long? {
        val started = activeSpanStartsNs[spanKey] ?: return null
        return ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(0L)
    }

    fun clearSpan(spanKey: String) {
        activeSpanStartsNs.remove(spanKey)
    }

    fun record(
        category: String,
        name: String,
        durationMs: Long,
        detail: String = "",
        context: Context? = null,
        persistToTrace: Boolean = true
    ) {
        val safeCategory = StartupDiagnostics.sanitizeDiagnosticText(category, maxLength = 24)
            .ifBlank { "PERF" }
        val safeName = StartupDiagnostics.sanitizeDiagnosticText(name, maxLength = 48)
            .ifBlank { "metric" }
        val safeDetail = StartupDiagnostics.sanitizeDiagnosticText(detail, maxLength = 140)
        val entry = PerformanceMetricEntry(
            category = safeCategory,
            name = safeName,
            durationMs = durationMs.coerceAtLeast(0L),
            detail = safeDetail,
            recordedAtMs = System.currentTimeMillis()
        )
        synchronized(lock) {
            if (ring.size >= MAX_ENTRIES) {
                ring.removeFirst()
            }
            ring.addLast(entry)
        }
        latestByKey["$safeCategory:$safeName"] = entry
        if (persistToTrace) {
            val summary = buildString {
                append(safeName).append('=').append(entry.durationMs).append("ms")
                if (safeDetail.isNotEmpty()) {
                    append(' ').append(safeDetail)
                }
            }
            StartupDiagnostics.recordPerformanceMetric(
                category = safeCategory,
                summary = summary,
                context = context
            )
        }
    }

    fun latest(category: String, name: String): PerformanceMetricEntry? =
        latestByKey["$category:$name"]

    fun recentEntries(limit: Int = 50): List<PerformanceMetricEntry> = synchronized(lock) {
        if (limit <= 0) return emptyList()
        if (ring.size <= limit) ring.toList() else ring.takeLast(limit)
    }

    fun clearForTesting() {
        synchronized(lock) { ring.clear() }
        latestByKey.clear()
        activeSpanStartsNs.clear()
    }
}
