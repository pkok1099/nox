package com.onlasdan.nox.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Arguments of [NoxConfirmDialog].
 */
internal data class NoxConfirmDialogArgs(
    val title: String,
    val message: String,
    val confirmLabel: String,
    val onConfirm: () -> Unit,
    val onDismiss: () -> Unit,
    val confirmTestTag: String? = null,
    val dismissTestTag: String? = null,
)

/**
 * Arguments of [NoxConfirmAction].
 */
internal data class NoxConfirmActionArgs(
    val title: String,
    val message: String,
    val confirmLabel: String,
    val onConfirm: () -> Unit,
    val confirmTestTag: String? = null,
    val dismissTestTag: String? = null,
)

/**
 * Displays a reusable confirmation dialog for destructive actions.
 *
 * The dialog offers a cancel button and a confirmation button. Closing the
 * dialog from the cancel button, the back gesture or a tap outside it invokes
 * [NoxConfirmDialogArgs.onDismiss] without running the confirmed action.
 */
@Composable
internal fun NoxConfirmDialog(args: NoxConfirmDialogArgs) {
    val colors = LocalNoxColors.current
    AlertDialog(
        onDismissRequest = args.onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.ink,
        title = { NoxConfirmDialogTitle(args.title) },
        text = { NoxConfirmDialogMessage(args.message) },
        confirmButton = { NoxConfirmDialogConfirmButton(args) },
        dismissButton = { NoxConfirmDialogDismissButton(args) },
    )
}

/**
 * Displays the title of the confirmation dialog.
 */
@Composable
private fun NoxConfirmDialogTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
    )
}

/**
 * Displays the message of the confirmation dialog.
 */
@Composable
private fun NoxConfirmDialogMessage(message: String) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
    )
}

/**
 * Displays the confirmation button of the confirmation dialog.
 */
@Composable
private fun NoxConfirmDialogConfirmButton(args: NoxConfirmDialogArgs) {
    val colors = LocalNoxColors.current
    TextButton(
        onClick = args.onConfirm,
        modifier = args.confirmTestTag?.let { Modifier.testTag(it) } ?: Modifier,
    ) {
        Text(
            text = args.confirmLabel,
            color = colors.accentLabel,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * Displays the cancel button of the confirmation dialog.
 */
@Composable
private fun NoxConfirmDialogDismissButton(args: NoxConfirmDialogArgs) {
    val colors = LocalNoxColors.current
    TextButton(
        onClick = args.onDismiss,
        modifier = args.dismissTestTag?.let { Modifier.testTag(it) } ?: Modifier,
    ) {
        Text(
            text = stringResource(R.string.action_cancel),
            color = colors.muted,
            fontWeight = FontWeight.Medium,
        )
    }
}

/**
 * Hosts [NoxConfirmDialog] around a [trigger] that opens it.
 *
 * The dialog visibility stays local to this composable. Canceling closes the
 * dialog without running [NoxConfirmActionArgs.onConfirm]; confirming closes
 * the dialog before running it.
 */
@Composable
internal fun NoxConfirmAction(args: NoxConfirmActionArgs, trigger: @Composable (onClick: () -> Unit) -> Unit) {
    var visible by remember { mutableStateOf(false) }
    trigger { visible = true }
    if (visible) {
        NoxConfirmDialog(
            args =
                args.toDialogArgs(
                    onConfirm = {
                        visible = false
                        args.onConfirm()
                    },
                    onDismiss = { visible = false },
                ),
        )
    }
}

/**
 * Converts the action arguments into dialog arguments.
 */
private fun NoxConfirmActionArgs.toDialogArgs(onConfirm: () -> Unit, onDismiss: () -> Unit): NoxConfirmDialogArgs =
    NoxConfirmDialogArgs(
        title = title,
        message = message,
        confirmLabel = confirmLabel,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        confirmTestTag = confirmTestTag,
        dismissTestTag = dismissTestTag,
    )
