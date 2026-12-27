package com.onlasdan.nox.ui.viewmodel

import androidx.annotation.PluralsRes
import com.onlasdan.nox.R
import com.onlasdan.nox.data.repository.HistoryImportFailureReason
import com.onlasdan.nox.data.repository.HistoryImportSummary

/** Localized message resource per whole-file history import rejection. */
private val HISTORY_IMPORT_REJECTION_MESSAGES =
    mapOf(
        HistoryImportFailureReason.EMPTY_INPUT to R.string.bookmarks_history_import_empty,
        HistoryImportFailureReason.TOO_LARGE to R.string.bookmarks_history_import_too_large,
        HistoryImportFailureReason.TOO_MANY_ENTRIES to R.string.bookmarks_history_import_too_many,
        HistoryImportFailureReason.UNSUPPORTED_FORMAT to R.string.bookmarks_history_import_unsupported,
        HistoryImportFailureReason.UNSUPPORTED_APP to R.string.bookmarks_history_import_unsupported,
        HistoryImportFailureReason.UNSUPPORTED_VERSION to R.string.bookmarks_history_import_unsupported,
        HistoryImportFailureReason.MALFORMED_JSON to R.string.bookmarks_history_import_invalid,
        HistoryImportFailureReason.MALFORMED_CSV to R.string.bookmarks_history_import_invalid,
    )

/** Formats the localized additive import counts for the success toast. */
internal fun formatHistoryImportSummary(summary: HistoryImportSummary.Success, state: BrowserState): String {
    val parts =
        listOfNotNull(
            state.localizedQuantityString(
                R.plurals.bookmarks_history_import_added,
                summary.historyAdded,
                summary.historyAdded,
            ),
            importCountPart(state, R.plurals.bookmarks_history_import_updated, summary.historyUpdated),
            importCountPart(state, R.plurals.bookmarks_history_import_search_added, summary.searchHistoryAdded),
            importCountPart(state, R.plurals.bookmarks_history_import_duplicates_skipped, summary.skippedDuplicates),
            importCountPart(state, R.plurals.bookmarks_history_import_invalid_skipped, summary.skippedInvalid),
        )
    return state.localizedString(R.string.bookmarks_history_import_summary, parts.joinToString(", "))
}

/** Formats one optional count clause, omitting zero counts. */
private fun importCountPart(
    state: BrowserState,
    @PluralsRes resId: Int,
    count: Int,
): String? =
    if (count > 0) {
        state.localizedQuantityString(resId, count, count)
    } else {
        null
    }

/** Resolves the toast message for a finished history file import. */
internal fun historyImportToastMessage(
    state: BrowserState,
    result: HistoryDocumentImportResult,
): String =
    when (result) {
        is HistoryDocumentImportResult.Imported -> {
            val summary = formatHistoryImportSummary(summary = result.summary, state = state)
            state.localizedString(R.string.bookmarks_history_import_summary, summary)
        }

        HistoryDocumentImportResult.ReadFailed -> {
            state.localizedString(R.string.bookmarks_history_import_unreadable)
        }

        HistoryDocumentImportResult.Failed -> {
            state.localizedString(R.string.bookmarks_history_import_failed)
        }

        is HistoryDocumentImportResult.Rejected -> {
            state.localizedString(HISTORY_IMPORT_REJECTION_MESSAGES.getValue(result.reason))
        }
    }
