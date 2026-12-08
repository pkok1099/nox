@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AddToHomeScreen
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.components.NoxSearchField
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxPalette
import com.onlasdan.nox.ui.theme.NoxStandardMotionTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Duplicated string literals extracted as constants. */
private const val TOGGLE_LABEL_AD_BLOCKING = "Ad blocking"
private const val TOGGLE_LABEL_DESKTOP_SITE = "Desktop site"
private const val TOGGLE_LABEL_GAME_MODE = "Game mode"
private const val TOGGLE_LABEL_INCOGNITO_MODE = "Incognito mode"
private const val TOGGLE_LABEL_NIGHT_MODE = "Night mode"
private const val TOGGLE_LABEL_READ_ALOUD = "Read aloud"
private const val TOGGLE_LABEL_SHOW_IMAGES = "Show images"
private const val MENU_ITEM_SITE_CONFIGURATION = "Site configuration"

private const val FRAME_DELAY_MS = 16L
private const val MENU_GRID_COLUMNS = 5
private const val LONG_PRESS_BLOCK_MS = 5000L
private const val LONG_PRESS_FEEDBACK_MS = 180L
private const val FADE_ALPHA_EPSILON = 0.01f
private const val DIMMED_ALPHA = 0.38f
private const val DRAG_SCALE = 1.10f
private const val DRAGGING_Z_INDEX = 10f

/**
 * Displays the menu screen.
 */
@Composable
public fun MenuScreen(
    settings: NoxSettings,
    isDesktopActive: Boolean,
    isIncognitoNext: Boolean,
    onMenuItemClick: (String) -> Unit,
    onReorderMenuItems: (List<String>) -> Unit = {},
    onCustomizeMenu: (() -> Unit)? = null,
    onClose: () -> Unit,
) {
    BackHandler { onClose() }

    Column(
        modifier = menuOuterModifier(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 600.dp).fillMaxSize(),
        ) {
            MenuPanelContent(
                settings = settings,
                isDesktopActive = isDesktopActive,
                isIncognitoNext = isIncognitoNext,
                onMenuItemClick = onMenuItemClick,
                onReorderMenuItems = onReorderMenuItems,
                onCustomizeMenu = onCustomizeMenu,
                modifier = Modifier.weight(1f),
            )

            Spacer(modifier = Modifier.height(8.dp))

            MenuCloseButton(onClose)
        }
    }
}

/** Builds the outer modifier of the menu screen. */
private fun menuOuterModifier(): Modifier =
    Modifier
        .fillMaxSize()
        .background(NoxPalette.GlassMenu)
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp, vertical = 16.dp)

/** Renders the close button of the menu screen. */
@Composable
private fun MenuCloseButton(onClose: () -> Unit) {
    TextButton(
        onClick = onClose,
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("menu_close_button"),
    ) {
        Text(
            text = stringResource(R.string.action_close),
            color = NoxPalette.GlassCloseText,
            fontSize = 14.sp,
        )
    }
}

/**
 * Displays the menu panel content.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun MenuPanelContent(
    settings: NoxSettings,
    isDesktopActive: Boolean,
    isIncognitoNext: Boolean,
    onMenuItemClick: (String) -> Unit,
    onReorderMenuItems: (List<String>) -> Unit = {},
    onCustomizeMenu: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val state = rememberMenuPanelState(settings, onReorderMenuItems, onMenuItemClick)
    MenuPanelSyncEffect(state, settings)
    MenuAutoScrollEffect(state)
    val extendedState = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current.state
    val status =
        MenuGridStatus(
            settings = settings,
            isDesktopActive = isDesktopActive,
            isIncognitoNext = isIncognitoNext,
            isGameModeActive = extendedState.isGameMode,
            isReadAloudActive = extendedState.readAloudState.isActive,
        )
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        MenuPanelHeaderRow(state, onCustomizeMenu)
        MenuPanelSearchField(state)
        MenuPanelGrid(state, status)
        Spacer(modifier = Modifier.height(8.dp))
    }
}

/** Platform dependencies of the menu panel state. */
private data class MenuPanelDependencies(
    val gridState: LazyGridState,
    val coroutineScope: CoroutineScope,
    val haptics: HapticFeedback,
    val focusManager: FocusManager,
    val touchSlopPx: Float,
)

/** Latest values of the menu panel callbacks and items. */
private data class MenuPanelLatest(
    val activeMenuItems: State<List<String>>,
    val onReorderMenuItems: State<(List<String>) -> Unit>,
    val onMenuItemClick: State<(String) -> Unit>,
)

/** Grid status flags of the menu panel. */
private data class MenuGridStatus(
    val settings: NoxSettings,
    val isDesktopActive: Boolean,
    val isIncognitoNext: Boolean,
    val isGameModeActive: Boolean,
    val isReadAloudActive: Boolean,
)

/** Motion specs shared by the menu grid tiles. */
private data class MenuTileMotion(
    val fastEffects: AnimationSpec<Float>,
    val fastTileSpatial: AnimationSpec<Float>,
    val bottomFadeAlphaState: State<Float>,
)

/** Animation states of a menu grid tile. */
private data class MenuTileAnimation(
    val tileAlphaState: State<Float>,
    val dragScaleState: State<Float>,
)

/** Visual state of a menu grid tile. */
private data class MenuTileState(
    val isToggleItem: Boolean,
    val isStatusActive: Boolean,
    val isSearchMatch: Boolean,
    val isDragging: Boolean,
    val animation: MenuTileAnimation,
)

