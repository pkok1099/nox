@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.tagList

/**
 * Displays the bookmark tag filter bar.
 */
@Composable
internal fun ColumnScope.BookmarksTagFilterBar(state: BookmarksScreenState) {
    val favoriteCount = remember(state.bookmarks) { state.bookmarks.count { it.isFavorite } }
    val untaggedCount = remember(state.bookmarks) { state.bookmarks.count { it.tagList().isEmpty() } }
    val showFilterBar = state.bookmarks.isNotEmpty() && (state.tagCounts.isNotEmpty() || favoriteCount > 0)
    if (!showFilterBar) {
        return
    }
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
        bookmarksFilterAllChip(state)
        bookmarksFilterFavoritesChip(favoriteCount, state)
        bookmarksFilterTagChips(state)
        bookmarksFilterUntaggedChip(untaggedCount, state)
    }
}

/** Displays the bookmark filter tag chips. */
private fun LazyListScope.bookmarksFilterTagChips(state: BookmarksScreenState) {
    items(state.tagCounts, key = { it.key.lowercase() }, contentType = { "tag_chip" }) { (tag, count) ->
        BookmarksFilterTagChip(tag, count, state)
    }
}

/**
 * Displays the bookmark filter all chip.
 */
private fun LazyListScope.bookmarksFilterAllChip(state: BookmarksScreenState) {
    item {
        FilterChip(
            selected = state.selectedFilter.value == null,
            onClick = { state.selectedFilter.value = null },
            label = { Text(stringResource(R.string.bookmarks_filter_all, state.bookmarks.size)) },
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
                label = { Text(stringResource(R.string.bookmarks_filter_favorites, favoriteCount)) },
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
        label = { Text(stringResource(R.string.data_bookmarks_filter_tag, tag, count)) },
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
                label = { Text(stringResource(R.string.data_bookmarks_filter_untagged, untaggedCount)) },
                modifier = Modifier.testTag("bookmark_filter_untagged"),
            )
        }
    }
}
