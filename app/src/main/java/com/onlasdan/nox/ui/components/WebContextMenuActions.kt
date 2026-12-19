package com.onlasdan.nox.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Displays the web context menu actions list. */
@Composable
internal fun ContextMenuActionsList(data: ContextMenuData, callbacks: ContextMenuCallbacks) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(max = 380.dp)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
    ) {
        if (data.actions.isEmpty()) {
            ContextMenuEmptyState()
        }
        data.actions.forEachIndexed { idx, action ->
            ContextMenuActionItem(
                action = action,
                showDivider = idx < data.actions.lastIndex,
                onClick = {
                    callbacks.onDismiss()
                    callbacks.onAction(action.id, data.target)
                },
            )
        }
    }
}

/** Displays the empty web context menu actions state. */
@Composable
private fun ContextMenuEmptyState() {
    Text(
        text = stringResource(R.string.browser_web_context_empty),
        style = MaterialTheme.typography.bodyMedium,
        color = LocalNoxColors.current.muted,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
    )
}

/** Displays one web context menu action with its divider. */
@Composable
private fun ContextMenuActionItem(
    action: ContextActionRow,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    ContextMenuActionRow(action = action, onClick = onClick)
    if (showDivider) {
        ContextMenuActionDivider()
    }
}

/** Displays the divider between context menu actions. */
@Composable
private fun ContextMenuActionDivider() {
    HorizontalDivider(
        color = LocalNoxColors.current.divider.copy(alpha = 0.6f),
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

/** Displays one web context menu action row. */
@Composable
private fun ContextMenuActionRow(action: ContextActionRow, onClick: () -> Unit) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("context_menu_item_${action.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ContextMenuActionRowContent(action)
    }
}

/** Displays the icon and label of one web context menu action row. */
@Composable
private fun RowScope.ContextMenuActionRowContent(action: ContextActionRow) {
    Icon(
        imageVector = action.icon,
        contentDescription = null,
        tint = LocalNoxColors.current.muted,
        modifier = Modifier.size(20.dp),
    )
    val label = action.labelRes?.let { resource -> stringResource(resource) } ?: action.label
    Text(
        text = label,
        style = MaterialTheme.typography.bodyLarge,
        color = LocalNoxColors.current.ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
    )
}

/** Displays the web context menu dialog footer. */
@Composable
internal fun ContextMenuFooter(callbacks: ContextMenuCallbacks) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.End,
    ) {
        TextButton(
            onClick = callbacks.onDismiss,
            modifier = Modifier.height(44.dp).testTag("context_menu_close_button"),
        ) {
            Text(
                text = stringResource(R.string.action_close),
                color = LocalNoxColors.current.accentLabel,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
