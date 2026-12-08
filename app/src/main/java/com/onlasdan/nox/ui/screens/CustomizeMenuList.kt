@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Displays the customize menu list.
 */
@Composable
internal fun ColumnScope.CustomizeMenuList(state: CustomizeMenuScreenState) {
    LazyColumn(
        modifier =
            Modifier
                .weight(1f)
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
    ) {
        customizeMenuActiveSection(state)
        customizeMenuAvailableSection(state)
    }
}

/**
 * Displays the active menu section of the customize menu list.
 */
private fun LazyListScope.customizeMenuActiveSection(state: CustomizeMenuScreenState) {
    customizeMenuActiveHeader(state)
    itemsIndexed(
        state.filteredActive,
        key = { _, item -> "active_$item" },
        contentType = { _, _ -> "active_menu_item" },
    ) { _, item ->
        val actualIndex = state.activeIndexByItem[item] ?: -1
        CustomizeMenuActiveItem(item, actualIndex, state)
    }
}

/**
 * Displays the available menu section of the customize menu list.
 */
private fun LazyListScope.customizeMenuAvailableSection(state: CustomizeMenuScreenState) {
    customizeMenuAvailableHeader(state)
    itemsIndexed(
        state.filteredAvailable,
        key = { _, item -> "avail_$item" },
        contentType = { _, _ -> "avail_menu_item" },
    ) { _, item ->
        CustomizeMenuAvailableItem(item, state)
    }
}

/**
 * Displays the active menu section header.
 */
private fun LazyListScope.customizeMenuActiveHeader(state: CustomizeMenuScreenState) {
    item(key = "hdr_active", contentType = "section_header") {
        Text(
            text =
                "Aktif di menu " +
                    "(${state.activeItems.size}/${state.totalCount}) — ketuk panah untuk urutkan atau - untuk lepas",
            style = MaterialTheme.typography.bodyMedium,
            color = state.colors.muted,
            modifier = Modifier.padding(vertical = 8.dp),
        )
    }
}

/**
 * Displays the available menu section header.
 */
private fun LazyListScope.customizeMenuAvailableHeader(state: CustomizeMenuScreenState) {
    item(key = "hdr_avail", contentType = "section_header") {
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Tersedia (${state.available.size} dari ${state.totalCount}) — ketuk + untuk tambah ke menu",
            style = MaterialTheme.typography.bodyMedium,
            color = state.colors.muted,
            modifier = Modifier.padding(vertical = 8.dp),
        )
    }
}

/**
 * Displays one active menu item.
 */
@Composable
private fun CustomizeMenuActiveItem(
    item: String,
    actualIndex: Int,
    state: CustomizeMenuScreenState,
) {
    Column {
        CustomizeMenuActiveItemRow(item, actualIndex, state)
        HorizontalDivider(color = state.colors.divider)
    }
}

/**
 * Displays one active menu item row.
 */
@Composable
private fun CustomizeMenuActiveItemRow(
    item: String,
    actualIndex: Int,
    state: CustomizeMenuScreenState,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = item,
            style = MaterialTheme.typography.bodyLarge,
            color = state.colors.ink,
            modifier = Modifier.weight(1f),
        )
        CustomizeMenuMoveUpButton(item, actualIndex, state)
        CustomizeMenuMoveDownButton(item, actualIndex, state)
        IconButton(
            onClick = { state.onToggleItem(item) },
            modifier = Modifier.size(48.dp),
        ) {
            Icon(Icons.Default.Remove, contentDescription = "Keluarkan", tint = state.colors.accentLabel)
        }
    }
}

/**
 * Returns the tint for a menu move button.
 */
private fun customizeMenuMoveTint(canMove: Boolean, colors: NoxColors): Color =
    if (canMove) {
        colors.ink
    } else {
        colors.muted.copy(alpha = 0.35f)
    }

/**
 * Displays the menu move up button.
 */
@Composable
private fun CustomizeMenuMoveUpButton(
    item: String,
    actualIndex: Int,
    state: CustomizeMenuScreenState,
) {
    IconButton(
        onClick = { state.onMoveItem(item, true) },
        enabled = actualIndex > 0,
        modifier = Modifier.size(48.dp),
    ) {
        Icon(
            Icons.Default.ArrowUpward,
            contentDescription = "Naik",
            tint = customizeMenuMoveTint(actualIndex > 0, state.colors),
        )
    }
}

/**
 * Displays the menu move down button.
 */
@Composable
private fun CustomizeMenuMoveDownButton(
    item: String,
    actualIndex: Int,
    state: CustomizeMenuScreenState,
) {
    IconButton(
        onClick = { state.onMoveItem(item, false) },
        enabled = actualIndex in 0 until state.activeItems.lastIndex,
        modifier = Modifier.size(48.dp),
    ) {
        Icon(
            Icons.Default.ArrowDownward,
            contentDescription = "Turun",
            tint = customizeMenuMoveTint(actualIndex in 0 until state.activeItems.lastIndex, state.colors),
        )
    }
}

/**
 * Displays one available menu item.
 */
@Composable
private fun CustomizeMenuAvailableItem(item: String, state: CustomizeMenuScreenState) {
    NoxRowItem(
        title = item,
        colors = state.colors,
        onClick = { state.onToggleItem(item) },
        content = {
            Icon(Icons.Default.Add, contentDescription = "Tambah", tint = state.colors.accentLabel)
        },
    )
}
