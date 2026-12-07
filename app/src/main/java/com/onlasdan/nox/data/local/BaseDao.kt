package com.onlasdan.nox.data.local

import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Update

/**
 * Generic base Room DAO providing standard suspend CRUD operations shared across all local entities.
 */
interface BaseDao<T> {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntity(entity: T): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntities(entities: List<T>): List<Long>

    @Update
    suspend fun updateEntity(entity: T)

    @Delete
    suspend fun deleteEntity(entity: T)

    @Delete
    suspend fun deleteEntities(entities: List<T>)
}
