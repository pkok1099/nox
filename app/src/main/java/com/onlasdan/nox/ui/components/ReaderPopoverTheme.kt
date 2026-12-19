package com.onlasdan.nox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.ReaderTheme
import com.onlasdan.nox.ui.screens.SettingsDisplayLabels
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Displays a reader appearance theme item.
 */
@Composable
internal fun RowScope.ReaderPopoverThemeItem(
    theme: ReaderTheme,
    state: ReaderModeOverlayState,
    panel: ReaderPanelColors,
) {
    val selected = state.settings.readerTheme == theme
    Column(
        modifier =
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(4.dp))
                .testTag("reader_overlay_theme_${theme.name.lowercase()}")
                .clickable { state.onSelectReaderTheme(theme) }
                .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ReaderPopoverThemeSwatch(theme, state, panel)
        ReaderPopoverThemeLabel(theme, state, panel)
    }
}

/**
 * Displays a reader appearance theme swatch.
 */
@Composable
private fun ReaderPopoverThemeSwatch(
    theme: ReaderTheme,
    state: ReaderModeOverlayState,
    panel: ReaderPanelColors,
) {
    val selected = state.settings.readerTheme == theme
    Box(
        modifier =
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color(theme.bgHex)),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = CircleShape,
            color = Color.Transparent,
            border =
                BorderStroke(
                    width = readerThemeSwatchBorderWidth(selected),
                    color = readerThemeSwatchBorderColor(selected, state.colors, panel.muted),
                ),
        ) {}
        ReaderPopoverThemeSwatchMark(theme, selected, state)
    }
}

/**
 * Displays the reader theme swatch mark.
 */
@Composable
private fun ReaderPopoverThemeSwatchMark(
    theme: ReaderTheme,
    selected: Boolean,
    state: ReaderModeOverlayState,
) {
    if (selected) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = stringResource(SettingsDisplayLabels.readerTheme(theme)),
            tint = state.colors.accent,
            modifier = Modifier.size(18.dp),
        )
    } else {
        Text(
            text = stringResource(R.string.prefs_reader_theme_glyph),
            color = Color(theme.fgHex),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/**
 * Displays the reader appearance theme label.
 */
@Composable
private fun ReaderPopoverThemeLabel(
    theme: ReaderTheme,
    state: ReaderModeOverlayState,
    panel: ReaderPanelColors,
) {
    val selected = state.settings.readerTheme == theme
    Text(
        text = stringResource(SettingsDisplayLabels.readerTheme(theme)),
        fontSize = 11.sp,
        fontWeight =
            if (selected) {
                FontWeight.Bold
            } else {
                FontWeight.Medium
            },
        color =
            if (selected) {
                state.colors.accentLabel
            } else {
                panel.muted
            },
        maxLines = 1,
    )
}

/**
 * Returns the reader theme swatch border width.
 */
private fun readerThemeSwatchBorderWidth(selected: Boolean): Dp =
    if (selected) {
        2.5.dp
    } else {
        1.dp
    }

/**
 * Returns the reader theme swatch border color.
 */
private fun readerThemeSwatchBorderColor(
    selected: Boolean,
    colors: NoxColors,
    panelMuted: Color,
): Color =
    if (selected) {
        colors.accent
    } else {
        panelMuted.copy(alpha = 0.4f)
    }
