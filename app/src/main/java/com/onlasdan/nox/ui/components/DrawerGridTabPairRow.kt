package com.onlasdan.nox.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/** Start indent for grouped grid rows. */
private fun gridPairRowIndent(groupColorHex: Long?): Modifier =
    if (groupColorHex != null) {
        Modifier.padding(start = 8.dp)
    } else {
        Modifier
    }

/** One grid card in a pair row. */
@Composable
private fun RowScope.GridTabPairCard(
    tab: BrowserTab,
    tabFavicons: Map<Long, Bitmap>,
    tabThumbnails: Map<Long, Bitmap>,
    onSelectTab: (Long) -> Unit,
    onLongPressTab: (BrowserTab) -> Unit,
    onCloseTab: (Long) -> Unit,
    colors: NoxColors = LocalNoxColors.current,
    activeTabId: Long? = null,
    groupColorHex: Long? = null,
) {
    GridTabCard(
        tab = tab,
        favicon = tabFavicons[tab.id],
        thumbnail = tabThumbnails[tab.id],
        colors = colors,
        isActive = tab.id == activeTabId,
        groupColorHex = groupColorHex,
        onSelect = { onSelectTab(tab.id) },
        onLongPress = { onLongPressTab(tab) },
        onClose = { onCloseTab(tab.id) },
        modifier = Modifier.weight(1f),
    )
}

@Composable
internal fun GridTabPairRow(
    rowTabs: List<BrowserTab>,
    tabFavicons: Map<Long, Bitmap>,
    tabThumbnails: Map<Long, Bitmap>,
    colors: NoxColors,
    activeTabId: Long?,
    groupColorHex: Long?,
    onSelectTab: (Long) -> Unit,
    onLongPressTab: (BrowserTab) -> Unit,
    onCloseTab: (Long) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().then(gridPairRowIndent(groupColorHex)),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rowTabs.forEach { tab ->
            GridTabPairCard(
                tab = tab,
                tabFavicons = tabFavicons,
                tabThumbnails = tabThumbnails,
                colors = colors,
                activeTabId = activeTabId,
                groupColorHex = groupColorHex,
                onSelectTab = onSelectTab,
                onLongPressTab = onLongPressTab,
                onCloseTab = onCloseTab,
            )
        }
        if (rowTabs.size == 1) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}
