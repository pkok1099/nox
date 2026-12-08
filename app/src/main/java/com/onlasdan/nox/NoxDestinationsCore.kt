package com.onlasdan.nox

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.data.model.NoxSettings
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
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeTabId by viewModel.activeTabId.collectAsStateWithLifecycle()
    val pendingIncognito by viewModel.pendingIncognito.collectAsStateWithLifecycle()
    TabSwitcherScreen(
        tabs = tabs,
        activeTabId = activeTabId,
        onSelectTab = viewModel::selectTab,
        onCloseTab = viewModel::closeTab,
        onNewTab = {
            viewModel.createNewTab(
                incognito = pendingIncognito,
                switchToBrowser = true,
            )
        },
        onReloadActive = viewModel::reloadActiveTab,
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
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val pendingIncognito by viewModel.pendingIncognito.collectAsStateWithLifecycle()
    val effectiveSettings = collectEffectiveSettings(viewModel)
    MenuScreen(
        settings = effectiveSettings,
        isDesktopActive = activeTab?.isDesktopSite == true,
        isIncognitoNext = pendingIncognito,
        onMenuItemClick = handleMenuAction,
        onReorderMenuItems = viewModel::reorderMenuItems,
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
        onFindInPage = viewModel::openFindInPage,
        onViewSource = viewModel::openViewSource,
        onReaderMode = viewModel::openReaderMode,
        onToggleShowImages = viewModel::toggleShowImages,
        onOpenUserAgent = {
            viewModel.pushSheet(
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
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val context = LocalContext.current
    BookmarksScreen(
        bookmarks = bookmarks,
        onBack = { navController.popBackStack() },
        onOpenBookmark = { url, title -> viewModel.openOrSwitchToUrl(url, title) },
        onDeleteBookmark = viewModel::deleteBookmark,
        onImportUri = { uri -> viewModel.importBookmarksFromUri(context, uri) },
        onExportUri = { uri -> viewModel.exportBookmarksToUri(context, uri) },
    )
}

@Composable
internal fun HistoryDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val history by viewModel.history.collectAsStateWithLifecycle()
    HistoryScreen(
        history = history,
        onBack = { navController.popBackStack() },
        onOpenHistory = { url, title -> viewModel.openOrSwitchToUrl(url, title) },
        onDeleteHistoryItem = viewModel::deleteHistoryItem,
        onClearAllHistory = viewModel::clearHistory,
    )
}

@Composable
internal fun DownloadsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val effectiveSettings = collectEffectiveSettings(viewModel)
    val context = LocalContext.current
    DownloadsScreen(
        downloads = downloads,
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onDownloadClick = { dl -> viewModel.openDownloadedFile(context, dl) },
    )
}

@Composable
internal fun SettingsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    val cacheSizeMb by viewModel.cacheSizeMb.collectAsStateWithLifecycle()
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
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    ClearDataScreen(
        initialSelection = settings.clearDataSelection,
        onBack = { navController.popBackStack() },
        onConfirmClear = viewModel::executeClearData,
    )
}

@Composable
internal fun SiteConfigDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    SiteConfigScreen(
        siteConfig = settings.siteConfig,
        userAgentName = settings.userAgentName,
        onBack = { navController.popBackStack() },
        onOpenUserAgent = {
            viewModel.pushSheet(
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
        onUpdateSiteConfig = viewModel::updateSiteConfig,
    )
}
