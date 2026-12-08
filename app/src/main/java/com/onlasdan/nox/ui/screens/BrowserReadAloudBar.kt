package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.components.ReadAloudActions
import com.onlasdan.nox.ui.state.ExtendedFeaturesBundle

/**
 * Floating read-aloud bar with playback controls.
 */
@Composable
internal fun BoxScope.BrowserReadAloudBar(state: BrowserScreenState, ext: ExtendedFeaturesBundle) {
    if (ext.state.readAloudState.isActive && !state.morphStack.isNotEmpty()) {
        ReadAloudFloatingBarContent(state, ext)
    }
}

/**
 * Floating read-aloud bar content with playback controls.
 */
@Composable
private fun BoxScope.ReadAloudFloatingBarContent(state: BrowserScreenState, ext: ExtendedFeaturesBundle) {
    com.onlasdan.nox.ui.components.ReadAloudFloatingBar(
        state = ext.state.readAloudState,
        actions = readAloudActions(ext),
        modifier =
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    bottom =
                        if (state.isFullScreen) {
                            18.dp
                        } else {
                            84.dp
                        },
                ),
    )
}

/** Builds the playback actions of the floating read-aloud bar. */
private fun readAloudActions(ext: ExtendedFeaturesBundle): ReadAloudActions =
    ReadAloudActions(
        onPrev = ext.actions.onReadAloudPrev,
        onTogglePlayPause = ext.actions.onReadAloudTogglePause,
        onNext = ext.actions.onReadAloudNext,
        onStop = ext.actions.onReadAloudStop,
        onCycleRate = ext.actions.onReadAloudCycleRate,
    )
