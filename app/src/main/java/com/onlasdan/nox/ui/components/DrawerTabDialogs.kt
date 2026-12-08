package com.onlasdan.nox.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.TabGroup
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/** Title of the long-press tab menu dialog. */
@Composable
private fun TabActionDialogTitle(tab: BrowserTab) {
    Text(
        text = tab.title.ifBlank { tab.domain.ifBlank { stringResource(R.string.tabs_title) } },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Arguments for the long-press tab menu dialog. */
internal data class TabActionDialogArgs(
    val tab: BrowserTab,
    val inGroup: Boolean,
    val hasGroups: Boolean,
    val onDismiss: () -> Unit,
    val onNewGroup: () -> Unit,
    val onMoveToGroup: () -> Unit,
    val onRemoveFromGroup: () -> Unit,
)

/** Arguments for the action buttons of the long-press tab menu dialog. */
internal data class TabActionDialogContentArgs(
    val hasGroups: Boolean,
    val inGroup: Boolean,
    val onNewGroup: () -> Unit,
    val onMoveToGroup: () -> Unit,
    val onRemoveFromGroup: () -> Unit,
)

/** Long-press tab menu dialog. */
@Composable
internal fun TabActionDialog(args: TabActionDialogArgs) {
    AlertDialog(
        onDismissRequest = args.onDismiss,
        title = { TabActionDialogTitle(args.tab) },
        text = {
            TabActionDialogContent(
                TabActionDialogContentArgs(
                    hasGroups = args.hasGroups,
                    inGroup = args.inGroup,
                    onNewGroup = args.onNewGroup,
                    onMoveToGroup = args.onMoveToGroup,
                    onRemoveFromGroup = args.onRemoveFromGroup,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = args.onDismiss, modifier = Modifier.height(44.dp)) {
                Text(stringResource(R.string.action_cancel_en))
            }
        },
    )
}

/** One full-width action button in the tab menu dialog. */
@Composable
private fun TabActionDialogButton(label: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(44.dp),
    ) {
        Text(label, modifier = Modifier.fillMaxWidth())
    }
}

/** Action buttons of the long-press tab menu dialog. */
@Composable
private fun TabActionDialogContent(args: TabActionDialogContentArgs) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TabActionDialogButton(label = stringResource(R.string.sidebar_new_group), onClick = args.onNewGroup)
        if (args.hasGroups) {
            TabActionDialogButton(label = stringResource(R.string.sidebar_move_to_group), onClick = args.onMoveToGroup)
        }
        if (args.inGroup) {
            TabActionDialogButton(
                label = stringResource(R.string.sidebar_remove_from_group),
                onClick = args.onRemoveFromGroup,
            )
        }
    }
}

/** Picker dialog for moving a tab to a group. */
@Composable
internal fun MoveToGroupDialog(
    tabGroups: List<TabGroup>,
    onDismiss: () -> Unit,
    onMoveToGroup: (Long) -> Unit,
) {
    val colors = LocalNoxColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.sidebar_move_to_group)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tabGroups.forEach { group ->
                    MoveToGroupRow(
                        group = group,
                        colors = colors,
                        onClick = { onMoveToGroup(group.id) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(44.dp)) {
                Text(stringResource(R.string.action_cancel_en))
            }
        },
    )
}

/** One group row in the move-to-group picker. */
@Composable
private fun MoveToGroupRow(
    group: TabGroup,
    colors: NoxColors,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(group.colorHex)))
        Text(text = group.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(text = "${group.memberTabIds.size}", style = MaterialTheme.typography.labelMedium, color = colors.muted)
    }
}
