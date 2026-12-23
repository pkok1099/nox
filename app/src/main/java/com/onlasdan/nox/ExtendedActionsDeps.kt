package com.onlasdan.nox

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.navigation.NavHostController
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.state.ExtendedFeaturesActions
import com.onlasdan.nox.ui.state.ExtendedFeaturesBundle
import com.onlasdan.nox.ui.state.ExtendedFeaturesState
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel

/** The dependencies of the extended features actions. */
internal data class ExtendedActionsDeps(
    /** The navigation controller. */
    val navController: NavHostController,
    /** The activity context. */
    val context: Context,
    /** The live browser-root state. */
    val currentIsAtBrowserRoot: State<Boolean>,
    /** The live settings state. */
    val currentSettings: State<NoxSettings>,
)

/** Attaches the first half of the extended features actions. */
internal fun ExtendedFeaturesActions.withFirstHalfActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions {
    var actions = this
    actions = actions.withAdBlockingAActions(viewModel, deps)
    actions = actions.withAdBlockingBActions(viewModel)
    actions = actions.withScriptsActions(viewModel, deps)
    actions = actions.withTranslateReadAloudActions(viewModel, deps)
    actions = actions.withSnifferNetworkAActions(viewModel, deps)
    actions =
        actions.withSnifferNetworkBActions(viewModel, deps)
    actions = actions.withSavedPagesActions(viewModel, deps)
    actions = actions.withPasswordsActions(viewModel, deps)
    actions =
        actions.withWebDavBackupActions(viewModel, deps)
    actions = actions.withClipboardHomeGameAActions(viewModel, deps)
    return actions
}

/** Attaches the second half of the extended features actions. */
internal fun ExtendedFeaturesActions.withSecondHalfActions(
    viewModel: BrowserViewModel,
    deps: ExtendedActionsDeps,
): ExtendedFeaturesActions {
    var actions = this
    actions = actions.withClipboardHomeGameBActions(viewModel)
    actions = actions.withHistorySearchActions(viewModel)
    actions = actions.withBookmarksActions(viewModel)
    actions = actions.withUiTogglesAActions(viewModel, deps)
    actions = actions.withUiTogglesBActions(viewModel, deps)
    actions = actions.withSidebarTabGroupsA1Actions(viewModel, deps)
    actions = actions.withSidebarTabGroupsA2Actions(viewModel, deps)
    actions = actions.withSidebarTabGroupsBActions(viewModel, deps)
    actions = actions.withMiscActions(viewModel)
    return actions
}

/**
 * Builds the extended features actions, remembering them across recompositions.
 */
@Composable
internal fun rememberExtendedActions(nav: NoxAppNavScope): ExtendedFeaturesActions {
    val currentIsAtBrowserRoot = rememberUpdatedState(nav.isAtBrowserRoot)
    val currentSettings = rememberUpdatedState(nav.scope.theme.settings)
    val deps =
        ExtendedActionsDeps(
            navController = nav.navController,
            context = nav.context,
            currentIsAtBrowserRoot = currentIsAtBrowserRoot,
            currentSettings = currentSettings,
        )
    return remember(nav.scope.viewModel, nav.navController, nav.context) {
        ExtendedFeaturesActions()
            .withFirstHalfActions(nav.scope.viewModel, deps)
            .withSecondHalfActions(nav.scope.viewModel, deps)
    }
}

/**
 * Builds the extended features bundle from the collected app state.
 */
@Composable
internal fun rememberExtendedFeaturesBundle(nav: NoxAppNavScope): ExtendedFeaturesBundle {
    val actions = rememberExtendedActions(nav)
    val state = buildExtendedFeaturesState(nav)
    return ExtendedFeaturesBundle(state = state, actions = actions)
}

/**
 * Builds the extended features state from the collected app state.
 */
internal fun buildExtendedFeaturesState(nav: NoxAppNavScope): ExtendedFeaturesState {
    val partA = buildExtendedFeaturesStatePartA(nav)
    val partB = partA.buildExtendedFeaturesStatePartB(nav)
    return partB.buildExtendedFeaturesStatePartC(nav)
}

/**
 * Builds the first part of the extended features state.
 */
internal fun buildExtendedFeaturesStatePartA(nav: NoxAppNavScope): ExtendedFeaturesState {
    val state = nav.scope.state
    return ExtendedFeaturesState(
        savedPasswords = state.savedPasswords,
        searchHistory = state.searchHistory,
        historySearchQuery = state.historySearchQuery,
        searchedHistory = state.searchedHistory,
        userScripts = state.userScripts,
        savedPages = state.savedPages,
        adFilterSubscriptions = state.adFilterSubscriptions,
        networkLogs = state.networkLogs,
        sniffedResources = state.sniffedResources,
        blockedSessionCount = state.blockedSessionCount,
        activeTabBlockedCount = state.activeTabBlockedCount,
    )
}

/**
 * Builds the second part of the extended features state.
 */
internal fun ExtendedFeaturesState.buildExtendedFeaturesStatePartB(nav: NoxAppNavScope): ExtendedFeaturesState {
    val state = nav.scope.state
    return copy(
        totalAdsBlocked = state.totalAdsBlocked,
        activeAdRuleCount = state.activeAdRuleCount,
        isUpdatingFilters = state.isUpdatingFilters,
        isUpdatingScripts = state.isUpdatingScripts,
        isSyncingWebDav = state.isSyncingWebDav,
        pendingBackupConfirmation = state.pendingBackupConfirmation,
        pendingLocalBackupConfirmation = state.pendingLocalBackupConfirmation,
        isRefreshingLocalData = state.isRefreshingLocalData,
        isGameMode = state.isGameMode,
        readAloudState = state.readAloudState,
        pendingPasswordSave = state.pendingPasswordSave,
        contextMenuTarget = state.contextMenuTarget,
    )
}

/**
 * Builds the third part of the extended features state.
 */
internal fun ExtendedFeaturesState.buildExtendedFeaturesStatePartC(nav: NoxAppNavScope): ExtendedFeaturesState {
    val state = nav.scope.state
    val activeSearchEngineName =
        UrlHelper.extractSuggestionQuery(state.addressInput, nav.scope.theme.effectiveSettings)?.engine?.name
            ?: nav.scope.theme.effectiveSettings.searchEngineName
    return copy(
        isIncognitoMode = state.pendingIncognito,
        isRightSidebarOpen = state.isRightSidebarOpen,
        rightSidebarForceTabs = state.rightSidebarForceTabs,
        rightSidebarForceHistory = state.rightSidebarForceHistory,
        tabFavicons = state.tabFavicons,
        tabThumbnails = state.tabThumbnails,
        recentlyClosedTabs = state.recentlyClosedTabs,
        isLoadingSuggestions = state.isLoadingSuggestions,
        activeSearchEngineName = activeSearchEngineName,
        isLoadingReader = state.isLoadingReader,
        pendingReaderConfirm = state.pendingReaderConfirm,
    )
}

internal fun ExtendedFeaturesActions.withMiscActions(viewModel: BrowserViewModel): ExtendedFeaturesActions =
    copy(
        onMoveTabToGroup = viewModel.tabGroupHandler::moveTabToGroup,
        onRemoveTabFromGroup = viewModel.tabGroupHandler::removeTabFromGroup,
    )
