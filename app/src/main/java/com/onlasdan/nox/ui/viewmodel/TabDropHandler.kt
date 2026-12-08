package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.TabGroup
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.ui.state.BrowserTab
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val ACCENT_COLOR_HEX = 0xFFE4572EL

/**
 * Applies tab drops onto tabs and reorders tabs inside the tab list and groups.
 */
internal class TabDropHandler(
    private val repository: NoxRepository,
    private val scope: CoroutineScope,
    private val getTabs: () -> List<BrowserTab>,
    private val setTabs: (List<BrowserTab>) -> Unit,
    private val onPersistTabs: () -> Unit,
) {
    /**
     * Adds the dragged tab to one group entry, dropping the group when empty.
     * @param group the group entry to update.
     * @param draggedTabId the dragged tab id.
     * @param targetGroup the group containing the target tab.
     */
    private fun addDraggedToGroupEntry(
        group: TabGroup,
        draggedTabId: Long,
        targetGroup: TabGroup,
    ): TabGroup? {
        val withoutDragged = group.memberTabIds.filterNot { it == draggedTabId }
        return when {
            group.id == targetGroup.id -> {
                group.copy(
                    memberTabIds = withoutDragged + draggedTabId,
                    isCollapsed = false,
                )
            }

            withoutDragged.isEmpty() -> {
                null
            }

            else -> {
                group.copy(memberTabIds = withoutDragged)
            }
        }
    }

    private fun addDraggedToTargetGroup(
        cfg: NoxSettings,
        draggedTabId: Long,
        targetGroup: TabGroup,
    ): NoxSettings {
        val updated =
            cfg.tabGroups.mapNotNull { g -> addDraggedToGroupEntry(g, draggedTabId, targetGroup) }
        return cfg.copy(tabGroups = updated)
    }

    /**
     * Moves the target tab into the group that contains the dragged tab.
     * @param cfg the current settings.
     * @param targetTabId the target tab id.
     * @param draggedGroup the group containing the dragged tab.
     */
    private fun moveTargetIntoDraggedGroup(
        cfg: NoxSettings,
        targetTabId: Long,
        draggedGroup: TabGroup,
    ): NoxSettings {
        val updated =
            cfg.tabGroups.map { g ->
                if (g.id == draggedGroup.id) {
                    g.copy(
                        memberTabIds = g.memberTabIds.filterNot { it == targetTabId } + targetTabId,
                        isCollapsed = false,
                    )
                } else {
                    g
                }
            }
        return cfg.copy(tabGroups = updated)
    }

    /**
     * Creates a new group holding the target and dragged tabs.
     * @param cfg the current settings.
     * @param draggedTabId the dragged tab id.
     * @param targetTabId the target tab id.
     */
    private fun createGroupForDrop(
        cfg: NoxSettings,
        draggedTabId: Long,
        targetTabId: Long,
    ): NoxSettings {
        val newGroup =
            TabGroup(
                id = System.currentTimeMillis(),
                name = "Group ${cfg.tabGroups.size + 1}",
                colorHex = ACCENT_COLOR_HEX,
                memberTabIds = listOf(targetTabId, draggedTabId),
                isCollapsed = false,
            )
        return cfg.copy(tabGroups = cfg.tabGroups + newGroup)
    }

    /**
     * Applies a tab drop onto another tab to the tab groups.
     * @param cfg the current settings.
     * @param draggedTabId the dragged tab id.
     * @param targetTabId the target tab id.
     */
    public fun applyTabDrop(
        cfg: NoxSettings,
        draggedTabId: Long,
        targetTabId: Long,
    ): NoxSettings {
        val targetGroup = cfg.tabGroups.firstOrNull { targetTabId in it.memberTabIds }
        val draggedGroup = cfg.tabGroups.firstOrNull { draggedTabId in it.memberTabIds }
        return when {
            targetGroup != null -> addDraggedToTargetGroup(cfg, draggedTabId, targetGroup)
            draggedGroup != null -> moveTargetIntoDraggedGroup(cfg, targetTabId, draggedGroup)
            else -> createGroupForDrop(cfg, draggedTabId, targetTabId)
        }
    }

    /**
     * Finds the insertion index for a tab id inside a list of items.
     * @param items the items to search.
     * @param targetTabId the target tab id, may be null for the end.
     * @param idOf the tab id of an item.
     */
    private fun <T> insertionIndex(
        items: List<T>,
        targetTabId: Long?,
        idOf: (T) -> Long,
    ): Int {
        if (targetTabId == null) {
            return items.size
        }
        val idx = items.indexOfFirst { idOf(it) == targetTabId }
        return if (idx >= 0) {
            idx
        } else {
            items.size
        }
    }

    /**
     * Moves a tab to a new position in the tab list, or null when it is missing.
     * @param draggedTabId the dragged tab id.
     * @param targetTabId the target tab id, may be null for the end.
     */
    public fun moveTabToPosition(draggedTabId: Long, targetTabId: Long?): BrowserTab? {
        val currentTabs = getTabs().toMutableList()
        val fromIdx = currentTabs.indexOfFirst { it.id == draggedTabId }
        if (fromIdx < 0) {
            return null
        }
        val draggedTab = currentTabs.removeAt(fromIdx)
        val toIdx = insertionIndex(currentTabs, targetTabId) { it.id }
        currentTabs.add(toIdx.coerceIn(0, currentTabs.size), draggedTab)
        setTabs(currentTabs)
        onPersistTabs()
        return draggedTab
    }

    /**
     * Moves a tab between groups after a list reorder.
     * @param groups the groups to update.
     * @param draggedTabId the dragged tab id.
     * @param targetTabId the target tab id, may be null.
     * @param targetGroupId the target group id, may be null.
     */
    private fun moveTabInGroups(
        groups: List<TabGroup>,
        draggedTabId: Long,
        targetTabId: Long? = null,
        targetGroupId: Long? = null,
    ): List<TabGroup> =
        groups.mapNotNull { g ->
            val without = g.memberTabIds.filterNot { it == draggedTabId }.toMutableList()
            if (targetGroupId != null && g.id == targetGroupId) {
                without.add(insertionIndex(without, targetTabId) { it }, draggedTabId)
                g.copy(memberTabIds = without, isCollapsed = false)
            } else if (without.isEmpty()) {
                null
            } else {
                g.copy(memberTabIds = without)
            }
        }

    /**
     * Persists a tab reorder into the tab groups.
     * @param draggedTabId the dragged tab id.
     * @param targetTabId the target tab id, may be null.
     * @param targetGroupId the target group id, may be null.
     */
    public fun moveTabBetweenGroups(
        draggedTabId: Long,
        targetTabId: Long?,
        targetGroupId: Long?,
    ) {
        scope.launch {
            repository.updateSettings { cfg ->
                cfg.copy(tabGroups = moveTabInGroups(cfg.tabGroups, draggedTabId, targetTabId, targetGroupId))
            }
        }
    }
}
