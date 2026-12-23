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
import com.onlasdan.nox.ui.state.ClosedTabSnapshot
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
import com.onlasdan.nox.ui.viewmodel.PendingBackupConfirmation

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
    val recentlyClosedTabs: List<ClosedTabSnapshot> = emptyList(),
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
    val pendingBackupConfirmation: PendingBackupConfirmation? = null,
    val pendingLocalBackupConfirmation: PendingBackupConfirmation? = null,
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
    val tabs by viewModel.state.tabs.collectAsStateWithLifecycle()
    val activeTabId by viewModel.state.activeTabId.collectAsStateWithLifecycle()
    val activeTab by viewModel.state.activeTab.collectAsStateWithLifecycle()
    val pendingIncognito by viewModel.state.pendingIncognito.collectAsStateWithLifecycle()
    val isRightSidebarOpen by viewModel.state.isRightSidebarOpen.collectAsStateWithLifecycle()
    val rightSidebarForceTabs by viewModel.state.rightSidebarForceTabs.collectAsStateWithLifecycle()
    val rightSidebarForceHistory by viewModel.state.rightSidebarForceHistory.collectAsStateWithLifecycle()
    val tabFavicons by viewModel.state.tabFavicons.collectAsStateWithLifecycle()
    val tabThumbnails by viewModel.state.tabThumbnails.collectAsStateWithLifecycle()
    val recentlyClosedTabs by viewModel.state.recentlyClosedTabs.collectAsStateWithLifecycle()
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
        recentlyClosedTabs = recentlyClosedTabs,
    )
}

/**
 * Collects part B of the app content state.
 */
@Composable
internal fun NoxAppState.collectNoxAppStatePartB(viewModel: BrowserViewModel): NoxAppState {
    val favorites by viewModel.state.favorites.collectAsStateWithLifecycle()
    val bookmarks by viewModel.state.bookmarks.collectAsStateWithLifecycle()
    val history by viewModel.state.history.collectAsStateWithLifecycle()
    val downloads by viewModel.state.downloads.collectAsStateWithLifecycle()
    val savedPasswords by viewModel.state.savedPasswords.collectAsStateWithLifecycle()
    val searchHistory by viewModel.state.searchHistory.collectAsStateWithLifecycle()
    val userScripts by viewModel.state.userScripts.collectAsStateWithLifecycle()
    val savedPages by viewModel.state.savedPages.collectAsStateWithLifecycle()
    val adFilterSubscriptions by viewModel.state.adFilterSubscriptions.collectAsStateWithLifecycle()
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
    val networkLogs by viewModel.networkBufferHandler.networkLogs.collectAsStateWithLifecycle()
    val sniffedResources by viewModel.networkBufferHandler.sniffedResources.collectAsStateWithLifecycle()
    val blockedSessionCount by viewModel.state.blockedSessionCount.collectAsStateWithLifecycle()
    val activeTabBlockedCount by viewModel.state.activeTabBlockedCount.collectAsStateWithLifecycle()
    val totalAdsBlocked by viewModel.state.totalAdsBlocked.collectAsStateWithLifecycle()
    val activeAdRuleCount by viewModel.state.activeAdRuleCount.collectAsStateWithLifecycle()
    val isUpdatingFilters by viewModel.adFilterSubscriptionHandler.isUpdatingFilters.collectAsStateWithLifecycle()
    val isUpdatingScripts by viewModel.userScriptHandler.isUpdatingScripts.collectAsStateWithLifecycle()
    val isSyncingWebDav by viewModel.webDavSyncHandler.isSyncingWebDav.collectAsStateWithLifecycle()
    val pendingBackupConfirmation by viewModel.webDavSyncHandler.pendingConfirmation.collectAsStateWithLifecycle()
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
        pendingBackupConfirmation = pendingBackupConfirmation,
    )
}

/**
 * Collects part D of the app content state.
 */
