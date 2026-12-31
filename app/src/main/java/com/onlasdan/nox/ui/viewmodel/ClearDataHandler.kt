package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.data.model.checkedCount
import com.onlasdan.nox.ui.state.NoxRoute
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

private const val CACHE_REFRESH_DELAY_MS = 150L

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
 * The effects of a clear operation. The production defaults delegate to the
 * browser state; tests can replace individual effects to observe or control
 * one clear without real WebViews or cache files.
 */
internal class ClearDataOperations(private val state: BrowserState) {
    /** Clears the selected WebView data. */
    internal var clearWebData: (cache: Boolean, formData: Boolean, webStorage: Boolean, cookies: Boolean) -> Unit =
        { cache, formData, webStorage, cookies ->
            state.webViewPool?.clearWebData(cache, formData, webStorage, cookies)
        }

    /** Whether at least one WebView currently exists. */
    internal var hasActiveWebViews: () -> Boolean = { state.webViewPool?.hasActiveViews() == true }

    /** Deletes the cache directories under the requested WebView policy. */
    internal var clearCacheDirs: suspend (
        hasActiveWebViews: Boolean,
        policy: CacheClearPolicy,
        webViewStartSequence: Long,
    ) -> Boolean =
        { hasActiveWebViews, policy, webViewStartSequence ->
            state.cacheHandler.clearCacheDirs(hasActiveWebViews, policy, webViewStartSequence)
        }

    /** Clears the history and search history. */
    internal var clearHistory: suspend () -> Unit = { state.repository.clearHistory() }

    /** Persists the manual clear selection. */
    internal var persistSelection: suspend (ClearDataSelection) -> Unit = { selection ->
        state.repository.updateSettings { it.copy(clearDataSelection = selection) }
    }

    /** Clears the saved tab list. */
    internal var clearTabs: suspend () -> Unit = { state.repository.saveTabs(emptyList()) }

    /** Refreshes the measured cache size after a cache clear. */
    internal var refreshCacheSize: (delayMs: Long) -> Unit = { delayMs ->
        state.cacheHandler.refreshCacheSize(delayMs)
    }

    /** Shows the user feedback of a clear operation. */
    internal var showToast: (message: String) -> Unit = { message -> state.showToast(message) }
}

/** The user feedback of a cache-only clear, truthful about its result. */
internal fun cacheOnlyToast(
    state: BrowserState,
    cleared: Boolean,
    previousMb: Double,
): String =
    if (!cleared) {
        state.localizedString(R.string.msg_cache_clear_failed)
    } else if (previousMb >= MIN_CACHE_FREED_MB) {
        state.localizedString(
            R.string.msg_cache_cleared_mb,
            String.format(Locale.US, "%.2f", previousMb),
        )
    } else {
        state.localizedString(R.string.msg_cache_cleared)
    }

/**
 * Launches [block] on [scope] while holding the shared clear slot.
 *
 * The block starts undispatched only to take ownership of the slot, then
 * yields so the actual work runs on the scope's or the requested dispatcher.
 * The slot is always released in [finally], including when the scope is
 * cancelled before the work or the work throws. This function returns false
 * when the scope accepted no coroutine, so the caller still holds the slot and
 * must release it.
 * @param scope the scope that runs the work.
 * @param activeClearCount the shared clear slot counter.
 * @param dispatcher the dispatcher for the work, or null for the scope's.
 * @param block the suspend work to run while holding the slot.
 * @return true when the launched coroutine now owns the slot.
 */
internal fun launchHoldingClearSlot(
    scope: CoroutineScope,
    activeClearCount: AtomicInteger,
    dispatcher: CoroutineDispatcher? = null,
    block: suspend () -> Unit,
): Boolean {
    val entered = AtomicBoolean(false)
    scope.launch(
        context = dispatcher ?: kotlin.coroutines.EmptyCoroutineContext,
        start = CoroutineStart.UNDISPATCHED,
    ) {
        try {
            entered.set(true)
            yield()
            block()
        } finally {
            activeClearCount.decrementAndGet()
        }
    }
    return entered.get()
}

/** Clears the tab and page-interaction state after a padam wipe. */
internal fun resetPadamInteractionState(state: BrowserState) {
    state.tabsMutable.value = emptyList()
    state.activeTabIdMutable.value = null
    state.recentlyClosedTabsMutable.value = emptyList()
    state.isEditingAddressMutable.value = false
    state.isFindOpenMutable.value = false
    state.viewSourceHtmlMutable.value = null
    state.readerContentMutable.value = null
}

/**
 * Clears cached and browsing data, and wipes the browser on Padam.
 */
