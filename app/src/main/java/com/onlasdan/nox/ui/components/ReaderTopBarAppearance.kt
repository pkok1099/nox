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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Displays the reader appearance button.
 */
@Composable
internal fun ReaderTopBarAppearanceButton(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    Surface(
        modifier =
            Modifier
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(999.dp))
                .testTag("reader_appearance_button")
                .clickable { state.appearanceOpen.value = !state.appearanceOpen.value },
        shape = RoundedCornerShape(999.dp),
        color = readerAppearanceButtonColor(state.appearanceOpen.value, state.colors, theme.cardSurface),
        border =
            BorderStroke(
                1.dp,
                readerAppearanceButtonBorderColor(state.appearanceOpen.value, state.colors, theme.muted),
            ),
    ) {
        ReaderTopBarAppearanceLabel(state, theme)
    }
}

/**
 * Displays the reader appearance button label.
 */
@Composable
private fun ReaderTopBarAppearanceLabel(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    Box(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Aa",
            color =
                if (state.appearanceOpen.value) {
                    Color.White
                } else {
                    theme.fg
                },
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = theme.articleFont,
        )
    }
}

/**
 * Returns the reader appearance button color.
 */
private fun readerAppearanceButtonColor(
    appearanceOpen: Boolean,
    colors: NoxColors,
    cardSurface: Color,
): Color =
    if (appearanceOpen) {
        colors.accentDeep
    } else {
        cardSurface
    }

/**
 * Returns the reader appearance button border color.
 */
private fun readerAppearanceButtonBorderColor(
    appearanceOpen: Boolean,
    colors: NoxColors,
    muted: Color,
): Color =
    if (appearanceOpen) {
        colors.accent
    } else {
        muted.copy(alpha = 0.25f)
    }
