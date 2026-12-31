package com.onlasdan.nox

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.ui.screens.BrowserScreenActions
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel
import com.onlasdan.nox.ui.viewmodel.closeViewSource
import com.onlasdan.nox.ui.viewmodel.copyViewSource
import com.onlasdan.nox.ui.viewmodel.homepageModeLabelRes

@Composable
internal fun BrowserScreenActions.withAddressActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onBeginEditAddress = { viewModel.addressBarHandler.beginEditAddress(fromHomeSearch = false) },
        onUpdateAddressInput = viewModel.addressBarHandler::updateAddressInput,
        onClearAddressInput = viewModel.addressBarHandler::clearAddressInput,
        onExpandAddressInput = viewModel.addressBarHandler::toggleExpandAddressInput,
        onSubmitAddress = { viewModel.tabAddressHandler.submitAddressBarInput(viewModel.state.addressInput.value) },
        onCancelEditAddress = viewModel.addressBarHandler::cancelEditAddress,
        onOpenSuggestion = { item, openInNewTab ->
            viewModel.suggestionHandler.openSuggestion(item, openInNewTab)
        },
        onOpenUrl = { url, title -> viewModel.tabOpenHandler.openOrSwitchToUrl(url, title) },
    )

@Composable
internal fun BrowserScreenActions.withNavigationAActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onOpenIncognito = { viewModel.tabLifecycleHandler.openNewIncognitoTabImmediately() },
        onOpenDownloads = { viewModel.sheetHandler.pushMorph(MorphSheet.Downloads) },
        onOpenSettings = { viewModel.sheetHandler.selectMorphRoot(MorphSheet.Settings) },
        onReload = viewModel.tabNavigationHandler::reloadActiveTab,
        onRetryBlockedHttpsOnly = viewModel.httpsOnlyHandler::retryBlockedUrl,
        onOpenBlockedOnce = viewModel.httpsOnlyHandler::openBlockedOnce,
        onAllowBlockedHttpHost = viewModel.httpsOnlyHandler::allowBlockedHost,
        onDisableHttpsOnly = viewModel.httpsOnlyHandler::disableAndReload,
        onToggleHttpsOnly = {
            viewModel.httpsOnlyHandler.setHttpsOnly(!viewModel.state.settings.value.privacy.httpsOnly)
        },
        onAddHttpAllowlist = viewModel.httpsOnlyHandler::addAllowlist,
        onRemoveHttpAllowlist = viewModel.httpsOnlyHandler::removeAllowlist,
        onOpenReader = viewModel.readerHandler::openReaderMode,
        onExitFullScreen = viewModel.uiModeHandler::exitFullScreen,
        onBack = viewModel.tabNavigationHandler::navigateBackInTab,
        onForward = viewModel.tabNavigationHandler::navigateForwardInTab,
        onHome = viewModel.tabNavigationHandler::goHomeForActiveTab,
        onSelectMorphRoot = viewModel.sheetHandler::selectMorphRoot,
        onPushMorph = viewModel.sheetHandler::pushMorph,
        onPopMorph = viewModel.sheetHandler::popMorph,
        onCollapseAll = viewModel.state::collapsePillPanel,
    )

/** Adds the opt-in next-launch cleanup callbacks to the screen actions. */
@Composable
internal fun BrowserScreenActions.withNextLaunchCleanupActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onSetNextLaunchCleanupEnabled = viewModel.nextLaunchCleanupHandler::setEnabled,
        onSetNextLaunchCleanupIntervalDays = viewModel.nextLaunchCleanupHandler::setIntervalDays,
    )

@Composable
internal fun BrowserScreenActions.withNavigationBAActions(
    viewModel: BrowserViewModel,
    handleMenuAction: (String) -> Unit,
): BrowserScreenActions {
    val pendingIncognito by viewModel.state.pendingIncognito.collectAsStateWithLifecycle()
    return copy(
        onMenuAnchorChanged = viewModel.sheetHandler::onMenuSheetAnchorChanged,
        onNewTabLongPress = {
            viewModel.tabLifecycleHandler.createNewTab(incognito = false, switchToBrowser = true)
        },
        onSelectTab = viewModel.tabLifecycleHandler::selectTab,
        onCloseTab = viewModel.tabCloseHandler::closeTab,
        onNewTab = {
            viewModel.tabLifecycleHandler.createNewTab(
                incognito = pendingIncognito,
                switchToBrowser = true,
            )
        },
        onMenuItemClick = handleMenuAction,
    )
}

@Composable
internal fun BrowserScreenActions.withNavigationBBAActions(viewModel: BrowserViewModel): BrowserScreenActions {
    val settings by viewModel.state.settings.collectAsStateWithLifecycle()
    val homepageCurrent = stringResource(homepageModeLabelRes(settings.homepageMode))
    val homepageOptions =
        listOf(
            stringResource(R.string.msg_homepage_default),
            stringResource(R.string.msg_blank_page_title),
            stringResource(R.string.bookmarks_title),
            stringResource(R.string.msg_homepage_webpage),
        )
    return copy(
        onReorderMenuItems = viewModel.menuSettingsHandler::reorderMenuItems,
        onSelectTabChip = viewModel.tabLifecycleHandler::selectTab,
        onOpenHomepagePicker = {
            viewModel.sheetHandler.pushSheet(
                NoxSheet.HomepagePicker(
                    current = homepageCurrent,
                    options = homepageOptions,
                ),
            )
        },
    )
}

@Composable
internal fun BrowserScreenActions.withNavigationBBBActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onToggleUndoCloseTab = {
            viewModel.state.updateSettings {
                it.copy(showUndoCloseTabToast = !it.showUndoCloseTabToast)
            }
        },
        onPickHomepage = viewModel.searchSettingsHandler::selectHomepageMode,
        onSaveCustomHomepageUrl = viewModel.searchSettingsHandler::saveCustomHomepageUrl,
    )

@Composable
internal fun BrowserScreenActions.withFindReaderAAActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onFindQueryChange = viewModel.findHandler::updateFindQuery,
        onFindStep = viewModel.findHandler::findStep,
        onCloseFind = viewModel.findHandler::closeFindInPage,
        onCloseViewSource = { viewModel.readerHandler.closeViewSource() },
    )

@Composable
internal fun BrowserScreenActions.withFindReaderABActions(viewModel: BrowserViewModel): BrowserScreenActions {
    val context = LocalContext.current
    val settings by viewModel.state.settings.collectAsStateWithLifecycle()
    return copy(
        onCopyViewSource = { viewModel.readerHandler.copyViewSource(context) },
        onCloseReader = viewModel.readerHandler::closeReaderMode,
        onShareReader = { viewModel.readerHandler.shareReader(context) },
        onExportReader = { uri -> viewModel.readerHandler.exportReaderToUri(context, uri) },
        onRetryReader = viewModel.readerHandler::retryReaderMode,
        onOpenUserAgent = {
            viewModel.sheetHandler.pushSheet(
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
