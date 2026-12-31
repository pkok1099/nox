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
import com.onlasdan.nox.data.local.tagList
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.data.model.NoxSettings
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json

/** The full-backup export operations of [NoxRepository]. */
public interface BackupExportOperations {
    /**
     * Performs the export full backup json operation.
     */
    public suspend fun exportFullBackupJson(
        includeFavorites: Boolean = true,
        includeBookmarks: Boolean = true,
        includeSettings: Boolean = true,
        includeScripts: Boolean = true,
        includeAdFilters: Boolean = true,
        includeHistory: Boolean = true,
        includeTabs: Boolean = true,
        includeDownloads: Boolean = true,
        includeSavedPasswords: Boolean = true,
        includeSavedPages: Boolean = true,
        includeSearchHistory: Boolean = true,
    ): String
}

/** Implements [BackupExportOperations] over the bookmark, script and subscription DAOs. */
internal class BackupExporter(
    private val bookmarkDao: BookmarkDao,
    private val userScriptDao: UserScriptDao,
    private val adFilterSubscriptionDao: AdFilterSubscriptionDao,
    private val settingsRepository: SettingsRepository,
    private val json: Json,
    private val historyDao: HistoryDao,
    private val tabDao: TabDao,
    private val downloadDao: DownloadDao,
    private val savedPasswordDao: SavedPasswordDao,
    private val savedPageDao: SavedPageDao,
    private val searchHistoryDao: SearchHistoryDao,
) : BackupExportOperations {
    override suspend fun exportFullBackupJson(
        includeFavorites: Boolean,
        includeBookmarks: Boolean,
        includeSettings: Boolean,
        includeScripts: Boolean,
        includeAdFilters: Boolean,
        includeHistory: Boolean,
        includeTabs: Boolean,
        includeDownloads: Boolean,
        includeSavedPasswords: Boolean,
        includeSavedPages: Boolean,
        includeSearchHistory: Boolean,
    ): String {
        val cfg = settingsRepository.settings.first()
        val allBookmarks = exportedBackupBookmarks(includeFavorites, includeBookmarks)
        val safeSettings = strippedExportSettings(cfg, includeSettings)
        val payload =
            FullBackupPayload(
                bookmarks = allBookmarks,
                settings = safeSettings,
                scripts = exportedBackupScripts(includeScripts),
                customAdFilters = exportedCustomAdFilters(cfg, includeAdFilters),
                customCosmeticAdSelectors = exportedCustomCosmeticSelectors(cfg, includeAdFilters),
                adSubscriptions = exportedBackupSubscriptions(includeAdFilters),
                history = exportedBackupHistory(includeHistory),
                tabs = exportedBackupTabs(includeTabs),
                downloads = exportedBackupDownloads(includeDownloads),
                savedPasswords = exportedBackupSavedPasswords(includeSavedPasswords),
                savedPages = exportedBackupSavedPages(includeSavedPages),
                searchHistory = exportedBackupSearchHistory(includeSearchHistory),
            )
        return json.encodeToString(FullBackupPayload.serializer(), payload)
    }

    /** Returns the exported custom ad filters, or an empty list when excluded. */
    private fun exportedCustomAdFilters(cfg: NoxSettings, includeAdFilters: Boolean): List<String> =
        if (includeAdFilters) {
            cfg.customAdFilters
        } else {
            emptyList()
        }

    /** Returns the exported cosmetic ad selectors, or an empty map when excluded. */
    private fun exportedCustomCosmeticSelectors(
        cfg: NoxSettings,
        includeAdFilters: Boolean,
    ): Map<String, List<String>> =
        if (includeAdFilters) {
            cfg.customCosmeticAdSelectors
        } else {
            emptyMap()
        }

    /** Returns the bookmarks selected for a full backup export. */
    private suspend fun exportedBackupBookmarks(
        includeFavorites: Boolean,
        includeBookmarks: Boolean,
    ): List<ExportedBookmark> =
        bookmarkDao
            .getAllSnapshot()
            .filter {
                (it.isFavorite && includeFavorites) || (!it.isFavorite && includeBookmarks)
            }.map {
                ExportedBookmark(it.title, it.url, it.domain, it.isFavorite, it.tagList(), it.createdAt)
            }

    /** Returns the user scripts selected for a full backup export. */
    private suspend fun exportedBackupScripts(includeScripts: Boolean): List<ExportedUserScript> =
        if (includeScripts) {
            userScriptDao.getAllSnapshot().map {
                ExportedUserScript(it.name, it.matchPattern, it.code, it.sourceUrl, it.enabled)
            }
        } else {
            emptyList()
        }

    /** Returns the ad subscriptions selected for a full backup export. */
    private suspend fun exportedBackupSubscriptions(includeAdFilters: Boolean): List<ExportedAdSubscription> =
        if (includeAdFilters) {
            adFilterSubscriptionDao.getAllSnapshot().map {
                ExportedAdSubscription(it.name, it.url, it.enabled)
            }
        } else {
            emptyList()
        }

    /** Returns the history entries selected for a full backup export. */
    private suspend fun exportedBackupHistory(includeHistory: Boolean): List<ExportedHistoryEntry> =
        if (includeHistory) {
            historyDao.getAllSnapshot().map {
                ExportedHistoryEntry(it.title, it.url, it.domain, it.visitedAt)
            }
        } else {
            emptyList()
        }

    /** Returns the tabs selected for a full backup export. Incognito tabs are never persisted. */
    private suspend fun exportedBackupTabs(includeTabs: Boolean): List<ExportedTab> =
        if (includeTabs) {
            tabDao.getAllSnapshot().filter { !it.isIncognito }.map {
                ExportedTab(
                    it.id,
                    it.title,
                    it.url,
                    it.domain,
                    it.isHomepage,
                    it.isActive,
                    it.isDesktopSite,
                    it.position,
                )
            }
        } else {
            emptyList()
        }

    /** Returns the download records selected for a full backup export. */
    private suspend fun exportedBackupDownloads(includeDownloads: Boolean): List<ExportedDownload> =
        if (includeDownloads) {
            downloadDao.getAllSnapshot().map {
                ExportedDownload(it.fileName, it.url, it.mimeType, it.sizeBytes, it.status, it.createdAt)
            }
        } else {
            emptyList()
        }

    /**
     * Returns the saved passwords selected for a full backup export.
     * The encrypted password is copied as stored (`enc_v1:`) and never decrypted.
     */
    private suspend fun exportedBackupSavedPasswords(includeSavedPasswords: Boolean): List<ExportedSavedPassword> =
        if (includeSavedPasswords) {
            savedPasswordDao.getAllSnapshot().map {
                ExportedSavedPassword(
                    it.title,
                    it.domain,
                    it.url,
                    it.username,
                    it.encryptedPassword,
                    it.createdAt,
                    it.updatedAt,
                )
            }
        } else {
            emptyList()
        }

    /** Returns the saved page records selected for a full backup export. */
    private suspend fun exportedBackupSavedPages(includeSavedPages: Boolean): List<ExportedSavedPage> =
        if (includeSavedPages) {
            savedPageDao.getAllSnapshot().map {
                ExportedSavedPage(it.title, it.url, it.domain, it.filePath, it.sizeBytes, it.savedAt)
            }
        } else {
            emptyList()
        }

    /** Returns the search history entries selected for a full backup export. */
    private suspend fun exportedBackupSearchHistory(includeSearchHistory: Boolean): List<ExportedSearchHistory> =
        if (includeSearchHistory) {
            searchHistoryDao.getAllSnapshot().map {
                ExportedSearchHistory(it.query, it.searchedAt)
            }
        } else {
            emptyList()
        }

    /**
     * Returns export settings with secrets and intranet-only data stripped, or null when
     * settings are excluded. The encrypted WebDAV password never leaves the device, and
     * HTTPS-only plus its allowlist are reset to their defaults so an unencrypted backup
     * does not disclose intranet hostnames or ports. Restore still keeps the current
     * values through [BackupSettingsImporter.sanitizeIncomingSettings], so old backups
     * with those fields remain readable without being able to change the protection.
     * The destructive clear-on-exit and clear-data selection settings are neutralized to
     * safe defaults so an export never carries choices that an older client could apply.
     */
    private fun strippedExportSettings(cfg: NoxSettings, includeSettings: Boolean): NoxSettings? =
        if (includeSettings) {
            redactedExportSettings(cfg)
        } else {
            null
        }
}

/**
 * Returns [cfg] safe to write into a full backup: no encrypted WebDAV password,
 * no HTTPS-only opt-in or allowlist entries that disclose intranet hosts, and no
 * destructive clear-on-exit or clear-data selection choices.
 */
internal fun redactedExportSettings(cfg: NoxSettings): NoxSettings =
    cfg.copy(
        clearDataOnExitEnabled = false,
        clearDataSelection =
            ClearDataSelection(
                cache = false,
                formData = false,
                history = false,
                closedTabs = false,
                webStorage = false,
                cookies = false,
                appCache = false,
            ),
        privacy =
            cfg.privacy.copy(
                httpsOnly = false,
                httpAllowlist = emptyList(),
            ),
        webDavSync = cfg.webDavSync.copy(encryptedPassword = ""),
    )
