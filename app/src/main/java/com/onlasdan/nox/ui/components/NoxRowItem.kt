package com.onlasdan.nox.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Displays the nox row item.
 *
 * When [toggleChecked] is set and [onClick] is provided, the row itself becomes
 * the single switch target (role and toggle state) and [content] should render
 * only a non-interactive indicator.
 */
@Composable
public fun NoxRowItem(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    leadingIcon: ImageVector? = null,
    leadingLetter: String? = null,
    showChevron: Boolean = true,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    toggleChecked: Boolean? = null,
    colors: NoxColors = LocalNoxColors.current,
    content: (@Composable () -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .then(Modifier.rowItemInteraction(onClick = onClick, enabled = enabled, checked = toggleChecked))
                    .padding(horizontal = 4.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RowItemLeading(leadingLetter = leadingLetter, leadingIcon = leadingIcon, colors = colors)
            RowItemTitle(title = title, subtitle = subtitle, colors = colors, modifier = Modifier.weight(1f))
            RowItemTrailing(
                value = value,
                showChevron = showChevron,
                content = content,
                colors = colors,
            )
        }
        HorizontalDivider(thickness = 1.dp, color = colors.divider)
    }
}

/**
 * Interaction modifier of a row item: a toggleable switch row when a checked
 * state is set, otherwise a plain clickable row when an onClick handler is set.
 */
private fun Modifier.rowItemInteraction(
    onClick: (() -> Unit)?,
    enabled: Boolean,
    checked: Boolean?,
): Modifier =
    if (checked != null && onClick != null) {
        switchToggle(checked = checked, enabled = enabled, onToggle = onClick)
    } else if (onClick != null) {
        clickable(enabled = enabled, onClick = onClick)
    } else {
        this
    }

/**
 * Leading letter or icon of a row item.
 */
@Composable
private fun RowItemLeading(
    leadingLetter: String?,
    leadingIcon: ImageVector?,
    colors: NoxColors = LocalNoxColors.current,
) {
    if (leadingLetter != null) {
        NoxFaviconLetter(letter = leadingLetter)
    } else if (leadingIcon != null) {
        Icon(
            imageVector = leadingIcon,
            contentDescription = null,
            tint = colors.muted,
            modifier = Modifier.size(22.dp),
        )
    }
}

/**
 * Title and optional subtitle of a row item.
 */
@Composable
private fun RowItemTitle(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    colors: NoxColors = LocalNoxColors.current,
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Trailing slot of a row item: custom content, or value text with an optional chevron.
 */
@Composable
private fun RowItemTrailing(
    value: String?,
    showChevron: Boolean,
    colors: NoxColors = LocalNoxColors.current,
    content: (@Composable () -> Unit)?,
) {
    if (content != null) {
        content()
    } else {
        if (!value.isNullOrBlank()) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.muted,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