/** Mutable state of the menu panel: order, drag, search and tooltip state. */
private class MenuPanelState(
    val dependencies: MenuPanelDependencies,
    val latest: MenuPanelLatest,
    initialItems: List<String>,
) {
    var searchQuery by mutableStateOf("")
    val isFiltering: Boolean get() = searchQuery.isNotBlank()
    var orderedItems by mutableStateOf(initialItems)
    var draggedItemKey by mutableStateOf<String?>(null)
    var longPressedItemKey by mutableStateOf<String?>(null)
    val longPressBlockUntilMs = longArrayOf(0L)
    var fingerPosition by mutableStateOf(Offset.Zero)
    var dragStartPosition by mutableStateOf(Offset.Zero)
    var fingerOffsetInItem by mutableStateOf(Offset.Zero)
    var draggedItemSize by mutableStateOf(IntSize.Zero)
    var hasDraggedBeyondSlop by mutableStateOf(false)
    var autoScrollVelocity by mutableFloatStateOf(0f)
    var activeTooltipLabel by mutableStateOf<String?>(null)
    var activeTooltipOffset by mutableStateOf(IntOffset.Zero)
    var activeTooltipSize by mutableStateOf(IntSize.Zero)

    val orderedIndexMap: Map<String, Int> by derivedStateOf {
        orderedItems.withIndex().associate { (index, item) -> item to index }
    }
    val allIconsOrdered: List<String> by derivedStateOf {
        orderedItems + NoxDefaults.allCustomizeMenuItems.filterNot { orderedItems.contains(it) }
    }
    val matchCount: Int by derivedStateOf {
        val trimmed = searchQuery.trim()
        if (trimmed.isEmpty()) {
            orderedItems.size
        } else {
            allIconsOrdered.count { it.contains(trimmed, ignoreCase = true) }
        }
    }
    val displayedItems: List<String> by derivedStateOf {
        val trimmed = searchQuery.trim()
        if (trimmed.isEmpty()) {
            orderedItems
        } else {
            val matches = allIconsOrdered.filter { it.contains(trimmed, ignoreCase = true) }
            val nonMatches = allIconsOrdered.filterNot { it.contains(trimmed, ignoreCase = true) }
            matches + nonMatches
        }
    }

    /** Swaps the dragged item with the item under the pointer, if any. */
    fun trySwapAtPosition(
        pointerPos: Offset,
        itemKey: String,
        offsetInItem: Offset,
        itemSize: IntSize,
    ) {
        val center = (pointerPos - offsetInItem) + Offset(itemSize.width / 2f, itemSize.height / 2f)
        val targetInfo = findSwapTarget(center, itemKey) ?: return
        val targetKey = targetInfo.key as? String ?: return
        val currentList = orderedItems
        val fromIdx = orderedIndexMap[itemKey] ?: -1
        val toIdx = orderedIndexMap[targetKey] ?: -1
        applySwap(fromIdx, toIdx, currentList)
    }

    /** Finds the visible grid item under the dragged item center, excluding the dragged item. */
    private fun findSwapTarget(center: Offset, itemKey: String): LazyGridItemInfo? =
        dependencies.gridState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
            val targetKey = info.key as? String
            targetKey != null && targetKey != itemKey && isInsideCenter(center, info)
        }

    /** Applies the swap of two items when both indices are valid and different. */
    private fun applySwap(
        fromIdx: Int,
        toIdx: Int,
        currentList: List<String>,
    ) {
        if (fromIdx in currentList.indices && toIdx in currentList.indices && fromIdx != toIdx) {
            val updated = currentList.toMutableList()
            val moved = updated.removeAt(fromIdx)
            updated.add(toIdx, moved)
            orderedItems = updated
            dependencies.haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    /** Starts a drag for the item hit by a long press, if any. */
    fun onDragStart(startOffset: Offset) {
        val hit = dependencies.gridState.hitItemAt(startOffset) ?: return
        val hitKey = hit.key as? String ?: return
        longPressedItemKey = hitKey
        longPressBlockUntilMs[0] = SystemClock.uptimeMillis() + LONG_PRESS_BLOCK_MS
        dependencies.haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        activeTooltipLabel = hitKey
        activeTooltipOffset = hit.offset
        activeTooltipSize = hit.size
        if (!isFiltering) {
            beginDrag(hitKey, hit, startOffset)
        }
    }

    /** Records the drag start for the long-pressed item. */
    fun beginDrag(
        hitKey: String,
        hit: LazyGridItemInfo,
        startOffset: Offset,
    ) {
        draggedItemKey = hitKey
        dragStartPosition = startOffset
        fingerPosition = startOffset
        fingerOffsetInItem = startOffset - Offset(hit.offset.x.toFloat(), hit.offset.y.toFloat())
        draggedItemSize = hit.size
        hasDraggedBeyondSlop = false
        autoScrollVelocity = 0f
    }

    /** Handles a drag movement: consumes it and updates the finger and auto-scroll velocity. */
    fun onDrag(
        change: PointerInputChange,
        dragAmount: Offset,
        viewportHeight: Float,
        density: Density,
    ) {
        val activeKey = draggedItemKey ?: return
        change.consume()
        longPressBlockUntilMs[0] = SystemClock.uptimeMillis() + LONG_PRESS_BLOCK_MS
        fingerPosition += dragAmount
        val movedBeyondSlop = (fingerPosition - dragStartPosition).getDistance() > dependencies.touchSlopPx
        if (!hasDraggedBeyondSlop && movedBeyondSlop) {
            hasDraggedBeyondSlop = true
            activeTooltipLabel = null
        }
        autoScrollVelocity = computeAutoScrollVelocity(fingerPosition.y, viewportHeight, density)
        trySwapAtPosition(fingerPosition, activeKey, fingerOffsetInItem, draggedItemSize)
    }

    /** Ends a drag: clears drag state and reports a reorder when the order changed. */
    fun onDragEnd() {
        val activeKey = draggedItemKey
        val releasedLongKey = longPressedItemKey
        draggedItemKey = null
        autoScrollVelocity = 0f
        hasDraggedBeyondSlop = false
        longPressBlockUntilMs[0] = SystemClock.uptimeMillis() + LONG_PRESS_FEEDBACK_MS
        clearLongPressAfterDelay(releasedLongKey)
        if (activeKey != null && orderedItems != latest.activeMenuItems.value) {
            latest.onReorderMenuItems.value(orderedItems)
        }
    }

    /** Cancels a drag: clears drag state and restores the last known order. */
    fun onDragCancel() {
        val releasedLongKey = longPressedItemKey
        draggedItemKey = null
        autoScrollVelocity = 0f
        hasDraggedBeyondSlop = false
        longPressBlockUntilMs[0] = SystemClock.uptimeMillis() + LONG_PRESS_FEEDBACK_MS
        clearLongPressAfterDelay(releasedLongKey)
        orderedItems = latest.activeMenuItems.value
    }

    /** Clears the long-pressed key after the feedback delay, if it is still the same key. */
    fun clearLongPressAfterDelay(releasedLongKey: String?) {
        dependencies.coroutineScope.launch {
            delay(LONG_PRESS_FEEDBACK_MS)
            if (longPressedItemKey == releasedLongKey) {
                longPressedItemKey = null
            }
        }
    }
}

/** Checks whether a point lies inside a visible grid item. */
private fun isInsideCenter(center: Offset, info: LazyGridItemInfo): Boolean =
    center.x >= info.offset.x &&
        center.x <= info.offset.x + info.size.width &&
        center.y >= info.offset.y &&
        center.y <= info.offset.y + info.size.height

/** Finds the visible grid item containing the given offset, if any. */
private fun LazyGridState.hitItemAt(offset: Offset): LazyGridItemInfo? =
    layoutInfo.visibleItemsInfo.firstOrNull { info ->
        offset.x >= info.offset.x &&
            offset.x <= info.offset.x + info.size.width &&
            offset.y >= info.offset.y &&
            offset.y <= info.offset.y + info.size.height
    }

/** Computes the grid auto-scroll velocity for the finger height. */
private fun computeAutoScrollVelocity(
    fingerY: Float,
    viewportHeight: Float,
    density: Density,
): Float =
    with(density) {
        val edgeThresholdPx = 52.dp.toPx()
        val maxSpeed = 12.dp.toPx()
        when {
            fingerY < edgeThresholdPx -> {
                -maxSpeed * edgeScrollFactor(edgeThresholdPx - fingerY, edgeThresholdPx)
            }

            fingerY > viewportHeight - edgeThresholdPx -> {
                maxSpeed * edgeScrollFactor(fingerY - (viewportHeight - edgeThresholdPx), edgeThresholdPx)
            }

            else -> {
                0f
            }
        }
    }

/** Normalizes an edge overflow into a 0..1 scroll factor. */
private fun edgeScrollFactor(overflow: Float, edgeThresholdPx: Float): Float =
    (overflow / edgeThresholdPx).coerceIn(0f, 1f)

/** Creates and remembers the platform dependencies of the menu panel state. */
@Composable
private fun rememberMenuPanelDependencies(): MenuPanelDependencies =
    MenuPanelDependencies(
        gridState = rememberLazyGridState(),
        coroutineScope = rememberCoroutineScope(),
        haptics = LocalHapticFeedback.current,
        focusManager = LocalFocusManager.current,
        touchSlopPx = LocalViewConfiguration.current.touchSlop,
    )

/** Creates the latest-values holder of the menu panel state. */
@Composable
private fun rememberMenuPanelLatest(
    settings: NoxSettings,
    onReorderMenuItems: (List<String>) -> Unit,
    onMenuItemClick: (String) -> Unit,
): MenuPanelLatest =
    MenuPanelLatest(
        activeMenuItems = rememberUpdatedState(settings.activeMenuItems),
        onReorderMenuItems = rememberUpdatedState(onReorderMenuItems),
        onMenuItemClick = rememberUpdatedState(onMenuItemClick),
    )

/** Creates and remembers the menu panel state. */
@Composable
private fun rememberMenuPanelState(
    settings: NoxSettings,
    onReorderMenuItems: (List<String>) -> Unit,
    onMenuItemClick: (String) -> Unit,
): MenuPanelState {
    val dependencies = rememberMenuPanelDependencies()
    val latest = rememberMenuPanelLatest(settings, onReorderMenuItems, onMenuItemClick)
    return remember {
        MenuPanelState(
            dependencies = dependencies,
            latest = latest,
            initialItems = settings.activeMenuItems,
        )
    }
}

/** Syncs the menu panel order with settings and resets drag state while searching. */
@Composable
private fun MenuPanelSyncEffect(state: MenuPanelState, settings: NoxSettings) {
    SideEffect {
        if (state.draggedItemKey == null && state.orderedItems != settings.activeMenuItems) {
            state.orderedItems = settings.activeMenuItems
        }
    }
    LaunchedEffect(state.searchQuery) {
        if (state.searchQuery.isNotBlank()) {
            state.draggedItemKey = null
            state.autoScrollVelocity = 0f
            state.dependencies.gridState.scrollToItem(0)
        }
    }
}

/** Auto-scrolls the menu grid while an item is dragged near an edge. */
@Composable
private fun MenuAutoScrollEffect(state: MenuPanelState) {
    LaunchedEffect(state.draggedItemKey) {
        val activeKey = state.draggedItemKey
        if (activeKey == null) {
            state.autoScrollVelocity = 0f
        } else {
            autoScrollLoop(state, activeKey)
        }
    }
}

/** Scrolls the grid while a drag is active, re-checking the swap target after each scroll. */
private suspend fun CoroutineScope.autoScrollLoop(state: MenuPanelState, activeKey: String) {
    while (isActive) {
        if (state.autoScrollVelocity != 0f) {
            val scrolled = state.dependencies.gridState.scrollBy(state.autoScrollVelocity)
            if (scrolled != 0f) {
                state.trySwapAtPosition(
                    state.fingerPosition,
                    activeKey,
                    state.fingerOffsetInItem,
                    state.draggedItemSize,
                )
            }
        }
        delay(FRAME_DELAY_MS)
    }
}

/** Renders the title, dragged-item chip and customize button of the menu panel. */
@Composable
private fun MenuPanelHeaderRow(state: MenuPanelState, onCustomizeMenu: (() -> Unit)?) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.menu_title),
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            modifier = Modifier.weight(1f),
        )
        if (state.draggedItemKey != null) {
            MenuDraggedItemChip(state.draggedItemKey.orEmpty())
        }
        if (onCustomizeMenu != null) {
            MenuCustomizeButton(state.orderedItems.size, onCustomizeMenu)
        }
    }
}

