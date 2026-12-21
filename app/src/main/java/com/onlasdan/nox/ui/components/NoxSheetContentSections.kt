package com.onlasdan.nox.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Content of the confirm and clear-on-exit sheets.
 */
@Composable
internal fun SheetConfirmContent(
    sheet: NoxSheet,
    initialClearSelection: ClearDataSelection,
    callbacks: SheetConfirmCallbacks,
) {
    when (sheet) {
        is NoxSheet.PadamConfirm -> {
            PadamConfirmContent(sheet = sheet, callbacks = callbacks)
        }

        is NoxSheet.ClearOnExit -> {
            ClearOnExitContent(initialClearSelection = initialClearSelection, callbacks = callbacks)
        }

        else -> {
            // No other confirm sheet types exist.
        }
    }
}

/**
 * Content of the picker and custom input sheets.
 */
@Composable
internal fun SheetPickerInputContent(sheet: NoxSheet, callbacks: SheetContentCallbacks) {
    val searchEngine = callbacks.searchEngine
    when (sheet) {
        is NoxSheet.UserAgentPicker -> UserAgentPickerContent(sheet = sheet, userAgent = callbacks.userAgent)
        is NoxSheet.CustomUserAgentInput -> CustomUserAgentInputContent(userAgent = callbacks.userAgent)
        is NoxSheet.SearchEnginePicker -> SearchEnginePickerContent(sheet = sheet, searchEngine = searchEngine)
        is NoxSheet.CustomSearchEngineInput -> CustomSearchEngineInputContent(inputs = callbacks.inputs)
        else -> SheetHomepageInputContent(sheet, callbacks)
    }
}

/** Content of the homepage picker and custom homepage input sheets. */
@Composable
private fun SheetHomepageInputContent(sheet: NoxSheet, callbacks: SheetContentCallbacks) {
    when (sheet) {
        is NoxSheet.HomepagePicker -> HomepagePickerContent(sheet = sheet, inputs = callbacks.inputs)
        is NoxSheet.CustomHomepageUrlInput -> CustomHomepageUrlInputContent(sheet = sheet, inputs = callbacks.inputs)
        else -> Unit
    }
}

/**
 * Content of the download, video, ad block and text size picker sheets.
 */
@Composable
internal fun SheetOptionContent(sheet: NoxSheet, callbacks: SheetContentCallbacks) {
    when (sheet) {
        is NoxSheet.DownloadLocationPicker -> DownloadLocationContent(sheet = sheet, options = callbacks.options)
        is NoxSheet.VideoPlayerPicker -> VideoPlayerPickerContent(sheet = sheet, options = callbacks.options)
        is NoxSheet.AdBlockingPreview -> AdBlockingPreviewContent(options = callbacks.options)
        is NoxSheet.TextSizeQuickPicker -> TextSizeQuickPickerContent(sheet = sheet, options = callbacks.options)
        else -> SheetPickerOnlyContent(sheet)
    }
}

/** Content of the picker sheets that need no callbacks. */
@Composable
private fun SheetPickerOnlyContent(sheet: NoxSheet) {
    when (sheet) {
        is NoxSheet.RightSidebarPicker -> RightSidebarPickerContent(sheet = sheet)
        is NoxSheet.TabDisplayFormPicker -> TabDisplayFormPickerContent(sheet = sheet)
        is NoxSheet.AddressBarButtonPicker -> AddressBarButtonPickerContent(sheet = sheet)
        else -> Unit
    }
}

/**
 * Content of the display picker sheets.
 */
@Composable
internal fun SheetDisplayContent(sheet: NoxSheet, callbacks: SheetContentCallbacks) {
    when (sheet) {
        is NoxSheet.OrientationPicker -> OrientationPickerContent(sheet = sheet, display = callbacks.display)
        is NoxSheet.LanguagePicker -> LanguagePickerContent(sheet = sheet, display = callbacks.display)
        is NoxSheet.FontPicker -> FontPickerContent(sheet = sheet, display = callbacks.display)
        is NoxSheet.TranslatePicker -> TranslatePickerRows(sheet = sheet, onDismissTop = callbacks.confirm.onDismissTop)
        else -> Unit
    }
}

/**
 * Picker rows for a fixed list of options.
 */
@Composable
internal fun OptionPickerRows(
    options: List<String>,
    current: String,
    onPick: (String) -> Unit,
) {
    options.forEach { opt ->
        PickerRow(label = sheetOptionLabelText(opt), selected = opt == current, onClick = { onPick(opt) })
    }
}

/**
 * Language rows of the translate picker sheet.
 */
@Composable
private fun TranslatePickerRows(sheet: NoxSheet.TranslatePicker, onDismissTop: () -> Unit) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    Text(
        text = stringResource(R.string.browser_translate_privacy_disclosure),
        style = MaterialTheme.typography.bodySmall,
        color = LocalNoxColors.current.muted,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp)
                .testTag("translate_privacy_disclosure"),
    )
    TRANSLATE_PICKER_LANGUAGES.forEach { code ->
        PickerRow(
            label = translateLanguageLabelText(code),
            selected = code == sheet.currentLang,
            onClick = {
                onDismissTop()
                ext.actions.onTranslateToLang(code)
            },
        )
    }
}
