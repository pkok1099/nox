package com.onlasdan.nox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R

/**
 * Displays the article footer for an extracted article, or the actionable
 * fallback buttons when reader extraction failed.
 */
@Composable
internal fun ReaderArticleEnd(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    if (state.readerContent.isArticleExtracted) {
        ReaderArticleFooter(state, theme)
    } else {
        ReaderFallbackActions(state, theme)
    }
}

/**
 * Displays the actionable fallback buttons when reader extraction fails:
 * retry the extraction or close the reader and return to the active tab.
 */
@Composable
internal fun ReaderFallbackActions(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ReaderRetryButton(state)
        ReaderOpenInTabButton(state, theme)
    }
}

/**
 * Displays the reader retry extraction button.
 */
@Composable
private fun ReaderRetryButton(state: ReaderModeOverlayState) {
    Button(
        onClick = state.onRetryReader,
        shape = RoundedCornerShape(999.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("reader_retry_button"),
    ) {
        Text(
            text = stringResource(R.string.reader_retry_action),
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * Displays the reader open-in-tab button that closes the reader.
 */
@Composable
private fun ReaderOpenInTabButton(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    OutlinedButton(
        onClick = state.onCloseReader,
        border = BorderStroke(1.dp, theme.muted.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(999.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("reader_open_in_tab_button"),
    ) {
        Text(
            text = stringResource(R.string.reader_open_in_tab_action),
            color = theme.fg,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
