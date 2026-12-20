package com.onlasdan.nox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.ui.state.ReaderBlock
import com.onlasdan.nox.ui.state.ReaderBlockType

private const val HEADING_FONT_SIZE_DELTA_SP = 4

private const val HEADING_LINE_HEIGHT_DELTA_SP = 10

private const val SUBHEADING_FONT_SIZE_DELTA_SP = 2

private const val SUBHEADING_LINE_HEIGHT_DELTA_SP = 8

private const val CODE_FONT_SIZE_DELTA_SP = 2

private const val CODE_LINE_HEIGHT_FACTOR = 1.5f

private const val PARAGRAPH_LINE_HEIGHT_FACTOR = 1.68f

/**
 * Displays the reader article blocks.
 */
@Composable
internal fun ReaderArticleBlocks(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    SelectionContainer {
        val blocks =
            state.readerContent.blocks.ifEmpty {
                state.readerContent.paragraphs.map { ReaderBlock(ReaderBlockType.PARAGRAPH, it) }
            }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            blocks.forEach { block ->
                ReaderBlock(block, state, theme)
            }
        }
    }
}

/**
 * Displays a single reader article block.
 */
@Composable
private fun ReaderBlock(
    block: ReaderBlock,
    state: ReaderModeOverlayState,
    theme: ReaderThemeColors,
) {
    val baseSize = state.settings.readerTextSizeSp
    when (block.type) {
        ReaderBlockType.HEADING -> ReaderBlockHeading(block.text, baseSize, theme)
        ReaderBlockType.SUBHEADING -> ReaderBlockSubheading(block.text, baseSize, theme)
        ReaderBlockType.QUOTE -> ReaderBlockQuote(block.text, state, theme)
        ReaderBlockType.LIST_ITEM -> ReaderBlockListItem(block.text, state, theme)
        ReaderBlockType.CODE -> ReaderBlockCode(block.text, baseSize, theme)
        ReaderBlockType.PARAGRAPH -> ReaderBlockParagraph(block.text, baseSize, theme)
    }
}

/**
 * Displays a reader heading block.
 */
@Composable
private fun ReaderBlockHeading(
    text: String,
    baseSize: Int,
    theme: ReaderThemeColors,
) {
    Text(
        text = text,
        fontSize = (baseSize + HEADING_FONT_SIZE_DELTA_SP).sp,
        lineHeight = (baseSize + HEADING_LINE_HEIGHT_DELTA_SP).sp,
        fontWeight = FontWeight.Bold,
        fontFamily = theme.articleFont,
        color = theme.fg,
        modifier = Modifier.padding(top = 8.dp),
    )
}

/**
 * Displays a reader subheading block.
 */
@Composable
private fun ReaderBlockSubheading(
    text: String,
    baseSize: Int,
    theme: ReaderThemeColors,
) {
    Text(
        text = text,
        fontSize = (baseSize + SUBHEADING_FONT_SIZE_DELTA_SP).sp,
        lineHeight = (baseSize + SUBHEADING_LINE_HEIGHT_DELTA_SP).sp,
        fontWeight = FontWeight.SemiBold,
        fontFamily = theme.articleFont,
        color = theme.fg,
        modifier = Modifier.padding(top = 4.dp),
    )
}

/**
 * Displays a reader paragraph block.
 */
@Composable
private fun ReaderBlockParagraph(
    text: String,
    baseSize: Int,
    theme: ReaderThemeColors,
) {
    Text(
        text = text,
        fontSize = baseSize.sp,
        lineHeight = (baseSize * PARAGRAPH_LINE_HEIGHT_FACTOR).sp,
        fontFamily = theme.articleFont,
        color = theme.fg,
    )
}

/**
 * Displays a reader code block.
 */
@Composable
private fun ReaderBlockCode(
    text: String,
    baseSize: Int,
    theme: ReaderThemeColors,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
        color = theme.cardSurface,
        border = BorderStroke(1.dp, theme.muted.copy(alpha = 0.2f)),
    ) {
        Text(
            text = text,
            fontSize = readerCodeFontSize(baseSize),
            lineHeight = readerCodeLineHeight(baseSize),
            fontFamily = FontFamily.Monospace,
            color = theme.fg,
            modifier = Modifier.padding(16.dp),
        )
    }
}

/**
 * Returns the reader code block font size.
 */
private fun readerCodeFontSize(baseSize: Int): TextUnit =
    (baseSize - CODE_FONT_SIZE_DELTA_SP)
        .coerceAtLeast(
            MIN_FONT_SIZE_SP,
        ).sp

/**
 * Returns the reader code block line height.
 */
private fun readerCodeLineHeight(baseSize: Int): TextUnit =
    (
        (baseSize - CODE_FONT_SIZE_DELTA_SP).coerceAtLeast(
            MIN_FONT_SIZE_SP,
        ) *
            CODE_LINE_HEIGHT_FACTOR
    ).sp
