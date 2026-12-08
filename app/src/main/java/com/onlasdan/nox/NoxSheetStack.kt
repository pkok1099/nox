package com.onlasdan.nox

import androidx.compose.runtime.Composable
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.components.NoxBottomSheetStack
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel

/** Inputs for the bottom sheet stack overlay. */
internal data class SheetStackOverlayInputs(
    /** The browser view model. */
    val viewModel: BrowserViewModel,
    /** The sheet stack. */
    val sheetStack: List<NoxSheet>,
    /** The settings. */
    val settings: NoxSettings,
    /** Called to finish the activity when clear-on-exit is confirmed. */
    val onFinish: () -> Unit,
)

/**
 * The bottom sheet stack overlay of the app content.
 */
@Composable
internal fun NoxSheetStackOverlay(inputs: SheetStackOverlayInputs) =
    NoxBottomSheetStack(
        sheets = inputs.sheetStack,
        initialClearSelection = inputs.settings.clearDataSelection,
        onDismissTop = inputs.viewModel.sheetHandler::popSheet,
        onConfirmPadam = inputs.viewModel.clearDataHandler::confirmPadam,
        onConfirmClearOnExit = { confirmClearOnExit(inputs.viewModel, inputs.onFinish, it) },
        onPickUserAgent = inputs.viewModel.searchSettingsHandler::selectUserAgent,
        onOpenCustomUserAgent = { inputs.viewModel.sheetHandler.pushSheet(NoxSheet.CustomUserAgentInput()) },
        onSaveCustomUserAgent = inputs.viewModel.searchSettingsHandler::addCustomUserAgent,
        onPickSearchEngine = inputs.viewModel.searchSettingsHandler::selectSearchEngine,
        onOpenCustomSearchEngine = { inputs.viewModel.sheetHandler.pushSheet(NoxSheet.CustomSearchEngineInput()) },
        onSaveCustomSearchEngine = inputs.viewModel.searchSettingsHandler::addCustomSearchEngine,
        onPickHomepage = inputs.viewModel.searchSettingsHandler::selectHomepageMode,
        onSaveCustomHomepageUrl = inputs.viewModel.searchSettingsHandler::saveCustomHomepageUrl,
        onPickDownloadManager = inputs.viewModel.downloadSettingsHandler::selectDownloadManager,
        onPickDownloadLocation = inputs.viewModel.downloadSettingsHandler::selectDownloadLocation,
        onPickVideoPlayer = inputs.viewModel.downloadSettingsHandler::selectVideoPlayer,
        onPickAdBlock = { choice -> handleSheetAdBlockPick(inputs.viewModel, choice, inputs.settings) },
        onPickTextSize = inputs.viewModel.displaySettingsHandler::selectTextSizePercent,
        onPickOrientation = inputs.viewModel.displaySettingsHandler::selectOrientation,
        onPickLanguage = inputs.viewModel.displaySettingsHandler::selectLanguage,
        onPickFont = inputs.viewModel.displaySettingsHandler::selectFont,
    )

/** Confirms the clear-on-exit sheet: clears data, closes sheets and finishes the activity. */
internal fun confirmClearOnExit(
    viewModel: BrowserViewModel,
    onFinish: () -> Unit,
    selection: ClearDataSelection,
) {
    viewModel.clearDataHandler.executeClearData(selection)
    viewModel.sheetHandler.clearSheets()
    onFinish()
}

/** Applies the ad-block picker choice, toggling ad blocking when it changes. */
internal fun handleSheetAdBlockPick(
    viewModel: BrowserViewModel,
    choice: String,
    settings: NoxSettings,
) {
    viewModel.sheetHandler.popSheet()
    val enable = choice == "Enabled"
    if (enable != settings.adBlockingEnabled) {
        viewModel.adBlockingHandler.toggleAdBlocking()
    }
}
