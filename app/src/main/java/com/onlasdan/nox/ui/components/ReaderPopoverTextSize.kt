package com.onlasdan.nox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import kotlin.math.roundToInt

private const val MIN_READER_TEXT_SIZE_SP = 12

private const val MAX_READER_TEXT_SIZE_SP = 24

/**
 * Displays the reader text size controls.
 */
@Composable
internal fun ReaderPopoverTextSizeControls(state: ReaderModeOverlayState, panel: ReaderPanelColors) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ReaderPopoverTextSizeRow(state, panel)
        ReaderPopoverTextSizeSlider(state, panel)
    }
}

/**
 * Displays the reader text size row.
 */
@Composable
private fun ReaderPopoverTextSizeRow(state: ReaderModeOverlayState, panel: ReaderPanelColors) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        ReaderPopoverTextSizeLabel(panel)
        ReaderPopoverTextSizeButtons(state, panel)
    }
}

/**
 * Displays the reader text size label.
 */
@Composable
private fun ReaderPopoverTextSizeLabel(panel: ReaderPanelColors) {
    Text(
        text = stringResource(R.string.reader_text_size_label),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = panel.fg,
    )
}

/**
 * Displays the reader text size buttons.
 */
@Composable
private fun ReaderPopoverTextSizeButtons(state: ReaderModeOverlayState, panel: ReaderPanelColors) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ReaderPopoverTextSizeButton(state, panel, increase = false)
        Text(
            text = "${state.settings.readerTextSizeSp}sp",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = panel.fg,
        )
        ReaderPopoverTextSizeButton(state, panel, increase = true)
    }
}

/**
 * Displays a reader text size step button.
 */
@Composable
private fun ReaderPopoverTextSizeButton(
    state: ReaderModeOverlayState,
    panel: ReaderPanelColors,
    increase: Boolean,
) {
    OutlinedButton(
        onClick = {
            state.onReaderTextSizeChange(
                readerTextSizeStep(increase, state.settings.readerTextSizeSp),
            )
        },
        enabled = readerTextSizeButtonEnabled(increase, state.settings.readerTextSizeSp),
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, panel.muted.copy(alpha = 0.35f)),
        modifier =
            Modifier
                .height(44.dp)
                .testTag(
                    if (increase) {
                        "reader_text_larger"
                    } else {
                        "reader_text_smaller"
                    },
                ),
    ) {
        ReaderTextSizeButtonLabel(increase, panel)
    }
}

/** The "A+"/"A-" label of a reader text size step button. */
@Composable
private fun ReaderTextSizeButtonLabel(increase: Boolean, panel: ReaderPanelColors) {
    Text(
        text =
            if (increase) {
                "A+"
            } else {
                "A-"
            },
        color = panel.fg,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
    )
}

/**
 * Returns the next reader text size after a step.
 */
private fun readerTextSizeStep(increase: Boolean, size: Int): Int =
    if (increase) {
        (size + 1).coerceAtMost(MAX_READER_TEXT_SIZE_SP)
    } else {
        (size - 1).coerceAtLeast(MIN_READER_TEXT_SIZE_SP)
    }

/**
 * Returns whether a reader text size step button is enabled.
 */
private fun readerTextSizeButtonEnabled(increase: Boolean, size: Int): Boolean =
    if (increase) {
        size < MAX_READER_TEXT_SIZE_SP
    } else {
        size > MIN_READER_TEXT_SIZE_SP
    }

/**
 * Displays the reader text size slider.
 */
@Composable
private fun ReaderPopoverTextSizeSlider(state: ReaderModeOverlayState, panel: ReaderPanelColors) {
    val valueRange = MIN_READER_TEXT_SIZE_SP.toFloat()..MAX_READER_TEXT_SIZE_SP.toFloat()
    val sliderState =
        remember(valueRange) {
            SliderState(value = state.settings.readerTextSizeSp.toFloat(), steps = 11, trackRange = valueRange)
        }
    sliderState.value = state.settings.readerTextSizeSp.toFloat()
    Slider(
        state = sliderState,
        onValueChange = { state.onReaderTextSizeChange(it.roundToInt()) },
        colors =
            SliderDefaults.colors(
                thumbColor = state.colors.accent,
                activeTrackColor = state.colors.accent,
                inactiveTrackColor = panel.muted.copy(alpha = 0.25f),
            ),
    )
}
