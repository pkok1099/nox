package com.onlasdan.nox.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Text input area of the search field.
 */
@Composable
internal fun RowScope.SearchFieldInputArea(
    query: String,
    onQueryChange: (String) -> Unit,
    style: SearchFieldInputStyle,
    mutedColor: Color = LocalNoxColors.current.muted,
    inputTestTag: String? = null,
) {
    SearchFieldInput(
        query = query,
        onQueryChange = onQueryChange,
        placeholder = style.placeholder,
        textColor = style.textColor,
        cursorColor = style.cursorColor,
        mutedColor = mutedColor,
        inputTestTag = inputTestTag,
    )
}

/**
 * Text input of the search field.
 */
@Composable
private fun RowScope.SearchFieldInput(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    textColor: Color = LocalNoxColors.current.ink,
    cursorColor: Color = LocalNoxColors.current.accent,
    mutedColor: Color = LocalNoxColors.current.muted,
    inputTestTag: String? = null,
) {
    val focusManager = LocalFocusManager.current
    val textFieldState = rememberSyncedTextFieldState(text = query, onTextChange = onQueryChange)
    BasicTextField(
        state = textFieldState,
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = TextStyle(color = textColor, fontSize = 13.sp, fontWeight = FontWeight.Medium),
        cursorBrush = SolidColor(cursorColor),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = { _ -> focusManager.clearFocus() },
        decorator =
            TextFieldDecorator { inner ->
                SearchFieldDecoration(textFieldState.text.toString(), placeholder, mutedColor, inner)
            },
        modifier =
            Modifier
                .weight(1f)
                .then(inputTestTag?.let { Modifier.testTag(it) } ?: Modifier),
    )
}

/**
 * Placeholder decoration of the search field input.
 */
@Composable
private fun SearchFieldDecoration(
    query: String,
    placeholder: String,
    mutedColor: Color = LocalNoxColors.current.muted,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (query.isEmpty()) {
            Text(
                text = placeholder,
                color = mutedColor,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        content()
    }
}

/**
 * Trailing content and clear button of the search field.
 */
@Composable
internal fun SearchFieldActions(
    query: String,
    onQueryChange: (String) -> Unit,
    clearStyle: SearchFieldClearStyle,
    content: (@Composable () -> Unit)? = null,
) {
    if (content != null) {
        content()
    }
    SearchFieldClearButton(
        query = query,
        onClear = { onQueryChange("") },
        clearTestTag = clearStyle.clearTestTag,
        clearContentDescription = clearStyle.clearContentDescription,
        mutedColor = clearStyle.mutedColor,
    )
}

/**
 * Clear button of the search field, shown only when there is text to clear.
 */
@Composable
private fun SearchFieldClearButton(
    query: String,
    onClear: () -> Unit,
    clearTestTag: String? = null,
    clearContentDescription: String? = null,
    mutedColor: Color = LocalNoxColors.current.muted,
) {
    if (query.isEmpty()) {
        return
    }
    val resolvedDescription = clearContentDescription ?: stringResource(R.string.action_clear_search)
    IconButton(onClick = onClear, modifier = Modifier.clearButtonModifier(clearTestTag)) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = resolvedDescription,
            tint = mutedColor,
            modifier = Modifier.size(16.dp),
        )
    }
}

/** Builds the clear-button modifier, adding its test tag when one is configured. */
private fun Modifier.clearButtonModifier(clearTestTag: String?): Modifier =
    size(44.dp).then(
        if (clearTestTag != null) {
            Modifier.testTag(clearTestTag)
        } else {
            Modifier
        },
    )
