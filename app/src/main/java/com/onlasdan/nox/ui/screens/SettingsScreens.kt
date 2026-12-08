@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.lazy.LazyListScope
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
import androidx.compose.material3.ToggleButtonShapes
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

/** Duplicated string literals extracted as constants. */
private const val PERMISSION_LABEL_ALLOWED = "Allowed"
private const val PERMISSION_LABEL_BLOCKED = "Blocked"
private const val SETTINGS_SECTION_BROWSER_INTERFACE = "Browser & interface"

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
 * Grouped parameters for [SettingsScreen].
 */
public data class SettingsScreenState(
    /**
     * The settings of the settingsscreenstate.
     */
    public val settings: NoxSettings = NoxSettings(),
    /**
     * The cache size mb of the settingsscreenstate.
     */
    public val cacheSizeMb: Double = 0.0,
)

/**
 * Grouped parameters for [SettingsScreen].
 */
public data class SettingsScreenActions(
    /**
     * Callback invoked when back.
     */
    public val onBack: () -> Unit = {},
    /**
     * Callback invoked when open user agent.
     */
    public val onOpenUserAgent: () -> Unit = {},
    /**
     * Callback invoked when clear cache.
     */
    public val onClearCache: () -> Unit = {},
    /**
     * Callback invoked when open clear data.
     */
    public val onOpenClearData: () -> Unit = {},
    /**
     * Callback invoked when open ad block.
     */
    public val onOpenAdBlock: () -> Unit = {},
    /**
     * Callback invoked when open site config.
     */
    public val onOpenSiteConfig: () -> Unit = {},
    /**
     * Callback invoked when open password manager.
     */
    public val onOpenPasswordManager: () -> Unit = {},
    /**
     * Callback invoked when toggle night mode.
     */
    public val onToggleNightMode: () -> Unit = {},
    /**
     * Callback invoked when toggle follow system dark.
     */
    public val onToggleFollowSystemDark: () -> Unit = {},
    /**
     * Callback invoked when toggle show images.
     */
    public val onToggleShowImages: () -> Unit = {},
    /**
     * Callback invoked when toggle desktop site global.
     */
    public val onToggleDesktopSiteGlobal: () -> Unit = {},
    /**
     * Callback invoked when toggle search suggestions.
     */
    public val onToggleSearchSuggestions: () -> Unit = {},
    /**
     * Callback invoked when open reader mode.
     */
    public val onOpenReaderMode: () -> Unit = {},
    /**
     * Callback invoked when open toolbars.
     */
    public val onOpenToolbars: () -> Unit = {},
    /**
     * Callback invoked when open customization.
     */
    public val onOpenCustomization: () -> Unit = {},
    /**
     * Callback invoked when open customize menu.
     */
    public val onOpenCustomizeMenu: () -> Unit = {},
    /**
     * Callback invoked when open customize context.
     */
    public val onOpenCustomizeContext: () -> Unit = {},
    /**
     * Callback invoked when open homepage.
     */
    public val onOpenHomepage: () -> Unit = {},
    /**
     * Callback invoked when open search engine.
     */
    public val onOpenSearchEngine: () -> Unit = {},
    /**
     * Callback invoked when open download manager.
     */
    public val onOpenDownloadManager: () -> Unit = {},
    /**
     * Callback invoked when open download location.
     */
    public val onOpenDownloadLocation: () -> Unit = {},
    /**
     * Callback invoked when open video player.
     */
    public val onOpenVideoPlayer: () -> Unit = {},
    /**
     * Callback invoked when toggle undo close tab.
     */
    public val onToggleUndoCloseTab: () -> Unit = {},
    /**
     * Callback invoked when toggle clear on exit.
     */
    public val onToggleClearOnExit: () -> Unit = {},
    /**
     * Callback invoked when open privacy.
     */
    public val onOpenPrivacy: () -> Unit = {},
    /**
     * Callback invoked when open advanced.
     */
    public val onOpenAdvanced: () -> Unit = {},
    /**
     * Callback invoked when open proxy.
     */
    public val onOpenProxy: () -> Unit = {},
    /**
     * Callback invoked when open dns.
     */
    public val onOpenDns: () -> Unit = {},
    /**
     * Callback invoked when open language.
     */
    public val onOpenLanguage: () -> Unit = {},
    /**
     * Callback invoked when open orientation.
     */
    public val onOpenOrientation: () -> Unit = {},
    /**
     * Callback invoked when open font.
     */
    public val onOpenFont: () -> Unit = {},
    /**
     * Callback invoked when open theme.
     */
    public val onOpenTheme: () -> Unit = {},
    /**
     * Callback invoked when open about.
     */
    public val onOpenAbout: () -> Unit = {},
)

/**
 * Outer modifier of a settings screen: full size, with background only outside a sheet.
 */
private fun settingsScreenOuterModifier(inSheet: Boolean, background: Color): Modifier =
    Modifier
        .fillMaxSize()
        .then(
            if (inSheet) {
                Modifier
            } else {
                Modifier
                    .background(background)
                    .navigationBarsPadding()
            },
        )

/**
 * Content modifier of a settings screen: centered, at most 600 dp wide, scrollable.
 */
@Composable
private fun ColumnScope.settingsScreenContentModifier(): Modifier =
    Modifier
        .widthIn(max = 600.dp)
        .align(Alignment.CenterHorizontally)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp)

/**
 * Shared scaffold of the settings screens: back handling, header, scrollable content.
 */
@Composable
private fun SettingsScreenScaffold(
    inSheet: Boolean = false,
    title: String,
    onBack: () -> Unit,
    onCloseSheet: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalNoxColors.current
    if (!inSheet) {
        BackHandler { onBack() }
    }
    Column(modifier = settingsScreenOuterModifier(inSheet, colors.background)) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = title,
            onBack = onBack,
            onCloseSheet = onCloseSheet,
        )
        Column(modifier = settingsScreenContentModifier()) {
            content()
        }
    }
}

/**
 * On/off label for a boolean site config value.
 */
private fun onOffLabel(checked: Boolean): String =
    if (checked) {
        "On"
    } else {
        "Off"
    }

/**
 * Allowed/blocked label for a boolean site config value.
 */
private fun allowedLabel(checked: Boolean): String =
    if (checked) {
        PERMISSION_LABEL_ALLOWED
    } else {
        PERMISSION_LABEL_BLOCKED
    }

/**
 * Next value when cycling a string through a list of modes.
 */
private fun nextMode(current: String, modes: List<String>): String = modes[(modes.indexOf(current) + 1) % modes.size]

private val SITE_CONFIG_TEXT_SIZES =
    listOf(TEXT_SIZE_100_PERCENT, TEXT_SIZE_90_PERCENT, TEXT_SIZE_110_PERCENT, TEXT_SIZE_125_PERCENT)
private val SITE_CONFIG_COOKIE_MODES =
    listOf("Allowed, except third party", PERMISSION_LABEL_BLOCKED, PERMISSION_LABEL_ALLOWED)
private val SITE_CONFIG_ASK_MODES = listOf("Ask first", PERMISSION_LABEL_ALLOWED, PERMISSION_LABEL_BLOCKED)

/**
 * Next text size when cycling through the site config text sizes.
 */
private fun nextTextSize(currentPercent: Int): Int =
    SITE_CONFIG_TEXT_SIZES[(SITE_CONFIG_TEXT_SIZES.indexOf(currentPercent) + 1) % SITE_CONFIG_TEXT_SIZES.size]

/**
 * Actions of the site config screen: opening the user-agent picker and updating the config.
 */
private data class SiteConfigActions(
    val onOpenUserAgent: () -> Unit = {},
    val onUpdateSiteConfig: ((SiteConfig) -> SiteConfig) -> Unit = {},
)

/**
 * Value row of a settings screen: title, value, and an optional tap action.
 */
@Composable
private fun SettingsValueRow(
    title: String,
    value: String,
    onClick: (() -> Unit)? = null,
    showChevron: Boolean = true,
) {
    NoxRowItem(title = title, value = value, onClick = onClick, showChevron = showChevron)
}

