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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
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
        title = stringResource(R.string.data_webdav_title),
        onBack = chrome.onBack,
        onCloseSheet = chrome.onCloseSheet,
    )
}

/** Renders the WebDAV server fields and sync options. */
@Composable
private fun WebDavFormFields(form: WebDavForm) {
    Text(
        text = stringResource(R.string.data_webdav_section_title),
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
        label = stringResource(R.string.section_favorites),
        checked = form.flags.syncFavorites.value,
        onToggle = { form.flags.syncFavorites.value = !form.flags.syncFavorites.value },
    )
    NoxCheckboxRow(
        label = stringResource(R.string.bookmarks_bookmark),
        checked = form.flags.syncBookmarks.value,
        onToggle = { form.flags.syncBookmarks.value = !form.flags.syncBookmarks.value },
    )
    NoxCheckboxRow(
        label = stringResource(R.string.action_settings),
        checked = form.flags.syncSettings.value,
        onToggle = { form.flags.syncSettings.value = !form.flags.syncSettings.value },
    )
    NoxCheckboxRow(
        label = stringResource(R.string.data_scripts_title),
        checked = form.flags.syncScripts.value,
        onToggle = { form.flags.syncScripts.value = !form.flags.syncScripts.value },
    )
    NoxCheckboxRow(
        label = stringResource(R.string.data_webdav_ad_filters),
        checked = form.flags.syncAdFilters.value,
        onToggle = { form.flags.syncAdFilters.value = !form.flags.syncAdFilters.value },
    )
    NoxCheckboxRow(
        label = stringResource(R.string.history_title),
        checked = form.flags.syncHistory.value,
        onToggle = { form.flags.syncHistory.value = !form.flags.syncHistory.value },
    )
    NoxCheckboxRow(
        label = stringResource(R.string.tabs_title),
        checked = form.flags.syncTabs.value,
        onToggle = { form.flags.syncTabs.value = !form.flags.syncTabs.value },
    )
    NoxCheckboxRow(
        label = stringResource(R.string.downloads_title),
        checked = form.flags.syncDownloads.value,
        onToggle = { form.flags.syncDownloads.value = !form.flags.syncDownloads.value },
    )
    NoxCheckboxRow(
        label = stringResource(R.string.data_webdav_saved_passwords),
        checked = form.flags.syncSavedPasswords.value,
        onToggle = { form.flags.syncSavedPasswords.value = !form.flags.syncSavedPasswords.value },
    )
    NoxCheckboxRow(
        label = stringResource(R.string.data_saved_pages_title),
        checked = form.flags.syncSavedPages.value,
        onToggle = { form.flags.syncSavedPages.value = !form.flags.syncSavedPages.value },
    )
    NoxCheckboxRow(
        label = stringResource(R.string.data_webdav_search_history),
        checked = form.flags.syncSearchHistory.value,
        onToggle = { form.flags.syncSearchHistory.value = !form.flags.syncSearchHistory.value },
    )
}

/** Renders the post-quantum end-to-end encryption section of the WebDAV form. */
@Composable
private fun WebDavEncryptionSection(form: WebDavForm) {
    NoxRowItem(
        title = stringResource(R.string.data_webdav_e2e_title),
        subtitle = stringResource(R.string.data_webdav_e2e_subtitle),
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
        label = { Text(stringResource(R.string.data_webdav_passphrase_label)) },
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
                    contentDescription = stringResource(R.string.data_webdav_show_passphrase),
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
    Text(
        text = stringResource(R.string.data_webdav_passphrase_hint),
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
        label = { Text(stringResource(R.string.data_webdav_url_label)) },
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
        label = { Text(stringResource(R.string.vault_copy_username)) },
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
        label = { Text(stringResource(R.string.data_webdav_password_label)) },
        textObfuscationMode = obfuscationMode(form.credentials.showPassword.value),
        trailingIcon = {
            IconButton(onClick = { form.credentials.showPassword.value = !form.credentials.showPassword.value }) {
                Icon(
                    imageVector =
                        Icons.Outlined.VisibilityOff.takeIf { form.credentials.showPassword.value }
                            ?: Icons.Outlined.Visibility,
                    contentDescription = stringResource(R.string.data_webdav_show_password),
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
        title = stringResource(R.string.data_webdav_auto_sync_title),
        subtitle = stringResource(R.string.data_webdav_auto_sync_subtitle),
        showChevron = false,
        onClick = { form.flags.autoSync.value = !form.flags.autoSync.value },
        toggleChecked = form.flags.autoSync.value,
        content = {
            NoxToggleSwitch(checked = form.flags.autoSync.value, onCheckedChange = null)
        },
    )
}
