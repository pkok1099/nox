package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.data.model.checkedCount
import com.onlasdan.nox.ui.state.NoxRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * The persistence and toast behavior of one clear operation.
 */
private enum class ClearDataMode(
    val persistSelection: Boolean,
    val notify: Boolean,
) {
    MANUAL(persistSelection = true, notify = true),
    ON_EXIT(persistSelection = false, notify = false),
}

/**
 * Clears cached and browsing data, and wipes the browser on Padam.
 */
internal class ClearDataHandler(
    private val state: BrowserState,
    private val exitScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    /**
     * Applies the clear data.
     * @param selection the selection.
     */
    public fun executeClearData(selection: ClearDataSelection) {
        applyClearData(
            selection = selection,
            scope = state.scope,
            mode = ClearDataMode.MANUAL,
        )
    }

    /**
     * Clears the saved selection without a toast when the app leaves the foreground.
     *
     * The work runs on [exitScope], which is independent of the activity view
     * model scope, so finishing the activity cannot cancel it. The saved
     * selection is left unchanged.
     */
    public fun clearOnExit() {
        applyClearData(
            selection = state.settings.value.clearDataSelection,
            scope = exitScope,
            mode = ClearDataMode.ON_EXIT,
        )
    }

    /** Applies one clear operation using the selected persistence and notification behavior. */
    private fun applyClearData(
        selection: ClearDataSelection,
        scope: CoroutineScope,
        mode: ClearDataMode,
    ) {
        val plan = clearDataPlan(selection)
        clearWebData(plan)
        state.recentlyClosedTabsMutable.value =
            closedTabsAfterClear(state.recentlyClosedTabsMutable.value, plan)
        clearStoredData(plan, selection.takeIf { mode.persistSelection }, scope)
        if (plan.cache) {
            state.cacheHandler.refreshCacheSize(delayMs = 150L)
        }
        if (mode.notify) {
            state.showToast(
                state.localizedQuantityString(
                    R.plurals.msg_clear_data_done,
                    selection.checkedCount(),
                    selection.checkedCount(),
                ),
            )
        }
    }

    /** Clears the WebView data selected by [plan]. */
    private fun clearWebData(plan: ClearDataPlan) {
        state.webViewPool?.clearWebData(
            cache = plan.cache,
            formData = plan.formData,
            webStorage = plan.webStorage,
            cookies = plan.cookies,
        )
    }

    /** Clears the repository data selected by [plan] on [scope]. */
    private fun clearStoredData(
        plan: ClearDataPlan,
        selectionToPersist: ClearDataSelection?,
        scope: CoroutineScope,
    ) {
        scope.launch {
            if (plan.history) {
                state.repository.clearHistory()
            }
            if (selectionToPersist != null) {
                state.repository.updateSettings { it.copy(clearDataSelection = selectionToPersist) }
            }
        }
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
                val freed = String.format(Locale.US, "%.2f", previousMb)
                state.localizedString(R.string.msg_cache_cleared_mb, freed)
            } else {
                state.localizedString(R.string.msg_cache_cleared)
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
        state.recentlyClosedTabsMutable.value = emptyList()
        state.isEditingAddressMutable.value = false
        state.isFindOpenMutable.value = false
        state.viewSourceHtmlMutable.value = null
        state.readerContentMutable.value = null
        state.scope.launch {
            state.repository.clearHistory()
            state.repository.saveTabs(emptyList())
        }
        state.navigateEventMutable.value = NoxRoute.Browser
        state.showToast(state.localizedString(R.string.msg_all_tabs_closed_data_cleared))
    }
}
