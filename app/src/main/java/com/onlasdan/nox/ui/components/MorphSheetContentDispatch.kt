@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import com.onlasdan.nox.data.model.SiteConfig
import com.onlasdan.nox.ui.screens.AdBlockingScreen
import com.onlasdan.nox.ui.screens.ScriptsScreen
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.state.MorphSheet

/**
 * Core sheet content: tabs, menu, settings, tools, bookmarks.
 */
@Composable
private fun MorphSheetCoreContent(
    targetSheet: MorphSheet,
    state: MorphSheetContentState,
    actions: MorphSheetContentActions,
) {
    when (targetSheet) {
        MorphSheet.Tabs -> {
            MorphSheetTabsContent(state = state, actions = actions)
        }

        MorphSheet.Menu -> {
            MorphSheetMenuContent(state = state, actions = actions)
        }

        MorphSheet.Settings -> {
            MorphSheetSettingsContent(state = state, actions = actions)
        }

        MorphSheet.Tools -> {
            MorphSheetToolsContent(state = state, actions = actions)
        }

        MorphSheet.Bookmarks -> {
            MorphSheetBookmarksContent(state = state, actions = actions)
        }

        else -> {}
    }
}

/**
 * Data sheet content: history, downloads, saved pages, sniffer, network log.
 */
@Composable
private fun MorphSheetDataContent(
    targetSheet: MorphSheet,
    state: MorphSheetContentState,
    actions: MorphSheetContentActions,
) {
    when (targetSheet) {
        MorphSheet.History -> {
            MorphSheetHistoryContent(state = state, actions = actions)
        }

        MorphSheet.Downloads -> {
            MorphSheetDownloadsContent(state = state, actions = actions)
        }

        MorphSheet.SavedPages -> {
            MorphSheetSavedPagesContent(state = state, actions = actions)
        }

        MorphSheet.ResourceSniffer -> {
            MorphSheetResourceSnifferContent(state = state, actions = actions)
        }

        MorphSheet.NetworkLog -> {
            MorphSheetNetworkLogContent(state = state, actions = actions)
        }

        else -> {}
    }
}

/**
 * Blocking sheet content: ad blocking, scripts, sync, clear data, site config.
 */
@Composable
private fun MorphSheetBlockingContent(
    targetSheet: MorphSheet,
    state: MorphSheetContentState,
    actions: MorphSheetContentActions,
) {
    when (targetSheet) {
        MorphSheet.AdBlocking -> {
            MorphSheetAdBlockingContent(state = state, actions = actions)
        }

        MorphSheet.Scripts -> {
            MorphSheetScriptsContent(state = state, actions = actions)
        }

        MorphSheet.WebDavSync -> {
            MorphSheetWebDavSyncContent(state = state, actions = actions)
        }

        MorphSheet.ClearData -> {
            MorphSheetClearDataContent(state = state, actions = actions)
        }

        MorphSheet.SiteConfig -> {
            MorphSheetSiteConfigContent(state = state, actions = actions)
        }

        else -> {}
    }
}

/**
 * Preference sheet content: reader mode, toolbars, privacy, advanced, passwords.
 */
@Composable
private fun MorphSheetPrefsContent(
    targetSheet: MorphSheet,
    state: MorphSheetContentState,
    actions: MorphSheetContentActions,
) {
    when (targetSheet) {
        MorphSheet.ReaderMode -> {
            MorphSheetReaderModeContent(state = state, actions = actions)
        }

        MorphSheet.Toolbars -> {
            MorphSheetToolbarsContent(state = state, actions = actions)
        }

        MorphSheet.Privacy -> {
            MorphSheetPrivacyContent(state = state, actions = actions)
        }

        MorphSheet.Advanced -> {
            MorphSheetAdvancedContent(state = state, actions = actions)
        }

        MorphSheet.PasswordManager -> {
            MorphSheetPasswordManagerContent(state = state, actions = actions)
        }

        else -> {}
    }
}

/**
 * Customization sheet content: customization, menus, proxy, DNS.
 */
