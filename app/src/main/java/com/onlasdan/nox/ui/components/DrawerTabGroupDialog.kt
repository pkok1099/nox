package com.onlasdan.nox.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.LocalNoxColors

private const val TAB_GROUP_ORANGE: Long = 0xFFE4572EL

private const val TAB_GROUP_BLUE: Long = 0xFF3B82F6L

private const val TAB_GROUP_GREEN: Long = 0xFF22C55EL

private const val TAB_GROUP_PURPLE: Long = 0xFFA855F7L

private const val TAB_GROUP_PINK: Long = 0xFFEC4899L

private const val TAB_GROUP_AMBER: Long = 0xFFF59E0BL

internal val TAB_GROUP_PALETTE =
    listOf(
        TAB_GROUP_ORANGE, // Orange (default)
        TAB_GROUP_BLUE, // Blue
        TAB_GROUP_GREEN, // Green
        TAB_GROUP_PURPLE, // Purple
        TAB_GROUP_PINK, // Pink
        TAB_GROUP_AMBER, // Amber
    )

/** Name text field of the group name/color dialog. */
@Composable
private fun TabGroupNameField(nameDraft: String, onNameChange: (String) -> Unit) {
    OutlinedTextField(
        value = nameDraft,
        onValueChange = onNameChange,
        singleLine = true,
        label = { Text(stringResource(R.string.sidebar_group_name)) },
        modifier = Modifier.fillMaxWidth(),
    )
}

/** One color swatch in the group color palette. */
@Composable
private fun TabGroupColorSwatch(
    colorHex: Long,
    isSelected: Boolean,
    onSelect: () -> Unit,
) {
    val colors = LocalNoxColors.current
    Box(
        modifier = Modifier.size(44.dp).clickable { onSelect() },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(colorHex))
                    .then(
                        if (isSelected) {
                            Modifier.border(2.5.dp, colors.ink, CircleShape)
                        } else {
                            Modifier
                        },
                    ),
        )
    }
}

/** Color palette row of the group name/color dialog. */
@Composable
private fun TabGroupColorPalette(selectedColor: Long, onColorSelected: (Long) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TAB_GROUP_PALETTE.forEach { hex ->
            TabGroupColorSwatch(
                colorHex = hex,
                isSelected = selectedColor == hex,
                onSelect = { onColorSelected(hex) },
            )
        }
    }
}

/** Close-group button of the group name/color dialog. */
@Composable
private fun TabGroupCloseGroupButton(onCloseGroup: () -> Unit) {
    val colors = LocalNoxColors.current
    TextButton(
        onClick = onCloseGroup,
        modifier = Modifier.fillMaxWidth().height(44.dp),
    ) {
        Text(
            stringResource(R.string.sidebar_close_group),
            color = colors.accentLabel,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Confirm button of the group name/color dialog. */
@Composable
private fun TabGroupNameColorConfirmButton(confirmLabel: String, onConfirm: () -> Unit) {
    TextButton(
        onClick = onConfirm,
        modifier = Modifier.height(44.dp),
    ) { Text(confirmLabel) }
}

/** Dismiss button of the group name/color dialog. */
@Composable
private fun TabGroupNameColorDismissButton(onDismiss: () -> Unit) {
    TextButton(
        onClick = onDismiss,
        modifier = Modifier.height(44.dp),
    ) { Text(stringResource(R.string.action_cancel_en)) }
}

/** Arguments for the text content of the group name/color dialog. */
internal data class TabGroupNameColorContentArgs(
    val nameDraft: String,
    val onNameChange: (String) -> Unit,
    val selectedColor: Long,
    val onColorSelected: (Long) -> Unit,
    val onCloseGroup: (() -> Unit)?,
)

/** Arguments for the name and color editor of a tab group. */
internal data class TabGroupNameColorDialogArgs(
    val title: String,
    val initialName: String,
    val initialColorHex: Long,
    val confirmLabel: String,
    val onConfirm: (String, Long) -> Unit,
    val onDismiss: () -> Unit,
    val onCloseGroup: (() -> Unit)? = null,
)

/** Text content of the group name/color dialog. */
@Composable
private fun TabGroupNameColorDialogContent(args: TabGroupNameColorContentArgs) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TabGroupNameField(nameDraft = args.nameDraft, onNameChange = args.onNameChange)
        TabGroupColorPalette(selectedColor = args.selectedColor, onColorSelected = args.onColorSelected)
        if (args.onCloseGroup != null) {
            TabGroupCloseGroupButton(onCloseGroup = args.onCloseGroup)
        }
    }
}

/** Name and color editor for a tab group. */
@Composable
internal fun TabGroupNameColorDialog(args: TabGroupNameColorDialogArgs) {
    var nameDraft by remember(args.initialName) { mutableStateOf(args.initialName) }
    var selectedColor by remember(args.initialColorHex) { mutableLongStateOf(args.initialColorHex) }
    AlertDialog(
        onDismissRequest = args.onDismiss,
        title = { Text(args.title) },
        text = {
            TabGroupNameColorDialogContent(
                TabGroupNameColorContentArgs(
                    nameDraft = nameDraft,
                    onNameChange = { nameDraft = it },
                    selectedColor = selectedColor,
                    onColorSelected = { selectedColor = it },
                    onCloseGroup = args.onCloseGroup,
                ),
            )
        },
        confirmButton = {
            TabGroupNameColorConfirmButton(args.confirmLabel, { args.onConfirm(nameDraft, selectedColor) })
        },
        dismissButton = { TabGroupNameColorDismissButton(args.onDismiss) },
    )
}
