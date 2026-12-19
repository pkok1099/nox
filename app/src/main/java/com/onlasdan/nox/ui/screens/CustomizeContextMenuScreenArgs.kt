@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.ContextMenuItem
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.components.contextMenuLabelText
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/** Arguments of [CustomizeContextMenuScreen]. */
internal data class CustomizeContextMenuScreenArgs(
    val settings: NoxSettings,
    val onBack: () -> Unit,
    val onToggleItem: (String) -> Unit,
    val onReset: () -> Unit,
    val inSheet: Boolean = false,
    val onCloseSheet: (() -> Unit)? = null,
)

/** Implementation of [CustomizeContextMenuScreen]. */
@Composable
internal fun CustomizeContextMenuScreenImpl(args: CustomizeContextMenuScreenArgs) {
    val colors = LocalNoxColors.current
    val state =
        CustomizeContextMenuScreenState(
            settings = args.settings,
            colors = colors,
            onBack = args.onBack,
            onToggleItem = args.onToggleItem,
            onReset = args.onReset,
            inSheet = args.inSheet,
            onCloseSheet = args.onCloseSheet,
        )
    CustomizeContextMenuContent(state)
}

/**
 * Holds the customize context menu screen state.
 */
private data class CustomizeContextMenuScreenState(
    val settings: NoxSettings,
    val colors: NoxColors,
    val onBack: () -> Unit,
    val onToggleItem: (String) -> Unit,
    val onReset: () -> Unit,
    val inSheet: Boolean,
    val onCloseSheet: (() -> Unit)?,
)

/**
 * Displays the customize context menu screen content.
 */
@Composable
private fun CustomizeContextMenuContent(state: CustomizeContextMenuScreenState) {
    val colors = state.colors
    if (!state.inSheet) {
        BackHandler { state.onBack() }
    }
    Column(
        modifier = Modifier.customizationColumnModifier(state.inSheet, colors),
    ) {
        NoxAdaptiveHeader(
            inSheet = state.inSheet,
            title = stringResource(R.string.customize_context_title),
            onBack = state.onBack,
            onCloseSheet = state.onCloseSheet,
            content = { CustomizeContextMenuResetButton(state.onReset) },
        )
        CustomizeContextMenuList(state)
    }
}

/**
 * Displays the customize context menu reset button.
 */
@Composable
private fun CustomizeContextMenuResetButton(onReset: () -> Unit) {
    val colors = LocalNoxColors.current
    TextButton(onClick = onReset) {
        Text(
            text = stringResource(R.string.action_reset),
            color = colors.accentLabel,
            fontWeight = FontWeight.Bold,
        )
    }
}

/**
 * Displays the customize context menu list.
 */
@Composable
private fun ColumnScope.CustomizeContextMenuList(state: CustomizeContextMenuScreenState) {
    LazyColumn(
        modifier =
            Modifier
                .weight(1f)
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
    ) {
        itemsIndexed(
            state.settings.contextMenuItems,
            key = { _, item -> item.id },
            contentType = { _, _ -> "context_menu_item" },
        ) { _, item ->
            CustomizeContextMenuItem(item, state)
        }
    }
}

/**
 * Displays one customize context menu item.
 */
@Composable
private fun CustomizeContextMenuItem(item: ContextMenuItem, state: CustomizeContextMenuScreenState) {
    NoxRowItem(
        title = contextMenuLabelText(item.id, item.label),
        colors = state.colors,
        showChevron = false,
        onClick = { state.onToggleItem(item.id) },
        toggleChecked = item.enabled,
        content = {
            NoxToggleSwitch(
                checked = item.enabled,
                onCheckedChange = null,
                colors = state.colors,
            )
        },
        modifier = Modifier.testTag("customize_context_item_${item.id}"),
    )
}
