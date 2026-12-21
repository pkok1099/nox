package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.ClosedTabSnapshot
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Adds the recently closed tab section to the tab switcher list. */
internal fun LazyListScope.recentlyClosedItems(snapshots: List<ClosedTabSnapshot>, onRestore: (Long) -> Unit) {
    item(key = "tabs_recently_closed_header", contentType = "recently_closed_header") {
        RecentlyClosedTabsHeader()
    }
    items(
        items = snapshots,
        key = { snapshot -> "recently_closed_tab_${snapshot.tab.id}" },
        contentType = { "recently_closed_tab" },
    ) { snapshot ->
        RecentlyClosedTabRow(
            snapshot = snapshot,
            onRestore = { onRestore(snapshot.tab.id) },
        )
    }
}

/** Renders the heading of the recently closed tab section. */
@Composable
private fun RecentlyClosedTabsHeader() {
    Text(
        text = stringResource(R.string.tabs_recently_closed_title),
        style = MaterialTheme.typography.titleSmall,
        color = LocalNoxColors.current.muted,
        modifier = Modifier.testTag("recently_closed_tabs_header"),
    )
}

/** Renders one recently closed tab with its restore action. */
@Composable
private fun RecentlyClosedTabRow(snapshot: ClosedTabSnapshot, onRestore: () -> Unit) {
    val colors = LocalNoxColors.current
    val tab = snapshot.tab
    val title = tab.title.ifBlank { tab.domain.ifBlank { tab.url } }
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = colors.softSurface,
        border = BorderStroke(1.dp, colors.hairline),
        modifier = Modifier.fillMaxWidth().testTag("recently_closed_tab_item_${tab.id}"),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RecentlyClosedTabTexts(
                title = title,
                subtitle = tab.domain.ifBlank { tab.url },
                modifier = Modifier.weight(1f),
            )
            RecentlyClosedRestoreButton(title = title, tabId = tab.id, onRestore = onRestore)
        }
    }
}

/** Renders the title and domain of a recently closed tab. */
@Composable
private fun RecentlyClosedTabTexts(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalNoxColors.current
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.ink,
            maxLines = 1,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted,
            maxLines = 1,
        )
    }
}

/** Renders the 48dp restore action of a recently closed tab. */
@Composable
private fun RecentlyClosedRestoreButton(
    title: String,
    tabId: Long,
    onRestore: () -> Unit,
) {
    IconButton(
        onClick = onRestore,
        modifier = Modifier.size(48.dp).testTag("recently_closed_tab_restore_$tabId"),
    ) {
        Icon(
            imageVector = Icons.Default.Restore,
            contentDescription = stringResource(R.string.tabs_recently_closed_restore_label, title),
            tint = LocalNoxColors.current.accentLabel,
        )
    }
}
