package com.example.core

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.util.Collections

/**
 * Lightweight in-memory cache of the most recent rendered camera frame per participant UID
 * (plus [LOCAL_KEY] for the device's own camera). Keeps active cameras visually steady with zero
 * black flicker or loading-spinner flash across Setup -> Go Live transitions, CameraX -> WebRTC
 * handoffs, YouTube Watch Together layout switches, seat moves, and brief reconnects.
 *
 * Cleared immediately whenever a participant explicitly turns their camera OFF or leaves the room.
 */
object CameraFrameSnapshotCache {
    const val LOCAL_KEY = "__local_camera__"
    private const val MAX_ENTRIES = 16
    private const val MAX_DIMENSION_PX = 480

    private val frames: MutableMap<String, ImageBitmap> = Collections.synchronizedMap(
        object : LinkedHashMap<String, ImageBitmap>(MAX_ENTRIES + 2, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?): Boolean {
                return size > MAX_ENTRIES
            }
        }
    )

    fun putBitmap(
        key: String,
        source: Bitmap?,
        flipHorizontal: Boolean = false,
        alsoStoreAsLocal: Boolean = false
    ) {
        if (key.isBlank() || source == null || source.isRecycled) return
        val srcW = source.width
        val srcH = source.height
        if (srcW <= 1 || srcH <= 1) return
        val prepared = runCatching {
            val maxSide = maxOf(srcW, srcH)
            val scale = if (maxSide > MAX_DIMENSION_PX) {
                MAX_DIMENSION_PX.toFloat() / maxSide.toFloat()
            } else {
                1f
            }
            if (scale >= 0.99f && !flipHorizontal) {
                source.asImageBitmap()
            } else {
                val matrix = Matrix().apply {
                    postScale(if (flipHorizontal) -scale else scale, scale)
                }
                val transformed = Bitmap.createBitmap(source, 0, 0, srcW, srcH, matrix, true)
                if (transformed !== source) {
                    runCatching { source.recycle() }
                }
                transformed.asImageBitmap()
            }
        }.getOrNull() ?: return
        frames[key] = prepared
        if (alsoStoreAsLocal && key != LOCAL_KEY) {
            frames[LOCAL_KEY] = prepared
        }
    }

    fun putImageBitmap(key: String, image: ImageBitmap) {
        if (key.isBlank()) return
        frames[key] = image
    }

    fun get(key: String): ImageBitmap? {
        if (key.isBlank()) return null
        return frames[key]
    }

    fun getForParticipant(uid: String, fallbackToLocal: Boolean): ImageBitmap? {
        if (uid.isNotBlank()) {
            frames[uid]?.let { return it }
        }
        return if (fallbackToLocal) frames[LOCAL_KEY] else null
    }

    fun clear(key: String) {
        if (key.isBlank()) return
        frames.remove(key)
    }

    fun clearLocal(localUid: String? = null) {
        frames.remove(LOCAL_KEY)
        if (!localUid.isNullOrBlank()) {
            frames.remove(localUid)
        }
    }

    fun clearRemote() {
        synchronized(frames) {
            val localFrame = frames[LOCAL_KEY]
            frames.clear()
            if (localFrame != null) {
                frames[LOCAL_KEY] = localFrame
            }
        }
    }

    fun clearAll() {
        frames.clear()
    }
}
