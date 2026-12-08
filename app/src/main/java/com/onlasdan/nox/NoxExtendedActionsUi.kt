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
        onCopyText = { label, text -> viewModel.copyTextToClipboard(deps.context, label, text) },
        onAddToHomeScreen = { viewModel.addActivePageToHomeScreen(deps.context) },
        onToggleGameMode = viewModel::toggleGameMode,
        onOpenReportSafeBrowsing = viewModel::openSafeBrowsingReport,
        onContextMenuAction = { id, target -> viewModel.handleContextMenuAction(deps.context, id, target) },
    )

internal fun ExtendedFeaturesActions.withClipboardHomeGameBActions(
    viewModel: BrowserViewModel,
): ExtendedFeaturesActions =
    copy(
        onDismissContextMenu = viewModel::dismissContextMenu,
        onUpdateReaderCustomCss = viewModel::updateReaderCustomCss,
        onToggleDynamicColor = viewModel::toggleDynamicColor,
        onToggleBlurEffect = {
            viewModel.updateCustomization { cfg -> cfg.copy(backdropStyle = toggleBackdropStyle(cfg.backdropStyle)) }
        },
    )

internal fun ExtendedFeaturesActions.withHistorySearchActions(viewModel: BrowserViewModel): ExtendedFeaturesActions =
    copy(
        onUpdateHistorySearchQuery = viewModel::updateHistorySearchQuery,
        onRefreshLocalData = viewModel::refreshLocalData,
        onSubmitSearchQuery = { q -> viewModel.submitAddressBarInput(q) },
        onDeleteSearchHistoryItem = viewModel::deleteSearchHistoryItem,
        onClearSearchHistory = viewModel::clearSearchHistory,
    )

internal fun ExtendedFeaturesActions.withBookmarksActions(viewModel: BrowserViewModel): ExtendedFeaturesActions =
    copy(
        onToggleActiveBookmark = viewModel::toggleBookmarkForActiveTab,
        onToggleActiveFavorite = viewModel::toggleFavoriteForActiveTab,
        onToggleBookmarkFavorite = viewModel::setBookmarkFavorite,
        onSaveManualBookmark = viewModel::saveManualBookmark,
        onDeleteBookmark = viewModel::deleteBookmark,
        onUpdateBookmarkTags = viewModel::updateBookmarkTags,
    )

internal fun ExtendedFeaturesActions.withUiTogglesAActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onToggleGoBackWithoutReloading = viewModel::toggleGoBackWithoutReloading,
        onCycleUiFontScale = viewModel::cycleUiFontScalePercent,
        onOpenTextSizePicker = {
            viewModel.pushSheet(NoxSheet.TextSizeQuickPicker(deps.currentSettings.value.siteConfig.textSizePercent))
        },
        onImportHomepageBackground = { uri -> viewModel.importHomepageBackgroundFromUri(deps.context, uri) },
        onClearHomepageBackground = viewModel::clearHomepageBackground,
        onOpenIncognitoTab = {
            viewModel.collapsePillPanel()
            viewModel.createNewTab(incognito = true, switchToBrowser = true)
        },
        onToggleIncognitoMode = viewModel::toggleIncognitoForNextTab,
        onCloseAllIncognitoTabs = viewModel::closeAllIncognitoTabs,
    )

internal fun ExtendedFeaturesActions.withUiTogglesBActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onCloseAllTabs = viewModel::closeAllTabs,
        onShareActivePage = { viewModel.shareActivePage(deps.context) },
        onToggleReaderSerif = viewModel::toggleReaderSerifFont,
        onConfirmReaderMode = viewModel::confirmReaderMode,
        onDismissReaderConfirm = viewModel::dismissReaderConfirm,
        onOpenReaderSettings = {
            viewModel.closeReaderMode()
            viewModel.pushMorph(MorphSheet.ReaderMode)
        },
        onOpenPageInfo = viewModel::openPageInfoSheet,
        onSelectCustomDownloadFolder = { uri -> viewModel.selectCustomDownloadFolder(uri) },
    )

internal fun ExtendedFeaturesActions.withSidebarTabGroupsA1Actions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onOpenRightSidebar = { forceTabs -> viewModel.openRightSidebar(forceTabs) },
        onCloseRightSidebar = viewModel::closeRightSidebar,
        onOpenRightSidebarPicker = {
            viewModel.pushSheet(NoxSheet.RightSidebarPicker(deps.currentSettings.value.rightSidebarContent))
        },
        onPickRightSidebarContent = viewModel::selectRightSidebarContent,
        onOpenRightSidebarHistory = {
            viewModel.openRightSidebar(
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
            viewModel.pushSheet(NoxSheet.AddressBarButtonPicker(deps.currentSettings.value.addressBarButton))
        },
        onPickAddressBarButton = viewModel::selectAddressBarButton,
        onCreateTabGroup = viewModel::createTabGroup,
        onUpdateTabGroup = viewModel::updateTabGroup,
    )

internal fun ExtendedFeaturesActions.withSidebarTabGroupsBActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions =
    copy(
        onToggleTabGroupCollapsed = viewModel::toggleTabGroupCollapsed,
        onCloseTabGroup = viewModel::closeTabGroup,
        onOpenTabDisplayFormPicker = {
            viewModel.pushSheet(NoxSheet.TabDisplayFormPicker(deps.currentSettings.value.tabDisplayForm))
        },
        onPickTabDisplayForm = viewModel::selectTabDisplayForm,
        onToggleTabDisplayForm = viewModel::toggleTabDisplayForm,
        onRequestTabThumbnail = viewModel::requestTabThumbnail,
        onDropTabOnTab = viewModel::handleTabDropOnTab,
        onReorderTabInList = viewModel::reorderTabInList,
    )
