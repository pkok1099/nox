@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Groups the connected option group arguments.
 */
internal data class NoxConnectedOptionGroupArgs(
    val label: String,
    val options: List<String>,
    val selected: String,
    val onSelect: (String) -> Unit,
)

/**
 * Displays a connected option group.
 */
@Composable
internal fun NoxConnectedOptionGroup(args: NoxConnectedOptionGroupArgs) {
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
                NoxConnectedOptionButton(args, index, option)
            }
        }
    }
}

/**
 * Displays one connected option button.
 */
@Composable
private fun RowScope.NoxConnectedOptionButton(
    args: NoxConnectedOptionGroupArgs,
    index: Int,
    option: String,
) {
    val colors = LocalNoxColors.current
    val isSelected = option == args.selected
    val shapes = connectedOptionButtonShapes(index, args.options.lastIndex)
    ToggleButton(
        checked = isSelected,
        onCheckedChange = { args.onSelect(option) },
        shapes = shapes,
        colors = connectedOptionButtonColors(colors),
        modifier =
            Modifier
                .weight(1f)
                .semantics { role = Role.RadioButton }
                .testTag("customize_${args.label.lowercase().replace(" ", "_")}_${option.lowercase()}"),
    ) {
        NoxConnectedOptionButtonText(option, isSelected)
    }
}

/**
 * Displays the connected option button text.
 */
@Composable
private fun NoxConnectedOptionButtonText(option: String, isSelected: Boolean) {
    Text(
        text = option,
        maxLines = 1,
        fontWeight =
            if (isSelected) {
                FontWeight.Bold
            } else {
                FontWeight.Medium
            },
    )
}

/**
 * Returns the shapes for a connected option button.
 */
@Composable
private fun connectedOptionButtonShapes(index: Int, lastIndex: Int): ToggleButtonShapes =
    when (index) {
        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
        lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
    }

/**
 * Returns the colors for a connected option button.
 */
@Composable
private fun connectedOptionButtonColors(colors: NoxColors): ToggleButtonColors =
    ToggleButtonDefaults.toggleButtonColors(
        containerColor = colors.surface,
        contentColor = colors.ink,
        checkedContainerColor = colors.accentDeep,
        checkedContentColor = Color.White,
    )
