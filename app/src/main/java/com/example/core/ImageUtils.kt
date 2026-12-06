package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import coil.memory.MemoryCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.min

object ImageUtils {
    const val MAX_AVATAR_LEN = 65536
    const val MAX_COVER_LEN = 131072
    const val MAX_PROFILE_COVER_LEN = 204800
    const val MAX_FEED_IMAGE_LEN = 262144

    private val decodedDataUrlCache = object : LruCache<String, ByteArray>(4 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ByteArray): Int = value.size.coerceAtLeast(1)
    }

    fun dataUrlCacheKey(dataUrl: String): String = "data_${dataUrl.length}_${dataUrl.hashCode()}"

    fun getCachedDataUrlBytes(dataUrl: String): ByteArray? {
        if (!dataUrl.startsWith("data:image/")) return null
        return decodedDataUrlCache.get(dataUrlCacheKey(dataUrl))
    }

    fun clearDecodedCache() {
        decodedDataUrlCache.evictAll()
    }

    fun trimDecodedCache() {
        decodedDataUrlCache.trimToSize(decodedDataUrlCache.maxSize() / 2)
    }

    /**
     * Pure matcher verifying whether a Coil [MemoryCache.Key.key] belongs to [urlOrDataUrl],
     * covering both `https://` URL keys (`url_<raw>_<px>`) and hashed `data:image/` keys
     * (`data_<dataUrlCacheKey>_<px>`).
     */
    internal fun matchesCoilCacheKey(cacheKey: String, urlOrDataUrl: String): Boolean {
        val raw = urlOrDataUrl.trim()
        if (raw.isBlank() || cacheKey.isBlank()) return false
        if (raw.startsWith("data:image/")) {
            val hashed = dataUrlCacheKey(raw)
            return cacheKey == raw ||
                cacheKey == hashed ||
                cacheKey.startsWith("${hashed}_") ||
                cacheKey.startsWith("data_${hashed}_")
        }
        return cacheKey == raw || cacheKey.startsWith("url_${raw}_")
    }

    /**
     * Evicts a changed profile avatar/cover URL from Coil's memory and disk caches (plus decoded
     * data-URL cache) so newly uploaded images appear immediately everywhere without stale frames.
     */
    @OptIn(ExperimentalCoilApi::class)
    fun invalidateImageCache(context: Context, urlOrDataUrl: String?) {
        val raw = urlOrDataUrl?.trim().orEmpty()
        if (raw.isBlank()) return
        val isDataUrl = raw.startsWith("data:image/")
        if (isDataUrl) {
            decodedDataUrlCache.remove(dataUrlCacheKey(raw))
        }
        runCatching {
            val loader = context.applicationContext.imageLoader
            loader.memoryCache?.let { mem ->
                mem.remove(MemoryCache.Key(raw))
                val matchingKeys = mem.keys.filter { key ->
                    matchesCoilCacheKey(key.key, raw)
                }
                matchingKeys.forEach { mem.remove(it) }
            }
            if (!isDataUrl) {
                loader.diskCache?.remove(raw)
            }
        }
    }

    suspend fun decodeDataUrlToBytesAsync(dataUrl: String): ByteArray? {
        if (!dataUrl.startsWith("data:image/")) return null
        val cacheKey = dataUrlCacheKey(dataUrl)
        decodedDataUrlCache.get(cacheKey)?.let { return it }
        return withContext(Dispatchers.Default) {
            decodeDataUrlToBytes(dataUrl)
        }
    }

    suspend fun compressUriToDataUrl(
        context: Context,
        uri: Uri,
        maxWidth: Int = 720,
        maxHeight: Int = 720,
        maxDataUrlLength: Int = MAX_FEED_IMAGE_LEN
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeScaledBitmap(context, uri, maxWidth, maxHeight)
                ?: error("Unable to read selected image.")
            val qualities = listOf(82, 70, 58, 45, 34)
            val scales = listOf(1.0f, 0.8f, 0.65f, 0.5f)
            for (scale in scales) {
                val targetW = (bitmap.width * scale).toInt().coerceAtLeast(64)
                val targetH = (bitmap.height * scale).toInt().coerceAtLeast(64)
                val scaled = if (scale == 1.0f) {
                    bitmap
                } else {
                    Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
                }
                for (q in qualities) {
                    val out = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, q, out)
                    val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    val dataUrl = "data:image/jpeg;base64,$encoded"
                    if (dataUrl.length <= maxDataUrlLength) {
                        if (scaled !== bitmap) scaled.recycle()
                        bitmap.recycle()
                        return@runCatching dataUrl
                    }
                }
                if (scaled !== bitmap) scaled.recycle()
            }
            bitmap.recycle()
            error("Image is too large even after compression. Please pick a smaller image.")
        }
    }

    suspend fun decodeBitmapForAi(
        context: Context,
        uri: Uri,
        maxDim: Int = 768
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching { decodeScaledBitmap(context, uri, maxDim, maxDim) }.getOrNull()
    }

    fun decodeDataUrlToBytes(dataUrl: String): ByteArray? {
        if (!dataUrl.startsWith("data:image/")) return null
        val cacheKey = dataUrlCacheKey(dataUrl)
        decodedDataUrlCache.get(cacheKey)?.let { return it }
        val commaIdx = dataUrl.indexOf(',')
        if (commaIdx <= 0) return null
        val b64 = dataUrl.substring(commaIdx + 1)
        val bytes = runCatching { Base64.decode(b64, Base64.DEFAULT) }.getOrNull() ?: return null
        if (bytes.size <= 1024 * 1024) {
            decodedDataUrlCache.put(cacheKey, bytes)
        }
        return bytes
    }

    private fun decodeScaledBitmap(
        context: Context,
        uri: Uri,
        maxWidth: Int,
        maxHeight: Int
    ): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val rawW = boundsOpts.outWidth
        val rawH = boundsOpts.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        var sampleSize = 1
        while (rawW / sampleSize > maxWidth * 2 || rawH / sampleSize > maxHeight * 2) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val ratio = min(maxWidth.toFloat() / decoded.width, maxHeight.toFloat() / decoded.height)
            .coerceAtMost(1f)
        if (ratio >= 0.99f) return decoded
        val outW = (decoded.width * ratio).toInt().coerceAtLeast(1)
        val outH = (decoded.height * ratio).toInt().coerceAtLeast(1)
        val resized = Bitmap.createScaledBitmap(decoded, outW, outH, true)
        if (resized !== decoded) decoded.recycle()
        return resized
    }
}
