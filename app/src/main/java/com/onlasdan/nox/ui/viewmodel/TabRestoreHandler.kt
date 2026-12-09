package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import com.onlasdan.nox.data.local.FaviconCache
import com.onlasdan.nox.data.local.TabEntity
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.TabGroup
import com.onlasdan.nox.data.repository.AppPreferences
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.ui.state.BrowserTab
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

internal data class TabRestoreState(
    val setTabs: (List<BrowserTab>) -> Unit,
    val setActiveTabId: (Long?) -> Unit,
    val mergeFavicons: (Map<Long, Bitmap>) -> Unit,
    val markTabsRestored: () -> Unit,
)

internal data class TabRestoreActions(
    val nextTabId: () -> Long,
    val createInitialTab: (Long, NoxSettings) -> BrowserTab,
    val onPersistTabs: () -> Unit,
)

/**
 * Restores saved tabs on startup, and creates the initial tab when nothing was saved.
 */
internal class TabRestoreHandler(
    private val application: Application,
    private val repository: NoxRepository,
    private val scope: CoroutineScope,
    private val state: TabRestoreState,
    private val actions: TabRestoreActions,
) {
    /**
     * Converts saved tab entities into browser tabs.
     * @param saved the saved tab entities.
     */
    private fun restoredTabs(saved: List<TabEntity>): List<BrowserTab> =
        saved.map {
            BrowserTab(
                id = it.id,
                title = it.title,
                url = it.url,
                domain = it.domain,
                isHomepage = it.isHomepage,
                isIncognito = it.isIncognito,
                isDesktopSite = it.isDesktopSite,
            )
        }

    /**
     * Picks the tab id to activate after restoring saved tabs.
     * @param saved the saved tab entities.
     * @param restored the restored browser tabs.
     * @param prefs the app preferences.
     */
    private fun preferredRestoredTabId(
        saved: List<TabEntity>,
        restored: List<BrowserTab>,
        prefs: AppPreferences,
    ): Long =
        saved.firstOrNull { it.isActive }?.id
            ?: prefs.lastActiveTabId?.takeIf { id -> restored.any { it.id == id } }
            ?: restored.first().id

    /**
     * Drops tab group members that are not valid restored normal tabs.
     * @param cfg the current settings.
     * @param validNormalIds the valid restored normal tab ids.
     */
    private fun cleanedTabGroups(cfg: NoxSettings, validNormalIds: Set<Long>): List<TabGroup> =
        cfg.tabGroups.mapNotNull { g ->
            val members = g.memberTabIds.filter { it in validNormalIds }
            if (members.isEmpty()) {
                null
            } else {
                g.copy(memberTabIds = members)
            }
        }

    /**
     * Removes restored tabs that no longer exist from the tab groups.
     * @param validNormalIds the valid restored normal tab ids.
     */
    private fun cleanTabGroupsForRestoredTabs(validNormalIds: Set<Long>) {
        scope.launch {
            repository.updateSettings { cfg ->
                val cleaned = cleanedTabGroups(cfg, validNormalIds)
                if (cleaned == cfg.tabGroups) {
                    cfg
                } else {
                    cfg.copy(tabGroups = cleaned)
                }
            }
        }
    }

    /**
     * Loads cached favicons for the restored tabs.
     * @param restored the restored browser tabs.
     */
    private fun loadRestoredFavicons(restored: List<BrowserTab>) {
        scope.launch(Dispatchers.IO) {
            val app = application
            val loaded = HashMap<Long, Bitmap>()
            restored.forEach { t ->
                val hasFavicon = !t.isIncognito && !t.isHomepage && t.domain.isNotBlank()
                if (hasFavicon) {
                    FaviconCache.loadOrNull(app, t.domain)?.let { bmp ->
                        loaded[t.id] = bmp
                    }
                }
            }
            state.mergeFavicons(loaded)
        }
    }

    /**
     * Restores the saved tabs into the tab list.
     * @param saved the saved tab entities.
     * @param prefs the app preferences.
     */
    private fun restoreSavedTabs(saved: List<TabEntity>, prefs: AppPreferences) {
        val restored = restoredTabs(saved)
        state.setTabs(restored)
        state.setActiveTabId(preferredRestoredTabId(saved, restored, prefs))
        val validNormalIds = restored.filter { !it.isIncognito }.map { it.id }.toSet()
        cleanTabGroupsForRestoredTabs(validNormalIds)
        loadRestoredFavicons(restored)
    }

    /**
     * Creates the initial tab when no tabs were saved.
     */
    private suspend fun createInitialTabOnStartup() {
        val cfg = repository.getSettingsSnapshot()
        val initialId = actions.nextTabId()
        val initial = actions.createInitialTab(initialId, cfg)
        state.setTabs(listOf(initial))
        state.setActiveTabId(initialId)
        actions.onPersistTabs()
    }

    public fun restoreTabsOnStartup() {
        scope.launch {
            val saved = repository.getSavedTabsSnapshot()
            val prefs = repository.getAppPreferencesSnapshot()
            if (saved.isNotEmpty()) {
                restoreSavedTabs(saved, prefs)
            } else {
                createInitialTabOnStartup()
            }
            state.markTabsRestored()
        }
    }
}
