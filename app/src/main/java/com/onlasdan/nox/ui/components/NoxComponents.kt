package com.onlasdan.nox.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.ui.state.NoxSheet

/** Duplicated string literals extracted as constants. */
internal const val MENU_LABEL_HISTORY = "History"

internal const val LOGO_LETTER_SPACING_SP = -1.8

internal const val DEFAULT_FAVICON_SIZE_DP = 34

internal const val SHEET_INPUT_DELAY_MS = 150L

internal const val SHEET_DRAG_EPSILON = 0.5f

internal const val NOISE_ALPHA_NIGHT = 0.04f

internal const val NOISE_ALPHA_DAY = 0.02f

internal const val SHEET_DRAG_DISMISS_THRESHOLD_PX = 140f

internal const val SLIDE_IN_DIVISOR = 5

internal const val SLIDE_OUT_DIVISOR = 6

internal const val MAX_TAB_COUNT_DISPLAY = 99

internal const val TAB_COUNT_TWO_DIGIT_FONT_SP = 10

internal const val TAB_COUNT_LARGE_FONT_SP = 8

internal const val TAB_COUNT_TWO_DIGIT_THRESHOLD = 10

private const val TEXT_SIZE_90_PERCENT = 90

private const val TEXT_SIZE_100_PERCENT = 100

private const val TEXT_SIZE_110_PERCENT = 110

private const val TEXT_SIZE_125_PERCENT = 125

private const val TEXT_SIZE_150_PERCENT = 150

internal val TEXT_SIZE_QUICK_OPTIONS =
    listOf(
        TEXT_SIZE_90_PERCENT,
        TEXT_SIZE_100_PERCENT,
        TEXT_SIZE_110_PERCENT,
        TEXT_SIZE_125_PERCENT,
        TEXT_SIZE_150_PERCENT,
    )

/**
 * Confirmation callbacks of a sheet.
 */
internal data class SheetConfirmCallbacks(
    val onDismissTop: () -> Unit,
    val onConfirmPadam: () -> Unit,
    val onConfirmClearOnExit: (ClearDataSelection) -> Unit,
)

/**
 * Picker callbacks for user-agent sheets.
 */
internal data class SheetUserAgentCallbacks(
    val onPickUserAgent: (String) -> Unit,
    val onOpenCustomUserAgent: () -> Unit,
    val onSaveCustomUserAgent: (String) -> Unit,
)

/**
 * Picker callbacks for search engine sheets.
 */
internal data class SheetSearchEngineCallbacks(
    val onPickSearchEngine: (String) -> Unit,
    val onOpenCustomSearchEngine: () -> Unit,
)

/**
 * Input callbacks for custom search engine and homepage sheets.
 */
internal data class SheetInputCallbacks(
    val onSaveCustomSearchEngine: (String, String, String) -> Unit,
    val onSaveCustomHomepageUrl: (String) -> Unit,
    val onPickHomepage: (String) -> Unit,
)

/**
 * Picker callbacks for download, video, ad block and text size sheets.
 */
internal data class SheetOptionCallbacks(
    val onPickDownloadManager: (String) -> Unit,
    val onPickDownloadLocation: (String) -> Unit,
    val onPickVideoPlayer: (String) -> Unit,
    val onPickAdBlock: (String) -> Unit,
    val onPickTextSize: (Int) -> Unit,
)

/**
 * Picker callbacks for display sheets.
 */
internal data class SheetDisplayCallbacks(
    val onPickOrientation: (String) -> Unit,
    val onPickLanguage: (String) -> Unit,
    val onPickFont: (String) -> Unit,
)

/**
 * All sheet content callbacks, grouped by sheet family.
 */
internal data class SheetContentCallbacks(
    val confirm: SheetConfirmCallbacks,
    val userAgent: SheetUserAgentCallbacks,
    val searchEngine: SheetSearchEngineCallbacks,
    val inputs: SheetInputCallbacks,
    val options: SheetOptionCallbacks,
    val display: SheetDisplayCallbacks,
)

