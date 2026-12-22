package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.AdFilterSubscriptionDao
import com.onlasdan.nox.data.local.AdFilterSubscriptionEntity
import com.onlasdan.nox.data.local.BookmarkDao
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.DownloadDao
import com.onlasdan.nox.data.local.DownloadEntity
import com.onlasdan.nox.data.local.HistoryDao
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.local.SavedPageDao
import com.onlasdan.nox.data.local.SavedPageEntity
import com.onlasdan.nox.data.local.SavedPasswordDao
import com.onlasdan.nox.data.local.SavedPasswordEntity
import com.onlasdan.nox.data.local.SearchHistoryDao
import com.onlasdan.nox.data.local.SearchHistoryEntity
import com.onlasdan.nox.data.local.TabDao
import com.onlasdan.nox.data.local.TabEntity
import com.onlasdan.nox.data.local.UserScriptDao
import com.onlasdan.nox.data.local.UserScriptEntity
import com.onlasdan.nox.data.local.encodeBookmarkTags
import kotlinx.serialization.json.Json

/**
 * The number of items a full-backup import actually added, per category, and
 * whether the settings block of the backup was applied.
 *
 * Every item count reports only rows that were newly inserted or upserted; a
 * repeated import of the same backup therefore reports zero for already stored
 * items. [adFilters] counts the custom network filters and custom cosmetic
 * selectors added, while [adSubscriptions] counts the subscription rows added.
 * The type carries no URLs, paths, credentials or other payload values.
 */
public data class BackupImportCounts(
    /** The bookmarks added. */
    public val bookmarks: Int = 0,
    /** The user scripts added. */
    public val scripts: Int = 0,
    /** The custom ad filters and cosmetic selectors added. */
    public val adFilters: Int = 0,
    /** The ad-filter subscriptions added. */
    public val adSubscriptions: Int = 0,
    /** The history entries added. */
    public val history: Int = 0,
    /** The tabs added. */
    public val tabs: Int = 0,
    /** The download records added. */
    public val downloads: Int = 0,
    /** The saved passwords added. */
    public val savedPasswords: Int = 0,
    /** The saved pages added. */
    public val savedPages: Int = 0,
    /** The search history entries added. */
    public val searchHistory: Int = 0,
    /** Whether the settings block present in the backup was applied. */
    public val settingsImported: Boolean = false,
)

/** The full-backup import operations of [NoxRepository]. */
public interface BackupImportOperations {
    /**
     * Performs the import full backup json operation.
     */
    public suspend fun importFullBackupJson(
        raw: String,
        importFavorites: Boolean = true,
        importBookmarks: Boolean = true,
        importSettings: Boolean = true,
        importScripts: Boolean = true,
        importAdFilters: Boolean = true,
        importHistory: Boolean = true,
        importTabs: Boolean = true,
        importDownloads: Boolean = true,
        importSavedPasswords: Boolean = true,
        importSavedPages: Boolean = true,
        importSearchHistory: Boolean = true,
    ): BackupImportCounts
}

