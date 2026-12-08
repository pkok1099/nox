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

/**
 * The extended features state.
 */
public data class ExtendedFeaturesState(
    val savedPasswords: List<SavedPasswordEntity> = emptyList(),
    val searchHistory: List<SearchHistoryEntity> = emptyList(),
    val historySearchQuery: String = "",
    val searchedHistory: List<HistoryEntity> = emptyList(),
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
    val isGameMode: Boolean = false,
    val isIncognitoMode: Boolean = false,
    val isRightSidebarOpen: Boolean = false,
    val rightSidebarForceTabs: Boolean = false,
    val rightSidebarForceHistory: Boolean = false,
    val tabFavicons: Map<Long, Bitmap> = emptyMap(),
    val tabThumbnails: Map<Long, Bitmap> = emptyMap(),
    val isLoadingSuggestions: Boolean = false,
    val activeSearchEngineName: String = "Google",
    val isLoadingReader: Boolean = false,
    val pendingReaderConfirm: Boolean = false,
    val readAloudState: ReadAloudState = ReadAloudState(),
    val pendingPasswordSave: PendingPasswordSave? = null,
    val contextMenuTarget: WebContextMenuTarget? = null,
)

/**
 * The extended features actions.
 */
public data class ExtendedFeaturesActions(
    // Ad blocking
    val onOpenAdBlocking: () -> Unit = {},
    val onToggleAdBlocking: () -> Unit = {},
    val onToggleBuiltinAdFilters: () -> Unit = {},
    val onAddCustomAdFilter: (String) -> Unit = {},
    val onRemoveCustomAdFilter: (String) -> Unit = {},
    val onRemoveCosmeticSelector: (String, String) -> Unit = { _, _ -> },
    val onAddAdSubscription: (String, String) -> Unit = { _, _ -> },
    val onToggleAdSubscription: (Long, Boolean) -> Unit = { _, _ -> },
    val onDeleteAdSubscription: (Long) -> Unit = {},
    val onUpdateAllAdSubscriptions: () -> Unit = {},
    val onStartMarkAsAd: () -> Unit = {},
    // Scripts
    val onOpenScripts: () -> Unit = {},
    val onToggleScriptsEnabled: () -> Unit = {},
    val onCycleScriptsUpdateInterval: () -> Unit = {},
    val onUpdateAllScripts: () -> Unit = {},
    val onSaveUserScript: (UserScriptEntity) -> Unit = {},
    val onToggleUserScript: (Long, Boolean) -> Unit = { _, _ -> },
    val onDeleteUserScript: (Long) -> Unit = {},
    // Tools Fase 2
    val onOpenTranslate: () -> Unit = {},
    val onTranslateToLang: (String) -> Unit = {},
    val onStartReadAloud: () -> Unit = {},
    val onReadAloudPrev: () -> Unit = {},
    val onReadAloudTogglePause: () -> Unit = {},
    val onReadAloudNext: () -> Unit = {},
    val onReadAloudCycleRate: () -> Unit = {},
    val onReadAloudStop: () -> Unit = {},
    val onOpenResourceSniffer: () -> Unit = {},
    val onRescanSniffer: () -> Unit = {},
    val onClearSniffer: () -> Unit = {},
    val onToggleShowSnifferButton: () -> Unit = {},
    val onDownloadSniffed: (SniffedResource) -> Unit = {},
    val onPlaySniffedExternal: (SniffedResource) -> Unit = {},
    val onOpenNetworkLog: () -> Unit = {},
    val onClearNetworkLog: () -> Unit = {},
    val onBlockDomainFromLog: (String) -> Unit = {},
    // Saved pages
    val onSaveActivePageOffline: () -> Unit = {},
    val onOpenSavedPages: () -> Unit = {},
    val onOpenSavedPageFile: (SavedPageEntity) -> Unit = {},
    val onDeleteSavedPage: (SavedPageEntity) -> Unit = {},
    // Password manager
    val onSavePassword: (Long, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    val onDeletePassword: (Long) -> Unit = {},
    val onAddNeverSaveDomain: (String) -> Unit = {},
    val onRemoveNeverSaveDomain: (String) -> Unit = {},
    val onImportPasswordsCsv: (Uri) -> Unit = {},
    val onExportPasswordsCsv: (Uri) -> Unit = {},
    val onAcceptPendingPassword: () -> Unit = {},
    val onNeverPendingPassword: () -> Unit = {},
    val onDismissPendingPassword: () -> Unit = {},
    // WebDAV Sync & Full Backup
    val onOpenWebDavSync: () -> Unit = {},
    val onSaveWebDavConfig: (WebDavSyncSettings, String) -> Unit = { _, _ -> },
    val onUploadWebDavSync: (WebDavSyncSettings, String) -> Unit = { _, _ -> },
    val onDownloadWebDavSync: (WebDavSyncSettings, String) -> Unit = { _, _ -> },
    val onExportFullBackup: (Uri) -> Unit = {},
    val onImportFullBackup: (Uri) -> Unit = {},
    // Misc actions
    val onCopyText: (String, String) -> Unit = { _, _ -> },
    val onAddToHomeScreen: () -> Unit = {},
    val onToggleGameMode: () -> Unit = {},
    val onOpenReportSafeBrowsing: (String) -> Unit = {},
    val onContextMenuAction: (String, WebContextMenuTarget) -> Unit = { _, _ -> },
    val onDismissContextMenu: () -> Unit = {},
    val onUpdateReaderCustomCss: (String) -> Unit = {},
    val onToggleDynamicColor: () -> Unit = {},
    val onToggleBlurEffect: () -> Unit = {},
    val onUpdateHistorySearchQuery: (String) -> Unit = {},
    val onRefreshLocalData: (String) -> Unit = {},
    val onSubmitSearchQuery: (String) -> Unit = {},
    val onDeleteSearchHistoryItem: (Long) -> Unit = {},
    val onClearSearchHistory: () -> Unit = {},
    val onToggleActiveBookmark: () -> Unit = {},
    val onToggleActiveFavorite: () -> Unit = {},
    val onToggleBookmarkFavorite: (Long, Boolean) -> Unit = { _, _ -> },
    val onSaveManualBookmark: (String, String, Boolean) -> Unit = { _, _, _ -> },
    val onDeleteBookmark: (Long) -> Unit = {},
    val onUpdateBookmarkTags: (Long, List<String>) -> Unit = { _, _ -> },
    val onToggleGoBackWithoutReloading: () -> Unit = {},
    val onCycleUiFontScale: () -> Unit = {},
    val onOpenTextSizePicker: () -> Unit = {},
    val onImportHomepageBackground: (Uri) -> Unit = {},
    val onClearHomepageBackground: () -> Unit = {},
    val onOpenIncognitoTab: () -> Unit = {},
    val onToggleIncognitoMode: () -> Unit = {},
    val onCloseAllIncognitoTabs: () -> Unit = {},
    val onCloseAllTabs: () -> Unit = {},
    val onShareActivePage: () -> Unit = {},
    val onToggleReaderSerif: () -> Unit = {},
    val onConfirmReaderMode: () -> Unit = {},
    val onDismissReaderConfirm: () -> Unit = {},
    val onOpenReaderSettings: () -> Unit = {},
    val onOpenPageInfo: () -> Unit = {},
    val onToggleSiteAdBlocking: (String) -> Unit = {},
    val onSelectCustomDownloadFolder: (Uri) -> Unit = {},
    val onOpenRightSidebar: (Boolean) -> Unit = {},
    val onCloseRightSidebar: () -> Unit = {},
    val onOpenRightSidebarPicker: () -> Unit = {},
    val onPickRightSidebarContent: (String) -> Unit = {},
    val onOpenRightSidebarHistory: () -> Unit = {},
    val onOpenAddressBarButtonPicker: () -> Unit = {},
    val onPickAddressBarButton: (String) -> Unit = {},
    val onCreateTabGroup: (Long?, String, Long) -> Unit = { _, _, _ -> },
    val onUpdateTabGroup: (Long, String, Long) -> Unit = { _, _, _ -> },
    val onToggleTabGroupCollapsed: (Long) -> Unit = {},
    val onMoveTabToGroup: (Long, Long) -> Unit = { _, _ -> },
    val onRemoveTabFromGroup: (Long) -> Unit = {},
    val onCloseTabGroup: (Long) -> Unit = {},
    val onOpenTabDisplayFormPicker: () -> Unit = {},
    val onPickTabDisplayForm: (String) -> Unit = {},
    val onToggleTabDisplayForm: () -> Unit = {},
    val onRequestTabThumbnail: (Long) -> Unit = {},
    val onDropTabOnTab: (Long, Long) -> Unit = { _, _ -> },
    val onReorderTabInList: (Long, Long?, Long?) -> Unit = { _, _, _ -> },
)

/**
 * The extended features bundle.
 */
public data class ExtendedFeaturesBundle(
    val state: ExtendedFeaturesState = ExtendedFeaturesState(),
    val actions: ExtendedFeaturesActions = ExtendedFeaturesActions(),
)

/**
 * The local extended features.
 */
public val LocalExtendedFeatures: ProvidableCompositionLocal<ExtendedFeaturesBundle> = compositionLocalOf { ExtendedFeaturesBundle() }
