package com.onlasdan.nox.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.NoxSheet

/**
 * Content of the right sidebar picker sheet.
 */
@Composable
internal fun RightSidebarPickerContent(sheet: NoxSheet.RightSidebarPicker) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    listOf("Tab Switcher", MENU_LABEL_HISTORY).forEach { opt ->
        PickerRow(
            label = sheetOptionLabelText(opt),
            selected = opt == sheet.current,
            onClick = { ext.actions.onPickRightSidebarContent(opt) },
        )
    }
}

/**
 * Content of the tab display form picker sheet.
 */
@Composable
internal fun TabDisplayFormPickerContent(sheet: NoxSheet.TabDisplayFormPicker) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    listOf("List", "Grid").forEach { opt ->
        PickerRow(label = sheetOptionLabelText(opt), selected = opt == sheet.current, onClick = {
            ext.actions.onPickTabDisplayForm(opt)
        })
    }
}

/**
 * Content of the address bar button picker sheet.
 */
@Composable
internal fun AddressBarButtonPickerContent(sheet: NoxSheet.AddressBarButtonPicker) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    listOf("Tab", MENU_LABEL_HISTORY).forEach { opt ->
        PickerRow(label = sheetOptionLabelText(opt), selected = opt == sheet.current, onClick = {
            ext.actions.onPickAddressBarButton(opt)
        })
    }
}

/**
 * Content of the video player picker sheet.
 */
@Composable
internal fun VideoPlayerPickerContent(sheet: NoxSheet.VideoPlayerPicker, options: SheetOptionCallbacks) {
    OptionPickerRows(
        options = listOf("Berbagi sistem", "Pemutar Video", "1DM", "Perambaan 1DM", "VLC"),
        current = sheet.current,
        onPick = options.onPickVideoPlayer,
    )
}

/**
 * Content of the ad blocking preview sheet.
 */
@Composable
internal fun AdBlockingPreviewContent(options: SheetOptionCallbacks) {
    listOf("Disabled", "Enabled").forEach { opt ->
        PickerRow(
            label = sheetOptionLabelText(opt),
            selected = opt == "Disabled",
            onClick = { options.onPickAdBlock(opt) },
        )
    }
}

/**
 * Content of the text size quick picker sheet.
 */
@Composable
internal fun TextSizeQuickPickerContent(sheet: NoxSheet.TextSizeQuickPicker, options: SheetOptionCallbacks) {
    TEXT_SIZE_QUICK_OPTIONS.forEach { pct ->
        PickerRow(
            label = stringResource(R.string.browser_text_size_percent, pct),
            selected = pct == sheet.currentPercent,
            onClick = { options.onPickTextSize(pct) },
        )
    }
}

/**
 * Content of the orientation picker sheet.
 */
@Composable
internal fun OrientationPickerContent(sheet: NoxSheet.OrientationPicker, display: SheetDisplayCallbacks) {
    OptionPickerRows(
        options = listOf("System", "Portrait", "Landscape"),
        current = sheet.current,
        onPick = display.onPickOrientation,
    )
}

/**
 * Content of the language picker sheet.
 *
 * Options stay as the canonical stored values (`"Indonesian"`/`"English"`) so the persisted
 * setting and backup format are unchanged.
 */
@Composable
internal fun LanguagePickerContent(sheet: NoxSheet.LanguagePicker, display: SheetDisplayCallbacks) {
    OptionPickerRows(
        options = listOf("Indonesian", "English"),
        current = sheet.current,
        onPick = display.onPickLanguage,
    )
}

/**
 * Content of the font picker sheet.
 */
@Composable
internal fun FontPickerContent(sheet: NoxSheet.FontPicker, display: SheetDisplayCallbacks) {
    OptionPickerRows(
        options = listOf("Plus Jakarta Sans", "JetBrains Mono", "System Default"),
        current = sheet.current,
        onPick = display.onPickFont,
    )
}

/** The languages offered by the translate picker, as code to label pairs. */
internal val TRANSLATE_PICKER_LANGUAGES: List<String> =
    listOf("id", "en", "ja", "ko", "zh-CN", "ar", "es", "fr", "de")
