package com.onlasdan.nox

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.onlasdan.nox.ui.screens.AdBlockingScreenActions
import com.onlasdan.nox.ui.screens.AdvancedScreen
import com.onlasdan.nox.ui.screens.PasswordManagerScreen
import com.onlasdan.nox.ui.screens.PrivacyScreen
import com.onlasdan.nox.ui.screens.ReaderModeScreen
import com.onlasdan.nox.ui.screens.ToolbarsScreen
import com.onlasdan.nox.ui.screens.lastBlockedAd
import com.onlasdan.nox.ui.screens.toNextLaunchCleanupUiState
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel

@Composable
internal fun ReaderModeDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    ReaderModeScreen(
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onToggleConfirm = {
            viewModel.state.updateSettings {
                it.copy(readerRequireConfirmation = !it.readerRequireConfirmation)
            }
        },
        onSelectTheme = viewModel.appearanceSettingsHandler::setReaderTheme,
        onTextSizeChange = viewModel.appearanceSettingsHandler::setReaderTextSize,
    )
}

@Composable
internal fun ToolbarsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    ToolbarsScreen(
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onToggleAutoHide = { viewModel.state.updateSettings { it.copy(autoHideToolbars = !it.autoHideToolbars) } },
        onToggleTabBar = { viewModel.state.updateSettings { it.copy(enableTabBar = !it.enableTabBar) } },
        onCycleUrlFieldContent = {
            viewModel.state.updateSettings { it.copy(urlFieldContent = cycleUrlFieldContent(it.urlFieldContent)) }
        },
    )
}

@Composable
internal fun PrivacyDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    val appPreferences by viewModel.state.appPreferences.collectAsStateWithLifecycle()
    PrivacyScreen(
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onToggleDnt = {
            viewModel.state.updateSettings { it.copy(privacy = it.privacy.copy(doNotTrack = !it.privacy.doNotTrack)) }
        },
        onToggleWebRtc = {
            viewModel.state.updateSettings {
                it.copy(privacy = it.privacy.copy(disableWebRtc = !it.privacy.disableWebRtc))
            }
        },
        onToggleDoNotSell = {
            viewModel.state.updateSettings {
                it.copy(privacy = it.privacy.copy(doNotSellOrShareData = !it.privacy.doNotSellOrShareData))
            }
        },
        httpsOnlyActions = viewModel.httpsOnlyHandler.uiActions(effectiveSettings.privacy.httpsOnly),
        nextLaunchCleanup = appPreferences.toNextLaunchCleanupUiState(),
        nextLaunchCleanupActions = viewModel.nextLaunchCleanupHandler.uiActions(),
    )
}

@Composable
internal fun AdvancedDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    AdvancedScreen(
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onToggle = { key ->
            viewModel.state.updateSettings { cfg ->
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
            viewModel.state.updateSettings {
                it.copy(offerToSavePasswords = !it.offerToSavePasswords)
            }
        },
        neverSaveDomains = effectiveSettings.neverSavePasswordDomains,
    )
}

@Composable
internal fun AdBlockingDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val networkLogs by viewModel.networkBufferHandler.networkLogs.collectAsStateWithLifecycle()
    val lastBlocked = remember(networkLogs) { lastBlockedAd(networkLogs) }
    val state = collectAdBlockingState(viewModel).copy(lastBlocked = lastBlocked)
    val context = LocalContext.current
    var actions = AdBlockingScreenActions()
    actions = actions.withNavActions(navController)
    actions = actions.withFiltersActions(viewModel)
    actions = actions.withConfigActions(viewModel = viewModel, context = context)
    com.onlasdan.nox.ui.screens.AdBlockingScreen(
        state = state,
        actions = actions,
    )
}

@Composable
internal fun ScriptsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val userScripts by viewModel.state.userScripts.collectAsStateWithLifecycle()
    val isUpdatingScripts by viewModel.userScriptHandler.isUpdatingScripts.collectAsStateWithLifecycle()
    val effectiveSettings = collectEffectiveSettings(viewModel)
    com.onlasdan.nox.ui.screens.ScriptsScreen(
        settings = effectiveSettings,
        scripts = userScripts,
        isUpdatingScripts = isUpdatingScripts,
        onBack = { navController.popBackStack() },
        onToggleScriptsEnabled = viewModel.scriptSettingsHandler::toggleScriptsEnabled,
        onCycleUpdateInterval = viewModel.scriptSettingsHandler::cycleScriptsUpdateInterval,
        onUpdateAllScripts = viewModel.userScriptHandler::updateAllUserScripts,
        onSaveScript = viewModel.userScriptHandler::saveUserScript,
        onToggleScript = viewModel.userScriptHandler::toggleUserScript,
        onDeleteScript = viewModel.userScriptHandler::deleteUserScript,
    )
}

@Composable
internal fun ResourceSnifferDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val sniffedResources by viewModel.networkBufferHandler.sniffedResources.collectAsStateWithLifecycle()
    val effectiveSettings = collectEffectiveSettings(viewModel)
    val context = LocalContext.current
    com.onlasdan.nox.ui.screens.ResourceSnifferScreen(
        resources = sniffedResources,
        onBack = { navController.popBackStack() },
        onRescan = viewModel.snifferHandler::rescanSnifferForActiveTab,
        onCopyUrl = { url ->
            viewModel.pageActionHandler.copyTextToClipboard(
                context,
                viewModel.localizedString(R.string.msg_clipboard_media_url_label),
                url,
            )
        },
        onDownloadResource = viewModel.snifferHandler::downloadSniffedResource,
        onPlayExternal = { item -> viewModel.mediaPlayerHandler.playMediaExternally(context, item) },
        onClear = viewModel.snifferHandler::clearSniffedResources,
        showPopupButton = effectiveSettings.advanced.showSnifferButton,
        onToggleShowPopupButton = viewModel.displaySettingsHandler::toggleShowSnifferButton,
    )
}

@Composable
internal fun NetworkLogDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val networkLogs by viewModel.networkBufferHandler.networkLogs.collectAsStateWithLifecycle()
    val context = LocalContext.current
    com.onlasdan.nox.ui.screens.NetworkLogScreen(
        entries = networkLogs,
        onBack = { navController.popBackStack() },
        onCopyUrl = { url ->
            viewModel.pageActionHandler.copyTextToClipboard(
                context,
                viewModel.localizedString(R.string.msg_clipboard_url_label),
                url,
            )
        },
        onBlockDomain = { dom -> viewModel.adBlockingHandler.addCustomAdFilter("||$dom^") },
        onClear = viewModel.snifferHandler::clearNetworkLogs,
    )
}