/** Implements [BackupImportOperations] over the bookmark, script and subscription DAOs. */
internal class BackupImporter(
    private val bookmarkDao: BookmarkDao,
    private val userScriptDao: UserScriptDao,
    private val adFilterSubscriptionDao: AdFilterSubscriptionDao,
    private val json: Json,
    private val settingsImporter: BackupSettingsImporter,
    private val historyDao: HistoryDao,
    private val tabDao: TabDao,
    private val downloadDao: DownloadDao,
    private val savedPasswordDao: SavedPasswordDao,
    private val savedPageDao: SavedPageDao,
    private val searchHistoryDao: SearchHistoryDao,
    private val savedPagesDir: java.io.File,
) : BackupImportOperations {
    override suspend fun importFullBackupJson(
        raw: String,
        importFavorites: Boolean,
        importBookmarks: Boolean,
        importSettings: Boolean,
        importScripts: Boolean,
        importAdFilters: Boolean,
        importHistory: Boolean,
        importTabs: Boolean,
        importDownloads: Boolean,
        importSavedPasswords: Boolean,
        importSavedPages: Boolean,
        importSearchHistory: Boolean,
    ): BackupImportCounts {
        val payload = json.decodeFromString<FullBackupPayload>(raw)
        val counts =
            BackupImportCounts(
                bookmarks = importBackupBookmarks(payload, importFavorites, importBookmarks),
                scripts = importBackupScripts(payload, importScripts),
                adSubscriptions = importBackupSubscriptions(payload, importAdFilters),
                history = importBackupHistory(payload, importHistory),
                tabs = importBackupTabs(payload, importTabs),
                downloads = importBackupDownloads(payload, importDownloads),
                savedPasswords = importBackupSavedPasswords(payload, importSavedPasswords),
                savedPages = importBackupSavedPages(payload, importSavedPages),
                searchHistory = importBackupSearchHistory(payload, importSearchHistory),
                settingsImported = importSettings && payload.settings != null,
            )
        return counts.copy(
            adFilters = settingsImporter.importBackupSettings(payload, importSettings, importAdFilters),
        )
    }

    /** Imports the bookmarks of a full backup; returns how many were added. */
    private suspend fun importBackupBookmarks(
        payload: FullBackupPayload,
        importFavorites: Boolean,
        importBookmarks: Boolean,
    ): Int {
        var addedBookmarks = 0
        payload.bookmarks.forEach { b ->
            if (isNewBackupBookmark(b, importFavorites, importBookmarks)) {
                insertBackupBookmark(b)
                addedBookmarks++
            }
        }
        return addedBookmarks
    }

    /** Returns whether a backup bookmark may be imported and is not already stored. */
    private suspend fun isNewBackupBookmark(
        b: ExportedBookmark,
        importFavorites: Boolean,
        importBookmarks: Boolean,
    ): Boolean {
        val allowed = (b.isFavorite && importFavorites) || (!b.isFavorite && importBookmarks)
        return allowed && b.url.isNotBlank() && bookmarkDao.findByUrl(b.url) == null
    }

    /** Inserts one imported backup bookmark. */
    private suspend fun insertBackupBookmark(b: ExportedBookmark) {
        bookmarkDao.insert(
            BookmarkEntity(
                title = b.title.ifBlank { b.domain },
                url = b.url,
                domain = b.domain.ifBlank { UrlHelper.extractDomain(b.url) },
                isFavorite = b.isFavorite,
                tags = encodeBookmarkTags(b.tags),
                createdAt = resolvedCreatedAt(b.createdAt),
            ),
        )
    }

    /** Imports the user scripts of a full backup; returns how many were added. */
    private suspend fun importBackupScripts(payload: FullBackupPayload, importScripts: Boolean): Int {
        if (!importScripts || payload.scripts.isEmpty()) {
            return 0
        }
        val existingNames = userScriptDao.getAllSnapshot().map { it.name.lowercase() }.toSet()
        return importNewBackupScripts(payload.scripts, existingNames)
    }

    /** Inserts the backup scripts whose names are not already stored; returns how many were added. */
    private suspend fun importNewBackupScripts(scripts: List<ExportedUserScript>, existingNames: Set<String>): Int {
        var addedScripts = 0
        scripts.forEach { s ->
            val isNewScript = s.name.isNotBlank() && s.name.lowercase() !in existingNames
            if (isNewScript) {
                userScriptDao.upsert(
                    UserScriptEntity(
                        name = s.name,
                        matchPattern = s.matchPattern.ifBlank { "*://*/*" },
                        code = s.code,
                        sourceUrl = s.sourceUrl,
                        // Restored scripts stay disabled: the backup author must not
                        // gain code execution in every page until the user enables them.
                        enabled = false,
                    ),
                )
                addedScripts++
            }
        }
        return addedScripts
    }

    /** Imports the ad subscriptions of a full backup; returns how many were added. */
    private suspend fun importBackupSubscriptions(payload: FullBackupPayload, importAdFilters: Boolean): Int {
        if (!importAdFilters || payload.adSubscriptions.isEmpty()) {
            return 0
        }
        val existingUrls = adFilterSubscriptionDao.getAllSnapshot().map { it.url }.toSet()
        return importNewBackupSubscriptions(payload.adSubscriptions, existingUrls)
    }

    /** Inserts the backup subscriptions whose URLs are not already stored; returns how many were added. */
    private suspend fun importNewBackupSubscriptions(
        subscriptions: List<ExportedAdSubscription>,
        existingUrls: Set<String>,
    ): Int {
        var addedSubs = 0
        subscriptions.forEach { sub ->
            val isNewSubscription =
                sub.url.isNotBlank() && sub.url.startsWith("https://") && sub.url !in existingUrls
            if (isNewSubscription) {
                adFilterSubscriptionDao.upsert(
                    AdFilterSubscriptionEntity(
                        name = sub.name.ifBlank { sub.url },
                        url = sub.url,
                        // Restored subscriptions stay disabled and only https sources
                        // are accepted, so a backup cannot point the blocker at an
                        // attacker-controlled rule set without the user enabling it.
                        enabled = false,
                    ),
                )
                addedSubs++
            }
        }
        return addedSubs
    }

    /** Imports the history entries of a full backup; returns how many were added. */
    private suspend fun importBackupHistory(payload: FullBackupPayload, importHistory: Boolean): Int {
        if (!importHistory || payload.history.isEmpty()) {
            return 0
        }
        val existing = historyDao.getAllSnapshot().map { it.url to it.visitedAt }.toSet()
        var added = 0
        payload.history.forEach { h ->
            val isNew = h.url.isNotBlank() && (h.url to h.visitedAt) !in existing
            if (isNew) {
                historyDao.insert(
                    HistoryEntity(
                        title = h.title,
                        url = h.url,
                        domain = h.domain.ifBlank { UrlHelper.extractDomain(h.url) },
                        visitedAt = resolvedCreatedAt(h.visitedAt),
                    ),
                )
                added++
            }
        }
        return added
    }

    /** Imports the tabs of a full backup; returns how many were added. Tabs with an existing id are skipped. */
    private suspend fun importBackupTabs(payload: FullBackupPayload, importTabs: Boolean): Int {
        if (!importTabs || payload.tabs.isEmpty()) {
            return 0
        }
        val existingIds = tabDao.getAllSnapshot().map { it.id }.toSet()
        val newTabs =
            payload.tabs
                .filter { t ->
                    t.url.isNotBlank() && t.id !in existingIds
                }.map { t ->
                    TabEntity(
                        id = t.id,
                        title = t.title,
                        url = t.url,
                        domain = t.domain.ifBlank { UrlHelper.extractDomain(t.url) },
                        isHomepage = t.isHomepage,
                        isActive = t.isActive,
                        isIncognito = false,
                        isDesktopSite = t.isDesktopSite,
                        position = t.position,
                    )
                }
        if (newTabs.isNotEmpty()) {
            tabDao.upsertAll(newTabs)
        }
        return newTabs.size
    }

    /** Imports the download records of a full backup; returns how many were added. */
    private suspend fun importBackupDownloads(payload: FullBackupPayload, importDownloads: Boolean): Int {
        if (!importDownloads || payload.downloads.isEmpty()) {
            return 0
        }
        val existing = downloadDao.getAllSnapshot().map { it.url to it.createdAt }.toSet()
        var added = 0
        payload.downloads.forEach { d ->
            val isNew = d.url.isNotBlank() && (d.url to d.createdAt) !in existing
            if (isNew) {
                downloadDao.insert(
                    DownloadEntity(
                        fileName = d.fileName,
                        url = d.url,
                        mimeType = d.mimeType,
                        sizeBytes = d.sizeBytes,
                        status = d.status,
                        createdAt = resolvedCreatedAt(d.createdAt),
                    ),
                )
                added++
            }
        }
        return added
    }

    /**
     * Imports the saved passwords of a full backup; returns how many were added.
     * The encrypted password is stored exactly as backed up (`enc_v1:`) and never decrypted.
     */
    private suspend fun importBackupSavedPasswords(payload: FullBackupPayload, importSavedPasswords: Boolean): Int {
        if (!importSavedPasswords || payload.savedPasswords.isEmpty()) {
            return 0
        }
        val existing = savedPasswordDao.getAllSnapshot().map { it.domain to it.username }.toSet()
        var added = 0
        payload.savedPasswords.forEach { p ->
            val isNew = p.encryptedPassword.isNotBlank() && (p.domain to p.username) !in existing
            if (isNew) {
                savedPasswordDao.upsert(
                    SavedPasswordEntity(
                        title = p.title,
                        domain = p.domain,
                        url = p.url,
                        username = p.username,
                        encryptedPassword = p.encryptedPassword,
                        createdAt = resolvedCreatedAt(p.createdAt),
                        updatedAt = resolvedCreatedAt(p.updatedAt),
                    ),
                )
                added++
            }
        }
        return added
    }

    /** Imports the saved page records of a full backup; returns how many were added. */
    private suspend fun importBackupSavedPages(payload: FullBackupPayload, importSavedPages: Boolean): Int {
        if (!importSavedPages || payload.savedPages.isEmpty()) {
            return 0
        }
        val existingUrls = savedPageDao.getAllSnapshot().map { it.url }.toSet()
        var added = 0
        payload.savedPages.forEach { p ->
            val isNew = p.url.isNotBlank() && p.url !in existingUrls
            if (isNew) {
                savedPageDao.insert(
                    SavedPageEntity(
                        title = p.title,
                        url = p.url,
                        domain = p.domain.ifBlank { UrlHelper.extractDomain(p.url) },
                        // Only paths inside the app's own saved-pages directory are
                        // kept; a foreign path from a backup must never become a
                        // delete target for the saved-page store.
                        filePath = p.filePath.takeIf { isSavedPagePath(it) }.orEmpty(),
                        sizeBytes = p.sizeBytes,
                        savedAt = resolvedCreatedAt(p.savedAt),
                    ),
                )
                added++
            }
        }
        return added
    }

    /** Imports the search history entries of a full backup; returns how many were added. */
    private suspend fun importBackupSearchHistory(payload: FullBackupPayload, importSearchHistory: Boolean): Int {
        if (!importSearchHistory || payload.searchHistory.isEmpty()) {
            return 0
        }
        val existing = searchHistoryDao.getAllSnapshot().map { it.query to it.searchedAt }.toSet()
        var added = 0
        payload.searchHistory.forEach { s ->
            val isNew = s.query.isNotBlank() && (s.query to s.searchedAt) !in existing
            if (isNew) {
                searchHistoryDao.insert(
                    SearchHistoryEntity(
                        query = s.query,
                        searchedAt = resolvedCreatedAt(s.searchedAt),
                    ),
                )
                added++
            }
        }
        return added
    }

    /** Returns whether a stored path is a direct child of the saved-pages directory. */
    private fun isSavedPagePath(path: String): Boolean =
        runCatching {
            val file = java.io.File(path).canonicalFile
            file.parentFile?.canonicalFile == savedPagesDir.canonicalFile
        }.getOrDefault(false)
}
