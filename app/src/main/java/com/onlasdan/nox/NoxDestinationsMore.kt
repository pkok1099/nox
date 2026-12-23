package com.onlasdan.nox

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.onlasdan.nox.ui.screens.CustomizationScreen
import com.onlasdan.nox.ui.screens.CustomizeContextMenuScreen
import com.onlasdan.nox.ui.screens.CustomizeMenuScreen
import com.onlasdan.nox.ui.screens.DnsSettingsScreen
import com.onlasdan.nox.ui.screens.FontSettingsScreen
import com.onlasdan.nox.ui.screens.ProxySettingsScreen
import com.onlasdan.nox.ui.screens.ThemeSettingsScreen
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel

@Composable
internal fun SavedPagesDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val savedPages by viewModel.state.savedPages.collectAsStateWithLifecycle()
    com.onlasdan.nox.ui.screens.SavedPagesScreen(
        savedPages = savedPages,
        onBack = { navController.popBackStack() },
        onOpenSavedPage = viewModel.savedPageHandler::openSavedPageOffline,
        onDeleteSavedPage = viewModel.savedPageHandler::deleteSavedPage,
    )
}

private val BrowserViewModel.backup
    get() = backupHandler

@Composable
internal fun WebDavSyncDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val isSyncingWebDav by viewModel.webDavSyncHandler.isSyncingWebDav.collectAsStateWithLifecycle()
    val pendingBackupConfirmation by viewModel.webDavSyncHandler.pendingConfirmation.collectAsStateWithLifecycle()
    val localPending by viewModel.backup.localPendingConfirmation.collectAsStateWithLifecycle()
    val context = LocalContext.current
    com.onlasdan.nox.ui.screens.WebDavSyncScreen(
        settings = collectEffectiveSettings(viewModel),
        isSyncing = isSyncingWebDav,
        onBack = { navController.popBackStack() },
        onSaveWebDavConfig = viewModel.backup::saveWebDavConfig,
        onUploadSync = viewModel.webDavSyncHandler::uploadWebDavSync,
        onDownloadSync = viewModel.webDavSyncHandler::downloadWebDavSync,
        pendingBackupConfirmation = pendingBackupConfirmation,
        onConfirmPendingBackupImport = viewModel.webDavSyncHandler::confirmPendingImport,
        onDismissPendingBackupImport = viewModel.webDavSyncHandler::dismissPendingImport,
        onRetryPendingBackupImport = viewModel.webDavSyncHandler::retryPendingImport,
        pendingLocalBackupConfirmation = localPending,
        onConfirmLocalBackupRestore = viewModel.backup.localRestore::confirm,
        onDismissLocalBackupRestore = viewModel.backup.localRestore::dismiss,
        onRetryLocalBackupRestore = viewModel.backup.localRestore::confirm,
        onExportFullDataUri = { uri, selection -> viewModel.backup.exportFullBackupToUri(context, uri, selection) },
        onImportFullDataUri = { uri, selection -> viewModel.backup.importFullBackupFromUri(context, uri, selection) },
    )
}

@Composable
internal fun CustomizationDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    CustomizationScreen(
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onUpdateCustomization = viewModel.state::updateCustomization,
    )
}

@Composable
internal fun CustomizeMenuDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    CustomizeMenuScreen(
        activeItems = effectiveSettings.activeMenuItems,
        onBack = { navController.popBackStack() },
        onToggleItem = viewModel.menuSettingsHandler::toggleMenuItemInMenu,
        onMoveItem = viewModel.menuSettingsHandler::moveMenuItem,
        onReset = viewModel.menuSettingsHandler::resetMenuItems,
    )
}

@Composable
internal fun CustomizeContextMenuDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    CustomizeContextMenuScreen(
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onToggleItem = viewModel.menuSettingsHandler::toggleContextMenuItem,
        onReset = viewModel.menuSettingsHandler::resetContextMenuItems,
    )
}

@Composable
internal fun ProxySettingsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    ProxySettingsScreen(
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onApplyProxy = viewModel.networkSettingsHandler::applyProxySettings,
    )
}

@Composable
internal fun DnsSettingsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val dnsTestState by viewModel.dnsTestHandler.dnsTestState.collectAsStateWithLifecycle()
    val effectiveSettings = collectEffectiveSettings(viewModel)
    DnsSettingsScreen(
        settings = effectiveSettings,
        dnsTestState = dnsTestState,
        onBack = { navController.popBackStack() },
        onApplyDns = viewModel.networkSettingsHandler::applyDnsSettings,
        onTestDns = viewModel.dnsTestHandler::testDnsResolution,
    )
}

@Composable
internal fun FontSettingsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val settings by viewModel.state.settings.collectAsStateWithLifecycle()
    FontSettingsScreen(
        settings = settings,
        onBack = { navController.popBackStack() },
        onSelectFontFamily = { family -> viewModel.state.updateSettings { it.copy(fontChoice = family) } },
        onUiFontScaleChange = { pct ->
            viewModel.state.updateSettings { it.copy(uiFontScalePercent = coerceUiFontScale(pct)) }
        },
        onWebpageTextSizeChange = { pct ->
            viewModel.state.updateSettings {
                it.copy(
                    siteConfig = it.siteConfig.copy(textSizePercent = coerceWebTextSize(pct)),
                )
            }
        },
    )
}

@Composable
internal fun ThemeSettingsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val settings by viewModel.state.settings.collectAsStateWithLifecycle()
    ThemeSettingsScreen(
        settings = settings,
        onBack = { navController.popBackStack() },
        onToggleNightMode = viewModel.appearanceSettingsHandler::toggleNightMode,
        onToggleDynamicColor = viewModel.appearanceSettingsHandler::toggleDynamicColor,
        onToggleBlurEffect = {
            viewModel.state.updateCustomization { cfg ->
                cfg.copy(backdropStyle = toggleBackdropStyle(cfg.backdropStyle))
            }
        },
    )
}
