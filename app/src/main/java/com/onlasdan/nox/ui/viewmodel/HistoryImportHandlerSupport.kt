package com.onlasdan.nox.ui.viewmodel

import android.content.Context
import android.net.Uri
import com.onlasdan.nox.data.repository.BodyTooLargeException
import com.onlasdan.nox.data.repository.HistoryImportFailureReason
import com.onlasdan.nox.data.repository.HistoryImportSummary
import com.onlasdan.nox.data.repository.MAX_HISTORY_IMPORT_CHARS
import com.onlasdan.nox.data.repository.readBytesLimited
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import com.onlasdan.nox.ui.error.NoxErrorMapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream

/** Largest history import document accepted before decoding, in bytes (covers 4M multibyte chars). */
internal const val MAX_HISTORY_IMPORT_BYTES = 16 * 1024 * 1024

/** Label used in bound messages for the history import document. */
private const val HISTORY_IMPORT_LABEL = "File riwayat"

private const val CODE_IMPORT_EMPTY = "history_import_empty"
private const val CODE_IMPORT_TOO_LARGE = "history_import_too_large"
private const val CODE_IMPORT_TOO_MANY = "history_import_too_many"
private const val CODE_IMPORT_UNSUPPORTED = "history_import_unsupported"
private const val CODE_IMPORT_INVALID = "history_import_invalid"
private const val CODE_IMPORT_UNREADABLE = "history_import_unreadable"

/** Diagnostic code per whole-file history import rejection. */
private val HISTORY_IMPORT_REJECTION_CODES =
    mapOf(
        HistoryImportFailureReason.EMPTY_INPUT to CODE_IMPORT_EMPTY,
        HistoryImportFailureReason.TOO_LARGE to CODE_IMPORT_TOO_LARGE,
        HistoryImportFailureReason.TOO_MANY_ENTRIES to CODE_IMPORT_TOO_MANY,
        HistoryImportFailureReason.UNSUPPORTED_FORMAT to CODE_IMPORT_UNSUPPORTED,
        HistoryImportFailureReason.UNSUPPORTED_APP to CODE_IMPORT_UNSUPPORTED,
        HistoryImportFailureReason.UNSUPPORTED_VERSION to CODE_IMPORT_UNSUPPORTED,
        HistoryImportFailureReason.MALFORMED_JSON to CODE_IMPORT_INVALID,
        HistoryImportFailureReason.MALFORMED_CSV to CODE_IMPORT_INVALID,
    )

/** Outcome of importing one history document, before its user-facing message is shown. */
internal sealed interface HistoryDocumentImportResult {
    /** The document imported with [summary] counts. */
    data class Imported(val summary: HistoryImportSummary.Success) : HistoryDocumentImportResult

    /** The document could not be read from the content provider. */
    data object ReadFailed : HistoryDocumentImportResult

    /** The import failed unexpectedly. */
    data object Failed : HistoryDocumentImportResult

    /** The document was rejected as a whole with [reason]. */
    data class Rejected(val reason: HistoryImportFailureReason) : HistoryDocumentImportResult
}

/**
 * Reads a history import document from [input] with a 16 MB byte cap and a 4M character cap.
 * Oversized input fails with [BodyTooLargeException] before parsing.
 */
internal fun readHistoryImportText(input: InputStream): String {
    val bytes = readBytesLimited(input = input, maxBytes = MAX_HISTORY_IMPORT_BYTES, what = HISTORY_IMPORT_LABEL)
    val text = String(bytes, Charsets.UTF_8)
    if (text.length > MAX_HISTORY_IMPORT_CHARS) {
        throw BodyTooLargeException("$HISTORY_IMPORT_LABEL terlalu besar")
    }
    return text
}

/**
 * Reads the selected history document through [openStream] on [Dispatchers.IO] and imports it
 * through [importHistory], mapping read, cap, parse and unexpected failures without throwing.
 */
internal suspend fun readAndImportHistory(
    openStream: () -> InputStream?,
    importHistory: suspend (String) -> HistoryImportSummary,
): HistoryDocumentImportResult =
    withContext(Dispatchers.IO) {
        val read = runCatching { openStream()?.use { input -> readHistoryImportText(input) } }
        val failure = read.exceptionOrNull()
        val raw = read.getOrNull()
        when {
            raw != null -> importHistoryText(raw = raw, importHistory = importHistory)
            failure is BodyTooLargeException -> tooLargeHistoryResult(failure = failure)
            else -> unreadableHistoryResult(failure = failure)
        }
    }

/** Records an oversized history document and maps it to the too-large rejection. */
private fun tooLargeHistoryResult(failure: BodyTooLargeException): HistoryDocumentImportResult {
    NoxErrorDiagnostics.record(
        area = NoxErrorArea.FILE_IO,
        code = CODE_IMPORT_TOO_LARGE,
        detail = NoxErrorMapper.throwableDetail(failure),
    )
    return HistoryDocumentImportResult.Rejected(reason = HistoryImportFailureReason.TOO_LARGE)
}

/** Records an unreadable history document and maps it to the read-failed result. */
private fun unreadableHistoryResult(failure: Throwable?): HistoryDocumentImportResult {
    if (failure == null) {
        NoxErrorDiagnostics.record(
            area = NoxErrorArea.FILE_IO,
            code = CODE_IMPORT_UNREADABLE,
            detail = "Input stream is null for history import",
        )
    } else {
        recordFailure(area = NoxErrorArea.FILE_IO, failure = failure)
    }
    return HistoryDocumentImportResult.ReadFailed
}

/** Imports [raw] and converts repository failures or unexpected exceptions into results. */
private suspend fun importHistoryText(
    raw: String,
    importHistory: suspend (String) -> HistoryImportSummary,
): HistoryDocumentImportResult {
    val result = runCatching { importHistory(raw) }
    result.exceptionOrNull()?.let { failure ->
        recordFailure(area = NoxErrorArea.FILE_IO, failure = failure)
    }
    val summary = result.getOrNull()
    return when (summary) {
        null -> {
            HistoryDocumentImportResult.Failed
        }

        is HistoryImportSummary.Success -> {
            HistoryDocumentImportResult.Imported(summary = summary)
        }

        is HistoryImportSummary.Failure -> {
            recordHistoryImportRejection(reason = summary.reason)
            HistoryDocumentImportResult.Rejected(reason = summary.reason)
        }
    }
}

/** Records one diagnostic for a whole-file history import rejection. */
private fun recordHistoryImportRejection(reason: HistoryImportFailureReason) {
    NoxErrorDiagnostics.record(
        area = NoxErrorArea.FILE_IO,
        code = HISTORY_IMPORT_REJECTION_CODES.getValue(reason),
        detail = "History import rejected: $reason",
    )
}

/** Reads, imports and reports the toast for the history document at [uri]. */
internal suspend fun runHistoryImport(
    state: BrowserState,
    context: Context,
    uri: Uri,
) {
    val result =
        readAndImportHistory(
            openStream = { context.contentResolver.openInputStream(uri) },
            importHistory = { raw -> state.repository.importHistory(raw) },
        )
    state.showToast(historyImportToastMessage(state = state, result = result))
}
