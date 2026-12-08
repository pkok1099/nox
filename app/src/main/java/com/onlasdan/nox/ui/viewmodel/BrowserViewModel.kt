package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.webview.WebViewCallbacks

/** Duplicated string literals extracted as constants. */
internal const val TOAST_OPEN_PAGE_FIRST = "Buka halaman web terlebih dahulu."
internal const val TOAST_ADDED_TO_FAVORITES = "Ditambahkan ke Favorit."
internal const val TOAST_ENCRYPTION_FAILED = "Gagal mengenkripsi, kata sandi tidak disimpan."
internal const val CHARSET_UTF_8 = "UTF-8"

/** Shared with the download handlers in this package. */
internal const val HTTP_HEADER_USER_AGENT = "User-Agent"

/** Shared with the handlers in this package. */
internal const val HTTP_SCHEME_PREFIX = "http://"
internal const val HTTPS_SCHEME_PREFIX = "https://"

/** Context menu action ids shared by the menu handlers. */
internal const val MENU_ACTION_OPEN_NEW = "open_new"
internal const val MENU_ACTION_OPEN_INCOGNITO = "open_incognito"
internal const val MENU_ACTION_OPEN_BACKGROUND = "open_bg"
internal const val MENU_ACTION_OPEN_EXTERNAL = "open_external"
internal const val MENU_ACTION_COPY_LINK = "copy_link"
internal const val MENU_ACTION_COPY_LINK_TEXT = "copy_link_text"
internal const val MENU_ACTION_VIEW_IMAGE = "view_img"
internal const val MENU_ACTION_PICTURE_MODE = "pic_mode"
internal const val MENU_ACTION_SAVE_IMAGE = "save_img"
internal const val MENU_ACTION_DOWNLOAD_IMAGE = "dl_img"
internal const val MENU_ACTION_SEARCH_IMAGE = "search_img"
internal const val MENU_ACTION_COPY_IMAGE = "copy_img"
internal const val MENU_ACTION_SHARE_IMAGE = "share_img"
internal const val MENU_ACTION_MARK_AD = "mark_ad"

/** Context menu action ids grouped by the handler that serves them. */
internal val LINK_MENU_ACTIONS =
    setOf(
        MENU_ACTION_OPEN_NEW,
        MENU_ACTION_OPEN_INCOGNITO,
        MENU_ACTION_OPEN_BACKGROUND,
        MENU_ACTION_OPEN_EXTERNAL,
        MENU_ACTION_COPY_LINK,
        MENU_ACTION_COPY_LINK_TEXT,
    )
internal val IMAGE_MENU_ACTIONS =
    setOf(
        MENU_ACTION_VIEW_IMAGE,
        MENU_ACTION_PICTURE_MODE,
        MENU_ACTION_DOWNLOAD_IMAGE,
        MENU_ACTION_SAVE_IMAGE,
        MENU_ACTION_SEARCH_IMAGE,
        MENU_ACTION_COPY_IMAGE,
        MENU_ACTION_SHARE_IMAGE,
        MENU_ACTION_MARK_AD,
    )
internal val PAGE_MENU_ACTIONS =
    setOf(
        "reload_page",
        "bookmark_page",
        "reader_mode",
        "page_info",
        "select_text",
    )
internal val PAGE_COPY_SHARE_MENU_ACTIONS =
    setOf(
        "copy_page_url",
        "copy_text",
        "share",
    )
internal val LINK_OPEN_MENU_ACTIONS =
    setOf(
        MENU_ACTION_OPEN_NEW,
        MENU_ACTION_OPEN_INCOGNITO,
        MENU_ACTION_OPEN_BACKGROUND,
        MENU_ACTION_OPEN_EXTERNAL,
    )
internal val LINK_COPY_MENU_ACTIONS =
    setOf(
        MENU_ACTION_COPY_LINK,
        MENU_ACTION_COPY_LINK_TEXT,
    )
internal val IMAGE_OPEN_MENU_ACTIONS =
    setOf(
        MENU_ACTION_VIEW_IMAGE,
        MENU_ACTION_PICTURE_MODE,
        MENU_ACTION_DOWNLOAD_IMAGE,
        MENU_ACTION_SAVE_IMAGE,
        MENU_ACTION_SEARCH_IMAGE,
    )
internal val IMAGE_SHARE_MENU_ACTIONS =
    setOf(
        MENU_ACTION_COPY_IMAGE,
        MENU_ACTION_SHARE_IMAGE,
        MENU_ACTION_MARK_AD,
    )

