package com.onlasdan.nox.ui.viewmodel

import kotlinx.coroutines.launch

/**
 * Changes the tab display form, the sidebar content and the address bar button.
 */
internal class TabDisplayHandler(
    private val state: BrowserState,
    private val sheetHandler: SheetHandler,
) {
    /**
     * Performs the select tab display form operation.
     * @param choice the choice.
     */
    public fun selectTabDisplayForm(choice: String) {
        state.scope.launch {
            state.repository.updateSettings { it.copy(tabDisplayForm = choice) }
        }
        sheetHandler.popSheet()
    }

    /**
     * Toggles the tab display form.
     */
    public fun toggleTabDisplayForm() {
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                val next =
                    if (cfg.tabDisplayForm == "Grid") {
                        "List"
                    } else {
                        "Grid"
                    }
                cfg.copy(tabDisplayForm = next)
            }
        }
    }

    /**
     * Performs the select right sidebar content operation.
     * @param choice the choice.
     */
    public fun selectRightSidebarContent(choice: String) {
        state.scope.launch {
            state.repository.updateSettings { it.copy(rightSidebarContent = choice) }
        }
        sheetHandler.popSheet()
    }

    /**
     * Performs the select address bar button operation.
     * @param choice the choice.
     */
    public fun selectAddressBarButton(choice: String) {
        state.scope.launch {
            state.repository.updateSettings { it.copy(addressBarButton = choice) }
        }
        sheetHandler.popSheet()
    }
}
