@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.SiteConfig
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.theme.LocalNoxColors

private val SITE_CONFIG_TEXT_SIZES =
    listOf(TEXT_SIZE_100_PERCENT, TEXT_SIZE_90_PERCENT, TEXT_SIZE_110_PERCENT, TEXT_SIZE_125_PERCENT)

internal val SITE_CONFIG_COOKIE_MODES =
    listOf("Allowed, except third party", PERMISSION_LABEL_BLOCKED, PERMISSION_LABEL_ALLOWED)

internal val SITE_CONFIG_ASK_MODES = listOf("Ask first", PERMISSION_LABEL_ALLOWED, PERMISSION_LABEL_BLOCKED)

/**
 * Next text size when cycling through the site config text sizes.
 */
private fun nextTextSize(currentPercent: Int): Int =
    SITE_CONFIG_TEXT_SIZES[(SITE_CONFIG_TEXT_SIZES.indexOf(currentPercent) + 1) % SITE_CONFIG_TEXT_SIZES.size]

/**
 * Actions of the site config screen: opening the user-agent picker and updating the config.
 */
internal data class SiteConfigActions(
    val onOpenUserAgent: () -> Unit = {},
    val onUpdateSiteConfig: ((SiteConfig) -> SiteConfig) -> Unit = {},
)

/**
 * Value row of a settings screen: title, value, and an optional tap action.
 */
@Composable
internal fun SettingsValueRow(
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
@Composable
internal fun tabBarSubtitle(enabled: Boolean): String =
    if (enabled) {
        stringResource(R.string.prefs_tab_bar_subtitle_on)
    } else {
        stringResource(R.string.prefs_value_off)
    }

/**
 * Toggle row of a settings screen: title with an on/off switch.
 */
@Composable
internal fun SettingsToggleRow(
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
        toggleChecked = checked,
        content = {
            NoxToggleSwitch(
                checked = checked,
                onCheckedChange = null,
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
        text = stringResource(R.string.prefs_site_config_intro),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.muted,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

/**
 * Text size and user-agent rows of the site config screen.
 */
@Composable
internal fun SiteConfigTextSizeRows(
    siteConfig: SiteConfig,
    userAgentName: String,
    actions: SiteConfigActions,
) {
    val updateConfig = actions.onUpdateSiteConfig
    SiteConfigIntroText()
    NoxRowItem(
        title = stringResource(R.string.settings_text_size),
        value = stringResource(R.string.prefs_value_percent, siteConfig.textSizePercent),
        onClick = {
            updateConfig { it.copy(textSizePercent = nextTextSize(it.textSizePercent)) }
        },
    )
    SettingsValueRow(
        title = stringResource(R.string.prefs_title_user_agent),
        value = userAgentName,
        onClick = actions.onOpenUserAgent,
    )
}

/**
 * Display toggle rows of the site config screen: desktop site, images, JavaScript.
 */
@Composable
internal fun SiteConfigDisplayRows(siteConfig: SiteConfig, actions: SiteConfigActions) {
    val updateConfig = actions.onUpdateSiteConfig
    SettingsValueRow(
        title = stringResource(R.string.prefs_title_desktop_site),
        value = onOffLabel(siteConfig.desktopSite),
        onClick = { updateConfig { it.copy(desktopSite = !it.desktopSite) } },
    )
    SettingsValueRow(
        title = stringResource(R.string.prefs_title_images),
        value = allowedLabel(siteConfig.imagesAllowed),
        onClick = { updateConfig { it.copy(imagesAllowed = !it.imagesAllowed) } },
    )
    SettingsValueRow(
        title = stringResource(R.string.prefs_title_javascript),
        value = allowedLabel(siteConfig.javascriptAllowed),
        onClick = { updateConfig { it.copy(javascriptAllowed = !it.javascriptAllowed) } },
    )
}

/**
 * Displays the site config screen.
 */
@Composable
public fun SiteConfigScreen(
    siteConfig: SiteConfig,
    userAgentName: String,
    onBack: () -> Unit,
    onOpenUserAgent: () -> Unit = {},
    onUpdateSiteConfig: ((SiteConfig) -> SiteConfig) -> Unit = { _ -> },
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    SiteConfigScreenImpl(
        SiteConfigScreenArgs(
            siteConfig = siteConfig,
            userAgentName = userAgentName,
            onBack = onBack,
            onOpenUserAgent = onOpenUserAgent,
            onUpdateSiteConfig = onUpdateSiteConfig,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        ),
    )
}

/** Arguments of [SiteConfigScreen]. */
internal data class SiteConfigScreenArgs(
    val siteConfig: SiteConfig,
    val userAgentName: String,
    val onBack: () -> Unit,
    val onOpenUserAgent: () -> Unit,
    val onUpdateSiteConfig: ((SiteConfig) -> SiteConfig) -> Unit,
    val inSheet: Boolean = false,
    val onCloseSheet: (() -> Unit)? = null,
)

/** Implementation of [SiteConfigScreen]. */
@Composable
internal fun SiteConfigScreenImpl(args: SiteConfigScreenArgs) {
    val actions =
        SiteConfigActions(
            onOpenUserAgent = args.onOpenUserAgent,
            onUpdateSiteConfig = args.onUpdateSiteConfig,
        )
    SettingsScreenScaffold(
        inSheet = args.inSheet,
        title = stringResource(R.string.site_config_title),
        onBack = args.onBack,
        onCloseSheet = args.onCloseSheet,
    ) {
        item { SiteConfigTextRows(siteConfig = args.siteConfig, userAgentName = args.userAgentName, actions = actions) }
        item { SiteConfigPrivacyRows(siteConfig = args.siteConfig, actions = actions) }
        item { SiteConfigPermissionRows(siteConfig = args.siteConfig, actions = actions) }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
