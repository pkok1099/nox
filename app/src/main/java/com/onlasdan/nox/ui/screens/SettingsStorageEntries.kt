@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Cached
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.testTag
import com.onlasdan.nox.data.model.NoxSettings
import java.util.Locale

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
internal fun storageCacheEntries(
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
internal fun storageSecurityEntries(settings: NoxSettings, actions: StorageActions): List<SettingEntry> =
    (
        storagePasswordEntries(settings = settings, actions = actions) +
            storageScriptsEntry(settings = settings)
    ).map { it.copy(section = "Storage & privacy") }
