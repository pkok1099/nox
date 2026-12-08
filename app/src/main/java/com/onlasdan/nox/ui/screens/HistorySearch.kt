@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Displays the history search leading icon.
 */
@Composable
internal fun HistorySearchLeadingIcon() {
    val colors = LocalNoxColors.current
    Icon(
        imageVector = Icons.Outlined.Search,
        contentDescription = null,
        tint = colors.muted,
    )
}

/**
 * Displays the history search clear icon.
 */
@Composable
internal fun HistorySearchClearIcon(onClearSearch: () -> Unit) {
    val colors = LocalNoxColors.current
    IconButton(
        onClick = onClearSearch,
        modifier = Modifier.testTag("history_search_clear"),
    ) {
        Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = stringResource(R.string.action_clear_search),
            tint = colors.muted,
        )
    }
}

/**
 * Returns the shared history search field colors.
 */
@Composable
internal fun historySearchFieldColors(colors: NoxColors): TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.hairline,
        focusedContainerColor = colors.softSurface,
        unfocusedContainerColor = colors.softSurface,
        cursorColor = colors.accent,
    )
