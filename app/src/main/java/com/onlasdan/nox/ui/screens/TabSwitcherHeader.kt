@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxConfirmAction
import com.onlasdan.nox.ui.components.NoxConfirmActionArgs
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Callbacks for the tab switcher header buttons. */
internal data class TabSwitcherHeaderActions(
    val onDone: () -> Unit,
    val onReloadActive: () -> Unit,
)

/** Renders the close-all-tabs button of the tab switcher header. */
@Composable
internal fun TabsCloseAllButton(tabCount: Int) {
    val colors = LocalNoxColors.current
    val ext = LocalExtendedFeatures.current
    val label = stringResource(R.string.tabs_close_all)
    NoxConfirmAction(
        args =
            NoxConfirmActionArgs(
                title = stringResource(R.string.close_all_tabs_confirm_title),
                message = pluralStringResource(R.plurals.close_all_tabs_confirm_message, tabCount, tabCount),
                confirmLabel = label,
                confirmTestTag = "confirm_close_all_tabs_button",
                onConfirm = ext.actions.onCloseAllTabs,
            ),
        trigger = { onClick ->
            TextButton(onClick = onClick, modifier = Modifier.testTag("tabs_close_all_button")) {
                Text(text = label, color = colors.muted, fontWeight = FontWeight.Medium)
            }
        },
    )
}

/** Renders the done button of the tab switcher header. */
@Composable
internal fun TabsDoneButton(onDone: () -> Unit) {
    val colors = LocalNoxColors.current
    TextButton(
        onClick = onDone,
        modifier = Modifier.testTag("tabs_done_button"),
    ) {
        Text(
            text = stringResource(R.string.action_done),
            color = colors.accentLabel,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Renders the reload-active-tab button of the tab switcher header. */
@Composable
internal fun TabReloadIconButton(activeTabId: Long?, onReloadActive: () -> Unit) {
    val colors = LocalNoxColors.current
    val iconTint = colors.ink.takeIf { activeTabId != null } ?: colors.muted.copy(alpha = 0.4f)
    IconButton(
        onClick = onReloadActive,
        enabled = activeTabId != null,
        modifier = Modifier.size(48.dp).testTag("tabs_reload_button"),
    ) {
        Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = stringResource(R.string.browser_reload_active_tab),
            tint = iconTint,
        )
    }
}

/** Callbacks shared by the tab switcher list and its cards. */
internal data class TabListActions(
    val onSelectTab: (Long) -> Unit,
    val onCloseTab: (Long) -> Unit,
    val onNewTab: () -> Unit,
)

@Composable
internal fun TabSwitcherListBody(
    tabs: List<BrowserTab>,
    activeTabId: Long?,
    actions: TabListActions,
    modifier: Modifier = Modifier,
) {
    val incognitoCount = remember(tabs) { tabs.count { it.isIncognito } }
    var fabMenuExpanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            TabSwitcherListHeader(incognitoCount = incognitoCount)
            TabSwitcherLazyList(tabs = tabs, activeTabId = activeTabId, actions = actions)
        }
        TabsFabMenu(
            expanded = fabMenuExpanded,
            onExpandedChange = { fabMenuExpanded = it },
            onNewTab = actions.onNewTab,
        )
    }
}

/** Renders the incognito toggle card at the top of the tab switcher list. */
@Composable
private fun TabSwitcherListHeader(incognitoCount: Int) {
    val ext = LocalExtendedFeatures.current
    IncognitoModeToggleCard(
        isIncognitoMode = ext.state.isIncognitoMode,
        incognitoCount = incognitoCount,
        actions =
            IncognitoToggleActions(
                onToggleIncognito = ext.actions.onToggleIncognitoMode,
                onCloseAllIncognito = ext.actions.onCloseAllIncognitoTabs,
            ),
        modifier = Modifier.padding(bottom = 12.dp),
    )
}

/** Renders the scrolling list of tabs with its empty state and new-tab footer. */
@Composable
private fun ColumnScope.TabSwitcherLazyList(
    tabs: List<BrowserTab>,
    activeTabId: Long?,
    actions: TabListActions,
) {
    val ext = LocalExtendedFeatures.current
    val isIncognitoMode = ext.state.isIncognitoMode
    val recentlyClosedTabs = ext.state.recentlyClosedTabs.filterNot { it.tab.isIncognito }
    val onRestoreClosedTab = ext.actions.onRestoreClosedTab
    LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (tabs.isEmpty()) {
            tabsEmptyItem(isIncognitoMode = isIncognitoMode, onNewTab = actions.onNewTab)
        } else {
            tabsItems(tabs = tabs, activeTabId = activeTabId, actions = actions)
        }
        if (!isIncognitoMode && recentlyClosedTabs.isNotEmpty()) {
            recentlyClosedItems(snapshots = recentlyClosedTabs, onRestore = onRestoreClosedTab)
        }
        tabsFooterItem(tabCount = tabs.size, isIncognitoMode = isIncognitoMode, onNewTab = actions.onNewTab)
    }
}

/** Adds the empty-state item to the tab switcher list. */
private fun LazyListScope.tabsEmptyItem(isIncognitoMode: Boolean, onNewTab: () -> Unit) {
    item(key = "tabs_empty_state", contentType = "tabs_empty") {
        TabsEmptyState(isIncognitoMode = isIncognitoMode, onNewTab = onNewTab)
    }
}

/** Adds one dismissible card per tab to the tab switcher list. */
private fun LazyListScope.tabsItems(
    tabs: List<BrowserTab>,
    activeTabId: Long?,
    actions: TabListActions,
) {
    items(tabs, key = { it.id }, contentType = { "tab_card" }) { tab ->
        TabDismissibleCard(
            tab = tab,
            isActive = tab.id == activeTabId,
            actions = actions,
        )
    }
}

/** Adds the new-tab footer item to the tab switcher list. */
private fun LazyListScope.tabsFooterItem(
    tabCount: Int,
    isIncognitoMode: Boolean,
    onNewTab: () -> Unit,
) {
    item(key = "tabs_new_footer") {
        TabsListFooter(tabCount = tabCount, isIncognitoMode = isIncognitoMode, onNewTab = onNewTab)
    }
}
