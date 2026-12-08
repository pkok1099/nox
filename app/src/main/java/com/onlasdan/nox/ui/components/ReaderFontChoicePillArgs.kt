package com.onlasdan.nox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Holds the reader font choice pill arguments.
 */
internal data class ReaderFontChoicePillArgs(
    val label: String,
    val fontFamily: FontFamily,
    val selected: Boolean,
    val onClick: () -> Unit,
    val panelFg: Color,
    val panelMuted: Color,
    val modifier: Modifier = Modifier,
)

/**
 * Displays a reader font choice pill.
 */
@Composable
internal fun ReaderFontChoicePill(args: ReaderFontChoicePillArgs) {
    val colors = LocalNoxColors.current
    Surface(
        modifier =
            args.modifier
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(4.dp))
                .clickable(onClick = args.onClick),
        shape = RoundedCornerShape(4.dp),
        color = readerFontChoicePillColor(args.selected, colors, args.panelMuted),
        border =
            BorderStroke(
                width = 1.dp,
                color = readerFontChoicePillBorderColor(args.selected, colors, args.panelMuted),
            ),
    ) {
        ReaderFontChoicePillLabel(args)
    }
}

/**
 * Displays the reader font choice pill label.
 */
@Composable
private fun ReaderFontChoicePillLabel(args: ReaderFontChoicePillArgs) {
    Box(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = args.label,
            fontFamily = args.fontFamily,
            fontSize = 14.sp,
            fontWeight = readerFontChoicePillFontWeight(args.selected),
            color = readerFontChoicePillTextColor(args.selected, args.panelFg),
        )
    }
}

/**
 * Returns the reader font choice pill color.
 */
private fun readerFontChoicePillColor(
    selected: Boolean,
    colors: NoxColors,
    panelMuted: Color,
): Color =
    if (selected) {
        colors.accentDeep
    } else {
        panelMuted.copy(alpha = 0.12f)
    }

/**
 * Returns the reader font choice pill border color.
 */
private fun readerFontChoicePillBorderColor(
    selected: Boolean,
    colors: NoxColors,
    panelMuted: Color,
): Color =
    if (selected) {
        colors.accent
    } else {
        panelMuted.copy(alpha = 0.25f)
    }

/**
 * Returns the reader font choice pill font weight.
 */
private fun readerFontChoicePillFontWeight(selected: Boolean): FontWeight =
    if (selected) {
        FontWeight.Bold
    } else {
        FontWeight.Medium
    }

/**
 * Returns the reader font choice pill text color.
 */
private fun readerFontChoicePillTextColor(selected: Boolean, panelFg: Color): Color =
    if (selected) {
        Color.White
    } else {
        panelFg
    }
