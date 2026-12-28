@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.result.ActivityResultLauncher
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.DownloadEntity
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.local.tagList
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.theme.NoxColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Duplicated string literals extracted as constants. */
internal const val BOOKMARK_TAG_FAVORITES = "__favorites__"

internal const val BOOKMARK_TAG_UNTAGGED = "__untagged__"

internal const val EXPANDED_CHEVRON_ROTATION = 180f

internal const val ONE_DAY_MS = 24L * 60L * 60L * 1000L

internal const val DAYS_PER_WEEK = 7L

/**
 * Displays the bookmarks screen.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
public fun BookmarksScreen(
    bookmarks: List<BookmarkEntity>,
    onBack: () -> Unit,
    onOpenBookmark: (String, String) -> Unit,
    onDeleteBookmark: (Long) -> Unit = {},
    onImportUri: (android.net.Uri) -> Unit = {},
    onExportUri: (android.net.Uri) -> Unit = {},
    onExportHtmlUri: ((android.net.Uri) -> Unit)? = null,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    BookmarksScreenImpl(
        BookmarksScreenArgs(
            bookmarks = bookmarks,
            onBack = onBack,
            onOpenBookmark = onOpenBookmark,
            onDeleteBookmark = onDeleteBookmark,
            onImportUri = onImportUri,
            onExportUri = onExportUri,
            onExportHtmlUri = onExportHtmlUri,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        ),
    )
}

/**
 * Groups the bookmark tag editor dialog arguments.
 */
internal data class BookmarkTagEditorDialogArgs(
    val bookmark: BookmarkEntity,
    val existingTags: List<String>,
    val onDismiss: () -> Unit,
    val onSave: (List<String>) -> Unit,
)

/**
 * Displays the bookmark tag editor dialog.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BookmarkTagEditorDialog(args: BookmarkTagEditorDialogArgs) {
    var rawInput by remember(args.bookmark.id) { mutableStateOf(args.bookmark.tagList().joinToString(", ")) }
    val editorState =
        BookmarkTagEditorState(
            rawInput = rawInput,
            onRawInputChange = { rawInput = it },
            currentTags = rememberBookmarkCurrentTags(rawInput),
            suggestions = rememberBookmarkTagSuggestions(args.existingTags),
        )
    AlertDialog(
        onDismissRequest = args.onDismiss,
        title = { Text(stringResource(R.string.data_bookmark_tag_editor_title)) },
        text = {
            BookmarkTagEditorContent(args.bookmark, editorState)
        },
        confirmButton = { BookmarkTagEditorConfirmButton(editorState, args.onSave) },
        dismissButton = { BookmarkTagEditorDismissButton(args.onDismiss) },
    )
}

/**
 * Displays the history screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun HistoryScreen(
    history: List<HistoryEntity>,
    onBack: () -> Unit,
    onOpenHistory: (String, String) -> Unit,
    onDeleteHistoryItem: (Long) -> Unit = {},
    onClearAllHistory: () -> Unit = {},
    onExportHistoryJsonUri: ((android.net.Uri) -> Unit)? = null,
    onExportHistoryCsvUri: ((android.net.Uri) -> Unit)? = null,
    onImportHistoryUri: ((android.net.Uri) -> Unit)? = null,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    HistoryScreenImpl(
        HistoryScreenArgs(
            history = history,
            onBack = onBack,
            onOpenHistory = onOpenHistory,
            onDeleteHistoryItem = onDeleteHistoryItem,
            onClearAllHistory = onClearAllHistory,
            onExportHistoryJsonUri = onExportHistoryJsonUri,
            onExportHistoryCsvUri = onExportHistoryCsvUri,
            onImportHistoryUri = onImportHistoryUri,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        ),
    )
}

/**
 * Displays the downloads screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun DownloadsScreen(
    downloads: List<DownloadEntity>,
    settings: NoxSettings,
    onBack: () -> Unit,
    onDownloadClick: (DownloadEntity) -> Unit = {},
    onCopyDownloadUrl: (DownloadEntity) -> Unit = {},
    onRetryDownload: (DownloadEntity) -> Unit = {},
    onDeleteDownload: (DownloadEntity) -> Unit = {},
    onClearDownloads: () -> Unit = {},
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    DownloadsScreenImpl(
        DownloadsScreenArgs(
            downloads = downloads,
            settings = settings,
            onBack = onBack,
            onDownloadClick = onDownloadClick,
            onCopyDownloadUrl = onCopyDownloadUrl,
            onRetryDownload = onRetryDownload,
            onDeleteDownload = onDeleteDownload,
            onClearDownloads = onClearDownloads,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        ),
    )
}

/**
 * Displays the clear data screen.
 */
@Composable
public fun ClearDataScreen(
    initialSelection: ClearDataSelection,
    onBack: () -> Unit,
    onConfirmClear: (ClearDataSelection) -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    val selectionState = remember { mutableStateOf(initialSelection) }
    val state =
        ClearDataScreenState(
            selection = selectionState,
            onBack = onBack,
            onConfirmClear = onConfirmClear,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        )
    ClearDataContent(state)
}

/**
 * Builds the data screen outer column modifier.
 */
internal fun Modifier.dataScreenColumnModifier(inSheet: Boolean, colors: NoxColors): Modifier =
    if (inSheet) {
        fillMaxSize()
    } else {
        fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding()
    }

/**
 * Launches a `CreateDocument` destination with a timestamped file name.
 */
internal fun launchTimestampedDocument(
    launcher: ActivityResultLauncher<String>,
    prefix: String,
    extension: String,
) {
    val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
    launcher.launch("$prefix-$stamp.$extension")
}
