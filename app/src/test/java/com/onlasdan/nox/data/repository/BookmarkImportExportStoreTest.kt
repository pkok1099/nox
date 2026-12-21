package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.BookmarkDao
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.tagList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** In-memory bookmark DAO used to exercise import and export without Room. */
private class FakeBookmarkDao(initial: List<BookmarkEntity> = emptyList()) : BookmarkDao {
    private val bookmarks = initial.toMutableList()
    private val state = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    /** Returns a copy of the stored bookmarks for assertions. */
    fun snapshot(): List<BookmarkEntity> = bookmarks.toList()

    override fun observeAll(): Flow<List<BookmarkEntity>> = state

    override fun observeFavorites(): Flow<List<BookmarkEntity>> = state.map { list -> list.filter { it.isFavorite } }

    override suspend fun getAllSnapshot(): List<BookmarkEntity> = bookmarks.sortedByDescending { it.createdAt }

    override suspend fun findByUrl(url: String): BookmarkEntity? = bookmarks.firstOrNull { it.url == url }

    override suspend fun insert(bookmark: BookmarkEntity): Long {
        val inserted =
            bookmark.copy(
                id =
                    if (bookmark.id != 0L) {
                        bookmark.id
                    } else {
                        nextId++
                    },
            )
        bookmarks.removeAll { it.id == inserted.id }
        bookmarks.add(inserted)
        publish()
        return inserted.id
    }

    override suspend fun insertAll(bookmarks: List<BookmarkEntity>) {
        bookmarks.forEach { insert(it) }
    }

    override suspend fun setFavorite(id: Long, isFavorite: Boolean) {
        replace(id) { it.copy(isFavorite = isFavorite) }
    }

    override suspend fun updateTitleAndFavorite(
        id: Long,
        title: String,
        isFavorite: Boolean,
    ) {
        replace(id) { it.copy(title = title, isFavorite = isFavorite) }
    }

    override suspend fun deleteById(id: Long) {
        bookmarks.removeAll { it.id == id }
        publish()
    }

    override fun observeByTag(tag: String): Flow<List<BookmarkEntity>> =
        state.map { list -> list.filter { tag in it.tagList() } }

    override suspend fun updateTags(id: Long, tags: String) {
        replace(id) { it.copy(tags = tags) }
    }

    override suspend fun insertEntity(entity: BookmarkEntity): Long = insert(entity)

    override suspend fun insertEntities(entities: List<BookmarkEntity>): List<Long> = entities.map { insert(it) }

    override suspend fun updateEntity(entity: BookmarkEntity) {
        replace(entity.id) { entity }
    }

    override suspend fun deleteEntity(entity: BookmarkEntity) {
        deleteById(entity.id)
    }

    override suspend fun deleteEntities(entities: List<BookmarkEntity>) {
        entities.forEach { deleteById(it.id) }
    }

    /** Replaces one row by id and publishes the new snapshot. */
    private fun replace(id: Long, transform: (BookmarkEntity) -> BookmarkEntity) {
        val index = bookmarks.indexOfFirst { it.id == id }
        if (index >= 0) {
            bookmarks[index] = transform(bookmarks[index])
            publish()
        }
    }

    /** Publishes the current rows to observers. */
    private fun publish() {
        state.value = bookmarks.toList()
    }
}

private const val EXISTING_URL = "https://existing.example/"
private const val DANGEROUS_HTML = "javascript:alert(1)"

/** UTF-8 byte-order mark used by the BOM import fixture. */
private const val UTF8_BOM = "\uFEFF"

/** Fixture existing bookmark used to verify duplicate and tag-merge handling. */
private fun existingBookmark(): BookmarkEntity =
    BookmarkEntity(
        id = 1,
        title = "Existing",
        url = EXISTING_URL,
        domain = "existing.example",
        tags = "news",
    )

/** Fixture HTML with valid, duplicate, existing and invalid bookmark anchors. */
private fun importHtmlFixture(): String =
    """
    <!DOCTYPE NETSCAPE-Bookmark-file-1>
    <DL><p>
        <DT><A HREF="https://new.example/a" ADD_DATE="1700000000">New A</A>
        <DT><A HREF="$EXISTING_URL">Existing again</A>
        <DT><A HREF="https://new.example/b">New B</A>
        <DT><A HREF="https://new.example/b">New B duplicate</A>
        <DT><A HREF="$DANGEROUS_HTML">Bad JS</A>
        <DT><A HREF="data:text/html;base64,AAAA">Bad data</A>
        <DT><A HREF="file:///etc/passwd">Bad file</A>
        <DT><A HREF="https:///no-host">No host</A>
    </DL><p>
    """.trimIndent()

/** Fixture bookmark used by the legacy backup payload tests. */
private fun backupBookmark(): ExportedBookmark =
    ExportedBookmark(
        title = "Backup",
        url = "https://backup.example/",
        domain = "backup.example",
        createdAt = 123_000L,
    )

