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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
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

/** Finds the first row whose bounds contain the dragged center. */
private fun findDropTargetHit(
    centerY: Float,
    rowBounds: Map<Long, Long>,
    draggedId: Long,
): DropTargetHit? {
    for ((id, packed) in rowBounds) {
        if (id != draggedId) {
            val top = unpackFloat1(packed)
            val bottom = unpackFloat2(packed)
            if (centerY in top..bottom) {
                return DropTargetHit(id, top, bottom)
            }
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
        if (tab != null && !tab.isHomepage && thumbs[tabId] == null) {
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
        Icon(
            imageVector =
                if (isGrid) {
                    Icons.Outlined.ViewAgenda
                } else {
                    Icons.Outlined.GridView
                },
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
}

/** Incognito toggle in the drawer top bar. */
@Composable
private fun DrawerIncognitoToggleButton(
    isIncognitoMode: Boolean,
    onToggle: () -> Unit,
    colors: NoxColors,
) {
    val bg =
        if (isIncognitoMode) {
            colors.accent
        } else {
            colors.softSurface
        }
    val borderColor =
        if (isIncognitoMode) {
            colors.accent
        } else {
            colors.hairline
        }
    val icon =
        if (isIncognitoMode) {
            Icons.Filled.VisibilityOff
        } else {
            Icons.Outlined.VisibilityOff
        }
    val tint =
        if (isIncognitoMode) {
            NoxPalette.Ink
        } else {
            colors.ink
        }
    Surface(
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, borderColor),
        modifier =
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .testTag("tabs_incognito_toggle")
                .clickable(onClick = onToggle),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = stringResource(R.string.sidebar_incognito),
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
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
        title = {
            Text(
                text = tab.title.ifBlank { tab.domain.ifBlank { stringResource(R.string.tabs_title) } },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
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
        TextButton(
            onClick = onNewGroup,
            modifier = Modifier.fillMaxWidth().height(44.dp),
        ) {
            Text(stringResource(R.string.sidebar_new_group), modifier = Modifier.fillMaxWidth())
        }
        if (hasGroups) {
            TextButton(
                onClick = onMoveToGroup,
                modifier = Modifier.fillMaxWidth().height(44.dp),
            ) {
                Text(stringResource(R.string.sidebar_move_to_group), modifier = Modifier.fillMaxWidth())
            }
        }
        if (inGroup) {
            TextButton(
                onClick = onRemoveFromGroup,
                modifier = Modifier.fillMaxWidth().height(44.dp),
            ) {
                Text(stringResource(R.string.sidebar_remove_from_group), modifier = Modifier.fillMaxWidth())
            }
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
    val colors = LocalNoxColors.current
    val ext = LocalExtendedFeatures.current
    var searchQuery by remember { mutableStateOf("") }

    // Dialog states for tab groups
    var tabActionTarget by remember { mutableStateOf<BrowserTab?>(null) }
    var moveTargetTab by remember { mutableStateOf<BrowserTab?>(null) }
    var newGroupTargetTabId by remember { mutableStateOf<Long?>(null) }
    var showNewGroupDialog by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<TabGroup?>(null) }

    // Drag-and-drop state for List mode (Android home-screen style: merge into group or shift aside to reorder)
    val density = LocalDensity.current
    var draggingTabId by remember { mutableStateOf<Long?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var dropTargetTabId by remember { mutableStateOf<Long?>(null) }
    var dropAsGroup by remember { mutableStateOf(false) }
    val rowBounds = remember { mutableMapOf<Long, Long>() }

    val lists =
        remember(tabs, tabGroups, isIncognitoMode, searchQuery) {
            computeDrawerTabLists(tabs, tabGroups, isIncognitoMode, searchQuery)
        }
    val modeTabs = lists.modeTabs
    val displayedTabs = lists.displayedTabs
    val displayedTabMap = lists.displayedTabMap
    val activeGroups = lists.activeGroups
    val groupedTabIds = lists.groupedTabIds
    val ungroupedTabs = lists.ungroupedTabs
    val rowGroupIds = lists.rowGroupIds
    val orderedListTabIds = lists.orderedListTabIds
    val orderedTabIndexMap = lists.orderedTabIndexMap
    val rowSpacingPx = with(density) { 8.dp.toPx() }

    fun computeShiftYFor(tabId: Long): Float {
        val activeDragId = draggingTabId ?: return 0f
        if (activeDragId == tabId || dropAsGroup) {
            return 0f
        }
        val targetId = dropTargetTabId ?: return 0f
        val draggedIdx = orderedTabIndexMap[activeDragId] ?: -1
        val targetIdx = orderedTabIndexMap[targetId] ?: -1
        val myIdx = orderedTabIndexMap[tabId] ?: -1
        if (draggedIdx < 0 || targetIdx < 0 || myIdx < 0) {
            return 0f
        }
        val b = rowBounds[activeDragId] ?: return 0f
        val stepPx = (unpackFloat2(b) - unpackFloat1(b)) + rowSpacingPx
        return when {
            draggedIdx < targetIdx && myIdx in (draggedIdx + 1)..targetIdx -> -stepPx
            draggedIdx > targetIdx && myIdx in targetIdx until draggedIdx -> stepPx
            else -> 0f
        }
    }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        if (showHistory) {
            HistoryScreen(
                history = history,
                onBack = onCloseDrawer,
                onOpenHistory = { title, url ->
                    onOpenHistoryUrl(title, url)
                    onCloseDrawer()
                },
                onDeleteHistoryItem = onDeleteHistoryItem,
                onClearAllHistory = onClearAllHistory,
                inSheet = true,
                onCloseSheet = onCloseDrawer,
            )
        } else {
            // Top bar: "+" (new tab), tab count, optional "+ Group", Incognito toggle, close button
            DrawerTopBar(
                tabCount = modeTabs.size,
                tabDisplayForm = tabDisplayForm,
                isIncognitoMode = isIncognitoMode,
                colors = colors,
                actions =
                    DrawerTopBarActions(
                        onNewTab = onNewTab,
                        onNewGroup = {
                            newGroupTargetTabId =
                                activeTabId?.takeIf { id ->
                                    modeTabs.any { it.id == id }
                                }
                            showNewGroupDialog = true
                        },
                        onToggleTabDisplayForm = ext.actions.onToggleTabDisplayForm,
                        onToggleIncognitoMode = onToggleIncognitoMode,
                        onCloseDrawer = onCloseDrawer,
                    ),
            )

            // Search bar "Search your tabs"
            NoxSearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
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

            val listState = rememberLazyListState()
            val isGrid = tabDisplayForm == "Grid"
            val latestDisplayedTabMap by rememberUpdatedState(displayedTabMap)
            val latestThumbnails by rememberUpdatedState(ext.state.tabThumbnails)
            val latestOnRequestThumbnail by rememberUpdatedState(ext.actions.onRequestTabThumbnail)
            val dragOffsetProvider = remember { { dragOffsetY } }
            val zeroOffsetProvider = remember { { 0f } }
            val onSlimBoundsChanged: (BrowserTab, Float, Float) -> Unit = { tab, top, bottom ->
                val next = packFloats(top, bottom)
                if (rowBounds[tab.id] != next) {
                    rowBounds[tab.id] = next
                }
            }
            val onSlimDragStart: (BrowserTab) -> Unit = { tab ->
                draggingTabId = tab.id
                dragOffsetY = 0f
                dropTargetTabId = null
                dropAsGroup = false
            }
            val onSlimDragDelta: (BrowserTab, Float) -> Unit = { tab, dy ->
                dragOffsetY += dy
                val b = rowBounds[tab.id]
                if (b != null && abs(dragOffsetY) > DRAG_ACTIVATION_THRESHOLD_PX) {
                    val centerY = (unpackFloat1(b) + unpackFloat2(b)) * CENTER_HALF + dragOffsetY
                    val hit = findDropTargetHit(centerY, rowBounds, tab.id)
                    if (hit != null) {
                        dropTargetTabId = hit.id
                        val h = (hit.bottom - hit.top).coerceAtLeast(1f)
                        val rel = (centerY - hit.top) / h
                        dropAsGroup = !isIncognitoMode && rel in DROP_AS_GROUP_RANGE_START..DROP_AS_GROUP_RANGE_END
                    } else {
                        dropTargetTabId = null
                        dropAsGroup = false
                    }
                }
            }
            val onSlimDragEnd: (BrowserTab, Boolean) -> Unit = { tab, moved ->
                if (!moved) {
                    if (!tab.isIncognito) {
                        tabActionTarget = tab
                    }
                } else if (dropAsGroup && dropTargetTabId != null) {
                    ext.actions.onDropTabOnTab(tab.id, dropTargetTabId!!)
                } else {
                    val targetId = dropTargetTabId
                    val targetGrp = targetId?.let { rowGroupIds[it] }
                    ext.actions.onReorderTabInList(tab.id, targetId, targetGrp)
                }
                draggingTabId = null
                dragOffsetY = 0f
                dropTargetTabId = null
                dropAsGroup = false
            }
            if (isGrid) {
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
            // Slim tab list or lazy-thumbnail Grid with collapsible groups
            LazyColumn(
                state = listState,
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (displayedTabs.isEmpty() && activeGroups.isEmpty()) {
                    item(key = "right_sidebar_tabs_empty") {
                        DrawerEmptyState(
                            isIncognitoMode = isIncognitoMode,
                            searchQuery = searchQuery,
                            onNewTab = onNewTab,
                            colors = colors,
                        )
                    }
                } else {
                    activeGroups.forEach { (group, members) ->
                        item(key = "group_header_${group.id}", contentType = "group_header") {
                            TabGroupHeaderRow(
                                group = group,
                                tabCount = members.size,
                                colors = colors,
                                onToggleCollapse = { ext.actions.onToggleTabGroupCollapsed(group.id) },
                                onLongPress = { editingGroup = group },
                            )
                        }
                        if (!group.isCollapsed) {
                            if (isGrid) {
                                val memberRows = members.chunked(2)
                                items(memberRows, key = { row ->
                                    "grp_${group.id}_grid_${row.joinToString("+") { it.id.toString() }}"
                                }, contentType = { "tab_grid_row" }) { rowTabs ->
                                    GridTabPairRow(
                                        rowTabs = rowTabs,
                                        tabFavicons = ext.state.tabFavicons,
                                        tabThumbnails = ext.state.tabThumbnails,
                                        colors = colors,
                                        activeTabId = activeTabId,
                                        groupColorHex = group.colorHex,
                                        onSelectTab = { id ->
                                            onSelectTab(id)
                                            onCloseDrawer()
                                        },
                                        onLongPressTab = { t ->
                                            if (!t.isIncognito) {
                                                tabActionTarget = t
                                            }
                                        },
                                        onCloseTab = onCloseTab,
                                    )
                                }
                            } else {
                                items(
                                    members,
                                    key = { "grp_${group.id}_tab_${it.id}" },
                                    contentType = { "tab_row" },
                                ) { tab ->
                                    val isDragging = draggingTabId == tab.id
                                    val isDropTarget = dropTargetTabId == tab.id && draggingTabId != tab.id
                                    SlimTabRow(
                                        tab = tab,
                                        favicon = ext.state.tabFavicons[tab.id],
                                        colors = colors,
                                        isActive = tab.id == activeTabId,
                                        groupColorHex = group.colorHex,
                                        isDragging = isDragging,
                                        dragOffsetYProvider =
                                            if (isDragging) {
                                                dragOffsetProvider
                                            } else {
                                                zeroOffsetProvider
                                            },
                                        reorderShiftY = computeShiftYFor(tab.id),
                                        isDropTargetForGroup = isDropTarget && dropAsGroup,
                                        isDropTargetForReorder = isDropTarget && !dropAsGroup,
                                        onBoundsChanged = { top, bottom -> onSlimBoundsChanged(tab, top, bottom) },
                                        onDragStart = { onSlimDragStart(tab) },
                                        onDragDelta = { dy -> onSlimDragDelta(tab, dy) },
                                        onDragEnd = { moved -> onSlimDragEnd(tab, moved) },
                                        onSelect = {
                                            onSelectTab(tab.id)
                                            onCloseDrawer()
                                        },
                                        onClose = { onCloseTab(tab.id) },
                                    )
                                }
                            }
                        }
                    }

                    if (isGrid) {
                        val ungroupedRows = ungroupedTabs.chunked(2)
                        items(ungroupedRows, key = { row ->
                            "grid_${row.joinToString("+") { it.id.toString() }}"
                        }, contentType = { "tab_grid_row" }) { rowTabs ->
                            GridTabPairRow(
                                rowTabs = rowTabs,
                                tabFavicons = ext.state.tabFavicons,
                                tabThumbnails = ext.state.tabThumbnails,
                                colors = colors,
                                activeTabId = activeTabId,
                                groupColorHex = null,
                                onSelectTab = { id ->
                                    onSelectTab(id)
                                    onCloseDrawer()
                                },
                                onLongPressTab = { t ->
                                    if (!t.isIncognito) {
                                        tabActionTarget = t
                                    }
                                },
                                onCloseTab = onCloseTab,
                            )
                        }
                    } else {
                        items(ungroupedTabs, key = { it.id }, contentType = { "tab_row" }) { tab ->
                            val isDragging = draggingTabId == tab.id
                            val isDropTarget = dropTargetTabId == tab.id && draggingTabId != tab.id
                            SlimTabRow(
                                tab = tab,
                                favicon = ext.state.tabFavicons[tab.id],
                                colors = colors,
                                isActive = tab.id == activeTabId,
                                groupColorHex = null,
                                isDragging = isDragging,
                                dragOffsetYProvider =
                                    if (isDragging) {
                                        dragOffsetProvider
                                    } else {
                                        zeroOffsetProvider
                                    },
                                reorderShiftY = computeShiftYFor(tab.id),
                                isDropTargetForGroup = isDropTarget && dropAsGroup,
                                isDropTargetForReorder = isDropTarget && !dropAsGroup,
                                onBoundsChanged = { top, bottom -> onSlimBoundsChanged(tab, top, bottom) },
                                onDragStart = { onSlimDragStart(tab) },
                                onDragDelta = { dy -> onSlimDragDelta(tab, dy) },
                                onDragEnd = { moved -> onSlimDragEnd(tab, moved) },
                                onSelect = {
                                    onSelectTab(tab.id)
                                    onCloseDrawer()
                                },
                                onClose = { onCloseTab(tab.id) },
                            )
                        }
                    }
                }
            }
        }
    }

    // Long-press tab menu dialog (non-incognito only)
    val actionTab = tabActionTarget
    if (actionTab != null) {
        TabActionDialog(
            tab = actionTab,
            inGroup = actionTab.id in groupedTabIds,
            hasGroups = tabGroups.isNotEmpty(),
            onDismiss = { tabActionTarget = null },
            onNewGroup = {
                tabActionTarget = null
                newGroupTargetTabId = actionTab.id
                showNewGroupDialog = true
            },
            onMoveToGroup = {
                tabActionTarget = null
                moveTargetTab = actionTab
            },
            onRemoveFromGroup = {
                tabActionTarget = null
                ext.actions.onRemoveTabFromGroup(actionTab.id)
            },
        )
    }

    // Move to group picker dialog
    val moveTab = moveTargetTab
    if (moveTab != null) {
        MoveToGroupDialog(
            tabGroups = tabGroups,
            colors = colors,
            onDismiss = { moveTargetTab = null },
            onMoveToGroup = { groupId ->
                ext.actions.onMoveTabToGroup(moveTab.id, groupId)
                moveTargetTab = null
            },
        )
    }

    // Create new group dialog (editable name + color palette)
    if (showNewGroupDialog) {
        TabGroupNameColorDialog(
            title = stringResource(R.string.sidebar_new_group),
            initialName = stringResource(R.string.sidebar_new_group_default, tabGroups.size + 1),
            initialColorHex = TAB_GROUP_PALETTE.first(),
            confirmLabel = stringResource(R.string.sidebar_create_group),
            onConfirm = { name, colorHex ->
                ext.actions.onCreateTabGroup(newGroupTargetTabId, name, colorHex)
                showNewGroupDialog = false
                newGroupTargetTabId = null
            },
            onDismiss = {
                showNewGroupDialog = false
                newGroupTargetTabId = null
            },
        )
    }

    // Edit or close group dialog (long-press group header)
    val grp = editingGroup
    if (grp != null) {
        TabGroupNameColorDialog(
            title = stringResource(R.string.sidebar_edit_group),
            initialName = grp.name,
            initialColorHex = grp.colorHex,
            confirmLabel = stringResource(R.string.sidebar_save_group),
            onConfirm = { name, colorHex ->
                ext.actions.onUpdateTabGroup(grp.id, name, colorHex)
                editingGroup = null
            },
            onDismiss = { editingGroup = null },
            onCloseGroup = {
                ext.actions.onCloseTabGroup(grp.id)
                editingGroup = null
            },
        )
    }
}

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
    val colors = LocalNoxColors.current
    var nameDraft by remember(initialName) { mutableStateOf(initialName) }
    var selectedColor by remember(initialColorHex) { mutableLongStateOf(initialColorHex) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.sidebar_group_name)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TAB_GROUP_PALETTE.forEach { hex ->
                        val isSel = selectedColor == hex
                        Box(
                            modifier =
                                Modifier
                                    .size(44.dp)
                                    .clickable { selectedColor = hex },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .then(
                                            if (isSel) {
                                                Modifier.border(2.5.dp, colors.ink, CircleShape)
                                            } else {
                                                Modifier
                                            },
                                        ),
                            )
                        }
                    }
                }
                if (onCloseGroup != null) {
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
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(nameDraft, selectedColor) },
                modifier = Modifier.height(44.dp),
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(44.dp),
            ) { Text(stringResource(R.string.action_cancel_en)) }
        },
    )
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
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(group.colorHex)),
            )
            Text(
                text = group.name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "$tabCount",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.muted,
            )
            Icon(
                imageVector =
                    if (group.isCollapsed) {
                        Icons.AutoMirrored.Filled.KeyboardArrowRight
                    } else {
                        Icons.Default.KeyboardArrowDown
                    },
                contentDescription =
                    if (group.isCollapsed) {
                        stringResource(
                            R.string.sidebar_expand,
                        )
                    } else {
                        stringResource(R.string.sidebar_collapse)
                    },
                tint = colors.muted,
                modifier = Modifier.size(18.dp),
            )
        }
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
    val shiftTarget =
        if (isDragging) {
            0f
        } else {
            reorderShiftY
        }
    val scaleTarget =
        when {
            isDragging -> DRAG_SCALE
            isDropTargetForGroup -> DRAG_SCALE
            else -> 1f
        }
    val shift = animateFloatAsState(targetValue = shiftTarget, animationSpec = fastSpatial, label = "tab_reorder_shift")
    val scale = animateFloatAsState(targetValue = scaleTarget, animationSpec = fastSpatial, label = "tab_drag_scale")
    return base.graphicsLayer {
        translationY =
            if (isDragging) {
                dragOffsetYProvider()
            } else {
                shift.value
            }
        val s = scale.value
        scaleX = s
        scaleY = s
        if (isDragging) {
            shadowElevation = DRAWER_SHADOW_ELEVATION_DP
        }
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
        Text(
            text = titleText,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight =
                if (isActive) {
                    FontWeight.Bold
                } else {
                    FontWeight.Medium
                },
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        TabCloseButton(tabId = tabId, onClose = onClose, colors = colors)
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
    val titleText = resolveTabTitle(tab)
    val borderColor =
        slimTabBorderColor(isDragging, isDropTargetForGroup, isDropTargetForReorder, isActive, groupColorHex, colors)
    val rowModifier =
        Modifier
            .fillMaxWidth()
            .zIndex(
                if (isDragging) {
                    DRAGGING_Z_INDEX
                } else {
                    0f
                },
            ).slimTabBoundsReporter(onBoundsChanged)
            .let { slimTabAnimatedModifier(it, isDragging, dragOffsetYProvider, reorderShiftY, isDropTargetForGroup) }
            .then(
                if (groupColorHex != null) {
                    Modifier.padding(start = 12.dp)
                } else {
                    Modifier
                },
            ).testTag("tab_row_${tab.id}")
            .slimTabDragPointer(tab.id, onDragStart, onDragDelta, onDragEnd)
            .clickable(onClick = onSelect)
    Surface(
        modifier = rowModifier,
        shape = RoundedCornerShape(8.dp),
        color = slimTabBackgroundColor(isDropTargetForGroup, isActive, colors),
        border =
            BorderStroke(width = slimTabBorderWidth(isDropTargetForGroup, isActive, isDragging), color = borderColor),
    ) {
        SlimTabRowContent(
            titleText = titleText,
            favicon = favicon,
            isActive = isActive,
            tabId = tab.id,
            colors = colors,
            onClose = onClose,
        )
    }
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
        modifier =
            Modifier
                .fillMaxWidth()
                .then(
                    if (groupColorHex != null) {
                        Modifier.padding(start = 8.dp)
                    } else {
                        Modifier
                    },
                ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rowTabs.forEach { tab ->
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
        Text(
            text = titleText,
            style = MaterialTheme.typography.labelMedium,
            fontWeight =
                if (isActive) {
                    FontWeight.Bold
                } else {
                    FontWeight.Medium
                },
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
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
    val titleText = resolveTabTitle(tab)
    val borderColor = gridTabBorderColor(isActive, groupColorHex, colors)
    Surface(
        modifier =
            modifier
                .height(148.dp)
                .testTag("tab_grid_card_${tab.id}")
                .combinedClickable(onClick = onSelect, onLongClick = onLongPress),
        shape = RoundedCornerShape(8.dp),
        color =
            if (isActive) {
                colors.accentSoft
            } else {
                colors.surface
            },
        border =
            BorderStroke(
                width =
                    if (isActive) {
                        1.5.dp
                    } else {
                        1.dp
                    },
                color = borderColor,
            ),
    ) {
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
}
