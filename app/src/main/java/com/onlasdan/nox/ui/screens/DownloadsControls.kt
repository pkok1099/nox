package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxConfirmAction
import com.onlasdan.nox.ui.components.NoxConfirmActionArgs
import com.onlasdan.nox.ui.components.NoxSearchField
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Displays the downloads search field.
 */
@Composable
internal fun DownloadsSearchField(state: DownloadsScreenState) {
    NoxSearchField(
        query = state.listState.query,
        onQueryChange = { query -> state.listState.query = query },
        placeholder = stringResource(R.string.downloads_search_placeholder),
        modifier = Modifier.padding(vertical = 8.dp),
        inputTestTag = "downloads_search_input",
        clearTestTag = "downloads_search_clear_button",
        clearContentDescription = stringResource(R.string.action_clear_search),
    )
}

/**
 * Displays the downloads sort selector.
 */
@Composable
internal fun DownloadsSortControl(state: DownloadsScreenState) {
    var expanded by remember { mutableStateOf(false) }
    val currentLabel = stringResource(downloadSortLabelRes(state.listState.sort))
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        TextButton(
            onClick = { expanded = true },
            modifier = Modifier.testTag("downloads_sort_button"),
        ) {
            val colors = LocalNoxColors.current
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Sort,
                contentDescription = null,
                tint = colors.muted,
            )
            Text(text = stringResource(R.string.downloads_sort_button, currentLabel))
        }
        DownloadsSortMenu(state = state, expanded = expanded, onDismiss = { expanded = false })
    }
}

/**
 * Displays the downloads sort options.
 */
@Composable
private fun DownloadsSortMenu(
    state: DownloadsScreenState,
    expanded: Boolean,
    onDismiss: () -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DownloadSort.entries.forEach { option ->
            DownloadsSortItem(
                sort = option,
                selected = option == state.listState.sort,
                onClick = { chosen ->
                    state.listState.sort = chosen
                    onDismiss()
                },
            )
        }
    }
}

/**
 * Displays one selectable downloads sort option.
 */
@Composable
private fun DownloadsSortItem(
    sort: DownloadSort,
    selected: Boolean,
    onClick: (DownloadSort) -> Unit,
) {
    val testTag =
        when (sort) {
            DownloadSort.NEWEST -> "downloads_sort_newest"
            DownloadSort.OLDEST -> "downloads_sort_oldest"
            DownloadSort.NAME_AZ -> "downloads_sort_name"
            DownloadSort.STATUS -> "downloads_sort_status"
        }
    DropdownMenuItem(
        text = { Text(stringResource(downloadSortLabelRes(sort))) },
        leadingIcon = {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = stringResource(R.string.browser_selected),
                )
            }
        },
        onClick = { onClick(sort) },
        modifier = Modifier.testTag(testTag),
    )
}

/**
 * Displays the clear list action with its confirmation dialog.
 */
@Composable
internal fun DownloadsClearAction(onClearDownloads: () -> Unit) {
    NoxConfirmAction(
        args =
            NoxConfirmActionArgs(
                title = stringResource(R.string.downloads_clear_confirm_title),
                message = stringResource(R.string.downloads_clear_confirm_message),
                confirmLabel = stringResource(R.string.action_clear_all),
                confirmTestTag = "downloads_clear_confirm_button",
                onConfirm = onClearDownloads,
            ),
        trigger = { onClick -> DownloadsClearButton(onClick) },
    )
}

/**
 * Displays the clear list icon button that opens the confirmation dialog.
 */
@Composable
private fun DownloadsClearButton(onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag("downloads_clear_button"),
    ) {
        Icon(
            imageVector = Icons.Outlined.DeleteSweep,
            contentDescription = stringResource(R.string.downloads_clear_list),
            tint = LocalNoxColors.current.muted,
        )
    }
}