@Composable
internal fun NoxAppState.collectNoxAppStatePartD(viewModel: BrowserViewModel): NoxAppState {
    val isRefreshingLocalData by viewModel.localDataRefreshHandler.isRefreshingLocalData.collectAsStateWithLifecycle()
    val globalLoadingState by viewModel.localDataRefreshHandler.globalLoadingState.collectAsStateWithLifecycle()
    val isGameMode by viewModel.state.isGameMode.collectAsStateWithLifecycle()
    val readAloudState by viewModel.state.readAloudState.collectAsStateWithLifecycle()
    val pendingPasswordSave by viewModel.state.pendingPasswordSave.collectAsStateWithLifecycle()
    val contextMenuTarget by viewModel.state.contextMenuTarget.collectAsStateWithLifecycle()
    val pendingFileChooser by viewModel.state.pendingFileChooser.collectAsStateWithLifecycle()
    val customVideoView by viewModel.state.customVideoView.collectAsStateWithLifecycle()
    val pendingPopupRequest by viewModel.state.pendingPopupRequest.collectAsStateWithLifecycle()
    val localPending by viewModel.backupHandler.localPendingConfirmation.collectAsStateWithLifecycle()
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
        pendingLocalBackupConfirmation = localPending,
    )
}

/**
 * Collects part E of the app content state.
 */
@Composable
internal fun NoxAppState.collectNoxAppStatePartE(viewModel: BrowserViewModel): NoxAppState {
    val pendingWebPermission by viewModel.state.pendingWebPermission.collectAsStateWithLifecycle()
    val pendingExternalAppRequest by viewModel.state.pendingExternalAppRequest.collectAsStateWithLifecycle()
    val isEditingAddress by viewModel.state.isEditingAddress.collectAsStateWithLifecycle()
    val addressInput by viewModel.state.addressInput.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestionHandler.suggestions.collectAsStateWithLifecycle()
    val isLoadingSuggestions by viewModel.state.isLoadingSuggestions.collectAsStateWithLifecycle()
    val isFindOpen by viewModel.state.isFindOpen.collectAsStateWithLifecycle()
    val findQuery by viewModel.state.findQuery.collectAsStateWithLifecycle()
    val findMatchCount by viewModel.state.findMatchCount.collectAsStateWithLifecycle()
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
    val findActiveIndex by viewModel.state.findActiveIndex.collectAsStateWithLifecycle()
    val viewSourceHtml by viewModel.state.viewSourceHtml.collectAsStateWithLifecycle()
    val readerContent by viewModel.state.readerContent.collectAsStateWithLifecycle()
    val isLoadingReader by viewModel.state.isLoadingReader.collectAsStateWithLifecycle()
    val pendingReaderConfirm by viewModel.state.pendingReaderConfirm.collectAsStateWithLifecycle()
    val isFullScreen by viewModel.state.isFullScreen.collectAsStateWithLifecycle()
    val sheetStack by viewModel.state.sheetStack.collectAsStateWithLifecycle()
    val morphStack by viewModel.state.morphStack.collectAsStateWithLifecycle()
    return copy(
        findActiveIndex = findActiveIndex,
        viewSourceHtml = viewSourceHtml,
        readerContent = readerContent,
        isLoadingReader = isLoadingReader,
        pendingReaderConfirm = pendingReaderConfirm,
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
    val menuLowerToHalfTrigger by viewModel.state.menuLowerToHalfTrigger.collectAsStateWithLifecycle()
    val menuDismissTrigger by viewModel.state.menuDismissTrigger.collectAsStateWithLifecycle()
    val toastState by viewModel.toastManager.toastState.collectAsStateWithLifecycle()
    val navigateEvent by viewModel.state.navigateEvent.collectAsStateWithLifecycle()
    val cacheSizeMb by viewModel.cacheHandler.cacheSizeMb.collectAsStateWithLifecycle()
    val dnsTestState by viewModel.dnsTestHandler.dnsTestState.collectAsStateWithLifecycle()
    val historySearchQuery by viewModel.state.historySearchQuery.collectAsStateWithLifecycle()
    val searchedHistory by viewModel.state.searchedHistory.collectAsStateWithLifecycle()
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
