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
import java.util.UUID

private const val BYTES_PER_KIB = 1024.0
private const val CACHE_CLEAR_SETTLE_DELAY_MS = 150L

/** Suffix of a WebView cache folder that was detached from its live path. */
internal const val WEBVIEW_CLEAR_TOMBSTONE_SUFFIX = ".nox-clearing-"

/**
 * Who owns a cache clear and therefore which WebView-folder guard applies.
 */
internal enum class CacheClearPolicy {
    /** A user or lifecycle clear: delete the WebView folder unless a WebView is active. */
    MANUAL,

    /** The startup cleanup: delete the WebView folder only before any WebView started. */
    SCHEDULED,
}

/** The WebView guard inputs of one cache-directory clear. */
private data class CacheClearContext(
    val policy: CacheClearPolicy,
    val webViewStartSequence: Long?,
)

/**
 * Measures the app cache size and deletes cache directories.
 */
internal class CacheHandler(
    private val application: Application,
    private val scope: CoroutineScope,
    private val webViewGate: NextLaunchCleanupWebViewGate? = null,
    private val deleteEntry: (File) -> Boolean = { file ->
        runCatching { file.deleteRecursively() }.getOrDefault(false)
    },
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
     * [skipWebViewFolder] is true. The WebView folder is handled first; the
     * requested policy decides which WebView guard applies.
     * @param dir the cache directory.
     * @param skipWebViewFolder whether the caller wants the WebView folder kept.
     * @param policy who owns the clear and therefore which WebView guard applies.
     * @param webViewStartSequence the WebView start sequence captured by a
     * manual caller before its active-WebView snapshot.
     * @return false when any child or the WebView folder could not be deleted.
     */
    private fun deleteDirChildrenSafely(
        dir: File?,
        skipWebViewFolder: Boolean,
        context: CacheClearContext,
    ): Boolean {
        if (dir == null || !dir.exists()) {
            return true
        }
        val children = dir.listFiles() ?: return false
        val webViewFolders = children.filter { child -> child.name.equals("WebView", ignoreCase = true) }
        val otherChildren = children.filterNot { child -> child.name.equals("WebView", ignoreCase = true) }
        val webViewFolderCleared = clearWebViewFolders(webViewFolders, skipWebViewFolder, context)
        var otherChildrenCleared = true
        otherChildren.forEach { child ->
            if (!deleteSafely(child)) {
                otherChildrenCleared = false
            }
        }
        return webViewFolderCleared && otherChildrenCleared
    }

    /** Deletes every WebView cache folder under the requested policy. */
    private fun clearWebViewFolders(
        folders: List<File>,
        skipWebViewFolder: Boolean,
        context: CacheClearContext,
    ): Boolean {
        if (skipWebViewFolder) {
            return true
        }
        var cleared = true
        folders.forEach { folder ->
            if (!clearWebViewFolder(folder, context)) {
                cleared = false
            }
        }
        return cleared
    }

    /** Deletes one WebView cache folder under the requested policy. */
    private fun clearWebViewFolder(folder: File, context: CacheClearContext): Boolean {
        val gate = webViewGate ?: return deleteSafely(folder)
        val tombstone = tombstoneFor(folder)
        val claim = { !folder.exists() || folder.renameTo(tombstone) }
        val claimed =
            when (context.policy) {
                CacheClearPolicy.MANUAL -> {
                    val sequence = context.webViewStartSequence ?: gate.startSequence()
                    gate.claimIfNoStartSince(sequence, claim)
                }

                CacheClearPolicy.SCHEDULED -> {
                    gate.claimIfNotStarted(claim)
                }
            }
        if (claimed != true) {
            return false
        }
        return deleteSafely(tombstone)
    }

    /** Returns a unique sibling path used to detach a WebView cache folder before deleting it. */
    private fun tombstoneFor(folder: File): File {
        val parent = folder.parentFile ?: return folder
        return File(parent, folder.name + WEBVIEW_CLEAR_TOMBSTONE_SUFFIX + UUID.randomUUID())
    }

    /** Deletes one cache entry and reports whether every child is gone. */
    private fun deleteSafely(file: File): Boolean = deleteEntry(file)

    /**
     * Deletes the app cache directories and refreshes the cache size.
     * @param hasActiveWebViews whether WebViews are still active.
     * @param policy who owns the clear and therefore which WebView guard applies.
     * @param webViewStartSequence the WebView start sequence captured by a
     * manual caller before its active-WebView snapshot.
     * @return false when the WebView folder was skipped or any cache entry could
     * not be deleted.
     */
    public suspend fun clearCacheDirs(
        hasActiveWebViews: Boolean,
        policy: CacheClearPolicy = CacheClearPolicy.MANUAL,
        webViewStartSequence: Long? = null,
    ): Boolean {
        val context = CacheClearContext(policy, webViewStartSequence)
        val cacheCleared = deleteDirChildrenSafely(application.cacheDir, hasActiveWebViews, context)
        val codeCacheCleared = deleteDirChildrenSafely(application.codeCacheDir, hasActiveWebViews, context)
        val externalCacheCleared = deleteDirChildrenSafely(application.externalCacheDir, false, context)
        delay(CACHE_CLEAR_SETTLE_DELAY_MS)
        _cacheSizeMb.value = calculateCacheSizeMb()
        return cacheCleared && codeCacheCleared && externalCacheCleared
    }
}
