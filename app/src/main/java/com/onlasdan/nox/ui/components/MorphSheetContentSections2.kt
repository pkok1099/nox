@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.runtime.Composable
import com.onlasdan.nox.ui.screens.AdvancedScreen
import com.onlasdan.nox.ui.screens.ClearDataScreen
import com.onlasdan.nox.ui.screens.CustomizationScreen
import com.onlasdan.nox.ui.screens.NextLaunchCleanupUiActions
import com.onlasdan.nox.ui.screens.PasswordManagerScreen
import com.onlasdan.nox.ui.screens.PrivacyScreen
import com.onlasdan.nox.ui.screens.ReaderModeScreen
import com.onlasdan.nox.ui.screens.SiteConfigScreen
import com.onlasdan.nox.ui.screens.ToolbarsScreen
import com.onlasdan.nox.ui.screens.WebDavSyncScreen
import com.onlasdan.nox.ui.screens.toNextLaunchCleanupUiState
import com.onlasdan.nox.ui.state.LocalExtendedFeatures

/**
 * WebDAV sync sheet content.
 */
@Composable
internal fun MorphSheetWebDavSyncContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    val ext = LocalExtendedFeatures.current
    WebDavSyncScreen(
        settings = state.settings,
        isSyncing = ext.state.isSyncingWebDav,
        onBack = actions.onPopMorph,
        onSaveWebDavConfig = ext.actions.onSaveWebDavConfig,
        onUploadSync = ext.actions.onUploadWebDavSync,
        onDownloadSync = ext.actions.onDownloadWebDavSync,
        pendingBackupConfirmation = ext.state.pendingBackupConfirmation,
        onConfirmPendingBackupImport = ext.actions.onConfirmPendingBackupImport,
        onDismissPendingBackupImport = ext.actions.onDismissPendingBackupImport,
        onRetryPendingBackupImport = ext.actions.onRetryPendingBackupImport,
        pendingLocalBackupConfirmation = ext.state.pendingLocalBackupConfirmation,
        onConfirmLocalBackupRestore = ext.actions.onConfirmLocalBackupRestore,
        onDismissLocalBackupRestore = ext.actions.onDismissLocalBackupRestore,
        onRetryLocalBackupRestore = ext.actions.onRetryLocalBackupRestore,
        onExportFullDataUri = ext.actions.onExportFullBackup,
        onImportFullDataUri = ext.actions.onImportFullBackup,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Clear data sheet content.
 */
@Composable
internal fun MorphSheetClearDataContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    ClearDataScreen(
        initialSelection = state.settings.clearDataSelection,
        onBack = actions.onPopMorph,
        onConfirmClear = actions.onConfirmClearData,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Site config sheet content.
 */
@Composable
internal fun MorphSheetSiteConfigContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    SiteConfigScreen(
        siteConfig = state.settings.siteConfig,
        userAgentName = state.settings.userAgentName,
        onBack = actions.onPopMorph,
        onOpenUserAgent = actions.onOpenUserAgent,
        onUpdateSiteConfig = actions.onUpdateSiteConfig,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Reader mode sheet content.
 */
@Composable
internal fun MorphSheetReaderModeContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    ReaderModeScreen(
        settings = state.settings,
        onBack = actions.onPopMorph,
        onToggleConfirm = actions.onToggleReaderConfirm,
        onSelectTheme = actions.onSelectReaderTheme,
        onTextSizeChange = actions.onReaderTextSizeChange,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Toolbars sheet content.
 */
@Composable
internal fun MorphSheetToolbarsContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    ToolbarsScreen(
        settings = state.settings,
        onBack = actions.onPopMorph,
        onToggleAutoHide = actions.onToggleAutoHide,
        onToggleTabBar = actions.onToggleTabBar,
        onCycleUrlFieldContent = actions.onCycleUrlFieldContent,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Privacy sheet content.
 */
@Composable
internal fun MorphSheetPrivacyContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    PrivacyScreen(
        settings = state.settings,
        onBack = actions.onPopMorph,
        onToggleDnt = actions.onToggleDnt,
        onToggleWebRtc = actions.onToggleWebRtc,
        onToggleDoNotSell = actions.onToggleDoNotSell,
        httpsOnlyActions =
            com.onlasdan.nox.ui.screens.PrivacyHttpsOnlyActions(
                onToggle = actions.onToggleHttpsOnly,
                onAddAllowlist = actions.onAddHttpAllowlist,
                onRemoveAllowlist = actions.onRemoveHttpAllowlist,
            ),
        nextLaunchCleanup = state.appPreferences.toNextLaunchCleanupUiState(),
        nextLaunchCleanupActions =
            NextLaunchCleanupUiActions(
                onSetEnabled = actions.onSetNextLaunchCleanupEnabled,
                onSetIntervalDays = actions.onSetNextLaunchCleanupIntervalDays,
            ),
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Advanced sheet content.
 */
@Composable
internal fun MorphSheetAdvancedContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    AdvancedScreen(
        settings = state.settings,
        onBack = actions.onPopMorph,
        onToggle = actions.onToggleAdvanced,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Password manager sheet content.
 */
@Composable
internal fun MorphSheetPasswordManagerContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    PasswordManagerScreen(
        offerToSave = state.settings.offerToSavePasswords,
        onBack = actions.onPopMorph,
        onToggleOfferToSave = actions.onToggleOfferToSave,
        neverSaveDomains = state.settings.neverSavePasswordDomains,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Customization sheet content.
 */
@Composable
internal fun MorphSheetCustomizationContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    CustomizationScreen(
        settings = state.settings,
        onBack = actions.onPopMorph,
        onUpdateCustomization = actions.onUpdateCustomization,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}
