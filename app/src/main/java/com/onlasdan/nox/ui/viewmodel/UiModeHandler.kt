package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.NoxRoute
import kotlinx.coroutines.launch

/**
 * Toggles full screen and game mode, and opens the page info sheet.
 */
internal class UiModeHandler(
    private val state: BrowserState,
    private val sheetHandler: SheetHandler,
) {
    /**
     * Toggles the full screen.
     */
    public fun toggleFullScreen() {
        val next = !state.isFullScreenMutable.value
        state.isFullScreenMutable.value = next
        state.collapsePillPanel()
        state.navigateEventMutable.value = NoxRoute.Browser
    }

    /**
     * Performs the exit full screen operation.
     */
    public fun exitFullScreen() {
        state.isFullScreenMutable.value = false
    }

    /**
     * Toggles the game mode.
     */
    public fun toggleGameMode() {
        val next = !state.isGameModeMutable.value
        state.isGameModeMutable.value = next
        state.isFullScreenMutable.value = next
        state.scope.launch { state.repository.setGameModeEnabled(next) }
        state.collapsePillPanel()
        state.navigateEventMutable.value = NoxRoute.Browser
        state.showToast(
            if (next) {
                state.localizedString(R.string.msg_game_mode_on)
            } else {
                state.localizedString(R.string.msg_game_mode_off)
            },
        )
    }

    /**
     * Opens the page info sheet.
     */
    public fun openPageInfoSheet() {
        val tab = state.activeTab.value ?: return
        sheetHandler.pushSheet(
            buildPageInfoSheet(
                tab = tab,
                cfg = state.settings.value,
                state = state,
            ),
        )
    }
}
