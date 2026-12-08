package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.BookmarkDao
import com.onlasdan.nox.data.local.BookmarkEntity
import kotlinx.coroutines.flow.Flow

/** The bookmark create/read/update/delete operations of [NoxRepository]. */
public interface BookmarkCrudOperations {
    /**
     * The bookmarks as a flow.
     */
    public val bookmarks: Flow<List<BookmarkEntity>>

    /**
     * The favorites as a flow.
     */
    public val favorites: Flow<List<BookmarkEntity>>

    /**
     * Inserts the bookmark.
     */
    public suspend fun addBookmark(
        title: String,
        url: String,
        domain: String,
        isFavorite: Boolean = false,
    ): Boolean

    /**
     * Deletes the bookmark.
     * @param id the id.
     */
    public suspend fun deleteBookmark(id: Long)

    /**
     * Toggles bookmark persistence for [url] in Room. Returns true if saved, false if removed.
     */
    public suspend fun toggleBookmark(
        title: String,
        url: String,
        domain: String,
    ): Boolean

    /**
     * Sets the bookmark favorite.
     * @param id the id.
     * @param isFavorite the is favorite.
     */
    public suspend fun setBookmarkFavorite(id: Long, isFavorite: Boolean)

    /**
     * Toggles favorite state for [url] in Room, inserting a new favorite bookmark if absent.
     * Returns true if now favorited, false if removed from favorites.
     */
    public suspend fun toggleFavoriteByUrl(
        title: String,
        url: String,
        domain: String,
    ): Boolean
}

/** Implements [BookmarkCrudOperations] over [BookmarkDao]. */
internal class BookmarkStore(private val bookmarkDao: BookmarkDao) : BookmarkCrudOperations {
    override val bookmarks: Flow<List<BookmarkEntity>> = bookmarkDao.observeAll()
    override val favorites: Flow<List<BookmarkEntity>> = bookmarkDao.observeFavorites()

    override suspend fun addBookmark(
        title: String,
        url: String,
        domain: String,
        isFavorite: Boolean,
    ): Boolean {
        val existing = bookmarkDao.findByUrl(url)
        if (existing != null) {
            if (isFavorite && !existing.isFavorite) {
                bookmarkDao.insert(existing.copy(isFavorite = true))
            }
            return false
        }
        bookmarkDao.insert(
            BookmarkEntity(
                title = title.ifBlank { domain },
                url = url,
                domain = domain,
                isFavorite = isFavorite,
            ),
        )
        return true
    }

    override suspend fun deleteBookmark(id: Long) {
        bookmarkDao.deleteById(id)
    }

    override suspend fun toggleBookmark(
        title: String,
        url: String,
        domain: String,
    ): Boolean {
        val cleanUrl = url.trim()
        if (cleanUrl.isEmpty()) {
            return false
        }
        val existing = bookmarkDao.findByUrl(cleanUrl)
        return if (existing != null) {
            bookmarkDao.deleteById(existing.id)
            false
        } else {
            insertToggleBookmark(title, cleanUrl, domain)
        }
    }

    /** Inserts a new non-favorite bookmark, returning true. */
    private suspend fun insertToggleBookmark(
        title: String,
        cleanUrl: String,
        domain: String,
    ): Boolean {
        bookmarkDao.insert(
            BookmarkEntity(
                title = title.trim().ifBlank { domain.ifBlank { cleanUrl } },
                url = cleanUrl,
                domain = domain.ifBlank { UrlHelper.extractDomain(cleanUrl) },
                isFavorite = false,
            ),
        )
        return true
    }

    override suspend fun setBookmarkFavorite(id: Long, isFavorite: Boolean) {
        bookmarkDao.setFavorite(id, isFavorite)
    }

    override suspend fun toggleFavoriteByUrl(
        title: String,
        url: String,
        domain: String,
    ): Boolean {
        val cleanUrl = url.trim()
        if (cleanUrl.isEmpty()) {
            return false
        }
        val existing = bookmarkDao.findByUrl(cleanUrl)
        return if (existing != null) {
            val nextFav = !existing.isFavorite
            bookmarkDao.setFavorite(existing.id, nextFav)
            nextFav
        } else {
            insertFavoriteBookmark(title, cleanUrl, domain)
        }
    }

    /** Inserts a new favorite bookmark for a URL, returning true. */
    private suspend fun insertFavoriteBookmark(
        title: String,
        cleanUrl: String,
        domain: String,
    ): Boolean {
        val resolvedDomain = domain.ifBlank { UrlHelper.extractDomain(cleanUrl) }
        bookmarkDao.insert(
            BookmarkEntity(
                title = title.trim().ifBlank { resolvedDomain },
                url = cleanUrl,
                domain = resolvedDomain,
                isFavorite = true,
            ),
        )
        return true
    }
}
