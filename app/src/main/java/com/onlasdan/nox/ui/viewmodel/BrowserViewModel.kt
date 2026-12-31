package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.TabGroup
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.webview.WebViewCallbacks
import kotlinx.coroutines.flow.StateFlow

/** Duplicated user-facing messages extracted as string resource ids. */
@StringRes internal val TOAST_OPEN_PAGE_FIRST: Int = R.string.msg_open_page_first

@StringRes internal val TOAST_ADDED_TO_FAVORITES: Int = R.string.msg_added_to_favorites

@StringRes internal val TOAST_ENCRYPTION_FAILED: Int = R.string.msg_encryption_failed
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
    internal val state: BrowserState = BrowserState(application, repository, viewModelScope)

    private val contextMenuFeedback: ContextMenuFeedback =
        ContextMenuFeedback(
            localize = { resId -> state.localizedString(resId) },
            toast = { resId -> state.showToast(state.localizedString(resId)) },
        )

    /** Whether the persisted settings have been loaded from DataStore. */
    public val settingsLoaded: StateFlow<Boolean> = repository.settingsLoaded

    /**
     * Resolves a string resource using the language stored in settings.
     *
     * Non-Compose code must use this helper (or [BrowserState.localizedString]) instead of
     * `application.getString` so user-facing messages follow the in-app language. Compose code
     * keeps using `stringResource`.
     * @param resId the string resource id.
     * @param args the format arguments for the string resource.
     * @return the localized string.
     */
    public fun localizedString(
        @StringRes resId: Int,
        vararg args: Any,
    ): String = state.localizedString(resId = resId, args = args)

    /** The toast manager. */
    internal val toastManager: ToastManager = state.toastManager

    /** The cache handler. */
    internal val cacheHandler: CacheHandler = state.cacheHandler

    /** The network buffer handler. */
    internal val networkBufferHandler: NetworkBufferHandler = state.networkBufferHandler

    /** The tab initial handler. */
    internal val tabInitialHandler: TabInitialHandler = state.tabInitialHandler

    /** The ad blocker rebuild handler. */
    internal val adBlockerRebuildHandler: AdBlockerRebuildHandler = state.adBlockerRebuildHandler

    /** The morph sheet handler. */
    internal val morphSheetHandler: MorphSheetHandler = state.morphSheetHandler

    /** The site ad blocking handler. */
    internal val siteAdBlockingHandler: SiteAdBlockingHandler = state.siteAdBlockingHandler

    /** The tree download handler. */
    internal val treeDownloadHandler: TreeDownloadHandler =
        TreeDownloadHandler(state.application, state.repository, state.scope, state::showToast)

    /** The system download handler. */
    internal val systemDownloadHandler: SystemDownloadHandler =
        SystemDownloadHandler(state.application, state.repository, state.scope, state::showToast)

    /** The content callbacks handler. */
    internal val contentCallbacksHandler: ContentCallbacksHandler =
        ContentCallbacksHandler(state, systemDownloadHandler, treeDownloadHandler)

    /** The dns test handler. */
    internal val dnsTestHandler: DnsTestHandler =
        DnsTestHandler(
            state.application,
            { state.settings.value.language },
            state.diagnosticsDohResolver,
            state.scope,
        )

    /** The web dav sync handler. */
    internal val webDavSyncHandler: WebDavSyncHandler =
        WebDavSyncHandler(state.application, state.repository, state.scope, state::showToast)

    /** The ad filter subscription handler. */
    internal val adFilterSubscriptionHandler: AdFilterSubscriptionHandler =
        AdFilterSubscriptionHandler(state.application, state.repository, state.scope, state::showToast)

    /** The user script handler. */
    internal val userScriptHandler: UserScriptHandler =
        UserScriptHandler(state.application, state.repository, state.scope, state::showToast)

    /** The bookmarks json handler. */
    internal val bookmarksJsonHandler: BookmarksJsonHandler =
        BookmarksJsonHandler(state.application, state.repository, state::showToast)

    /** The media player handler. */
    internal val mediaPlayerHandler: MediaPlayerHandler =
        MediaPlayerHandler(
            { resId -> state.localizedString(resId) },
            { state.settings.value.externalVideoPlayer },
            state::showToast,
        )

    /** The local data refresh handler. */
    internal val localDataRefreshHandler: LocalDataRefreshHandler =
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
    internal val tabRestoreHandler: TabRestoreHandler =
        TabRestoreHandler(
            state.application,
            state.repository,
            state.scope,
            state.tabRestoreState,
            state.tabRestoreActions,
        )

    /** The tab address handler. */
    internal val tabAddressHandler: TabAddressHandler =
        TabAddressHandler(
            state.tabNavigationState,
            state.tabNavigationWeb,
            state.tabNavigationUi,
            state.repository,
            state.scope,
        )

    /** The tab open handler. */
    internal val tabOpenHandler: TabOpenHandler =
        TabOpenHandler(
            state.tabNavigationState,
            state.tabNavigationWeb,
            state.tabNavigationUi,
            { id, url, title -> tabAddressHandler.loadUrlInTab(id, url, title) },
        )

    /** The tab lifecycle handler. */
    internal val tabLifecycleHandler: TabLifecycleHandler = TabLifecycleHandler(state, tabOpenHandler)

    /** The tab navigation handler. */
    internal val tabNavigationHandler: TabNavigationHandler =
        TabNavigationHandler(state, tabAddressHandler, tabOpenHandler)

    /** The HTTPS-only settings and blocked-page handler. */
    internal val httpsOnlyHandler: HttpsOnlyHandler = HttpsOnlyHandler(state, tabAddressHandler)

    /** The page action handler. */
    internal val pageActionHandler: PageActionHandler =
        PageActionHandler(state, tabAddressHandler, tabOpenHandler)

    /** The tab close handler. */
    internal val tabCloseHandler: TabCloseHandler =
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
                tabLifecycleHandler::selectTab,
            ),
            state.tabCloseUi,
            { group, tabId -> tabGroupHandler.removeTabFromGroupEntry(group, tabId) },
        )

    /** The tab close all handler. */
    internal val tabCloseAllHandler: TabCloseAllHandler =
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

    private val defaultTabGroupName: (List<TabGroup>) -> String =
        { groups ->
            uniqueDefaultTabGroupName(groups.map { it.name }) { index ->
                localizedString(R.string.sidebar_new_group_default, index)
            }
        }

    /** The tab group handler. */
    internal val tabGroupHandler: TabGroupHandler =
        TabGroupHandler(
            TabGroupDeps(
                repository = state.repository,
                scope = state.scope,
                defaultGroupName = defaultTabGroupName,
            ),
            { id -> state.tabsMutable.value.firstOrNull { it.id == id } },
            { state.settings.value.tabGroups },
            tabCloseHandler::closeTab,
        )

    /** The tab drop handler. */
    internal val tabDropHandler: TabDropHandler =
        TabDropHandler(
            state.repository,
            state.scope,
            state.tabNavigationState,
            defaultTabGroupName,
        )

    /** The address bar handler. */
    internal val addressBarHandler: AddressBarHandler = AddressBarHandler(state)

    /** The sidebar handler. */
    internal val sidebarHandler: SidebarHandler = SidebarHandler(state)

    /** The sheet handler. */
    internal val sheetHandler: SheetHandler = SheetHandler(state)

    /** The tab group settings handler. */
    internal val tabGroupSettingsHandler: TabGroupSettingsHandler = TabGroupSettingsHandler(state)

    /** The tab drop ui handler. */
    internal val tabDropUiHandler: TabDropUiHandler = TabDropUiHandler(state, tabDropHandler)

    /** The tab display handler. */
    internal val tabDisplayHandler: TabDisplayHandler = TabDisplayHandler(state, sheetHandler)

    /** The suggestion handler. */
    internal val suggestionHandler: SuggestionHandler =
        SuggestionHandler(state, tabOpenHandler, tabAddressHandler, tabLifecycleHandler)

    /** The bookmark handler. */
    internal val bookmarkHandler: BookmarkHandler =
        BookmarkHandler(state, bookmarksJsonHandler, localDataRefreshHandler)

    /** The history handler. */
    internal val historyHandler: HistoryHandler = HistoryHandler(state)

    /** The reader handler. */
    internal val readerHandler: ReaderHandler = ReaderHandler(state)

    /** The find handler. */
    internal val findHandler: FindHandler = FindHandler(state)

    /** The appearance settings handler. */
    internal val appearanceSettingsHandler: AppearanceSettingsHandler = AppearanceSettingsHandler(state)

    /** The search settings handler. */
    internal val searchSettingsHandler: SearchSettingsHandler = SearchSettingsHandler(state, sheetHandler)

    /** The download settings handler. */
    internal val downloadSettingsHandler: DownloadSettingsHandler = DownloadSettingsHandler(state, sheetHandler)

    /** The display settings handler. */
    internal val displaySettingsHandler: DisplaySettingsHandler = DisplaySettingsHandler(state, sheetHandler)

    /** The menu settings handler. */
    internal val menuSettingsHandler: MenuSettingsHandler = MenuSettingsHandler(state)

    /** The network settings handler. */
    internal val networkSettingsHandler: NetworkSettingsHandler = NetworkSettingsHandler(state)

    /** The script settings handler. */
    internal val scriptSettingsHandler: ScriptSettingsHandler = ScriptSettingsHandler(state)

    /** The ad blocking handler. */
    internal val adBlockingHandler: AdBlockingHandler = AdBlockingHandler(state, state.siteAdBlockingHandler)

    /** The sniffer handler. */
    internal val snifferHandler: SnifferHandler = SnifferHandler(state, contentCallbacksHandler)

    /** The read aloud handler. */
    internal val readAloudHandler: ReadAloudHandler = ReadAloudHandler(state)

    /** The ui mode handler. */
    internal val uiModeHandler: UiModeHandler = UiModeHandler(state, sheetHandler)

    /** The saved page handler. */
    internal val savedPageHandler: SavedPageHandler =
        SavedPageHandler(state, tabAddressHandler, tabOpenHandler)

    /** The password handler. */
    internal val passwordHandler: PasswordHandler = PasswordHandler(state)

    /** The backup handler. */
    internal val backupHandler: BackupHandler =
        BackupHandler(state, bookmarksJsonHandler, localDataRefreshHandler, tabRestoreHandler::restoreTabsOnStartup)

    /** The clear data handler. */
    internal val clearDataHandler: ClearDataHandler = ClearDataHandler(state)

    /** The opt-in next-launch cache cleanup handler. */
    internal val nextLaunchCleanupHandler: NextLaunchCleanupHandler =
        NextLaunchCleanupHandler(
            state = state,
            clearDataHandler = clearDataHandler,
            webDavSyncHandler = webDavSyncHandler,
            backupHandler = backupHandler,
        )

    /** The context menu link handler. */
    internal val contextMenuLinkHandler: ContextMenuLinkHandler =
        ContextMenuLinkHandler(
            state.tabNavigationState,
            state.tabNavigationWeb,
            { url, title, forceNewTab -> tabOpenHandler.openOrSwitchToUrl(url, title, forceNewTab) },
            pageActionHandler::copyTextToClipboard,
            contextMenuFeedback,
        )

    /** The context menu image handler. */
    internal val contextMenuImageHandler: ContextMenuImageHandler =
        ContextMenuImageHandler(
            { url, title, forceNewTab -> tabOpenHandler.openOrSwitchToUrl(url, title, forceNewTab) },
            contentCallbacksHandler::onDownloadRequested,
            ContextMenuAdActions(
                adBlockingHandler::addCustomAdFilter,
                adBlockingHandler::startMarkAsAd,
            ),
            pageActionHandler::copyTextToClipboard,
            contextMenuFeedback,
        )

    /** The context menu page handler. */
    internal val contextMenuPageHandler: ContextMenuPageHandler =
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
            contextMenuFeedback,
        )

    /** The page lifecycle handler. */
    internal val pageLifecycleHandler: PageLifecycleHandler =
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
    internal val pageEventsHandler: PageEventsHandler = PageEventsHandler(state, pageLifecycleHandler)

    /** The interaction callbacks handler. */
    internal val interactionCallbacksHandler: InteractionCallbacksHandler = InteractionCallbacksHandler(state)

    /** The web permission handler. */
    internal val webPermissionHandler: WebPermissionHandler =
        WebPermissionHandler(
            { state.pendingPopupRequestMutable.value = it },
            { state.pendingWebPermissionMutable.value },
            { state.pendingWebPermissionMutable.value = it },
        )

    /** The window callbacks handler. */
    internal val windowCallbacksHandler: WindowCallbacksHandler =
        WindowCallbacksHandler(state, tabLifecycleHandler, webPermissionHandler)

    /** The web view pool handler. */
    internal val webViewPoolHandler: WebViewPoolHandler = WebViewPoolHandler(state)

    /** The startup handler. */
    internal val startupHandler: StartupHandler =
        StartupHandler(
            state,
            tabRestoreHandler,
            adFilterSubscriptionHandler,
            suggestionHandler,
            nextLaunchCleanupHandler,
        )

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
