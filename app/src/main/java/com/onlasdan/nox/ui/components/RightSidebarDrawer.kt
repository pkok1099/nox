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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
    val focusManager = LocalFocusManager.current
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

    val modeTabs =
        remember(tabs, isIncognitoMode) {
            tabs.filter { it.isIncognito == isIncognitoMode }
        }
    val displayedTabs =
        remember(modeTabs, searchQuery) {
            val q = searchQuery.trim()
            if (q.isEmpty()) {
                modeTabs
            } else {
                modeTabs.filter { tab ->
                    tab.title.contains(q, ignoreCase = true) ||
                        tab.domain.contains(q, ignoreCase = true) ||
                        tab.url.contains(q, ignoreCase = true)
                }
            }
        }

    val displayedTabMap = remember(displayedTabs) { displayedTabs.associateBy { it.id } }
    val activeGroups =
        remember(tabGroups, displayedTabMap, isIncognitoMode) {
            if (isIncognitoMode) {
                emptyList()
            } else {
                tabGroups.mapNotNull { group ->
                    val members = group.memberTabIds.mapNotNull { displayedTabMap[it] }
                    if (members.isEmpty() && searchQuery.isNotBlank()) {
                        null
                    } else {
                        group to members
                    }
                }
            }
        }
    val groupedTabIds =
        remember(tabGroups, isIncognitoMode) {
            if (isIncognitoMode) {
                emptySet()
            } else {
                tabGroups.flatMap { it.memberTabIds }.toSet()
            }
        }
    val ungroupedTabs =
        remember(displayedTabs, groupedTabIds) {
            displayedTabs.filterNot { it.id in groupedTabIds }
        }
    val rowGroupIds =
        remember(activeGroups, ungroupedTabs) {
            buildMap<Long, Long?> {
                activeGroups.forEach { (group, members) ->
                    if (!group.isCollapsed) {
                        members.forEach { put(it.id, group.id) }
                    }
                }
                ungroupedTabs.forEach { put(it.id, null) }
            }
        }
    val orderedListTabIds =
        remember(activeGroups, ungroupedTabs) {
            buildList {
                activeGroups.forEach { (group, members) ->
                    if (!group.isCollapsed) {
                        members.forEach { add(it.id) }
                    }
                }
                ungroupedTabs.forEach { add(it.id) }
            }
        }
    val orderedTabIndexMap =
        remember(orderedListTabIds) {
            orderedListTabIds.withIndex().associate { (i, id) -> id to i }
        }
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
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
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

                Text(
                    text = stringResource(R.string.sidebar_tab_count, modeTabs.size),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.muted,
                    modifier =
                        Modifier
                            .padding(horizontal = 4.dp)
                            .testTag("tabs_count_badge"),
                )

                Spacer(modifier = Modifier.weight(1f))

                if (!isIncognitoMode) {
                    IconButton(
                        onClick = {
                            newGroupTargetTabId =
                                activeTabId?.takeIf { id ->
                                    modeTabs.any { it.id == id }
                                }
                            showNewGroupDialog = true
                        },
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

                IconButton(
                    onClick = ext.actions.onToggleTabDisplayForm,
                    modifier =
                        Modifier
                            .size(44.dp)
                            .testTag("right_sidebar_display_form_toggle"),
                ) {
                    Icon(
                        imageVector =
                            if (tabDisplayForm ==
                                "Grid"
                            ) {
                                Icons.Outlined.ViewAgenda
                            } else {
                                Icons.Outlined.GridView
                            },
                        contentDescription =
                            if (tabDisplayForm ==
                                "Grid"
                            ) {
                                stringResource(R.string.sidebar_list_view)
                            } else {
                                stringResource(R.string.sidebar_grid_view)
                            },
                        tint = colors.ink,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Surface(
                    shape = CircleShape,
                    color =
                        if (isIncognitoMode) {
                            colors.accent
                        } else {
                            colors.softSurface
                        },
                    border =
                        BorderStroke(
                            1.dp,
                            if (isIncognitoMode) {
                                colors.accent
                            } else {
                                colors.hairline
                            },
                        ),
                    modifier =
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .testTag("tabs_incognito_toggle")
                            .clickable(onClick = onToggleIncognitoMode),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector =
                                if (isIncognitoMode) {
                                    Icons.Filled.VisibilityOff
                                } else {
                                    Icons.Outlined.VisibilityOff
                                },
                            contentDescription = stringResource(R.string.sidebar_incognito),
                            tint =
                                if (isIncognitoMode) {
                                    NoxPalette.Ink
                                } else {
                                    colors.ink
                                },
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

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
            if (isGrid) {
                LaunchedEffect(listState, displayedTabMap) {
                    snapshotFlow { listState.layoutInfo.visibleItemsInfo.map { it.key } }
                        .distinctUntilChanged()
                        .collect { visibleKeys ->
                            val tabMap = latestDisplayedTabMap
                            val thumbs = latestThumbnails
                            for (key in visibleKeys) {
                                val keyStr = key as? String ?: continue
                                val idsPart = keyStr.substringAfter("grid_", "")
                                if (idsPart.isEmpty()) {
                                    continue
                                }
                                for (idStr in idsPart.split('+')) {
                                    val tabId = idStr.toLongOrNull() ?: continue
                                    val tab = tabMap[tabId]
                                    if (tab != null && !tab.isHomepage && thumbs[tabId] == null) {
                                        latestOnRequestThumbnail(tabId)
                                    }
                                }
                            }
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
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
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
                                        onBoundsChanged = {
                                            top,
                                            bottom,
                                            ->
                                            val next = packFloats(top, bottom)
                                            if (rowBounds[tab.id] !=
                                                next
                                            ) {
                                                rowBounds[tab.id] = next
                                            }
                                        },
                                        onDragStart = {
                                            draggingTabId = tab.id
                                            dragOffsetY = 0f
                                            dropTargetTabId = null
                                            dropAsGroup = false
                                        },
                                        onDragDelta = { dy ->
                                            dragOffsetY += dy
                                            val b = rowBounds[tab.id]
                                            if (b != null && abs(dragOffsetY) > DRAG_ACTIVATION_THRESHOLD_PX) {
                                                val centerY =
                                                    (unpackFloat1(b) + unpackFloat2(b)) * CENTER_HALF + dragOffsetY
                                                /**
                                                 * The hit id of the .
                                                 */
                                                var hitId: Long? = null
                                                var hitTop = 0f
                                                var hitBottom = 0f
                                                for ((id, packed) in rowBounds) {
                                                    if (id != tab.id) {
                                                        val t = unpackFloat1(packed)
                                                        val bt = unpackFloat2(packed)
                                                        if (centerY in t..bt) {
                                                            hitId = id
                                                            hitTop = t
                                                            hitBottom = bt
                                                            break
                                                        }
                                                    }
                                                }
                                                if (hitId != null) {
                                                    dropTargetTabId = hitId
                                                    val h = (hitBottom - hitTop).coerceAtLeast(1f)
                                                    val rel = (centerY - hitTop) / h
                                                    dropAsGroup =
                                                        !isIncognitoMode &&
                                                        rel in DROP_AS_GROUP_RANGE_START..DROP_AS_GROUP_RANGE_END
                                                } else {
                                                    dropTargetTabId = null
                                                    dropAsGroup = false
                                                }
                                            }
                                        },
                                        onDragEnd = { moved ->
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
                                        },
                                        onSelect = {
                                            onSelectTab(tab.id)
                                            onCloseDrawer()
                                        },
                                        onLongPress = {
                                            if (!tab.isIncognito) {
                                                tabActionTarget = tab
                                            }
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
                                onBoundsChanged = {
                                    top,
                                    bottom,
                                    ->
                                    val next = packFloats(top, bottom)
                                    if (rowBounds[tab.id] !=
                                        next
                                    ) {
                                        rowBounds[tab.id] = next
                                    }
                                },
                                onDragStart = {
                                    draggingTabId = tab.id
                                    dragOffsetY = 0f
                                    dropTargetTabId = null
                                    dropAsGroup = false
                                },
                                onDragDelta = { dy ->
                                    dragOffsetY += dy
                                    val b = rowBounds[tab.id]
                                    if (b != null && abs(dragOffsetY) > DRAG_ACTIVATION_THRESHOLD_PX) {
                                        val centerY = (unpackFloat1(b) + unpackFloat2(b)) * CENTER_HALF + dragOffsetY
                                        /**
                                         * The hit id of the .
                                         */
                                        var hitId: Long? = null
                                        var hitTop = 0f
                                        var hitBottom = 0f
                                        for ((id, packed) in rowBounds) {
                                            if (id != tab.id) {
                                                val t = unpackFloat1(packed)
                                                val bt = unpackFloat2(packed)
                                                if (centerY in t..bt) {
                                                    hitId = id
                                                    hitTop = t
                                                    hitBottom = bt
                                                    break
                                                }
                                            }
                                        }
                                        if (hitId != null) {
                                            dropTargetTabId = hitId
                                            val h = (hitBottom - hitTop).coerceAtLeast(1f)
                                            val rel = (centerY - hitTop) / h
                                            dropAsGroup =
                                                !isIncognitoMode &&
                                                rel in DROP_AS_GROUP_RANGE_START..DROP_AS_GROUP_RANGE_END
                                        } else {
                                            dropTargetTabId = null
                                            dropAsGroup = false
                                        }
                                    }
                                },
                                onDragEnd = { moved ->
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
                                },
                                onSelect = {
                                    onSelectTab(tab.id)
                                    onCloseDrawer()
                                },
                                onLongPress = {
                                    if (!tab.isIncognito) {
                                        tabActionTarget = tab
                                    }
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
        val inGroup = actionTab.id in groupedTabIds
        AlertDialog(
            onDismissRequest = { tabActionTarget = null },
            title = {
                Text(
                    text = actionTab.title.ifBlank { actionTab.domain.ifBlank { stringResource(R.string.tabs_title) } },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            tabActionTarget = null
                            newGroupTargetTabId = actionTab.id
                            showNewGroupDialog = true
                        },
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                    ) {
                        Text(stringResource(R.string.sidebar_new_group), modifier = Modifier.fillMaxWidth())
                    }
                    if (tabGroups.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                tabActionTarget = null
                                moveTargetTab = actionTab
                            },
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                        ) {
                            Text(stringResource(R.string.sidebar_move_to_group), modifier = Modifier.fillMaxWidth())
                        }
                    }
                    if (inGroup) {
                        TextButton(
                            onClick = {
                                tabActionTarget = null
                                ext.actions.onRemoveTabFromGroup(actionTab.id)
                            },
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                        ) {
                            Text(stringResource(R.string.sidebar_remove_from_group), modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    tabActionTarget = null
                }, modifier = Modifier.height(44.dp)) { Text(stringResource(R.string.action_cancel_en)) }
            },
        )
    }

    // Move to group picker dialog
    val moveTab = moveTargetTab
    if (moveTab != null) {
        AlertDialog(
            onDismissRequest = { moveTargetTab = null },
            title = { Text(stringResource(R.string.sidebar_move_to_group)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    tabGroups.forEach { group ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        ext.actions.onMoveTabToGroup(moveTab.id, group.id)
                                        moveTargetTab = null
                                    }.padding(horizontal = 8.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(group.colorHex)),
                            )
                            Text(
                                text = group.name,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${group.memberTabIds.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.muted,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    moveTargetTab = null
                }, modifier = Modifier.height(44.dp)) { Text(stringResource(R.string.action_cancel_en)) }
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
    onLongPress: () -> Unit,
    onClose: () -> Unit,
    colors: NoxColors = LocalNoxColors.current,
) {
    val homepageLabel = stringResource(R.string.sidebar_tab_homepage)
    val newTabLabel = stringResource(R.string.sidebar_tab_new)
    val titleText =
        remember(tab.title, tab.domain, tab.isHomepage) {
            when {
                tab.title.isNotBlank() -> tab.title
                tab.domain.isNotBlank() -> tab.domain
                tab.isHomepage -> homepageLabel
                else -> newTabLabel
            }
        }
    val borderColor =
        when {
            isDragging -> colors.accent
            isDropTargetForGroup -> colors.accent
            isDropTargetForReorder -> colors.accentLabel
            isActive -> colors.accent
            groupColorHex != null -> Color(groupColorHex).copy(alpha = 0.5f)
            else -> colors.divider
        }
    val bgColor =
        when {
            isDropTargetForGroup -> colors.accentSoft
            isActive -> colors.accentSoft
            else -> colors.surface
        }

    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .zIndex(
                    if (isDragging) {
                        DRAGGING_Z_INDEX
                    } else {
                        0f
                    },
                ).onPlaced { coords ->
                    val top = coords.positionInParent().y
                    onBoundsChanged(top, top + coords.size.height.toFloat())
                }.let { mod ->
                    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
                    val fastSpatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
                    val animatedShiftYState =
                        animateFloatAsState(
                            targetValue =
                                if (isDragging) {
                                    0f
                                } else {
                                    reorderShiftY
                                },
                            animationSpec = fastSpatial,
                            label = "tab_reorder_shift",
                        )
                    val targetScaleState =
                        animateFloatAsState(
                            targetValue =
                                when {
                                    isDragging -> DRAG_SCALE
                                    isDropTargetForGroup -> DRAG_SCALE
                                    else -> 1f
                                },
                            animationSpec = fastSpatial,
                            label = "tab_drag_scale",
                        )
                    mod.graphicsLayer {
                        translationY =
                            if (isDragging) {
                                dragOffsetYProvider()
                            } else {
                                animatedShiftYState.value
                            }
                        val s = targetScaleState.value
                        scaleX = s
                        scaleY = s
                        if (isDragging) {
                            shadowElevation = DRAWER_SHADOW_ELEVATION_DP
                        }
                    }
                }.then(
                    if (groupColorHex != null) {
                        Modifier.padding(start = 12.dp)
                    } else {
                        Modifier
                    },
                ).testTag("tab_row_${tab.id}")
                .pointerInput(tab.id) {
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
                        onDragEnd = {
                            onDragEnd(totalMoved > DRAG_ACTIVATION_THRESHOLD_PX)
                        },
                        onDragCancel = {
                            onDragEnd(false)
                        },
                    )
                }.clickable(onClick = onSelect),
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        border =
            BorderStroke(
                width =
                    when {
                        isDropTargetForGroup -> 2.dp
                        isActive || isDragging -> 1.5.dp
                        else -> 1.dp
                    },
                color = borderColor,
            ),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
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
            IconButton(
                onClick = onClose,
                modifier =
                    Modifier
                        .size(44.dp)
                        .testTag("tab_close_${tab.id}"),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.sidebar_close_tab),
                    tint = colors.muted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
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
    val homepageLabel = stringResource(R.string.sidebar_tab_homepage)
    val newTabLabel = stringResource(R.string.sidebar_tab_new)
    val titleText =
        remember(tab.title, tab.domain, tab.isHomepage) {
            when {
                tab.title.isNotBlank() -> tab.title
                tab.domain.isNotBlank() -> tab.domain
                tab.isHomepage -> homepageLabel
                else -> newTabLabel
            }
        }
    val borderColor =
        when {
            isActive -> colors.accent
            groupColorHex != null -> Color(groupColorHex).copy(alpha = 0.55f)
            else -> colors.divider
        }

    Surface(
        modifier =
            modifier
                .height(148.dp)
                .testTag("tab_grid_card_${tab.id}")
                .combinedClickable(
                    onClick = onSelect,
                    onLongClick = onLongPress,
                ),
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
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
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
                IconButton(
                    onClick = onClose,
                    modifier =
                        Modifier
                            .size(44.dp)
                            .testTag("tab_close_${tab.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.sidebar_close_tab),
                        tint = colors.muted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = colors.divider)
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(colors.softSurface),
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
    }
}
