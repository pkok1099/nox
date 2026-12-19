package com.onlasdan.nox.ui.screens

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.i18n.AppLanguage

/** Resource ids for the stored menu keys. The stored keys themselves never change. */
private val MENU_LABEL_RESOURCES: Map<String, Int> =
    mapOf(
        "Night mode" to R.string.browser_menu_night_mode,
        "Bookmarks" to R.string.bookmarks_bookmark,
        "History" to R.string.history_title,
        "Downloads" to R.string.downloads_title,
        "Incognito mode" to R.string.tabs_incognito_toggle_title,
        "Share" to R.string.browser_menu_share,
        "Add bookmark" to R.string.browser_menu_add_bookmark,
        "Desktop site" to R.string.browser_menu_desktop_site,
        "Tools" to R.string.tools_title,
        "Settings" to R.string.action_settings,
        "Find in page" to R.string.find_in_page_hint,
        "Translate" to R.string.browser_menu_translate,
        "View source" to R.string.browser_menu_view_source,
        "Show images" to R.string.browser_menu_show_images,
        "Resource sniffer" to R.string.browser_menu_resource_sniffer,
        "User-agent" to R.string.browser_menu_user_agent,
        "Network log" to R.string.browser_menu_network_log,
        "Site configuration" to R.string.site_config_title,
        "Scripts" to R.string.browser_menu_scripts,
        "Read aloud" to R.string.browser_menu_read_aloud,
        "Reload" to R.string.action_reload,
        "Reader mode" to R.string.reader_mode_title,
        "Save" to R.string.action_save,
        "Saved pages" to R.string.browser_menu_saved_pages,
        "Text size" to R.string.settings_text_size,
        "Print/PDF" to R.string.browser_menu_print_pdf,
        "Add to home screen" to R.string.browser_menu_add_to_home_screen,
        "Customize menu" to R.string.customize_menu_title,
        "Open with" to R.string.browser_menu_open_with,
        "Add favorite" to R.string.browser_menu_add_favorite,
        "Report abuse" to R.string.browser_menu_report_abuse,
        "Full-screen" to R.string.browser_menu_full_screen,
        "Mark as ad" to R.string.browser_menu_mark_as_ad,
        "Ad blocking" to R.string.browser_menu_ad_blocking,
        "Orientation" to R.string.browser_menu_orientation,
        "Clear data" to R.string.clear_data_title,
        "Game mode" to R.string.browser_menu_game_mode,
    )

/** Resource ids of the shortened grid labels; the stored menu keys still stay unchanged. */
private val MENU_SHORT_LABEL_RESOURCES: Map<String, Int> =
    mapOf(
        "Add to home screen" to R.string.browser_menu_add_to_home_short,
        "Site configuration" to R.string.browser_menu_site_config_short,
    )

/**
 * Returns the display string resource of a stored menu key, or null for an unknown key.
 * @param key the stored menu key.
 * @return the string resource id, or null when the key has no mapping.
 */
internal fun menuLabelRes(key: String): Int? = MENU_LABEL_RESOURCES[key]

/**
 * Returns the shortened grid label resource of a stored menu key, or null when it has none.
 * @param key the stored menu key.
 * @return the shortened string resource id, or null.
 */
internal fun menuShortLabelRes(key: String): Int? = MENU_SHORT_LABEL_RESOURCES[key]

/** Returns the localized display label of a stored menu key, falling back to the raw key. */
@Composable
internal fun menuLabelText(key: String): String {
    val resource = menuLabelRes(key = key)
    return if (resource != null) {
        stringResource(resource)
    } else {
        key
    }
}

/** Returns the localized short grid label of a stored menu key, falling back to its full label. */
@Composable
internal fun menuShortLabelText(key: String): String {
    val resource = menuShortLabelRes(key = key) ?: menuLabelRes(key = key)
    return if (resource != null) {
        stringResource(resource)
    } else {
        key
    }
}

/** Returns the localized display labels of every known customize menu key. */
@Composable
internal fun menuDisplayLabels(): Map<String, String> =
    NoxDefaults.allCustomizeMenuItems.associateWith { key -> menuLabelText(key = key) }

/**
 * Resolves a stored menu key for non-Compose callers such as menu action toasts.
 * @param base the context used to read the resource.
 * @param language the stored language value.
 * @param key the stored menu key.
 * @return the localized label, or the raw key when it has no mapping.
 */
internal fun localizedMenuLabel(
    base: Context,
    language: String?,
    key: String,
): String {
    val resource = menuLabelRes(key = key) ?: return key
    return AppLanguage.localizedString(base = base, value = language, id = resource)
}