/**
 * Subtitle of the enable tab bar row.
 */
private fun tabBarSubtitle(enabled: Boolean): String =
    if (enabled) {
        "Bilah tab tampil di layar Browser"
    } else {
        "Mati"
    }

/**
 * Toggle row of a settings screen: title with an on/off switch.
 */
@Composable
private fun SettingsToggleRow(
    title: String,
    checked: Boolean,
    onToggle: () -> Unit,
    icon: ImageVector? = null,
    subtitle: String? = null,
    testTag: String? = null,
) {
    NoxRowItem(
        title = title,
        subtitle = subtitle,
        leadingIcon = icon,
        showChevron = false,
        onClick = onToggle,
        trailing = {
            NoxToggleSwitch(
                checked = checked,
                onCheckedChange = { onToggle() },
            )
        },
        modifier =
            if (testTag != null) {
                Modifier.testTag(testTag)
            } else {
                Modifier
            },
    )
}

/**
 * Intro text of the site config screen.
 */
@Composable
private fun SiteConfigIntroText() {
    val colors = LocalNoxColors.current
    Text(
        text =
            "All sites — berlaku untuk semua situs kecuali " +
                "yang diatur per situs. Ketuk baris untuk mengganti nilai.",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.muted,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

/**
 * Text size and user-agent rows of the site config screen.
 */
@Composable
private fun SiteConfigTextSizeRows(
    siteConfig: SiteConfig,
    userAgentName: String,
    actions: SiteConfigActions,
) {
    val updateConfig = actions.onUpdateSiteConfig
    SiteConfigIntroText()
    NoxRowItem(
        title = stringResource(R.string.settings_text_size),
        value = "${siteConfig.textSizePercent}%",
        onClick = {
            updateConfig { it.copy(textSizePercent = nextTextSize(it.textSizePercent)) }
        },
    )
    SettingsValueRow(title = "User-agent", value = userAgentName, onClick = actions.onOpenUserAgent)
}

/**
 * Display toggle rows of the site config screen: desktop site, images, JavaScript.
 */
@Composable
private fun SiteConfigDisplayRows(siteConfig: SiteConfig, actions: SiteConfigActions) {
    val updateConfig = actions.onUpdateSiteConfig
    SettingsValueRow(
        title = "Desktop site",
        value = onOffLabel(siteConfig.desktopSite),
        onClick = { updateConfig { it.copy(desktopSite = !it.desktopSite) } },
    )
    SettingsValueRow(
        title = "Images",
        value = allowedLabel(siteConfig.imagesAllowed),
        onClick = { updateConfig { it.copy(imagesAllowed = !it.imagesAllowed) } },
    )
    SettingsValueRow(
        title = "JavaScript",
        value = allowedLabel(siteConfig.javascriptAllowed),
        onClick = { updateConfig { it.copy(javascriptAllowed = !it.javascriptAllowed) } },
    )
}

/**
 * Text and display rows of the site config screen.
 */
@Composable
private fun SiteConfigTextRows(
    siteConfig: SiteConfig,
    userAgentName: String,
    actions: SiteConfigActions,
) {
    SiteConfigTextSizeRows(siteConfig = siteConfig, userAgentName = userAgentName, actions = actions)
    SiteConfigDisplayRows(siteConfig = siteConfig, actions = actions)
}

/**
 * Cookie, pop-up, and ad blocking rows of the site config screen.
 */
@Composable
private fun SiteConfigCookieRows(siteConfig: SiteConfig, actions: SiteConfigActions) {
    val updateConfig = actions.onUpdateSiteConfig
    SettingsValueRow(
        title = "Cookies",
        value = siteConfig.cookiesMode,
        onClick = { updateConfig { it.copy(cookiesMode = nextMode(it.cookiesMode, SITE_CONFIG_COOKIE_MODES)) } },
    )
    SettingsValueRow(
        title = "Pop-ups",
        value = siteConfig.popupsMode,
        onClick = { updateConfig { it.copy(popupsMode = nextMode(it.popupsMode, SITE_CONFIG_ASK_MODES)) } },
    )
    SettingsValueRow(
        title = "Ad blocking",
        value = onOffLabel(siteConfig.adBlocking),
        onClick = { updateConfig { it.copy(adBlocking = !it.adBlocking) } },
    )
}

/**
 * Clipboard and open-app rows of the site config screen.
 */
@Composable
private fun SiteConfigClipboardRows(siteConfig: SiteConfig, actions: SiteConfigActions) {
    val updateConfig = actions.onUpdateSiteConfig
    SettingsValueRow(
        title = "Clipboard",
        value = allowedLabel(siteConfig.clipboardAllowed),
        onClick = { updateConfig { it.copy(clipboardAllowed = !it.clipboardAllowed) } },
    )
    SettingsValueRow(
        title = "Open app",
        value = siteConfig.openAppMode,
        onClick = { updateConfig { it.copy(openAppMode = nextMode(it.openAppMode, SITE_CONFIG_ASK_MODES)) } },
    )
}

/**
 * Privacy rows of the site config screen.
 */
@Composable
private fun SiteConfigPrivacyRows(siteConfig: SiteConfig, actions: SiteConfigActions) {
    SiteConfigCookieRows(siteConfig = siteConfig, actions = actions)
    SiteConfigClipboardRows(siteConfig = siteConfig, actions = actions)
}

/**
 * Device permission rows of the site config screen: location, camera, microphone.
 */
@Composable
private fun SiteConfigDevicePermissionRows(siteConfig: SiteConfig, actions: SiteConfigActions) {
    val updateConfig = actions.onUpdateSiteConfig
    SettingsValueRow(
        title = "Location",
        value = allowedLabel(siteConfig.locationAllowed),
        onClick = { updateConfig { it.copy(locationAllowed = !it.locationAllowed) } },
    )
    SettingsValueRow(
        title = "Camera",
        value = allowedLabel(siteConfig.cameraAllowed),
        onClick = { updateConfig { it.copy(cameraAllowed = !it.cameraAllowed) } },
    )
    SettingsValueRow(
        title = "Microphone",
        value = allowedLabel(siteConfig.microphoneAllowed),
        onClick = { updateConfig { it.copy(microphoneAllowed = !it.microphoneAllowed) } },
    )
}

/**
 * Page behaviour permission rows of the site config screen.
 */
@Composable
private fun SiteConfigPagePermissionRows(siteConfig: SiteConfig, actions: SiteConfigActions) {
    val updateConfig = actions.onUpdateSiteConfig
    SettingsValueRow(
        title = "Page redirection",
        value = siteConfig.pageRedirectionMode,
        onClick = {
            updateConfig { it.copy(pageRedirectionMode = nextMode(it.pageRedirectionMode, SITE_CONFIG_ASK_MODES)) }
        },
    )
    SettingsValueRow(
        title = "Vibrate",
        value = allowedLabel(siteConfig.vibrateAllowed),
        onClick = { updateConfig { it.copy(vibrateAllowed = !it.vibrateAllowed) } },
    )
    SettingsValueRow(
        title = "Go back without reloading",
        value = onOffLabel(siteConfig.goBackWithoutReloading),
        onClick = { updateConfig { it.copy(goBackWithoutReloading = !it.goBackWithoutReloading) } },
    )
}

/**
 * Permission rows of the site config screen.
 */
@Composable
private fun SiteConfigPermissionRows(siteConfig: SiteConfig, actions: SiteConfigActions) {
    SiteConfigDevicePermissionRows(siteConfig = siteConfig, actions = actions)
    SiteConfigPagePermissionRows(siteConfig = siteConfig, actions = actions)
}

/**
 * Preference actions of the settings panel body.
 */
private data class PreferenceActions(
    val onOpenTheme: () -> Unit = {},
    val onToggleFollowSystemDark: () -> Unit = {},
    val onToggleShowImages: () -> Unit = {},
    val onToggleSearchSuggestions: () -> Unit = {},
    val onToggleUndoCloseTab: () -> Unit = {},
)

/**
 * Storage actions of the settings panel body.
 */
private data class StorageActions(
    val onClearCache: () -> Unit = {},
    val onOpenClearData: () -> Unit = {},
    val onOpenPrivacy: () -> Unit = {},
    val onOpenPasswordManager: () -> Unit = {},
    val onToggleClearOnExit: () -> Unit = {},
)

/**
 * Browser actions of the settings panel body.
 */
private data class BrowserActions(
    val onOpenSearchEngine: () -> Unit = {},
    val onOpenHomepage: () -> Unit = {},
    val onOpenUserAgent: () -> Unit = {},
    val onOpenSiteConfig: () -> Unit = {},
    val onOpenReaderMode: () -> Unit = {},
)

/**
 * Interface actions of the settings panel body.
 */
private data class InterfaceActions(
    val onOpenToolbars: () -> Unit = {},
    val onOpenCustomization: () -> Unit = {},
    val onOpenCustomizeMenu: () -> Unit = {},
    val onOpenCustomizeContext: () -> Unit = {},
)

/**
 * System actions of the settings panel body.
 */
private data class SystemActions(
    val onOpenDownloadManager: () -> Unit = {},
    val onOpenDownloadLocation: () -> Unit = {},
    val onOpenVideoPlayer: () -> Unit = {},
    val onOpenDns: () -> Unit = {},
    val onOpenProxy: () -> Unit = {},
)

/**
 * More system actions of the settings panel body.
 */
private data class SystemMoreActions(
    val onOpenAdvanced: () -> Unit = {},
    val onOpenLanguage: () -> Unit = {},
    val onOpenOrientation: () -> Unit = {},
    val onOpenFont: () -> Unit = {},
    val onOpenAbout: () -> Unit = {},
)

/**
 * Grouped actions of the settings panel body.
 */
private data class SettingsPanelActions(
    val preference: PreferenceActions = PreferenceActions(),
    val storage: StorageActions = StorageActions(),
    val browser: BrowserActions = BrowserActions(),
    val interfaceActions: InterfaceActions = InterfaceActions(),
    val system: SystemActions = SystemActions(),
    val systemMore: SystemMoreActions = SystemMoreActions(),
)

/**
 * Preference actions bundle of the settings panel body.
 */
private fun preferenceActions(actions: SettingsScreenActions): PreferenceActions =
    PreferenceActions(
        onOpenTheme = actions.onOpenTheme,
        onToggleFollowSystemDark = actions.onToggleFollowSystemDark,
        onToggleShowImages = actions.onToggleShowImages,
        onToggleSearchSuggestions = actions.onToggleSearchSuggestions,
        onToggleUndoCloseTab = actions.onToggleUndoCloseTab,
    )

/**
 * Storage actions bundle of the settings panel body.
 */
private fun storageActions(actions: SettingsScreenActions): StorageActions =
    StorageActions(
        onClearCache = actions.onClearCache,
        onOpenClearData = actions.onOpenClearData,
        onOpenPrivacy = actions.onOpenPrivacy,
        onOpenPasswordManager = actions.onOpenPasswordManager,
        onToggleClearOnExit = actions.onToggleClearOnExit,
    )

/**
 * Browser actions bundle of the settings panel body.
 */
private fun browserActions(actions: SettingsScreenActions): BrowserActions =
    BrowserActions(
        onOpenSearchEngine = actions.onOpenSearchEngine,
        onOpenHomepage = actions.onOpenHomepage,
        onOpenUserAgent = actions.onOpenUserAgent,
        onOpenSiteConfig = actions.onOpenSiteConfig,
        onOpenReaderMode = actions.onOpenReaderMode,
    )

/**
 * Interface actions bundle of the settings panel body.
 */
private fun interfaceActions(actions: SettingsScreenActions): InterfaceActions =
    InterfaceActions(
        onOpenToolbars = actions.onOpenToolbars,
        onOpenCustomization = actions.onOpenCustomization,
        onOpenCustomizeMenu = actions.onOpenCustomizeMenu,
        onOpenCustomizeContext = actions.onOpenCustomizeContext,
    )

/**
 * System actions bundle of the settings panel body.
 */
private fun systemActions(actions: SettingsScreenActions): SystemActions =
    SystemActions(
        onOpenDownloadManager = actions.onOpenDownloadManager,
        onOpenDownloadLocation = actions.onOpenDownloadLocation,
        onOpenVideoPlayer = actions.onOpenVideoPlayer,
        onOpenDns = actions.onOpenDns,
        onOpenProxy = actions.onOpenProxy,
    )

/**
 * More system actions bundle of the settings panel body.
 */
private fun systemMoreActions(actions: SettingsScreenActions): SystemMoreActions =
    SystemMoreActions(
        onOpenAdvanced = actions.onOpenAdvanced,
        onOpenLanguage = actions.onOpenLanguage,
        onOpenOrientation = actions.onOpenOrientation,
        onOpenFont = actions.onOpenFont,
        onOpenAbout = actions.onOpenAbout,
    )

/**
 * Groups the screen actions into the bundles used by the settings panel body.
 */
private fun settingsPanelActions(actions: SettingsScreenActions): SettingsPanelActions =
    SettingsPanelActions(
        preference = preferenceActions(actions = actions),
        storage = storageActions(actions = actions),
        browser = browserActions(actions = actions),
        interfaceActions = interfaceActions(actions = actions),
        system = systemActions(actions = actions),
        systemMore = systemMoreActions(actions = actions),
    )

/**
 * Displayed value of the theme entry: dark or light.
 */
private fun themeEntryValue(settings: NoxSettings): String =
    if (settings.nightMode) {
        "Dark"
    } else {
        "Light"
    }

/**
 * Theme and follow-system entries of the preferences section.
 */
private fun preferenceThemeDisplayEntries(settings: NoxSettings, actions: PreferenceActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "theme",
            icon = Icons.Outlined.Palette,
            title = "Theme",
            value = themeEntryValue(settings = settings),
            keywords = "dark mode dynamic color blur tema gelap malam",
            testTag = "setting_theme",
            onClick = actions.onOpenTheme,
        ),
        SettingEntry(
            id = "follow_system_dark",
            icon = Icons.Outlined.AutoAwesome,
            title = "Follow system theme",
            keywords = "automatic dark mode tema sistem",
            testTag = "setting_follow_system_dark_toggle",
            toggleChecked = settings.followSystemDarkMode,
            onToggle = actions.onToggleFollowSystemDark,
        ),
    )

/**
 * Image and search suggestion entries of the preferences section.
 */
private fun preferenceThemeToggleEntries(settings: NoxSettings, actions: PreferenceActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "show_images",
            icon = Icons.Outlined.Image,
            title = "Show images",
            keywords = "data saver hemat kuota gambar",
            testTag = "setting_show_images_toggle",
            toggleChecked = settings.showImages,
            onToggle = actions.onToggleShowImages,
        ),
        SettingEntry(
            id = "search_suggestions",
            icon = Icons.Outlined.Search,
            title = "Search suggestions",
            keywords = "history open tabs saran pencarian",
            testTag = "setting_search_suggestions_toggle",
            toggleChecked = settings.searchSuggestionsEnabled,
            onToggle = actions.onToggleSearchSuggestions,
        ),
    )

