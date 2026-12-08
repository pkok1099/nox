package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.TabDao
import com.onlasdan.nox.data.local.TabEntity
import kotlinx.coroutines.flow.Flow

/** The saved-tab operations of [NoxRepository]. */
public interface TabOperations {
    /**
     * The tabs as a flow.
     */
    public val tabs: Flow<List<TabEntity>>

    /**
     * Returns a snapshot of the saved tabs snapshot.
     * @return the saved tabs snapshot.
     */
    public suspend fun getSavedTabsSnapshot(): List<TabEntity>

    /**
     * Updates the tabs.
     * @param tabs the tabs.
     */
    public suspend fun saveTabs(tabs: List<TabEntity>)
}

/** Implements [TabOperations] over [TabDao]. */
internal class TabStore(private val tabDao: TabDao) : TabOperations {
    override val tabs: Flow<List<TabEntity>> = tabDao.observeAll()

    override suspend fun getSavedTabsSnapshot(): List<TabEntity> = tabDao.getAllSnapshot()

    override suspend fun saveTabs(tabs: List<TabEntity>) {
        tabDao.replaceAll(tabs)
    }
}
