@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.theme.NoxColors
import kotlin.math.roundToInt

/**
 * Displays the favorite corner radius row.
 */
@Composable
internal fun CustomizationFavoriteCornerRadiusRow(state: CustomizationScreenState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(LOGO_CORNER_RADIUS_LABEL, style = MaterialTheme.typography.bodyLarge, color = state.colors.ink)
            Text("0–20dp", style = MaterialTheme.typography.bodyMedium, color = state.colors.muted)
        }
        Text(
            text =
                "${state.customization.favoriteCornerRadiusPercent}% · " +
                    "${(state.customization.favoriteCornerRadiusPercent * 0.2f).roundToInt()}dp",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = state.colors.accentLabel,
        )
    }
}

/**
 * Displays the favorite corner radius slider.
 */
@Composable
internal fun CustomizationFavoriteCornerRadiusSlider(state: CustomizationScreenState) {
    val valueRange = 0f..PERCENT_MAX_FLOAT
    val sliderState =
        remember(valueRange) {
            SliderState(value = state.customization.favoriteCornerRadiusPercent.toFloat(), trackRange = valueRange)
        }
    sliderState.value = state.customization.favoriteCornerRadiusPercent.toFloat()
    Slider(
        state = sliderState,
        onValueChange = { v ->
            state.onUpdateCustomization {
                it.copy(favoriteCornerRadiusPercent = v.roundToInt().coerceIn(0, PERCENT_MAX))
            }
        },
        colors = customizationFavoriteSliderColors(state.colors),
        modifier = Modifier.testTag("customize_favorite_corner_radius_slider"),
    )
}

/**
 * Returns the favorite corner radius slider colors.
 */
@Composable
private fun customizationFavoriteSliderColors(colors: NoxColors): SliderColors =
    SliderDefaults.colors(
        thumbColor = colors.accentLabel,
        activeTrackColor = colors.accent,
        inactiveTrackColor = colors.hairline,
        activeTickColor = colors.surface,
        inactiveTickColor = colors.muted,
    )

/**
 * Returns the search part value label.
 */
private fun customizationSearchPartValue(show: Boolean): String =
    if (show) {
        "Show"
    } else {
        "Hide"
    }

/**
 * Displays the search part row.
 */
@Composable
internal fun CustomizationSearchPartRow(state: CustomizationScreenState) {
    NoxRowItem(
        title = "Search part",
        value = customizationSearchPartValue(state.customization.searchPartShow),
        onClick = { state.onUpdateCustomization { it.copy(searchPartShow = !it.searchPartShow) } },
    )
}
