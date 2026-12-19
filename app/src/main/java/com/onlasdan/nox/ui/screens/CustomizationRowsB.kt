@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.theme.NoxColors
import kotlin.math.roundToInt

/**
 * Displays the labels of the favorite corner radius row.
 */
@Composable
private fun RowScope.CustomizationCornerRadiusLabels(state: CustomizationScreenState) {
    val colors = state.colors
    Column(modifier = Modifier.weight(1f)) {
        Text(
            stringResource(R.string.prefs_title_corner_radius),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.ink,
        )
        Text(
            stringResource(R.string.prefs_favorite_corner_range),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
        )
    }
}

/**
 * Displays the favorite corner radius row.
 */
@Composable
internal fun CustomizationFavoriteCornerRadiusRow(state: CustomizationScreenState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CustomizationCornerRadiusLabels(state)
        Text(
            text =
                stringResource(
                    R.string.prefs_value_percent_dp,
                    state.customization.favoriteCornerRadiusPercent,
                    (state.customization.favoriteCornerRadiusPercent * FAVORITE_CORNER_RADIUS_FACTOR).roundToInt(),
                ),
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
@Composable
private fun customizationSearchPartValue(show: Boolean): String {
    val storedValue =
        if (show) {
            "Show"
        } else {
            "Hide"
        }
    return localizedValue(storedValue, SettingsOptionLabels.customizationOption(storedValue))
}

/**
 * Displays the search part row.
 */
@Composable
internal fun CustomizationSearchPartRow(state: CustomizationScreenState) {
    NoxRowItem(
        title = stringResource(R.string.prefs_title_search_part),
        value = customizationSearchPartValue(state.customization.searchPartShow),
        onClick = { state.onUpdateCustomization { it.copy(searchPartShow = !it.searchPartShow) } },
    )
}
