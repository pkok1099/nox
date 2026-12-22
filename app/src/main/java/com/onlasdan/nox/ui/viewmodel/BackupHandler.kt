package com.onlasdan.nox.ui.viewmodel

import android.content.Context
import android.content.res.Resources
import android.net.Uri
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.PasswordCrypto
import com.onlasdan.nox.data.model.WebDavSyncSettings
import com.onlasdan.nox.data.repository.BackupImportCounts
import com.onlasdan.nox.data.repository.FullBackupSelection
import com.onlasdan.nox.data.repository.isAdBlockConfigOnly
import com.onlasdan.nox.data.repository.readTextLimited
import com.onlasdan.nox.i18n.AppLanguage
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import com.onlasdan.nox.ui.error.NoxErrorMapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream

/** Largest imported file accepted, in characters. */
private const val MAX_IMPORTED_TEXT_CHARS = 4 * 1024 * 1024

/**
 * Writes [text] as UTF-8 to the stream returned by [openOutputStream].
 *
 * Returns false when opening fails (including a null stream) or when writing, flushing or
 * closing fails, so callers never report a false success for an empty or missing file.
 */
internal fun writeTextToUri(openOutputStream: () -> OutputStream?, text: String): Boolean {
    val opened = runCatching { openOutputStream() }
    opened.exceptionOrNull()?.let { failure ->
        recordFileIoFailure(code = "file_open_failed", detail = NoxErrorMapper.throwableDetail(failure))
    }
    val stream = opened.getOrNull()
    if (stream == null) {
        if (opened.isSuccess) {
            recordFileIoFailure(code = "file_open_failed", detail = "Output stream is null")
        }
        return false
    }
    val written =
        runCatching {
            stream.use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
                out.flush()
            }
        }
    written.exceptionOrNull()?.let { failure ->
        recordFileIoFailure(code = "file_write_failed", detail = NoxErrorMapper.throwableDetail(failure))
    }
    return written.isSuccess
}

/** Records a file I/O failure detail under [code]. */
private fun recordFileIoFailure(code: String, detail: String) {
    NoxErrorDiagnostics.record(area = NoxErrorArea.FILE_IO, code = code, detail = redactBackupDetail(detail))
}

/** Records a backup failure mapped from [failure]. */
internal fun recordBackupFailure(failure: Throwable, export: Boolean = false) {
    val spec =
        if (export) {
            NoxErrorMapper.mapBackupExportFailure(failure)
        } else {
            NoxErrorMapper.mapBackupFailure(failure)
        }
    NoxErrorDiagnostics.record(area = NoxErrorArea.BACKUP, spec = redactBackupSpec(spec))
}

/**
 * Imports password CSV [raw] read from [source], returning null when the text
 * is blank or the import fails. A null [raw] means the reader already recorded
 * its own failure, so no second diagnostic is recorded here.
 */
internal suspend fun importPasswordCsvText(
    raw: String?,
    source: String,
    importCsv: suspend (String) -> Int,
): Int? {
    if (raw.isNullOrBlank()) {
        if (raw != null) {
            NoxErrorDiagnostics.record(
                area = NoxErrorArea.BACKUP,
                code = "password_csv_unreadable",
                detail = "Password CSV file was empty: $source",
            )
        }
        return null
    }
    return runCatching { importCsv(raw) }.fold(
        onSuccess = { it },
        onFailure = { failure ->
            recordBackupFailure(failure)
            null
        },
    )
}

/**
 * Outcome of importing full backup text: the structured counts of what was
 * added, or one of the two user-facing failure classes.
 */
internal sealed interface FullBackupImportResult {
    /** The backup imported successfully and added [counts]. */
    data class Imported(val counts: BackupImportCounts) : FullBackupImportResult

    /** The backup text could not be read, was empty, or was blank. */
    data object Unreadable : FullBackupImportResult

    /** The backup text could not be parsed or applied. */
    data object Invalid : FullBackupImportResult
}

/**
 * Reads the full backup text through [readRaw], then imports it through
 * [importJson]. Reading failures and import failures each record exactly one
 * mapped diagnostic; null or blank text records one unreadable diagnostic.
 */
internal suspend fun importFullBackupText(
    readRaw: suspend () -> String?,
    importJson: suspend (String) -> BackupImportCounts,
): FullBackupImportResult {
    val readResult = runCatching { readRaw() }
    val readFailure = readResult.exceptionOrNull()
    val raw = readResult.getOrNull()
    return when {
        readFailure != null -> {
            recordBackupFailure(readFailure)
            FullBackupImportResult.Unreadable
        }

        raw.isNullOrBlank() -> {
            recordBackupUnreadable()
            FullBackupImportResult.Unreadable
        }

        else -> {
            importBackupJson(raw = raw, importJson = importJson)
        }
    }
}

/** Records the existing diagnostic for an empty or unreadable backup file. */
private fun recordBackupUnreadable() {
    NoxErrorDiagnostics.record(
        area = NoxErrorArea.BACKUP,
        code = "backup_unreadable",
        detail = "Backup file was empty or unreadable",
    )
}

