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
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.network.AdBlockerEngine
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

    private fun flushNetworkBuffers() {
        /**
         * The logs snapshot of the browser view model.
         */
        val logsSnapshot: List<NetworkLogEntry>?
        /**
         * The sniffed snapshot of the browser view model.
         */
        val sniffedSnapshot: List<SniffedResource>?
        /**
         * The blocked delta of the browser view model.
         */
        val blockedDelta: Long
        /**
         * The tab deltas of the browser view model.
         */
        val tabDeltas: Map<Long, Int>
        synchronized(networkLock) {
            logsSnapshot =
                if (networkDirty) {
                    networkDirty = false
                    networkLogBuffer.toList()
                } else {
                    null
                }
            sniffedSnapshot =
                if (sniffedDirty) {
                    sniffedDirty = false
                    sniffedBuffer.toList()
                } else {
                    null
                }
            blockedDelta = pendingBlockedDelta
            pendingBlockedDelta = 0L
            tabDeltas =
                if (pendingTabBlockedDelta.isNotEmpty()) {
                    val copy = pendingTabBlockedDelta.toMap()
                    pendingTabBlockedDelta.clear()
                    copy
                } else {
                    emptyMap()
                }
        }
        if (logsSnapshot != null) {
            _networkLogs.value = logsSnapshot
        }
        if (sniffedSnapshot != null) {
            _sniffedResources.value = sniffedSnapshot
        }
        if (blockedDelta > 0L) {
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

            if (!cfg.searchSuggestionsEnabled) {
                return@combine emptyList()
            }

            val result = mutableListOf<SuggestionItem>()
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
            val active = activeTab.value
            val willBeIncognito = active?.isIncognito ?: _pendingIncognito.value
            val queryToRecord = item.queryText?.trim()?.takeIf { it.isNotEmpty() }
            if (!willBeIncognito && queryToRecord != null) {
                viewModelScope.launch { repository.recordSearchQuery(queryToRecord) }
            }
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
        if (_isRightSidebarOpen.value &&
            _rightSidebarForceTabs.value == forceTabs &&
            _rightSidebarForceHistory.value == forceHistory
        ) {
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
            repository.updateSettings { cfg ->
                val newId = System.currentTimeMillis()
                val resolvedName = name.trim().ifBlank { "Group ${cfg.tabGroups.size + 1}" }
                val stripped =
                    if (initialTabId != null) {
                        cfg.tabGroups.mapNotNull { g ->
                            val next = g.memberTabIds.filterNot { it == initialTabId }
                            if (next.isEmpty()) {
                                null
                            } else {
                                g.copy(memberTabIds = next)
                            }
                        }
                    } else {
                        cfg.tabGroups
                    }
                val newGroup =
                    TabGroup(
                        id = newId,
                        name = resolvedName,
                        colorHex = colorHex,
                        memberTabIds =
                            if (initialTabId != null) {
                                listOf(initialTabId)
                            } else {
                                emptyList()
                            },
                        isCollapsed = false,
                    )
                cfg.copy(tabGroups = stripped + newGroup)
            }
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
                val updated =
                    cfg.tabGroups.mapNotNull { g ->
                        if (tabId !in g.memberTabIds) {
                            g
                        } else {
                            val next = g.memberTabIds.filterNot { it == tabId }
                            if (next.isEmpty()) {
                                null
                            } else {
                                g.copy(memberTabIds = next)
                            }
                        }
                    }
                cfg.copy(tabGroups = updated)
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
     * Applies the tab drop on tab.
     * @param draggedTabId the dragged tab id.
     * @param targetTabId the target tab id.
     */
    public fun handleTabDropOnTab(draggedTabId: Long, targetTabId: Long) {
        if (draggedTabId == targetTabId) {
            return
        }
        val dragged = _tabs.value.firstOrNull { it.id == draggedTabId } ?: return
        val target = _tabs.value.firstOrNull { it.id == targetTabId } ?: return
        if (dragged.isIncognito || target.isIncognito) {
            return
        }

        viewModelScope.launch {
            repository.updateSettings { cfg ->
                val targetGroup = cfg.tabGroups.firstOrNull { targetTabId in it.memberTabIds }
                val draggedGroup = cfg.tabGroups.firstOrNull { draggedTabId in it.memberTabIds }
                when {
                    targetGroup != null -> {
                        val updated =
                            cfg.tabGroups.mapNotNull { g ->
                                val withoutDragged = g.memberTabIds.filterNot { it == draggedTabId }
                                when {
                                    g.id == targetGroup.id -> {
                                        g.copy(
                                            memberTabIds = withoutDragged + draggedTabId,
                                            isCollapsed = false,
                                        )
                                    }

                                    withoutDragged.isEmpty() -> {
                                        null
                                    }

                                    else -> {
                                        g.copy(memberTabIds = withoutDragged)
                                    }
                                }
                            }
                        cfg.copy(tabGroups = updated)
                    }

                    draggedGroup != null -> {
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
                        cfg.copy(tabGroups = updated)
                    }

                    else -> {
                        val newGroup =
                            TabGroup(
                                id = System.currentTimeMillis(),
                                name = "Group ${cfg.tabGroups.size + 1}",
                                colorHex = ACCENT_COLOR_HEX,
                                memberTabIds = listOf(targetTabId, draggedTabId),
                                isCollapsed = false,
                            )
                        cfg.copy(tabGroups = cfg.tabGroups + newGroup)
                    }
                }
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
        val currentTabs = _tabs.value.toMutableList()
        val fromIdx = currentTabs.indexOfFirst { it.id == draggedTabId }
        if (fromIdx < 0) {
            return
        }
        val draggedTab = currentTabs.removeAt(fromIdx)
        val toIdx =
            if (targetTabId != null) {
                currentTabs.indexOfFirst { it.id == targetTabId }.let {
                    if (it >= 0) {
                        it
                    } else {
                        currentTabs.size
                    }
                }
            } else {
                currentTabs.size
            }
        currentTabs.add(toIdx.coerceIn(0, currentTabs.size), draggedTab)
        _tabs.value = currentTabs
        persistTabs()

        if (!draggedTab.isIncognito) {
            viewModelScope.launch {
                repository.updateSettings { cfg ->
                    val updatedGroups =
                        cfg.tabGroups.mapNotNull { g ->
                            val without = g.memberTabIds.filterNot { it == draggedTabId }.toMutableList()
                            if (targetGroupId != null && g.id == targetGroupId) {
                                val insertAt =
                                    if (targetTabId != null) {
                                        without.indexOf(targetTabId).let {
                                            if (it >= 0) {
                                                it
                                            } else {
                                                without.size
                                            }
                                        }
                                    } else {
                                        without.size
                                    }
                                without.add(insertAt, draggedTabId)
                                g.copy(memberTabIds = without, isCollapsed = false)
                            } else if (without.isEmpty()) {
                                null
                            } else {
                                g.copy(memberTabIds = without)
                            }
                        }
                    cfg.copy(tabGroups = updatedGroups)
                }
            }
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
        if (_tabThumbnails.value.containsKey(tabId)) {
            return
        }
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        if (tab.isHomepage) {
            return
        }
        val bmp = webViewPool?.captureTabThumbnail(tabId) ?: return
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
        _morphStack.value =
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
        if (target != MorphSheet.Menu && target != MorphSheet.Settings) {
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
        if (sheet == MorphSheet.Settings || sheet == MorphSheet.Menu || sheet == MorphSheet.Tabs) {
            refreshCacheSize()
        }
        _morphStack.value = current + sheet
        isPillExpanded = true
    }

    /**
     * Performs the pop morph operation.
     */
    public fun popMorph() {
        val current = _morphStack.value
        if (current.isNotEmpty()) {
            val topSheet = current.lastOrNull()
            if (topSheet == MorphSheet.Menu || topSheet == MorphSheet.Settings) {
                if (_menuSheetAnchor.value == MenuSheetAnchor.Expanded) {
                    _menuLowerToHalfTrigger.value += 1
                    return
                }
                if (current.size == 1) {
                    _menuDismissTrigger.value += 1
                    return
                }
            }
            val next = current.dropLast(1)
            _morphStack.value = next
            isPillExpanded = next.isNotEmpty()
            if (next.isEmpty()) {
                _menuSheetAnchor.value = MenuSheetAnchor.Half
            }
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

    private fun restoreTabsOnStartup() {
        viewModelScope.launch {
            val saved = repository.getSavedTabsSnapshot()
            val prefs = repository.getAppPreferencesSnapshot()
            if (saved.isNotEmpty()) {
                val restored =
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
                _tabs.value = restored
                val preferredId =
                    saved.firstOrNull { it.isActive }?.id
                        ?: prefs.lastActiveTabId?.takeIf { id -> restored.any { it.id == id } }
                        ?: restored.first().id
                _activeTabId.value = preferredId
                val validNormalIds = restored.filter { !it.isIncognito }.map { it.id }.toSet()
                viewModelScope.launch {
                    repository.updateSettings { cfg ->
                        val cleaned =
                            cfg.tabGroups.mapNotNull { g ->
                                val members = g.memberTabIds.filter { it in validNormalIds }
                                if (members.isEmpty()) {
                                    null
                                } else {
                                    g.copy(memberTabIds = members)
                                }
                            }
                        if (cleaned == cfg.tabGroups) {
                            cfg
                        } else {
                            cfg.copy(tabGroups = cleaned)
                        }
                    }
                }
                viewModelScope.launch(Dispatchers.IO) {
                    val app = getApplication<Application>()
                    val loaded = HashMap<Long, Bitmap>()
                    restored.forEach { t ->
                        if (!t.isIncognito && !t.isHomepage && t.domain.isNotBlank()) {
                            FaviconCache.loadOrNull(app, t.domain)?.let { bmp ->
                                loaded[t.id] = bmp
                            }
                        }
                    }
                    if (loaded.isNotEmpty()) {
                        _tabFavicons.value = _tabFavicons.value + loaded
                    }
                }
            } else {
                val cfg = repository.getSettingsSnapshot()
                val initialId = nextTabId()
                val initial = createInitialTab(initialId, cfg)
                _tabs.value = listOf(initial)
                _activeTabId.value = initialId
                persistTabs()
            }
        }
    }

    private fun createInitialTab(
        id: Long,
        cfg: NoxSettings,
        incognito: Boolean = false,
    ): BrowserTab =
        when (cfg.homepageMode) {
            HomepageMode.WEBPAGE -> {
                val url = cfg.customHomepageUrl.ifBlank { "https://developer.android.com" }
                val dom = UrlHelper.extractDomain(url)
                BrowserTab(
                    id = id,
                    title = dom,
                    url = url,
                    domain = dom,
                    isHomepage = false,
                    isIncognito = incognito,
                    isDesktopSite = cfg.desktopSiteGlobal,
                )
            }

            HomepageMode.BLANK -> {
                BrowserTab(
                    id = id,
                    title = "Blank page",
                    url = "about:blank",
                    domain = "nox.",
                    isHomepage = true,
                    isIncognito = incognito,
                    isDesktopSite = cfg.desktopSiteGlobal,
                )
            }

            else -> {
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
            }
        }

    private fun persistTabs() {
        viewModelScope.launch {
            tabsPersistMutex.withLock {
                val currentList = _tabs.value
                val activeId = _activeTabId.value
                val entities =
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
     * Opens the or switch to url.
     */
    public fun openOrSwitchToUrl(
        url: String,
        title: String? = null,
        forceNewTab: Boolean = false,
    ) {
        val cleanUrl =
            if (url.startsWith("http://") || url.startsWith("https://")) {
                url
            } else {
                "https://$url"
            }
        val dom = UrlHelper.extractDomain(cleanUrl)

        val incognitoMode = _pendingIncognito.value
        if (!forceNewTab) {
            val exactMatch =
                _tabs.value.firstOrNull {
                    !it.isHomepage && it.url == cleanUrl && it.isIncognito == incognitoMode
                }
            if (exactMatch != null) {
                _activeTabId.value = exactMatch.id
                _isEditingAddress.value = false
                _toolbarsHidden.value = false
                collapsePillPanel()
                persistTabs()
                _navigateEvent.value = NoxRoute.Browser
                return
            }
            val sameDomain =
                _tabs.value.firstOrNull {
                    !it.isHomepage && it.domain == dom && it.isIncognito == incognitoMode
                }
            if (sameDomain != null) {
                _activeTabId.value = sameDomain.id
                loadUrlInTab(sameDomain.id, cleanUrl, title ?: dom)
                _isEditingAddress.value = false
                _toolbarsHidden.value = false
                collapsePillPanel()
                persistTabs()
                _navigateEvent.value = NoxRoute.Browser
                return
            }
        }

        val current = activeTab.value
        if (!forceNewTab && current != null && current.isHomepage && current.isIncognito == incognitoMode) {
            loadUrlInTab(current.id, cleanUrl, title ?: dom)
            _isEditingAddress.value = false
            _toolbarsHidden.value = false
            collapsePillPanel()
            _navigateEvent.value = NoxRoute.Browser
            return
        }

        val newTab =
            BrowserTab(
                id = nextTabId(),
                title = title ?: dom,
                url = cleanUrl,
                domain = dom,
                isHomepage = false,
                isIncognito = incognitoMode,
                isDesktopSite = settings.value.desktopSiteGlobal,
                isLoading = true,
                progress = 10,
            )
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

        if (resolved.isSearch && !resolved.searchQuery.isNullOrBlank()) {
            val active = activeTab.value
            val willBeIncognito = active?.isIncognito ?: _pendingIncognito.value
            if (!willBeIncognito) {
                viewModelScope.launch { repository.recordSearchQuery(resolved.searchQuery) }
            }
        }

        val current = activeTab.value
        val targetId =
            if (current == null) {
                val id = nextTabId()
                val tab =
                    BrowserTab(
                        id = id,
                        title = UrlHelper.extractDomain(resolved.url),
                        url = resolved.url,
                        domain = UrlHelper.extractDomain(resolved.url),
                        isHomepage = false,
                        isIncognito = _pendingIncognito.value,
                        isDesktopSite = cfg.desktopSiteGlobal,
                    )
                _tabs.value = listOf(tab)
                _activeTabId.value = id
                id
            } else {
                current.id
            }

        loadUrlInTab(targetId, resolved.url, UrlHelper.extractDomain(resolved.url))
        _isEditingAddress.value = false
        _isExpandedUrl.value = false
        _toolbarsHidden.value = false
        collapsePillPanel()
        _navigateEvent.value = NoxRoute.Browser
    }

    private fun loadUrlInTab(
        tabId: Long,
        url: String,
        fallbackTitle: String,
    ) {
        val dom = UrlHelper.extractDomain(url)
        /**
         * The target tab of the browser view model.
         */
        var targetTab: BrowserTab? = null
        _tabs.value =
            _tabs.value.map { tab ->
                if (tab.id == tabId) {
                    val updated =
                        tab.copy(
                            url = url,
                            domain = dom,
                            title = fallbackTitle,
                            isHomepage = false,
                            isLoading = true,
                            progress = 15,
                            errorMessage = null,
                        )
                    targetTab = updated
                    updated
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
        _addressInput.value =
            if (current != null && !current.isHomepage && current.url.isNotBlank()) {
                current.url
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
    }

    /**
     * Performs the navigate forward in tab operation.
     */
    public fun navigateForwardInTab() {
        val tab = activeTab.value ?: return
        if (tab.isHomepage) {
            if (tab.url.isNotBlank()) {
                val withoutReload = settings.value.effectiveSiteConfigFor(tab.domain).goBackWithoutReloading
                val hasExistingWebView = webViewPool?.hasWebView(tab.id) == true
                /**
                 * The updated tab of the browser view model.
                 */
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
                persistTabs()
                if (!hasExistingWebView) {
                    updatedTab?.let { webViewPool?.loadUrl(it, tab.url, effectiveSettings()) }
                } else if (!withoutReload) {
                    webViewPool?.reload(tab.id)
                }
            }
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
                val tab = activeTab.value
                if (tab != null) {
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
        if (target.isIncognito) {
            if (lastClosedTab?.tab?.id == tabId) {
                lastClosedTab = null
            }
            purgeIncognitoSessionTraces(setOf(tabId))
        } else {
            lastClosedTab = ClosedTabSnapshot(target, index)
        }
        _tabs.value = remaining
        if (_activeTabId.value == tabId) {
            _activeTabId.value = remaining.getOrNull(index.coerceAtMost(remaining.lastIndex))?.id
        }
        _tabFavicons.value = _tabFavicons.value - tabId
        _tabThumbnails.value = _tabThumbnails.value - tabId
        if (!target.isIncognito) {
            viewModelScope.launch {
                repository.updateSettings { cfg ->
                    val updatedGroups =
                        cfg.tabGroups.mapNotNull { g ->
                            if (tabId !in g.memberTabIds) {
                                g
                            } else {
                                val nextMembers = g.memberTabIds.filterNot { it == tabId }
                                if (nextMembers.isEmpty()) {
                                    null
                                } else {
                                    g.copy(memberTabIds = nextMembers)
                                }
                            }
                        }
                    if (updatedGroups == cfg.tabGroups) {
                        cfg
                    } else {
                        cfg.copy(tabGroups = updatedGroups)
                    }
                }
            }
        }
        webViewPool?.destroyTab(
            tabId = tabId,
            clearPrivacyData = target.isIncognito,
            clearSharedStorageAndCookies = target.isIncognito && remaining.none { !it.isIncognito },
        )
        synchronized(networkLock) {
            if (tabBlockedCounts.value.containsKey(tabId)) {
                tabBlockedCounts.value = tabBlockedCounts.value - tabId
            }
        }
        persistTabs()

        if (target.isIncognito) {
            refreshCacheSize(delayMs = 150L)
            showToast("Tab Incognito ditutup. Cache & riwayat dibersihkan.")
        } else if (settings.value.showUndoCloseTabToast) {
            showToast("Tab ditutup.", canUndo = true)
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
        current.forEachIndexed { idx, tab ->
            webViewPool?.destroyTab(
                tabId = tab.id,
                clearPrivacyData = tab.isIncognito,
                clearSharedStorageAndCookies = hadIncognito && idx == current.lastIndex,
            )
        }
        lastClosedTab = null
        _tabs.value = emptyList()
        _activeTabId.value = null
        _isEditingAddress.value = false
        _isFindOpen.value = false
        _viewSourceHtml.value = null
        _readerContent.value = null
        synchronized(networkLock) {
            tabBlockedCounts.value = emptyMap()
        }
        persistTabs()
        if (hadIncognito) {
            refreshCacheSize(delayMs = 150L)
            showToast("Semua tab ditutup. Cache & riwayat Incognito dibersihkan.")
        } else {
            showToast("Semua tab ditutup.")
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
        incognitoTabs.forEachIndexed { idx, tab ->
            webViewPool?.destroyTab(
                tabId = tab.id,
                clearPrivacyData = true,
                clearSharedStorageAndCookies = noNormalTabsLeft && idx == incognitoTabs.lastIndex,
            )
        }
        _tabs.value = remaining
        if (_activeTabId.value in incognitoIds) {
            _activeTabId.value = remaining.lastOrNull()?.id
        }
        _isEditingAddress.value = false
        _isFindOpen.value = false
        _viewSourceHtml.value = null
        _readerContent.value = null
        synchronized(networkLock) {
            tabBlockedCounts.value = emptyMap()
        }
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
        val tab = activeTab.value
        if (tab == null || tab.isHomepage || tab.url.isBlank()) {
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
        val tab = activeTab.value
        if (tab == null || tab.isHomepage || tab.url.isBlank()) {
            showToast("Buka halaman web terlebih dahulu.")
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
     * Inserts the active tab to bookmarks.
     * @param asFavorite the as favorite.
     */
    public fun addActiveTabToBookmarks(asFavorite: Boolean = false) {
        val tab = activeTab.value ?: return
        if (tab.isHomepage || tab.url.isBlank()) {
            showToast("Buka halaman web terlebih dahulu.")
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
            if (asFavorite) {
                showToast(
                    if (inserted) {
                        "Ditambahkan ke Favorit."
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
    }

    /**
     * Toggles the bookmark for active tab.
     */
    public fun toggleBookmarkForActiveTab() {
        val tab = activeTab.value ?: return
        if (tab.isHomepage || tab.url.isBlank()) {
            showToast("Buka halaman web terlebih dahulu.")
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
            showToast("Buka halaman web terlebih dahulu.")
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
                    "Ditambahkan ke Favorit."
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
                    "Ditambahkan ke Favorit."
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
     * Performs the export bookmarks to uri operation.
     * @param context the context.
     * @param uri the uri.
     */
    public fun exportBookmarksToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val exportedCount =
                withGlobalLoading("Mengekspor bookmark…") {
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
                }
            when {
                exportedCount == null -> showToast("Gagal mengekspor bookmark.")
                exportedCount == 0 -> showToast("File cadangan dibuat (0 bookmark).")
                else -> showToast("Berhasil mengekspor $exportedCount bookmark ke JSON.")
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
                        null
                    } else {
                        withContext(Dispatchers.IO) {
                            repository.importBookmarksJson(raw)
                        }
                    }
                }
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
                            if (result.updatedTags > 0) { add("${result.updatedTags} tag diperbarui") }
                            if (result.skippedDuplicates > 0) { add("${result.skippedDuplicates} duplikat dilewati") }
                        }
                    showToast("Import selesai: ${parts.joinToString(", ")}.")
                }
            }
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
            return
        }
        _pendingReaderConfirm.value = false
        _isLoadingReader.value = true
        webViewPool?.extractReaderContent(tab.id) { content ->
            _isLoadingReader.value = false
            _readerContent.value = content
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
            if (skipWebViewFolder && child.name.equals("WebView", ignoreCase = true)) {
                return@forEach
            }
            runCatching { child.deleteRecursively() }
        }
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
            val app = getApplication<Application>()
            deleteDirChildrenSafely(app.cacheDir, skipWebViewFolder = hasActiveWebViews)
            deleteDirChildrenSafely(app.codeCacheDir, skipWebViewFolder = hasActiveWebViews)
            deleteDirChildrenSafely(app.externalCacheDir, skipWebViewFolder = false)
            delay(CACHE_CLEAR_SETTLE_DELAY_MS)
            _cacheSizeMb.value = calculateCacheSizeMb()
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
        val current = _toastState.value
        if (current != null && current.message == cleanMessage && current.canUndo == canUndo) {
            return
        }
        val lastShownAt = recentToastTimestamps[cleanMessage]
        if (lastShownAt != null && (now - lastShownAt) < TOAST_DEBOUNCE_MS) {
            return
        }
        if (recentToastTimestamps.size > MAX_RECENT_TOASTS) {
            recentToastTimestamps.entries.removeAll { (_, ts) -> (now - ts) >= TOAST_DEBOUNCE_MS }
        }
        recentToastTimestamps[cleanMessage] = now

        toastJob?.cancel()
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
            val savedPath =
                runCatching {
                    val dest = java.io.File(context.filesDir, "home_background_${System.currentTimeMillis()}.jpg")
                    context.filesDir
                        .listFiles()
                        ?.filter { it.name.startsWith("home_background_") && it != dest }
                        ?.forEach { it.delete() }
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().use { output -> input.copyTo(output) }
                    } ?: return@runCatching null
                    dest.absolutePath
                }.getOrNull()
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
     * Inserts the custom user agent.
     * @param nameAndUa the name and ua.
     */
    public fun addCustomUserAgent(nameAndUa: String) {
        val trimmed = nameAndUa.trim()
        if (trimmed.isEmpty()) {
            showToast("Isi dulu user-agent kustom.")
            return
        }
        val label =
            if (trimmed.length >
                MAX_USER_AGENT_LABEL_LENGTH
            ) {
                trimmed.take(MAX_USER_AGENT_LABEL_LENGTH) + "…"
            } else {
                trimmed
            }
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
     * Performs the move menu item operation.
     * @param item the item.
     * @param up the up.
     */
    public fun moveMenuItem(item: String, up: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { cfg ->
                val list = cfg.activeMenuItems.toMutableList()
                val idx = list.indexOf(item)
                if (idx < 0) {
                    return@updateSettings cfg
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
                cfg.copy(activeMenuItems = list)
            }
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
     * Applies the dns settings.
     * @param provider the provider.
     * @param customUrl the custom url.
     */
    public fun applyDnsSettings(provider: DnsProviderMode, customUrl: String) {
        val cleanUrl = customUrl.trim()
        if (provider == DnsProviderMode.CUSTOM && !cleanUrl.startsWith("https://", ignoreCase = true)) {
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
        val message =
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
        showToast(message)
    }

    /**
     * Performs the test dns resolution operation.
     */
    public fun testDnsResolution(
        domainInput: String,
        provider: DnsProviderMode,
        customUrl: String,
    ) {
        val domain =
            domainInput
                .trim()
                .removePrefix("https://")
                .removePrefix("http://")
                .substringBefore("/")
        if (domain.isEmpty()) {
            _dnsTestState.value = DnsTestState(error = "Masukkan nama domain untuk diuji.")
            return
        }
        val endpoint = provider.resolveEndpoint(customUrl)
        if (provider == DnsProviderMode.CUSTOM && !endpoint.startsWith("https://", ignoreCase = true)) {
            _dnsTestState.value =
                DnsTestState(
                    domain = domain,
                    error = "URL DoH kustom harus diawali https://",
                )
            return
        }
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
            result
                .onSuccess { res ->
                    _dnsTestState.value =
                        DnsTestState(
                            isLoading = false,
                            domain = domain,
                            addresses = res.addresses,
                            latencyMs = res.latencyMs,
                            endpointLabel = provider.displayName,
                        )
                }.onFailure { err ->
                    _dnsTestState.value =
                        DnsTestState(
                            isLoading = false,
                            domain = domain,
                            endpointLabel = provider.displayName,
                            error = err.message ?: "Gagal melakukan resolusi DNS.",
                        )
                }
        }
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
    override fun onPageStarted(tabId: Long, url: String) {
        if (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) {
            synchronized(networkLock) {
                if (tabBlockedCounts.value[tabId] != 0) {
                    tabBlockedCounts.value = tabBlockedCounts.value.toMutableMap().apply { put(tabId, 0) }
                }
            }
        }
        val dom = UrlHelper.extractDomain(url)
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
        if (dom.isNotBlank()) {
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
    }

    override fun onPageFinished(
        tabId: Long,
        url: String,
        title: String,
        canGoBack: Boolean,
        canGoForward: Boolean,
    ) {
        val dom = UrlHelper.extractDomain(url)
        var tabIsIncognito = false
        _tabs.value =
            _tabs.value.map { tab ->
                if (tab.id == tabId) {
                    tabIsIncognito = tab.isIncognito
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
                } else {
                    tab
                }
            }
        persistTabs()
        if (!tabIsIncognito &&
            url.isNotBlank() &&
            (url != lastRecordedHistoryUrl || (title.isNotBlank() && title != dom && title != url))
        ) {
            lastRecordedHistoryUrl = url
            viewModelScope.launch {
                repository.recordHistory(title = title, url = url, domain = dom)
            }
        }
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

    override fun onDownloadRequested(
        url: String,
        userAgent: String,
        contentDisposition: String,
        mimeType: String,
    ) {
        val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
        val app = getApplication<Application>()
        val customTreeUriStr = settings.value.downloadLocationTreeUri

        if (customTreeUriStr.isNotBlank()) {
            viewModelScope.launch {
                val rowId = repository.recordDownload(fileName, url, mimeType, -1L)
                showToast("Mengunduh $fileName")
                val bytesWritten =
                    withContext(Dispatchers.IO) {
                        runCatching {
                            val treeUri = Uri.parse(customTreeUriStr)
                            val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
                            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
                            val resolvedMime = mimeType.ifBlank { "application/octet-stream" }
                            val destUri =
                                DocumentsContract.createDocument(
                                    app.contentResolver,
                                    parentDocUri,
                                    resolvedMime,
                                    fileName,
                                ) ?: error("Could not create document in chosen folder")

                            val conn =
                                (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
                                    instanceFollowRedirects = true
                                    connectTimeout = DOWNLOAD_CONNECT_TIMEOUT_MS
                                    readTimeout = DOWNLOAD_READ_TIMEOUT_MS
                                    if (userAgent.isNotBlank()) {
                                        setRequestProperty("User-Agent", userAgent)
                                    }
                                    val cookie = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
                                    if (!cookie.isNullOrBlank()) {
                                        setRequestProperty("Cookie", cookie)
                                    }
                                }
                            try {
                                val code = conn.responseCode
                                if (code !in HTTP_SUCCESS_MIN..HTTP_SUCCESS_MAX) {
                                    error("HTTP $code")
                                }
                                var total = 0L
                                conn.inputStream.use { input ->
                                    app.contentResolver.openOutputStream(destUri)?.use { output ->
                                        val buf = ByteArray(DOWNLOAD_BUFFER_SIZE)
                                        while (true) {
                                            val read = input.read(buf)
                                            if (read <= 0) {
                                                break
                                            }
                                            output.write(buf, 0, read)
                                            total += read
                                        }
                                        output.flush()
                                    } ?: error("Could not open output stream")
                                }
                                total
                            } finally {
                                conn.disconnect()
                            }
                        }.getOrNull()
                    }
                if (bytesWritten != null) {
                    repository.updateDownloadStatus(rowId, "Selesai", bytesWritten)
                    showToast("Selesai: $fileName")
                } else {
                    repository.updateDownloadStatus(rowId, "Gagal", 0L)
                    showToast("Gagal menyimpan $fileName ke folder pilihan")
                }
            }
            return
        }

        val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val sysId =
            runCatching {
                val req =
                    DownloadManager.Request(Uri.parse(url)).apply {
                        setTitle(fileName)
                        setDescription("Nox Download")
                        setMimeType(mimeType)
                        if (userAgent.isNotBlank()) {
                            addRequestHeader("User-Agent", userAgent)
                        }
                        setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                        setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                    }
                dm.enqueue(req)
            }.getOrDefault(-1L)

        viewModelScope.launch {
            val rowId = repository.recordDownload(fileName, url, mimeType, sysId)
            if (sysId >= 0) {
                showToast("Mengunduh $fileName")
                withContext(Dispatchers.IO) {
                    val query = DownloadManager.Query().setFilterById(sysId)
                    var attempts = 0
                    while (attempts < MAX_DOWNLOAD_STATUS_ATTEMPTS) {
                        attempts++
                        delay(DOWNLOAD_STATUS_POLL_DELAY_MS)
                        var done = false
                        dm.query(query)?.use { cursor ->
                            if (cursor.moveToFirst()) {
                                val statusCol = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                                val totalCol = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                                val status =
                                    if (statusCol >=
                                        0
                                    ) {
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
                                when (status) {
                                    DownloadManager.STATUS_SUCCESSFUL -> {
                                        repository.updateDownloadStatus(rowId, "Selesai", totalBytes)
                                        done = true
                                    }

                                    DownloadManager.STATUS_FAILED -> {
                                        repository.updateDownloadStatus(rowId, "Gagal", totalBytes)
                                        done = true
                                    }

                                    DownloadManager.STATUS_PAUSED -> {
                                        repository.updateDownloadStatus(rowId, "Dijeda", totalBytes)
                                    }

                                    else -> {
                                        if (totalBytes > 0L) {
                                            repository.updateDownloadStatus(rowId, "Mengunduh", totalBytes)
                                        }
                                    }
                                }
                            } else {
                                done = true
                            }
                        } ?: break
                        if (done) {
                            break
                        }
                    }
                }
            } else {
                repository.updateDownloadStatus(rowId, "Gagal", 0L)
                showToast("Gagal memulai unduhan $fileName")
            }
        }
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
        if (settings.value.autoHideToolbars &&
            !_isEditingAddress.value &&
            !_isFindOpen.value &&
            !isPillExpanded &&
            !_isGameMode.value
        ) {
            _toolbarsHidden.value = scrollingDown
        } else if (!settings.value.autoHideToolbars) {
            _toolbarsHidden.value = false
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
        synchronized(networkLock) {
            networkLogBuffer.addFirst(entry)
            if (networkLogBuffer.size > NETWORK_LOG_BUFFER_CAPACITY) {
                networkLogBuffer.removeLast()
            }
            networkDirty = true
            if (blocked) {
                pendingBlockedDelta += 1L
                pendingTabBlockedDelta[tabId] = (pendingTabBlockedDelta[tabId] ?: 0) + 1
            }
        }
        scheduleNetworkFlush()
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
            sniffedBuffer.addFirst(item)
            if (sniffedBuffer.size > SNIFFED_BUFFER_CAPACITY) {
                sniffedBuffer.removeLast()
            }
            sniffedDirty = true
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
        if (activeTab.value?.isIncognito == true) {
            return
        }
        val cfg = settings.value
        if (!cfg.offerToSavePasswords) {
            return
        }
        if (domain.lowercase() in cfg.neverSavePasswordDomains.map { it.lowercase() }) {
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
            _pendingPopupRequest.value =
                PendingPopupRequest(
                    sourceTabId = sourceTabId,
                    isIncognito = isIncognito,
                    url = clean,
                )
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
                onResult = { _ ->
                    val finalGranted =
                        grantedResources.filter { res ->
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
                        }
                    if (finalGranted.isNotEmpty()) {
                        runCatching { request.grant(finalGranted.toTypedArray()) }
                    } else {
                        runCatching { request.deny() }
                    }
                },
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
     * Opens the url in new tab.
     * @param url the url.
     * @param isIncognito the is incognito.
     */
    public fun openUrlInNewTab(url: String, isIncognito: Boolean) {
        val cleanUrl =
            if (url.startsWith("http://", ignoreCase = true) ||
                url.startsWith("https://", ignoreCase = true)
            ) {
                url
            } else {
                "https://$url"
            }
        val dom = UrlHelper.extractDomain(cleanUrl)
        val newTab =
            BrowserTab(
                id = nextTabId(),
                title = dom.ifBlank { "Tab baru" },
                url = cleanUrl,
                domain = dom,
                isHomepage = false,
                isIncognito = isIncognito,
                isDesktopSite = settings.value.desktopSiteGlobal,
                isLoading = true,
                progress = 10,
            )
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
                val currentSite = cfg.effectiveSiteConfigFor(clean)
                enabledAfter = !currentSite.adBlocking
                val nextMap = cfg.siteConfigOverrides.toMutableMap()
                nextMap[clean] = currentSite.copy(adBlocking = enabledAfter)
                cfg.copy(siteConfigOverrides = nextMap)
            }
            showToast(
                if (enabledAfter) {
                    "Pemblokir konten aktif untuk $clean."
                } else {
                    "Pemblokir konten dijeda untuk $clean."
                },
            )
            val currentTab = activeTab.value
            if (currentTab != null && !currentTab.isHomepage && currentTab.domain.equals(clean, ignoreCase = true)) {
                webViewPool?.reload(currentTab.id)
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
                ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            (
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
            )
    }

    private fun startPeriodicFilterAutoUpdate() {
        viewModelScope.launch(Dispatchers.IO) {
            delay(FILTER_AUTO_UPDATE_INITIAL_DELAY_MS)
            while (isActive) {
                runCatching {
                    val cfg = repository.getSettingsSnapshot()
                    val intervalMs = updateIntervalMillis(cfg.scriptsUpdateInterval)
                    if (cfg.adBlockingEnabled &&
                        intervalMs != null &&
                        !_isUpdatingFilters.value &&
                        isOnUnmeteredWifi()
                    ) {
                        val prefs = repository.getAppPreferencesSnapshot()
                        val now = System.currentTimeMillis()
                        val subs = repository.getAdSubscriptionsSnapshot().filter { it.enabled && it.url.isNotBlank() }
                        val due = now - prefs.lastFilterUpdateAt >= intervalMs || subs.any { it.rulesText.isBlank() }
                        if (subs.isNotEmpty() && due) {
                            var updatedAny = false
                            subs.forEach { sub ->
                                runCatching { AdBlockerEngine.downloadFilterList(sub.url) }
                                    .onSuccess { (rulesText, count) ->
                                        repository.saveAdSubscription(
                                            sub.copy(
                                                ruleCount = count,
                                                rulesText = rulesText,
                                                lastUpdatedAt = System.currentTimeMillis(),
                                            ),
                                        )
                                        updatedAny = true
                                    }
                            }
                            if (updatedAny) {
                                repository.setLastFilterUpdateAt(System.currentTimeMillis())
                            }
                        }
                    }
                }
                delay(ONE_HOUR_MILLIS)
            }
        }
    }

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
                    runCatching { AdBlockerEngine.downloadFilterList(sub.url) }
                        .onSuccess { (text, count) ->
                            repository.saveAdSubscription(
                                sub.copy(
                                    ruleCount = count,
                                    rulesText = text,
                                    lastUpdatedAt = System.currentTimeMillis(),
                                ),
                            )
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
        val tab = activeTab.value
        if (tab == null || tab.isHomepage || tab.url.isBlank()) {
            showToast("Buka halaman web terlebih dahulu.")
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
     * Updates the all user scripts.
     */
    public fun updateAllUserScripts() {
        if (_isUpdatingScripts.value) {
            return
        }
        _isUpdatingScripts.value = true
        viewModelScope.launch {
            val all = repository.getUserScriptsSnapshot().filter { it.sourceUrl.startsWith("http") }
            var ok = 0
            withContext(Dispatchers.IO) {
                all.forEach { s ->
                    val fetched = fetchPlainText(s.sourceUrl)
                    if (!fetched.isNullOrBlank()) {
                        repository.saveUserScript(s.copy(code = fetched, updatedAt = System.currentTimeMillis()))
                        ok++
                    }
                }
            }
            if (ok > 0) {
                repository.setLastScriptUpdateAt(System.currentTimeMillis())
            }
            _isUpdatingScripts.value = false
            showToast(
                if (all.isEmpty()) { "Tidak ada script dengan URL sumber." } else { "Script diperbarui: $ok/${all.size}." },
            )
        }
    }

    private fun fetchPlainText(urlStr: String): String? =
        runCatching {
            val conn =
                (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = FILTER_LIST_CONNECT_TIMEOUT_MS
                    readTimeout = FILTER_LIST_READ_TIMEOUT_MS
                    setRequestProperty("User-Agent", "NoxBrowser/1.0")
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
        val tab = activeTab.value
        if (tab == null || tab.isHomepage || tab.url.isBlank() || tab.url.startsWith("file://")) {
            showToast("Buka halaman web terlebih dahulu untuk menerjemahkan.")
            return
        }
        viewModelScope.launch {
            repository.updateSettings { it.copy(translateTargetLang = targetLang) }
        }
        val encoded = URLEncoder.encode(tab.url, "UTF-8")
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
        val tab = activeTab.value
        if (tab == null || tab.isHomepage || tab.url.isBlank()) {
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
     * Performs the play media externally operation.
     * @param context the context.
     * @param item the item.
     */
    public fun playMediaExternally(context: Context, item: SniffedResource) {
        val mime =
            when (item.category) {
                SniffedCategory.VIDEO -> "video/*"
                SniffedCategory.AUDIO -> "audio/*"
                else -> "*/*"
            }
        val pref = settings.value.externalVideoPlayer
        val pkg =
            when (pref) {
                "VLC" -> "org.videolan.vlc"
                "1DM" -> "idm.internet.download.manager"
                "Perambaan 1DM" -> "idm.internet.download.manager.plus"
                else -> null
            }
        val ok =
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
        if (!ok && pkg != null) {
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
        } else if (!ok) {
            showToast("Tidak ada pemutar media eksternal.")
        }
    }

    // --- Saved Pages (Offline .mht) ---

    /**
     * Updates the active page offline.
     */
    public fun saveActivePageOffline() {
        val tab = activeTab.value
        if (tab == null || tab.isHomepage || tab.url.isBlank()) {
            showToast("Buka halaman web terlebih dahulu untuk disimpan.")
            return
        }
        val dir = File(getApplication<Application>().filesDir, "saved_pages").apply { mkdirs() }
        val safeName = tab.domain.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(MAX_SAVED_PAGE_NAME_LENGTH)
        val outFile = File(dir, "${safeName}_${System.currentTimeMillis()}.mht")
        webViewPool?.saveWebArchive(tab.id, outFile.absolutePath) { savedPath ->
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
        id: Long,
        title: String,
        url: String,
        username: String,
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
                showToast("Gagal mengenkripsi, kata sandi tidak disimpan.")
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
                .removePrefix("https://")
                .removePrefix("http://")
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
     * Performs the import passwords csv from uri operation.
     * @param context the context.
     * @param uri the uri.
     */
    public fun importPasswordsCsvFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val count =
                withGlobalLoading("Mengimpor kata sandi…") {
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
            val encrypted =
                PasswordCrypto.encrypt(plainPassword).getOrElse {
                    showToast("Gagal mengenkripsi, kata sandi tidak disimpan.")
                    return@launch
                }
            repository.updateSettings { cfg ->
                cfg.copy(webDavSync = draft.copy(encryptedPassword = encrypted))
            }
            showToast("Pengaturan WebDAV disimpan.")
        }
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
            val encrypted =
                PasswordCrypto.encrypt(plainPassword).getOrElse {
                    _isSyncingWebDav.value = false
                    showToast("Gagal mengenkripsi, kata sandi tidak disimpan.")
                    return@launch
                }
            val payload =
                repository.exportFullBackupJson(
                    includeFavorites = draft.syncFavorites,
                    includeBookmarks = draft.syncBookmarks,
                    includeSettings = draft.syncSettings,
                    includeScripts = true,
                    includeAdFilters = true,
                )
            val res =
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
            val now = System.currentTimeMillis()
            val status =
                res.fold(
                    onSuccess = { "Unggah berhasil (HTTP $it)" },
                    onFailure = { "Gagal: ${it.message ?: "error"}" },
                )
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
            val encrypted =
                PasswordCrypto.encrypt(plainPassword).getOrElse {
                    _isSyncingWebDav.value = false
                    showToast("Gagal mengenkripsi, kata sandi tidak disimpan.")
                    return@launch
                }
            val res =
                withContext(Dispatchers.IO) {
                    runCatching { WebDavSyncClient.downloadBackup(draft.serverUrl, draft.username, plainPassword) }
                }
            val now = System.currentTimeMillis()
            val status =
                res.fold(
                    onSuccess = { raw ->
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
                    },
                    onFailure = { "Gagal: ${it.message ?: "error"}" },
                )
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
     * Inserts the active page to home screen.
     * @param context the context.
     */
    public fun addActivePageToHomeScreen(context: Context) {
        val tab = activeTab.value
        if (tab == null || tab.isHomepage || tab.url.isBlank()) {
            showToast("Buka halaman web terlebih dahulu.")
            return
        }
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            showToast("Launcher tidak mendukung pin pintasan.")
            return
        }
        val launchIntent =
            Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = Uri.parse(tab.url)
            }
        val shortcut =
            ShortcutInfoCompat
                .Builder(context, "nox_${tab.url.hashCode()}")
                .setShortLabel(tab.title.take(MAX_SHORTCUT_LABEL_LENGTH).ifBlank { tab.domain })
                .setLongLabel(tab.title.ifBlank { tab.domain })
                .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
                .setIntent(launchIntent)
                .build()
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
            refreshCacheSize()
            rebuildAdBlocker(settings.value, adFilterSubscriptions.value)
            webViewPool?.updateUserScripts(userScripts.value)
            val elapsed = System.currentTimeMillis() - startedAt
            if (elapsed < MIN_REFRESH_DURATION_MS) {
                delay(MIN_REFRESH_DURATION_MS - elapsed)
            }
            _isRefreshingLocalData.value = false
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
    }

    /**
     * Opens the safe browsing report.
     * @param url the url.
     */
    public fun openSafeBrowsingReport(url: String) {
        val encoded = URLEncoder.encode(url, "UTF-8")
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
                isHttps = tab.url.startsWith("https://", ignoreCase = true),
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
     * Applies the context menu action.
     */
    public fun handleContextMenuAction(
        context: Context,
        actionId: String,
        target: WebContextMenuTarget,
    ) {
        val link = target.linkUrl
        val img = target.imageUrl
        val pageUrl = target.pageUrl ?: activeTab.value?.url
        when (actionId) {
            "open_new" -> {
                if (!link.isNullOrBlank()) {
                    openOrSwitchToUrl(link, forceNewTab = true)
                }
            }

            "open_incognito" -> {
                if (!link.isNullOrBlank()) {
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
            }

            "open_bg" -> {
                if (!link.isNullOrBlank()) {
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
            }

            "open_external" -> {
                if (!link.isNullOrBlank()) {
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
            }

            "view_img", "pic_mode" -> {
                if (!img.isNullOrBlank()) {
                    openOrSwitchToUrl(img, title = "Gambar", forceNewTab = true)
                }
            }

            "dl_img", "save_img" -> {
                if (!img.isNullOrBlank()) {
                    onDownloadRequested(img, "", "", "image/*")
                }
            }

            "copy_img" -> {
                if (!img.isNullOrBlank()) {
                    copyTextToClipboard(context, "URL gambar", img)
                }
            }

            "share_img" -> {
                if (!img.isNullOrBlank()) {
                    shareRawText(context, img, "Bagikan gambar")
                }
            }

            "search_img" -> {
                if (!img.isNullOrBlank()) {
                    val enc = URLEncoder.encode(img, "UTF-8")
                    openOrSwitchToUrl(
                        "https://lens.google.com/uploadbyurl?url=$enc",
                        title = "Search by image",
                        forceNewTab = true,
                    )
                }
            }

            "reload_page" -> {
                reloadActiveTab()
            }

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

            "bookmark_page" -> {
                addActiveTabToBookmarks(asFavorite = false)
            }

            "reader_mode" -> {
                openReaderMode()
            }

            "page_info" -> {
                openPageInfoSheet()
            }

            "mark_ad" -> {
                val adHost = UrlHelper.extractDomain(img ?: link ?: "")
                if (adHost.isNotBlank()) {
                    addCustomAdFilter("||$adHost^")
                } else {
                    startMarkAsAd()
                }
            }

            "select_text" -> {
                webViewPool?.enableNextNativeTextSelection()
                showToast("Tahan teks pada halaman sekarang untuk memilih.")
            }

            "copy_link" -> {
                if (!link.isNullOrBlank()) {
                    copyTextToClipboard(context, "Tautan", link)
                }
            }

            "copy_link_text" -> {
                copyTextToClipboard(context, "Teks tautan", target.extraText ?: link.orEmpty())
            }

            "share" -> {
                shareRawText(context, link ?: img ?: pageUrl.orEmpty(), "Bagikan")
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
