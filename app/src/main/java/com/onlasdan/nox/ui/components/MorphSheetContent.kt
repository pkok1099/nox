@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.DownloadEntity
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.data.model.CustomizationSettings
import com.onlasdan.nox.data.model.DnsProviderMode
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.ReaderTheme
import com.onlasdan.nox.data.model.SiteConfig
import com.onlasdan.nox.data.repository.AppPreferences
import com.onlasdan.nox.ui.screens.MenuPanelContent
import com.onlasdan.nox.ui.screens.TabSwitcherPanelContent
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.DnsTestState
import com.onlasdan.nox.ui.state.MorphSheet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Data of the sheet content inside the pill.
 */
internal data class MorphSheetContentState(
    val tabs: List<BrowserTab> = emptyList(),
    val activeTab: BrowserTab? = null,
    /**
     * Live flows of the tabs and the active tab. The tab switcher collects
     * these inside its own composition, so it recomposes when tabs change
     * even if the AnimatedContent subtree holds a stale snapshot.
     */
    val tabsFlow: StateFlow<List<BrowserTab>> = MutableStateFlow(emptyList()),
    val activeTabFlow: StateFlow<BrowserTab?> = MutableStateFlow(null),
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val history: List<HistoryEntity> = emptyList(),
    val downloads: List<DownloadEntity> = emptyList(),
    val settings: NoxSettings = NoxSettings(),
    val appPreferences: AppPreferences = AppPreferences(),
    val dnsTestState: DnsTestState = DnsTestState(),
    val cacheSizeMb: Double = 0.0,
    val isIncognitoNext: Boolean = false,
    val stackDepth: Int = 1,
    val showSettingsBack: Boolean = false,
)

/**
 * Actions of the sheet content inside the pill.
 */