/** Imports non-blank backup text and maps a parse or import failure into one diagnostic. */
private suspend fun importBackupJson(
    raw: String,
    importJson: suspend (String) -> BackupImportCounts,
): FullBackupImportResult =
    runCatching { importJson(raw) }.fold(
        onSuccess = { FullBackupImportResult.Imported(counts = it) },
        onFailure = { failure ->
            recordBackupFailure(failure)
            FullBackupImportResult.Invalid
        },
    )

/**
 * Formats a localized success summary from [counts] using [resources].
 *
 * Every category is listed with the number of items actually added, and the
 * settings clause is included only when the backup's settings block was
 * applied. The summary contains counts and flags only: no payload values,
 * URLs, paths, credentials or exception text.
 */
internal fun formatBackupImportSummary(counts: BackupImportCounts, resources: Resources): String {
    val parts =
        listOf(
            plural(resources, R.plurals.backup_import_bookmarks, counts.bookmarks),
            plural(resources, R.plurals.backup_import_scripts, counts.scripts),
            plural(resources, R.plurals.backup_import_ad_filters, counts.adFilters),
            plural(resources, R.plurals.backup_import_ad_subscriptions, counts.adSubscriptions),
            plural(resources, R.plurals.backup_import_history, counts.history),
            plural(resources, R.plurals.backup_import_tabs, counts.tabs),
            plural(resources, R.plurals.backup_import_downloads, counts.downloads),
            plural(resources, R.plurals.backup_import_saved_passwords, counts.savedPasswords),
            plural(resources, R.plurals.backup_import_saved_pages, counts.savedPages),
            plural(resources, R.plurals.backup_import_search_history, counts.searchHistory),
        )
    val summaryRes =
        if (counts.settingsImported) {
            R.string.backup_import_summary_with_settings
        } else {
            R.string.backup_import_summary
        }
    return resources.getString(summaryRes, parts.joinToString(", "))
}

/** Resolves one count plural from [resources]. */
private fun plural(
    resources: Resources,
    resId: Int,
    quantity: Int,
): String = resources.getQuantityString(resId, quantity, quantity)

/**
 * Exports and imports the full backup, WebDAV config and passwords.
 */
