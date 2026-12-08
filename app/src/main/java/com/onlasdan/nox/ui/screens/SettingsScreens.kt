@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Cached
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.BuildConfig
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.DnsProviderMode
import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.ReaderTheme
import com.onlasdan.nox.data.model.SiteConfig
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.components.NoxScreenHeader
import com.onlasdan.nox.ui.components.NoxSearchField
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxStandardMotionTheme
import java.util.Locale
import kotlin.math.roundToInt

private const val TEXT_SIZE_100_PERCENT = 100
private const val TEXT_SIZE_90_PERCENT = 90
private const val TEXT_SIZE_110_PERCENT = 110
private const val TEXT_SIZE_125_PERCENT = 125
private const val MIN_READER_TEXT_SIZE_SP = 12
private const val MAX_READER_TEXT_SIZE_SP = 24
private const val PREVIEW_TITLE_FONT_SIZE_DELTA_SP = 3
private const val PREVIEW_LINE_HEIGHT_FACTOR = 1.6f
private const val PREVIEW_BYLINE_FONT_SIZE_DELTA_SP = 3
private const val CSS_PREVIEW_MAX_CHARS = 48
private const val MIN_UI_FONT_SCALE_PERCENT = 85
private const val MAX_UI_FONT_SCALE_PERCENT = 130
private const val MIN_WEB_TEXT_SIZE_PERCENT = 90
private const val MAX_WEB_TEXT_SIZE_PERCENT = 125

/**
 * Displays the settings screen.
 */
@Composable
public fun SettingsScreen(
    settings: NoxSettings,
    cacheSizeMb: Double,
    onBack: () -> Unit,
    onOpenUserAgent: () -> Unit,
    onClearCache: () -> Unit,
    onOpenClearData: () -> Unit,
    onOpenAdBlock: () -> Unit,
    onOpenSiteConfig: () -> Unit,
    onOpenPasswordManager: () -> Unit,
    onToggleNightMode: () -> Unit,
    onToggleFollowSystemDark: () -> Unit = {},
    onToggleShowImages: () -> Unit,
    onToggleDesktopSiteGlobal: () -> Unit,
    onToggleSearchSuggestions: () -> Unit,
    onOpenReaderMode: () -> Unit,
    onOpenToolbars: () -> Unit,
    onOpenCustomization: () -> Unit,
    onOpenCustomizeMenu: () -> Unit,
    onOpenCustomizeContext: () -> Unit,
    onOpenHomepage: () -> Unit,
    onOpenSearchEngine: () -> Unit,
    onOpenDownloadManager: () -> Unit,
    onOpenDownloadLocation: () -> Unit,
    onOpenVideoPlayer: () -> Unit,
    onToggleUndoCloseTab: () -> Unit,
    onToggleClearOnExit: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenAdvanced: () -> Unit,
    onOpenProxy: () -> Unit,
    onOpenDns: () -> Unit = {},
    onOpenLanguage: () -> Unit,
    onOpenOrientation: () -> Unit,
    onOpenFont: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val colors = LocalNoxColors.current
    BackHandler { onBack() }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(colors.background)
                .navigationBarsPadding(),
    ) {
        NoxScreenHeader(
            title = stringResource(R.string.general_title),
            onBack = onBack,
        )
        SettingsPanelBody(
            settings = settings,
            cacheSizeMb = cacheSizeMb,
            onOpenUserAgent = onOpenUserAgent,
            onClearCache = onClearCache,
            onOpenClearData = onOpenClearData,
            onOpenAdBlock = onOpenAdBlock,
            onOpenSiteConfig = onOpenSiteConfig,
            onOpenPasswordManager = onOpenPasswordManager,
            onToggleNightMode = onToggleNightMode,
            onToggleFollowSystemDark = onToggleFollowSystemDark,
            onToggleShowImages = onToggleShowImages,
            onToggleDesktopSiteGlobal = onToggleDesktopSiteGlobal,
            onToggleSearchSuggestions = onToggleSearchSuggestions,
            onOpenReaderMode = onOpenReaderMode,
            onOpenToolbars = onOpenToolbars,
            onOpenCustomization = onOpenCustomization,
            onOpenCustomizeMenu = onOpenCustomizeMenu,
            onOpenCustomizeContext = onOpenCustomizeContext,
            onOpenHomepage = onOpenHomepage,
            onOpenSearchEngine = onOpenSearchEngine,
            onOpenDownloadManager = onOpenDownloadManager,
            onOpenDownloadLocation = onOpenDownloadLocation,
            onOpenVideoPlayer = onOpenVideoPlayer,
            onToggleUndoCloseTab = onToggleUndoCloseTab,
            onToggleClearOnExit = onToggleClearOnExit,
            onOpenPrivacy = onOpenPrivacy,
            onOpenAdvanced = onOpenAdvanced,
            onOpenProxy = onOpenProxy,
            onOpenDns = onOpenDns,
            onOpenLanguage = onOpenLanguage,
            onOpenOrientation = onOpenOrientation,
            onOpenFont = onOpenFont,
            onOpenTheme = onOpenTheme,
            onOpenAbout = onOpenAbout,
            modifier =
                Modifier
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
        )
    }
}

/**
 * Displays the settings panel content.
 */
