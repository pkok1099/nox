@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.BookmarkEntity

/**
 * State shared by the bookmark tag editor sections.
 */
internal data class BookmarkTagEditorState(
    val rawInput: String,
    val onRawInputChange: (String) -> Unit,
    val currentTags: List<String>,
    val suggestions: List<String>,
)

/**
 * Remembers the current bookmark tags for the given raw input.
 */
@Composable
internal fun rememberBookmarkCurrentTags(rawInput: String): List<String> =
    remember(rawInput) {
        com.onlasdan.nox.data.local
            .normalizeBookmarkTags(rawInput.split(','))
    }

/**
 * Remembers the bookmark tag suggestions.
 */
@Composable
internal fun rememberBookmarkTagSuggestions(existingTags: List<String>): List<String> {
    val presets =
        listOf(
            stringResource(R.string.data_tag_preset_work),
            stringResource(R.string.data_tag_preset_study),
            stringResource(R.string.data_tag_preset_news),
            stringResource(R.string.data_tag_preset_reference),
            stringResource(R.string.data_tag_preset_entertainment),
            stringResource(R.string.data_tag_preset_shopping),
        )
    return remember(existingTags, presets) {
        com.onlasdan.nox.data.local
            .normalizeBookmarkTags(existingTags + presets)
    }
}

/**
 * Displays the bookmark tag editor content.
 */
@Composable
internal fun BookmarkTagEditorContent(bookmark: BookmarkEntity, editorState: BookmarkTagEditorState) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = bookmark.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
        )
        BookmarkTagInputField(editorState)
        Text(
            text = stringResource(R.string.data_bookmarks_tag_editor_quick_pick),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        BookmarkTagSuggestionChips(editorState)
    }
}

/**
 * Displays the bookmark tag input field.
 */
@Composable
private fun BookmarkTagInputField(editorState: BookmarkTagEditorState) {
    OutlinedTextField(
        value = editorState.rawInput,
        onValueChange = { editorState.onRawInputChange(it) },
        label = { Text(stringResource(R.string.data_bookmarks_tag_editor_input_label)) },
        placeholder = { Text(stringResource(R.string.data_bookmarks_tag_editor_input_placeholder)) },
        singleLine = false,
        maxLines = 3,
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("bookmark_tags_input"),
    )
}

/**
 * Displays the bookmark tag suggestion chips.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BookmarkTagSuggestionChips(editorState: BookmarkTagEditorState) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        editorState.suggestions.forEach { tag ->
            val active = editorState.currentTags.any { it.equals(tag, ignoreCase = true) }
            FilterChip(
                selected = active,
                onClick = {
                    val next =
                        if (active) {
                            editorState.currentTags.filterNot { it.equals(tag, ignoreCase = true) }
                        } else {
                            editorState.currentTags + tag
                        }
                    editorState.onRawInputChange(next.joinToString(", "))
                },
                label = { Text(stringResource(R.string.data_bookmarks_tag_label, tag)) },
            )
        }
    }
}

/**
 * Displays the bookmark tag editor confirm button.
 */
@Composable
internal fun BookmarkTagEditorConfirmButton(editorState: BookmarkTagEditorState, onSave: (List<String>) -> Unit) {
    TextButton(
        onClick = { onSave(editorState.currentTags) },
        modifier = Modifier.testTag("bookmark_tags_save_button"),
    ) {
        Text(stringResource(R.string.action_save))
    }
}

/**
 * Displays the bookmark tag editor dismiss button.
 */
@Composable
internal fun BookmarkTagEditorDismissButton(onDismiss: () -> Unit) {
    TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.action_cancel))
    }
}
