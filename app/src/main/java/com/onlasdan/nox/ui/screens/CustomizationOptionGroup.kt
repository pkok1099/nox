@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonColors
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * One stored option of a customization option group.
 */
internal data class CustomizationOption(
    val stored: String,
    @StringRes val labelRes: Int,
)

/**
 * Arguments of a customization option group whose display labels are localized.
 */
internal data class CustomizationOptionGroupArgs(
    val label: String,
    val testTagKey: String,
    val options: List<CustomizationOption>,
    val selected: String,
    val onSelect: (String) -> Unit,
)

/**
 * Display options of the logo width group.
 */
internal val CUSTOMIZATION_LOGO_WIDTH_OPTIONS =
    listOf(
        CustomizationOption(stored = "Adaptive", labelRes = R.string.prefs_value_adaptive),
        CustomizationOption(stored = "Fixed", labelRes = R.string.prefs_value_fixed),
    )

/**
 * Display options of the search bar style group.
 */
internal val CUSTOMIZATION_BAR_STYLE_OPTIONS =
    listOf(
        CustomizationOption(stored = "Line", labelRes = R.string.prefs_value_line),
        CustomizationOption(stored = "Filled", labelRes = R.string.prefs_value_filled),
    )

/**
 * Display options of the background theme color group.
 */
internal val CUSTOMIZATION_THEME_COLOR_OPTIONS =
    listOf(
        CustomizationOption(stored = "Light", labelRes = R.string.prefs_value_light),
        CustomizationOption(stored = "Dark", labelRes = R.string.prefs_value_dark),
    )

/**
 * Display options of the search location group.
 */
internal val CUSTOMIZATION_SEARCH_LOCATION_OPTIONS =
    listOf(
        CustomizationOption(stored = "Top", labelRes = R.string.prefs_value_top),
        CustomizationOption(stored = "Center", labelRes = R.string.prefs_value_center),
    )

/**
 * Display options of the backdrop style group.
 */
internal val CUSTOMIZATION_BACKDROP_OPTIONS =
    listOf(
        CustomizationOption(stored = "Blur", labelRes = R.string.prefs_value_blur),
        CustomizationOption(stored = "Solid", labelRes = R.string.prefs_value_solid),
        CustomizationOption(stored = "Transparan", labelRes = R.string.prefs_value_transparent),
    )

/**
 * Displays a connected option group with localized labels while keeping stored option values.
 */
@Composable
internal fun CustomizationOptionGroup(args: CustomizationOptionGroupArgs) {
    val colors = LocalNoxColors.current
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = args.label,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.ink,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        ) {
            args.options.forEachIndexed { index, option ->
                CustomizationOptionButton(args = args, index = index, option = option)
            }
        }
    }
}

/**
 * Displays one connected option button of a customization option group.
 */
@Composable
private fun RowScope.CustomizationOptionButton(
    args: CustomizationOptionGroupArgs,
    index: Int,
    option: CustomizationOption,
) {
    val colors = LocalNoxColors.current
    val isSelected = option.stored == args.selected
    ToggleButton(
        checked = isSelected,
        onCheckedChange = { args.onSelect(option.stored) },
        shapes = customizationOptionShapes(index = index, lastIndex = args.options.lastIndex),
        colors = customizationOptionColors(colors = colors),
        modifier = customizationOptionModifier(args = args, option = option),
    ) {
        Text(
            text = stringResource(option.labelRes),
            maxLines = 1,
            fontWeight =
                if (isSelected) {
                    FontWeight.Bold
                } else {
                    FontWeight.Medium
                },
        )
    }
}

/**
 * Returns the modifier of a connected option button, preserving its test tag.
 */
private fun RowScope.customizationOptionModifier(
    args: CustomizationOptionGroupArgs,
    option: CustomizationOption,
): Modifier =
    Modifier
        .weight(1f)
        .semantics { role = Role.RadioButton }
        .testTag("customize_${args.testTagKey}_${option.stored.lowercase()}")

/**
 * Returns the shapes for a connected option button.
 */
@Composable
private fun customizationOptionShapes(index: Int, lastIndex: Int): ToggleButtonShapes =
    when (index) {
        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
        lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
    }

/**
 * Returns the colors for a connected option button.
 */
@Composable
private fun customizationOptionColors(colors: NoxColors): ToggleButtonColors =
    ToggleButtonDefaults.colors(
        containerColor = colors.surface,
        contentColor = colors.ink,
        checkedContainerColor = colors.accentDeep,
        checkedContentColor = Color.White,
    )
