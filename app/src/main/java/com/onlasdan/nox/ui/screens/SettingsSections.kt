@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.BuildConfig
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxSettings

/**
 * Advanced and language entries of the downloads section.
 */
@Composable
private fun systemAdvancedEntries(settings: NoxSettings, actions: SystemMoreActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "advanced",
            icon = Icons.Outlined.Build,
            title = stringResource(R.string.advanced_title),
            keywords = "lanjutan sniffer developer",
            testTag = "setting_advanced",
            onClick = actions.onOpenAdvanced,
        ),
        SettingEntry(
            id = "language",
            icon = Icons.Outlined.Language,
            title = stringResource(R.string.settings_language_title),
            value =
                stringResource(
                    SettingsDisplayLabels.language(settings.language),
                ),
            keywords = "bahasa language",
            testTag = "setting_language",
            onClick = actions.onOpenLanguage,
        ),
    )

/**
 * Orientation and font entries of the downloads section.
 */
@Composable
private fun systemAppearanceEntries(settings: NoxSettings, actions: SystemMoreActions): List<SettingEntry> {
    val fontLabel = localizedValue(settings.fontChoice, SettingsDisplayLabels.fontFamily(settings.fontChoice))
    return listOf(
        SettingEntry(
            id = "orientation",
            icon = Icons.Outlined.ScreenRotation,
            title = stringResource(R.string.prefs_title_orientation),
            value = localizedValue(settings.orientation, SettingsDisplayLabels.orientation(settings.orientation)),
            keywords = "rotasi layar portrait landscape",
            testTag = "setting_orientation",
            onClick = actions.onOpenOrientation,
        ),
        SettingEntry(
            id = "font",
            icon = Icons.Outlined.TextFields,
            title = stringResource(R.string.prefs_title_font),
            value = stringResource(R.string.prefs_font_entry_value, fontLabel, settings.uiFontScalePercent),
            keywords = "huruf typeface font size ui webpage text size ukuran teks",
            testTag = "setting_font",
            onClick = actions.onOpenFont,
        ),
    )
}

/**
 * General entries of the downloads section.
 */
@Composable
internal fun systemGeneralEntries(settings: NoxSettings, actions: SystemMoreActions): List<SettingEntry> =
    (
        systemAdvancedEntries(settings = settings, actions = actions) +
            systemAppearanceEntries(settings = settings, actions = actions)
    ).map { it.copy(section = stringResource(R.string.prefs_section_downloads_system)) }

/**
 * Entries of the about section.
 */
@Composable
internal fun aboutEntries(actions: SystemMoreActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "about",
            icon = Icons.Outlined.Info,
            title = stringResource(R.string.prefs_section_about),
            keywords = "nox browser tentang",
            testTag = "setting_about",
            onClick = actions.onOpenAbout,
        ),
        SettingEntry(
            id = "app_version",
            icon = Icons.Outlined.Verified,
            title = stringResource(R.string.prefs_title_app_version),
            value = BuildConfig.VERSION_NAME,
            testTag = "setting_app_version",
            onClick = null,
        ),
    ).map { it.copy(section = stringResource(R.string.prefs_section_about)) }

/**
 * Entries of the settings panel filtered by the search query.
 */
@Composable
internal fun rememberFilteredEntries(entries: List<SettingEntry>, query: String): List<SettingEntry> =
    remember(entries, query) {
        if (query.isBlank()) {
            entries
        } else {
            entries.filter {
                it.title.contains(query, ignoreCase = true) ||
                    (it.subtitle?.contains(query, ignoreCase = true) == true) ||
                    it.keywords.contains(query, ignoreCase = true) ||
                    it.section.contains(query, ignoreCase = true)
            }
        }
    }

/**
 * Filtered entries grouped by section, or a single unnamed group while searching.
 */
@Composable
internal fun rememberGroupedSections(filtered: List<SettingEntry>, query: String): Map<String, List<SettingEntry>> =
    remember(filtered, query) {
        if (query.isBlank()) {
            filtered.groupBy { it.section }
        } else {
            mapOf("" to filtered)
        }
    }
