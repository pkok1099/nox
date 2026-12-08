package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.model.DEFAULT_CONTEXT_MENU_ITEMS
import com.onlasdan.nox.data.model.DEFAULT_MVP_MENU_ITEMS
import com.onlasdan.nox.data.model.NoxSettings
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Edits the menu and context menu items.
 */
internal class MenuSettingsHandler(private val state: BrowserState) {
    /**
     * Toggles the menu item in menu.
     * @param item the item.
     */
    public fun toggleMenuItemInMenu(item: String) {
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                val list = cfg.activeMenuItems.toMutableList()
                if (list.contains(item)) {
                    if (list.size > 1) {
                        list.remove(item)
                    }
                } else {
                    list.add(item)
                }
                cfg.copy(activeMenuItems = list)
            }
        }
    }

    /**
     * Moves a menu item one step up or down in the settings.
     * @param cfg the current settings.
     * @param item the menu item to move.
     * @param up whether to move it up.
     */
    private fun moveMenuItemInList(
        cfg: NoxSettings,
        item: String,
        up: Boolean,
    ): NoxSettings {
        val list = cfg.activeMenuItems.toMutableList()
        val idx = list.indexOf(item)
        if (idx < 0) {
            return cfg
        }
        val swapIdx =
            if (up) {
                idx - 1
            } else {
                idx + 1
            }
        if (swapIdx in list.indices) {
            val tmp = list[swapIdx]
            list[swapIdx] = list[idx]
            list[idx] = tmp
        }
        return cfg.copy(activeMenuItems = list)
    }

    /**
     * Performs the move menu item operation.
     * @param item the item.
     * @param up the up.
     */
    public fun moveMenuItem(item: String, up: Boolean) {
        state.scope.launch {
            state.repository.updateSettings { cfg -> moveMenuItemInList(cfg, item, up) }
        }
    }

    /**
     * Performs the reorder menu items operation.
     * @param newOrder the new order.
     */
    public fun reorderMenuItems(newOrder: List<String>) {
        if (newOrder.isEmpty()) {
            return
        }
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                val sanitized = newOrder.distinct().filter { cfg.activeMenuItems.contains(it) }
                val remaining = cfg.activeMenuItems.filterNot { sanitized.contains(it) }
                val merged = sanitized + remaining
                if (cfg.activeMenuItems == merged) {
                    cfg
                } else {
                    cfg.copy(activeMenuItems = merged)
                }
            }
        }
    }

    /**
     * Resets the menu items.
     */
    public fun resetMenuItems() {
        state.scope.launch {
            state.repository.updateSettings { it.copy(activeMenuItems = DEFAULT_MVP_MENU_ITEMS) }
        }
    }

    /**
     * Toggles the context menu item.
     * @param id the id.
     */
    public fun toggleContextMenuItem(id: String) {
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                cfg.copy(
                    contextMenuItems =
                        cfg.contextMenuItems.map {
                            if (it.id == id) {
                                it.copy(enabled = !it.enabled)
                            } else {
                                it
                            }
                        },
                )
            }
        }
    }

    /**
     * Resets the context menu items.
     */
    public fun resetContextMenuItems() {
        state.scope.launch {
            state.repository.updateSettings { it.copy(contextMenuItems = DEFAULT_CONTEXT_MENU_ITEMS) }
        }
    }
}
