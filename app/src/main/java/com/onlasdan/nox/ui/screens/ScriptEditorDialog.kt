package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.UserScriptEntity
import com.onlasdan.nox.ui.theme.JetBrainsMono

/** Renders the script editor dialog. */
@Composable
internal fun ScriptEditorDialog(
    editingScript: UserScriptEntity?,
    onDismiss: () -> Unit,
    onSaveScript: (UserScriptEntity) -> Unit,
) {
    var fields by remember(editingScript) {
        mutableStateOf(
            ScriptEditorFields(
                name = editingScript?.name.orEmpty(),
                match = editingScript?.matchPattern ?: "*://*/*",
                sourceUrl = editingScript?.sourceUrl.orEmpty(),
                code = editingScript?.code.orEmpty(),
                editingScript = editingScript,
            ),
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(scriptEditorTitleRes(editingScript))) },
        text = { ScriptEditorDialogFields(fields) { fields = it } },
        confirmButton = { ScriptEditorConfirmButton(fields, onSaveScript, onDismiss) },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

/** Renders the fields of the script editor dialog. */
@Composable
private fun ScriptEditorDialogFields(fields: ScriptEditorFields, onFieldsChange: (ScriptEditorFields) -> Unit) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ScriptNameField(fields, onFieldsChange)
        ScriptMatchField(fields, onFieldsChange)
        ScriptSourceUrlField(fields, onFieldsChange)
        ScriptCodeField(fields, onFieldsChange)
    }
}

/** Renders the name field of the script editor dialog. */
@Composable
private fun ScriptNameField(fields: ScriptEditorFields, onFieldsChange: (ScriptEditorFields) -> Unit) {
    OutlinedTextField(
        value = fields.name,
        onValueChange = { onFieldsChange(fields.copy(name = it)) },
        label = { Text(stringResource(R.string.scripts_name_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Renders the match pattern field of the script editor dialog. */
@Composable
private fun ScriptMatchField(fields: ScriptEditorFields, onFieldsChange: (ScriptEditorFields) -> Unit) {
    OutlinedTextField(
        value = fields.match,
        onValueChange = { onFieldsChange(fields.copy(match = it)) },
        label = { Text(stringResource(R.string.scripts_match_label)) },
        placeholder = { Text("*://*.example.com/*") },
        singleLine = true,
        textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Renders the source URL field of the script editor dialog. */
@Composable
private fun ScriptSourceUrlField(fields: ScriptEditorFields, onFieldsChange: (ScriptEditorFields) -> Unit) {
    OutlinedTextField(
        value = fields.sourceUrl,
        onValueChange = { onFieldsChange(fields.copy(sourceUrl = it)) },
        label = { Text(stringResource(R.string.scripts_source_url_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Renders the code field of the script editor dialog. */
@Composable
private fun ScriptCodeField(fields: ScriptEditorFields, onFieldsChange: (ScriptEditorFields) -> Unit) {
    OutlinedTextField(
        value = fields.code,
        onValueChange = { onFieldsChange(fields.copy(code = it)) },
        label = { Text(stringResource(R.string.scripts_code_label)) },
        minLines = 5,
        maxLines = 10,
        textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Renders the save button of the script editor dialog. */
@Composable
private fun ScriptEditorConfirmButton(
    fields: ScriptEditorFields,
    onSaveScript: (UserScriptEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    val canSave = fields.name.isNotBlank() && (fields.code.isNotBlank() || fields.sourceUrl.startsWith("https://"))
    TextButton(
        onClick = {
            if (canSave) {
                onSaveScript(
                    UserScriptEntity(
                        id = fields.editingScript?.id ?: 0L,
                        name = fields.name.trim(),
                        matchPattern = fields.match.trim().ifBlank { "*://*/*" },
                        code = fields.code,
                        sourceUrl = fields.sourceUrl.trim(),
                        enabled = fields.editingScript?.enabled ?: true,
                        updatedAt = System.currentTimeMillis(),
                    ),
                )
                onDismiss()
            }
        },
    ) { Text(stringResource(R.string.action_save)) }
}
