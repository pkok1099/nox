package com.onlasdan.nox.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.ReaderTheme

private const val SLIDE_DIVISOR = 4

/**
 * Displays the reader appearance popover.
 */
@Composable
internal fun BoxScope.ReaderAppearancePopover(state: ReaderModeOverlayState, theme: ReaderThemeColors) {
    AnimatedVisibility(
        visible = state.appearanceOpen.value,
        enter = fadeIn() + slideInVertically { -it / SLIDE_DIVISOR },
        exit = fadeOut() + slideOutVertically { -it / SLIDE_DIVISOR },
        modifier =
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = 60.dp, start = 16.dp, end = 16.dp),
    ) {
        val panel = readerPanelColors(theme.isDarkReader)

        ReaderAppearancePanel(state, panel)
    }
}

/**
 * Displays the reader appearance panel.
 */
@Composable
private fun ReaderAppearancePanel(state: ReaderModeOverlayState, panel: ReaderPanelColors) {
    Surface(
        modifier = Modifier.readerAppearancePanelModifier(),
        shape = RoundedCornerShape(4.dp),
        color = panel.bg,
        border = BorderStroke(1.dp, panel.muted.copy(alpha = 0.25f)),
        shadowElevation = 12.dp,
    ) {
        ReaderAppearancePanelColumn(state, panel)
    }
}

/**
 * Returns the modifier for the reader appearance panel.
 */
@Composable
private fun Modifier.readerAppearancePanelModifier(): Modifier =
    widthIn(max = 540.dp)
        .fillMaxWidth()
        .testTag("reader_appearance_panel")
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) { /* absorb panel taps */ }

/**
 * Displays the reader appearance panel column.
 */
@Composable
private fun ReaderAppearancePanelColumn(state: ReaderModeOverlayState, panel: ReaderPanelColors) {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ReaderPopoverTitle(panel)

        // 5 Reader Themes
        ReaderPopoverThemeRow(state, panel)

        // Font family toggle (Sans vs Serif)
        ReaderPopoverFontRow(state, panel)

        // Text Size Controls
        ReaderPopoverTextSizeControls(state, panel)

        if (state.readerContent.isArticleExtracted) {
            ReaderPopoverExportRow(state)
        }

        HorizontalDivider(color = panel.muted.copy(alpha = 0.2f))
        ReaderPopoverSettingsRow(state)
    }
}

/**
 * Displays the reader appearance panel title.
 */
@Composable
private fun ReaderPopoverTitle(panel: ReaderPanelColors) {
    Text(
        text = stringResource(R.string.reader_appearance_title),
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = panel.fg,
    )
}

/**
 * Displays the reader appearance theme row.
 */
@Composable
private fun ReaderPopoverThemeRow(state: ReaderModeOverlayState, panel: ReaderPanelColors) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ReaderTheme.entries.forEach { theme ->
            ReaderPopoverThemeItem(theme, state, panel)
        }
    }
}

/**
 * Displays the reader open settings row.
 */
@Composable
private fun ReaderPopoverSettingsRow(state: ReaderModeOverlayState) {
    Row(
        modifier = Modifier.readerPopoverSettingsRowModifier(state),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Settings,
            contentDescription = null,
            tint = state.colors.accentLabel,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = stringResource(R.string.reader_advanced_settings),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = state.colors.accentLabel,
        )
    }
}

/**
 * Returns the modifier for the reader open settings row.
 */
@Composable
private fun Modifier.readerPopoverSettingsRowModifier(state: ReaderModeOverlayState): Modifier =
    fillMaxWidth()
        .heightIn(min = 44.dp)
        .clip(RoundedCornerShape(4.dp))
        .testTag("reader_open_settings_button")
        .clickable {
            state.appearanceOpen.value = false
            state.ext.actions.onOpenReaderSettings()
        }.padding(horizontal = 8.dp, vertical = 8.dp)