/**
 * Theme and toggle entries of the preferences section.
 */
private fun preferenceThemeEntries(settings: NoxSettings, actions: PreferenceActions): List<SettingEntry> =
    (
        preferenceThemeDisplayEntries(settings = settings, actions = actions) +
            preferenceThemeToggleEntries(settings = settings, actions = actions)
    ).map { it.copy(section = "Preferences") }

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
            title = "Go back/forward without reloading",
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
private fun preferenceTabEntries(
    settings: NoxSettings,
    preference: PreferenceActions,
    storage: StorageActions,
): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "undo_close_tab",
            icon = Icons.Outlined.History,
            title = "Show toast to undo closing tab",
            keywords = "reopen tab batal tutup",
            testTag = "setting_undo_close_tab_toggle",
            toggleChecked = settings.showUndoCloseTabToast,
            onToggle = preference.onToggleUndoCloseTab,
        ),
        SettingEntry(
            id = "clear_on_exit",
            icon = Icons.Outlined.DeleteSweep,
            title = "Clear data on exit",
            keywords = "hapus data saat keluar",
            testTag = "setting_clear_on_exit_toggle",
            toggleChecked = settings.clearDataOnExitEnabled,
            onToggle = storage.onToggleClearOnExit,
        ),
    )

/**
 * Data entries of the preferences section.
 */
