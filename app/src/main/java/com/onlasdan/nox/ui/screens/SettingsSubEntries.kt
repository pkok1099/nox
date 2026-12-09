@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Cached
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.testTag

/**
 * Theme sub-page entries of the preferences section.
 */
private fun themeSubEntries(actions: PreferenceActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "sub_theme_dark_mode",
            icon = Icons.Outlined.Palette,
            title = "Dark mode",
            keywords = "night mode tema gelap malam",
            testTag = "setting_sub_theme_dark_mode",
            onClick = actions.onOpenTheme,
        ),
        SettingEntry(
            id = "sub_theme_dynamic_color",
            icon = Icons.Outlined.AutoAwesome,
            title = "Dynamic color",
            keywords = "material you warna dinamis tema",
            testTag = "setting_sub_theme_dynamic_color",
            onClick = actions.onOpenTheme,
        ),
        SettingEntry(
            id = "sub_theme_blur",
            icon = Icons.Outlined.Image,
            title = "Blur effect",
            keywords = "efek blur backdrop kaca",
            testTag = "setting_sub_theme_blur",
            onClick = actions.onOpenTheme,
        ),
    ).map { it.copy(section = "Preferences") }

/**
 * DNS sub-page entries of the downloads section.
 */
private fun dnsSubEntries(actions: SystemActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "sub_dns_provider",
            icon = Icons.Outlined.Dns,
            title = "DNS provider",
            keywords = "penyedia dns doh cloudflare google quad9",
            testTag = "setting_sub_dns_provider",
            onClick = actions.onOpenDns,
        ),
        SettingEntry(
            id = "sub_dns_test",
            icon = Icons.Outlined.Search,
            title = "Test DNS",
            keywords = "uji resolusi dns test",
            testTag = "setting_sub_dns_test",
            onClick = actions.onOpenDns,
        ),
    ).map { it.copy(section = "Downloads & system") }

/**
 * Proxy sub-page entries of the downloads section.
 */
private fun proxySubEntries(actions: SystemActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "sub_proxy_enable",
            icon = Icons.Outlined.Public,
            title = "Enable in-app proxy",
            keywords = "aktifkan proxy in-app",
            testTag = "setting_sub_proxy_enable",
            onClick = actions.onOpenProxy,
        ),
        SettingEntry(
            id = "sub_proxy_host",
            icon = Icons.Outlined.Public,
            title = "Proxy host",
            keywords = "host proxy alamat",
            testTag = "setting_sub_proxy_host",
            onClick = actions.onOpenProxy,
        ),
        SettingEntry(
            id = "sub_proxy_port",
            icon = Icons.Outlined.Public,
            title = "Proxy port",
            keywords = "port proxy",
            testTag = "setting_sub_proxy_port",
            onClick = actions.onOpenProxy,
        ),
    ).map { it.copy(section = "Downloads & system") }

/**
 * Font sub-page entries of the downloads section.
 */
private fun fontSubEntries(actions: SystemMoreActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "sub_font_family",
            icon = Icons.Outlined.TextFields,
            title = "Font family",
            keywords = "jenis huruf typeface",
            testTag = "setting_sub_font_family",
            onClick = actions.onOpenFont,
        ),
        SettingEntry(
            id = "sub_font_ui_scale",
            icon = Icons.Outlined.TextFields,
            title = "UI font scale",
            keywords = "ukuran font antarmuka ui scale",
            testTag = "setting_sub_font_ui_scale",
            onClick = actions.onOpenFont,
        ),
        SettingEntry(
            id = "sub_font_web_text",
            icon = Icons.Outlined.TextFields,
            title = "Webpage text size",
            keywords = "ukuran teks halaman web",
            testTag = "setting_sub_font_web_text",
            onClick = actions.onOpenFont,
        ),
    ).map { it.copy(section = "Downloads & system") }

/**
 * Advanced sub-page entries of the downloads section.
 */
