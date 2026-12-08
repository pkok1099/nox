package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.BookmarkDao
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.encodeBookmarkTags
import kotlinx.coroutines.flow.Flow

/** The bookmark tag operations of [NoxRepository]. */
public interface BookmarkTagOperations {
    /**
     * Observes the bookmarks by tag as a flow.
     * @param tag the tag.
     * @return a flow emitting the bookmark entity.
     */
    public fun observeBookmarksByTag(tag: String): Flow<List<BookmarkEntity>>

    /**
     * Updates the bookmark tags.
     * @param id the id.
     * @param tags the tags.
     */
    public suspend fun updateBookmarkTags(id: Long, tags: List<String>)
}

/** Implements [BookmarkTagOperations] over [BookmarkDao]. */
internal class BookmarkTagStore(private val bookmarkDao: BookmarkDao) : BookmarkTagOperations {
    override fun observeBookmarksByTag(tag: String): Flow<List<BookmarkEntity>> = bookmarkDao.observeByTag(tag.trim())

    override suspend fun updateBookmarkTags(id: Long, tags: List<String>) {
        bookmarkDao.updateTags(id, encodeBookmarkTags(tags))
    }
}
