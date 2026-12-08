package com.onlasdan.nox.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.packFloats
import androidx.compose.ui.util.unpackFloat1
import androidx.compose.ui.util.unpackFloat2
import androidx.compose.ui.zIndex
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.model.TabGroup
import com.onlasdan.nox.ui.screens.HistoryScreen
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.ExtendedFeaturesActions
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors
import com.onlasdan.nox.ui.theme.NoxPalette
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs

private const val DRAWER_SHADOW_ELEVATION_DP = 12f

private const val DRAG_ACTIVATION_THRESHOLD_PX = 12f
private const val CENTER_HALF = 0.5f
private const val DROP_AS_GROUP_RANGE_START = 0.22f
private const val DROP_AS_GROUP_RANGE_END = 0.78f
private const val DRAGGING_Z_INDEX = 10f
private const val DRAG_SCALE = 1.03f

/** Zero drag offset for rows that are not being dragged. */
private val zeroOffsetProvider: () -> Float = { 0f }

private const val TAB_GROUP_ORANGE: Long = 0xFFE4572EL
private const val TAB_GROUP_BLUE: Long = 0xFF3B82F6L
private const val TAB_GROUP_GREEN: Long = 0xFF22C55EL
private const val TAB_GROUP_PURPLE: Long = 0xFFA855F7L
private const val TAB_GROUP_PINK: Long = 0xFFEC4899L
private const val TAB_GROUP_AMBER: Long = 0xFFF59E0BL
private val TAB_GROUP_PALETTE =
    listOf(
        TAB_GROUP_ORANGE, // Orange (default)
        TAB_GROUP_BLUE, // Blue
        TAB_GROUP_GREEN, // Green
        TAB_GROUP_PURPLE, // Purple
        TAB_GROUP_PINK, // Pink
        TAB_GROUP_AMBER, // Amber
    )

/** Derived tab lists for the drawer sheet. */
private data class DrawerTabLists(
    val modeTabs: List<BrowserTab>,
    val displayedTabs: List<BrowserTab>,
    val displayedTabMap: Map<Long, BrowserTab>,
    val activeGroups: List<Pair<TabGroup, List<BrowserTab>>>,
    val groupedTabIds: Set<Long>,
    val ungroupedTabs: List<BrowserTab>,
    val rowGroupIds: Map<Long, Long?>,
    val orderedListTabIds: List<Long>,
    val orderedTabIndexMap: Map<Long, Int>,
)

/** Filters tabs to the current incognito mode. */
private fun filterModeTabs(tabs: List<BrowserTab>, isIncognitoMode: Boolean): List<BrowserTab> =
    tabs.filter { it.isIncognito == isIncognitoMode }

/** Filters mode tabs by the search query. */
private fun filterDisplayedTabs(modeTabs: List<BrowserTab>, searchQuery: String): List<BrowserTab> {
    val q = searchQuery.trim()
    if (q.isEmpty()) {
        return modeTabs
    }
    return modeTabs.filter { tab ->
        tab.title.contains(q, ignoreCase = true) ||
            tab.domain.contains(q, ignoreCase = true) ||
            tab.url.contains(q, ignoreCase = true)
    }
}

/** Groups with their visible members for the drawer sheet. */
private fun computeActiveGroups(
    tabGroups: List<TabGroup>,
    displayedTabMap: Map<Long, BrowserTab>,
    isIncognitoMode: Boolean,
    searchQuery: String,
): List<Pair<TabGroup, List<BrowserTab>>> {
    if (isIncognitoMode) {
        return emptyList()
    }
    return tabGroups.mapNotNull { group ->
        val members = group.memberTabIds.mapNotNull { displayedTabMap[it] }
        if (members.isEmpty() && searchQuery.isNotBlank()) {
            null
        } else {
            group to members
        }
    }
}

/** Ids of tabs that belong to a group. */
private fun computeGroupedTabIds(tabGroups: List<TabGroup>, isIncognitoMode: Boolean): Set<Long> {
    if (isIncognitoMode) {
        return emptySet()
    }
    return tabGroups.flatMap { it.memberTabIds }.toSet()
}

/** Maps each visible tab row to its group id, if any. */
private fun computeRowGroupIds(
    activeGroups: List<Pair<TabGroup, List<BrowserTab>>>,
    ungroupedTabs: List<BrowserTab>,
): Map<Long, Long?> =
    buildMap<Long, Long?> {
        activeGroups.forEach { (group, members) ->
            if (!group.isCollapsed) {
                members.forEach { put(it.id, group.id) }
            }
        }
        ungroupedTabs.forEach { put(it.id, null) }
    }

/** Visible tab ids in list order, groups first. */
private fun computeOrderedListTabIds(
    activeGroups: List<Pair<TabGroup, List<BrowserTab>>>,
    ungroupedTabs: List<BrowserTab>,
): List<Long> =
    buildList {
        activeGroups.forEach { (group, members) ->
            if (!group.isCollapsed) {
                members.forEach { add(it.id) }
            }
        }
        ungroupedTabs.forEach { add(it.id) }
    }

/** Computes all derived tab lists for the drawer sheet. */
private fun computeDrawerTabLists(
    tabs: List<BrowserTab>,
    tabGroups: List<TabGroup>,
    isIncognitoMode: Boolean,
    searchQuery: String,
): DrawerTabLists {
    val modeTabs = filterModeTabs(tabs, isIncognitoMode)
    val displayedTabs = filterDisplayedTabs(modeTabs, searchQuery)
    val displayedTabMap = displayedTabs.associateBy { it.id }
    val activeGroups = computeActiveGroups(tabGroups, displayedTabMap, isIncognitoMode, searchQuery)
    val groupedTabIds = computeGroupedTabIds(tabGroups, isIncognitoMode)
    val ungroupedTabs = displayedTabs.filterNot { it.id in groupedTabIds }
    val rowGroupIds = computeRowGroupIds(activeGroups, ungroupedTabs)
    val orderedListTabIds = computeOrderedListTabIds(activeGroups, ungroupedTabs)
    val orderedTabIndexMap = orderedListTabIds.withIndex().associate { (i, id) -> id to i }
    return DrawerTabLists(
        modeTabs,
        displayedTabs,
        displayedTabMap,
        activeGroups,
        groupedTabIds,
        ungroupedTabs,
        rowGroupIds,
        orderedListTabIds,
        orderedTabIndexMap,
    )
}

/** A row hit by the dragged tab center. */
private data class DropTargetHit(
    val id: Long,
    val top: Float,
    val bottom: Float,
)

/** Hit for one row when the dragged center falls inside its bounds. */
private fun dropTargetHitForRow(
    id: Long,
    packed: Long,
    centerY: Float,
): DropTargetHit? {
    val top = unpackFloat1(packed)
    val bottom = unpackFloat2(packed)
    return if (centerY in top..bottom) DropTargetHit(id, top, bottom) else null
}

/** Finds the first row whose bounds contain the dragged center. */
private fun findDropTargetHit(
    centerY: Float,
    rowBounds: Map<Long, Long>,
    draggedId: Long,
): DropTargetHit? {
    for ((id, packed) in rowBounds) {
        if (id == draggedId) {
            continue
        }
        val hit = dropTargetHitForRow(id, packed, centerY)
        if (hit != null) {
            return hit
        }
    }
    return null
}

/** Requests thumbnails for visible grid rows lacking one. */
private fun requestVisibleGridThumbnails(
    visibleKeys: List<Any?>,
    tabMap: Map<Long, BrowserTab>,
    thumbs: Map<Long, Bitmap>,
    onRequestThumbnail: (Long) -> Unit,
) {
    val tabIds =
        visibleKeys
            .mapNotNull { it as? String }
            .map { it.substringAfter("grid_", "") }
            .filter { it.isNotEmpty() }
            .flatMap { it.split('+') }
            .mapNotNull { it.toLongOrNull() }
    for (tabId in tabIds) {
        val tab = tabMap[tabId]
        val needsThumbnail = tab != null && !tab.isHomepage && thumbs[tabId] == null
        if (needsThumbnail) {
            onRequestThumbnail(tabId)
        }
    }
}

