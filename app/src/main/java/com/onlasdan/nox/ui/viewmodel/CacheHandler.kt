package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

private const val BYTES_PER_KIB = 1024.0
private const val CACHE_CLEAR_SETTLE_DELAY_MS = 150L

/**
 * Measures the app cache size and deletes cache directories.
 */
internal class CacheHandler(
    private val application: Application,
    private val scope: CoroutineScope,
) {
    private val _cacheSizeMb = MutableStateFlow(0.0)

    /**
     * The current cache size mb as a flow.
     */
    public val cacheSizeMb: StateFlow<Double> = _cacheSizeMb.asStateFlow()

    /**
     * Performs the refresh cache size operation.
     * @param delayMs the delay ms.
     */
    public fun refreshCacheSize(delayMs: Long = 0L) {
        scope.launch(Dispatchers.IO) {
            if (delayMs > 0L) {
                delay(delayMs)
            }
            _cacheSizeMb.value = calculateCacheSizeMb()
        }
    }

    private fun calculateCacheSizeMb(): Double {
        val dirs =
            listOfNotNull(application.cacheDir, application.codeCacheDir, application.externalCacheDir)
                .distinct()
        val totalBytes = dirs.sumOf { directorySizeBytes(it) }
        return totalBytes / (BYTES_PER_KIB * BYTES_PER_KIB)
    }

    private fun directorySizeBytes(dir: File?): Long {
        if (dir == null || !dir.exists()) {
            return 0L
        }
        return runCatching {
            dir
                .walkTopDown()
                .filter { it.isFile }
                .sumOf { it.length() }
        }.getOrDefault(0L)
    }

    private fun deleteDirChildrenSafely(dir: File?, skipWebViewFolder: Boolean) {
        if (dir == null || !dir.exists()) {
            return
        }
        dir.listFiles()?.forEach { child ->
            if (!skipWebViewFolder || !child.name.equals("WebView", ignoreCase = true)) {
                try {
                    child.deleteRecursively()
                } catch (_: Throwable) {
                }
            }
        }
    }

    /**
     * Deletes the app cache directories and refreshes the cache size.
     * @param hasActiveWebViews whether WebViews are still active.
     */
    public suspend fun clearCacheDirs(hasActiveWebViews: Boolean) {
        deleteDirChildrenSafely(application.cacheDir, skipWebViewFolder = hasActiveWebViews)
        deleteDirChildrenSafely(application.codeCacheDir, skipWebViewFolder = hasActiveWebViews)
        deleteDirChildrenSafely(application.externalCacheDir, skipWebViewFolder = false)
        delay(CACHE_CLEAR_SETTLE_DELAY_MS)
        _cacheSizeMb.value = calculateCacheSizeMb()
    }
}
