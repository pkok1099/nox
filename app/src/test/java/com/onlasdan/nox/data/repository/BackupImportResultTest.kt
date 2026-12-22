package com.onlasdan.nox.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.data.local.AppDatabase
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.WebDavSyncSettings
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

private const val KEPT_COUNTER = 7L
private val KEPT_WEBDAV =
    WebDavSyncSettings(
        serverUrl = "keep-server",
        username = "keep-user",
        encryptedPassword = "enc_v1:keep",
        backupCounter = KEPT_COUNTER,
        lastSeenBackupCounters = mapOf("keep-device" to KEPT_COUNTER),
    )
private const val PAYLOAD =
    """
    {
      "version": 2,
      "exportedAt": 1234567890,
      "bookmarks": [{"title": "B", "url": "https://example.invalid/b", "domain": "example.invalid"}],
      "scripts": [{"name": "S", "code": "console.log(1)"}],
      "customAdFilters": ["||ads.invalid^"],
      "adSubscriptions": [{"name": "F", "url": "https://filters.invalid/list.txt"}],
      "history": [{"title": "H", "url": "https://example.invalid/h", "domain": "example.invalid", "visitedAt": 10}],
      "tabs": [{"id": 1, "title": "T", "url": "https://example.invalid/t", "domain": "example.invalid"}],
      "downloads": [{"fileName": "f.bin", "url": "https://example.invalid/f", "mimeType": "application/octet-stream", "createdAt": 20}],
      "savedPasswords": [{"title": "P", "domain": "example.invalid", "url": "https://example.invalid/p", "username": "u", "encryptedPassword": "enc_v1:fake"}],
      "savedPages": [{"title": "SP", "url": "https://example.invalid/sp", "domain": "example.invalid", "filePath": ""}],
      "searchHistory": [{"query": "q", "searchedAt": 30}],
      "settings": {
        "nightMode": true,
        "webDavSync": {
          "serverUrl": "attacker-server",
          "username": "attacker-user",
          "encryptedPassword": "enc_v1:attacker"
        }
      }
    }
    """.trimIndent()
private val FIRST_COUNTS =
    BackupImportCounts(
        bookmarks = 1,
        scripts = 1,
        adFilters = 1,
        history = 1,
        tabs = 1,
        downloads = 1,
        savedPasswords = 1,
        savedPages = 1,
        searchHistory = 1,
        settingsImported = true,
    )
private val SECOND_COUNTS = BackupImportCounts(settingsImported = true)

/** Tests that importing the same backup twice is idempotent for rows and settings. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class BackupImportResultTest {
    private lateinit var database: AppDatabase
    private lateinit var settings: NoxSettings

    /** Creates an in-memory database and a settings snapshot with a device-owned WebDAV config. */
    @Before
    public fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        settings = NoxSettings(webDavSync = KEPT_WEBDAV)
    }

    /** Closes the in-memory database. */
    @After
    public fun tearDown() {
        database.close()
    }

    /** Builds the importer over the in-memory DAOs and the local settings snapshot. */
    private fun importer(): BackupImporter =
        BackupImporter(
            bookmarkDao = database.bookmarkDao(),
            userScriptDao = database.userScriptDao(),
            adFilterSubscriptionDao = database.adFilterSubscriptionDao(),
            json = repositoryJson,
            settingsImporter = BackupSettingsImporter { transform -> settings = transform(settings) },
            historyDao = database.historyDao(),
            tabDao = database.tabDao(),
            downloadDao = database.downloadDao(),
            savedPasswordDao = database.savedPasswordDao(),
            savedPageDao = database.savedPageDao(),
            searchHistoryDao = database.searchHistoryDao(),
            savedPagesDir = File("."),
        )

    /** Verifies the first import reports every added item and the second adds none. */
    @Test
    public fun `double import adds nothing the second time`(): Unit =
        runBlocking {
            val importer = importer()
            val first = importer.importFullBackupJson(raw = PAYLOAD)
            assertEquals(FIRST_COUNTS, first)
            val settingsAfterFirst = settings
            val second = importer.importFullBackupJson(raw = PAYLOAD)
            assertEquals(SECOND_COUNTS, second)
            assertStoredCounts()
            assertEquals(settingsAfterFirst, settings)
            assertEquals(KEPT_WEBDAV, settings.webDavSync)
            assertTrue(settings.customAdFilters.contains("||ads.invalid^"))
            assertTrue(settings.nightMode)
        }

    /** Verifies each table holds exactly one row after both imports. */
    private suspend fun assertStoredCounts() {
        assertEquals(1, database.bookmarkDao().getAllSnapshot().size)
        assertEquals(1, database.userScriptDao().getAllSnapshot().size)
        assertEquals(1, database.adFilterSubscriptionDao().getAllSnapshot().size)
        assertEquals(1, database.historyDao().getAllSnapshot().size)
        assertEquals(1, database.tabDao().getAllSnapshot().size)
        assertEquals(1, database.downloadDao().getAllSnapshot().size)
        assertEquals(1, database.savedPasswordDao().getAllSnapshot().size)
        assertEquals(1, database.savedPageDao().getAllSnapshot().size)
        assertEquals(1, database.searchHistoryDao().getAllSnapshot().size)
    }
}
