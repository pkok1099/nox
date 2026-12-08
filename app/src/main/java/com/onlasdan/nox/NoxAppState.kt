package com.onlasdan.nox

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onlasdan.nox.data.local.AdFilterSubscriptionEntity
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.DownloadEntity
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.local.SavedPageEntity
import com.onlasdan.nox.data.local.SavedPasswordEntity
import com.onlasdan.nox.data.local.SearchHistoryEntity
import com.onlasdan.nox.data.local.UserScriptEntity
import com.onlasdan.nox.data.model.SuggestionItem
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.CustomVideoViewState
import com.onlasdan.nox.ui.state.DnsTestState
import com.onlasdan.nox.ui.state.GlobalLoadingState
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
import com.onlasdan.nox.ui.state.ReadAloudState
import com.onlasdan.nox.ui.state.ReaderContent
import com.onlasdan.nox.ui.state.SniffedResource
import com.onlasdan.nox.ui.state.WebContextMenuTarget
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel

/** The state collected for the app content. */
internal data class NoxAppState(
    val tabs: List<BrowserTab> = emptyList(),
    val activeTabId: Long? = null,
    val activeTab: BrowserTab? = null,
    val pendingIncognito: Boolean = false,
    val isRightSidebarOpen: Boolean = false,
    val rightSidebarForceTabs: Boolean = false,
    val rightSidebarForceHistory: Boolean = false,
    val tabFavicons: Map<Long, Bitmap> = emptyMap(),
    val tabThumbnails: Map<Long, Bitmap> = emptyMap(),
    val favorites: List<BookmarkEntity> = emptyList(),
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val history: List<HistoryEntity> = emptyList(),
    val downloads: List<DownloadEntity> = emptyList(),
    val savedPasswords: List<SavedPasswordEntity> = emptyList(),
    val searchHistory: List<SearchHistoryEntity> = emptyList(),
    val userScripts: List<UserScriptEntity> = emptyList(),
    val savedPages: List<SavedPageEntity> = emptyList(),
    val adFilterSubscriptions: List<AdFilterSubscriptionEntity> = emptyList(),
    val networkLogs: List<NetworkLogEntry> = emptyList(),
    val sniffedResources: List<SniffedResource> = emptyList(),
    val blockedSessionCount: Int = 0,
    val activeTabBlockedCount: Int = 0,
    val totalAdsBlocked: Long = 0L,
    val activeAdRuleCount: Int = 0,
    val isUpdatingFilters: Boolean = false,
    val isUpdatingScripts: Boolean = false,
    val isSyncingWebDav: Boolean = false,
    val isRefreshingLocalData: Boolean = false,
    val globalLoadingState: GlobalLoadingState = GlobalLoadingState(),
    val isGameMode: Boolean = false,
    val readAloudState: ReadAloudState = ReadAloudState(),
    val pendingPasswordSave: PendingPasswordSave? = null,
    val contextMenuTarget: WebContextMenuTarget? = null,
    val pendingFileChooser: PendingFileChooserRequest? = null,
    val customVideoView: CustomVideoViewState? = null,
    val pendingPopupRequest: PendingPopupRequest? = null,
    val pendingWebPermission: PendingWebPermissionRequest? = null,
    val pendingExternalAppRequest: PendingExternalAppRequest? = null,
    val isEditingAddress: Boolean = false,
    val addressInput: String = "",
    val suggestions: List<SuggestionItem> = emptyList(),
    val isLoadingSuggestions: Boolean = false,
    val isFindOpen: Boolean = false,
    val findQuery: String = "",
    val findMatchCount: Int = 0,
    val findActiveIndex: Int = 0,
    val viewSourceHtml: String? = null,
    val readerContent: ReaderContent? = null,
    val isLoadingReader: Boolean = false,
    val pendingReaderConfirm: Boolean = false,
    val toolbarsHidden: Boolean = false,
    val isFullScreen: Boolean = false,
    val sheetStack: List<NoxSheet> = emptyList(),
    val morphStack: List<MorphSheet> = emptyList(),
    val menuLowerToHalfTrigger: Int = 0,
    val menuDismissTrigger: Int = 0,
    val toastState: NoxToastState? = null,
    val navigateEvent: NoxRoute? = null,
    val cacheSizeMb: Double = 0.0,
    val dnsTestState: DnsTestState = DnsTestState(),
    val historySearchQuery: String = "",
    val searchedHistory: List<HistoryEntity> = emptyList(),
)

/**
 * Collects the state for the app content.
 */
@Composable
internal fun collectNoxAppState(viewModel: BrowserViewModel): NoxAppState {
    val partA = collectNoxAppStatePartA(viewModel)
    val partB = partA.collectNoxAppStatePartB(viewModel)
    val partC = partB.collectNoxAppStatePartC(viewModel)
    val partD = partC.collectNoxAppStatePartD(viewModel)
    val partE = partD.collectNoxAppStatePartE(viewModel)
    val partF = partE.collectNoxAppStatePartF(viewModel)
    return partF.collectNoxAppStatePartG(viewModel)
}

