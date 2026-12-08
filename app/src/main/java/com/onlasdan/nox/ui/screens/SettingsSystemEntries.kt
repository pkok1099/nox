@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Public
import androidx.compose.ui.platform.testTag
import com.onlasdan.nox.data.model.DnsProviderMode
import com.onlasdan.nox.data.model.NoxSettings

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
internal fun systemDownloadEntries(settings: NoxSettings, actions: SystemActions): List<SettingEntry> =
    (
        systemDownloadManagerEntries(settings = settings, actions = actions) +
            systemMediaEntries(settings = settings, actions = actions) +
            systemProxyEntry(settings = settings, actions = actions)
    ).map { it.copy(section = "Downloads & system") }
