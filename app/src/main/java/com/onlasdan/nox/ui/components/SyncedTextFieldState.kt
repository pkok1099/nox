package com.onlasdan.nox.ui.components

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop

/**
 * Remembers a [TextFieldState] kept in sync both ways with an externally owned [String].
 *
 * Field edits flow to [onTextChange] (skipping the initial emission), and external
 * changes to [text] are written back into the field with the cursor at the end.
 * The latest [onTextChange] is always used, so callers may close over fresh state.
 */
@Composable
internal fun rememberSyncedTextFieldState(text: String, onTextChange: (String) -> Unit): TextFieldState {
    val state = rememberTextFieldState(initialText = text)
    val latestOnTextChange by rememberUpdatedState(onTextChange)
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.drop(1).collectLatest { latestOnTextChange(it) }
    }
    LaunchedEffect(text) {
        if (state.text.toString() != text) {
            // Inline body of TextFieldState.setTextAndPlaceCursorAtEnd: that helper
            // (and TextFieldBuffer.placeCursorAtEnd) does not exist in compose 1.13.1.
            state.edit {
                replace(0, length, text)
                selection = TextRange(text.length)
            }
        }
    }
    return state
}

/**
 * Remembers a [TextFieldState] kept in sync both ways with an externally owned [TextFieldValue].
 *
 * Like [rememberSyncedTextFieldState] but text and selection travel together, so a
 * select-all initial state or a cursor-at-end fill is preserved exactly.
 */
@Composable
internal fun rememberSyncedTextFieldValueState(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
): TextFieldState {
    val state = rememberTextFieldState(initialText = value.text, initialSelection = value.selection)
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() to state.selection }
            .drop(1)
            .collectLatest { (text, selection) ->
                onValueChange(TextFieldValue(text = text, selection = selection))
            }
    }
    LaunchedEffect(value) {
        if (state.text.toString() != value.text || state.selection != value.selection) {
            state.edit {
                replace(0, length, value.text)
                selection = value.selection
            }
        }
    }
    return state
}

/**
 * Returns the text obfuscation mode for a password field: visible when the
 * password is shown, hidden otherwise.
 */
internal fun obfuscationMode(visible: Boolean): TextObfuscationMode {
    return if (visible) {
        TextObfuscationMode.Visible
    } else {
        TextObfuscationMode.Hidden
    }
}
