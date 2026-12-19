@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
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
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.LocalNoxColors
import kotlin.math.roundToInt

/**
 * Configuration of a font scale slider section.
 */
internal data class FontScaleConfig(
    @StringRes val titleRes: Int,
    val minPercent: Int,
    val maxPercent: Int,
    val testTag: String,
)

internal val UI_FONT_SCALE_CONFIG =
    FontScaleConfig(
        R.string.prefs_title_ui_font_scale,
        MIN_UI_FONT_SCALE_PERCENT,
        MAX_UI_FONT_SCALE_PERCENT,
        "font_ui_scale_slider",
    )

internal val WEB_FONT_SCALE_CONFIG =
    FontScaleConfig(
        R.string.prefs_title_webpage_text_size,
        MIN_WEB_TEXT_SIZE_PERCENT,
        MAX_WEB_TEXT_SIZE_PERCENT,
        "font_webpage_size_slider",
    )

/**
 * Header of a font scale slider section: title, range, and current value.
 */
@Composable
private fun FontScaleHeader(config: FontScaleConfig, scalePercent: Int) {
    val colors = LocalNoxColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(config.titleRes), style = MaterialTheme.typography.bodyLarge, color = colors.ink)
            Text(
                stringResource(R.string.prefs_font_scale_range, config.minPercent, config.maxPercent),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted,
            )
        }
        Text(
            text = stringResource(R.string.prefs_value_percent, scalePercent),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.accentLabel,
        )
    }
}

/**
 * Font scale slider section of the font settings screen.
 */
@Composable
internal fun FontScaleSection(
    config: FontScaleConfig,
    scalePercent: Int,
    onValueChange: (Int) -> Unit,
) {
    val colors = LocalNoxColors.current
    FontScaleHeader(config = config, scalePercent = scalePercent)
    val valueRange = config.minPercent.toFloat()..config.maxPercent.toFloat()
    val sliderState = remember(valueRange) { SliderState(value = scalePercent.toFloat(), trackRange = valueRange) }
    sliderState.value = scalePercent.toFloat()
    Slider(
        state = sliderState,
        onValueChange = {
            onValueChange(
                it.roundToInt().coerceIn(config.minPercent, config.maxPercent),
            )
        },
        colors =
            SliderDefaults.colors(
                thumbColor = colors.accentLabel,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.hairline,
                activeTickColor = colors.surface,
                inactiveTickColor = colors.muted,
            ),
        modifier = Modifier.testTag(config.testTag),
    )
}
