package com.onlasdan.nox.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.ExtendedFeaturesActions
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors
import kotlinx.coroutines.flow.distinctUntilChanged

/** Tab list column: top bar, search field, divider, and the lazy tab list. */
@Composable
internal fun ColumnScope.DrawerTabsColumn(
    state: DrawerSheetState,
    tabDisplayForm: String,
    activeTabId: Long?,
    isIncognitoMode: Boolean,
) {
    DrawerTabsTopBar(
        tabCount = state.lists.modeTabs.size,
        tabDisplayForm = tabDisplayForm,
        isIncognitoMode = isIncognitoMode,
        dialogs = state.dialogs,
        activeTabId = activeTabId,
        modeTabs = state.lists.modeTabs,
        callbacks = state.callbacks,
    )
    DrawerTabsSearchSection(
        searchQuery = state.searchQuery.value,
        onSearchQueryChange = { state.searchQuery.value = it },
    )
    DrawerTabLazyList(
        state = state,
        tabDisplayForm = tabDisplayForm,
        activeTabId = activeTabId,
        isIncognitoMode = isIncognitoMode,
    )
}

/** Top bar of the drawer tab list. */
@Composable
private fun DrawerTabsTopBar(
    tabCount: Int,
    tabDisplayForm: String,
    isIncognitoMode: Boolean,
    dialogs: DrawerDialogState,
    activeTabId: Long?,
    modeTabs: List<BrowserTab>,
    callbacks: DrawerSheetCallbacks,
) {
    DrawerTopBar(
        tabCount = tabCount,
        tabDisplayForm = tabDisplayForm,
        isIncognitoMode = isIncognitoMode,
        colors = LocalNoxColors.current,
        actions =
            DrawerTopBarActions(
                onNewTab = callbacks.onNewTab,
                onNewGroup = {
                    dialogs.newGroupTargetTabId =
                        activeTabId?.takeIf { id -> modeTabs.any { it.id == id } }
                    dialogs.showNewGroupDialog = true
                },
                onToggleTabDisplayForm = LocalExtendedFeatures.current.actions.onToggleTabDisplayForm,
                onToggleIncognitoMode = callbacks.onToggleIncognitoMode,
                onCloseDrawer = callbacks.onCloseDrawer,
            ),
    )
}

/** Search field and the divider below it. */
@Composable
private fun DrawerTabsSearchSection(searchQuery: String, onSearchQueryChange: (String) -> Unit) {
    val colors = LocalNoxColors.current
    NoxSearchField(
        query = searchQuery,
        onQueryChange = onSearchQueryChange,
        placeholder = stringResource(R.string.sidebar_search_tabs),
        inputTestTag = "right_sidebar_tabs_search",
        clearContentDescription = stringResource(R.string.sidebar_clear_search),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
    HorizontalDivider(
        thickness = 1.dp,
        color = colors.divider,
        modifier = Modifier.padding(top = 4.dp),
    )
}

/** Lazy tab list with collapsible groups, in list or grid form. */
@Composable
private fun ColumnScope.DrawerTabLazyList(
    state: DrawerSheetState,
    tabDisplayForm: String,
    activeTabId: Long?,
    isIncognitoMode: Boolean,
) {
    val listState = rememberLazyListState()
    val isGrid = tabDisplayForm == "Grid"
    val extActions = LocalExtendedFeatures.current.actions
    if (isGrid) {
        DrawerGridThumbnailPrefetch(listState, state.lists.displayedTabMap)
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        drawerTabItems(
            state = state,
            tabDisplayForm = tabDisplayForm,
            activeTabId = activeTabId,
            isIncognitoMode = isIncognitoMode,
            actions = extActions,
        )
    }
}

/** Prefetches thumbnails for visible grid rows. */
@Composable
private fun DrawerGridThumbnailPrefetch(listState: LazyListState, displayedTabMap: Map<Long, BrowserTab>) {
    val ext = LocalExtendedFeatures.current
    val latestDisplayedTabMap by rememberUpdatedState(displayedTabMap)
    val latestThumbnails by rememberUpdatedState(ext.state.tabThumbnails)
    val latestOnRequestThumbnail by rememberUpdatedState(ext.actions.onRequestTabThumbnail)
    LaunchedEffect(listState, displayedTabMap) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.map { it.key } }
            .distinctUntilChanged()
            .collect { visibleKeys ->
                requestVisibleGridThumbnails(
                    visibleKeys,
                    latestDisplayedTabMap,
                    latestThumbnails,
                    latestOnRequestThumbnail,
                )
            }
    }
}

/** Empty state item, or the grouped and ungrouped tab items. */
private fun LazyListScope.drawerTabItems(
    state: DrawerSheetState,
    tabDisplayForm: String,
    activeTabId: Long?,
    isIncognitoMode: Boolean,
    actions: ExtendedFeaturesActions,
) {
    if (state.lists.displayedTabs.isEmpty() && state.lists.activeGroups.isEmpty()) {
        item(key = "right_sidebar_tabs_empty") {
            DrawerEmptyState(
                isIncognitoMode = isIncognitoMode,
                searchQuery = state.searchQuery.value,
                onNewTab = state.callbacks.onNewTab,
                colors = LocalNoxColors.current,
            )
        }
    } else {
        drawerGroupedTabItems(
            state = state,
            tabDisplayForm = tabDisplayForm,
            activeTabId = activeTabId,
            actions = actions,
        )
        drawerUngroupedTabItems(
            state = state,
            tabDisplayForm = tabDisplayForm,
            activeTabId = activeTabId,
        )
    }
}
