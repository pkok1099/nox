package com.onlasdan.nox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.tagList
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

@Composable
internal fun DrawerBookmarkRow(data: DrawerBookmarkRowData, colors: NoxColors = LocalNoxColors.current) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.divider),
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .clickable(onClick = data.onClick)
                .testTag("drawer_bookmark_row_${data.bookmark.id}"),
    ) {
        DrawerBookmarkRowContent(data)
    }
}

/** Displays the drawer bookmark row content. */
@Composable
private fun DrawerBookmarkRowContent(data: DrawerBookmarkRowData) {
    val bookmark = data.bookmark
    val cleanUrl = rememberCleanBookmarkUrl(bookmark.url)
    val itemTags = remember(bookmark.tags) { bookmark.tagList() }
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NoxFaviconLetter(
            letter =
                bookmark.title.firstOrNull()?.toString()
                    ?: bookmark.domain.firstOrNull()?.toString() ?: "N",
            highlighted = bookmark.isFavorite,
            sizeDp = 34,
        )
        Spacer(modifier = Modifier.width(12.dp))
        DrawerBookmarkRowText(bookmark, cleanUrl, itemTags)
        DrawerBookmarkRowFavoriteButton(data)
        DrawerBookmarkRowDeleteButton(data)
    }
}

/** Remembers the cleaned bookmark url. */
@Composable
private fun rememberCleanBookmarkUrl(url: String): String =
    remember(url) {
        url.removePrefix("https://").removePrefix("http://").trimEnd('/')
    }

/** Displays the drawer bookmark row texts. */
@Composable
private fun RowScope.DrawerBookmarkRowText(
    bookmark: BookmarkEntity,
    cleanUrl: String,
    itemTags: List<String>,
) {
    val colors = LocalNoxColors.current
    Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = bookmark.title.ifBlank { bookmark.domain },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = drawerBookmarkRowSubtitle(cleanUrl, itemTags),
            style = MaterialTheme.typography.labelSmall,
            color = colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Returns the bookmark row subtitle. */
private fun drawerBookmarkRowSubtitle(cleanUrl: String, itemTags: List<String>): String =
    if (itemTags.isEmpty()) {
        cleanUrl
    } else {
        "$cleanUrl · ${itemTags.joinToString(", ") { "#$it" }}"
    }

/** Displays the drawer bookmark row favorite button. */
@Composable
private fun DrawerBookmarkRowFavoriteButton(data: DrawerBookmarkRowData) {
    IconButton(
        onClick = data.onToggleFavorite,
        modifier = Modifier.size(44.dp).testTag("drawer_favorite_toggle_${data.bookmark.id}"),
    ) {
        DrawerBookmarkRowFavoriteIcon(data)
    }
}

/** The star icon of the drawer bookmark row favorite button. */
@Composable
private fun DrawerBookmarkRowFavoriteIcon(data: DrawerBookmarkRowData) {
    val style = favoriteIconStyle(data.bookmark.isFavorite, LocalNoxColors.current)
    Icon(
        imageVector = style.imageVector,
        contentDescription =
            stringResource(
                if (data.bookmark.isFavorite) {
                    R.string.bookmarks_remove_favorite
                } else {
                    R.string.bookmarks_make_favorite
                },
            ),
        tint = style.tint,
        modifier = Modifier.size(20.dp),
    )
}

/** Icon and tint of a drawer bookmark row favorite icon. */
private data class FavoriteIconStyle(
    val imageVector: ImageVector,
    val tint: Color,
)

/** Computes the favorite icon style for the bookmarked state. */
private fun favoriteIconStyle(isFavorite: Boolean, colors: NoxColors): FavoriteIconStyle =
    if (isFavorite) {
        FavoriteIconStyle(imageVector = Icons.Filled.Star, tint = colors.accent)
    } else {
        FavoriteIconStyle(imageVector = Icons.Outlined.StarOutline, tint = colors.muted)
    }

/** Displays the drawer bookmark row delete button. */
@Composable
private fun DrawerBookmarkRowDeleteButton(data: DrawerBookmarkRowData) {
    IconButton(
        onClick = data.onDelete,
        modifier = Modifier.size(44.dp).testTag("drawer_delete_${data.bookmark.id}"),
    ) {
        Icon(
            imageVector = Icons.Outlined.DeleteOutline,
            contentDescription = stringResource(R.string.bookmarks_delete),
            tint = LocalNoxColors.current.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}
