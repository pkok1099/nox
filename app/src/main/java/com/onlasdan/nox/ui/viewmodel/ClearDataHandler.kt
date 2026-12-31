package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.data.model.checkedCount
import com.onlasdan.nox.ui.state.NoxRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/**
 * The persistence and toast behavior of one clear operation.
 */
private enum class ClearDataMode(
    val persistSelection: Boolean,
    val notify: Boolean,
) {
    MANUAL(persistSelection = true, notify = true),
    ON_EXIT(persistSelection = false, notify = false),

    /** Silent, non-persisting cache cleanup started by the next-launch handler. */
    SCHEDULED(persistSelection = false, notify = false),
}

/**
 * Clears cached and browsing data, and wipes the browser on Padam.
 */
internal class ClearDataHandler(
    private val state: BrowserState,
    private val exitScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    /**
     * Counts manual and exit clear operations. A scheduled cleanup only claims
     * the slot when no other clear is running and rechecks it around the
     * cache work.
     */
    private val activeClearCount = AtomicInteger(0)

    /** Whether a manual, exit or scheduled clear is currently running. */
    internal val clearInFlight: Boolean
        get() = activeClearCount.get() > 0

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
        activeClearCount.incrementAndGet()
        var handedToStoredWork = false
        try {
            handedToStoredWork = performClearData(selection, scope, mode)
        } finally {
            if (!handedToStoredWork) {
                activeClearCount.decrementAndGet()
            }
        }
    }

    /** Performs the synchronous clear work and hands repository work to [scope]. */
    private fun performClearData(
        selection: ClearDataSelection,
        scope: CoroutineScope,
        mode: ClearDataMode,
    ): Boolean {
        val plan = clearDataPlan(selection)
        val selectionToPersist = selection.takeIf { mode.persistSelection }
        val count = selection.checkedCount()
        state.webViewPool?.clearWebData(
            cache = plan.cache,
            formData = plan.formData,
            webStorage = plan.webStorage,
            cookies = plan.cookies,
        )
        state.recentlyClosedTabsMutable.value =
            closedTabsAfterClear(state.recentlyClosedTabsMutable.value, plan)
        val handedToStoredWork = plan.history || selectionToPersist != null
        if (handedToStoredWork) {
            clearStoredData(plan, selectionToPersist, scope)
        }
        if (plan.cache) {
            state.cacheHandler.refreshCacheSize(delayMs = 150L)
        }
        if (mode.notify) {
            state.showToast(state.localizedQuantityString(R.plurals.msg_clear_data_done, count, count))
        }
        return handedToStoredWork
    }

    /**
     * Clears only the WebView and app cache without a toast or a persisted
     * selection. The next-launch cleanup uses this silent path; a running
     * manual or exit clear, an active WebView or a clear-on-exit becomes a
     * skip without touching the caller's timestamp.
     * @return true only when the cache work finished without a detected race.
     */
    internal suspend fun clearScheduledCache(): Boolean {
        if (!activeClearCount.compareAndSet(0, 1)) {
            return false
        }
        try {
            return runScheduledCacheClear()
        } finally {
            activeClearCount.decrementAndGet()
        }
    }

    /** Runs one scheduled cache-only clear while the slot is held. */
    private suspend fun runScheduledCacheClear(): Boolean {
        val plan = clearDataPlan(NEXT_LAUNCH_CLEANUP_SELECTION)
        val webViewStarted = state.nextLaunchCleanupWebViewGate.isStarted()
        val activeWebViews = state.webViewPool?.hasActiveViews() == true
        val blocked = webViewStarted || activeWebViews
        val planIsSafe = plan == NEXT_LAUNCH_CLEANUP_PLAN
        val noRace = !blocked && activeClearCount.get() == 1
        if (!planIsSafe || !noRace) {
            return false
        }
        state.webViewPool?.clearWebData(
            cache = plan.cache,
            formData = plan.formData,
            webStorage = plan.webStorage,
            cookies = plan.cookies,
        )
        val webViewFolderCleared =
            withContext(Dispatchers.IO) {
                state.cacheHandler.clearCacheDirs(hasActiveWebViews = false)
            }
        // A WebView that started before its cache folder could be cleared
        // makes the run unproven, so the caller must keep the timestamp.
        return webViewFolderCleared && activeClearCount.get() == 1
    }

    /** Clears the repository data selected by [plan] on [scope]. */
    private fun clearStoredData(
        plan: ClearDataPlan,
        selectionToPersist: ClearDataSelection?,
        scope: CoroutineScope,
    ) {
        scope.launch {
            try {
                if (plan.history) {
                    state.repository.clearHistory()
                }
                if (selectionToPersist != null) {
                    state.repository.updateSettings { it.copy(clearDataSelection = selectionToPersist) }
                }
            } finally {
                activeClearCount.decrementAndGet()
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
        activeClearCount.incrementAndGet()
        state.scope.launch(Dispatchers.IO) {
            state.cacheHandler.clearCacheDirs(hasActiveWebViews)
            activeClearCount.decrementAndGet()
        }
        state.showToast(
            if (previousMb >= MIN_CACHE_FREED_MB) {
                state.localizedString(R.string.msg_cache_cleared_mb, String.format(Locale.US, "%.2f", previousMb))
            } else {
                state.localizedString(R.string.msg_cache_cleared)
            },
        )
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
        activeClearCount.incrementAndGet()
        state.scope.launch {
            // A failure or cancellation leaves the slot held (fail-closed):
            // the scheduled cleanup then skips instead of racing this wipe.
            state.repository.clearHistory()
            state.repository.saveTabs(emptyList())
            activeClearCount.decrementAndGet()
        }
        state.navigateEventMutable.value = NoxRoute.Browser
        state.showToast(state.localizedString(R.string.msg_all_tabs_closed_data_cleared))
    }
}