@Composable
private fun preferenceDataEntries(
    settings: NoxSettings,
    preference: PreferenceActions,
    storage: StorageActions,
): List<SettingEntry> =
    (
        preferenceNavigationEntries(settings = settings) +
            preferenceTabEntries(settings = settings, preference = preference, storage = storage)
    ).map { it.copy(section = "Preferences") }

/**
 * Displayed value of the sync and backup entry: configured or nothing.
 */
private fun syncBackupValue(settings: NoxSettings): String? =
    if (settings.webDavSync.serverUrl.isNotBlank()) {
        "Configured"
    } else {
        null
    }

/**
 * Cache clearing entries of the storage section.
 */
private fun storageClearEntries(cacheSizeMb: Double, actions: StorageActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "clear_cache",
            icon = Icons.Outlined.Cached,
            title = "Clear cache",
            value = String.format(Locale.US, "%.2f MB", cacheSizeMb),
            keywords = "storage bersihkan tembolok",
            testTag = "setting_clear_cache",
            onClick = actions.onClearCache,
        ),
        SettingEntry(
            id = "clear_data",
            icon = Icons.Outlined.DeleteOutline,
            title = "Clear data",
            keywords = "history cookies form storage hapus",
            testTag = "setting_clear_data",
            onClick = actions.onOpenClearData,
        ),
    )

/**
 * Privacy and sync entries of the storage section.
 */
@Composable
private fun storagePrivacyEntries(settings: NoxSettings, actions: StorageActions): List<SettingEntry> {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    return listOf(
        SettingEntry(
            id = "privacy",
            icon = Icons.Outlined.Shield,
            title = "Privacy",
            keywords = "privasi tracking do not track",
            testTag = "setting_privacy",
            onClick = actions.onOpenPrivacy,
        ),
        SettingEntry(
            id = "sync_backup",
            icon = Icons.Outlined.Cached,
            title = "Sync & backup (WebDAV)",
            value = syncBackupValue(settings = settings),
            keywords = "webdav export import json cadangkan sinkronisasi",
            testTag = "setting_sync_backup",
            onClick = ext.actions.onOpenWebDavSync,
        ),
    )
}

/**
 * Cache entries of the storage section.
 */
@Composable
private fun storageCacheEntries(
    settings: NoxSettings,
    cacheSizeMb: Double,
    actions: StorageActions,
): List<SettingEntry> =
    (
        storageClearEntries(cacheSizeMb = cacheSizeMb, actions = actions) +
            storagePrivacyEntries(settings = settings, actions = actions)
    ).map { it.copy(section = "Storage & privacy") }

/**
 * Displayed value of the password manager entry: saved count or nothing.
 */
@Composable
private fun passwordManagerValue(): String? =
    com.onlasdan.nox.ui.state.LocalExtendedFeatures.current.state.savedPasswords.size
        .takeIf { it > 0 }
        ?.toString()

/**
 * Displayed value of the ad blocking entry: blocked count or off.
 */
@Composable
private fun adBlockingValue(settings: NoxSettings): String {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    return if (settings.adBlockingEnabled) {
        "${ext.state.blockedSessionCount} blocked"
    } else {
        "Off"
    }
}

/**
 * Displayed value of the scripts entry: active count or off.
 */
@Composable
private fun scriptsValue(settings: NoxSettings): String {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    return if (settings.scriptsEnabled) {
        "${ext.state.userScripts.count { it.enabled }} aktif"
    } else {
        "Off"
    }
}

/**
 * Password manager and ad blocking entries of the storage section.
 */
@Composable
private fun storagePasswordEntries(settings: NoxSettings, actions: StorageActions): List<SettingEntry> {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    return listOf(
        SettingEntry(
            id = "password_manager",
            icon = Icons.Outlined.Lock,
            title = "Password manager",
            value = passwordManagerValue(),
            keywords = "sandi kata sandi login vault",
            testTag = "setting_password_manager",
            onClick = actions.onOpenPasswordManager,
        ),
        SettingEntry(
            id = "ad_blocking",
            icon = Icons.Outlined.Block,
            title = "Ad blocking",
            value = adBlockingValue(settings = settings),
            keywords = "adblock iklan filter abp",
            testTag = "setting_ad_block",
            onClick = ext.actions.onOpenAdBlocking,
        ),
    )
}

/**
 * Scripts entry of the storage section.
 */
@Composable
private fun storageScriptsEntry(settings: NoxSettings): List<SettingEntry> {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    return listOf(
        SettingEntry(
            id = "scripts",
            icon = Icons.Outlined.Build,
            title = "Scripts",
            value = scriptsValue(settings = settings),
            keywords = "userscript javascript custom js",
            testTag = "setting_scripts",
            onClick = ext.actions.onOpenScripts,
        ),
    )
}

/**
 * Security entries of the storage section.
 */
@Composable
private fun storageSecurityEntries(settings: NoxSettings, actions: StorageActions): List<SettingEntry> =
    (
        storagePasswordEntries(settings = settings, actions = actions) +
            storageScriptsEntry(settings = settings)
    ).map { it.copy(section = "Storage & privacy") }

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
private fun browserSearchEntries(settings: NoxSettings, actions: BrowserActions): List<SettingEntry> =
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
private fun browserCustomizeEntries(settings: NoxSettings, interfaceActions: InterfaceActions): List<SettingEntry> =
    (
        browserToolbarEntries(settings = settings, interfaceActions = interfaceActions) +
            browserDisplayEntries(settings = settings) +
            browserCustomizationEntry(interfaceActions = interfaceActions)
    ).map { it.copy(section = SETTINGS_SECTION_BROWSER_INTERFACE) }

/**
 * Menu customization entries of the browser section.
 */
private fun browserMenuEntries(settings: NoxSettings, actions: InterfaceActions): List<SettingEntry> =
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

/**
 * DNS provider label of the settings panel.
 */
private fun dnsProviderLabel(settings: NoxSettings): String =
    if (settings.dnsProvider == DnsProviderMode.SYSTEM) {
        "System"
    } else {
        settings.dnsProvider.displayName
    }

/**
 * Proxy label of the settings panel.
 */
private fun proxyLabel(settings: NoxSettings): String =
    if (settings.proxyEnabled && settings.proxyHost.isNotBlank()) {
        "${settings.proxyHost}:${settings.proxyPort}"
    } else {
        "Off"
    }

/**
 * Download manager and location entries of the downloads section.
 */
private fun systemDownloadManagerEntries(settings: NoxSettings, actions: SystemActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "download_manager",
            icon = Icons.Outlined.Download,
            title = "Download manager",
            value = settings.downloadManager,
            testTag = "setting_download_manager",
            onClick = actions.onOpenDownloadManager,
        ),
        SettingEntry(
            id = "download_location",
            icon = Icons.Outlined.Folder,
            title = "Download location",
            value = settings.downloadLocation,
            testTag = "setting_download_location",
            onClick = actions.onOpenDownloadLocation,
        ),
    )

/**
 * Video player and DNS entries of the downloads section.
 */