/** Resolves the display title for a tab. */
@Composable
private fun resolveTabTitle(tab: BrowserTab): String {
    val homepageLabel = stringResource(R.string.sidebar_tab_homepage)
    val newTabLabel = stringResource(R.string.sidebar_tab_new)
    return remember(tab.title, tab.domain, tab.isHomepage) {
        when {
            tab.title.isNotBlank() -> tab.title
            tab.domain.isNotBlank() -> tab.domain
            tab.isHomepage -> homepageLabel
            else -> newTabLabel
        }
    }
}

/** Close button shared by slim rows and grid cards. */
@Composable
private fun TabCloseButton(
    tabId: Long,
    onClose: () -> Unit,
    colors: NoxColors,
) {
    IconButton(
        onClick = onClose,
        modifier =
            Modifier
                .size(44.dp)
                .testTag("tab_close_$tabId"),
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = stringResource(R.string.sidebar_close_tab),
            tint = colors.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** Actions for the drawer top bar. */
private data class DrawerTopBarActions(
    val onNewTab: () -> Unit,
    val onNewGroup: () -> Unit,
    val onToggleTabDisplayForm: () -> Unit,
    val onToggleIncognitoMode: () -> Unit,
    val onCloseDrawer: () -> Unit,
)

/** Trailing action buttons of the drawer top bar. */
@Composable
private fun DrawerTopBarTrailingButtons(
    tabDisplayForm: String,
    isIncognitoMode: Boolean,
    actions: DrawerTopBarActions,
    colors: NoxColors = LocalNoxColors.current,
) {
    if (!isIncognitoMode) {
        DrawerNewGroupButton(onNewGroup = actions.onNewGroup, colors = colors)
    }
    DrawerDisplayFormToggleButton(
        isGrid = tabDisplayForm == "Grid",
        onToggle = actions.onToggleTabDisplayForm,
        colors = colors,
    )
    DrawerIncognitoToggleButton(
        isIncognitoMode = isIncognitoMode,
        onToggle = actions.onToggleIncognitoMode,
        colors = colors,
    )
    DrawerCloseButton(onCloseDrawer = actions.onCloseDrawer, colors = colors)
}

/** Top bar of the drawer with tab actions. */
@Composable
private fun DrawerTopBar(
    tabCount: Int,
    tabDisplayForm: String,
    isIncognitoMode: Boolean,
    colors: NoxColors,
    actions: DrawerTopBarActions,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        DrawerNewTabButton(onNewTab = actions.onNewTab, colors = colors)
        DrawerTabCountText(tabCount = tabCount, colors = colors)
        Spacer(modifier = Modifier.weight(1f))
        DrawerTopBarTrailingButtons(
            tabDisplayForm = tabDisplayForm,
            isIncognitoMode = isIncognitoMode,
            actions = actions,
            colors = colors,
        )
    }
}

/** Tab count badge in the drawer top bar. */
@Composable
private fun DrawerTabCountText(tabCount: Int, colors: NoxColors) {
    Text(
        text = stringResource(R.string.sidebar_tab_count, tabCount),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = colors.muted,
        modifier =
            Modifier
                .padding(horizontal = 4.dp)
                .testTag("tabs_count_badge"),
    )
}

/** New-tab button in the drawer top bar. */
@Composable
private fun DrawerNewTabButton(onNewTab: () -> Unit, colors: NoxColors) {
    IconButton(
        onClick = onNewTab,
        modifier =
            Modifier
                .size(44.dp)
                .testTag("right_sidebar_new_tab_button"),
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = stringResource(R.string.sidebar_new_tab),
            tint = colors.ink,
        )
    }
}

/** New-group button in the drawer top bar. */
@Composable
private fun DrawerNewGroupButton(onNewGroup: () -> Unit, colors: NoxColors) {
    IconButton(
        onClick = onNewGroup,
        modifier =
            Modifier
                .size(44.dp)
                .testTag("right_sidebar_new_group_button"),
    ) {
        Icon(
            imageVector = Icons.Outlined.CreateNewFolder,
            contentDescription = stringResource(R.string.sidebar_new_group),
            tint = colors.ink,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Icon of the display-form toggle in the drawer top bar. */
@Composable
private fun DrawerDisplayFormToggleIcon(isGrid: Boolean, colors: NoxColors) {
    Icon(
        imageVector = if (isGrid) Icons.Outlined.ViewAgenda else Icons.Outlined.GridView,
        contentDescription =
            if (isGrid) {
                stringResource(R.string.sidebar_list_view)
            } else {
                stringResource(R.string.sidebar_grid_view)
            },
        tint = colors.ink,
        modifier = Modifier.size(20.dp),
    )
}

/** Display-form toggle in the drawer top bar. */
@Composable
private fun DrawerDisplayFormToggleButton(
    isGrid: Boolean,
    onToggle: () -> Unit,
    colors: NoxColors,
) {
    IconButton(
        onClick = onToggle,
        modifier =
            Modifier
                .size(44.dp)
                .testTag("right_sidebar_display_form_toggle"),
    ) {
        DrawerDisplayFormToggleIcon(isGrid = isGrid, colors = colors)
    }
}

/** Resolved colors and icon for the incognito toggle. */
private data class IncognitoToggleStyle(
    val background: Color,
    val border: Color,
    val icon: ImageVector,
    val tint: Color,
)

/** Resolves the incognito toggle style for the current mode. */
private fun incognitoToggleStyle(isIncognitoMode: Boolean, colors: NoxColors): IncognitoToggleStyle =
    if (isIncognitoMode) {
        IncognitoToggleStyle(colors.accent, colors.accent, Icons.Filled.VisibilityOff, NoxPalette.Ink)
    } else {
        IncognitoToggleStyle(colors.softSurface, colors.hairline, Icons.Outlined.VisibilityOff, colors.ink)
    }

/** Centered icon of the incognito toggle. */
@Composable
private fun IncognitoToggleIcon(style: IncognitoToggleStyle) {
    Box(contentAlignment = Alignment.Center) {
        Icon(
            imageVector = style.icon,
            contentDescription = stringResource(R.string.sidebar_incognito),
            tint = style.tint,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Incognito toggle in the drawer top bar. */
@Composable
private fun DrawerIncognitoToggleButton(
    isIncognitoMode: Boolean,
    onToggle: () -> Unit,
    colors: NoxColors,
) {
    val style = incognitoToggleStyle(isIncognitoMode, colors)
    Surface(
        shape = CircleShape,
        color = style.background,
        border = BorderStroke(1.dp, style.border),
        modifier =
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .testTag("tabs_incognito_toggle")
                .clickable(onClick = onToggle),
    ) {
        IncognitoToggleIcon(style = style)
    }
}

/** Close button in the drawer top bar. */
@Composable
private fun DrawerCloseButton(onCloseDrawer: () -> Unit, colors: NoxColors) {
    IconButton(
        onClick = onCloseDrawer,
        modifier =
            Modifier
                .size(44.dp)
                .testTag("right_sidebar_close_button"),
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = stringResource(R.string.sidebar_close),
            tint = colors.muted,
        )
    }
}

/** Message shown when the drawer has no tabs to list. */
@Composable
private fun DrawerEmptyMessage(
    isIncognitoMode: Boolean,
    searchQuery: String,
    colors: NoxColors,
) {
    Text(
        text =
            if (searchQuery.isNotBlank()) {
                stringResource(R.string.sidebar_no_matching_tabs)
            } else if (isIncognitoMode) {
                stringResource(R.string.sidebar_no_incognito_tabs)
            } else {
                stringResource(R.string.sidebar_no_open_tabs)
            },
        style = MaterialTheme.typography.titleSmall,
        color = colors.ink,
    )
}

/** Empty state shown when no tabs match. */
@Composable
private fun DrawerEmptyState(
    isIncognitoMode: Boolean,
    searchQuery: String,
    onNewTab: () -> Unit,
    colors: NoxColors,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 32.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DrawerEmptyIcon(isIncognitoMode = isIncognitoMode, colors = colors)
        DrawerEmptyMessage(isIncognitoMode = isIncognitoMode, searchQuery = searchQuery, colors = colors)
        DrawerEmptyNewTabButton(onNewTab = onNewTab, colors = colors)
    }
}

/** Icon shown in the drawer empty state. */
@Composable
private fun DrawerEmptyIcon(isIncognitoMode: Boolean, colors: NoxColors) {
    Box(
        modifier =
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(colors.softSurface),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector =
                if (isIncognitoMode) {
                    Icons.Outlined.VisibilityOff
                } else {
                    Icons.Outlined.Layers
                },
            contentDescription = null,
            tint = colors.accentLabel,
            modifier = Modifier.size(24.dp),
        )
    }
}

/** New-tab button in the drawer empty state. */
@Composable
private fun DrawerEmptyNewTabButton(onNewTab: () -> Unit, colors: NoxColors) {
    Button(
        onClick = onNewTab,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.accent,
                contentColor = NoxPalette.Ink,
            ),
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.testTag("empty_new_tab_button"),
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.sidebar_new_tab),
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Title of the long-press tab menu dialog. */
@Composable
private fun TabActionDialogTitle(tab: BrowserTab) {
    Text(
        text = tab.title.ifBlank { tab.domain.ifBlank { stringResource(R.string.tabs_title) } },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Long-press tab menu dialog. */
@Composable
private fun TabActionDialog(
    tab: BrowserTab,
    inGroup: Boolean,
    hasGroups: Boolean,
    onDismiss: () -> Unit,
    onNewGroup: () -> Unit,
    onMoveToGroup: () -> Unit,
    onRemoveFromGroup: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { TabActionDialogTitle(tab) },
        text = {
            TabActionDialogContent(
                hasGroups = hasGroups,
                inGroup = inGroup,
                onNewGroup = onNewGroup,
                onMoveToGroup = onMoveToGroup,
                onRemoveFromGroup = onRemoveFromGroup,
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(44.dp)) {
                Text(stringResource(R.string.action_cancel_en))
            }
        },
    )
}

/** One full-width action button in the tab menu dialog. */
@Composable
private fun TabActionDialogButton(label: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(44.dp),
    ) {
        Text(label, modifier = Modifier.fillMaxWidth())
    }
}

/** Action buttons of the long-press tab menu dialog. */
@Composable
private fun TabActionDialogContent(
    hasGroups: Boolean,
    inGroup: Boolean,
    onNewGroup: () -> Unit,
    onMoveToGroup: () -> Unit,
    onRemoveFromGroup: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TabActionDialogButton(label = stringResource(R.string.sidebar_new_group), onClick = onNewGroup)
        if (hasGroups) {
            TabActionDialogButton(label = stringResource(R.string.sidebar_move_to_group), onClick = onMoveToGroup)
        }
        if (inGroup) {
            TabActionDialogButton(
                label = stringResource(R.string.sidebar_remove_from_group),
                onClick = onRemoveFromGroup,
            )
        }
    }
}

/** Picker dialog for moving a tab to a group. */
@Composable
private fun MoveToGroupDialog(
    tabGroups: List<TabGroup>,
    colors: NoxColors,
    onDismiss: () -> Unit,
    onMoveToGroup: (Long) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.sidebar_move_to_group)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tabGroups.forEach { group ->
                    MoveToGroupRow(
                        group = group,
                        colors = colors,
                        onClick = { onMoveToGroup(group.id) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(44.dp)) {
                Text(stringResource(R.string.action_cancel_en))
            }
        },
    )
}

/** One group row in the move-to-group picker. */
@Composable
private fun MoveToGroupRow(
    group: TabGroup,
    colors: NoxColors,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(group.colorHex)))
        Text(text = group.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(text = "${group.memberTabIds.size}", style = MaterialTheme.typography.labelMedium, color = colors.muted)
    }
}

