package com.onlasdan.nox.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
/**
 * Defines the contract for bookmark dao.
 */
public interface BookmarkDao : BaseDao<BookmarkEntity> {
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    /**
     * Observes all rows as a flow.
     * @return a flow emitting the bookmark entity.
     */
    public fun observeAll(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE isFavorite = 1 ORDER BY createdAt ASC")
    /**
     * Observes the favorites as a flow.
     * @return a flow emitting the bookmark entity.
     */
    public fun observeFavorites(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    /**
     * Returns a snapshot of all rows.
     * @return a snapshot of all rows.
     */
    public suspend fun getAllSnapshot(): List<BookmarkEntity>

    @Query("SELECT * FROM bookmarks WHERE url = :url LIMIT 1")
    /**
     * Finds the row with the given url.
     * @param url the url.
     * @return the matching row, or null if not found.
     */
    public suspend fun findByUrl(
        url: String,
    ): BookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    /**
     * Inserts the item.
     * @param bookmark the bookmark.
     * @return the result.
     */
    public suspend fun insert(
        bookmark: BookmarkEntity,
    ): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    /**
     * Inserts the all.
     * @param bookmarks the bookmarks.
     */
    public suspend fun insertAll(
        bookmarks: List<BookmarkEntity>,
    )

    @Query(
        "SELECT * FROM bookmarks WHERE (',' || LOWER(tags) || " +
            "',') LIKE '%,' || LOWER(:tag) || ',%' ORDER BY createdAt DESC",
    )
    /**
     * Observes the by tag as a flow.
     * @param tag the tag.
     * @return a flow emitting the bookmark entity.
     */
    public fun observeByTag(
        tag: String,
    ): Flow<List<BookmarkEntity>>

    @Query("UPDATE bookmarks SET tags = :tags WHERE id = :id")
    /**
     * Updates the tags.
     * @param id the id.
     * @param tags the tags.
     */
    public suspend fun updateTags(
        id: Long,
        tags: String,
    )

    @Query("UPDATE bookmarks SET isFavorite = :isFavorite WHERE id = :id")
    /**
     * Sets the favorite.
     * @param id the id.
     * @param isFavorite the is favorite.
     */
    public suspend fun setFavorite(
        id: Long,
        isFavorite: Boolean,
    )

    @Query("UPDATE bookmarks SET title = :title, isFavorite = :isFavorite WHERE id = :id")
    /**
     * Updates the title and favorite.
     */
    public suspend fun updateTitleAndFavorite(
        id: Long,
        title: String,
        isFavorite: Boolean,
    )

    @Query("DELETE FROM bookmarks WHERE id = :id")
    /**
     * Deletes the row with the given id.
     * @param id the id.
     */
    public suspend fun deleteById(
        id: Long,
    )
}

@Dao
/**
 * Defines the contract for history dao.
 */
public interface HistoryDao : BaseDao<HistoryEntity> {
    @Query("SELECT * FROM history ORDER BY visitedAt DESC LIMIT 200")
    /**
     * Observes the recent as a flow.
     * @return a flow emitting the history entity.
     */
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
    /**
     * Returns the search.
     * @param query the query.
     * @return a flow emitting the history entity.
     */
    public fun search(
        query: String,
    ): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    /**
     * Inserts the item.
     * @param entry the entry.
     */
    public suspend fun insert(
        entry: HistoryEntity,
    )

    @Query(
        """
        UPDATE history
        SET title = :title, visitedAt = :visitedAt
        WHERE id = (SELECT id FROM history WHERE url = :url ORDER BY visitedAt DESC LIMIT 1)
        """,
    )
    /**
     * Updates the latest by url.
     */
    public suspend fun updateLatestByUrl(
        url: String,
        title: String,
        visitedAt: Long,
    ): Int

    @Query("DELETE FROM history WHERE id = :id")
    /**
     * Deletes the row with the given id.
     * @param id the id.
     */
    public suspend fun deleteById(
        id: Long,
    )

    @Query("DELETE FROM history")
    /**
     * Clears all rows.
     */
    public suspend fun clearAll()
}

@Dao
/**
 * Defines the contract for download dao.
 */
public interface DownloadDao : BaseDao<DownloadEntity> {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    /**
     * Observes all rows as a flow.
     * @return a flow emitting the download entity.
     */
    public fun observeAll(): Flow<List<DownloadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    /**
     * Inserts the item.
     * @param download the download.
     * @return the result.
     */
    public suspend fun insert(
        download: DownloadEntity,
    ): Long

    @Query("UPDATE downloads SET status = :status, sizeBytes = :sizeBytes WHERE id = :id")
    /**
     * Updates the status.
     */
    public suspend fun updateStatus(
        id: Long,
        status: String,
        sizeBytes: Long,
    )

    @Query("DELETE FROM downloads WHERE id = :id")
    /**
     * Deletes the row with the given id.
     * @param id the id.
     */
    public suspend fun deleteById(
        id: Long,
    )

    @Query("DELETE FROM downloads")
    /**
     * Clears all rows.
     */
    public suspend fun clearAll()
}

@Dao
/**
 * Defines the contract for tab dao.
 */
public interface TabDao : BaseDao<TabEntity> {
    @Query("SELECT * FROM tabs ORDER BY position ASC")
    /**
     * Observes all rows as a flow.
     * @return a flow emitting the tab entity.
     */
    public fun observeAll(): Flow<List<TabEntity>>

    @Query("SELECT * FROM tabs ORDER BY position ASC")
    /**
     * Returns a snapshot of all rows.
     * @return a snapshot of all rows.
     */
    public suspend fun getAllSnapshot(): List<TabEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    /**
     * Inserts or updates the all.
     * @param tabs the tabs.
     */
    public suspend fun upsertAll(
        tabs: List<TabEntity>,
    )

    @Query("DELETE FROM tabs")
    /**
     * Clears all rows.
     */
    public suspend fun clearAll()

    @Transaction
    /**
     * Performs the replace all operation.
     * @param tabs the tabs.
     */
    public suspend fun replaceAll(
        tabs: List<TabEntity>,
    ) {
        clearAll()
        if (tabs.isNotEmpty()) {
            upsertAll(tabs)
        }
    }
}

@Dao
/**
 * Defines the contract for search history dao.
 */
public interface SearchHistoryDao : BaseDao<SearchHistoryEntity> {
    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 50")
    /**
     * Observes the recent as a flow.
     * @return a flow emitting the search history entity.
     */
    public fun observeRecent(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    /**
     * Inserts the item.
     * @param item the item.
     */
    public suspend fun insert(
        item: SearchHistoryEntity,
    )

    @Query("DELETE FROM search_history WHERE LOWER(query) = LOWER(:query)")
    /**
     * Deletes the row with the given query.
     * @param query the query.
     */
    public suspend fun deleteByQueryIgnoreCase(
        query: String,
    )

    @Query("DELETE FROM search_history WHERE id = :id")
    /**
     * Deletes the row with the given id.
     * @param id the id.
     */
    public suspend fun deleteById(
        id: Long,
    )

    @Query("DELETE FROM search_history")
    /**
     * Clears all rows.
     */
    public suspend fun clearAll()
}

@Dao
/**
 * Defines the contract for saved password dao.
 */
public interface SavedPasswordDao : BaseDao<SavedPasswordEntity> {
    @Query("SELECT * FROM saved_passwords ORDER BY updatedAt DESC")
    /**
     * Observes all rows as a flow.
     * @return a flow emitting the saved password entity.
     */
    public fun observeAll(): Flow<List<SavedPasswordEntity>>

    @Query("SELECT * FROM saved_passwords ORDER BY updatedAt DESC")
    /**
     * Returns a snapshot of all rows.
     * @return a snapshot of all rows.
     */
    public suspend fun getAllSnapshot(): List<SavedPasswordEntity>

    @Query("SELECT * FROM saved_passwords WHERE domain = :domain AND username = :username LIMIT 1")
    /**
     * Finds the row with the given domain.
     * @param domain the domain.
     * @param username the username.
     * @return the matching row, or null if not found.
     */
    public suspend fun findByDomainAndUsername(
        domain: String,
        username: String,
    ): SavedPasswordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    /**
     * Inserts or updates the item.
     * @param entry the entry.
     * @return the result.
     */
    public suspend fun upsert(
        entry: SavedPasswordEntity,
    ): Long

    @Query("DELETE FROM saved_passwords WHERE id = :id")
    /**
     * Deletes the row with the given id.
     * @param id the id.
     */
    public suspend fun deleteById(
        id: Long,
    )

    @Query("DELETE FROM saved_passwords")
    /**
     * Clears all rows.
     */
    public suspend fun clearAll()
}

@Dao
/**
 * Defines the contract for user script dao.
 */
public interface UserScriptDao : BaseDao<UserScriptEntity> {
    @Query("SELECT * FROM user_scripts ORDER BY updatedAt DESC")
    /**
     * Observes all rows as a flow.
     * @return a flow emitting the user script entity.
     */
    public fun observeAll(): Flow<List<UserScriptEntity>>

    @Query("SELECT * FROM user_scripts ORDER BY updatedAt DESC")
    /**
     * Returns a snapshot of all rows.
     * @return a snapshot of all rows.
     */
    public suspend fun getAllSnapshot(): List<UserScriptEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    /**
     * Inserts or updates the item.
     * @param script the script.
     * @return the result.
     */
    public suspend fun upsert(
        script: UserScriptEntity,
    ): Long

    @Query("UPDATE user_scripts SET enabled = :enabled WHERE id = :id")
    /**
     * Sets the enabled.
     * @param id the id.
     * @param enabled the enabled.
     */
    public suspend fun setEnabled(
        id: Long,
        enabled: Boolean,
    )

    @Query("DELETE FROM user_scripts WHERE id = :id")
    /**
     * Deletes the row with the given id.
     * @param id the id.
     */
    public suspend fun deleteById(
        id: Long,
    )
}

@Dao
/**
 * Defines the contract for saved page dao.
 */
public interface SavedPageDao : BaseDao<SavedPageEntity> {
    @Query("SELECT * FROM saved_pages ORDER BY savedAt DESC")
    /**
     * Observes all rows as a flow.
     * @return a flow emitting the saved page entity.
     */
    public fun observeAll(): Flow<List<SavedPageEntity>>

    @Query("SELECT * FROM saved_pages ORDER BY savedAt DESC")
    /**
     * Returns a snapshot of all rows.
     * @return a snapshot of all rows.
     */
    public suspend fun getAllSnapshot(): List<SavedPageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    /**
     * Inserts the item.
     * @param page the page.
     * @return the result.
     */
    public suspend fun insert(
        page: SavedPageEntity,
    ): Long

    @Query("DELETE FROM saved_pages WHERE id = :id")
    /**
     * Deletes the row with the given id.
     * @param id the id.
     */
    public suspend fun deleteById(
        id: Long,
    )
}

@Dao
/**
 * Defines the contract for ad filter subscription dao.
 */
public interface AdFilterSubscriptionDao : BaseDao<AdFilterSubscriptionEntity> {
    @Query("SELECT * FROM ad_filter_subscriptions ORDER BY id ASC")
    /**
     * Observes all rows as a flow.
     * @return a flow emitting the ad filter subscription entity.
     */
    public fun observeAll(): Flow<List<AdFilterSubscriptionEntity>>

    @Query("SELECT * FROM ad_filter_subscriptions ORDER BY id ASC")
    /**
     * Returns a snapshot of all rows.
     * @return a snapshot of all rows.
     */
    public suspend fun getAllSnapshot(): List<AdFilterSubscriptionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    /**
     * Inserts or updates the item.
     * @param subscription the subscription.
     * @return the result.
     */
    public suspend fun upsert(
        subscription: AdFilterSubscriptionEntity,
    ): Long

    @Query("UPDATE ad_filter_subscriptions SET enabled = :enabled WHERE id = :id")
    /**
     * Sets the enabled.
     * @param id the id.
     * @param enabled the enabled.
     */
    public suspend fun setEnabled(
        id: Long,
        enabled: Boolean,
    )

    @Query("DELETE FROM ad_filter_subscriptions WHERE id = :id")
    /**
     * Deletes the row with the given id.
     * @param id the id.
     */
    public suspend fun deleteById(
        id: Long,
    )
}