/** Fixture source rows for the HTML export round-trip test. */
private fun exportRoundTripBookmarks(): List<BookmarkEntity> =
    listOf(
        BookmarkEntity(
            id = 1,
            title = "A & B <tag> \"quoted\"",
            url = "https://one.example/?x=1&y=2",
            domain = "one.example",
            createdAt = 1_700_000_000_000L,
        ),
        BookmarkEntity(
            id = 2,
            title = "Two",
            url = "https://two.example/",
            domain = "two.example",
            createdAt = 1_600_000_000_000L,
        ),
    )

/** Tests bookmark import validation, dedup and HTML export through the store. */
public class BookmarkImportExportStoreTest {
    /** Verifies HTML import validates URLs and counts invalid and duplicate entries separately. */
    @Test
    public fun `html import validates urls and dedupes existing and file entries`(): TestResult =
        runTest {
            val dao = FakeBookmarkDao(listOf(existingBookmark()))
            val store = BookmarkImportExportStore(bookmarkDao = dao, json = repositoryJson)
            val result = store.importBookmarksJson(importHtmlFixture())
            assertEquals(2, result.added)
            assertEquals(2, result.skippedDuplicates)
            assertEquals(4, result.skippedInvalid)
            assertEquals(0, result.updatedTags)
            assertFalse(result.invalidFormat)
            assertFalse(result.truncated)
            assertFalse(result.tooLarge)
            assertEquals(3, dao.snapshot().size)
            val added = dao.snapshot().first { it.url == "https://new.example/a" }
            assertEquals("New A", added.title)
            assertEquals(1_700_000_000_000L, added.createdAt)
            assertNull(dao.snapshot().firstOrNull { it.url == DANGEROUS_HTML })
            assertEquals("news", dao.snapshot().first { it.url == EXISTING_URL }.tags)
        }

    /** Verifies the legacy JSON array path still imports valid entries and rejects unsafe URLs. */
    @Test
    public fun `json array import applies url validation`(): TestResult =
        runTest {
            val dao = FakeBookmarkDao()
            val store = BookmarkImportExportStore(bookmarkDao = dao, json = repositoryJson)
            val json =
                """
                [
                  {"title":"Valid","url":"https://example.com/ok","domain":"example.com","createdAt":1000},
                  {"title":"Bad JS","url":"$DANGEROUS_HTML","domain":"x"},
                  {"title":"Bad data","url":"data:text/html,AAAA","domain":"x"},
                  {"title":"Bad file","url":"file:///etc/passwd","domain":"x"},
                  {"title":"No host","url":"https:///no-host","domain":""}
                ]
                """.trimIndent()
            val result = store.importBookmarksJson(json)
            assertEquals(1, result.added)
            assertEquals(4, result.skippedInvalid)
            assertFalse(result.invalidFormat)
            assertEquals(1, dao.snapshot().size)
            assertEquals("https://example.com/ok", dao.snapshot().first().url)
            assertEquals(1_000L, dao.snapshot().first().createdAt)
        }

    /** Verifies the legacy bookmark backup JSON payload still imports. */
    @Test
    public fun `backup payload still imports`(): TestResult =
        runTest {
            val dao = FakeBookmarkDao()
            val store = BookmarkImportExportStore(bookmarkDao = dao, json = repositoryJson)
            val backupJson =
                repositoryJson.encodeToString(
                    BookmarkBackupPayload.serializer(),
                    BookmarkBackupPayload(bookmarks = listOf(backupBookmark())),
                )
            val backupResult = store.importBookmarksJson(backupJson)
            assertEquals(1, backupResult.added)
            assertFalse(backupResult.invalidFormat)
        }

    /** Verifies the full backup JSON payload still imports its bookmarks. */
    @Test
    public fun `full backup payload still imports`(): TestResult =
        runTest {
            val dao = FakeBookmarkDao()
            val store = BookmarkImportExportStore(bookmarkDao = dao, json = repositoryJson)
            val fullJson =
                repositoryJson.encodeToString(
                    FullBackupPayload.serializer(),
                    FullBackupPayload(bookmarks = listOf(backupBookmark().copy(url = "https://full.example/"))),
                )
            val fullResult = store.importBookmarksJson(fullJson)
            assertEquals(1, fullResult.added)
            assertEquals(1, dao.snapshot().size)
        }

