package com.onlasdan.nox.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Returns the add bookmark field colors. */
@Composable
internal fun addBookmarkFieldColors(): TextFieldColors {
    val colors = LocalNoxColors.current
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.accentLabel,
        unfocusedBorderColor = colors.hairline,
        focusedLabelColor = colors.accentLabel,
        unfocusedLabelColor = colors.muted,
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
    )
}

/** Displays the add bookmark favorite row. */
@Composable
internal fun AddBookmarkFavoriteRow(data: AddBookmarkFormData) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .toggleable(value = data.isFavorite, role = Role.Switch, onValueChange = data.onFavoriteChange)
                .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        AddBookmarkFavoriteLabel(data.isFavorite)
        NoxToggleSwitch(
            checked = data.isFavorite,
            onCheckedChange = null,
        )
    }
}

/** Displays the add bookmark favorite label. */
@Composable
private fun AddBookmarkFavoriteLabel(isFavorite: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AddBookmarkFavoriteIcon(isFavorite)
        Text(
            text = stringResource(R.string.bookmarks_mark_favorite),
            style = MaterialTheme.typography.bodyMedium,
            color = LocalNoxColors.current.ink,
        )
    }
}

/** Displays the add bookmark favorite icon. */
@Composable
private fun AddBookmarkFavoriteIcon(isFavorite: Boolean) {
    Icon(
        imageVector =
            if (isFavorite) {
                Icons.Filled.Star
            } else {
                Icons.Outlined.StarOutline
            },
        contentDescription = null,
        tint =
            if (isFavorite) {
                LocalNoxColors.current.accent
            } else {
                LocalNoxColors.current.muted
            },
        modifier = Modifier.size(20.dp),
    )
}

/** Displays the add bookmark dialog confirm button. */
@Composable
internal fun AddBookmarkDialogConfirmButton(
    data: AddBookmarkFormData,
    onSave: (title: String, url: String, isFavorite: Boolean) -> Unit,
) {
    Button(
        onClick = { onSave(data.titleInput, data.urlInput, data.isFavorite) },
        enabled = data.urlInput.isNotBlank(),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = LocalNoxColors.current.accentDeep,
                contentColor = Color.White,
            ),
        modifier = Modifier.height(44.dp).testTag("add_bookmark_save_button"),
    ) {
        Text(stringResource(R.string.action_save))
    }
}

/** Displays the add bookmark dialog dismiss button. */
@Composable
internal fun AddBookmarkDialogDismissButton(onDismiss: () -> Unit) {
    TextButton(onClick = onDismiss, modifier = Modifier.height(44.dp)) {
        Text(stringResource(R.string.action_cancel), color = LocalNoxColors.current.muted)
    }
}