internal const val STATE_IN_TIMEOUT_MS = 5000L
internal const val UPDATING_SCRIPTS_INDEX = 3
internal const val REFRESHING_LOCAL_INDEX = 4
internal const val DNS_TEST_INDEX = 5
internal const val OPEN_TABS_INDEX = 3
internal const val HISTORY_INDEX = 4
internal const val SEARCH_HISTORY_INDEX = 5
internal const val SETTINGS_INDEX = 6
internal const val REMOTE_COMPLETIONS_INDEX = 7
internal const val MAX_REMOTE_COMPLETIONS = 5
internal const val MAX_SUGGESTIONS = 9
internal const val SUGGESTION_DEBOUNCE_MS = 180L
internal const val MAX_THUMBNAILS = 24
internal const val MIN_CACHE_FREED_MB = 0.01
internal const val FONT_SCALE_STEP_85 = 85
internal const val FONT_SCALE_STEP_95 = 95
internal const val FONT_SCALE_STEP_100 = 100
internal const val FONT_SCALE_STEP_110 = 110
internal const val FONT_SCALE_STEP_120 = 120
internal const val FONT_SCALE_STEP_130 = 130
internal const val MAX_USER_AGENT_LABEL_LENGTH = 24
internal const val SHORTCUT_KEY_LENGTH = 4
internal const val MIN_TEXT_SIZE_PERCENT = 50
internal const val MAX_TEXT_SIZE_PERCENT = 200
internal const val MIN_READER_TEXT_SIZE_SP = 12
internal const val MAX_READER_TEXT_SIZE_SP = 24
internal const val PROGRESS_COMPLETE = 100

/** Shared with the download handlers in this package. */
internal const val HTTP_SUCCESS_MIN = 200
internal const val HTTP_SUCCESS_MAX = 299
internal const val MAX_SAVED_PAGE_NAME_LENGTH = 32
internal const val MAX_SHORTCUT_LABEL_LENGTH = 24

/**
 * The view model for the browser.
 */
