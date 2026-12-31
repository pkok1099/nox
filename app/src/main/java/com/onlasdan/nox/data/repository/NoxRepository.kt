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
import kotlinx.coroutines.flow.StateFlow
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
     * The imported entries rejected because their URL is unsafe or unsupported.
     */
    val skippedInvalid: Int = 0,
    /**
     * Whether the bookmark import stopped at the entry limit and skipped the rest.
     */
    val truncated: Boolean = false,
    /**
     * Whether the bookmark file exceeded the accepted size limit.
     */
    val tooLarge: Boolean = false,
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
 * The exported history entry.
 */
@Serializable
public data class ExportedHistoryEntry(
    /**
     * The title of the exported history entry.
     */
    val title: String,
    /**
     * The URL of the exported history entry.
     */
    val url: String,
    /**
     * The domain of the exported history entry.
     */
    val domain: String,
    /**
     * The visited at of the exported history entry.
     */
    val visitedAt: Long = 0L,
)

/**
 * The exported tab.
 */
@Serializable
public data class ExportedTab(
    /**
     * The id of the exported tab.
     */
    val id: Long,
    /**
     * The title of the exported tab.
     */
    val title: String,
    /**
     * The URL of the exported tab.
     */
    val url: String,
    /**
     * The domain of the exported tab.
     */
    val domain: String,
    /**
     * Whether it is homepage.
     */
    val isHomepage: Boolean = true,
    /**
     * Whether it is active.
     */
    val isActive: Boolean = false,
    /**
     * Whether it is desktop site.
     */
    val isDesktopSite: Boolean = false,
    /**
     * The position of the exported tab.
     */
    val position: Int = 0,
)

/**
 * The exported download record. Only the record is backed up, not the
 * downloaded file itself.
 */
@Serializable
public data class ExportedDownload(
    /**
     * The file name of the exported download.
     */
    val fileName: String,
    /**
     * The URL of the exported download.
     */
    val url: String,
    /**
     * The mime type of the exported download.
     */
    val mimeType: String,
    /**
     * The size bytes of the exported download.
     */
    val sizeBytes: Long = 0L,
    /**
     * The status of the exported download.
     */
    val status: String = "Selesai",
    /**
     * The created at of the exported download.
     */
    val createdAt: Long = 0L,
)

/**
 * The exported saved password. The password is stored exactly as saved
 * (the encrypted `enc_v1:` form) and is never decrypted for backup.
 */
@Serializable
public data class ExportedSavedPassword(
    /**
     * The title of the exported saved password.
     */
    val title: String,
    /**
     * The domain of the exported saved password.
     */
    val domain: String,
    /**
     * The URL of the exported saved password.
     */
    val url: String,
    /**
     * The username of the exported saved password.
     */
    val username: String,
    /**
     * The encrypted password of the exported saved password.
     */
    val encryptedPassword: String,
    /**
     * The created at of the exported saved password.
     */
    val createdAt: Long = 0L,
    /**
     * The updated at of the exported saved password.
     */
    val updatedAt: Long = 0L,
)

/**
 * The exported saved page record. Only the record is backed up, not the
 * offline archive file itself.
 */
@Serializable
public data class ExportedSavedPage(
    /**
     * The title of the exported saved page.
     */
    val title: String,
    /**
     * The URL of the exported saved page.
     */
    val url: String,
    /**
     * The domain of the exported saved page.
     */
    val domain: String,
    /**
     * The file path of the exported saved page.
     */
    val filePath: String,
    /**
     * The size bytes of the exported saved page.
     */
    val sizeBytes: Long = 0L,
    /**
     * The saved at of the exported saved page.
     */
    val savedAt: Long = 0L,
)

/**
 * The exported search history entry.
 */
@Serializable
public data class ExportedSearchHistory(
    /**
     * The query of the exported search history entry.
     */
    val query: String,
    /**
     * The searched at of the exported search history entry.
     */
    val searchedAt: Long = 0L,
)

/**
 * The full backup payload.
 */
@Serializable
public data class FullBackupPayload(
    /**
     * The version of the full backup payload. Version 2 adds history,
     * tabs, downloads, saved passwords, saved pages and search history;
     * version 1 files still decode because the new fields default empty.
     */
    val version: Int = 2,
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
    /**
     * The list of history entries.
     */
    val history: List<ExportedHistoryEntry> = emptyList(),
    /**
     * The list of tabs.
     */
    val tabs: List<ExportedTab> = emptyList(),
    /**
     * The list of downloads.
     */
    val downloads: List<ExportedDownload> = emptyList(),
    /**
     * The list of saved passwords (encrypted form only).
     */
    val savedPasswords: List<ExportedSavedPassword> = emptyList(),
    /**
     * The list of saved pages.
     */
    val savedPages: List<ExportedSavedPage> = emptyList(),
    /**
     * The list of search history entries.
     */
    val searchHistory: List<ExportedSearchHistory> = emptyList(),
)

/**
 * The per-type selection of a full backup export or import. Every type
 * defaults to included; the backup UI exposes one toggle per type.
 */
