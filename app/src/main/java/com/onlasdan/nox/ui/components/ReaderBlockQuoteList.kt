package com.onlasdan.nox.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val QUOTE_LINE_HEIGHT_FACTOR = 1.62f

private const val LIST_LINE_HEIGHT_FACTOR = 1.66f

/**
 * Displays a reader quote block.
 */
@Composable
internal fun ReaderBlockQuote(
    text: String,
    state: ReaderModeOverlayState,
    theme: ReaderThemeColors,
) {
    val baseSize = state.settings.readerTextSizeSp
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                .background(theme.cardSurface),
    ) {
        ReaderBlockQuoteBar(state)
        ReaderBlockQuoteText(text, baseSize, theme)
    }
}

/**
 * Displays the reader quote bar.
 */
@Composable
private fun ReaderBlockQuoteBar(state: ReaderModeOverlayState) {
    Box(
        modifier =
            Modifier
                .width(3.5.dp)
                .fillMaxHeight()
                .background(state.colors.accent),
    )
}

/**
 * Displays the reader quote text.
 */
@Composable
private fun ReaderBlockQuoteText(
    text: String,
    baseSize: Int,
    theme: ReaderThemeColors,
) {
    Text(
        text = text,
        fontSize = baseSize.sp,
        lineHeight = (baseSize * QUOTE_LINE_HEIGHT_FACTOR).sp,
        fontStyle = FontStyle.Italic,
        fontFamily = theme.articleFont,
        color = theme.fg.copy(alpha = 0.92f),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

/**
 * Displays a reader list item block.
 */
@Composable
internal fun ReaderBlockListItem(
    text: String,
    state: ReaderModeOverlayState,
    theme: ReaderThemeColors,
) {
    val baseSize = state.settings.readerTextSizeSp
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        ReaderBlockListBullet(baseSize, state)
        ReaderBlockListText(text, baseSize, theme)
    }
}

/**
 * Displays the reader list item bullet.
 */
@Composable
private fun ReaderBlockListBullet(baseSize: Int, state: ReaderModeOverlayState) {
    Text(
        text = "•",
        fontSize = baseSize.sp,
        lineHeight = (baseSize * LIST_LINE_HEIGHT_FACTOR).sp,
        fontWeight = FontWeight.Bold,
        color = state.colors.accent,
    )
}

/**
 * Displays the reader list item text.
 */
@Composable
private fun RowScope.ReaderBlockListText(
    text: String,
    baseSize: Int,
    theme: ReaderThemeColors,
) {
    Text(
        text = text,
        fontSize = baseSize.sp,
        lineHeight = (baseSize * LIST_LINE_HEIGHT_FACTOR).sp,
        fontFamily = theme.articleFont,
        color = theme.fg,
        modifier = Modifier.weight(1f),
    )
}
