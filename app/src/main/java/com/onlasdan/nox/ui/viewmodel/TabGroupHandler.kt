package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.TabGroup
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.ui.state.BrowserTab
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * The dependencies of [TabGroupHandler].
 */
internal data class TabGroupDeps(
    /** The repository for settings updates. */
    val repository: NoxRepository,
    /** The coroutine scope for settings updates. */
    val scope: CoroutineScope,
    /** The provider for a unique localized default group name. */
    val defaultGroupName: (List<TabGroup>) -> String,
)

/**
 * Creates, updates, moves and closes tab groups, and strips tabs from groups.
 */
internal class TabGroupHandler(
    private val deps: TabGroupDeps,
    private val findTab: (Long) -> BrowserTab?,
    private val getTabGroups: () -> List<TabGroup>,
    private val onCloseTab: (Long) -> Unit,
) {
    /**
     * Removes one tab from a group, dropping the group when it becomes empty.
     * @param group the group to strip.
     * @param tabId the tab id to remove.
     */
    public fun removeTabFromGroupEntry(group: TabGroup, tabId: Long): TabGroup? =
        if (tabId !in group.memberTabIds) {
            group
        } else {
            val next = group.memberTabIds.filterNot { it == tabId }
            if (next.isEmpty()) {
                null
            } else {
                group.copy(memberTabIds = next)
            }
        }

    /**
     * Removes one tab from every group it belongs to.
     * @param groups the groups to strip.
     * @param tabId the tab id to remove.
     */
    private fun stripTabFromGroups(groups: List<TabGroup>, tabId: Long): List<TabGroup> =
        groups.mapNotNull { g -> removeTabFromGroupEntry(g, tabId) }

    /**
     * Creates a new tab group with one initial member tab.
     * @param id the group id.
     * @param name the group name.
     * @param colorHex the group color.
     * @param initialTabId the first member tab id, may be null.
     */
    private fun newTabGroup(
        id: Long,
        name: String,
        colorHex: Long,
        initialTabId: Long? = null,
    ): TabGroup =
        TabGroup(
            id = id,
            name = name,
            colorHex = colorHex,
            memberTabIds =
                if (initialTabId != null) {
                    listOf(initialTabId)
                } else {
                    emptyList()
                },
            isCollapsed = false,
        )

    private fun insertTabGroup(
        cfg: NoxSettings,
        initialTabId: Long? = null,
        name: String,
        colorHex: Long,
    ): NoxSettings {
        val newId = System.currentTimeMillis()
        val stripped =
            if (initialTabId != null) {
                stripTabFromGroups(cfg.tabGroups, initialTabId)
            } else {
                cfg.tabGroups
            }
        val resolvedName = name.trim().ifBlank { deps.defaultGroupName(stripped) }
        return cfg.copy(tabGroups = stripped + newTabGroup(newId, resolvedName, colorHex, initialTabId))
    }

    /**
     * Creates a new tab group.
     */
    public fun createTabGroup(
        initialTabId: Long?,
        name: String,
        colorHex: Long,
    ) {
        val targetTab = initialTabId?.let { id -> findTab(id) }
        if (targetTab != null && targetTab.isIncognito) {
            return
        }
        deps.scope.launch {
            deps.repository.updateSettings { cfg -> insertTabGroup(cfg, initialTabId, name, colorHex) }
        }
    }

    /**
     * Performs the move tab to group operation.
     * @param tabId the tab id.
     * @param targetGroupId the target group id.
     */
    public fun moveTabToGroup(tabId: Long, targetGroupId: Long) {
        val tab = findTab(tabId) ?: return
        if (tab.isIncognito) {
            return
        }
        deps.scope.launch {
            deps.repository.updateSettings { cfg ->
                val updated =
                    cfg.tabGroups.mapNotNull { g ->
                        val without = g.memberTabIds.filterNot { it == tabId }
                        when {
                            g.id == targetGroupId -> g.copy(memberTabIds = without + tabId, isCollapsed = false)
                            without.isEmpty() -> null
                            else -> g.copy(memberTabIds = without)
                        }
                    }
                cfg.copy(tabGroups = updated)
            }
        }
    }

    /**
     * Deletes the tab from group.
     * @param tabId the tab id.
     */
    public fun removeTabFromGroup(tabId: Long) {
        deps.scope.launch {
            deps.repository.updateSettings { cfg ->
                cfg.copy(tabGroups = cfg.tabGroups.mapNotNull { g -> removeTabFromGroupEntry(g, tabId) })
            }
        }
    }

    /**
     * Closes the tab group.
     * @param groupId the group id.
     */
    public fun closeTabGroup(groupId: Long) {
        val group = getTabGroups().firstOrNull { it.id == groupId } ?: return
        val memberIds = group.memberTabIds.toSet()
        deps.scope.launch {
            deps.repository.updateSettings { cfg ->
                cfg.copy(tabGroups = cfg.tabGroups.filterNot { it.id == groupId })
            }
        }
        memberIds.forEach { id -> onCloseTab(id) }
    }
}
