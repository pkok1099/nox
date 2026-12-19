package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.ContextMenuCallbacks
import com.onlasdan.nox.ui.components.SavePasswordActions
import com.onlasdan.nox.ui.state.ExtendedFeaturesBundle
import com.onlasdan.nox.ui.theme.NoxPalette

/**
 * Save-password banner at the top of the screen.
 */
@Composable
internal fun BoxScope.BrowserPasswordBanner(state: BrowserScreenState, ext: ExtendedFeaturesBundle) {
    val pendingPw = ext.state.pendingPasswordSave
    if (pendingPw != null && !state.morphStack.isNotEmpty()) {
        com.onlasdan.nox.ui.components.SavePasswordBanner(
            pending = pendingPw,
            actions =
                SavePasswordActions(
                    onSave = ext.actions.onAcceptPendingPassword,
                    onNever = ext.actions.onNeverPendingPassword,
                    onDismiss = ext.actions.onDismissPendingPassword,
                ),
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 64.dp),
        )
    }
}

/**
 * Long-press context menu dialog for the WebView.
 */
@Composable
internal fun BrowserContextMenuDialog(state: BrowserScreenState, ext: ExtendedFeaturesBundle) {
    val ctxTarget = ext.state.contextMenuTarget
    if (ctxTarget != null) {
        com.onlasdan.nox.ui.components.WebContextMenuDialog(
            target = ctxTarget,
            contextItems = state.settings.contextMenuItems,
            callbacks =
                ContextMenuCallbacks(
                    onAction = ext.actions.onContextMenuAction,
                    onDismiss = ext.actions.onDismissContextMenu,
                ),
        )
    }
}

/**
 * Exit-fullscreen button icon.
 */
@Composable
internal fun BrowserFullscreenExitIcon() {
    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
        Icon(
            imageVector = Icons.Default.FullscreenExit,
            contentDescription = stringResource(R.string.browser_exit_fullscreen),
            tint = Color.White,
        )
    }
}

/**
 * Exit-fullscreen button shown while fullscreen.
 */
@Composable
internal fun BoxScope.BrowserFullscreenExitButton(actions: BrowserScreenActions) {
    Surface(
        modifier =
            Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(16.dp)
                .testTag("exit_fullscreen_button")
                .clickable(onClick = actions.onExitFullScreen),
        shape = CircleShape,
        color = NoxPalette.Glass,
        border = BorderStroke(1.dp, NoxPalette.GlassBorder),
        shadowElevation = 8.dp,
    ) {
        BrowserFullscreenExitIcon()
    }
}

/**
 * Floating overlays of [BrowserScreen]: sniffer badge, read-aloud bar,
 * password banner, context menu and the fullscreen exit button.
 */
@Composable
internal fun BoxScope.BrowserScreenFloatingOverlays(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
) {
    val ext = chrome.rightExt
    BrowserSnifferBadge(state, ext)
    BrowserReadAloudBar(state, ext)
    BrowserPasswordBanner(state, ext)
    BrowserContextMenuDialog(state, ext)
    if (state.isFullScreen) {
        BrowserFullscreenExitButton(actions)
    }
}