/** Callbacks the drawer sheet forwards to its tab list, history view, and dialogs. */
private data class DrawerSheetCallbacks(
    val onSelectTab: (Long) -> Unit,
    val onCloseTab: (Long) -> Unit,
    val onNewTab: () -> Unit,
    val onToggleIncognitoMode: () -> Unit,
    val onOpenHistoryUrl: (String, String) -> Unit,
    val onDeleteHistoryItem: (Long) -> Unit,
    val onClearAllHistory: () -> Unit,
    val onCloseDrawer: () -> Unit,
)

/** Remembered dialog targets for the drawer sheet. */
private class DrawerDialogState {
    /** Tab whose long-press menu is open, if any. */
    var tabActionTarget: BrowserTab? by mutableStateOf(null)

    /** Tab being moved to a group, if any. */
    var moveTargetTab: BrowserTab? by mutableStateOf(null)

    /** Tab a new group is created for, if any. */
    var newGroupTargetTabId: Long? by mutableStateOf(null)

    /** Whether the create-group dialog is open. */
    var showNewGroupDialog: Boolean by mutableStateOf(false)

    /** Group being edited, if any. */
    var editingGroup: TabGroup? by mutableStateOf(null)
}

/** Drag-and-drop state for the slim tab list, with its shift math and gesture callbacks. */
private class DrawerDragState(private val rowSpacingPx: Float) {
    /** Id of the tab currently being dragged, if any. */
    var draggingTabId: Long? by mutableStateOf(null)
        private set

    /** Vertical drag distance of the dragged tab in pixels. */
    var dragOffsetY: Float by mutableFloatStateOf(0f)
        private set

    /** Id of the row the dragged tab hovers over, if any. */
    var dropTargetTabId: Long? by mutableStateOf(null)
        private set

    /** Whether the hovered row would merge the dragged tab into a group. */
    var dropAsGroup: Boolean by mutableStateOf(false)
        private set

    /** Row bounds packed as two floats, keyed by tab id. */
    val rowBounds: MutableMap<Long, Long> = mutableMapOf()

    /** Whether incognito mode is on; drop-as-group is disabled in incognito mode. */
    var isIncognitoMode: Boolean = false

    /** Long-press action for a tab that was tapped without dragging. */
    var onTabLongPress: (BrowserTab) -> Unit = {}

    /** Drop handler for merging a tab into the hovered tab's group. */
    var onDropTabOnTab: (Long, Long) -> Unit = { _, _ -> }

    /** Drop handler for reordering a tab in the list. */
    var onReorderTabInList: (Long, Long?, Long?) -> Unit = { _, _, _ -> }

    /** Index of each visible row, keyed by tab id. */
    var orderedTabIndexMap: Map<Long, Int> = emptyMap()

    /** Group id of each visible row, if any, keyed by tab id. */
    var rowGroupIds: Map<Long, Long?> = emptyMap()

    /** Offset provider for the dragged row; other rows use [zeroOffsetProvider]. */
    val dragOffsetProvider: () -> Float = { dragOffsetY }

    /** Vertical shift for [tabId] while another tab is dragged past it. */
    fun computeShiftYFor(tabId: Long): Float {
        val draggedId = draggingTabId
        val targetId = dropTargetTabId
        return if (draggedId == null || targetId == null) {
            0f
        } else if (draggedId == tabId || dropAsGroup) {
            0f
        } else {
            val stepPx = dragStepPx(draggedId)
            if (stepPx == null) {
                0f
            } else {
                shiftForTarget(tabId, draggedId, targetId, stepPx)
            }
        }
    }

    /** Height-plus-spacing step one row shifts when the dragged tab passes it. */
    private fun dragStepPx(draggedId: Long): Float? {
        val bounds = rowBounds[draggedId]
        return if (bounds == null) {
            null
        } else {
            (unpackFloat2(bounds) - unpackFloat1(bounds)) + rowSpacingPx
        }
    }

