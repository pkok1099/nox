@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import android.app.DownloadManager
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.DownloadEntity
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.local.tagList
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.components.ClearDataChecklist
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.components.NoxAddBookmarkDialog
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/** Duplicated string literals extracted as constants. */
private const val BOOKMARK_TAG_FAVORITES = "__favorites__"
private const val BOOKMARK_TAG_UNTAGGED = "__untagged__"

private const val EXPANDED_CHEVRON_ROTATION = 180f
private const val ONE_DAY_MS = 24L * 60L * 60L * 1000L
private const val DAYS_PER_WEEK = 7L

/**
 * Displays the bookmarks screen.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
public fun BookmarksScreen(
    bookmarks: List<BookmarkEntity>,
    onBack: () -> Unit,
    onOpenBookmark: (String, String) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onImportUri: (android.net.Uri) -> Unit,
    onExportUri: (android.net.Uri) -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    val selectedFilterState = remember { mutableStateOf<String?>(null) }
    val state =
        BookmarksScreenState(
            bookmarks = bookmarks,
            selectedFilter = selectedFilterState,
            editingTagBookmark = remember { mutableStateOf<BookmarkEntity?>(null) },
            showAddBookmarkDialog = remember { mutableStateOf(false) },
            splitMenuExpanded = remember { mutableStateOf(false) },
            tagCounts = rememberBookmarkTagCounts(bookmarks),
            filteredBookmarks = rememberFilteredBookmarks(bookmarks, selectedFilterState.value),
            importLauncher = rememberBookmarkImportLauncher(onImportUri),
            exportLauncher = rememberBookmarkExportLauncher(onExportUri),
            onBack = onBack,
            onOpenBookmark = onOpenBookmark,
            onDeleteBookmark = onDeleteBookmark,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        )
    BookmarksContent(state)
}

/**
 * Groups the bookmark tag editor dialog arguments.
 */
