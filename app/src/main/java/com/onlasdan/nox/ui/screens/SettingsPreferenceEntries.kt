@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Cached
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxSettings

/**
 * Theme and follow-system entries of the preferences section.
 */
@Composable
private fun preferenceThemeDisplayEntries(settings: NoxSettings, actions: PreferenceActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "theme",
            icon = Icons.Outlined.Palette,
            title = stringResource(R.string.prefs_title_theme),
            value = stringResource(SettingsOptionLabels.themeMode(settings.nightMode)),
            keywords = "dark mode dynamic color blur tema gelap malam",
            testTag = "setting_theme",
            onClick = actions.onOpenTheme,
        ),
        SettingEntry(
            id = "follow_system_dark",
            icon = Icons.Outlined.AutoAwesome,
            title = stringResource(R.string.prefs_title_follow_system_theme),
            keywords = "automatic dark mode tema sistem",
            testTag = "setting_follow_system_dark_toggle",
            toggleChecked = settings.followSystemDarkMode,
            onToggle = actions.onToggleFollowSystemDark,
        ),
    )

/**
 * Image and search suggestion entries of the preferences section.
 */
@Composable
private fun preferenceThemeToggleEntries(settings: NoxSettings, actions: PreferenceActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "show_images",
            icon = Icons.Outlined.Image,
            title = stringResource(R.string.prefs_title_show_images),
            keywords = "data saver hemat kuota gambar",
            testTag = "setting_show_images_toggle",
            toggleChecked = settings.showImages,
            onToggle = actions.onToggleShowImages,
        ),
        SettingEntry(
            id = "search_suggestions",
            icon = Icons.Outlined.Search,
            title = stringResource(R.string.prefs_title_search_suggestions),
            keywords = "history open tabs saran pencarian",
            testTag = "setting_search_suggestions_toggle",
            toggleChecked = settings.searchSuggestionsEnabled,
            onToggle = actions.onToggleSearchSuggestions,
        ),
    )

/**
 * Theme and toggle entries of the preferences section.
 */
@Composable
internal fun preferenceThemeEntries(settings: NoxSettings, actions: PreferenceActions): List<SettingEntry> =
    (
        preferenceThemeDisplayEntries(settings = settings, actions = actions) +
            preferenceThemeToggleEntries(settings = settings, actions = actions)
    ).map { it.copy(section = stringResource(R.string.prefs_section_preferences)) }

/**
 * Navigation and media entries of the preferences section.
 */
@Composable
private fun preferenceNavigationEntries(settings: NoxSettings): List<SettingEntry> {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    return listOf(
        SettingEntry(
            id = "back_without_reload",
            icon = Icons.Outlined.Cached,
            title = stringResource(R.string.prefs_title_go_back_forward),
            keywords = "cache history arrow kembali maju reload",
            testTag = "setting_back_without_reload_toggle",
            toggleChecked = settings.siteConfig.goBackWithoutReloading,
            onToggle = ext.actions.onToggleGoBackWithoutReloading,
        ),
        SettingEntry(
            id = "media_popup_button",
            icon = Icons.Outlined.Layers,
            title = stringResource(R.string.setting_media_popup_button_title),
            keywords = "sniffer floating badge media video audio popup",
            testTag = "setting_media_popup_button_toggle",
            toggleChecked = settings.advanced.showSnifferButton,
            onToggle = ext.actions.onToggleShowSnifferButton,
        ),
    )
}

/**
 * Tab and exit entries of the preferences section.
 */
@Composable
private fun preferenceTabEntries(
    settings: NoxSettings,
    preference: PreferenceActions,
    storage: StorageActions,
): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "undo_close_tab",
            icon = Icons.Outlined.History,
            title = stringResource(R.string.prefs_title_undo_close_tab),
            keywords = "reopen tab batal tutup",
            testTag = "setting_undo_close_tab_toggle",
            toggleChecked = settings.showUndoCloseTabToast,
            onToggle = preference.onToggleUndoCloseTab,
        ),
        SettingEntry(
            id = "clear_on_exit",
            icon = Icons.Outlined.DeleteSweep,
            title = stringResource(R.string.prefs_title_clear_on_exit),
            subtitle = stringResource(R.string.prefs_clear_on_exit_subtitle),
            keywords = "hapus data saat keluar background latar belakang",
            testTag = "setting_clear_on_exit_toggle",
            toggleChecked = settings.clearDataOnExitEnabled,
            onToggle = storage.onToggleClearOnExit,
        ),
    )

/**
 * Data entries of the preferences section.
 */
@Composable
internal fun preferenceDataEntries(
    settings: NoxSettings,
    preference: PreferenceActions,
    storage: StorageActions,
): List<SettingEntry> =
    (
        preferenceNavigationEntries(settings = settings) +
            preferenceTabEntries(settings = settings, preference = preference, storage = storage)
    ).map { it.copy(section = stringResource(R.string.prefs_section_preferences)) }

/**
 * Displayed value of the sync and backup entry: configured or nothing.
 */
@Composable
internal fun syncBackupValue(settings: NoxSettings): String? =
    if (settings.webDavSync.serverUrl.isNotBlank()) {
        stringResource(R.string.prefs_value_configured)
    } else {
        null
    }
