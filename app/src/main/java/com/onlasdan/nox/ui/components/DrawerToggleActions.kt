package com.onlasdan.nox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/** Builds the favorite toggle action data for the active page. */
@Composable
internal fun favoriteToggleActionData(state: BookmarksDrawerSheetState): DrawerToggleActionData {
    val ext = LocalExtendedFeatures.current
    return DrawerToggleActionData(
        selected = state.derived.isActiveFavorited,
        selectedIcon = Icons.Filled.Star,
        unselectedIcon = Icons.Outlined.StarOutline,
        label =
            stringResource(
                if (state.derived.isActiveFavorited) {
                    R.string.bookmarks_favorited
                } else {
                    R.string.bookmarks_favorite
                },
            ),
        testTag = "drawer_save_active_favorite_button",
        onClick = { ext.actions.onToggleActiveFavorite() },
    )
}

/** Builds the bookmark toggle action data for the active page. */
@Composable
internal fun bookmarkToggleActionData(state: BookmarksDrawerSheetState): DrawerToggleActionData {
    val ext = LocalExtendedFeatures.current
    return DrawerToggleActionData(
        selected = state.derived.isActiveBookmarked,
        selectedIcon = Icons.Filled.Bookmark,
        unselectedIcon = Icons.Outlined.BookmarkBorder,
        label =
            stringResource(
                if (state.derived.isActiveBookmarked) {
                    R.string.bookmarks_saved
                } else {
                    R.string.bookmarks_bookmark
                },
            ),
        testTag = "drawer_toggle_active_bookmark_button",
        onClick = { ext.actions.onToggleActiveBookmark() },
    )
}

/** Displays a drawer toggle action button. */
@Composable
internal fun RowScope.DrawerToggleActionButton(data: DrawerToggleActionData) {
    DrawerToggleActionSurface(data) {
        DrawerToggleActionContent(data)
    }
}

/** The toggle button surface, tinted by its selected state. */
@Composable
private fun RowScope.DrawerToggleActionSurface(data: DrawerToggleActionData, content: @Composable () -> Unit) {
    val surfaceColors = toggleActionSurfaceColors(data.selected, LocalNoxColors.current)
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = surfaceColors.background,
        border = BorderStroke(1.dp, surfaceColors.borderColor),
        modifier =
            Modifier
                .weight(1f)
                .height(44.dp)
                .clip(RoundedCornerShape(4.dp))
                .testTag(data.testTag)
                .clickable { data.onClick() },
    ) {
        content()
    }
}

/** Colors of a toggle action surface for its selected state. */
private data class ToggleActionSurfaceColors(
    val background: Color,
    val borderColor: Color,
)

/** Computes the toggle action surface colors for the selected state. */
private fun toggleActionSurfaceColors(selected: Boolean, colors: NoxColors): ToggleActionSurfaceColors =
    if (selected) {
        ToggleActionSurfaceColors(background = colors.accentSoft, borderColor = colors.accentLabel)
    } else {
        ToggleActionSurfaceColors(background = colors.softSurface, borderColor = colors.hairline)
    }

/** Displays the drawer toggle action button content. */
@Composable
private fun DrawerToggleActionContent(data: DrawerToggleActionData) {
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        DrawerToggleActionIcon(data)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = data.label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color =
                if (data.selected) {
                    LocalNoxColors.current.accentLabel
                } else {
                    LocalNoxColors.current.ink
                },
            maxLines = 1,
        )
    }
}

/** Displays the drawer toggle action button icon. */
@Composable
private fun DrawerToggleActionIcon(data: DrawerToggleActionData) {
    val colors = LocalNoxColors.current
    Icon(
        imageVector =
            if (data.selected) {
                data.selectedIcon
            } else {
                data.unselectedIcon
            },
        contentDescription = null,
        tint =
            if (data.selected) {
                colors.accentLabel
            } else {
                colors.ink
            },
        modifier = Modifier.size(16.dp),
    )
}
