@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.ui.components.ClearDataChecklist
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * State shared by the clear data screen sections.
 */
internal data class ClearDataScreenState(
    val selection: MutableState<ClearDataSelection>,
    val onBack: () -> Unit,
    val onConfirmClear: (ClearDataSelection) -> Unit,
    val inSheet: Boolean,
    val onCloseSheet: (() -> Unit)?,
)

/**
 * Displays the clear data screen content.
 */
@Composable
internal fun ClearDataContent(state: ClearDataScreenState) {
    val colors = LocalNoxColors.current
    if (!state.inSheet) {
        BackHandler { state.onBack() }
    }
    Column(
        modifier = Modifier.dataScreenColumnModifier(state.inSheet, colors),
    ) {
        NoxAdaptiveHeader(
            inSheet = state.inSheet,
            title = stringResource(R.string.clear_data_title),
            onBack = state.onBack,
            onCloseSheet = state.onCloseSheet,
        )
        ClearDataOptions(state)
    }
}

/**
 * Displays the clear data options.
 */
@Composable
private fun ColumnScope.ClearDataOptions(state: ClearDataScreenState) {
    LazyColumn(
        modifier =
            Modifier
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item { ClearDataIntroText() }
        item {
            ClearDataChecklist(
                selection = state.selection.value,
                onUpdate = { state.selection.value = it },
            )
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
        item { ClearDataButtons(state) }
    }
}

/**
 * Displays the intro text of the clear data options.
 */
@Composable
private fun ClearDataIntroText() {
    val colors = LocalNoxColors.current
    Text(
        text = stringResource(R.string.data_clear_data_intro),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.muted,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

/**
 * Displays the clear data action buttons.
 */
@Composable
private fun ClearDataButtons(state: ClearDataScreenState) {
    val selection = state.selection.value
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ClearDataCancelButton(state.onBack)
        ClearDataConfirmButton(selection, state.onConfirmClear, state.onBack)
    }
}

/**
 * Displays the clear data cancel button.
 */
@Composable
private fun RowScope.ClearDataCancelButton(onBack: () -> Unit) {
    val colors = LocalNoxColors.current
    Button(
        onClick = onBack,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.softSurface,
                contentColor = colors.ink,
            ),
        shape = RoundedCornerShape(4.dp),
        modifier =
            Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("cleardata_cancel_button"),
    ) {
        Text(stringResource(R.string.action_cancel), fontWeight = FontWeight.Bold)
    }
}

/**
 * Displays the clear data confirm button.
 */
@Composable
private fun RowScope.ClearDataConfirmButton(
    selection: ClearDataSelection,
    onConfirmClear: (ClearDataSelection) -> Unit,
    onBack: () -> Unit,
) {
    val colors = LocalNoxColors.current
    Button(
        onClick = {
            onConfirmClear(selection)
            onBack()
        },
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.accentDeep,
                contentColor = Color.White,
            ),
        shape = RoundedCornerShape(4.dp),
        modifier =
            Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("cleardata_ok_button"),
    ) {
        Text(stringResource(R.string.data_clear_data_confirm), fontWeight = FontWeight.Bold)
    }
}
