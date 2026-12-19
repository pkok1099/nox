package com.onlasdan.nox.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R

/**
 * Displays the reader appearance font row.
 */
@Composable
internal fun ReaderPopoverFontRow(state: ReaderModeOverlayState, panel: ReaderPanelColors) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ReaderPopoverFontPill(state, panel, useSerif = false)
        ReaderPopoverFontPill(state, panel, useSerif = true)
    }
}

/**
 * Displays a reader appearance font choice pill.
 */
@Composable
private fun RowScope.ReaderPopoverFontPill(
    state: ReaderModeOverlayState,
    panel: ReaderPanelColors,
    useSerif: Boolean,
) {
    ReaderFontChoicePill(readerFontChoicePillArgs(state, panel, useSerif))
}

/** Builds the font-choice pill arguments for the serif or sans option. */
@Composable
private fun RowScope.readerFontChoicePillArgs(
    state: ReaderModeOverlayState,
    panel: ReaderPanelColors,
    useSerif: Boolean,
): ReaderFontChoicePillArgs =
    ReaderFontChoicePillArgs(
        label = readerFontChoiceLabel(useSerif),
        fontFamily = readerFontChoiceFamily(useSerif),
        selected = state.settings.readerUseSerif == useSerif,
        onClick = {
            if (useSerif != state.settings.readerUseSerif) {
                state.ext.actions.onToggleReaderSerif()
            }
        },
        panelFg = panel.fg,
        panelMuted = panel.muted,
        modifier =
            Modifier
                .weight(1f)
                .testTag(readerFontChoiceTestTag(useSerif)),
    )

/** Returns the label for a reader font choice pill. */
@Composable
private fun readerFontChoiceLabel(useSerif: Boolean): String =
    if (useSerif) {
        stringResource(R.string.browser_reader_font_serif)
    } else {
        stringResource(R.string.browser_reader_font_sans)
    }

/** Returns the font family for a reader font choice pill. */
private fun readerFontChoiceFamily(useSerif: Boolean): FontFamily =
    if (useSerif) {
        FontFamily.Serif
    } else {
        FontFamily.SansSerif
    }

/** Returns the test tag for a reader font choice pill. */
private fun readerFontChoiceTestTag(useSerif: Boolean): String =
    if (useSerif) {
        "reader_font_serif"
    } else {
        "reader_font_sans"
    }
