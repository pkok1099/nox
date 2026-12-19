@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxSearchField
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Search state of the settings panel body.
 */
internal data class SettingsSearchState(
    val query: String,
    val filtered: List<SettingEntry>,
    val entries: List<SettingEntry>,
)

/**
 * Result count shown in the settings search field while filtering.
 */
@Composable
private fun SettingsSearchCount(filteredCount: Int, totalCount: Int) {
    val colors = LocalNoxColors.current
    Text(
        text = stringResource(R.string.prefs_count_ratio, filteredCount, totalCount),
        color =
            if (filteredCount > 0) {
                colors.accentLabel
            } else {
                colors.muted
            },
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

/**
 * Trailing content of the settings search field: the result count while filtering.
 */
@Composable
private fun settingsSearchTrailingContent(state: SettingsSearchState): (@Composable () -> Unit)? =
    if (state.query.isNotBlank()) {
        { SettingsSearchCount(filteredCount = state.filtered.size, totalCount = state.entries.size) }
    } else {
        null
    }

/**
 * Border color of the settings search field: accent while filtering.
 */
@Composable
private fun settingsSearchBorderColor(isFiltering: Boolean): Color {
    val colors = LocalNoxColors.current
    return if (isFiltering) {
        colors.accent
    } else {
        colors.hairline
    }
}

/**
 * Icon tint of the settings search field: accent label while filtering.
 */
@Composable
private fun settingsSearchIconTint(isFiltering: Boolean): Color {
    val colors = LocalNoxColors.current
    return if (isFiltering) {
        colors.accentLabel
    } else {
        colors.muted
    }
}

/**
 * Search field of the settings panel body.
 */
@Composable
internal fun SettingsSearchField(state: SettingsSearchState, onQueryChange: (String) -> Unit) {
    val colors = LocalNoxColors.current
    val isFiltering = state.query.isNotBlank()
    val borderColor = settingsSearchBorderColor(isFiltering = isFiltering)
    val iconTint = settingsSearchIconTint(isFiltering = isFiltering)
    val trailingContent = settingsSearchTrailingContent(state = state)
    NoxSearchField(
        query = state.query,
        onQueryChange = onQueryChange,
        placeholder = stringResource(R.string.prefs_search_placeholder),
        inputTestTag = "settings_search_input",
        clearTestTag = "settings_search_clear_button",
        clearContentDescription = stringResource(R.string.action_clear_search),
        containerColor = colors.softSurface,
        borderColor = borderColor,
        textColor = colors.ink,
        mutedColor = colors.muted,
        iconTint = iconTint,
        cursorColor = colors.accent,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        content = trailingContent,
    )
}
