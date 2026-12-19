@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.tagList
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Displays one bookmark list item.
 */
@Composable
internal fun BookmarksListItem(bookmark: BookmarkEntity, state: BookmarksScreenState) {
    val colors = LocalNoxColors.current
    val itemTags = bookmark.tagList()
    NoxRowItem(
        title = bookmark.title,
        subtitle = bookmarkItemSubtitle(bookmark, itemTags),
        leadingLetter = bookmark.title.firstOrNull()?.toString() ?: "B",
        onClick = { state.onOpenBookmark(bookmark.url, bookmark.title) },
        colors = colors,
        content = {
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
    val starIcon = Icons.Filled.Star.takeIf { bookmark.isFavorite } ?: Icons.Outlined.StarOutline
    val starDescription =
        stringResource(
            R.string.bookmarks_remove_favorite.takeIf { bookmark.isFavorite }
                ?: R.string.bookmarks_make_favorite,
        )
    val starTint = colors.accent.takeIf { bookmark.isFavorite } ?: colors.muted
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
            contentDescription = stringResource(R.string.data_bookmarks_edit_tags),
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
            contentDescription = stringResource(R.string.bookmarks_delete),
            tint = colors.muted,
            modifier = Modifier.size(20.dp),
        )
    }
}