public class BrowserViewModel(
    application: Application,
    private val repository: NoxRepository,
) : AndroidViewModel(application) {
    /** The browser state. */
    public val state = BrowserState(application, repository, viewModelScope)

    /** The toast manager. */
    public val toastManager = state.toastManager

    /** The cache handler. */
    public val cacheHandler = state.cacheHandler

    /** The network buffer handler. */
    public val networkBufferHandler = state.networkBufferHandler

    /** The tab initial handler. */
    public val tabInitialHandler = state.tabInitialHandler

    /** The ad blocker rebuild handler. */
    public val adBlockerRebuildHandler = state.adBlockerRebuildHandler

    /** The morph sheet handler. */
    public val morphSheetHandler = state.morphSheetHandler

    /** The site ad blocking handler. */
    public val siteAdBlockingHandler = state.siteAdBlockingHandler

    /** The tree download handler. */
    public val treeDownloadHandler =
        TreeDownloadHandler(state.application, state.repository, state.scope, state::showToast)

    /** The system download handler. */
    public val systemDownloadHandler = SystemDownloadHandler(state.repository, state.scope, state::showToast)

    /** The content callbacks handler. */
    public val contentCallbacksHandler =
        ContentCallbacksHandler(state, systemDownloadHandler, treeDownloadHandler)

    /** The dns test handler. */
    public val dnsTestHandler = DnsTestHandler(diagnosticsDohResolver, state.scope)

    /** The web dav sync handler. */
    public val webDavSyncHandler = WebDavSyncHandler(state.repository, state.scope, state::showToast)

    /** The ad filter subscription handler. */
    public val adFilterSubscriptionHandler =
        AdFilterSubscriptionHandler(state.application, state.repository, state.scope, state::showToast)

    /** The user script handler. */
    public val userScriptHandler = UserScriptHandler(state.repository, state.scope, state::showToast)

    /** The bookmarks json handler. */
    public val bookmarksJsonHandler = BookmarksJsonHandler(state.repository, state::showToast)

    /** The media player handler. */
    public val mediaPlayerHandler =
        MediaPlayerHandler({ state.settings.value.externalVideoPlayer }, state::showToast)

    /** The local data refresh handler. */
    public val localDataRefreshHandler =
        LocalDataRefreshHandler(
            state.localDataRefreshState,
            state.localDataRefreshDeps,
            LocalDataRefreshFlows(
                webDavSyncHandler.isSyncingWebDav,
                adFilterSubscriptionHandler.isUpdatingFilters,
                userScriptHandler.isUpdatingScripts,
                dnsTestHandler.dnsTestState,
            ),
        )

    /** The tab restore handler. */
    public val tabRestoreHandler =
        TabRestoreHandler(
            state.application,
            state.repository,
            state.scope,
            state.tabRestoreState,
            state.tabRestoreActions,
        )

    /** The tab address handler. */
    public val tabAddressHandler =
        TabAddressHandler(
            state.tabNavigationState,
            state.tabNavigationWeb,
            state.tabNavigationUi,
            state.repository,
            state.scope,
        )

    /** The tab open handler. */
    public val tabOpenHandler =
        TabOpenHandler(
            state.tabNavigationState,
            state.tabNavigationWeb,
            state.tabNavigationUi,
            { id, url, title -> tabAddressHandler.loadUrlInTab(id, url, title) },
        )

    /** The tab lifecycle handler. */
    public val tabLifecycleHandler = TabLifecycleHandler(state, tabOpenHandler)

    /** The tab navigation handler. */
    public val tabNavigationHandler =
        TabNavigationHandler(state, tabAddressHandler, tabOpenHandler)

    /** The page action handler. */
    public val pageActionHandler =
        PageActionHandler(state, tabAddressHandler, tabOpenHandler)

    /** The tab close handler. */
    public val tabCloseHandler =
        TabCloseHandler(
            state.tabNavigationState,
            TabCloseDeps(
                state.repository,
                state.scope,
                state.networkBufferHandler,
                { id, privacy, shared ->
                    state.webViewPool?.destroyTab(
                        tabId = id,
                        clearPrivacyData = privacy,
                        clearSharedStorageAndCookies = shared,
                    )
                },
                { state.settings.value.showUndoCloseTabToast },
            ),
            state.tabCloseUi,
            tabGroupHandler::removeTabFromGroupEntry,
        )

    /** The tab close all handler. */
    public val tabCloseAllHandler =
        TabCloseAllHandler(
            state.tabNavigationState,
            { id, privacy, shared ->
                state.webViewPool?.destroyTab(
                    tabId = id,
                    clearPrivacyData = privacy,
                    clearSharedStorageAndCookies = shared,
                )
            },
            tabCloseHandler::purgeIncognitoSessionTraces,
            state.tabCloseUi,
            tabLifecycleHandler::clearClosedTabsUiState,
        )

    /** The tab group handler. */
    public val tabGroupHandler =
        TabGroupHandler(
            state.repository,
            state.scope,
            { id -> state.tabsMutable.value.firstOrNull { it.id == id } },
            { state.settings.value.tabGroups },
            tabCloseHandler::closeTab,
        )

    /** The tab drop handler. */
    public val tabDropHandler =
        TabDropHandler(
            state.repository,
            state.scope,
            { state.tabsMutable.value },
            { state.tabsMutable.value = it },
            state::persistTabs,
        )

    /** The address bar handler. */
    public val addressBarHandler = AddressBarHandler(state)

    /** The sidebar handler. */
    public val sidebarHandler = SidebarHandler(state)

    /** The sheet handler. */
    public val sheetHandler = SheetHandler(state, sidebarHandler)

    /** The tab group settings handler. */
    public val tabGroupSettingsHandler = TabGroupSettingsHandler(state)

    /** The tab drop ui handler. */
    public val tabDropUiHandler = TabDropUiHandler(state, tabDropHandler)

    /** The tab display handler. */
    public val tabDisplayHandler = TabDisplayHandler(state, sheetHandler)

    /** The suggestion handler. */
    public val suggestionHandler =
        SuggestionHandler(state, tabOpenHandler, tabAddressHandler, tabLifecycleHandler)

    /** The bookmark handler. */
    public val bookmarkHandler =
        BookmarkHandler(state, bookmarksJsonHandler, localDataRefreshHandler)

    /** The history handler. */
    public val historyHandler = HistoryHandler(state)

    /** The reader handler. */
    public val readerHandler = ReaderHandler(state)

    /** The find handler. */
    public val findHandler = FindHandler(state)

    /** The appearance settings handler. */
    public val appearanceSettingsHandler = AppearanceSettingsHandler(state)

    /** The search settings handler. */
    public val searchSettingsHandler = SearchSettingsHandler(state, sheetHandler)

    /** The download settings handler. */
    public val downloadSettingsHandler = DownloadSettingsHandler(state, sheetHandler)

    /** The display settings handler. */
    public val displaySettingsHandler = DisplaySettingsHandler(state, sheetHandler)

    /** The menu settings handler. */
    public val menuSettingsHandler = MenuSettingsHandler(state)

    /** The network settings handler. */
    public val networkSettingsHandler = NetworkSettingsHandler(state)

    /** The script settings handler. */
    public val scriptSettingsHandler = ScriptSettingsHandler(state)

    /** The ad blocking handler. */
    public val adBlockingHandler = AdBlockingHandler(state, state.siteAdBlockingHandler)

    /** The sniffer handler. */
    public val snifferHandler = SnifferHandler(state, contentCallbacksHandler)

    /** The read aloud handler. */
    public val readAloudHandler = ReadAloudHandler(state)

    /** The ui mode handler. */
    public val uiModeHandler = UiModeHandler(state, sheetHandler)

    /** The saved page handler. */
    public val savedPageHandler =
        SavedPageHandler(state, tabAddressHandler, tabOpenHandler)

    /** The password handler. */
    public val passwordHandler = PasswordHandler(state, bookmarksJsonHandler)

    /** The backup handler. */
    public val backupHandler =
        BackupHandler(state, bookmarksJsonHandler, localDataRefreshHandler)

    /** The clear data handler. */
    public val clearDataHandler = ClearDataHandler(state)

    /** The context menu link handler. */
    public val contextMenuLinkHandler =
        ContextMenuLinkHandler(
            state.tabNavigationState,
            state.tabNavigationWeb,
            { url, title, forceNewTab -> tabOpenHandler.openOrSwitchToUrl(url, title, forceNewTab) },
            pageActionHandler::copyTextToClipboard,
            state::showToast,
        )

    /** The context menu image handler. */
    public val contextMenuImageHandler =
        ContextMenuImageHandler(
            { url, title, forceNewTab -> tabOpenHandler.openOrSwitchToUrl(url, title, forceNewTab) },
            contentCallbacksHandler::onDownloadRequested,
            adBlockingHandler::addCustomAdFilter,
            adBlockingHandler::startMarkAsAd,
            pageActionHandler::copyTextToClipboard,
        )

    /** The context menu page handler. */
    public val contextMenuPageHandler =
        ContextMenuPageHandler(
            state.tabNavigationState,
            state.tabNavigationWeb,
            ContextMenuPageActions(
                tabNavigationHandler::reloadActiveTab,
                { bookmarkHandler.addActiveTabToBookmarks(asFavorite = false) },
                readerHandler::openReaderMode,
                uiModeHandler::openPageInfoSheet,
                pageActionHandler::copyTextToClipboard,
            ),
            ContextMenuDispatch(
                { context, actionId, target ->
                    contextMenuLinkHandler.handleLinkContextMenuAction(context, actionId, target)
                },
                { context, actionId, target ->
                    contextMenuImageHandler.handleImageContextMenuAction(context, actionId, target)
                },
            ),
            state::showToast,
        )

    /** The page lifecycle handler. */
    public val pageLifecycleHandler =
        PageLifecycleHandler(
            state.application,
            state.repository,
            state.scope,
            TabPageState(
                { state.tabsMutable.value },
                { state.tabsMutable.value = it },
                { loaded -> state.tabFaviconsMutable.value = state.tabFaviconsMutable.value + loaded },
                { state.lastRecordedHistoryUrl },
                { state.lastRecordedHistoryUrl = it },
            ),
        )

    /** The page events handler. */
    public val pageEventsHandler = PageEventsHandler(state, pageLifecycleHandler)

    /** The interaction callbacks handler. */
    public val interactionCallbacksHandler = InteractionCallbacksHandler(state)

    /** The web permission handler. */
    public val webPermissionHandler =
        WebPermissionHandler(
            { state.pendingPopupRequestMutable.value = it },
            { state.pendingWebPermissionMutable.value },
            { state.pendingWebPermissionMutable.value = it },
        )

    /** The window callbacks handler. */
    public val windowCallbacksHandler =
        WindowCallbacksHandler(state, tabLifecycleHandler, webPermissionHandler)

    /** The web view pool handler. */
    public val webViewPoolHandler = WebViewPoolHandler(state)

    /** The startup handler. */
    public val startupHandler =
        StartupHandler(state, tabRestoreHandler, adFilterSubscriptionHandler, suggestionHandler)

    /** The web view callbacks. */
    public val callbacks: WebViewCallbacks =
        BrowserCallbacks(
            pageEventsHandler,
            contentCallbacksHandler,
            interactionCallbacksHandler,
            windowCallbacksHandler,
        )

    init {
        startupHandler.start()
    }

    override fun onCleared() {
        state.cleanupOnCleared()
        super.onCleared()
    }
}

/**
 * The nox view model factory.
 */
public class NoxViewModelFactory(
    private val application: Application,
    private val repository: NoxRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BrowserViewModel::class.java)) {
            return BrowserViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
