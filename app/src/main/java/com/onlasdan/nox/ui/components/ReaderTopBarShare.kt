package com.onlasdan.nox.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R

/**
 * Displays the reader share button.
 */
@Composable
internal fun ReaderTopBarShareButton(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    IconButton(
        onClick = state.onShareReader,
        modifier =
            Modifier
                .size(48.dp)
                .testTag("reader_share_button"),
    ) {
        Icon(
            imageVector = Icons.Outlined.Share,
            contentDescription = stringResource(R.string.reader_share_action),
            tint = theme.fg,
        )
    }
}