private fun advancedSubEntries(actions: SystemMoreActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "sub_advanced_save_data",
            icon = Icons.Outlined.Cached,
            title = "Save data",
            keywords = "hemat data saver",
            testTag = "setting_sub_advanced_save_data",
            onClick = actions.onOpenAdvanced,
        ),
        SettingEntry(
            id = "sub_advanced_web_debug",
            icon = Icons.Outlined.Build,
            title = "Enable webpage debugging",
            keywords = "debug webview developer",
            testTag = "setting_sub_advanced_web_debug",
            onClick = actions.onOpenAdvanced,
        ),
        SettingEntry(
            id = "sub_advanced_pred_back",
            icon = Icons.Outlined.History,
            title = "Disable predictive back gesture",
            keywords = "gestur kembali prediktif back",
            testTag = "setting_sub_advanced_pred_back",
            onClick = actions.onOpenAdvanced,
        ),
        SettingEntry(
            id = "sub_advanced_custom_tabs",
            icon = Icons.Outlined.Devices,
            title = "Disable Custom Tabs",
            keywords = "custom tabs",
            testTag = "setting_sub_advanced_custom_tabs",
            onClick = actions.onOpenAdvanced,
        ),
        SettingEntry(
            id = "sub_advanced_safe_browsing",
            icon = Icons.Outlined.Shield,
            title = "Disable safe browsing",
            keywords = "safe browsing keamanan",
            testTag = "setting_sub_advanced_safe_browsing",
            onClick = actions.onOpenAdvanced,
        ),
        SettingEntry(
            id = "sub_advanced_ssl",
            icon = Icons.Outlined.Verified,
            title = "Ignore SSL certificate warnings",
            keywords = "ssl sertifikat peringatan",
            testTag = "setting_sub_advanced_ssl",
            onClick = actions.onOpenAdvanced,
        ),
    ).map { it.copy(section = "Downloads & system") }

/**
 * Privacy sub-page entries of the storage section.
 */
private fun privacySubEntries(actions: StorageActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "sub_privacy_dnt",
            icon = Icons.Outlined.Block,
            title = "Do not track",
            keywords = "dnt pelacakan tracking",
            testTag = "setting_sub_privacy_dnt",
            onClick = actions.onOpenPrivacy,
        ),
        SettingEntry(
            id = "sub_privacy_webrtc",
            icon = Icons.Outlined.Block,
            title = "Disable WebRTC",
            keywords = "webrtc ip leak kebocoran",
            testTag = "setting_sub_privacy_webrtc",
            onClick = actions.onOpenPrivacy,
        ),
        SettingEntry(
            id = "sub_privacy_gpc",
            icon = Icons.Outlined.Shield,
            title = "Do not sell or share data",
            keywords = "gpc privasi jual data sec-gpc",
            testTag = "setting_sub_privacy_gpc",
            onClick = actions.onOpenPrivacy,
        ),
    ).map { it.copy(section = "Storage & privacy") }

/**
 * Clear data sub-page entries of the storage section.
 */
private fun clearDataSubEntries(actions: StorageActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "sub_clear_cookies",
            icon = Icons.Outlined.DeleteOutline,
            title = "Clear cookies",
            keywords = "hapus cookies kuki",
            testTag = "setting_sub_clear_cookies",
            onClick = actions.onOpenClearData,
        ),
        SettingEntry(
            id = "sub_clear_history",
            icon = Icons.Outlined.History,
            title = "Clear history",
            keywords = "hapus riwayat history",
            testTag = "setting_sub_clear_history",
            onClick = actions.onOpenClearData,
        ),
        SettingEntry(
            id = "sub_clear_form",
            icon = Icons.Outlined.DeleteSweep,
            title = "Clear form data",
            keywords = "hapus data formulir form",
            testTag = "setting_sub_clear_form",
            onClick = actions.onOpenClearData,
        ),
        SettingEntry(
            id = "sub_clear_web_storage",
            icon = Icons.Outlined.Folder,
            title = "Clear web storage",
            keywords = "hapus penyimpanan web storage",
            testTag = "setting_sub_clear_web_storage",
            onClick = actions.onOpenClearData,
        ),
        SettingEntry(
            id = "sub_clear_closed_tabs",
            icon = Icons.Outlined.Layers,
            title = "Clear closed tabs",
            keywords = "hapus tab tertutup closed",
            testTag = "setting_sub_clear_closed_tabs",
            onClick = actions.onOpenClearData,
        ),
    ).map { it.copy(section = "Storage & privacy") }

/**
 * Password manager sub-page entries of the storage section.
 */
private fun passwordSubEntries(actions: StorageActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "sub_password_offer",
            icon = Icons.Outlined.Lock,
            title = "Offer to save passwords",
            keywords = "tawarkan simpan sandi password",
            testTag = "setting_sub_password_offer",
            onClick = actions.onOpenPasswordManager,
        ),
        SettingEntry(
            id = "sub_password_never",
            icon = Icons.Outlined.Block,
            title = "Never save domains",
            keywords = "jangan simpan domain password",
            testTag = "setting_sub_password_never",
            onClick = actions.onOpenPasswordManager,
        ),
    ).map { it.copy(section = "Storage & privacy") }