private fun systemMediaEntries(settings: NoxSettings, actions: SystemActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "video_player",
            icon = Icons.Outlined.PlayCircle,
            title = "External video player",
            value = settings.externalVideoPlayer,
            testTag = "setting_video_player",
            onClick = actions.onOpenVideoPlayer,
        ),
        SettingEntry(
            id = "dns",
            icon = Icons.Outlined.Dns,
            title = "Private DNS (DoH)",
            value = dnsProviderLabel(settings),
            keywords = "dns over https encrypted terenkripsi",
            testTag = "setting_dns",
            onClick = actions.onOpenDns,
        ),
    )

/**
 * Proxy entry of the downloads section.
 */
private fun systemProxyEntry(settings: NoxSettings, actions: SystemActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "proxy",
            icon = Icons.Outlined.Public,
            title = "In-app proxy",
            value = proxyLabel(settings),
            testTag = "setting_proxy",
            onClick = actions.onOpenProxy,
        ),
    )

/**
 * Download entries of the downloads section.
 */
private fun systemDownloadEntries(settings: NoxSettings, actions: SystemActions): List<SettingEntry> =
    (
        systemDownloadManagerEntries(settings = settings, actions = actions) +
            systemMediaEntries(settings = settings, actions = actions) +
            systemProxyEntry(settings = settings, actions = actions)
    ).map { it.copy(section = "Downloads & system") }

/**
 * Advanced and language entries of the downloads section.
 */
private fun systemAdvancedEntries(settings: NoxSettings, actions: SystemMoreActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "advanced",
            icon = Icons.Outlined.Build,
            title = "Advanced",
            keywords = "lanjutan sniffer developer",
            testTag = "setting_advanced",
            onClick = actions.onOpenAdvanced,
        ),
        SettingEntry(
            id = "language",
            icon = Icons.Outlined.Language,
            title = "Language",
            value = settings.language,
            keywords = "bahasa",
            testTag = "setting_language",
            onClick = actions.onOpenLanguage,
        ),
    )

/**
 * Orientation and font entries of the downloads section.
 */
private fun systemAppearanceEntries(settings: NoxSettings, actions: SystemMoreActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "orientation",
            icon = Icons.Outlined.ScreenRotation,
            title = "Orientation",
            value = settings.orientation,
            keywords = "rotasi layar portrait landscape",
            testTag = "setting_orientation",
            onClick = actions.onOpenOrientation,
        ),
        SettingEntry(
            id = "font",
            icon = Icons.Outlined.TextFields,
            title = "Font",
            value = "${settings.fontChoice} · ${settings.uiFontScalePercent}%",
            keywords = "huruf typeface font size ui webpage text size ukuran teks",
            testTag = "setting_font",
            onClick = actions.onOpenFont,
        ),
    )

/**
 * General entries of the downloads section.
 */
private fun systemGeneralEntries(settings: NoxSettings, actions: SystemMoreActions): List<SettingEntry> =
    (
        systemAdvancedEntries(settings = settings, actions = actions) +
            systemAppearanceEntries(settings = settings, actions = actions)
    ).map { it.copy(section = "Downloads & system") }

/**
 * Entries of the about section.
 */
private fun aboutEntries(actions: SystemMoreActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "about",
            icon = Icons.Outlined.Info,
            title = "About",
            keywords = "nox browser tentang",
            testTag = "setting_about",
            onClick = actions.onOpenAbout,
        ),
        SettingEntry(
            id = "app_version",
            icon = Icons.Outlined.Verified,
            title = "App version",
            value = BuildConfig.VERSION_NAME,
            testTag = "setting_app_version",
            onClick = null,
        ),
    ).map { it.copy(section = "About") }

/**
 * Entries of the settings panel filtered by the search query.
 */
@Composable
private fun rememberFilteredEntries(entries: List<SettingEntry>, query: String): List<SettingEntry> =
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
private fun rememberGroupedSections(filtered: List<SettingEntry>, query: String): Map<String, List<SettingEntry>> =
    remember(filtered, query) {
        if (query.isBlank()) {
            filtered.groupBy { it.section }
        } else {
            mapOf("" to filtered)
        }
    }

/**
 * Search state of the settings panel body.
 */
private data class SettingsSearchState(
    val query: String,
    val filtered: List<SettingEntry>,
    val entries: List<SettingEntry>,
)

/**
 * Result count shown in the settings search field while filtering.
 */
@Composable
private fun SettingsSearchCount(filteredCount: Int, totalCount: Int) {
    val colors = LocalNoxColors.current
    Text(
        text = "$filteredCount/$totalCount",
        color =
            if (filteredCount > 0) {
                colors.accentLabel
            } else {
                colors.muted
            },
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

/**
 * Trailing content of the settings search field: the result count while filtering.
 */
@Composable
private fun settingsSearchTrailingContent(state: SettingsSearchState): (@Composable () -> Unit)? =
    if (state.query.isNotBlank()) {
        { SettingsSearchCount(filteredCount = state.filtered.size, totalCount = state.entries.size) }
    } else {
        null
    }

/**
 * Border color of the settings search field: accent while filtering.
 */
@Composable
private fun settingsSearchBorderColor(isFiltering: Boolean): Color {
    val colors = LocalNoxColors.current
    return if (isFiltering) {
        colors.accent
    } else {
        colors.hairline
    }
}

/**
 * Icon tint of the settings search field: accent label while filtering.
 */
@Composable
private fun settingsSearchIconTint(isFiltering: Boolean): Color {
    val colors = LocalNoxColors.current
    return if (isFiltering) {
        colors.accentLabel
    } else {
        colors.muted
    }
}

/**
 * Search field of the settings panel body.
 */
@Composable
private fun SettingsSearchField(state: SettingsSearchState, onQueryChange: (String) -> Unit) {
    val colors = LocalNoxColors.current
    val isFiltering = state.query.isNotBlank()
    val borderColor = settingsSearchBorderColor(isFiltering = isFiltering)
    val iconTint = settingsSearchIconTint(isFiltering = isFiltering)
    val trailingContent = settingsSearchTrailingContent(state = state)
    NoxSearchField(
        query = state.query,
        onQueryChange = onQueryChange,
        placeholder = "Cari pengaturan…",
        inputTestTag = "settings_search_input",
        clearTestTag = "settings_search_clear_button",
        clearContentDescription = "Hapus pencarian",
        containerColor = colors.softSurface,
        borderColor = borderColor,
        textColor = colors.ink,
        mutedColor = colors.muted,
        iconTint = iconTint,
        cursorColor = colors.accent,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        trailingContent = trailingContent,
    )
}

/**
 * Toggle row of the settings entries list.
 */
@Composable
private fun SettingsToggleEntryRow(
    entry: SettingEntry,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val colors = LocalNoxColors.current
    val focusManager = LocalFocusManager.current
    val onToggleClick = {
        focusManager.clearFocus()
        onToggle()
    }
    NoxRowItem(
        title = entry.title,
        subtitle = entry.subtitle,
        leadingIcon = entry.icon,
        showChevron = false,
        onClick = onToggleClick,
        trailing = {
            NoxToggleSwitch(checked = checked, onCheckedChange = { onToggleClick() }, colors = colors)
        },
        modifier = Modifier.testTag(entry.testTag),
        colors = colors,
    )
}

/**
 * Navigation row of the settings entries list.
 */
@Composable
private fun SettingsNavEntryRow(entry: SettingEntry) {
    val focusManager = LocalFocusManager.current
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
        colors = LocalNoxColors.current,
    )
}

/**
 * Header item of one settings section in the entries list.
 */
private fun LazyListScope.settingsSectionHeader(sectionTitle: String) {
    item(key = "section_$sectionTitle", contentType = "section_header") {
        Text(
            text = sectionTitle,
            style = MaterialTheme.typography.labelSmall,
            color = LocalNoxColors.current.muted,
            letterSpacing = 0.8.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
        )
    }
}

/**
 * One settings section in the entries list: header plus its rows.
 */
private fun LazyListScope.settingsSection(sectionTitle: String, sectionEntries: List<SettingEntry>) {
    if (sectionTitle.isNotBlank()) {
        settingsSectionHeader(sectionTitle = sectionTitle)
    }
    items(
        items = sectionEntries,
        key = { it.id },
        contentType = {
            if (it.toggleChecked != null && it.onToggle != null) {
                "setting_toggle"
            } else {
                "setting_nav"
            }
        },
    ) { entry ->
        val toggleChecked = entry.toggleChecked
        val onToggle = entry.onToggle
        if (toggleChecked != null && onToggle != null) {
            SettingsToggleEntryRow(entry = entry, checked = toggleChecked, onToggle = onToggle)
        } else {
            SettingsNavEntryRow(entry = entry)
        }
    }
}

/**
 * Entries list of the settings panel body: empty state or grouped sections.
 */
@Composable
private fun ColumnScope.SettingsEntriesList(
    filtered: List<SettingEntry>,
    groupedSections: Map<String, List<SettingEntry>>,
) {
    LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth().testTag("settings_lazy_column"),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        if (filtered.isEmpty()) {
            item(key = "empty_search") {
                Text(
                    text = stringResource(R.string.settings_no_results),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalNoxColors.current.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                )
            }
        } else {
            groupedSections.forEach { (sectionTitle, sectionEntries) ->
                settingsSection(sectionTitle = sectionTitle, sectionEntries = sectionEntries)
            }
        }
    }
}

