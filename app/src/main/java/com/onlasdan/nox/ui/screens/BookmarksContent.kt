@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.tagList
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.components.NoxAddBookmarkDialog
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Arguments of [BookmarksScreen]. */
internal data class BookmarksScreenArgs(
    val bookmarks: List<BookmarkEntity>,
    val onBack: () -> Unit,
    val onOpenBookmark: (String, String) -> Unit,
    val onDeleteBookmark: (Long) -> Unit,
    val onImportUri: (android.net.Uri) -> Unit,
    val onExportUri: (android.net.Uri) -> Unit,
    val onExportHtmlUri: ((android.net.Uri) -> Unit)? = null,
    val inSheet: Boolean = false,
    val onCloseSheet: (() -> Unit)? = null,
)

/** Implementation of [BookmarksScreen]. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun BookmarksScreenImpl(args: BookmarksScreenArgs) {
    val selectedFilterState = remember { mutableStateOf<String?>(null) }
    val exportLaunchers = rememberBookmarkExportLaunchers(args.onExportUri, args.onExportHtmlUri)
    val state =
        BookmarksScreenState(
            bookmarks = args.bookmarks,
            selectedFilter = selectedFilterState,
            editingTagBookmark = remember { mutableStateOf<BookmarkEntity?>(null) },
            showAddBookmarkDialog = remember { mutableStateOf(false) },
            splitMenuExpanded = remember { mutableStateOf(false) },
            tagCounts = rememberBookmarkTagCounts(args.bookmarks),
            filteredBookmarks = rememberFilteredBookmarks(args.bookmarks, selectedFilterState.value),
            importLauncher = rememberBookmarkImportLauncher(args.onImportUri),
            exportLauncher = exportLaunchers.json,
            htmlExportLauncher = exportLaunchers.html,
            showHtmlExport = args.onExportHtmlUri != null,
            onBack = args.onBack,
            onOpenBookmark = args.onOpenBookmark,
            onDeleteBookmark = args.onDeleteBookmark,
            inSheet = args.inSheet,
            onCloseSheet = args.onCloseSheet,
        )
    BookmarksContent(state)
}

/** Launchers for the JSON and HTML bookmark export documents. */
internal data class BookmarkExportLaunchers(
    val json: ActivityResultLauncher<String>,
    val html: ActivityResultLauncher<String>,
)

/**
 * State shared by the bookmarks screen sections.
 */
internal data class BookmarksScreenState(
    val bookmarks: List<BookmarkEntity>,
    val selectedFilter: MutableState<String?>,
    val editingTagBookmark: MutableState<BookmarkEntity?>,
    val showAddBookmarkDialog: MutableState<Boolean>,
    val splitMenuExpanded: MutableState<Boolean>,
    val tagCounts: List<Map.Entry<String, Int>>,
    val filteredBookmarks: List<BookmarkEntity>,
    val importLauncher: ActivityResultLauncher<Array<String>>,
    val exportLauncher: ActivityResultLauncher<String>,
    val htmlExportLauncher: ActivityResultLauncher<String>,
    val showHtmlExport: Boolean,
    val onBack: () -> Unit,
    val onOpenBookmark: (String, String) -> Unit,
    val onDeleteBookmark: (Long) -> Unit,
    val inSheet: Boolean,
    val onCloseSheet: (() -> Unit)?,
)

/**
 * Displays the bookmarks screen content.
 */
@Composable
private fun BookmarksContent(state: BookmarksScreenState) {
    val colors = LocalNoxColors.current
    if (!state.inSheet) {
        BackHandler { state.onBack() }
    }
    Column(
        modifier = Modifier.dataScreenColumnModifier(state.inSheet, colors),
    ) {
        NoxAdaptiveHeader(
            inSheet = state.inSheet,
            title = stringResource(R.string.bookmarks_title),
            onBack = state.onBack,
            onCloseSheet = state.onCloseSheet,
            content = { BookmarksTrailingActions(state) },
        )
        BookmarksTagFilterBar(state)
        BookmarksList(state)
    }
    BookmarksDialogs(state)
}

