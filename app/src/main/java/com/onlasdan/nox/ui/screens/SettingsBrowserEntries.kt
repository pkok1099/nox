@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.testTag
import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.data.model.NoxSettings

/**
 * Search engine and homepage entries of the browser section.
 */
private fun browserSearchEngineEntries(settings: NoxSettings, actions: BrowserActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "search_engine",
            icon = Icons.Outlined.Search,
            title = "Search settings",
            value = settings.searchEngineName,
            keywords = "mesin pencari duckduckgo",
            testTag = "setting_search_engine",
            onClick = actions.onOpenSearchEngine,
        ),
        SettingEntry(
            id = "homepage",
            icon = Icons.Outlined.Home,
            title = "Homepage",
            value = settings.homepageMode.label,
            keywords = "beranda halaman utama",
            testTag = "setting_homepage",
            onClick = actions.onOpenHomepage,
        ),
    )

/**
 * User-agent and site configuration entries of the browser section.
 */
private fun browserNavigationEntries(settings: NoxSettings, actions: BrowserActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "user_agent",
            icon = Icons.Outlined.Devices,
            title = "User-agent",
            value = settings.userAgentName,
            testTag = "setting_user_agent",
            onClick = actions.onOpenUserAgent,
        ),
        SettingEntry(
            id = "site_config",
            icon = Icons.Outlined.Tune,
            title = "Site configuration",
            keywords = "per-site javascript cookies zoom",
            testTag = "setting_site_config",
            onClick = actions.onOpenSiteConfig,
        ),
    )

/**
 * Reader mode entry of the browser section.
 */
private fun browserReaderEntry(settings: NoxSettings, actions: BrowserActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "reader_mode",
            icon = Icons.Outlined.Book,
            title = "Reader mode",
            value = settings.readerTheme.displayName,
            keywords = "mode baca artikel",
            testTag = "setting_reader_mode",
            onClick = actions.onOpenReaderMode,
        ),
    )

/**
 * Search and navigation entries of the browser section.
 */
internal fun browserSearchEntries(settings: NoxSettings, actions: BrowserActions): List<SettingEntry> =
    (
        browserSearchEngineEntries(settings = settings, actions = actions) +
            browserNavigationEntries(settings = settings, actions = actions) +
            browserReaderEntry(settings = settings, actions = actions)
    ).map { it.copy(section = SETTINGS_SECTION_BROWSER_INTERFACE) }

/**
 * Toolbar and sidebar entries of the browser section.
 */
@Composable
private fun browserToolbarEntries(settings: NoxSettings, interfaceActions: InterfaceActions): List<SettingEntry> {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    return listOf(
        SettingEntry(
            id = "toolbars",
            icon = Icons.Outlined.ViewAgenda,
            title = "Toolbars",
            keywords = "navbar dock bilah alamat",
            testTag = "setting_toolbars",
            onClick = interfaceActions.onOpenToolbars,
        ),
        SettingEntry(
            id = "right_sidebar",
            icon = Icons.Outlined.Layers,
            title = "Right sidebar",
            value = settings.rightSidebarContent,
            keywords = "sidebar kanan tab switcher history riwayat panel",
            testTag = "setting_right_sidebar",
            onClick = ext.actions.onOpenRightSidebarPicker,
        ),
    )
}

/**
 * Address bar and tab display entries of the browser section.
 */
@Composable
private fun browserDisplayEntries(settings: NoxSettings): List<SettingEntry> {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    return listOf(
        SettingEntry(
            id = "address_bar_button",
            icon = Icons.Outlined.Layers,
            title = "Address bar button",
            value = settings.addressBarButton,
            keywords = "address bar url tab history tombol bilah alamat",
            testTag = "setting_address_bar_button",
            onClick = ext.actions.onOpenAddressBarButtonPicker,
        ),
        SettingEntry(
            id = "tab_display_form",
            icon = Icons.Outlined.ViewAgenda,
            title = "Tab display",
            value = settings.tabDisplayForm,
            keywords = "tab list grid thumbnail preview tampilan tab",
            testTag = "setting_tab_display_form",
            onClick = ext.actions.onOpenTabDisplayFormPicker,
        ),
    )
}

/**
 * Customization entry of the browser section.
 */
private fun browserCustomizationEntry(interfaceActions: InterfaceActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "customization",
            icon = Icons.Outlined.Palette,
            title = "Customization",
            keywords = "logo search bar background wallpaper gallery favorites kustomisasi",
            testTag = "setting_customization",
            onClick = interfaceActions.onOpenCustomization,
        ),
    )

/**
 * Customization entries of the browser section.
 */
@Composable
internal fun browserCustomizeEntries(settings: NoxSettings, interfaceActions: InterfaceActions): List<SettingEntry> =
    (
        browserToolbarEntries(settings = settings, interfaceActions = interfaceActions) +
            browserDisplayEntries(settings = settings) +
            browserCustomizationEntry(interfaceActions = interfaceActions)
    ).map { it.copy(section = SETTINGS_SECTION_BROWSER_INTERFACE) }

/**
 * Menu customization entries of the browser section.
 */
internal fun browserMenuEntries(settings: NoxSettings, actions: InterfaceActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "customize_menu",
            icon = Icons.Outlined.Menu,
            title = "Customize menu",
            value = "${settings.activeMenuItems.size}/${NoxDefaults.allCustomizeMenuItems.size}",
            keywords = "atur menu ikon fitur",
            testTag = "setting_customize_menu",
            onClick = actions.onOpenCustomizeMenu,
        ),
        SettingEntry(
            id = "customize_context_menu",
            icon = Icons.Outlined.TouchApp,
            title = "Customize context menu",
            testTag = "setting_customize_context",
            onClick = actions.onOpenCustomizeContext,
        ),
    ).map { it.copy(section = SETTINGS_SECTION_BROWSER_INTERFACE) }