/**
 * Padding of the settings panel header.
 */
private fun settingsPanelHeaderPadding(showBackButton: Boolean): PaddingValues =
    PaddingValues(
        start =
            if (showBackButton) {
                8.dp
            } else {
                16.dp
            },
        end = 16.dp,
        top = 4.dp,
        bottom = 8.dp,
    )

/**
 * Back button of the settings panel header.
 */
@Composable
private fun SettingsPanelBackButton(onBack: () -> Unit) {
    val colors = LocalNoxColors.current
    IconButton(
        onClick = onBack,
        modifier = Modifier.size(48.dp).testTag("settings_pill_back_button"),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = "Kembali ke Menu",
            tint = colors.ink,
        )
    }
}

/**
 * Header of the settings panel: back button, title, and section label.
 */
@Composable
private fun SettingsPanelHeader(showBackButton: Boolean, onBack: () -> Unit) {
    val colors = LocalNoxColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(settingsPanelHeaderPadding(showBackButton)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showBackButton) {
            SettingsPanelBackButton(onBack = onBack)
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
}

/**
 * Shapes of a reader theme button by its position in the group.
 */
@Composable
private fun readerThemeButtonShapes(index: Int, lastIndex: Int): ToggleButtonShapes =
    when (index) {
        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
        lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
    }

/**
 * Label of a reader theme button.
 */
@Composable
private fun ReaderThemeButtonLabel(theme: ReaderTheme, selected: Boolean) {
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

/**
 * Position and theme of a reader theme button.
 */
private data class ReaderThemeButtonConfig(
    val index: Int,
    val lastIndex: Int,
    val theme: ReaderTheme,
)

/**
 * One reader theme button in the theme group.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RowScope.ReaderThemeButton(
    config: ReaderThemeButtonConfig,
    selected: Boolean,
    onSelectTheme: (ReaderTheme) -> Unit,
) {
    val colors = LocalNoxColors.current
    ToggleButton(
        checked = selected,
        onCheckedChange = { onSelectTheme(config.theme) },
        shapes = readerThemeButtonShapes(index = config.index, lastIndex = config.lastIndex),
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
                .testTag("reader_theme_${config.theme.displayName}"),
    ) {
        ReaderThemeButtonLabel(theme = config.theme, selected = selected)
    }
}

/**
 * Theme button group of the reader mode screen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReaderThemeButtons(settings: NoxSettings, onSelectTheme: (ReaderTheme) -> Unit) {
    val readerThemes = ReaderTheme.entries
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        readerThemes.forEachIndexed { index, theme ->
            ReaderThemeButton(
                config = ReaderThemeButtonConfig(index = index, lastIndex = readerThemes.lastIndex, theme = theme),
                selected = settings.readerTheme == theme,
                onSelectTheme = onSelectTheme,
            )
        }
    }
}

/**
 * Appearance section header of the reader mode screen.
 */
@Composable
private fun ReaderAppearanceHeader() {
    val colors = LocalNoxColors.current
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        stringResource(R.string.settings_reader_appearance),
        style = MaterialTheme.typography.bodyLarge,
        color = colors.ink,
    )
    Spacer(modifier = Modifier.height(12.dp))
}

/**
 * Title and range labels of the reader text size header.
 */
@Composable
private fun RowScope.ReaderTextSizeLabels() {
    val colors = LocalNoxColors.current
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
}

/**
 * Header of the reader text size section: title, range, and current value.
 */
@Composable
private fun ReaderTextSizeHeader(textSizeSp: Int) {
    val colors = LocalNoxColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ReaderTextSizeLabels()
        Text(
            text = "${textSizeSp}px",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
        )
    }
}

/**
 * Text size slider section of the reader mode screen.
 */
@Composable
private fun ReaderTextSizeSection(settings: NoxSettings, onTextSizeChange: (Int) -> Unit) {
    val colors = LocalNoxColors.current
    ReaderTextSizeHeader(textSizeSp = settings.readerTextSizeSp)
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
}

/**
 * Title text of the reader preview.
 */
@Composable
private fun ReaderPreviewTitle(settings: NoxSettings, previewTheme: ReaderTheme) {
    Text(
        text = "Less is more.",
        fontSize = (settings.readerTextSizeSp + PREVIEW_TITLE_FONT_SIZE_DELTA_SP).sp,
        fontWeight = FontWeight.Bold,
        color = Color(previewTheme.fgHex),
    )
}

/**
 * Body text of the reader preview.
 */
@Composable
private fun ReaderPreviewBody(settings: NoxSettings, previewTheme: ReaderTheme) {
    Text(
        text =
            "Pratinjau teks artikel dengan tema ${previewTheme.displayName} pada " +
                "${settings.readerTextSizeSp}px. Geser slider di atas untuk mengubah ukuran.",
        fontSize = settings.readerTextSizeSp.sp,
        lineHeight = (settings.readerTextSizeSp * PREVIEW_LINE_HEIGHT_FACTOR).sp,
        color = Color(previewTheme.fgHex),
    )
}

/**
 * Byline text of the reader preview.
 */
@Composable
private fun ReaderPreviewByline(settings: NoxSettings, previewTheme: ReaderTheme) {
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

/**
 * Article preview of the reader mode screen.
 */
@Composable
private fun ReaderPreview(settings: NoxSettings) {
    val colors = LocalNoxColors.current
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
            ReaderPreviewTitle(settings = settings, previewTheme = previewTheme)
            Spacer(modifier = Modifier.height(8.dp))
            ReaderPreviewBody(settings = settings, previewTheme = previewTheme)
            Spacer(modifier = Modifier.height(8.dp))
            ReaderPreviewByline(settings = settings, previewTheme = previewTheme)
        }
    }
}

/**
 * Subtitle of the custom reader CSS row.
 */
private fun readerCssSubtitle(customCss: String): String =
    if (customCss.isBlank()) {
        "Ketuk untuk menambah CSS kustom"
    } else {
        customCss.take(CSS_PREVIEW_MAX_CHARS)
    }

/**
 * Value of the custom reader CSS row.
 */
private fun readerCssValue(customCss: String): String =
    if (customCss.isBlank()) {
        "Default"
    } else {
        "Aktif"
    }

/**
 * Custom reader CSS row of the reader mode screen.
 */
@Composable
private fun ReaderCssRow(settings: NoxSettings, onShowDialog: () -> Unit) {
    NoxRowItem(
        title = "Custom reader CSS",
        subtitle = readerCssSubtitle(customCss = settings.readerCustomCss),
        value = readerCssValue(customCss = settings.readerCustomCss),
        onClick = onShowDialog,
    )
}

/**
 * Actions of the custom reader CSS dialog.
 */
private data class ReaderCssDialogActions(
    val onSave: (String) -> Unit = {},
    val onDismiss: () -> Unit = {},
)