/**
 * WebDAV sync sub-page entries of the storage section.
 */
@Composable
private fun webDavSubEntries(): List<SettingEntry> {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    return listOf(
        SettingEntry(
            id = "sub_webdav_server",
            icon = Icons.Outlined.Folder,
            title = "WebDAV server",
            keywords = "webdav server sinkronisasi sync",
            testTag = "setting_sub_webdav_server",
            onClick = ext.actions.onOpenWebDavSync,
        ),
        SettingEntry(
            id = "sub_webdav_upload",
            icon = Icons.Outlined.Cached,
            title = "Upload sync",
            keywords = "unggah sinkronisasi webdav backup",
            testTag = "setting_sub_webdav_upload",
            onClick = ext.actions.onOpenWebDavSync,
        ),
        SettingEntry(
            id = "sub_webdav_download",
            icon = Icons.Outlined.Download,
            title = "Download sync",
            keywords = "unduh sinkronisasi webdav backup",
            testTag = "setting_sub_webdav_download",
            onClick = ext.actions.onOpenWebDavSync,
        ),
    ).map { it.copy(section = "Storage & privacy") }
}

/**
 * Ad blocking sub-page entries of the storage section.
 */
@Composable
private fun adBlockSubEntries(): List<SettingEntry> {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    return listOf(
        SettingEntry(
            id = "sub_adblock_filters",
            icon = Icons.Outlined.Block,
            title = "Ad blocking filters",
            keywords = "filter adblock langganan subscription",
            testTag = "setting_sub_adblock_filters",
            onClick = ext.actions.onOpenAdBlocking,
        ),
        SettingEntry(
            id = "sub_adblock_subscriptions",
            icon = Icons.Outlined.Cached,
            title = "Filter subscriptions",
            keywords = "langganan filter adblock",
            testTag = "setting_sub_adblock_subscriptions",
            onClick = ext.actions.onOpenAdBlocking,
        ),
    ).map { it.copy(section = "Storage & privacy") }
}

/**
 * Scripts sub-page entries of the storage section.
 */
@Composable
private fun scriptsSubEntries(): List<SettingEntry> {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    return listOf(
        SettingEntry(
            id = "sub_scripts_userscript",
            icon = Icons.Outlined.Build,
            title = "Userscripts",
            keywords = "userscript javascript custom js",
            testTag = "setting_sub_scripts_userscript",
            onClick = ext.actions.onOpenScripts,
        ),
    ).map { it.copy(section = "Storage & privacy") }
}

/**
 * Reader mode sub-page entries of the browser section.
 */
private fun readerSubEntries(actions: BrowserActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "sub_reader_confirm",
            icon = Icons.Outlined.Book,
            title = "Require confirmation to show reader",
            keywords = "konfirmasi mode baca reader",
            testTag = "setting_sub_reader_confirm",
            onClick = actions.onOpenReaderMode,
        ),
        SettingEntry(
            id = "sub_reader_theme",
            icon = Icons.Outlined.Palette,
            title = "Reader theme",
            keywords = "tema mode baca",
            testTag = "setting_sub_reader_theme",
            onClick = actions.onOpenReaderMode,
        ),
        SettingEntry(
            id = "sub_reader_text_size",
            icon = Icons.Outlined.TextFields,
            title = "Reader text size",
            keywords = "ukuran teks mode baca",
            testTag = "setting_sub_reader_text_size",
            onClick = actions.onOpenReaderMode,
        ),
    ).map { it.copy(section = SETTINGS_SECTION_BROWSER_INTERFACE) }

/**
 * Site config sub-page entries of the browser section.
 */
private fun siteConfigSubEntries(actions: BrowserActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "sub_site_javascript",
            icon = Icons.Outlined.Tune,
            title = "JavaScript",
            keywords = "javascript js per situs site",
            testTag = "setting_sub_site_javascript",
            onClick = actions.onOpenSiteConfig,
        ),
        SettingEntry(
            id = "sub_site_images",
            icon = Icons.Outlined.Image,
            title = "Images",
            keywords = "gambar per situs site",
            testTag = "setting_sub_site_images",
            onClick = actions.onOpenSiteConfig,
        ),
        SettingEntry(
            id = "sub_site_desktop",
            icon = Icons.Outlined.Devices,
            title = "Desktop site",
            keywords = "situs desktop per situs site",
            testTag = "setting_sub_site_desktop",
            onClick = actions.onOpenSiteConfig,
        ),
    ).map { it.copy(section = SETTINGS_SECTION_BROWSER_INTERFACE) }

