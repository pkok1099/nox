package com.onlasdan.nox.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Cached
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.DownloadEntity
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.components.NoxConfirmDialog
import com.onlasdan.nox.ui.components.NoxConfirmDialogArgs
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Displays one download list item with its status and overflow menu.
 */
@Composable
internal fun DownloadsListItem(dl: DownloadEntity, state: DownloadsScreenState) {
    val colors = LocalNoxColors.current
    val statusLabel = downloadItemStatusLabel(dl.status)
    NoxRowItem(
        title = dl.fileName,
        subtitle = UrlHelper.formatBytes(dl.sizeBytes),
        leadingIcon = Icons.Outlined.Description,
        onClick = { state.args.onDownloadClick(dl) },
        colors = colors,
        modifier = Modifier.testTag("downloads_item_${dl.id}"),
        content = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                )
                DownloadsItemMenu(dl, state)
            }
        },
    )
}

/** Returns the localized display label of a stored status, or the raw value. */
@Composable
private fun downloadItemStatusLabel(status: String): String {
    val statusRes = downloadStatusLabelRes(status)
    return if (statusRes != null) {
        stringResource(statusRes)
    } else {
        status
    }
}

/**
 * Displays the overflow menu button of one download item.
 */
@Composable
private fun DownloadsItemMenu(dl: DownloadEntity, state: DownloadsScreenState) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.testTag("downloads_item_menu_${dl.id}"),
        ) {
            Icon(
                imageVector = Icons.Outlined.MoreVert,
                contentDescription = stringResource(R.string.downloads_item_actions),
                tint = LocalNoxColors.current.muted,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DownloadsOpenMenuItem(dl, state, onClose = { expanded = false })
            DownloadsCopyMenuItem(dl, state, onClose = { expanded = false })
            DownloadsRetryMenuItem(dl, state, onClose = { expanded = false })
            DownloadsDeleteMenuItem(dl, state, onClose = { expanded = false })
        }
    }
}

/**
 * Displays the open-file action of one download item.
 */
@Composable
private fun DownloadsOpenMenuItem(
    dl: DownloadEntity,
    state: DownloadsScreenState,
    onClose: () -> Unit,
) {
    DownloadsMenuItem(
        labelRes = R.string.downloads_action_open,
        icon = Icons.AutoMirrored.Outlined.OpenInNew,
        onClick = {
            onClose()
            state.args.onDownloadClick(dl)
        },
        testTag = "downloads_action_open_${dl.id}",
    )
}

/**
 * Displays the copy-URL action of one download item.
 */
@Composable
private fun DownloadsCopyMenuItem(
    dl: DownloadEntity,
    state: DownloadsScreenState,
    onClose: () -> Unit,
) {
    DownloadsMenuItem(
        labelRes = R.string.data_sniffer_copy_url,
        icon = Icons.Outlined.ContentCopy,
        onClick = {
            onClose()
            state.args.onCopyDownloadUrl(dl)
        },
        testTag = "downloads_action_copy_${dl.id}",
    )
}

/**
 * Displays the retry action for eligible failed downloads only.
 */
@Composable
private fun DownloadsRetryMenuItem(
    dl: DownloadEntity,
    state: DownloadsScreenState,
    onClose: () -> Unit,
) {
    if (canRetryDownload(dl)) {
        DownloadsMenuItem(
            labelRes = R.string.downloads_action_retry,
            icon = Icons.Outlined.Cached,
            onClick = {
                onClose()
                state.args.onRetryDownload(dl)
            },
            testTag = "downloads_action_retry_${dl.id}",
        )
    }
}

/**
 * Displays the delete-entry action of one download item.
 */
@Composable
private fun DownloadsDeleteMenuItem(
    dl: DownloadEntity,
    state: DownloadsScreenState,
    onClose: () -> Unit,
) {
    DownloadsMenuItem(
        labelRes = R.string.data_history_delete_entry,
        icon = Icons.Outlined.DeleteOutline,
        onClick = {
            onClose()
            state.listState.pendingDelete = dl
        },
        testTag = "downloads_action_delete_${dl.id}",
    )
}

/**
 * Displays one menu item of a download entry.
 */
@Composable
private fun DownloadsMenuItem(
    @StringRes labelRes: Int,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String? = null,
) {
    DropdownMenuItem(
        text = { Text(stringResource(labelRes)) },
        leadingIcon = { Icon(imageVector = icon, contentDescription = null) },
        onClick = onClick,
        modifier = testTag?.let { Modifier.testTag(it) } ?: Modifier,
    )
}

/**
 * Displays the delete-entry confirmation dialog when an entry is pending.
 */
@Composable
internal fun DownloadsDeleteDialog(state: DownloadsScreenState) {
    val pending = state.listState.pendingDelete ?: return
    NoxConfirmDialog(
        args =
            NoxConfirmDialogArgs(
                title = stringResource(R.string.downloads_delete_confirm_title),
                message = stringResource(R.string.downloads_delete_confirm_message),
                confirmLabel = stringResource(R.string.data_history_delete_entry),
                onConfirm = {
                    state.listState.pendingDelete = null
                    state.args.onDeleteDownload(pending)
                },
                onDismiss = { state.listState.pendingDelete = null },
                confirmTestTag = "downloads_delete_confirm_button",
                dismissTestTag = "downloads_delete_cancel_button",
            ),
    )
}
