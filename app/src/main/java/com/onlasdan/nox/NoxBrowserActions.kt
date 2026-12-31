package com.onlasdan.nox

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onlasdan.nox.ui.screens.BrowserScreen
import com.onlasdan.nox.ui.screens.BrowserScreenActions
import com.onlasdan.nox.ui.screens.BrowserScreenState
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel
import com.onlasdan.nox.webview.WebViewPool

@Composable
internal fun collectBrowserScreenStatePartA(viewModel: BrowserViewModel, webViewPool: WebViewPool): BrowserScreenState {
    val activeTab by viewModel.state.activeTab.collectAsStateWithLifecycle()
    val tabs by viewModel.state.tabs.collectAsStateWithLifecycle()
    val bookmarks by viewModel.state.bookmarks.collectAsStateWithLifecycle()
    val downloads by viewModel.state.downloads.collectAsStateWithLifecycle()
    val effectiveSettings = collectEffectiveSettings(viewModel)
    val appPreferences by viewModel.state.appPreferences.collectAsStateWithLifecycle()
    val dnsTestState by viewModel.dnsTestHandler.dnsTestState.collectAsStateWithLifecycle()
    val cacheSizeMb by viewModel.cacheHandler.cacheSizeMb.collectAsStateWithLifecycle()
    return BrowserScreenState(
        activeTab = activeTab,
        tabs = tabs,
        tabsFlow = viewModel.state.tabs,
        activeTabFlow = viewModel.state.activeTab,
        bookmarks = bookmarks,
        downloads = downloads,
        settings = effectiveSettings,
        appPreferences = appPreferences,
        dnsTestState = dnsTestState,
        cacheSizeMb = cacheSizeMb,
        webViewPool = webViewPool,
    )
}

@Composable
internal fun BrowserScreenState.collectBrowserScreenStatePartB(viewModel: BrowserViewModel): BrowserScreenState {
    val morphStack by viewModel.state.morphStack.collectAsStateWithLifecycle()
    val pendingIncognito by viewModel.state.pendingIncognito.collectAsStateWithLifecycle()
    val favorites by viewModel.state.favorites.collectAsStateWithLifecycle()
    val history by viewModel.state.history.collectAsStateWithLifecycle()
    val isEditingAddress by viewModel.state.isEditingAddress.collectAsStateWithLifecycle()
    val addressInput by viewModel.state.addressInput.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestionHandler.suggestions.collectAsStateWithLifecycle()
    return copy(
        morphStack = morphStack,
        isIncognitoNext = pendingIncognito,
        favorites = favorites,
        recentHistory = history,
        isEditingAddress = isEditingAddress,
        addressInput = addressInput,
        suggestions = suggestions,
    )
}

@Composable
internal fun BrowserScreenState.collectBrowserScreenStatePartC(viewModel: BrowserViewModel): BrowserScreenState {
    val isFindOpen by viewModel.state.isFindOpen.collectAsStateWithLifecycle()
    val findQuery by viewModel.state.findQuery.collectAsStateWithLifecycle()
    val findMatchCount by viewModel.state.findMatchCount.collectAsStateWithLifecycle()
    val findActiveIndex by viewModel.state.findActiveIndex.collectAsStateWithLifecycle()
    val viewSourceHtml by viewModel.state.viewSourceHtml.collectAsStateWithLifecycle()
    val readerContent by viewModel.state.readerContent.collectAsStateWithLifecycle()
    val toolbarsHidden by viewModel.state.toolbarsHidden.collectAsStateWithLifecycle()
    return copy(
        isFindOpen = isFindOpen,
        findQuery = findQuery,
        findMatchCount = findMatchCount,
        findActiveIndex = findActiveIndex,
        viewSourceHtml = viewSourceHtml,
        readerContent = readerContent,
        toolbarsHidden = toolbarsHidden,
    )
}

@Composable
internal fun BrowserScreenState.collectBrowserScreenStatePartD(viewModel: BrowserViewModel): BrowserScreenState {
    val isFullScreen by viewModel.state.isFullScreen.collectAsStateWithLifecycle()
    val menuLowerToHalfTrigger by viewModel.state.menuLowerToHalfTrigger.collectAsStateWithLifecycle()
    val menuDismissTrigger by viewModel.state.menuDismissTrigger.collectAsStateWithLifecycle()
    return copy(
        isFullScreen = isFullScreen,
        webViewPool = webViewPool,
        menuLowerToHalfTrigger = menuLowerToHalfTrigger,
        menuDismissTrigger = menuDismissTrigger,
    )
}

@Composable
internal fun BrowserDestination(
    viewModel: BrowserViewModel,
    webViewPool: WebViewPool,
    handleMenuAction: (String) -> Unit,
) {
    val state = collectBrowserScreenState(viewModel, webViewPool)
    val actions = buildBrowserScreenActions(viewModel, handleMenuAction)
    BrowserScreen(
        state = state,
        actions = actions,
    )
}

@Composable
internal fun collectBrowserScreenState(viewModel: BrowserViewModel, webViewPool: WebViewPool): BrowserScreenState {
    val partA = collectBrowserScreenStatePartA(viewModel, webViewPool)
    val partB = partA.collectBrowserScreenStatePartB(viewModel)
    val partC = partB.collectBrowserScreenStatePartC(viewModel)
    return partC.collectBrowserScreenStatePartD(viewModel)
}

@Composable
internal fun buildBrowserScreenActions(
    viewModel: BrowserViewModel,
    handleMenuAction: (String) -> Unit,
): BrowserScreenActions {
    var actions = BrowserScreenActions()
    actions = applyBrowserScreenActionsFirst(actions, viewModel, handleMenuAction)
    actions = applyBrowserScreenActionsSecond(actions, viewModel)
    return actions
}

@Composable
internal fun applyBrowserScreenActionsFirst(
    actions: BrowserScreenActions,
    viewModel: BrowserViewModel,
    handleMenuAction: (String) -> Unit,
): BrowserScreenActions {
    var result = actions.withAddressActions(viewModel)
    result = result.withNavigationAActions(viewModel)
    result = result.withNextLaunchCleanupActions(viewModel)
    result = result.withNavigationBAActions(viewModel, handleMenuAction)
    result = result.withNavigationBBAActions(viewModel)
    result = result.withNavigationBBBActions(viewModel)
    result = result.withFindReaderAAActions(viewModel)
    result = result.withFindReaderABActions(viewModel)
    result = result.withFindReaderBActions(viewModel)
    result = result.withSettingsPickersAAAActions(viewModel)
    result = result.withSettingsPickersAABActions(viewModel)
    return result
}

@Composable
internal fun applyBrowserScreenActionsSecond(
    actions: BrowserScreenActions,
    viewModel: BrowserViewModel,
): BrowserScreenActions {
    var result = actions.withSettingsPickersABActions(viewModel)
    result = result.withSettingsPickersBActions(viewModel)
    result = result.withDataAAActions(viewModel)
    result = result.withDataABActions(viewModel)
    result = result.withDataBAAActions(viewModel)
    result = result.withDataBABAActions(viewModel)
    result = result.withDataBABBActions(viewModel)
    result = result.withDataBBActions(viewModel)
    result = result.withNetworkToastActions(viewModel)
    result = result.withPickersAActions(viewModel)
    result = result.withPickersBActions(viewModel)
    return result
}
