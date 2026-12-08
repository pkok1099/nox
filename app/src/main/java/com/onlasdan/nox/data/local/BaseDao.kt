package com.onlasdan.nox.data.local

import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Update

/**
 * Generic base Room DAO providing standard suspend CRUD operations shared across all local entities.
 */
public interface BaseDao<T> {
    /**
     * Inserts the entity.
     * @param entity the entity.
     * @return the entity.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun insertEntity(
        entity: T,
    ): Long

    /**
     * Inserts the entities.
     * @param entities the entities.
     * @return the entities.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun insertEntities(
        entities: List<T>,
    ): List<Long>

    /**
     * Updates the entity.
     * @param entity the entity.
     */
    @Update
    public suspend fun updateEntity(
        entity: T,
    )

    /**
     * Deletes the entity.
     * @param entity the entity.
     */
    @Delete
    public suspend fun deleteEntity(
        entity: T,
    )

    /**
     * Deletes the entities.
     * @param entities the entities.
     */
    @Delete
    public suspend fun deleteEntities(
        entities: List<T>,
    )
}
