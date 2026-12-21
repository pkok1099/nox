package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import com.onlasdan.nox.R
import com.onlasdan.nox.data.repository.BookmarkImportResult
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.data.repository.readTextLimited
import com.onlasdan.nox.data.repository.stripUtf8Bom
import com.onlasdan.nox.i18n.AppLanguage
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import com.onlasdan.nox.ui.error.NoxErrorMapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Largest imported file (bookmark/password/backup text) accepted, in characters. */
private const val MAX_IMPORTED_TEXT_CHARS = 4 * 1024 * 1024

/** Records a bookmark or file failure with the appropriate mapper. */
internal fun recordFailure(
    area: NoxErrorArea,
    failure: Throwable,
    export: Boolean = false,
) {
    val spec =
        if (export) {
            NoxErrorMapper.mapBackupExportFailure(failure)
        } else {
            NoxErrorMapper.mapBackupFailure(failure)
        }
    NoxErrorDiagnostics.record(area = area, spec = spec)
}

/** Records the blank-document diagnostic; a null reader result was already recorded. */
private fun recordBlankBookmarkImport(raw: String?) {
    if (raw != null) {
        NoxErrorDiagnostics.record(
            area = NoxErrorArea.BOOKMARK,
            code = "bookmark_import_unreadable",
            detail = "Bookmark JSON file was empty",
        )
    }
}

/**
 * Imports bookmark JSON [raw], returning null when the text is blank or the
 * import fails. A null [raw] means the reader already recorded its own failure,
 * so no second diagnostic is recorded here.
 */
internal suspend fun importBookmarkJsonTextWith(
    raw: String?,
    importJson: suspend (String) -> BookmarkImportResult,
): BookmarkImportResult? {
    if (raw.isNullOrBlank()) {
        recordBlankBookmarkImport(raw)
        return null
    }
    val result = runCatching { importJson(raw) }
    result.exceptionOrNull()?.let { failure ->
        recordFailure(area = NoxErrorArea.BOOKMARK, failure = failure)
    }
    val imported = result.getOrNull()
    recordBookmarkImportIssue(imported)
    return imported
}

/** Records the diagnostic for an oversized or unrecognised bookmark import. */
private fun recordBookmarkImportIssue(imported: BookmarkImportResult?) {
    when {
        imported?.tooLarge == true -> {
            NoxErrorDiagnostics.record(
                area = NoxErrorArea.BOOKMARK,
                code = "bookmark_import_too_large",
                detail = "Bookmark import exceeded the size limit",
            )
        }

        imported?.invalidFormat == true -> {
            NoxErrorDiagnostics.record(
                area = NoxErrorArea.BOOKMARK,
                code = "bookmark_import_invalid_format",
                detail = "Bookmark file did not match a supported format",
            )
        }
    }
}

/**
 * Reads and writes bookmark JSON snapshots for export and import.
 */
internal class BookmarksJsonHandler(
    private val application: Application,
    private val repository: NoxRepository,
    private val onToast: (String) -> Unit,
) {
    private fun message(
        @StringRes resId: Int,
        vararg args: Any,
    ): String =
        AppLanguage.localizedString(
            base = application,
            value = repository.settings.value.language,
            id = resId,
            args = args,
        )

    private fun plural(
        @PluralsRes resId: Int,
        quantity: Int,
        vararg args: Any,
    ): String =
        AppLanguage
            .wrap(
                base = application,
                value = repository.settings.value.language,
            ).resources
            .getQuantityString(resId, quantity, *args)

    /**
     * Writes the bookmarks snapshot to a uri as JSON or Netscape HTML, or returns null on failure.
     * @param context the context for the content resolver.
     * @param uri the destination uri.
     * @param html whether to write Netscape bookmark HTML instead of JSON.
     */
    public suspend fun writeBookmarksDocument(
        context: Context,
        uri: Uri,
        html: Boolean = false,
    ): Int? =
        withContext(Dispatchers.IO) {
            val result =
                runCatching {
                    val (data, count) = exportBookmarksSnapshot(html = html)
                    val stream =
                        checkNotNull(context.contentResolver.openOutputStream(uri)) {
                            "Tidak dapat membuka file tujuan."
                        }
                    stream.use { out ->
                        out.write(data.toByteArray(Charsets.UTF_8))
                        out.flush()
                    }
                    count
                }
            result.exceptionOrNull()?.let { failure ->
                recordFailure(area = NoxErrorArea.BOOKMARK, failure = failure, export = true)
            }
            result.getOrNull()
        }

    /** Returns the requested bookmark export document and its count. */
    private suspend fun exportBookmarksSnapshot(html: Boolean): Pair<String, Int> =
        if (html) {
            repository.exportBookmarksSnapshotHtml()
        } else {
            repository.exportBookmarksSnapshotJson()
        }

    /**
     * Reads plain text from a uri, or null when it cannot be read.
     * @param context the context for the content resolver.
     * @param uri the source uri.
     */
    public suspend fun readTextFromUri(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            val result =
                runCatching {
                    // SECURITY: bounded read - a huge or endless provider stream used to be
                    // buffered whole in the app heap before parsing.
                    context.contentResolver
                        .openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use {
                            stripUtf8Bom(readTextLimited(it, MAX_IMPORTED_TEXT_CHARS, "File impor"))
                        }
                }
            result.exceptionOrNull()?.let { failure ->
                recordFailure(area = NoxErrorArea.FILE_IO, failure = failure)
            }
            val raw = result.getOrNull()
            if (raw == null && result.isSuccess) {
                NoxErrorDiagnostics.record(
                    area = NoxErrorArea.FILE_IO,
                    code = "file_read_failed",
                    detail = "Input stream is null for $uri",
                )
            }
            raw
        }

    /**
     * Imports bookmark json text, or null when the text is blank.
     * @param raw the bookmark json text.
     */
    public suspend fun importBookmarksJsonText(raw: String?): BookmarkImportResult? =
        withContext(Dispatchers.IO) {
            importBookmarkJsonTextWith(raw = raw) { json ->
                repository.importBookmarksJson(json)
            }
        }

    /**
     * Shows the toast for a bookmark import result.
     * @param result the import result, may be null.
     */
    public fun showBookmarkImportResult(result: BookmarkImportResult?) {
        val toastMessage =
            when {
                result == null -> message(R.string.bookmarks_import_unreadable)
                result.tooLarge -> message(R.string.bookmarks_import_too_large)
                result.invalidFormat -> message(R.string.bookmarks_import_invalid_format)
                else -> message(R.string.msg_bookmark_import_complete, importSummary(result))
            }
        onToast(toastMessage)
    }

    private fun importSummary(result: BookmarkImportResult): String =
        listOfNotNull(
            plural(R.plurals.msg_bookmark_import_added, result.added, result.added),
            importCountPart(result.updatedTags, R.plurals.msg_bookmark_import_tags_updated),
            importCountPart(result.skippedDuplicates, R.plurals.msg_bookmark_import_duplicates_skipped),
            importCountPart(result.skippedInvalid, R.plurals.bookmarks_import_invalid_skipped),
            if (result.truncated) {
                message(R.string.bookmarks_import_truncated)
            } else {
                null
            },
        ).joinToString(", ")

    private fun importCountPart(
        count: Int,
        @PluralsRes resId: Int,
    ): String? =
        if (count > 0) {
            plural(resId, count, count)
        } else {
            null
        }
}