    /** Shift for [tabId] given the dragged and target rows and the row step. */
    private fun shiftForTarget(
        tabId: Long,
        draggedId: Long,
        targetId: Long,
        stepPx: Float,
    ): Float {
        val indices = dragIndices(draggedId, targetId, tabId)
        return if (indices == null) {
            0f
        } else {
            val (draggedIdx, targetIdx, myIdx) = indices
            when {
                draggedIdx < targetIdx && myIdx in (draggedIdx + 1)..targetIdx -> -stepPx
                draggedIdx > targetIdx && myIdx in targetIdx until draggedIdx -> stepPx
                else -> 0f
            }
        }
    }

    /** Indices of the dragged, target, and given rows, or null when any is unknown. */
    private fun dragIndices(
        draggedId: Long,
        targetId: Long,
        tabId: Long,
    ): Triple<Int, Int, Int>? {
        val draggedIdx = orderedTabIndexMap[draggedId]
        val targetIdx = orderedTabIndexMap[targetId]
        val myIdx = orderedTabIndexMap[tabId]
        return if (draggedIdx == null || targetIdx == null || myIdx == null) {
            null
        } else {
            Triple(draggedIdx, targetIdx, myIdx)
        }
    }

    /** Records the bounds of [tab] when its row is placed. */
    fun onBoundsChanged(
        tab: BrowserTab,
        top: Float,
        bottom: Float,
    ) {
        val next = packFloats(top, bottom)
        if (rowBounds[tab.id] != next) {
            rowBounds[tab.id] = next
        }
    }

    /** Starts dragging [tab]. */
    fun onDragStart(tab: BrowserTab) {
        draggingTabId = tab.id
        dragOffsetY = 0f
        dropTargetTabId = null
        dropAsGroup = false
    }

    /** Updates the drop target while [tab] is dragged by [dy] pixels. */
    fun onDragDelta(tab: BrowserTab, dy: Float) {
        dragOffsetY += dy
        val bounds = rowBounds[tab.id]
        if (bounds != null && abs(dragOffsetY) > DRAG_ACTIVATION_THRESHOLD_PX) {
            updateDropTarget(tab.id, bounds)
        }
    }

    /** Resolves the row the dragged tab center hovers over. */
    private fun updateDropTarget(draggedId: Long, bounds: Long) {
        val centerY = (unpackFloat1(bounds) + unpackFloat2(bounds)) * CENTER_HALF + dragOffsetY
        val hit = findDropTargetHit(centerY, rowBounds, draggedId)
        if (hit == null) {
            dropTargetTabId = null
            dropAsGroup = false
        } else {
            dropTargetTabId = hit.id
            val height = (hit.bottom - hit.top).coerceAtLeast(1f)
            val relative = (centerY - hit.top) / height
            dropAsGroup = !isIncognitoMode && relative in DROP_AS_GROUP_RANGE_START..DROP_AS_GROUP_RANGE_END
        }
    }

    /** Finishes dragging [tab]: long-press menu, group drop, or reorder. */
    fun onDragEnd(tab: BrowserTab, moved: Boolean) {
        if (!moved) {
            if (!tab.isIncognito) {
                onTabLongPress(tab)
            }
        } else if (dropAsGroup && dropTargetTabId != null) {
            onDropTabOnTab(tab.id, dropTargetTabId!!)
        } else {
            val targetId = dropTargetTabId
            val targetGroup = targetId?.let { rowGroupIds[it] }
            onReorderTabInList(tab.id, targetId, targetGroup)
        }
        draggingTabId = null
        dragOffsetY = 0f
        dropTargetTabId = null
        dropAsGroup = false
    }
}

/** Creates and wires the drag state for the drawer sheet. */
@Composable
private fun rememberDrawerDragState(
    lists: DrawerTabLists,
    dialogs: DrawerDialogState,
    isIncognitoMode: Boolean,
): DrawerDragState {
    val density = LocalDensity.current
    val actions = LocalExtendedFeatures.current.actions
    val dragState = remember(density) { DrawerDragState(with(density) { 8.dp.toPx() }) }
    dragState.isIncognitoMode = isIncognitoMode
    dragState.onTabLongPress = { dialogs.tabActionTarget = it }
    dragState.onDropTabOnTab = actions.onDropTabOnTab
    dragState.onReorderTabInList = actions.onReorderTabInList
    dragState.orderedTabIndexMap = lists.orderedTabIndexMap
    dragState.rowGroupIds = lists.rowGroupIds
    return dragState
}

/** Remembered and derived state for the drawer sheet, shared by its sections. */
private data class DrawerSheetState(
    val searchQuery: MutableState<String>,
    val lists: DrawerTabLists,
    val dragState: DrawerDragState,
    val dialogs: DrawerDialogState,
    val callbacks: DrawerSheetCallbacks,
)

/** Creates the shared state for the drawer sheet. */
@Composable
private fun rememberDrawerSheetState(
    tabs: List<BrowserTab>,
    tabGroups: List<TabGroup>,
    isIncognitoMode: Boolean,
    onSelectTab: (Long) -> Unit,
    onCloseTab: (Long) -> Unit,
    onNewTab: () -> Unit,
    onToggleIncognitoMode: () -> Unit,
    onOpenHistoryUrl: (String, String) -> Unit,
    onDeleteHistoryItem: (Long) -> Unit,
    onClearAllHistory: () -> Unit,
    onCloseDrawer: () -> Unit,
): DrawerSheetState {
    val searchQueryState = remember { mutableStateOf("") }
    val dialogs = remember { DrawerDialogState() }
    val lists =
        remember(tabs, tabGroups, isIncognitoMode, searchQueryState.value) {
            computeDrawerTabLists(tabs, tabGroups, isIncognitoMode, searchQueryState.value)
        }
    val callbacks =
        DrawerSheetCallbacks(
            onSelectTab = onSelectTab,
            onCloseTab = onCloseTab,
            onNewTab = onNewTab,
            onToggleIncognitoMode = onToggleIncognitoMode,
            onOpenHistoryUrl = onOpenHistoryUrl,
            onDeleteHistoryItem = onDeleteHistoryItem,
            onClearAllHistory = onClearAllHistory,
            onCloseDrawer = onCloseDrawer,
        )
    return DrawerSheetState(
        searchQuery = searchQueryState,
        lists = lists,
        dragState = rememberDrawerDragState(lists, dialogs, isIncognitoMode),
        dialogs = dialogs,
        callbacks = callbacks,
    )
}

/** Sheet body: history view or the tab list. */
@Composable
private fun DrawerSheetBody(
    showHistory: Boolean,
    history: List<HistoryEntity>,
    state: DrawerSheetState,
    tabDisplayForm: String,
    activeTabId: Long?,
    isIncognitoMode: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
    ) {
        if (showHistory) {
            DrawerHistoryContent(
                history = history,
                callbacks = state.callbacks,
            )
        } else {
            DrawerTabsColumn(
                state = state,
                tabDisplayForm = tabDisplayForm,
                activeTabId = activeTabId,
                isIncognitoMode = isIncognitoMode,
            )
        }
    }
}

/** History view shown in place of the tab list. */
@Composable
private fun DrawerHistoryContent(history: List<HistoryEntity>, callbacks: DrawerSheetCallbacks) {
    HistoryScreen(
        history = history,
        onBack = callbacks.onCloseDrawer,
        onOpenHistory = { title, url ->
            callbacks.onOpenHistoryUrl(title, url)
            callbacks.onCloseDrawer()
        },
        onDeleteHistoryItem = callbacks.onDeleteHistoryItem,
        onClearAllHistory = callbacks.onClearAllHistory,
        inSheet = true,
        onCloseSheet = callbacks.onCloseDrawer,
    )
}

