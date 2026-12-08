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
private fun Modifier.gridPairRowIndent(groupColorHex: Long?): Modifier =
    if (groupColorHex != null) {
        Modifier.padding(start = 8.dp)
    } else {
        Modifier
    }

/** Arguments for one grid card in a pair row. */
internal data class GridTabPairCardArgs(
    val tab: BrowserTab,
    val tabFavicons: Map<Long, Bitmap>,
    val tabThumbnails: Map<Long, Bitmap>,
    val onSelectTab: (Long) -> Unit,
    val onLongPressTab: (BrowserTab) -> Unit,
    val onCloseTab: (Long) -> Unit,
    val activeTabId: Long? = null,
    val groupColorHex: Long? = null,
)

/** Arguments for a pair row of grid tab cards. */
internal data class GridTabPairRowArgs(
    val rowTabs: List<BrowserTab>,
    val tabFavicons: Map<Long, Bitmap>,
    val tabThumbnails: Map<Long, Bitmap>,
    val colors: NoxColors,
    val activeTabId: Long?,
    val groupColorHex: Long?,
    val onSelectTab: (Long) -> Unit,
    val onLongPressTab: (BrowserTab) -> Unit,
    val onCloseTab: (Long) -> Unit,
)

/** One grid card in a pair row. */
@Composable
private fun RowScope.GridTabPairCard(args: GridTabPairCardArgs, colors: NoxColors = LocalNoxColors.current) {
    GridTabCard(
        GridTabCardArgs(
            tab = args.tab,
            favicon = args.tabFavicons[args.tab.id],
            thumbnail = args.tabThumbnails[args.tab.id],
            isActive = args.tab.id == args.activeTabId,
            groupColorHex = args.groupColorHex,
            onSelect = { args.onSelectTab(args.tab.id) },
            onLongPress = { args.onLongPressTab(args.tab) },
            onClose = { args.onCloseTab(args.tab.id) },
        ),
        colors = colors,
        modifier = Modifier.weight(1f),
    )
}

@Composable
internal fun GridTabPairRow(args: GridTabPairRowArgs) {
    Row(
        modifier = Modifier.fillMaxWidth().then(Modifier.gridPairRowIndent(args.groupColorHex)),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        args.rowTabs.forEach { tab -> GridTabPairCardItem(args, tab) }
        if (args.rowTabs.size == 1) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

/** One grid card of a pair row for [tab]. */
@Composable
private fun RowScope.GridTabPairCardItem(args: GridTabPairRowArgs, tab: BrowserTab) {
    GridTabPairCard(
        GridTabPairCardArgs(
            tab = tab,
            tabFavicons = args.tabFavicons,
            tabThumbnails = args.tabThumbnails,
            activeTabId = args.activeTabId,
            groupColorHex = args.groupColorHex,
            onSelectTab = args.onSelectTab,
            onLongPressTab = args.onLongPressTab,
            onCloseTab = args.onCloseTab,
        ),
        colors = args.colors,
    )
}