    /** Verifies tags merge on a duplicate URL and duplicates without new tags are skipped. */
    @Test
    public fun `duplicate url merges new tags and otherwise counts as skipped`(): TestResult =
        runTest {
            val dao = FakeBookmarkDao(listOf(existingBookmark()))
            val store = BookmarkImportExportStore(bookmarkDao = dao, json = repositoryJson)
            val withNewTags =
                """
                [{"title":"Existing","url":"$EXISTING_URL","domain":"existing.example","tags":["tech"]}]
                """.trimIndent()
            val updated = store.importBookmarksJson(withNewTags)
            assertEquals(1, updated.updatedTags)
            assertEquals(0, updated.added)
            assertEquals("news,tech", dao.snapshot().first().tags)
            val duplicate = store.importBookmarksJson(withNewTags)
            assertEquals(0, duplicate.updatedTags)
            assertEquals(1, duplicate.skippedDuplicates)
        }

    /** Verifies exported HTML is escaped and can be imported back into an empty store. */
    @Test
    public fun `html export snapshot round trips`(): TestResult =
        runTest {
            val source = FakeBookmarkDao(exportRoundTripBookmarks())
            val exporter = BookmarkImportExportStore(bookmarkDao = source, json = repositoryJson)
            val (html, count) = exporter.exportBookmarksSnapshotHtml()
            assertEquals(2, count)
            assertTrue(html.contains("&amp;"))
            assertFalse(html.contains("<tag>"))

            val targetDao = FakeBookmarkDao()
            val importer = BookmarkImportExportStore(bookmarkDao = targetDao, json = repositoryJson)
            val result = importer.importBookmarksJson(html)
            assertEquals(2, result.added)
            assertFalse(result.invalidFormat)
            val first = targetDao.snapshot().first { it.id == 1L }
            assertEquals("A & B <tag> \"quoted\"", first.title)
            assertEquals("https://one.example/?x=1&y=2", first.url)
            assertEquals(1_700_000_000_000L, first.createdAt)
        }

    /** Verifies an oversized HTML document is rejected rather than partially imported. */
    @Test
    public fun `oversized html is reported as too large`(): TestResult =
        runTest {
            val dao = FakeBookmarkDao()
            val store = BookmarkImportExportStore(bookmarkDao = dao, json = repositoryJson)
            val result = store.importBookmarksJson("x".repeat(MAX_BOOKMARK_HTML_CHARS + 1))
            assertTrue(result.tooLarge)
            assertFalse(result.invalidFormat)
            assertEquals(0, result.added)
            assertTrue(dao.snapshot().isEmpty())
        }

    /** Verifies a bare DL wrapper without doctype or HREF anchor is rejected as invalid format. */
    @Test
    public fun `dl without doctype or href anchor is invalid format`(): TestResult =
        runTest {
            val dao = FakeBookmarkDao()
            val store = BookmarkImportExportStore(bookmarkDao = dao, json = repositoryJson)
            val result = store.importBookmarksJson("<DL><p><DT><H3>Folder</H3></DL><p>")
            assertTrue(result.invalidFormat)
            assertEquals(0, result.added)
            assertTrue(dao.snapshot().isEmpty())
        }

    /** Verifies plain HTML with an HREF anchor is rejected as an invalid bookmark format. */
    @Test
    public fun `plain html with href anchor is invalid format`(): TestResult =
        runTest {
            val dao = FakeBookmarkDao()
            val store = BookmarkImportExportStore(bookmarkDao = dao, json = repositoryJson)
            val result =
                store.importBookmarksJson(
                    "<html><body><p>See <a href=\"https://example.com/page\">link</a></p></body></html>",
                )
            assertTrue(result.invalidFormat)
            assertEquals(0, result.added)
            assertTrue(dao.snapshot().isEmpty())
        }

    /** Verifies JSON and HTML documents prefixed with a UTF-8 BOM import after BOM stripping. */
    @Test
    public fun `bom prefixed json and html import after stripping`(): TestResult =
        runTest {
            val json =
                UTF8_BOM +
                    "[{\"title\":\"Bom\",\"url\":\"https://bom.example/\",\"domain\":\"bom.example\"}]"
            val jsonStore = BookmarkImportExportStore(bookmarkDao = FakeBookmarkDao(), json = repositoryJson)
            val jsonResult = jsonStore.importBookmarksJson(stripUtf8Bom(json))
            assertEquals(1, jsonResult.added)
            assertFalse(jsonResult.invalidFormat)

            val html = UTF8_BOM + importHtmlFixture()
            val dao = FakeBookmarkDao(listOf(existingBookmark()))
            val htmlStore = BookmarkImportExportStore(bookmarkDao = dao, json = repositoryJson)
            val htmlResult = htmlStore.importBookmarksJson(stripUtf8Bom(html))
            assertEquals(2, htmlResult.added)
            assertFalse(htmlResult.invalidFormat)
        }

    /** Verifies the new result counters default to zero and do not break old callers. */
    @Test
    public fun `import result defaults stay compatible`() {
        val result = BookmarkImportResult(added = 3)
        assertEquals(0, result.skippedInvalid)
        assertFalse(result.truncated)
        assertFalse(result.tooLarge)
    }
}
