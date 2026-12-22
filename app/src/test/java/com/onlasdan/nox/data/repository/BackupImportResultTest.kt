package com.onlasdan.nox.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.data.local.AppDatabase
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.WebDavSyncSettings
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        adSubscriptions = 1,
        history = 1,
        tabs = 1,
        downloads = 1,
        savedPasswords = 1,
        savedPages = 1,
        searchHistory = 1,
        settingsImported = true,
    )
private val SECOND_COUNTS = BackupImportCounts(settingsImported = true)
private val COUNTED_AD_FILTER_PAYLOAD =
    """
    {
      "version": 2,
      "customAdFilters": ["||one.invalid^", "||two.invalid^"],
      "customCosmeticAdSelectors": {"example.invalid": ["#ad", "#banner"]},
      "adSubscriptions": [{"name": "F", "url": "https://filters.invalid/list.txt"}]
    }
    """.trimIndent()
private val AD_FILTERS_WITHOUT_SETTINGS_PAYLOAD =
    """
    {
      "version": 2,
      "settings": {
        "nightMode": true,
        "customAdFilters": ["||from-settings.invalid^"]
      },
      "customAdFilters": ["||from-top.invalid^", "||from-settings.invalid^"],
      "customCosmeticAdSelectors": {"example.invalid": ["#ad"]},
      "adSubscriptions": [{"name": "F", "url": "https://filters.invalid/list.txt"}]
    }
    """.trimIndent()
private val DUPLICATE_AD_FILTER_PAYLOAD =
    """
    {
      "version": 2,
      "settings": {
        "customAdFilters": ["||incoming.invalid^", "||existing.invalid^"]
      },
      "customAdFilters": ["||existing.invalid^", "||top.invalid^", "||top.invalid^"],
      "customCosmeticAdSelectors": {
        "example.invalid": ["#existing", "#new", "#new"],
        "other.invalid": ["#new-other"]
      },
      "adSubscriptions": [{"name": "F", "url": "https://filters.invalid/list.txt"}]
    }
    """.trimIndent()
private val DUPLICATE_AD_FILTERS =
    listOf("||existing.invalid^", "||incoming.invalid^", "||top.invalid^")
private val DUPLICATE_COSMETIC_SELECTORS =
    mapOf(
        "example.invalid" to listOf("#existing", "#new"),
        "other.invalid" to listOf("#new-other"),
    )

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

    /** Verifies custom filters, cosmetic selectors and subscriptions are counted separately. */
    @Test
    public fun `custom filters cosmetic selectors and subscriptions are counted`(): Unit =
        runBlocking {
            val first = importer().importFullBackupJson(raw = COUNTED_AD_FILTER_PAYLOAD)

            assertEquals(BackupImportCounts(adFilters = 4, adSubscriptions = 1), first)
            assertEquals(listOf("||one.invalid^", "||two.invalid^"), settings.customAdFilters)
            assertEquals(mapOf("example.invalid" to listOf("#ad", "#banner")), settings.customCosmeticAdSelectors)
            assertEquals(1, database.adFilterSubscriptionDao().getAllSnapshot().size)
            assertEquals(BackupImportCounts(), importer().importFullBackupJson(raw = COUNTED_AD_FILTER_PAYLOAD))
        }

    /** Verifies ad filters import when settings are skipped and the settings block is ignored. */
    @Test
    public fun `ad filters import without settings while settings are skipped`(): Unit =
        runBlocking {
            val counts =
                importer().importFullBackupJson(
                    raw = AD_FILTERS_WITHOUT_SETTINGS_PAYLOAD,
                    importSettings = false,
                    importAdFilters = true,
                )

            assertEquals(BackupImportCounts(adFilters = 3, adSubscriptions = 1), counts)
            assertEquals(listOf("||from-top.invalid^", "||from-settings.invalid^"), settings.customAdFilters)
            assertEquals(mapOf("example.invalid" to listOf("#ad")), settings.customCosmeticAdSelectors)
            assertFalse(settings.nightMode)
        }

    /** Verifies existing and duplicated ad filters are not counted as added. */
    @Test
    public fun `existing and duplicate ad filters are not counted as added`(): Unit =
        runBlocking {
            settings =
                NoxSettings(
                    webDavSync = KEPT_WEBDAV,
                    customAdFilters = listOf("||existing.invalid^"),
                    customCosmeticAdSelectors = mapOf("example.invalid" to listOf("#existing")),
                )

            val counts = importer().importFullBackupJson(raw = DUPLICATE_AD_FILTER_PAYLOAD)

            assertEquals(BackupImportCounts(adFilters = 4, adSubscriptions = 1, settingsImported = true), counts)
            assertEquals(DUPLICATE_AD_FILTERS, settings.customAdFilters)
            assertEquals(DUPLICATE_COSMETIC_SELECTORS, settings.customCosmeticAdSelectors)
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
