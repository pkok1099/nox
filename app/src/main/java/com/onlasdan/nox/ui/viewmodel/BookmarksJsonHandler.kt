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
import com.onlasdan.nox.i18n.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Largest imported file (bookmark/password/backup text) accepted, in characters. */
private const val MAX_IMPORTED_TEXT_CHARS = 4 * 1024 * 1024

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
     * Writes the bookmarks snapshot json to a uri, or null on failure.
     * @param context the context for the content resolver.
     * @param uri the destination uri.
     */
    public suspend fun writeBookmarksJson(context: Context, uri: Uri): Int? =
        withContext(Dispatchers.IO) {
            runCatching {
                val (data, count) = repository.exportBookmarksSnapshotJson()
                val stream =
                    checkNotNull(context.contentResolver.openOutputStream(uri)) {
                        "Tidak dapat membuka file tujuan."
                    }
                stream.use { out ->
                    out.write(data.toByteArray(Charsets.UTF_8))
                    out.flush()
                }
                count
            }.getOrNull()
        }

    /**
     * Reads plain text from a uri, or null when it cannot be read.
     * @param context the context for the content resolver.
     * @param uri the source uri.
     */
    public suspend fun readTextFromUri(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                // SECURITY: bounded read - a huge or endless provider stream used to be
                // buffered whole in the app heap before parsing.
                context.contentResolver
                    .openInputStream(uri)
                    ?.bufferedReader()
                    ?.use { readTextLimited(it, MAX_IMPORTED_TEXT_CHARS, "File impor") }
            }.getOrNull()
        }

    /**
     * Imports bookmark json text, or null when the text is blank.
     * @param raw the bookmark json text.
     */
    public suspend fun importBookmarksJsonText(raw: String?): BookmarkImportResult? {
        if (raw.isNullOrBlank()) {
            return null
        }
        return withContext(Dispatchers.IO) {
            repository.importBookmarksJson(raw)
        }
    }

    /**
     * Shows the toast for a bookmark import result.
     * @param result the import result, may be null.
     */
    public fun showBookmarkImportResult(result: BookmarkImportResult?) {
        val toastMessage =
            when {
                result == null -> message(R.string.msg_bookmark_import_unreadable)
                result.invalidFormat -> message(R.string.msg_bookmark_import_invalid_format)
                else -> message(R.string.msg_bookmark_import_complete, importSummary(result))
            }
        onToast(toastMessage)
    }

    private fun importSummary(result: BookmarkImportResult): String =
        buildList {
            add(plural(R.plurals.msg_bookmark_import_added, result.added, result.added))
            if (result.updatedTags > 0) {
                add(
                    plural(
                        R.plurals.msg_bookmark_import_tags_updated,
                        result.updatedTags,
                        result.updatedTags,
                    ),
                )
            }
            if (result.skippedDuplicates > 0) {
                add(
                    plural(
                        R.plurals.msg_bookmark_import_duplicates_skipped,
                        result.skippedDuplicates,
                        result.skippedDuplicates,
                    ),
                )
            }
        }.joinToString(", ")
}
