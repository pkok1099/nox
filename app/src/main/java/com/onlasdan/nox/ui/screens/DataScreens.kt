@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import android.app.DownloadManager
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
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
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.components.ClearDataChecklist
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.components.NoxAddBookmarkDialog
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors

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
    val colors = LocalNoxColors.current
    val ext = LocalExtendedFeatures.current
    if (!inSheet) {
        BackHandler { onBack() }
    }

    var selectedFilter by remember { mutableStateOf<String?>(null) }
    var editingTagBookmark by remember { mutableStateOf<BookmarkEntity?>(null) }
    var showAddBookmarkDialog by remember { mutableStateOf(false) }

    val tagCounts =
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
    val allKnownTags = remember(tagCounts) { tagCounts.map { it.key } }
    val favoriteCount = remember(bookmarks) { bookmarks.count { it.isFavorite } }
    val untaggedCount = remember(bookmarks) { bookmarks.count { it.tagList().isEmpty() } }

    val filteredBookmarks =
        remember(bookmarks, selectedFilter) {
            when (val f = selectedFilter) {
                null -> bookmarks
                "__favorites__" -> bookmarks.filter { it.isFavorite }
                "__untagged__" -> bookmarks.filter { it.tagList().isEmpty() }
                else -> bookmarks.filter { b -> b.tagList().any { it.equals(f, ignoreCase = true) } }
            }
        }

    val importLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri ->
            if (uri != null) {
                onImportUri(uri)
            }
        }
    val exportLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/json"),
        ) { uri ->
            if (uri != null) {
                onExportUri(uri)
            }
        }

    var splitMenuExpanded by remember { mutableStateOf(false) }
    /**
     * The launch export of the .
     */
    val launchExport: () -> Unit = {
        val stamp =
            java.text
                .SimpleDateFormat("yyyyMMdd-HHmm", java.util.Locale.US)
                .format(java.util.Date())
        exportLauncher.launch("nox-bookmarks-$stamp.json")
    }
    /**
     * The trailing actions of the .
     */
    val trailingActions: @Composable () -> Unit = {
        Box {
            SplitButtonLayout(
                leadingButton = {
                    SplitButtonDefaults.TonalLeadingButton(
                        onClick = launchExport,
                        modifier = Modifier.testTag("bookmarks_export_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_export),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                },
                trailingButton = {
                    SplitButtonDefaults.TonalTrailingButton(
                        checked = splitMenuExpanded,
                        onCheckedChange = { splitMenuExpanded = it },
                        modifier =
                            Modifier
                                .semantics {
                                    stateDescription =
                                        if (splitMenuExpanded) {
                                            "Expanded"
                                        } else {
                                            "Collapsed"
                                        }
                                    contentDescription = "Opsi bookmark lainnya"
                                }.testTag("bookmarks_split_menu_button"),
                    ) {
                        val rotation by animateFloatAsState(
                            targetValue =
                                if (splitMenuExpanded) {
                                    EXPANDED_CHEVRON_ROTATION
                                } else {
                                    0f
                                },
                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            label = "bookmark_split_chevron",
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            modifier =
                                Modifier
                                    .size(SplitButtonDefaults.TrailingIconSize)
                                    .graphicsLayer { rotationZ = rotation },
                        )
                    }
                },
            )
            DropdownMenu(
                expanded = splitMenuExpanded,
                onDismissRequest = { splitMenuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text("Tambah URL favorit") },
                    leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                    onClick = {
                        splitMenuExpanded = false
                        showAddBookmarkDialog = true
                    },
                    modifier = Modifier.testTag("bookmarks_add_manual_button"),
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_import)) },
                    leadingIcon = { Icon(Icons.Outlined.Download, contentDescription = null) },
                    onClick = {
                        splitMenuExpanded = false
                        importLauncher.launch(arrayOf("application/json", "text/*"))
                    },
                    modifier = Modifier.testTag("bookmarks_import_button"),
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_export)) },
                    leadingIcon = { Icon(Icons.Outlined.Upload, contentDescription = null) },
                    onClick = {
                        splitMenuExpanded = false
                        launchExport()
                    },
                )
            }
        }
    }

    Column(
        modifier =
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
                ),
    ) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = stringResource(R.string.bookmarks_title),
            onBack = onBack,
            onCloseSheet = onCloseSheet,
            trailing = trailingActions,
        )

        if (bookmarks.isNotEmpty() && (tagCounts.isNotEmpty() || favoriteCount > 0)) {
            LazyRow(
                modifier =
                    Modifier
                        .widthIn(max = 600.dp)
                        .align(Alignment.CenterHorizontally)
                        .fillMaxWidth()
                        .testTag("bookmarks_tag_filter_bar"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null },
                        label = { Text("Semua (${bookmarks.size})") },
                        modifier = Modifier.testTag("bookmark_filter_all"),
                    )
                }
                if (favoriteCount > 0) {
                    item {
                        FilterChip(
                            selected = selectedFilter == "__favorites__",
                            onClick = {
                                selectedFilter =
                                    if (selectedFilter == "__favorites__") {
                                        null
                                    } else {
                                        "__favorites__"
                                    }
                            },
                            label = { Text("Favorit ($favoriteCount)") },
                            modifier = Modifier.testTag("bookmark_filter_favorites"),
                        )
                    }
                }
                items(tagCounts, key = { it.key.lowercase() }, contentType = { "tag_chip" }) { (tag, count) ->
                    val isSelected = selectedFilter?.equals(tag, ignoreCase = true) == true
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedFilter =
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
                if (tagCounts.isNotEmpty() && untaggedCount > 0) {
                    item {
                        FilterChip(
                            selected = selectedFilter == "__untagged__",
                            onClick = {
                                selectedFilter =
                                    if (selectedFilter == "__untagged__") {
                                        null
                                    } else {
                                        "__untagged__"
                                    }
                            },
                            label = { Text("Tanpa tag ($untaggedCount)") },
                            modifier = Modifier.testTag("bookmark_filter_untagged"),
                        )
                    }
                }
            }
        }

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
            LazyColumn(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
            ) {
                if (filteredBookmarks.isEmpty()) {
                    item {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text =
                                    if (bookmarks.isEmpty()) {
                                        "Belum ada bookmark"
                                    } else {
                                        "Tidak ada bookmark di filter ini"
                                    },
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.ink,
                            )
                            Text(
                                text =
                                    if (bookmarks.isEmpty()) {
                                        "Simpan halaman lewat ikon bookmark atau Import JSON."
                                    } else {
                                        "Pilih filter lain atau tambahkan tag ke bookmark."
                                    },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.muted,
                            )
                            if (selectedFilter != null) {
                                TextButton(onClick = { selectedFilter = null }) {
                                    Text("Tampilkan semua", color = colors.accentLabel)
                                }
                            }
                        }
                    }
                } else {
                    items(filteredBookmarks, key = { it.id }, contentType = { "bookmark_item" }) { bookmark ->
                        val itemTags = bookmark.tagList()
                        Column(modifier = Modifier.fillMaxWidth()) {
                            NoxRowItem(
                                title = bookmark.title,
                                subtitle =
                                    if (itemTags.isEmpty()) {
                                        bookmark.domain
                                    } else {
                                        "${bookmark.domain} · ${itemTags.joinToString(" ") { "#$it" }}"
                                    },
                                leadingLetter = bookmark.title.firstOrNull()?.toString() ?: "B",
                                onClick = { onOpenBookmark(bookmark.url, bookmark.title) },
                                colors = colors,
                                trailing = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                ext.actions.onToggleBookmarkFavorite(bookmark.id, !bookmark.isFavorite)
                                            },
                                            modifier =
                                                Modifier
                                                    .size(44.dp)
                                                    .testTag("bookmark_favorite_toggle_${bookmark.id}"),
                                        ) {
                                            Icon(
                                                imageVector =
                                                    if (bookmark.isFavorite) {
                                                        Icons.Filled.Star
                                                    } else {
                                                        Icons.Outlined.StarOutline
                                                    },
                                                contentDescription =
                                                    if (bookmark.isFavorite) {
                                                        "Hapus dari favorit"
                                                    } else {
                                                        "Jadikan favorit"
                                                    },
                                                tint =
                                                    if (bookmark.isFavorite) {
                                                        colors.accent
                                                    } else {
                                                        colors.muted
                                                    },
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = { editingTagBookmark = bookmark },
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
                                        IconButton(
                                            onClick = { onDeleteBookmark(bookmark.id) },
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
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddBookmarkDialog) {
        NoxAddBookmarkDialog(
            defaultFavorite = selectedFilter == "__favorites__",
            onDismiss = { showAddBookmarkDialog = false },
            onSave = { title, url, isFav ->
                ext.actions.onSaveManualBookmark(title, url, isFav)
                showAddBookmarkDialog = false
            },
        )
    }

    editingTagBookmark?.let { target ->
        BookmarkTagEditorDialog(
            bookmark = target,
            existingTags = allKnownTags,
            onDismiss = { editingTagBookmark = null },
            onSave = { updatedTags ->
                ext.actions.onUpdateBookmarkTags(target.id, updatedTags)
                editingTagBookmark = null
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BookmarkTagEditorDialog(
    bookmark: BookmarkEntity,
    existingTags: List<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit,
) {
    var rawInput by remember(bookmark.id) { mutableStateOf(bookmark.tagList().joinToString(", ")) }
    val currentTags =
        remember(rawInput) {
            com.onlasdan.nox.data.local
                .normalizeBookmarkTags(rawInput.split(','))
        }
    val suggestions =
        remember(existingTags) {
            val presets = listOf("Kerja", "Belajar", "Berita", "Referensi", "Hiburan", "Belanja")
            com.onlasdan.nox.data.local
                .normalizeBookmarkTags(existingTags + presets)
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tag bookmark") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = bookmark.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                )
                OutlinedTextField(
                    value = rawInput,
                    onValueChange = { rawInput = it },
                    label = { Text("Pisahkan dengan koma") },
                    placeholder = { Text("mis. Kerja, Referensi") },
                    singleLine = false,
                    maxLines = 3,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .testTag("bookmark_tags_input"),
                )
                Text(
                    text = "Pilih cepat",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    suggestions.forEach { tag ->
                        val active = currentTags.any { it.equals(tag, ignoreCase = true) }
                        FilterChip(
                            selected = active,
                            onClick = {
                                val next =
                                    if (active) {
                                        currentTags.filterNot { it.equals(tag, ignoreCase = true) }
                                    } else {
                                        currentTags + tag
                                    }
                                rawInput = next.joinToString(", ")
                            },
                            label = { Text("#$tag") },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(currentTags) },
                modifier = Modifier.testTag("bookmark_tags_save_button"),
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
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
    val colors = LocalNoxColors.current
    val ext = LocalExtendedFeatures.current
    if (!inSheet) {
        BackHandler { onBack() }
    }

    val searchQuery = ext.state.historySearchQuery
    val displayedHistory =
        if (searchQuery.isBlank()) {
            history
        } else {
            ext.state.searchedHistory
        }

    val groupedHistory =
        remember(displayedHistory) {
            val now = System.currentTimeMillis()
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

            val buckets = linkedMapOf<String, MutableList<HistoryEntity>>()
            for (item in displayedHistory) {
                val label =
                    when {
                        item.visitedAt >= todayStart -> "Hari ini"
                        item.visitedAt >= yesterdayStart -> "Kemarin"
                        item.visitedAt >= lastWeekStart -> "7 hari terakhir"
                        else -> "Lebih lama"
                    }
                buckets.getOrPut(label) { mutableListOf() }.add(item)
            }
            buckets.entries.map { it.key to it.value.toList() }
        }

    /**
     * The clear action of the .
     */
    val clearAction: @Composable () -> Unit = {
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

    Column(
        modifier =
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
                ),
    ) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = stringResource(R.string.history_title),
            onBack = onBack,
            onCloseSheet = onCloseSheet,
            trailing = clearAction,
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = ext.actions.onUpdateHistorySearchQuery,
            placeholder = { Text("Cari riwayat…", color = colors.muted) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = colors.muted,
                )
            },
            trailingIcon =
                if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { ext.actions.onUpdateHistorySearchQuery("") },
                            modifier = Modifier.testTag("history_search_clear"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.action_clear_search),
                                tint = colors.muted,
                            )
                        }
                    }
                } else {
                    null
                },
            singleLine = true,
            shape = RoundedCornerShape(4.dp),
            colors =
                OutlinedTextFieldDefaults.colors(
                    focusedTextColor = colors.ink,
                    unfocusedTextColor = colors.ink,
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.hairline,
                    focusedContainerColor = colors.softSurface,
                    unfocusedContainerColor = colors.softSurface,
                    cursorColor = colors.accent,
                ),
            modifier =
                Modifier
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("history_search_input"),
        )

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
            LazyColumn(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
            ) {
                if (displayedHistory.isEmpty()) {
                    item {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text =
                                    if (history.isEmpty()) {
                                        stringResource(
                                            R.string.history_empty_title,
                                        )
                                    } else {
                                        stringResource(R.string.history_no_results_title)
                                    },
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.ink,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text =
                                    if (history.isEmpty()) {
                                        stringResource(R.string.history_empty_hint)
                                    } else {
                                        stringResource(R.string.history_no_match, searchQuery.trim())
                                    },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.muted,
                                textAlign = TextAlign.Center,
                            )
                            if (searchQuery.isNotBlank()) {
                                TextButton(onClick = { ext.actions.onUpdateHistorySearchQuery("") }) {
                                    Text(stringResource(R.string.action_clear_search), color = colors.accentLabel)
                                }
                            }
                        }
                    }
                } else {
                    groupedHistory.forEach { (sectionLabel, entries) ->
                        item(key = "section_$sectionLabel", contentType = "history_section") {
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
                                    text = "${entries.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.muted,
                                )
                            }
                        }
                        items(entries, key = { it.id }, contentType = { "history_item" }) { item ->
                            val cleanDisplayUrl =
                                item.url
                                    .removePrefix("https://")
                                    .removePrefix("http://")
                                    .trimEnd('/')
                                    .ifBlank { item.domain }
                            val initial =
                                item.domain
                                    .removePrefix("www.")
                                    .firstOrNull()
                                    ?.uppercase()
                                    ?: "H"
                            NoxRowItem(
                                title = item.title,
                                subtitle = cleanDisplayUrl,
                                leadingLetter = initial,
                                onClick = { onOpenHistory(item.url, item.title) },
                                colors = colors,
                                modifier = Modifier.testTag("history_item_${item.id}"),
                                trailing = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = UrlHelper.formatTimestamp(item.visitedAt),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.muted,
                                        )
                                        IconButton(
                                            onClick = { onDeleteHistoryItem(item.id) },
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
                                },
                            )
                        }
                    }
                }
            }
        }
    }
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
    val colors = LocalNoxColors.current
    val ext = LocalExtendedFeatures.current
    val context = LocalContext.current
    if (!inSheet) {
        BackHandler { onBack() }
    }

    /**
     * The sys action of the .
     */
    val sysAction: @Composable () -> Unit = {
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

    Column(
        modifier =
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
                ),
    ) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = stringResource(R.string.downloads_title),
            onBack = onBack,
            onCloseSheet = onCloseSheet,
            trailing = sysAction,
        )

        Column(
            modifier =
                Modifier
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
        ) {
            Text(
                text = "Pengelola unduhan: ${settings.downloadManager} · Lokasi: ${settings.downloadLocation}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            PullToRefreshBox(
                isRefreshing = ext.state.isRefreshingLocalData,
                onRefresh = { ext.actions.onRefreshLocalData("Unduhan") },
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("downloads_pull_refresh"),
            ) {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    if (downloads.isEmpty()) {
                        item {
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
                    } else {
                        items(downloads, key = { it.id }, contentType = { "download_item" }) { dl ->
                            NoxRowItem(
                                title = dl.fileName,
                                subtitle = UrlHelper.formatBytes(dl.sizeBytes),
                                value = dl.status,
                                leadingIcon = Icons.Outlined.Description,
                                onClick = { onDownloadClick(dl) },
                                colors = colors,
                            )
                        }
                    }
                }
            }
        }
    }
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
    val colors = LocalNoxColors.current
    var selection by remember { mutableStateOf(initialSelection) }
    if (!inSheet) {
        BackHandler { onBack() }
    }

    Column(
        modifier =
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
                ),
    ) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = stringResource(R.string.clear_data_title),
            onBack = onBack,
            onCloseSheet = onCloseSheet,
        )
        Column(
            modifier =
                Modifier
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
        ) {
            Text(
                text = "Pilih data yang akan dihapus dari perangkat ini.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            ClearDataChecklist(
                selection = selection,
                onUpdate = { selection = it },
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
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
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
