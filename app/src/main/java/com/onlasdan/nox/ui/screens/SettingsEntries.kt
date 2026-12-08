@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

/**
 * Preference actions of the settings panel body.
 */
internal data class PreferenceActions(
    val onOpenTheme: () -> Unit = {},
    val onToggleFollowSystemDark: () -> Unit = {},
    val onToggleShowImages: () -> Unit = {},
    val onToggleSearchSuggestions: () -> Unit = {},
    val onToggleUndoCloseTab: () -> Unit = {},
)

/**
 * Storage actions of the settings panel body.
 */
internal data class StorageActions(
    val onClearCache: () -> Unit = {},
    val onOpenClearData: () -> Unit = {},
    val onOpenPrivacy: () -> Unit = {},
    val onOpenPasswordManager: () -> Unit = {},
    val onToggleClearOnExit: () -> Unit = {},
)

/**
 * Browser actions of the settings panel body.
 */
internal data class BrowserActions(
    val onOpenSearchEngine: () -> Unit = {},
    val onOpenHomepage: () -> Unit = {},
    val onOpenUserAgent: () -> Unit = {},
    val onOpenSiteConfig: () -> Unit = {},
    val onOpenReaderMode: () -> Unit = {},
)

/**
 * Interface actions of the settings panel body.
 */
internal data class InterfaceActions(
    val onOpenToolbars: () -> Unit = {},
    val onOpenCustomization: () -> Unit = {},
    val onOpenCustomizeMenu: () -> Unit = {},
    val onOpenCustomizeContext: () -> Unit = {},
)

/**
 * System actions of the settings panel body.
 */
internal data class SystemActions(
    val onOpenDownloadManager: () -> Unit = {},
    val onOpenDownloadLocation: () -> Unit = {},
    val onOpenVideoPlayer: () -> Unit = {},
    val onOpenDns: () -> Unit = {},
    val onOpenProxy: () -> Unit = {},
)

/**
 * More system actions of the settings panel body.
 */
internal data class SystemMoreActions(
    val onOpenAdvanced: () -> Unit = {},
    val onOpenLanguage: () -> Unit = {},
    val onOpenOrientation: () -> Unit = {},
    val onOpenFont: () -> Unit = {},
    val onOpenAbout: () -> Unit = {},
)

/**
 * Grouped actions of the settings panel body.
 */
internal data class SettingsPanelActions(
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
internal fun interfaceActions(actions: SettingsScreenActions): InterfaceActions =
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
internal fun settingsPanelActions(actions: SettingsScreenActions): SettingsPanelActions =
    SettingsPanelActions(
        preference = preferenceActions(actions = actions),
        storage = storageActions(actions = actions),
        browser = browserActions(actions = actions),
        interfaceActions = interfaceActions(actions = actions),
        system = systemActions(actions = actions),
        systemMore = systemMoreActions(actions = actions),
    )
