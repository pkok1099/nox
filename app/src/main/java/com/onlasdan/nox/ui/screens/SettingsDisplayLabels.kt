package com.onlasdan.nox.ui.screens

import androidx.annotation.StringRes
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.HomepageMode
import com.onlasdan.nox.data.model.ReaderTheme
import com.onlasdan.nox.data.model.UrlFieldContent
import com.onlasdan.nox.i18n.AppLanguage

/**
 * Resource mappings for stored enum and option values shown in the settings UI.
 *
 * The stored values are never rewritten; each mapping only provides the display label for the
 * active locale and returns `null` so callers can fall back to the raw value when unknown.
 */
internal object SettingsDisplayLabels {
    /**
     * Returns the display label of a stored language value.
     * @param value the stored language value or tag.
     * @return the string resource of the display label.
     */
    @StringRes
    internal fun language(value: String): Int =
        if (AppLanguage.tagFor(value = value) == "en") {
            R.string.prefs_language_english
        } else {
            R.string.prefs_language_indonesian
        }

    /**
     * Returns the display label of a stored homepage mode.
     * @param mode the stored homepage mode.
     * @return the string resource of the display label.
     */
    @StringRes
    internal fun homepageMode(mode: HomepageMode): Int =
        when (mode) {
            HomepageMode.DEFAULT -> R.string.prefs_homepage_default
            HomepageMode.BLANK -> R.string.prefs_homepage_blank
            HomepageMode.BOOKMARKS -> R.string.bookmarks_bookmark
            HomepageMode.WEBPAGE -> R.string.prefs_homepage_webpage
        }

    /**
     * Returns the display label of a stored URL field content mode.
     * @param content the stored URL field content.
     * @return the string resource of the display label.
     */
    @StringRes
    internal fun urlFieldContent(content: UrlFieldContent): Int =
        when (content) {
            UrlFieldContent.DOMAIN -> R.string.prefs_value_domain
            UrlFieldContent.FULL_URL -> R.string.prefs_value_full_url
        }

    /**
     * Returns the display label of a stored reader theme.
     * @param theme the stored reader theme.
     * @return the string resource of the display label.
     */
    @StringRes
    internal fun readerTheme(theme: ReaderTheme): Int =
        when (theme) {
            ReaderTheme.TERANG -> R.string.prefs_value_light
            ReaderTheme.GELAP -> R.string.prefs_value_dark
            ReaderTheme.SEPIA -> R.string.prefs_value_sepia
            ReaderTheme.ARANG -> R.string.prefs_value_arang
            ReaderTheme.KERTAS -> R.string.prefs_value_kertas
        }

    /**
     * Returns the display label of a stored orientation value.
     * @param value the stored orientation value.
     * @return the string resource of the display label, or `null` when unknown.
     */
    @StringRes
    internal fun orientation(value: String): Int? =
        when (value) {
            "System" -> R.string.prefs_value_system
            "Portrait" -> R.string.prefs_value_portrait
            "Landscape" -> R.string.prefs_value_landscape
            else -> null
        }

    /**
     * Returns the display label of a stored font family value.
     * @param value the stored font family value.
     * @return the string resource of the display label, or `null` when unknown.
     */
    @StringRes
    internal fun fontFamily(value: String): Int? =
        when (value) {
            "Plus Jakarta Sans" -> R.string.prefs_value_plus_jakarta_sans
            "JetBrains Mono" -> R.string.prefs_value_jetbrains_mono
            "System Default" -> R.string.prefs_value_system_default
            else -> null
        }

    /**
     * Returns the display label of a stored browser display option.
     *
     * Covers tab display form, right sidebar content and address bar button values.
     * @param value the stored option value.
     * @return the string resource of the display label, or `null` when unknown.
     */
    @StringRes
    internal fun browserOption(value: String): Int? =
        when (value) {
            "List" -> R.string.prefs_value_list
            "Grid" -> R.string.prefs_value_grid
            "Tab Switcher" -> R.string.prefs_value_tab_switcher
            "History" -> R.string.history_title
            "Tab" -> R.string.tabs_title
            else -> null
        }

    /**
     * Returns the display label of a stored download location value.
     * @param value the stored download location or default location label.
     * @return the string resource of the display label, or `null` when it is a custom folder name.
     */
    @StringRes
    internal fun downloadLocation(value: String): Int? =
        if (value == "Default location" || value == "Lokasi default") {
            R.string.download_location_default
        } else {
            null
        }

    /**
     * Returns the display label of a stored external video player value.
     * @param value the stored external video player value.
     * @return the string resource of the display label, or `null` when unknown.
     */
    @StringRes
    internal fun externalVideoPlayer(value: String): Int? =
        when (value) {
            "Berbagi sistem" -> R.string.prefs_value_video_share_system
            "Pemutar Video" -> R.string.prefs_value_video_player
            "1DM" -> R.string.prefs_value_1dm
            "Perambaan 1DM" -> R.string.prefs_value_1dm_browser
            "VLC" -> R.string.prefs_value_vlc
            else -> null
        }
}