private data class BookmarkTagEditorDialogArgs(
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
private fun BookmarkTagEditorDialog(args: BookmarkTagEditorDialogArgs) {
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
        title = { Text("Tag bookmark") },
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
    onDeleteHistoryItem: (Long) -> Unit,
    onClearAllHistory: () -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    val ext = LocalExtendedFeatures.current
    val searchQuery = ext.state.historySearchQuery
    val displayedHistory =
        historyDisplayedHistory(history, searchQuery, ext.state.searchedHistory)
    val state =
        HistoryScreenState(
            history = history,
            searchQuery = searchQuery,
            displayedHistory = displayedHistory,
            groupedHistory = rememberGroupedHistory(displayedHistory),
            onBack = onBack,
            onOpenHistory = onOpenHistory,
            onDeleteHistoryItem = onDeleteHistoryItem,
            onClearAllHistory = onClearAllHistory,
            onQueryChange = ext.actions.onUpdateHistorySearchQuery,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        )
    HistoryContent(state)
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
    onDownloadClick: (DownloadEntity) -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    val state =
        DownloadsScreenState(
            downloads = downloads,
            settings = settings,
            onBack = onBack,
            onDownloadClick = onDownloadClick,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        )
    DownloadsContent(state)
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
private fun dataScreenColumnModifier(inSheet: Boolean, colors: NoxColors): Modifier =
    Modifier
        .fillMaxSize()
        .then(
            if (inSheet) {
                Modifier
            } else {
                Modifier
                    .background(colors.background)
                    .navigationBarsPadding()
            },
        )

/**
 * State shared by the bookmarks screen sections.
 */
private data class BookmarksScreenState(
    val bookmarks: List<BookmarkEntity>,
    val selectedFilter: MutableState<String?>,
    val editingTagBookmark: MutableState<BookmarkEntity?>,
    val showAddBookmarkDialog: MutableState<Boolean>,
    val splitMenuExpanded: MutableState<Boolean>,
    val tagCounts: List<Map.Entry<String, Int>>,
    val filteredBookmarks: List<BookmarkEntity>,
    val importLauncher: ActivityResultLauncher<Array<String>>,
    val exportLauncher: ActivityResultLauncher<String>,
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
        modifier = dataScreenColumnModifier(state.inSheet, colors),
    ) {
        NoxAdaptiveHeader(
            inSheet = state.inSheet,
            title = stringResource(R.string.bookmarks_title),
            onBack = state.onBack,
            onCloseSheet = state.onCloseSheet,
            trailing = { BookmarksTrailingActions(state) },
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
 * Remembers the bookmark export launcher.
 */
@Composable
private fun rememberBookmarkExportLauncher(onExportUri: (android.net.Uri) -> Unit): ActivityResultLauncher<String> =
    rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            onExportUri(uri)
        }
    }

/**
 * Launches the bookmark export with a timestamped file name.
 */
private fun launchBookmarkExport(exportLauncher: ActivityResultLauncher<String>) {
    val stamp =
        java.text
            .SimpleDateFormat("yyyyMMdd-HHmm", java.util.Locale.US)
            .format(java.util.Date())
    exportLauncher.launch("nox-bookmarks-$stamp.json")
}

/**
 * Displays the bookmark trailing actions.
 */
@Composable
private fun BookmarksTrailingActions(state: BookmarksScreenState) {
    Box {
        SplitButtonLayout(
            leadingButton = { BookmarksExportLeadingButton(state) },
            trailingButton = { BookmarksSplitMenuTrailingButton(state) },
        )
        BookmarksSplitMenu(state)
    }
}

/**
 * Displays the bookmark export leading button.
 */
@Composable
private fun BookmarksExportLeadingButton(state: BookmarksScreenState) {
    SplitButtonDefaults.TonalLeadingButton(
        onClick = { launchBookmarkExport(state.exportLauncher) },
        modifier = Modifier.testTag("bookmarks_export_button"),
    ) {
        Text(
            text = stringResource(R.string.action_export),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/**
 * Displays the bookmark split menu trailing button.
 */
@Composable
private fun BookmarksSplitMenuTrailingButton(state: BookmarksScreenState) {
    SplitButtonDefaults.TonalTrailingButton(
        checked = state.splitMenuExpanded.value,
        onCheckedChange = { state.splitMenuExpanded.value = it },
        modifier = bookmarkSplitMenuButtonModifier(state.splitMenuExpanded.value),
    ) {
        val rotation = bookmarkSplitChevronRotation(state.splitMenuExpanded.value)
        Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = null,
            modifier =
                Modifier
                    .size(SplitButtonDefaults.TrailingIconSize)
                    .graphicsLayer { rotationZ = rotation },
        )
    }
}

/**
 * Remembers the bookmark split chevron rotation.
 */
@Composable
private fun bookmarkSplitChevronRotation(expanded: Boolean): Float {
    val rotation by animateFloatAsState(
        targetValue =
            if (expanded) {
                EXPANDED_CHEVRON_ROTATION
            } else {
                0f
            },
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "bookmark_split_chevron",
    )
    return rotation
}

/**
 * Builds the bookmark split menu button modifier.
 */
private fun bookmarkSplitMenuButtonModifier(expanded: Boolean): Modifier =
    Modifier
        .semantics {
            stateDescription =
                if (expanded) {
                    "Expanded"
                } else {
                    "Collapsed"
                }
            contentDescription = "Opsi bookmark lainnya"
        }.testTag("bookmarks_split_menu_button")

/**
 * Displays the bookmark split menu.
 */
@Composable
private fun BookmarksSplitMenu(state: BookmarksScreenState) {
    DropdownMenu(
        expanded = state.splitMenuExpanded.value,
        onDismissRequest = { state.splitMenuExpanded.value = false },
    ) {
        BookmarksSplitMenuAddItem(state)
        BookmarksSplitMenuImportItem(state)
        BookmarksSplitMenuExportItem(state)
    }
}

/**
 * Displays the bookmark split menu add item.
 */
@Composable
private fun BookmarksSplitMenuAddItem(state: BookmarksScreenState) {
    DropdownMenuItem(
        text = { Text("Tambah URL favorit") },
        leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
        onClick = {
            state.splitMenuExpanded.value = false
            state.showAddBookmarkDialog.value = true
        },
        modifier = Modifier.testTag("bookmarks_add_manual_button"),
    )
}

/**
 * Displays the bookmark split menu import item.
 */
@Composable
private fun BookmarksSplitMenuImportItem(state: BookmarksScreenState) {
    DropdownMenuItem(
        text = { Text(stringResource(R.string.action_import)) },
        leadingIcon = { Icon(Icons.Outlined.Download, contentDescription = null) },
        onClick = {
            state.splitMenuExpanded.value = false
            state.importLauncher.launch(arrayOf("application/json", "text/*"))
        },
        modifier = Modifier.testTag("bookmarks_import_button"),
    )
}

/**
 * Displays the bookmark split menu export item.
 */
@Composable
private fun BookmarksSplitMenuExportItem(state: BookmarksScreenState) {
    DropdownMenuItem(
        text = { Text(stringResource(R.string.action_export)) },
        leadingIcon = { Icon(Icons.Outlined.Upload, contentDescription = null) },
        onClick = {
            state.splitMenuExpanded.value = false
            launchBookmarkExport(state.exportLauncher)
        },
    )
}

/**
 * Displays the bookmark tag filter bar.
 */
@Composable
private fun ColumnScope.BookmarksTagFilterBar(state: BookmarksScreenState) {
    val favoriteCount = remember(state.bookmarks) { state.bookmarks.count { it.isFavorite } }
    val untaggedCount = remember(state.bookmarks) { state.bookmarks.count { it.tagList().isEmpty() } }
    val showFilterBar = state.bookmarks.isNotEmpty() && (state.tagCounts.isNotEmpty() || favoriteCount > 0)
    if (!showFilterBar) {
        return
    }
    LazyRow(
        modifier = bookmarkTagFilterBarModifier(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        bookmarksFilterAllChip(state)
        bookmarksFilterFavoritesChip(favoriteCount, state)
        items(state.tagCounts, key = { it.key.lowercase() }, contentType = { "tag_chip" }) { (tag, count) ->
            BookmarksFilterTagChip(tag, count, state)
        }
        bookmarksFilterUntaggedChip(untaggedCount, state)
    }
}

/**
 * Returns the LazyRow modifier for the bookmark tag filter bar.
 */
private fun ColumnScope.bookmarkTagFilterBarModifier(): Modifier =
    Modifier
        .widthIn(max = 600.dp)
        .align(Alignment.CenterHorizontally)
        .fillMaxWidth()
        .testTag("bookmarks_tag_filter_bar")

/**
 * Displays the bookmark filter all chip.
 */
private fun LazyListScope.bookmarksFilterAllChip(state: BookmarksScreenState) {
    item {
        FilterChip(
            selected = state.selectedFilter.value == null,
            onClick = { state.selectedFilter.value = null },
            label = { Text("Semua (${state.bookmarks.size})") },
            modifier = Modifier.testTag("bookmark_filter_all"),
        )
    }
}

/**
 * Displays the bookmark filter favorites chip.
 */
private fun LazyListScope.bookmarksFilterFavoritesChip(favoriteCount: Int, state: BookmarksScreenState) {
    if (favoriteCount > 0) {
        item {
            FilterChip(
                selected = state.selectedFilter.value == BOOKMARK_TAG_FAVORITES,
                onClick = {
                    state.selectedFilter.value =
                        if (state.selectedFilter.value == BOOKMARK_TAG_FAVORITES) {
                            null
                        } else {
                            BOOKMARK_TAG_FAVORITES
                        }
                },
                label = { Text("Favorit ($favoriteCount)") },
                modifier = Modifier.testTag("bookmark_filter_favorites"),
            )
        }
    }
}

/**
 * Displays one bookmark filter tag chip.
 */
@Composable
private fun BookmarksFilterTagChip(
    tag: String,
    count: Int,
    state: BookmarksScreenState,
) {
    val isSelected = state.selectedFilter.value?.equals(tag, ignoreCase = true) == true
    FilterChip(
        selected = isSelected,
        onClick = {
            state.selectedFilter.value =
                if (isSelected) {
                    null
                } else {
                    tag
                }
        },
        label = { Text("#$tag ($count)") },
        modifier = Modifier.testTag("bookmark_filter_tag_${tag.lowercase()}"),
    )
}

/**
 * Displays the bookmark filter untagged chip.
 */
private fun LazyListScope.bookmarksFilterUntaggedChip(untaggedCount: Int, state: BookmarksScreenState) {
    if (state.tagCounts.isNotEmpty() && untaggedCount > 0) {
        item {
            FilterChip(
                selected = state.selectedFilter.value == BOOKMARK_TAG_UNTAGGED,
                onClick = {
                    state.selectedFilter.value =
                        if (state.selectedFilter.value == BOOKMARK_TAG_UNTAGGED) {
                            null
                        } else {
                            BOOKMARK_TAG_UNTAGGED
                        }
                },
                label = { Text("Tanpa tag ($untaggedCount)") },
                modifier = Modifier.testTag("bookmark_filter_untagged"),
            )
        }
    }
}

/**
 * Displays the bookmarks pull-to-refresh list.
 */
@Composable
private fun ColumnScope.BookmarksList(state: BookmarksScreenState) {
    val ext = LocalExtendedFeatures.current
    PullToRefreshBox(
        isRefreshing = ext.state.isRefreshingLocalData,
        onRefresh = { ext.actions.onRefreshLocalData("Bookmark") },
        modifier =
            Modifier
                .weight(1f)
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxWidth()
                .testTag("bookmarks_pull_refresh"),
    ) {
        BookmarksListContent(state)
    }
}

/**
 * Displays the bookmarks list content.
 */
@Composable
private fun BookmarksListContent(state: BookmarksScreenState) {
    LazyColumn(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
    ) {
        if (state.filteredBookmarks.isEmpty()) {
            item {
                BookmarksEmptyList(state)
            }
        } else {
            items(state.filteredBookmarks, key = { it.id }, contentType = { "bookmark_item" }) { bookmark ->
                BookmarksListItem(bookmark, state)
            }
        }
    }
}

/**
 * Displays the bookmarks empty state.
 */
@Composable
private fun BookmarksEmptyList(state: BookmarksScreenState) {
    val colors = LocalNoxColors.current
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = bookmarkEmptyTitleText(state.bookmarks.isEmpty()),
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
        )
        Text(
            text = bookmarkEmptyHintText(state.bookmarks.isEmpty()),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
        )
        BookmarksEmptyClearFilterButton(state)
    }
}

/**
 * Returns the bookmarks empty state title.
 */
private fun bookmarkEmptyTitleText(isEmpty: Boolean): String =
    if (isEmpty) {
        "Belum ada bookmark"
    } else {
        "Tidak ada bookmark di filter ini"
    }

/**
 * Returns the bookmarks empty state hint.
 */
private fun bookmarkEmptyHintText(isEmpty: Boolean): String =
    if (isEmpty) {
        "Simpan halaman lewat ikon bookmark atau Import JSON."
    } else {
        "Pilih filter lain atau tambahkan tag ke bookmark."
    }

/**
 * Displays the bookmarks empty state clear filter button.
 */
@Composable
private fun BookmarksEmptyClearFilterButton(state: BookmarksScreenState) {
    val colors = LocalNoxColors.current
    if (state.selectedFilter.value != null) {
        TextButton(onClick = { state.selectedFilter.value = null }) {
            Text("Tampilkan semua", color = colors.accentLabel)
        }
    }
}

/**
 * Displays one bookmark list item.
 */
@Composable
private fun BookmarksListItem(bookmark: BookmarkEntity, state: BookmarksScreenState) {
    val colors = LocalNoxColors.current
    val itemTags = bookmark.tagList()
    NoxRowItem(
        title = bookmark.title,
        subtitle = bookmarkItemSubtitle(bookmark, itemTags),
        leadingLetter = bookmark.title.firstOrNull()?.toString() ?: "B",
        onClick = { state.onOpenBookmark(bookmark.url, bookmark.title) },
        colors = colors,
        trailing = {
            BookmarksItemTrailing(bookmark, itemTags, state)
        },
    )
}

/**
 * Returns the subtitle of one bookmark list item.
 */
private fun bookmarkItemSubtitle(bookmark: BookmarkEntity, itemTags: List<String>): String =
    if (itemTags.isEmpty()) {
        bookmark.domain
    } else {
        "${bookmark.domain} · ${itemTags.joinToString(" ") { "#$it" }}"
    }

/**
 * Displays the trailing content of one bookmark list item.
 */
@Composable
private fun BookmarksItemTrailing(
    bookmark: BookmarkEntity,
    itemTags: List<String>,
    state: BookmarksScreenState,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        BookmarksFavoriteToggle(bookmark)
        BookmarksTagEditButton(bookmark, itemTags, state)
        BookmarksDeleteButton(bookmark, state)
    }
}

/**
 * Displays the favorite toggle of one bookmark list item.
 */
@Composable
private fun BookmarksFavoriteToggle(bookmark: BookmarkEntity) {
    val ext = LocalExtendedFeatures.current
    IconButton(
        onClick = {
            ext.actions.onToggleBookmarkFavorite(bookmark.id, !bookmark.isFavorite)
        },
        modifier =
            Modifier
                .size(44.dp)
                .testTag("bookmark_favorite_toggle_${bookmark.id}"),
    ) {
        BookmarksFavoriteStar(bookmark)
    }
}

/** The star icon of a bookmark favorite toggle, filled when the bookmark is a favorite. */
@Composable
private fun BookmarksFavoriteStar(bookmark: BookmarkEntity) {
    val colors = LocalNoxColors.current
    val starIcon = if (bookmark.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline
    val starDescription = if (bookmark.isFavorite) "Hapus dari favorit" else "Jadikan favorit"
    val starTint = if (bookmark.isFavorite) colors.accent else colors.muted
    Icon(
        imageVector = starIcon,
        contentDescription = starDescription,
        tint = starTint,
        modifier = Modifier.size(20.dp),
    )
}

/**
 * Displays the tag edit button of one bookmark list item.
 */
@Composable
private fun BookmarksTagEditButton(
    bookmark: BookmarkEntity,
    itemTags: List<String>,
    state: BookmarksScreenState,
) {
    val colors = LocalNoxColors.current
    IconButton(
        onClick = { state.editingTagBookmark.value = bookmark },
        modifier =
            Modifier
                .size(44.dp)
                .testTag("bookmark_edit_tags_button"),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.Label,
            contentDescription = "Edit tag bookmark",
            tint =
                if (itemTags.isNotEmpty()) {
                    colors.accentLabel
                } else {
                    colors.muted
                },
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * Displays the delete button of one bookmark list item.
 */
@Composable
private fun BookmarksDeleteButton(bookmark: BookmarkEntity, state: BookmarksScreenState) {
    val colors = LocalNoxColors.current
    IconButton(
        onClick = { state.onDeleteBookmark(bookmark.id) },
        modifier = Modifier.size(44.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.DeleteOutline,
            contentDescription = "Hapus bookmark",
            tint = colors.muted,
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * State shared by the bookmark tag editor sections.
 */
private data class BookmarkTagEditorState(
    val rawInput: String,
    val onRawInputChange: (String) -> Unit,
    val currentTags: List<String>,
    val suggestions: List<String>,
)

/**
 * Remembers the current bookmark tags for the given raw input.
 */
@Composable
private fun rememberBookmarkCurrentTags(rawInput: String): List<String> =
    remember(rawInput) {
        com.onlasdan.nox.data.local
            .normalizeBookmarkTags(rawInput.split(','))
    }

/**
 * Remembers the bookmark tag suggestions.
 */
@Composable
private fun rememberBookmarkTagSuggestions(existingTags: List<String>): List<String> =
    remember(existingTags) {
        val presets = listOf("Kerja", "Belajar", "Berita", "Referensi", "Hiburan", "Belanja")
        com.onlasdan.nox.data.local
            .normalizeBookmarkTags(existingTags + presets)
    }

/**
 * Displays the bookmark tag editor content.
 */
@Composable
private fun BookmarkTagEditorContent(bookmark: BookmarkEntity, editorState: BookmarkTagEditorState) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = bookmark.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
        )
        BookmarkTagInputField(editorState)
        Text(
            text = "Pilih cepat",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        BookmarkTagSuggestionChips(editorState)
    }
}

/**
 * Displays the bookmark tag input field.
 */
@Composable
private fun BookmarkTagInputField(editorState: BookmarkTagEditorState) {
    OutlinedTextField(
        value = editorState.rawInput,
        onValueChange = { editorState.onRawInputChange(it) },
        label = { Text("Pisahkan dengan koma") },
        placeholder = { Text("mis. Kerja, Referensi") },
        singleLine = false,
        maxLines = 3,
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("bookmark_tags_input"),
    )
}

/**
 * Displays the bookmark tag suggestion chips.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BookmarkTagSuggestionChips(editorState: BookmarkTagEditorState) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        editorState.suggestions.forEach { tag ->
            val active = editorState.currentTags.any { it.equals(tag, ignoreCase = true) }
            FilterChip(
                selected = active,
                onClick = {
                    val next =
                        if (active) {
                            editorState.currentTags.filterNot { it.equals(tag, ignoreCase = true) }
                        } else {
                            editorState.currentTags + tag
                        }
                    editorState.onRawInputChange(next.joinToString(", "))
                },
                label = { Text("#$tag") },
            )
        }
    }
}

/**
 * Displays the bookmark tag editor confirm button.
 */
@Composable
private fun BookmarkTagEditorConfirmButton(editorState: BookmarkTagEditorState, onSave: (List<String>) -> Unit) {
    TextButton(
        onClick = { onSave(editorState.currentTags) },
        modifier = Modifier.testTag("bookmark_tags_save_button"),
    ) {
        Text("Simpan")
    }
}

/**
 * Displays the bookmark tag editor dismiss button.
 */
@Composable
private fun BookmarkTagEditorDismissButton(onDismiss: () -> Unit) {
    TextButton(onClick = onDismiss) {
        Text("Batal")
    }
}

/**
 * State shared by the history screen sections.
 */
private data class HistoryScreenState(
    val history: List<HistoryEntity>,
    val searchQuery: String,
    val displayedHistory: List<HistoryEntity>,
    val groupedHistory: List<Pair<String, List<HistoryEntity>>>,
    val onBack: () -> Unit,
    val onOpenHistory: (String, String) -> Unit,
    val onDeleteHistoryItem: (Long) -> Unit,
    val onClearAllHistory: () -> Unit,
    val onQueryChange: (String) -> Unit,
    val inSheet: Boolean,
    val onCloseSheet: (() -> Unit)?,
)

/**
 * Displays the history screen content.
 */
@Composable
private fun HistoryContent(state: HistoryScreenState) {
    val colors = LocalNoxColors.current
    if (!state.inSheet) {
        BackHandler { state.onBack() }
    }
    Column(
        modifier = dataScreenColumnModifier(state.inSheet, colors),
    ) {
        NoxAdaptiveHeader(
            inSheet = state.inSheet,
            title = stringResource(R.string.history_title),
            onBack = state.onBack,
            onCloseSheet = state.onCloseSheet,
            trailing = { HistoryClearAction(state.onClearAllHistory) },
        )
        HistorySearchField(state.searchQuery, state.onQueryChange)
        HistoryList(state)
    }
}

/**
 * Returns the history list to display for the given search query.
 */
private fun historyDisplayedHistory(
    history: List<HistoryEntity>,
    searchQuery: String,
    searchedHistory: List<HistoryEntity>,
): List<HistoryEntity> =
    if (searchQuery.isBlank()) {
        history
    } else {
        searchedHistory
    }

/**
 * Returns the start of today, yesterday and last week for the given time.
 */
private fun historyDayStarts(now: Long): Triple<Long, Long, Long> {
    val oneDayMs = ONE_DAY_MS
    val cal =
        java.util.Calendar.getInstance().apply {
            timeInMillis = now
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
    val todayStart = cal.timeInMillis
    val yesterdayStart = todayStart - oneDayMs
    val lastWeekStart = todayStart - (DAYS_PER_WEEK * oneDayMs)
    return Triple(todayStart, yesterdayStart, lastWeekStart)
}

/**
 * Returns the history bucket label for the given visit time.
 */
private fun historyBucketLabel(visitedAt: Long, dayStarts: Triple<Long, Long, Long>): String =
    when {
        visitedAt >= dayStarts.first -> "Hari ini"
        visitedAt >= dayStarts.second -> "Kemarin"
        visitedAt >= dayStarts.third -> "7 hari terakhir"
        else -> "Lebih lama"
    }

/**
 * Remembers the history grouped by time bucket.
 */
@Composable
private fun rememberGroupedHistory(displayedHistory: List<HistoryEntity>): List<Pair<String, List<HistoryEntity>>> {
    val groupedHistory =
        remember(displayedHistory) {
            val now = System.currentTimeMillis()
            val dayStarts = historyDayStarts(now)

            val buckets = linkedMapOf<String, MutableList<HistoryEntity>>()
            for (item in displayedHistory) {
                val label = historyBucketLabel(item.visitedAt, dayStarts)
                buckets.getOrPut(label) { mutableListOf() }.add(item)
            }
            buckets.entries.map { it.key to it.value.toList() }
        }
    return groupedHistory
}

/**
 * Displays the history clear action.
 */
@Composable
private fun HistoryClearAction(onClearAllHistory: () -> Unit) {
    val colors = LocalNoxColors.current
    TextButton(
        onClick = onClearAllHistory,
        modifier = Modifier.testTag("history_clear_button"),
    ) {
        Text(
            text = stringResource(R.string.action_clear),
            color = colors.accentLabel,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * Displays the history search field.
 */
@Composable
private fun ColumnScope.HistorySearchField(searchQuery: String, onQueryChange: (String) -> Unit) {
    val colors = LocalNoxColors.current
    val onClearSearch = { onQueryChange("") }
    OutlinedTextField(
        value = searchQuery,
        onValueChange = onQueryChange,
        placeholder = { Text("Cari riwayat…", color = colors.muted) },
        leadingIcon = { HistorySearchLeadingIcon() },
        trailingIcon =
            if (searchQuery.isNotEmpty()) {
                { HistorySearchClearIcon(onClearSearch) }
            } else {
                null
            },
        singleLine = true,
        shape = RoundedCornerShape(4.dp),
        colors = historySearchFieldColors(colors),
        modifier = historySearchFieldModifier(),
    )
}

/**
 * Returns the modifier for the history search field.
 */
private fun ColumnScope.historySearchFieldModifier(): Modifier =
    Modifier
        .widthIn(max = 600.dp)
        .align(Alignment.CenterHorizontally)
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp)
        .testTag("history_search_input")

/**
 * Displays the history search leading icon.
 */
@Composable
private fun HistorySearchLeadingIcon() {
    val colors = LocalNoxColors.current
    Icon(
        imageVector = Icons.Outlined.Search,
        contentDescription = null,
        tint = colors.muted,
    )
}

/**
 * Displays the history search clear icon.
 */
@Composable
private fun HistorySearchClearIcon(onClearSearch: () -> Unit) {
    val colors = LocalNoxColors.current
    IconButton(
        onClick = onClearSearch,
        modifier = Modifier.testTag("history_search_clear"),
    ) {
        Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = stringResource(R.string.action_clear_search),
            tint = colors.muted,
        )
    }
}

/**
 * Returns the shared history search field colors.
 */
@Composable
private fun historySearchFieldColors(colors: NoxColors): TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.hairline,
        focusedContainerColor = colors.softSurface,
        unfocusedContainerColor = colors.softSurface,
        cursorColor = colors.accent,
    )

/**
 * Displays the history pull-to-refresh list.
 */
@Composable
private fun ColumnScope.HistoryList(state: HistoryScreenState) {
    val ext = LocalExtendedFeatures.current
    PullToRefreshBox(
        isRefreshing = ext.state.isRefreshingLocalData,
        onRefresh = { ext.actions.onRefreshLocalData("Riwayat") },
        modifier =
            Modifier
                .weight(1f)
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxWidth()
                .testTag("history_pull_refresh"),
    ) {
        HistoryListContent(state)
    }
}

/**
 * Displays the history list content.
 */
@Composable
private fun HistoryListContent(state: HistoryScreenState) {
    LazyColumn(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
    ) {
        if (state.displayedHistory.isEmpty()) {
            item {
                HistoryEmptyList(state)
            }
        } else {
            historyListSections(state)
        }
    }
}

/**
 * Displays the grouped history sections in the list.
 */
private fun LazyListScope.historyListSections(state: HistoryScreenState) {
    state.groupedHistory.forEach { (sectionLabel, entries) ->
        item(key = "section_$sectionLabel", contentType = "history_section") {
            HistorySectionHeader(sectionLabel, entries.size)
        }
        items(entries, key = { it.id }, contentType = { "history_item" }) { item ->
            HistoryListItem(item, state)
        }
    }
}

/**
 * Displays the history empty state.
 */
@Composable
private fun HistoryEmptyList(state: HistoryScreenState) {
    val colors = LocalNoxColors.current
    Column(
        modifier = historyEmptyColumnModifier(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = historyEmptyTitleText(state.history.isEmpty()),
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        Text(
            text = historyEmptyHintText(state.history.isEmpty(), state.searchQuery),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
            textAlign = TextAlign.Center,
        )
        HistoryEmptyClearButton(state)
    }
}

/**
 * Returns the column modifier for the history empty state.
 */
private fun historyEmptyColumnModifier(): Modifier =
    Modifier
        .fillMaxWidth()
        .padding(vertical = 48.dp)

/**
 * Returns the history empty state title.
 */
@Composable
private fun historyEmptyTitleText(isEmpty: Boolean): String =
    if (isEmpty) {
        stringResource(R.string.history_empty_title)
    } else {
        stringResource(R.string.history_no_results_title)
    }

/**
 * Returns the history empty state hint.
 */
@Composable
private fun historyEmptyHintText(isEmpty: Boolean, searchQuery: String): String =
    if (isEmpty) {
        stringResource(R.string.history_empty_hint)
    } else {
        stringResource(R.string.history_no_match, searchQuery.trim())
    }

/**
 * Displays the history empty state clear button.
 */
@Composable
private fun HistoryEmptyClearButton(state: HistoryScreenState) {
    val colors = LocalNoxColors.current
    val ext = LocalExtendedFeatures.current
    if (state.searchQuery.isNotBlank()) {
        TextButton(onClick = { ext.actions.onUpdateHistorySearchQuery("") }) {
            Text(stringResource(R.string.action_clear_search), color = colors.accentLabel)
        }
    }
}

/**
 * Displays one history section header.
 */
@Composable
private fun HistorySectionHeader(sectionLabel: String, count: Int) {
    val colors = LocalNoxColors.current
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = sectionLabel,
            style = MaterialTheme.typography.labelLarge,
            color = colors.muted,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelMedium,
            color = colors.muted,
        )
    }
}

/**
 * Displays one history list item.
 */
@Composable
private fun HistoryListItem(item: HistoryEntity, state: HistoryScreenState) {
    val colors = LocalNoxColors.current
    val cleanDisplayUrl = historyItemCleanUrl(item)
    val initial = historyItemInitial(item)
    NoxRowItem(
        title = item.title,
        subtitle = cleanDisplayUrl,
        leadingLetter = initial,
        onClick = { state.onOpenHistory(item.url, item.title) },
        colors = colors,
        modifier = Modifier.testTag("history_item_${item.id}"),
        trailing = {
            HistoryListItemTrailing(item, state)
        },
    )
}

/**
 * Returns the display URL of one history item.
 */
private fun historyItemCleanUrl(item: HistoryEntity): String =
    item.url
        .removePrefix("https://")
        .removePrefix("http://")
        .trimEnd('/')
        .ifBlank { item.domain }

/**
 * Returns the leading letter of one history item.
 */
private fun historyItemInitial(item: HistoryEntity): String =
    item.domain
        .removePrefix("www.")
        .firstOrNull()
        ?.uppercase()
        ?: "H"

/**
 * Displays the trailing content of one history list item.
 */
@Composable
private fun HistoryListItemTrailing(item: HistoryEntity, state: HistoryScreenState) {
    val colors = LocalNoxColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = UrlHelper.formatTimestamp(item.visitedAt),
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted,
        )
        IconButton(
            onClick = { state.onDeleteHistoryItem(item.id) },
            modifier =
                Modifier
                    .size(48.dp)
                    .testTag("history_delete_${item.id}"),
        ) {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = "Hapus entri",
                tint = colors.muted,
            )
        }
    }
}

/**
 * State shared by the downloads screen sections.
 */
private data class DownloadsScreenState(
    val downloads: List<DownloadEntity>,
    val settings: NoxSettings,
    val onBack: () -> Unit,
    val onDownloadClick: (DownloadEntity) -> Unit,
    val inSheet: Boolean,
    val onCloseSheet: (() -> Unit)?,
)

/**
 * Displays the downloads screen content.
 */
@Composable
private fun DownloadsContent(state: DownloadsScreenState) {
    val colors = LocalNoxColors.current
    if (!state.inSheet) {
        BackHandler { state.onBack() }
    }
    Column(
        modifier = dataScreenColumnModifier(state.inSheet, colors),
    ) {
        NoxAdaptiveHeader(
            inSheet = state.inSheet,
            title = stringResource(R.string.downloads_title),
            onBack = state.onBack,
            onCloseSheet = state.onCloseSheet,
            trailing = { DownloadsSysAction() },
        )
        DownloadsList(state)
    }
}

/**
 * Displays the downloads system action.
 */
@Composable
private fun DownloadsSysAction() {
    val colors = LocalNoxColors.current
    val context = LocalContext.current
    TextButton(
        onClick = {
            runCatching {
                val intent =
                    Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                context.startActivity(intent)
            }
        },
    ) {
        Text("Sistem", color = colors.accentLabel, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * Displays the downloads list.
 */
@Composable
private fun ColumnScope.DownloadsList(state: DownloadsScreenState) {
    val colors = LocalNoxColors.current
    Column(
        modifier =
            Modifier
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
    ) {
        Text(
            text = "Pengelola unduhan: ${state.settings.downloadManager} · Lokasi: ${state.settings.downloadLocation}",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        DownloadsRefreshList(state)
    }
}

/**
 * Displays the downloads pull-to-refresh list.
 */
@Composable
private fun ColumnScope.DownloadsRefreshList(state: DownloadsScreenState) {
    val ext = LocalExtendedFeatures.current
    PullToRefreshBox(
        isRefreshing = ext.state.isRefreshingLocalData,
        onRefresh = { ext.actions.onRefreshLocalData("Unduhan") },
        modifier =
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("downloads_pull_refresh"),
    ) {
        DownloadsListContent(state)
    }
}

/**
 * Displays the downloads list content.
 */
@Composable
private fun DownloadsListContent(state: DownloadsScreenState) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        if (state.downloads.isEmpty()) {
            item {
                DownloadsEmptyList()
            }
        } else {
            items(state.downloads, key = { it.id }, contentType = { "download_item" }) { dl ->
                DownloadsListItem(dl, state)
            }
        }
    }
}

/**
 * Displays the downloads empty state.
 */
@Composable
private fun DownloadsEmptyList() {
    val colors = LocalNoxColors.current
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "Belum ada unduhan",
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        Text(
            "File yang diunduh dari halaman web akan tampil di sini.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Displays one download list item.
 */
@Composable
private fun DownloadsListItem(dl: DownloadEntity, state: DownloadsScreenState) {
    val colors = LocalNoxColors.current
    NoxRowItem(
        title = dl.fileName,
        subtitle = UrlHelper.formatBytes(dl.sizeBytes),
        value = dl.status,
        leadingIcon = Icons.Outlined.Description,
        onClick = { state.onDownloadClick(dl) },
        colors = colors,
    )
}

/**
 * State shared by the clear data screen sections.
 */
private data class ClearDataScreenState(
    val selection: MutableState<ClearDataSelection>,
    val onBack: () -> Unit,
    val onConfirmClear: (ClearDataSelection) -> Unit,
    val inSheet: Boolean,
    val onCloseSheet: (() -> Unit)?,
)

/**
 * Displays the clear data screen content.
 */
@Composable
private fun ClearDataContent(state: ClearDataScreenState) {
    val colors = LocalNoxColors.current
    if (!state.inSheet) {
        BackHandler { state.onBack() }
    }
    Column(
        modifier = dataScreenColumnModifier(state.inSheet, colors),
    ) {
        NoxAdaptiveHeader(
            inSheet = state.inSheet,
            title = stringResource(R.string.clear_data_title),
            onBack = state.onBack,
            onCloseSheet = state.onCloseSheet,
        )
        ClearDataOptions(state)
    }
}

/**
 * Displays the clear data options.
 */
@Composable
private fun ColumnScope.ClearDataOptions(state: ClearDataScreenState) {
    val colors = LocalNoxColors.current
    Column(
        modifier = clearDataOptionsModifier(),
    ) {
        Text(
            text = "Pilih data yang akan dihapus dari perangkat ini.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        ClearDataChecklist(
            selection = state.selection.value,
            onUpdate = { state.selection.value = it },
        )
        Spacer(modifier = Modifier.height(16.dp))
        ClearDataButtons(state)
        Spacer(modifier = Modifier.height(24.dp))
    }
}

/**
 * Returns the column modifier for the clear data options.
 */
@Composable
private fun ColumnScope.clearDataOptionsModifier(): Modifier =
    Modifier
        .widthIn(max = 600.dp)
        .align(Alignment.CenterHorizontally)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp)

/**
 * Displays the clear data action buttons.
 */
@Composable
private fun ClearDataButtons(state: ClearDataScreenState) {
    val selection = state.selection.value
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ClearDataCancelButton(state.onBack)
        ClearDataConfirmButton(selection, state.onConfirmClear, state.onBack)
    }
}

/**
 * Displays the clear data cancel button.
 */
@Composable
private fun RowScope.ClearDataCancelButton(onBack: () -> Unit) {
    val colors = LocalNoxColors.current
    Button(
        onClick = onBack,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.softSurface,
                contentColor = colors.ink,
            ),
        shape = RoundedCornerShape(4.dp),
        modifier =
            Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("cleardata_cancel_button"),
    ) {
        Text("Batal", fontWeight = FontWeight.Bold)
    }
}

/**
 * Displays the clear data confirm button.
 */
@Composable
private fun RowScope.ClearDataConfirmButton(
    selection: ClearDataSelection,
    onConfirmClear: (ClearDataSelection) -> Unit,
    onBack: () -> Unit,
) {
    val colors = LocalNoxColors.current
    Button(
        onClick = {
            onConfirmClear(selection)
            onBack()
        },
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.accentDeep,
                contentColor = Color.White,
            ),
        shape = RoundedCornerShape(4.dp),
        modifier =
            Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("cleardata_ok_button"),
    ) {
        Text("OK", fontWeight = FontWeight.Bold)
    }
}