/** Tab list column: top bar, search field, divider, and the lazy tab list. */
@Composable
private fun ColumnScope.DrawerTabsColumn(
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

/** Group headers and their member rows. */
private fun LazyListScope.drawerGroupedTabItems(
    state: DrawerSheetState,
    tabDisplayForm: String,
    activeTabId: Long?,
    actions: ExtendedFeaturesActions,
) {
    val isGrid = tabDisplayForm == "Grid"
    state.lists.activeGroups.forEach { (group, members) ->
        drawerGroupHeaderItem(group, members.size, state.dialogs, actions)
        if (!group.isCollapsed) {
            if (isGrid) {
                drawerGroupGridItems(
                    state = state,
                    groupMembers = group to members,
                    activeTabId = activeTabId,
                )
            } else {
                drawerGroupListItems(
                    state = state,
                    groupMembers = group to members,
                    activeTabId = activeTabId,
                )
            }
        }
    }
}

/** Header row for one tab group. */
private fun LazyListScope.drawerGroupHeaderItem(
    group: TabGroup,
    tabCount: Int,
    dialogs: DrawerDialogState,
    actions: ExtendedFeaturesActions,
) {
    item(key = "group_header_${group.id}", contentType = "group_header") {
        TabGroupHeaderRow(
            group = group,
            tabCount = tabCount,
            colors = LocalNoxColors.current,
            onToggleCollapse = { actions.onToggleTabGroupCollapsed(group.id) },
            onLongPress = { dialogs.editingGroup = group },
        )
    }
}

/** Grid rows for the members of one group. */
private fun LazyListScope.drawerGroupGridItems(
    state: DrawerSheetState,
    groupMembers: Pair<TabGroup, List<BrowserTab>>,
    activeTabId: Long?,
) {
    val (group, members) = groupMembers
    val memberRows = members.chunked(2)
    items(memberRows, key = { row ->
        "grp_${group.id}_grid_${row.joinToString("+") { it.id.toString() }}"
    }, contentType = { "tab_grid_row" }) { rowTabs ->
        drawerGridTabRow(
            state = state,
            rowTabs = rowTabs,
            groupColorHex = group.colorHex,
            activeTabId = activeTabId,
        )
    }
}

/** List rows for the members of one group. */
private fun LazyListScope.drawerGroupListItems(
    state: DrawerSheetState,
    groupMembers: Pair<TabGroup, List<BrowserTab>>,
    activeTabId: Long?,
) {
    val (group, members) = groupMembers
    items(
        members,
        key = { "grp_${group.id}_tab_${it.id}" },
        contentType = { "tab_row" },
    ) { tab ->
        drawerSlimTabItem(
            state = state,
            tab = tab,
            groupColorHex = group.colorHex,
            activeTabId = activeTabId,
        )
    }
}

/** Rows for tabs that belong to no group. */
private fun LazyListScope.drawerUngroupedTabItems(
    state: DrawerSheetState,
    tabDisplayForm: String,
    activeTabId: Long?,
) {
    if (tabDisplayForm == "Grid") {
        drawerUngroupedGridItems(state, activeTabId)
    } else {
        drawerUngroupedListItems(state, activeTabId)
    }
}

/** Grid rows for tabs that belong to no group. */
private fun LazyListScope.drawerUngroupedGridItems(state: DrawerSheetState, activeTabId: Long?) {
    val ungroupedRows = state.lists.ungroupedTabs.chunked(2)
    items(ungroupedRows, key = { row ->
        "grid_${row.joinToString("+") { it.id.toString() }}"
    }, contentType = { "tab_grid_row" }) { rowTabs ->
        drawerGridTabRow(
            state = state,
            rowTabs = rowTabs,
            groupColorHex = null,
            activeTabId = activeTabId,
        )
    }
}

/** List rows for tabs that belong to no group. */
private fun LazyListScope.drawerUngroupedListItems(state: DrawerSheetState, activeTabId: Long?) {
    items(state.lists.ungroupedTabs, key = { it.id }, contentType = { "tab_row" }) { tab ->
        drawerSlimTabItem(
            state = state,
            tab = tab,
            groupColorHex = null,
            activeTabId = activeTabId,
        )
    }
}

/** One grid row of two tab cards. */
@Composable
private fun drawerGridTabRow(
    state: DrawerSheetState,
    rowTabs: List<BrowserTab>,
    groupColorHex: Long?,
    activeTabId: Long?,
) {
    val ext = LocalExtendedFeatures.current
    GridTabPairRow(
        rowTabs = rowTabs,
        tabFavicons = ext.state.tabFavicons,
        tabThumbnails = ext.state.tabThumbnails,
        colors = LocalNoxColors.current,
        activeTabId = activeTabId,
        groupColorHex = groupColorHex,
        onSelectTab = { id ->
            state.callbacks.onSelectTab(id)
            state.callbacks.onCloseDrawer()
        },
        onLongPressTab = { t ->
            if (!t.isIncognito) {
                state.dialogs.tabActionTarget = t
            }
        },
        onCloseTab = state.callbacks.onCloseTab,
    )
}

/** One slim tab row item in the drawer list. */
@Composable
private fun drawerSlimTabItem(
    state: DrawerSheetState,
    tab: BrowserTab,
    groupColorHex: Long?,
    activeTabId: Long?,
) {
    val dragState = state.dragState
    val isDragging = dragState.draggingTabId == tab.id
    val isDropTarget = dragState.dropTargetTabId == tab.id && dragState.draggingTabId != tab.id
    drawerSlimTabRow(
        state = state,
        tab = tab,
        groupColorHex = groupColorHex,
        activeTabId = activeTabId,
        isDragging = isDragging,
        isDropTarget = isDropTarget,
    )
}

/** Offset provider for a slim row: live offset while dragging, zero otherwise. */
private fun slimTabRowOffsetProvider(dragState: DrawerDragState, isDragging: Boolean): () -> Float =
    if (isDragging) dragState.dragOffsetProvider else zeroOffsetProvider

/** Slim tab row wired to the drawer drag state and callbacks. */
@Composable
private fun drawerSlimTabRow(
    state: DrawerSheetState,
    tab: BrowserTab,
    groupColorHex: Long?,
    activeTabId: Long?,
    isDragging: Boolean,
    isDropTarget: Boolean,
) {
    val dragState = state.dragState
    SlimTabRow(
        tab = tab,
        favicon = LocalExtendedFeatures.current.state.tabFavicons[tab.id],
        colors = LocalNoxColors.current,
        isActive = tab.id == activeTabId,
        groupColorHex = groupColorHex,
        isDragging = isDragging,
        dragOffsetYProvider = slimTabRowOffsetProvider(dragState, isDragging),
        reorderShiftY = dragState.computeShiftYFor(tab.id),
        isDropTargetForGroup = isDropTarget && dragState.dropAsGroup,
        isDropTargetForReorder = isDropTarget && !dragState.dropAsGroup,
        onBoundsChanged = { top, bottom -> dragState.onBoundsChanged(tab, top, bottom) },
        onDragStart = { dragState.onDragStart(tab) },
        onDragDelta = { dy -> dragState.onDragDelta(tab, dy) },
        onDragEnd = { moved -> dragState.onDragEnd(tab, moved) },
        onSelect = {
            state.callbacks.onSelectTab(tab.id)
            state.callbacks.onCloseDrawer()
        },
        onClose = { state.callbacks.onCloseTab(tab.id) },
    )
}

/** All four drawer dialogs, shown when their target state is set. */
@Composable
private fun DrawerSheetDialogs(
    dialogs: DrawerDialogState,
    lists: DrawerTabLists,
    tabGroups: List<TabGroup>,
) {
    DrawerTabActionDialogSection(
        dialogs = dialogs,
        groupedTabIds = lists.groupedTabIds,
        hasGroups = tabGroups.isNotEmpty(),
    )
    DrawerMoveToGroupDialogSection(
        dialogs = dialogs,
        tabGroups = tabGroups,
    )
    DrawerNewGroupDialogSection(
        dialogs = dialogs,
        tabGroups = tabGroups,
    )
    DrawerEditGroupDialogSection(dialogs = dialogs)
}

/** Long-press tab menu dialog. */
@Composable
private fun DrawerTabActionDialogSection(
    dialogs: DrawerDialogState,
    groupedTabIds: Set<Long>,
    hasGroups: Boolean,
) {
    val actions = LocalExtendedFeatures.current.actions
    val actionTab = dialogs.tabActionTarget ?: return
    TabActionDialog(
        tab = actionTab,
        inGroup = actionTab.id in groupedTabIds,
        hasGroups = hasGroups,
        onDismiss = { dialogs.tabActionTarget = null },
        onNewGroup = {
            dialogs.tabActionTarget = null
            dialogs.newGroupTargetTabId = actionTab.id
            dialogs.showNewGroupDialog = true
        },
        onMoveToGroup = {
            dialogs.tabActionTarget = null
            dialogs.moveTargetTab = actionTab
        },
        onRemoveFromGroup = {
            dialogs.tabActionTarget = null
            actions.onRemoveTabFromGroup(actionTab.id)
        },
    )
}

/** Move-to-group picker dialog. */
@Composable
private fun DrawerMoveToGroupDialogSection(dialogs: DrawerDialogState, tabGroups: List<TabGroup>) {
    val actions = LocalExtendedFeatures.current.actions
    val moveTab = dialogs.moveTargetTab ?: return
    MoveToGroupDialog(
        tabGroups = tabGroups,
        colors = LocalNoxColors.current,
        onDismiss = { dialogs.moveTargetTab = null },
        onMoveToGroup = { groupId ->
            actions.onMoveTabToGroup(moveTab.id, groupId)
            dialogs.moveTargetTab = null
        },
    )
}

/** Create-group dialog. */
@Composable
private fun DrawerNewGroupDialogSection(dialogs: DrawerDialogState, tabGroups: List<TabGroup>) {
    val actions = LocalExtendedFeatures.current.actions
    if (!dialogs.showNewGroupDialog) {
        return
    }
    TabGroupNameColorDialog(
        title = stringResource(R.string.sidebar_new_group),
        initialName = stringResource(R.string.sidebar_new_group_default, tabGroups.size + 1),
        initialColorHex = TAB_GROUP_PALETTE.first(),
        confirmLabel = stringResource(R.string.sidebar_create_group),
        onConfirm = { name, colorHex ->
            actions.onCreateTabGroup(dialogs.newGroupTargetTabId, name, colorHex)
            dialogs.showNewGroupDialog = false
            dialogs.newGroupTargetTabId = null
        },
        onDismiss = {
            dialogs.showNewGroupDialog = false
            dialogs.newGroupTargetTabId = null
        },
    )
}

/** Edit-group dialog. */
@Composable
private fun DrawerEditGroupDialogSection(dialogs: DrawerDialogState) {
    val actions = LocalExtendedFeatures.current.actions
    val group = dialogs.editingGroup ?: return
    TabGroupNameColorDialog(
        title = stringResource(R.string.sidebar_edit_group),
        initialName = group.name,
        initialColorHex = group.colorHex,
        confirmLabel = stringResource(R.string.sidebar_save_group),
        onConfirm = { name, colorHex ->
            actions.onUpdateTabGroup(group.id, name, colorHex)
            dialogs.editingGroup = null
        },
        onDismiss = { dialogs.editingGroup = null },
        onCloseGroup = {
            actions.onCloseTabGroup(group.id)
            dialogs.editingGroup = null
        },
    )
}

/**
 * Displays the nox right sidebar drawer sheet.
 */
@Composable
public fun NoxRightSidebarDrawerSheet(
    showHistory: Boolean,
    tabs: List<BrowserTab>,
    tabGroups: List<TabGroup> = emptyList(),
    tabDisplayForm: String = "List",
    activeTabId: Long?,
    isIncognitoMode: Boolean,
    history: List<HistoryEntity>,
    onSelectTab: (Long) -> Unit,
    onCloseTab: (Long) -> Unit,
    onNewTab: () -> Unit,
    onToggleIncognitoMode: () -> Unit,
    onOpenHistoryUrl: (String, String) -> Unit,
    onDeleteHistoryItem: (Long) -> Unit,
    onClearAllHistory: () -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state =
        rememberDrawerSheetState(
            tabs = tabs,
            tabGroups = tabGroups,
            isIncognitoMode = isIncognitoMode,
            onSelectTab = onSelectTab,
            onCloseTab = onCloseTab,
            onNewTab = onNewTab,
            onToggleIncognitoMode = onToggleIncognitoMode,
            onOpenHistoryUrl = onOpenHistoryUrl,
            onDeleteHistoryItem = onDeleteHistoryItem,
            onClearAllHistory = onClearAllHistory,
            onCloseDrawer = onCloseDrawer,
        )
    DrawerSheetBody(
        showHistory = showHistory,
        history = history,
        state = state,
        tabDisplayForm = tabDisplayForm,
        activeTabId = activeTabId,
        isIncognitoMode = isIncognitoMode,
        modifier = modifier,
    )
    DrawerSheetDialogs(state.dialogs, state.lists, tabGroups)
}

/** Name text field of the group name/color dialog. */
@Composable
private fun TabGroupNameField(nameDraft: String, onNameChange: (String) -> Unit) {
    OutlinedTextField(
        value = nameDraft,
        onValueChange = onNameChange,
        singleLine = true,
        label = { Text(stringResource(R.string.sidebar_group_name)) },
        modifier = Modifier.fillMaxWidth(),
    )
}

/** One color swatch in the group color palette. */
@Composable
private fun TabGroupColorSwatch(
    colorHex: Long,
    isSelected: Boolean,
    onSelect: () -> Unit,
) {
    val colors = LocalNoxColors.current
    Box(
        modifier = Modifier.size(44.dp).clickable { onSelect() },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(colorHex))
                    .then(
                        if (isSelected) {
                            Modifier.border(2.5.dp, colors.ink, CircleShape)
                        } else {
                            Modifier
                        },
                    ),
        )
    }
}