/** Renders the dragged-item chip of the menu panel header. */
@Composable
private fun MenuDraggedItemChip(label: String) {
    val colors = LocalNoxColors.current
    Surface(
        modifier = Modifier.padding(end = 8.dp),
        shape = RoundedCornerShape(999.dp),
        color = colors.accentDeep.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.6f)),
    ) {
        Text(
            text = label,
            color = colors.accentTextOnDark,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 140.dp).padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

/** Renders the customize-menu button of the menu panel header. */
@Composable
private fun MenuCustomizeButton(itemCount: Int, onCustomizeMenu: () -> Unit) {
    Surface(
        modifier =
            Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(4.dp))
                .clickable(onClick = onCustomizeMenu)
                .testTag("menu_customize_button"),
        shape = RoundedCornerShape(4.dp),
        color = Color.White.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
    ) {
        MenuCustomizeButtonContent(itemCount)
    }
}

/** Renders the content of the customize-menu button. */
@Composable
private fun MenuCustomizeButtonContent(itemCount: Int) {
    Row(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.DashboardCustomize,
            contentDescription = stringResource(R.string.customize_menu_title),
            tint = Color.White,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "Atur ($itemCount/${NoxDefaults.allCustomizeMenuItems.size})",
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Renders the search field of the menu panel. */
@Composable
private fun MenuPanelSearchField(state: MenuPanelState) {
    val colors = LocalNoxColors.current
    NoxSearchField(
        query = state.searchQuery,
        onQueryChange = { state.searchQuery = it },
        placeholder = "Cari ${NoxDefaults.allCustomizeMenuItems.size} ikon menu…",
        inputTestTag = "menu_search_input",
        clearTestTag = "menu_search_clear_button",
        clearContentDescription = "Hapus pencarian",
        containerColor = Color.White.copy(alpha = 0.08f),
        borderColor = colors.accent.copy(alpha = 0.55f).takeIf { state.isFiltering } ?: Color.White.copy(alpha = 0.14f),
        textColor = Color.White,
        mutedColor = NoxPalette.GlassMutedText,
        iconTint = colors.accentTextOnDark.takeIf { state.isFiltering } ?: NoxPalette.GlassMutedText,
        cursorColor = colors.accent,
        modifier = Modifier.padding(bottom = 12.dp),
        trailingContent =
            if (state.isFiltering) {
                { MenuSearchCountText(state.matchCount) }
            } else {
                null
            },
    )
}

/** Renders the match-count text of the menu search field. */
@Composable
private fun MenuSearchCountText(matchCount: Int) {
    val colors = LocalNoxColors.current
    Text(
        text = "$matchCount/${NoxDefaults.allCustomizeMenuItems.size}",
        color = colors.accentTextOnDark.takeIf { matchCount > 0 } ?: NoxPalette.GlassMutedText,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

/** Renders the menu icon grid with its motion specs and status flags. */
@Composable
private fun ColumnScope.MenuPanelGrid(state: MenuPanelState, status: MenuGridStatus) {
    NoxStandardMotionTheme {
        @OptIn(ExperimentalMaterial3ExpressiveApi::class)
        val fastEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

        @OptIn(ExperimentalMaterial3ExpressiveApi::class)
        val fastTileSpatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
        val hasMoreBelow by remember { derivedStateOf { state.dependencies.gridState.canScrollForward } }
        val bottomFadeAlphaState =
            animateFloatAsState(
                targetValue = 1f.takeIf { hasMoreBelow } ?: 0f,
                animationSpec = fastEffects,
                label = "menu_grid_bottom_fade",
            )
        MenuGridLazyGrid(state, status, MenuTileMotion(fastEffects, fastTileSpatial, bottomFadeAlphaState))
    }
}

/** Renders the menu icon grid and its drag tooltip. */
@Composable
private fun ColumnScope.MenuGridLazyGrid(
    state: MenuPanelState,
    status: MenuGridStatus,
    motion: MenuTileMotion,
) {
    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        LazyVerticalGrid(
            state = state.dependencies.gridState,
            columns = GridCells.Fixed(MENU_GRID_COLUMNS),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = menuGridModifier(state, motion.bottomFadeAlphaState),
        ) {
            items(items = state.displayedItems, key = { it }, contentType = { menuTileContentType(it) }) { label ->
                MenuGridTileItem(label, state, status, motion)
            }
        }
        MenuGridTooltip(state)
    }
}

/** Builds the modifier of the menu icon grid. */
private fun menuGridModifier(state: MenuPanelState, bottomFadeAlphaState: State<Float>): Modifier =
    Modifier
        .fillMaxSize()
        .testTag("menu_icon_grid")
        .then(menuGridDragModifier(state))
        .then(menuGridFadeModifier(bottomFadeAlphaState))

/** Builds the drag-gesture modifier of the menu grid. */
private fun menuGridDragModifier(state: MenuPanelState): Modifier =
    Modifier.pointerInput(Unit) {
        detectDragGesturesAfterLongPress(
            onDragStart = { state.onDragStart(it) },
            onDrag = { change, dragAmount -> state.onDrag(change, dragAmount, size.height.toFloat(), this) },
            onDragEnd = { state.onDragEnd() },
            onDragCancel = { state.onDragCancel() },
        )
    }

/** Builds the bottom-fade brush of the menu grid, or null when there is no fade. */
private fun menuFadeBrush(fadeHeightPx: Float, containerHeight: Float): Brush? =
    if (fadeHeightPx > 0f) {
        Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color.Black),
            startY = containerHeight - fadeHeightPx,
            endY = containerHeight,
        )
    } else {
        null
    }

/** Builds the bottom-fade modifier of the menu grid. */
private fun menuGridFadeModifier(bottomFadeAlphaState: State<Float>): Modifier =
    Modifier
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithCache {
            val fadeHeightPx = 24.dp.toPx().coerceAtMost(size.height)
            val fadeBrush = menuFadeBrush(fadeHeightPx, size.height)
            onDrawWithContent {
                drawContent()
                val fadeAlpha = bottomFadeAlphaState.value
                if (fadeBrush != null && fadeAlpha > FADE_ALPHA_EPSILON) {
                    drawRect(
                        brush = fadeBrush,
                        topLeft = Offset(0f, size.height - fadeHeightPx),
                        size = Size(size.width, fadeHeightPx),
                        alpha = fadeAlpha,
                        blendMode = BlendMode.DstOut,
                    )
                }
            }
        }

/** Returns the grid content type of a menu tile. */
private fun menuTileContentType(label: String): String =
    if (isToggleMenuItem(label)) {
        "menu_tile_toggle"
    } else {
        "menu_tile"
    }

/** Checks whether a menu label is active in the current grid status. */
private fun toggleStatusActive(status: MenuGridStatus, label: String): Boolean =
    mapOf(
        TOGGLE_LABEL_NIGHT_MODE to status.settings.nightMode,
        TOGGLE_LABEL_DESKTOP_SITE to status.isDesktopActive,
        TOGGLE_LABEL_INCOGNITO_MODE to status.isIncognitoNext,
        TOGGLE_LABEL_SHOW_IMAGES to status.settings.showImages,
        TOGGLE_LABEL_AD_BLOCKING to status.settings.adBlockingEnabled,
        TOGGLE_LABEL_GAME_MODE to status.isGameModeActive,
        TOGGLE_LABEL_READ_ALOUD to status.isReadAloudActive,
    )[label] ?: false

/** Builds the visual state of a menu grid tile. */
@Composable
private fun menuTileState(
    state: MenuPanelState,
    status: MenuGridStatus,
    label: String,
    motion: MenuTileMotion,
): MenuTileState {
    val isStatusActive = toggleStatusActive(status, label)
    val trimmedQuery = state.searchQuery.trim()
    val isSearchMatch = state.isFiltering && label.contains(trimmedQuery, ignoreCase = true)
    val isDragging = label == state.draggedItemKey
    return MenuTileState(
        isToggleItem = isToggleMenuItem(label),
        isStatusActive = isStatusActive,
        isSearchMatch = isSearchMatch,
        isDragging = isDragging,
        animation =
            MenuTileAnimation(
                tileAlphaState = menuTileAlpha(state.isFiltering && !isSearchMatch, motion.fastEffects),
                dragScaleState = menuTileScale(isDragging, motion.fastTileSpatial),
            ),
    )
}

/** Animates the search-dim alpha of a menu tile. */
@Composable
private fun menuTileAlpha(isDimmed: Boolean, spec: AnimationSpec<Float>): State<Float> =
    animateFloatAsState(
        targetValue = DIMMED_ALPHA.takeIf { isDimmed } ?: 1f,
        animationSpec = spec,
        label = "menu_tile_search_alpha",
    )

/** Animates the drag scale of a menu tile. */
@Composable
private fun menuTileScale(isDragging: Boolean, spec: AnimationSpec<Float>): State<Float> =
    animateFloatAsState(
        targetValue = DRAG_SCALE.takeIf { isDragging } ?: 1f,
        animationSpec = spec,
        label = "menu_tile_drag_scale",
    )

/** Renders one menu grid tile. */
@Composable
private fun LazyGridItemScope.MenuGridTileItem(
    label: String,
    state: MenuPanelState,
    status: MenuGridStatus,
    motion: MenuTileMotion,
) {
    val tileState = menuTileState(state, status, label, motion)
    MenuGridTile(label, tileState, state)
}

/** Renders a menu grid tile with drag offset, scale and dim animations. */
@Composable
private fun LazyGridItemScope.MenuGridTile(
    label: String,
    tileState: MenuTileState,
    state: MenuPanelState,
) {
    Box(
        modifier = menuTileModifier(tileState, state, label),
    ) {
        if (tileState.isToggleItem) {
            MenuToggleTileContent(label, tileState, state)
        } else {
            MenuPlainTileContent(label, tileState, state)
        }
    }
}

/** Builds the modifier of a menu grid tile. */
private fun LazyGridItemScope.menuTileModifier(
    tileState: MenuTileState,
    state: MenuPanelState,
    label: String,
): Modifier =
    Modifier
        .fillMaxWidth()
        .zIndex(1f.takeIf { tileState.isDragging } ?: 0f)
        .then(Modifier.animateItem().takeIf { !tileState.isDragging } ?: Modifier)
        .graphicsLayer {
            if (tileState.isDragging) {
                applyTileDragOffset(state, label)
            }
            scaleX = tileState.animation.dragScaleState.value
            scaleY = tileState.animation.dragScaleState.value
            alpha = tileState.animation.tileAlphaState.value
        }

/** Applies the drag offset of a dragged menu tile to the graphics layer. */
private fun GraphicsLayerScope.applyTileDragOffset(state: MenuPanelState, label: String) {
    val currentItemInfo =
        state.dependencies.gridState.layoutInfo.visibleItemsInfo
            .firstOrNull { it.key == label }
    if (currentItemInfo != null) {
        val offset =
            (state.fingerPosition - state.fingerOffsetInItem) -
                Offset(currentItemInfo.offset.x.toFloat(), currentItemInfo.offset.y.toFloat())
        translationX = offset.x
        translationY = offset.y
    }
}

/** Renders a toggle menu tile with its status dot. */
@Composable
private fun MenuToggleTileContent(
    label: String,
    tileState: MenuTileState,
    state: MenuPanelState,
) {
    MenuTileBox(label, state) {
        MenuTileStatusDot(tileState.isStatusActive)
        MenuTileIconLabel(label, tileState)
    }
}

/** Renders a plain menu tile. */
@Composable
private fun MenuPlainTileContent(
    label: String,
    tileState: MenuTileState,
    state: MenuPanelState,
) {
    MenuTileBox(label, state) {
        MenuTileIconLabel(label, tileState, PaddingValues(horizontal = 4.dp, vertical = 8.dp))
    }
}

/** Renders the clickable tile box of a menu grid tile. */
@Composable
private fun MenuTileBox(
    label: String,
    state: MenuPanelState,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(74.dp)
                .testTag("menu_item_${label.lowercase().replace(" ", "_")}")
                .clickable(enabled = state.draggedItemKey == null && state.longPressedItemKey == null) {
                    val canClick =
                        state.draggedItemKey == null &&
                            state.longPressedItemKey == null &&
                            SystemClock.uptimeMillis() > state.longPressBlockUntilMs[0]
                    if (canClick) {
                        state.dependencies.focusManager.clearFocus()
                        state.latest.onMenuItemClick.value(label)
                    }
                },
    ) {
        content()
    }
}

