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
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxSettings
import java.util.Locale

/**
 * Cache clearing entries of the storage section.
 */
@Composable
private fun storageClearEntries(cacheSizeMb: Double, actions: StorageActions): List<SettingEntry> =
    listOf(
        SettingEntry(
            id = "clear_cache",
            icon = Icons.Outlined.Cached,
            title = stringResource(R.string.prefs_title_clear_cache),
            value =
                stringResource(
                    R.string.prefs_cache_size_mb,
                    String.format(Locale.US, "%.2f", cacheSizeMb),
                ),
            keywords = "storage bersihkan tembolok",
            testTag = "setting_clear_cache",
            onClick = actions.onClearCache,
        ),
        SettingEntry(
            id = "clear_data",
            icon = Icons.Outlined.DeleteOutline,
            title = stringResource(R.string.clear_data_title),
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
            title = stringResource(R.string.privacy_title),
            keywords = "privasi tracking do not track",
            testTag = "setting_privacy",
            onClick = actions.onOpenPrivacy,
        ),
        SettingEntry(
            id = "sync_backup",
            icon = Icons.Outlined.Cached,
            title = stringResource(R.string.prefs_title_sync_backup),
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
    ).map { it.copy(section = stringResource(R.string.prefs_section_storage_privacy)) }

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
        stringResource(R.string.prefs_blocked_count, ext.state.blockedSessionCount)
    } else {
        stringResource(R.string.prefs_value_off)
    }
}

/**
 * Displayed value of the scripts entry: active count or off.
 */
@Composable
private fun scriptsValue(settings: NoxSettings): String {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    return if (settings.scriptsEnabled) {
        stringResource(R.string.prefs_active_count, ext.state.userScripts.count { it.enabled })
    } else {
        stringResource(R.string.prefs_value_off)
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
            title = stringResource(R.string.prefs_title_password_manager),
            value = passwordManagerValue(),
            keywords = "sandi kata sandi login vault",
            testTag = "setting_password_manager",
            onClick = actions.onOpenPasswordManager,
        ),
        SettingEntry(
            id = "ad_blocking",
            icon = Icons.Outlined.Block,
            title = stringResource(R.string.prefs_title_ad_blocking),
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
            title = stringResource(R.string.prefs_title_scripts),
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
    ).map { it.copy(section = stringResource(R.string.prefs_section_storage_privacy)) }
