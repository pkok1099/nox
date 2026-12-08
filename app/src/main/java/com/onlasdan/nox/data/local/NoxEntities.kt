package com.onlasdan.nox.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val domain: String,
    val isFavorite: Boolean = false,
    val tags: String = "",
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun tagList(): List<String> = normalizeBookmarkTags(tags.split(','))
}

fun normalizeBookmarkTags(raw: Iterable<String>): List<String> {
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

fun encodeBookmarkTags(raw: Iterable<String>): String = normalizeBookmarkTags(raw).joinToString(",")

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val domain: String,
    val visitedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val url: String,
    val mimeType: String,
    val sizeBytes: Long = 0L,
    val status: String = "Selesai",
    val systemDownloadId: Long = -1L,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "tabs")
data class TabEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val url: String,
    val domain: String,
    val isHomepage: Boolean = true,
    val isActive: Boolean = false,
    val isIncognito: Boolean = false,
    val isDesktopSite: Boolean = false,
    val position: Int = 0,
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val query: String,
    val searchedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "saved_passwords")
data class SavedPasswordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val domain: String,
    val url: String,
    val username: String,
    val encryptedPassword: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "user_scripts")
data class UserScriptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val matchPattern: String = "*://*/*",
    val code: String,
    val sourceUrl: String = "",
    val enabled: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "saved_pages")
data class SavedPageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val domain: String,
    val filePath: String,
    val sizeBytes: Long = 0L,
    val savedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "ad_filter_subscriptions")
data class AdFilterSubscriptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val url: String,
    val enabled: Boolean = true,
    val ruleCount: Int = 0,
    val rulesText: String = "",
    val lastUpdatedAt: Long = 0L,
)
