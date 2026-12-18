package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.data.model.WebDavSyncSettings
import com.onlasdan.nox.data.repository.FullBackupSelection
import com.onlasdan.nox.ui.components.NoxCheckboxRow
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Renders the status, sync buttons and save button of the WebDAV form. */
@Composable
internal fun ColumnScope.WebDavFormActions(form: WebDavForm, ops: WebDavSyncOps) {
    WebDavStatusText(ops.cfg)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        WebDavUploadButton(form, ops)
        WebDavDownloadButton(form, ops)
    }
    TextButton(
        onClick = {
            ops.actions.onSaveWebDavConfig(form.currentDraft(ops.cfg), form.credentials.plainPassword.value)
        },
        modifier = Modifier.align(Alignment.End),
    ) {
        Text("Simpan pengaturan WebDAV", color = LocalNoxColors.current.accentLabel)
    }
}

/** Renders the last-sync status text of the WebDAV form. */
@Composable
private fun WebDavStatusText(cfg: WebDavSyncSettings) {
    val colors = LocalNoxColors.current
    val syncTime = " · ${formatTimestamp(cfg.lastSyncAt)}".takeIf { cfg.lastSyncAt > 0L } ?: ""
    Text(
        text = "Status: ${cfg.lastSyncStatus}$syncTime",
        fontSize = 12.sp,
        color = colors.muted,
    )
}

/** Renders the WebDAV upload button. */
@Composable
private fun RowScope.WebDavUploadButton(form: WebDavForm, ops: WebDavSyncOps) {
    val colors = LocalNoxColors.current
    Button(
        onClick = { ops.actions.onUploadSync(form.currentDraft(ops.cfg), form.credentials.plainPassword.value) },
        enabled =
            !ops.isSyncing &&
                form.credentials.serverUrl.value
                    .trim()
                    .startsWith("http"),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.accentDeep,
                contentColor = Color.White,
            ),
        modifier = Modifier.weight(1f).height(48.dp).testTag("webdav_upload_button"),
    ) {
        Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        WebDavUploadButtonLabel(ops.isSyncing)
    }
}

/** The label of the WebDAV upload button. */
@Composable
private fun WebDavUploadButtonLabel(isSyncing: Boolean) {
    Text(
        text =
            if (isSyncing) {
                "Sync…"
            } else {
                "Unggah"
            },
    )
}

/** Renders the WebDAV download button. */
@Composable
private fun RowScope.WebDavDownloadButton(form: WebDavForm, ops: WebDavSyncOps) {
    val colors = LocalNoxColors.current
    OutlinedButton(
        onClick = { ops.actions.onDownloadSync(form.currentDraft(ops.cfg), form.credentials.plainPassword.value) },
        enabled =
            !ops.isSyncing &&
                form.credentials.serverUrl.value
                    .trim()
                    .startsWith("http"),
        modifier = Modifier.weight(1f).height(48.dp).testTag("webdav_download_button"),
    ) {
        Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Unduh")
    }
}

/** Renders the local backup and restore section of the WebDAV screen. */
@Composable
internal fun WebDavBackupSection(ops: WebDavSyncOps) {
    val colors = LocalNoxColors.current
    Text(
        text = "Backup & Restore Lokal",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = colors.ink,
    )
    Text(
        text =
            "Pilih jenis data yang disertakan dalam satu file JSON. " +
                "Kata sandi tersimpan hanya dalam bentuk terenkripsi.",
        fontSize = 12.sp,
        color = colors.muted,
    )
    WebDavBackupSelectionCheckboxes(ops)
    WebDavExportRow(ops)
    WebDavImportRow(ops)
}

/** Renders one checkbox per data type of the local backup selection. */
@Composable
private fun WebDavBackupSelectionCheckboxes(ops: WebDavSyncOps) {
    val selection = ops.backupSelection.value
    val update = { next: FullBackupSelection -> ops.backupSelection.value = next }
    NoxCheckboxRow(
        label = "Favorites",
        checked = selection.favorites,
        onToggle = { update(selection.copy(favorites = !selection.favorites)) },
    )
    NoxCheckboxRow(
        label = "Bookmarks",
        checked = selection.bookmarks,
        onToggle = { update(selection.copy(bookmarks = !selection.bookmarks)) },
    )
    NoxCheckboxRow(
        label = "Settings",
        checked = selection.settings,
        onToggle = { update(selection.copy(settings = !selection.settings)) },
    )
    NoxCheckboxRow(
        label = "Scripts",
        checked = selection.scripts,
        onToggle = { update(selection.copy(scripts = !selection.scripts)) },
    )
    NoxCheckboxRow(
        label = "Ad filters",
        checked = selection.adFilters,
        onToggle = { update(selection.copy(adFilters = !selection.adFilters)) },
    )
    NoxCheckboxRow(
        label = "History",
        checked = selection.history,
        onToggle = { update(selection.copy(history = !selection.history)) },
    )
    NoxCheckboxRow(
        label = "Tabs",
        checked = selection.tabs,
        onToggle = { update(selection.copy(tabs = !selection.tabs)) },
    )
    NoxCheckboxRow(
        label = "Downloads",
        checked = selection.downloads,
        onToggle = { update(selection.copy(downloads = !selection.downloads)) },
    )
    NoxCheckboxRow(
        label = "Saved passwords",
        checked = selection.savedPasswords,
        onToggle = { update(selection.copy(savedPasswords = !selection.savedPasswords)) },
    )
    NoxCheckboxRow(
        label = "Saved pages",
        checked = selection.savedPages,
        onToggle = { update(selection.copy(savedPages = !selection.savedPages)) },
    )
    NoxCheckboxRow(
        label = "Search history",
        checked = selection.searchHistory,
        onToggle = { update(selection.copy(searchHistory = !selection.searchHistory)) },
    )
}

/** Renders the export backup row of the WebDAV screen. */
@Composable
private fun WebDavExportRow(ops: WebDavSyncOps) {
    NoxRowItem(
        title = "Export data",
        subtitle = "Simpan bookmarks, settings, scripts, ad filters",
        leadingIcon = Icons.Outlined.Upload,
        onClick = { ops.exportLauncher.launch("nox-backup.json") },
        modifier = Modifier.testTag("export_full_data_row"),
    )
}

/** Renders the import backup row of the WebDAV screen. */
@Composable
private fun WebDavImportRow(ops: WebDavSyncOps) {
    NoxRowItem(
        title = "Import data",
        subtitle = "Pulihkan dari file backup JSON Nox",
        leadingIcon = Icons.Outlined.Download,
        onClick = { ops.importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
        modifier = Modifier.testTag("import_full_data_row"),
    )
}
