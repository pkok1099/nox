package com.onlasdan.nox.ui.screens

import androidx.compose.runtime.Composable
import com.onlasdan.nox.ui.components.MorphingNavbarPillOverlay

/**
 * Floating bottom chrome of [BrowserScreen]: the unified stackable morphing
 * navbar pill.
 *
 * Kept as a single call: MorphingNavbarPillOverlay takes one argument per
 * state value and callback, so the call alone is ~87 lines and still flags
 * LongMethod. Splitting it further would need that overlay (in another file)
 * to accept grouped state/actions parameters like [BrowserScreen] does.
 */
@Composable
internal fun BrowserMorphingNavbarPill(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    isPillExpanded: Boolean,
) {
    MorphingNavbarPillOverlay(
        visible =
            !state.isFullScreen &&
                !state.isEditingAddress &&
                state.viewSourceHtml == null &&
                state.readerContent == null &&
                (!state.toolbarsHidden || isPillExpanded),
        morphStack = state.morphStack,
        activeTab = state.activeTab,
        tabs = state.tabs,
        bookmarks = state.bookmarks,
        history = state.recentHistory,
        downloads = state.downloads,
        settings = state.settings,
        dnsTestState = state.dnsTestState,
        cacheSizeMb = state.cacheSizeMb,
        isIncognitoNext = state.isIncognitoNext,
        onBack = actions.onBack,
        onForward = actions.onForward,
        onHome = actions.onHome,
        onNewTabLongPress = actions.onNewTabLongPress,
        onSelectMorphRoot = actions.onSelectMorphRoot,
        onPushMorph = actions.onPushMorph,
        onPopMorph = actions.onPopMorph,
        onCollapseAll = actions.onCollapseAll,
        menuLowerToHalfTrigger = state.menuLowerToHalfTrigger,
        menuDismissTrigger = state.menuDismissTrigger,
        onMenuAnchorChanged = actions.onMenuAnchorChanged,
        onSelectTab = actions.onSelectTab,
        onCloseTab = actions.onCloseTab,
        onNewTab = actions.onNewTab,
        onReloadActive = actions.onReload,
        onMenuItemClick = actions.onMenuItemClick,
        onReorderMenuItems = actions.onReorderMenuItems,
        onOpenUserAgent = actions.onOpenUserAgent,
        onClearCache = actions.onClearCache,
        onToggleNightMode = actions.onToggleNightMode,
        onToggleFollowSystemDark = actions.onToggleFollowSystemDark,
        onToggleShowImages = actions.onToggleShowImages,
        onToggleSearchSuggestions = actions.onToggleSearchSuggestions,
        onOpenHomepage = actions.onOpenHomepagePicker,
        onOpenSearchEngine = actions.onOpenSearchEngine,
        onOpenDownloadManager = actions.onOpenDownloadManager,
        onOpenDownloadLocation = actions.onOpenDownloadLocation,
        onOpenVideoPlayer = actions.onOpenVideoPlayer,
        onToggleUndoCloseTab = actions.onToggleUndoCloseTab,
        onToggleClearOnExit = actions.onToggleClearOnExit,
        onOpenLanguage = actions.onOpenLanguage,
        onOpenOrientation = actions.onOpenOrientation,
        onOpenUrlFromData = actions.onOpenUrl,
        onDeleteBookmark = actions.onDeleteBookmark,
        onImportBookmarksUri = actions.onImportBookmarksUri,
        onExportBookmarksUri = actions.onExportBookmarksUri,
        onDeleteHistoryItem = actions.onDeleteHistoryItem,
        onClearAllHistory = actions.onClearAllHistory,
        onOpenDownloadFile = actions.onOpenDownloadFile,
        onFindInPage = actions.onOpenFindInPage,
        onViewSource = actions.onOpenViewSource,
        onReaderMode = actions.onOpenReader,
        onConfirmClearData = actions.onConfirmClearData,
        onUpdateSiteConfig = actions.onUpdateSiteConfig,
        onToggleReaderConfirm = actions.onToggleReaderConfirm,
        onSelectReaderTheme = actions.onSelectReaderTheme,
        onReaderTextSizeChange = actions.onReaderTextSizeChange,
        onUpdateSettings = actions.onUpdateSettings,
        onToggleAdvanced = actions.onToggleAdvanced,
        onUpdateCustomization = actions.onUpdateCustomization,
        onToggleCustomizeMenuItem = actions.onToggleCustomizeMenuItem,
        onMoveCustomizeMenuItem = actions.onMoveCustomizeMenuItem,
        onResetCustomizeMenuItems = actions.onResetCustomizeMenuItems,
        onToggleContextMenuItem = actions.onToggleContextMenuItem,
        onResetContextMenuItems = actions.onResetContextMenuItems,
        onApplyProxy = actions.onApplyProxy,
        onApplyDns = actions.onApplyDns,
        onTestDns = actions.onTestDns,
        onToastMessage = actions.onToastMessage,
        onConfirmPadam = actions.onConfirmPadam,
        onConfirmClearOnExit = actions.onConfirmClearOnExit,
        onPickUserAgent = actions.onPickUserAgent,
        onOpenCustomUserAgent = actions.onOpenCustomUserAgent,
        onSaveCustomUserAgent = actions.onSaveCustomUserAgent,
        onPickSearchEngine = actions.onPickSearchEngine,
        onOpenCustomSearchEngine = actions.onOpenCustomSearchEngine,
        onSaveCustomSearchEngine = actions.onSaveCustomSearchEngine,
        onPickHomepage = actions.onPickHomepage,
        onSaveCustomHomepageUrl = actions.onSaveCustomHomepageUrl,
        onPickDownloadManager = actions.onPickDownloadManager,
        onPickDownloadLocation = actions.onPickDownloadLocation,
        onPickVideoPlayer = actions.onPickVideoPlayer,
        onPickAdBlock = actions.onPickAdBlock,
        onPickTextSize = actions.onPickTextSize,
        onPickOrientation = actions.onPickOrientation,
        onPickLanguage = actions.onPickLanguage,
        onPickFont = actions.onPickFont,
    )
}
