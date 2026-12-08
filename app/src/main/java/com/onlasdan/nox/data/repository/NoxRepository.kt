package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.AdFilterSubscriptionDao
import com.onlasdan.nox.data.local.AdFilterSubscriptionEntity
import com.onlasdan.nox.data.local.BookmarkDao
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.DownloadDao
import com.onlasdan.nox.data.local.DownloadEntity
import com.onlasdan.nox.data.local.HistoryDao
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.local.PasswordCrypto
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
import com.onlasdan.nox.data.model.NoxSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
public data class ExportedBookmark(
    val title: String,
    val url: String,
    val domain: String,
    val isFavorite: Boolean = false,
    val tags: List<String> = emptyList(),
    val createdAt: Long = 0L,
)

public data class BookmarkImportResult(
    val added: Int = 0,
    val updatedTags: Int = 0,
    val skippedDuplicates: Int = 0,
    val invalidFormat: Boolean = false,
)

@Serializable
public data class BookmarkBackupPayload(
    val app: String = "Nox",
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val count: Int = 0,
    val bookmarks: List<ExportedBookmark> = emptyList(),
)

@Serializable
public data class ExportedUserScript(
    val name: String,
    val matchPattern: String = "*://*/*",
    val code: String,
    val sourceUrl: String = "",
    val enabled: Boolean = true,
)

@Serializable
public data class ExportedAdSubscription(
    val name: String,
    val url: String,
    val enabled: Boolean = true,
)

