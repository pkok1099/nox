package com.onlasdan.nox.ui.state

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import com.onlasdan.nox.data.local.AdFilterSubscriptionEntity
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.local.SavedPageEntity
import com.onlasdan.nox.data.local.SavedPasswordEntity
import com.onlasdan.nox.data.local.SearchHistoryEntity
import com.onlasdan.nox.data.local.UserScriptEntity
import com.onlasdan.nox.data.model.WebDavSyncSettings
import com.onlasdan.nox.data.repository.FullBackupSelection
import com.onlasdan.nox.ui.viewmodel.PendingBackupConfirmation

/**
 * The extended features state.
 */
public data class ExtendedFeaturesState(
    /**
     * The list of saved passwords.
     */
    val savedPasswords: List<SavedPasswordEntity> = emptyList(),
    /**
     * The list of search history.
     */
    val searchHistory: List<SearchHistoryEntity> = emptyList(),
    /**
     * The history search query of the extended features.
     */
    val historySearchQuery: String = "",
    /**
     * The list of searched history.
     */
    val searchedHistory: List<HistoryEntity> = emptyList(),
    /**
     * The list of user scripts.
     */
    val userScripts: List<UserScriptEntity> = emptyList(),
    /**
     * The list of saved pages.
     */
    val savedPages: List<SavedPageEntity> = emptyList(),
    /**
     * The list of ad filter subscriptions.
     */
    val adFilterSubscriptions: List<AdFilterSubscriptionEntity> = emptyList(),
    /**
     * The list of network logs.
     */
    val networkLogs: List<NetworkLogEntry> = emptyList(),
    /**
     * The list of sniffed resources.
     */
    val sniffedResources: List<SniffedResource> = emptyList(),
    /**
     * The blocked session count of the extended features.
     */
    val blockedSessionCount: Int = 0,
    /**
     * The active tab blocked count of the extended features.
     */
    val activeTabBlockedCount: Int = 0,
    /**
     * The total ads blocked of the extended features.
     */
    val totalAdsBlocked: Long = 0L,
    /**
     * The active ad rule count of the extended features.
     */
    val activeAdRuleCount: Int = 0,
    /**
     * Whether it is updating filters.
     */
    val isUpdatingFilters: Boolean = false,
    /**
     * Whether it is updating scripts.
     */
    val isUpdatingScripts: Boolean = false,
    /**
     * Whether it is syncing web dav.
     */
    val isSyncingWebDav: Boolean = false,
    /**
     * The decrypted backup awaiting import confirmation, if any.
     */
    val pendingBackupConfirmation: PendingBackupConfirmation? = null,
    /**
     * The local restore awaiting import confirmation, if any. Defaults to
     * null so older call sites never show or apply a pending restore.
     */
    val pendingLocalBackupConfirmation: PendingBackupConfirmation? = null,
    /**
     * Whether it is refreshing local data.
     */
    val isRefreshingLocalData: Boolean = false,
    /**
     * Whether it is game mode.
     */
    val isGameMode: Boolean = false,
    /**
     * Whether it is incognito mode.
     */
    val isIncognitoMode: Boolean = false,
    /**
     * Whether it is right sidebar open.
     */
    val isRightSidebarOpen: Boolean = false,
    /**
     * Whether it has right sidebar force tabs.
     */
    val rightSidebarForceTabs: Boolean = false,
    /**
     * Whether it has right sidebar force history.
     */
    val rightSidebarForceHistory: Boolean = false,
    /**
     * The tab favicons of the extended features.
     */
    val tabFavicons: Map<Long, Bitmap> = emptyMap(),
    /**
     * The tab thumbnails of the extended features.
     */
    val tabThumbnails: Map<Long, Bitmap> = emptyMap(),
    /**
     * The recently closed non-incognito tabs, newest first.
     */
    val recentlyClosedTabs: List<ClosedTabSnapshot> = emptyList(),
    /**
     * Whether it is loading suggestions.
     */
    val isLoadingSuggestions: Boolean = false,
    /**
     * The active search engine name of the extended features.
     */
    val activeSearchEngineName: String = "Google",
    /**
     * Whether it is loading reader.
     */
    val isLoadingReader: Boolean = false,
    /**
     * Whether it has pending reader confirm.
     */
    val pendingReaderConfirm: Boolean = false,
    /**
     * The read aloud state of the extended features.
     */
    val readAloudState: ReadAloudState = ReadAloudState(),
    /**
     * The pending password save of the extended features.
     */
    val pendingPasswordSave: PendingPasswordSave? = null,
    /**
     * The context menu target of the extended features.
     */
    val contextMenuTarget: WebContextMenuTarget? = null,
)

