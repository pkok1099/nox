package com.onlasdan.nox.ui.components

import com.onlasdan.nox.ui.screens.BrowserScreenActions
import com.onlasdan.nox.ui.state.ExtendedFeaturesActions
import com.onlasdan.nox.ui.state.MorphSheet

/** Builds the base navigation actions of a morph sheet from the screen actions. */
internal fun navigationActions(screenActions: BrowserScreenActions): MorphSheetContentActions =
    MorphSheetContentActions(
        onBack = screenActions.onPopMorph,
        onCollapseAll = screenActions.onCollapseAll,
        onPushMorph = screenActions.onPushMorph,
        onPopMorph = screenActions.onPopMorph,
        onSelectTab = screenActions.onSelectTab,
        onCloseTab = screenActions.onCloseTab,
        onNewTab = screenActions.onNewTab,
        onReloadActive = screenActions.onReload,
        onMenuItemClick = screenActions.onMenuItemClick,
        onReorderMenuItems = screenActions.onReorderMenuItems,
        onOpenUserAgent = screenActions.onOpenUserAgent,
        onClearCache = screenActions.onClearCache,
    )

/** Adds the sheet-opening and display-toggle actions to the sheet actions. */
internal fun withSheetActions(
    sheetActions: MorphSheetContentActions,
    screenActions: BrowserScreenActions,
): MorphSheetContentActions =
    sheetActions.copy(
        onOpenClearData = { screenActions.onPushMorph(MorphSheet.ClearData) },
        onOpenSiteConfig = { screenActions.onPushMorph(MorphSheet.SiteConfig) },
        onOpenPasswordManager = { screenActions.onPushMorph(MorphSheet.PasswordManager) },
        onToggleNightMode = screenActions.onToggleNightMode,
        onToggleFollowSystemDark = screenActions.onToggleFollowSystemDark,
        onToggleShowImages = screenActions.onToggleShowImages,
        onToggleSearchSuggestions = screenActions.onToggleSearchSuggestions,
        onOpenReaderMode = { screenActions.onPushMorph(MorphSheet.ReaderMode) },
        onOpenToolbars = { screenActions.onPushMorph(MorphSheet.Toolbars) },
        onOpenCustomization = { screenActions.onPushMorph(MorphSheet.Customization) },
        onOpenCustomizeMenu = { screenActions.onPushMorph(MorphSheet.CustomizeMenu) },
        onOpenCustomizeContext = { screenActions.onPushMorph(MorphSheet.CustomizeContextMenu) },
        onOpenHomepage = screenActions.onOpenHomepagePicker,
        onOpenSearchEngine = screenActions.onOpenSearchEngine,
    )

/** Adds the settings-navigation actions to the sheet actions. */
internal fun withSettingsNavActions(
    sheetActions: MorphSheetContentActions,
    screenActions: BrowserScreenActions,
): MorphSheetContentActions =
    sheetActions.copy(
        onOpenDownloadLocation = screenActions.onOpenDownloadLocation,
        onOpenVideoPlayer = screenActions.onOpenVideoPlayer,
        onToggleUndoCloseTab = screenActions.onToggleUndoCloseTab,
        onToggleClearOnExit = screenActions.onToggleClearOnExit,
        onOpenPrivacy = { screenActions.onPushMorph(MorphSheet.Privacy) },
        onOpenAdvanced = { screenActions.onPushMorph(MorphSheet.Advanced) },
        onOpenProxy = { screenActions.onPushMorph(MorphSheet.ProxySettings) },
        onOpenDns = { screenActions.onPushMorph(MorphSheet.DnsSettings) },
        onOpenLanguage = screenActions.onOpenLanguage,
        onOpenOrientation = screenActions.onOpenOrientation,
        onOpenFont = { screenActions.onPushMorph(MorphSheet.FontSettings) },
        onOpenTheme = { screenActions.onPushMorph(MorphSheet.ThemeSettings) },
        onOpenAbout = { screenActions.onPushMorph(MorphSheet.About) },
    )

/** Adds the bookmark and history actions to the sheet actions. */
internal fun withDataActions1(
    sheetActions: MorphSheetContentActions,
    screenActions: BrowserScreenActions,
): MorphSheetContentActions =
    sheetActions.copy(
        onOpenUrlFromData = screenActions.onOpenUrl,
        onDeleteBookmark = screenActions.onDeleteBookmark,
        onImportBookmarksUri = screenActions.onImportBookmarksUri,
        onExportBookmarksUri = screenActions.onExportBookmarksUri,
        onExportBookmarksHtmlUri = screenActions.onExportBookmarksHtmlUri,
        onDeleteHistoryItem = screenActions.onDeleteHistoryItem,
        onClearAllHistory = screenActions.onClearAllHistory,
        onExportHistoryJsonUri = screenActions.onExportHistoryJsonUri,
        onExportHistoryCsvUri = screenActions.onExportHistoryCsvUri,
        onImportHistoryUri = screenActions.onImportHistoryUri,
    )

