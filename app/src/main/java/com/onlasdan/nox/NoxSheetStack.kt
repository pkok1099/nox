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
        onDismissTop = inputs.viewModel::popSheet,
        onConfirmPadam = inputs.viewModel::confirmPadam,
        onConfirmClearOnExit = { confirmClearOnExit(inputs.viewModel, inputs.onFinish, it) },
        onPickUserAgent = inputs.viewModel::selectUserAgent,
        onOpenCustomUserAgent = { inputs.viewModel.pushSheet(NoxSheet.CustomUserAgentInput()) },
        onSaveCustomUserAgent = inputs.viewModel::addCustomUserAgent,
        onPickSearchEngine = inputs.viewModel::selectSearchEngine,
        onOpenCustomSearchEngine = { inputs.viewModel.pushSheet(NoxSheet.CustomSearchEngineInput()) },
        onSaveCustomSearchEngine = inputs.viewModel::addCustomSearchEngine,
        onPickHomepage = inputs.viewModel::selectHomepageMode,
        onSaveCustomHomepageUrl = inputs.viewModel::saveCustomHomepageUrl,
        onPickDownloadManager = inputs.viewModel::selectDownloadManager,
        onPickDownloadLocation = inputs.viewModel::selectDownloadLocation,
        onPickVideoPlayer = inputs.viewModel::selectVideoPlayer,
        onPickAdBlock = { choice -> handleSheetAdBlockPick(inputs.viewModel, choice, inputs.settings) },
        onPickTextSize = inputs.viewModel::selectTextSizePercent,
        onPickOrientation = inputs.viewModel::selectOrientation,
        onPickLanguage = inputs.viewModel::selectLanguage,
        onPickFont = inputs.viewModel::selectFont,
    )

/** Confirms the clear-on-exit sheet: clears data, closes sheets and finishes the activity. */
internal fun confirmClearOnExit(
    viewModel: BrowserViewModel,
    onFinish: () -> Unit,
    selection: ClearDataSelection,
) {
    viewModel.executeClearData(selection)
    viewModel.clearSheets()
    onFinish()
}

/** Applies the ad-block picker choice, toggling ad blocking when it changes. */
internal fun handleSheetAdBlockPick(
    viewModel: BrowserViewModel,
    choice: String,
    settings: NoxSettings,
) {
    viewModel.popSheet()
    val enable = choice == "Enabled"
    if (enable != settings.adBlockingEnabled) {
        viewModel.toggleAdBlocking()
    }
}
