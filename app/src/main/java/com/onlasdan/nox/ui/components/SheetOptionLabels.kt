package com.onlasdan.nox.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R

/** Resource ids for picker option values; the stored option values themselves never change. */
private val SHEET_OPTION_LABEL_RESOURCES: Map<String, Int> =
    mapOf(
        "Tab Switcher" to R.string.browser_option_tab_switcher,
        "History" to R.string.history_title,
        "List" to R.string.browser_option_list,
        "Grid" to R.string.browser_option_grid,
        "Tab" to R.string.tabs_title,
        "Berbagi sistem" to R.string.browser_option_video_system_share,
        "Pemutar Video" to R.string.browser_option_video_player,
        "1DM" to R.string.browser_option_1dm,
        "Perambaan 1DM" to R.string.browser_option_1dm_browser,
        "VLC" to R.string.browser_option_vlc,
        "Disabled" to R.string.browser_option_disabled,
        "Enabled" to R.string.browser_option_enabled,
        "System" to R.string.browser_option_system,
        "Portrait" to R.string.browser_option_portrait,
        "Landscape" to R.string.browser_option_landscape,
        "Indonesian" to R.string.browser_language_name_indonesian,
        "English" to R.string.browser_language_name_english,
        "Plus Jakarta Sans" to R.string.browser_option_font_plus_jakarta,
        "JetBrains Mono" to R.string.browser_option_font_jetbrains_mono,
        "System Default" to R.string.browser_option_system_default,
    )

/** Resource ids for the translate picker language codes. */
private val TRANSLATE_LANGUAGE_LABEL_RESOURCES: Map<String, Int> =
    mapOf(
        "id" to R.string.browser_language_name_indonesian,
        "en" to R.string.browser_language_name_english,
        "ja" to R.string.browser_translate_lang_ja,
        "ko" to R.string.browser_translate_lang_ko,
        "zh-CN" to R.string.browser_translate_lang_zh_cn,
        "ar" to R.string.browser_translate_lang_ar,
        "es" to R.string.browser_translate_lang_es,
        "fr" to R.string.browser_translate_lang_fr,
        "de" to R.string.browser_translate_lang_de,
    )

/**
 * Returns the display resource of a stored picker option value, or null when unknown.
 * @param value the stored option value.
 * @return the string resource id, or null.
 */
internal fun sheetOptionLabelRes(value: String): Int? = SHEET_OPTION_LABEL_RESOURCES[value]

/** Returns the localized picker option label, falling back to the stored value. */
@Composable
internal fun sheetOptionLabelText(value: String): String {
    val resource = sheetOptionLabelRes(value = value)
    return if (resource != null) {
        stringResource(resource)
    } else {
        value
    }
}

/** Returns the localized label of a translate language code, falling back to the code. */
@Composable
internal fun translateLanguageLabelText(code: String): String {
    val resource = TRANSLATE_LANGUAGE_LABEL_RESOURCES[code]
    return if (resource != null) {
        stringResource(resource)
    } else {
        code
    }
}
