package com.onlasdan.nox.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Defines the contract for bookmark tag queries.
 */
@Dao
public interface BookmarkTagDao {
    /**
     * Observes the by tag as a flow.
     * @param tag the tag.
     * @return a flow emitting the bookmark entity.
     */
    @Query(
        "SELECT * FROM bookmarks WHERE (',' || LOWER(tags) || " +
            "',') LIKE '%,' || LOWER(:tag) || ',%' ORDER BY createdAt DESC",
    )
    public fun observeByTag(tag: String): Flow<List<BookmarkEntity>>

    /**
     * Updates the tags.
     * @param id the id.
     * @param tags the tags.
     */
    @Query("UPDATE bookmarks SET tags = :tags WHERE id = :id")
    public suspend fun updateTags(id: Long, tags: String)
}

/**
 * Defines the contract for bookmark dao.
 */
@Dao
public interface BookmarkDao :
    BaseDao<BookmarkEntity>,
    BookmarkTagDao {
    /**
     * Observes all rows as a flow.
     * @return a flow emitting the bookmark entity.
     */
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    public fun observeAll(): Flow<List<BookmarkEntity>>

    /**
     * Observes the favorites as a flow.
     * @return a flow emitting the bookmark entity.
     */
    @Query("SELECT * FROM bookmarks WHERE isFavorite = 1 ORDER BY createdAt ASC")
    public fun observeFavorites(): Flow<List<BookmarkEntity>>

    /**
     * Returns a snapshot of all rows.
     * @return a snapshot of all rows.
     */
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    public suspend fun getAllSnapshot(): List<BookmarkEntity>

    /**
     * Finds the row with the given url.
     * @param url the url.
     * @return the matching row, or null if not found.
     */
    @Query("SELECT * FROM bookmarks WHERE url = :url LIMIT 1")
    public suspend fun findByUrl(url: String): BookmarkEntity?

    /**
     * Inserts the item.
     * @param bookmark the bookmark.
     * @return the result.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun insert(bookmark: BookmarkEntity): Long

    /**
     * Inserts the all.
     * @param bookmarks the bookmarks.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun insertAll(bookmarks: List<BookmarkEntity>)

    /**
     * Sets the favorite.
     * @param id the id.
     * @param isFavorite the is favorite.
     */
    @Query("UPDATE bookmarks SET isFavorite = :isFavorite WHERE id = :id")
    public suspend fun setFavorite(id: Long, isFavorite: Boolean)

    /**
     * Updates the title and favorite.
     */
    @Query("UPDATE bookmarks SET title = :title, isFavorite = :isFavorite WHERE id = :id")
    public suspend fun updateTitleAndFavorite(
        id: Long,
        title: String,
        isFavorite: Boolean,
    )

    /**
     * Deletes the row with the given id.
     * @param id the id.
     */
    @Query("DELETE FROM bookmarks WHERE id = :id")
    public suspend fun deleteById(id: Long)
}

/**
 * Defines the contract for history dao.
 */
@Dao
public interface HistoryDao : BaseDao<HistoryEntity> {
    /**
     * Observes the recent as a flow.
     * @return a flow emitting the history entity.
     */
    @Query("SELECT * FROM history ORDER BY visitedAt DESC LIMIT 200")
    public fun observeRecent(): Flow<List<HistoryEntity>>

    /**
     * Returns a snapshot of all rows.
     * @return a snapshot of all rows.
     */
    @Query("SELECT * FROM history ORDER BY visitedAt DESC")
    public suspend fun getAllSnapshot(): List<HistoryEntity>

    /**
     * Returns the search.
     * @param query the query.
     * @return a flow emitting the history entity.
     */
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

    /**
     * Inserts the item.
     * @param entry the entry.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun insert(entry: HistoryEntity)

    /**
     * Updates the latest by url.
     */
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

    /**
     * Deletes the row with the given id.
     * @param id the id.
     */
    @Query("DELETE FROM history WHERE id = :id")
    public suspend fun deleteById(id: Long)

    /**
     * Clears all rows.
     */
    @Query("DELETE FROM history")
    public suspend fun clearAll()
}

/**
 * Defines the contract for download dao.
 */
