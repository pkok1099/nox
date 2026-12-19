@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.components.NoxScreenHeader
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Duplicated string literals extracted as constants. */
internal const val PERMISSION_LABEL_ALLOWED = "Allowed"

internal const val PERMISSION_LABEL_BLOCKED = "Blocked"

internal const val TEXT_SIZE_100_PERCENT = 100

internal const val TEXT_SIZE_90_PERCENT = 90

internal const val TEXT_SIZE_110_PERCENT = 110

internal const val TEXT_SIZE_125_PERCENT = 125

internal const val MIN_READER_TEXT_SIZE_SP = 12

internal const val MAX_READER_TEXT_SIZE_SP = 24

internal const val PREVIEW_TITLE_FONT_SIZE_DELTA_SP = 3

internal const val PREVIEW_LINE_HEIGHT_FACTOR = 1.6f

internal const val PREVIEW_BYLINE_FONT_SIZE_DELTA_SP = 3

internal const val CSS_PREVIEW_MAX_CHARS = 48

internal const val MIN_UI_FONT_SCALE_PERCENT = 85

internal const val MAX_UI_FONT_SCALE_PERCENT = 130

internal const val MIN_WEB_TEXT_SIZE_PERCENT = 90

internal const val MAX_WEB_TEXT_SIZE_PERCENT = 125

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
 * Resolves the localized label of a stored value, falling back to the raw value when unknown.
 */
@Composable
internal fun localizedValue(
    value: String,
    @StringRes labelRes: Int?,
): String =
    if (labelRes != null) {
        stringResource(labelRes)
    } else {
        value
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
 * Toggle rows of the advanced screen.
 */
@Composable
private fun AdvancedToggleRows(settings: NoxSettings, onToggle: (String) -> Unit) {
    val adv = settings.advanced
    val saveData = stringResource(R.string.prefs_title_save_data)
    val webDebug = stringResource(R.string.prefs_title_webpage_debugging)
    val safeBrowsing = stringResource(R.string.prefs_title_disable_safe_browsing)
    val sslWarn = stringResource(R.string.prefs_title_ignore_ssl_warnings)
    val rows =
        listOf(
            Triple("saveData", saveData, adv.saveData),
            Triple("webdebug", webDebug, adv.enableWebpageDebugging),
            Triple("safeBrowsing", safeBrowsing, adv.disableSafeBrowsing),
            Triple("sslWarn", sslWarn, adv.ignoreSslWarnings),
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
        item { AdvancedToggleRows(settings = settings, onToggle = onToggle) }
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
