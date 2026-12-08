package com.onlasdan.nox.ui.viewmodel

import android.Manifest
import android.app.Activity
import android.app.Application
import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Environment
import android.os.SystemClock
import android.provider.DocumentsContract
import android.view.View
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import androidx.core.content.ContextCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.onlasdan.nox.MainActivity
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.AdFilterSubscriptionEntity
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.DownloadEntity
import com.onlasdan.nox.data.local.FaviconCache
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.local.PasswordCrypto
import com.onlasdan.nox.data.local.SavedPageEntity
import com.onlasdan.nox.data.local.SavedPasswordEntity
import com.onlasdan.nox.data.local.SearchHistoryEntity
import com.onlasdan.nox.data.local.TabEntity
import com.onlasdan.nox.data.local.UserScriptEntity
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.data.model.CustomizationSettings
import com.onlasdan.nox.data.model.DEFAULT_CONTEXT_MENU_ITEMS
import com.onlasdan.nox.data.model.DEFAULT_MVP_MENU_ITEMS
import com.onlasdan.nox.data.model.DnsProviderMode
import com.onlasdan.nox.data.model.HomepageMode
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.ReaderTheme
import com.onlasdan.nox.data.model.SearchEngine
import com.onlasdan.nox.data.model.SiteConfig
import com.onlasdan.nox.data.model.SuggestionItem
import com.onlasdan.nox.data.model.TabGroup
import com.onlasdan.nox.data.model.UserAgentPreset
import com.onlasdan.nox.data.model.WebDavSyncSettings
import com.onlasdan.nox.data.model.checkedCount
import com.onlasdan.nox.data.model.effectiveSiteConfigFor
import com.onlasdan.nox.data.repository.AppPreferences
import com.onlasdan.nox.data.repository.BookmarkImportResult
import com.onlasdan.nox.data.repository.LocalSyncResult
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.network.AdBlockerEngine
import com.onlasdan.nox.network.DnsDiagnosticsResult
import com.onlasdan.nox.network.DnsOverHttpsResolver
import com.onlasdan.nox.network.SearchSuggestionService
import com.onlasdan.nox.network.WebDavSyncClient
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.ClosedTabSnapshot
import com.onlasdan.nox.ui.state.CustomVideoViewState
import com.onlasdan.nox.ui.state.DnsTestState
import com.onlasdan.nox.ui.state.MenuSheetAnchor
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.state.NetworkLogEntry
import com.onlasdan.nox.ui.state.NoxRoute
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.state.NoxToastState
import com.onlasdan.nox.ui.state.PendingExternalAppRequest
import com.onlasdan.nox.ui.state.PendingFileChooserRequest
import com.onlasdan.nox.ui.state.PendingPasswordSave
import com.onlasdan.nox.ui.state.PendingPopupRequest
import com.onlasdan.nox.ui.state.PendingWebPermissionRequest
import com.onlasdan.nox.ui.state.PillNavRoute
import com.onlasdan.nox.ui.state.ReadAloudState
import com.onlasdan.nox.ui.state.ReaderContent
import com.onlasdan.nox.ui.state.SniffedCategory
import com.onlasdan.nox.ui.state.SniffedResource
import com.onlasdan.nox.ui.state.WebContextMenuTarget
import com.onlasdan.nox.webview.ReadAloudEngine
import com.onlasdan.nox.webview.WebViewCallbacks
import com.onlasdan.nox.webview.WebViewPool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

/** Duplicated string literals extracted as constants. */
private const val TOAST_OPEN_PAGE_FIRST = "Buka halaman web terlebih dahulu."
private const val TOAST_ADDED_TO_FAVORITES = "Ditambahkan ke Favorit."
private const val TOAST_PREFIX_FAILED = "Gagal"
private const val TOAST_ENCRYPTION_FAILED = "Gagal mengenkripsi, kata sandi tidak disimpan."
private const val CHARSET_UTF_8 = "UTF-8"
private const val HTTP_HEADER_USER_AGENT = "User-Agent"
private const val HTTP_SCHEME_PREFIX = "http://"
private const val HTTPS_SCHEME_PREFIX = "https://"

/** Context menu action ids shared by the menu handlers. */
private const val MENU_ACTION_OPEN_NEW = "open_new"
private const val MENU_ACTION_OPEN_INCOGNITO = "open_incognito"
private const val MENU_ACTION_OPEN_BACKGROUND = "open_bg"
private const val MENU_ACTION_OPEN_EXTERNAL = "open_external"
private const val MENU_ACTION_COPY_LINK = "copy_link"
private const val MENU_ACTION_COPY_LINK_TEXT = "copy_link_text"
private const val MENU_ACTION_VIEW_IMAGE = "view_img"
private const val MENU_ACTION_PICTURE_MODE = "pic_mode"
private const val MENU_ACTION_SAVE_IMAGE = "save_img"
private const val MENU_ACTION_DOWNLOAD_IMAGE = "dl_img"
private const val MENU_ACTION_SEARCH_IMAGE = "search_img"
private const val MENU_ACTION_COPY_IMAGE = "copy_img"
private const val MENU_ACTION_SHARE_IMAGE = "share_img"
private const val MENU_ACTION_MARK_AD = "mark_ad"

/** Context menu action ids grouped by the handler that serves them. */
private val LINK_MENU_ACTIONS =
    setOf(
        MENU_ACTION_OPEN_NEW,
        MENU_ACTION_OPEN_INCOGNITO,
        MENU_ACTION_OPEN_BACKGROUND,
        MENU_ACTION_OPEN_EXTERNAL,
        MENU_ACTION_COPY_LINK,
        MENU_ACTION_COPY_LINK_TEXT,
    )
private val IMAGE_MENU_ACTIONS =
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
private val PAGE_MENU_ACTIONS =
    setOf(
        "reload_page",
        "bookmark_page",
        "reader_mode",
        "page_info",
        "select_text",
    )
private val PAGE_COPY_SHARE_MENU_ACTIONS =
    setOf(
        "copy_page_url",
        "copy_text",
        "share",
    )
private val LINK_OPEN_MENU_ACTIONS =
    setOf(
        MENU_ACTION_OPEN_NEW,
        MENU_ACTION_OPEN_INCOGNITO,
        MENU_ACTION_OPEN_BACKGROUND,
        MENU_ACTION_OPEN_EXTERNAL,
    )
private val LINK_COPY_MENU_ACTIONS =
    setOf(
        MENU_ACTION_COPY_LINK,
        MENU_ACTION_COPY_LINK_TEXT,
    )
private val IMAGE_OPEN_MENU_ACTIONS =
    setOf(
        MENU_ACTION_VIEW_IMAGE,
        MENU_ACTION_PICTURE_MODE,
        MENU_ACTION_DOWNLOAD_IMAGE,
        MENU_ACTION_SAVE_IMAGE,
        MENU_ACTION_SEARCH_IMAGE,
    )
private val IMAGE_SHARE_MENU_ACTIONS =
    setOf(
        MENU_ACTION_COPY_IMAGE,
        MENU_ACTION_SHARE_IMAGE,
        MENU_ACTION_MARK_AD,
    )

private const val STATE_IN_TIMEOUT_MS = 5000L
private const val UPDATING_SCRIPTS_INDEX = 3
private const val REFRESHING_LOCAL_INDEX = 4
private const val DNS_TEST_INDEX = 5
private const val OPEN_TABS_INDEX = 3
private const val HISTORY_INDEX = 4
private const val SEARCH_HISTORY_INDEX = 5
private const val SETTINGS_INDEX = 6
private const val REMOTE_COMPLETIONS_INDEX = 7
private const val NETWORK_LOG_BUFFER_CAPACITY = 250
private const val SNIFFED_BUFFER_CAPACITY = 150
private const val NETWORK_FLUSH_DELAY_MS = 250L
private const val MAX_REMOTE_COMPLETIONS = 5
private const val MAX_SUGGESTIONS = 9
private const val SUGGESTION_DEBOUNCE_MS = 180L
private const val ACCENT_COLOR_HEX = 0xFFE4572EL
private const val MAX_THUMBNAILS = 24
private const val BYTES_PER_KIB = 1024.0
private const val CACHE_CLEAR_SETTLE_DELAY_MS = 150L
private const val MIN_CACHE_FREED_MB = 0.01
private const val TOAST_DEBOUNCE_MS = 1000L
private const val MAX_RECENT_TOASTS = 24
private const val TOAST_DURATION_UNDO_MS = 4000L
private const val TOAST_DURATION_MS = 1800L
private const val FONT_SCALE_STEP_85 = 85
private const val FONT_SCALE_STEP_95 = 95
private const val FONT_SCALE_STEP_100 = 100
private const val FONT_SCALE_STEP_110 = 110
private const val FONT_SCALE_STEP_120 = 120
private const val FONT_SCALE_STEP_130 = 130
private const val MAX_USER_AGENT_LABEL_LENGTH = 24
private const val SHORTCUT_KEY_LENGTH = 4
private const val MIN_TEXT_SIZE_PERCENT = 50
private const val MAX_TEXT_SIZE_PERCENT = 200
private const val MIN_READER_TEXT_SIZE_SP = 12
private const val MAX_READER_TEXT_SIZE_SP = 24
private const val PROGRESS_COMPLETE = 100
private const val DOWNLOAD_CONNECT_TIMEOUT_MS = 20_000
private const val DOWNLOAD_READ_TIMEOUT_MS = 30_000
private const val HTTP_SUCCESS_MIN = 200
private const val HTTP_SUCCESS_MAX = 299
private const val DOWNLOAD_BUFFER_SIZE = 16 * 1024
private const val MAX_DOWNLOAD_STATUS_ATTEMPTS = 150
private const val DOWNLOAD_STATUS_POLL_DELAY_MS = 800L
private const val ONE_DAY_MILLIS = 24L * 60 * 60 * 1000
private const val THREE_DAYS_MILLIS = 3L * 24L * 60 * 60 * 1000
private const val ONE_WEEK_MILLIS = 7L * 24L * 60 * 60 * 1000
private const val ONE_HOUR_MILLIS = 60L * 60 * 1000
private const val FILTER_AUTO_UPDATE_INITIAL_DELAY_MS = 10_000L
private const val FILTER_LIST_CONNECT_TIMEOUT_MS = 10_000
private const val FILTER_LIST_READ_TIMEOUT_MS = 12_000
private const val MAX_SAVED_PAGE_NAME_LENGTH = 32
private const val MAX_SHORTCUT_LABEL_LENGTH = 24
private const val MIN_REFRESH_DURATION_MS = 300L

/**
 * The view model for the browser.
 */