/** Color palette row of the group name/color dialog. */
@Composable
private fun TabGroupColorPalette(selectedColor: Long, onColorSelected: (Long) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TAB_GROUP_PALETTE.forEach { hex ->
            TabGroupColorSwatch(
                colorHex = hex,
                isSelected = selectedColor == hex,
                onSelect = { onColorSelected(hex) },
            )
        }
    }
}

/** Close-group button of the group name/color dialog. */
@Composable
private fun TabGroupCloseGroupButton(onCloseGroup: () -> Unit) {
    val colors = LocalNoxColors.current
    TextButton(
        onClick = onCloseGroup,
        modifier = Modifier.fillMaxWidth().height(44.dp),
    ) {
        Text(
            stringResource(R.string.sidebar_close_group),
            color = colors.accentLabel,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Confirm button of the group name/color dialog. */
@Composable
private fun TabGroupNameColorConfirmButton(confirmLabel: String, onConfirm: () -> Unit) {
    TextButton(
        onClick = onConfirm,
        modifier = Modifier.height(44.dp),
    ) { Text(confirmLabel) }
}

/** Dismiss button of the group name/color dialog. */
@Composable
private fun TabGroupNameColorDismissButton(onDismiss: () -> Unit) {
    TextButton(
        onClick = onDismiss,
        modifier = Modifier.height(44.dp),
    ) { Text(stringResource(R.string.action_cancel_en)) }
}

/** Text content of the group name/color dialog. */
@Composable
private fun TabGroupNameColorDialogContent(
    nameDraft: String,
    onNameChange: (String) -> Unit,
    selectedColor: Long,
    onColorSelected: (Long) -> Unit,
    onCloseGroup: (() -> Unit)?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TabGroupNameField(nameDraft = nameDraft, onNameChange = onNameChange)
        TabGroupColorPalette(selectedColor = selectedColor, onColorSelected = onColorSelected)
        if (onCloseGroup != null) {
            TabGroupCloseGroupButton(onCloseGroup = onCloseGroup)
        }
    }
}

/** Name and color editor for a tab group. */
@Composable
private fun TabGroupNameColorDialog(
    title: String,
    initialName: String,
    initialColorHex: Long,
    confirmLabel: String,
    onConfirm: (String, Long) -> Unit,
    onDismiss: () -> Unit,
    onCloseGroup: (() -> Unit)? = null,
) {
    var nameDraft by remember(initialName) { mutableStateOf(initialName) }
    var selectedColor by remember(initialColorHex) { mutableLongStateOf(initialColorHex) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            TabGroupNameColorDialogContent(
                nameDraft = nameDraft,
                onNameChange = { nameDraft = it },
                selectedColor = selectedColor,
                onColorSelected = { selectedColor = it },
                onCloseGroup = onCloseGroup,
            )
        },
        confirmButton = {
            TabGroupNameColorConfirmButton(confirmLabel, { onConfirm(nameDraft, selectedColor) })
        },
        dismissButton = { TabGroupNameColorDismissButton(onDismiss) },
    )
}

/** Color dot of a group header. */
@Composable
private fun TabGroupHeaderDot(group: TabGroup) {
    Box(
        modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(group.colorHex)),
    )
}

