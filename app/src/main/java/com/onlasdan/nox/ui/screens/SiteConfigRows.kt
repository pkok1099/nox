@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.SiteConfig

/**
 * Text and display rows of the site config screen.
 */
@Composable
internal fun SiteConfigTextRows(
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
        title = stringResource(R.string.prefs_title_cookies),
        value = localizedValue(siteConfig.cookiesMode, SettingsOptionLabels.siteConfigMode(siteConfig.cookiesMode)),
        onClick = { updateConfig { it.copy(cookiesMode = nextMode(it.cookiesMode, SITE_CONFIG_COOKIE_MODES)) } },
    )
    SettingsValueRow(
        title = stringResource(R.string.prefs_title_popups),
        value = localizedValue(siteConfig.popupsMode, SettingsOptionLabels.siteConfigMode(siteConfig.popupsMode)),
        onClick = { updateConfig { it.copy(popupsMode = nextMode(it.popupsMode, SITE_CONFIG_ASK_MODES)) } },
    )
    SettingsValueRow(
        title = stringResource(R.string.prefs_title_ad_blocking),
        value = onOffLabel(siteConfig.adBlocking),
        onClick = { updateConfig { it.copy(adBlocking = !it.adBlocking) } },
    )
}

/**
 * Open-app row of the site config screen.
 */
@Composable
private fun SiteConfigOpenAppRows(siteConfig: SiteConfig, actions: SiteConfigActions) {
    val updateConfig = actions.onUpdateSiteConfig
    SettingsValueRow(
        title = stringResource(R.string.prefs_title_open_app),
        value = localizedValue(siteConfig.openAppMode, SettingsOptionLabels.siteConfigMode(siteConfig.openAppMode)),
        onClick = { updateConfig { it.copy(openAppMode = nextMode(it.openAppMode, SITE_CONFIG_ASK_MODES)) } },
    )
}

/**
 * Privacy rows of the site config screen.
 */
@Composable
internal fun SiteConfigPrivacyRows(siteConfig: SiteConfig, actions: SiteConfigActions) {
    SiteConfigCookieRows(siteConfig = siteConfig, actions = actions)
    SiteConfigOpenAppRows(siteConfig = siteConfig, actions = actions)
}

/**
 * Device permission rows of the site config screen: location, camera, microphone.
 */
@Composable
private fun SiteConfigDevicePermissionRows(siteConfig: SiteConfig, actions: SiteConfigActions) {
    val updateConfig = actions.onUpdateSiteConfig
    SettingsValueRow(
        title = stringResource(R.string.prefs_title_location),
        value = allowedLabel(siteConfig.locationAllowed),
        onClick = { updateConfig { it.copy(locationAllowed = !it.locationAllowed) } },
    )
    SettingsValueRow(
        title = stringResource(R.string.prefs_title_camera),
        value = allowedLabel(siteConfig.cameraAllowed),
        onClick = { updateConfig { it.copy(cameraAllowed = !it.cameraAllowed) } },
    )
    SettingsValueRow(
        title = stringResource(R.string.prefs_title_microphone),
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
        title = stringResource(R.string.prefs_title_page_redirection),
        value =
            localizedValue(
                siteConfig.pageRedirectionMode,
                SettingsOptionLabels.siteConfigMode(siteConfig.pageRedirectionMode),
            ),
        onClick = {
            updateConfig { it.copy(pageRedirectionMode = nextMode(it.pageRedirectionMode, SITE_CONFIG_ASK_MODES)) }
        },
    )
    SettingsValueRow(
        title = stringResource(R.string.prefs_title_go_back_without_reload),
        value = onOffLabel(siteConfig.goBackWithoutReloading),
        onClick = { updateConfig { it.copy(goBackWithoutReloading = !it.goBackWithoutReloading) } },
    )
}

/**
 * Permission rows of the site config screen.
 */
@Composable
internal fun SiteConfigPermissionRows(siteConfig: SiteConfig, actions: SiteConfigActions) {
    SiteConfigDevicePermissionRows(siteConfig = siteConfig, actions = actions)
    SiteConfigPagePermissionRows(siteConfig = siteConfig, actions = actions)
}