/**
 * The extended features actions.
 */
public data class ExtendedFeaturesActions(
    /**
     * The on open ad blocking of the extended features actions.
     */
    val onOpenAdBlocking: () -> Unit = {},
    /**
     * The on toggle ad blocking of the extended features actions.
     */
    val onToggleAdBlocking: () -> Unit = {},
    /**
     * The on toggle builtin ad filters of the extended features actions.
     */
    val onToggleBuiltinAdFilters: () -> Unit = {},
    /**
     * The on add custom ad filter of the extended features actions.
     */
    val onAddCustomAdFilter: (String) -> Unit = {},
    /**
     * The on remove custom ad filter of the extended features actions.
     */
    val onRemoveCustomAdFilter: (String) -> Unit = {},
    /**
     * The on remove cosmetic selector of the extended features actions.
     */
    val onRemoveCosmeticSelector: (String, String) -> Unit = { _, _ -> },
    /**
     * The on add ad subscription of the extended features actions.
     */
    val onAddAdSubscription: (String, String) -> Unit = { _, _ -> },
    /**
     * The on toggle ad subscription of the extended features actions.
     */
    val onToggleAdSubscription: (Long, Boolean) -> Unit = { _, _ -> },
    /**
     * The on delete ad subscription of the extended features actions.
     */
    val onDeleteAdSubscription: (Long) -> Unit = {},
    /**
     * The on update all ad subscriptions of the extended features actions.
     */
    val onUpdateAllAdSubscriptions: () -> Unit = {},
    /**
     * The on start mark as ad of the extended features actions.
     */
    val onStartMarkAsAd: () -> Unit = {},
    /**
     * The on open scripts of the extended features actions.
     */
    val onOpenScripts: () -> Unit = {},
    /**
     * The on toggle scripts enabled of the extended features actions.
     */
    val onToggleScriptsEnabled: () -> Unit = {},
    /**
     * The on cycle scripts update interval of the extended features actions.
     */
    val onCycleScriptsUpdateInterval: () -> Unit = {},
    /**
     * The on update all scripts of the extended features actions.
     */
    val onUpdateAllScripts: () -> Unit = {},
    /**
     * The on save user script of the extended features actions.
     */
    val onSaveUserScript: (UserScriptEntity) -> Unit = {},
    /**
     * The on toggle user script of the extended features actions.
     */
    val onToggleUserScript: (Long, Boolean) -> Unit = { _, _ -> },
    /**
     * The on delete user script of the extended features actions.
     */
    val onDeleteUserScript: (Long) -> Unit = {},
    /**
     * The on open translate of the extended features actions.
     */
    val onOpenTranslate: () -> Unit = {},
    /**
     * The on translate to lang of the extended features actions.
     */
    val onTranslateToLang: (String) -> Unit = {},
    /**
     * The on start read aloud of the extended features actions.
     */
    val onStartReadAloud: () -> Unit = {},
    /**
     * The on read aloud prev of the extended features actions.
     */
    val onReadAloudPrev: () -> Unit = {},
    /**
     * The on read aloud toggle pause of the extended features actions.
     */
    val onReadAloudTogglePause: () -> Unit = {},
    /**
     * The on read aloud next of the extended features actions.
     */
    val onReadAloudNext: () -> Unit = {},
    /**
     * The on read aloud cycle rate of the extended features actions.
     */
    val onReadAloudCycleRate: () -> Unit = {},
    /**
     * The on read aloud stop of the extended features actions.
     */
    val onReadAloudStop: () -> Unit = {},
    /**
     * The on open resource sniffer of the extended features actions.
     */
    val onOpenResourceSniffer: () -> Unit = {},
    /**
     * The on rescan sniffer of the extended features actions.
     */
    val onRescanSniffer: () -> Unit = {},
    /**
     * The on clear sniffer of the extended features actions.
     */
    val onClearSniffer: () -> Unit = {},
    /**
     * The on toggle show sniffer button of the extended features actions.
     */
    val onToggleShowSnifferButton: () -> Unit = {},
    /**
     * The on download sniffed of the extended features actions.
     */
    val onDownloadSniffed: (SniffedResource) -> Unit = {},
    /**
     * The on play sniffed external of the extended features actions.
     */
    val onPlaySniffedExternal: (SniffedResource) -> Unit = {},
    /**
     * The on open network log of the extended features actions.
     */
    val onOpenNetworkLog: () -> Unit = {},
    /**
     * The on clear network log of the extended features actions.
     */
    val onClearNetworkLog: () -> Unit = {},
    /**
     * The on block domain from log of the extended features actions.
     */
    val onBlockDomainFromLog: (String) -> Unit = {},
    /**
     * The on save active page offline of the extended features actions.
     */
    val onSaveActivePageOffline: () -> Unit = {},
    /**
     * The on open saved pages of the extended features actions.
     */
    val onOpenSavedPages: () -> Unit = {},
    /**
     * The on open saved page file of the extended features actions.
     */
    val onOpenSavedPageFile: (SavedPageEntity) -> Unit = {},
    /**
     * The on delete saved page of the extended features actions.
     */
    val onDeleteSavedPage: (SavedPageEntity) -> Unit = {},
    /**
     * The on save password of the extended features actions.
     */
    val onSavePassword: (Long, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    /**
     * The on delete password of the extended features actions.
     */
    val onDeletePassword: (Long) -> Unit = {},
    /**
     * The on add never save domain of the extended features actions.
     */
    val onAddNeverSaveDomain: (String) -> Unit = {},
    /**
     * The on remove never save domain of the extended features actions.
     */
    val onRemoveNeverSaveDomain: (String) -> Unit = {},
    /**
     * The on import passwords csv of the extended features actions.
     */
    val onImportPasswordsCsv: (Uri) -> Unit = {},
    /**
     * The on export passwords csv of the extended features actions.
     */
    val onExportPasswordsCsv: (Uri) -> Unit = {},
    /**
     * The on accept pending password of the extended features actions.
     */
    val onAcceptPendingPassword: () -> Unit = {},
    /**
     * The on never pending password of the extended features actions.
     */
    val onNeverPendingPassword: () -> Unit = {},
    /**
     * The on dismiss pending password of the extended features actions.
     */
    val onDismissPendingPassword: () -> Unit = {},
    /**
     * The on open web dav sync of the extended features actions.
     */
    val onOpenWebDavSync: () -> Unit = {},
    /**
     * The on save web dav config of the extended features actions.
     */
    val onSaveWebDavConfig: (WebDavSyncSettings, String) -> Unit = { _, _ -> },
    /**
     * The on upload web dav sync of the extended features actions.
     */
    val onUploadWebDavSync: (WebDavSyncSettings, String) -> Unit = { _, _ -> },
    /**
     * The on download web dav sync of the extended features actions.
     */
    val onDownloadWebDavSync: (WebDavSyncSettings, String) -> Unit = { _, _ -> },
    /**
     * The on confirm pending backup import of the extended features actions.
     */
    val onConfirmPendingBackupImport: () -> Unit = {},
    /**
     * The on dismiss pending backup import of the extended features actions.
     */
    val onDismissPendingBackupImport: () -> Unit = {},
    /**
     * The on retry pending backup import of the extended features actions.
     */
    val onRetryPendingBackupImport: () -> Unit = {},
    /**
     * The on confirm local backup restore of the extended features actions.
     */
    val onConfirmLocalBackupRestore: () -> Unit = {},
    /**
     * The on dismiss local backup restore of the extended features actions.
     */
    val onDismissLocalBackupRestore: () -> Unit = {},
    /**
     * The on retry local backup restore of the extended features actions.
     */
    val onRetryLocalBackupRestore: () -> Unit = {},
    /**
     * The on export full backup of the extended features actions.
     */
    val onExportFullBackup: (Uri, FullBackupSelection) -> Unit = { _, _ -> },
    /**
     * The on import full backup of the extended features actions.
     */
    val onImportFullBackup: (Uri, FullBackupSelection) -> Unit = { _, _ -> },
    /**
     * The on copy text of the extended features actions.
     */
    val onCopyText: (String, String) -> Unit = { _, _ -> },
    /**
     * The on add to home screen of the extended features actions.
     */
    val onAddToHomeScreen: () -> Unit = {},
    /**
     * The on toggle game mode of the extended features actions.
     */
    val onToggleGameMode: () -> Unit = {},
    /**
     * The on open report safe browsing of the extended features actions.
     */
    val onOpenReportSafeBrowsing: (String) -> Unit = {},
    /**
     * The on context menu action of the extended features actions.
     */
    val onContextMenuAction: (String, WebContextMenuTarget) -> Unit = { _, _ -> },
    /**
     * The on dismiss context menu of the extended features actions.
     */
    val onDismissContextMenu: () -> Unit = {},
    /**
     * The on update reader custom css of the extended features actions.
     */
    val onUpdateReaderCustomCss: (String) -> Unit = {},
    /**
     * The on toggle dynamic color of the extended features actions.
     */
    val onToggleDynamicColor: () -> Unit = {},
    /**
     * The on toggle blur effect of the extended features actions.
     */
    val onToggleBlurEffect: () -> Unit = {},
    /**
     * The on update history search query of the extended features actions.
     */
    val onUpdateHistorySearchQuery: (String) -> Unit = {},
    /**
     * The on refresh local data of the extended features actions.
     */
    val onRefreshLocalData: (String) -> Unit = {},
    /**
     * The on submit search query of the extended features actions.
     */
    val onSubmitSearchQuery: (String) -> Unit = {},
    /**
     * The on delete search history item of the extended features actions.
     */
    val onDeleteSearchHistoryItem: (Long) -> Unit = {},
    /**
     * The on clear search history of the extended features actions.
     */
    val onClearSearchHistory: () -> Unit = {},
    /**
     * The on toggle active bookmark of the extended features actions.
     */
    val onToggleActiveBookmark: () -> Unit = {},
    /**
     * The on toggle active favorite of the extended features actions.
     */
    val onToggleActiveFavorite: () -> Unit = {},
    /**
     * The on toggle bookmark favorite of the extended features actions.
     */
    val onToggleBookmarkFavorite: (Long, Boolean) -> Unit = { _, _ -> },
    /**
     * The on save manual bookmark of the extended features actions.
     */
    val onSaveManualBookmark: (String, String, Boolean) -> Unit = { _, _, _ -> },
    /**
     * The on delete bookmark of the extended features actions.
     */
    val onDeleteBookmark: (Long) -> Unit = {},
    /**
     * The on update bookmark tags of the extended features actions.
     */
    val onUpdateBookmarkTags: (Long, List<String>) -> Unit = { _, _ -> },
    /**
     * The on toggle go back without reloading of the extended features actions.
     */
    val onToggleGoBackWithoutReloading: () -> Unit = {},
    /**
     * The on cycle ui font scale of the extended features actions.
     */
    val onCycleUiFontScale: () -> Unit = {},
    /**
     * The on open text size picker of the extended features actions.
     */
    val onOpenTextSizePicker: () -> Unit = {},
    /**
     * The on import homepage background of the extended features actions.
     */
    val onImportHomepageBackground: (Uri) -> Unit = {},
    /**
     * The on clear homepage background of the extended features actions.
     */
    val onClearHomepageBackground: () -> Unit = {},
    /**
     * The on open incognito tab of the extended features actions.
     */
    val onOpenIncognitoTab: () -> Unit = {},
    /**
     * The on toggle incognito mode of the extended features actions.
     */
    val onToggleIncognitoMode: () -> Unit = {},
    /**
     * The on close all incognito tabs of the extended features actions.
     */
    val onCloseAllIncognitoTabs: () -> Unit = {},
    /**
     * The on close all tabs of the extended features actions.
     */
    val onCloseAllTabs: () -> Unit = {},
    /**
     * The on share active page of the extended features actions.
     */
    val onShareActivePage: () -> Unit = {},
    /**
     * The on toggle reader serif of the extended features actions.
     */
    val onToggleReaderSerif: () -> Unit = {},
    /**
     * The on confirm reader mode of the extended features actions.
     */
    val onConfirmReaderMode: () -> Unit = {},
    /**
     * The on dismiss reader confirm of the extended features actions.
     */
    val onDismissReaderConfirm: () -> Unit = {},
    /**
     * The on open reader settings of the extended features actions.
     */
    val onOpenReaderSettings: () -> Unit = {},
    /**
     * The on open page info of the extended features actions.
     */
    val onOpenPageInfo: () -> Unit = {},
    /**
     * The on toggle site ad blocking of the extended features actions.
     */
    val onToggleSiteAdBlocking: (String) -> Unit = {},
    /**
     * The on select custom download folder of the extended features actions.
     */
    val onSelectCustomDownloadFolder: (Uri) -> Unit = {},
    /**
     * The on open right sidebar of the extended features actions.
     */
    val onOpenRightSidebar: (Boolean) -> Unit = {},
    /**
     * The on close right sidebar of the extended features actions.
     */
    val onCloseRightSidebar: () -> Unit = {},
    /**
     * The on open right sidebar picker of the extended features actions.
     */
    val onOpenRightSidebarPicker: () -> Unit = {},
    /**
     * The on pick right sidebar content of the extended features actions.
     */
    val onPickRightSidebarContent: (String) -> Unit = {},
    /**
     * The on open right sidebar history of the extended features actions.
     */
    val onOpenRightSidebarHistory: () -> Unit = {},
    /**
     * The on open address bar button picker of the extended features actions.
     */
    val onOpenAddressBarButtonPicker: () -> Unit = {},
    /**
     * The on pick address bar button of the extended features actions.
     */
    val onPickAddressBarButton: (String) -> Unit = {},
    /**
     * The on create tab group of the extended features actions.
     */
    val onCreateTabGroup: (Long?, String, Long) -> Unit = { _, _, _ -> },
    /**
     * The on update tab group of the extended features actions.
     */
    val onUpdateTabGroup: (Long, String, Long) -> Unit = { _, _, _ -> },
    /**
     * The on toggle tab group collapsed of the extended features actions.
     */
    val onToggleTabGroupCollapsed: (Long) -> Unit = {},
    /**
     * The on move tab to group of the extended features actions.
     */
    val onMoveTabToGroup: (Long, Long) -> Unit = { _, _ -> },
    /**
     * The on remove tab from group of the extended features actions.
     */
    val onRemoveTabFromGroup: (Long) -> Unit = {},
    /**
     * The on close tab group of the extended features actions.
     */
    val onCloseTabGroup: (Long) -> Unit = {},
    /**
     * The on restore closed tab of the extended features actions.
     */
    val onRestoreClosedTab: (Long) -> Unit = {},
    /**
     * The on open tab display form picker of the extended features actions.
     */
    val onOpenTabDisplayFormPicker: () -> Unit = {},
    /**
     * The on pick tab display form of the extended features actions.
     */
    val onPickTabDisplayForm: (String) -> Unit = {},
    /**
     * The on toggle tab display form of the extended features actions.
     */
    val onToggleTabDisplayForm: () -> Unit = {},
    /**
     * The on request tab thumbnail of the extended features actions.
     */
    val onRequestTabThumbnail: (Long) -> Unit = {},
    /**
     * The on drop tab on tab of the extended features actions.
     */
    val onDropTabOnTab: (Long, Long) -> Unit = { _, _ -> },
    /**
     * The on reorder tab in list of the extended features actions.
     */
    val onReorderTabInList: (Long, Long?, Long?) -> Unit = { _, _, _ -> },
)

/**
 * The extended features bundle.
 */
public data class ExtendedFeaturesBundle(
    /**
     * The state of the extended features bundle.
     */
    val state: ExtendedFeaturesState = ExtendedFeaturesState(),
    /**
     * The actions of the extended features bundle.
     */
    val actions: ExtendedFeaturesActions = ExtendedFeaturesActions(),
)

/**
 * The local extended features.
 */
public val LocalExtendedFeatures: ProvidableCompositionLocal<ExtendedFeaturesBundle> =
    compositionLocalOf { ExtendedFeaturesBundle() }