/**
 * Toolbars sub-page entries of the browser section.
 */
private fun toolbarsSubEntries(actions: InterfaceActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "sub_toolbars_ui_mode",
            icon = Icons.Outlined.ViewAgenda,
            title = "Toolbar UI mode",
            keywords = "mode ui toolbar",
            testTag = "setting_sub_toolbars_ui_mode",
            onClick = actions.onOpenToolbars,
        ),
        SettingEntry(
            id = "sub_toolbars_autohide",
            icon = Icons.Outlined.Layers,
            title = "Auto-hide toolbars",
            keywords = "sembunyikan toolbar otomatis scroll",
            testTag = "setting_sub_toolbars_autohide",
            onClick = actions.onOpenToolbars,
        ),
        SettingEntry(
            id = "sub_toolbars_tabbar",
            icon = Icons.Outlined.ViewAgenda,
            title = "Enable tab bar",
            keywords = "bilah tab",
            testTag = "setting_sub_toolbars_tabbar",
            onClick = actions.onOpenToolbars,
        ),
        SettingEntry(
            id = "sub_toolbars_url_content",
            icon = Icons.Outlined.Home,
            title = "URL field content",
            keywords = "isi kolom url address bar",
            testTag = "setting_sub_toolbars_url_content",
            onClick = actions.onOpenToolbars,
        ),
        SettingEntry(
            id = "sub_toolbars_color",
            icon = Icons.Outlined.Palette,
            title = "Color mode",
            keywords = "warna toolbar mode",
            testTag = "setting_sub_toolbars_color",
            onClick = actions.onOpenToolbars,
        ),
    ).map { it.copy(section = SETTINGS_SECTION_BROWSER_INTERFACE) }

/**
 * Customization sub-page entries of the browser section.
 */
private fun customizationSubEntries(actions: InterfaceActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "sub_custom_logo",
            icon = Icons.Outlined.Image,
            title = "Logo",
            keywords = "logo kustomisasi customization",
            testTag = "setting_sub_custom_logo",
            onClick = actions.onOpenCustomization,
        ),
        SettingEntry(
            id = "sub_custom_searchbar",
            icon = Icons.Outlined.Search,
            title = "Search bar",
            keywords = "bilah pencarian search bar kustomisasi",
            testTag = "setting_sub_custom_searchbar",
            onClick = actions.onOpenCustomization,
        ),
        SettingEntry(
            id = "sub_custom_background",
            icon = Icons.Outlined.Image,
            title = "Background",
            keywords = "latar belakang background wallpaper kustomisasi",
            testTag = "setting_sub_custom_background",
            onClick = actions.onOpenCustomization,
        ),
        SettingEntry(
            id = "sub_custom_favorites",
            icon = Icons.Outlined.Book,
            title = "Favorites",
            keywords = "favorit favorites kustomisasi",
            testTag = "setting_sub_custom_favorites",
            onClick = actions.onOpenCustomization,
        ),
        SettingEntry(
            id = "sub_custom_gallery",
            icon = Icons.Outlined.Image,
            title = "Background from gallery",
            keywords = "latar galeri gallery background",
            testTag = "setting_sub_custom_gallery",
            onClick = actions.onOpenCustomization,
        ),
    ).map { it.copy(section = SETTINGS_SECTION_BROWSER_INTERFACE) }

/**
 * Search-only entries for items inside sub-settings. They join the search pool
 * in [SettingsPanelBody] but never appear in the browsed settings list.
 */
@Composable
internal fun subSettingEntries(actions: SettingsPanelActions): List<SettingEntry> =
    themeSubEntries(actions = actions.preference) +
        dnsSubEntries(actions = actions.system) +
        proxySubEntries(actions = actions.system) +
        fontSubEntries(actions = actions.systemMore) +
        advancedSubEntries(actions = actions.systemMore) +
        privacySubEntries(actions = actions.storage) +
        clearDataSubEntries(actions = actions.storage) +
        passwordSubEntries(actions = actions.storage) +
        webDavSubEntries() +
        adBlockSubEntries() +
        scriptsSubEntries() +
        readerSubEntries(actions = actions.browser) +
        siteConfigSubEntries(actions = actions.browser) +
        toolbarsSubEntries(actions = actions.interfaceActions) +
        customizationSubEntries(actions = actions.interfaceActions)