@Dao
public interface DownloadDao : BaseDao<DownloadEntity> {
    /**
     * Observes all rows as a flow.
     * @return a flow emitting the download entity.
     */
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    public fun observeAll(): Flow<List<DownloadEntity>>

    /**
     * Returns a snapshot of all rows.
     * @return a snapshot of all rows.
     */
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    public suspend fun getAllSnapshot(): List<DownloadEntity>

    /**
     * Inserts the item.
     * @param download the download.
     * @return the result.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun insert(download: DownloadEntity): Long

    /**
     * Updates the status.
     */
    @Query("UPDATE downloads SET status = :status, sizeBytes = :sizeBytes WHERE id = :id")
    public suspend fun updateStatus(
        id: Long,
        status: String,
        sizeBytes: Long,
    )

    /**
     * Deletes the row with the given id.
     * @param id the id.
     */
    @Query("DELETE FROM downloads WHERE id = :id")
    public suspend fun deleteById(id: Long)

    /**
     * Clears all rows.
     */
    @Query("DELETE FROM downloads")
    public suspend fun clearAll()
}

/**
 * Defines the contract for tab dao.
 */
@Dao
public interface TabDao : BaseDao<TabEntity> {
    /**
     * Observes all rows as a flow.
     * @return a flow emitting the tab entity.
     */
    @Query("SELECT * FROM tabs ORDER BY position ASC")
    public fun observeAll(): Flow<List<TabEntity>>

    /**
     * Returns a snapshot of all rows.
     * @return a snapshot of all rows.
     */
    @Query("SELECT * FROM tabs ORDER BY position ASC")
    public suspend fun getAllSnapshot(): List<TabEntity>

    /**
     * Inserts or updates the all.
     * @param tabs the tabs.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun upsertAll(tabs: List<TabEntity>)

    /**
     * Clears all rows.
     */
    @Query("DELETE FROM tabs")
    public suspend fun clearAll()

    /**
     * Performs the replace all operation.
     * @param tabs the tabs.
     */
    @Transaction
    public suspend fun replaceAll(tabs: List<TabEntity>) {
        clearAll()
        if (tabs.isNotEmpty()) {
            upsertAll(tabs)
        }
    }
}

/**
 * Defines the contract for search history dao.
 */
@Dao
public interface SearchHistoryDao : BaseDao<SearchHistoryEntity> {
    /**
     * Observes the recent as a flow.
     * @return a flow emitting the search history entity.
     */
    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 50")
    public fun observeRecent(): Flow<List<SearchHistoryEntity>>

    /**
     * Returns a snapshot of all rows.
     * @return a snapshot of all rows.
     */
    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC")
    public suspend fun getAllSnapshot(): List<SearchHistoryEntity>

    /**
     * Inserts the item.
     * @param item the item.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun insert(item: SearchHistoryEntity)

    /**
     * Deletes the row with the given query.
     * @param query the query.
     */
    @Query("DELETE FROM search_history WHERE LOWER(query) = LOWER(:query)")
    public suspend fun deleteByQueryIgnoreCase(query: String)

    /**
     * Deletes the row with the given id.
     * @param id the id.
     */
    @Query("DELETE FROM search_history WHERE id = :id")
    public suspend fun deleteById(id: Long)

    /**
     * Clears all rows.
     */
    @Query("DELETE FROM search_history")
    public suspend fun clearAll()
}

/**
 * Defines the contract for saved password dao.
 */
@Dao
public interface SavedPasswordDao : BaseDao<SavedPasswordEntity> {
    /**
     * Observes all rows as a flow.
     * @return a flow emitting the saved password entity.
     */
    @Query("SELECT * FROM saved_passwords ORDER BY updatedAt DESC")
    public fun observeAll(): Flow<List<SavedPasswordEntity>>

    /**
     * Returns a snapshot of all rows.
     * @return a snapshot of all rows.
     */
    @Query("SELECT * FROM saved_passwords ORDER BY updatedAt DESC")
    public suspend fun getAllSnapshot(): List<SavedPasswordEntity>

    /**
     * Finds the row with the given domain.
     * @param domain the domain.
     * @param username the username.
     * @return the matching row, or null if not found.
     */
    @Query("SELECT * FROM saved_passwords WHERE domain = :domain AND username = :username LIMIT 1")
    public suspend fun findByDomainAndUsername(domain: String, username: String): SavedPasswordEntity?