/**
 * Displays the nox bottom sheet stack.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun NoxBottomSheetStack(
    sheets: List<NoxSheet>,
    onDismissTop: () -> Unit,
    onConfirmPadam: () -> Unit,
    onConfirmClearOnExit: (ClearDataSelection) -> Unit,
    onPickUserAgent: (String) -> Unit,
    onOpenCustomUserAgent: () -> Unit,
    onSaveCustomUserAgent: (String) -> Unit,
    onPickSearchEngine: (String) -> Unit,
    onOpenCustomSearchEngine: () -> Unit,
    onSaveCustomSearchEngine: (String, String, String) -> Unit,
    onPickHomepage: (String) -> Unit,
    onSaveCustomHomepageUrl: (String) -> Unit,
    onPickDownloadManager: (String) -> Unit,
    onPickDownloadLocation: (String) -> Unit,
    onPickVideoPlayer: (String) -> Unit,
    onPickAdBlock: (String) -> Unit,
    onPickTextSize: (Int) -> Unit,
    onPickOrientation: (String) -> Unit,
    onPickLanguage: (String) -> Unit,
    onPickFont: (String) -> Unit,
    initialClearSelection: ClearDataSelection,
) {
    val callbacks =
        SheetContentCallbacks(
            confirm = SheetConfirmCallbacks(onDismissTop, onConfirmPadam, onConfirmClearOnExit),
            userAgent = SheetUserAgentCallbacks(onPickUserAgent, onOpenCustomUserAgent, onSaveCustomUserAgent),
            searchEngine = SheetSearchEngineCallbacks(onPickSearchEngine, onOpenCustomSearchEngine),
            inputs = SheetInputCallbacks(onSaveCustomSearchEngine, onSaveCustomHomepageUrl, onPickHomepage),
            options =
                SheetOptionCallbacks(
                    onPickDownloadManager,
                    onPickDownloadLocation,
                    onPickVideoPlayer,
                    onPickAdBlock,
                    onPickTextSize,
                ),
            display = SheetDisplayCallbacks(onPickOrientation, onPickLanguage, onPickFont),
        )
    NoxBottomSheetStack(sheets = sheets, callbacks = callbacks, initialClearSelection = initialClearSelection)
}

/** Displays the nox bottom sheet stack with grouped callbacks. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun NoxBottomSheetStack(
    sheets: List<NoxSheet>,
    callbacks: SheetContentCallbacks,
    initialClearSelection: ClearDataSelection,
) {
    SheetStackVisibility(sheets = sheets, callbacks = callbacks, initialClearSelection = initialClearSelection)
}

/** The animated visibility wrapper of the sheet stack. */
@Composable
private fun SheetStackVisibility(
    sheets: List<NoxSheet>,
    callbacks: SheetContentCallbacks,
    initialClearSelection: ClearDataSelection,
) {
    val memory = rememberSheetStackMemory(sheets = sheets)
    AnimatedVisibility(
        visible = sheets.isNotEmpty(),
        enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
    ) {
        SheetStackContent(memory = memory, callbacks = callbacks, initialClearSelection = initialClearSelection)
    }
}

/**
 * Displays the column scope.
 */
@Composable
public fun ColumnScope.NoxSheetContentBody(
    sheet: NoxSheet,
    initialClearSelection: ClearDataSelection,
    onDismissTop: () -> Unit,
    onConfirmPadam: () -> Unit,
    onConfirmClearOnExit: (ClearDataSelection) -> Unit,
    onPickUserAgent: (String) -> Unit,
    onOpenCustomUserAgent: () -> Unit,
    onSaveCustomUserAgent: (String) -> Unit,
    onPickSearchEngine: (String) -> Unit,
    onOpenCustomSearchEngine: () -> Unit,
    onSaveCustomSearchEngine: (String, String, String) -> Unit,
    onPickHomepage: (String) -> Unit,
    onSaveCustomHomepageUrl: (String) -> Unit,
    onPickDownloadManager: (String) -> Unit,
    onPickDownloadLocation: (String) -> Unit,
    onPickVideoPlayer: (String) -> Unit,
    onPickAdBlock: (String) -> Unit,
    onPickTextSize: (Int) -> Unit,
    onPickOrientation: (String) -> Unit,
    onPickLanguage: (String) -> Unit,
    onPickFont: (String) -> Unit,
) {
    val callbacks =
        SheetContentCallbacks(
            confirm = SheetConfirmCallbacks(onDismissTop, onConfirmPadam, onConfirmClearOnExit),
            userAgent = SheetUserAgentCallbacks(onPickUserAgent, onOpenCustomUserAgent, onSaveCustomUserAgent),
            searchEngine = SheetSearchEngineCallbacks(onPickSearchEngine, onOpenCustomSearchEngine),
            inputs = SheetInputCallbacks(onSaveCustomSearchEngine, onSaveCustomHomepageUrl, onPickHomepage),
            options =
                SheetOptionCallbacks(
                    onPickDownloadManager,
                    onPickDownloadLocation,
                    onPickVideoPlayer,
                    onPickAdBlock,
                    onPickTextSize,
                ),
            display = SheetDisplayCallbacks(onPickOrientation, onPickLanguage, onPickFont),
        )
    NoxSheetContentBody(sheet = sheet, initialClearSelection = initialClearSelection, callbacks = callbacks)
}

/** Displays the column scope with grouped callbacks. */
@Composable
internal fun ColumnScope.NoxSheetContentBody(
    sheet: NoxSheet,
    initialClearSelection: ClearDataSelection,
    callbacks: SheetContentCallbacks,
) {
    SheetContentSections(sheet = sheet, initialClearSelection = initialClearSelection, callbacks = callbacks)
}

/** Renders the content sections of a sheet for its callbacks. */
@Composable
internal fun SheetContentSections(
    sheet: NoxSheet,
    initialClearSelection: ClearDataSelection,
    callbacks: SheetContentCallbacks,
) {
    SheetConfirmContent(sheet = sheet, initialClearSelection = initialClearSelection, callbacks = callbacks.confirm)
    SheetPickerInputContent(sheet = sheet, callbacks = callbacks)
    SheetOptionContent(sheet = sheet, callbacks = callbacks)
    SheetDisplayContent(sheet = sheet, callbacks = callbacks)
    SheetInfoContent(sheet = sheet, onDismissTop = callbacks.confirm.onDismissTop)
}
