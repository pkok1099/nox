package com.onlasdan.nox.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.NoxColors

private const val ACCENT_BG_ALPHA_DARK = 0.18f

private const val ACCENT_BG_ALPHA_LIGHT = 0.10f

/**
 * Displays the reader article box.
 */
@Composable
internal fun ColumnScope.ReaderArticle(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    Box(
        modifier =
            Modifier
                .weight(1f)
                .fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        ReaderArticleColumn(state, theme)
    }
}

/**
 * Displays the reader article column.
 */
@Composable
private fun ReaderArticleColumn(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    Column(
        modifier =
            Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(state.scrollState)
                .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Article meta pills (domain, reading time, clutter removed)
        if (state.readerContent.isArticleExtracted) {
            ReaderArticleMetaChips(state, theme)
        }

        // Title & byline
        ReaderArticleTitle(state, theme)

        ReaderArticleByline(state, theme)

        HorizontalDivider(color = theme.muted.copy(alpha = 0.22f))

        // Selectable clean article blocks
        ReaderArticleBlocks(state, theme)

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = theme.muted.copy(alpha = 0.2f))
        ReaderArticleEnd(state, theme)
        Spacer(modifier = Modifier.height(16.dp))
    }
}

/**
 * Displays the reader article meta chips.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReaderArticleMetaChips(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ReaderArticleStatsChip(state, theme)
        ReaderArticlePublishedChip(state, theme)
        ReaderArticleClutterChip(state, theme)
    }
}

/**
 * Displays the reader article stats chip.
 */
@Composable
private fun ReaderArticleStatsChip(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    if (state.readerContent.isArticleExtracted && state.readerContent.wordCount > 0) {
        ReaderInfoChip(
            ReaderInfoChipArgs(
                text =
                    pluralStringResource(
                        R.plurals.reader_meta_stats,
                        state.readerContent.wordCount,
                        state.readerContent.estimatedReadMinutes,
                        state.readerContent.wordCount,
                    ),
                bg = theme.cardSurface,
                fg = theme.muted,
                border = theme.muted.copy(alpha = 0.22f),
            ),
        )
    }
}

/**
 * Displays the reader article published time chip.
 */
@Composable
private fun ReaderArticlePublishedChip(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    if (state.readerContent.publishedTime.isNotBlank()) {
        ReaderInfoChip(
            ReaderInfoChipArgs(
                text = state.readerContent.publishedTime,
                bg = theme.cardSurface,
                fg = theme.muted,
                border = theme.muted.copy(alpha = 0.22f),
            ),
        )
    }
}

/**
 * Displays the reader clutter removed chip.
 */
@Composable
private fun ReaderArticleClutterChip(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    ReaderInfoChip(
        ReaderInfoChipArgs(
            text =
                pluralStringResource(
                    R.plurals.reader_clutter_removed,
                    state.readerContent.strippedClutterCount,
                    state.readerContent.strippedClutterCount,
                ),
            bg = readerClutterChipBg(theme.isDarkReader, state.colors),
            fg = readerClutterChipFg(theme.isDarkReader, state.colors),
            border = state.colors.accent.copy(alpha = 0.30f),
            leadingIcon = Icons.Outlined.AutoFixHigh,
        ),
    )
}

/**
 * Returns the clutter chip background color.
 */
private fun readerClutterChipBg(isDarkReader: Boolean, colors: NoxColors): Color =
    colors.accent.copy(
        alpha =
            if (isDarkReader) {
                ACCENT_BG_ALPHA_DARK
            } else {
                ACCENT_BG_ALPHA_LIGHT
            },
    )

/**
 * Returns the clutter chip foreground color.
 */
private fun readerClutterChipFg(isDarkReader: Boolean, colors: NoxColors): Color =
    if (isDarkReader) {
        colors.accentTextOnDark
    } else {
        colors.accentLabel
    }
