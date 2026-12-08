package com.onlasdan.nox.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
public interface BookmarkDao : BaseDao<BookmarkEntity> {
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    public fun observeAll(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE isFavorite = 1 ORDER BY createdAt ASC")
    public fun observeFavorites(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    public suspend fun getAllSnapshot(): List<BookmarkEntity>

    @Query("SELECT * FROM bookmarks WHERE url = :url LIMIT 1")
    public suspend fun findByUrl(url: String): BookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun insert(bookmark: BookmarkEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun insertAll(bookmarks: List<BookmarkEntity>)

    @Query(
        "SELECT * FROM bookmarks WHERE (',' || LOWER(tags) || ',') LIKE '%,' || LOWER(:tag) || ',%' ORDER BY createdAt DESC",
    )
    public fun observeByTag(tag: String): Flow<List<BookmarkEntity>>

    @Query("UPDATE bookmarks SET tags = :tags WHERE id = :id")
    public suspend fun updateTags(id: Long, tags: String)

    @Query("UPDATE bookmarks SET isFavorite = :isFavorite WHERE id = :id")
    public suspend fun setFavorite(id: Long, isFavorite: Boolean)

    @Query("UPDATE bookmarks SET title = :title, isFavorite = :isFavorite WHERE id = :id")
    public suspend fun updateTitleAndFavorite(
        id: Long,
        title: String,
        isFavorite: Boolean,
    )

    @Query("DELETE FROM bookmarks WHERE id = :id")
    public suspend fun deleteById(id: Long)
}

@Dao
public interface HistoryDao : BaseDao<HistoryEntity> {
    @Query("SELECT * FROM history ORDER BY visitedAt DESC LIMIT 200")
    public fun observeRecent(): Flow<List<HistoryEntity>>

    @Query(
        """
        SELECT * FROM history
        WHERE title LIKE '%' || :query || '%'
           OR domain LIKE '%' || :query || '%'
           OR url LIKE '%' || :query || '%'
        ORDER BY visitedAt DESC
        LIMIT 200
        """,
    )
    public fun search(query: String): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun insert(entry: HistoryEntity)

    @Query(
        """
        UPDATE history
        SET title = :title, visitedAt = :visitedAt
        WHERE id = (SELECT id FROM history WHERE url = :url ORDER BY visitedAt DESC LIMIT 1)
        """,
    )
    public suspend fun updateLatestByUrl(
        url: String,
        title: String,
        visitedAt: Long,
    ): Int

    @Query("DELETE FROM history WHERE id = :id")
    public suspend fun deleteById(id: Long)

    @Query("DELETE FROM history")
    public suspend fun clearAll()
}

@Dao
public interface DownloadDao : BaseDao<DownloadEntity> {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    public fun observeAll(): Flow<List<DownloadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun insert(download: DownloadEntity): Long

    @Query("UPDATE downloads SET status = :status, sizeBytes = :sizeBytes WHERE id = :id")
    public suspend fun updateStatus(
        id: Long,
        status: String,
        sizeBytes: Long,
    )

    @Query("DELETE FROM downloads WHERE id = :id")
    public suspend fun deleteById(id: Long)

    @Query("DELETE FROM downloads")
    public suspend fun clearAll()
}

@Dao
public interface TabDao : BaseDao<TabEntity> {
    @Query("SELECT * FROM tabs ORDER BY position ASC")
    public fun observeAll(): Flow<List<TabEntity>>

    @Query("SELECT * FROM tabs ORDER BY position ASC")
    public suspend fun getAllSnapshot(): List<TabEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun upsertAll(tabs: List<TabEntity>)

    @Query("DELETE FROM tabs")
    public suspend fun clearAll()

    @Transaction
    public suspend fun replaceAll(tabs: List<TabEntity>) {
        clearAll()
        if (tabs.isNotEmpty()) {
            upsertAll(tabs)
        }
    }
}

@Dao
public interface SearchHistoryDao : BaseDao<SearchHistoryEntity> {
    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 50")
    public fun observeRecent(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun insert(item: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE LOWER(query) = LOWER(:query)")
    public suspend fun deleteByQueryIgnoreCase(query: String)

    @Query("DELETE FROM search_history WHERE id = :id")
    public suspend fun deleteById(id: Long)

    @Query("DELETE FROM search_history")
    public suspend fun clearAll()
}

@Dao
public interface SavedPasswordDao : BaseDao<SavedPasswordEntity> {
    @Query("SELECT * FROM saved_passwords ORDER BY updatedAt DESC")
    public fun observeAll(): Flow<List<SavedPasswordEntity>>

    @Query("SELECT * FROM saved_passwords ORDER BY updatedAt DESC")
    public suspend fun getAllSnapshot(): List<SavedPasswordEntity>

    @Query("SELECT * FROM saved_passwords WHERE domain = :domain AND username = :username LIMIT 1")
    public suspend fun findByDomainAndUsername(domain: String, username: String): SavedPasswordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun upsert(entry: SavedPasswordEntity): Long

    @Query("DELETE FROM saved_passwords WHERE id = :id")
    public suspend fun deleteById(id: Long)

    @Query("DELETE FROM saved_passwords")
    public suspend fun clearAll()
}

@Dao
public interface UserScriptDao : BaseDao<UserScriptEntity> {
    @Query("SELECT * FROM user_scripts ORDER BY updatedAt DESC")
    public fun observeAll(): Flow<List<UserScriptEntity>>

    @Query("SELECT * FROM user_scripts ORDER BY updatedAt DESC")
    public suspend fun getAllSnapshot(): List<UserScriptEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun upsert(script: UserScriptEntity): Long

    @Query("UPDATE user_scripts SET enabled = :enabled WHERE id = :id")
    public suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM user_scripts WHERE id = :id")
    public suspend fun deleteById(id: Long)
}

@Dao
public interface SavedPageDao : BaseDao<SavedPageEntity> {
    @Query("SELECT * FROM saved_pages ORDER BY savedAt DESC")
    public fun observeAll(): Flow<List<SavedPageEntity>>

    @Query("SELECT * FROM saved_pages ORDER BY savedAt DESC")
    public suspend fun getAllSnapshot(): List<SavedPageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun insert(page: SavedPageEntity): Long

    @Query("DELETE FROM saved_pages WHERE id = :id")
    public suspend fun deleteById(id: Long)
}

@Dao
public interface AdFilterSubscriptionDao : BaseDao<AdFilterSubscriptionEntity> {
    @Query("SELECT * FROM ad_filter_subscriptions ORDER BY id ASC")
    public fun observeAll(): Flow<List<AdFilterSubscriptionEntity>>

    @Query("SELECT * FROM ad_filter_subscriptions ORDER BY id ASC")
    public suspend fun getAllSnapshot(): List<AdFilterSubscriptionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun upsert(subscription: AdFilterSubscriptionEntity): Long

    @Query("UPDATE ad_filter_subscriptions SET enabled = :enabled WHERE id = :id")
    public suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM ad_filter_subscriptions WHERE id = :id")
    public suspend fun deleteById(id: Long)
}
