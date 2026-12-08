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
        onSelectReaderTheme = viewModel::setReaderTheme,
        onReaderTextSizeChange = viewModel::setReaderTextSize,
        onUpdateSettings = viewModel::updateSettings,
    )

@Composable
internal fun BrowserScreenActions.withDataBABAActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onToggleAdvanced = { key ->
            viewModel.updateSettings { cfg ->
                cfg.copy(advanced = toggleAdvancedSetting(cfg.advanced, key))
            }
        },
    )

@Composable
internal fun BrowserScreenActions.withDataBABBActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onUpdateCustomization = viewModel::updateCustomization,
    )

@Composable
internal fun BrowserScreenActions.withDataBBActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onToggleCustomizeMenuItem = viewModel::toggleMenuItemInMenu,
        onMoveCustomizeMenuItem = viewModel::moveMenuItem,
        onResetCustomizeMenuItems = viewModel::resetMenuItems,
        onToggleContextMenuItem = viewModel::toggleContextMenuItem,
        onResetContextMenuItems = viewModel::resetContextMenuItems,
    )

@Composable
internal fun BrowserScreenActions.withNetworkToastActions(viewModel: BrowserViewModel): BrowserScreenActions {
    val context = LocalContext.current
    return copy(
        onApplyProxy = viewModel::applyProxySettings,
        onApplyDns = viewModel::applyDnsSettings,
        onTestDns = viewModel::testDnsResolution,
        onToastMessage = { msg -> viewModel.showToast(msg) },
        onConfirmPadam = viewModel::confirmPadam,
        onConfirmClearOnExit = { sel ->
            viewModel.executeClearData(sel)
            viewModel.clearSheets()
            (context as? Activity)?.finish()
        },
    )
}

@Composable
internal fun BrowserScreenActions.withPickersAActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onPickUserAgent = viewModel::selectUserAgent,
        onOpenCustomUserAgent = {
            viewModel.pushSheet(
                NoxSheet.CustomUserAgentInput(),
            )
        },
        onSaveCustomUserAgent = viewModel::addCustomUserAgent,
        onPickSearchEngine = viewModel::selectSearchEngine,
        onOpenCustomSearchEngine = {
            viewModel.pushSheet(
                NoxSheet.CustomSearchEngineInput(),
            )
        },
        onSaveCustomSearchEngine = viewModel::addCustomSearchEngine,
        onPickDownloadManager = viewModel::selectDownloadManager,
    )

@Composable
internal fun BrowserScreenActions.withPickersBActions(viewModel: BrowserViewModel): BrowserScreenActions {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    return copy(
        onPickDownloadLocation = viewModel::selectDownloadLocation,
        onPickVideoPlayer = viewModel::selectVideoPlayer,
        onPickAdBlock = { choice ->
            viewModel.popSheet()
            val enable = choice == "Enabled"
            if (enable != settings.adBlockingEnabled) {
                viewModel.toggleAdBlocking()
            }
        },
        onPickTextSize = viewModel::selectTextSizePercent,
        onPickOrientation = viewModel::selectOrientation,
        onPickLanguage = viewModel::selectLanguage,
        onPickFont = viewModel::selectFont,
    )
}
