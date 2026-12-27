package com.onlasdan.nox

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.data.repository.HistoryExportFormat
import com.onlasdan.nox.ui.screens.BookmarksScreen
import com.onlasdan.nox.ui.screens.ClearDataScreen
import com.onlasdan.nox.ui.screens.DownloadsScreen
import com.onlasdan.nox.ui.screens.HistoryScreen
import com.onlasdan.nox.ui.screens.MenuScreen
import com.onlasdan.nox.ui.screens.SettingsScreen
import com.onlasdan.nox.ui.screens.SettingsScreenActions
import com.onlasdan.nox.ui.screens.SettingsScreenState
import com.onlasdan.nox.ui.screens.SiteConfigScreen
import com.onlasdan.nox.ui.screens.TabSwitcherScreen
import com.onlasdan.nox.ui.screens.ToolsScreen
import com.onlasdan.nox.ui.state.NoxRoute
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel

@Composable
internal fun TabsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val tabs by viewModel.state.tabs.collectAsStateWithLifecycle()
    val activeTabId by viewModel.state.activeTabId.collectAsStateWithLifecycle()
    val pendingIncognito by viewModel.state.pendingIncognito.collectAsStateWithLifecycle()
    TabSwitcherScreen(
        tabs = tabs,
        activeTabId = activeTabId,
        onSelectTab = viewModel.tabLifecycleHandler::selectTab,
        onCloseTab = viewModel.tabCloseHandler::closeTab,
        onNewTab = {
            viewModel.tabLifecycleHandler.createNewTab(
                incognito = pendingIncognito,
                switchToBrowser = true,
            )
        },
        onReloadActive = viewModel.tabNavigationHandler::reloadActiveTab,
        onDone = {
            navController.popBackStack(NoxRoute.Browser, inclusive = false)
        },
    )
}

@Composable
internal fun MenuDestination(
    viewModel: BrowserViewModel,
    navController: NavHostController,
    handleMenuAction: (String) -> Unit,
) {
    val activeTab by viewModel.state.activeTab.collectAsStateWithLifecycle()
    val pendingIncognito by viewModel.state.pendingIncognito.collectAsStateWithLifecycle()
    val effectiveSettings = collectEffectiveSettings(viewModel)
    MenuScreen(
        settings = effectiveSettings,
        isDesktopActive = activeTab?.isDesktopSite == true,
        isIncognitoNext = pendingIncognito,
        onMenuItemClick = handleMenuAction,
        onReorderMenuItems = viewModel.menuSettingsHandler::reorderMenuItems,
        onCustomizeMenu = { navController.navigate(NoxRoute.CustomizeMenu) },
        onClose = { navController.popBackStack() },
    )
}

@Composable
internal fun ToolsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    ToolsScreen(
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onFindInPage = viewModel.findHandler::openFindInPage,
        onViewSource = viewModel.readerHandler::openViewSource,
        onReaderMode = viewModel.readerHandler::openReaderMode,
        onToggleShowImages = viewModel.displaySettingsHandler::toggleShowImages,
        onOpenUserAgent = {
            viewModel.sheetHandler.pushSheet(
                NoxSheet.UserAgentPicker(
                    current = effectiveSettings.userAgentName,
                    options =
                        (
                            NoxDefaults.builtinUserAgents +
                                effectiveSettings.customUserAgents
                        ).map { it.name },
                ),
            )
        },
        onOpenSiteConfig = { navController.navigate(NoxRoute.SiteConfig) },
    )
}

@Composable
internal fun BookmarksDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val bookmarks by viewModel.state.bookmarks.collectAsStateWithLifecycle()
    val context = LocalContext.current
    BookmarksScreen(
        bookmarks = bookmarks,
        onBack = { navController.popBackStack() },
        onOpenBookmark = { url, title -> viewModel.tabOpenHandler.openOrSwitchToUrl(url, title) },
        onDeleteBookmark = viewModel.historyHandler::deleteBookmark,
        onImportUri = { uri -> viewModel.bookmarkHandler.importBookmarksFromUri(context, uri) },
        onExportUri = { uri -> viewModel.bookmarkHandler.exportBookmarksToUri(context, uri) },
        onExportHtmlUri = { uri ->
            viewModel.bookmarkHandler.exportBookmarksToUri(context, uri, html = true)
        },
    )
}

