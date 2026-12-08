package com.onlasdan.nox

import androidx.compose.runtime.Composable
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.components.NoxBottomSheetStack
import com.onlasdan.nox.ui.components.SheetConfirmCallbacks
import com.onlasdan.nox.ui.components.SheetContentCallbacks
import com.onlasdan.nox.ui.components.SheetDisplayCallbacks
import com.onlasdan.nox.ui.components.SheetInputCallbacks
import com.onlasdan.nox.ui.components.SheetOptionCallbacks
import com.onlasdan.nox.ui.components.SheetSearchEngineCallbacks
import com.onlasdan.nox.ui.components.SheetUserAgentCallbacks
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
internal fun NoxSheetStackOverlay(inputs: SheetStackOverlayInputs) {
    NoxBottomSheetStack(
        sheets = inputs.sheetStack,
        callbacks =
            SheetContentCallbacks(
                confirm = sheetStackConfirmCallbacks(inputs.viewModel, inputs.onFinish),
                userAgent = sheetStackUserAgentCallbacks(inputs.viewModel),
                searchEngine = sheetStackSearchEngineCallbacks(inputs.viewModel),
                inputs = sheetStackInputCallbacks(inputs.viewModel),
                options = sheetStackOptionCallbacks(inputs.viewModel, inputs.settings),
                display = sheetStackDisplayCallbacks(inputs.viewModel),
            ),
        initialClearSelection = inputs.settings.clearDataSelection,
    )
}

/** The confirmation sheet callbacks for the bottom sheet stack overlay. */
private fun sheetStackConfirmCallbacks(viewModel: BrowserViewModel, onFinish: () -> Unit): SheetConfirmCallbacks =
    SheetConfirmCallbacks(
        onDismissTop = viewModel.sheetHandler::popSheet,
        onConfirmPadam = viewModel.clearDataHandler::confirmPadam,
        onConfirmClearOnExit = { confirmClearOnExit(viewModel, onFinish, it) },
    )

/** The user-agent sheet callbacks for the bottom sheet stack overlay. */
private fun sheetStackUserAgentCallbacks(viewModel: BrowserViewModel): SheetUserAgentCallbacks =
    SheetUserAgentCallbacks(
        onPickUserAgent = viewModel.searchSettingsHandler::selectUserAgent,
        onOpenCustomUserAgent = { viewModel.sheetHandler.pushSheet(NoxSheet.CustomUserAgentInput()) },
        onSaveCustomUserAgent = viewModel.searchSettingsHandler::addCustomUserAgent,
    )

/** The search-engine sheet callbacks for the bottom sheet stack overlay. */
private fun sheetStackSearchEngineCallbacks(viewModel: BrowserViewModel): SheetSearchEngineCallbacks =
    SheetSearchEngineCallbacks(
        onPickSearchEngine = viewModel.searchSettingsHandler::selectSearchEngine,
        onOpenCustomSearchEngine = { viewModel.sheetHandler.pushSheet(NoxSheet.CustomSearchEngineInput()) },
    )

/** The input sheet callbacks for the bottom sheet stack overlay. */
private fun sheetStackInputCallbacks(viewModel: BrowserViewModel): SheetInputCallbacks =
    SheetInputCallbacks(
        onSaveCustomSearchEngine = viewModel.searchSettingsHandler::addCustomSearchEngine,
        onSaveCustomHomepageUrl = viewModel.searchSettingsHandler::saveCustomHomepageUrl,
        onPickHomepage = viewModel.searchSettingsHandler::selectHomepageMode,
    )

/** The option sheet callbacks for the bottom sheet stack overlay. */
private fun sheetStackOptionCallbacks(viewModel: BrowserViewModel, settings: NoxSettings): SheetOptionCallbacks =
    SheetOptionCallbacks(
        onPickDownloadManager = viewModel.downloadSettingsHandler::selectDownloadManager,
        onPickDownloadLocation = viewModel.downloadSettingsHandler::selectDownloadLocation,
        onPickVideoPlayer = viewModel.downloadSettingsHandler::selectVideoPlayer,
        onPickAdBlock = { choice -> handleSheetAdBlockPick(viewModel, choice, settings) },
        onPickTextSize = viewModel.displaySettingsHandler::selectTextSizePercent,
    )

/** The display sheet callbacks for the bottom sheet stack overlay. */
private fun sheetStackDisplayCallbacks(viewModel: BrowserViewModel): SheetDisplayCallbacks =
    SheetDisplayCallbacks(
        onPickOrientation = viewModel.displaySettingsHandler::selectOrientation,
        onPickLanguage = viewModel.displaySettingsHandler::selectLanguage,
        onPickFont = viewModel.displaySettingsHandler::selectFont,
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
