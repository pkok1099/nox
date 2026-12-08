package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.data.model.checkedCount
import com.onlasdan.nox.ui.state.NoxRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Clears cached and browsing data, and wipes the browser on Padam.
 */
internal class ClearDataHandler(private val state: BrowserState) {
    /**
     * Applies the clear data.
     * @param selection the selection.
     */
    public fun executeClearData(selection: ClearDataSelection) {
        val count = selection.checkedCount()
        state.webViewPool?.clearWebData(
            cache = selection.cache || selection.appCache,
            formData = selection.formData,
            webStorage = selection.webStorage,
            cookies = selection.cookies,
        )
        if (selection.closedTabs) {
            state.lastClosedTab = null
        }
        state.scope.launch {
            if (selection.state.history) {
                state.repository.clearHistory()
            }
            state.repository.updateSettings { it.copy(clearDataSelection = selection) }
        }
        if (selection.cache || selection.appCache) {
            state.cacheHandler.refreshCacheSize(delayMs = 150L)
        }
        state.showToast("Data terhapus: $count item.")
    }

    /**
     * Deletes the cache only.
     */
    public fun clearCacheOnly() {
        val previousMb = state.cacheHandler.cacheSizeMb.value
        val hasActiveWebViews = state.webViewPool?.hasActiveViews() == true
        state.webViewPool?.clearWebData(
            cache = true,
            formData = false,
            webStorage = false,
            cookies = false,
        )
        state.scope.launch(Dispatchers.IO) {
            state.cacheHandler.clearCacheDirs(hasActiveWebViews)
        }
        val msg =
            if (previousMb >= MIN_CACHE_FREED_MB) {
                String.format(Locale.US, "Cache cleared (%.2f MB freed).", previousMb)
            } else {
                "Cache cleared."
            }
        state.showToast(msg)
    }

    // Bottom sheet stack management

    /**
     * Performs the confirm padam operation.
     */
    public fun confirmPadam() {
        state.sheetStackMutable.value = emptyList()
        state.morphStackMutable.value = emptyList()
        state.isPillExpanded = false
        state.webViewPool?.clearWebData(cache = true, formData = true, webStorage = true, cookies = true)
        state.webViewPool?.destroyAll()
        state.tabsMutable.value = emptyList()
        state.activeTabIdMutable.value = null
        state.lastClosedTab = null
        state.isEditingAddressMutable.value = false
        state.isFindOpenMutable.value = false
        state.viewSourceHtmlMutable.value = null
        state.readerContentMutable.value = null
        state.scope.launch {
            state.repository.clearHistory()
            state.repository.saveTabs(emptyList())
        }
        state.navigateEventMutable.value = NoxRoute.Browser
        state.showToast("Semua tab ditutup, data dihapus.")
    }
}