internal class ClearDataHandler(
    private val state: BrowserState,
    private val exitScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    private val operations: ClearDataOperations = ClearDataOperations(state),
) {
    /**
     * Counts manual and exit clear operations. A scheduled cleanup only claims
     * the slot when no other clear is running and rechecks it around the
     * cache work.
     */
    private val activeClearCount = AtomicInteger(0)

    /** The number of clear operations that still hold the shared slot. */
    internal val activeClearCountSnapshot: Int
        get() = activeClearCount.get()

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
        operations.clearWebData(plan.cache, plan.formData, plan.webStorage, plan.cookies)
        state.recentlyClosedTabsMutable.value =
            closedTabsAfterClear(state.recentlyClosedTabsMutable.value, plan)
        val needsStoredWork = plan.history || selectionToPersist != null
        val handedToStoredWork = needsStoredWork && clearStoredData(plan, selectionToPersist, scope)
        if (plan.cache) {
            operations.refreshCacheSize(CACHE_REFRESH_DELAY_MS)
        }
        if (mode.notify) {
            operations.showToast(state.localizedQuantityString(R.plurals.msg_clear_data_done, count, count))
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
        val activeWebViews = operations.hasActiveWebViews()
        val blocked = webViewStarted || activeWebViews
        val planIsSafe = plan == NEXT_LAUNCH_CLEANUP_PLAN
        val noRace = !blocked && activeClearCount.get() == 1
        if (!planIsSafe || !noRace) {
            return false
        }
        operations.clearWebData(plan.cache, plan.formData, plan.webStorage, plan.cookies)
        val webViewFolderCleared =
            withContext(Dispatchers.IO) {
                operations.clearCacheDirs(
                    false,
                    CacheClearPolicy.SCHEDULED,
                    state.nextLaunchCleanupWebViewGate.startSequence(),
                )
            }
        // A WebView that started before its cache folder could be cleared
        // makes the run unproven, so the caller must keep the timestamp.
        return webViewFolderCleared && activeClearCount.get() == 1
    }

    /**
     * Clears the repository data selected by [plan] on [scope], taking
     * ownership of the shared clear slot only when its coroutine actually
     * starts.
     * @return true when the launched coroutine owns the slot.
     */
    private fun clearStoredData(
        plan: ClearDataPlan,
        selectionToPersist: ClearDataSelection?,
        scope: CoroutineScope,
    ): Boolean =
        launchHoldingClearSlot(scope, activeClearCount) {
            if (plan.history) {
                operations.clearHistory()
            }
            if (selectionToPersist != null) {
                operations.persistSelection(selectionToPersist)
            }
        }

    /**
     * Deletes the cache only.
     */
    public fun clearCacheOnly() {
        activeClearCount.incrementAndGet()
        var handedToStoredWork = false
        try {
            val previousMb = state.cacheHandler.cacheSizeMb.value
            val webViewStartSequence = state.nextLaunchCleanupWebViewGate.startSequence()
            val hasActiveWebViews =
                operations.hasActiveWebViews() || state.nextLaunchCleanupWebViewGate.startingCount() > 0
            operations.clearWebData(true, false, false, false)
            handedToStoredWork =
                launchHoldingClearSlot(state.scope, activeClearCount, Dispatchers.IO) {
                    val cleared =
                        operations.clearCacheDirs(hasActiveWebViews, CacheClearPolicy.MANUAL, webViewStartSequence)
                    operations.showToast(cacheOnlyToast(state, cleared, previousMb))
                }
        } finally {
            if (!handedToStoredWork) {
                activeClearCount.decrementAndGet()
            }
        }
    }

    // Bottom sheet stack management

    /**
     * Performs the confirm padam operation.
     *
     * The shared clear slot is claimed before the wipe so a scheduled cleanup
     * skips while the wipe is running. The slot is always released when the
     * work ends, including a failure: a failed wipe is no longer running and
     * must not leave the scheduled cleanup permanently blocked. The wipe itself
     * still never reports success after a failure.
     */
    public fun confirmPadam() {
        activeClearCount.incrementAndGet()
        var handedToStoredWork = false
        try {
            state.sheetStackMutable.value = emptyList()
            state.morphStackMutable.value = emptyList()
            state.isPillExpanded = false
            operations.clearWebData(true, true, true, true)
            state.webViewPool?.destroyAll()
            resetPadamInteractionState(state)
            handedToStoredWork =
                launchHoldingClearSlot(state.scope, activeClearCount) {
                    operations.clearHistory()
                    operations.clearTabs()
                }
            state.navigateEventMutable.value = NoxRoute.Browser
            operations.showToast(state.localizedString(R.string.msg_all_tabs_closed_data_cleared))
        } finally {
            if (!handedToStoredWork) {
                activeClearCount.decrementAndGet()
            }
        }
    }
}
