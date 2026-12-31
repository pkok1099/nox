package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import com.onlasdan.nox.runQuietly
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
    private val webViewGate: NextLaunchCleanupWebViewGate? = null,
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

    /**
     * Deletes the children of [dir], except the WebView folder when
     * [skipWebViewFolder] is true. The WebView folder is handled first; when a
     * [webViewGate] exists, its deletion is atomic with WebView creation.
     * @param dir the cache directory.
     * @param skipWebViewFolder whether the caller wants the WebView folder kept.
     * @return false only when the WebView folder had to be skipped because a
     * WebView already started.
     */
    private fun deleteDirChildrenSafely(dir: File?, skipWebViewFolder: Boolean): Boolean {
        if (dir == null || !dir.exists()) {
            return true
        }
        val children = dir.listFiles() ?: return true
        val webViewFolders = children.filter { child -> child.name.equals("WebView", ignoreCase = true) }
        val otherChildren = children.filterNot { child -> child.name.equals("WebView", ignoreCase = true) }
        val webViewFolderCleared = clearWebViewFolders(webViewFolders, skipWebViewFolder)
        otherChildren.forEach { child -> runQuietly { child.deleteRecursively() } }
        return webViewFolderCleared
    }

    /** Deletes the WebView cache folders under the cleanup gate. */
    private fun clearWebViewFolders(folders: List<File>, skipWebViewFolder: Boolean): Boolean {
        if (skipWebViewFolder) {
            return true
        }
        return folders.all { folder -> clearWebViewFolder(folder) }
    }

    /** Deletes one WebView cache folder unless a WebView already started. */
    private fun clearWebViewFolder(folder: File): Boolean {
        val gate = webViewGate
        if (gate == null) {
            runQuietly { folder.deleteRecursively() }
            return true
        }
        // Deleting the WebView cache folder and starting a WebView are mutually
        // exclusive, so a cold-start cleanup cannot pull the cache out from
        // under a WebView that is being created.
        return gate.runIfNotStarted { runQuietly { folder.deleteRecursively() } } != null
    }

    /**
     * Deletes the app cache directories and refreshes the cache size.
     * @param hasActiveWebViews whether WebViews are still active.
     * @return false when the WebView cache folder could not be cleared because
     * a WebView started first.
     */
    public suspend fun clearCacheDirs(hasActiveWebViews: Boolean): Boolean {
        var webViewFolderCleared =
            deleteDirChildrenSafely(application.cacheDir, skipWebViewFolder = hasActiveWebViews)
        webViewFolderCleared =
            deleteDirChildrenSafely(application.codeCacheDir, skipWebViewFolder = hasActiveWebViews) &&
            webViewFolderCleared
        webViewFolderCleared =
            deleteDirChildrenSafely(application.externalCacheDir, skipWebViewFolder = false) &&
            webViewFolderCleared
        delay(CACHE_CLEAR_SETTLE_DELAY_MS)
        _cacheSizeMb.value = calculateCacheSizeMb()
        return webViewFolderCleared
    }
}
