package com.onlasdan.nox.ui.viewmodel

/**
 * Opens and closes the right sidebar.
 */
internal class SidebarHandler(private val state: BrowserState) {
    /**
     * Opens the right sidebar.
     * @param forceTabs the force tabs.
     * @param forceHistory the force history.
     */
    public fun openRightSidebar(forceTabs: Boolean = false, forceHistory: Boolean = false) {
        val isAlreadyOpenForRequest =
            state.isRightSidebarOpenMutable.value &&
                state.rightSidebarForceTabsMutable.value == forceTabs &&
                state.rightSidebarForceHistoryMutable.value == forceHistory
        if (isAlreadyOpenForRequest) {
            return
        }
        state.isEditingAddressMutable.value = false
        state.toolbarsHiddenMutable.value = false
        state.morphStackMutable.value = emptyList()
        state.isPillExpanded = false
        state.rightSidebarForceTabsMutable.value = forceTabs
        state.rightSidebarForceHistoryMutable.value = forceHistory
        state.isRightSidebarOpenMutable.value = true
    }

    /**
     * Closes the right sidebar.
     */
    public fun closeRightSidebar() {
        state.isRightSidebarOpenMutable.value = false
    }
}
