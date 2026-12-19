@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Renders the active, incognito, and desktop badges of a tab card. */
@Composable
internal fun TabCardBadges(tab: BrowserTab, isActive: Boolean) {
    if (isActive) {
        TabMetaChip(label = stringResource(R.string.tabs_active_badge), highlighted = true)
    }
    if (tab.isIncognito) {
        TabMetaChip(
            label = stringResource(R.string.tabs_incognito_badge),
            highlighted = false,
            leadingIcon = Icons.Outlined.VisibilityOff,
        )
    }
    if (tab.isDesktopSite) {
        TabMetaChip(
            label = stringResource(R.string.tabs_desktop_badge),
            highlighted = false,
            leadingIcon = Icons.Outlined.DesktopWindows,
        )
    }
}

/** Renders the close button of a tab card. */
@Composable
internal fun TabCardCloseButton(tabId: Long, onClose: () -> Unit) {
    val colors = LocalNoxColors.current
    IconButton(
        onClick = onClose,
        modifier = Modifier.size(48.dp).testTag("tab_close_$tabId"),
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = stringResource(R.string.sidebar_close_tab),
            tint = colors.muted,
        )
    }
}

/** Renders the loading bar under a tab card while the tab is loading. */
@Composable
internal fun TabCardLoadingIndicator(tab: BrowserTab) {
    val colors = LocalNoxColors.current
    if (tab.isLoading) {
        LinearProgressIndicator(
            progress = { (tab.progress.coerceIn(0, PROGRESS_COMPLETE) / PERCENT_MAX_FLOAT) },
            color = colors.accent,
            trackColor = colors.divider,
            modifier = Modifier.fillMaxWidth().height(2.dp),
        )
    }
}

@Composable
internal fun TabMetaChip(
    label: String,
    highlighted: Boolean,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    val colors = LocalNoxColors.current
    val containerColor = colors.accentSoft.takeIf { highlighted } ?: colors.softSurface
    val borderColor = colors.accentLabel.copy(alpha = 0.35f).takeIf { highlighted } ?: colors.hairline
    val contentColor = colors.accentLabel.takeIf { highlighted } ?: colors.muted
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = BorderStroke(width = 1.dp, color = borderColor),
    ) {
        TabMetaChipContent(label = label, leadingIcon = leadingIcon, contentColor = contentColor)
    }
}

/** Renders the icon and label inside a tab meta chip. */
@Composable
private fun TabMetaChipContent(
    label: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector?,
    contentColor: Color,
) {
    Row(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(12.dp),
            )
        }
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
        )
    }
}
