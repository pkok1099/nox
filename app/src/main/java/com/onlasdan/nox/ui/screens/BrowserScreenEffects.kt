package com.onlasdan.nox.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController

/**
 * Invalidates the backdrop when the homepage is shown, so its blur refreshes
 * after a theme or customization change.
 */
@Composable
internal fun BrowserScreenHomepageBackdropEffect(state: BrowserScreenState, chrome: BrowserScreenChrome) {
    val isOnHomepage = state.activeTab == null || state.activeTab.isHomepage
    LaunchedEffect(isOnHomepage, state.settings.nightMode, state.settings.customization) {
        if (isOnHomepage) {
            chrome.backdropState.invalidate()
        }
    }
}

/**
 * Runs the focus and keyboard effect for the address editor: when editing ends,
 * focus and the keyboard are dismissed and a short cooldown suppresses the top
 * chrome so it does not flash back in.
 */
@Composable
internal fun BrowserScreenEditEffects(state: BrowserScreenState, chrome: BrowserScreenChrome) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var wasEditingAddress by remember { mutableStateOf(false) }
    LaunchedEffect(state.isEditingAddress) {
        if (wasEditingAddress && !state.isEditingAddress) {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            chrome.postEditCooldown.value = true
            kotlinx.coroutines.delay(POST_EDIT_COOLDOWN_MS)
            chrome.postEditCooldown.value = false
        } else if (state.isEditingAddress) {
            chrome.postEditCooldown.value = false
        }
        wasEditingAddress = state.isEditingAddress
    }
}

/**
 * Runs the focus and keyboard effect for find-in-page: when the find bar closes,
 * focus and the keyboard are dismissed.
 */
@Composable
internal fun BrowserScreenFindEffects(state: BrowserScreenState) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val wasFindOpen = remember { booleanArrayOf(state.isFindOpen) }
    SideEffect {
        if (wasFindOpen[0] && !state.isFindOpen) {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
        wasFindOpen[0] = state.isFindOpen
    }
}

/**
 * Closes both side drawers while the address editor, an expanded pill sheet or
 * fullscreen mode is active.
 */
@Composable
internal fun BrowserScreenDrawerCloser(state: BrowserScreenState, chrome: BrowserScreenChrome) {
    val isPillExpanded = state.morphStack.isNotEmpty()
    val isRightDrawerOpen = chrome.rightExt.state.isRightSidebarOpen
    LaunchedEffect(state.isEditingAddress, isPillExpanded, state.isFullScreen) {
        val shouldCloseDrawers = state.isEditingAddress || isPillExpanded || state.isFullScreen
        if (shouldCloseDrawers) {
            if (chrome.leftDrawerOpen.value) {
                chrome.leftDrawerOpen.value = false
            }
            if (isRightDrawerOpen) {
                chrome.rightExt.actions.onCloseRightSidebar()
            }
        }
    }
}
