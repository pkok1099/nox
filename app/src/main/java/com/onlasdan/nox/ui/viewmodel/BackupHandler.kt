package com.onlasdan.nox.ui.viewmodel

import android.content.Context
import android.net.Uri
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.PasswordCrypto
import com.onlasdan.nox.data.model.WebDavSyncSettings
import com.onlasdan.nox.data.repository.FullBackupSelection
import com.onlasdan.nox.data.repository.readTextLimited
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
    val stream =
        runCatching { openOutputStream() }
            .getOrNull()
            ?: return false
    return runCatching {
        stream.use { out ->
            out.write(text.toByteArray(Charsets.UTF_8))
            out.flush()
        }
    }.isSuccess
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
    /**
     * Updates the web dav config.
     * @param draft the draft.
     * @param plainPassword the plain password.
     */
    public fun saveWebDavConfig(draft: WebDavSyncSettings, plainPassword: String) {
        state.scope.launch {
            val encrypted = PasswordCrypto.encrypt(plainPassword).getOrNull()
            if (encrypted == null) {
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
        state.scope.launch {
            val ok =
                localDataRefreshHandler.withGlobalLoading(state.localizedString(R.string.msg_backup_creating)) {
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
        state.scope.launch {
            var importedTabs = false
            val summary =
                localDataRefreshHandler.withGlobalLoading(state.localizedString(R.string.msg_backup_restoring)) {
                    val raw =
                        withContext(Dispatchers.IO) {
                            runCatching {
                                context.contentResolver
                                    .openInputStream(uri)
                                    ?.bufferedReader()
                                    ?.use { readTextLimited(it, MAX_IMPORTED_TEXT_CHARS, "File backup") }
                            }.getOrNull()
                        }
                    if (raw.isNullOrBlank()) {
                        state.localizedString(R.string.msg_backup_unreadable)
                    } else {
                        runCatching {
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
                        }.onSuccess { importedTabs = selection.tabs }
                            .getOrElse { state.localizedString(R.string.msg_backup_invalid) }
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
                    val raw = bookmarksJsonHandler.readTextFromUri(context, uri)
                    if (raw.isNullOrBlank()) {
                        null
                    } else {
                        state.repository.importPasswordsCsv(raw)
                    }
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
                    val csv = state.repository.exportPasswordsCsv()
                    withContext(Dispatchers.IO) {
                        writeTextToUri(
                            openOutputStream = { context.contentResolver.openOutputStream(uri) },
                            text = csv,
                        )
                    }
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

    // --- WebDAV Sync & Full Backup ---
}
