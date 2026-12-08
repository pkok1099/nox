package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.BookmarkDao
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.encodeBookmarkTags
import com.onlasdan.nox.data.local.normalizeBookmarkTags
import com.onlasdan.nox.data.local.tagList
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** The bookmark backup export/import operations of [NoxRepository]. */
public interface BookmarkImportExportOperations {
    /**
     * Returns the export bookmarks snapshot json.
     * @return the bookmarks snapshot json.
     */
    public suspend fun exportBookmarksSnapshotJson(): Pair<String, Int>

    /**
     * Returns the export bookmarks json.
     * @param list the list.
     * @return the bookmarks json.
     */
    public suspend fun exportBookmarksJson(list: List<BookmarkEntity>): String

    /**
     * Returns the import bookmarks json.
     * @param raw the raw.
     * @return the bookmarks json.
     */
    public suspend fun importBookmarksJson(raw: String): BookmarkImportResult
}

/** Implements [BookmarkImportExportOperations] over [BookmarkDao]. */
internal class BookmarkImportExportStore(
    private val bookmarkDao: BookmarkDao,
    private val json: Json,
) : BookmarkImportExportOperations {
    override suspend fun exportBookmarksSnapshotJson(): Pair<String, Int> {
        val snapshot = bookmarkDao.getAllSnapshot()
        return exportBookmarksJson(snapshot) to snapshot.size
    }

    override suspend fun exportBookmarksJson(list: List<BookmarkEntity>): String {
        val items =
            list.map {
                ExportedBookmark(
                    title = it.title,
                    url = it.url,
                    domain = it.domain,
                    isFavorite = it.isFavorite,
                    tags = it.tagList(),
                    createdAt = it.createdAt,
                )
            }
        val payload =
            BookmarkBackupPayload(
                exportedAt = System.currentTimeMillis(),
                count = items.size,
                bookmarks = items,
            )
        return json.encodeToString(BookmarkBackupPayload.serializer(), payload)
    }

    override suspend fun importBookmarksJson(raw: String): BookmarkImportResult {
        val trimmed = raw.trim()
        val parsed =
            if (trimmed.isEmpty()) {
                null
            } else {
                parseImportedBookmarks(trimmed)
            }
        val result =
            if (parsed == null) {
                BookmarkImportResult(invalidFormat = true)
            } else {
                val (added, updatedTags, skipped) = importParsedBookmarks(parsed)
                BookmarkImportResult(
                    added = added,
                    updatedTags = updatedTags,
                    skippedDuplicates = skipped,
                    invalidFormat = false,
                )
            }
        return result
    }

    /** Imports parsed bookmarks, returning (added, updatedTags, skipped) counts. */
    private suspend fun importParsedBookmarks(parsed: List<ExportedBookmark>): Triple<Int, Int, Int> {
        var added = 0
        var updatedTags = 0
        var skipped = 0
        for (item in parsed) {
            val cleanUrl = item.url.trim()
            if (cleanUrl.isBlank()) {
                continue
            }
            val existing = bookmarkDao.findByUrl(cleanUrl)
            if (existing == null) {
                insertImportedBookmark(item, cleanUrl)
                added++
            } else if (mergeImportedBookmarkTags(existing, item)) {
                updatedTags++
            } else {
                skipped++
            }
        }
        return Triple(added, updatedTags, skipped)
    }

    /** Decodes an imported bookmark list, or null when the format is invalid. */
    private fun parseImportedBookmarks(trimmed: String): List<ExportedBookmark>? =
        when {
            trimmed.startsWith("[") -> {
                runCatching {
                    json.decodeFromString<List<ExportedBookmark>>(trimmed)
                }.getOrNull()
            }

            trimmed.startsWith("{") -> {
                parseObjectBookmarks(trimmed)
            }

            else -> {
                null
            }
        }

    /** Decodes bookmarks from a backup-payload object, or null when the format is invalid. */
    private fun parseObjectBookmarks(trimmed: String): List<ExportedBookmark>? =
        runCatching {
            json.decodeFromString<BookmarkBackupPayload>(trimmed).bookmarks
        }.getOrElse {
            runCatching { json.decodeFromString<FullBackupPayload>(trimmed).bookmarks }.getOrNull()
        }

    /** Inserts one imported bookmark that has no existing entry. */
    private suspend fun insertImportedBookmark(item: ExportedBookmark, cleanUrl: String) {
        bookmarkDao.insert(
            BookmarkEntity(
                title = item.title.trim().ifBlank { item.domain.ifBlank { cleanUrl } },
                url = cleanUrl,
                domain = item.domain.ifBlank { UrlHelper.extractDomain(cleanUrl) },
                isFavorite = item.isFavorite,
                tags = encodeBookmarkTags(item.tags),
                createdAt = resolvedCreatedAt(item.createdAt),
            ),
        )
    }

    /** Merges an imported bookmark's tags into the existing entry; returns true when updated. */
    private suspend fun mergeImportedBookmarkTags(existing: BookmarkEntity, item: ExportedBookmark): Boolean {
        val merged = normalizeBookmarkTags(existing.tagList() + item.tags)
        val encodedMerged = merged.joinToString(",")
        if (encodedMerged != existing.tags) {
            bookmarkDao.updateTags(existing.id, encodedMerged)
            return true
        }
        return false
    }
}

/** Returns the stored creation time, or now when the imported value is missing. */
internal fun resolvedCreatedAt(createdAt: Long): Long =
    if (createdAt > 0L) {
        createdAt
    } else {
        System.currentTimeMillis()
    }
