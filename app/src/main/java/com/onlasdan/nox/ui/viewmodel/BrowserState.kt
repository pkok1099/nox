package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.ValueCallback
import com.onlasdan.nox.data.local.AdFilterSubscriptionEntity
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.DownloadEntity
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.local.SavedPageEntity
import com.onlasdan.nox.data.local.SavedPasswordEntity
import com.onlasdan.nox.data.local.SearchHistoryEntity
import com.onlasdan.nox.data.local.UserScriptEntity
import com.onlasdan.nox.data.model.CustomizationSettings
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.SiteConfig
import com.onlasdan.nox.data.repository.AppPreferences
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.network.DnsOverHttpsResolver
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.ClosedTabSnapshot
import com.onlasdan.nox.ui.state.CustomVideoViewState
import com.onlasdan.nox.ui.state.MenuSheetAnchor
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.state.NoxRoute
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.state.PendingExternalAppRequest
import com.onlasdan.nox.ui.state.PendingFileChooserRequest
import com.onlasdan.nox.ui.state.PendingPasswordSave
import com.onlasdan.nox.ui.state.PendingPopupRequest
import com.onlasdan.nox.ui.state.PendingWebPermissionRequest
import com.onlasdan.nox.ui.state.ReadAloudState
import com.onlasdan.nox.ui.state.ReaderContent
import com.onlasdan.nox.ui.state.WebContextMenuTarget
import com.onlasdan.nox.webview.ReadAloudEngine
import com.onlasdan.nox.webview.WebViewPool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicLong

/**
 * The mutable browser state shared by the view model and its handlers.
 */
