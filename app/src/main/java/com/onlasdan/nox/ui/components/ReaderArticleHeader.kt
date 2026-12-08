package com.onlasdan.nox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R

private const val TITLE_FONT_SIZE_DELTA_SP = 8

private const val TITLE_LINE_HEIGHT_DELTA_SP = 14

private const val TITLE_LETTER_SPACING_SP = -0.4

private const val SUBTITLE_FONT_SIZE_DELTA_SP = 3

internal const val MIN_FONT_SIZE_SP = 12

/**
 * Displays the reader article title.
 */
@Composable
internal fun ReaderArticleTitle(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    Text(
        text = state.readerContent.title,
        fontSize = (state.settings.readerTextSizeSp + TITLE_FONT_SIZE_DELTA_SP).sp,
        fontWeight = FontWeight.Bold,
        lineHeight = (state.settings.readerTextSizeSp + TITLE_LINE_HEIGHT_DELTA_SP).sp,
        letterSpacing = (TITLE_LETTER_SPACING_SP).sp,
        fontFamily = theme.articleFont,
        color = theme.fg,
        modifier = Modifier.testTag("reader_article_title"),
    )
}

/**
 * Displays the reader article byline.
 */
@Composable
internal fun ReaderArticleByline(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    if (state.readerContent.byline.isNotBlank()) {
        Text(
            text = state.readerContent.byline,
            fontSize =
                (state.settings.readerTextSizeSp - SUBTITLE_FONT_SIZE_DELTA_SP)
                    .coerceAtLeast(
                        MIN_FONT_SIZE_SP,
                    ).sp,
            fontWeight = FontWeight.Medium,
            color = theme.muted,
            fontFamily = FontFamily.SansSerif,
        )
    }
}

/**
 * Displays the reader article footer.
 */
@Composable
internal fun ReaderArticleFooter(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.reader_end_of_article),
            fontSize = 12.sp,
            color = theme.muted,
            textAlign = TextAlign.Center,
        )
        ReaderArticleBackButton(state, theme)
    }
}

/**
 * Displays the reader back to web button.
 */
@Composable
private fun ReaderArticleBackButton(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    OutlinedButton(
        onClick = state.onCloseReader,
        border = BorderStroke(1.dp, theme.muted.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(999.dp),
        modifier =
            Modifier
                .heightIn(min = 48.dp)
                .testTag("reader_back_to_web_button"),
    ) {
        Text(
            text = stringResource(R.string.reader_back_to_page),
            color = theme.fg,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
