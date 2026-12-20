package com.onlasdan.nox

import com.onlasdan.nox.ui.state.ExtendedFeaturesActions
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel

internal fun ExtendedFeaturesActions.withClipboardHomeGameAActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onCopyText = { label, text -> viewModel.pageActionHandler.copyTextToClipboard(deps.context, label, text) },
        onAddToHomeScreen = { viewModel.pageActionHandler.addActivePageToHomeScreen(deps.context) },
        onToggleGameMode = viewModel.uiModeHandler::toggleGameMode,
        onOpenReportSafeBrowsing = viewModel.pageActionHandler::openSafeBrowsingReport,
        onContextMenuAction = { id, target ->
            viewModel.contextMenuPageHandler.handleContextMenuAction(deps.context, id, target)
        },
    )

internal fun ExtendedFeaturesActions.withClipboardHomeGameBActions(
    viewModel: BrowserViewModel,
): ExtendedFeaturesActions =
    copy(
        onDismissContextMenu = viewModel.interactionCallbacksHandler::dismissContextMenu,
        onUpdateReaderCustomCss = viewModel.appearanceSettingsHandler::updateReaderCustomCss,
        onToggleDynamicColor = viewModel.appearanceSettingsHandler::toggleDynamicColor,
        onToggleBlurEffect = {
            viewModel.state.updateCustomization { cfg ->
                cfg.copy(backdropStyle = toggleBackdropStyle(cfg.backdropStyle))
            }
        },
    )

internal fun ExtendedFeaturesActions.withHistorySearchActions(viewModel: BrowserViewModel): ExtendedFeaturesActions =
    copy(
        onUpdateHistorySearchQuery = viewModel.suggestionHandler::updateHistorySearchQuery,
        onRefreshLocalData = viewModel.localDataRefreshHandler::refreshLocalData,
        onSubmitSearchQuery = { q -> viewModel.tabAddressHandler.submitAddressBarInput(q) },
        onDeleteSearchHistoryItem = viewModel.historyHandler::deleteSearchHistoryItem,
        onClearSearchHistory = viewModel.historyHandler::clearSearchHistory,
    )

internal fun ExtendedFeaturesActions.withBookmarksActions(viewModel: BrowserViewModel): ExtendedFeaturesActions =
    copy(
        onToggleActiveBookmark = viewModel.bookmarkHandler::toggleBookmarkForActiveTab,
        onToggleActiveFavorite = viewModel.bookmarkHandler::toggleFavoriteForActiveTab,
        onToggleBookmarkFavorite = viewModel.bookmarkHandler::setBookmarkFavorite,
        onSaveManualBookmark = viewModel.bookmarkHandler::saveManualBookmark,
        onDeleteBookmark = viewModel.historyHandler::deleteBookmark,
        onUpdateBookmarkTags = viewModel.bookmarkHandler::updateBookmarkTags,
    )

internal fun ExtendedFeaturesActions.withUiTogglesAActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onToggleGoBackWithoutReloading = viewModel.displaySettingsHandler::toggleGoBackWithoutReloading,
        onCycleUiFontScale = viewModel.appearanceSettingsHandler::cycleUiFontScalePercent,
        onOpenTextSizePicker = {
            viewModel.sheetHandler.pushSheet(
                NoxSheet.TextSizeQuickPicker(deps.currentSettings.value.siteConfig.textSizePercent),
            )
        },
        onImportHomepageBackground = { uri ->
            viewModel.downloadSettingsHandler.importHomepageBackgroundFromUri(deps.context, uri)
        },
        onClearHomepageBackground = viewModel.downloadSettingsHandler::clearHomepageBackground,
        onOpenIncognitoTab = {
            viewModel.state.collapsePillPanel()
            viewModel.tabLifecycleHandler.createNewTab(incognito = true, switchToBrowser = true)
        },
        onToggleIncognitoMode = viewModel.tabLifecycleHandler::toggleIncognitoForNextTab,
        onCloseAllIncognitoTabs = viewModel.tabCloseAllHandler::closeAllIncognitoTabs,
    )

internal fun ExtendedFeaturesActions.withUiTogglesBActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onCloseAllTabs = viewModel.tabCloseAllHandler::closeAllTabs,
        onShareActivePage = { viewModel.pageActionHandler.shareActivePage(deps.context) },
        onToggleReaderSerif = viewModel.readerHandler::toggleReaderSerifFont,
        onConfirmReaderMode = viewModel.readerHandler::confirmReaderMode,
        onDismissReaderConfirm = viewModel.readerHandler::dismissReaderConfirm,
        onOpenReaderSettings = {
            viewModel.readerHandler.closeReaderMode()
            viewModel.sheetHandler.pushMorph(MorphSheet.ReaderMode)
        },
        onOpenPageInfo = viewModel.uiModeHandler::openPageInfoSheet,
        onSelectCustomDownloadFolder = { uri -> viewModel.downloadSettingsHandler.selectCustomDownloadFolder(uri) },
    )

internal fun ExtendedFeaturesActions.withSidebarTabGroupsA1Actions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onOpenRightSidebar = { forceTabs -> viewModel.sidebarHandler.openRightSidebar(forceTabs) },
        onCloseRightSidebar = viewModel.sidebarHandler::closeRightSidebar,
        onOpenRightSidebarPicker = {
            viewModel.sheetHandler.pushSheet(
                NoxSheet.RightSidebarPicker(deps.currentSettings.value.rightSidebarContent),
            )
        },
        onPickRightSidebarContent = viewModel.tabDisplayHandler::selectRightSidebarContent,
        onOpenRightSidebarHistory = {
            viewModel.sidebarHandler.openRightSidebar(
                forceTabs = false,
                forceHistory = true,
            )
        },
    )

internal fun ExtendedFeaturesActions.withSidebarTabGroupsA2Actions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onOpenAddressBarButtonPicker = {
            viewModel.sheetHandler.pushSheet(
                NoxSheet.AddressBarButtonPicker(deps.currentSettings.value.addressBarButton),
            )
        },
        onPickAddressBarButton = viewModel.tabDisplayHandler::selectAddressBarButton,
        onCreateTabGroup = viewModel.tabGroupHandler::createTabGroup,
        onUpdateTabGroup = viewModel.tabGroupSettingsHandler::updateTabGroup,
    )

internal fun ExtendedFeaturesActions.withSidebarTabGroupsBActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onToggleTabGroupCollapsed = viewModel.tabGroupSettingsHandler::toggleTabGroupCollapsed,
        onCloseTabGroup = viewModel.tabGroupHandler::closeTabGroup,
        onRestoreClosedTab = viewModel.tabCloseHandler::reopenClosedTab,
        onOpenTabDisplayFormPicker = {
            viewModel.sheetHandler.pushSheet(NoxSheet.TabDisplayFormPicker(deps.currentSettings.value.tabDisplayForm))
        },
        onPickTabDisplayForm = viewModel.tabDisplayHandler::selectTabDisplayForm,
        onToggleTabDisplayForm = viewModel.tabDisplayHandler::toggleTabDisplayForm,
        onRequestTabThumbnail = viewModel.tabLifecycleHandler::requestTabThumbnail,
        onDropTabOnTab = viewModel.tabDropUiHandler::handleTabDropOnTab,
        onReorderTabInList = viewModel.tabDropUiHandler::reorderTabInList,
    )
