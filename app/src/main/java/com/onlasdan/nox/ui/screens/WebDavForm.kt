package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.components.NoxCheckboxRow
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.components.obfuscationMode
import com.onlasdan.nox.ui.components.rememberSyncedTextFieldState
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** The content column of the WebDAV sync screen. */
@Composable
internal fun ColumnScope.WebDavSyncColumn(form: WebDavForm, ops: WebDavSyncOps) {
    LazyColumn(
        modifier =
            Modifier
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item { WebDavFormFields(form) }
        item { WebDavFormActions(form, ops) }
        item {
            HorizontalDivider(color = LocalNoxColors.current.divider, modifier = Modifier.padding(vertical = 8.dp))
        }
        item { WebDavBackupSection(ops) }
    }
}

/** Renders the header of the WebDAV sync screen. */
@Composable
internal fun WebDavSyncHeader(chrome: WebDavSyncChrome) {
    NoxAdaptiveHeader(
        inSheet = chrome.inSheet,
        title = "Sync & Backup",
        onBack = chrome.onBack,
        onCloseSheet = chrome.onCloseSheet,
    )
}

/** Renders the WebDAV server fields and sync options. */
@Composable
private fun WebDavFormFields(form: WebDavForm) {
    Text(
        text = "WebDAV Sync",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = LocalNoxColors.current.ink,
    )
    WebDavServerUrlField(form)
    WebDavUsernameField(form)
    WebDavPasswordField(form)
    WebDavAutoSyncRow(form)
    WebDavSyncCheckboxes(form)
    WebDavEncryptionSection(form)
}

/** Renders the sync-content checkboxes of the WebDAV form. */
@Composable
private fun WebDavSyncCheckboxes(form: WebDavForm) {
    NoxCheckboxRow(
        label = "Favorites",
        checked = form.flags.syncFavorites.value,
        onToggle = { form.flags.syncFavorites.value = !form.flags.syncFavorites.value },
    )
    NoxCheckboxRow(
        label = "Bookmarks",
        checked = form.flags.syncBookmarks.value,
        onToggle = { form.flags.syncBookmarks.value = !form.flags.syncBookmarks.value },
    )
    NoxCheckboxRow(
        label = "Settings",
        checked = form.flags.syncSettings.value,
        onToggle = { form.flags.syncSettings.value = !form.flags.syncSettings.value },
    )
    NoxCheckboxRow(
        label = "Scripts",
        checked = form.flags.syncScripts.value,
        onToggle = { form.flags.syncScripts.value = !form.flags.syncScripts.value },
    )
    NoxCheckboxRow(
        label = "Ad filters",
        checked = form.flags.syncAdFilters.value,
        onToggle = { form.flags.syncAdFilters.value = !form.flags.syncAdFilters.value },
    )
    NoxCheckboxRow(
        label = "History",
        checked = form.flags.syncHistory.value,
        onToggle = { form.flags.syncHistory.value = !form.flags.syncHistory.value },
    )
    NoxCheckboxRow(
        label = "Tabs",
        checked = form.flags.syncTabs.value,
        onToggle = { form.flags.syncTabs.value = !form.flags.syncTabs.value },
    )
    NoxCheckboxRow(
        label = "Downloads",
        checked = form.flags.syncDownloads.value,
        onToggle = { form.flags.syncDownloads.value = !form.flags.syncDownloads.value },
    )
    NoxCheckboxRow(
        label = "Saved passwords",
        checked = form.flags.syncSavedPasswords.value,
        onToggle = { form.flags.syncSavedPasswords.value = !form.flags.syncSavedPasswords.value },
    )
    NoxCheckboxRow(
        label = "Saved pages",
        checked = form.flags.syncSavedPages.value,
        onToggle = { form.flags.syncSavedPages.value = !form.flags.syncSavedPages.value },
    )
    NoxCheckboxRow(
        label = "Search history",
        checked = form.flags.syncSearchHistory.value,
        onToggle = { form.flags.syncSearchHistory.value = !form.flags.syncSearchHistory.value },
    )
}