    /**
     * Inserts or updates the item.
     * @param entry the entry.
     * @return the result.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun upsert(entry: SavedPasswordEntity): Long

    /**
     * Deletes the row with the given id.
     * @param id the id.
     */
    @Query("DELETE FROM saved_passwords WHERE id = :id")
    public suspend fun deleteById(id: Long)

    /**
     * Clears all rows.
     */
    @Query("DELETE FROM saved_passwords")
    public suspend fun clearAll()
}

/**
 * Defines the contract for user script dao.
 */
@Dao
public interface UserScriptDao : BaseDao<UserScriptEntity> {
    /**
     * Observes all rows as a flow.
     * @return a flow emitting the user script entity.
     */
    @Query("SELECT * FROM user_scripts ORDER BY updatedAt DESC")
    public fun observeAll(): Flow<List<UserScriptEntity>>

    /**
     * Returns a snapshot of all rows.
     * @return a snapshot of all rows.
     */
    @Query("SELECT * FROM user_scripts ORDER BY updatedAt DESC")
    public suspend fun getAllSnapshot(): List<UserScriptEntity>

    /**
     * Inserts or updates the item.
     * @param script the script.
     * @return the result.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun upsert(script: UserScriptEntity): Long

    /**
     * Sets the enabled.
     * @param id the id.
     * @param enabled the enabled.
     */
    @Query("UPDATE user_scripts SET enabled = :enabled WHERE id = :id")
    public suspend fun setEnabled(id: Long, enabled: Boolean)

    /**
     * Deletes the row with the given id.
     * @param id the id.
     */
    @Query("DELETE FROM user_scripts WHERE id = :id")
    public suspend fun deleteById(id: Long)
}

/**
 * Defines the contract for saved page dao.
 */
@Dao
public interface SavedPageDao : BaseDao<SavedPageEntity> {
    /**
     * Observes all rows as a flow.
     * @return a flow emitting the saved page entity.
     */
    @Query("SELECT * FROM saved_pages ORDER BY savedAt DESC")
    public fun observeAll(): Flow<List<SavedPageEntity>>

    /**
     * Returns a snapshot of all rows.
     * @return a snapshot of all rows.
     */
    @Query("SELECT * FROM saved_pages ORDER BY savedAt DESC")
    public suspend fun getAllSnapshot(): List<SavedPageEntity>

    /**
     * Inserts the item.
     * @param page the page.
     * @return the result.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun insert(page: SavedPageEntity): Long

    /**
     * Deletes the row with the given id.
     * @param id the id.
     */
    @Query("DELETE FROM saved_pages WHERE id = :id")
    public suspend fun deleteById(id: Long)
}

/**
 * Defines the contract for ad filter subscription dao.
 */
@Dao
public interface AdFilterSubscriptionDao : BaseDao<AdFilterSubscriptionEntity> {
    /**
     * Observes all rows as a flow.
     * @return a flow emitting the ad filter subscription entity.
     */
    @Query("SELECT * FROM ad_filter_subscriptions ORDER BY id ASC")
    public fun observeAll(): Flow<List<AdFilterSubscriptionEntity>>

    /**
     * Returns a snapshot of all rows.
     * @return a snapshot of all rows.
     */
    @Query("SELECT * FROM ad_filter_subscriptions ORDER BY id ASC")
    public suspend fun getAllSnapshot(): List<AdFilterSubscriptionEntity>

    /**
     * Inserts or updates the item.
     * @param subscription the subscription.
     * @return the result.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun upsert(subscription: AdFilterSubscriptionEntity): Long

    /**
     * Sets the enabled.
     * @param id the id.
     * @param enabled the enabled.
     */
    @Query("UPDATE ad_filter_subscriptions SET enabled = :enabled WHERE id = :id")
    public suspend fun setEnabled(id: Long, enabled: Boolean)

    /**
     * Deletes the row with the given id.
     * @param id the id.
     */
    @Query("DELETE FROM ad_filter_subscriptions WHERE id = :id")
    public suspend fun deleteById(id: Long)
}