/**
 * Collects the first part of the app content state.
 */
@Composable
internal fun collectNoxAppStatePartA(viewModel: BrowserViewModel): NoxAppState {
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeTabId by viewModel.activeTabId.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val pendingIncognito by viewModel.pendingIncognito.collectAsStateWithLifecycle()
    val isRightSidebarOpen by viewModel.isRightSidebarOpen.collectAsStateWithLifecycle()
    val rightSidebarForceTabs by viewModel.rightSidebarForceTabs.collectAsStateWithLifecycle()
    val rightSidebarForceHistory by viewModel.rightSidebarForceHistory.collectAsStateWithLifecycle()
    val tabFavicons by viewModel.tabFavicons.collectAsStateWithLifecycle()
    val tabThumbnails by viewModel.tabThumbnails.collectAsStateWithLifecycle()
    return NoxAppState(
        tabs = tabs,
        activeTabId = activeTabId,
        activeTab = activeTab,
        pendingIncognito = pendingIncognito,
        isRightSidebarOpen = isRightSidebarOpen,
        rightSidebarForceTabs = rightSidebarForceTabs,
        rightSidebarForceHistory = rightSidebarForceHistory,
        tabFavicons = tabFavicons,
        tabThumbnails = tabThumbnails,
    )
}

/**
 * Collects part B of the app content state.
 */
@Composable
internal fun NoxAppState.collectNoxAppStatePartB(viewModel: BrowserViewModel): NoxAppState {
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val savedPasswords by viewModel.savedPasswords.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val userScripts by viewModel.userScripts.collectAsStateWithLifecycle()
    val savedPages by viewModel.savedPages.collectAsStateWithLifecycle()
    val adFilterSubscriptions by viewModel.adFilterSubscriptions.collectAsStateWithLifecycle()
    return copy(
        favorites = favorites,
        bookmarks = bookmarks,
        history = history,
        downloads = downloads,
        savedPasswords = savedPasswords,
        searchHistory = searchHistory,
        userScripts = userScripts,
        savedPages = savedPages,
        adFilterSubscriptions = adFilterSubscriptions,
    )
}

/**
 * Collects part C of the app content state.
 */
@Composable
internal fun NoxAppState.collectNoxAppStatePartC(viewModel: BrowserViewModel): NoxAppState {
    val networkLogs by viewModel.networkLogs.collectAsStateWithLifecycle()
    val sniffedResources by viewModel.sniffedResources.collectAsStateWithLifecycle()
    val blockedSessionCount by viewModel.blockedSessionCount.collectAsStateWithLifecycle()
    val activeTabBlockedCount by viewModel.activeTabBlockedCount.collectAsStateWithLifecycle()
    val totalAdsBlocked by viewModel.totalAdsBlocked.collectAsStateWithLifecycle()
    val activeAdRuleCount by viewModel.activeAdRuleCount.collectAsStateWithLifecycle()
    val isUpdatingFilters by viewModel.isUpdatingFilters.collectAsStateWithLifecycle()
    val isUpdatingScripts by viewModel.isUpdatingScripts.collectAsStateWithLifecycle()
    val isSyncingWebDav by viewModel.isSyncingWebDav.collectAsStateWithLifecycle()
    return copy(
        networkLogs = networkLogs,
        sniffedResources = sniffedResources,
        blockedSessionCount = blockedSessionCount,
        activeTabBlockedCount = activeTabBlockedCount,
        totalAdsBlocked = totalAdsBlocked,
        activeAdRuleCount = activeAdRuleCount,
        isUpdatingFilters = isUpdatingFilters,
        isUpdatingScripts = isUpdatingScripts,
        isSyncingWebDav = isSyncingWebDav,
    )
}

/**
 * Collects part D of the app content state.
 */
@Composable
internal fun NoxAppState.collectNoxAppStatePartD(viewModel: BrowserViewModel): NoxAppState {
    val isRefreshingLocalData by viewModel.isRefreshingLocalData.collectAsStateWithLifecycle()
    val globalLoadingState by viewModel.globalLoadingState.collectAsStateWithLifecycle()
    val isGameMode by viewModel.isGameMode.collectAsStateWithLifecycle()
    val readAloudState by viewModel.readAloudState.collectAsStateWithLifecycle()
    val pendingPasswordSave by viewModel.pendingPasswordSave.collectAsStateWithLifecycle()
    val contextMenuTarget by viewModel.contextMenuTarget.collectAsStateWithLifecycle()
    val pendingFileChooser by viewModel.pendingFileChooser.collectAsStateWithLifecycle()
    val customVideoView by viewModel.customVideoView.collectAsStateWithLifecycle()
    val pendingPopupRequest by viewModel.pendingPopupRequest.collectAsStateWithLifecycle()
    return copy(
        isRefreshingLocalData = isRefreshingLocalData,
        globalLoadingState = globalLoadingState,
        isGameMode = isGameMode,
        readAloudState = readAloudState,
        pendingPasswordSave = pendingPasswordSave,
        contextMenuTarget = contextMenuTarget,
        pendingFileChooser = pendingFileChooser,
        customVideoView = customVideoView,
        pendingPopupRequest = pendingPopupRequest,
    )
}