/**
 * Text field of the custom reader CSS dialog.
 */
@Composable
private fun ReaderCssField(cssDraft: String, onCssDraftChange: (String) -> Unit) {
    OutlinedTextField(
        value = cssDraft,
        onValueChange = onCssDraftChange,
        placeholder = { Text("p { line-height: 1.8; text-align: justify; }") },
        minLines = 4,
        maxLines = 8,
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * Custom reader CSS dialog of the reader mode screen.
 */
@Composable
private fun ReaderCssDialog(
    cssDraft: String,
    onCssDraftChange: (String) -> Unit,
    actions: ReaderCssDialogActions,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = actions.onDismiss,
        title = { Text("Custom reader CSS") },
        text = {
            ReaderCssField(cssDraft = cssDraft, onCssDraftChange = onCssDraftChange)
        },
        confirmButton = {
            androidx.compose.material3.TextButton(
                onClick = { actions.onSave(cssDraft.trim()) },
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = actions.onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

/**
 * Custom reader CSS section of the reader mode screen: row plus its dialog.
 */
@Composable
private fun ReaderCssSection(settings: NoxSettings) {
    val extReader = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    var showCssDialog by remember { mutableStateOf(false) }
    var cssDraft by remember(settings.readerCustomCss) { mutableStateOf(settings.readerCustomCss) }
    ReaderCssRow(settings = settings, onShowDialog = { showCssDialog = true })
    if (showCssDialog) {
        ReaderCssDialog(
            cssDraft = cssDraft,
            onCssDraftChange = { cssDraft = it },
            actions =
                ReaderCssDialogActions(
                    onSave = { css ->
                        extReader.actions.onUpdateReaderCustomCss(css)
                        showCssDialog = false
                    },
                    onDismiss = { showCssDialog = false },
                ),
        )
    }
}

/**
 * Background color of a font family option.
 */
@Composable
private fun fontFamilyOptionBackground(selected: Boolean): Color {
    val colors = LocalNoxColors.current
    return if (selected) {
        colors.accentSoft
    } else {
        colors.surface
    }
}

/**
 * Border of a font family option.
 */
@Composable
private fun fontFamilyOptionBorder(selected: Boolean): BorderStroke {
    val colors = LocalNoxColors.current
    return BorderStroke(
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
    )
}

/**
 * Check mark of a selected font family option.
 */
@Composable
private fun FontFamilyOptionCheckIcon() {
    val colors = LocalNoxColors.current
    Icon(
        imageVector = Icons.Outlined.Verified,
        contentDescription = null,
        tint = colors.accentLabel,
        modifier = Modifier.size(18.dp),
    )
}

/**
 * Label of a font family option: name plus a check mark when selected.
 */
@Composable
private fun RowScope.FontFamilyOptionLabel(opt: String, selected: Boolean) {
    val colors = LocalNoxColors.current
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
        FontFamilyOptionCheckIcon()
    }
}

/**
 * One font family option row.
 */
@Composable
private fun FontFamilyOptionRow(
    opt: String,
    selected: Boolean,
    onSelect: (String) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("font_family_$opt").clickable { onSelect(opt) },
        shape = RoundedCornerShape(4.dp),
        color = fontFamilyOptionBackground(selected = selected),
        border = fontFamilyOptionBorder(selected = selected),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FontFamilyOptionLabel(opt = opt, selected = selected)
        }
    }
}

/**
 * Font family options of the font settings screen.
 */
@Composable
private fun FontFamilyOptions(
    settings: NoxSettings,
    fontOptions: List<String>,
    onSelectFontFamily: (String) -> Unit,
) {
    val colors = LocalNoxColors.current
    Text(
        text = "Font family",
        style = MaterialTheme.typography.bodyLarge,
        color = colors.muted,
        modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        fontOptions.forEach { opt ->
            FontFamilyOptionRow(opt = opt, selected = opt == settings.fontChoice, onSelect = onSelectFontFamily)
        }
    }
}

/**
 * Configuration of a font scale slider section.
 */
private data class FontScaleConfig(
    val title: String,
    val subtitle: String,
    val minPercent: Int,
    val maxPercent: Int,
    val testTag: String,
)

private val UI_FONT_SCALE_CONFIG =
    FontScaleConfig(
        "UI font size",
        "85–130%",
        MIN_UI_FONT_SCALE_PERCENT,
        MAX_UI_FONT_SCALE_PERCENT,
        "font_ui_scale_slider",
    )
private val WEB_FONT_SCALE_CONFIG =
    FontScaleConfig(
        "Webpage text size",
        "90–125%",
        MIN_WEB_TEXT_SIZE_PERCENT,
        MAX_WEB_TEXT_SIZE_PERCENT,
        "font_webpage_size_slider",
    )

/**
 * Header of a font scale slider section: title, range, and current value.
 */
@Composable
private fun FontScaleHeader(config: FontScaleConfig, scalePercent: Int) {
    val colors = LocalNoxColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(config.title, style = MaterialTheme.typography.bodyLarge, color = colors.ink)
            Text(config.subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.muted)
        }
        Text(
            text = "$scalePercent%",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.accentLabel,
        )
    }
}

/**
 * Font scale slider section of the font settings screen.
 */
@Composable
private fun FontScaleSection(
    config: FontScaleConfig,
    scalePercent: Int,
    onValueChange: (Int) -> Unit,
) {
    val colors = LocalNoxColors.current
    FontScaleHeader(config = config, scalePercent = scalePercent)
    Slider(
        value = scalePercent.toFloat(),
        onValueChange = {
            onValueChange(
                it.roundToInt().coerceIn(config.minPercent, config.maxPercent),
            )
        },
        valueRange = config.minPercent.toFloat()..config.maxPercent.toFloat(),
        colors =
            SliderDefaults.colors(
                thumbColor = colors.accentLabel,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.hairline,
                activeTickColor = colors.surface,
                inactiveTickColor = colors.muted,
            ),
        modifier = Modifier.testTag(config.testTag),
    )
}

/**
 * Displays the settings screen.
 */
