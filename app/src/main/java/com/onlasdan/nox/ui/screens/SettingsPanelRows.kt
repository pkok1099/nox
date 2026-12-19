@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Toggle row of the settings entries list.
 */
@Composable
private fun SettingsToggleEntryRow(
    entry: SettingEntry,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val colors = LocalNoxColors.current
    val focusManager = LocalFocusManager.current
    val onToggleClick = {
        focusManager.clearFocus()
        onToggle()
    }
    NoxRowItem(
        title = entry.title,
        subtitle = entry.subtitle,
        leadingIcon = entry.icon,
        showChevron = false,
        onClick = onToggleClick,
        toggleChecked = checked,
        content = {
            NoxToggleSwitch(checked = checked, onCheckedChange = null, colors = colors)
        },
        modifier = Modifier.testTag(entry.testTag),
        colors = colors,
    )
}

/**
 * Navigation row of the settings entries list.
 */
@Composable
private fun SettingsNavEntryRow(entry: SettingEntry) {
    val focusManager = LocalFocusManager.current
    NoxRowItem(
        title = entry.title,
        subtitle = entry.subtitle,
        value = entry.value,
        leadingIcon = entry.icon,
        showChevron = entry.id != "clear_cache" && entry.onClick != null,
        onClick =
            entry.onClick?.let { action ->
                {
                    focusManager.clearFocus()
                    action()
                }
            },
        modifier = Modifier.testTag(entry.testTag),
        colors = LocalNoxColors.current,
    )
}

/**
 * Header item of one settings section in the entries list.
 */
private fun LazyListScope.settingsSectionHeader(sectionTitle: String) {
    item(key = "section_$sectionTitle", contentType = "section_header") {
        Text(
            text = sectionTitle,
            style = MaterialTheme.typography.labelSmall,
            color = LocalNoxColors.current.muted,
            letterSpacing = 0.8.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
        )
    }
}

/**
 * One settings section in the entries list: header plus its rows.
 */
private fun LazyListScope.settingsSection(sectionTitle: String, sectionEntries: List<SettingEntry>) {
    if (sectionTitle.isNotBlank()) {
        settingsSectionHeader(sectionTitle = sectionTitle)
    }
    items(
        items = sectionEntries,
        key = { it.id },
        contentType = {
            if (it.toggleChecked != null && it.onToggle != null) {
                "setting_toggle"
            } else {
                "setting_nav"
            }
        },
    ) { entry ->
        val toggleChecked = entry.toggleChecked
        val onToggle = entry.onToggle
        if (toggleChecked != null && onToggle != null) {
            SettingsToggleEntryRow(entry = entry, checked = toggleChecked, onToggle = onToggle)
        } else {
            SettingsNavEntryRow(entry = entry)
        }
    }
}

/**
 * Entries list of the settings panel body: empty state or grouped sections.
 */
@Composable
internal fun ColumnScope.SettingsEntriesList(
    filtered: List<SettingEntry>,
    groupedSections: Map<String, List<SettingEntry>>,
) {
    LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth().testTag("settings_lazy_column"),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        if (filtered.isEmpty()) {
            item(key = "empty_search") {
                Text(
                    text = stringResource(R.string.settings_no_results),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalNoxColors.current.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                )
            }
        } else {
            groupedSections.forEach { (sectionTitle, sectionEntries) ->
                settingsSection(sectionTitle = sectionTitle, sectionEntries = sectionEntries)
            }
        }
    }
}

/**
 * Padding of the settings panel header.
 */
private fun settingsPanelHeaderPadding(showBackButton: Boolean): PaddingValues =
    PaddingValues(
        start =
            if (showBackButton) {
                8.dp
            } else {
                16.dp
            },
        end = 16.dp,
        top = 4.dp,
        bottom = 8.dp,
    )

/**
 * Back button of the settings panel header.
 */
@Composable
private fun SettingsPanelBackButton(onBack: () -> Unit) {
    val colors = LocalNoxColors.current
    IconButton(
        onClick = onBack,
        modifier = Modifier.size(48.dp).testTag("settings_pill_back_button"),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = stringResource(R.string.prefs_back_to_menu),
            tint = colors.ink,
        )
    }
}

/**
 * Header of the settings panel: back button, title, and section label.
 */
@Composable
internal fun SettingsPanelHeader(showBackButton: Boolean, onBack: () -> Unit) {
    val colors = LocalNoxColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(settingsPanelHeaderPadding(showBackButton)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showBackButton) {
            SettingsPanelBackButton(onBack = onBack)
        }
        Text(
            text = stringResource(R.string.action_settings),
            style = MaterialTheme.typography.titleLarge,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(R.string.general_title),
            style = MaterialTheme.typography.labelLarge,
            color = colors.muted,
        )
    }
}
