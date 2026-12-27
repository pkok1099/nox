@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R
import com.onlasdan.nox.data.repository.AD_BLOCK_CONFIG_SELECTION
import com.onlasdan.nox.ui.screens.AdBlockingScreenActions
import com.onlasdan.nox.ui.screens.AdBlockingScreenState
import com.onlasdan.nox.ui.screens.BookmarksScreen
import com.onlasdan.nox.ui.screens.DownloadsScreen
import com.onlasdan.nox.ui.screens.HistoryScreen
import com.onlasdan.nox.ui.screens.NetworkLogScreen
import com.onlasdan.nox.ui.screens.ResourceSnifferScreen
import com.onlasdan.nox.ui.screens.SavedPagesScreen
import com.onlasdan.nox.ui.screens.ToolsScreen
import com.onlasdan.nox.ui.screens.lastBlockedAd
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.viewmodel.nextUpdateInterval

/**
 * Tools sheet content.
 */
@Composable
internal fun MorphSheetToolsContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    ToolsScreen(
        settings = state.settings,
        onBack = actions.onPopMorph,
        onFindInPage = actions.onFindInPage,
        onViewSource = actions.onViewSource,
        onReaderMode = actions.onReaderMode,
        onToggleShowImages = actions.onToggleShowImages,
        onOpenUserAgent = actions.onOpenUserAgent,
        onOpenSiteConfig = actions.onOpenSiteConfig,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Bookmarks sheet content.
 */
@Composable
internal fun MorphSheetBookmarksContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    BookmarksScreen(
        bookmarks = state.bookmarks,
        onBack = actions.onPopMorph,
        onOpenBookmark = actions.onOpenUrlFromData,
        onDeleteBookmark = actions.onDeleteBookmark,
        onImportUri = actions.onImportBookmarksUri,
        onExportUri = actions.onExportBookmarksUri,
        onExportHtmlUri = actions.onExportBookmarksHtmlUri,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * History sheet content.
 */
@Composable
internal fun MorphSheetHistoryContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    HistoryScreen(
        history = state.history,
        onBack = actions.onPopMorph,
        onOpenHistory = actions.onOpenUrlFromData,
        onDeleteHistoryItem = actions.onDeleteHistoryItem,
        onClearAllHistory = actions.onClearAllHistory,
        onExportHistoryJsonUri = actions.onExportHistoryJsonUri,
        onExportHistoryCsvUri = actions.onExportHistoryCsvUri,
        onImportHistoryUri = actions.onImportHistoryUri,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Downloads sheet content.
 */
@Composable
internal fun MorphSheetDownloadsContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    DownloadsScreen(
        downloads = state.downloads,
        settings = state.settings,
        onBack = actions.onPopMorph,
        onDownloadClick = actions.onOpenDownloadFile,
        onCopyDownloadUrl = actions.onCopyDownloadUrl,
        onRetryDownload = actions.onRetryDownload,
        onDeleteDownload = actions.onDeleteDownload,
        onClearDownloads = actions.onClearDownloads,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Saved pages sheet content.
 */
@Composable
internal fun MorphSheetSavedPagesContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    val ext = LocalExtendedFeatures.current
    SavedPagesScreen(
        savedPages = ext.state.savedPages,
        onBack = actions.onPopMorph,
        onOpenSavedPage = ext.actions.onOpenSavedPageFile,
        onDeleteSavedPage = ext.actions.onDeleteSavedPage,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Resource sniffer sheet content.
 */
@Composable
internal fun MorphSheetResourceSnifferContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    val ext = LocalExtendedFeatures.current
    val clipboardMediaUrlLabel = stringResource(R.string.browser_clipboard_media_url)
    ResourceSnifferScreen(
        resources = ext.state.sniffedResources,
        onBack = actions.onPopMorph,
        onRescan = ext.actions.onRescanSniffer,
        onCopyUrl = { url -> ext.actions.onCopyText(clipboardMediaUrlLabel, url) },
        onDownloadResource = ext.actions.onDownloadSniffed,
        onPlayExternal = ext.actions.onPlaySniffedExternal,
        onClear = ext.actions.onClearSniffer,
        showPopupButton = state.settings.advanced.showSnifferButton,
        onToggleShowPopupButton = ext.actions.onToggleShowSnifferButton,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Network log sheet content.
 */
@Composable
internal fun MorphSheetNetworkLogContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    val ext = LocalExtendedFeatures.current
    val clipboardUrlLabel = stringResource(R.string.browser_clipboard_url)
    NetworkLogScreen(
        entries = ext.state.networkLogs,
        onBack = actions.onPopMorph,
        onCopyUrl = { url -> ext.actions.onCopyText(clipboardUrlLabel, url) },
        onBlockDomain = ext.actions.onBlockDomainFromLog,
        onClear = ext.actions.onClearNetworkLog,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * State of the ad blocking screen of a morph sheet.
 */
@Composable
internal fun morphAdBlockingScreenState(state: MorphSheetContentState): AdBlockingScreenState {
    val ext = LocalExtendedFeatures.current
    val lastBlocked = remember(ext.state.networkLogs) { lastBlockedAd(ext.state.networkLogs) }
    return AdBlockingScreenState(
        settings = state.settings,
        subscriptions = ext.state.adFilterSubscriptions,
        blockedSessionCount = ext.state.blockedSessionCount,
        activeTabBlockedCount = ext.state.activeTabBlockedCount,
        totalAdsBlocked = ext.state.totalAdsBlocked,
        activeRuleCount = ext.state.activeAdRuleCount,
        isUpdatingFilters = ext.state.isUpdatingFilters,
        inSheet = true,
        lastBlocked = lastBlocked,
    )
}

/**
 * Actions of the ad blocking screen of a morph sheet.
 */
@Composable
internal fun morphAdBlockingScreenActions(actions: MorphSheetContentActions): AdBlockingScreenActions {
    val ext = LocalExtendedFeatures.current
    return AdBlockingScreenActions(
        onBack = actions.onPopMorph,
        onToggleEnabled = ext.actions.onToggleAdBlocking,
        onToggleBuiltin = ext.actions.onToggleBuiltinAdFilters,
        onAddCustomFilter = ext.actions.onAddCustomAdFilter,
        onRemoveCustomFilter = ext.actions.onRemoveCustomAdFilter,
        onRemoveCosmeticSelector = ext.actions.onRemoveCosmeticSelector,
        onAddSubscription = ext.actions.onAddAdSubscription,
        onToggleSubscription = ext.actions.onToggleAdSubscription,
        onDeleteSubscription = ext.actions.onDeleteAdSubscription,
        onUpdateAllSubscriptions = ext.actions.onUpdateAllAdSubscriptions,
        onStartMarkAsAd = ext.actions.onStartMarkAsAd,
        onCloseSheet = actions.onCollapseAll,
        onCycleFilterUpdateInterval = {
            actions.onUpdateSettings { cfg ->
                cfg.copy(adFilterUpdateInterval = nextUpdateInterval(cfg.adFilterUpdateInterval))
            }
        },
        onExportConfigUri = { uri -> ext.actions.onExportFullBackup(uri, AD_BLOCK_CONFIG_SELECTION) },
        onImportConfigUri = { uri -> ext.actions.onImportFullBackup(uri, AD_BLOCK_CONFIG_SELECTION) },
    )
}