@Composable
private fun MorphSheetCustomizeContent(
    targetSheet: MorphSheet,
    state: MorphSheetContentState,
    actions: MorphSheetContentActions,
) {
    when (targetSheet) {
        MorphSheet.Customization -> {
            MorphSheetCustomizationContent(state = state, actions = actions)
        }

        MorphSheet.CustomizeMenu -> {
            MorphSheetCustomizeMenuContent(state = state, actions = actions)
        }

        MorphSheet.CustomizeContextMenu -> {
            MorphSheetCustomizeContextMenuContent(state = state, actions = actions)
        }

        MorphSheet.ProxySettings -> {
            MorphSheetProxySettingsContent(state = state, actions = actions)
        }

        MorphSheet.DnsSettings -> {
            MorphSheetDnsSettingsContent(state = state, actions = actions)
        }

        else -> {}
    }
}

/**
 * Theme sheet content: font, theme, about, picker.
 */
@Composable
private fun MorphSheetThemeContent(
    targetSheet: MorphSheet,
    state: MorphSheetContentState,
    actions: MorphSheetContentActions,
) {
    when (targetSheet) {
        MorphSheet.FontSettings -> {
            MorphSheetFontSettingsContent(state = state, actions = actions)
        }

        MorphSheet.ThemeSettings -> {
            MorphSheetThemeSettingsContent(state = state, actions = actions)
        }

        MorphSheet.About -> {
            MorphSheetAboutContent(actions = actions)
        }

        is MorphSheet.Picker -> {
            MorphSheetPickerContent(sheet = targetSheet.sheet, state = state, actions = actions)
        }

        else -> {}
    }
}

/**
 * Sheet content inside the pill, dispatched by sheet type.
 */
@Composable
internal fun MorphSheetContent(
    targetSheet: MorphSheet,
    state: MorphSheetContentState,
    actions: MorphSheetContentActions,
) {
    when (targetSheet) {
        MorphSheet.Tabs, MorphSheet.Menu, MorphSheet.Settings, MorphSheet.Tools, MorphSheet.Bookmarks,
        -> MorphSheetCoreContent(targetSheet = targetSheet, state = state, actions = actions)

        MorphSheet.History, MorphSheet.Downloads, MorphSheet.SavedPages,
        MorphSheet.ResourceSniffer, MorphSheet.NetworkLog,
        -> MorphSheetDataContent(targetSheet = targetSheet, state = state, actions = actions)

        MorphSheet.AdBlocking, MorphSheet.Scripts, MorphSheet.WebDavSync,
        MorphSheet.ClearData, MorphSheet.SiteConfig,
        -> MorphSheetBlockingContent(targetSheet = targetSheet, state = state, actions = actions)

        MorphSheet.ReaderMode, MorphSheet.Toolbars, MorphSheet.Privacy, MorphSheet.Advanced,
        MorphSheet.PasswordManager,
        -> MorphSheetPrefsContent(targetSheet = targetSheet, state = state, actions = actions)

        MorphSheet.Customization, MorphSheet.CustomizeMenu, MorphSheet.CustomizeContextMenu,
        MorphSheet.ProxySettings, MorphSheet.DnsSettings,
        -> MorphSheetCustomizeContent(targetSheet = targetSheet, state = state, actions = actions)

        MorphSheet.FontSettings, MorphSheet.ThemeSettings, MorphSheet.About, is MorphSheet.Picker,
        -> MorphSheetThemeContent(targetSheet = targetSheet, state = state, actions = actions)
    }
}

/**
 * Ad blocking sheet content.
 */
@Composable
private fun MorphSheetAdBlockingContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    AdBlockingScreen(
        state = morphAdBlockingScreenState(state = state),
        actions = morphAdBlockingScreenActions(actions = actions),
    )
}

/**
 * Scripts sheet content.
 */
@Composable
private fun MorphSheetScriptsContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    val ext = LocalExtendedFeatures.current
    ScriptsScreen(
        settings = state.settings,
        scripts = ext.state.userScripts,
        isUpdatingScripts = ext.state.isUpdatingScripts,
        onBack = actions.onPopMorph,
        onToggleScriptsEnabled = ext.actions.onToggleScriptsEnabled,
        onCycleUpdateInterval = ext.actions.onCycleScriptsUpdateInterval,
        onUpdateAllScripts = ext.actions.onUpdateAllScripts,
        onSaveScript = ext.actions.onSaveUserScript,
        onToggleScript = ext.actions.onToggleUserScript,
        onDeleteScript = ext.actions.onDeleteUserScript,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}
