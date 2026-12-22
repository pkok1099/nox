package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.repository.AD_BLOCK_CONFIG_SELECTION
import com.onlasdan.nox.data.repository.BackupImportCounts
import com.onlasdan.nox.data.repository.NoxRepository

/** Exports only the ad filter and userscript parts of the full backup payload. */
internal suspend fun NoxRepository.exportAdBlockConfigJson(): String =
    exportFullBackupJson(
        includeFavorites = AD_BLOCK_CONFIG_SELECTION.favorites,
        includeBookmarks = AD_BLOCK_CONFIG_SELECTION.bookmarks,
        includeSettings = AD_BLOCK_CONFIG_SELECTION.settings,
        includeScripts = AD_BLOCK_CONFIG_SELECTION.scripts,
        includeAdFilters = AD_BLOCK_CONFIG_SELECTION.adFilters,
        includeHistory = AD_BLOCK_CONFIG_SELECTION.history,
        includeTabs = AD_BLOCK_CONFIG_SELECTION.tabs,
        includeDownloads = AD_BLOCK_CONFIG_SELECTION.downloads,
        includeSavedPasswords = AD_BLOCK_CONFIG_SELECTION.savedPasswords,
        includeSavedPages = AD_BLOCK_CONFIG_SELECTION.savedPages,
        includeSearchHistory = AD_BLOCK_CONFIG_SELECTION.searchHistory,
    )

/** Imports only the ad filter and userscript parts of [raw] and returns the added counts. */
internal suspend fun NoxRepository.importAdBlockConfigJson(raw: String): BackupImportCounts =
    importFullBackupJson(
        raw = raw,
        importFavorites = AD_BLOCK_CONFIG_SELECTION.favorites,
        importBookmarks = AD_BLOCK_CONFIG_SELECTION.bookmarks,
        importSettings = AD_BLOCK_CONFIG_SELECTION.settings,
        importScripts = AD_BLOCK_CONFIG_SELECTION.scripts,
        importAdFilters = AD_BLOCK_CONFIG_SELECTION.adFilters,
        importHistory = AD_BLOCK_CONFIG_SELECTION.history,
        importTabs = AD_BLOCK_CONFIG_SELECTION.tabs,
        importDownloads = AD_BLOCK_CONFIG_SELECTION.downloads,
        importSavedPasswords = AD_BLOCK_CONFIG_SELECTION.savedPasswords,
        importSavedPages = AD_BLOCK_CONFIG_SELECTION.savedPages,
        importSearchHistory = AD_BLOCK_CONFIG_SELECTION.searchHistory,
    )
