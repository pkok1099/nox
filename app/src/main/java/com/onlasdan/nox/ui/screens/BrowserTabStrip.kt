package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxTabFavicon
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Background color of a tab strip chip: accented when active.
 */
internal fun tabStripChipColor(isActive: Boolean, colors: NoxColors): Color =
    if (isActive) {
        colors.accentSoft
    } else {
        colors.softSurface
    }

/**
 * Border color of a tab strip chip: accented when active.
 */
internal fun tabStripChipBorderColor(isActive: Boolean, colors: NoxColors): Color =
    if (isActive) {
        colors.accentLabel
    } else {
        colors.hairline
    }

/**
 * One tab chip in the tab strip: favicon, title and close button.
 */
@Composable
internal fun BrowserTabStripChip(tab: BrowserTab, scope: BrowserTopZoneScope) {
    val colors = LocalNoxColors.current
    val isActive = tab.id == scope.state.activeTab?.id
    Surface(
        modifier =
            Modifier
                .widthIn(max = 176.dp)
                .testTag("tab_strip_chip_${tab.id}")
                .clickable(
                    enabled = scope.topChromeEnabled,
                ) { scope.actions.onSelectTabChip(tab.id) },
        shape = RoundedCornerShape(999.dp),
        color = tabStripChipColor(isActive, colors),
        border =
            BorderStroke(
                1.dp,
                tabStripChipBorderColor(isActive, colors),
            ),
    ) {
        BrowserTabStripChipContent(tab, scope, isActive)
    }
}

/**
 * Favicon of a tab strip chip.
 */
@Composable
internal fun BrowserTabStripChipFavicon(tab: BrowserTab, isActive: Boolean) {
    val stripExt = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    NoxTabFavicon(
        letter = tab.title.firstOrNull()?.toString() ?: "N",
        favicon = stripExt.state.tabFavicons[tab.id],
        highlighted = isActive,
        sizeDp = 20,
    )
}

/**
 * Title of a tab strip chip.
 */
@Composable
internal fun RowScope.BrowserTabStripChipTitle(
    tab: BrowserTab,
    colors: NoxColors,
    isActive: Boolean,
) {
    Text(
        text = tab.title,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color =
            if (isActive) {
                colors.accentLabel
            } else {
                colors.ink
            },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f, fill = false),
    )
}

/**
 * Close button of a tab strip chip.
 */
@Composable
internal fun BrowserTabStripChipClose(
    tab: BrowserTab,
    scope: BrowserTopZoneScope,
    isActive: Boolean,
) {
    val colors = LocalNoxColors.current
    IconButton(
        onClick = { scope.actions.onCloseTab(tab.id) },
        enabled = scope.topChromeEnabled,
        modifier =
            Modifier
                .size(44.dp)
                .testTag("tab_strip_close_${tab.id}"),
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = stringResource(R.string.browser_close_tab_named, tab.title),
            tint =
                if (isActive) {
                    colors.accentLabel
                } else {
                    colors.muted
                },
            modifier = Modifier.size(14.dp),
        )
    }
}

/**
 * Content row of a tab strip chip: favicon, title and close button.
 */
@Composable
internal fun BrowserTabStripChipContent(
    tab: BrowserTab,
    scope: BrowserTopZoneScope,
    isActive: Boolean,
) {
    val colors = LocalNoxColors.current
    Row(
        modifier = Modifier.padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BrowserTabStripChipFavicon(tab, isActive)
        BrowserTabStripChipTitle(tab, colors, isActive)
        BrowserTabStripChipClose(tab, scope, isActive)
    }
}

/**
 * New tab button at the end of the tab strip.
 */
@Composable
internal fun BrowserTabStripNewTabButton(scope: BrowserTopZoneScope) {
    val colors = LocalNoxColors.current
    Surface(
        modifier =
            Modifier
                .size(32.dp)
                .testTag("tab_strip_new_tab_button")
                .clickable(enabled = scope.topChromeEnabled, onClick = scope.actions.onNewTab),
        shape = CircleShape,
        color = colors.softSurface,
        border = BorderStroke(1.dp, colors.hairline),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(R.string.sidebar_new_tab),
                tint = colors.ink,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * Optional horizontal tab bar below the address row.
 */
@Composable
internal fun BrowserTabStrip(scope: BrowserTopZoneScope) {
    val state = scope.state
    if (state.settings.enableTabBar && state.tabs.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            state.tabs.forEach { tab ->
                BrowserTabStripChip(tab, scope)
            }
            BrowserTabStripNewTabButton(scope)
        }
    }
}