/** Renders the post-quantum end-to-end encryption section of the WebDAV form. */
@Composable
private fun WebDavEncryptionSection(form: WebDavForm) {
    NoxRowItem(
        title = "Enkripsi ujung-ke-ujung (PQE)",
        subtitle = "ML-KEM-768 + AES-256-GCM, tanda tangan ML-DSA-65. Server hanya melihat ciphertext.",
        showChevron = false,
        onClick = { form.flags.encryptBackup.value = !form.flags.encryptBackup.value },
        toggleChecked = form.flags.encryptBackup.value,
        content = {
            NoxToggleSwitch(
                checked = form.flags.encryptBackup.value,
                onCheckedChange = null,
            )
        },
    )
    if (form.flags.encryptBackup.value) {
        WebDavBackupPassphraseField(form)
    }
}

/** Renders the backup passphrase field of the WebDAV form. */
@Composable
private fun WebDavBackupPassphraseField(form: WebDavForm) {
    val passphraseState =
        rememberSyncedTextFieldState(
            text = form.credentials.backupPassphrase.value,
            onTextChange = { form.credentials.backupPassphrase.value = it },
        )
    OutlinedSecureTextField(
        state = passphraseState,
        label = { Text("Passphrase enkripsi (min. 4 kata)") },
        textObfuscationMode = obfuscationMode(form.credentials.showBackupPassphrase.value),
        trailingIcon = {
            IconButton(onClick = {
                form.credentials.showBackupPassphrase.value =
                    !form.credentials.showBackupPassphrase.value
            }) {
                Icon(
                    imageVector =
                        Icons.Outlined.VisibilityOff.takeIf { form.credentials.showBackupPassphrase.value }
                            ?: Icons.Outlined.Visibility,
                    contentDescription = "Tampilkan passphrase",
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
    Text(
        text =
            "Minimal 4 kata dan 8 karakter. Passphrase ini satu-satunya kunci pemulihan; " +
                "simpan salinan file backup di tempat offline sebagai cadangan kunci.",
        fontSize = 12.sp,
        color = LocalNoxColors.current.muted,
    )
}

/** Renders the WebDAV server URL field. */
@Composable
private fun WebDavServerUrlField(form: WebDavForm) {
    OutlinedTextField(
        value = form.credentials.serverUrl.value,
        onValueChange = { form.credentials.serverUrl.value = it },
        label = { Text("Server URL WebDAV") },
        placeholder = { Text("https://cloud.example.com/remote.php/dav/files/user/Nox") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("webdav_url_input"),
    )
}

/** Renders the WebDAV username field. */
@Composable
private fun WebDavUsernameField(form: WebDavForm) {
    OutlinedTextField(
        value = form.credentials.username.value,
        onValueChange = { form.credentials.username.value = it },
        label = { Text("Username") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Renders the WebDAV password field. */
@Composable
private fun WebDavPasswordField(form: WebDavForm) {
    val passwordState =
        rememberSyncedTextFieldState(
            text = form.credentials.plainPassword.value,
            onTextChange = { form.credentials.plainPassword.value = it },
        )
    OutlinedSecureTextField(
        state = passwordState,
        label = { Text("Password / App token") },
        textObfuscationMode = obfuscationMode(form.credentials.showPassword.value),
        trailingIcon = {
            IconButton(onClick = { form.credentials.showPassword.value = !form.credentials.showPassword.value }) {
                Icon(
                    imageVector =
                        Icons.Outlined.VisibilityOff.takeIf { form.credentials.showPassword.value }
                            ?: Icons.Outlined.Visibility,
                    contentDescription = "Tampilkan password",
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Renders the auto-sync row of the WebDAV form. */
@Composable
private fun WebDavAutoSyncRow(form: WebDavForm) {
    NoxRowItem(
        title = "Auto sync",
        subtitle = "Sinkronkan otomatis saat konfigurasi WebDAV terisi",
        showChevron = false,
        onClick = { form.flags.autoSync.value = !form.flags.autoSync.value },
        toggleChecked = form.flags.autoSync.value,
        content = {
            NoxToggleSwitch(checked = form.flags.autoSync.value, onCheckedChange = null)
        },
    )
}