internal class BrowserState(
    internal val application: Application,
    internal val repository: NoxRepository,
    internal val scope: CoroutineScope,
) {
    /**
     * The current settings as a flow.
     */
    public val settings: StateFlow<NoxSettings> = repository.settings

    /**
     * The current dynamic color enabled as a flow.
     */
    public val dynamicColorEnabled: StateFlow<Boolean> = repository.dynamicColorEnabled

    /**
     * The current app preferences as a flow.
     */
    public val appPreferences: StateFlow<com.onlasdan.nox.data.repository.AppPreferences> = repository.appPreferences

    /**
     * The current bookmarks as a flow.
     */
    public val bookmarks: StateFlow<List<BookmarkEntity>> =
        repository.bookmarks
            .stateIn(scope, SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS), emptyList())

    /**
     * The current favorites as a flow.
     */
    public val favorites: StateFlow<List<BookmarkEntity>> =
        repository.favorites
            .stateIn(scope, SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS), emptyList())

    /**
     * The current history as a flow.
     */
    public val history: StateFlow<List<HistoryEntity>> =
        repository.history
            .stateIn(scope, SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS), emptyList())

    /**
     * The current downloads as a flow.
     */
    public val downloads: StateFlow<List<DownloadEntity>> =
        repository.downloads
            .stateIn(scope, SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS), emptyList())

    /**
     * The current saved passwords as a flow.
     */
    public val savedPasswords: StateFlow<List<SavedPasswordEntity>> =
        repository.savedPasswords
            .stateIn(scope, SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS), emptyList())

    /**
     * The current user scripts as a flow.
     */
    public val userScripts: StateFlow<List<UserScriptEntity>> =
        repository.userScripts
            .stateIn(scope, SharingStarted.Eagerly, emptyList())

    /**
     * The current saved pages as a flow.
     */
    public val savedPages: StateFlow<List<SavedPageEntity>> =
        repository.savedPages
            .stateIn(scope, SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS), emptyList())

    /**
     * The current ad filter subscriptions as a flow.
     */
    public val adFilterSubscriptions: StateFlow<List<AdFilterSubscriptionEntity>> =
        repository.adFilterSubscriptions
            .stateIn(scope, SharingStarted.Eagerly, emptyList())

    /**
     * The current search history as a flow.
     */
    public val searchHistory: StateFlow<List<SearchHistoryEntity>> =
        repository.searchHistory
            .stateIn(scope, SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS), emptyList())

    internal val historySearchQueryMutable = MutableStateFlow("")

    /**
     * The current history search query as a flow.
     */
    public val historySearchQuery: StateFlow<String> = historySearchQueryMutable.asStateFlow()

    /**
     * The current searched history as a flow.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    public val searchedHistory: StateFlow<List<HistoryEntity>> =
        historySearchQueryMutable
            .flatMapLatest { query ->
                val trimmed = query.trim()
                if (trimmed.isEmpty()) {
                    repository.history
                } else {
                    repository.searchHistory(trimmed)
                }
            }.stateIn(scope, SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS), emptyList())

    internal val tabsMutable = MutableStateFlow<List<BrowserTab>>(emptyList())

    /**
     * Whether the startup tab restore has finished. The tab list starts
     * empty and is only populated by the restore; a persist that lands
     * before the restore completes must not write that transient empty
     * list to disk, or the user's saved tabs would be wiped.
     */
    @Volatile
    internal var tabsRestoreCompleted = false

    /**
     * Emits true once the startup tab restore finished, so the next-launch
     * cleanup can wait for the restore without polling.
     */
    internal val tabsRestoreCompletedFlow = MutableStateFlow(false)

    /**
     * Serializes WebView creation with the startup cache cleanup. The cleanup
     * only deletes the WebView cache folder while no WebView has started.
     */
    internal val nextLaunchCleanupWebViewGate = NextLaunchCleanupWebViewGate()

    /**
     * Marks the startup tab restore as finished, so persisting an empty
     * tab list is treated as an intentional close-all from then on.
     */
    internal fun markTabsRestored() {
        tabsRestoreCompleted = true
        tabsRestoreCompletedFlow.value = true
    }

    /**
     * The current tabs as a flow.
     */
    public val tabs: StateFlow<List<BrowserTab>> = tabsMutable.asStateFlow()

    internal val activeTabIdMutable = MutableStateFlow<Long?>(null)

    /**
     * The current active tab id as a flow.
     */
    public val activeTabId: StateFlow<Long?> = activeTabIdMutable.asStateFlow()

    /**
     * The current active tab as a flow. Null when no tab matches the active
     * id (for example while on Home): callers must not silently fall back to
     * the first tab, which would mark the wrong tab (e.g. Kompas) as active
     * in the tab switcher and show Home for a web tab.
     */
    public val activeTab: StateFlow<BrowserTab?> =
        combine(tabsMutable, activeTabIdMutable) { list, id ->
            list.firstOrNull { it.id == id }
        }.stateIn(scope, SharingStarted.Eagerly, null)

    internal val pendingIncognitoMutable = MutableStateFlow(false)

    /**
     * The current pending incognito as a flow.
     */
    public val pendingIncognito: StateFlow<Boolean> = pendingIncognitoMutable.asStateFlow()

    internal val tabFaviconsMutable = MutableStateFlow<Map<Long, Bitmap>>(emptyMap())

    /**
     * The current tab favicons as a flow.
     */
    public val tabFavicons: StateFlow<Map<Long, Bitmap>> = tabFaviconsMutable.asStateFlow()

    internal val tabThumbnailsMutable = MutableStateFlow<Map<Long, Bitmap>>(emptyMap())

    /**
     * The current tab thumbnails as a flow.
     */
    public val tabThumbnails: StateFlow<Map<Long, Bitmap>> = tabThumbnailsMutable.asStateFlow()

    internal var pendingFilePathCallback: ValueCallback<Array<Uri>>? = null

    internal val pendingFileChooserMutable = MutableStateFlow<PendingFileChooserRequest?>(null)

    /**
     * The current pending file chooser as a flow.
     */
    public val pendingFileChooser: StateFlow<PendingFileChooserRequest?> = pendingFileChooserMutable.asStateFlow()

    internal val customVideoViewMutable = MutableStateFlow<CustomVideoViewState?>(null)

    /**
     * The current custom video view as a flow.
     */
    public val customVideoView: StateFlow<CustomVideoViewState?> = customVideoViewMutable.asStateFlow()

    internal val pendingPopupRequestMutable = MutableStateFlow<PendingPopupRequest?>(null)

    /**
     * The current pending popup request as a flow.
     */
    public val pendingPopupRequest: StateFlow<PendingPopupRequest?> = pendingPopupRequestMutable.asStateFlow()

    internal val pendingWebPermissionMutable = MutableStateFlow<PendingWebPermissionRequest?>(null)

    /**
     * The current pending web permission as a flow.
     */
    public val pendingWebPermission: StateFlow<PendingWebPermissionRequest?> = pendingWebPermissionMutable.asStateFlow()

    internal val pendingExternalAppRequestMutable = MutableStateFlow<PendingExternalAppRequest?>(null)

    /**
     * The current pending external app request as a flow.
     */
    public val pendingExternalAppRequest: StateFlow<PendingExternalAppRequest?> =
        pendingExternalAppRequestMutable.asStateFlow()

    internal val isEditingAddressMutable = MutableStateFlow(false)

    /**
     * The current is editing address as a flow.
     */
    public val isEditingAddress: StateFlow<Boolean> = isEditingAddressMutable.asStateFlow()

    internal val addressInputMutable = MutableStateFlow("")

    /**
     * The current address input as a flow.
     */
    public val addressInput: StateFlow<String> = addressInputMutable.asStateFlow()

    internal val isExpandedUrlMutable = MutableStateFlow(false)

    /**
     * The current is expanded url as a flow.
     */
    public val isExpandedUrl: StateFlow<Boolean> = isExpandedUrlMutable.asStateFlow()

    internal val isFindOpenMutable = MutableStateFlow(false)

    /**
     * The current is find open as a flow.
     */
    public val isFindOpen: StateFlow<Boolean> = isFindOpenMutable.asStateFlow()

    internal val findQueryMutable = MutableStateFlow("")

    /**
     * The current find query as a flow.
     */
    public val findQuery: StateFlow<String> = findQueryMutable.asStateFlow()

    internal val findMatchCountMutable = MutableStateFlow(0)

    /**
     * The current find match count as a flow.
     */
    public val findMatchCount: StateFlow<Int> = findMatchCountMutable.asStateFlow()

    internal val findActiveIndexMutable = MutableStateFlow(0)

    /**
     * The current find active index as a flow.
     */
    public val findActiveIndex: StateFlow<Int> = findActiveIndexMutable.asStateFlow()

    internal val viewSourceHtmlMutable = MutableStateFlow<String?>(null)

    /**
     * The current view source html as a flow.
     */
    public val viewSourceHtml: StateFlow<String?> = viewSourceHtmlMutable.asStateFlow()

    internal val readerContentMutable = MutableStateFlow<ReaderContent?>(null)

    /**
     * The current reader content as a flow.
     */
    public val readerContent: StateFlow<ReaderContent?> = readerContentMutable.asStateFlow()

    internal val isLoadingReaderMutable = MutableStateFlow(false)

    /**
     * The current is loading reader as a flow.
     */
    public val isLoadingReader: StateFlow<Boolean> = isLoadingReaderMutable.asStateFlow()

    internal val pendingReaderConfirmMutable = MutableStateFlow(false)

    /**
     * The current pending reader confirm as a flow.
     */
    public val pendingReaderConfirm: StateFlow<Boolean> = pendingReaderConfirmMutable.asStateFlow()

    internal val sheetStackMutable = MutableStateFlow<List<NoxSheet>>(emptyList())

    /**
     * The current sheet stack as a flow.
     */
    public val sheetStack: StateFlow<List<NoxSheet>> = sheetStackMutable.asStateFlow()

    internal val morphStackMutable = MutableStateFlow<List<MorphSheet>>(emptyList())

    /**
     * The current morph stack as a flow.
     */
    public val morphStack: StateFlow<List<MorphSheet>> = morphStackMutable.asStateFlow()

    internal val menuSheetAnchorMutable = MutableStateFlow(MenuSheetAnchor.Half)

    /**
     * The current menu sheet anchor as a flow.
     */
    public val menuSheetAnchor: StateFlow<MenuSheetAnchor> = menuSheetAnchorMutable.asStateFlow()

    internal val menuLowerToHalfTriggerMutable = MutableStateFlow(0)

    /**
     * The current menu lower to half trigger as a flow.
     */
    public val menuLowerToHalfTrigger: StateFlow<Int> = menuLowerToHalfTriggerMutable.asStateFlow()

    internal val menuDismissTriggerMutable = MutableStateFlow(0)

    /**
     * The current menu dismiss trigger as a flow.
     */
    public val menuDismissTrigger: StateFlow<Int> = menuDismissTriggerMutable.asStateFlow()

    internal val isRightSidebarOpenMutable = MutableStateFlow(false)

    /**
     * The current is right sidebar open as a flow.
     */
    public val isRightSidebarOpen: StateFlow<Boolean> = isRightSidebarOpenMutable.asStateFlow()

    internal val rightSidebarForceTabsMutable = MutableStateFlow(false)

    /**
     * The current right sidebar force tabs as a flow.
     */
    public val rightSidebarForceTabs: StateFlow<Boolean> = rightSidebarForceTabsMutable.asStateFlow()

    internal val rightSidebarForceHistoryMutable = MutableStateFlow(false)

    /**
     * The current right sidebar force history as a flow.
     */
    public val rightSidebarForceHistory: StateFlow<Boolean> = rightSidebarForceHistoryMutable.asStateFlow()

    internal val toolbarsHiddenMutable = MutableStateFlow(false)

    /**
     * The current toolbars hidden as a flow.
     */
    public val toolbarsHidden: StateFlow<Boolean> = toolbarsHiddenMutable.asStateFlow()

    internal val isFullScreenMutable = MutableStateFlow(false)

    /**
     * The current is full screen as a flow.
     */
    public val isFullScreen: StateFlow<Boolean> = isFullScreenMutable.asStateFlow()

    internal val navigateEventMutable = MutableStateFlow<NoxRoute?>(null)

    /**
     * The current navigate event as a flow.
     */
    public val navigateEvent: StateFlow<NoxRoute?> = navigateEventMutable.asStateFlow()

    internal val blockedSessionCountMutable = MutableStateFlow(0)

    /**
     * The current blocked session count as a flow.
     */
    public val blockedSessionCount: StateFlow<Int> = blockedSessionCountMutable.asStateFlow()

    internal val activeAdRuleCountMutable = MutableStateFlow(0)

    /**
     * The current active ad rule count as a flow.
     */
    public val activeAdRuleCount: StateFlow<Int> = activeAdRuleCountMutable.asStateFlow()

    internal val isGameModeMutable = MutableStateFlow(false)

    /**
     * The current is game mode as a flow.
     */
    public val isGameMode: StateFlow<Boolean> = isGameModeMutable.asStateFlow()

    internal val pendingPasswordSaveMutable = MutableStateFlow<PendingPasswordSave?>(null)

    /**
     * The current pending password save as a flow.
     */
    public val pendingPasswordSave: StateFlow<PendingPasswordSave?> = pendingPasswordSaveMutable.asStateFlow()

    internal val contextMenuTargetMutable = MutableStateFlow<WebContextMenuTarget?>(null)

    /**
     * The current context menu target as a flow.
     */
    public val contextMenuTarget: StateFlow<WebContextMenuTarget?> = contextMenuTargetMutable.asStateFlow()

    internal val readAloudEngine = ReadAloudEngine(application)

    /**
     * The current read aloud state as a flow.
     */
    public val readAloudState: StateFlow<ReadAloudState> = readAloudEngine.state

    internal val logSeq = AtomicLong(1L)

    internal val tabIdSeq = AtomicLong(System.currentTimeMillis())

    internal val tabsPersistMutex = Mutex()

    internal val diagnosticsDohResolver = DnsOverHttpsResolver()

    internal val systemDarkMode = MutableStateFlow(false)

    internal var isPillExpanded: Boolean = false

    internal var routeSheetsToMorphStack: Boolean = true

    internal val recentlyClosedTabsMutable = MutableStateFlow<List<ClosedTabSnapshot>>(emptyList())

    /**
     * The recently closed tabs, newest first, capped in memory.
     */
    public val recentlyClosedTabs: StateFlow<List<ClosedTabSnapshot>> =
        recentlyClosedTabsMutable.asStateFlow()

    internal var webViewPool: WebViewPool? = null

    internal var lastRecordedHistoryUrl: String = ""

    internal val remoteSuggestions = MutableStateFlow<List<String>>(emptyList())

    internal val isLoadingSuggestionsMutable = MutableStateFlow(false)

    /**
     * The current is loading suggestions as a flow.
     */
    public val isLoadingSuggestions: StateFlow<Boolean> = isLoadingSuggestionsMutable.asStateFlow()

    internal val toastManager = ToastManager(scope)

    internal val networkBufferHandler =
        NetworkBufferHandler(repository, scope, { blockedSessionCountMutable.value += it })

    internal val cacheHandler = CacheHandler(application, scope, nextLaunchCleanupWebViewGate)

    internal val tabInitialHandler = TabInitialHandler(application)

    internal val adBlockerRebuildHandler =
        AdBlockerRebuildHandler({ webViewPool }, activeAdRuleCountMutable)

    internal val morphSheetHandler =
        MorphSheetHandler(menuSheetAnchorMutable, menuLowerToHalfTriggerMutable, menuDismissTriggerMutable)

    internal val siteAdBlockingHandler =
        SiteAdBlockingHandler(application, { settings.value.language }, ::showToast)

    /**
     * The current active tab blocked count as a flow.
     */
    public val activeTabBlockedCount: StateFlow<Int> =
        combine(activeTabIdMutable, networkBufferHandler.tabBlockedCounts) { activeId, map ->
            if (activeId != null) {
                map[activeId] ?: 0
            } else {
                0
            }
        }.stateIn(scope, SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS), 0)

    /**
     * The current total ads blocked as a flow.
     */
    public val totalAdsBlocked: StateFlow<Long> =
        repository.appPreferences
            .map { it.totalAdsBlocked }
            .stateIn(scope, SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS), 0L)

    internal val tabNavigationState =
        TabNavigationState(tabsMutable, activeTabIdMutable, activeTab, ::nextTabId, ::persistTabs)

    internal val tabNavigationWeb =
        TabNavigationWeb(settings, pendingIncognitoMutable, { webViewPool }, ::effectiveSettings)

    internal val tabNavigationUi =
        TabNavigationUi(
            { isEditingAddressMutable.value = it },
            { toolbarsHiddenMutable.value = it },
            { navigateEventMutable.value = it },
            { isExpandedUrlMutable.value = it },
            ::collapsePillPanel,
        )

    internal val tabCloseUi =
        TabCloseUi(
            { recentlyClosedTabsMutable.value },
            { recentlyClosedTabsMutable.value = it },
            { id ->
                tabFaviconsMutable.value = tabFaviconsMutable.value - id
                tabThumbnailsMutable.value = tabThumbnailsMutable.value - id
            },
            ::showToast,
            { cacheHandler.refreshCacheSize(delayMs = it) },
            { resId -> localizedString(resId) },
        )

    internal val tabRestoreState =
        TabRestoreState(
            { tabsMutable.value = it },
            { activeTabIdMutable.value = it },
            { loaded ->
                if (loaded.isNotEmpty()) {
                    tabFaviconsMutable.value = tabFaviconsMutable.value + loaded
                }
            },
            ::markTabsRestored,
        )

    internal val tabRestoreActions =
        TabRestoreActions(
            ::nextTabId,
            { id, cfg -> tabInitialHandler.createInitialTab(id, cfg) },
            ::persistTabs,
        )

    internal val localDataRefreshState =
        LocalDataRefreshState(settings, adFilterSubscriptions, userScripts)

    internal val localDataRefreshDeps =
        LocalDataRefreshDeps(
            cacheHandler = cacheHandler,
            rebuildAdBlocker = adBlockerRebuildHandler::rebuildAdBlocker,
            getWebViewPool = { webViewPool },
            onToast = ::showToast,
            repository = repository,
            scope = scope,
            application = application,
        )

    internal fun nextTabId(): Long {
        val maxExisting = tabsMutable.value.maxOfOrNull { it.id } ?: 0L
        return tabIdSeq.updateAndGet { prev ->
            maxOf(System.currentTimeMillis(), prev + 1L, maxExisting + 1L)
        }
    }

    internal fun effectiveSettings(cfg: NoxSettings = settings.value): NoxSettings {
        val effectiveDark =
            if (cfg.followSystemDarkMode) {
                systemDarkMode.value
            } else {
                cfg.nightMode
            }
        return if (cfg.nightMode == effectiveDark) {
            cfg
        } else {
            cfg.copy(nightMode = effectiveDark)
        }
    }

    internal fun persistTabs() {
        scope.launch {
            tabsPersistMutex.withLock {
                val currentList = tabsMutable.value
                val activeId = activeTabIdMutable.value
                val entities = tabInitialHandler.tabEntitiesForPersist(currentList, activeId)
                // Do not persist a transient empty list: before the startup
                // restore finishes the in-memory list is still empty, and
                // writing it would wipe the saved tabs. An empty list after
                // the restore is an intentional close-all and is persisted.
                if (entities.isEmpty() && !tabsRestoreCompleted) {
                    return@withLock
                }
                repository.saveTabs(entities)
                val persistedActiveId = activeId?.takeIf { id -> entities.any { it.id == id } }
                repository.setLastActiveTabId(persistedActiveId)
            }
        }
    }

    /**
     * Shows the toast.
     * @param message the message.
     * @param canUndo the can undo.
     */
    public fun showToast(message: String, canUndo: Boolean = false) {
        toastManager.showToast(message, canUndo)
    }

    /**
     * Updates the settings.
     * @param transform the transform.
     */
    public fun updateSettings(transform: (NoxSettings) -> NoxSettings) {
        scope.launch {
            repository.updateSettings(transform)
        }
    }

    /**
     * Updates the site config.
     * @param transform the transform.
     */
    public fun updateSiteConfig(transform: (SiteConfig) -> SiteConfig) {
        scope.launch {
            repository.updateSettings { it.copy(siteConfig = transform(it.siteConfig)) }
        }
    }

    /**
     * Updates the customization.
     * @param transform the transform.
     */
    public fun updateCustomization(transform: (CustomizationSettings) -> CustomizationSettings) {
        scope.launch {
            repository.updateSettings { it.copy(customization = transform(it.customization)) }
        }
    }

    /**
     * Performs the collapse pill panel operation.
     */
    public fun collapsePillPanel() {
        morphStackMutable.value = emptyList()
        menuSheetAnchorMutable.value = MenuSheetAnchor.Half
        isPillExpanded = false
        // Closing the sheet must also bring the toolbars back: a sheet closed
        // while toolbarsHidden is true (e.g. after hide-on-scroll) would
        // otherwise leave the navbar pill invisible, because
        // morphOverlayVisible requires (!toolbarsHidden || isPillExpanded).
        toolbarsHiddenMutable.value = false
    }

    /**
     * Releases the file chooser callback, the custom view and the reader engine.
     */
    public fun cleanupOnCleared() {
        try {
            pendingFilePathCallback?.onReceiveValue(null)
        } catch (_: Throwable) {
        }
        pendingFilePathCallback = null
        customVideoViewMutable.value = null
        readAloudEngine.shutdown()
    }
}
