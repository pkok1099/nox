package com.onlasdan.nox.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Content of the report abuse and page info sheets.
 */
@Composable
internal fun SheetInfoContent(sheet: NoxSheet, onDismissTop: () -> Unit) {
    when (sheet) {
        is NoxSheet.ReportAbuseSheet -> ReportAbuseContent(sheet = sheet, onDismissTop = onDismissTop)
        is NoxSheet.PageInfoSheet -> PageInfoContent(sheet = sheet, onDismissTop = onDismissTop)
        else -> Unit
    }
}

/**
 * Content of the padam confirm sheet.
 */
@Composable
internal fun PadamConfirmContent(sheet: NoxSheet.PadamConfirm, callbacks: SheetConfirmCallbacks) {
    Text(
        text = pluralStringResource(R.plurals.padam_confirm_message, sheet.tabCount, sheet.tabCount),
        style = MaterialTheme.typography.bodyMedium,
        color = LocalNoxColors.current.muted,
    )
    Spacer(modifier = Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        SheetCancelButton(
            onClick = callbacks.onDismissTop,
            label = stringResource(R.string.action_cancel),
            testTag = "padam_cancel_button",
        )
        SheetPrimaryButton(
            onClick = callbacks.onConfirmPadam,
            label = stringResource(R.string.padam_label),
            testTag = "padam_confirm_button",
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Content of the clear on exit sheet.
 */
@Composable
internal fun ClearOnExitContent(initialClearSelection: ClearDataSelection, callbacks: SheetConfirmCallbacks) {
    var selection by remember(initialClearSelection) { mutableStateOf(initialClearSelection) }
    ClearDataChecklist(
        selection = selection,
        onUpdate = { selection = it },
    )
    Spacer(modifier = Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        SheetCancelButton(
            onClick = callbacks.onDismissTop,
            label = stringResource(R.string.action_cancel_en),
        )
        SheetPrimaryButton(
            onClick = { callbacks.onConfirmClearOnExit(selection) },
            label = stringResource(R.string.clear_on_exit_confirm),
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Primary action button of a sheet: half-width in action rows, full-width for inputs.
 */
@Composable
internal fun SheetPrimaryButton(
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    fillWidth: Boolean = false,
    colors: NoxColors = LocalNoxColors.current,
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = colors.accentDeep, contentColor = Color.White),
        shape = RoundedCornerShape(4.dp),
        modifier =
            if (fillWidth) {
                Modifier.fillMaxWidth().height(48.dp)
            } else {
                modifier
                    .height(48.dp)
                    .then(
                        if (testTag != null) {
                            Modifier.testTag(testTag)
                        } else {
                            Modifier
                        },
                    )
            },
    ) {
        Text(label, fontWeight = FontWeight.Bold)
    }
}

/**
 * Cancel button of a sheet action row.
 */
@Composable
private fun RowScope.SheetCancelButton(
    onClick: () -> Unit,
    label: String,
    testTag: String? = null,
    colors: NoxColors = LocalNoxColors.current,
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = colors.softSurface, contentColor = colors.ink),
        shape = RoundedCornerShape(4.dp),
        modifier =
            Modifier
                .weight(1f)
                .height(48.dp)
                .then(
                    if (testTag != null) {
                        Modifier.testTag(testTag)
                    } else {
                        Modifier
                    },
                ),
    ) {
        Text(label, fontWeight = FontWeight.Bold)
    }
}

/**
 * Colors of a text field inside a sheet.
 */
@Composable
internal fun sheetTextFieldColors(colors: NoxColors = LocalNoxColors.current): TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
        focusedLabelColor = colors.accentLabel,
        unfocusedLabelColor = colors.muted,
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.hairline,
        focusedContainerColor = colors.softSurface,
        unfocusedContainerColor = colors.softSurface,
        cursorColor = colors.accent,
    )

/**
 * Labeled text field of a sheet input.
 */
@Composable
internal fun SheetTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    colors: TextFieldColors = sheetTextFieldColors(),
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        colors = colors,
        modifier = Modifier.fillMaxWidth(),
    )
}
