package com.onlasdan.nox.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Displays the reader top bar.
 */
@Composable
internal fun ReaderTopBar(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ReaderTopBarCloseButton(state, theme)
        ReaderTopBarTitle(state, theme)
        if (state.readerContent.isArticleExtracted) {
            ReaderTopBarShareButton(state, theme)
        }
        ReaderTopBarReadAloudButton(state, theme)
        ReaderTopBarBookmarkButton(state, theme)
        ReaderTopBarAppearanceButton(state, theme)
    }
}

/**
 * Displays the reader close button.
 */
@Composable
private fun ReaderTopBarCloseButton(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    IconButton(
        onClick = state.onCloseReader,
        modifier =
            Modifier
                .size(48.dp)
                .testTag("reader_close_button"),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.reader_exit),
            tint = theme.fg,
        )
    }
}

/**
 * Displays the reader top bar title.
 */
@Composable
private fun RowScope.ReaderTopBarTitle(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Text(
            text = stringResource(R.string.reader_mode_badge),
            color = theme.fg,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = state.readerContent.siteName.ifBlank { state.readerContent.byline },
            color = theme.muted,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Displays the reader read aloud button.
 */
@Composable
private fun ReaderTopBarReadAloudButton(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    IconButton(
        onClick = { state.ext.actions.onStartReadAloud() },
        modifier =
            Modifier
                .size(48.dp)
                .testTag("reader_read_aloud_button"),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
            contentDescription = stringResource(R.string.reader_read_aloud),
            tint = theme.fg,
        )
    }
}

/**
 * Displays the reader bookmark button.
 */
@Composable
private fun ReaderTopBarBookmarkButton(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    IconButton(
        onClick = { state.ext.actions.onToggleActiveBookmark() },
        modifier =
            Modifier
                .size(48.dp)
                .testTag("reader_bookmark_button"),
    ) {
        Icon(
            imageVector = readerBookmarkIcon(state.isBookmarked),
            contentDescription = stringResource(readerBookmarkDescriptionRes(state.isBookmarked)),
            tint = readerBookmarkTint(state.isBookmarked, state.colors, theme.fg),
        )
    }
}

/**
 * Returns the reader bookmark icon.
 */
private fun readerBookmarkIcon(isBookmarked: Boolean): ImageVector =
    if (isBookmarked) {
        Icons.Filled.Bookmark
    } else {
        Icons.Outlined.BookmarkBorder
    }

/**
 * Returns the reader bookmark content description.
 */
private fun readerBookmarkDescriptionRes(isBookmarked: Boolean): Int =
    if (isBookmarked) {
        R.string.bookmarks_delete
    } else {
        R.string.browser_reader_save_bookmark
    }

/**
 * Returns the reader bookmark tint.
 */
private fun readerBookmarkTint(
    isBookmarked: Boolean,
    colors: NoxColors,
    fg: Color,
): Color =
    if (isBookmarked) {
        colors.accent
    } else {
        fg
    }

/**
 * Displays the reader reading progress bar.
 */
@Composable
internal fun ReaderProgressBar(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    LinearProgressIndicator(
        progress = { state.readingProgress },
        color = state.colors.accent,
        trackColor = theme.muted.copy(alpha = 0.16f),
        modifier =
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .testTag("reader_scroll_progress"),
    )
}
