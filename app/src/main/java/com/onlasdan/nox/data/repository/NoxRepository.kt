package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.AdFilterSubscriptionDao
import com.onlasdan.nox.data.local.BookmarkDao
import com.onlasdan.nox.data.local.DownloadDao
import com.onlasdan.nox.data.local.HistoryDao
import com.onlasdan.nox.data.local.SavedPageDao
import com.onlasdan.nox.data.local.SavedPasswordDao
import com.onlasdan.nox.data.local.SearchHistoryDao
import com.onlasdan.nox.data.local.TabDao
import com.onlasdan.nox.data.local.UserScriptDao
import com.onlasdan.nox.data.model.NoxSettings
import kotlinx.serialization.Serializable
import java.io.File

/**
 * The exported bookmark.
 */
@Serializable
public data class ExportedBookmark(
    /**
     * The title of the exported bookmark.
     */
    val title: String,
    /**
     * The URL of the exported bookmark.
     */
    val url: String,
    /**
     * The domain of the exported bookmark.
     */
    val domain: String,
    /**
     * Whether it is favorite.
     */
    val isFavorite: Boolean = false,
    /**
     * The list of tags.
     */
    val tags: List<String> = emptyList(),
    /**
     * The created at of the exported bookmark.
     */
    val createdAt: Long = 0L,
)

/**
 * The bookmark import result.
 */
public data class BookmarkImportResult(
    /**
     * The added of the bookmark import result.
     */
    val added: Int = 0,
    /**
     * The updated tags of the bookmark import result.
     */
    val updatedTags: Int = 0,
    /**
     * The skipped duplicates of the bookmark import result.
     */
    val skippedDuplicates: Int = 0,
    /**
     * Whether it has invalid format.
     */
    val invalidFormat: Boolean = false,
)

/**
 * The bookmark backup payload.
 */
@Serializable
public data class BookmarkBackupPayload(
    /**
     * The app of the bookmark backup payload.
     */
    val app: String = "Nox",
    /**
     * The version of the bookmark backup payload.
     */
    val version: Int = 1,
    /**
     * The exported at of the bookmark backup payload.
     */
    val exportedAt: Long = System.currentTimeMillis(),
    /**
     * The count of the bookmark backup payload.
     */
    val count: Int = 0,
    /**
     * The list of bookmarks.
     */
    val bookmarks: List<ExportedBookmark> = emptyList(),
)

/**
 * The exported user script.
 */
@Serializable
public data class ExportedUserScript(
    /**
     * The name of the exported user script.
     */
    val name: String,
    /**
     * The match pattern of the exported user script.
     */
    val matchPattern: String = "*://*/*",
    /**
     * The code of the exported user script.
     */
    val code: String,
    /**
     * The source url of the exported user script.
     */
    val sourceUrl: String = "",
    /**
     * Whether it has enabled.
     */
    val enabled: Boolean = true,
)

/**
 * The exported ad subscription.
 */
@Serializable
public data class ExportedAdSubscription(
    /**
     * The name of the exported ad subscription.
     */
    val name: String,
    /**
     * The URL of the exported ad subscription.
     */
    val url: String,
    /**
     * Whether it has enabled.
     */
    val enabled: Boolean = true,
)

/**
 * The full backup payload.
 */
@Serializable
public data class FullBackupPayload(
    /**
     * The version of the full backup payload.
     */
    val version: Int = 1,
    /**
     * The exported at of the full backup payload.
     */
    val exportedAt: Long = System.currentTimeMillis(),
    /**
     * The list of bookmarks.
     */
    val bookmarks: List<ExportedBookmark> = emptyList(),
    /**
     * The settings of the full backup payload.
     */
    val settings: NoxSettings? = null,
    /**
     * The list of scripts.
     */
    val scripts: List<ExportedUserScript> = emptyList(),
    /**
     * The list of custom ad filters.
     */
    val customAdFilters: List<String> = emptyList(),
    /**
     * The custom cosmetic ad selectors of the full backup payload.
     */
    val customCosmeticAdSelectors: Map<String, List<String>> = emptyMap(),
    /**
     * The list of ad subscriptions.
     */
    val adSubscriptions: List<ExportedAdSubscription> = emptyList(),
)

