package com.onlasdan.nox

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.onlasdan.nox.ui.screens.AboutScreen
import com.onlasdan.nox.ui.screens.CustomizationScreen
import com.onlasdan.nox.ui.screens.CustomizeContextMenuScreen
import com.onlasdan.nox.ui.screens.CustomizeMenuScreen
import com.onlasdan.nox.ui.screens.DnsSettingsScreen
import com.onlasdan.nox.ui.screens.FontSettingsScreen
import com.onlasdan.nox.ui.screens.ProxySettingsScreen
import com.onlasdan.nox.ui.screens.ThemeSettingsScreen
import com.onlasdan.nox.ui.state.NoxRoute
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel

@Composable
internal fun SavedPagesDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val savedPages by viewModel.savedPages.collectAsStateWithLifecycle()
    com.onlasdan.nox.ui.screens.SavedPagesScreen(
        savedPages = savedPages,
        onBack = { navController.popBackStack() },
        onOpenSavedPage = viewModel::openSavedPageOffline,
        onDeleteSavedPage = viewModel::deleteSavedPage,
    )
}

@Composable
internal fun WebDavSyncDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val isSyncingWebDav by viewModel.isSyncingWebDav.collectAsStateWithLifecycle()
    val effectiveSettings = collectEffectiveSettings(viewModel)
    val context = LocalContext.current
    com.onlasdan.nox.ui.screens.WebDavSyncScreen(
        settings = effectiveSettings,
        isSyncing = isSyncingWebDav,
        onBack = { navController.popBackStack() },
        onSaveWebDavConfig = viewModel::saveWebDavConfig,
        onUploadSync = viewModel::uploadWebDavSync,
        onDownloadSync = viewModel::downloadWebDavSync,
        onExportFullDataUri = { uri -> viewModel.exportFullBackupToUri(context, uri) },
        onImportFullDataUri = { uri ->
            viewModel.importFullBackupFromUri(context, uri)
        },
    )
}

@Composable
internal fun CustomizationDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    CustomizationScreen(
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onUpdateCustomization = viewModel::updateCustomization,
    )
}

@Composable
internal fun CustomizeMenuDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    CustomizeMenuScreen(
        activeItems = effectiveSettings.activeMenuItems,
        onBack = { navController.popBackStack() },
        onToggleItem = viewModel::toggleMenuItemInMenu,
        onMoveItem = viewModel::moveMenuItem,
        onReset = viewModel::resetMenuItems,
    )
}

@Composable
internal fun CustomizeContextMenuDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    CustomizeContextMenuScreen(
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onToggleItem = viewModel::toggleContextMenuItem,
        onReset = viewModel::resetContextMenuItems,
    )
}

@Composable
internal fun ProxySettingsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    ProxySettingsScreen(
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onApplyProxy = viewModel::applyProxySettings,
    )
}

@Composable
internal fun DnsSettingsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val dnsTestState by viewModel.dnsTestState.collectAsStateWithLifecycle()
    val effectiveSettings = collectEffectiveSettings(viewModel)
    DnsSettingsScreen(
        settings = effectiveSettings,
        dnsTestState = dnsTestState,
        onBack = { navController.popBackStack() },
        onApplyDns = viewModel::applyDnsSettings,
        onTestDns = viewModel::testDnsResolution,
    )
}

@Composable
internal fun FontSettingsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    FontSettingsScreen(
        settings = settings,
        onBack = { navController.popBackStack() },
        onSelectFontFamily = { family -> viewModel.updateSettings { it.copy(fontChoice = family) } },
        onUiFontScaleChange = { pct ->
            viewModel.updateSettings { it.copy(uiFontScalePercent = coerceUiFontScale(pct)) }
        },
        onWebpageTextSizeChange = { pct ->
            viewModel.updateSettings {
                it.copy(
                    siteConfig = it.siteConfig.copy(textSizePercent = coerceWebTextSize(pct)),
                )
            }
        },
    )
}

@Composable
internal fun ThemeSettingsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    ThemeSettingsScreen(
        settings = settings,
        onBack = { navController.popBackStack() },
        onToggleNightMode = viewModel::toggleNightMode,
        onToggleDynamicColor = viewModel::toggleDynamicColor,
        onToggleBlurEffect = {
            viewModel.updateCustomization { cfg -> cfg.copy(backdropStyle = toggleBackdropStyle(cfg.backdropStyle)) }
        },
    )
}
