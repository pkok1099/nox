package com.onlasdan.nox.ui.viewmodel

import kotlinx.coroutines.launch

/**
 * Applies tab drops and reorders tabs from the ui.
 */
internal class TabDropUiHandler(
    private val state: BrowserState,
    private val tabDropHandler: TabDropHandler,
) {
    /**
     * Applies the tab drop on tab.
     * @param draggedTabId the dragged tab id.
     * @param targetTabId the target tab id.
     */
    public fun handleTabDropOnTab(draggedTabId: Long, targetTabId: Long) {
        if (draggedTabId == targetTabId) {
            return
        }
        val dragged = state.tabsMutable.value.firstOrNull { it.id == draggedTabId }
        val target = state.tabsMutable.value.firstOrNull { it.id == targetTabId }
        val isInvalidDrop =
            dragged == null || target == null || dragged?.isIncognito == true || target?.isIncognito == true
        if (isInvalidDrop) {
            return
        }
        state.scope.launch {
            state.repository.updateSettings { cfg -> tabDropHandler.applyTabDrop(cfg, draggedTabId, targetTabId) }
        }
    }

    /**
     * Performs the reorder tab in list operation.
     */
    public fun reorderTabInList(
        draggedTabId: Long,
        targetTabId: Long?,
        targetGroupId: Long?,
    ) {
        if (draggedTabId == targetTabId) {
            return
        }
        val draggedTab = tabDropHandler.moveTabToPosition(draggedTabId, targetTabId) ?: return
        if (!draggedTab.isIncognito) {
            tabDropHandler.moveTabBetweenGroups(draggedTabId, targetTabId, targetGroupId)
        }
    }
}