@Composable
public fun SettingsScreen(state: SettingsScreenState, actions: SettingsScreenActions) {
    val colors = LocalNoxColors.current
    BackHandler { actions.onBack() }
    Column(
        modifier = Modifier.fillMaxSize().background(colors.background).navigationBarsPadding(),
    ) {
        NoxScreenHeader(
            title = stringResource(R.string.general_title),
            onBack = actions.onBack,
        )
        SettingsPanelBody(
            state = state,
            actions = actions,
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
    state: SettingsScreenState,
    actions: SettingsScreenActions,
    showBackButton: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        SettingsPanelHeader(showBackButton = showBackButton, onBack = onBack)

        SettingsPanelBody(
            state = state,
            actions = actions,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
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
    val section: String = "",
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
    state: SettingsScreenState,
    actions: SettingsScreenActions,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    val panelActions = settingsPanelActions(actions = actions)
    val entries =
        preferenceThemeEntries(state.settings, panelActions.preference) +
            preferenceDataEntries(state.settings, panelActions.preference, panelActions.storage) +
            storageCacheEntries(state.settings, state.cacheSizeMb, panelActions.storage) +
            storageSecurityEntries(state.settings, panelActions.storage) +
            browserSearchEntries(state.settings, panelActions.browser) +
            browserCustomizeEntries(state.settings, panelActions.interfaceActions) +
            browserMenuEntries(state.settings, panelActions.interfaceActions) +
            systemDownloadEntries(state.settings, panelActions.system) +
            systemGeneralEntries(state.settings, panelActions.systemMore) +
            aboutEntries(panelActions.systemMore)
    val filtered = rememberFilteredEntries(entries = entries, query = query)
    val groupedSections = rememberGroupedSections(filtered = filtered, query = query)
    NoxStandardMotionTheme {
        Column(modifier = modifier) {
            val searchState = SettingsSearchState(query = query, filtered = filtered, entries = entries)
            SettingsSearchField(state = searchState, onQueryChange = { query = it })
            SettingsEntriesList(filtered = filtered, groupedSections = groupedSections)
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
    val actions = SiteConfigActions(onOpenUserAgent = onOpenUserAgent, onUpdateSiteConfig = onUpdateSiteConfig)
    SettingsScreenScaffold(
        inSheet = inSheet,
        title = stringResource(R.string.site_config_title),
        onBack = onBack,
        onCloseSheet = onCloseSheet,
    ) {
        SiteConfigTextRows(siteConfig = siteConfig, userAgentName = userAgentName, actions = actions)
        SiteConfigPrivacyRows(siteConfig = siteConfig, actions = actions)
        SiteConfigPermissionRows(siteConfig = siteConfig, actions = actions)
        Spacer(modifier = Modifier.height(16.dp))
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
    SettingsScreenScaffold(
        inSheet = inSheet,
        title = stringResource(R.string.reader_mode_title),
        onBack = onBack,
        onCloseSheet = onCloseSheet,
    ) {
        SettingsToggleRow(
            title = "Require confirmation to show reader",
            checked = settings.readerRequireConfirmation,
            onToggle = onToggleConfirm,
        )
        ReaderAppearanceHeader()
        ReaderThemeButtons(settings = settings, onSelectTheme = onSelectTheme)
        Spacer(modifier = Modifier.height(16.dp))
        ReaderTextSizeSection(settings = settings, onTextSizeChange = onTextSizeChange)
        ReaderPreview(settings = settings)
        ReaderCssSection(settings = settings)
        Spacer(modifier = Modifier.height(16.dp))
    }
}

/**
 * UI mode and auto-hide rows of the toolbars screen.
 */
@Composable
private fun ToolbarsTopRows(settings: NoxSettings, onToggleAutoHide: () -> Unit) {
    SettingsValueRow(title = "Toolbar UI mode", value = settings.toolbarUiMode, showChevron = false)
    SettingsToggleRow(
        title = "Auto-hide toolbars",
        checked = settings.autoHideToolbars,
        onToggle = onToggleAutoHide,
        subtitle = "Scroll to hide/show",
    )
}

/**
 * Tab bar and URL field rows of the toolbars screen.
 */
@Composable
private fun ToolbarsMiddleRows(
    settings: NoxSettings,
    onToggleTabBar: () -> Unit,
    onCycleUrlFieldContent: () -> Unit,
) {
    SettingsToggleRow(
        title = "Enable tab bar",
        checked = settings.enableTabBar,
        onToggle = onToggleTabBar,
        subtitle = tabBarSubtitle(settings.enableTabBar),
    )
    SettingsValueRow(
        title = "URL field content",
        value = settings.urlFieldContent.label,
        onClick = onCycleUrlFieldContent,
    )
}

/**
 * Color mode row of the toolbars screen.
 */
@Composable
private fun ToolbarsColorModeRow(settings: NoxSettings, onToggleColorMode: () -> Unit) {
    SettingsToggleRow(
        title = "Color mode",
        checked = settings.colorModeAutoAdjust,
        onToggle = onToggleColorMode,
        subtitle = "Auto-adjust warna toolbar",
    )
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
    SettingsScreenScaffold(
        inSheet = inSheet,
        title = stringResource(R.string.toolbars_title),
        onBack = onBack,
        onCloseSheet = onCloseSheet,
    ) {
        ToolbarsTopRows(settings = settings, onToggleAutoHide = onToggleAutoHide)
        ToolbarsMiddleRows(
            settings = settings,
            onToggleTabBar = onToggleTabBar,
            onCycleUrlFieldContent = onCycleUrlFieldContent,
        )
        ToolbarsColorModeRow(settings = settings, onToggleColorMode = onToggleColorMode)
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
    SettingsScreenScaffold(
        inSheet = inSheet,
        title = stringResource(R.string.privacy_title),
        onBack = onBack,
        onCloseSheet = onCloseSheet,
    ) {
        SettingsToggleRow(title = "Do not track", checked = settings.privacy.doNotTrack, onToggle = onToggleDnt)
        SettingsToggleRow(title = "Disable WebRTC", checked = settings.privacy.disableWebRtc, onToggle = onToggleWebRtc)
        SettingsToggleRow(
            title = "Do not sell or share data",
            checked = settings.privacy.doNotSellOrShareData,
            onToggle = onToggleDoNotSell,
            subtitle = "Kirim sinyal Sec-GPC ke situs web",
        )
    }
}

/**
 * Toggle rows of the advanced screen.
 */
@Composable
private fun AdvancedToggleRows(settings: NoxSettings, onToggle: (String) -> Unit) {
    val adv = settings.advanced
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
        SettingsToggleRow(
            title = title,
            checked = checked,
            onToggle = { onToggle(key) },
            testTag = "advanced_toggle_$key",
        )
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
    SettingsScreenScaffold(
        inSheet = inSheet,
        title = stringResource(R.string.advanced_title),
        onBack = onBack,
        onCloseSheet = onCloseSheet,
    ) {
        AdvancedToggleRows(settings = settings, onToggle = onToggle)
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
    val fontOptions = remember { listOf("Plus Jakarta Sans", "JetBrains Mono", "System Default") }
    val uiScale = settings.uiFontScalePercent.coerceIn(MIN_UI_FONT_SCALE_PERCENT, MAX_UI_FONT_SCALE_PERCENT)
    val webScale = settings.siteConfig.textSizePercent.coerceIn(MIN_WEB_TEXT_SIZE_PERCENT, MAX_WEB_TEXT_SIZE_PERCENT)
    SettingsScreenScaffold(
        inSheet = inSheet,
        title = "Font",
        onBack = onBack,
        onCloseSheet = onCloseSheet,
    ) {
        FontFamilyOptions(settings = settings, fontOptions = fontOptions, onSelectFontFamily = onSelectFontFamily)
        Spacer(modifier = Modifier.height(16.dp))
        FontScaleSection(config = UI_FONT_SCALE_CONFIG, scalePercent = uiScale, onValueChange = onUiFontScaleChange)
        Spacer(modifier = Modifier.height(16.dp))
        FontScaleSection(
            config = WEB_FONT_SCALE_CONFIG,
            scalePercent = webScale,
            onValueChange = onWebpageTextSizeChange,
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
}

/**
 * Dark mode and dynamic color rows of the theme settings screen.
 */
@Composable
private fun ThemeModeRows(
    settings: NoxSettings,
    onToggleNightMode: () -> Unit,
    onToggleDynamicColor: () -> Unit,
) {
    SettingsToggleRow(
        title = "Dark mode",
        checked = settings.nightMode,
        onToggle = onToggleNightMode,
        icon = Icons.Outlined.DarkMode,
        testTag = "theme_dark_mode_toggle",
    )
    SettingsToggleRow(
        title = "Dynamic color",
        checked = settings.dynamicColorEnabled,
        onToggle = onToggleDynamicColor,
        icon = Icons.Outlined.Palette,
        testTag = "theme_dynamic_color_toggle",
    )
}

/**
 * Blur effect row of the theme settings screen.
 */
@Composable
private fun ThemeBlurRow(settings: NoxSettings, onToggleBlurEffect: () -> Unit) {
    SettingsToggleRow(
        title = "Efek blur",
        checked = settings.customization.backdropStyle == "Blur",
        onToggle = onToggleBlurEffect,
        icon = Icons.Outlined.BlurOn,
        testTag = "theme_blur_effect_toggle",
    )
    Spacer(modifier = Modifier.height(16.dp))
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
    SettingsScreenScaffold(
        inSheet = inSheet,
        title = "Theme",
        onBack = onBack,
        onCloseSheet = onCloseSheet,
    ) {
        ThemeModeRows(
            settings = settings,
            onToggleNightMode = onToggleNightMode,
            onToggleDynamicColor = onToggleDynamicColor,
        )
        ThemeBlurRow(settings = settings, onToggleBlurEffect = onToggleBlurEffect)
    }
}