/** Group name text in a group header. */
@Composable
private fun RowScope.TabGroupHeaderName(group: TabGroup, colors: NoxColors) {
    Text(
        text = group.name,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = colors.ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
    )
}

/** Member count text in a group header. */
@Composable
private fun TabGroupHeaderCount(tabCount: Int, colors: NoxColors) {
    Text(
        text = "$tabCount",
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = colors.muted,
    )
}

/** Chevron showing whether a group is collapsed. */
@Composable
private fun TabGroupHeaderCollapseIcon(isCollapsed: Boolean, colors: NoxColors) {
    val icon = if (isCollapsed) Icons.AutoMirrored.Filled.KeyboardArrowRight else Icons.Default.KeyboardArrowDown
    val description =
        if (isCollapsed) {
            stringResource(R.string.sidebar_expand)
        } else {
            stringResource(R.string.sidebar_collapse)
        }
    Icon(
        imageVector = icon,
        contentDescription = description,
        tint = colors.muted,
        modifier = Modifier.size(18.dp),
    )
}

/** Content row inside a group header surface. */
@Composable
private fun TabGroupHeaderContentRow(
    group: TabGroup,
    tabCount: Int,
    colors: NoxColors,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TabGroupHeaderDot(group)
        TabGroupHeaderName(group = group, colors = colors)
        TabGroupHeaderCount(tabCount = tabCount, colors = colors)
        TabGroupHeaderCollapseIcon(isCollapsed = group.isCollapsed, colors = colors)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TabGroupHeaderRow(
    group: TabGroup,
    tabCount: Int,
    onToggleCollapse: () -> Unit,
    onLongPress: () -> Unit,
    colors: NoxColors = LocalNoxColors.current,
) {
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("tab_group_header_${group.id}")
                .combinedClickable(
                    onClick = onToggleCollapse,
                    onLongClick = onLongPress,
                ),
        shape = RoundedCornerShape(8.dp),
        color = colors.softSurface,
        border = BorderStroke(1.dp, Color(group.colorHex).copy(alpha = 0.45f)),
    ) {
        TabGroupHeaderContentRow(group = group, tabCount = tabCount, colors = colors)
    }
}

/** Border color for a slim tab row. */
private fun slimTabBorderColor(
    isDragging: Boolean,
    isDropTargetForGroup: Boolean,
    isDropTargetForReorder: Boolean,
    isActive: Boolean,
    groupColorHex: Long?,
    colors: NoxColors,
): Color =
    when {
        isDragging -> colors.accent
        isDropTargetForGroup -> colors.accent
        isDropTargetForReorder -> colors.accentLabel
        isActive -> colors.accent
        groupColorHex != null -> Color(groupColorHex).copy(alpha = 0.5f)
        else -> colors.divider
    }

/** Background color for a slim tab row. */
private fun slimTabBackgroundColor(
    isDropTargetForGroup: Boolean,
    isActive: Boolean,
    colors: NoxColors,
): Color =
    when {
        isDropTargetForGroup -> colors.accentSoft
        isActive -> colors.accentSoft
        else -> colors.surface
    }

/** Border width for a slim tab row. */
private fun slimTabBorderWidth(
    isDropTargetForGroup: Boolean,
    isActive: Boolean,
    isDragging: Boolean,
): Dp =
    when {
        isDropTargetForGroup -> 2.dp
        isActive || isDragging -> 1.5.dp
        else -> 1.dp
    }

/** Reports row bounds on placement. */
private fun Modifier.slimTabBoundsReporter(onBoundsChanged: (Float, Float) -> Unit): Modifier =
    onPlaced { coords ->
        val top = coords.positionInParent().y
        onBoundsChanged(top, top + coords.size.height.toFloat())
    }

/** Reorder-shift target for a tab row animation. */
private fun slimTabShiftTarget(isDragging: Boolean, reorderShiftY: Float): Float = if (isDragging) 0f else reorderShiftY

/** Drag scale target for a tab row animation. */
private fun slimTabScaleTarget(isDragging: Boolean, isDropTargetForGroup: Boolean): Float =
    when {
        isDragging -> DRAG_SCALE
        isDropTargetForGroup -> DRAG_SCALE
        else -> 1f
    }

/** Animated transform applied to a dragging or shifting tab row. */
private fun GraphicsLayerScope.slimTabDragTransform(
    isDragging: Boolean,
    offsetY: Float,
    scale: Float,
) {
    translationY = offsetY
    scaleX = scale
    scaleY = scale
    if (isDragging) {
        shadowElevation = DRAWER_SHADOW_ELEVATION_DP
    }
}

/** Applies drag scale and reorder-shift animation to a tab row. */
@Composable
private fun slimTabAnimatedModifier(
    base: Modifier,
    isDragging: Boolean,
    dragOffsetYProvider: () -> Float,
    reorderShiftY: Float,
    isDropTargetForGroup: Boolean,
): Modifier {
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    val fastSpatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val shift =
        animateFloatAsState(
            targetValue = slimTabShiftTarget(isDragging, reorderShiftY),
            animationSpec = fastSpatial,
            label = "tab_reorder_shift",
        )
    val scale =
        animateFloatAsState(
            targetValue = slimTabScaleTarget(isDragging, isDropTargetForGroup),
            animationSpec = fastSpatial,
            label = "tab_drag_scale",
        )
    return base.graphicsLayer {
        slimTabDragTransform(
            isDragging = isDragging,
            offsetY = if (isDragging) dragOffsetYProvider() else shift.value,
            scale = scale.value,
        )
    }
}

/** Long-press drag gesture handling for a tab row. */
@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.slimTabDragPointer(
    tabId: Long,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: (Boolean) -> Unit,
): Modifier =
    pointerInput(tabId) {
        var totalMoved = 0f
        detectDragGesturesAfterLongPress(
            onDragStart = {
                totalMoved = 0f
                onDragStart()
            },
            onDrag = { change, dragAmount ->
                change.consume()
                totalMoved += abs(dragAmount.y)
                onDragDelta(dragAmount.y)
            },
            onDragEnd = { onDragEnd(totalMoved > DRAG_ACTIVATION_THRESHOLD_PX) },
            onDragCancel = { onDragEnd(false) },
        )
    }

/** Title text of a slim tab row. */
@Composable
private fun RowScope.SlimTabRowTitle(
    titleText: String,
    isActive: Boolean,
    colors: NoxColors,
) {
    Text(
        text = titleText,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
        color = colors.ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
    )
}

