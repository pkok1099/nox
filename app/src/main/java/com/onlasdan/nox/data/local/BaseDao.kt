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
    public suspend fun insertEntity(entity: T): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun insertEntities(entities: List<T>): List<Long>

    @Update
    public suspend fun updateEntity(entity: T)

    @Delete
    public suspend fun deleteEntity(entity: T)

    @Delete
    public suspend fun deleteEntities(entities: List<T>)
}