public data class FullBackupSelection(
    /**
     * Whether favorites are included.
     */
    val favorites: Boolean = true,
    /**
     * Whether bookmarks are included.
     */
    val bookmarks: Boolean = true,
    /**
     * Whether settings are included.
     */
    val settings: Boolean = true,
    /**
     * Whether user scripts are included.
     */
    val scripts: Boolean = true,
    /**
     * Whether ad filters are included.
     */
    val adFilters: Boolean = true,
    /**
     * Whether history is included.
     */
    val history: Boolean = true,
    /**
     * Whether tabs are included.
     */
    val tabs: Boolean = true,
    /**
     * Whether downloads are included.
     */
    val downloads: Boolean = true,
    /**
     * Whether saved passwords are included.
     */
    val savedPasswords: Boolean = true,
    /**
     * Whether saved pages are included.
     */
    val savedPages: Boolean = true,
    /**
     * Whether search history is included.
     */
    val searchHistory: Boolean = true,
)

/**
 * The core stores of [NoxRepository]: settings plus the bookmark, history,
 * download and tab tables.
 */
public data class NoxRepositoryCore(
    /** The settings repository. */
    val settingsRepository: SettingsRepository,
    /** The bookmark dao. */
    val bookmarkDao: BookmarkDao,
    /** The history dao. */
    val historyDao: HistoryDao,
    /** The download dao. */
    val downloadDao: DownloadDao,
    /** The tab dao. */
    val tabDao: TabDao,
)

/**
 * The content stores of [NoxRepository]: search history, saved passwords,
 * user scripts, saved pages and ad-filter subscriptions.
 */
public data class NoxRepositoryContent(
    /** The search history dao. */
    val searchHistoryDao: SearchHistoryDao,
    /** The saved password dao. */
    val savedPasswordDao: SavedPasswordDao,
    /** The user script dao. */
    val userScriptDao: UserScriptDao,
    /** The saved page dao. */
    val savedPageDao: SavedPageDao,
    /** The ad filter subscription dao. */
    val adFilterSubscriptionDao: AdFilterSubscriptionDao,
    /** The directory that legitimately holds saved-page archives. */
    val savedPagesDir: java.io.File,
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
    private val core: NoxRepositoryCore,
    private val content: NoxRepositoryContent,
) : SettingsOperations by SettingsStore(core.settingsRepository),
    AppPreferencesOperations by core.settingsRepository,
    NextLaunchCleanupPreferencesOperations by core.settingsRepository,
    TabOperations by TabStore(core.tabDao),
    BookmarkCrudOperations by BookmarkStore(core.bookmarkDao),
    ManualBookmarkOperations by ManualBookmarkStore(core.bookmarkDao),
    BookmarkTagOperations by BookmarkTagStore(core.bookmarkDao),
    BookmarkImportExportOperations by BookmarkImportExportStore(core.bookmarkDao, repositoryJson),
    BackupExportOperations by BackupExporter(
        core.bookmarkDao,
        content.userScriptDao,
        content.adFilterSubscriptionDao,
        core.settingsRepository,
        repositoryJson,
        core.historyDao,
        core.tabDao,
        core.downloadDao,
        content.savedPasswordDao,
        content.savedPageDao,
        content.searchHistoryDao,
    ),
    BackupImportOperations by BackupImporter(
        core.bookmarkDao,
        content.userScriptDao,
        content.adFilterSubscriptionDao,
        repositoryJson,
        BackupSettingsImporter(core.settingsRepository),
        core.historyDao,
        core.tabDao,
        core.downloadDao,
        content.savedPasswordDao,
        content.savedPageDao,
        content.searchHistoryDao,
        content.savedPagesDir,
    ),
    HistoryOperations by HistoryStore(core.historyDao, content.searchHistoryDao),
    DownloadOperations by DownloadStore(core.downloadDao),
    PasswordOperations by PasswordStore(content.savedPasswordDao),
    PasswordCsvOperations by PasswordCsvImporter(content.savedPasswordDao),
    UserScriptOperations by UserScriptStore(content.userScriptDao),
    SavedPageOperations by SavedPageStore(content.savedPageDao, content.savedPagesDir),
    AdSubscriptionOperations by AdSubscriptionStore(content.adFilterSubscriptionDao) {
    /**
     * Whether the persisted settings have been loaded from DataStore.
     */
    public val settingsLoaded: StateFlow<Boolean> = core.settingsRepository.isLoaded

    /**
     * Triggers a fresh snapshot pass across local Room tables and prunes saved-page records
     * whose offline archive file no longer exists on disk.
     */
    public suspend fun syncLocalEntities(): LocalSyncResult {
        val bookmarkCount = core.bookmarkDao.getAllSnapshot().size
        val passwordCount = content.savedPasswordDao.getAllSnapshot().size
        val scriptCount = content.userScriptDao.getAllSnapshot().size
        val adSubCount = content.adFilterSubscriptionDao.getAllSnapshot().size
        val savedPages = content.savedPageDao.getAllSnapshot()
        var prunedSavedPages = 0
        savedPages.forEach { page ->
            if (page.filePath.isNotBlank() && !File(page.filePath).exists()) {
                content.savedPageDao.deleteById(page.id)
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
