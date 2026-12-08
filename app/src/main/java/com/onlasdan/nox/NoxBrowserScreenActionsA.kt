package com.onlasdan.nox

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.ui.screens.BrowserScreenActions
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel

@Composable
internal fun BrowserScreenActions.withAddressActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onBeginEditAddress = { viewModel.beginEditAddress(fromHomeSearch = false) },
        onUpdateAddressInput = viewModel::updateAddressInput,
        onClearAddressInput = viewModel::clearAddressInput,
        onExpandAddressInput = viewModel::toggleExpandAddressInput,
        onSubmitAddress = { viewModel.submitAddressBarInput() },
        onCancelEditAddress = viewModel::cancelEditAddress,
        onOpenSuggestion = { item, openInNewTab ->
            viewModel.openSuggestion(item, openInNewTab)
        },
        onOpenUrl = { url, title -> viewModel.openOrSwitchToUrl(url, title) },
    )

@Composable
internal fun BrowserScreenActions.withNavigationAActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onOpenIncognito = { viewModel.openNewIncognitoTabImmediately() },
        onOpenDownloads = { viewModel.pushMorph(MorphSheet.Downloads) },
        onOpenSettings = { viewModel.selectMorphRoot(MorphSheet.Settings) },
        onReload = viewModel::reloadActiveTab,
        onOpenReader = viewModel::openReaderMode,
        onExitFullScreen = viewModel::exitFullScreen,
        onBack = viewModel::navigateBackInTab,
        onForward = viewModel::navigateForwardInTab,
        onHome = viewModel::goHomeForActiveTab,
        onSelectMorphRoot = viewModel::selectMorphRoot,
        onPushMorph = viewModel::pushMorph,
        onPopMorph = viewModel::popMorph,
        onCollapseAll = viewModel::collapsePillPanel,
    )

@Composable
internal fun BrowserScreenActions.withNavigationBAActions(
    viewModel: BrowserViewModel,
    handleMenuAction: (String) -> Unit,
): BrowserScreenActions {
    val pendingIncognito by viewModel.pendingIncognito.collectAsStateWithLifecycle()
    return copy(
        onMenuAnchorChanged = viewModel::onMenuSheetAnchorChanged,
        onNewTabLongPress = {
            viewModel.createNewTab(incognito = false, switchToBrowser = true)
        },
        onSelectTab = viewModel::selectTab,
        onCloseTab = viewModel::closeTab,
        onNewTab = {
            viewModel.createNewTab(
                incognito = pendingIncognito,
                switchToBrowser = true,
            )
        },
        onMenuItemClick = handleMenuAction,
    )
}

@Composable
internal fun BrowserScreenActions.withNavigationBBAActions(viewModel: BrowserViewModel): BrowserScreenActions {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    return copy(
        onReorderMenuItems = viewModel::reorderMenuItems,
        onSelectTabChip = viewModel::selectTab,
        onOpenHomepagePicker = {
            viewModel.pushSheet(
                NoxSheet.HomepagePicker(
                    current = settings.homepageMode.label,
                    options = listOf("Default", "Blank page", MENU_LABEL_BOOKMARKS, "Webpage"),
                ),
            )
        },
    )
}

@Composable
internal fun BrowserScreenActions.withNavigationBBBActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onToggleUndoCloseTab = {
            viewModel.updateSettings {
                it.copy(showUndoCloseTabToast = !it.showUndoCloseTabToast)
            }
        },
        onPickHomepage = viewModel::selectHomepageMode,
        onSaveCustomHomepageUrl = viewModel::saveCustomHomepageUrl,
    )

@Composable
internal fun BrowserScreenActions.withFindReaderAAActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onFindQueryChange = viewModel::updateFindQuery,
        onFindStep = viewModel::findStep,
        onCloseFind = viewModel::closeFindInPage,
        onCloseViewSource = viewModel::closeViewSource,
    )

@Composable
internal fun BrowserScreenActions.withFindReaderABActions(viewModel: BrowserViewModel): BrowserScreenActions {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    return copy(
        onCopyViewSource = { viewModel.copyViewSource(context) },
        onCloseReader = viewModel::closeReaderMode,
        onOpenUserAgent = {
            viewModel.pushSheet(
                NoxSheet.UserAgentPicker(
                    current = settings.userAgentName,
                    options =
                        (NoxDefaults.builtinUserAgents + settings.customUserAgents)
                            .map {
                                it.name
                            },
                ),
            )
        },
    )
}
