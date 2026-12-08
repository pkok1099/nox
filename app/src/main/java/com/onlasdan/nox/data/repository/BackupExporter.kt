package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.AdFilterSubscriptionDao
import com.onlasdan.nox.data.local.BookmarkDao
import com.onlasdan.nox.data.local.UserScriptDao
import com.onlasdan.nox.data.local.tagList
import com.onlasdan.nox.data.model.NoxSettings
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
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
    ): String
}

/** Implements [BackupExportOperations] over the bookmark, script and subscription DAOs. */
internal class BackupExporter(
    private val bookmarkDao: BookmarkDao,
    private val userScriptDao: UserScriptDao,
    private val adFilterSubscriptionDao: AdFilterSubscriptionDao,
    private val settingsRepository: SettingsRepository,
    private val json: Json,
) : BackupExportOperations {
    override suspend fun exportFullBackupJson(
        includeFavorites: Boolean,
        includeBookmarks: Boolean,
        includeSettings: Boolean,
        includeScripts: Boolean,
        includeAdFilters: Boolean,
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

    /** Returns export settings with the encrypted WebDAV password stripped, or null. */
    private fun strippedExportSettings(cfg: NoxSettings, includeSettings: Boolean): NoxSettings? =
        if (includeSettings) {
            cfg.copy(webDavSync = cfg.webDavSync.copy(encryptedPassword = ""))
        } else {
            null
        }
}
