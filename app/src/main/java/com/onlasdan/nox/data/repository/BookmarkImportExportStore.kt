package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.BookmarkDao
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.encodeBookmarkTags
import com.onlasdan.nox.data.local.normalizeBookmarkTags
import com.onlasdan.nox.data.local.tagList
import kotlinx.serialization.json.Json

/** The bookmark backup export/import operations of [NoxRepository]. */
public interface BookmarkImportExportOperations {
    /**
     * Returns the export bookmarks snapshot json.
     * @return the bookmarks snapshot json.
     */
    public suspend fun exportBookmarksSnapshotJson(): Pair<String, Int>

    /**
     * Returns the export bookmarks snapshot as Netscape bookmark HTML.
     * @return the bookmark HTML document and the exported count.
     */
    public suspend fun exportBookmarksSnapshotHtml(): Pair<String, Int>

    /**
     * Returns the export bookmarks json.
     * @param list the list.
     * @return the bookmarks json.
     */
    public suspend fun exportBookmarksJson(list: List<BookmarkEntity>): String

    /**
     * Imports bookmark JSON or Netscape bookmark HTML.
     * @param raw the raw.
     * @return the bookmarks import result.
     */
    public suspend fun importBookmarksJson(raw: String): BookmarkImportResult
}

/** Parsed import content with its limit flags. */
private data class ParsedImport(
    val bookmarks: List<ExportedBookmark>,
    val truncated: Boolean = false,
    val tooLarge: Boolean = false,
)

/** Outcome of storing one imported bookmark. */
private enum class ImportOutcome {
    ADDED,
    TAGS_UPDATED,
    SKIPPED,
    INVALID,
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

    override suspend fun exportBookmarksSnapshotHtml(): Pair<String, Int> {
        val snapshot = bookmarkDao.getAllSnapshot()
        return buildNetscapeBookmarkHtml(snapshot) to snapshot.size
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
                importParsedBookmarks(parsed)
            }
        return result
    }

    /** Imports parsed bookmarks and reports added, updated-tag, duplicate and invalid counts. */
    private suspend fun importParsedBookmarks(parsed: ParsedImport): BookmarkImportResult {
        var added = 0
        var updatedTags = 0
        var skipped = 0
        var invalid = 0
        for (item in parsed.bookmarks) {
            when (storeImportedBookmark(item)) {
                ImportOutcome.ADDED -> added++
                ImportOutcome.TAGS_UPDATED -> updatedTags++
                ImportOutcome.SKIPPED -> skipped++
                ImportOutcome.INVALID -> invalid++
            }
        }
        return BookmarkImportResult(
            added = added,
            updatedTags = updatedTags,
            skippedDuplicates = skipped,
            skippedInvalid = invalid,
            truncated = parsed.truncated,
            tooLarge = parsed.tooLarge,
            invalidFormat = false,
        )
    }

    /** Validates one imported URL, then inserts or merges the bookmark. */
    private suspend fun storeImportedBookmark(item: ExportedBookmark): ImportOutcome {
        val cleanUrl = sanitizeImportedBookmarkUrl(item.url) ?: return ImportOutcome.INVALID
        val existing = bookmarkDao.findByUrl(cleanUrl)
        if (existing == null) {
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
            return ImportOutcome.ADDED
        }
        return if (mergeImportedBookmarkTags(existing, item)) {
            ImportOutcome.TAGS_UPDATED
        } else {
            ImportOutcome.SKIPPED
        }
    }

    /** Decodes an imported bookmark list, or null when the format is invalid. */
    private fun parseImportedBookmarks(trimmed: String): ParsedImport? =
        when {
            trimmed.startsWith("[") -> {
                runCatching {
                    json.decodeFromString<List<ExportedBookmark>>(trimmed)
                }.getOrNull()?.let { ParsedImport(bookmarks = it) }
            }

            trimmed.startsWith("{") -> {
                parseObjectBookmarks(trimmed)?.let { ParsedImport(bookmarks = it) }
            }

            else -> {
                NetscapeBookmarkHtmlParser.parse(trimmed)?.let { parsed ->
                    ParsedImport(
                        bookmarks = parsed.bookmarks,
                        truncated = parsed.truncated,
                        tooLarge = parsed.tooLarge,
                    )
                }
            }
        }

    /** Decodes bookmarks from a backup-payload object, or null when the format is invalid. */
    private fun parseObjectBookmarks(trimmed: String): List<ExportedBookmark>? =
        runCatching {
            json.decodeFromString<BookmarkBackupPayload>(trimmed).bookmarks
        }.getOrElse {
            runCatching { json.decodeFromString<FullBackupPayload>(trimmed).bookmarks }.getOrNull()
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
