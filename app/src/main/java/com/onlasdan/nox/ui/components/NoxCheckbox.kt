package com.onlasdan.nox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Displays the clear data checklist.
 * @param selection the selection.
 * @param onUpdate the on update.
 */
@Composable
public fun ClearDataChecklist(selection: ClearDataSelection, onUpdate: (ClearDataSelection) -> Unit) {
    clearDataChecklistItems(selection).forEach { (label, checked, toggle) ->
        NoxCheckboxRow(
            label = label,
            checked = checked,
            onToggle = { onUpdate(toggle(selection)) },
        )
    }
}

/** Builds the label, checked state, and toggle callback of each clear-data checklist row. */
@Composable
private fun clearDataChecklistItems(
    selection: ClearDataSelection,
): List<Triple<String, Boolean, (ClearDataSelection) -> ClearDataSelection>> =
    listOf(
        Triple(stringResource(R.string.browser_clear_data_cache), selection.cache) { s -> s.copy(cache = !s.cache) },
        Triple(
            stringResource(R.string.browser_clear_data_form),
            selection.formData,
        ) { s -> s.copy(formData = !s.formData) },
        Triple(stringResource(R.string.history_title), selection.history) { s -> s.copy(history = !s.history) },
        Triple(stringResource(R.string.browser_clear_data_closed_tabs), selection.closedTabs) { s ->
            s.copy(closedTabs = !s.closedTabs)
        },
        Triple(stringResource(R.string.browser_clear_data_web_storage), selection.webStorage) { s ->
            s.copy(webStorage = !s.webStorage)
        },
        Triple(stringResource(R.string.browser_clear_data_cookies), selection.cookies) { s ->
            s.copy(cookies = !s.cookies)
        },
        Triple(
            stringResource(R.string.browser_clear_data_app_cache),
            selection.appCache,
        ) { s -> s.copy(appCache = !s.appCache) },
    )

/**
 * Displays the nox checkbox row.
 */
@Composable
public fun NoxCheckboxRow(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val colors = LocalNoxColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
                    .padding(horizontal = 4.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CheckboxBox(checked = checked)
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
        }
        HorizontalDivider(thickness = 1.dp, color = colors.divider)
    }
}

/**
 * Checkbox square of a checkbox row.
 */
@Composable
private fun CheckboxBox(checked: Boolean, colors: NoxColors = LocalNoxColors.current) {
    val boxColor =
        if (checked) {
            colors.accentDeep
        } else {
            Color.Transparent
        }
    val borderColor =
        if (checked) {
            colors.accentDeep
        } else {
            colors.hairline
        }
    Surface(
        modifier = Modifier.size(22.dp),
        shape = RoundedCornerShape(4.dp),
        color = boxColor,
        border = BorderStroke(2.dp, borderColor),
    ) {
        if (checked) {
            CheckboxCheckIcon()
        }
    }
}

/** The check mark shown inside a checked checkbox. */
@Composable
private fun CheckboxCheckIcon() {
    Box(contentAlignment = Alignment.Center) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(14.dp),
        )
    }
}

/**
 * Displays the tab count glyph icon.
 */
@Composable
public fun TabCountGlyphIcon(
    tabCount: Int,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val label = tabCountLabel(tabCount = tabCount)
    val fontSize = tabCountFontSize(tabCount = tabCount)
    val tabDescription = pluralStringResource(R.plurals.sidebar_tab_count, tabCount, tabCount)
    Box(
        modifier =
            modifier
                .size(21.dp)
                .border(width = 1.8.dp, color = tint, shape = RoundedCornerShape(5.dp))
                .semantics { contentDescription = tabDescription },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = tint,
            fontSize = fontSize,
            lineHeight = fontSize,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Display label of the tab count glyph.
 */
private fun tabCountLabel(tabCount: Int): String =
    if (tabCount > MAX_TAB_COUNT_DISPLAY) {
        "99+"
    } else {
        "$tabCount"
    }

/**
 * Font size of the tab count glyph.
 */
private fun tabCountFontSize(tabCount: Int): TextUnit =
    when {
        tabCount > MAX_TAB_COUNT_DISPLAY -> TAB_COUNT_LARGE_FONT_SP.sp
        tabCount >= TAB_COUNT_TWO_DIGIT_THRESHOLD -> TAB_COUNT_TWO_DIGIT_FONT_SP.sp
        else -> 12.sp
    }