/** Content row of a slim tab row. */
@Composable
private fun SlimTabRowContent(
    titleText: String,
    favicon: Bitmap?,
    isActive: Boolean,
    tabId: Long,
    colors: NoxColors,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        NoxTabFavicon(
            letter = titleText.firstOrNull()?.toString() ?: "N",
            favicon = favicon,
            highlighted = isActive,
            sizeDp = 28,
        )
        SlimTabRowTitle(titleText = titleText, isActive = isActive, colors = colors)
        TabCloseButton(tabId = tabId, onClose = onClose, colors = colors)
    }
}

/** Dragging elevation order for a slim tab row. */
private fun slimTabDraggingZIndex(isDragging: Boolean): Float = if (isDragging) DRAGGING_Z_INDEX else 0f

/** Start indent for slim rows that belong to a group. */
private fun Modifier.slimTabGroupIndent(groupColorHex: Long?): Modifier =
    then(if (groupColorHex != null) Modifier.padding(start = 12.dp) else Modifier)

/** Surface and content of a slim tab row. */
@Composable
private fun SlimTabRowSurface(
    modifier: Modifier,
    tab: BrowserTab,
    onClose: () -> Unit,
    favicon: Bitmap? = null,
    isActive: Boolean = false,
    isDragging: Boolean = false,
    isDropTargetForGroup: Boolean = false,
    isDropTargetForReorder: Boolean = false,
    groupColorHex: Long? = null,
    colors: NoxColors = LocalNoxColors.current,
) {
    val borderColor =
        slimTabBorderColor(isDragging, isDropTargetForGroup, isDropTargetForReorder, isActive, groupColorHex, colors)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = slimTabBackgroundColor(isDropTargetForGroup, isActive, colors),
        border =
            BorderStroke(width = slimTabBorderWidth(isDropTargetForGroup, isActive, isDragging), color = borderColor),
    ) {
        SlimTabRowContent(
            titleText = resolveTabTitle(tab),
            favicon = favicon,
            isActive = isActive,
            tabId = tab.id,
            colors = colors,
            onClose = onClose,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SlimTabRow(
    tab: BrowserTab,
    favicon: Bitmap? = null,
    isActive: Boolean,
    groupColorHex: Long?,
    isDragging: Boolean = false,
    dragOffsetYProvider: () -> Float = { 0f },
    reorderShiftY: Float = 0f,
    isDropTargetForGroup: Boolean = false,
    isDropTargetForReorder: Boolean = false,
    onBoundsChanged: (Float, Float) -> Unit = { _, _ -> },
    onDragStart: () -> Unit = {},
    onDragDelta: (Float) -> Unit = {},
    onDragEnd: (Boolean) -> Unit = {},
    onSelect: () -> Unit,
    onClose: () -> Unit,
    colors: NoxColors = LocalNoxColors.current,
) {
    val rowModifier =
        Modifier
            .fillMaxWidth()
            .zIndex(slimTabDraggingZIndex(isDragging))
            .slimTabBoundsReporter(onBoundsChanged)
            .let { slimTabAnimatedModifier(it, isDragging, dragOffsetYProvider, reorderShiftY, isDropTargetForGroup) }
            .slimTabGroupIndent(groupColorHex)
            .testTag("tab_row_${tab.id}")
            .slimTabDragPointer(tab.id, onDragStart, onDragDelta, onDragEnd)
            .clickable(onClick = onSelect)
    SlimTabRowSurface(
        modifier = rowModifier,
        tab = tab,
        favicon = favicon,
        isActive = isActive,
        isDragging = isDragging,
        isDropTargetForGroup = isDropTargetForGroup,
        isDropTargetForReorder = isDropTargetForReorder,
        groupColorHex = groupColorHex,
        colors = colors,
        onClose = onClose,
    )
}

/** Start indent for grouped grid rows. */
private fun gridPairRowIndent(groupColorHex: Long?): Modifier =
    if (groupColorHex != null) Modifier.padding(start = 8.dp) else Modifier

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
private fun GridTabPairRow(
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

/** Border color for a grid tab card. */
private fun gridTabBorderColor(
    isActive: Boolean,
    groupColorHex: Long?,
    colors: NoxColors,
): Color =
    when {
        isActive -> colors.accent
        groupColorHex != null -> Color(groupColorHex).copy(alpha = 0.55f)
        else -> colors.divider
    }

/** Title text of a grid tab card header. */
@Composable
private fun RowScope.GridTabCardTitle(
    titleText: String,
    isActive: Boolean,
    colors: NoxColors,
) {
    Text(
        text = titleText,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
        color = colors.ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
    )
}

/** Header row of a grid tab card. */
@Composable
private fun GridTabCardHeader(
    titleText: String,
    favicon: Bitmap?,
    isActive: Boolean,
    tabId: Long,
    colors: NoxColors,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        NoxTabFavicon(
            letter = titleText.firstOrNull()?.toString() ?: "N",
            favicon = favicon,
            highlighted = isActive,
            sizeDp = 20,
        )
        GridTabCardTitle(titleText = titleText, isActive = isActive, colors = colors)
        TabCloseButton(tabId = tabId, onClose = onClose, colors = colors)
    }
}

/** Thumbnail area of a grid tab card. */
@Composable
private fun ColumnScope.GridTabCardThumbnail(
    thumbnail: Bitmap?,
    titleText: String,
    favicon: Bitmap?,
    isActive: Boolean,
    colors: NoxColors,
) {
    Box(
        modifier = Modifier.weight(1f).fillMaxWidth().background(colors.softSurface),
        contentAlignment = Alignment.Center,
    ) {
        if (thumbnail != null && !thumbnail.isRecycled) {
            val img = remember(thumbnail) { thumbnail.asImageBitmap() }
            Image(
                bitmap = img,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            NoxTabFavicon(
                letter = titleText.firstOrNull()?.toString() ?: "N",
                favicon = favicon,
                highlighted = isActive,
                sizeDp = 36,
            )
        }
    }
}

/** Background color of a grid tab card. */
private fun gridTabCardBackgroundColor(isActive: Boolean, colors: NoxColors): Color =
    if (isActive) colors.accentSoft else colors.surface

/** Border width of a grid tab card. */
private fun gridTabCardBorderWidth(isActive: Boolean): Dp = if (isActive) 1.5.dp else 1.dp

/** Body column of a grid tab card. */
@Composable
private fun GridTabCardBody(
    tab: BrowserTab,
    thumbnail: Bitmap?,
    onClose: () -> Unit,
    favicon: Bitmap? = null,
    isActive: Boolean = false,
    colors: NoxColors = LocalNoxColors.current,
) {
    val titleText = resolveTabTitle(tab)
    Column(modifier = Modifier.fillMaxSize()) {
        GridTabCardHeader(
            titleText = titleText,
            favicon = favicon,
            isActive = isActive,
            tabId = tab.id,
            colors = colors,
            onClose = onClose,
        )
        HorizontalDivider(thickness = 1.dp, color = colors.divider)
        GridTabCardThumbnail(
            thumbnail = thumbnail,
            titleText = titleText,
            favicon = favicon,
            isActive = isActive,
            colors = colors,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GridTabCard(
    tab: BrowserTab,
    favicon: Bitmap?,
    thumbnail: Bitmap?,
    isActive: Boolean,
    groupColorHex: Long?,
    onSelect: () -> Unit,
    onLongPress: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    colors: NoxColors = LocalNoxColors.current,
) {
    val borderColor = gridTabBorderColor(isActive, groupColorHex, colors)
    Surface(
        modifier =
            modifier
                .height(148.dp)
                .testTag("tab_grid_card_${tab.id}")
                .combinedClickable(onClick = onSelect, onLongClick = onLongPress),
        shape = RoundedCornerShape(8.dp),
        color = gridTabCardBackgroundColor(isActive, colors),
        border = BorderStroke(width = gridTabCardBorderWidth(isActive), color = borderColor),
    ) {
        GridTabCardBody(
            tab = tab,
            favicon = favicon,
            thumbnail = thumbnail,
            isActive = isActive,
            colors = colors,
            onClose = onClose,
        )
    }
}