internal data class MorphSheetContentActions(
    val onBack: () -> Unit = {},
    val onCollapseAll: () -> Unit = {},
    val onPushMorph: (MorphSheet) -> Unit = {},
    val onPopMorph: () -> Unit = {},
    val onSelectTab: (Long) -> Unit = {},
    val onCloseTab: (Long) -> Unit = {},
    val onNewTab: () -> Unit = {},
    val onReloadActive: () -> Unit = {},
    val onMenuItemClick: (String) -> Unit = {},
    val onReorderMenuItems: (List<String>) -> Unit = {},
    val onOpenUserAgent: () -> Unit = {},
    val onClearCache: () -> Unit = {},
    val onOpenClearData: () -> Unit = {},
    val onOpenSiteConfig: () -> Unit = {},
    val onOpenPasswordManager: () -> Unit = {},
    val onToggleNightMode: () -> Unit = {},
    val onToggleFollowSystemDark: () -> Unit = {},
    val onToggleShowImages: () -> Unit = {},
    val onToggleSearchSuggestions: () -> Unit = {},
    val onOpenReaderMode: () -> Unit = {},
    val onOpenToolbars: () -> Unit = {},
    val onOpenCustomization: () -> Unit = {},
    val onOpenCustomizeMenu: () -> Unit = {},
    val onOpenCustomizeContext: () -> Unit = {},
    val onOpenHomepage: () -> Unit = {},
    val onOpenSearchEngine: () -> Unit = {},
    val onOpenDownloadLocation: () -> Unit = {},
    val onOpenVideoPlayer: () -> Unit = {},
    val onToggleUndoCloseTab: () -> Unit = {},
    val onToggleClearOnExit: () -> Unit = {},
    val onOpenPrivacy: () -> Unit = {},
    val onOpenAdvanced: () -> Unit = {},
    val onOpenProxy: () -> Unit = {},
    val onOpenDns: () -> Unit = {},
    val onOpenLanguage: () -> Unit = {},
    val onOpenOrientation: () -> Unit = {},
    val onOpenFont: () -> Unit = {},
    val onOpenTheme: () -> Unit = {},
    val onOpenAbout: () -> Unit = {},
    val onOpenUrlFromData: (String, String) -> Unit = { _, _ -> },
    val onDeleteBookmark: (Long) -> Unit = {},
    val onImportBookmarksUri: (Uri) -> Unit = {},
    val onExportBookmarksUri: (Uri) -> Unit = {},
    val onExportBookmarksHtmlUri: ((Uri) -> Unit)? = null,
    val onDeleteHistoryItem: (Long) -> Unit = {},
    val onClearAllHistory: () -> Unit = {},
    val onExportHistoryJsonUri: ((Uri) -> Unit)? = null,
    val onExportHistoryCsvUri: ((Uri) -> Unit)? = null,
    val onOpenDownloadFile: (DownloadEntity) -> Unit = {},
    val onCopyDownloadUrl: (DownloadEntity) -> Unit = {},
    val onRetryDownload: (DownloadEntity) -> Unit = {},
    val onDeleteDownload: (DownloadEntity) -> Unit = {},
    val onClearDownloads: () -> Unit = {},
    val onFindInPage: () -> Unit = {},
    val onViewSource: () -> Unit = {},
    val onReaderMode: () -> Unit = {},
    val onConfirmClearData: (ClearDataSelection) -> Unit = {},
    val onUpdateSiteConfig: ((SiteConfig) -> SiteConfig) -> Unit = {},
    val onToggleReaderConfirm: () -> Unit = {},
    val onSelectReaderTheme: (ReaderTheme) -> Unit = {},
    val onReaderTextSizeChange: (Int) -> Unit = {},
    val onUpdateSettings: ((NoxSettings) -> NoxSettings) -> Unit = {},
    val onToggleAdvanced: (String) -> Unit = {},
    val onUpdateCustomization: ((CustomizationSettings) -> CustomizationSettings) -> Unit = {},
    val onToggleCustomizeMenuItem: (String) -> Unit = {},
    val onMoveCustomizeMenuItem: (String, Boolean) -> Unit = { _, _ -> },
    val onResetCustomizeMenuItems: () -> Unit = {},
    val onToggleContextMenuItem: (String) -> Unit = {},
    val onResetContextMenuItems: () -> Unit = {},
    val onApplyProxy: (Boolean, String, Int) -> Unit = { _, _, _ -> },
    val onApplyDns: (DnsProviderMode, String) -> Unit = { _, _ -> },
    val onTestDns: (String, DnsProviderMode, String) -> Unit = { _, _, _ -> },
    val onToastMessage: (String) -> Unit = {},
    val onConfirmPadam: () -> Unit = {},
    val onConfirmClearOnExit: (ClearDataSelection) -> Unit = {},
    val onPickUserAgent: (String) -> Unit = {},
    val onOpenCustomUserAgent: () -> Unit = {},
    val onSaveCustomUserAgent: (String) -> Unit = {},
    val onPickSearchEngine: (String) -> Unit = {},
    val onOpenCustomSearchEngine: () -> Unit = {},
    val onSaveCustomSearchEngine: (String, String, String) -> Unit = { _, _, _ -> },
    val onPickHomepage: (String) -> Unit = {},
    val onSaveCustomHomepageUrl: (String) -> Unit = {},
    val onPickDownloadLocation: (String) -> Unit = {},
    val onPickVideoPlayer: (String) -> Unit = {},
    val onPickAdBlock: (String) -> Unit = {},
    val onPickTextSize: (Int) -> Unit = {},
    val onPickOrientation: (String) -> Unit = {},
    val onPickLanguage: (String) -> Unit = {},
    val onPickFont: (String) -> Unit = {},
    val onToggleAutoHide: () -> Unit = {},
    val onToggleTabBar: () -> Unit = {},
    val onCycleUrlFieldContent: () -> Unit = {},
    val onToggleDnt: () -> Unit = {},
    val onToggleWebRtc: () -> Unit = {},
    val onToggleDoNotSell: () -> Unit = {},
    val onToggleHttpsOnly: () -> Unit = {},
    val onAddHttpAllowlist: (String) -> Unit = { _ -> },
    val onRemoveHttpAllowlist: (String) -> Unit = { _ -> },
    val onSetNextLaunchCleanupEnabled: (Boolean) -> Unit = {},
    val onSetNextLaunchCleanupIntervalDays: (Int) -> Unit = {},
    val onToggleOfferToSave: () -> Unit = {},
    val onSelectFontFamily: (String) -> Unit = {},
    val onUiFontScaleChange: (Int) -> Unit = {},
    val onWebpageTextSizeChange: (Int) -> Unit = {},
    val onToggleDynamicColor: () -> Unit = {},
    val onToggleBlurEffect: () -> Unit = {},
)

/**
 * Tab switcher sheet content.
 */
@Composable
internal fun MorphSheetTabsContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    // Collect the live flows here, inside the sheet content, so the switcher
    // recomposes when tabs change even if the AnimatedContent subtree was
    // composed from a stale sheet-content snapshot.
    val tabs by state.tabsFlow.collectAsStateWithLifecycle()
    val activeTab by state.activeTabFlow.collectAsStateWithLifecycle()
    TabSwitcherPanelContent(
        tabs = tabs,
        activeTabId = activeTab?.id,
        onSelectTab = actions.onSelectTab,
        onCloseTab = actions.onCloseTab,
        onNewTab = actions.onNewTab,
        onReloadActive = actions.onReloadActive,
        onDone = actions.onCollapseAll,
    )
}

/**
 * Menu sheet content.
 */
@Composable
internal fun MorphSheetMenuContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    MenuPanelContent(
        settings = state.settings,
        isDesktopActive = state.activeTab?.isDesktopSite == true,
        isIncognitoNext = state.isIncognitoNext,
        onMenuItemClick = actions.onMenuItemClick,
        onReorderMenuItems = actions.onReorderMenuItems,
        onCustomizeMenu = actions.onOpenCustomizeMenu,
        stageKey = MorphSheet.Menu,
    )
}
