package com.onlasdan.nox

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onlasdan.nox.ui.screens.BrowserScreenActions
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel

@Composable
internal fun BrowserScreenActions.withDataBAAActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onSelectReaderTheme = viewModel.appearanceSettingsHandler::setReaderTheme,
        onReaderTextSizeChange = viewModel.appearanceSettingsHandler::setReaderTextSize,
        onUpdateSettings = viewModel.state::updateSettings,
    )

@Composable
internal fun BrowserScreenActions.withDataBABAActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onToggleAdvanced = { key ->
            viewModel.state.updateSettings { cfg ->
                cfg.copy(advanced = toggleAdvancedSetting(cfg.advanced, key))
            }
        },
    )

@Composable
internal fun BrowserScreenActions.withDataBABBActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onUpdateCustomization = viewModel.state::updateCustomization,
    )

@Composable
internal fun BrowserScreenActions.withDataBBActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onToggleCustomizeMenuItem = viewModel.menuSettingsHandler::toggleMenuItemInMenu,
        onMoveCustomizeMenuItem = viewModel.menuSettingsHandler::moveMenuItem,
        onResetCustomizeMenuItems = viewModel.menuSettingsHandler::resetMenuItems,
        onToggleContextMenuItem = viewModel.menuSettingsHandler::toggleContextMenuItem,
        onResetContextMenuItems = viewModel.menuSettingsHandler::resetContextMenuItems,
    )

@Composable
internal fun BrowserScreenActions.withNetworkToastActions(viewModel: BrowserViewModel): BrowserScreenActions {
    val context = LocalContext.current
    return copy(
        onApplyProxy = viewModel.networkSettingsHandler::applyProxySettings,
        onApplyDns = viewModel.networkSettingsHandler::applyDnsSettings,
        onTestDns = viewModel.dnsTestHandler::testDnsResolution,
        onToastMessage = { msg -> viewModel.toastManager.showToast(msg) },
        onConfirmPadam = viewModel.clearDataHandler::confirmPadam,
        onConfirmClearOnExit = { sel ->
            viewModel.clearDataHandler.executeClearData(sel)
            viewModel.sheetHandler.clearSheets()
            (context as? Activity)?.finish()
        },
    )
}

@Composable
internal fun BrowserScreenActions.withPickersAActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onPickUserAgent = viewModel.searchSettingsHandler::selectUserAgent,
        onOpenCustomUserAgent = {
            viewModel.sheetHandler.pushSheet(
                NoxSheet.CustomUserAgentInput(),
            )
        },
        onSaveCustomUserAgent = viewModel.searchSettingsHandler::addCustomUserAgent,
        onPickSearchEngine = viewModel.searchSettingsHandler::selectSearchEngine,
        onOpenCustomSearchEngine = {
            viewModel.sheetHandler.pushSheet(
                NoxSheet.CustomSearchEngineInput(),
            )
        },
        onSaveCustomSearchEngine = viewModel.searchSettingsHandler::addCustomSearchEngine,
        onPickDownloadManager = viewModel.downloadSettingsHandler::selectDownloadManager,
    )

@Composable
internal fun BrowserScreenActions.withPickersBActions(viewModel: BrowserViewModel): BrowserScreenActions {
    val settings by viewModel.state.settings.collectAsStateWithLifecycle()
    return copy(
        onPickDownloadLocation = viewModel.downloadSettingsHandler::selectDownloadLocation,
        onPickVideoPlayer = viewModel.downloadSettingsHandler::selectVideoPlayer,
        onPickAdBlock = { choice ->
            viewModel.sheetHandler.popSheet()
            val enable = choice == "Enabled"
            if (enable != settings.adBlockingEnabled) {
                viewModel.adBlockingHandler.toggleAdBlocking()
            }
        },
        onPickTextSize = viewModel.displaySettingsHandler::selectTextSizePercent,
        onPickOrientation = viewModel.displaySettingsHandler::selectOrientation,
        onPickLanguage = viewModel.displaySettingsHandler::selectLanguage,
        onPickFont = viewModel.displaySettingsHandler::selectFont,
    )
}