/**
 * Displays the bookmark dialogs.
 */
@Composable
private fun BookmarksDialogs(state: BookmarksScreenState) {
    val ext = LocalExtendedFeatures.current
    val allKnownTags = remember(state.tagCounts) { state.tagCounts.map { it.key } }
    BookmarksAddBookmarkDialog(state)
    state.editingTagBookmark.value?.let { target ->
        BookmarkTagEditorDialog(
            BookmarkTagEditorDialogArgs(
                bookmark = target,
                existingTags = allKnownTags,
                onDismiss = { state.editingTagBookmark.value = null },
                onSave = { updatedTags ->
                    ext.actions.onUpdateBookmarkTags(target.id, updatedTags)
                    state.editingTagBookmark.value = null
                },
            ),
        )
    }
}

/**
 * Shows the add-bookmark dialog when the add-bookmark flag is set.
 */
@Composable
private fun BookmarksAddBookmarkDialog(state: BookmarksScreenState) {
    val ext = LocalExtendedFeatures.current
    if (state.showAddBookmarkDialog.value) {
        NoxAddBookmarkDialog(
            defaultFavorite = state.selectedFilter.value == BOOKMARK_TAG_FAVORITES,
            onDismiss = { state.showAddBookmarkDialog.value = false },
            onSave = { title, url, isFav ->
                ext.actions.onSaveManualBookmark(title, url, isFav)
                state.showAddBookmarkDialog.value = false
            },
        )
    }
}

/**
 * Remembers the bookmark tag counts sorted by tag.
 */
@Composable
private fun rememberBookmarkTagCounts(bookmarks: List<BookmarkEntity>): List<Map.Entry<String, Int>> =
    remember(bookmarks) {
        val counts = linkedMapOf<String, Int>()
        val canonical = linkedMapOf<String, String>()
        bookmarks.forEach { b ->
            b.tagList().forEach { tag ->
                val key = tag.lowercase()
                val label = canonical.getOrPut(key) { tag }
                counts[label] = (counts[label] ?: 0) + 1
            }
        }
        counts.entries.sortedBy { it.key.lowercase() }
    }

/**
 * Remembers the filtered bookmarks for the given filter.
 */
@Composable
private fun rememberFilteredBookmarks(bookmarks: List<BookmarkEntity>, selectedFilter: String?): List<BookmarkEntity> =
    remember(bookmarks, selectedFilter) {
        when (val f = selectedFilter) {
            null -> bookmarks
            BOOKMARK_TAG_FAVORITES -> bookmarks.filter { it.isFavorite }
            BOOKMARK_TAG_UNTAGGED -> bookmarks.filter { it.tagList().isEmpty() }
            else -> bookmarks.filter { b -> b.tagList().any { it.equals(f, ignoreCase = true) } }
        }
    }

/**
 * Remembers the bookmark import launcher.
 */
@Composable
private fun rememberBookmarkImportLauncher(
    onImportUri: (android.net.Uri) -> Unit,
): ActivityResultLauncher<Array<String>> =
    rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onImportUri(uri)
        }
    }

/**
 * Remembers the bookmark export launchers, registering both even when HTML export is hidden.
 */
@Composable
private fun rememberBookmarkExportLaunchers(
    onExportUri: (android.net.Uri) -> Unit,
    onExportHtmlUri: ((android.net.Uri) -> Unit)?,
): BookmarkExportLaunchers {
    val jsonLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/json"),
        ) { uri ->
            if (uri != null) {
                onExportUri(uri)
            }
        }
    val htmlLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("text/html"),
        ) { uri ->
            if (uri != null) {
                onExportHtmlUri?.invoke(uri)
            }
        }
    return BookmarkExportLaunchers(json = jsonLauncher, html = htmlLauncher)
}

/**
 * Launches the JSON bookmark export with a timestamped file name.
 */
internal fun launchBookmarkExport(exportLauncher: ActivityResultLauncher<String>) {
    launchTimestampedDocument(launcher = exportLauncher, prefix = "nox-bookmarks", extension = "json")
}
