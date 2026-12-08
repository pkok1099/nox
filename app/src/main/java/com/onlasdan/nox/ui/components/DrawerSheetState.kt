package com.onlasdan.nox.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.onlasdan.nox.data.local.BookmarkEntity

/** Remembers the bookmarks drawer sheet state. */
@Composable
internal fun rememberBookmarksDrawerSheetState(inputs: DrawerSheetInputs): BookmarksDrawerSheetState {
    var selectedFilter by remember { mutableStateOf(DrawerBookmarkFilter.FAVORITES) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    val derived = rememberDrawerSheetDerived(inputs, selectedFilter, searchQuery)
    return BookmarksDrawerSheetState(
        activeTab = inputs.activeTab,
        favoritesCount = inputs.favorites.size,
        bookmarksCount = inputs.bookmarks.size,
        derived = derived,
        searchQuery = searchQuery,
        onSearchQueryChange = { searchQuery = it },
        selectedFilter = selectedFilter,
        onSelectFilter = { selectedFilter = it },
        showAddDialog = showAddDialog,
        onAddUrlClick = { showAddDialog = true },
        onDismissAddDialog = { showAddDialog = false },
        onOpenUrl = inputs.onOpenUrl,
        onCloseDrawer = inputs.onCloseDrawer,
        onOpenAllBookmarks = inputs.onOpenAllBookmarks,
    )
}

/** Remembers the bookmarks drawer sheet derived values. */
@Composable
private fun rememberDrawerSheetDerived(
    inputs: DrawerSheetInputs,
    selectedFilter: DrawerBookmarkFilter,
    searchQuery: String,
): DrawerSheetDerived {
    val activeUrl =
        inputs.activeTab
            ?.url
            ?.trim()
            .orEmpty()
    val hasWebPage = inputs.activeTab != null && !inputs.activeTab.isHomepage && activeUrl.isNotBlank()
    val activeBookmark = rememberActiveBookmark(activeUrl, inputs.bookmarks)
    val isActiveBookmarked = activeBookmark != null
    val isActiveFavorited = activeBookmark?.isFavorite == true
    val sourceList = drawerSourceList(selectedFilter, inputs.favorites, inputs.bookmarks)
    val displayedList = rememberDisplayedBookmarks(sourceList, searchQuery)
    return DrawerSheetDerived(
        activeUrl = activeUrl,
        hasWebPage = hasWebPage,
        activeBookmark = activeBookmark,
        isActiveBookmarked = isActiveBookmarked,
        isActiveFavorited = isActiveFavorited,
        sourceList = sourceList,
        displayedList = displayedList,
    )
}

/** Remembers the bookmark matching the active url. */
@Composable
private fun rememberActiveBookmark(activeUrl: String, bookmarks: List<BookmarkEntity>): BookmarkEntity? =
    remember(activeUrl, bookmarks) {
        if (activeUrl.isEmpty()) {
            null
        } else {
            bookmarks.firstOrNull { it.url.trim().equals(activeUrl, ignoreCase = true) }
        }
    }

/** Returns the source list for the selected filter. */
private fun drawerSourceList(
    selectedFilter: DrawerBookmarkFilter,
    favorites: List<BookmarkEntity>,
    bookmarks: List<BookmarkEntity>,
): List<BookmarkEntity> =
    if (selectedFilter == DrawerBookmarkFilter.FAVORITES) {
        favorites
    } else {
        bookmarks
    }

/** Remembers the displayed bookmarks after search filtering. */
@Composable
private fun rememberDisplayedBookmarks(sourceList: List<BookmarkEntity>, searchQuery: String): List<BookmarkEntity> =
    remember(sourceList, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            sourceList
        } else {
            sourceList.filter { item ->
                item.title.contains(q, ignoreCase = true) ||
                    item.domain.contains(q, ignoreCase = true) ||
                    item.url.contains(q, ignoreCase = true) ||
                    item.tags.contains(q, ignoreCase = true)
            }
        }
    }
