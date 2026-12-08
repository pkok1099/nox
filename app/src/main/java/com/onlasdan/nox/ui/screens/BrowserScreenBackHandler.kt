package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.state.NoxSheet

/**
 * Reports whether a topmost overlay (page info, drawer or fullscreen) is open
 * and should consume the back press.
 */
internal fun hasBrowserOverlayToClose(
    state: BrowserScreenState,
    chrome: BrowserScreenChrome,
    activePageInfo: NoxSheet.PageInfoSheet?,
): Boolean =
    activePageInfo != null ||
        chrome.rightExt.state.isRightSidebarOpen ||
        chrome.leftDrawerOpen.value ||
        state.isFullScreen

/**
 * Reports whether closable content (view source, reader, find bar, address
 * editor) is open, or the active tab can navigate back.
 */
internal fun hasBrowserContentToClose(state: BrowserScreenState): Boolean {
    val canGoBackInTab = state.activeTab != null && !state.activeTab.isHomepage
    return state.viewSourceHtml != null ||
        state.readerContent != null ||
        state.isFindOpen ||
        state.isEditingAddress ||
        canGoBackInTab
}

/**
 * Handles the back press for the topmost overlays, in the same order as the
 * previous inline `when`: page info, right drawer, left drawer, fullscreen,
 * view source. Returns whether the press was consumed.
 */
internal fun handleBrowserBackTop(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
): Boolean {
    val activePageInfo = (state.morphStack.lastOrNull() as? MorphSheet.Picker)?.sheet as? NoxSheet.PageInfoSheet
    when {
        activePageInfo != null -> actions.onPopMorph()
        chrome.rightExt.state.isRightSidebarOpen -> chrome.rightExt.actions.onCloseRightSidebar()
        chrome.leftDrawerOpen.value -> chrome.leftDrawerOpen.value = false
        state.isFullScreen -> actions.onExitFullScreen()
        state.viewSourceHtml != null -> actions.onCloseViewSource()
        else -> return false
    }
    return true
}

/**
 * Handles the back press for the remaining closable content, in the same order
 * as the previous inline `when`: reader, find bar, address editor, then tab
 * navigation.
 */
internal fun handleBrowserBackBottom(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    onClearFocus: () -> Unit,
) {
    when {
        state.readerContent != null -> {
            actions.onCloseReader()
        }

        state.isFindOpen -> {
            onClearFocus()
            actions.onCloseFind()
        }

        state.isEditingAddress -> {
            onClearFocus()
            actions.onCancelEditAddress()
        }

        state.activeTab != null && !state.activeTab.isHomepage -> {
            actions.onBack()
        }
    }
}

/**
 * Handles the system back press for the browser screen, from the topmost
 * overlay down to navigating back in the active tab.
 */
@Composable
internal fun BrowserScreenBackHandler(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val activePageInfo = (state.morphStack.lastOrNull() as? MorphSheet.Picker)?.sheet as? NoxSheet.PageInfoSheet
    val clearFocusAndHideKeyboard: () -> Unit = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }
    BackHandler(
        enabled = hasBrowserOverlayToClose(state, chrome, activePageInfo) || hasBrowserContentToClose(state),
    ) {
        if (!handleBrowserBackTop(state, actions, chrome)) {
            handleBrowserBackBottom(state, actions, clearFocusAndHideKeyboard)
        }
    }
}
