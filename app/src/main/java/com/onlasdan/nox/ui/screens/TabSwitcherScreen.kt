@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxScreenHeader
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Duplicated string literals extracted as constants. */
internal const val NEW_TAB_BUTTON_TEXT = "Tab baru"

internal const val DASH_LENGTH_PX = 14f

internal const val DASH_GAP_PX = 10f

internal const val CHECKED_PROGRESS_HALF = 0.5f

internal const val PROGRESS_COMPLETE = 100

internal const val PERCENT_MAX_FLOAT = 100f

/**
 * Displays the tab switcher screen.
 */
@Composable
public fun TabSwitcherScreen(
    tabs: List<BrowserTab>,
    activeTabId: Long?,
    onSelectTab: (Long) -> Unit,
    onCloseTab: (Long) -> Unit = {},
    onNewTab: () -> Unit = {},
    onReloadActive: () -> Unit = {},
    onDone: () -> Unit = {},
) {
    TabSwitcherScreenImpl(
        TabSwitcherScreenArgs(
            tabs = tabs,
            activeTabId = activeTabId,
            onSelectTab = onSelectTab,
            onCloseTab = onCloseTab,
            onNewTab = onNewTab,
            onReloadActive = onReloadActive,
            onDone = onDone,
        ),
    )
}

/** Renders the header of the tab switcher screen. */
@Composable
internal fun TabSwitcherScreenHeader(
    tabs: List<BrowserTab>,
    activeTabId: Long?,
    actions: TabSwitcherHeaderActions,
) {
    NoxScreenHeader(
        title = stringResource(R.string.tabs_title),
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TabCountPill(count = tabs.size)
                if (tabs.isNotEmpty()) {
                    TabsCloseAllButton()
                }
                TabsDoneButton(onDone = actions.onDone)
                TabReloadIconButton(activeTabId = activeTabId, onReloadActive = actions.onReloadActive)
            }
        },
    )
}

/** Renders the scrolling tab list of the tab switcher screen. */
@Composable
internal fun ColumnScope.TabSwitcherScreenList(
    tabs: List<BrowserTab>,
    activeTabId: Long?,
    actions: TabListActions,
) {
    TabSwitcherListBody(
        tabs = tabs,
        activeTabId = activeTabId,
        actions = actions,
        modifier =
            Modifier
                .weight(1f)
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
    )
}

/**
 * Displays the tab switcher panel content.
 */
@Composable
public fun TabSwitcherPanelContent(
    tabs: List<BrowserTab>,
    activeTabId: Long?,
    onSelectTab: (Long) -> Unit,
    onCloseTab: (Long) -> Unit = {},
    onNewTab: () -> Unit = {},
    onReloadActive: () -> Unit = {},
    onDone: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    TabSwitcherPanelContentImpl(
        TabSwitcherPanelContentArgs(
            tabs = tabs,
            activeTabId = activeTabId,
            onSelectTab = onSelectTab,
            onCloseTab = onCloseTab,
            onNewTab = onNewTab,
            onReloadActive = onReloadActive,
            onDone = onDone,
            modifier = modifier,
        ),
    )
}

/** Renders the header row of the tab switcher panel. */
@Composable
internal fun TabSwitcherPanelHeader(
    tabs: List<BrowserTab>,
    activeTabId: Long?,
    actions: TabSwitcherHeaderActions,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TabSwitcherPanelTitle(tabs)
        if (tabs.isNotEmpty()) {
            TabsCloseAllButton()
        }
        TabsDoneButton(onDone = actions.onDone)
        TabReloadIconButton(activeTabId = activeTabId, onReloadActive = actions.onReloadActive)
    }
}

/** Renders the title and count badge of the tab switcher panel header. */
@Composable
private fun RowScope.TabSwitcherPanelTitle(tabs: List<BrowserTab>) {
    val colors = LocalNoxColors.current
    Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.tabs_title),
            style = MaterialTheme.typography.titleLarge,
            color = colors.ink,
        )
        TabCountPill(count = tabs.size)
    }
}

/** Renders the scrolling tab list of the tab switcher panel. */
@Composable
internal fun ColumnScope.TabSwitcherPanelList(
    tabs: List<BrowserTab>,
    activeTabId: Long?,
    actions: TabListActions,
) {
    TabSwitcherListBody(
        tabs = tabs,
        activeTabId = activeTabId,
        actions = actions,
        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
    )
}

@Composable
private fun TabCountPill(count: Int) {
    val colors = LocalNoxColors.current
    val hasTabs = count > 0
    val containerColor = colors.accentSoft.takeIf { hasTabs } ?: colors.softSurface
    val borderColor = colors.accentLabel.copy(alpha = 0.4f).takeIf { hasTabs } ?: colors.hairline
    val contentColor = colors.accentLabel.takeIf { hasTabs } ?: colors.muted
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = BorderStroke(width = 1.dp, color = borderColor),
        modifier = Modifier.testTag("tabs_count_badge"),
    ) {
        Text(
            text = count.toString(),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
