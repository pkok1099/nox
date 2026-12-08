package com.onlasdan.nox.data.local

import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Update

/**
 * Generic base Room DAO providing standard suspend CRUD operations shared across all local entities.
 */
public interface BaseDao<T> {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    /**
     * Inserts the entity.
     * @param entity the entity.
     * @return the entity.
     */
    public suspend fun insertEntity(
        entity: T,
    ): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    /**
     * Inserts the entities.
     * @param entities the entities.
     * @return the entities.
     */
    public suspend fun insertEntities(
        entities: List<T>,
    ): List<Long>

    @Update
    /**
     * Updates the entity.
     * @param entity the entity.
     */
    public suspend fun updateEntity(
        entity: T,
    )

    @Delete
    /**
     * Deletes the entity.
     * @param entity the entity.
     */
    public suspend fun deleteEntity(
        entity: T,
    )

    @Delete
    /**
     * Deletes the entities.
     * @param entities the entities.
     */
    public suspend fun deleteEntities(
        entities: List<T>,
    )
}