/**
 * Collects part E of the app content state.
 */
@Composable
internal fun NoxAppState.collectNoxAppStatePartE(viewModel: BrowserViewModel): NoxAppState {
    val pendingWebPermission by viewModel.pendingWebPermission.collectAsStateWithLifecycle()
    val pendingExternalAppRequest by viewModel.pendingExternalAppRequest.collectAsStateWithLifecycle()
    val isEditingAddress by viewModel.isEditingAddress.collectAsStateWithLifecycle()
    val addressInput by viewModel.addressInput.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    val isLoadingSuggestions by viewModel.isLoadingSuggestions.collectAsStateWithLifecycle()
    val isFindOpen by viewModel.isFindOpen.collectAsStateWithLifecycle()
    val findQuery by viewModel.findQuery.collectAsStateWithLifecycle()
    val findMatchCount by viewModel.findMatchCount.collectAsStateWithLifecycle()
    return copy(
        pendingWebPermission = pendingWebPermission,
        pendingExternalAppRequest = pendingExternalAppRequest,
        isEditingAddress = isEditingAddress,
        addressInput = addressInput,
        suggestions = suggestions,
        isLoadingSuggestions = isLoadingSuggestions,
        isFindOpen = isFindOpen,
        findQuery = findQuery,
        findMatchCount = findMatchCount,
    )
}

/**
 * Collects part F of the app content state.
 */
@Composable
internal fun NoxAppState.collectNoxAppStatePartF(viewModel: BrowserViewModel): NoxAppState {
    val findActiveIndex by viewModel.findActiveIndex.collectAsStateWithLifecycle()
    val viewSourceHtml by viewModel.viewSourceHtml.collectAsStateWithLifecycle()
    val readerContent by viewModel.readerContent.collectAsStateWithLifecycle()
    val isLoadingReader by viewModel.isLoadingReader.collectAsStateWithLifecycle()
    val pendingReaderConfirm by viewModel.pendingReaderConfirm.collectAsStateWithLifecycle()
    val toolbarsHidden by viewModel.toolbarsHidden.collectAsStateWithLifecycle()
    val isFullScreen by viewModel.isFullScreen.collectAsStateWithLifecycle()
    val sheetStack by viewModel.sheetStack.collectAsStateWithLifecycle()
    val morphStack by viewModel.morphStack.collectAsStateWithLifecycle()
    return copy(
        findActiveIndex = findActiveIndex,
        viewSourceHtml = viewSourceHtml,
        readerContent = readerContent,
        isLoadingReader = isLoadingReader,
        pendingReaderConfirm = pendingReaderConfirm,
        toolbarsHidden = toolbarsHidden,
        isFullScreen = isFullScreen,
        sheetStack = sheetStack,
        morphStack = morphStack,
    )
}

/**
 * Collects part G of the app content state.
 */
@Composable
internal fun NoxAppState.collectNoxAppStatePartG(viewModel: BrowserViewModel): NoxAppState {
    val menuLowerToHalfTrigger by viewModel.menuLowerToHalfTrigger.collectAsStateWithLifecycle()
    val menuDismissTrigger by viewModel.menuDismissTrigger.collectAsStateWithLifecycle()
    val toastState by viewModel.toastState.collectAsStateWithLifecycle()
    val navigateEvent by viewModel.navigateEvent.collectAsStateWithLifecycle()
    val cacheSizeMb by viewModel.cacheSizeMb.collectAsStateWithLifecycle()
    val dnsTestState by viewModel.dnsTestState.collectAsStateWithLifecycle()
    val historySearchQuery by viewModel.historySearchQuery.collectAsStateWithLifecycle()
    val searchedHistory by viewModel.searchedHistory.collectAsStateWithLifecycle()
    return copy(
        menuLowerToHalfTrigger = menuLowerToHalfTrigger,
        menuDismissTrigger = menuDismissTrigger,
        toastState = toastState,
        navigateEvent = navigateEvent,
        cacheSizeMb = cacheSizeMb,
        dnsTestState = dnsTestState,
        historySearchQuery = historySearchQuery,
        searchedHistory = searchedHistory,
    )
}