/** Renders the status dot of a toggle menu tile. */
@Composable
private fun BoxScope.MenuTileStatusDot(isStatusActive: Boolean) {
    val colors = LocalNoxColors.current
    Box(
        modifier =
            Modifier
                .align(Alignment.TopEnd)
                .padding(2.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(colors.accent.takeIf { isStatusActive } ?: Color.White.copy(alpha = 0.26f)),
    )
}

/** Renders the icon and label of a menu grid tile. */
@Composable
private fun MenuTileIconLabel(
    label: String,
    tileState: MenuTileState,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val colors = LocalNoxColors.current
    Column(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = iconForMenuItem(label),
            contentDescription = label,
            tint = colors.accent.takeIf { tileState.isStatusActive || tileState.isSearchMatch } ?: Color.White,
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.height(4.dp))
        MenuTileLabelText(label)
    }
}

/** Renders the label text of a menu grid tile. */
@Composable
private fun MenuTileLabelText(label: String) {
    Text(
        text = displayLabelForMenuItem(label),
        color = Color.White.copy(alpha = 0.88f),
        fontSize = 11.sp,
        lineHeight = 13.sp,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
    )
}

/** Computes the offset of the menu drag tooltip. */
private fun Density.menuTooltipOffset(state: MenuPanelState): IntOffset {
    val centerX = state.activeTooltipOffset.x + state.activeTooltipSize.width / 2
    val y = (state.activeTooltipOffset.y - 40.dp.roundToPx()).coerceAtLeast(0)
    return IntOffset((centerX - 48.dp.roundToPx()).coerceAtLeast(0), y)
}

