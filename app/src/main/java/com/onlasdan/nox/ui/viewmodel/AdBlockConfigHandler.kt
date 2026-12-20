package com.onlasdan.nox.ui.viewmodel

import android.net.Uri
import com.onlasdan.nox.R
import com.onlasdan.nox.data.repository.readTextLimited
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import com.onlasdan.nox.ui.error.NoxErrorMapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

/** Same 4 MB read bound used by full backup imports. */
private const val MAX_CONFIG_IMPORT_CHARS = 4 * 1024 * 1024

/**
 * Exports and imports only the ad filter and userscript configuration.
 *
 * The transfer reuses the existing full-backup payload with a narrow selection, so
 * settings, bookmarks, history, tabs, downloads, passwords, saved pages and search
 * history never leave or enter the app through these actions.
 */
internal class AdBlockConfigHandler(
    private val state: BrowserState,
    private val localDataRefreshHandler: LocalDataRefreshHandler,
) {
    private val transferInProgress = AtomicBoolean(false)

    /** Exports the config to [uri] unless another config transfer is already running. */
    public fun exportConfigToUri(uri: Uri) {
        if (!transferInProgress.compareAndSet(false, true)) {
            return
        }
        state.scope.launch {
            try {
                val messageRes =
                    localDataRefreshHandler.withGlobalLoading(
                        state.localizedString(R.string.adblock_config_exporting),
                    ) {
                        exportConfig(uri = uri)
                    }
                state.showToast(state.localizedString(messageRes))
            } finally {
                transferInProgress.set(false)
            }
        }
    }

    /** Imports the config from [uri] unless another config transfer is already running. */
    public fun importConfigToUri(uri: Uri) {
        if (!transferInProgress.compareAndSet(false, true)) {
            return
        }
        state.scope.launch {
            try {
                val messageRes =
                    localDataRefreshHandler.withGlobalLoading(
                        state.localizedString(R.string.adblock_config_importing),
                    ) {
                        importConfig(uri = uri)
                    }
                state.showToast(state.localizedString(messageRes))
            } finally {
                transferInProgress.set(false)
            }
        }
    }

    /** Writes the narrow export document and returns the localized result message. */
    private suspend fun exportConfig(uri: Uri): Int {
        val json =
            runCatching { state.repository.exportAdBlockConfigJson() }.getOrElse { failure ->
                recordConfigFailure(area = NoxErrorArea.AD_FILTER, code = "config_export_failed", failure = failure)
                return R.string.adblock_config_export_failed
            }
        val written =
            withContext(Dispatchers.IO) {
                writeTextToUri(
                    openOutputStream = { state.application.contentResolver.openOutputStream(uri) },
                    text = json,
                )
            }
        return if (written) {
            R.string.adblock_config_exported
        } else {
            R.string.adblock_config_export_failed
        }
    }

    /** Reads and imports the narrow configuration document, returning the result message. */
    private suspend fun importConfig(uri: Uri): Int {
        val raw = readConfigText(uri = uri)
        return if (raw == null) {
            R.string.adblock_config_unreadable
        } else {
            importPayload(raw = raw)
        }
    }

    /** Reads the configuration file with the same size limit as full backups, or null on failure. */
    private suspend fun readConfigText(uri: Uri): String? {
        val read =
            withContext(Dispatchers.IO) {
                runCatching {
                    state.application.contentResolver
                        .openInputStream(uri)
                        ?.bufferedReader()
                        ?.use { readTextLimited(it, MAX_CONFIG_IMPORT_CHARS, "File konfigurasi") }
                }
            }
        read.exceptionOrNull()?.let { failure ->
            NoxErrorDiagnostics.record(
                area = NoxErrorArea.FILE_IO,
                code = "config_read_failed",
                detail = NoxErrorMapper.throwableDetail(failure),
            )
            return null
        }
        return readableConfigText(uri = uri, raw = read.getOrNull())
    }

    /** Returns [raw] when it has content, otherwise records why the config file is unreadable. */
    private fun readableConfigText(uri: Uri, raw: String?): String? {
        if (!raw.isNullOrBlank()) {
            return raw
        }
        NoxErrorDiagnostics.record(
            area = NoxErrorArea.FILE_IO,
            code = "config_unreadable",
            detail = "Config file was empty or unreadable: $uri",
        )
        return null
    }

    /** Imports [raw], recording a decode failure and returning the localized result message. */
    private suspend fun importPayload(raw: String): Int {
        val imported = runCatching { state.repository.importAdBlockConfigJson(raw = raw) }
        imported.exceptionOrNull()?.let { failure ->
            recordConfigFailure(area = NoxErrorArea.AD_FILTER, code = "config_invalid", failure = failure)
        }
        return if (imported.isSuccess) {
            R.string.adblock_config_imported
        } else {
            R.string.adblock_config_import_failed
        }
    }

    /** Records one configuration transfer failure. */
    private fun recordConfigFailure(
        area: NoxErrorArea,
        code: String,
        failure: Throwable,
    ) {
        NoxErrorDiagnostics.record(
            area = area,
            code = code,
            detail = NoxErrorMapper.throwableDetail(failure),
        )
    }
}
