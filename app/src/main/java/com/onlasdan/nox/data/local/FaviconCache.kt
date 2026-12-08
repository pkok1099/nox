package com.onlasdan.nox.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.core.graphics.scale
import java.io.File
import java.io.FileOutputStream

private const val MEMORY_CACHE_MAX_ENTRIES = 96
private const val PNG_COMPRESSION_QUALITY = 90
private const val MAX_FAVICON_SIDE_PX = 64

/**
 * The favicon cache singleton.
 */
public object FaviconCache {
    private val memoryCache = LruCache<String, Bitmap>(MEMORY_CACHE_MAX_ENTRIES)

    private fun normalizeDomain(domain: String): String = domain.trim().lowercase().removePrefix("www.")

    private fun cacheFile(context: Context, domain: String): File {
        val dir =
            File(context.cacheDir, "favicons").apply {
                if (!exists()) {
                    mkdirs()
                }
            }
        val safeName = normalizeDomain(domain).replace(Regex("[^a-z0-9._-]"), "_")
        return File(dir, "$safeName.png")
    }

    /**
     * Returns the memory.
     * @param domain the domain.
     * @return the memory, or null if not found.
     */
    public fun getMemory(domain: String): Bitmap? {
        val key = normalizeDomain(domain)
        if (key.isEmpty()) {
            return null
        }
        return memoryCache.get(key)
    }

    /**
     * Returns the or null.
     * @param context the context.
     * @param domain the domain.
     * @return the or null, or null if not found.
     */
    public fun loadOrNull(context: Context, domain: String): Bitmap? {
        val key = normalizeDomain(domain)
        return if (key.isEmpty()) {
            null
        } else {
            memoryCache.get(key) ?: loadFromDisk(context, key)
        }
    }

    private fun loadFromDisk(context: Context, key: String): Bitmap? {
        val file = cacheFile(context, key)
        val bmp =
            if (file.exists()) {
                runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
            } else {
                null
            }
        if (bmp != null) {
            memoryCache.put(key, bmp)
        }
        return bmp
    }

    /**
     * Performs the put operation.
     */
    public fun put(
        context: Context,
        domain: String,
        bitmap: Bitmap,
        persistToDisk: Boolean = true,
    ) {
        val key = normalizeDomain(domain)
        if (key.isEmpty() || bitmap.isRecycled) {
            return
        }
        val scaled = scaleForFavicon(bitmap)
        memoryCache.put(key, scaled)
        if (!persistToDisk) {
            return
        }
        try {
            val file = cacheFile(context, key)
            FileOutputStream(file).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, PNG_COMPRESSION_QUALITY, out)
            }
        } catch (_: Throwable) {
        }
    }

    /**
     * Returns the scale for favicon.
     * @param bitmap the bitmap.
     * @return the for favicon.
     */
    public fun scaleForFavicon(bitmap: Bitmap): Bitmap {
        val maxSide = MAX_FAVICON_SIDE_PX
        val w = bitmap.width.coerceAtLeast(1)
        val h = bitmap.height.coerceAtLeast(1)
        return if (w > maxSide || h > maxSide) {
            val ratio = minOf(maxSide.toFloat() / w, maxSide.toFloat() / h)
            val nw = (w * ratio).toInt().coerceAtLeast(1)
            val nh = (h * ratio).toInt().coerceAtLeast(1)
            bitmap.scale(nw, nh, true)
        } else {
            bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: bitmap
        }
    }
}
