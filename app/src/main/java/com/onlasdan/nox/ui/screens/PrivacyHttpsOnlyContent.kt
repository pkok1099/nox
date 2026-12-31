package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxConfirmDialog
import com.onlasdan.nox.ui.components.NoxConfirmDialogArgs
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.webview.HttpsOnlyAllowlist

private val ALLOWLIST_TEST_TAG_UNSAFE_CHARS = Regex("[^A-Za-z0-9.-]")

/** The exact HTTP allowlist section plus its add dialog. */
@Composable
internal fun HttpsOnlySettingsRows(args: PrivacyScreenArgs) {
    var showAddDialog by remember { mutableStateOf(false) }
    HttpsOnlyAllowlistHeader()
    HttpsOnlyAllowlistEntries(args)
    NoxRowItem(
        title = stringResource(R.string.https_only_allowlist_add),
        leadingIcon = Icons.Outlined.Add,
        showChevron = false,
        onClick = { showAddDialog = true },
        modifier = Modifier.testTag("https_only_allowlist_add"),
    )
    if (showAddDialog) {
        HttpAllowlistAddDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { input ->
                args.httpsOnlyActions.onAddAllowlist(input)
                showAddDialog = false
            },
        )
    }
}

/** Title and explanation of the exact HTTP allowlist. */
@Composable
private fun HttpsOnlyAllowlistHeader() {
    val colors = LocalNoxColors.current
    Text(
        text = stringResource(R.string.https_only_allowlist_title),
        style = MaterialTheme.typography.labelSmall,
        color = colors.muted,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
    )
    Text(
        text = stringResource(R.string.https_only_allowlist_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.muted,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

/** Stored allowlist entries, or the empty-state row. */
@Composable
private fun HttpsOnlyAllowlistEntries(args: PrivacyScreenArgs) {
    val entries =
        remember(args.settings.privacy.httpAllowlist) {
            HttpsOnlyAllowlist.canonicalEntries(args.settings)
        }
    if (entries.isEmpty()) {
        NoxRowItem(
            title = stringResource(R.string.https_only_allowlist_empty),
            showChevron = false,
        )
    } else {
        entries.forEachIndexed { index, entry -> HttpsOnlyAllowlistRow(args, entry, index) }
    }
}

/** One removable allowlist entry. */
@Composable
private fun HttpsOnlyAllowlistRow(
    args: PrivacyScreenArgs,
    entry: String,
    index: Int,
) {
    val colors = LocalNoxColors.current
    NoxRowItem(
        title = entry,
        showChevron = false,
        content = {
            IconButton(
                onClick = { args.httpsOnlyActions.onRemoveAllowlist(entry) },
                modifier =
                    Modifier
                        .size(48.dp)
                        .testTag(allowlistRemoveTestTag(index, entry)),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription =
                        stringResource(R.string.https_only_allowlist_remove_host, entry),
                    tint = colors.muted,
                )
            }
        },
    )
}

/** Builds a stable, punctuation-safe test tag for one allowlist entry. */
private fun allowlistRemoveTestTag(index: Int, entry: String): String {
    val safeEntry = entry.replace(ALLOWLIST_TEST_TAG_UNSAFE_CHARS, "_")
    return "https_only_allowlist_remove_${index}_$safeEntry"
}

/** Dialog that validates an exact HTTP host before adding it. */
@Composable
private fun HttpAllowlistAddDialog(onDismiss: () -> Unit, onAdd: (String) -> Unit) {
    var input by remember { mutableStateOf("") }
    val canonical = remember(input) { HttpsOnlyAllowlist.parseInput(input) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.https_only_allowlist_add_title)) },
        text = {
            HttpAllowlistField(input = input, invalid = input.isNotBlank() && canonical == null, onValueChange = {
                input =
                    it
            })
        },
        confirmButton = { HttpAllowlistConfirmButton(canonical = canonical, onAdd = onAdd) },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

/** Input field of the allowlist dialog with its validation message. */
@Composable
private fun HttpAllowlistField(
    input: String,
    invalid: Boolean,
    onValueChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = input,
            onValueChange = onValueChange,
            label = { Text(stringResource(R.string.https_only_allowlist_hint)) },
            isError = invalid,
            supportingText =
                if (invalid) {
                    { Text(stringResource(R.string.https_only_allowlist_invalid)) }
                } else {
                    null
                },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("https_only_allowlist_input"),
        )
    }
}

/** Confirm button of the allowlist dialog, enabled only for a valid canonical entry. */
@Composable
private fun HttpAllowlistConfirmButton(canonical: String?, onAdd: (String) -> Unit) {
    TextButton(
        onClick = { canonical?.let(onAdd) },
        enabled = canonical != null,
        modifier = Modifier.testTag("https_only_allowlist_add_confirm"),
    ) {
        Text(stringResource(R.string.https_only_allowlist_add))
    }
}

/** Confirmation shown before turning HTTPS-only off. */
@Composable
internal fun HttpsOnlyDisableDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    NoxConfirmDialog(
        NoxConfirmDialogArgs(
            title = stringResource(R.string.https_only_disable_title),
            message = stringResource(R.string.https_only_disable_message),
            confirmLabel = stringResource(R.string.https_only_action_disable),
            onConfirm = onConfirm,
            onDismiss = onDismiss,
            confirmTestTag = "https_only_disable_confirm",
        ),
    )
}
