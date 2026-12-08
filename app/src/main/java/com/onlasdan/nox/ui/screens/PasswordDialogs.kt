package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.TextFieldState
import androidx.compose.foundation.text.TextObfuscationMode
import androidx.compose.foundation.text.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop

/** Renders the add, export-warning and never-save dialogs of the password manager screen. */
@Composable
internal fun PasswordManagerDialogs(
    state: PasswordDialogState,
    input: PasswordDialogInput,
    actions: PasswordDialogActions,
) {
    if (state.visibility.showAdd) {
        AddPasswordDialog(
            onDismiss = { state.onVisibilityChange(state.visibility.copy(showAdd = false)) },
            onSavePassword = actions.onSavePassword,
        )
    }
    if (state.visibility.showExportWarning) {
        ExportWarningDialog(
            onDismiss = { state.onVisibilityChange(state.visibility.copy(showExportWarning = false)) },
            exportLauncher = input.exportLauncher,
        )
    }
    if (state.visibility.showNeverSave) {
        NeverSaveDialog(
            input = NeverSaveDialogInput(input.newNeverDomain, input.onNewNeverDomainChange),
            onDismiss = { state.onVisibilityChange(state.visibility.copy(showNeverSave = false)) },
            onAddNeverSaveDomain = actions.onAddNeverSaveDomain,
        )
    }
}

/** Renders the add-password dialog of the password manager screen. */
@Composable
private fun AddPasswordDialog(
    onDismiss: () -> Unit,
    onSavePassword: (id: Long, title: String, url: String, username: String, password: String) -> Unit,
) {
    var fields by remember {
        mutableStateOf(AddPasswordFields(title = "", url = "", username = "", password = "", showPw = false))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.vault_add_title)) },
        text = { AddPasswordDialogFields(fields) { fields = it } },
        confirmButton = {
            AddPasswordConfirmButton(fields, onSavePassword, onDismiss)
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

/** Renders the save button of the add-password dialog. */
@Composable
private fun AddPasswordConfirmButton(
    fields: AddPasswordFields,
    onSavePassword: (id: Long, title: String, url: String, username: String, password: String) -> Unit,
    onDismiss: () -> Unit,
) {
    TextButton(
        onClick = {
            if (fields.url.isNotBlank() && fields.password.isNotBlank()) {
                onSavePassword(
                    0L,
                    fields.title.trim(),
                    fields.url.trim(),
                    fields.username.trim(),
                    fields.password,
                )
                onDismiss()
            }
        },
    ) { Text(stringResource(R.string.action_save)) }
}

/** Renders the input fields of the add-password dialog. */
@Composable
private fun AddPasswordDialogFields(fields: AddPasswordFields, onFieldsChange: (AddPasswordFields) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AddPasswordTitleField(fields, onFieldsChange)
        AddPasswordUrlField(fields, onFieldsChange)
        AddPasswordUsernameField(fields, onFieldsChange)
        AddPasswordPasswordField(fields, onFieldsChange)
    }
}

/** Renders the site name field of the add-password dialog. */
@Composable
private fun AddPasswordTitleField(fields: AddPasswordFields, onFieldsChange: (AddPasswordFields) -> Unit) {
    OutlinedTextField(
        value = fields.title,
        onValueChange = { onFieldsChange(fields.copy(title = it)) },
        label = { Text(stringResource(R.string.vault_site_name_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Renders the URL field of the add-password dialog. */
@Composable
private fun AddPasswordUrlField(fields: AddPasswordFields, onFieldsChange: (AddPasswordFields) -> Unit) {
    OutlinedTextField(
        value = fields.url,
        onValueChange = { onFieldsChange(fields.copy(url = it)) },
        label = { Text(stringResource(R.string.vault_url_label)) },
        placeholder = { Text("https://example.com") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Renders the username field of the add-password dialog. */
@Composable
private fun AddPasswordUsernameField(fields: AddPasswordFields, onFieldsChange: (AddPasswordFields) -> Unit) {
    OutlinedTextField(
        value = fields.username,
        onValueChange = { onFieldsChange(fields.copy(username = it)) },
        label = { Text(stringResource(R.string.vault_username_email_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Renders the password field of the add-password dialog. */
@Composable
private fun AddPasswordPasswordField(fields: AddPasswordFields, onFieldsChange: (AddPasswordFields) -> Unit) {
    val passwordState = rememberTextFieldState(initialText = fields.password)
    val latestFields by rememberUpdatedState(fields)
    val latestOnFieldsChange by rememberUpdatedState(onFieldsChange)
    LaunchedEffect(passwordState) {
        snapshotFlow { passwordState.text.toString() }.drop(1).collectLatest {
            latestOnFieldsChange(latestFields.copy(password = it))
        }
    }
    LaunchedEffect(fields.password) {
        if (passwordState.text.toString() != fields.password) {
            passwordState.setTextAndPlaceCursorAtEnd(fields.password)
        }
    }
    OutlinedSecureTextField(
        state = passwordState,
        label = { Text(stringResource(R.string.vault_password_label)) },
        textObfuscationMode =
            if (fields.showPw) {
                TextObfuscationMode.Visible
            } else {
                TextObfuscationMode.Hidden
            },
        trailingIcon = {
            IconButton(onClick = { onFieldsChange(fields.copy(showPw = !fields.showPw)) }) {
                Icon(
                    Icons.Outlined.VisibilityOff.takeIf { fields.showPw } ?: Icons.Outlined.Visibility,
                    contentDescription = null,
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}
