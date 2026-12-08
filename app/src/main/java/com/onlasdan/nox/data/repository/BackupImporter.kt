package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.AdFilterSubscriptionDao
import com.onlasdan.nox.data.local.AdFilterSubscriptionEntity
import com.onlasdan.nox.data.local.BookmarkDao
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.UserScriptDao
import com.onlasdan.nox.data.local.UserScriptEntity
import com.onlasdan.nox.data.local.encodeBookmarkTags
import kotlinx.serialization.json.Json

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
    ): String
}

/** Implements [BackupImportOperations] over the bookmark, script and subscription DAOs. */
internal class BackupImporter(
    private val bookmarkDao: BookmarkDao,
    private val userScriptDao: UserScriptDao,
    private val adFilterSubscriptionDao: AdFilterSubscriptionDao,
    private val json: Json,
    private val settingsImporter: BackupSettingsImporter,
) : BackupImportOperations {
    override suspend fun importFullBackupJson(
        raw: String,
        importFavorites: Boolean,
        importBookmarks: Boolean,
        importSettings: Boolean,
        importScripts: Boolean,
        importAdFilters: Boolean,
    ): String {
        val payload = json.decodeFromString<FullBackupPayload>(raw)
        val addedBookmarks = importBackupBookmarks(payload, importFavorites, importBookmarks)
        val addedScripts = importBackupScripts(payload, importScripts)
        val addedSubs = importBackupSubscriptions(payload, importAdFilters)
        settingsImporter.importBackupSettings(payload, importSettings, importAdFilters)
        return "$addedBookmarks bookmark, $addedScripts script, $addedSubs filter dipulihkan."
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
                        enabled = s.enabled,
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
            val isNewSubscription = sub.url.isNotBlank() && sub.url !in existingUrls
            if (isNewSubscription) {
                adFilterSubscriptionDao.upsert(
                    AdFilterSubscriptionEntity(
                        name = sub.name.ifBlank { sub.url },
                        url = sub.url,
                        enabled = sub.enabled,
                    ),
                )
                addedSubs++
            }
        }
        return addedSubs
    }
}
