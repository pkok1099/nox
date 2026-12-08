package com.onlasdan.nox.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A persisted bookmark row.
 */
@Entity(tableName = "bookmarks")
public data class BookmarkEntity(
    /**
     * The unique id.
     */
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /**
     * The title of the bookmark entity.
     */
    val title: String,
    /**
     * The URL of the bookmark.
     */
    val url: String,
    /**
     * The domain of the bookmark.
     */
    val domain: String,
    /**
     * Whether it is favorite.
     */
    val isFavorite: Boolean = false,
    /**
     * The tags of the bookmark.
     */
    val tags: String = "",
    /**
     * The created at of the bookmark.
     */
    val createdAt: Long = System.currentTimeMillis(),
) {
    /**
     * Returns the tag list.
     * @return the list.
     */
    public fun tagList(): List<String> = normalizeBookmarkTags(tags.split(','))
}

/**
 * Returns the normalize bookmark tags.
 * @param raw the raw.
 * @return the bookmark tags.
 */
public fun normalizeBookmarkTags(raw: Iterable<String>): List<String> {
    val seen = LinkedHashSet<String>()
    val result = mutableListOf<String>()
    raw.forEach { token ->
        val cleaned = token.trim().replace(",", "")
        if (cleaned.isNotEmpty() && seen.add(cleaned.lowercase())) {
            result.add(cleaned)
        }
    }
    return result
}

/**
 * Returns the encode bookmark tags.
 * @param raw the raw.
 * @return the bookmark tags.
 */
public fun encodeBookmarkTags(raw: Iterable<String>): String = normalizeBookmarkTags(raw).joinToString(",")

/**
 * A persisted history row.
 */
@Entity(tableName = "history")
public data class HistoryEntity(
    /**
     * The unique id.
     */
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /**
     * The title of the history entity.
     */
    val title: String,
    /**
     * The URL of the history.
     */
    val url: String,
    /**
     * The domain of the history.
     */
    val domain: String,
    /**
     * The visited at of the history.
     */
    val visitedAt: Long = System.currentTimeMillis(),
)

/**
 * A persisted download row.
 */
@Entity(tableName = "downloads")
public data class DownloadEntity(
    /**
     * The unique id.
     */
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /**
     * The file name of the download entity.
     */
    val fileName: String,
    /**
     * The URL of the download.
     */
    val url: String,
    /**
     * The mime type of the download.
     */
    val mimeType: String,
    /**
     * The size bytes of the download.
     */
    val sizeBytes: Long = 0L,
    /**
     * The status of the download.
     */
    val status: String = "Selesai",
    /**
     * The system download id of the download.
     */
    val systemDownloadId: Long = -1L,
    /**
     * The created at of the download.
     */
    val createdAt: Long = System.currentTimeMillis(),
)

/**
 * A persisted tab row.
 */
@Entity(tableName = "tabs")
public data class TabEntity(
    /**
     * The unique id.
     */
    @PrimaryKey val id: Long,
    /**
     * The title of the tab entity.
     */
    val title: String,
    /**
     * The URL of the tab.
     */
    val url: String,
    /**
     * The domain of the tab.
     */
    val domain: String,
    /**
     * Whether it is homepage.
     */
    val isHomepage: Boolean = true,
    /**
     * Whether it is active.
     */
    val isActive: Boolean = false,
    /**
     * Whether it is incognito.
     */
    val isIncognito: Boolean = false,
    /**
     * Whether it is desktop site.
     */
    val isDesktopSite: Boolean = false,
    /**
     * The position of the tab.
     */
    val position: Int = 0,
)

/**
 * A persisted search history row.
 */
@Entity(tableName = "search_history")
public data class SearchHistoryEntity(
    /**
     * The unique id.
     */
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /**
     * The query of the search history entity.
     */
    val query: String,
    /**
     * The searched at of the search history.
     */
    val searchedAt: Long = System.currentTimeMillis(),
)

/**
 * A persisted saved password row.
 */
@Entity(tableName = "saved_passwords")
public data class SavedPasswordEntity(
    /**
     * The unique id.
     */
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /**
     * The title of the saved password entity.
     */
    val title: String,
    /**
     * The domain of the saved password.
     */
    val domain: String,
    /**
     * The URL of the saved password.
     */
    val url: String,
    /**
     * The username of the saved password.
     */
    val username: String,
    /**
     * The encrypted password of the saved password.
     */
    val encryptedPassword: String,
    /**
     * The created at of the saved password.
     */
    val createdAt: Long = System.currentTimeMillis(),
    /**
     * The updated at of the saved password.
     */
    val updatedAt: Long = System.currentTimeMillis(),
)

/**
 * A persisted user script row.
 */
@Entity(tableName = "user_scripts")
public data class UserScriptEntity(
    /**
     * The unique id.
     */
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /**
     * The name of the user script entity.
     */
    val name: String,
    /**
     * The match pattern of the user script.
     */
    val matchPattern: String = "*://*/*",
    /**
     * The code of the user script.
     */
    val code: String,
    /**
     * The source url of the user script.
     */
    val sourceUrl: String = "",
    /**
     * Whether it has enabled.
     */
    val enabled: Boolean = true,
    /**
     * The updated at of the user script.
     */
    val updatedAt: Long = System.currentTimeMillis(),
)

/**
 * A persisted saved page row.
 */
@Entity(tableName = "saved_pages")
public data class SavedPageEntity(
    /**
     * The unique id.
     */
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /**
     * The title of the saved page entity.
     */
    val title: String,
    /**
     * The URL of the saved page.
     */
    val url: String,
    /**
     * The domain of the saved page.
     */
    val domain: String,
    /**
     * The file path of the saved page.
     */
    val filePath: String,
    /**
     * The size bytes of the saved page.
     */
    val sizeBytes: Long = 0L,
    /**
     * The saved at of the saved page.
     */
    val savedAt: Long = System.currentTimeMillis(),
)

/**
 * A persisted ad filter subscription row.
 */
@Entity(tableName = "ad_filter_subscriptions")
public data class AdFilterSubscriptionEntity(
    /**
     * The unique id.
     */
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /**
     * The name of the ad filter subscription entity.
     */
    val name: String,
    /**
     * The URL of the ad filter subscription.
     */
    val url: String,
    /**
     * Whether it has enabled.
     */
    val enabled: Boolean = true,
    /**
     * The rule count of the ad filter subscription.
     */
    val ruleCount: Int = 0,
    /**
     * The rules text of the ad filter subscription.
     */
    val rulesText: String = "",
    /**
     * The last updated at of the ad filter subscription.
     */
    val lastUpdatedAt: Long = 0L,
)
