package com.onlasdan.nox

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.onlasdan.nox.ui.screens.AdBlockingScreenActions
import com.onlasdan.nox.ui.screens.AdBlockingScreenState
import com.onlasdan.nox.ui.screens.AdvancedScreen
import com.onlasdan.nox.ui.screens.PasswordManagerScreen
import com.onlasdan.nox.ui.screens.PrivacyScreen
import com.onlasdan.nox.ui.screens.ReaderModeScreen
import com.onlasdan.nox.ui.screens.ToolbarsScreen
import com.onlasdan.nox.ui.state.NoxRoute
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel

@Composable
internal fun ReaderModeDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    ReaderModeScreen(
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onToggleConfirm = {
            viewModel.updateSettings {
                it.copy(readerRequireConfirmation = !it.readerRequireConfirmation)
            }
        },
        onSelectTheme = viewModel::setReaderTheme,
        onTextSizeChange = viewModel::setReaderTextSize,
    )
}

@Composable
internal fun ToolbarsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    ToolbarsScreen(
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onToggleAutoHide = { viewModel.updateSettings { it.copy(autoHideToolbars = !it.autoHideToolbars) } },
        onToggleTabBar = { viewModel.updateSettings { it.copy(enableTabBar = !it.enableTabBar) } },
        onCycleUrlFieldContent = {
            viewModel.updateSettings { it.copy(urlFieldContent = cycleUrlFieldContent(it.urlFieldContent)) }
        },
        onToggleColorMode = { viewModel.updateSettings { it.copy(colorModeAutoAdjust = !it.colorModeAutoAdjust) } },
    )
}

@Composable
internal fun PrivacyDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    PrivacyScreen(
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onToggleDnt = {
            viewModel.updateSettings {
                it.copy(
                    privacy = it.privacy.copy(doNotTrack = !it.privacy.doNotTrack),
                )
            }
        },
        onToggleWebRtc = {
            viewModel.updateSettings { it.copy(privacy = it.privacy.copy(disableWebRtc = !it.privacy.disableWebRtc)) }
        },
        onToggleDoNotSell = {
            viewModel.updateSettings {
                it.copy(privacy = it.privacy.copy(doNotSellOrShareData = !it.privacy.doNotSellOrShareData))
            }
        },
    )
}

@Composable
internal fun AdvancedDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    AdvancedScreen(
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onToggle = { key ->
            viewModel.updateSettings { cfg ->
                cfg.copy(advanced = toggleAdvancedSetting(cfg.advanced, key))
            }
        },
    )
}

@Composable
internal fun PasswordManagerDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    PasswordManagerScreen(
        offerToSave = effectiveSettings.offerToSavePasswords,
        onBack = { navController.popBackStack() },
        onToggleOfferToSave = {
            viewModel.updateSettings {
                it.copy(offerToSavePasswords = !it.offerToSavePasswords)
            }
        },
        neverSaveDomains = effectiveSettings.neverSavePasswordDomains,
    )
}

@Composable
internal fun AdBlockingDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val state = collectAdBlockingState(viewModel)
    var actions = AdBlockingScreenActions()
    actions = actions.withNavActions(navController)
    actions = actions.withFiltersActions(viewModel)
    com.onlasdan.nox.ui.screens.AdBlockingScreen(
        state = state,
        actions = actions,
    )
}

@Composable
internal fun ScriptsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val userScripts by viewModel.userScripts.collectAsStateWithLifecycle()
    val isUpdatingScripts by viewModel.isUpdatingScripts.collectAsStateWithLifecycle()
    val effectiveSettings = collectEffectiveSettings(viewModel)
    com.onlasdan.nox.ui.screens.ScriptsScreen(
        settings = effectiveSettings,
        scripts = userScripts,
        isUpdatingScripts = isUpdatingScripts,
        onBack = { navController.popBackStack() },
        onToggleScriptsEnabled = viewModel::toggleScriptsEnabled,
        onCycleUpdateInterval = viewModel::cycleScriptsUpdateInterval,
        onUpdateAllScripts = viewModel::updateAllUserScripts,
        onSaveScript = viewModel::saveUserScript,
        onToggleScript = viewModel::toggleUserScript,
        onDeleteScript = viewModel::deleteUserScript,
    )
}

@Composable
internal fun ResourceSnifferDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val sniffedResources by viewModel.sniffedResources.collectAsStateWithLifecycle()
    val effectiveSettings = collectEffectiveSettings(viewModel)
    val context = LocalContext.current
    com.onlasdan.nox.ui.screens.ResourceSnifferScreen(
        resources = sniffedResources,
        onBack = { navController.popBackStack() },
        onRescan = viewModel::rescanSnifferForActiveTab,
        onCopyUrl = { url -> viewModel.copyTextToClipboard(context, "URL media", url) },
        onDownloadResource = viewModel::downloadSniffedResource,
        onPlayExternal = { item -> viewModel.playMediaExternally(context, item) },
        onClear = viewModel::clearSniffedResources,
        showPopupButton = effectiveSettings.advanced.showSnifferButton,
        onToggleShowPopupButton = viewModel::toggleShowSnifferButton,
    )
}

@Composable
internal fun NetworkLogDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val networkLogs by viewModel.networkLogs.collectAsStateWithLifecycle()
    val context = LocalContext.current
    com.onlasdan.nox.ui.screens.NetworkLogScreen(
        entries = networkLogs,
        onBack = { navController.popBackStack() },
        onCopyUrl = { url -> viewModel.copyTextToClipboard(context, "URL", url) },
        onBlockDomain = { dom -> viewModel.addCustomAdFilter("||$dom^") },
        onClear = viewModel::clearNetworkLogs,
    )
}
