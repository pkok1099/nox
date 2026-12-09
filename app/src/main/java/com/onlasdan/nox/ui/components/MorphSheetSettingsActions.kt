@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.runtime.Composable
import com.onlasdan.nox.ui.screens.CustomizeMenuScreen
import com.onlasdan.nox.ui.screens.SettingsPanelContent
import com.onlasdan.nox.ui.screens.SettingsScreenActions
import com.onlasdan.nox.ui.screens.SettingsScreenState
import com.onlasdan.nox.ui.state.MorphSheet

/**
 * Preference callbacks of the settings screen actions.
 */
private fun SettingsScreenActions.withPreferenceCallbacks(actions: MorphSheetContentActions): SettingsScreenActions =
    copy(
        onOpenTheme = actions.onOpenTheme,
        onToggleFollowSystemDark = actions.onToggleFollowSystemDark,
        onToggleShowImages = actions.onToggleShowImages,
        onToggleSearchSuggestions = actions.onToggleSearchSuggestions,
        onToggleUndoCloseTab = actions.onToggleUndoCloseTab,
    )

/**
 * Storage callbacks of the settings screen actions.
 */
private fun SettingsScreenActions.withStorageCallbacks(actions: MorphSheetContentActions): SettingsScreenActions =
    copy(
        onClearCache = actions.onClearCache,
        onOpenClearData = actions.onOpenClearData,
        onOpenPrivacy = actions.onOpenPrivacy,
        onOpenPasswordManager = actions.onOpenPasswordManager,
        onToggleClearOnExit = actions.onToggleClearOnExit,
    )

/**
 * Browser callbacks of the settings screen actions.
 */
private fun SettingsScreenActions.withBrowserCallbacks(actions: MorphSheetContentActions): SettingsScreenActions =
    copy(
        onOpenSearchEngine = actions.onOpenSearchEngine,
        onOpenHomepage = actions.onOpenHomepage,
        onOpenUserAgent = actions.onOpenUserAgent,
        onOpenSiteConfig = actions.onOpenSiteConfig,
        onOpenReaderMode = actions.onOpenReaderMode,
    )

/**
 * Interface callbacks of the settings screen actions.
 */
private fun SettingsScreenActions.withInterfaceCallbacks(actions: MorphSheetContentActions): SettingsScreenActions =
    copy(
        onOpenToolbars = actions.onOpenToolbars,
        onOpenCustomization = actions.onOpenCustomization,
        onOpenCustomizeMenu = actions.onOpenCustomizeMenu,
        onOpenCustomizeContext = actions.onOpenCustomizeContext,
    )

/**
 * System callbacks of the settings screen actions.
 */
private fun SettingsScreenActions.withSystemCallbacks(actions: MorphSheetContentActions): SettingsScreenActions =
    copy(
        onOpenDownloadManager = actions.onOpenDownloadManager,
        onOpenDownloadLocation = actions.onOpenDownloadLocation,
        onOpenVideoPlayer = actions.onOpenVideoPlayer,
        onOpenDns = actions.onOpenDns,
        onOpenProxy = actions.onOpenProxy,
    )

/**
 * More system callbacks of the settings screen actions.
 */
private fun SettingsScreenActions.withSystemMoreCallbacks(actions: MorphSheetContentActions): SettingsScreenActions =
    copy(
        onOpenAdvanced = actions.onOpenAdvanced,
        onOpenLanguage = actions.onOpenLanguage,
        onOpenOrientation = actions.onOpenOrientation,
        onOpenFont = actions.onOpenFont,
        onOpenAbout = actions.onOpenAbout,
    )

/**
 * Settings screen actions of a morph sheet, grouped from the sheet content actions.
 */
private fun morphSheetSettingsActions(actions: MorphSheetContentActions): SettingsScreenActions =
    SettingsScreenActions()
        .withPreferenceCallbacks(actions = actions)
        .withStorageCallbacks(actions = actions)
        .withBrowserCallbacks(actions = actions)
        .withInterfaceCallbacks(actions = actions)
        .withSystemCallbacks(actions = actions)
        .withSystemMoreCallbacks(actions = actions)

/**
 * Settings sheet content.
 */
@Composable
internal fun MorphSheetSettingsContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    SettingsPanelContent(
        state = SettingsScreenState(settings = state.settings, cacheSizeMb = state.cacheSizeMb),
        actions = morphSheetSettingsActions(actions = actions),
        showBackButton = state.showSettingsBack,
        onBack = actions.onPopMorph,
        stageKey = MorphSheet.Settings,
    )
}

/**
 * Customize menu sheet content.
 */
@Composable
internal fun MorphSheetCustomizeMenuContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    CustomizeMenuScreen(
        activeItems = state.settings.activeMenuItems,
        onBack = actions.onPopMorph,
        onToggleItem = actions.onToggleCustomizeMenuItem,
        onMoveItem = actions.onMoveCustomizeMenuItem,
        onReset = actions.onResetCustomizeMenuItems,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}