@Composable
public fun SettingsPanelContent(
    settings: NoxSettings,
    cacheSizeMb: Double,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onOpenUserAgent: () -> Unit,
    onClearCache: () -> Unit,
    onOpenClearData: () -> Unit,
    onOpenAdBlock: () -> Unit,
    onOpenSiteConfig: () -> Unit,
    onOpenPasswordManager: () -> Unit,
    onToggleNightMode: () -> Unit,
    onToggleFollowSystemDark: () -> Unit = {},
    onToggleShowImages: () -> Unit,
    onToggleDesktopSiteGlobal: () -> Unit,
    onToggleSearchSuggestions: () -> Unit,
    onOpenReaderMode: () -> Unit,
    onOpenToolbars: () -> Unit,
    onOpenCustomization: () -> Unit,
    onOpenCustomizeMenu: () -> Unit,
    onOpenCustomizeContext: () -> Unit,
    onOpenHomepage: () -> Unit,
    onOpenSearchEngine: () -> Unit,
    onOpenDownloadManager: () -> Unit,
    onOpenDownloadLocation: () -> Unit,
    onOpenVideoPlayer: () -> Unit,
    onToggleUndoCloseTab: () -> Unit,
    onToggleClearOnExit: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenAdvanced: () -> Unit,
    onOpenProxy: () -> Unit,
    onOpenDns: () -> Unit = {},
    onOpenLanguage: () -> Unit,
    onOpenOrientation: () -> Unit,
    onOpenFont: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalNoxColors.current
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start =
                            if (showBackButton) {
                                8.dp
                            } else {
                                16.dp
                            },
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 8.dp,
                    ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showBackButton) {
                IconButton(
                    onClick = onBack,
                    modifier =
                        Modifier
                            .size(48.dp)
                            .testTag("settings_pill_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Kembali ke Menu",
                        tint = colors.ink,
                    )
                }
            }
            Text(
                text = stringResource(R.string.action_settings),
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.general_title),
                style = MaterialTheme.typography.labelLarge,
                color = colors.muted,
            )
        }

        SettingsPanelBody(
            settings = settings,
            cacheSizeMb = cacheSizeMb,
            onOpenUserAgent = onOpenUserAgent,
            onClearCache = onClearCache,
            onOpenClearData = onOpenClearData,
            onOpenAdBlock = onOpenAdBlock,
            onOpenSiteConfig = onOpenSiteConfig,
            onOpenPasswordManager = onOpenPasswordManager,
            onToggleNightMode = onToggleNightMode,
            onToggleFollowSystemDark = onToggleFollowSystemDark,
            onToggleShowImages = onToggleShowImages,
            onToggleDesktopSiteGlobal = onToggleDesktopSiteGlobal,
            onToggleSearchSuggestions = onToggleSearchSuggestions,
            onOpenReaderMode = onOpenReaderMode,
            onOpenToolbars = onOpenToolbars,
            onOpenCustomization = onOpenCustomization,
            onOpenCustomizeMenu = onOpenCustomizeMenu,
            onOpenCustomizeContext = onOpenCustomizeContext,
            onOpenHomepage = onOpenHomepage,
            onOpenSearchEngine = onOpenSearchEngine,
            onOpenDownloadManager = onOpenDownloadManager,
            onOpenDownloadLocation = onOpenDownloadLocation,
            onOpenVideoPlayer = onOpenVideoPlayer,
            onToggleUndoCloseTab = onToggleUndoCloseTab,
            onToggleClearOnExit = onToggleClearOnExit,
            onOpenPrivacy = onOpenPrivacy,
            onOpenAdvanced = onOpenAdvanced,
            onOpenProxy = onOpenProxy,
            onOpenDns = onOpenDns,
            onOpenLanguage = onOpenLanguage,
            onOpenOrientation = onOpenOrientation,
            onOpenFont = onOpenFont,
            onOpenTheme = onOpenTheme,
            onOpenAbout = onOpenAbout,
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
        )
    }
}

private data class SettingEntry(
    /**
     * The id of the setting entry.
     */
    val id: String,
    /**
     * The section of the setting entry.
     */
    val section: String,
    /**
     * The icon of the setting entry.
     */
    val icon: ImageVector,
    /**
     * The title of the setting entry.
     */
    val title: String,
    /**
     * The value of the setting entry.
     */
    val value: String? = null,
    /**
     * The subtitle of the setting entry.
     */
    val subtitle: String? = null,
    /**
     * The keywords of the setting entry.
     */
    val keywords: String = "",
    /**
     * The test tag of the setting entry.
     */
    val testTag: String,
    /**
     * The on click of the setting entry.
     */
    val onClick: (() -> Unit)? = null,
    /**
     * The toggle checked of the setting entry.
     */
    val toggleChecked: Boolean? = null,
    /**
     * The on toggle of the setting entry.
     */
    val onToggle: (() -> Unit)? = null,
)