@Composable
internal fun HistoryDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val history by viewModel.state.history.collectAsStateWithLifecycle()
    val context = LocalContext.current
    HistoryScreen(
        history = history,
        onBack = { navController.popBackStack() },
        onOpenHistory = { url, title -> viewModel.tabOpenHandler.openOrSwitchToUrl(url, title) },
        onDeleteHistoryItem = viewModel.historyHandler::deleteHistoryItem,
        onClearAllHistory = viewModel.historyHandler::clearHistory,
        onExportHistoryJsonUri = { uri ->
            viewModel.historyHandler.exportHistoryToUri(context, uri, HistoryExportFormat.JSON)
        },
        onExportHistoryCsvUri = { uri ->
            viewModel.historyHandler.exportHistoryToUri(context, uri, HistoryExportFormat.CSV)
        },
        onImportHistoryUri = { uri ->
            viewModel.historyHandler.importHistoryFromUri(context, uri)
        },
    )
}

@Composable
internal fun DownloadsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val downloads by viewModel.state.downloads.collectAsStateWithLifecycle()
    val effectiveSettings = collectEffectiveSettings(viewModel)
    val context = LocalContext.current
    val downloadActions = viewModel.downloadSettingsHandler.downloadActions
    DownloadsScreen(
        downloads = downloads,
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onDownloadClick = { dl -> viewModel.downloadSettingsHandler.openDownloadedFile(context, dl) },
        onCopyDownloadUrl = { dl -> downloadActions.copyDownloadUrl(context, dl) },
        onRetryDownload = downloadActions::retryDownload,
        onDeleteDownload = downloadActions::deleteDownload,
        onClearDownloads = downloadActions::clearDownloads,
    )
}

@Composable
internal fun SettingsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    val cacheSizeMb by viewModel.cacheHandler.cacheSizeMb.collectAsStateWithLifecycle()
    val state =
        SettingsScreenState(
            settings = effectiveSettings,
            cacheSizeMb = cacheSizeMb,
        )
    var actions = SettingsScreenActions()
    actions = actions.withTogglesAActions(viewModel, navController)
    actions = actions.withTogglesBActions(viewModel)
    actions = actions.withNavigationAActions(viewModel, navController, effectiveSettings)
    actions = actions.withNavigationBActions(navController)
    actions = actions.withNavigationCActions(viewModel, effectiveSettings)
    actions = actions.withNavigationDActions(viewModel, effectiveSettings)
    actions = actions.withNavigationEActions(viewModel, navController, effectiveSettings)
    actions = actions.withNavigationFActions(viewModel, navController, effectiveSettings)
    SettingsScreen(
        state = state,
        actions = actions,
    )
}

@Composable
internal fun ClearDataDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val settings by viewModel.state.settings.collectAsStateWithLifecycle()
    ClearDataScreen(
        initialSelection = settings.clearDataSelection,
        onBack = { navController.popBackStack() },
        onConfirmClear = viewModel.clearDataHandler::executeClearData,
    )
}

@Composable
internal fun SiteConfigDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val settings by viewModel.state.settings.collectAsStateWithLifecycle()
    SiteConfigScreen(
        siteConfig = settings.siteConfig,
        userAgentName = settings.userAgentName,
        onBack = { navController.popBackStack() },
        onOpenUserAgent = {
            viewModel.sheetHandler.pushSheet(
                NoxSheet.UserAgentPicker(
                    current = settings.userAgentName,
                    options =
                        (NoxDefaults.builtinUserAgents + settings.customUserAgents)
                            .map {
                                it.name
                            },
                ),
            )
        },
        onUpdateSiteConfig = viewModel.state::updateSiteConfig,
    )
}
