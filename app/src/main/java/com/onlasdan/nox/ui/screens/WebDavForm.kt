package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextFieldState
import androidx.compose.foundation.text.TextObfuscationMode
import androidx.compose.foundation.text.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.components.NoxCheckboxRow
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.theme.LocalNoxColors
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop

/** The content column of the WebDAV sync screen. */
@Composable
internal fun ColumnScope.WebDavSyncColumn(form: WebDavForm, ops: WebDavSyncOps) {
    Column(
        modifier =
            Modifier
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        WebDavFormFields(form)
        WebDavFormActions(form, ops)
        HorizontalDivider(color = LocalNoxColors.current.divider, modifier = Modifier.padding(vertical = 8.dp))
        WebDavBackupSection(ops)
        Spacer(modifier = Modifier.height(24.dp))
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
    val passwordState = rememberTextFieldState(initialText = form.credentials.plainPassword.value)
    LaunchedEffect(passwordState) {
        snapshotFlow { passwordState.text.toString() }.drop(1).collectLatest {
            form.credentials.plainPassword.value = it
        }
    }
    LaunchedEffect(form.credentials.plainPassword.value) {
        if (passwordState.text.toString() != form.credentials.plainPassword.value) {
            passwordState.setTextAndPlaceCursorAtEnd(form.credentials.plainPassword.value)
        }
    }
    OutlinedSecureTextField(
        state = passwordState,
        label = { Text("Password / App token") },
        textObfuscationMode =
            if (form.credentials.showPassword.value) {
                TextObfuscationMode.Visible
            } else {
                TextObfuscationMode.Hidden
            },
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
        content = {
            NoxToggleSwitch(checked = form.flags.autoSync.value, onCheckedChange = { form.flags.autoSync.value = it })
        },
    )
}
