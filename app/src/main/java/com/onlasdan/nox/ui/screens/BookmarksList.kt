@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Displays the bookmarks pull-to-refresh list.
 */
@Composable
internal fun ColumnScope.BookmarksList(state: BookmarksScreenState) {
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
