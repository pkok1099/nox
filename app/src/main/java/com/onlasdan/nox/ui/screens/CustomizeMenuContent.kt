@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/** Arguments of [CustomizeMenuScreen]. */
internal data class CustomizeMenuScreenArgs(
    val activeItems: List<String>,
    val onBack: () -> Unit,
    val onToggleItem: (String) -> Unit,
    val onMoveItem: (String, Boolean) -> Unit,
    val onReset: () -> Unit,
    val inSheet: Boolean = false,
    val onCloseSheet: (() -> Unit)? = null,
)

/** Implementation of [CustomizeMenuScreen]. */
@Composable
internal fun CustomizeMenuScreenImpl(args: CustomizeMenuScreenArgs) {
    val query = remember { mutableStateOf("") }
    val labels = menuDisplayLabels()
    val state =
        CustomizeMenuScreenState(
            activeItems = args.activeItems,
            colors = LocalNoxColors.current,
            totalCount = NoxDefaults.allCustomizeMenuItems.size,
            available = customizeMenuAvailableItems(args.activeItems),
            filteredActive = customizeMenuFiltered(args.activeItems, query.value, labels),
            filteredAvailable =
                customizeMenuFiltered(customizeMenuAvailableItems(args.activeItems), query.value, labels),
            labels = labels,
            activeIndexByItem = rememberCustomizeMenuActiveIndex(args.activeItems),
            query = query,
            onBack = args.onBack,
            onToggleItem = args.onToggleItem,
            onMoveItem = args.onMoveItem,
            onReset = args.onReset,
            inSheet = args.inSheet,
            onCloseSheet = args.onCloseSheet,
        )
    CustomizeMenuContent(state)
}

/**
 * Holds the customize menu screen state.
 */
internal data class CustomizeMenuScreenState(
    val activeItems: List<String>,
    val colors: NoxColors,
    val totalCount: Int,
    val available: List<String>,
    val filteredActive: List<String>,
    val filteredAvailable: List<String>,
    val activeIndexByItem: Map<String, Int>,
    val labels: Map<String, String>,
    val query: MutableState<String>,
    val onBack: () -> Unit,
    val onToggleItem: (String) -> Unit,
    val onMoveItem: (String, Boolean) -> Unit,
    val onReset: () -> Unit,
    val inSheet: Boolean,
    val onCloseSheet: (() -> Unit)?,
)

/**
 * Displays the customize menu screen content.
 */
@Composable
private fun CustomizeMenuContent(state: CustomizeMenuScreenState) {
    val colors = state.colors
    if (!state.inSheet) {
        BackHandler { state.onBack() }
    }
    Column(
        modifier = Modifier.customizationColumnModifier(state.inSheet, colors),
    ) {
        NoxAdaptiveHeader(
            inSheet = state.inSheet,
            title = stringResource(R.string.browser_customize_title_count, state.totalCount),
            onBack = state.onBack,
            onCloseSheet = state.onCloseSheet,
            content = { CustomizeMenuResetButton(state.onReset) },
        )
        CustomizeMenuSearchField(state)
        CustomizeMenuList(state)
    }
}

/**
 * Returns the menu items matching the search query.
 */
private fun customizeMenuFiltered(
    items: List<String>,
    query: String,
    labels: Map<String, String>,
): List<String> =
    if (query.isBlank()) {
        items
    } else {
        items.filter { item ->
            val display = labels[item] ?: item
            item.contains(query, ignoreCase = true) || display.contains(query, ignoreCase = true)
        }
    }

/**
 * Displays the customize menu reset button.
 */
@Composable
private fun CustomizeMenuResetButton(onReset: () -> Unit) {
    val colors = LocalNoxColors.current
    TextButton(onClick = onReset, modifier = Modifier.testTag("customize_menu_reset")) {
        Text(
            text = stringResource(R.string.action_reset),
            color = colors.accentLabel,
            fontWeight = FontWeight.Bold,
        )
    }
}

/**
 * Displays the customize menu search field.
 */
@Composable
private fun ColumnScope.CustomizeMenuSearchField(state: CustomizeMenuScreenState) {
    OutlinedTextField(
        value = state.query.value,
        onValueChange = { state.query.value = it },
        placeholder = {
            Text(
                stringResource(R.string.browser_customize_search_hint, state.totalCount),
                color = state.colors.muted,
            )
        },
        leadingIcon = { CustomizeMenuSearchLeadingIcon() },
        singleLine = true,
        shape = RoundedCornerShape(4.dp),
        colors = customizeMenuTextFieldColors(state.colors),
        modifier =
            Modifier
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("customize_menu_search_input"),
    )
}

/**
 * Displays the customize menu search leading icon.
 */
@Composable
private fun CustomizeMenuSearchLeadingIcon() {
    val colors = LocalNoxColors.current
    Icon(
        imageVector = Icons.Outlined.Search,
        contentDescription = null,
        tint = colors.muted,
    )
}

/**
 * Returns the customize menu search field colors.
 */
@Composable
private fun customizeMenuTextFieldColors(colors: NoxColors): TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.hairline,
        focusedContainerColor = colors.softSurface,
        unfocusedContainerColor = colors.softSurface,
        cursorColor = colors.accent,
    )
