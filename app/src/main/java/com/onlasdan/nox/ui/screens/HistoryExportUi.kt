package com.onlasdan.nox.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Upload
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Remembers the history export launchers, registering both even when export is hidden.
 */
@Composable
internal fun rememberHistoryExportLaunchers(
    onExportJsonUri: ((android.net.Uri) -> Unit)?,
    onExportCsvUri: ((android.net.Uri) -> Unit)?,
): HistoryExportLaunchers {
    val jsonLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/json"),
        ) { uri ->
            if (uri != null) {
                onExportJsonUri?.invoke(uri)
            }
        }
    val csvLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("text/csv"),
        ) { uri ->
            if (uri != null) {
                onExportCsvUri?.invoke(uri)
            }
        }
    return HistoryExportLaunchers(json = jsonLauncher, csv = csvLauncher)
}

/**
 * Displays the history export action and its JSON/CSV format menu.
 */
@Composable
internal fun HistoryExportAction(state: HistoryScreenState) {
    if (!state.showExportAction) {
        return
    }
    var expanded by remember { mutableStateOf(false) }
    val colors = LocalNoxColors.current
    val label = stringResource(R.string.bookmarks_history_export)
    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.testTag("history_export_button"),
        ) {
            Icon(
                imageVector = Icons.Outlined.Upload,
                contentDescription = label,
                tint = colors.accentLabel,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            HistoryExportMenuItems(state = state, onDismiss = { expanded = false })
        }
    }
}

/**
 * Displays the export scope note above the JSON and CSV options.
 */
@Composable
private fun HistoryExportScopeNote() {
    Text(
        text = stringResource(R.string.bookmarks_history_export_scope_note),
        style = MaterialTheme.typography.bodySmall,
        color = LocalNoxColors.current.muted,
        modifier =
            Modifier
                .widthIn(max = 240.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

/**
 * Displays the JSON and CSV history export options.
 */
@Composable
private fun HistoryExportMenuItems(state: HistoryScreenState, onDismiss: () -> Unit) {
    HistoryExportScopeNote()
    HistoryExportMenuItem(
        label = R.string.bookmarks_history_export_json,
        testTag = "history_export_json_button",
        onClick = {
            onDismiss()
            launchHistoryExport(launcher = state.jsonExportLauncher, extension = "json")
        },
    )
    HistoryExportMenuItem(
        label = R.string.bookmarks_history_export_csv,
        testTag = "history_export_csv_button",
        onClick = {
            onDismiss()
            launchHistoryExport(launcher = state.csvExportLauncher, extension = "csv")
        },
    )
}

/** Displays one history export format option. */
@Composable
private fun HistoryExportMenuItem(
    @StringRes label: Int,
    testTag: String,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(stringResource(label)) },
        onClick = onClick,
        modifier = Modifier.testTag(testTag),
    )
}

/** Launches a timestamped history export document for [extension]. */
private fun launchHistoryExport(launcher: ActivityResultLauncher<String>, extension: String) {
    launchTimestampedDocument(launcher = launcher, prefix = "nox-history", extension = extension)
}