internal class BackupHandler(
    private val state: BrowserState,
    private val bookmarksJsonHandler: BookmarksJsonHandler,
    private val localDataRefreshHandler: LocalDataRefreshHandler,
    private val reloadTabs: () -> Unit = {},
) {
    private val adBlockConfigHandler = AdBlockConfigHandler(state, localDataRefreshHandler)

    /**
     * Updates the web dav config.
     * @param draft the draft.
     * @param plainPassword the plain password.
     */
    public fun saveWebDavConfig(draft: WebDavSyncSettings, plainPassword: String) {
        state.scope.launch {
            val encryptResult = PasswordCrypto.encrypt(plainPassword)
            val encrypted = encryptResult.getOrNull()
            if (encrypted == null) {
                encryptResult.exceptionOrNull()?.let { failure ->
                    NoxErrorDiagnostics.record(
                        area = NoxErrorArea.BACKUP,
                        spec = redactBackupSpec(NoxErrorMapper.mapEncryptionFailure(failure)),
                    )
                }
                state.showToast(state.localizedString(TOAST_ENCRYPTION_FAILED))
            } else {
                state.repository.updateSettings { cfg ->
                    cfg.copy(webDavSync = draft.copy(encryptedPassword = encrypted))
                }
                state.showToast(state.localizedString(R.string.msg_webdav_settings_saved))
            }
        }
    }

    /**
     * Performs the export full backup to uri operation.
     * @param context the context.
     * @param uri the uri.
     * @param selection the per-type selection of the backup.
     */
    public fun exportFullBackupToUri(
        context: Context,
        uri: Uri,
        selection: FullBackupSelection = FullBackupSelection(),
    ) {
        if (selection.isAdBlockConfigOnly()) {
            adBlockConfigHandler.exportConfigToUri(uri = uri)
            return
        }
        state.scope.launch {
            val ok =
                localDataRefreshHandler.withGlobalLoading(state.localizedString(R.string.msg_backup_creating)) {
                    val exportResult =
                        runCatching {
                            val json =
                                state.repository.exportFullBackupJson(
                                    includeFavorites = selection.favorites,
                                    includeBookmarks = selection.bookmarks,
                                    includeSettings = selection.settings,
                                    includeScripts = selection.scripts,
                                    includeAdFilters = selection.adFilters,
                                    includeHistory = selection.history,
                                    includeTabs = selection.tabs,
                                    includeDownloads = selection.downloads,
                                    includeSavedPasswords = selection.savedPasswords,
                                    includeSavedPages = selection.savedPages,
                                    includeSearchHistory = selection.searchHistory,
                                )
                            withContext(Dispatchers.IO) {
                                writeTextToUri(
                                    openOutputStream = { context.contentResolver.openOutputStream(uri) },
                                    text = json,
                                )
                            }
                        }
                    exportResult.fold(
                        onSuccess = { it },
                        onFailure = { failure ->
                            recordBackupFailure(failure = failure, export = true)
                            false
                        },
                    )
                }
            state.showToast(
                if (ok) {
                    state.localizedString(R.string.msg_backup_exported)
                } else {
                    state.localizedString(R.string.msg_backup_export_failed)
                },
            )
        }
    }

    /**
     * Performs the import full backup from uri operation.
     * @param context the context.
     * @param uri the uri.
     * @param selection the per-type selection of the restore.
     */
    public fun importFullBackupFromUri(
        context: Context,
        uri: Uri,
        selection: FullBackupSelection = FullBackupSelection(),
    ) {
        if (selection.isAdBlockConfigOnly()) {
            adBlockConfigHandler.importConfigToUri(uri = uri)
            return
        }
        state.scope.launch {
            var importedTabs = false
            val outcome =
                localDataRefreshHandler.withGlobalLoading(state.localizedString(R.string.msg_backup_restoring)) {
                    importFullBackupText(
                        readRaw = {
                            withContext(Dispatchers.IO) {
                                context.contentResolver
                                    .openInputStream(uri)
                                    ?.bufferedReader()
                                    ?.use { readTextLimited(it, MAX_IMPORTED_TEXT_CHARS, "File backup") }
                            }
                        },
                        importJson = { raw ->
                            state.repository.importFullBackupJson(
                                raw = raw,
                                importFavorites = selection.favorites,
                                importBookmarks = selection.bookmarks,
                                importSettings = selection.settings,
                                importScripts = selection.scripts,
                                importAdFilters = selection.adFilters,
                                importHistory = selection.history,
                                importTabs = selection.tabs,
                                importDownloads = selection.downloads,
                                importSavedPasswords = selection.savedPasswords,
                                importSavedPages = selection.savedPages,
                                importSearchHistory = selection.searchHistory,
                            )
                        },
                    )
                }
            val summary =
                when (outcome) {
                    is FullBackupImportResult.Imported -> {
                        importedTabs = selection.tabs
                        formatBackupImportSummary(
                            counts = outcome.counts,
                            resources =
                                AppLanguage
                                    .wrap(base = state.application, value = state.settings.value.language)
                                    .resources,
                        )
                    }

                    FullBackupImportResult.Unreadable -> {
                        state.localizedString(R.string.msg_backup_unreadable)
                    }

                    FullBackupImportResult.Invalid -> {
                        state.localizedString(R.string.msg_backup_invalid)
                    }
                }
            // Restored tabs live in the database; reload the in-memory tab
            // list so they show up without restarting the app.
            if (importedTabs) {
                reloadTabs()
            }
            state.showToast(summary)
        }
    }

    // --- Misc Core Actions ---

    /**
     * Performs the import passwords csv from uri operation.
     * @param context the context.
     * @param uri the uri.
     */
    public fun importPasswordsCsvFromUri(context: Context, uri: Uri) {
        state.scope.launch {
            val count =
                localDataRefreshHandler.withGlobalLoading(state.localizedString(R.string.msg_importing_passwords)) {
                    importPasswordsCsvFile(context, uri)
                }
            if (count == null) {
                state.showToast(state.localizedString(R.string.msg_csv_unreadable))
            } else {
                state.showToast(
                    state.localizedQuantityString(R.plurals.msg_passwords_imported, count, count),
                )
            }
        }
    }

    /**
     * Performs the export passwords csv to uri operation.
     * @param context the context.
     * @param uri the uri.
     */
    public fun exportPasswordsCsvToUri(context: Context, uri: Uri) {
        state.scope.launch {
            val ok =
                localDataRefreshHandler.withGlobalLoading(state.localizedString(R.string.msg_exporting_passwords)) {
                    exportPasswordsCsvFile(context, uri)
                }
            state.showToast(
                if (ok) {
                    state.localizedString(R.string.msg_csv_exported)
                } else {
                    state.localizedString(R.string.msg_csv_export_failed)
                },
            )
        }
    }

    /** Imports the password CSV at [uri], or null when it cannot be read. */
    private suspend fun importPasswordsCsvFile(context: Context, uri: Uri): Int? {
        val raw =
            runCatching { bookmarksJsonHandler.readTextFromUri(context, uri) }
                .getOrElse { failure ->
                    recordBackupFailure(failure)
                    null
                }
        return importPasswordCsvText(raw = raw, source = uri.toString()) { csv ->
            state.repository.importPasswordsCsv(csv)
        }
    }

    /** Exports the password CSV to [uri], returning whether the write succeeded. */
    private suspend fun exportPasswordsCsvFile(context: Context, uri: Uri): Boolean {
        val exportResult =
            runCatching {
                val csv = state.repository.exportPasswordsCsv()
                withContext(Dispatchers.IO) {
                    writeTextToUri(
                        openOutputStream = { context.contentResolver.openOutputStream(uri) },
                        text = csv,
                    )
                }
            }
        return exportResult.fold(
            onSuccess = { it },
            onFailure = { failure ->
                recordBackupFailure(failure = failure, export = true)
                false
            },
        )
    }

    // --- WebDAV Sync & Full Backup ---
}
