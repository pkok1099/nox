@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.ReaderTheme
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Shapes of a reader theme button by its position in the group.
 */
@Composable
private fun readerThemeButtonShapes(index: Int, lastIndex: Int): ToggleButtonShapes =
    when (index) {
        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
        lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
    }

/**
 * Label of a reader theme button.
 */
@Composable
private fun ReaderThemeButtonLabel(theme: ReaderTheme, selected: Boolean) {
    Text(
        text = stringResource(SettingsDisplayLabels.readerTheme(theme)),
        fontSize = 13.sp,
        maxLines = 1,
        fontWeight =
            if (selected) {
                FontWeight.Bold
            } else {
                FontWeight.Medium
            },
    )
}

/**
 * Position and theme of a reader theme button.
 */
private data class ReaderThemeButtonConfig(
    val index: Int,
    val lastIndex: Int,
    val theme: ReaderTheme,
)

/**
 * One reader theme button in the theme group.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RowScope.ReaderThemeButton(
    config: ReaderThemeButtonConfig,
    selected: Boolean,
    onSelectTheme: (ReaderTheme) -> Unit,
) {
    val colors = LocalNoxColors.current
    ToggleButton(
        checked = selected,
        onCheckedChange = { onSelectTheme(config.theme) },
        shapes = readerThemeButtonShapes(index = config.index, lastIndex = config.lastIndex),
        colors =
            ToggleButtonDefaults.colors(
                containerColor = colors.surface,
                contentColor = colors.ink,
                checkedContainerColor = colors.accentDeep,
                checkedContentColor = Color.White,
            ),
        modifier =
            Modifier
                .weight(1f)
                .heightIn(min = 44.dp)
                .semantics { role = Role.RadioButton }
                .testTag("reader_theme_${config.theme.displayName}"),
    ) {
        ReaderThemeButtonLabel(theme = config.theme, selected = selected)
    }
}

/**
 * Theme button group of the reader mode screen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReaderThemeButtons(settings: NoxSettings, onSelectTheme: (ReaderTheme) -> Unit) {
    val readerThemes = ReaderTheme.entries
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        readerThemes.forEachIndexed { index, theme ->
            ReaderThemeButton(
                config = ReaderThemeButtonConfig(index = index, lastIndex = readerThemes.lastIndex, theme = theme),
                selected = settings.readerTheme == theme,
                onSelectTheme = onSelectTheme,
            )
        }
    }
}

/**
 * Appearance section header of the reader mode screen.
 */
@Composable
internal fun ReaderAppearanceHeader() {
    val colors = LocalNoxColors.current
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        stringResource(R.string.settings_reader_appearance),
        style = MaterialTheme.typography.bodyLarge,
        color = colors.ink,
    )
    Spacer(modifier = Modifier.height(12.dp))
}