@Composable
private fun SettingsPanelBody(
    settings: NoxSettings,
    cacheSizeMb: Double,
    onOpenUserAgent: () -> Unit,
    onClearCache: () -> Unit,
    onOpenClearData: () -> Unit,
    onOpenAdBlock: () -> Unit,
    onOpenSiteConfig: () -> Unit,
    onOpenPasswordManager: () -> Unit,
    onToggleNightMode: () -> Unit,
    onToggleFollowSystemDark: () -> Unit = {},
    onToggleShowImages: () -> Unit,
    onToggleDesktopSiteGlobal: () -> Unit,
    onToggleSearchSuggestions: () -> Unit,
    onOpenReaderMode: () -> Unit,
    onOpenToolbars: () -> Unit,
    onOpenCustomization: () -> Unit,
    onOpenCustomizeMenu: () -> Unit,
    onOpenCustomizeContext: () -> Unit,
    onOpenHomepage: () -> Unit,
    onOpenSearchEngine: () -> Unit,
    onOpenDownloadManager: () -> Unit,
    onOpenDownloadLocation: () -> Unit,
    onOpenVideoPlayer: () -> Unit,
    onToggleUndoCloseTab: () -> Unit,
    onToggleClearOnExit: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenAdvanced: () -> Unit,
    onOpenProxy: () -> Unit,
    onOpenDns: () -> Unit = {},
    onOpenLanguage: () -> Unit,
    onOpenOrientation: () -> Unit,
    onOpenFont: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalNoxColors.current
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    val focusManager = LocalFocusManager.current
    var query by remember { mutableStateOf("") }

    val entries =
        listOf(
            // Display & Preferences (quick functional toggles)
            SettingEntry(
                id = "theme",
                section = "Preferences",
                icon = Icons.Outlined.Palette,
                title = "Theme",
                value =
                    if (settings.nightMode) {
                        "Dark"
                    } else {
                        "Light"
                    },
                keywords = "dark mode dynamic color blur tema gelap malam",
                testTag = "setting_theme",
                onClick = onOpenTheme,
            ),
            SettingEntry(
                id = "follow_system_dark",
                section = "Preferences",
                icon = Icons.Outlined.AutoAwesome,
                title = "Follow system theme",
                keywords = "automatic dark mode tema sistem",
                testTag = "setting_follow_system_dark_toggle",
                toggleChecked = settings.followSystemDarkMode,
                onToggle = onToggleFollowSystemDark,
            ),
            SettingEntry(
                id = "show_images",
                section = "Preferences",
                icon = Icons.Outlined.Image,
                title = "Show images",
                keywords = "data saver hemat kuota gambar",
                testTag = "setting_show_images_toggle",
                toggleChecked = settings.showImages,
                onToggle = onToggleShowImages,
            ),
            SettingEntry(
                id = "search_suggestions",
                section = "Preferences",
                icon = Icons.Outlined.Search,
                title = "Search suggestions",
                keywords = "history open tabs saran pencarian",
                testTag = "setting_search_suggestions_toggle",
                toggleChecked = settings.searchSuggestionsEnabled,
                onToggle = onToggleSearchSuggestions,
            ),
            SettingEntry(
                id = "back_without_reload",
                section = "Preferences",
                icon = Icons.Outlined.Cached,
                title = "Go back/forward without reloading",
                keywords = "cache history arrow kembali maju reload",
                testTag = "setting_back_without_reload_toggle",
                toggleChecked = settings.siteConfig.goBackWithoutReloading,
                onToggle = ext.actions.onToggleGoBackWithoutReloading,
            ),
            SettingEntry(
                id = "media_popup_button",
                section = "Preferences",
                icon = Icons.Outlined.Layers,
                title = stringResource(R.string.setting_media_popup_button_title),
                keywords = "sniffer floating badge media video audio popup",
                testTag = "setting_media_popup_button_toggle",
                toggleChecked = settings.advanced.showSnifferButton,
                onToggle = ext.actions.onToggleShowSnifferButton,
            ),
            SettingEntry(
                id = "undo_close_tab",
                section = "Preferences",
                icon = Icons.Outlined.History,
                title = "Show toast to undo closing tab",
                keywords = "reopen tab batal tutup",
                testTag = "setting_undo_close_tab_toggle",
                toggleChecked = settings.showUndoCloseTabToast,
                onToggle = onToggleUndoCloseTab,
            ),
            SettingEntry(
                id = "clear_on_exit",
                section = "Preferences",
                icon = Icons.Outlined.DeleteSweep,
                title = "Clear data on exit",
                keywords = "hapus data saat keluar",
                testTag = "setting_clear_on_exit_toggle",
                toggleChecked = settings.clearDataOnExitEnabled,
                onToggle = onToggleClearOnExit,
            ),
            // Storage & privacy
            SettingEntry(
                id = "clear_cache",
                section = "Storage & privacy",
                icon = Icons.Outlined.Cached,
                title = "Clear cache",
                value = String.format(Locale.US, "%.2f MB", cacheSizeMb),
                keywords = "storage bersihkan tembolok",
                testTag = "setting_clear_cache",
                onClick = onClearCache,
            ),
            SettingEntry(
                id = "clear_data",
                section = "Storage & privacy",
                icon = Icons.Outlined.DeleteOutline,
                title = "Clear data",
                keywords = "history cookies form storage hapus",
                testTag = "setting_clear_data",
                onClick = onOpenClearData,
            ),
            SettingEntry(
                id = "privacy",
                section = "Storage & privacy",
                icon = Icons.Outlined.Shield,
                title = "Privacy",
                keywords = "privasi tracking do not track",
                testTag = "setting_privacy",
                onClick = onOpenPrivacy,
            ),
            SettingEntry(
                id = "sync_backup",
                section = "Storage & privacy",
                icon = Icons.Outlined.Cached,
                title = "Sync & backup (WebDAV)",
                value =
                    if (settings.webDavSync.serverUrl.isNotBlank()) {
                        "Configured"
                    } else {
                        null
                    },
                keywords = "webdav export import json cadangkan sinkronisasi",
                testTag = "setting_sync_backup",
                onClick = ext.actions.onOpenWebDavSync,
            ),
            SettingEntry(
                id = "password_manager",
                section = "Storage & privacy",
                icon = Icons.Outlined.Lock,
                title = "Password manager",
                value =
                    ext.state.savedPasswords.size
                        .takeIf { it > 0 }
                        ?.toString(),
                keywords = "sandi kata sandi login vault",
                testTag = "setting_password_manager",
                onClick = onOpenPasswordManager,
            ),
            SettingEntry(
                id = "ad_blocking",
                section = "Storage & privacy",
                icon = Icons.Outlined.Block,
                title = "Ad blocking",
                value =
                    if (settings.adBlockingEnabled) {
                        "${ext.state.blockedSessionCount} blocked"
                    } else {
                        "Off"
                    },
                keywords = "adblock iklan filter abp",
                testTag = "setting_ad_block",
                onClick = ext.actions.onOpenAdBlocking,
            ),
            SettingEntry(
                id = "scripts",
                section = "Storage & privacy",
                icon = Icons.Outlined.Build,
                title = "Scripts",
                value =
                    if (settings.scriptsEnabled) {
                        "${ext.state.userScripts.count { it.enabled }} aktif"
                    } else {
                        "Off"
                    },
                keywords = "userscript javascript custom js",
                testTag = "setting_scripts",
                onClick = ext.actions.onOpenScripts,
            ),
            // Browser & interface
            SettingEntry(
                id = "search_engine",
                section = "Browser & interface",
                icon = Icons.Outlined.Search,
                title = "Search settings",
                value = settings.searchEngineName,
                keywords = "mesin pencari duckduckgo",
                testTag = "setting_search_engine",
                onClick = onOpenSearchEngine,
            ),
            SettingEntry(
                id = "homepage",
                section = "Browser & interface",
                icon = Icons.Outlined.Home,
                title = "Homepage",
                value = settings.homepageMode.label,
                keywords = "beranda halaman utama",
                testTag = "setting_homepage",
                onClick = onOpenHomepage,
            ),
            SettingEntry(
                id = "user_agent",
                section = "Browser & interface",
                icon = Icons.Outlined.Devices,
                title = "User-agent",
                value = settings.userAgentName,
                testTag = "setting_user_agent",
                onClick = onOpenUserAgent,
            ),
            SettingEntry(
                id = "site_config",
                section = "Browser & interface",
                icon = Icons.Outlined.Tune,
                title = "Site configuration",
                keywords = "per-site javascript cookies zoom",
                testTag = "setting_site_config",
                onClick = onOpenSiteConfig,
            ),
            SettingEntry(
                id = "reader_mode",
                section = "Browser & interface",
                icon = Icons.Outlined.Book,
                title = "Reader mode",
                value = settings.readerTheme.displayName,
                keywords = "mode baca artikel",
                testTag = "setting_reader_mode",
                onClick = onOpenReaderMode,
            ),
            SettingEntry(
                id = "toolbars",
                section = "Browser & interface",
                icon = Icons.Outlined.ViewAgenda,
                title = "Toolbars",
                keywords = "navbar dock bilah alamat",
                testTag = "setting_toolbars",
                onClick = onOpenToolbars,
            ),
            SettingEntry(
                id = "right_sidebar",
                section = "Browser & interface",
                icon = Icons.Outlined.Layers,
                title = "Right sidebar",
                value = settings.rightSidebarContent,
                keywords = "sidebar kanan tab switcher history riwayat panel",
                testTag = "setting_right_sidebar",
                onClick = ext.actions.onOpenRightSidebarPicker,
            ),
            SettingEntry(
                id = "address_bar_button",
                section = "Browser & interface",
                icon = Icons.Outlined.Layers,
                title = "Address bar button",
                value = settings.addressBarButton,
                keywords = "address bar url tab history tombol bilah alamat",
                testTag = "setting_address_bar_button",
                onClick = ext.actions.onOpenAddressBarButtonPicker,
            ),
            SettingEntry(
                id = "tab_display_form",
                section = "Browser & interface",
                icon = Icons.Outlined.ViewAgenda,
                title = "Tab display",
                value = settings.tabDisplayForm,
                keywords = "tab list grid thumbnail preview tampilan tab",
                testTag = "setting_tab_display_form",
                onClick = ext.actions.onOpenTabDisplayFormPicker,
            ),
            SettingEntry(
                id = "customization",
                section = "Browser & interface",
                icon = Icons.Outlined.Palette,
                title = "Customization",
                keywords = "logo search bar background wallpaper gallery favorites kustomisasi",
                testTag = "setting_customization",
                onClick = onOpenCustomization,
            ),
            SettingEntry(
                id = "customize_menu",
                section = "Browser & interface",
                icon = Icons.Outlined.Menu,
                title = "Customize menu",
                value = "${settings.activeMenuItems.size}/${NoxDefaults.allCustomizeMenuItems.size}",
                keywords = "atur menu ikon fitur",
                testTag = "setting_customize_menu",
                onClick = onOpenCustomizeMenu,
            ),
            SettingEntry(
                id = "customize_context_menu",
                section = "Browser & interface",
                icon = Icons.Outlined.TouchApp,
                title = "Customize context menu",
                testTag = "setting_customize_context",
                onClick = onOpenCustomizeContext,
            ),
            // Downloads & system
            SettingEntry(
                id = "download_manager",
                section = "Downloads & system",
                icon = Icons.Outlined.Download,
                title = "Download manager",
                value = settings.downloadManager,
                testTag = "setting_download_manager",
                onClick = onOpenDownloadManager,
            ),
            SettingEntry(
                id = "download_location",
                section = "Downloads & system",
                icon = Icons.Outlined.Folder,
                title = "Download location",
                value = settings.downloadLocation,
                testTag = "setting_download_location",
                onClick = onOpenDownloadLocation,
            ),
            SettingEntry(
                id = "video_player",
                section = "Downloads & system",
                icon = Icons.Outlined.PlayCircle,
                title = "External video player",
                value = settings.externalVideoPlayer,
                testTag = "setting_video_player",
                onClick = onOpenVideoPlayer,
            ),
            SettingEntry(
                id = "dns",
                section = "Downloads & system",
                icon = Icons.Outlined.Dns,
                title = "Private DNS (DoH)",
                value =
                    if (settings.dnsProvider ==
                        DnsProviderMode.SYSTEM
                    ) {
                        "System"
                    } else {
                        settings.dnsProvider.displayName
                    },
                keywords = "dns over https encrypted terenkripsi",
                testTag = "setting_dns",
                onClick = onOpenDns,
            ),
            SettingEntry(
                id = "proxy",
                section = "Downloads & system",
                icon = Icons.Outlined.Public,
                title = "In-app proxy",
                value =
                    if (settings.proxyEnabled &&
                        settings.proxyHost.isNotBlank()
                    ) {
                        "${settings.proxyHost}:${settings.proxyPort}"
                    } else {
                        "Off"
                    },
                testTag = "setting_proxy",
                onClick = onOpenProxy,
            ),
            SettingEntry(
                id = "advanced",
                section = "Downloads & system",
                icon = Icons.Outlined.Build,
                title = "Advanced",
                keywords = "lanjutan sniffer developer",
                testTag = "setting_advanced",
                onClick = onOpenAdvanced,
            ),
            SettingEntry(
                id = "language",
                section = "Downloads & system",
                icon = Icons.Outlined.Language,
                title = "Language",
                value = settings.language,
                keywords = "bahasa",
                testTag = "setting_language",
                onClick = onOpenLanguage,
            ),
            SettingEntry(
                id = "orientation",
                section = "Downloads & system",
                icon = Icons.Outlined.ScreenRotation,
                title = "Orientation",
                value = settings.orientation,
                keywords = "rotasi layar portrait landscape",
                testTag = "setting_orientation",
                onClick = onOpenOrientation,
            ),
            SettingEntry(
                id = "font",
                section = "Downloads & system",
                icon = Icons.Outlined.TextFields,
                title = "Font",
                value = "${settings.fontChoice} · ${settings.uiFontScalePercent}%",
                keywords = "huruf typeface font size ui webpage text size ukuran teks",
                testTag = "setting_font",
                onClick = onOpenFont,
            ),
            // About
            SettingEntry(
                id = "about",
                section = "About",
                icon = Icons.Outlined.Info,
                title = "About",
                keywords = "nox browser tentang",
                testTag = "setting_about",
                onClick = onOpenAbout,
            ),
            SettingEntry(
                id = "app_version",
                section = "About",
                icon = Icons.Outlined.Verified,
                title = "App version",
                value = BuildConfig.VERSION_NAME,
                testTag = "setting_app_version",
                onClick = null,
            ),
        )

    val filtered =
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

    val groupedSections =
        remember(filtered, query) {
            if (query.isBlank()) {
                filtered.groupBy { it.section }
            } else {
                mapOf("" to filtered)
            }
        }

    NoxStandardMotionTheme {
        Column(modifier = modifier) {
            val isFiltering = query.isNotBlank()
            NoxSearchField(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Cari pengaturan…",
                inputTestTag = "settings_search_input",
                clearTestTag = "settings_search_clear_button",
                clearContentDescription = "Hapus pencarian",
                containerColor = colors.softSurface,
                borderColor =
                    if (isFiltering) {
                        colors.accent
                    } else {
                        colors.hairline
                    },
                textColor = colors.ink,
                mutedColor = colors.muted,
                iconTint =
                    if (isFiltering) {
                        colors.accentLabel
                    } else {
                        colors.muted
                    },
                cursorColor = colors.accent,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                trailingContent =
                    if (isFiltering) {
                        {
                            Text(
                                text = "${filtered.size}/${entries.size}",
                                color =
                                    if (filtered.isNotEmpty()) {
                                        colors.accentLabel
                                    } else {
                                        colors.muted
                                    },
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    } else {
                        null
                    },
            )

            LazyColumn(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("settings_lazy_column"),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                if (filtered.isEmpty()) {
                    item(key = "empty_search") {
                        Text(
                            text = stringResource(R.string.settings_no_results),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.muted,
                            textAlign = TextAlign.Center,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                        )
                    }
                } else {
                    groupedSections.forEach { (sectionTitle, sectionEntries) ->
                        if (sectionTitle.isNotBlank()) {
                            item(key = "section_$sectionTitle", contentType = "section_header") {
                                Text(
                                    text = sectionTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.muted,
                                    letterSpacing = 0.8.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                                )
                            }
                        }

                        items(
                            items = sectionEntries,
                            key = { it.id },
                            contentType = {
                                if (it.toggleChecked != null &&
                                    it.onToggle != null
                                ) {
                                    "setting_toggle"
                                } else {
                                    "setting_nav"
                                }
                            },
                        ) { entry ->
                            if (entry.toggleChecked != null && entry.onToggle != null) {
                                NoxRowItem(
                                    title = entry.title,
                                    subtitle = entry.subtitle,
                                    leadingIcon = entry.icon,
                                    showChevron = false,
                                    onClick = {
                                        focusManager.clearFocus()
                                        entry.onToggle.invoke()
                                    },
                                    trailing = {
                                        NoxToggleSwitch(
                                            checked = entry.toggleChecked,
                                            onCheckedChange = {
                                                focusManager.clearFocus()
                                                entry.onToggle.invoke()
                                            },
                                            colors = colors,
                                        )
                                    },
                                    modifier = Modifier.testTag(entry.testTag),
                                    colors = colors,
                                )
                            } else {
                                NoxRowItem(
                                    title = entry.title,
                                    subtitle = entry.subtitle,
                                    value = entry.value,
                                    leadingIcon = entry.icon,
                                    showChevron = entry.id != "clear_cache" && entry.onClick != null,
                                    onClick =
                                        entry.onClick?.let { action ->
                                            {
                                                focusManager.clearFocus()
                                                action()
                                            }
                                        },
                                    modifier = Modifier.testTag(entry.testTag),
                                    colors = colors,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Displays the site config screen.
 */
@Composable
public fun SiteConfigScreen(
    siteConfig: SiteConfig,
    userAgentName: String,
    onBack: () -> Unit,
    onOpenUserAgent: () -> Unit,
    onUpdateSiteConfig: ((SiteConfig) -> SiteConfig) -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    val colors = LocalNoxColors.current
    if (!inSheet) {
        BackHandler { onBack() }
    }

    val textSizes = listOf(TEXT_SIZE_100_PERCENT, TEXT_SIZE_90_PERCENT, TEXT_SIZE_110_PERCENT, TEXT_SIZE_125_PERCENT)
    val cookieModes = listOf("Allowed, except third party", "Blocked", "Allowed")
    val askModes = listOf("Ask first", "Allowed", "Blocked")

    fun nextString(current: String, list: List<String>): String = list[(list.indexOf(current) + 1) % list.size]

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .then(
                    if (inSheet) {
                        Modifier
                    } else {
                        Modifier
                            .background(colors.background)
                            .navigationBarsPadding()
                    },
                ),
    ) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = stringResource(R.string.site_config_title),
            onBack = onBack,
            onCloseSheet = onCloseSheet,
        )
        Column(
            modifier =
                Modifier
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
        ) {
            Text(
                text =
                    "All sites — berlaku untuk semua situs kecuali " +
                        "yang diatur per situs. Ketuk baris untuk mengganti nilai.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            NoxRowItem(
                title = stringResource(R.string.settings_text_size),
                value = "${siteConfig.textSizePercent}%",
                onClick = {
                    onUpdateSiteConfig {
                        val next = textSizes[(textSizes.indexOf(it.textSizePercent) + 1) % textSizes.size]
                        it.copy(textSizePercent = next)
                    }
                },
            )
            NoxRowItem(
                title = "User-agent",
                value = userAgentName,
                onClick = onOpenUserAgent,
            )
            NoxRowItem(
                title = "Desktop site",
                value =
                    if (siteConfig.desktopSite) {
                        "On"
                    } else {
                        "Off"
                    },
                onClick = { onUpdateSiteConfig { it.copy(desktopSite = !it.desktopSite) } },
            )
            NoxRowItem(
                title = "Images",
                value =
                    if (siteConfig.imagesAllowed) {
                        "Allowed"
                    } else {
                        "Blocked"
                    },
                onClick = { onUpdateSiteConfig { it.copy(imagesAllowed = !it.imagesAllowed) } },
            )
            NoxRowItem(
                title = "JavaScript",
                value =
                    if (siteConfig.javascriptAllowed) {
                        "Allowed"
                    } else {
                        "Blocked"
                    },
                onClick = { onUpdateSiteConfig { it.copy(javascriptAllowed = !it.javascriptAllowed) } },
            )
            NoxRowItem(
                title = "Cookies",
                value = siteConfig.cookiesMode,
                onClick = {
                    onUpdateSiteConfig { it.copy(cookiesMode = nextString(it.cookiesMode, cookieModes)) }
                },
            )
            NoxRowItem(
                title = "Pop-ups",
                value = siteConfig.popupsMode,
                onClick = {
                    onUpdateSiteConfig { it.copy(popupsMode = nextString(it.popupsMode, askModes)) }
                },
            )
            NoxRowItem(
                title = "Ad blocking",
                value =
                    if (siteConfig.adBlocking) {
                        "On"
                    } else {
                        "Off"
                    },
                onClick = { onUpdateSiteConfig { it.copy(adBlocking = !it.adBlocking) } },
            )
            NoxRowItem(
                title = "Clipboard",
                value =
                    if (siteConfig.clipboardAllowed) {
                        "Allowed"
                    } else {
                        "Blocked"
                    },
                onClick = { onUpdateSiteConfig { it.copy(clipboardAllowed = !it.clipboardAllowed) } },
            )
            NoxRowItem(
                title = "Open app",
                value = siteConfig.openAppMode,
                onClick = {
                    onUpdateSiteConfig { it.copy(openAppMode = nextString(it.openAppMode, askModes)) }
                },
            )
            NoxRowItem(
                title = "Location",
                value =
                    if (siteConfig.locationAllowed) {
                        "Allowed"
                    } else {
                        "Blocked"
                    },
                onClick = { onUpdateSiteConfig { it.copy(locationAllowed = !it.locationAllowed) } },
            )
            NoxRowItem(
                title = "Camera",
                value =
                    if (siteConfig.cameraAllowed) {
                        "Allowed"
                    } else {
                        "Blocked"
                    },
                onClick = { onUpdateSiteConfig { it.copy(cameraAllowed = !it.cameraAllowed) } },
            )
            NoxRowItem(
                title = "Microphone",
                value =
                    if (siteConfig.microphoneAllowed) {
                        "Allowed"
                    } else {
                        "Blocked"
                    },
                onClick = { onUpdateSiteConfig { it.copy(microphoneAllowed = !it.microphoneAllowed) } },
            )
            NoxRowItem(
                title = "Page redirection",
                value = siteConfig.pageRedirectionMode,
                onClick = {
                    onUpdateSiteConfig { it.copy(pageRedirectionMode = nextString(it.pageRedirectionMode, askModes)) }
                },
            )
            NoxRowItem(
                title = "Vibrate",
                value =
                    if (siteConfig.vibrateAllowed) {
                        "Allowed"
                    } else {
                        "Blocked"
                    },
                onClick = { onUpdateSiteConfig { it.copy(vibrateAllowed = !it.vibrateAllowed) } },
            )
            NoxRowItem(
                title = "Go back without reloading",
                value =
                    if (siteConfig.goBackWithoutReloading) {
                        "On"
                    } else {
                        "Off"
                    },
                onClick = {
                    onUpdateSiteConfig { it.copy(goBackWithoutReloading = !it.goBackWithoutReloading) }
                },
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * Displays the reader mode screen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun ReaderModeScreen(
    settings: NoxSettings,
    onBack: () -> Unit,
    onToggleConfirm: () -> Unit,
    onSelectTheme: (ReaderTheme) -> Unit,
    onTextSizeChange: (Int) -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    val colors = LocalNoxColors.current
    if (!inSheet) {
        BackHandler { onBack() }
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .then(
                    if (inSheet) {
                        Modifier
                    } else {
                        Modifier
                            .background(colors.background)
                            .navigationBarsPadding()
                    },
                ),
    ) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = stringResource(R.string.reader_mode_title),
            onBack = onBack,
            onCloseSheet = onCloseSheet,
        )
        Column(
            modifier =
                Modifier
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
        ) {
            NoxRowItem(
                title = "Require confirmation to show reader",
                showChevron = false,
                onClick = onToggleConfirm,
                trailing = {
                    NoxToggleSwitch(
                        checked = settings.readerRequireConfirmation,
                        onCheckedChange = { onToggleConfirm() },
                    )
                },
            )

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                stringResource(R.string.settings_reader_appearance),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.ink,
            )
            Spacer(modifier = Modifier.height(12.dp))

            val readerThemes = ReaderTheme.entries
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                readerThemes.forEachIndexed { index, theme ->
                    val selected = settings.readerTheme == theme
                    val shapes =
                        when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            readerThemes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        }
                    ToggleButton(
                        checked = selected,
                        onCheckedChange = { onSelectTheme(theme) },
                        shapes = shapes,
                        colors =
                            ToggleButtonDefaults.toggleButtonColors(
                                containerColor = colors.surface,
                                contentColor = colors.ink,
                                checkedContainerColor = colors.accentDeep,
                                checkedContentColor = Color.White,
                            ),
                        modifier =
                            Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .semantics { role = Role.RadioButton }
                                .testTag("reader_theme_${theme.displayName}"),
                    ) {
                        Text(
                            text = theme.displayName,
                            fontSize = 13.sp,
                            maxLines = 1,
                            fontWeight =
                                if (selected) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Medium
                                },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.settings_text_size),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.ink,
                    )
                    Text(
                        stringResource(R.string.settings_reader_text_size_range),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.muted,
                    )
                }
                Text(
                    text = "${settings.readerTextSizeSp}px",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                )
            }
            Slider(
                value = settings.readerTextSizeSp.toFloat(),
                onValueChange = { onTextSizeChange(it.roundToInt()) },
                valueRange = MIN_READER_TEXT_SIZE_SP.toFloat()..MAX_READER_TEXT_SIZE_SP.toFloat(),
                steps = 11,
                colors =
                    SliderDefaults.colors(
                        thumbColor = colors.accentLabel,
                        activeTrackColor = colors.accent,
                        inactiveTrackColor = colors.hairline,
                        activeTickColor = colors.surface,
                        inactiveTickColor = colors.muted,
                    ),
            )

            val previewTheme = settings.readerTheme
            Surface(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                shape = RoundedCornerShape(4.dp),
                color = Color(previewTheme.bgHex),
                border = BorderStroke(1.dp, colors.hairline),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Less is more.",
                        fontSize = (settings.readerTextSizeSp + PREVIEW_TITLE_FONT_SIZE_DELTA_SP).sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(previewTheme.fgHex),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text =
                            "Pratinjau teks artikel dengan tema ${previewTheme.displayName} pada " +
                                "${settings.readerTextSizeSp}px. Geser slider di atas untuk mengubah ukuran.",
                        fontSize = settings.readerTextSizeSp.sp,
                        lineHeight = (settings.readerTextSizeSp * PREVIEW_LINE_HEIGHT_FACTOR).sp,
                        color = Color(previewTheme.fgHex),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Android Developers — diperbarui 2026",
                        fontSize =
                            (settings.readerTextSizeSp - PREVIEW_BYLINE_FONT_SIZE_DELTA_SP)
                                .coerceAtLeast(
                                    MIN_READER_TEXT_SIZE_SP,
                                ).sp,
                        color = Color(previewTheme.mutedHex),
                    )
                }
            }

            val extReader = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
            var showCssDialog by remember { mutableStateOf(false) }
            var cssDraft by remember(settings.readerCustomCss) { mutableStateOf(settings.readerCustomCss) }
            NoxRowItem(
                title = "Custom reader CSS",
                subtitle =
                    if (settings.readerCustomCss.isBlank()) {
                        "Ketuk untuk menambah CSS kustom"
                    } else {
                        settings.readerCustomCss
                            .take(
                                CSS_PREVIEW_MAX_CHARS,
                            )
                    },
                value =
                    if (settings.readerCustomCss.isBlank()) {
                        "Default"
                    } else {
                        "Aktif"
                    },
                onClick = { showCssDialog = true },
            )
            if (showCssDialog) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { showCssDialog = false },
                    title = { Text("Custom reader CSS") },
                    text = {
                        OutlinedTextField(
                            value = cssDraft,
                            onValueChange = { cssDraft = it },
                            placeholder = { Text("p { line-height: 1.8; text-align: justify; }") },
                            minLines = 4,
                            maxLines = 8,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                    confirmButton = {
                        androidx.compose.material3.TextButton(
                            onClick = {
                                extReader.actions.onUpdateReaderCustomCss(cssDraft.trim())
                                showCssDialog = false
                            },
                        ) { Text(stringResource(R.string.action_save)) }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(onClick = {
                            showCssDialog = false
                        }) { Text(stringResource(R.string.action_cancel)) }
                    },
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * Displays the toolbars screen.
 */
@Composable
public fun ToolbarsScreen(
    settings: NoxSettings,
    onBack: () -> Unit,
    onToggleAutoHide: () -> Unit,
    onToggleTabBar: () -> Unit,
    onCycleUrlFieldContent: () -> Unit,
    onToggleColorMode: () -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    val colors = LocalNoxColors.current
    if (!inSheet) {
        BackHandler { onBack() }
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .then(
                    if (inSheet) {
                        Modifier
                    } else {
                        Modifier
                            .background(colors.background)
                            .navigationBarsPadding()
                    },
                ),
    ) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = stringResource(R.string.toolbars_title),
            onBack = onBack,
            onCloseSheet = onCloseSheet,
        )
        Column(
            modifier =
                Modifier
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
        ) {
            NoxRowItem(
                title = "Toolbar UI mode",
                value = settings.toolbarUiMode,
                showChevron = false,
            )
            NoxRowItem(
                title = "Auto-hide toolbars",
                subtitle = "Scroll to hide/show",
                showChevron = false,
                onClick = onToggleAutoHide,
                trailing = {
                    NoxToggleSwitch(
                        checked = settings.autoHideToolbars,
                        onCheckedChange = { onToggleAutoHide() },
                    )
                },
            )
            NoxRowItem(
                title = "Enable tab bar",
                subtitle =
                    if (settings.enableTabBar) {
                        "Bilah tab tampil di layar Browser"
                    } else {
                        "Mati"
                    },
                showChevron = false,
                onClick = onToggleTabBar,
                trailing = {
                    NoxToggleSwitch(
                        checked = settings.enableTabBar,
                        onCheckedChange = { onToggleTabBar() },
                    )
                },
            )
            NoxRowItem(
                title = "URL field content",
                value = settings.urlFieldContent.label,
                onClick = onCycleUrlFieldContent,
            )
            NoxRowItem(
                title = "Color mode",
                subtitle = "Auto-adjust warna toolbar",
                showChevron = false,
                onClick = onToggleColorMode,
                trailing = {
                    NoxToggleSwitch(
                        checked = settings.colorModeAutoAdjust,
                        onCheckedChange = { onToggleColorMode() },
                    )
                },
            )
        }
    }
}

/**
 * Displays the privacy screen.
 */
@Composable
public fun PrivacyScreen(
    settings: NoxSettings,
    onBack: () -> Unit,
    onToggleDnt: () -> Unit,
    onToggleWebRtc: () -> Unit,
    onToggleDoNotSell: () -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    val colors = LocalNoxColors.current
    if (!inSheet) {
        BackHandler { onBack() }
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .then(
                    if (inSheet) {
                        Modifier
                    } else {
                        Modifier
                            .background(colors.background)
                            .navigationBarsPadding()
                    },
                ),
    ) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = stringResource(R.string.privacy_title),
            onBack = onBack,
            onCloseSheet = onCloseSheet,
        )
        Column(
            modifier =
                Modifier
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
        ) {
            NoxRowItem(
                title = "Do not track",
                showChevron = false,
                onClick = onToggleDnt,
                trailing = {
                    NoxToggleSwitch(
                        checked = settings.privacy.doNotTrack,
                        onCheckedChange = { onToggleDnt() },
                    )
                },
            )
            NoxRowItem(
                title = "Disable WebRTC",
                showChevron = false,
                onClick = onToggleWebRtc,
                trailing = {
                    NoxToggleSwitch(
                        checked = settings.privacy.disableWebRtc,
                        onCheckedChange = { onToggleWebRtc() },
                    )
                },
            )
            NoxRowItem(
                title = "Do not sell or share data",
                subtitle = "Kirim sinyal Sec-GPC ke situs web",
                showChevron = false,
                onClick = onToggleDoNotSell,
                trailing = {
                    NoxToggleSwitch(
                        checked = settings.privacy.doNotSellOrShareData,
                        onCheckedChange = { onToggleDoNotSell() },
                    )
                },
            )
        }
    }
}

/**
 * Displays the advanced screen.
 */
@Composable
public fun AdvancedScreen(
    settings: NoxSettings,
    onBack: () -> Unit,
    onToggle: (String) -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    val colors = LocalNoxColors.current
    val adv = settings.advanced
    if (!inSheet) {
        BackHandler { onBack() }
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .then(
                    if (inSheet) {
                        Modifier
                    } else {
                        Modifier
                            .background(colors.background)
                            .navigationBarsPadding()
                    },
                ),
    ) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = stringResource(R.string.advanced_title),
            onBack = onBack,
            onCloseSheet = onCloseSheet,
        )
        Column(
            modifier =
                Modifier
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
        ) {
            val rows =
                listOf(
                    Triple("saveData", "Save data", adv.saveData),
                    Triple("webdebug", "Enable webpage debugging", adv.enableWebpageDebugging),
                    Triple("predBack", "Disable predictive back gesture", adv.disablePredictiveBackGesture),
                    Triple("customTabs", "Disable Custom Tabs", adv.disableCustomTabs),
                    Triple("safeBrowsing", "Disable safe browsing", adv.disableSafeBrowsing),
                    Triple("sslWarn", "Ignore SSL certificate warnings", adv.ignoreSslWarnings),
                )
            rows.forEach { (key, title, checked) ->
                NoxRowItem(
                    title = title,
                    showChevron = false,
                    onClick = { onToggle(key) },
                    modifier = Modifier.testTag("advanced_toggle_$key"),
                    trailing = { NoxToggleSwitch(checked = checked, onCheckedChange = { onToggle(key) }) },
                )
            }
        }
    }
}

/**
 * Displays the password manager screen.
 */
@Composable
public fun PasswordManagerScreen(
    offerToSave: Boolean,
    onBack: () -> Unit,
    onToggleOfferToSave: () -> Unit,
    onToastMessage: (String) -> Unit,
    neverSaveDomains: List<String> = emptyList(),
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    FullPasswordManagerScreen(
        offerToSave = offerToSave,
        passwords = ext.state.savedPasswords,
        neverSaveDomains = neverSaveDomains,
        onBack = onBack,
        onToggleOfferToSave = onToggleOfferToSave,
        onSavePassword = ext.actions.onSavePassword,
        onDeletePassword = ext.actions.onDeletePassword,
        onRemoveNeverSaveDomain = ext.actions.onRemoveNeverSaveDomain,
        onAddNeverSaveDomain = ext.actions.onAddNeverSaveDomain,
        onCopyText = ext.actions.onCopyText,
        onImportCsvUri = ext.actions.onImportPasswordsCsv,
        onExportCsvUri = ext.actions.onExportPasswordsCsv,
        inSheet = inSheet,
        onCloseSheet = onCloseSheet,
    )
}

/**
 * Displays the font settings screen.
 */
@Composable
public fun FontSettingsScreen(
    settings: NoxSettings,
    onBack: () -> Unit,
    onSelectFontFamily: (String) -> Unit,
    onUiFontScaleChange: (Int) -> Unit,
    onWebpageTextSizeChange: (Int) -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    val colors = LocalNoxColors.current
    if (!inSheet) {
        BackHandler { onBack() }
    }

    val fontOptions = remember { listOf("Plus Jakarta Sans", "JetBrains Mono", "System Default") }
    val uiScale = settings.uiFontScalePercent.coerceIn(MIN_UI_FONT_SCALE_PERCENT, MAX_UI_FONT_SCALE_PERCENT)
    val webScale = settings.siteConfig.textSizePercent.coerceIn(MIN_WEB_TEXT_SIZE_PERCENT, MAX_WEB_TEXT_SIZE_PERCENT)

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .then(
                    if (inSheet) {
                        Modifier
                    } else {
                        Modifier
                            .background(colors.background)
                            .navigationBarsPadding()
                    },
                ),
    ) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = "Font",
            onBack = onBack,
            onCloseSheet = onCloseSheet,
        )
        Column(
            modifier =
                Modifier
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
        ) {
            Text(
                text = "Font family",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.muted,
                modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                fontOptions.forEach { opt ->
                    val selected = opt == settings.fontChoice
                    Surface(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .testTag("font_family_$opt")
                                .clickable { onSelectFontFamily(opt) },
                        shape = RoundedCornerShape(4.dp),
                        color =
                            if (selected) {
                                colors.accentSoft
                            } else {
                                colors.surface
                            },
                        border =
                            BorderStroke(
                                width =
                                    if (selected) {
                                        1.5.dp
                                    } else {
                                        1.dp
                                    },
                                color =
                                    if (selected) {
                                        colors.accent
                                    } else {
                                        colors.divider
                                    },
                            ),
                    ) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = opt,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight =
                                    if (selected) {
                                        FontWeight.SemiBold
                                    } else {
                                        FontWeight.Normal
                                    },
                                color =
                                    if (selected) {
                                        colors.accentLabel
                                    } else {
                                        colors.ink
                                    },
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Outlined.Verified,
                                    contentDescription = null,
                                    tint = colors.accentLabel,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("UI font size", style = MaterialTheme.typography.bodyLarge, color = colors.ink)
                    Text("85–130%", style = MaterialTheme.typography.bodyMedium, color = colors.muted)
                }
                Text(
                    text = "$uiScale%",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.accentLabel,
                )
            }
            Slider(
                value = uiScale.toFloat(),
                onValueChange = {
                    onUiFontScaleChange(
                        it.roundToInt().coerceIn(MIN_UI_FONT_SCALE_PERCENT, MAX_UI_FONT_SCALE_PERCENT),
                    )
                },
                valueRange = MIN_UI_FONT_SCALE_PERCENT.toFloat()..MAX_UI_FONT_SCALE_PERCENT.toFloat(),
                colors =
                    SliderDefaults.colors(
                        thumbColor = colors.accentLabel,
                        activeTrackColor = colors.accent,
                        inactiveTrackColor = colors.hairline,
                        activeTickColor = colors.surface,
                        inactiveTickColor = colors.muted,
                    ),
                modifier = Modifier.testTag("font_ui_scale_slider"),
            )

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Webpage text size", style = MaterialTheme.typography.bodyLarge, color = colors.ink)
                    Text("90–125%", style = MaterialTheme.typography.bodyMedium, color = colors.muted)
                }
                Text(
                    text = "$webScale%",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.accentLabel,
                )
            }
            Slider(
                value = webScale.toFloat(),
                onValueChange = {
                    onWebpageTextSizeChange(
                        it.roundToInt().coerceIn(MIN_WEB_TEXT_SIZE_PERCENT, MAX_WEB_TEXT_SIZE_PERCENT),
                    )
                },
                valueRange = MIN_WEB_TEXT_SIZE_PERCENT.toFloat()..MAX_WEB_TEXT_SIZE_PERCENT.toFloat(),
                colors =
                    SliderDefaults.colors(
                        thumbColor = colors.accentLabel,
                        activeTrackColor = colors.accent,
                        inactiveTrackColor = colors.hairline,
                        activeTickColor = colors.surface,
                        inactiveTickColor = colors.muted,
                    ),
                modifier = Modifier.testTag("font_webpage_size_slider"),
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * Displays the theme settings screen.
 */
@Composable
public fun ThemeSettingsScreen(
    settings: NoxSettings,
    onBack: () -> Unit,
    onToggleNightMode: () -> Unit,
    onToggleDynamicColor: () -> Unit,
    onToggleBlurEffect: () -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    val colors = LocalNoxColors.current
    if (!inSheet) {
        BackHandler { onBack() }
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .then(
                    if (inSheet) {
                        Modifier
                    } else {
                        Modifier
                            .background(colors.background)
                            .navigationBarsPadding()
                    },
                ),
    ) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = "Theme",
            onBack = onBack,
            onCloseSheet = onCloseSheet,
        )
        Column(
            modifier =
                Modifier
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
        ) {
            NoxRowItem(
                title = "Dark mode",
                leadingIcon = Icons.Outlined.DarkMode,
                showChevron = false,
                trailing = {
                    NoxToggleSwitch(
                        checked = settings.nightMode,
                        onCheckedChange = { onToggleNightMode() },
                    )
                },
                modifier = Modifier.testTag("theme_dark_mode_toggle"),
            )
            NoxRowItem(
                title = "Dynamic color",
                leadingIcon = Icons.Outlined.Palette,
                showChevron = false,
                trailing = {
                    NoxToggleSwitch(
                        checked = settings.dynamicColorEnabled,
                        onCheckedChange = { onToggleDynamicColor() },
                    )
                },
                modifier = Modifier.testTag("theme_dynamic_color_toggle"),
            )
            NoxRowItem(
                title = "Efek blur",
                leadingIcon = Icons.Outlined.BlurOn,
                showChevron = false,
                trailing = {
                    NoxToggleSwitch(
                        checked = settings.customization.backdropStyle == "Blur",
                        onCheckedChange = { onToggleBlurEffect() },
                    )
                },
                modifier = Modifier.testTag("theme_blur_effect_toggle"),
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