public class BrowserViewModel(
    application: Application,
    private val repository: NoxRepository,
) : AndroidViewModel(application),
    WebViewCallbacks {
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
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS), emptyList())

    /**
     * The current favorites as a flow.
     */
    public val favorites: StateFlow<List<BookmarkEntity>> =
        repository.favorites
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS), emptyList())

    /**
     * The current history as a flow.
     */
    public val history: StateFlow<List<HistoryEntity>> =
        repository.history
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS), emptyList())

    private val _historySearchQuery = MutableStateFlow("")

    /**
     * The current history search query as a flow.
     */
    public val historySearchQuery: StateFlow<String> = _historySearchQuery.asStateFlow()

    /**
     * The current searched history as a flow.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    public val searchedHistory: StateFlow<List<HistoryEntity>> =
        _historySearchQuery
            .flatMapLatest { query ->
                val trimmed = query.trim()
                if (trimmed.isEmpty()) {
                    repository.history
                } else {
                    repository.searchHistory(trimmed)
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS), emptyList())

    /**
     * Updates the history search query.
     * @param query the query.
     */
    public fun updateHistorySearchQuery(query: String) {
        _historySearchQuery.value = query
    }

    /**
     * The current downloads as a flow.
     */
    public val downloads: StateFlow<List<DownloadEntity>> =
        repository.downloads
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS), emptyList())

    /**
     * The current saved passwords as a flow.
     */
    public val savedPasswords: StateFlow<List<SavedPasswordEntity>> =
        repository.savedPasswords
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS), emptyList())

    /**
     * The current user scripts as a flow.
     */
    public val userScripts: StateFlow<List<UserScriptEntity>> =
        repository.userScripts
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /**
     * The current saved pages as a flow.
     */
    public val savedPages: StateFlow<List<SavedPageEntity>> =
        repository.savedPages
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS), emptyList())

    /**
     * The current ad filter subscriptions as a flow.
     */
    public val adFilterSubscriptions: StateFlow<List<AdFilterSubscriptionEntity>> =
        repository.adFilterSubscriptions
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /**
     * The current search history as a flow.
     */
    public val searchHistory: StateFlow<List<SearchHistoryEntity>> =
        repository.searchHistory
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS), emptyList())

    private val _tabs = MutableStateFlow<List<BrowserTab>>(emptyList())

    /**
     * The current tabs as a flow.
     */
    public val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow<Long?>(null)

    /**
     * The current active tab id as a flow.
     */
    public val activeTabId: StateFlow<Long?> = _activeTabId.asStateFlow()

    /**
     * The current active tab as a flow.
     */
    public val activeTab: StateFlow<BrowserTab?> =
        combine(_tabs, _activeTabId) { list, id ->
            list.firstOrNull { it.id == id } ?: list.firstOrNull()
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _pendingIncognito = MutableStateFlow(false)

    /**
     * The current pending incognito as a flow.
     */
    public val pendingIncognito: StateFlow<Boolean> = _pendingIncognito.asStateFlow()

    private var pendingFilePathCallback: ValueCallback<Array<Uri>>? = null
    private val _pendingFileChooser = MutableStateFlow<PendingFileChooserRequest?>(null)

    /**
     * The current pending file chooser as a flow.
     */
    public val pendingFileChooser: StateFlow<PendingFileChooserRequest?> = _pendingFileChooser.asStateFlow()

    private val _customVideoView = MutableStateFlow<CustomVideoViewState?>(null)

    /**
     * The current custom video view as a flow.
     */
    public val customVideoView: StateFlow<CustomVideoViewState?> = _customVideoView.asStateFlow()

    private val _pendingPopupRequest = MutableStateFlow<PendingPopupRequest?>(null)

    /**
     * The current pending popup request as a flow.
     */
    public val pendingPopupRequest: StateFlow<PendingPopupRequest?> = _pendingPopupRequest.asStateFlow()

    private val _pendingWebPermission = MutableStateFlow<PendingWebPermissionRequest?>(null)

    /**
     * The current pending web permission as a flow.
     */
    public val pendingWebPermission: StateFlow<PendingWebPermissionRequest?> = _pendingWebPermission.asStateFlow()

    private val _pendingExternalAppRequest = MutableStateFlow<PendingExternalAppRequest?>(null)

    /**
     * The current pending external app request as a flow.
     */
    public val pendingExternalAppRequest: StateFlow<PendingExternalAppRequest?> =
        _pendingExternalAppRequest.asStateFlow()

    private val _isEditingAddress = MutableStateFlow(false)

    /**
     * The current is editing address as a flow.
     */
    public val isEditingAddress: StateFlow<Boolean> = _isEditingAddress.asStateFlow()

    private val _addressInput = MutableStateFlow("")

    /**
     * The current address input as a flow.
     */
    public val addressInput: StateFlow<String> = _addressInput.asStateFlow()

    private val _isExpandedUrl = MutableStateFlow(false)

    /**
     * The current is expanded url as a flow.
     */
    public val isExpandedUrl: StateFlow<Boolean> = _isExpandedUrl.asStateFlow()

    private val _isFindOpen = MutableStateFlow(false)

    /**
     * The current is find open as a flow.
     */
    public val isFindOpen: StateFlow<Boolean> = _isFindOpen.asStateFlow()

    private val _findQuery = MutableStateFlow("")

    /**
     * The current find query as a flow.
     */
    public val findQuery: StateFlow<String> = _findQuery.asStateFlow()

    private val _findMatchCount = MutableStateFlow(0)

    /**
     * The current find match count as a flow.
     */
    public val findMatchCount: StateFlow<Int> = _findMatchCount.asStateFlow()

    private val _findActiveIndex = MutableStateFlow(0)

    /**
     * The current find active index as a flow.
     */
    public val findActiveIndex: StateFlow<Int> = _findActiveIndex.asStateFlow()

    private val _viewSourceHtml = MutableStateFlow<String?>(null)

    /**
     * The current view source html as a flow.
     */
    public val viewSourceHtml: StateFlow<String?> = _viewSourceHtml.asStateFlow()

    private val _readerContent = MutableStateFlow<ReaderContent?>(null)

    /**
     * The current reader content as a flow.
     */
    public val readerContent: StateFlow<ReaderContent?> = _readerContent.asStateFlow()

    private val _isLoadingReader = MutableStateFlow(false)

    /**
     * The current is loading reader as a flow.
     */
    public val isLoadingReader: StateFlow<Boolean> = _isLoadingReader.asStateFlow()

    private val _pendingReaderConfirm = MutableStateFlow(false)

    /**
     * The current pending reader confirm as a flow.
     */
    public val pendingReaderConfirm: StateFlow<Boolean> = _pendingReaderConfirm.asStateFlow()

    private val _sheetStack = MutableStateFlow<List<NoxSheet>>(emptyList())

    /**
     * The current sheet stack as a flow.
     */
    public val sheetStack: StateFlow<List<NoxSheet>> = _sheetStack.asStateFlow()

    private val _morphStack = MutableStateFlow<List<MorphSheet>>(emptyList())

    /**
     * The current morph stack as a flow.
     */
    public val morphStack: StateFlow<List<MorphSheet>> = _morphStack.asStateFlow()

    private val _menuSheetAnchor = MutableStateFlow(MenuSheetAnchor.Half)

    /**
     * The current menu sheet anchor as a flow.
     */
    public val menuSheetAnchor: StateFlow<MenuSheetAnchor> = _menuSheetAnchor.asStateFlow()

    private val _menuLowerToHalfTrigger = MutableStateFlow(0)

    /**
     * The current menu lower to half trigger as a flow.
     */
    public val menuLowerToHalfTrigger: StateFlow<Int> = _menuLowerToHalfTrigger.asStateFlow()

    private val _menuDismissTrigger = MutableStateFlow(0)
    private val _isRightSidebarOpen = MutableStateFlow(false)

    /**
     * The current is right sidebar open as a flow.
     */
    public val isRightSidebarOpen: StateFlow<Boolean> = _isRightSidebarOpen.asStateFlow()
    private val _rightSidebarForceTabs = MutableStateFlow(false)

    /**
     * The current right sidebar force tabs as a flow.
     */
    public val rightSidebarForceTabs: StateFlow<Boolean> = _rightSidebarForceTabs.asStateFlow()
    private val _rightSidebarForceHistory = MutableStateFlow(false)

    /**
     * The current right sidebar force history as a flow.
     */
    public val rightSidebarForceHistory: StateFlow<Boolean> = _rightSidebarForceHistory.asStateFlow()
    private val _tabFavicons = MutableStateFlow<Map<Long, Bitmap>>(emptyMap())

    /**
     * The current tab favicons as a flow.
     */
    public val tabFavicons: StateFlow<Map<Long, Bitmap>> = _tabFavicons.asStateFlow()
    private val _tabThumbnails = MutableStateFlow<Map<Long, Bitmap>>(emptyMap())

    /**
     * The current tab thumbnails as a flow.
     */
    public val tabThumbnails: StateFlow<Map<Long, Bitmap>> = _tabThumbnails.asStateFlow()

    /**
     * The current menu dismiss trigger as a flow.
     */
    public val menuDismissTrigger: StateFlow<Int> = _menuDismissTrigger.asStateFlow()

    private val _toastState = MutableStateFlow<NoxToastState?>(null)

    /**
     * The current toast state as a flow.
     */
    public val toastState: StateFlow<NoxToastState?> = _toastState.asStateFlow()

    private val _toolbarsHidden = MutableStateFlow(false)

    /**
     * The current toolbars hidden as a flow.
     */
    public val toolbarsHidden: StateFlow<Boolean> = _toolbarsHidden.asStateFlow()

    private val _isFullScreen = MutableStateFlow(false)

    /**
     * The current is full screen as a flow.
     */
    public val isFullScreen: StateFlow<Boolean> = _isFullScreen.asStateFlow()

    private val _navigateEvent = MutableStateFlow<NoxRoute?>(null)

    /**
     * The current navigate event as a flow.
     */
    public val navigateEvent: StateFlow<NoxRoute?> = _navigateEvent.asStateFlow()

    private val _pillNavEvent = MutableStateFlow<PillNavRoute?>(null)

    /**
     * The current pill nav event as a flow.
     */
    public val pillNavEvent: StateFlow<PillNavRoute?> = _pillNavEvent.asStateFlow()

    private val _cacheSizeMb = MutableStateFlow(0.0)

    /**
     * The current cache size mb as a flow.
     */
    public val cacheSizeMb: StateFlow<Double> = _cacheSizeMb.asStateFlow()

    private val _dnsTestState = MutableStateFlow(DnsTestState())

    /**
     * The current dns test state as a flow.
     */
    public val dnsTestState: StateFlow<DnsTestState> = _dnsTestState.asStateFlow()

    private val _networkLogs = MutableStateFlow<List<NetworkLogEntry>>(emptyList())

    /**
     * The current network logs as a flow.
     */
    public val networkLogs: StateFlow<List<NetworkLogEntry>> = _networkLogs.asStateFlow()

    private val _sniffedResources = MutableStateFlow<List<SniffedResource>>(emptyList())

    /**
     * The current sniffed resources as a flow.
     */
    public val sniffedResources: StateFlow<List<SniffedResource>> = _sniffedResources.asStateFlow()

    private val _blockedSessionCount = MutableStateFlow(0)

    /**
     * The current blocked session count as a flow.
     */
    public val blockedSessionCount: StateFlow<Int> = _blockedSessionCount.asStateFlow()

    private val tabBlockedCounts = MutableStateFlow<Map<Long, Int>>(emptyMap())

    /**
     * The current active tab blocked count as a flow.
     */
    public val activeTabBlockedCount: StateFlow<Int> =
        combine(_activeTabId, tabBlockedCounts) { activeId, map ->
            if (activeId != null) {
                map[activeId] ?: 0
            } else {
                0
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS), 0)

    /**
     * The current total ads blocked as a flow.
     */
    public val totalAdsBlocked: StateFlow<Long> =
        repository.appPreferences
            .map { it.totalAdsBlocked }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS), 0L)

    private val _activeAdRuleCount = MutableStateFlow(0)

    /**
     * The current active ad rule count as a flow.
     */
    public val activeAdRuleCount: StateFlow<Int> = _activeAdRuleCount.asStateFlow()

    private val _isUpdatingFilters = MutableStateFlow(false)

    /**
     * The current is updating filters as a flow.
     */
    public val isUpdatingFilters: StateFlow<Boolean> = _isUpdatingFilters.asStateFlow()

    private val _isUpdatingScripts = MutableStateFlow(false)

    /**
     * The current is updating scripts as a flow.
     */
    public val isUpdatingScripts: StateFlow<Boolean> = _isUpdatingScripts.asStateFlow()

    private val _isSyncingWebDav = MutableStateFlow(false)

    /**
     * The current is syncing web dav as a flow.
     */
    public val isSyncingWebDav: StateFlow<Boolean> = _isSyncingWebDav.asStateFlow()

    private val _isRefreshingLocalData = MutableStateFlow(false)

    /**
     * The current is refreshing local data as a flow.
     */
    public val isRefreshingLocalData: StateFlow<Boolean> = _isRefreshingLocalData.asStateFlow()

    private val manualLoadingMessage = MutableStateFlow<String?>(null)

    /**
     * The current global loading state as a flow.
     */
    public val globalLoadingState: StateFlow<com.onlasdan.nox.ui.state.GlobalLoadingState> =
        combine(
            manualLoadingMessage,
            _isSyncingWebDav,
            _isUpdatingFilters,
            _isUpdatingScripts,
            _isRefreshingLocalData,
            _dnsTestState,
        ) { values ->
            val manual = values[0] as String?
            val syncingWebDav = values[1] as Boolean
            val updatingFilters = values[2] as Boolean
            val updatingScripts = values[UPDATING_SCRIPTS_INDEX] as Boolean
            val refreshingLocal = values[REFRESHING_LOCAL_INDEX] as Boolean
            val dnsTest = values[DNS_TEST_INDEX] as DnsTestState
            when {
                !manual.isNullOrBlank() -> {
                    com.onlasdan.nox.ui.state.GlobalLoadingState(
                        isLoading = true,
                        message = manual,
                        blocksInput = true,
                    )
                }

                syncingWebDav -> {
                    com.onlasdan.nox.ui.state.GlobalLoadingState(
                        isLoading = true,
                        message = "Menyinkronkan WebDAV…",
                        blocksInput = true,
                    )
                }

                updatingFilters -> {
                    com.onlasdan.nox.ui.state.GlobalLoadingState(
                        isLoading = true,
                        message = "Memperbarui daftar filter…",
                        blocksInput = false,
                    )
                }

                updatingScripts -> {
                    com.onlasdan.nox.ui.state.GlobalLoadingState(
                        isLoading = true,
                        message = "Memperbarui userscript…",
                        blocksInput = false,
                    )
                }

                refreshingLocal -> {
                    com.onlasdan.nox.ui.state.GlobalLoadingState(
                        isLoading = true,
                        message = "Menyinkronkan data lokal…",
                        blocksInput = false,
                    )
                }

                dnsTest.isLoading -> {
                    com.onlasdan.nox.ui.state.GlobalLoadingState(
                        isLoading = true,
                        message = "Menguji koneksi DNS…",
                        blocksInput = false,
                    )
                }

                else -> {
                    com.onlasdan.nox.ui.state
                        .GlobalLoadingState()
                }
            }
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS),
            com.onlasdan.nox.ui.state
                .GlobalLoadingState(),
        )

    private suspend inline fun <T> withGlobalLoading(message: String, block: () -> T): T {
        manualLoadingMessage.value = message
        return try {
            block()
        } finally {
            if (manualLoadingMessage.value == message) {
                manualLoadingMessage.value = null
            }
        }
    }

    private val _isGameMode = MutableStateFlow(false)

    /**
     * The current is game mode as a flow.
     */
    public val isGameMode: StateFlow<Boolean> = _isGameMode.asStateFlow()

    private val _pendingPasswordSave = MutableStateFlow<PendingPasswordSave?>(null)

    /**
     * The current pending password save as a flow.
     */
    public val pendingPasswordSave: StateFlow<PendingPasswordSave?> = _pendingPasswordSave.asStateFlow()

    private val _contextMenuTarget = MutableStateFlow<WebContextMenuTarget?>(null)

    /**
     * The current context menu target as a flow.
     */
    public val contextMenuTarget: StateFlow<WebContextMenuTarget?> = _contextMenuTarget.asStateFlow()

    private val readAloudEngine = ReadAloudEngine(application)

    /**
     * The current read aloud state as a flow.
     */
    public val readAloudState: StateFlow<ReadAloudState> = readAloudEngine.state

    private val logSeq = AtomicLong(1L)
    private val tabIdSeq = AtomicLong(System.currentTimeMillis())
    private val tabsPersistMutex = Mutex()
    private val networkLock = Any()
    private val networkLogBuffer = ArrayDeque<NetworkLogEntry>(NETWORK_LOG_BUFFER_CAPACITY)
    private val sniffedBuffer = ArrayDeque<SniffedResource>(SNIFFED_BUFFER_CAPACITY)
    private var pendingBlockedDelta: Long = 0L
    private val pendingTabBlockedDelta = mutableMapOf<Long, Int>()
    private var networkDirty: Boolean = false
    private var sniffedDirty: Boolean = false
    private var networkFlushJob: Job? = null

    private fun scheduleNetworkFlush() {
        if (networkFlushJob?.isActive == true) {
            return
        }
        networkFlushJob =
            viewModelScope.launch {
                kotlinx.coroutines.delay(NETWORK_FLUSH_DELAY_MS)
                flushNetworkBuffers()
            }
    }

    /**
     * A snapshot of pending network log data taken under the network lock.
     */
    private data class NetworkFlushSnapshot(
        val logs: List<NetworkLogEntry>?,
        val sniffed: List<SniffedResource>?,
        val blockedDelta: Long,
        val tabDeltas: Map<Long, Int>,
    )

    /**
     * Takes the pending network log snapshot and clears its dirty flag.
     */
    private fun takeNetworkLogSnapshotLocked(): List<NetworkLogEntry>? {
        if (!networkDirty) {
            return null
        }
        networkDirty = false
        return networkLogBuffer.toList()
    }

    /**
     * Takes the pending sniffed resource snapshot and clears its dirty flag.
     */
    private fun takeSniffedSnapshotLocked(): List<SniffedResource>? {
        if (!sniffedDirty) {
            return null
        }
        sniffedDirty = false
        return sniffedBuffer.toList()
    }

    /**
     * Takes the pending blocked count delta and resets it.
     */
    private fun takeBlockedDeltaLocked(): Long {
        val blockedDelta = pendingBlockedDelta
        pendingBlockedDelta = 0L
        return blockedDelta
    }

    /**
     * Takes the pending per-tab blocked deltas and clears them.
     */
    private fun takeTabBlockedDeltasLocked(): Map<Long, Int> {
        if (pendingTabBlockedDelta.isEmpty()) {
            return emptyMap()
        }
        val copy = pendingTabBlockedDelta.toMap()
        pendingTabBlockedDelta.clear()
        return copy
    }

    /**
     * Takes the pending network log snapshot under the network lock.
     */
    private fun takeNetworkSnapshots(): NetworkFlushSnapshot =
        synchronized(networkLock) {
            NetworkFlushSnapshot(
                logs = takeNetworkLogSnapshotLocked(),
                sniffed = takeSniffedSnapshotLocked(),
                blockedDelta = takeBlockedDeltaLocked(),
                tabDeltas = takeTabBlockedDeltasLocked(),
            )
        }

    /**
     * Applies a blocked count delta to the session and per-tab counts.
     * @param blockedDelta the blocked count delta.
     * @param tabDeltas the per-tab blocked deltas.
     */
    private fun applyBlockedDelta(blockedDelta: Long, tabDeltas: Map<Long, Int>) {
        _blockedSessionCount.value += blockedDelta.toInt()
        if (tabDeltas.isNotEmpty()) {
            val updatedMap = tabBlockedCounts.value.toMutableMap()
            tabDeltas.forEach { (tid, delta) ->
                updatedMap[tid] = (updatedMap[tid] ?: 0) + delta
            }
            tabBlockedCounts.value = updatedMap
        }
        viewModelScope.launch { repository.incrementAdsBlocked(blockedDelta) }
    }

    private fun flushNetworkBuffers() {
        val snapshot = takeNetworkSnapshots()
        if (snapshot.logs != null) {
            _networkLogs.value = snapshot.logs
        }
        if (snapshot.sniffed != null) {
            _sniffedResources.value = snapshot.sniffed
        }
        if (snapshot.blockedDelta > 0L) {
            applyBlockedDelta(snapshot.blockedDelta, snapshot.tabDeltas)
        }
    }

    private val diagnosticsDohResolver = DnsOverHttpsResolver()
    private val systemDarkMode = MutableStateFlow(false)
    private var isPillExpanded: Boolean = false
    private var routeSheetsToMorphStack: Boolean = true

    private var lastClosedTab: ClosedTabSnapshot? = null
    private var toastJob: Job? = null
    private val recentToastTimestamps = mutableMapOf<String, Long>()
    private var toastSequence: Long = 0L
    private var webViewPool: WebViewPool? = null
    private var lastRecordedHistoryUrl: String = ""

    private fun nextTabId(): Long {
        val maxExisting = _tabs.value.maxOfOrNull { it.id } ?: 0L
        return tabIdSeq.updateAndGet { prev ->
            maxOf(System.currentTimeMillis(), prev + 1L, maxExisting + 1L)
        }
    }

    private fun effectiveSettings(cfg: NoxSettings = settings.value): NoxSettings {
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

    /**
     * Performs the sync system dark mode operation.
     * @param isSystemDark the is system dark.
     */
    public fun syncSystemDarkMode(isSystemDark: Boolean) {
        if (systemDarkMode.value != isSystemDark) {
            systemDarkMode.value = isSystemDark
        }
    }

    private val remoteSuggestions = MutableStateFlow<List<String>>(emptyList())
    private val _isLoadingSuggestions = MutableStateFlow(false)

    /**
     * The current is loading suggestions as a flow.
     */
    public val isLoadingSuggestions: StateFlow<Boolean> = _isLoadingSuggestions.asStateFlow()

    /**
     * The current suggestions as a flow.
     */
    public val suggestions: StateFlow<List<SuggestionItem>> =
        combine(
            _addressInput,
            favorites,
            bookmarks,
            _tabs,
            history,
            searchHistory,
            settings,
            remoteSuggestions,
        ) { values ->
            val query = (values[0] as String).trim()

            @Suppress("UNCHECKED_CAST")
            val favs = values[1] as List<BookmarkEntity>

            @Suppress("UNCHECKED_CAST")
            val bkms = values[2] as List<BookmarkEntity>

            @Suppress("UNCHECKED_CAST")
            val openTabs = values[OPEN_TABS_INDEX] as List<BrowserTab>

            @Suppress("UNCHECKED_CAST")
            val hist = values[HISTORY_INDEX] as List<HistoryEntity>

            @Suppress("UNCHECKED_CAST")
            val sHist = values[SEARCH_HISTORY_INDEX] as List<SearchHistoryEntity>
            val cfg = values[SETTINGS_INDEX] as NoxSettings

            @Suppress("UNCHECKED_CAST")
            val remoteCompletions = values[REMOTE_COMPLETIONS_INDEX] as List<String>

            val result = mutableListOf<SuggestionItem>()
            if (cfg.searchSuggestionsEnabled) {
                val seenUrls = mutableSetOf<String>()
                val seenQueries = mutableSetOf<String>()

                fun matches(vararg fields: String): Boolean =
                    query.isEmpty() || fields.any { it.contains(query, ignoreCase = true) }

                openTabs
                    .filter { !it.isHomepage && matches(it.title, it.url, it.domain) }
                    .take(2)
                    .forEach { tab ->
                        if (seenUrls.add(tab.url)) {
                            result.add(
                                SuggestionItem(
                                    id = "tab_${tab.id}",
                                    title = tab.title,
                                    url = tab.url,
                                    domain = tab.domain,
                                    sourceLabel = "Tab terbuka",
                                    existingTabId = tab.id,
                                ),
                            )
                        }
                    }

                favs
                    .filter { matches(it.title, it.url, it.domain) }
                    .take(2)
                    .forEach { fav ->
                        if (seenUrls.add(fav.url)) {
                            result.add(
                                SuggestionItem(
                                    id = "fav_${fav.id}",
                                    title = fav.title,
                                    url = fav.url,
                                    domain = fav.domain,
                                    sourceLabel = "Favorit",
                                ),
                            )
                        }
                    }

                bkms
                    .filter { matches(it.title, it.url, it.domain) }
                    .take(2)
                    .forEach { b ->
                        if (seenUrls.add(b.url)) {
                            result.add(
                                SuggestionItem(
                                    id = "bkm_${b.id}",
                                    title = b.title,
                                    url = b.url,
                                    domain = b.domain,
                                    sourceLabel = "Bookmark",
                                ),
                            )
                        }
                    }

                hist
                    .filter { matches(it.title, it.url, it.domain) }
                    .take(2)
                    .forEach { h ->
                        if (seenUrls.add(h.url)) {
                            result.add(
                                SuggestionItem(
                                    id = "hist_${h.id}",
                                    title = h.title,
                                    url = h.url,
                                    domain = h.domain,
                                    sourceLabel = "Riwayat",
                                ),
                            )
                        }
                    }

                if (query.isNotEmpty()) {
                    val target = UrlHelper.extractSuggestionQuery(query, cfg)
                    val activeEngine = target?.engine ?: UrlHelper.activeSearchEngine(cfg)
                    val shortcutPrefix = target?.shortcutPrefix.orEmpty()
                    val effectiveQuery = target?.query ?: query

                    sHist
                        .filter { it.query.contains(effectiveQuery, ignoreCase = true) }
                        .take(2)
                        .forEach { sh ->
                            val searchUrl = UrlHelper.buildSearchUrl(activeEngine, sh.query)
                            if (seenUrls.add(searchUrl)) {
                                seenQueries.add(sh.query.lowercase(Locale.ROOT))
                                result.add(
                                    SuggestionItem(
                                        id = "sh_${sh.id}",
                                        title = sh.query,
                                        url = searchUrl,
                                        domain = activeEngine.name,
                                        sourceLabel = "Riwayat cari",
                                        isSearchQuery = true,
                                        queryText = "$shortcutPrefix${sh.query}",
                                    ),
                                )
                            }
                        }

                    remoteCompletions.take(MAX_REMOTE_COMPLETIONS).forEachIndexed { idx, completion ->
                        val normalized = completion.trim()
                        if (normalized.isNotEmpty() && seenQueries.add(normalized.lowercase(Locale.ROOT))) {
                            val searchUrl = UrlHelper.buildSearchUrl(activeEngine, normalized)
                            if (seenUrls.add(searchUrl)) {
                                result.add(
                                    SuggestionItem(
                                        id = "api_${idx}_${normalized.hashCode()}",
                                        title = normalized,
                                        url = searchUrl,
                                        domain = activeEngine.name,
                                        sourceLabel = "Saran ${activeEngine.name}",
                                        isSearchQuery = true,
                                        queryText = "$shortcutPrefix$normalized",
                                        isRemoteSuggestion = true,
                                    ),
                                )
                            }
                        }
                    }

                    val directSearchUrl = UrlHelper.buildSearchUrl(activeEngine, effectiveQuery)
                    if (seenUrls.add(directSearchUrl)) {
                        result.add(
                            SuggestionItem(
                                id = "search_now",
                                title = "Cari \"$effectiveQuery\" di ${activeEngine.name}",
                                url = directSearchUrl,
                                domain = activeEngine.name,
                                sourceLabel = "Mesin pencari",
                                isSearchQuery = true,
                                queryText = "$shortcutPrefix$effectiveQuery",
                            ),
                        )
                    }
                }
            }
            result.take(MAX_SUGGESTIONS)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS), emptyList())

    init {
        restoreTabsOnStartup()
        restoreAppPreferencesOnStartup()
        refreshCacheSize()
        startPeriodicFilterAutoUpdate()
        viewModelScope.launch {
            combine(settings, systemDarkMode) { cfg, _ ->
                effectiveSettings(cfg)
            }.collect { cfg ->
                webViewPool?.updateAllTabsSettings(_tabs.value, cfg)
                webViewPool?.applyNetworkSettings(cfg)
            }
        }
        viewModelScope.launch {
            combine(settings, adFilterSubscriptions) { cfg, subs -> cfg to subs }
                .collect { (cfg, subs) ->
                    rebuildAdBlockerAsync(cfg, subs)
                }
        }
        viewModelScope.launch {
            userScripts.collect { list ->
                webViewPool?.updateUserScripts(list)
            }
        }
        @OptIn(ExperimentalCoroutinesApi::class)
        viewModelScope.launch {
            combine(_addressInput, _isEditingAddress, settings) { input, editing, cfg ->
                Triple(input, editing, cfg)
            }.distinctUntilChanged()
                .flatMapLatest { (input, editing, cfg) ->
                    flow {
                        val target =
                            if (editing && cfg.searchSuggestionsEnabled) {
                                UrlHelper.extractSuggestionQuery(input, cfg)
                            } else {
                                null
                            }
                        if (target == null || target.query.isBlank()) {
                            _isLoadingSuggestions.value = false
                            emit(emptyList())
                        } else {
                            _isLoadingSuggestions.value = true
                            delay(SUGGESTION_DEBOUNCE_MS)
                            val fetched =
                                withContext(Dispatchers.IO) {
                                    SearchSuggestionService.fetchSuggestions(
                                        query = target.query,
                                        engine = target.engine,
                                        settings = cfg,
                                        limit = 6,
                                    )
                                }
                            _isLoadingSuggestions.value = false
                            emit(fetched)
                        }
                    }
                }.collect { list ->
                    remoteSuggestions.value = list
                }
        }
    }

    /**
     * Opens the suggestion.
     * @param item the item.
     * @param openInNewTab the open in new tab.
     */
    public fun openSuggestion(item: SuggestionItem, openInNewTab: Boolean) {
        if (item.existingTabId != null && !openInNewTab) {
            selectTab(item.existingTabId)
            return
        }
        if (item.isSearchQuery) {
            val queryToRecord = item.queryText?.trim()?.takeIf { it.isNotEmpty() }
            recordSearchQueryIfNeeded(true, queryToRecord)
        }
        openOrSwitchToUrl(
            url = item.url,
            title =
                if (item.isSearchQuery) {
                    (item.queryText ?: item.title)
                } else {
                    item.title
                },
            forceNewTab = openInNewTab,
        )
    }

    private fun rebuildAdBlocker(cfg: NoxSettings, subs: List<AdFilterSubscriptionEntity>) {
        val pool = webViewPool ?: return
        val enabledSubTexts = subs.filter { it.enabled && it.rulesText.isNotBlank() }.map { it.rulesText }
        pool.updateAdBlocker(
            enabled = cfg.adBlockingEnabled || cfg.siteConfig.adBlocking,
            includeBuiltin = cfg.adBlockBuiltinFilters,
            customFilters = cfg.customAdFilters,
            customCosmeticByDomain = cfg.customCosmeticAdSelectors,
            subscriptionRulesTexts = enabledSubTexts,
        )
        _activeAdRuleCount.value = pool.totalAdRules()
    }

    private suspend fun rebuildAdBlockerAsync(cfg: NoxSettings, subs: List<AdFilterSubscriptionEntity>) {
        val pool = webViewPool ?: return
        val enabledSubTexts = subs.filter { it.enabled && it.rulesText.isNotBlank() }.map { it.rulesText }
        val total =
            withContext(Dispatchers.Default) {
                pool.updateAdBlocker(
                    enabled = cfg.adBlockingEnabled || cfg.siteConfig.adBlocking,
                    includeBuiltin = cfg.adBlockBuiltinFilters,
                    customFilters = cfg.customAdFilters,
                    customCosmeticByDomain = cfg.customCosmeticAdSelectors,
                    subscriptionRulesTexts = enabledSubTexts,
                )
                pool.totalAdRules()
            }
        _activeAdRuleCount.value = total
    }

    /**
     * Performs the attach web view pool operation.
     * @param pool the pool.
     */
    public fun attachWebViewPool(pool: WebViewPool) {
        webViewPool = pool
        val cfg = effectiveSettings()
        pool.applyNetworkSettings(cfg)
        pool.updateAllTabsSettings(_tabs.value, cfg)
        pool.updateUserScripts(userScripts.value)
        viewModelScope.launch { rebuildAdBlockerAsync(cfg, adFilterSubscriptions.value) }
    }

    /**
     * Performs the detach web view pool operation.
     */
    public fun detachWebViewPool() {
        webViewPool = null
    }

    /**
     * Performs the consume navigate event operation.
     */
    public fun consumeNavigateEvent() {
        _navigateEvent.value = null
    }

    /**
     * Performs the consume pill nav event operation.
     */
    public fun consumePillNavEvent() {
        _pillNavEvent.value = null
    }

    /**
     * Sets the route sheets to morph stack.
     * @param enabled the enabled.
     */
    public fun setRouteSheetsToMorphStack(enabled: Boolean) {
        routeSheetsToMorphStack = enabled
    }

    /**
     * Sets the pill expanded.
     * @param expanded the expanded.
     */
    public fun setPillExpanded(expanded: Boolean) {
        isPillExpanded = expanded
        if (expanded) {
            _toolbarsHidden.value = false
            refreshCacheSize()
        }
    }

    /**
     * Called when menu sheet anchor changed.
     * @param anchor the anchor.
     */
    public fun onMenuSheetAnchorChanged(anchor: MenuSheetAnchor) {
        if (anchor != MenuSheetAnchor.Dismissed) {
            _menuSheetAnchor.value = anchor
        }
    }

    /**
     * Opens the right sidebar.
     * @param forceTabs the force tabs.
     * @param forceHistory the force history.
     */
    public fun openRightSidebar(forceTabs: Boolean = false, forceHistory: Boolean = false) {
        val isAlreadyOpenForRequest =
            _isRightSidebarOpen.value &&
                _rightSidebarForceTabs.value == forceTabs &&
                _rightSidebarForceHistory.value == forceHistory
        if (isAlreadyOpenForRequest) {
            return
        }
        _isEditingAddress.value = false
        _toolbarsHidden.value = false
        _morphStack.value = emptyList()
        isPillExpanded = false
        _rightSidebarForceTabs.value = forceTabs
        _rightSidebarForceHistory.value = forceHistory
        _isRightSidebarOpen.value = true
    }

    /**
     * Closes the right sidebar.
     */
    public fun closeRightSidebar() {
        _isRightSidebarOpen.value = false
    }

    /**
     * Performs the select address bar button operation.
     * @param choice the choice.
     */
    public fun selectAddressBarButton(choice: String) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(addressBarButton = choice) }
        }
        popSheet()
    }

    /**
     * Removes one tab from a group, dropping the group when it becomes empty.
     * @param group the group to strip.
     * @param tabId the tab id to remove.
     */
    private fun removeTabFromGroupEntry(group: TabGroup, tabId: Long): TabGroup? =
        if (tabId !in group.memberTabIds) {
            group
        } else {
            val next = group.memberTabIds.filterNot { it == tabId }
            if (next.isEmpty()) {
                null
            } else {
                group.copy(memberTabIds = next)
            }
        }

    /**
     * Removes one tab from every group it belongs to.
     * @param groups the groups to strip.
     * @param tabId the tab id to remove.
     */
    private fun stripTabFromGroups(groups: List<TabGroup>, tabId: Long): List<TabGroup> =
        groups.mapNotNull { g -> removeTabFromGroupEntry(g, tabId) }

    /**
     * Creates a new tab group with one initial member tab.
     * @param id the group id.
     * @param name the group name.
     * @param colorHex the group color.
     * @param initialTabId the first member tab id, may be null.
     */
    private fun newTabGroup(
        id: Long,
        name: String,
        colorHex: Long,
        initialTabId: Long? = null,
    ): TabGroup =
        TabGroup(
            id = id,
            name = name,
            colorHex = colorHex,
            memberTabIds =
                if (initialTabId != null) {
                    listOf(initialTabId)
                } else {
                    emptyList()
                },
            isCollapsed = false,
        )

    private fun insertTabGroup(
        cfg: NoxSettings,
        initialTabId: Long? = null,
        name: String,
        colorHex: Long,
    ): NoxSettings {
        val newId = System.currentTimeMillis()
        val resolvedName = name.trim().ifBlank { "Group ${cfg.tabGroups.size + 1}" }
        val stripped =
            if (initialTabId != null) {
                stripTabFromGroups(cfg.tabGroups, initialTabId)
            } else {
                cfg.tabGroups
            }
        return cfg.copy(tabGroups = stripped + newTabGroup(newId, resolvedName, colorHex, initialTabId))
    }

    /**
     * Creates a new tab group.
     */
    public fun createTabGroup(
        initialTabId: Long?,
        name: String,
        colorHex: Long,
    ) {
        val targetTab = initialTabId?.let { id -> _tabs.value.firstOrNull { it.id == id } }
        if (targetTab != null && targetTab.isIncognito) {
            return
        }
        viewModelScope.launch {
            repository.updateSettings { cfg -> insertTabGroup(cfg, initialTabId, name, colorHex) }
        }
    }

    /**
     * Updates the tab group.
     */
    public fun updateTabGroup(
        groupId: Long,
        name: String,
        colorHex: Long,
    ) {
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                cfg.copy(
                    tabGroups =
                        cfg.tabGroups.map { g ->
                            if (g.id == groupId) {
                                g.copy(name = name.trim().ifBlank { g.name }, colorHex = colorHex)
                            } else {
                                g
                            }
                        },
                )
            }
        }
    }

    /**
     * Toggles the tab group collapsed.
     * @param groupId the group id.
     */
    public fun toggleTabGroupCollapsed(groupId: Long) {
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                cfg.copy(
                    tabGroups =
                        cfg.tabGroups.map { g ->
                            if (g.id == groupId) {
                                g.copy(isCollapsed = !g.isCollapsed)
                            } else {
                                g
                            }
                        },
                )
            }
        }
    }

    /**
     * Performs the move tab to group operation.
     * @param tabId the tab id.
     * @param targetGroupId the target group id.
     */
    public fun moveTabToGroup(tabId: Long, targetGroupId: Long) {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        if (tab.isIncognito) {
            return
        }
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                val updated =
                    cfg.tabGroups.mapNotNull { g ->
                        val without = g.memberTabIds.filterNot { it == tabId }
                        when {
                            g.id == targetGroupId -> g.copy(memberTabIds = without + tabId, isCollapsed = false)
                            without.isEmpty() -> null
                            else -> g.copy(memberTabIds = without)
                        }
                    }
                cfg.copy(tabGroups = updated)
            }
        }
    }

    /**
     * Deletes the tab from group.
     * @param tabId the tab id.
     */
    public fun removeTabFromGroup(tabId: Long) {
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                cfg.copy(tabGroups = cfg.tabGroups.mapNotNull { g -> removeTabFromGroupEntry(g, tabId) })
            }
        }
    }

    /**
     * Closes the tab group.
     * @param groupId the group id.
     */
    public fun closeTabGroup(groupId: Long) {
        val group = settings.value.tabGroups.firstOrNull { it.id == groupId } ?: return
        val memberIds = group.memberTabIds.toSet()
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                cfg.copy(tabGroups = cfg.tabGroups.filterNot { it.id == groupId })
            }
        }
        memberIds.forEach { id -> closeTab(id) }
    }

    /**
     * Adds the dragged tab to one group entry, dropping the group when empty.
     * @param group the group entry to update.
     * @param draggedTabId the dragged tab id.
     * @param targetGroup the group containing the target tab.
     */
    private fun addDraggedToGroupEntry(
        group: TabGroup,
        draggedTabId: Long,
        targetGroup: TabGroup,
    ): TabGroup? {
        val withoutDragged = group.memberTabIds.filterNot { it == draggedTabId }
        return when {
            group.id == targetGroup.id -> {
                group.copy(
                    memberTabIds = withoutDragged + draggedTabId,
                    isCollapsed = false,
                )
            }

            withoutDragged.isEmpty() -> {
                null
            }

            else -> {
                group.copy(memberTabIds = withoutDragged)
            }
        }
    }

    private fun addDraggedToTargetGroup(
        cfg: NoxSettings,
        draggedTabId: Long,
        targetGroup: TabGroup,
    ): NoxSettings {
        val updated =
            cfg.tabGroups.mapNotNull { g -> addDraggedToGroupEntry(g, draggedTabId, targetGroup) }
        return cfg.copy(tabGroups = updated)
    }

    /**
     * Moves the target tab into the group that contains the dragged tab.
     * @param cfg the current settings.
     * @param targetTabId the target tab id.
     * @param draggedGroup the group containing the dragged tab.
     */
    private fun moveTargetIntoDraggedGroup(
        cfg: NoxSettings,
        targetTabId: Long,
        draggedGroup: TabGroup,
    ): NoxSettings {
        val updated =
            cfg.tabGroups.map { g ->
                if (g.id == draggedGroup.id) {
                    g.copy(
                        memberTabIds = g.memberTabIds.filterNot { it == targetTabId } + targetTabId,
                        isCollapsed = false,
                    )
                } else {
                    g
                }
            }
        return cfg.copy(tabGroups = updated)
    }

    /**
     * Creates a new group holding the target and dragged tabs.
     * @param cfg the current settings.
     * @param draggedTabId the dragged tab id.
     * @param targetTabId the target tab id.
     */
    private fun createGroupForDrop(
        cfg: NoxSettings,
        draggedTabId: Long,
        targetTabId: Long,
    ): NoxSettings {
        val newGroup =
            TabGroup(
                id = System.currentTimeMillis(),
                name = "Group ${cfg.tabGroups.size + 1}",
                colorHex = ACCENT_COLOR_HEX,
                memberTabIds = listOf(targetTabId, draggedTabId),
                isCollapsed = false,
            )
        return cfg.copy(tabGroups = cfg.tabGroups + newGroup)
    }

    /**
     * Applies a tab drop onto another tab to the tab groups.
     * @param cfg the current settings.
     * @param draggedTabId the dragged tab id.
     * @param targetTabId the target tab id.
     */
    private fun applyTabDrop(
        cfg: NoxSettings,
        draggedTabId: Long,
        targetTabId: Long,
    ): NoxSettings {
        val targetGroup = cfg.tabGroups.firstOrNull { targetTabId in it.memberTabIds }
        val draggedGroup = cfg.tabGroups.firstOrNull { draggedTabId in it.memberTabIds }
        return when {
            targetGroup != null -> addDraggedToTargetGroup(cfg, draggedTabId, targetGroup)
            draggedGroup != null -> moveTargetIntoDraggedGroup(cfg, targetTabId, draggedGroup)
            else -> createGroupForDrop(cfg, draggedTabId, targetTabId)
        }
    }

    /**
     * Applies the tab drop on tab.
     * @param draggedTabId the dragged tab id.
     * @param targetTabId the target tab id.
     */
    public fun handleTabDropOnTab(draggedTabId: Long, targetTabId: Long) {
        if (draggedTabId == targetTabId) {
            return
        }
        val dragged = _tabs.value.firstOrNull { it.id == draggedTabId }
        val target = _tabs.value.firstOrNull { it.id == targetTabId }
        val isInvalidDrop =
            dragged == null || target == null || dragged?.isIncognito == true || target?.isIncognito == true
        if (isInvalidDrop) {
            return
        }
        viewModelScope.launch {
            repository.updateSettings { cfg -> applyTabDrop(cfg, draggedTabId, targetTabId) }
        }
    }

    /**
     * Finds the insertion index for a tab id inside a tab list.
     * @param currentTabs the tabs to search.
     * @param targetTabId the target tab id, may be null for the end.
     */
    private fun insertionIndex(currentTabs: List<BrowserTab>, targetTabId: Long?): Int {
        if (targetTabId == null) {
            return currentTabs.size
        }
        val idx = currentTabs.indexOfFirst { it.id == targetTabId }
        return if (idx >= 0) {
            idx
        } else {
            currentTabs.size
        }
    }

    /**
     * Finds the insertion index for a tab id inside a member id list.
     * @param ids the member ids to search.
     * @param targetTabId the target tab id, may be null for the end.
     */
    private fun insertionIndexForIds(ids: List<Long>, targetTabId: Long?): Int {
        if (targetTabId == null) {
            return ids.size
        }
        val idx = ids.indexOf(targetTabId)
        return if (idx >= 0) {
            idx
        } else {
            ids.size
        }
    }

    /**
     * Moves a tab to a new position in the tab list, or null when it is missing.
     * @param draggedTabId the dragged tab id.
     * @param targetTabId the target tab id, may be null for the end.
     */
    private fun moveTabToPosition(draggedTabId: Long, targetTabId: Long?): BrowserTab? {
        val currentTabs = _tabs.value.toMutableList()
        val fromIdx = currentTabs.indexOfFirst { it.id == draggedTabId }
        if (fromIdx < 0) {
            return null
        }
        val draggedTab = currentTabs.removeAt(fromIdx)
        val toIdx = insertionIndex(currentTabs, targetTabId)
        currentTabs.add(toIdx.coerceIn(0, currentTabs.size), draggedTab)
        _tabs.value = currentTabs
        persistTabs()
        return draggedTab
    }

    /**
     * Moves a tab between groups after a list reorder.
     * @param groups the groups to update.
     * @param draggedTabId the dragged tab id.
     * @param targetTabId the target tab id, may be null.
     * @param targetGroupId the target group id, may be null.
     */
    private fun moveTabInGroups(
        groups: List<TabGroup>,
        draggedTabId: Long,
        targetTabId: Long? = null,
        targetGroupId: Long? = null,
    ): List<TabGroup> =
        groups.mapNotNull { g ->
            val without = g.memberTabIds.filterNot { it == draggedTabId }.toMutableList()
            if (targetGroupId != null && g.id == targetGroupId) {
                without.add(insertionIndexForIds(without, targetTabId), draggedTabId)
                g.copy(memberTabIds = without, isCollapsed = false)
            } else if (without.isEmpty()) {
                null
            } else {
                g.copy(memberTabIds = without)
            }
        }

    /**
     * Persists a tab reorder into the tab groups.
     * @param draggedTabId the dragged tab id.
     * @param targetTabId the target tab id, may be null.
     * @param targetGroupId the target group id, may be null.
     */
    private fun moveTabBetweenGroups(
        draggedTabId: Long,
        targetTabId: Long?,
        targetGroupId: Long?,
    ) {
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                cfg.copy(tabGroups = moveTabInGroups(cfg.tabGroups, draggedTabId, targetTabId, targetGroupId))
            }
        }
    }

    /**
     * Performs the reorder tab in list operation.
     */
    public fun reorderTabInList(
        draggedTabId: Long,
        targetTabId: Long?,
        targetGroupId: Long?,
    ) {
        if (draggedTabId == targetTabId) {
            return
        }
        val draggedTab = moveTabToPosition(draggedTabId, targetTabId) ?: return
        if (!draggedTab.isIncognito) {
            moveTabBetweenGroups(draggedTabId, targetTabId, targetGroupId)
        }
    }

    /**
     * Performs the select tab display form operation.
     * @param choice the choice.
     */
    public fun selectTabDisplayForm(choice: String) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(tabDisplayForm = choice) }
        }
        popSheet()
    }

    /**
     * Toggles the tab display form.
     */
    public fun toggleTabDisplayForm() {
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                val next =
                    if (cfg.tabDisplayForm == "Grid") {
                        "List"
                    } else {
                        "Grid"
                    }
                cfg.copy(tabDisplayForm = next)
            }
        }
    }

    /**
     * Performs the request tab thumbnail operation.
     * @param tabId the tab id.
     */
    public fun requestTabThumbnail(tabId: Long) {
        val tab = _tabs.value.firstOrNull { it.id == tabId }
        val isNotThumbnailed =
            _tabThumbnails.value.containsKey(tabId) || tab == null || tab.isHomepage
        if (isNotThumbnailed) {
            return
        }
        val bmp = webViewPool?.captureTabThumbnail(tabId)
        if (bmp == null) {
            return
        }
        val current = _tabThumbnails.value.toMutableMap()
        if (current.size >= MAX_THUMBNAILS) {
            val oldestKey = current.keys.firstOrNull { it != _activeTabId.value }
            if (oldestKey != null) {
                current.remove(oldestKey)
            }
        }
        current[tabId] = bmp
        _tabThumbnails.value = current
    }

    /**
     * Performs the select right sidebar content operation.
     * @param choice the choice.
     */
    public fun selectRightSidebarContent(choice: String) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(rightSidebarContent = choice) }
        }
        popSheet()
    }

    /**
     * Computes the morph stack for a newly selected morph root.
     * @param target the target sheet.
     * @param current the current morph stack.
     */
    private fun morphStackForTarget(target: MorphSheet, current: List<MorphSheet>): List<MorphSheet> =
        when {
            target == MorphSheet.Settings && current.lastOrNull() == MorphSheet.Menu -> {
                listOf(MorphSheet.Menu, MorphSheet.Settings)
            }

            target == MorphSheet.Settings && current.contains(MorphSheet.Settings) -> {
                current.dropLastWhile { it != MorphSheet.Settings }
            }

            else -> {
                listOf(target)
            }
        }

    /**
     * Performs the select morph root operation.
     * @param target the target.
     */
    public fun selectMorphRoot(target: MorphSheet) {
        if (target == MorphSheet.Tabs) {
            openRightSidebar(forceTabs = true)
            return
        }
        val current = _morphStack.value
        if (current.lastOrNull()?.stackKey == target.stackKey) {
            return
        }
        _isEditingAddress.value = false
        _toolbarsHidden.value = false
        if (target == MorphSheet.Settings || target == MorphSheet.ClearData) {
            refreshCacheSize()
        }
        _morphStack.value = morphStackForTarget(target, current)
        val resetsMenuAnchor = target != MorphSheet.Menu && target != MorphSheet.Settings
        if (resetsMenuAnchor) {
            _menuSheetAnchor.value = MenuSheetAnchor.Half
        }
        isPillExpanded = true
    }

    /**
     * Performs the push morph operation.
     * @param sheet the sheet.
     */
    public fun pushMorph(sheet: MorphSheet) {
        val current = _morphStack.value
        if (current.lastOrNull()?.stackKey == sheet.stackKey) {
            return
        }

        _isEditingAddress.value = false
        _toolbarsHidden.value = false
        val refreshesCache = sheet == MorphSheet.Settings || sheet == MorphSheet.Menu || sheet == MorphSheet.Tabs
        if (refreshesCache) {
            refreshCacheSize()
        }
        _morphStack.value = current + sheet
        isPillExpanded = true
    }

    /**
     * Handles a menu sheet on top of the morph stack, true when it consumed the pop.
     * @param current the current morph stack.
     */
    private fun handleTopMenuSheetDismiss(current: List<MorphSheet>): Boolean =
        when {
            current.lastOrNull() != MorphSheet.Menu && current.lastOrNull() != MorphSheet.Settings -> {
                false
            }

            _menuSheetAnchor.value == MenuSheetAnchor.Expanded -> {
                _menuLowerToHalfTrigger.value += 1
                true
            }

            current.size == 1 -> {
                _menuDismissTrigger.value += 1
                true
            }

            else -> {
                false
            }
        }

    /**
     * Performs the pop morph operation.
     */
    public fun popMorph() {
        val current = _morphStack.value
        if (current.isEmpty()) {
            return
        }
        if (handleTopMenuSheetDismiss(current)) {
            return
        }
        val next = current.dropLast(1)
        _morphStack.value = next
        isPillExpanded = next.isNotEmpty()
        if (next.isEmpty()) {
            _menuSheetAnchor.value = MenuSheetAnchor.Half
        }
    }

    /**
     * Performs the navigate pill to operation.
     * @param route the route.
     */
    public fun navigatePillTo(route: PillNavRoute) {
        when (route) {
            PillNavRoute.MainContent -> collapsePillPanel()
            PillNavRoute.Tabs -> selectMorphRoot(MorphSheet.Tabs)
            PillNavRoute.Menu -> selectMorphRoot(MorphSheet.Menu)
            PillNavRoute.Settings -> selectMorphRoot(MorphSheet.Settings)
        }
    }

    /**
     * Performs the collapse pill panel operation.
     */
    public fun collapsePillPanel() {
        _morphStack.value = emptyList()
        _menuSheetAnchor.value = MenuSheetAnchor.Half
        isPillExpanded = false
    }

    private fun restoreAppPreferencesOnStartup() {
        viewModelScope.launch {
            val prefs = repository.getAppPreferencesSnapshot()
            readAloudEngine.setSpeechRate(prefs.readAloudSpeechRate)
            if (prefs.gameModeEnabled) {
                _isGameMode.value = true
                _isFullScreen.value = true
            }
        }
    }

    /**
     * Converts saved tab entities into browser tabs.
     * @param saved the saved tab entities.
     */
    private fun restoredTabs(saved: List<TabEntity>): List<BrowserTab> =
        saved.map {
            BrowserTab(
                id = it.id,
                title = it.title,
                url = it.url,
                domain = it.domain,
                isHomepage = it.isHomepage,
                isIncognito = it.isIncognito,
                isDesktopSite = it.isDesktopSite,
            )
        }

    /**
     * Picks the tab id to activate after restoring saved tabs.
     * @param saved the saved tab entities.
     * @param restored the restored browser tabs.
     * @param prefs the app preferences.
     */
    private fun preferredRestoredTabId(
        saved: List<TabEntity>,
        restored: List<BrowserTab>,
        prefs: AppPreferences,
    ): Long =
        saved.firstOrNull { it.isActive }?.id
            ?: prefs.lastActiveTabId?.takeIf { id -> restored.any { it.id == id } }
            ?: restored.first().id

    /**
     * Drops tab group members that are not valid restored normal tabs.
     * @param cfg the current settings.
     * @param validNormalIds the valid restored normal tab ids.
     */
    private fun cleanedTabGroups(cfg: NoxSettings, validNormalIds: Set<Long>): List<TabGroup> =
        cfg.tabGroups.mapNotNull { g ->
            val members = g.memberTabIds.filter { it in validNormalIds }
            if (members.isEmpty()) {
                null
            } else {
                g.copy(memberTabIds = members)
            }
        }

    /**
     * Removes restored tabs that no longer exist from the tab groups.
     * @param validNormalIds the valid restored normal tab ids.
     */
    private fun cleanTabGroupsForRestoredTabs(validNormalIds: Set<Long>) {
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                val cleaned = cleanedTabGroups(cfg, validNormalIds)
                if (cleaned == cfg.tabGroups) {
                    cfg
                } else {
                    cfg.copy(tabGroups = cleaned)
                }
            }
        }
    }

    /**
     * Loads cached favicons for the restored tabs.
     * @param restored the restored browser tabs.
     */
    private fun loadRestoredFavicons(restored: List<BrowserTab>) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val loaded = HashMap<Long, Bitmap>()
            restored.forEach { t ->
                val hasFavicon = !t.isIncognito && !t.isHomepage && t.domain.isNotBlank()
                if (hasFavicon) {
                    FaviconCache.loadOrNull(app, t.domain)?.let { bmp ->
                        loaded[t.id] = bmp
                    }
                }
            }
            if (loaded.isNotEmpty()) {
                _tabFavicons.value = _tabFavicons.value + loaded
            }
        }
    }

    /**
     * Restores the saved tabs into the tab list.
     * @param saved the saved tab entities.
     * @param prefs the app preferences.
     */
    private fun restoreSavedTabs(saved: List<TabEntity>, prefs: AppPreferences) {
        val restored = restoredTabs(saved)
        _tabs.value = restored
        _activeTabId.value = preferredRestoredTabId(saved, restored, prefs)
        val validNormalIds = restored.filter { !it.isIncognito }.map { it.id }.toSet()
        cleanTabGroupsForRestoredTabs(validNormalIds)
        loadRestoredFavicons(restored)
    }

    /**
     * Creates the initial tab when no tabs were saved.
     */
    private suspend fun createInitialTabOnStartup() {
        val cfg = repository.getSettingsSnapshot()
        val initialId = nextTabId()
        val initial = createInitialTab(initialId, cfg)
        _tabs.value = listOf(initial)
        _activeTabId.value = initialId
        persistTabs()
    }

    private fun restoreTabsOnStartup() {
        viewModelScope.launch {
            val saved = repository.getSavedTabsSnapshot()
            val prefs = repository.getAppPreferencesSnapshot()
            if (saved.isNotEmpty()) {
                restoreSavedTabs(saved, prefs)
            } else {
                createInitialTabOnStartup()
            }
        }
    }

    /**
     * Creates the initial tab for the webpage homepage mode.
     * @param id the tab id.
     * @param cfg the current settings.
     * @param incognito whether the tab is incognito.
     */
    private fun webpageInitialTab(
        id: Long,
        cfg: NoxSettings,
        incognito: Boolean,
    ): BrowserTab {
        val url = cfg.customHomepageUrl.ifBlank { "https://developer.android.com" }
        val dom = UrlHelper.extractDomain(url)
        return BrowserTab(
            id = id,
            title = dom,
            url = url,
            domain = dom,
            isHomepage = false,
            isIncognito = incognito,
            isDesktopSite = cfg.desktopSiteGlobal,
        )
    }

    /**
     * Creates the initial tab for the blank homepage mode.
     * @param id the tab id.
     * @param cfg the current settings.
     * @param incognito whether the tab is incognito.
     */
    private fun blankInitialTab(
        id: Long,
        cfg: NoxSettings,
        incognito: Boolean,
    ): BrowserTab =
        BrowserTab(
            id = id,
            title = "Blank page",
            url = "about:blank",
            domain = "nox.",
            isHomepage = true,
            isIncognito = incognito,
            isDesktopSite = cfg.desktopSiteGlobal,
        )

    /**
     * Creates the initial tab for the default homepage mode.
     * @param id the tab id.
     * @param cfg the current settings.
     * @param incognito whether the tab is incognito.
     */
    private fun defaultInitialTab(
        id: Long,
        cfg: NoxSettings,
        incognito: Boolean,
    ): BrowserTab =
        BrowserTab(
            id = id,
            title =
                if (incognito) {
                    "Tab Incognito"
                } else {
                    "Tab baru"
                },
            url = "",
            domain = "nox.",
            isHomepage = true,
            isIncognito = incognito,
            isDesktopSite = cfg.desktopSiteGlobal,
        )

    private fun createInitialTab(
        id: Long,
        cfg: NoxSettings,
        incognito: Boolean = false,
    ): BrowserTab =
        when (cfg.homepageMode) {
            HomepageMode.WEBPAGE -> webpageInitialTab(id, cfg, incognito)
            HomepageMode.BLANK -> blankInitialTab(id, cfg, incognito)
            else -> defaultInitialTab(id, cfg, incognito)
        }

    /**
     * Converts the current tabs into entities for persistence.
     * @param currentList the current tabs.
     * @param activeId the active tab id.
     */
    private fun tabEntitiesForPersist(currentList: List<BrowserTab>, activeId: Long?): List<TabEntity> =
        currentList.filter { !it.isIncognito }.mapIndexed { index, t ->
            TabEntity(
                id = t.id,
                title = t.title,
                url = t.url,
                domain = t.domain,
                isHomepage = t.isHomepage,
                isActive = t.id == activeId,
                isIncognito = false,
                isDesktopSite = t.isDesktopSite,
                position = index,
            )
        }

    private fun persistTabs() {
        viewModelScope.launch {
            tabsPersistMutex.withLock {
                val currentList = _tabs.value
                val activeId = _activeTabId.value
                val entities = tabEntitiesForPersist(currentList, activeId)
                repository.saveTabs(entities)
                val persistedActiveId = activeId?.takeIf { id -> entities.any { it.id == id } }
                repository.setLastActiveTabId(persistedActiveId)
            }
        }
    }

    /**
     * Opens the external url.
     * @param url the url.
     */
    public fun openExternalUrl(url: String) {
        openOrSwitchToUrl(url, title = UrlHelper.extractDomain(url), forceNewTab = true)
    }

    /**
     * Adds an https scheme to a url that has none.
     * @param url the raw url.
     */
    private fun ensureHttpScheme(url: String): String =
        if (url.startsWith(HTTP_SCHEME_PREFIX) || url.startsWith(HTTPS_SCHEME_PREFIX)) {
            url
        } else {
            "https://$url"
        }

    /**
     * Resets the shared tab switch state after switching tabs.
     */
    private fun finishTabSwitch() {
        _isEditingAddress.value = false
        _toolbarsHidden.value = false
        collapsePillPanel()
        persistTabs()
        _navigateEvent.value = NoxRoute.Browser
    }

    /**
     * Finds an existing tab that can serve a url, exact url first, then same domain.
     * @param cleanUrl the normalized url.
     * @param dom the url domain.
     * @param incognitoMode the incognito mode to match.
     */
    private fun findSwitchableTab(
        cleanUrl: String,
        dom: String,
        incognitoMode: Boolean,
    ): BrowserTab? =
        _tabs.value.firstOrNull {
            !it.isHomepage && it.url == cleanUrl && it.isIncognito == incognitoMode
        } ?: _tabs.value.firstOrNull {
            !it.isHomepage && it.domain == dom && it.isIncognito == incognitoMode
        }

    /**
     * Switches to an existing tab for a url, true when a tab was switched to.
     * @param cleanUrl the normalized url.
     * @param dom the url domain.
     * @param title the fallback title.
     * @param incognitoMode the incognito mode to match.
     */
    private fun switchToExistingTab(
        cleanUrl: String,
        dom: String,
        title: String? = null,
        incognitoMode: Boolean,
    ): Boolean {
        val match = findSwitchableTab(cleanUrl, dom, incognitoMode) ?: return false
        _activeTabId.value = match.id
        if (match.url != cleanUrl) {
            loadUrlInTab(match.id, cleanUrl, title ?: dom)
        }
        finishTabSwitch()
        return true
    }

    /**
     * Finds the reusable homepage tab for a url, or null when there is none.
     * @param forceNewTab whether a new tab is forced.
     * @param incognitoMode the incognito mode to match.
     */
    private fun reusableHomepageTab(forceNewTab: Boolean, incognitoMode: Boolean): BrowserTab? {
        if (forceNewTab) {
            return null
        }
        return activeTab.value?.takeIf { it.isHomepage && it.isIncognito == incognitoMode }
    }

    /**
     * Resets the shared state after reusing the homepage tab for a url.
     */
    private fun finishHomepageReuse() {
        _isEditingAddress.value = false
        _toolbarsHidden.value = false
        collapsePillPanel()
        _navigateEvent.value = NoxRoute.Browser
    }

    private fun openNewTabForUrl(
        cleanUrl: String,
        title: String? = null,
        dom: String,
        incognitoMode: Boolean,
    ) {
        val newTab = newLoadingTab(NewLoadingTabSpec(cleanUrl, title ?: dom, dom, incognitoMode))
        _tabs.value = _tabs.value + newTab
        _activeTabId.value = newTab.id
        _isEditingAddress.value = false
        _toolbarsHidden.value = false
        collapsePillPanel()
        persistTabs()
        webViewPool?.loadUrl(newTab, cleanUrl, effectiveSettings())
        _navigateEvent.value = NoxRoute.Browser
    }

    /**
     * Opens the or switch to url.
     */
    public fun openOrSwitchToUrl(
        url: String,
        title: String? = null,
        forceNewTab: Boolean = false,
    ) {
        val cleanUrl = ensureHttpScheme(url)
        val dom = UrlHelper.extractDomain(cleanUrl)
        val incognitoMode = _pendingIncognito.value
        if (!forceNewTab && switchToExistingTab(cleanUrl, dom, title, incognitoMode)) {
            return
        }
        val reusedHomepage = reusableHomepageTab(forceNewTab, incognitoMode)
        if (reusedHomepage != null) {
            loadUrlInTab(reusedHomepage.id, cleanUrl, title ?: dom)
            finishHomepageReuse()
            return
        }
        openNewTabForUrl(cleanUrl, title, dom, incognitoMode)
    }

    /**
     * Records a search query from the address bar unless it is incognito.
     * @param isSearch whether the input resolved to a search.
     * @param searchQuery the search query, may be null.
     */
    private fun recordSearchQueryIfNeeded(isSearch: Boolean, searchQuery: String?) {
        val queryToRecord = searchQuery?.takeIf { isSearch && it.isNotBlank() } ?: return
        val active = activeTab.value
        val willBeIncognito = active?.isIncognito ?: _pendingIncognito.value
        if (!willBeIncognito) {
            viewModelScope.launch { repository.recordSearchQuery(queryToRecord) }
        }
    }

    /**
     * Returns the tab id the address bar input loads into, creating one when needed.
     * @param resolvedUrl the resolved url.
     * @param cfg the effective settings.
     */
    private fun ensureAddressTargetTab(resolvedUrl: String, cfg: NoxSettings): Long {
        val current = activeTab.value
        if (current != null) {
            return current.id
        }
        val id = nextTabId()
        val tab =
            BrowserTab(
                id = id,
                title = UrlHelper.extractDomain(resolvedUrl),
                url = resolvedUrl,
                domain = UrlHelper.extractDomain(resolvedUrl),
                isHomepage = false,
                isIncognito = _pendingIncognito.value,
                isDesktopSite = cfg.desktopSiteGlobal,
            )
        _tabs.value = listOf(tab)
        _activeTabId.value = id
        return id
    }

    /**
     * Performs the submit address bar input operation.
     * @param raw the raw.
     */
    public fun submitAddressBarInput(raw: String = _addressInput.value) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return
        }
        val cfg = effectiveSettings()
        val resolved = UrlHelper.resolveAddressInput(trimmed, cfg)
        if (resolved.url.isBlank()) {
            return
        }
        recordSearchQueryIfNeeded(resolved.isSearch, resolved.searchQuery)
        val targetId = ensureAddressTargetTab(resolved.url, cfg)
        loadUrlInTab(targetId, resolved.url, UrlHelper.extractDomain(resolved.url))
        _isEditingAddress.value = false
        _isExpandedUrl.value = false
        _toolbarsHidden.value = false
        collapsePillPanel()
        _navigateEvent.value = NoxRoute.Browser
    }

    /**
     * Parameters for building a tab copy with a new url being loaded.
     * @param tab the tab to update.
     * @param url the url being loaded.
     * @param dom the url domain.
     * @param fallbackTitle the title while loading.
     */
    private data class TabLoadSpec(
        val tab: BrowserTab,
        val url: String,
        val dom: String,
        val fallbackTitle: String,
    )

    /**
     * Copies a tab with a new url being loaded.
     * @param spec the tab load parameters.
     */
    private fun tabWithLoadedUrl(spec: TabLoadSpec): BrowserTab =
        spec.tab.copy(
            url = spec.url,
            domain = spec.dom,
            title = spec.fallbackTitle,
            isHomepage = false,
            isLoading = true,
            progress = 15,
            errorMessage = null,
        )

    private fun loadUrlInTab(
        tabId: Long,
        url: String,
        fallbackTitle: String,
    ) {
        val dom = UrlHelper.extractDomain(url)
        var targetTab: BrowserTab? = null
        _tabs.value =
            _tabs.value.map { tab ->
                if (tab.id == tabId) {
                    tabWithLoadedUrl(TabLoadSpec(tab, url, dom, fallbackTitle)).also { targetTab = it }
                } else {
                    tab
                }
            }
        persistTabs()
        targetTab?.let { webViewPool?.loadUrl(it, url, effectiveSettings()) }
    }

    /**
     * Performs the begin edit address operation.
     * @param fromHomeSearch the from home search.
     */
    public fun beginEditAddress(fromHomeSearch: Boolean = false) {
        if (_isEditingAddress.value) {
            return
        }
        val current = activeTab.value
        val hasEditableUrl = current != null && !current.isHomepage && current.url.isNotBlank()
        _addressInput.value =
            if (hasEditableUrl) {
                current?.url.orEmpty()
            } else {
                ""
            }
        _isExpandedUrl.value = false
        _isEditingAddress.value = true
        collapsePillPanel()
        if (fromHomeSearch) {
            _navigateEvent.value = NoxRoute.Browser
        }
    }

    /**
     * Updates the address input.
     * @param text the text.
     */
    public fun updateAddressInput(text: String) {
        _addressInput.value = text
    }

    /**
     * Deletes the address input.
     */
    public fun clearAddressInput() {
        _addressInput.value = ""
    }

    /**
     * Toggles the expand address input.
     */
    public fun toggleExpandAddressInput() {
        val current = activeTab.value ?: return
        _isExpandedUrl.value = !_isExpandedUrl.value
        if (!current.isHomepage && current.url.isNotBlank()) {
            _addressInput.value =
                if (_isExpandedUrl.value) {
                    current.url
                } else {
                    "https://${current.domain}"
                }
        }
    }

    /**
     * Performs the cancel edit address operation.
     */
    public fun cancelEditAddress() {
        _isEditingAddress.value = false
        _isExpandedUrl.value = false
    }

    /**
     * Resets a tab to the homepage when there is no page to go back to.
     * @param tab the tab to reset.
     */
    private fun resetTabToHomepage(tab: BrowserTab) {
        _tabs.value =
            _tabs.value.map {
                if (it.id == tab.id) {
                    it.copy(
                        isHomepage = true,
                        errorMessage = null,
                        isLoading = false,
                        progress = 100,
                        canGoBack = false,
                        canGoForward = it.url.isNotBlank(),
                    )
                } else {
                    it
                }
            }
        persistTabs()
    }

    /**
     * Performs the navigate back in tab operation.
     */
    public fun navigateBackInTab() {
        val tab = activeTab.value ?: return
        if (tab.isHomepage) {
            return
        }
        val withoutReload = settings.value.effectiveSiteConfigFor(tab.domain).goBackWithoutReloading
        val wentBack = webViewPool?.goBack(tab.id, withoutReloading = withoutReload) == true
        if (!wentBack) {
            // Return to homepage instead of closing the app on the first visited page
            resetTabToHomepage(tab)
        }
    }

    /**
     * Marks a homepage tab as a restored page for a forward navigation.
     * @param tab the homepage tab.
     */
    private fun restoreHomepageTabForForward(tab: BrowserTab): BrowserTab? {
        var updatedTab: BrowserTab? = null
        _tabs.value =
            _tabs.value.map {
                if (it.id == tab.id) {
                    it
                        .copy(
                            isHomepage = false,
                            canGoBack = webViewPool?.canGoBack(tab.id) == true,
                            canGoForward = false,
                        ).also { next -> updatedTab = next }
                } else {
                    it
                }
            }
        return updatedTab
    }

    /**
     * Goes forward from a homepage tab that still holds a url.
     * @param tab the homepage tab.
     */
    private fun goForwardFromHomepage(tab: BrowserTab) {
        if (tab.url.isBlank()) {
            return
        }
        val withoutReload = settings.value.effectiveSiteConfigFor(tab.domain).goBackWithoutReloading
        val hasExistingWebView = webViewPool?.hasWebView(tab.id) == true
        val updatedTab = restoreHomepageTabForForward(tab)
        persistTabs()
        if (!hasExistingWebView) {
            updatedTab?.let { webViewPool?.loadUrl(it, tab.url, effectiveSettings()) }
        } else if (!withoutReload) {
            webViewPool?.reload(tab.id)
        }
    }

    /**
     * Performs the navigate forward in tab operation.
     */
    public fun navigateForwardInTab() {
        val tab = activeTab.value ?: return
        if (tab.isHomepage) {
            goForwardFromHomepage(tab)
            return
        }
        val withoutReload = settings.value.effectiveSiteConfigFor(tab.domain).goBackWithoutReloading
        webViewPool?.goForward(tab.id, withoutReloading = withoutReload)
    }

    /**
     * Performs the reload active tab operation.
     */
    public fun reloadActiveTab() {
        val tab = activeTab.value ?: return
        if (!tab.isHomepage && tab.url.isNotBlank()) {
            webViewPool?.reload(tab.id)
        }
    }

    /**
     * Parks the active tab at the homepage.
     */
    private fun parkActiveTabAtHomepage() {
        val tab = activeTab.value ?: return
        webViewPool?.parkAtHomepage(tab.id)
        _tabs.value =
            _tabs.value.map {
                if (it.id == tab.id) {
                    it.copy(isHomepage = true, errorMessage = null)
                } else {
                    it
                }
            }
        persistTabs()
    }

    /**
     * Performs the go home for active tab operation.
     */
    public fun goHomeForActiveTab() {
        val cfg = settings.value
        collapsePillPanel()
        when (cfg.homepageMode) {
            HomepageMode.BOOKMARKS -> {
                _navigateEvent.value = NoxRoute.Bookmarks
            }

            HomepageMode.WEBPAGE -> {
                val url = cfg.customHomepageUrl.ifBlank { "https://developer.android.com" }
                openOrSwitchToUrl(url)
            }

            else -> {
                parkActiveTabAtHomepage()
                _navigateEvent.value = NoxRoute.Browser
            }
        }
    }

    /**
     * Creates a new new tab.
     * @param incognito the incognito.
     * @param switchToBrowser the switch to browser.
     */
    public fun createNewTab(incognito: Boolean = false, switchToBrowser: Boolean = true) {
        val id = nextTabId()
        val tab = createInitialTab(id, settings.value, incognito = incognito)
        _tabs.value = _tabs.value + tab
        _activeTabId.value = id
        _isEditingAddress.value = false
        _isFindOpen.value = false
        _viewSourceHtml.value = null
        _readerContent.value = null
        _toolbarsHidden.value = false
        persistTabs()
        if (switchToBrowser) {
            collapsePillPanel()
            _navigateEvent.value = NoxRoute.Browser
        }
    }

    /**
     * Performs the select tab operation.
     * @param tabId the tab id.
     */
    public fun selectTab(tabId: Long) {
        _activeTabId.value = tabId
        _isEditingAddress.value = false
        _isFindOpen.value = false
        _viewSourceHtml.value = null
        _readerContent.value = null
        _toolbarsHidden.value = false
        collapsePillPanel()
        persistTabs()
        _navigateEvent.value = NoxRoute.Browser
    }

    /**
     * Removes a closed tab from the tab groups in the settings.
     * @param cfg the current settings.
     * @param tabId the closed tab id.
     */
    private fun removeTabFromGroupsOnClose(cfg: NoxSettings, tabId: Long): NoxSettings {
        val updatedGroups = cfg.tabGroups.mapNotNull { g -> removeTabFromGroupEntry(g, tabId) }
        return if (updatedGroups == cfg.tabGroups) {
            cfg
        } else {
            cfg.copy(tabGroups = updatedGroups)
        }
    }

    /**
     * Persists the tab group cleanup for a closed tab.
     * @param tabId the closed tab id.
     */
    private fun handleClosedTabGroups(tabId: Long) {
        viewModelScope.launch {
            repository.updateSettings { cfg -> removeTabFromGroupsOnClose(cfg, tabId) }
        }
    }

    /**
     * Records the undo snapshot or purges the traces of a closed tab.
     * @param target the closed tab.
     * @param index the closed tab index.
     */
    private fun recordClosedTab(target: BrowserTab, index: Int) {
        if (target.isIncognito) {
            if (lastClosedTab?.tab?.id == target.id) {
                lastClosedTab = null
            }
            purgeIncognitoSessionTraces(setOf(target.id))
        } else {
            lastClosedTab = ClosedTabSnapshot(target, index)
        }
    }

    /**
     * Destroys the WebView of a closed tab.
     * @param tabId the closed tab id.
     * @param target the closed tab.
     * @param remaining the tabs left after closing.
     */
    private fun destroyClosedTab(
        tabId: Long,
        target: BrowserTab,
        remaining: List<BrowserTab>,
    ) {
        webViewPool?.destroyTab(
            tabId = tabId,
            clearPrivacyData = target.isIncognito,
            clearSharedStorageAndCookies = target.isIncognito && remaining.none { !it.isIncognito },
        )
    }

    /**
     * Clears the blocked count of a closed tab.
     * @param tabId the closed tab id.
     */
    private fun clearBlockedCountForTab(tabId: Long) {
        synchronized(networkLock) {
            if (tabBlockedCounts.value.containsKey(tabId)) {
                tabBlockedCounts.value = tabBlockedCounts.value - tabId
            }
        }
    }

    /**
     * Shows the toast for a closed tab.
     * @param target the closed tab.
     */
    private fun showCloseTabToast(target: BrowserTab) {
        if (target.isIncognito) {
            refreshCacheSize(delayMs = 150L)
            showToast("Tab Incognito ditutup. Cache & riwayat dibersihkan.")
        } else if (settings.value.showUndoCloseTabToast) {
            showToast("Tab ditutup.", canUndo = true)
        }
    }

    /**
     * Closes the tab.
     * @param tabId the tab id.
     */
    public fun closeTab(tabId: Long) {
        val list = _tabs.value
        val index = list.indexOfFirst { it.id == tabId }
        if (index < 0) {
            return
        }
        val target = list[index]
        val remaining = list.filterNot { it.id == tabId }
        recordClosedTab(target, index)
        _tabs.value = remaining
        if (_activeTabId.value == tabId) {
            _activeTabId.value = remaining.getOrNull(index.coerceAtMost(remaining.lastIndex))?.id
        }
        _tabFavicons.value = _tabFavicons.value - tabId
        _tabThumbnails.value = _tabThumbnails.value - tabId
        if (!target.isIncognito) {
            handleClosedTabGroups(tabId)
        }
        destroyClosedTab(tabId, target, remaining)
        clearBlockedCountForTab(tabId)
        persistTabs()
        showCloseTabToast(target)
    }

    /**
     * Destroys the WebViews of all tabs.
     * @param tabs the tabs to destroy.
     * @param hadIncognito whether any tab is incognito.
     */
    private fun destroyAllTabs(tabs: List<BrowserTab>, hadIncognito: Boolean) {
        tabs.forEachIndexed { idx, tab ->
            webViewPool?.destroyTab(
                tabId = tab.id,
                clearPrivacyData = tab.isIncognito,
                clearSharedStorageAndCookies = hadIncognito && idx == tabs.lastIndex,
            )
        }
    }

    /**
     * Resets the shared tab ui state after closing tabs.
     */
    private fun clearClosedTabsUiState() {
        _isEditingAddress.value = false
        _isFindOpen.value = false
        _viewSourceHtml.value = null
        _readerContent.value = null
        synchronized(networkLock) {
            tabBlockedCounts.value = emptyMap()
        }
    }

    /**
     * Shows the toast for closing all tabs.
     * @param hadIncognito whether any tab was incognito.
     */
    private fun showCloseAllTabsToast(hadIncognito: Boolean) {
        if (hadIncognito) {
            refreshCacheSize(delayMs = 150L)
            showToast("Semua tab ditutup. Cache & riwayat Incognito dibersihkan.")
        } else {
            showToast("Semua tab ditutup.")
        }
    }

    /**
     * Closes the all tabs.
     */
    public fun closeAllTabs() {
        val current = _tabs.value
        if (current.isEmpty()) {
            return
        }
        val incognitoIds = current.filter { it.isIncognito }.map { it.id }.toSet()
        val hadIncognito = incognitoIds.isNotEmpty()
        if (hadIncognito) {
            purgeIncognitoSessionTraces(incognitoIds)
        }
        destroyAllTabs(current, hadIncognito)
        lastClosedTab = null
        _tabs.value = emptyList()
        _activeTabId.value = null
        clearClosedTabsUiState()
        persistTabs()
        showCloseAllTabsToast(hadIncognito)
    }

    /**
     * Destroys the WebViews of all incognito tabs.
     * @param tabs the incognito tabs to destroy.
     * @param noNormalTabsLeft whether no normal tab remains.
     */
    private fun destroyIncognitoTabs(tabs: List<BrowserTab>, noNormalTabsLeft: Boolean) {
        tabs.forEachIndexed { idx, tab ->
            webViewPool?.destroyTab(
                tabId = tab.id,
                clearPrivacyData = true,
                clearSharedStorageAndCookies = noNormalTabsLeft && idx == tabs.lastIndex,
            )
        }
    }

    /**
     * Closes the all incognito tabs.
     */
    public fun closeAllIncognitoTabs() {
        val current = _tabs.value
        val incognitoTabs = current.filter { it.isIncognito }
        if (incognitoTabs.isEmpty()) {
            return
        }
        val incognitoIds = incognitoTabs.map { it.id }.toSet()
        val remaining = current.filterNot { it.isIncognito }
        purgeIncognitoSessionTraces(incognitoIds)
        if (lastClosedTab?.tab?.isIncognito == true) {
            lastClosedTab = null
        }
        val noNormalTabsLeft = remaining.none { !it.isIncognito }
        destroyIncognitoTabs(incognitoTabs, noNormalTabsLeft)
        _tabs.value = remaining
        if (_activeTabId.value in incognitoIds) {
            _activeTabId.value = remaining.lastOrNull()?.id
        }
        clearClosedTabsUiState()
        persistTabs()
        refreshCacheSize(delayMs = 150L)
        showToast("Semua tab Incognito ditutup. Cache & riwayat dibersihkan.")
    }

    private fun purgeIncognitoSessionTraces(tabIds: Set<Long>) {
        if (tabIds.isEmpty()) {
            return
        }
        synchronized(networkLock) {
            networkLogBuffer.removeAll { it.tabId in tabIds }
            sniffedBuffer.removeAll { it.tabId in tabIds }
            tabIds.forEach { pendingTabBlockedDelta.remove(it) }
            networkDirty = false
            sniffedDirty = false
            _networkLogs.value = networkLogBuffer.toList()
            _sniffedResources.value = sniffedBuffer.toList()
            tabBlockedCounts.value = tabBlockedCounts.value - tabIds
        }
    }

    /**
     * Performs the undo close tab operation.
     */
    public fun undoCloseTab() {
        val snap = lastClosedTab ?: return
        lastClosedTab = null
        val list = _tabs.value.toMutableList()
        val insertIndex = snap.index.coerceIn(0, list.size)
        list.add(insertIndex, snap.tab)
        _tabs.value = list
        _activeTabId.value = snap.tab.id
        _toastState.value = null
        persistTabs()
    }

    /**
     * Toggles the incognito for next tab.
     */
    public fun toggleIncognitoForNextTab() {
        val next = !_pendingIncognito.value
        _pendingIncognito.value = next
        showToast(
            if (next) {
                "Mode Incognito aktif · Tab baru tidak menyimpan cache & riwayat."
            } else {
                "Mode Incognito dimatikan."
            },
        )
    }

    /**
     * Opens the new incognito tab immediately.
     */
    public fun openNewIncognitoTabImmediately() {
        createNewTab(incognito = true, switchToBrowser = true)
    }

    /**
     * Toggles the desktop site for active tab.
     */
    public fun toggleDesktopSiteForActiveTab() {
        val tab = activeTab.value ?: return
        val next = !tab.isDesktopSite
        val updatedTab = tab.copy(isDesktopSite = next)
        _tabs.value =
            _tabs.value.map {
                if (it.id == tab.id) {
                    updatedTab
                } else {
                    it
                }
            }
        val cfg = effectiveSettings()
        webViewPool?.getOrCreateWebView(updatedTab, cfg)?.let { wv ->
            webViewPool?.applySettings(wv, updatedTab, cfg)
            if (!updatedTab.isHomepage) {
                wv.reload()
            }
        }
        persistTabs()
    }

    /**
     * Performs the share active page operation.
     * @param context the context.
     */
    public fun shareActivePage(context: Context) {
        val tab = activeTab.value
        val urlToShare = tab?.url?.takeIf { it.isNotBlank() && !tab.isHomepage } ?: "https://nox.browser"
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Nox URL", urlToShare))
        showToast("Tautan disalin ke clipboard.")

        runCatching {
            val sendIntent =
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, tab?.title ?: "Nox")
                    putExtra(Intent.EXTRA_TEXT, urlToShare)
                }
            val chooser =
                Intent.createChooser(sendIntent, "Bagikan tautan").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            context.startActivity(chooser)
        }
    }

    /**
     * Toggles the full screen.
     */
    public fun toggleFullScreen() {
        val next = !_isFullScreen.value
        _isFullScreen.value = next
        collapsePillPanel()
        _navigateEvent.value = NoxRoute.Browser
    }

    /**
     * Performs the exit full screen operation.
     */
    public fun exitFullScreen() {
        _isFullScreen.value = false
    }

    /**
     * Performs the print active page operation.
     * @param activity the activity.
     */
    public fun printActivePage(activity: Activity) {
        val tab = activeTab.value?.takeIf { !it.isHomepage && it.url.isNotBlank() }
        if (tab == null) {
            showToast("Buka halaman web terlebih dahulu untuk mencetak.")
            return
        }
        val started = webViewPool?.printPage(tab.id, activity) == true
        if (!started) {
            showToast("Layanan cetak tidak tersedia untuk halaman ini.")
        }
    }

    /**
     * Opens the active page externally.
     * @param context the context.
     */
    public fun openActivePageExternally(context: Context) {
        val tab = activeTab.value?.takeIf { !it.isHomepage && it.url.isNotBlank() }
        if (tab == null) {
            showToast(TOAST_OPEN_PAGE_FIRST)
            return
        }
        val opened =
            runCatching {
                val intent =
                    Intent(Intent.ACTION_VIEW, Uri.parse(tab.url)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                context.startActivity(
                    Intent.createChooser(intent, "Buka dengan").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            }.isSuccess
        if (!opened) {
            showToast("Tidak ada aplikasi eksternal untuk membuka tautan.")
        }
    }

    /**
     * Shows the toast for adding the active tab to bookmarks.
     * @param asFavorite whether it was added as a favorite.
     * @param inserted whether the bookmark was newly inserted.
     */
    private fun showBookmarkAddedToast(asFavorite: Boolean, inserted: Boolean) {
        if (asFavorite) {
            showToast(
                if (inserted) {
                    TOAST_ADDED_TO_FAVORITES
                } else {
                    "Sudah ada di Favorit."
                },
            )
        } else {
            showToast(
                if (inserted) {
                    "Bookmark ditambahkan."
                } else {
                    "Bookmark sudah tersimpan."
                },
            )
        }
    }

    /**
     * Inserts the active tab to bookmarks.
     * @param asFavorite the as favorite.
     */
    public fun addActiveTabToBookmarks(asFavorite: Boolean = false) {
        val tab = activeTab.value ?: return
        if (tab.isHomepage || tab.url.isBlank()) {
            showToast(TOAST_OPEN_PAGE_FIRST)
            return
        }
        viewModelScope.launch {
            val inserted =
                repository.addBookmark(
                    title = tab.title,
                    url = tab.url,
                    domain = tab.domain,
                    isFavorite = asFavorite,
                )
            showBookmarkAddedToast(asFavorite, inserted)
        }
    }

    /**
     * Toggles the bookmark for active tab.
     */
    public fun toggleBookmarkForActiveTab() {
        val tab = activeTab.value ?: return
        if (tab.isHomepage || tab.url.isBlank()) {
            showToast(TOAST_OPEN_PAGE_FIRST)
            return
        }
        viewModelScope.launch {
            val saved =
                repository.toggleBookmark(
                    title = tab.title,
                    url = tab.url,
                    domain = tab.domain,
                )
            showToast(
                if (saved) {
                    "Bookmark disimpan."
                } else {
                    "Bookmark dihapus."
                },
            )
        }
    }

    /**
     * Toggles the favorite for active tab.
     */
    public fun toggleFavoriteForActiveTab() {
        val tab = activeTab.value ?: return
        if (tab.isHomepage || tab.url.isBlank()) {
            showToast(TOAST_OPEN_PAGE_FIRST)
            return
        }
        viewModelScope.launch {
            val isNowFavorite =
                repository.toggleFavoriteByUrl(
                    title = tab.title,
                    url = tab.url,
                    domain = tab.domain,
                )
            showToast(
                if (isNowFavorite) {
                    TOAST_ADDED_TO_FAVORITES
                } else {
                    "Dihapus dari Favorit."
                },
            )
        }
    }

    /**
     * Sets the bookmark favorite.
     * @param id the id.
     * @param isFavorite the is favorite.
     */
    public fun setBookmarkFavorite(id: Long, isFavorite: Boolean) {
        viewModelScope.launch {
            repository.setBookmarkFavorite(id, isFavorite)
            showToast(
                if (isFavorite) {
                    TOAST_ADDED_TO_FAVORITES
                } else {
                    "Dihapus dari Favorit."
                },
            )
        }
    }

    /**
     * Updates the manual bookmark.
     */
    public fun saveManualBookmark(
        title: String,
        rawUrl: String,
        isFavorite: Boolean,
    ) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            showToast("Masukkan alamat URL terlebih dahulu.")
            return
        }
        viewModelScope.launch {
            val inserted = repository.saveManualBookmark(title, trimmed, isFavorite)
            showToast(
                when {
                    inserted && isFavorite -> "URL favorit disimpan."
                    inserted -> "Bookmark disimpan."
                    isFavorite -> "Bookmark diperbarui sebagai Favorit."
                    else -> "Bookmark diperbarui."
                },
            )
        }
    }

    /**
     * Deletes the search history item.
     * @param id the id.
     */
    public fun deleteSearchHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteSearchHistoryItem(id)
        }
    }

    /**
     * Deletes the search history.
     */
    public fun clearSearchHistory() {
        viewModelScope.launch {
            repository.clearSearchHistory()
            showToast("Riwayat pencarian dihapus.")
        }
    }

    /**
     * Deletes the bookmark.
     * @param id the id.
     */
    public fun deleteBookmark(id: Long) {
        viewModelScope.launch {
            repository.deleteBookmark(id)
            showToast("Bookmark dihapus.")
        }
    }

    /**
     * Updates the bookmark tags.
     * @param bookmarkId the bookmark id.
     * @param tags the tags.
     */
    public fun updateBookmarkTags(bookmarkId: Long, tags: List<String>) {
        viewModelScope.launch {
            repository.updateBookmarkTags(bookmarkId, tags)
            showToast(
                if (tags.isEmpty()) {
                    "Tag bookmark dihapus."
                } else {
                    "Tag bookmark diperbarui."
                },
            )
        }
    }

    /**
     * Deletes the history.
     */
    public fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    /**
     * Deletes the history item.
     * @param id the id.
     */
    public fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteHistoryItem(id)
        }
    }

    /**
     * Writes the bookmarks snapshot json to a uri, or null on failure.
     * @param context the context for the content resolver.
     * @param uri the destination uri.
     */
    private suspend fun writeBookmarksJson(context: Context, uri: Uri): Int? =
        withContext(Dispatchers.IO) {
            runCatching {
                val (data, count) = repository.exportBookmarksSnapshotJson()
                val stream =
                    checkNotNull(context.contentResolver.openOutputStream(uri)) {
                        "Tidak dapat membuka file tujuan."
                    }
                stream.use { out ->
                    out.write(data.toByteArray(Charsets.UTF_8))
                    out.flush()
                }
                count
            }.getOrNull()
        }

    /**
     * Performs the export bookmarks to uri operation.
     * @param context the context.
     * @param uri the uri.
     */
    public fun exportBookmarksToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val exportedCount =
                withGlobalLoading("Mengekspor bookmark…") {
                    writeBookmarksJson(context, uri)
                }
            when {
                exportedCount == null -> showToast("Gagal mengekspor bookmark.")
                exportedCount == 0 -> showToast("File cadangan dibuat (0 bookmark).")
                else -> showToast("Berhasil mengekspor $exportedCount bookmark ke JSON.")
            }
        }
    }

    /**
     * Reads bookmark json text from a uri, or null when it cannot be read.
     * @param context the context for the content resolver.
     * @param uri the source uri.
     */
    private suspend fun readBookmarksJson(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver
                    .openInputStream(uri)
                    ?.bufferedReader()
                    ?.use { it.readText() }
            }.getOrNull()
        }

    /**
     * Imports bookmark json text, or null when the text is blank.
     * @param raw the bookmark json text.
     */
    private suspend fun importBookmarksJsonText(raw: String?): BookmarkImportResult? {
        if (raw.isNullOrBlank()) {
            return null
        }
        return withContext(Dispatchers.IO) {
            repository.importBookmarksJson(raw)
        }
    }

    /**
     * Shows the toast for a bookmark import result.
     * @param result the import result, may be null.
     */
    private fun showBookmarkImportResult(result: BookmarkImportResult?) {
        when {
            result == null -> {
                showToast("File JSON tidak dapat dibaca.")
            }

            result.invalidFormat -> {
                showToast("Format file JSON bookmark tidak valid.")
            }

            else -> {
                val parts =
                    buildList {
                        add("${result.added} ditambah")
                        if (result.updatedTags > 0) {
                            add("${result.updatedTags} tag diperbarui")
                        }
                        if (result.skippedDuplicates > 0) {
                            add("${result.skippedDuplicates} duplikat dilewati")
                        }
                    }
                showToast("Import selesai: ${parts.joinToString(", ")}.")
            }
        }
    }

    /**
     * Performs the import bookmarks from uri operation.
     * @param context the context.
     * @param uri the uri.
     */
    public fun importBookmarksFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result =
                withGlobalLoading("Mengimpor bookmark…") {
                    importBookmarksJsonText(readBookmarksJson(context, uri))
                }
            showBookmarkImportResult(result)
        }
    }

    // Tools: Find in page, View source, Reader mode

    /**
     * Opens the find in page.
     */
    public fun openFindInPage() {
        _isFindOpen.value = true
        _findQuery.value = ""
        _findMatchCount.value = 0
        _findActiveIndex.value = 0
        collapsePillPanel()
        _navigateEvent.value = NoxRoute.Browser
    }

    /**
     * Updates the find query.
     * @param query the query.
     */
    public fun updateFindQuery(query: String) {
        _findQuery.value = query
        val tabId = _activeTabId.value ?: return
        webViewPool?.findInPage(tabId, query)
    }

    /**
     * Returns the step.
     * @param forward the forward.
     */
    public fun findStep(forward: Boolean) {
        val tabId = _activeTabId.value ?: return
        webViewPool?.findNext(tabId, forward)
    }

    /**
     * Closes the find in page.
     */
    public fun closeFindInPage() {
        _isFindOpen.value = false
        _findQuery.value = ""
        _findMatchCount.value = 0
        _findActiveIndex.value = 0
        _activeTabId.value?.let { webViewPool?.clearFind(it) }
    }

    /**
     * Opens the view source.
     */
    public fun openViewSource() {
        val tab = activeTab.value ?: return
        if (tab.isHomepage) {
            showToast("Sumber tidak tersedia di Homepage.")
            return
        }
        collapsePillPanel()
        _navigateEvent.value = NoxRoute.Browser
        webViewPool?.extractSource(tab.id) { html ->
            _viewSourceHtml.value = html
        }
    }

    /**
     * Closes the view source.
     */
    public fun closeViewSource() {
        _viewSourceHtml.value = null
    }

    /**
     * Performs the copy view source operation.
     * @param context the context.
     */
    public fun copyViewSource(context: Context) {
        val html = _viewSourceHtml.value ?: return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("HTML Source", html))
        showToast("Sumber halaman disalin.")
    }

    /**
     * Opens the reader mode.
     */
    public fun openReaderMode() {
        launchReaderMode(force = false)
    }

    private fun launchReaderMode(force: Boolean) {
        val tab = activeTab.value ?: return
        if (tab.isHomepage) {
            showToast("Reader mode tersedia di halaman artikel.")
            return
        }
        collapsePillPanel()
        _navigateEvent.value = NoxRoute.Browser
        if (!force && settings.value.readerRequireConfirmation) {
            _pendingReaderConfirm.value = true
        } else {
            _pendingReaderConfirm.value = false
            _isLoadingReader.value = true
            webViewPool?.extractReaderContent(tab.id) { content ->
                _isLoadingReader.value = false
                _readerContent.value = content
            }
        }
    }

    /**
     * Performs the confirm reader mode operation.
     */
    public fun confirmReaderMode() {
        launchReaderMode(force = true)
    }

    /**
     * Performs the dismiss reader confirm operation.
     */
    public fun dismissReaderConfirm() {
        _pendingReaderConfirm.value = false
    }

    /**
     * Closes the reader mode.
     */
    public fun closeReaderMode() {
        _readerContent.value = null
        _isLoadingReader.value = false
        _pendingReaderConfirm.value = false
    }

    /**
     * Toggles the reader serif font.
     */
    public fun toggleReaderSerifFont() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(readerUseSerif = !it.readerUseSerif) }
        }
    }

    // Padam + Clear Data

    /**
     * Opens the padam sheet.
     */
    public fun openPadamSheet() {
        pushSheet(NoxSheet.PadamConfirm(tabCount = _tabs.value.size))
    }

    /**
     * Performs the confirm padam operation.
     */
    public fun confirmPadam() {
        _sheetStack.value = emptyList()
        _morphStack.value = emptyList()
        isPillExpanded = false
        webViewPool?.clearWebData(cache = true, formData = true, webStorage = true, cookies = true)
        webViewPool?.destroyAll()
        _tabs.value = emptyList()
        _activeTabId.value = null
        lastClosedTab = null
        _isEditingAddress.value = false
        _isFindOpen.value = false
        _viewSourceHtml.value = null
        _readerContent.value = null
        viewModelScope.launch {
            repository.clearHistory()
            repository.saveTabs(emptyList())
        }
        _navigateEvent.value = NoxRoute.Browser
        showToast("Semua tab ditutup, data dihapus.")
    }

    /**
     * Applies the clear data.
     * @param selection the selection.
     */
    public fun executeClearData(selection: ClearDataSelection) {
        val count = selection.checkedCount()
        webViewPool?.clearWebData(
            cache = selection.cache || selection.appCache,
            formData = selection.formData,
            webStorage = selection.webStorage,
            cookies = selection.cookies,
        )
        if (selection.closedTabs) {
            lastClosedTab = null
        }
        viewModelScope.launch {
            if (selection.history) {
                repository.clearHistory()
            }
            repository.updateSettings { it.copy(clearDataSelection = selection) }
        }
        if (selection.cache || selection.appCache) {
            refreshCacheSize(delayMs = 150L)
        }
        showToast("Data terhapus: $count item.")
    }

    /**
     * Performs the refresh cache size operation.
     * @param delayMs the delay ms.
     */
    public fun refreshCacheSize(delayMs: Long = 0L) {
        viewModelScope.launch(Dispatchers.IO) {
            if (delayMs > 0L) {
                delay(delayMs)
            }
            _cacheSizeMb.value = calculateCacheSizeMb()
        }
    }

    private fun calculateCacheSizeMb(): Double {
        val app = getApplication<Application>()
        val dirs = listOfNotNull(app.cacheDir, app.codeCacheDir, app.externalCacheDir).distinct()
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
                runCatching { child.deleteRecursively() }
            }
        }
    }

    /**
     * Deletes the app cache directories and refreshes the cache size.
     * @param hasActiveWebViews whether WebViews are still active.
     */
    private suspend fun clearCacheDirs(hasActiveWebViews: Boolean) {
        val app = getApplication<Application>()
        deleteDirChildrenSafely(app.cacheDir, skipWebViewFolder = hasActiveWebViews)
        deleteDirChildrenSafely(app.codeCacheDir, skipWebViewFolder = hasActiveWebViews)
        deleteDirChildrenSafely(app.externalCacheDir, skipWebViewFolder = false)
        delay(CACHE_CLEAR_SETTLE_DELAY_MS)
        _cacheSizeMb.value = calculateCacheSizeMb()
    }

    /**
     * Deletes the cache only.
     */
    public fun clearCacheOnly() {
        val previousMb = _cacheSizeMb.value
        val hasActiveWebViews = webViewPool?.hasActiveViews() == true
        webViewPool?.clearWebData(
            cache = true,
            formData = false,
            webStorage = false,
            cookies = false,
        )
        viewModelScope.launch(Dispatchers.IO) {
            clearCacheDirs(hasActiveWebViews)
        }
        val msg =
            if (previousMb >= MIN_CACHE_FREED_MB) {
                String.format(Locale.US, "Cache cleared (%.2f MB freed).", previousMb)
            } else {
                "Cache cleared."
            }
        showToast(msg)
    }

    // Bottom sheet stack management

    /**
     * Performs the push sheet operation.
     * @param sheet the sheet.
     */
    public fun pushSheet(sheet: NoxSheet) {
        if (routeSheetsToMorphStack) {
            pushMorph(MorphSheet.Picker(sheet))
            return
        }
        val top = _sheetStack.value.lastOrNull()
        if (top != null && top::class == sheet::class) {
            return
        }
        _sheetStack.value = _sheetStack.value + sheet
    }

    /**
     * Performs the pop sheet operation.
     */
    public fun popSheet() {
        if (_sheetStack.value.isNotEmpty()) {
            _sheetStack.value = _sheetStack.value.dropLast(1)
            return
        }
        if (_morphStack.value.lastOrNull() is MorphSheet.Picker) {
            popMorph()
        }
    }

    /**
     * Deletes the sheets.
     */
    public fun clearSheets() {
        _sheetStack.value = emptyList()
        if (_morphStack.value.any { it is MorphSheet.Picker }) {
            _morphStack.value = _morphStack.value.dropLastWhile { it is MorphSheet.Picker }
            isPillExpanded = _morphStack.value.isNotEmpty()
        }
    }

    /**
     * Reports whether the toast is already showing with the same content.
     * @param cleanMessage the trimmed toast message.
     * @param canUndo whether the toast offers undo.
     */
    private fun isDuplicateToast(cleanMessage: String, canUndo: Boolean): Boolean {
        val current = _toastState.value
        val isSameMessage = current != null && current.message == cleanMessage && current.canUndo == canUndo
        return isSameMessage
    }

    /**
     * Reports whether the toast was shown too recently.
     * @param cleanMessage the trimmed toast message.
     * @param now the current elapsed realtime.
     */
    private fun isToastDebounced(cleanMessage: String, now: Long): Boolean {
        val lastShownAt = recentToastTimestamps[cleanMessage]
        return lastShownAt != null && (now - lastShownAt) < TOAST_DEBOUNCE_MS
    }

    /**
     * Reports whether the toast must be suppressed as a duplicate or too recent.
     * @param cleanMessage the trimmed toast message.
     * @param canUndo whether the toast offers undo.
     * @param now the current elapsed realtime.
     */
    private fun shouldSuppressToast(
        cleanMessage: String,
        canUndo: Boolean,
        now: Long,
    ): Boolean = isDuplicateToast(cleanMessage, canUndo) || isToastDebounced(cleanMessage, now)

    /**
     * Drops stale entries from the recent toast timestamps.
     * @param now the current elapsed realtime.
     */
    private fun pruneStaleToasts(now: Long) {
        if (recentToastTimestamps.size > MAX_RECENT_TOASTS) {
            recentToastTimestamps.entries.removeAll { (_, ts) -> (now - ts) >= TOAST_DEBOUNCE_MS }
        }
    }

    /**
     * Publishes a toast and schedules its dismissal.
     * @param cleanMessage the trimmed toast message.
     * @param canUndo whether the toast offers undo.
     */
    private fun publishToast(cleanMessage: String, canUndo: Boolean) {
        toastSequence += 1L
        val durationMs =
            if (canUndo) {
                TOAST_DURATION_UNDO_MS
            } else {
                TOAST_DURATION_MS
            }
        _toastState.value =
            NoxToastState(
                id = toastSequence,
                message = cleanMessage,
                canUndo = canUndo,
            )
        toastJob =
            viewModelScope.launch {
                delay(durationMs)
                _toastState.value = null
            }
    }

    /**
     * Shows the toast.
     * @param message the message.
     * @param canUndo the can undo.
     */
    public fun showToast(message: String, canUndo: Boolean = false) {
        val cleanMessage = message.trim()
        if (cleanMessage.isEmpty()) {
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (shouldSuppressToast(cleanMessage, canUndo, now)) {
            return
        }
        pruneStaleToasts(now)
        recentToastTimestamps[cleanMessage] = now
        publishToast(cleanMessage, canUndo)
    }

    /**
     * Performs the dismiss toast operation.
     */
    public fun dismissToast() {
        toastJob?.cancel()
        _toastState.value = null
    }

    // Settings updates

    /**
     * Toggles the night mode.
     */
    public fun toggleNightMode() {
        viewModelScope.launch {
            repository.updateSettings {
                val currentEffectiveDark =
                    if (it.followSystemDarkMode) {
                        systemDarkMode.value
                    } else {
                        it.nightMode
                    }
                it.copy(
                    followSystemDarkMode = false,
                    nightMode = !currentEffectiveDark,
                )
            }
        }
    }

    /**
     * Toggles the follow system dark mode.
     */
    public fun toggleFollowSystemDarkMode() {
        viewModelScope.launch {
            repository.updateSettings {
                val nextFollow = !it.followSystemDarkMode
                it.copy(
                    followSystemDarkMode = nextFollow,
                    nightMode = systemDarkMode.value,
                )
            }
        }
    }

    /**
     * Toggles the dynamic color.
     */
    public fun toggleDynamicColor() {
        viewModelScope.launch {
            repository.toggleDynamicColor()
        }
    }

    /**
     * Toggles the show images.
     */
    public fun toggleShowImages() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(showImages = !it.showImages) }
        }
    }

    /**
     * Toggles the show sniffer button.
     */
    public fun toggleShowSnifferButton() {
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                cfg.copy(advanced = cfg.advanced.copy(showSnifferButton = !cfg.advanced.showSnifferButton))
            }
        }
    }

    /**
     * Toggles the go back without reloading.
     */
    public fun toggleGoBackWithoutReloading() {
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                cfg.copy(
                    siteConfig = cfg.siteConfig.copy(goBackWithoutReloading = !cfg.siteConfig.goBackWithoutReloading),
                )
            }
        }
    }

    /**
     * Performs the cycle ui font scale percent operation.
     */
    public fun cycleUiFontScalePercent() {
        val steps =
            listOf(
                FONT_SCALE_STEP_85,
                FONT_SCALE_STEP_95,
                FONT_SCALE_STEP_100,
                FONT_SCALE_STEP_110,
                FONT_SCALE_STEP_120,
                FONT_SCALE_STEP_130,
            )
        val current = settings.value.uiFontScalePercent
        val idx = steps.indexOf(current)
        val next = steps[(idx + 1) % steps.size]
        viewModelScope.launch {
            repository.updateSettings { it.copy(uiFontScalePercent = next) }
        }
        showToast("Ukuran font: $next%")
    }

    /**
     * Performs the import homepage background from uri operation.
     * @param context the context.
     * @param uri the uri.
     */
    public fun importHomepageBackgroundFromUri(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val savedPath = runCatching { copyHomepageBackground(context, uri) }.getOrNull()
            if (savedPath != null) {
                repository.updateSettings { cfg ->
                    cfg.copy(customization = cfg.customization.copy(backgroundImagePath = savedPath))
                }
                showToast("Background diperbarui")
            } else {
                showToast("Gagal memuat gambar")
            }
        }
    }

    /** Copies the picked image into the app files dir, replacing older homepage backgrounds. */
    private fun copyHomepageBackground(context: Context, uri: Uri): String? {
        val dest = java.io.File(context.filesDir, "home_background_${System.currentTimeMillis()}.jpg")
        context.filesDir
            .listFiles()
            ?.filter { it.name.startsWith("home_background_") && it != dest }
            ?.forEach { it.delete() }
        val copied =
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
        return if (copied == null) {
            null
        } else {
            dest.absolutePath
        }
    }

    /**
     * Deletes the homepage background.
     */
    public fun clearHomepageBackground() {
        val oldPath = settings.value.customization.backgroundImagePath
        viewModelScope.launch(Dispatchers.IO) {
            if (oldPath.isNotBlank()) {
                runCatching { java.io.File(oldPath).delete() }
            }
            repository.updateSettings { cfg ->
                cfg.copy(customization = cfg.customization.copy(backgroundImagePath = ""))
            }
            showToast("Background dihapus")
        }
    }

    /**
     * Toggles the desktop site global.
     */
    public fun toggleDesktopSiteGlobal() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(desktopSiteGlobal = !it.desktopSiteGlobal) }
        }
    }

    /**
     * Toggles the search suggestions.
     */
    public fun toggleSearchSuggestions() {
        val turningOff = settings.value.searchSuggestionsEnabled
        if (turningOff) {
            remoteSuggestions.value = emptyList()
            _isLoadingSuggestions.value = false
            SearchSuggestionService.clearCache()
        }
        viewModelScope.launch {
            repository.updateSettings { it.copy(searchSuggestionsEnabled = !it.searchSuggestionsEnabled) }
        }
    }

    /**
     * Performs the select user agent operation.
     * @param name the name.
     */
    public fun selectUserAgent(name: String) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(userAgentName = name) }
        }
        popSheet()
    }

    /**
     * Shortens a custom user agent label to the maximum length.
     * @param trimmed the trimmed user agent text.
     */
    private fun userAgentLabel(trimmed: String): String =
        if (trimmed.length > MAX_USER_AGENT_LABEL_LENGTH) {
            trimmed.take(MAX_USER_AGENT_LABEL_LENGTH) + "…"
        } else {
            trimmed
        }

    /**
     * Inserts the custom user agent.
     * @param nameAndUa the name and ua.
     */
    public fun addCustomUserAgent(nameAndUa: String) {
        val trimmed = nameAndUa.trim()
        if (trimmed.isEmpty()) {
            showToast("Isi dulu user-agent kustom.")
            return
        }
        val label = userAgentLabel(trimmed)
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                val list =
                    cfg.customUserAgents.filterNot { it.name == label } +
                        UserAgentPreset(label, trimmed, isCustom = true)
                cfg.copy(customUserAgents = list, userAgentName = label)
            }
        }
        popSheet() // close custom input
        popSheet() // close picker
    }

    /**
     * Performs the select search engine operation.
     * @param name the name.
     */
    public fun selectSearchEngine(name: String) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(searchEngineName = name) }
        }
        popSheet()
    }

    /**
     * Inserts the custom search engine.
     */
    public fun addCustomSearchEngine(
        name: String,
        urlTemplate: String,
        shortcut: String,
    ) {
        val cleanName = name.trim()
        val cleanUrl = urlTemplate.trim()
        if (cleanName.isEmpty()) {
            showToast("Isi dulu nama mesin.")
            return
        }
        val template = cleanUrl.ifEmpty { "https://www.ecosia.org/search?q=%s" }
        val key = shortcut.trim().lowercase().take(SHORTCUT_KEY_LENGTH)
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                val list =
                    cfg.customSearchEngines.filterNot { it.name == cleanName } +
                        SearchEngine(cleanName, key, template, isCustom = true)
                cfg.copy(customSearchEngines = list, searchEngineName = cleanName)
            }
        }
        popSheet()
        popSheet()
    }

    /**
     * Performs the select homepage mode operation.
     * @param label the label.
     */
    public fun selectHomepageMode(label: String) {
        val mode = HomepageMode.entries.firstOrNull { it.label == label } ?: HomepageMode.DEFAULT
        viewModelScope.launch {
            repository.updateSettings { it.copy(homepageMode = mode) }
        }
        popSheet()
        if (mode == HomepageMode.WEBPAGE) {
            pushSheet(NoxSheet.CustomHomepageUrlInput(settings.value.customHomepageUrl))
        }
    }

    /**
     * Updates the custom homepage url.
     * @param url the url.
     */
    public fun saveCustomHomepageUrl(url: String) {
        val trimmed = url.trim()
        if (trimmed.isNotEmpty()) {
            val normalized =
                if (trimmed.startsWith("http")) {
                    trimmed
                } else {
                    "https://$trimmed"
                }
            viewModelScope.launch {
                repository.updateSettings { it.copy(customHomepageUrl = normalized) }
            }
        }
        popSheet()
    }

    /**
     * Performs the select download manager operation.
     * @param choice the choice.
     */
    public fun selectDownloadManager(choice: String) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(downloadManager = choice) }
        }
        popSheet()
    }

    /**
     * Performs the select download location operation.
     * @param choice the choice.
     */
    public fun selectDownloadLocation(choice: String) {
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(
                    downloadLocation = choice,
                    downloadLocationTreeUri =
                        if (choice == "Default location") {
                            ""
                        } else {
                            it.downloadLocationTreeUri
                        },
                )
            }
        }
        popSheet()
    }

    /**
     * Performs the select custom download folder operation.
     * @param uri the uri.
     */
    public fun selectCustomDownloadFolder(uri: Uri) {
        val seg = uri.lastPathSegment.orEmpty()
        val folderLabel = seg.substringAfter(':', seg).ifBlank { "Custom folder" }
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(
                    downloadLocation = folderLabel,
                    downloadLocationTreeUri = uri.toString(),
                )
            }
        }
        popSheet()
        showToast("Lokasi unduhan: $folderLabel")
    }

    /**
     * Performs the select video player operation.
     * @param choice the choice.
     */
    public fun selectVideoPlayer(choice: String) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(externalVideoPlayer = choice) }
        }
        popSheet()
    }

    /**
     * Performs the select text size percent operation.
     * @param percent the percent.
     */
    public fun selectTextSizePercent(percent: Int) {
        val clamped = percent.coerceIn(MIN_TEXT_SIZE_PERCENT, MAX_TEXT_SIZE_PERCENT)
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(siteConfig = it.siteConfig.copy(textSizePercent = clamped))
            }
        }
        popSheet()
    }

    /**
     * Performs the select orientation operation.
     * @param choice the choice.
     */
    public fun selectOrientation(choice: String) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(orientation = choice) }
        }
        popSheet()
    }

    /**
     * Performs the select language operation.
     * @param choice the choice.
     */
    public fun selectLanguage(choice: String) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(language = choice) }
        }
        popSheet()
    }

    /**
     * Performs the select font operation.
     * @param choice the choice.
     */
    public fun selectFont(choice: String) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(fontChoice = choice) }
        }
        popSheet()
    }

    /**
     * Opens the downloaded file.
     * @param context the context.
     * @param dl the dl.
     */
    public fun openDownloadedFile(context: Context, dl: DownloadEntity) {
        if (dl.systemDownloadId < 0) {
            showToast("File ${dl.fileName} belum tersedia di penyimpanan.")
            return
        }
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val uri = runCatching { dm.getUriForDownloadedFile(dl.systemDownloadId) }.getOrNull()
        if (uri == null) {
            showToast("File ${dl.fileName} tidak ditemukan atau belum selesai.")
            return
        }
        val opened =
            runCatching {
                val intent =
                    Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, dl.mimeType.ifBlank { "*/*" })
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                context.startActivity(intent)
            }.isSuccess
        if (!opened) {
            showToast("Tidak ada aplikasi untuk membuka ${dl.fileName}.")
        }
    }

    /**
     * Updates the site config.
     * @param transform the transform.
     */
    public fun updateSiteConfig(transform: (SiteConfig) -> SiteConfig) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(siteConfig = transform(it.siteConfig)) }
        }
    }

    /**
     * Updates the settings.
     * @param transform the transform.
     */
    public fun updateSettings(transform: (NoxSettings) -> NoxSettings) {
        viewModelScope.launch {
            repository.updateSettings(transform)
        }
    }

    /**
     * Updates the customization.
     * @param transform the transform.
     */
    public fun updateCustomization(transform: (CustomizationSettings) -> CustomizationSettings) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(customization = transform(it.customization)) }
        }
    }

    /**
     * Toggles the menu item in menu.
     * @param item the item.
     */
    public fun toggleMenuItemInMenu(item: String) {
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                val list = cfg.activeMenuItems.toMutableList()
                if (list.contains(item)) {
                    if (list.size > 1) {
                        list.remove(item)
                    }
                } else {
                    list.add(item)
                }
                cfg.copy(activeMenuItems = list)
            }
        }
    }

    /**
     * Moves a menu item one step up or down in the settings.
     * @param cfg the current settings.
     * @param item the menu item to move.
     * @param up whether to move it up.
     */
    private fun moveMenuItemInList(
        cfg: NoxSettings,
        item: String,
        up: Boolean,
    ): NoxSettings {
        val list = cfg.activeMenuItems.toMutableList()
        val idx = list.indexOf(item)
        if (idx < 0) {
            return cfg
        }
        val swapIdx =
            if (up) {
                idx - 1
            } else {
                idx + 1
            }
        if (swapIdx in list.indices) {
            val tmp = list[swapIdx]
            list[swapIdx] = list[idx]
            list[idx] = tmp
        }
        return cfg.copy(activeMenuItems = list)
    }

    /**
     * Performs the move menu item operation.
     * @param item the item.
     * @param up the up.
     */
    public fun moveMenuItem(item: String, up: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { cfg -> moveMenuItemInList(cfg, item, up) }
        }
    }

    /**
     * Performs the reorder menu items operation.
     * @param newOrder the new order.
     */
    public fun reorderMenuItems(newOrder: List<String>) {
        if (newOrder.isEmpty()) {
            return
        }
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                val sanitized = newOrder.distinct().filter { cfg.activeMenuItems.contains(it) }
                val remaining = cfg.activeMenuItems.filterNot { sanitized.contains(it) }
                val merged = sanitized + remaining
                if (cfg.activeMenuItems == merged) {
                    cfg
                } else {
                    cfg.copy(activeMenuItems = merged)
                }
            }
        }
    }

    /**
     * Resets the menu items.
     */
    public fun resetMenuItems() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(activeMenuItems = DEFAULT_MVP_MENU_ITEMS) }
        }
    }

    /**
     * Toggles the context menu item.
     * @param id the id.
     */
    public fun toggleContextMenuItem(id: String) {
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                cfg.copy(
                    contextMenuItems =
                        cfg.contextMenuItems.map {
                            if (it.id == id) {
                                it.copy(enabled = !it.enabled)
                            } else {
                                it
                            }
                        },
                )
            }
        }
    }

    /**
     * Resets the context menu items.
     */
    public fun resetContextMenuItems() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(contextMenuItems = DEFAULT_CONTEXT_MENU_ITEMS) }
        }
    }

    /**
     * Applies the proxy settings.
     */
    public fun applyProxySettings(
        enabled: Boolean,
        host: String,
        port: Int,
    ) {
        val trimmedHost = host.trim()
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(proxyEnabled = enabled, proxyHost = trimmedHost, proxyPort = port)
            }
        }
        webViewPool?.applyNetworkSettings(
            settings.value.copy(proxyEnabled = enabled, proxyHost = trimmedHost, proxyPort = port),
        )
        showToast(
            if (enabled) {
                "Proxy diaktifkan ($trimmedHost:$port)."
            } else {
                "Proxy dimatikan."
            },
        )
    }

    /**
     * Builds the toast message for applied DNS settings.
     * @param provider the DNS provider mode.
     * @param updated the updated settings.
     */
    private fun dnsSettingsMessage(provider: DnsProviderMode, updated: NoxSettings): String =
        when {
            provider == DnsProviderMode.SYSTEM -> {
                "Menggunakan DNS sistem."
            }

            updated.proxyEnabled && updated.proxyHost.isNotBlank() -> {
                "DNS ${provider.displayName} disimpan (In-app proxy masih aktif)."
            }

            else -> {
                "Private DNS (${provider.displayName}) aktif."
            }
        }

    /**
     * Applies the dns settings.
     * @param provider the provider.
     * @param customUrl the custom url.
     */
    public fun applyDnsSettings(provider: DnsProviderMode, customUrl: String) {
        val cleanUrl = customUrl.trim()
        if (provider == DnsProviderMode.CUSTOM && !cleanUrl.startsWith(HTTPS_SCHEME_PREFIX, ignoreCase = true)) {
            showToast("URL DoH kustom harus diawali https://")
            return
        }
        diagnosticsDohResolver.clearCache()
        val updated = settings.value.copy(dnsProvider = provider, customDohUrl = cleanUrl)
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(dnsProvider = provider, customDohUrl = cleanUrl)
            }
        }
        webViewPool?.applyNetworkSettings(updated)
        showToast(dnsSettingsMessage(provider, updated))
    }

    /**
     * Builds the DNS test state for a successful lookup.
     * @param res the DNS lookup result.
     * @param domain the tested domain.
     * @param provider the DNS provider mode.
     */
    private fun dnsSuccessState(
        res: DnsDiagnosticsResult,
        domain: String,
        provider: DnsProviderMode,
    ): DnsTestState =
        DnsTestState(
            isLoading = false,
            domain = domain,
            addresses = res.addresses,
            latencyMs = res.latencyMs,
            endpointLabel = provider.displayName,
        )

    /**
     * Builds the DNS test state for a failed lookup.
     * @param err the lookup error.
     * @param domain the tested domain.
     * @param provider the DNS provider mode.
     */
    private fun dnsFailureState(
        err: Throwable,
        domain: String,
        provider: DnsProviderMode,
    ): DnsTestState =
        DnsTestState(
            isLoading = false,
            domain = domain,
            endpointLabel = provider.displayName,
            error = err.message ?: "Gagal melakukan resolusi DNS.",
        )

    private fun applyDnsTestResult(
        result: Result<DnsDiagnosticsResult>,
        domain: String,
        provider: DnsProviderMode,
    ) {
        result
            .onSuccess { res ->
                _dnsTestState.value = dnsSuccessState(res, domain, provider)
            }.onFailure { err ->
                _dnsTestState.value = dnsFailureState(err, domain, provider)
            }
    }

    /**
     * Runs a DNS test for a domain and reports its result.
     * @param domain the domain to test.
     * @param provider the DNS provider mode.
     * @param endpoint the DoH endpoint.
     */
    private fun runDnsTest(
        domain: String,
        provider: DnsProviderMode,
        endpoint: String,
    ) {
        _dnsTestState.value =
            DnsTestState(
                isLoading = true,
                domain = domain,
                endpointLabel = provider.displayName,
            )
        viewModelScope.launch {
            val result =
                withContext(Dispatchers.IO) {
                    runCatching {
                        diagnosticsDohResolver.lookupForDiagnostics(domain, endpoint)
                    }
                }
            applyDnsTestResult(result, domain, provider)
        }
    }

    /**
     * Normalizes a domain input for a DNS test.
     * @param domainInput the raw domain input.
     */
    private fun normalizedDnsDomain(domainInput: String): String =
        domainInput
            .trim()
            .removePrefix(HTTPS_SCHEME_PREFIX)
            .removePrefix(HTTP_SCHEME_PREFIX)
            .substringBefore("/")

    /**
     * Performs the test dns resolution operation.
     */
    public fun testDnsResolution(
        domainInput: String,
        provider: DnsProviderMode,
        customUrl: String,
    ) {
        val domain = normalizedDnsDomain(domainInput)
        if (domain.isEmpty()) {
            _dnsTestState.value = DnsTestState(error = "Masukkan nama domain untuk diuji.")
            return
        }
        val endpoint = provider.resolveEndpoint(customUrl)
        if (provider == DnsProviderMode.CUSTOM && !endpoint.startsWith(HTTPS_SCHEME_PREFIX, ignoreCase = true)) {
            _dnsTestState.value =
                DnsTestState(
                    domain = domain,
                    error = "URL DoH kustom harus diawali https://",
                )
            return
        }
        runDnsTest(domain, provider, endpoint)
    }

    /**
     * Sets the reader theme.
     * @param theme the theme.
     */
    public fun setReaderTheme(theme: ReaderTheme) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(readerTheme = theme) }
        }
    }

    /**
     * Sets the reader text size.
     * @param sizeSp the size sp.
     */
    public fun setReaderTextSize(sizeSp: Int) {
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(readerTextSizeSp = sizeSp.coerceIn(MIN_READER_TEXT_SIZE_SP, MAX_READER_TEXT_SIZE_SP))
            }
        }
    }

    // WebViewCallbacks

    /**
     * Resets the blocked count when a tab starts loading an http page.
     * @param tabId the tab id.
     * @param url the url being loaded.
     */
    private fun resetBlockedCountForTab(tabId: Long, url: String) {
        if (!url.startsWith(HTTP_SCHEME_PREFIX, ignoreCase = true) &&
            !url.startsWith(HTTPS_SCHEME_PREFIX, ignoreCase = true)
        ) {
            return
        }
        synchronized(networkLock) {
            if (tabBlockedCounts.value[tabId] != 0) {
                tabBlockedCounts.value = tabBlockedCounts.value.toMutableMap().apply { put(tabId, 0) }
            }
        }
    }

    /**
     * Marks a tab as loading the given page.
     * @param tabId the tab id.
     * @param url the url being loaded.
     * @param dom the url domain.
     */
    private fun markTabPageStarted(
        tabId: Long,
        url: String,
        dom: String,
    ) {
        _tabs.value =
            _tabs.value.map { tab ->
                if (tab.id == tabId) {
                    tab.copy(
                        url = url,
                        domain = dom,
                        isHomepage = false,
                        isLoading = true,
                        progress = 15,
                        errorMessage = null,
                    )
                } else {
                    tab
                }
            }
    }

    /**
     * Loads the favicon for a tab from memory or disk cache.
     * @param tabId the tab id.
     * @param dom the page domain.
     */
    private fun loadTabFavicon(tabId: Long, dom: String) {
        if (dom.isBlank()) {
            return
        }
        FaviconCache.getMemory(dom)?.let { cached ->
            _tabFavicons.value = _tabFavicons.value + (tabId to cached)
        } ?: run {
            val app = getApplication<Application>()
            viewModelScope.launch(Dispatchers.IO) {
                FaviconCache.loadOrNull(app, dom)?.let { diskBmp ->
                    _tabFavicons.value = _tabFavicons.value + (tabId to diskBmp)
                }
            }
        }
    }

    override fun onPageStarted(tabId: Long, url: String) {
        resetBlockedCountForTab(tabId, url)
        val dom = UrlHelper.extractDomain(url)
        markTabPageStarted(tabId, url, dom)
        loadTabFavicon(tabId, dom)
    }

    /**
     * Applies a transform to one tab in the tab list.
     * @param tabId the tab id.
     * @param transform the tab transform.
     */
    private fun updateTab(tabId: Long, transform: (BrowserTab) -> BrowserTab) {
        _tabs.value =
            _tabs.value.map { tab ->
                if (tab.id == tabId) {
                    transform(tab)
                } else {
                    tab
                }
            }
    }

    /**
     * Parameters for recording a finished page load in history.
     * @param tabIsIncognito whether the tab is incognito.
     * @param url the finished url.
     * @param title the page title.
     * @param dom the url domain.
     */
    private data class PageFinishedHistorySpec(
        val tabIsIncognito: Boolean,
        val url: String,
        val title: String,
        val dom: String,
    )

    /**
     * Records a finished page load in history when it is a new entry.
     * @param spec the finished page parameters.
     */
    private fun recordPageFinishedHistory(spec: PageFinishedHistorySpec) {
        val titleDiffers = spec.title.isNotBlank() && spec.title != spec.dom && spec.title != spec.url
        val isNewHistoryEntry =
            !spec.tabIsIncognito &&
                spec.url.isNotBlank() &&
                (spec.url != lastRecordedHistoryUrl || titleDiffers)
        if (!isNewHistoryEntry) {
            return
        }
        lastRecordedHistoryUrl = spec.url
        viewModelScope.launch {
            repository.recordHistory(title = spec.title, url = spec.url, domain = spec.dom)
        }
    }

    override fun onPageFinished(
        tabId: Long,
        url: String,
        title: String,
        canGoBack: Boolean,
        canGoForward: Boolean,
    ) {
        val dom = UrlHelper.extractDomain(url)
        val tabIsIncognito = _tabs.value.firstOrNull { it.id == tabId }?.isIncognito == true
        updateTab(tabId) { tab ->
            tab.copy(
                url = url,
                domain = dom,
                title = title,
                isHomepage = false,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                isLoading = false,
                progress = 100,
            )
        }
        persistTabs()
        recordPageFinishedHistory(PageFinishedHistorySpec(tabIsIncognito, url, title, dom))
        refreshCacheSize()
    }

    override fun onProgressChanged(tabId: Long, progress: Int) {
        _tabs.value =
            _tabs.value.map { tab ->
                if (tab.id == tabId) {
                    tab.copy(progress = progress, isLoading = progress < PROGRESS_COMPLETE)
                } else {
                    tab
                }
            }
    }

    override fun onFaviconReceived(
        tabId: Long,
        domain: String,
        icon: Bitmap,
    ) {
        if (icon.isRecycled || domain.isBlank()) {
            return
        }
        val scaled = FaviconCache.scaleForFavicon(icon)
        _tabFavicons.value = _tabFavicons.value + (tabId to scaled)
        val isIncognito = _tabs.value.firstOrNull { it.id == tabId }?.isIncognito == true
        if (!isIncognito) {
            val app = getApplication<Application>()
            viewModelScope.launch(Dispatchers.IO) {
                FaviconCache.put(app, domain, scaled, persistToDisk = true)
            }
        }
    }

    override fun onTitleChanged(tabId: Long, title: String) {
        _tabs.value =
            _tabs.value.map { tab ->
                if (tab.id == tabId) {
                    tab.copy(title = title)
                } else {
                    tab
                }
            }
    }

    override fun onPageError(tabId: Long, description: String) {
        _tabs.value =
            _tabs.value.map { tab ->
                if (tab.id == tabId) {
                    tab.copy(isLoading = false, progress = 100, errorMessage = description)
                } else {
                    tab
                }
            }
    }

    /**
     * A download request shared by the custom folder and system download paths.
     */
    private data class DownloadRequest(
        val url: String,
        val userAgent: String,
        val mimeType: String,
        val fileName: String,
    )

    /**
     * Opens an HTTP connection for a custom-folder download.
     * @param url the url to download.
     * @param userAgent the user agent header value.
     */
    private fun openDownloadConnection(url: String, userAgent: String): java.net.HttpURLConnection =
        (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = DOWNLOAD_CONNECT_TIMEOUT_MS
            readTimeout = DOWNLOAD_READ_TIMEOUT_MS
            if (userAgent.isNotBlank()) {
                setRequestProperty(HTTP_HEADER_USER_AGENT, userAgent)
            }
            val cookie = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
            if (!cookie.isNullOrBlank()) {
                setRequestProperty("Cookie", cookie)
            }
        }

    /**
     * Copies a download stream into an output stream.
     * @param input the download input stream.
     * @param output the destination output stream.
     */
    private fun copyDownloadStream(input: java.io.InputStream, output: java.io.OutputStream): Long {
        val buf = ByteArray(DOWNLOAD_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val read = input.read(buf)
            if (read <= 0) {
                break
            }
            output.write(buf, 0, read)
            total += read
        }
        return total
    }

    private fun copyDownloadToDocument(conn: java.net.HttpURLConnection, destUri: Uri): Long {
        val code = conn.responseCode
        if (code !in HTTP_SUCCESS_MIN..HTTP_SUCCESS_MAX) {
            error("HTTP $code")
        }
        var total = 0L
        conn.inputStream.use { input ->
            getApplication<Application>().contentResolver.openOutputStream(destUri)?.use { output ->
                total = copyDownloadStream(input, output)
                output.flush()
            } ?: error("Could not open output stream")
        }
        return total
    }

    /**
     * Creates a document for a download inside the chosen SAF folder.
     * @param treeUriStr the chosen folder tree uri.
     * @param mimeType the mime type of the download.
     * @param fileName the destination file name.
     */
    private fun createTreeDocument(
        treeUriStr: String,
        mimeType: String,
        fileName: String,
    ): Uri {
        val treeUri = Uri.parse(treeUriStr)
        val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
        return DocumentsContract.createDocument(
            getApplication<Application>().contentResolver,
            parentDocUri,
            mimeType,
            fileName,
        ) ?: error("Could not create document in chosen folder")
    }

    private suspend fun downloadToTreeDocument(request: DownloadRequest, treeUriStr: String): Long? =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolvedMime = request.mimeType.ifBlank { "application/octet-stream" }
                val destUri = createTreeDocument(treeUriStr, resolvedMime, request.fileName)
                val conn = openDownloadConnection(request.url, request.userAgent)
                try {
                    copyDownloadToDocument(conn, destUri)
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        }

    /**
     * Downloads a file into the user-chosen folder and records its status.
     * @param request the download request.
     * @param treeUriStr the chosen folder tree uri.
     */
    private fun downloadToCustomFolder(request: DownloadRequest, treeUriStr: String) {
        viewModelScope.launch {
            val rowId = repository.recordDownload(request.fileName, request.url, request.mimeType, -1L)
            showToast("Mengunduh ${request.fileName}")
            val bytesWritten = downloadToTreeDocument(request, treeUriStr)
            if (bytesWritten != null) {
                repository.updateDownloadStatus(rowId, "Selesai", bytesWritten)
                showToast("Selesai: ${request.fileName}")
            } else {
                repository.updateDownloadStatus(rowId, TOAST_PREFIX_FAILED, 0L)
                showToast("Gagal menyimpan ${request.fileName} ke folder pilihan")
            }
        }
    }

    /**
     * Reads the status and total bytes of a system download from its cursor.
     * @param cursor the download query cursor positioned at the row.
     */
    private fun readDownloadStatus(cursor: android.database.Cursor): Pair<Int, Long> {
        val statusCol = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
        val totalCol = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
        val status =
            if (statusCol >= 0) {
                cursor.getInt(statusCol)
            } else {
                DownloadManager.STATUS_RUNNING
            }
        val totalBytes =
            if (totalCol >= 0) {
                cursor.getLong(totalCol).coerceAtLeast(0L)
            } else {
                0L
            }
        return status to totalBytes
    }

    private suspend fun queryDownloadStatus(
        dm: DownloadManager,
        query: DownloadManager.Query,
        rowId: Long,
    ): Boolean {
        var done = false
        dm.query(query)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val (status, totalBytes) = readDownloadStatus(cursor)
                done = updateDownloadStatusFromCursor(status, totalBytes, rowId)
            } else {
                done = true
            }
        } ?: return true
        return done
    }

    /**
     * Resolves the recorded status label for a download status, or null to skip.
     * @param status the DownloadManager status.
     * @param totalBytes the total bytes reported so far.
     */
    private fun downloadStatusLabel(status: Int, totalBytes: Long): String? =
        when (status) {
            DownloadManager.STATUS_SUCCESSFUL -> {
                "Selesai"
            }

            DownloadManager.STATUS_FAILED -> {
                TOAST_PREFIX_FAILED
            }

            DownloadManager.STATUS_PAUSED -> {
                "Dijeda"
            }

            else -> {
                if (totalBytes > 0L) {
                    "Mengunduh"
                } else {
                    null
                }
            }
        }

    private suspend fun updateDownloadStatusFromCursor(
        status: Int,
        totalBytes: Long,
        rowId: Long,
    ): Boolean {
        val done = status == DownloadManager.STATUS_SUCCESSFUL || status == DownloadManager.STATUS_FAILED
        val label = downloadStatusLabel(status, totalBytes)
        if (label == null) {
            return false
        }
        repository.updateDownloadStatus(rowId, label, totalBytes)
        return done
    }

    /**
     * Enqueues a download with the system DownloadManager.
     * @param dm the download manager.
     * @param request the download request.
     */
    private fun enqueueSystemDownload(dm: DownloadManager, request: DownloadRequest): Long =
        runCatching {
            val req =
                DownloadManager.Request(Uri.parse(request.url)).apply {
                    setTitle(request.fileName)
                    setDescription("Nox Download")
                    setMimeType(request.mimeType)
                    if (request.userAgent.isNotBlank()) {
                        addRequestHeader(HTTP_HEADER_USER_AGENT, request.userAgent)
                    }
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, request.fileName)
                }
            dm.enqueue(req)
        }.getOrDefault(-1L)

    /**
     * Records a system download and polls its status until it finishes.
     * @param dm the download manager.
     * @param sysId the system download id.
     * @param request the download request.
     */
    private fun pollSystemDownload(
        dm: DownloadManager,
        sysId: Long,
        request: DownloadRequest,
    ) {
        viewModelScope.launch {
            val rowId = repository.recordDownload(request.fileName, request.url, request.mimeType, sysId)
            if (sysId >= 0) {
                showToast("Mengunduh ${request.fileName}")
                withContext(Dispatchers.IO) {
                    pollDownloadUntilDone(dm, sysId, rowId)
                }
            } else {
                repository.updateDownloadStatus(rowId, TOAST_PREFIX_FAILED, 0L)
                showToast("Gagal memulai unduhan ${request.fileName}")
            }
        }
    }

    /** Polls the system download status until it finishes or attempts run out. */
    private suspend fun pollDownloadUntilDone(
        dm: DownloadManager,
        sysId: Long,
        rowId: Long,
    ) {
        val query = DownloadManager.Query().setFilterById(sysId)
        var attempts = 0
        while (attempts < MAX_DOWNLOAD_STATUS_ATTEMPTS) {
            attempts++
            delay(DOWNLOAD_STATUS_POLL_DELAY_MS)
            if (queryDownloadStatus(dm, query, rowId)) {
                break
            }
        }
    }

    override fun onDownloadRequested(
        url: String,
        userAgent: String,
        contentDisposition: String,
        mimeType: String,
    ) {
        val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
        val request = DownloadRequest(url, userAgent, mimeType, fileName)
        val customTreeUriStr = settings.value.downloadLocationTreeUri
        if (customTreeUriStr.isNotBlank()) {
            downloadToCustomFolder(request, customTreeUriStr)
            return
        }
        val app = getApplication<Application>()
        val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val sysId = enqueueSystemDownload(dm, request)
        pollSystemDownload(dm, sysId, request)
    }

    override fun onFindResult(
        tabId: Long,
        activeIndex: Int,
        totalMatches: Int,
    ) {
        if (tabId == _activeTabId.value) {
            _findActiveIndex.value = activeIndex
            _findMatchCount.value = totalMatches
        }
    }

    override fun onScrollDirectionChanged(scrollingDown: Boolean) {
        val shouldAutoHide =
            settings.value.autoHideToolbars &&
                !_isEditingAddress.value &&
                !_isFindOpen.value &&
                !isPillExpanded &&
                !_isGameMode.value
        if (shouldAutoHide) {
            _toolbarsHidden.value = scrollingDown
        } else if (!settings.value.autoHideToolbars) {
            _toolbarsHidden.value = false
        }
    }

    /**
     * Buffers a network log entry and tracks blocked requests.
     * @param entry the network log entry.
     */
    private fun bufferNetworkEntry(entry: NetworkLogEntry) {
        synchronized(networkLock) {
            networkLogBuffer.addFirst(entry)
            if (networkLogBuffer.size > NETWORK_LOG_BUFFER_CAPACITY) {
                networkLogBuffer.removeLast()
            }
            networkDirty = true
            if (entry.blocked) {
                pendingBlockedDelta += 1L
                pendingTabBlockedDelta[entry.tabId] = (pendingTabBlockedDelta[entry.tabId] ?: 0) + 1
            }
        }
    }

    override fun onNetworkRequest(
        tabId: Long,
        method: String,
        url: String,
        resourceType: String,
        blocked: Boolean,
    ) {
        val dom = UrlHelper.extractDomain(url)
        val entry =
            NetworkLogEntry(
                id = logSeq.getAndIncrement(),
                tabId = tabId,
                method = method,
                url = url,
                domain = dom,
                resourceType = resourceType,
                blocked = blocked,
            )
        bufferNetworkEntry(entry)
        scheduleNetworkFlush()
    }

    /**
     * Buffers a sniffed resource and trims the buffer to its capacity.
     * @param item the sniffed resource.
     */
    private fun bufferSniffedResource(item: SniffedResource) {
        sniffedBuffer.addFirst(item)
        if (sniffedBuffer.size > SNIFFED_BUFFER_CAPACITY) {
            sniffedBuffer.removeLast()
        }
        sniffedDirty = true
    }

    override fun onResourceSniffed(
        tabId: Long,
        url: String,
        title: String,
        category: SniffedCategory,
        mimeHint: String,
    ) {
        synchronized(networkLock) {
            if (sniffedBuffer.any { it.url == url && it.tabId == tabId }) {
                return
            }
            val item =
                SniffedResource(
                    id = "${tabId}_${url.hashCode()}",
                    tabId = tabId,
                    url = url,
                    title = title.ifBlank { category.label },
                    category = category,
                    mimeHint = mimeHint,
                )
            bufferSniffedResource(item)
        }
        scheduleNetworkFlush()
    }

    override fun onAdElementMarked(domain: String, cssSelector: String) {
        val cleanDom = domain.lowercase().removePrefix("www.")
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                val map = cfg.customCosmeticAdSelectors.toMutableMap()
                val list = (map[cleanDom].orEmpty() + cssSelector).distinct()
                map[cleanDom] = list
                cfg.copy(adBlockingEnabled = true, customCosmeticAdSelectors = map)
            }
        }
        showToast("Elemen iklan disembunyikan ($cssSelector).")
    }

    override fun onPasswordFormSubmitted(
        domain: String,
        url: String,
        username: String,
        password: String,
    ) {
        val cfg = settings.value
        val shouldIgnorePassword =
            activeTab.value?.isIncognito == true ||
                !cfg.offerToSavePasswords ||
                domain.lowercase() in cfg.neverSavePasswordDomains.map { it.lowercase() }
        if (shouldIgnorePassword) {
            return
        }
        _pendingPasswordSave.value = PendingPasswordSave(domain, url, username, password)
    }

    override fun onWebLongPress(tabId: Long, target: WebContextMenuTarget) {
        if (tabId == _activeTabId.value) {
            _contextMenuTarget.value = target
        }
    }

    override fun onShowFileChooser(
        filePathCallback: ValueCallback<Array<Uri>>,
        fileChooserParams: WebChromeClient.FileChooserParams?,
    ): Boolean {
        runCatching { pendingFilePathCallback?.onReceiveValue(null) }
        pendingFilePathCallback = filePathCallback
        _pendingFileChooser.value =
            PendingFileChooserRequest(
                id = System.nanoTime(),
                params = fileChooserParams,
            )
        return true
    }

    /**
     * Performs the complete file chooser operation.
     * @param uris the uris.
     */
    public fun completeFileChooser(uris: Array<Uri>?) {
        val cb = pendingFilePathCallback
        pendingFilePathCallback = null
        _pendingFileChooser.value = null
        runCatching { cb?.onReceiveValue(uris) }
    }

    override fun onShowCustomView(
        tabId: Long,
        view: View,
        callback: WebChromeClient.CustomViewCallback,
    ) {
        val prev = _customVideoView.value
        if (prev != null && prev.view !== view) {
            runCatching { prev.callback.onCustomViewHidden() }
        }
        _customVideoView.value = CustomVideoViewState(tabId = tabId, view = view, callback = callback)
    }

    override fun onHideCustomView(tabId: Long) {
        if (_customVideoView.value?.tabId == tabId) {
            _customVideoView.value = null
        }
    }

    /**
     * Performs the exit custom video full screen operation.
     */
    public fun exitCustomVideoFullScreen() {
        val current = _customVideoView.value ?: return
        _customVideoView.value = null
        runCatching { current.callback.onCustomViewHidden() }
    }

    /**
     * Defers a popup request until the user approves it.
     * @param sourceTabId the source tab id.
     * @param isIncognito whether the popup tab is incognito.
     * @param url the popup url.
     */
    private fun deferPopupRequest(
        sourceTabId: Long,
        isIncognito: Boolean,
        url: String,
    ) {
        _pendingPopupRequest.value =
            PendingPopupRequest(
                sourceTabId = sourceTabId,
                isIncognito = isIncognito,
                url = url,
            )
    }

    override fun onCreateWindowRequested(
        sourceTabId: Long,
        isIncognito: Boolean,
        url: String,
        isUserGesture: Boolean,
        popupsMode: String,
    ) {
        if (popupsMode == "Blocked") {
            showToast("Pop-up diblokir oleh pengaturan situs.")
            return
        }
        val clean = url.trim()
        if (clean.isBlank()) {
            return
        }
        if (popupsMode == "Allowed" || isUserGesture) {
            openUrlInNewTab(clean, isIncognito = isIncognito)
        } else {
            deferPopupRequest(sourceTabId, isIncognito, clean)
        }
    }

    /**
     * Performs the approve pending popup operation.
     */
    public fun approvePendingPopup() {
        val req = _pendingPopupRequest.value ?: return
        _pendingPopupRequest.value = null
        openUrlInNewTab(req.url, isIncognito = req.isIncognito)
    }

    /**
     * Performs the dismiss pending popup operation.
     */
    public fun dismissPendingPopup() {
        _pendingPopupRequest.value = null
    }

    /**
     * Asks the user for the location permission of a web page.
     * @param origin the requesting origin.
     * @param isIncognito whether the tab is incognito.
     * @param callback the geolocation callback.
     */
    private fun requestGeolocationPermission(
        origin: String,
        isIncognito: Boolean,
        callback: GeolocationPermissions.Callback,
    ) {
        _pendingWebPermission.value?.onResult?.invoke(emptyMap())
        _pendingWebPermission.value =
            PendingWebPermissionRequest(
                id = System.nanoTime(),
                androidPermissions =
                    listOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ),
                onResult = { results ->
                    val granted =
                        results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
                    callback.invoke(origin, granted, granted && !isIncognito)
                },
            )
    }

    override fun onGeolocationPermissionRequested(
        origin: String,
        isIncognito: Boolean,
        callback: GeolocationPermissions.Callback,
    ) {
        val ctx = getApplication<Application>()
        val hasFine =
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        val hasCoarse =
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            callback.invoke(origin, true, !isIncognito)
            return
        }
        requestGeolocationPermission(origin, isIncognito, callback)
    }

    /**
     * Reports whether a web resource permission is already granted.
     * @param ctx the context for the permission check.
     * @param res the web resource name.
     */
    private fun isWebResourceGranted(ctx: Context, res: String): Boolean =
        when (res) {
            PermissionRequest.RESOURCE_VIDEO_CAPTURE -> {
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
            }

            PermissionRequest.RESOURCE_AUDIO_CAPTURE -> {
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
            }

            else -> {
                true
            }
        }

    /**
     * Grants the web resources that are already permitted, or denies the request.
     * @param request the web permission request.
     * @param grantedResources the requested web resources.
     * @param ctx the context for the permission check.
     */
    private fun grantWebResources(
        request: PermissionRequest,
        grantedResources: List<String>,
        ctx: Context,
    ) {
        val finalGranted = grantedResources.filter { res -> isWebResourceGranted(ctx, res) }
        if (finalGranted.isNotEmpty()) {
            runCatching { request.grant(finalGranted.toTypedArray()) }
        } else {
            runCatching { request.deny() }
        }
    }

    override fun onWebPermissionRequested(
        request: PermissionRequest,
        requiredAndroidPermissions: List<String>,
        grantedResources: List<String>,
    ) {
        val ctx = getApplication<Application>()
        val missing =
            requiredAndroidPermissions.filter { perm ->
                ContextCompat.checkSelfPermission(ctx, perm) != PackageManager.PERMISSION_GRANTED
            }
        if (missing.isEmpty()) {
            request.grant(grantedResources.toTypedArray())
            return
        }
        _pendingWebPermission.value?.onResult?.invoke(emptyMap())
        _pendingWebPermission.value =
            PendingWebPermissionRequest(
                id = System.nanoTime(),
                androidPermissions = missing,
                onResult = { _ -> grantWebResources(request, grantedResources, ctx) },
            )
    }

    /**
     * Performs the complete web permission operation.
     * @param results the results.
     */
    public fun completeWebPermission(results: Map<String, Boolean>) {
        val req = _pendingWebPermission.value ?: return
        _pendingWebPermission.value = null
        req.onResult(results)
    }

    override fun onOpenExternalAppRequested(tabId: Long, url: String) {
        if (tabId == _activeTabId.value) {
            _pendingExternalAppRequest.value = PendingExternalAppRequest(tabId = tabId, url = url)
        }
    }

    /**
     * Performs the dismiss pending external app operation.
     */
    public fun dismissPendingExternalApp() {
        _pendingExternalAppRequest.value = null
    }

    override fun onRenderProcessGone(tabId: Long, didCrash: Boolean) {
        val msg =
            if (didCrash) {
                "Proses halaman terhenti. Ketuk Muat ulang untuk memulihkan tab."
            } else {
                "Halaman dibersihkan sistem untuk menghemat memori. Ketuk Muat ulang."
            }
        _tabs.value =
            _tabs.value.map { tab ->
                if (tab.id == tabId) {
                    tab.copy(isLoading = false, errorMessage = msg)
                } else {
                    tab
                }
            }
        if (tabId == _activeTabId.value) {
            showToast(msg)
        }
    }

    /**
     * Parameters for creating a new loading tab for a url.
     * @param cleanUrl the normalized url.
     * @param title the tab title.
     * @param dom the url domain.
     * @param incognitoMode whether the tab is incognito.
     */
    private data class NewLoadingTabSpec(
        val cleanUrl: String,
        val title: String,
        val dom: String,
        val incognitoMode: Boolean,
    )

    /**
     * Creates a new loading tab for a url.
     * @param spec the new loading tab parameters.
     */
    private fun newLoadingTab(spec: NewLoadingTabSpec): BrowserTab =
        BrowserTab(
            id = nextTabId(),
            title = spec.title,
            url = spec.cleanUrl,
            domain = spec.dom,
            isHomepage = false,
            isIncognito = spec.incognitoMode,
            isDesktopSite = settings.value.desktopSiteGlobal,
            isLoading = true,
            progress = 10,
        )

    /**
     * Opens the url in new tab.
     * @param url the url.
     * @param isIncognito the is incognito.
     */
    public fun openUrlInNewTab(url: String, isIncognito: Boolean) {
        val cleanUrl =
            if (url.startsWith(HTTP_SCHEME_PREFIX, ignoreCase = true) ||
                url.startsWith(HTTPS_SCHEME_PREFIX, ignoreCase = true)
            ) {
                url
            } else {
                "https://$url"
            }
        val dom = UrlHelper.extractDomain(cleanUrl)
        val newTab = newLoadingTab(NewLoadingTabSpec(cleanUrl, dom.ifBlank { "Tab baru" }, dom, isIncognito))
        _tabs.value = _tabs.value + newTab
        _activeTabId.value = newTab.id
        _isEditingAddress.value = false
        _toolbarsHidden.value = false
        collapsePillPanel()
        persistTabs()
        webViewPool?.loadUrl(newTab, cleanUrl, effectiveSettings())
        _navigateEvent.value = NoxRoute.Browser
    }

    // --- Ad Blocking Actions ---

    /**
     * Toggles the ad blocking.
     */
    public fun toggleAdBlocking() {
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                val next = !cfg.adBlockingEnabled
                cfg.copy(adBlockingEnabled = next, siteConfig = cfg.siteConfig.copy(adBlocking = next))
            }
        }
    }

    /**
     * Toggles the ad blocking override of one site in the settings.
     * @param cfg the current settings.
     * @param clean the normalized domain.
     * @param enabledAfter whether ad blocking is enabled after the toggle.
     */
    private fun toggleSiteAdBlockingInSettings(
        cfg: NoxSettings,
        clean: String,
        enabledAfter: Boolean,
    ): NoxSettings {
        val currentSite = cfg.effectiveSiteConfigFor(clean)
        val nextMap = cfg.siteConfigOverrides.toMutableMap()
        nextMap[clean] = currentSite.copy(adBlocking = enabledAfter)
        return cfg.copy(siteConfigOverrides = nextMap)
    }

    /**
     * Shows the toast for toggling site ad blocking.
     * @param clean the normalized domain.
     * @param enabledAfter whether ad blocking is enabled after the toggle.
     */
    private fun showSiteAdBlockingToast(clean: String, enabledAfter: Boolean) {
        showToast(
            if (enabledAfter) {
                "Pemblokir konten aktif untuk $clean."
            } else {
                "Pemblokir konten dijeda untuk $clean."
            },
        )
    }

    /**
     * Toggles the site ad blocking.
     * @param domain the domain.
     */
    public fun toggleSiteAdBlocking(domain: String) {
        val clean = domain.trim().lowercase()
        if (clean.isEmpty()) {
            return
        }
        viewModelScope.launch {
            var enabledAfter = true
            repository.updateSettings { cfg ->
                enabledAfter = !cfg.effectiveSiteConfigFor(clean).adBlocking
                toggleSiteAdBlockingInSettings(cfg, clean, enabledAfter)
            }
            showSiteAdBlockingToast(clean, enabledAfter)
            val currentTab = activeTab.value
            val shouldReloadTab =
                currentTab != null &&
                    !currentTab.isHomepage &&
                    currentTab.domain.equals(clean, ignoreCase = true)
            if (shouldReloadTab) {
                currentTab?.let { webViewPool?.reload(it.id) }
            }
        }
    }

    /**
     * Toggles the builtin ad filters.
     */
    public fun toggleBuiltinAdFilters() {
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                val next = !cfg.adBlockBuiltinFilters
                cfg.copy(
                    adBlockBuiltinFilters = next,
                    adBlockingEnabled =
                        if (next) {
                            true
                        } else {
                            cfg.adBlockingEnabled
                        },
                )
            }
        }
    }

    /**
     * Inserts the custom ad filter.
     * @param rule the rule.
     */
    public fun addCustomAdFilter(rule: String) {
        val clean = rule.trim()
        if (clean.isEmpty()) {
            return
        }
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                cfg.copy(
                    adBlockingEnabled = true,
                    customAdFilters = (cfg.customAdFilters + clean).distinct(),
                )
            }
        }
        showToast("Filter ditambahkan: $clean")
    }

    /**
     * Deletes the custom ad filter.
     * @param rule the rule.
     */
    public fun removeCustomAdFilter(rule: String) {
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                cfg.copy(customAdFilters = cfg.customAdFilters.filterNot { it == rule })
            }
        }
    }

    /**
     * Deletes the cosmetic ad selector.
     * @param domain the domain.
     * @param selector the selector.
     */
    public fun removeCosmeticAdSelector(domain: String, selector: String) {
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                val map = cfg.customCosmeticAdSelectors.toMutableMap()
                val nextList = map[domain].orEmpty().filterNot { it == selector }
                if (nextList.isEmpty()) {
                    map.remove(domain)
                } else {
                    map[domain] = nextList
                }
                cfg.copy(customCosmeticAdSelectors = map)
            }
        }
    }

    /**
     * Downloads an ad filter list and saves it as a subscription.
     * @param name the subscription name.
     * @param url the filter list url.
     */
    private suspend fun downloadAdFilterSubscription(name: String, url: String) {
        val res =
            withContext(Dispatchers.IO) {
                runCatching { AdBlockerEngine.downloadFilterList(url) }
            }
        res
            .onSuccess { (text, count) ->
                repository.saveAdSubscription(
                    AdFilterSubscriptionEntity(
                        name = name,
                        url = url,
                        enabled = true,
                        ruleCount = count,
                        rulesText = text,
                        lastUpdatedAt = System.currentTimeMillis(),
                    ),
                )
                repository.updateSettings { it.copy(adBlockingEnabled = true) }
                showToast("$name dimuat ($count aturan).")
            }.onFailure { err ->
                showToast("Gagal unduh filter: ${err.message ?: "error"}")
            }
    }

    /**
     * Inserts the ad filter subscription.
     * @param name the name.
     * @param url the url.
     */
    public fun addAdFilterSubscription(name: String, url: String) {
        if (_isUpdatingFilters.value) {
            return
        }
        _isUpdatingFilters.value = true
        viewModelScope.launch {
            downloadAdFilterSubscription(name, url)
            _isUpdatingFilters.value = false
        }
    }

    /**
     * Toggles the ad subscription.
     * @param id the id.
     * @param enabled the enabled.
     */
    public fun toggleAdSubscription(id: Long, enabled: Boolean) {
        viewModelScope.launch { repository.setAdSubscriptionEnabled(id, enabled) }
    }

    /**
     * Deletes the ad subscription.
     * @param id the id.
     */
    public fun deleteAdSubscription(id: Long) {
        viewModelScope.launch { repository.deleteAdSubscription(id) }
    }

    private fun updateIntervalMillis(label: String): Long? =
        when (label.lowercase()) {
            "every day" -> ONE_DAY_MILLIS
            "every 3 days" -> THREE_DAYS_MILLIS
            "every week" -> ONE_WEEK_MILLIS
            else -> null
        }

    private fun isOnUnmeteredWifi(): Boolean {
        val cm =
            getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val network = cm?.activeNetwork
        val caps = network?.let { cm?.getNetworkCapabilities(it) }
        val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val isUnmetered =
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true ||
                caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == true
        return hasInternet && isUnmetered
    }

    /**
     * Refreshes the ad subscriptions that are due for an update.
     * @param intervalMs the auto update interval in milliseconds.
     */
    private suspend fun refreshDueAdSubscriptions(intervalMs: Long) {
        val prefs = repository.getAppPreferencesSnapshot()
        val now = System.currentTimeMillis()
        val subs = repository.getAdSubscriptionsSnapshot().filter { it.enabled && it.url.isNotBlank() }
        val due = now - prefs.lastFilterUpdateAt >= intervalMs || subs.any { it.rulesText.isBlank() }
        val hasDueSubscription = subs.isNotEmpty() && due
        if (hasDueSubscription && refreshAdSubscriptions(subs)) {
            repository.setLastFilterUpdateAt(System.currentTimeMillis())
        }
    }

    /** Refreshes each due subscription; returns true when any of them was updated. */
    private suspend fun refreshAdSubscriptions(subs: List<AdFilterSubscriptionEntity>): Boolean {
        var updatedAny = false
        subs.forEach { sub ->
            if (refreshAdSubscription(sub)) {
                updatedAny = true
            }
        }
        return updatedAny
    }

    /**
     * Runs one periodic ad filter auto update tick.
     */
    private suspend fun runPeriodicFilterUpdateTick() {
        runCatching {
            val cfg = repository.getSettingsSnapshot()
            val intervalMs = updateIntervalMillis(cfg.scriptsUpdateInterval)
            if (intervalMs != null) {
                val shouldAutoUpdate =
                    cfg.adBlockingEnabled && !_isUpdatingFilters.value && isOnUnmeteredWifi()
                if (shouldAutoUpdate) {
                    refreshDueAdSubscriptions(intervalMs)
                }
            }
        }
    }

    private fun startPeriodicFilterAutoUpdate() {
        viewModelScope.launch(Dispatchers.IO) {
            delay(FILTER_AUTO_UPDATE_INITIAL_DELAY_MS)
            while (isActive) {
                runPeriodicFilterUpdateTick()
                delay(ONE_HOUR_MILLIS)
            }
        }
    }

    /**
     * Refreshes one ad subscription, true when it was updated.
     * @param sub the subscription to refresh.
     */
    private suspend fun refreshAdSubscription(sub: AdFilterSubscriptionEntity): Boolean =
        runCatching { AdBlockerEngine.downloadFilterList(sub.url) }
            .onSuccess { (text, count) ->
                repository.saveAdSubscription(
                    sub.copy(
                        ruleCount = count,
                        rulesText = text,
                        lastUpdatedAt = System.currentTimeMillis(),
                    ),
                )
            }.isSuccess

    /**
     * Updates the all ad subscriptions.
     */
    public fun updateAllAdSubscriptions() {
        if (_isUpdatingFilters.value) {
            return
        }
        _isUpdatingFilters.value = true
        viewModelScope.launch {
            val list = repository.getAdSubscriptionsSnapshot()
            var updatedCount = 0
            withContext(Dispatchers.IO) {
                list.forEach { sub ->
                    if (refreshAdSubscription(sub)) {
                        updatedCount++
                    }
                }
            }
            if (updatedCount > 0) {
                repository.setLastFilterUpdateAt(System.currentTimeMillis())
            }
            _isUpdatingFilters.value = false
            showToast("Filter diperbarui: $updatedCount/${list.size} daftar.")
        }
    }

    /**
     * Starts the mark as ad.
     */
    public fun startMarkAsAd() {
        val tab = activeTab.value?.takeIf { !it.isHomepage && it.url.isNotBlank() }
        if (tab == null) {
            showToast(TOAST_OPEN_PAGE_FIRST)
            return
        }
        collapsePillPanel()
        _navigateEvent.value = NoxRoute.Browser
        val ok = webViewPool?.startMarkAsAdPicker(tab.id) == true
        if (ok) {
            showToast("Ketuk elemen iklan pada halaman untuk disembunyikan.")
        }
    }

    // --- Userscripts Actions ---

    /**
     * Toggles the scripts enabled.
     */
    public fun toggleScriptsEnabled() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(scriptsEnabled = !it.scriptsEnabled) }
        }
    }

    /**
     * Performs the cycle scripts update interval operation.
     */
    public fun cycleScriptsUpdateInterval() {
        val options = listOf("Every day", "Every 3 days", "Every week", "Manual")
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                val idx = options.indexOf(cfg.scriptsUpdateInterval).takeIf { it >= 0 } ?: 0
                cfg.copy(scriptsUpdateInterval = options[(idx + 1) % options.size])
            }
        }
    }

    /**
     * Updates the user script.
     * @param script the script.
     */
    public fun saveUserScript(script: UserScriptEntity) {
        viewModelScope.launch {
            if (script.code.isBlank() && script.sourceUrl.startsWith("http")) {
                _isUpdatingScripts.value = true
                val fetched = withContext(Dispatchers.IO) { fetchPlainText(script.sourceUrl) }
                _isUpdatingScripts.value = false
                if (fetched != null) {
                    repository.saveUserScript(script.copy(code = fetched, updatedAt = System.currentTimeMillis()))
                    showToast("Script \"${script.name}\" diunduh & disimpan.")
                } else {
                    showToast("Gagal mengunduh script dari URL.")
                }
            } else {
                repository.saveUserScript(script)
                showToast("Script \"${script.name}\" disimpan.")
            }
        }
    }

    /**
     * Toggles the user script.
     * @param id the id.
     * @param enabled the enabled.
     */
    public fun toggleUserScript(id: Long, enabled: Boolean) {
        viewModelScope.launch { repository.setUserScriptEnabled(id, enabled) }
    }

    /**
     * Deletes the user script.
     * @param id the id.
     */
    public fun deleteUserScript(id: Long) {
        viewModelScope.launch { repository.deleteUserScript(id) }
    }

    /**
     * Refreshes one user script from its source url, true when it was updated.
     * @param s the user script to refresh.
     */
    private suspend fun refreshUserScript(s: UserScriptEntity): Boolean {
        val fetched = fetchPlainText(s.sourceUrl)
        if (fetched.isNullOrBlank()) {
            return false
        }
        repository.saveUserScript(s.copy(code = fetched, updatedAt = System.currentTimeMillis()))
        return true
    }

    /**
     * Updates the all user scripts.
     */
    public fun updateAllUserScripts() {
        if (_isUpdatingScripts.value) {
            return
        }
        _isUpdatingScripts.value = true
        viewModelScope.launch {
            val all = repository.getUserScriptsSnapshot().filter { it.sourceUrl.startsWith("http") }
            val ok = withContext(Dispatchers.IO) { refreshUserScripts(all) }
            if (ok > 0) {
                repository.setLastScriptUpdateAt(System.currentTimeMillis())
            }
            _isUpdatingScripts.value = false
            showToast(
                if (all.isEmpty()) {
                    "Tidak ada script dengan URL sumber."
                } else {
                    "Script diperbarui: $ok/${all.size}."
                },
            )
        }
    }

    /** Refreshes each script from its source URL; returns how many were updated. */
    private suspend fun refreshUserScripts(all: List<UserScriptEntity>): Int {
        var ok = 0
        all.forEach { s ->
            if (refreshUserScript(s)) {
                ok++
            }
        }
        return ok
    }

    private fun fetchPlainText(urlStr: String): String? =
        runCatching {
            val conn =
                (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = FILTER_LIST_CONNECT_TIMEOUT_MS
                    readTimeout = FILTER_LIST_READ_TIMEOUT_MS
                    setRequestProperty(HTTP_HEADER_USER_AGENT, "NoxBrowser/1.0")
                }
            try {
                if (conn.responseCode in HTTP_SUCCESS_MIN..HTTP_SUCCESS_MAX) {
                    conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                } else {
                    null
                }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()

    // --- Translate & Read Aloud ---

    /**
     * Performs the translate active page operation.
     * @param targetLang the target lang.
     */
    public fun translateActivePage(targetLang: String) {
        val tab =
            activeTab.value?.takeIf { !it.isHomepage && it.url.isNotBlank() && !it.url.startsWith("file://") }
        if (tab == null) {
            showToast("Buka halaman web terlebih dahulu untuk menerjemahkan.")
            return
        }
        viewModelScope.launch {
            repository.updateSettings { it.copy(translateTargetLang = targetLang) }
        }
        val encoded = URLEncoder.encode(tab.url, CHARSET_UTF_8)
        val translateUrl = "https://translate.google.com/translate?sl=auto&tl=$targetLang&u=$encoded"
        loadUrlInTab(tab.id, translateUrl, "Translate: ${tab.title}")
        collapsePillPanel()
        _navigateEvent.value = NoxRoute.Browser
    }

    /**
     * Starts the read aloud.
     */
    public fun startReadAloud() {
        val existing = _readerContent.value
        if (existing != null) {
            readAloudEngine.start(existing.title, listOf(existing.title) + existing.paragraphs)
            return
        }
        val tab = activeTab.value?.takeIf { !it.isHomepage && it.url.isNotBlank() }
        if (tab == null) {
            showToast("Buka halaman artikel terlebih dahulu.")
            return
        }
        collapsePillPanel()
        _navigateEvent.value = NoxRoute.Browser
        webViewPool?.extractReaderContent(tab.id) { content ->
            val list = listOf(content.title) + content.paragraphs
            readAloudEngine.start(content.title, list)
        }
    }

    /**
     * Moves read aloud to the previous chunk.
     */
    public fun readAloudPrev(): Unit = readAloudEngine.stepChunk(-1)

    /**
     * Toggles read aloud pause.
     */
    public fun readAloudTogglePause(): Unit = readAloudEngine.togglePauseResume()

    /**
     * Moves read aloud to the next chunk.
     */
    public fun readAloudNext(): Unit = readAloudEngine.stepChunk(1)

    /**
     * Performs the read aloud cycle rate operation.
     */
    public fun readAloudCycleRate() {
        val nextRate = readAloudEngine.cycleSpeechRate()
        viewModelScope.launch { repository.setReadAloudSpeechRate(nextRate) }
    }

    /**
     * Stops read aloud.
     */
    public fun readAloudStop(): Unit = readAloudEngine.stop()

    // --- Resource Sniffer & Network Log ---

    /**
     * Performs the rescan sniffer for active tab operation.
     */
    public fun rescanSnifferForActiveTab() {
        val tabId = _activeTabId.value ?: return
        webViewPool?.scanDomMediaForTab(tabId)
        showToast("Memindai media pada halaman aktif…")
    }

    /**
     * Deletes the sniffed resources.
     */
    public fun clearSniffedResources() {
        synchronized(networkLock) {
            sniffedBuffer.clear()
            sniffedDirty = false
        }
        _sniffedResources.value = emptyList()
    }

    /**
     * Deletes the network logs.
     */
    public fun clearNetworkLogs() {
        synchronized(networkLock) {
            networkLogBuffer.clear()
            networkDirty = false
        }
        _networkLogs.value = emptyList()
    }

    /**
     * Performs the download sniffed resource operation.
     * @param item the item.
     */
    public fun downloadSniffedResource(item: SniffedResource) {
        onDownloadRequested(item.url, "", "", item.mimeHint.ifBlank { "*/*" })
    }

    /**
     * Resolves the mime type for a sniffed media category.
     * @param category the sniffed category.
     */
    private fun mediaMimeForCategory(category: SniffedCategory): String =
        when (category) {
            SniffedCategory.VIDEO -> "video/*"
            SniffedCategory.AUDIO -> "audio/*"
            else -> "*/*"
        }

    /**
     * Resolves the external player package for a player preference.
     * @param pref the external player preference.
     */
    private fun externalPlayerPackage(pref: String): String? =
        when (pref) {
            "VLC" -> "org.videolan.vlc"
            "1DM" -> "idm.internet.download.manager"
            "Perambaan 1DM" -> "idm.internet.download.manager.plus"
            else -> null
        }

    /**
     * Plays media with the preferred external player, true when it started.
     * @param context the context for starting the activity.
     * @param item the sniffed media resource.
     * @param mime the media mime type.
     * @param pkg the preferred player package, may be null.
     */
    private fun playMediaIntent(
        context: Context,
        item: SniffedResource,
        mime: String,
        pkg: String? = null,
    ): Boolean =
        runCatching {
            val intent =
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(Uri.parse(item.url), mime)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (pkg != null) {
                        setPackage(pkg)
                    }
                }
            context.startActivity(
                if (pkg != null) {
                    intent
                } else {
                    Intent.createChooser(intent, "Putar dengan").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                },
            )
        }.isSuccess

    /**
     * Plays media with a system chooser when the preferred player failed.
     * @param context the context for starting the activity.
     * @param item the sniffed media resource.
     * @param mime the media mime type.
     */
    private fun playMediaFallback(
        context: Context,
        item: SniffedResource,
        mime: String,
    ) {
        runCatching {
            val fallback =
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(Uri.parse(item.url), mime)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            context.startActivity(
                Intent.createChooser(fallback, "Putar dengan").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        }.onFailure { showToast("Tidak ada pemutar media eksternal.") }
    }

    /**
     * Performs the play media externally operation.
     * @param context the context.
     * @param item the item.
     */
    public fun playMediaExternally(context: Context, item: SniffedResource) {
        val mime = mediaMimeForCategory(item.category)
        val pkg = externalPlayerPackage(settings.value.externalVideoPlayer)
        val ok = playMediaIntent(context, item, mime, pkg)
        if (!ok && pkg != null) {
            playMediaFallback(context, item, mime)
        } else if (!ok) {
            showToast("Tidak ada pemutar media eksternal.")
        }
    }

    // --- Saved Pages (Offline .mht) ---

    /**
     * Records a saved offline page or reports its failure.
     * @param tab the saved tab.
     * @param savedPath the saved archive path, may be null.
     */
    private fun recordSavedPageResult(tab: BrowserTab, savedPath: String?) {
        if (savedPath != null) {
            val file = File(savedPath)
            viewModelScope.launch {
                repository.recordSavedPage(
                    title = tab.title,
                    url = tab.url,
                    domain = tab.domain,
                    filePath = savedPath,
                    sizeBytes = file.length(),
                )
                showToast("Halaman disimpan untuk offline.")
            }
        } else {
            showToast("Gagal menyimpan halaman.")
        }
    }

    /**
     * Updates the active page offline.
     */
    public fun saveActivePageOffline() {
        val tab = activeTab.value?.takeIf { !it.isHomepage && it.url.isNotBlank() }
        if (tab == null) {
            showToast("Buka halaman web terlebih dahulu untuk disimpan.")
            return
        }
        val dir = File(getApplication<Application>().filesDir, "saved_pages").apply { mkdirs() }
        val safeName = tab.domain.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(MAX_SAVED_PAGE_NAME_LENGTH)
        val outFile = File(dir, "${safeName}_${System.currentTimeMillis()}.mht")
        webViewPool?.saveWebArchive(tab.id, outFile.absolutePath) { savedPath ->
            recordSavedPageResult(tab, savedPath)
        }
    }

    /**
     * Opens the saved page offline.
     * @param page the page.
     */
    public fun openSavedPageOffline(page: SavedPageEntity) {
        val file = File(page.filePath)
        if (!file.exists()) {
            showToast("File arsip tidak ditemukan.")
            return
        }
        val fileUri = Uri.fromFile(file).toString()
        val current = activeTab.value
        if (current != null) {
            loadUrlInTab(current.id, fileUri, page.title)
        } else {
            openOrSwitchToUrl(fileUri, title = page.title, forceNewTab = true)
        }
        collapsePillPanel()
        _navigateEvent.value = NoxRoute.Browser
    }

    /**
     * Deletes the saved page.
     * @param page the page.
     */
    public fun deleteSavedPage(page: SavedPageEntity) {
        viewModelScope.launch {
            repository.deleteSavedPage(page)
            showToast("Halaman tersimpan dihapus.")
        }
    }

    // --- Password Manager ---

    /**
     * Updates the password entry.
     */
    public fun savePasswordEntry(
        id: Long = 0L,
        title: String,
        url: String,
        username: String = "",
        password: String,
    ) {
        viewModelScope.launch {
            val res =
                repository.savePassword(
                    id = id,
                    title = title,
                    url = url,
                    username = username,
                    plainPassword = password,
                )
            if (res.isSuccess) {
                showToast("Kata sandi tersimpan aman.")
            } else {
                showToast(TOAST_ENCRYPTION_FAILED)
            }
        }
    }

    /**
     * Deletes the password entry.
     * @param id the id.
     */
    public fun deletePasswordEntry(id: Long) {
        viewModelScope.launch { repository.deletePassword(id) }
    }

    /**
     * Inserts the never save password domain.
     * @param domain the domain.
     */
    public fun addNeverSavePasswordDomain(domain: String) {
        val clean =
            domain
                .trim()
                .lowercase()
                .removePrefix(HTTPS_SCHEME_PREFIX)
                .removePrefix(HTTP_SCHEME_PREFIX)
                .substringBefore("/")
        if (clean.isEmpty()) {
            return
        }
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                cfg.copy(neverSavePasswordDomains = (cfg.neverSavePasswordDomains + clean).distinct())
            }
        }
    }

    /**
     * Deletes the never save password domain.
     * @param domain the domain.
     */
    public fun removeNeverSavePasswordDomain(domain: String) {
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                cfg.copy(neverSavePasswordDomains = cfg.neverSavePasswordDomains.filterNot { it == domain })
            }
        }
    }

    /**
     * Performs the accept pending password save operation.
     */
    public fun acceptPendingPasswordSave() {
        val p = _pendingPasswordSave.value ?: return
        _pendingPasswordSave.value = null
        savePasswordEntry(0L, p.domain, p.url, p.username, p.password)
    }

    /**
     * Performs the never pending password save operation.
     */
    public fun neverPendingPasswordSave() {
        val p = _pendingPasswordSave.value ?: return
        _pendingPasswordSave.value = null
        addNeverSavePasswordDomain(p.domain)
        showToast("${p.domain} ditambahkan ke pengecualian.")
    }

    /**
     * Performs the dismiss pending password save operation.
     */
    public fun dismissPendingPasswordSave() {
        _pendingPasswordSave.value = null
    }

    /**
     * Reads password csv text from a uri, or null when it cannot be read.
     * @param context the context for the content resolver.
     * @param uri the source uri.
     */
    private suspend fun readPasswordsCsv(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver
                    .openInputStream(uri)
                    ?.bufferedReader()
                    ?.use { it.readText() }
            }.getOrNull()
        }

    /**
     * Performs the import passwords csv from uri operation.
     * @param context the context.
     * @param uri the uri.
     */
    public fun importPasswordsCsvFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val count =
                withGlobalLoading("Mengimpor kata sandi…") {
                    val raw = readPasswordsCsv(context, uri)
                    if (raw.isNullOrBlank()) {
                        null
                    } else {
                        repository.importPasswordsCsv(raw)
                    }
                }
            if (count == null) {
                showToast("File CSV tidak dapat dibaca.")
            } else {
                showToast("Import selesai: $count kata sandi ditambahkan.")
            }
        }
    }

    /**
     * Performs the export passwords csv to uri operation.
     * @param context the context.
     * @param uri the uri.
     */
    public fun exportPasswordsCsvToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val ok =
                withGlobalLoading("Mengekspor kata sandi…") {
                    val csv = repository.exportPasswordsCsv()
                    withContext(Dispatchers.IO) {
                        runCatching {
                            context.contentResolver
                                .openOutputStream(
                                    uri,
                                )?.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
                        }.isSuccess
                    }
                }
            showToast(
                if (ok) {
                    "CSV diekspor. Hapus file setelah dipakai."
                } else {
                    "Gagal mengekspor CSV."
                },
            )
        }
    }

    // --- WebDAV Sync & Full Backup ---

    /**
     * Updates the web dav config.
     * @param draft the draft.
     * @param plainPassword the plain password.
     */
    public fun saveWebDavConfig(draft: WebDavSyncSettings, plainPassword: String) {
        viewModelScope.launch {
            val encrypted = PasswordCrypto.encrypt(plainPassword).getOrNull()
            if (encrypted == null) {
                showToast(TOAST_ENCRYPTION_FAILED)
            } else {
                repository.updateSettings { cfg ->
                    cfg.copy(webDavSync = draft.copy(encryptedPassword = encrypted))
                }
                showToast("Pengaturan WebDAV disimpan.")
            }
        }
    }

    /**
     * Encrypts a WebDAV password, or null when encryption failed.
     * @param plainPassword the plain password.
     */
    private fun encryptWebDavPassword(plainPassword: String): String? =
        PasswordCrypto.encrypt(plainPassword).getOrElse {
            _isSyncingWebDav.value = false
            showToast(TOAST_ENCRYPTION_FAILED)
            null
        }

    /**
     * Persists a WebDAV sync status and clears the syncing flag.
     * @param draft the WebDAV sync settings draft.
     * @param encrypted the encrypted password.
     * @param status the sync status message.
     * @param now the sync timestamp.
     */
    private suspend fun persistWebDavSyncStatus(
        draft: WebDavSyncSettings,
        encrypted: String,
        status: String,
        now: Long = System.currentTimeMillis(),
    ) {
        repository.updateSettings { cfg ->
            cfg.copy(
                webDavSync =
                    draft.copy(
                        encryptedPassword = encrypted,
                        lastSyncAt = now,
                        lastSyncStatus = status,
                    ),
            )
        }
        _isSyncingWebDav.value = false
        showToast(status)
    }

    /**
     * Exports the full backup payload for a WebDAV sync.
     * @param draft the WebDAV sync settings draft.
     */
    private suspend fun exportWebDavPayload(draft: WebDavSyncSettings): String =
        repository.exportFullBackupJson(
            includeFavorites = draft.syncFavorites,
            includeBookmarks = draft.syncBookmarks,
            includeSettings = draft.syncSettings,
            includeScripts = true,
            includeAdFilters = true,
        )

    /**
     * Uploads a backup payload to the WebDAV server.
     * @param draft the WebDAV sync settings draft.
     * @param plainPassword the plain password.
     * @param payload the backup json payload.
     */
    private suspend fun uploadBackupToWebDav(
        draft: WebDavSyncSettings,
        plainPassword: String,
        payload: String,
    ): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                WebDavSyncClient.uploadBackup(
                    draft.serverUrl,
                    draft.username,
                    plainPassword,
                    payload,
                )
            }
        }

    private suspend fun uploadWebDavBackup(
        draft: WebDavSyncSettings,
        plainPassword: String,
        encrypted: String,
    ) {
        val payload = exportWebDavPayload(draft)
        val res = uploadBackupToWebDav(draft, plainPassword, payload)
        val now = System.currentTimeMillis()
        val status =
            res.fold(
                onSuccess = { "Unggah berhasil (HTTP $it)" },
                onFailure = { "Gagal: ${it.message ?: "error"}" },
            )
        persistWebDavSyncStatus(draft, encrypted, status, now)
    }

    /**
     * Performs the upload web dav sync operation.
     * @param draft the draft.
     * @param plainPassword the plain password.
     */
    public fun uploadWebDavSync(draft: WebDavSyncSettings, plainPassword: String) {
        if (_isSyncingWebDav.value) {
            return
        }
        _isSyncingWebDav.value = true
        viewModelScope.launch {
            val encrypted = encryptWebDavPassword(plainPassword)
            if (encrypted != null) {
                uploadWebDavBackup(draft, plainPassword, encrypted)
            }
        }
    }

    /**
     * Imports a downloaded WebDAV backup, or an error message when invalid.
     * @param raw the downloaded backup json.
     * @param draft the WebDAV sync settings draft.
     */
    private suspend fun importWebDavBackup(raw: String, draft: WebDavSyncSettings): String =
        runCatching {
            repository.importFullBackupJson(
                raw = raw,
                importFavorites = draft.syncFavorites,
                importBookmarks = draft.syncBookmarks,
                importSettings = draft.syncSettings,
                importScripts = true,
                importAdFilters = true,
            )
        }.getOrElse { "Format backup tidak valid." }

    private suspend fun downloadWebDavBackup(
        draft: WebDavSyncSettings,
        plainPassword: String,
        encrypted: String,
    ) {
        val res =
            withContext(Dispatchers.IO) {
                runCatching { WebDavSyncClient.downloadBackup(draft.serverUrl, draft.username, plainPassword) }
            }
        val now = System.currentTimeMillis()
        val status =
            res.fold(
                onSuccess = { raw -> importWebDavBackup(raw, draft) },
                onFailure = { "Gagal: ${it.message ?: "error"}" },
            )
        persistWebDavSyncStatus(draft, encrypted, status, now)
    }

    /**
     * Performs the download web dav sync operation.
     * @param draft the draft.
     * @param plainPassword the plain password.
     */
    public fun downloadWebDavSync(draft: WebDavSyncSettings, plainPassword: String) {
        if (_isSyncingWebDav.value) {
            return
        }
        _isSyncingWebDav.value = true
        viewModelScope.launch {
            val encrypted = encryptWebDavPassword(plainPassword)
            if (encrypted != null) {
                downloadWebDavBackup(draft, plainPassword, encrypted)
            }
        }
    }

    /**
     * Performs the export full backup to uri operation.
     * @param context the context.
     * @param uri the uri.
     */
    public fun exportFullBackupToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val ok =
                withGlobalLoading("Membuat backup penuh…") {
                    val json = repository.exportFullBackupJson()
                    withContext(Dispatchers.IO) {
                        runCatching {
                            context.contentResolver
                                .openOutputStream(
                                    uri,
                                )?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                        }.isSuccess
                    }
                }
            showToast(
                if (ok) {
                    "Backup penuh berhasil diekspor."
                } else {
                    "Gagal mengekspor data."
                },
            )
        }
    }

    /**
     * Performs the import full backup from uri operation.
     * @param context the context.
     * @param uri the uri.
     */
    public fun importFullBackupFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val summary =
                withGlobalLoading("Memulihkan backup penuh…") {
                    val raw =
                        withContext(Dispatchers.IO) {
                            runCatching {
                                context.contentResolver
                                    .openInputStream(uri)
                                    ?.bufferedReader()
                                    ?.use { it.readText() }
                            }.getOrNull()
                        }
                    if (raw.isNullOrBlank()) {
                        "File backup tidak dapat dibaca."
                    } else {
                        runCatching { repository.importFullBackupJson(raw) }
                            .getOrElse { "File backup tidak valid." }
                    }
                }
            showToast(summary)
        }
    }

    // --- Misc Core Actions ---

    /**
     * Performs the copy text to clipboard operation.
     */
    public fun copyTextToClipboard(
        context: Context,
        label: String,
        text: String,
    ) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        showToast("$label disalin.")
    }

    /**
     * Builds the home screen shortcut for the active page.
     * @param context the context for the shortcut.
     * @param tab the active tab.
     */
    private fun buildHomeScreenShortcut(context: Context, tab: BrowserTab): ShortcutInfoCompat {
        val launchIntent =
            Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = Uri.parse(tab.url)
            }
        return ShortcutInfoCompat
            .Builder(context, "nox_${tab.url.hashCode()}")
            .setShortLabel(tab.title.take(MAX_SHORTCUT_LABEL_LENGTH).ifBlank { tab.domain })
            .setLongLabel(tab.title.ifBlank { tab.domain })
            .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
            .setIntent(launchIntent)
            .build()
    }

    /**
     * Inserts the active page to home screen.
     * @param context the context.
     */
    public fun addActivePageToHomeScreen(context: Context) {
        val tab = activeTab.value?.takeIf { !it.isHomepage && it.url.isNotBlank() }
        if (tab == null) {
            showToast(TOAST_OPEN_PAGE_FIRST)
            return
        }
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            showToast("Launcher tidak mendukung pin pintasan.")
            return
        }
        val shortcut = buildHomeScreenShortcut(context, tab)
        ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
        showToast("Permintaan pintasan dikirim ke layar utama.")
    }

    /**
     * Toggles the game mode.
     */
    public fun toggleGameMode() {
        val next = !_isGameMode.value
        _isGameMode.value = next
        _isFullScreen.value = next
        viewModelScope.launch { repository.setGameModeEnabled(next) }
        collapsePillPanel()
        _navigateEvent.value = NoxRoute.Browser
        showToast(
            if (next) {
                "Game mode aktif (layar penuh & tetap menyala)."
            } else {
                "Game mode dimatikan."
            },
        )
    }

    /**
     * Resets the all settings.
     */
    public fun resetAllSettings() {
        viewModelScope.launch {
            repository.resetSettings()
            showToast("Semua pengaturan dikembalikan ke default.")
        }
    }

    /**
     * Refreshes the caches after a local data sync and waits out the minimum duration.
     * @param startedAt the sync start timestamp.
     */
    private suspend fun refreshLocalCaches(startedAt: Long) {
        refreshCacheSize()
        rebuildAdBlocker(settings.value, adFilterSubscriptions.value)
        webViewPool?.updateUserScripts(userScripts.value)
        val elapsed = System.currentTimeMillis() - startedAt
        if (elapsed < MIN_REFRESH_DURATION_MS) {
            delay(MIN_REFRESH_DURATION_MS - elapsed)
        }
    }

    /**
     * Shows the toast for a local data sync result.
     * @param scopeLabel the sync scope label.
     * @param result the local sync result.
     */
    private fun showLocalDataRefreshResult(scopeLabel: String, result: Result<LocalSyncResult>) {
        result
            .onSuccess { summary ->
                val suffix =
                    if (summary.prunedMissingFiles > 0) {
                        " (${summary.prunedMissingFiles} file hilang dibersihkan)"
                    } else {
                        ""
                    }
                showToast("$scopeLabel tersinkron$suffix.")
            }.onFailure { err ->
                showToast("Gagal menyinkronkan $scopeLabel: ${err.message ?: "kesalahan"}")
            }
    }

    /**
     * Performs the refresh local data operation.
     * @param scopeLabel the scope label.
     */
    public fun refreshLocalData(scopeLabel: String = "Data lokal") {
        if (_isRefreshingLocalData.value) {
            return
        }
        _isRefreshingLocalData.value = true
        viewModelScope.launch {
            val startedAt = System.currentTimeMillis()
            val result =
                withContext(Dispatchers.IO) {
                    runCatching { repository.syncLocalEntities() }
                }
            refreshLocalCaches(startedAt)
            _isRefreshingLocalData.value = false
            showLocalDataRefreshResult(scopeLabel, result)
        }
    }

    /**
     * Opens the safe browsing report.
     * @param url the url.
     */
    public fun openSafeBrowsingReport(url: String) {
        val encoded = URLEncoder.encode(url, CHARSET_UTF_8)
        openOrSwitchToUrl(
            url = "https://safebrowsing.google.com/safebrowsing/report_badware/?url=$encoded",
            title = "Report Abuse",
            forceNewTab = true,
        )
    }

    /**
     * Opens the page info sheet.
     */
    public fun openPageInfoSheet() {
        val tab = activeTab.value ?: return
        val cfg = settings.value
        val overrideBlock = cfg.siteConfigOverrides[tab.domain.lowercase()]?.adBlocking
        val effectiveBlock = overrideBlock ?: (cfg.adBlockingEnabled || cfg.siteConfig.adBlocking)
        val tabBlocked = tabBlockedCounts.value[tab.id] ?: 0
        pushSheet(
            NoxSheet.PageInfoSheet(
                pageTitle = tab.title,
                url = tab.url.ifBlank { "nox://home" },
                domain = tab.domain,
                isHttps = tab.url.startsWith(HTTPS_SCHEME_PREFIX, ignoreCase = true),
                blockedCount = tabBlocked,
                sessionBlockedCount = _blockedSessionCount.value,
                isAdBlockActive = effectiveBlock,
            ),
        )
    }

    /**
     * Performs the dismiss context menu operation.
     */
    public fun dismissContextMenu() {
        _contextMenuTarget.value = null
    }

    /**
     * Opens a link in a new incognito tab.
     * @param link the link url.
     */
    private fun openLinkInIncognitoTab(link: String) {
        val dom = UrlHelper.extractDomain(link)
        val incTab =
            BrowserTab(
                id = nextTabId(),
                title = dom.ifBlank { "Tab Incognito" },
                url = link,
                domain = dom,
                isHomepage = false,
                isIncognito = true,
                isDesktopSite = settings.value.desktopSiteGlobal,
            )
        _tabs.value = _tabs.value + incTab
        _activeTabId.value = incTab.id
        webViewPool?.loadUrl(incTab, link, effectiveSettings())
        showToast("Dibuka di tab Incognito.")
    }

    /**
     * Opens a link in a new background tab.
     * @param link the link url.
     */
    private fun openLinkInBackgroundTab(link: String) {
        val dom = UrlHelper.extractDomain(link)
        val bgTab =
            BrowserTab(
                id = nextTabId(),
                title = dom,
                url = link,
                domain = dom,
                isHomepage = false,
                isIncognito = activeTab.value?.isIncognito == true,
                isDesktopSite = settings.value.desktopSiteGlobal,
            )
        _tabs.value = _tabs.value + bgTab
        webViewPool?.loadUrl(bgTab, link, effectiveSettings())
        persistTabs()
        showToast("Dibuka di tab latar belakang.")
    }

    /**
     * Opens a link with an external app.
     * @param context the context for starting the activity.
     * @param link the link url.
     */
    private fun openLinkExternally(context: Context, link: String) {
        val opened =
            runCatching {
                val intent =
                    Intent(Intent.ACTION_VIEW, android.net.Uri.parse(link)).apply {
                        addCategory(Intent.CATEGORY_BROWSABLE)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                context.startActivity(intent)
            }.isSuccess
        if (!opened) {
            showToast("Tidak ada aplikasi untuk membuka tautan ini.")
        }
    }

    /**
     * Handles the link-opening context menu actions.
     * @param context the context for starting external activities.
     * @param actionId the menu action id.
     * @param link the link url, may be blank.
     */
    private fun handleLinkOpenMenuAction(
        context: Context,
        actionId: String,
        link: String?,
    ) {
        if (link.isNullOrBlank()) {
            return
        }
        when (actionId) {
            MENU_ACTION_OPEN_NEW -> openOrSwitchToUrl(link, forceNewTab = true)
            MENU_ACTION_OPEN_INCOGNITO -> openLinkInIncognitoTab(link)
            MENU_ACTION_OPEN_BACKGROUND -> openLinkInBackgroundTab(link)
            MENU_ACTION_OPEN_EXTERNAL -> openLinkExternally(context, link)
        }
    }

    /**
     * Handles the link-copying context menu actions.
     * @param context the context for clipboard access.
     * @param actionId the menu action id.
     * @param link the link url, may be blank.
     * @param extraText the link text, may be null.
     */
    private fun handleLinkCopyMenuAction(
        context: Context,
        actionId: String,
        link: String? = null,
        extraText: String? = null,
    ) {
        when (actionId) {
            MENU_ACTION_COPY_LINK -> {
                if (!link.isNullOrBlank()) {
                    copyTextToClipboard(context, "Tautan", link)
                }
            }

            MENU_ACTION_COPY_LINK_TEXT -> {
                copyTextToClipboard(context, "Teks tautan", extraText ?: link.orEmpty())
            }
        }
    }

    /**
     * Searches the web by an image url.
     * @param img the image url.
     */
    private fun searchImageByUrl(img: String) {
        val enc = URLEncoder.encode(img, CHARSET_UTF_8)
        openOrSwitchToUrl(
            "https://lens.google.com/uploadbyurl?url=$enc",
            title = "Search by image",
            forceNewTab = true,
        )
    }

    /**
     * Handles the image-opening context menu actions.
     * @param actionId the menu action id.
     * @param img the image url, may be blank.
     */
    private fun handleImageOpenMenuAction(actionId: String, img: String?) {
        if (img.isNullOrBlank()) {
            return
        }
        when (actionId) {
            MENU_ACTION_VIEW_IMAGE, MENU_ACTION_PICTURE_MODE -> {
                openOrSwitchToUrl(img, title = "Gambar", forceNewTab = true)
            }

            MENU_ACTION_DOWNLOAD_IMAGE, MENU_ACTION_SAVE_IMAGE -> {
                onDownloadRequested(img, "", "", "image/*")
            }

            MENU_ACTION_SEARCH_IMAGE -> {
                searchImageByUrl(img)
            }
        }
    }

    /**
     * Marks the context menu image or link host as an ad.
     * @param img the image url, may be null.
     * @param link the link url, may be null.
     */
    private fun markAdFromContextMenu(img: String?, link: String?) {
        val adHost = UrlHelper.extractDomain(img ?: link ?: "")
        if (adHost.isNotBlank()) {
            addCustomAdFilter("||$adHost^")
        } else {
            startMarkAsAd()
        }
    }

    /**
     * Handles the image-sharing context menu actions.
     * @param context the context for clipboard and share intents.
     * @param actionId the menu action id.
     * @param img the image url, may be null.
     * @param link the link url, may be null.
     */
    private fun handleImageShareMenuAction(
        context: Context,
        actionId: String,
        img: String? = null,
        link: String? = null,
    ) {
        when (actionId) {
            MENU_ACTION_COPY_IMAGE -> {
                if (!img.isNullOrBlank()) {
                    copyTextToClipboard(context, "URL gambar", img)
                }
            }

            MENU_ACTION_SHARE_IMAGE -> {
                if (!img.isNullOrBlank()) {
                    shareRawText(context, img, "Bagikan gambar")
                }
            }

            MENU_ACTION_MARK_AD -> {
                markAdFromContextMenu(img, link)
            }
        }
    }

    /**
     * Handles the page-level context menu actions.
     * @param actionId the menu action id.
     */
    private fun handlePageMenuAction(actionId: String) {
        when (actionId) {
            "reload_page" -> {
                reloadActiveTab()
            }

            "bookmark_page" -> {
                addActiveTabToBookmarks(asFavorite = false)
            }

            "reader_mode" -> {
                openReaderMode()
            }

            "page_info" -> {
                openPageInfoSheet()
            }

            "select_text" -> {
                webViewPool?.enableNextNativeTextSelection()
                showToast("Tahan teks pada halaman sekarang untuk memilih.")
            }
        }
    }

    /**
     * Resolves the text shared from a context menu target.
     * @param target the context menu target.
     * @param pageUrl the page url, may be null.
     */
    private fun contextMenuShareText(target: WebContextMenuTarget, pageUrl: String?): String =
        target.linkUrl ?: target.imageUrl ?: pageUrl.orEmpty()

    /**
     * Handles the page copy and share context menu actions.
     * @param context the context for clipboard and share intents.
     * @param actionId the menu action id.
     * @param target the context menu target.
     * @param pageUrl the page url, may be null.
     */
    private fun handlePageCopyShareMenuAction(
        context: Context,
        actionId: String,
        target: WebContextMenuTarget,
        pageUrl: String? = null,
    ) {
        when (actionId) {
            "copy_page_url" -> {
                if (!pageUrl.isNullOrBlank()) {
                    copyTextToClipboard(context, "URL halaman", pageUrl)
                }
            }

            "copy_text" -> {
                if (!target.extraText.isNullOrBlank()) {
                    copyTextToClipboard(context, "Teks", target.extraText)
                }
            }

            "share" -> {
                shareRawText(context, contextMenuShareText(target, pageUrl), "Bagikan")
            }
        }
    }

    /**
     * Resolves the page url of a context menu target.
     * @param target the context menu target.
     */
    private fun contextMenuPageUrl(target: WebContextMenuTarget): String? = target.pageUrl ?: activeTab.value?.url

    /**
     * Applies the context menu action.
     */
    public fun handleContextMenuAction(
        context: Context,
        actionId: String,
        target: WebContextMenuTarget,
    ) {
        val pageUrl = contextMenuPageUrl(target)
        when (actionId) {
            in LINK_MENU_ACTIONS -> {
                handleLinkContextMenuAction(context, actionId, target)
            }

            in IMAGE_MENU_ACTIONS -> {
                handleImageContextMenuAction(context, actionId, target)
            }

            in PAGE_MENU_ACTIONS -> {
                handlePageMenuAction(actionId)
            }

            in PAGE_COPY_SHARE_MENU_ACTIONS -> {
                handlePageCopyShareMenuAction(context, actionId, target, pageUrl)
            }
        }
    }

    /** Handles context-menu actions that operate on the target link. */
    private fun handleLinkContextMenuAction(
        context: Context,
        actionId: String,
        target: WebContextMenuTarget,
    ) {
        val link = target.linkUrl
        when (actionId) {
            in LINK_OPEN_MENU_ACTIONS -> {
                handleLinkOpenMenuAction(context, actionId, link)
            }

            in LINK_COPY_MENU_ACTIONS -> {
                handleLinkCopyMenuAction(context, actionId, link, target.extraText)
            }
        }
    }

    /** Handles context-menu actions that operate on the target image. */
    private fun handleImageContextMenuAction(
        context: Context,
        actionId: String,
        target: WebContextMenuTarget,
    ) {
        val img = target.imageUrl
        when (actionId) {
            in IMAGE_OPEN_MENU_ACTIONS -> {
                handleImageOpenMenuAction(actionId, img)
            }

            in IMAGE_SHARE_MENU_ACTIONS -> {
                handleImageShareMenuAction(context, actionId, img, target.linkUrl)
            }
        }
    }

    private fun shareRawText(
        context: Context,
        text: String,
        title: String,
    ) {
        if (text.isBlank()) {
            return
        }
        runCatching {
            val i =
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
            context.startActivity(
                Intent.createChooser(i, title).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        }
    }

    /**
     * Updates the reader custom css.
     * @param css the css.
     */
    public fun updateReaderCustomCss(css: String) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(readerCustomCss = css) }
        }
        showToast(
            if (css.isBlank()) {
                "Custom CSS direset."
            } else {
                "Custom reader CSS disimpan."
            },
        )
    }

    override fun onCleared() {
        runCatching { pendingFilePathCallback?.onReceiveValue(null) }
        pendingFilePathCallback = null
        _customVideoView.value = null
        readAloudEngine.shutdown()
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
