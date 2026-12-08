package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.BookmarkDao
import com.onlasdan.nox.data.local.BookmarkEntity

/** The user-entered bookmark operations of [NoxRepository]. */
public interface ManualBookmarkOperations {
    /**
     * Saves or updates a user-entered URL into the local Room bookmarks database.
     * Returns true if newly inserted, false if an existing URL was updated.
     */
    public suspend fun saveManualBookmark(
        title: String,
        rawUrl: String,
        isFavorite: Boolean,
    ): Boolean
}

/** Implements [ManualBookmarkOperations] over [BookmarkDao]. */
internal class ManualBookmarkStore(private val bookmarkDao: BookmarkDao) : ManualBookmarkOperations {
    override suspend fun saveManualBookmark(
        title: String,
        rawUrl: String,
        isFavorite: Boolean,
    ): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return false
        }
        val normalizedUrl = normalizeManualUrl(trimmed)
        val domain = UrlHelper.extractDomain(normalizedUrl)
        val resolvedTitle = title.trim().ifBlank { domain }
        return upsertManualBookmark(resolvedTitle, normalizedUrl, isFavorite)
    }

    /** Inserts a manual bookmark, or updates the existing one; returns true when inserted. */
    private suspend fun upsertManualBookmark(
        resolvedTitle: String,
        normalizedUrl: String,
        isFavorite: Boolean,
    ): Boolean {
        val existing = bookmarkDao.findByUrl(normalizedUrl)
        return if (existing != null) {
            bookmarkDao.updateTitleAndFavorite(
                id = existing.id,
                title = resolvedTitle,
                isFavorite = isFavorite,
            )
            false
        } else {
            insertManualBookmark(resolvedTitle, normalizedUrl, isFavorite)
        }
    }

    /** Inserts a new manual bookmark, returning true. */
    private suspend fun insertManualBookmark(
        resolvedTitle: String,
        normalizedUrl: String,
        isFavorite: Boolean,
    ): Boolean {
        bookmarkDao.insert(
            BookmarkEntity(
                title = resolvedTitle,
                url = normalizedUrl,
                domain = UrlHelper.extractDomain(normalizedUrl),
                isFavorite = isFavorite,
            ),
        )
        return true
    }
}

/** Prepends `https://` to a user-entered URL that has no scheme. */
internal fun normalizeManualUrl(trimmed: String): String {
    val hasScheme =
        trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
    return if (hasScheme) {
        trimmed
    } else {
        "https://$trimmed"
    }
}
