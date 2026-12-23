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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
internal fun recordBackupUnreadable() {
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
internal fun plural(
    resources: Resources,
    resId: Int,
    quantity: Int,
): String = resources.getQuantityString(resId, quantity, quantity)

/**
 * One local restore that has been read and validated but not applied yet.
 *
 * The raw payload stays in memory only: it is dropped on dismiss, on a
 * successful apply, or when the process dies. It is never written to storage.
 */
internal data class PendingLocalBackupRestore(
    /** The validated raw payload, kept so a retry never re-reads the source. */
    val raw: String,
    /** The safe summary shown before the user confirms. */
    val preview: BackupPreview,
    /** The categories the user selected for this restore. */
    val selection: FullBackupSelection,
)

/**
 * Guards the single pending restore against double-confirm and double-import.
 *
 * A restore is parked after it was read and validated, applied while the gate
 * is in flight, and only cleared once the import succeeded or the user
 * dismissed it. A failed apply keeps the pending value so the UI can retry the
 * same payload without reading the source again. The full-backup importer is
 * not transactional, so a retry relies on its dedupe keys; the counts of the
 * successful retry describe only the rows that attempt added, and a failure is
 * never reported as success. Rotation or process death drops this in-memory
 * gate, so a pending restore can never be applied without a fresh confirmation.
 */
internal class BackupRestoreGate<T : Any> {
    private var pending: T? = null
    private var inFlight = false

    /** Parks [value], returning false while another apply is running or a value is pending. */
    @Synchronized
    internal fun park(value: T): Boolean {
        if (inFlight || pending != null) {
            return false
        }
        pending = value
        return true
    }

    /** Returns the pending value without clearing it. */
    @Synchronized
    internal fun snapshot(): T? = pending

    /** Whether an apply is currently running. */
    @Synchronized
    internal fun isInFlight(): Boolean = inFlight

    /**
     * Takes the pending value for one apply attempt. A second call while the
     * first is in flight returns null, so a double confirm cannot apply twice.
     */
    @Synchronized
    internal fun beginApply(): T? {
        if (inFlight) {
            return null
        }
        val current = pending ?: return null
        inFlight = true
        return current
    }

    /** Ends a failed apply attempt and keeps the pending value for retry. */
    @Synchronized
    internal fun applyFailed() {
        inFlight = false
    }

    /** Ends a successful apply attempt and drops the pending value. */
    @Synchronized
    internal fun applySucceeded() {
        pending = null
        inFlight = false
    }

    /**
     * Dismisses the pending value when no apply is running, returning the
     * removed value for cleanup, or null when nothing could be dismissed.
     */
    @Synchronized
    internal fun dismiss(): T? {
        if (inFlight) {
            return null
        }
        val current = pending ?: return null
        pending = null
        return current
    }
}

/**
 * Owns the local two-phase restore: read and validate into a preview, wait
 * for explicit confirmation, then apply once. The raw payload lives only in
 * memory; dismiss, a successful apply, process death or a fresh app start
 * drop it, while a rotation keeps the confirmation dialog. A restore is never
 * applied without an explicit confirmation.
 */
internal class LocalBackupRestore(
    private val state: BrowserState,
    private val localDataRefreshHandler: LocalDataRefreshHandler,
    private val reloadTabs: () -> Unit,
) {
    private val gate = BackupRestoreGate<PendingLocalBackupRestore>()
    private val _pendingConfirmation = MutableStateFlow<PendingBackupConfirmation?>(null)

    /**
     * The local restore awaiting explicit confirmation, if any. Defaults to
     * null, so old call sites never show or apply a pending restore.
     */
    public val pendingConfirmation: StateFlow<PendingBackupConfirmation?> = _pendingConfirmation.asStateFlow()

    private var preparing = false

    /**
     * Reads and validates the selected backup without applying it. Reading,
     * validation and apply each use their real phase text; a second selection
     * while one is pending or applying is ignored.
     */
    public fun importFromUri(
        context: Context,
        uri: Uri,
        selection: FullBackupSelection,
    ) {
        if (preparing) {
            return
        }
        if (gate.isInFlight() || gate.snapshot() != null) {
            return
        }
        preparing = true
        state.scope.launch {
            try {
                val pending = prepareLocalBackup(context = context, uri = uri, selection = selection)
                if (pending != null && gate.park(pending)) {
                    _pendingConfirmation.value =
                        PendingBackupConfirmation(
                            message = state.localizedString(R.string.backup_confirm_message),
                            preview = pending.preview,
                        )
                }
            } finally {
                preparing = false
            }
        }
    }

    /**
     * Confirms the pending local restore. The pending value is kept until the
     * import succeeds, so a failed attempt can be retried with the same
     * in-memory payload and the importer's dedupe keys; a failure is never
     * shown as success and the source is never read again.
     */
    public fun confirm() {
        if (preparing) {
            return
        }
        val pending = gate.beginApply() ?: return
        val current =
            _pendingConfirmation.value
                ?: PendingBackupConfirmation(
                    message = state.localizedString(R.string.backup_confirm_message),
                    preview = pending.preview,
                )
        _pendingConfirmation.value =
            current.copy(isApplying = true, phase = BackupRestorePhase.APPLYING, errorMessage = null)
        state.scope.launch {
            importLocalBackup(pending).fold(
                onSuccess = { counts -> finishSuccess(pending = pending, counts = counts) },
                onFailure = { failure -> finishFailure(current = current, failure = failure) },
            )
        }
    }

    /**
     * Drops the pending local restore without applying anything. The raw
     * payload is only held in memory, so clearing this reference releases it.
     */
    public fun dismiss() {
        if (preparing || gate.isInFlight()) {
            return
        }
        gate.dismiss() ?: return
        _pendingConfirmation.value = null
    }

    /** Reads and validates the selected backup, returning null after a safe error. */
    private suspend fun prepareLocalBackup(
        context: Context,
        uri: Uri,
        selection: FullBackupSelection,
    ): PendingLocalBackupRestore? {
        val raw =
            localDataRefreshHandler.withGlobalLoading(state.localizedString(R.string.backup_phase_preparing)) {
                runCatching { readLocalBackup(context = context, uri = uri) }.getOrElse { failure ->
                    recordBackupFailure(failure)
                    null
                }
            }
        val preview =
            if (raw.isNullOrBlank()) {
                if (raw != null) {
                    recordBackupUnreadable()
                }
                state.showToast(state.localizedString(R.string.msg_backup_unreadable))
                null
            } else {
                validateLocalBackup(raw)
            }
        return preview?.let { PendingLocalBackupRestore(raw = raw.orEmpty(), preview = it, selection = selection) }
    }

    /** Reads at most [MAX_IMPORTED_TEXT_CHARS] characters of the backup at [uri]. */
    private suspend fun readLocalBackup(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            context.contentResolver
                .openInputStream(uri)
                ?.bufferedReader()
                ?.use { readTextLimited(it, MAX_IMPORTED_TEXT_CHARS, "File backup") }
        }

    /** Decodes the raw payload into its safe preview, reporting one safe F4-07 error on failure. */
    private suspend fun validateLocalBackup(raw: String): BackupPreview? {
        val previewResult =
            localDataRefreshHandler.withGlobalLoading(state.localizedString(R.string.backup_phase_validating)) {
                backupPreviewFromJson(raw = raw)
            }
        val preview = previewResult.getOrNull()
        if (preview == null) {
            previewResult.exceptionOrNull()?.let { failure -> recordBackupFailure(failure) }
            state.showToast(state.localizedString(R.string.msg_backup_invalid))
        }
        return preview
    }

    /** Runs the selected full-backup import under the real apply phase. */
    private suspend fun importLocalBackup(pending: PendingLocalBackupRestore): Result<BackupImportCounts> =
        localDataRefreshHandler.withGlobalLoading(state.localizedString(R.string.backup_phase_applying)) {
            runCatching {
                state.repository.importFullBackupJson(
                    raw = pending.raw,
                    importFavorites = pending.selection.favorites,
                    importBookmarks = pending.selection.bookmarks,
                    importSettings = pending.selection.settings,
                    importScripts = pending.selection.scripts,
                    importAdFilters = pending.selection.adFilters,
                    importHistory = pending.selection.history,
                    importTabs = pending.selection.tabs,
                    importDownloads = pending.selection.downloads,
                    importSavedPasswords = pending.selection.savedPasswords,
                    importSavedPages = pending.selection.savedPages,
                    importSearchHistory = pending.selection.searchHistory,
                )
            }
        }

    /** Refreshes the views, clears the pending restore and reports the real counts. */
    private suspend fun finishSuccess(pending: PendingLocalBackupRestore, counts: BackupImportCounts) {
        if (pending.selection.tabs) {
            localDataRefreshHandler.withGlobalLoading(state.localizedString(R.string.backup_phase_refreshing)) {
                runCatching { reloadTabs() }
            }
        }
        gate.applySucceeded()
        _pendingConfirmation.value = null
        state.showToast(
            formatBackupImportSummary(
                counts = counts,
                resources = AppLanguage.wrap(base = state.application, value = state.settings.value.language).resources,
            ),
        )
    }

    /** Keeps the pending restore for retry and shows a safe localized failure. */
    private fun finishFailure(current: PendingBackupConfirmation, failure: Throwable) {
        recordBackupFailure(failure)
        gate.applyFailed()
        _pendingConfirmation.value =
            current.copy(
                message = "",
                isApplying = false,
                phase = null,
                errorMessage = state.localizedString(R.string.backup_restore_failed_retry),
            )
    }
}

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

    internal val localRestore = LocalBackupRestore(state, localDataRefreshHandler, reloadTabs)

    /** The local restore awaiting confirmation, if any. */
    internal val localPendingConfirmation: StateFlow<PendingBackupConfirmation?>
        get() = localRestore.pendingConfirmation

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
     * Performs the import full backup from uri operation. A full backup is
     * read and validated first and only applied after explicit confirmation;
     * the ad-block-only configuration import keeps its existing flow.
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
        } else {
            localRestore.importFromUri(context = context, uri = uri, selection = selection)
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
