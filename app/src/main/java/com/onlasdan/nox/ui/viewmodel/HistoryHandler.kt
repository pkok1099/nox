package com.onlasdan.nox.ui.viewmodel

import android.content.Context
import android.net.Uri
import com.onlasdan.nox.R
import com.onlasdan.nox.data.repository.HistoryExportFormat
import com.onlasdan.nox.ui.error.NoxErrorArea
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Deletes history and search history entries.
 */
internal class HistoryHandler(private val state: BrowserState) {
    /**
     * Deletes the search history item.
     * @param id the id.
     */
    public fun deleteSearchHistoryItem(id: Long) {
        state.scope.launch {
            state.repository.deleteSearchHistoryItem(id)
        }
    }

    /**
     * Deletes the search history.
     */
    public fun clearSearchHistory() {
        state.scope.launch {
            state.repository.clearSearchHistory()
            state.showToast(state.localizedString(R.string.msg_search_history_cleared))
        }
    }

    /**
     * Deletes the history.
     */
    public fun clearHistory() {
        state.scope.launch {
            state.repository.clearHistory()
        }
    }

    /**
     * Deletes the history item.
     * @param id the id.
     */
    public fun deleteHistoryItem(id: Long) {
        state.scope.launch {
            state.repository.deleteHistoryItem(id)
        }
    }

    /**
     * Deletes the bookmark.
     * @param id the id.
     */
    public fun deleteBookmark(id: Long) {
        state.scope.launch {
            state.repository.deleteBookmark(id)
            state.showToast(state.localizedString(R.string.msg_bookmark_deleted))
        }
    }

    /**
     * Imports browsing history and search history from a JSON or CSV document chosen through SAF.
     * @param context the context for the content resolver.
     * @param uri the source document uri.
     */
    public fun importHistoryFromUri(context: Context, uri: Uri) {
        state.scope.launch {
            runHistoryImport(state = state, context = context, uri = uri)
        }
    }

    /**
     * Exports the browsing history to a uri as JSON or CSV.
     * @param context the context for the content resolver.
     * @param uri the destination uri.
     * @param format the export format.
     */
    public fun exportHistoryToUri(
        context: Context,
        uri: Uri,
        format: HistoryExportFormat,
    ) {
        state.scope.launch {
            val result = runCatching { exportHistoryDocument(context = context, uri = uri, format = format) }
            result.exceptionOrNull()?.let { failure ->
                recordFailure(area = NoxErrorArea.FILE_IO, failure = failure, export = true)
                state.showToast(state.localizedString(R.string.bookmarks_history_export_failed))
            }
            result.getOrNull()?.let { exportedCount ->
                state.showToast(
                    state.localizedQuantityString(
                        R.plurals.bookmarks_history_exported,
                        exportedCount,
                        exportedCount,
                    ),
                )
            }
        }
    }

    /** Exports the requested history format and writes it to [uri], returning the entry count. */
    private suspend fun exportHistoryDocument(
        context: Context,
        uri: Uri,
        format: HistoryExportFormat,
    ): Int =
        withContext(Dispatchers.IO) {
            val (payload, count) =
                when (format) {
                    HistoryExportFormat.JSON -> state.repository.exportHistoryJson()
                    HistoryExportFormat.CSV -> state.repository.exportHistoryCsv()
                }
            writeHistoryExport(context = context, uri = uri, payload = payload)
            count
        }

    /** Writes one history export document to the content resolver output stream. */
    private fun writeHistoryExport(
        context: Context,
        uri: Uri,
        payload: String,
    ) {
        val stream =
            checkNotNull(context.contentResolver.openOutputStream(uri)) {
                "Tidak dapat membuka file tujuan."
            }
        stream.use { out ->
            out.write(payload.toByteArray(Charsets.UTF_8))
            out.flush()
        }
    }
}