/** Renders the drag tooltip of the menu grid. */
@Composable
private fun MenuGridTooltip(state: MenuPanelState) {
    val tooltipLabel = state.activeTooltipLabel ?: return
    Surface(
        color = NoxPalette.NightElevated,
        contentColor = Color.White,
        shape = RoundedCornerShape(4.dp),
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        modifier = Modifier.offset { menuTooltipOffset(state) }.zIndex(DRAGGING_Z_INDEX),
    ) {
        Text(
            text = tooltipLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

/** Tile dengan dot status (toggle) vs tile biasa — dipakai contentType grid + item. */
private fun isToggleMenuItem(label: String): Boolean =
    label == TOGGLE_LABEL_NIGHT_MODE ||
        label == TOGGLE_LABEL_DESKTOP_SITE ||
        label == TOGGLE_LABEL_INCOGNITO_MODE ||
        label == TOGGLE_LABEL_SHOW_IMAGES ||
        label == TOGGLE_LABEL_AD_BLOCKING ||
        label == TOGGLE_LABEL_GAME_MODE ||
        label == TOGGLE_LABEL_READ_ALOUD

/** Label pendek untuk grid menu (kunci item tetap label penuh, hanya tampilan dipendekkan). */
private fun displayLabelForMenuItem(label: String): String =
    when (label) {
        "Add to home screen" -> "Add to home"
        MENU_ITEM_SITE_CONFIGURATION -> "Site config"
        else -> label
    }

/** Icons of the menu items by label. */
private val MENU_ICONS: Map<String, ImageVector> =
    mapOf(
        TOGGLE_LABEL_NIGHT_MODE to Icons.Outlined.DarkMode,
        "Bookmarks" to Icons.Outlined.BookmarkBorder,
        "History" to Icons.Outlined.History,
        "Downloads" to Icons.Outlined.Download,
        TOGGLE_LABEL_INCOGNITO_MODE to Icons.Outlined.VisibilityOff,
        "Share" to Icons.Outlined.Share,
        "Add bookmark" to Icons.Outlined.AddCircleOutline,
        "Add favorite" to Icons.Outlined.StarOutline,
        TOGGLE_LABEL_DESKTOP_SITE to Icons.Outlined.DesktopWindows,
        "Tools" to Icons.Outlined.Build,
        "Settings" to Icons.Outlined.Settings,
        "Find in page" to Icons.Outlined.Search,
        "Translate" to Icons.Outlined.Translate,
        "View source" to Icons.Outlined.Code,
        "Scripts" to Icons.Outlined.Code,
        TOGGLE_LABEL_SHOW_IMAGES to Icons.Outlined.Image,
        "Resource sniffer" to Icons.Outlined.Layers,
        "User-agent" to Icons.Outlined.Devices,
        "Network log" to Icons.Outlined.Terminal,
        MENU_ITEM_SITE_CONFIGURATION to Icons.Outlined.Tune,
        TOGGLE_LABEL_READ_ALOUD to Icons.AutoMirrored.Outlined.VolumeUp,
        "Reload" to Icons.Outlined.Refresh,
        "Reader mode" to Icons.Outlined.Book,
        "AI" to Icons.Outlined.AutoAwesome,
        "Save" to Icons.Outlined.Save,
        "Saved pages" to Icons.Outlined.Bookmarks,
        "Text size" to Icons.Outlined.FormatSize,
        "Print/PDF" to Icons.Outlined.Print,
        "Add to home screen" to Icons.AutoMirrored.Outlined.AddToHomeScreen,
        "Customize menu" to Icons.Outlined.DashboardCustomize,
        "Open with" to Icons.AutoMirrored.Outlined.OpenInNew,
        "Report abuse" to Icons.Outlined.Flag,
        "Full-screen" to Icons.Outlined.Fullscreen,
        "Mark as ad" to Icons.Outlined.Block,
        TOGGLE_LABEL_AD_BLOCKING to Icons.Outlined.Shield,
        "Orientation" to Icons.Outlined.ScreenRotation,
        "Clear data" to Icons.Outlined.DeleteSweep,
        TOGGLE_LABEL_GAME_MODE to Icons.Outlined.SportsEsports,
    )

/** Returns the icon of a menu item, or a folder icon for unknown items. */
private fun iconForMenuItem(label: String): ImageVector = MENU_ICONS[label] ?: Icons.Outlined.Folder

/**
 * Displays the tools screen.
 */
@Composable
public fun ToolsScreen(
    settings: NoxSettings,
    onBack: () -> Unit,
    onFindInPage: () -> Unit,
    onViewSource: () -> Unit,
    onReaderMode: () -> Unit,
    onToggleShowImages: () -> Unit,
    onOpenUserAgent: () -> Unit,
    onOpenSiteConfig: () -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    if (!inSheet) {
        BackHandler { onBack() }
    }
    Column(modifier = toolsOuterModifier(inSheet)) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = stringResource(R.string.tools_title),
            onBack = onBack,
            onCloseSheet = onCloseSheet,
        )
        Column(modifier = toolsContentModifier()) {
            ToolsRowsA(settings, onFindInPage, onViewSource)
            ToolsRowsB(settings, onReaderMode, onToggleShowImages)
            ToolsRowsC()
            ToolsRowsD(settings)
            ToolsRowsE()
            ToolsRowsF(settings, onOpenUserAgent, onOpenSiteConfig)
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/** Builds the outer modifier of the tools screen from its sheet state. */
@Composable
private fun toolsOuterModifier(inSheet: Boolean): Modifier {
    val colors = LocalNoxColors.current
    val sheetModifier =
        if (inSheet) {
            Modifier
        } else {
            Modifier.background(colors.background).navigationBarsPadding()
        }
    return Modifier.fillMaxSize().then(sheetModifier)
}

/** Builds the centered scrollable content modifier of the tools screen. */
@Composable
private fun ColumnScope.toolsContentModifier(): Modifier =
    Modifier
        .widthIn(max = 600.dp)
        .align(Alignment.CenterHorizontally)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp)

/** Renders the find, translate and view-source rows of the tools screen. */
@Composable
private fun ToolsRowsA(
    settings: NoxSettings,
    onFindInPage: () -> Unit,
    onViewSource: () -> Unit,
) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    NoxRowItem(
        title = "Find in page",
        leadingIcon = Icons.Outlined.Search,
        onClick = onFindInPage,
        modifier = Modifier.testTag("tool_find_in_page"),
    )
    NoxRowItem(
        title = "Translate",
        subtitle = "Terjemahkan halaman aktif",
        value = settings.translateTargetLang.uppercase(),
        leadingIcon = Icons.Outlined.Translate,
        onClick = ext.actions.onOpenTranslate,
        modifier = Modifier.testTag("tool_translate"),
    )
    NoxRowItem(
        title = "View source",
        leadingIcon = Icons.Outlined.Code,
        onClick = onViewSource,
        modifier = Modifier.testTag("tool_view_source"),
    )
}

/** Renders the read-aloud, reader-mode and show-images rows of the tools screen. */
@Composable
private fun ToolsRowsB(
    settings: NoxSettings,
    onReaderMode: () -> Unit,
    onToggleShowImages: () -> Unit,
) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    NoxRowItem(
        title = TOGGLE_LABEL_READ_ALOUD,
        subtitle = readAloudSubtitle(ext.state.readAloudState.isActive),
        leadingIcon = Icons.AutoMirrored.Outlined.VolumeUp,
        onClick = ext.actions.onStartReadAloud,
        modifier = Modifier.testTag("tool_read_aloud"),
    )
    NoxRowItem(
        title = "Reader mode",
        leadingIcon = Icons.Outlined.Book,
        onClick = onReaderMode,
        modifier = Modifier.testTag("tool_reader_mode"),
    )
    NoxRowItem(
        title = TOGGLE_LABEL_SHOW_IMAGES,
        subtitle = showImagesSubtitle(settings.showImages),
        leadingIcon = Icons.Outlined.Image,
        showChevron = false,
        trailing = { ShowImagesToggle(settings.showImages, onToggleShowImages) },
        modifier = Modifier.testTag("tool_show_images"),
    )
}

/** Returns the subtitle of the read-aloud row. */
private fun readAloudSubtitle(isActive: Boolean): String =
    "Sedang membacakan…".takeIf { isActive } ?: "Bacakan artikel dengan TTS perangkat"

/** Returns the subtitle of the show-images row. */
private fun showImagesSubtitle(showImages: Boolean): String =
    "Gambar dimuat".takeIf { showImages } ?: "Gambar disembunyikan"

/** Renders the show-images toggle of the tools screen. */
@Composable
private fun ShowImagesToggle(checked: Boolean, onToggle: () -> Unit) {
    NoxToggleSwitch(checked = checked, onCheckedChange = { onToggle() })
}

/** Renders the resource-sniffer and network-log rows of the tools screen. */
@Composable
private fun ToolsRowsC() {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    NoxRowItem(
        title = "Resource sniffer",
        subtitle = "Deteksi video, audio, dan gambar",
        value = countValueOrNull(ext.state.sniffedResources.size),
        leadingIcon = Icons.Outlined.Layers,
        onClick = ext.actions.onOpenResourceSniffer,
        modifier = Modifier.testTag("tool_resource_sniffer"),
    )
    NoxRowItem(
        title = "Network log",
        subtitle = "Catatan permintaan jaringan & blokir iklan",
        value = countValueOrNull(ext.state.networkLogs.size),
        leadingIcon = Icons.Outlined.Terminal,
        onClick = ext.actions.onOpenNetworkLog,
        modifier = Modifier.testTag("tool_network_log"),
    )
}

/** Returns a count as text when it is positive, or null otherwise. */
private fun countValueOrNull(count: Int): String? = count.takeIf { it > 0 }?.toString()

/** Renders the scripts, ad-blocking and mark-as-ad rows of the tools screen. */
@Composable
private fun ToolsRowsD(settings: NoxSettings) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    NoxRowItem(
        title = "Scripts",
        subtitle = scriptsSubtitle(settings.scriptsEnabled, ext.state.userScripts.count { it.enabled }),
        leadingIcon = Icons.Outlined.Code,
        onClick = ext.actions.onOpenScripts,
        modifier = Modifier.testTag("tool_scripts"),
    )
    ToolsAdBlockingRow(settings, ext)
    NoxRowItem(
        title = "Mark as ad",
        subtitle = "Pilih elemen di halaman untuk disembunyikan",
        leadingIcon = Icons.Outlined.Block,
        onClick = ext.actions.onStartMarkAsAd,
        modifier = Modifier.testTag("tool_mark_as_ad"),
    )
}