@Serializable
public data class FullBackupPayload(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val bookmarks: List<ExportedBookmark> = emptyList(),
    val settings: NoxSettings? = null,
    val scripts: List<ExportedUserScript> = emptyList(),
    val customAdFilters: List<String> = emptyList(),
    val customCosmeticAdSelectors: Map<String, List<String>> = emptyMap(),
    val adSubscriptions: List<ExportedAdSubscription> = emptyList(),
)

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
) {
    private val json =
        Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    public val settings: StateFlow<NoxSettings> = settingsRepository.settings
    public val dynamicColorEnabled: StateFlow<Boolean> = settingsRepository.dynamicColorEnabled
    public val appPreferences: StateFlow<AppPreferences> = settingsRepository.appPreferences
    public val bookmarks: Flow<List<BookmarkEntity>> = bookmarkDao.observeAll()
    public val favorites: Flow<List<BookmarkEntity>> = bookmarkDao.observeFavorites()
    public val history: Flow<List<HistoryEntity>> = historyDao.observeRecent()
    public val downloads: Flow<List<DownloadEntity>> = downloadDao.observeAll()
    public val tabs: Flow<List<TabEntity>> = tabDao.observeAll()
    public val searchHistory: Flow<List<SearchHistoryEntity>> = searchHistoryDao.observeRecent()
    public val savedPasswords: Flow<List<SavedPasswordEntity>> = savedPasswordDao.observeAll()
    public val userScripts: Flow<List<UserScriptEntity>> = userScriptDao.observeAll()
    public val savedPages: Flow<List<SavedPageEntity>> = savedPageDao.observeAll()
    public val adFilterSubscriptions: Flow<List<AdFilterSubscriptionEntity>> = adFilterSubscriptionDao.observeAll()

    public suspend fun getSettingsSnapshot(): NoxSettings = settingsRepository.getSettingsSnapshot()

    public suspend fun getAppPreferencesSnapshot(): AppPreferences = settingsRepository.getAppPreferencesSnapshot()

    public suspend fun updateSettings(transform: (NoxSettings) -> NoxSettings) {
        settingsRepository.updateSettings(transform)
    }

    public suspend fun resetSettings() {
        settingsRepository.resetSettings()
    }

    public suspend fun setDynamicColorEnabled(enabled: Boolean): Unit = settingsRepository.setDynamicColorEnabled(enabled)

    public suspend fun toggleDynamicColor(): Boolean = settingsRepository.toggleDynamicColor()

    public suspend fun setReadAloudSpeechRate(rate: Float): Unit = settingsRepository.setReadAloudSpeechRate(rate)

    public suspend fun setGameModeEnabled(enabled: Boolean): Unit = settingsRepository.setGameModeEnabled(enabled)

    public suspend fun setLastActiveTabId(tabId: Long?): Unit = settingsRepository.setLastActiveTabId(tabId)

    public suspend fun incrementAdsBlocked(delta: Long = 1L): Unit = settingsRepository.incrementAdsBlocked(delta)

    public suspend fun setLastFilterUpdateAt(timestampMs: Long): Unit = settingsRepository.setLastFilterUpdateAt(timestampMs)

    public suspend fun setLastScriptUpdateAt(timestampMs: Long): Unit = settingsRepository.setLastScriptUpdateAt(timestampMs)

    public suspend fun getSavedTabsSnapshot(): List<TabEntity> = tabDao.getAllSnapshot()

    public suspend fun saveTabs(tabs: List<TabEntity>) {
        tabDao.replaceAll(tabs)
    }

    public suspend fun addBookmark(
        title: String,
        url: String,
        domain: String,
        isFavorite: Boolean = false,
    ): Boolean {
        val existing = bookmarkDao.findByUrl(url)
        if (existing != null) {
            if (isFavorite && !existing.isFavorite) {
                bookmarkDao.insert(existing.copy(isFavorite = true))
            }
            return false
        }
        bookmarkDao.insert(
            BookmarkEntity(
                title = title.ifBlank { domain },
                url = url,
                domain = domain,
                isFavorite = isFavorite,
            ),
        )
        return true
    }

    public suspend fun deleteBookmark(id: Long) {
        bookmarkDao.deleteById(id)
    }

    /**
     * Toggles bookmark persistence for [url] in Room. Returns true if saved, false if removed.
     */
    public suspend fun toggleBookmark(
        title: String,
        url: String,
        domain: String,
    ): Boolean {
        val cleanUrl = url.trim()
        if (cleanUrl.isEmpty()) return false
        val existing = bookmarkDao.findByUrl(cleanUrl)
        return if (existing != null) {
            bookmarkDao.deleteById(existing.id)
            false
        } else {
            bookmarkDao.insert(
                BookmarkEntity(
                    title = title.trim().ifBlank { domain.ifBlank { cleanUrl } },
                    url = cleanUrl,
                    domain = domain.ifBlank { UrlHelper.extractDomain(cleanUrl) },
                    isFavorite = false,
                ),
            )
            true
        }
    }

    public suspend fun setBookmarkFavorite(id: Long, isFavorite: Boolean) {
        bookmarkDao.setFavorite(id, isFavorite)
    }

    /**
     * Toggles favorite state for [url] in Room, inserting a new favorite bookmark if absent.
     * Returns true if now favorited, false if removed from favorites.
     */
    public suspend fun toggleFavoriteByUrl(
        title: String,
        url: String,
        domain: String,
    ): Boolean {
        val cleanUrl = url.trim()
        if (cleanUrl.isEmpty()) return false
        val existing = bookmarkDao.findByUrl(cleanUrl)
        return if (existing != null) {
            val nextFav = !existing.isFavorite
            bookmarkDao.setFavorite(existing.id, nextFav)
            nextFav
        } else {
            val resolvedDomain = domain.ifBlank { UrlHelper.extractDomain(cleanUrl) }
            bookmarkDao.insert(
                BookmarkEntity(
                    title = title.trim().ifBlank { resolvedDomain },
                    url = cleanUrl,
                    domain = resolvedDomain,
                    isFavorite = true,
                ),
            )
            true
        }
    }

    /**
     * Saves or updates a user-entered URL into the local Room bookmarks database.
     * Returns true if newly inserted, false if an existing URL was updated.
     */
    public suspend fun saveManualBookmark(
        title: String,
        rawUrl: String,
        isFavorite: Boolean,
    ): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false
        val normalizedUrl =
            if (
                trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            ) {
                trimmed
            } else {
                "https://$trimmed"
            }
        val domain = UrlHelper.extractDomain(normalizedUrl)
        val resolvedTitle = title.trim().ifBlank { domain }
        val existing = bookmarkDao.findByUrl(normalizedUrl)
        return if (existing != null) {
            bookmarkDao.updateTitleAndFavorite(
                id = existing.id,
                title = resolvedTitle,
                isFavorite = isFavorite,
            )
            false
        } else {
            bookmarkDao.insert(
                BookmarkEntity(
                    title = resolvedTitle,
                    url = normalizedUrl,
                    domain = domain,
                    isFavorite = isFavorite,
                ),
            )
            true
        }
    }

    public fun observeBookmarksByTag(tag: String): Flow<List<BookmarkEntity>> = bookmarkDao.observeByTag(tag.trim())

    public suspend fun updateBookmarkTags(id: Long, tags: List<String>) {
        bookmarkDao.updateTags(
            id,
            com.onlasdan.nox.data.local
                .encodeBookmarkTags(tags),
        )
    }

    public suspend fun exportBookmarksSnapshotJson(): Pair<String, Int> {
        val snapshot = bookmarkDao.getAllSnapshot()
        return exportBookmarksJson(snapshot) to snapshot.size
    }

    public suspend fun exportBookmarksJson(list: List<BookmarkEntity>): String {
        val items =
            list.map {
                ExportedBookmark(
                    title = it.title,
                    url = it.url,
                    domain = it.domain,
                    isFavorite = it.isFavorite,
                    tags = it.tagList(),
                    createdAt = it.createdAt,
                )
            }
        val payload =
            BookmarkBackupPayload(
                exportedAt = System.currentTimeMillis(),
                count = items.size,
                bookmarks = items,
            )
        return json.encodeToString(payload)
    }

    public suspend fun importBookmarksJson(raw: String): BookmarkImportResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return BookmarkImportResult(invalidFormat = true)
        val parsed: List<ExportedBookmark> =
            when {
                trimmed.startsWith("[") -> {
                    runCatching {
                        json.decodeFromString<List<ExportedBookmark>>(trimmed)
                    }.getOrNull() ?: return BookmarkImportResult(invalidFormat = true)
                }

                trimmed.startsWith("{") -> {
                    runCatching {
                        json.decodeFromString<BookmarkBackupPayload>(trimmed).bookmarks
                    }.getOrElse {
                        runCatching { json.decodeFromString<FullBackupPayload>(trimmed).bookmarks }
                            .getOrNull() ?: return BookmarkImportResult(invalidFormat = true)
                    }
                }

                else -> {
                    return BookmarkImportResult(invalidFormat = true)
                }
            }
        var added = 0
        var updatedTags = 0
        var skipped = 0
        parsed.forEach { item ->
            val cleanUrl = item.url.trim()
            if (cleanUrl.isBlank()) return@forEach
            val existing = bookmarkDao.findByUrl(cleanUrl)
            if (existing == null) {
                bookmarkDao.insert(
                    BookmarkEntity(
                        title = item.title.trim().ifBlank { item.domain.ifBlank { cleanUrl } },
                        url = cleanUrl,
                        domain = item.domain.ifBlank { UrlHelper.extractDomain(cleanUrl) },
                        isFavorite = item.isFavorite,
                        tags =
                            com.onlasdan.nox.data.local
                                .encodeBookmarkTags(item.tags),
                        createdAt = if (item.createdAt > 0L) item.createdAt else System.currentTimeMillis(),
                    ),
                )
                added++
            } else {
                val merged =
                    com.onlasdan.nox.data.local
                        .normalizeBookmarkTags(existing.tagList() + item.tags)
                val encodedMerged = merged.joinToString(",")
                if (encodedMerged != existing.tags) {
                    bookmarkDao.updateTags(existing.id, encodedMerged)
                    updatedTags++
                } else {
                    skipped++
                }
            }
        }
        return BookmarkImportResult(
            added = added,
            updatedTags = updatedTags,
            skippedDuplicates = skipped,
            invalidFormat = false,
        )
    }

    // Full data export / import (bookmarks, settings, scripts, ad filters)
    public suspend fun exportFullBackupJson(
        includeFavorites: Boolean = true,
        includeBookmarks: Boolean = true,
        includeSettings: Boolean = true,
        includeScripts: Boolean = true,
        includeAdFilters: Boolean = true,
    ): String {
        val cfg = settings.first()
        val allBookmarks =
            bookmarkDao
                .getAllSnapshot()
                .filter {
                    (it.isFavorite && includeFavorites) || (!it.isFavorite && includeBookmarks)
                }.map {
                    ExportedBookmark(it.title, it.url, it.domain, it.isFavorite, it.tagList(), it.createdAt)
                }
        val scripts =
            if (includeScripts) {
                userScriptDao.getAllSnapshot().map {
                    ExportedUserScript(it.name, it.matchPattern, it.code, it.sourceUrl, it.enabled)
                }
            } else {
                emptyList()
            }
        val subs =
            if (includeAdFilters) {
                adFilterSubscriptionDao.getAllSnapshot().map {
                    ExportedAdSubscription(it.name, it.url, it.enabled)
                }
            } else {
                emptyList()
            }

        // Strip encrypted WebDAV password from exported backup for safety
        val safeSettings =
            if (includeSettings) {
                cfg.copy(webDavSync = cfg.webDavSync.copy(encryptedPassword = ""))
            } else {
                null
            }

        val payload =
            FullBackupPayload(
                bookmarks = allBookmarks,
                settings = safeSettings,
                scripts = scripts,
                customAdFilters = if (includeAdFilters) cfg.customAdFilters else emptyList(),
                customCosmeticAdSelectors = if (includeAdFilters) cfg.customCosmeticAdSelectors else emptyMap(),
                adSubscriptions = subs,
            )
        return json.encodeToString(payload)
    }

    public suspend fun importFullBackupJson(
        raw: String,
        importFavorites: Boolean = true,
        importBookmarks: Boolean = true,
        importSettings: Boolean = true,
        importScripts: Boolean = true,
        importAdFilters: Boolean = true,
    ): String {
        val payload = json.decodeFromString<FullBackupPayload>(raw)
        var addedBookmarks = 0
        payload.bookmarks.forEach { b ->
            val allowed = (b.isFavorite && importFavorites) || (!b.isFavorite && importBookmarks)
            if (allowed && b.url.isNotBlank() && bookmarkDao.findByUrl(b.url) == null) {
                bookmarkDao.insert(
                    BookmarkEntity(
                        title = b.title.ifBlank { b.domain },
                        url = b.url,
                        domain = b.domain.ifBlank { UrlHelper.extractDomain(b.url) },
                        isFavorite = b.isFavorite,
                        tags =
                            com.onlasdan.nox.data.local
                                .encodeBookmarkTags(b.tags),
                        createdAt = if (b.createdAt > 0L) b.createdAt else System.currentTimeMillis(),
                    ),
                )
                addedBookmarks++
            }
        }
        var addedScripts = 0
        if (importScripts && payload.scripts.isNotEmpty()) {
            val existingNames = userScriptDao.getAllSnapshot().map { it.name.lowercase() }.toSet()
            payload.scripts.forEach { s ->
                if (s.name.isNotBlank() && s.name.lowercase() !in existingNames) {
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
        }
        var addedSubs = 0
        if (importAdFilters && payload.adSubscriptions.isNotEmpty()) {
            val existingUrls = adFilterSubscriptionDao.getAllSnapshot().map { it.url }.toSet()
            payload.adSubscriptions.forEach { sub ->
                if (sub.url.isNotBlank() && sub.url !in existingUrls) {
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
        }
        if (importSettings && payload.settings != null) {
            val incoming = payload.settings
            settingsRepository.updateSettings { current ->
                incoming.copy(
                    webDavSync = current.webDavSync,
                    customAdFilters =
                        if (importAdFilters) {
                            (current.customAdFilters + incoming.customAdFilters + payload.customAdFilters).distinct()
                        } else {
                            current.customAdFilters
                        },
                    customCosmeticAdSelectors =
                        if (importAdFilters) {
                            mergeCosmeticMaps(current.customCosmeticAdSelectors, payload.customCosmeticAdSelectors)
                        } else {
                            current.customCosmeticAdSelectors
                        },
                )
            }
        } else if (importAdFilters &&
            (payload.customAdFilters.isNotEmpty() || payload.customCosmeticAdSelectors.isNotEmpty())
        ) {
            settingsRepository.updateSettings { current ->
                current.copy(
                    customAdFilters = (current.customAdFilters + payload.customAdFilters).distinct(),
                    customCosmeticAdSelectors =
                        mergeCosmeticMaps(
                            current.customCosmeticAdSelectors,
                            payload.customCosmeticAdSelectors,
                        ),
                )
            }
        }
        return "$addedBookmarks bookmark, $addedScripts script, $addedSubs filter dipulihkan."
    }

    private fun mergeCosmeticMaps(
        base: Map<String, List<String>>,
        extra: Map<String, List<String>>,
    ): Map<String, List<String>> {
        val out = base.toMutableMap()
        extra.forEach { (domain, selectors) ->
            out[domain] = (out[domain].orEmpty() + selectors).distinct()
        }
        return out
    }

    // History
    public suspend fun recordHistory(
        title: String,
        url: String,
        domain: String,
    ) {
        if (url.isBlank() || url.startsWith("about:") || url.startsWith("file:")) return
        val resolvedTitle = title.trim().ifBlank { domain }
        val now = System.currentTimeMillis()
        val updated =
            historyDao.updateLatestByUrl(
                url = url,
                title = resolvedTitle,
                visitedAt = now,
            )
        if (updated == 0) {
            historyDao.insert(
                HistoryEntity(
                    title = resolvedTitle,
                    url = url,
                    domain = domain,
                    visitedAt = now,
                ),
            )
        }
    }

    public fun searchHistory(query: String): Flow<List<HistoryEntity>> = historyDao.search(query.trim())

    public suspend fun deleteHistoryItem(id: Long) {
        historyDao.deleteById(id)
    }

    public suspend fun clearHistory() {
        historyDao.clearAll()
        searchHistoryDao.clearAll()
    }

    public suspend fun recordSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            searchHistoryDao.deleteByQueryIgnoreCase(trimmed)
            searchHistoryDao.insert(SearchHistoryEntity(query = trimmed))
        }
    }

    public suspend fun deleteSearchHistoryItem(id: Long) {
        searchHistoryDao.deleteById(id)
    }

    public suspend fun clearSearchHistory() {
        searchHistoryDao.clearAll()
    }

    // Downloads
    public suspend fun recordDownload(
        fileName: String,
        url: String,
        mimeType: String,
        systemDownloadId: Long,
    ): Long =
        downloadDao.insert(
            DownloadEntity(
                fileName = fileName,
                url = url,
                mimeType = mimeType,
                status = "Mengunduh",
                systemDownloadId = systemDownloadId,
            ),
        )

    public suspend fun updateDownloadStatus(
        id: Long,
        status: String,
        sizeBytes: Long,
    ) {
        downloadDao.updateStatus(id, status, sizeBytes)
    }

    public suspend fun deleteDownload(id: Long) {
        downloadDao.deleteById(id)
    }

    // Password Manager
    public suspend fun savePassword(
        id: Long = 0,
        title: String,
        url: String,
        username: String,
        plainPassword: String,
    ): Result<Unit> {
        val encrypted = PasswordCrypto.encrypt(plainPassword).getOrElse { return Result.failure(it) }
        val normalizedUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        val domain = UrlHelper.extractDomain(normalizedUrl).lowercase()
        val existing = if (id > 0) null else savedPasswordDao.findByDomainAndUsername(domain, username)
        val now = System.currentTimeMillis()
        savedPasswordDao.upsert(
            SavedPasswordEntity(
                id = existing?.id ?: id,
                title = title.ifBlank { domain },
                domain = domain,
                url = normalizedUrl,
                username = username.trim(),
                encryptedPassword = encrypted,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
            ),
        )
        return Result.success(Unit)
    }

    public suspend fun deletePassword(id: Long) {
        savedPasswordDao.deleteById(id)
    }

    public suspend fun exportPasswordsCsv(): String {
        val list = savedPasswordDao.getAllSnapshot()
        val sb = StringBuilder()
        sb.appendLine("name,url,username,password")
        list.forEach { item ->
            val plain = PasswordCrypto.decrypt(item.encryptedPassword)
            sb.append(csvEscape(item.title)).append(',')
            sb.append(csvEscape(item.url)).append(',')
            sb.append(csvEscape(item.username)).append(',')
            sb.appendLine(csvEscape(plain))
        }
        return sb.toString()
    }

    public suspend fun importPasswordsCsv(rawCsv: String): Int {
        val lines = rawCsv.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return 0
        var startIdx = 0
        val header = lines.first().lowercase()
        if (header.contains("url") && header.contains("username") && header.contains("password")) {
            startIdx = 1
        }
        var count = 0
        for (i in startIdx until lines.size) {
            val cols = parseCsvLine(lines[i])
            if (cols.size >= 4) {
                val name = cols[0].trim()
                val url = cols[1].trim()
                val user = cols[2].trim()
                val pass = cols[3]
                if (url.isNotBlank() && (user.isNotBlank() || pass.isNotBlank())) {
                    if (savePassword(title = name, url = url, username = user, plainPassword = pass).isSuccess) {
                        count++
                    }
                }
            } else if (cols.size == 3) {
                val url = cols[0].trim()
                val user = cols[1].trim()
                val pass = cols[2]
                if (url.isNotBlank()) {
                    if (savePassword(
                            title = UrlHelper.extractDomain(url),
                            url = url,
                            username = user,
                            plainPassword = pass,
                        ).isSuccess
                    ) {
                        count++
                    }
                }
            }
        }
        return count
    }

    private fun csvEscape(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                inQuotes && ch == '"' -> {
                    if (i + 1 < line.length && line[i + 1] == '"') {
                        cur.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                }

                !inQuotes && ch == '"' -> {
                    inQuotes = true
                }

                !inQuotes && ch == ',' -> {
                    result.add(cur.toString())
                    cur.clear()
                }

                else -> {
                    cur.append(ch)
                }
            }
            i++
        }
        result.add(cur.toString())
        return result
    }

    // Userscripts
    public suspend fun saveUserScript(script: UserScriptEntity): Long = userScriptDao.upsert(script)

    public suspend fun setUserScriptEnabled(id: Long, enabled: Boolean): Unit = userScriptDao.setEnabled(id, enabled)

    public suspend fun deleteUserScript(id: Long): Unit = userScriptDao.deleteById(id)

    public suspend fun getUserScriptsSnapshot(): List<UserScriptEntity> = userScriptDao.getAllSnapshot()

    // Saved Pages
    public suspend fun recordSavedPage(
        title: String,
        url: String,
        domain: String,
        filePath: String,
        sizeBytes: Long,
    ): Long =
        savedPageDao.insert(
            SavedPageEntity(
                title = title.ifBlank { domain },
                url = url,
                domain = domain,
                filePath = filePath,
                sizeBytes = sizeBytes,
            ),
        )

    public suspend fun deleteSavedPage(page: SavedPageEntity) {
        runCatching { File(page.filePath).delete() }
        savedPageDao.deleteById(page.id)
    }

    // Ad Filter Subscriptions
    public suspend fun saveAdSubscription(sub: AdFilterSubscriptionEntity): Long = adFilterSubscriptionDao.upsert(sub)

    public suspend fun setAdSubscriptionEnabled(id: Long, enabled: Boolean): Unit = adFilterSubscriptionDao.setEnabled(id, enabled)

    public suspend fun deleteAdSubscription(id: Long): Unit = adFilterSubscriptionDao.deleteById(id)

    public suspend fun getAdSubscriptionsSnapshot(): List<AdFilterSubscriptionEntity> =
        adFilterSubscriptionDao.getAllSnapshot()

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

public data class LocalSyncResult(
    val bookmarks: Int,
    val passwords: Int,
    val scripts: Int,
    val adSubscriptions: Int,
    val savedPages: Int,
    val prunedMissingFiles: Int,
)