/**
 * The repository for nox.
 *
 * A thin facade over the domain stores: settings live in [SettingsStore],
 * bookmarks in [BookmarkStore], [ManualBookmarkStore], [BookmarkTagStore] and
 * [BookmarkImportExportStore], backups in [BackupExporter] and [BackupImporter],
 * history in [HistoryStore], downloads in [DownloadStore], passwords in
 * [PasswordStore] and [PasswordCsvImporter], user scripts in [UserScriptStore],
 * saved pages in [SavedPageStore], ad subscriptions in [AdSubscriptionStore]
 * and tabs in [TabStore]. The public API is unchanged; only [syncLocalEntities]
 * still lives here because it spans every table.
 */
public class NoxRepository(
    private val settingsRepository: SettingsRepository,
    private val bookmarkDao: BookmarkDao,
    private val historyDao: HistoryDao,
    private val downloadDao: DownloadDao,
    private val tabDao: TabDao,
    private val searchHistoryDao: SearchHistoryDao,
    private val savedPasswordDao: SavedPasswordDao,
    private val userScriptDao: UserScriptDao,
    private val savedPageDao: SavedPageDao,
    private val adFilterSubscriptionDao: AdFilterSubscriptionDao,
) : SettingsOperations by SettingsStore(settingsRepository),
    AppPreferencesOperations by settingsRepository,
    TabOperations by TabStore(tabDao),
    BookmarkCrudOperations by BookmarkStore(bookmarkDao),
    ManualBookmarkOperations by ManualBookmarkStore(bookmarkDao),
    BookmarkTagOperations by BookmarkTagStore(bookmarkDao),
    BookmarkImportExportOperations by BookmarkImportExportStore(bookmarkDao, repositoryJson),
    BackupExportOperations by BackupExporter(
        bookmarkDao,
        userScriptDao,
        adFilterSubscriptionDao,
        settingsRepository,
        repositoryJson,
    ),
    BackupImportOperations by BackupImporter(
        bookmarkDao,
        userScriptDao,
        adFilterSubscriptionDao,
        repositoryJson,
        BackupSettingsImporter(settingsRepository),
    ),
    HistoryOperations by HistoryStore(historyDao, searchHistoryDao),
    DownloadOperations by DownloadStore(downloadDao),
    PasswordOperations by PasswordStore(savedPasswordDao),
    PasswordCsvOperations by PasswordCsvImporter(savedPasswordDao),
    UserScriptOperations by UserScriptStore(userScriptDao),
    SavedPageOperations by SavedPageStore(savedPageDao),
    AdSubscriptionOperations by AdSubscriptionStore(adFilterSubscriptionDao) {
    /**
     * Triggers a fresh snapshot pass across local Room tables and prunes saved-page records
     * whose offline archive file no longer exists on disk.
     */
    public suspend fun syncLocalEntities(): LocalSyncResult {
        val bookmarkCount = bookmarkDao.getAllSnapshot().size
        val passwordCount = savedPasswordDao.getAllSnapshot().size
        val scriptCount = userScriptDao.getAllSnapshot().size
        val adSubCount = adFilterSubscriptionDao.getAllSnapshot().size
        val savedPages = savedPageDao.getAllSnapshot()
        var prunedSavedPages = 0
        savedPages.forEach { page ->
            if (page.filePath.isNotBlank() && !File(page.filePath).exists()) {
                savedPageDao.deleteById(page.id)
                prunedSavedPages++
            }
        }
        return LocalSyncResult(
            bookmarks = bookmarkCount,
            passwords = passwordCount,
            scripts = scriptCount,
            adSubscriptions = adSubCount,
            savedPages = (savedPages.size - prunedSavedPages).coerceAtLeast(0),
            prunedMissingFiles = prunedSavedPages,
        )
    }
}

/**
 * The local sync result.
 */
public data class LocalSyncResult(
    /**
     * The bookmarks of the local sync result.
     */
    val bookmarks: Int,
    /**
     * The passwords of the local sync result.
     */
    val passwords: Int,
    /**
     * The scripts of the local sync result.
     */
    val scripts: Int,
    /**
     * The ad subscriptions of the local sync result.
     */
    val adSubscriptions: Int,
    /**
     * The saved pages of the local sync result.
     */
    val savedPages: Int,
    /**
     * The pruned missing files of the local sync result.
     */
    val prunedMissingFiles: Int,
)
