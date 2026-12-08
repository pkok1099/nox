package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.onlasdan.nox.ui.components.NoxBookmarksDrawerSheet
import com.onlasdan.nox.ui.components.NoxDrawerSide
import com.onlasdan.nox.ui.components.NoxRightSidebarDrawerSheet
import com.onlasdan.nox.ui.components.NoxSideDrawer
import com.onlasdan.nox.ui.state.MorphSheet

/**
 * Left bookmarks drawer of [BrowserScreen].
 */
@Composable
internal fun BoxScope.BrowserLeftDrawer(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
) {
    NoxSideDrawer(
        visible = chrome.leftDrawerOpen.value,
        side = NoxDrawerSide.Left,
        onDismiss = { chrome.leftDrawerOpen.value = false },
        drawerTestTag = "nox_bookmarks_drawer",
    ) {
        NoxBookmarksDrawerSheet(
            activeTab = state.activeTab,
            favorites = state.favorites,
            bookmarks = state.bookmarks,
            onOpenUrl = actions.onOpenUrl,
            onOpenAllBookmarks = { actions.onPushMorph(MorphSheet.Bookmarks) },
            onCloseDrawer = { chrome.leftDrawerOpen.value = false },
        )
    }
}

/**
 * Reports whether the right drawer shows history: forced, or the sidebar
 * content setting when tabs are not forced. Latched while the drawer is
 * open so it does not flip under the user.
 */
@Composable
internal fun rememberRightDrawerShowHistory(state: BrowserScreenState, chrome: BrowserScreenChrome): Boolean {
    val computedShowHistory =
        chrome.rightExt.state.rightSidebarForceHistory ||
            (!chrome.rightExt.state.rightSidebarForceTabs && state.settings.rightSidebarContent == MENU_LABEL_HISTORY)
    var latchedShowHistory by remember { mutableStateOf(computedShowHistory) }
    SideEffect {
        if (chrome.rightExt.state.isRightSidebarOpen) {
            latchedShowHistory = computedShowHistory
        }
    }
    return latchedShowHistory
}

/**
 * Values shared by the right sidebar drawer content, grouped so it takes a
 * single parameter instead of a long parameter list.
 */
internal data class RightSidebarDrawerScope(
    val state: BrowserScreenState,
    val actions: BrowserScreenActions,
    val chrome: BrowserScreenChrome,
    val showHistory: Boolean,
)

/**
 * Content of the right sidebar drawer sheet.
 */
@Composable
internal fun RightSidebarDrawerSheetContent(scope: RightSidebarDrawerScope) {
    NoxRightSidebarDrawerSheet(
        showHistory = scope.showHistory,
        tabs = scope.state.tabs,
        tabGroups = scope.state.settings.tabGroups,
        tabDisplayForm = scope.state.settings.tabDisplayForm,
        activeTabId = scope.state.activeTab?.id,
        isIncognitoMode = scope.chrome.rightExt.state.isIncognitoMode,
        history = scope.state.recentHistory,
        onSelectTab = scope.actions.onSelectTab,
        onCloseTab = scope.actions.onCloseTab,
        onNewTab = scope.actions.onNewTab,
        onToggleIncognitoMode = scope.chrome.rightExt.actions.onToggleIncognitoMode,
        onOpenHistoryUrl = scope.actions.onOpenUrl,
        onDeleteHistoryItem = scope.actions.onDeleteHistoryItem,
        onClearAllHistory = scope.actions.onClearAllHistory,
        onCloseDrawer = {
            scope.chrome.rightExt.actions
                .onCloseRightSidebar()
        },
    )
}

/**
 * Right sidebar drawer of [BrowserScreen].
 */
@Composable
internal fun BoxScope.BrowserRightDrawer(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
) {
    val showHistory = rememberRightDrawerShowHistory(state, chrome)
    NoxSideDrawer(
        visible = chrome.rightExt.state.isRightSidebarOpen,
        side = NoxDrawerSide.Right,
        onDismiss = { chrome.rightExt.actions.onCloseRightSidebar() },
        drawerTestTag = "nox_right_sidebar_drawer",
    ) {
        RightSidebarDrawerSheetContent(RightSidebarDrawerScope(state, actions, chrome, showHistory))
    }
}

/**
 * Unified left and right side drawers of [BrowserScreen].
 */
@Composable
internal fun BoxScope.BrowserScreenDrawers(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
) {
    BrowserLeftDrawer(state, actions, chrome)
    BrowserRightDrawer(state, actions, chrome)
}