/** Adds the download, reader and clear-data actions to the sheet actions. */
internal fun withDownloadReaderActions(
    sheetActions: MorphSheetContentActions,
    screenActions: BrowserScreenActions,
): MorphSheetContentActions =
    sheetActions.copy(
        onOpenDownloadFile = screenActions.onOpenDownloadFile,
        onCopyDownloadUrl = screenActions.onCopyDownloadUrl,
        onRetryDownload = screenActions.onRetryDownload,
        onDeleteDownload = screenActions.onDeleteDownload,
        onClearDownloads = screenActions.onClearDownloads,
        onFindInPage = screenActions.onOpenFindInPage,
        onViewSource = screenActions.onOpenViewSource,
        onReaderMode = screenActions.onOpenReader,
        onConfirmClearData = screenActions.onConfirmClearData,
        onUpdateSiteConfig = screenActions.onUpdateSiteConfig,
        onToggleReaderConfirm = screenActions.onToggleReaderConfirm,
        onSelectReaderTheme = screenActions.onSelectReaderTheme,
        onReaderTextSizeChange = screenActions.onReaderTextSizeChange,
    )

/** Adds the settings-update and network actions to the sheet actions. */
internal fun withDataActions2(
    sheetActions: MorphSheetContentActions,
    screenActions: BrowserScreenActions,
): MorphSheetContentActions =
    sheetActions.copy(
        onUpdateSettings = screenActions.onUpdateSettings,
        onToggleAdvanced = screenActions.onToggleAdvanced,
        onUpdateCustomization = screenActions.onUpdateCustomization,
        onToggleCustomizeMenuItem = screenActions.onToggleCustomizeMenuItem,
        onMoveCustomizeMenuItem = screenActions.onMoveCustomizeMenuItem,
        onResetCustomizeMenuItems = screenActions.onResetCustomizeMenuItems,
        onToggleContextMenuItem = screenActions.onToggleContextMenuItem,
        onResetContextMenuItems = screenActions.onResetContextMenuItems,
        onApplyProxy = screenActions.onApplyProxy,
        onApplyDns = screenActions.onApplyDns,
        onTestDns = screenActions.onTestDns,
        onToastMessage = screenActions.onToastMessage,
        onConfirmPadam = screenActions.onConfirmPadam,
        onConfirmClearOnExit = screenActions.onConfirmClearOnExit,
    )

/** Adds the picker actions (user agent, search engine, homepage, media) to the sheet actions. */
internal fun withPickerActions(
    sheetActions: MorphSheetContentActions,
    screenActions: BrowserScreenActions,
): MorphSheetContentActions =
    sheetActions.copy(
        onPickUserAgent = screenActions.onPickUserAgent,
        onOpenCustomUserAgent = screenActions.onOpenCustomUserAgent,
        onSaveCustomUserAgent = screenActions.onSaveCustomUserAgent,
        onPickSearchEngine = screenActions.onPickSearchEngine,
        onOpenCustomSearchEngine = screenActions.onOpenCustomSearchEngine,
        onSaveCustomSearchEngine = screenActions.onSaveCustomSearchEngine,
        onPickHomepage = screenActions.onPickHomepage,
        onSaveCustomHomepageUrl = screenActions.onSaveCustomHomepageUrl,
        onPickDownloadLocation = screenActions.onPickDownloadLocation,
        onPickVideoPlayer = screenActions.onPickVideoPlayer,
        onPickAdBlock = screenActions.onPickAdBlock,
        onPickTextSize = screenActions.onPickTextSize,
        onPickOrientation = screenActions.onPickOrientation,
        onPickLanguage = screenActions.onPickLanguage,
        onPickFont = screenActions.onPickFont,
    )

/** Builds the full sheet content actions by layering every action group. */
internal fun buildSheetContentActions(
    screenActions: BrowserScreenActions,
    extActions: ExtendedFeaturesActions,
): MorphSheetContentActions {
    var actions = navigationActions(screenActions)
    actions = withSheetActions(actions, screenActions)
    actions = withSettingsNavActions(actions, screenActions)
    actions = withDataActions1(actions, screenActions)
    actions = withDownloadReaderActions(actions, screenActions)
    actions = withDataActions2(actions, screenActions)
    actions = withPickerActions(actions, screenActions)
    actions = withToggleActions1(actions, screenActions)
    actions = withToggleActions2(actions, screenActions)
    actions = withToggleActions3(actions, screenActions, extActions)
    actions = withToggleActions4(actions, screenActions)
    actions = withToggleActions5(actions, screenActions)
    return actions
}
