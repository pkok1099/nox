@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Public
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxSettings

/**
 * Proxy label of the settings panel.
 */
@Composable
private fun proxyLabel(settings: NoxSettings): String =
    if (settings.proxyEnabled && settings.proxyHost.isNotBlank()) {
        stringResource(R.string.prefs_proxy_value, settings.proxyHost, settings.proxyPort)
    } else {
        stringResource(R.string.prefs_value_off)
    }

/**
 * Download location entry of the downloads section.
 */
@Composable
private fun systemDownloadLocationEntries(settings: NoxSettings, actions: SystemActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "download_location",
            icon = Icons.Outlined.Folder,
            title = stringResource(R.string.prefs_title_download_location),
            value =
                localizedValue(
                    settings.downloadLocation,
                    SettingsDisplayLabels.downloadLocation(settings.downloadLocation),
                ),
            testTag = "setting_download_location",
            onClick = actions.onOpenDownloadLocation,
        ),
    )

/**
 * Video player and DNS entries of the downloads section.
 */
@Composable
private fun systemMediaEntries(settings: NoxSettings, actions: SystemActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "video_player",
            icon = Icons.Outlined.PlayCircle,
            title = stringResource(R.string.prefs_title_external_video_player),
            value =
                localizedValue(
                    settings.externalVideoPlayer,
                    SettingsDisplayLabels.externalVideoPlayer(settings.externalVideoPlayer),
                ),
            testTag = "setting_video_player",
            onClick = actions.onOpenVideoPlayer,
        ),
        SettingEntry(
            id = "dns",
            icon = Icons.Outlined.Dns,
            title = stringResource(R.string.dns_title),
            value = stringResource(SettingsOptionLabels.dnsProvider(settings.dnsProvider)),
            keywords = "dns over https encrypted terenkripsi",
            testTag = "setting_dns",
            onClick = actions.onOpenDns,
        ),
    )

/**
 * Proxy entry of the downloads section.
 */
@Composable
private fun systemProxyEntry(settings: NoxSettings, actions: SystemActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "proxy",
            icon = Icons.Outlined.Public,
            title = stringResource(R.string.proxy_title),
            value = proxyLabel(settings),
            testTag = "setting_proxy",
            onClick = actions.onOpenProxy,
        ),
    )

/**
 * Download entries of the downloads section.
 */
@Composable
internal fun systemDownloadEntries(settings: NoxSettings, actions: SystemActions): List<SettingEntry> =
    (
        systemDownloadLocationEntries(settings = settings, actions = actions) +
            systemMediaEntries(settings = settings, actions = actions) +
            systemProxyEntry(settings = settings, actions = actions)
    ).map { it.copy(section = stringResource(R.string.prefs_section_downloads_system)) }