/** Returns the subtitle of the scripts row. */
private fun scriptsSubtitle(scriptsEnabled: Boolean, activeCount: Int): String =
    "$activeCount aktif".takeIf { scriptsEnabled } ?: "Nonaktif"

/** Renders the ad-blocking row of the tools screen. */
@Composable
private fun ToolsAdBlockingRow(settings: NoxSettings, ext: com.onlasdan.nox.ui.state.ExtendedFeaturesBundle) {
    NoxRowItem(
        title = TOGGLE_LABEL_AD_BLOCKING,
        subtitle = adBlockingSubtitle(settings.adBlockingEnabled, ext.state.blockedSessionCount),
        value = adBlockingValue(settings.adBlockingEnabled),
        leadingIcon = Icons.Outlined.Shield,
        onClick = ext.actions.onOpenAdBlocking,
        modifier = Modifier.testTag("tool_ad_blocking"),
    )
}

/** Returns the subtitle of the ad-blocking row. */
private fun adBlockingSubtitle(adBlockingEnabled: Boolean, blockedCount: Int): String =
    "$blockedCount diblokir sesi ini".takeIf { adBlockingEnabled } ?: "Nonaktif"

/** Returns the value of the ad-blocking row. */
private fun adBlockingValue(adBlockingEnabled: Boolean): String = "ON".takeIf { adBlockingEnabled } ?: "OFF"

