@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxFaviconLetter
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

@Composable
internal fun TabSwitcherCard(
    tab: BrowserTab,
    isActive: Boolean,
    callbacks: TabCardCallbacks,
    colors: NoxColors = LocalNoxColors.current,
) {
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("tab_row_${tab.id}")
                .clickable(onClick = callbacks.onSelect),
        shape = RoundedCornerShape(4.dp),
        color = colors.surface,
        border = BorderStroke(width = 1.dp, color = colors.accent.takeIf { isActive } ?: colors.divider),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            TabCardMainRow(tab = tab, isActive = isActive, onClose = callbacks.onClose, colors = colors)
            TabCardLoadingIndicator(tab = tab)
        }
    }
}

/** Select and close callbacks of a tab card. */
internal data class TabCardCallbacks(
    val onSelect: () -> Unit,
    val onClose: () -> Unit,
)

/** Returns the subtitle shown under a tab title: the bare URL, or empty for the homepage. */
private fun tabSubtitleText(tab: BrowserTab): String {
    if (tab.isHomepage || tab.url.isBlank()) {
        return ""
    }
    return tab.url
        .removePrefix("https://")
        .removePrefix("http://")
        .trimEnd('/')
}

/** Renders the main row of a tab card: active stripe, favicon, titles, and close button. */
@Composable
private fun TabCardMainRow(
    tab: BrowserTab,
    isActive: Boolean,
    onClose: () -> Unit,
    colors: NoxColors = LocalNoxColors.current,
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isActive) {
            Box(
                modifier = Modifier.width(4.dp).fillMaxHeight().background(colors.accent),
            )
        }
        TabCardContentRow(tab = tab, isActive = isActive, colors = colors)
        TabCardCloseButton(tabId = tab.id, onClose = onClose)
    }
}

/** Renders the favicon and title column of a tab card. */
@Composable
private fun RowScope.TabCardContentRow(
    tab: BrowserTab,
    isActive: Boolean,
    colors: NoxColors = LocalNoxColors.current,
) {
    Row(
        modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        NoxFaviconLetter(
            letter = tab.title.firstOrNull()?.toString() ?: "N",
            highlighted = isActive,
        )
        TabCardTitleColumn(tab = tab, isActive = isActive, colors = colors)
    }
}

/** Renders the title row and subtitle of a tab card. */
@Composable
private fun RowScope.TabCardTitleColumn(
    tab: BrowserTab,
    isActive: Boolean,
    colors: NoxColors = LocalNoxColors.current,
) {
    val subtitle = remember(tab.url, tab.domain, tab.isHomepage) { tabSubtitleText(tab) }
    Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        TabCardTitleRow(tab = tab, isActive = isActive, colors = colors)
        Text(
            text = subtitle.ifBlank { stringResource(R.string.tabs_homepage_label) },
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Renders a tab title with its active, incognito, and desktop badges. */
@Composable
private fun TabCardTitleRow(
    tab: BrowserTab,
    isActive: Boolean,
    colors: NoxColors = LocalNoxColors.current,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = tab.title.ifBlank { tab.domain },
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        TabCardBadges(tab = tab, isActive = isActive)
    }
}
