package com.onlasdan.nox.ui.viewmodel

import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Renames and collapses tab groups.
 */
internal class TabGroupSettingsHandler(private val state: BrowserState) {
    /**
     * Updates the tab group.
     */
    public fun updateTabGroup(
        groupId: Long,
        name: String,
        colorHex: Long,
    ) {
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                cfg.copy(
                    tabGroups =
                        cfg.tabGroups.map { g ->
                            if (g.id == groupId) {
                                g.copy(name = name.trim().ifBlank { g.name }, colorHex = colorHex)
                            } else {
                                g
                            }
                        },
                )
            }
        }
    }

    /**
     * Toggles the tab group collapsed.
     * @param groupId the group id.
     */
    public fun toggleTabGroupCollapsed(groupId: Long) {
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                cfg.copy(
                    tabGroups =
                        cfg.tabGroups.map { g ->
                            if (g.id == groupId) {
                                g.copy(isCollapsed = !g.isCollapsed)
                            } else {
                                g
                            }
                        },
                )
            }
        }
    }
}
