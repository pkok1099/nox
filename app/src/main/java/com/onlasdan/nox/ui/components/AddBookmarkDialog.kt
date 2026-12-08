package com.onlasdan.nox.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Displays the nox add bookmark dialog.
 */
@Composable
public fun NoxAddBookmarkDialog(
    initialUrl: String = "",
    initialTitle: String = "",
    defaultFavorite: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (title: String, url: String, isFavorite: Boolean) -> Unit,
) {
    val colors = LocalNoxColors.current
    val formData = rememberAddBookmarkFormData(initialUrl, initialTitle, defaultFavorite)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.ink,
        title = { AddBookmarkDialogTitle() },
        text = { AddBookmarkDialogFields(formData) },
        confirmButton = { AddBookmarkDialogConfirmButton(formData, onSave) },
        dismissButton = { AddBookmarkDialogDismissButton(onDismiss) },
    )
}

/** Remembers the add bookmark form data. */
@Composable
private fun rememberAddBookmarkFormData(
    initialUrl: String,
    initialTitle: String,
    defaultFavorite: Boolean,
): AddBookmarkFormData {
    var urlInput by remember { mutableStateOf(initialUrl) }
    var titleInput by remember { mutableStateOf(initialTitle) }
    var isFavorite by remember { mutableStateOf(defaultFavorite) }
    return AddBookmarkFormData(
        titleInput = titleInput,
        onTitleChange = { titleInput = it },
        urlInput = urlInput,
        onUrlChange = { urlInput = it },
        isFavorite = isFavorite,
        onFavoriteChange = { isFavorite = it },
    )
}

/** Displays the add bookmark dialog title. */
@Composable
private fun AddBookmarkDialogTitle() {
    Text(
        text = stringResource(R.string.bookmarks_save_url),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
    )
}

/** Displays the add bookmark dialog fields. */
@Composable
private fun AddBookmarkDialogFields(data: AddBookmarkFormData) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AddBookmarkTitleField(data)
        AddBookmarkUrlField(data)
        AddBookmarkFavoriteRow(data)
    }
}

/** Displays the add bookmark title field. */
@Composable
private fun AddBookmarkTitleField(data: AddBookmarkFormData) {
    OutlinedTextField(
        value = data.titleInput,
        onValueChange = data.onTitleChange,
        label = { Text(stringResource(R.string.bookmarks_title_label)) },
        placeholder = { Text(stringResource(R.string.bookmarks_title_placeholder)) },
        singleLine = true,
        colors = addBookmarkFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("add_bookmark_title_input"),
    )
}

/** Displays the add bookmark url field. */
@Composable
private fun AddBookmarkUrlField(data: AddBookmarkFormData) {
    OutlinedTextField(
        value = data.urlInput,
        onValueChange = data.onUrlChange,
        label = { Text(stringResource(R.string.bookmarks_url_label)) },
        placeholder = { Text(stringResource(R.string.bookmarks_url_placeholder)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
        colors = addBookmarkFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("add_bookmark_url_input"),
    )
}