/** Renders the save and saved-pages rows of the tools screen. */
@Composable
private fun ToolsRowsE() {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    NoxRowItem(
        title = "Save",
        subtitle = "Simpan halaman untuk dibaca offline",
        leadingIcon = Icons.Outlined.Save,
        onClick = ext.actions.onSaveActivePageOffline,
        modifier = Modifier.testTag("tool_save_page"),
    )
    NoxRowItem(
        title = "Saved pages",
        value = countValueOrNull(ext.state.savedPages.size),
        leadingIcon = Icons.Outlined.Bookmarks,
        onClick = ext.actions.onOpenSavedPages,
        modifier = Modifier.testTag("tool_saved_pages"),
    )
}

/** Renders the user-agent and site-configuration rows of the tools screen. */
@Composable
private fun ToolsRowsF(
    settings: NoxSettings,
    onOpenUserAgent: () -> Unit,
    onOpenSiteConfig: () -> Unit,
) {
    NoxRowItem(
        title = "User-agent",
        value = settings.userAgentName,
        leadingIcon = Icons.Outlined.Language,
        onClick = onOpenUserAgent,
        modifier = Modifier.testTag("tool_user_agent"),
    )
    NoxRowItem(
        title = MENU_ITEM_SITE_CONFIGURATION,
        subtitle = "All sites & per-situs",
        leadingIcon = Icons.Outlined.Tune,
        onClick = onOpenSiteConfig,
        modifier = Modifier.testTag("tool_site_config"),
    )
}
