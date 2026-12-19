@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import android.os.SystemClock
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.theme.NoxPalette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Duplicated string literals extracted as constants. */
internal const val TOGGLE_LABEL_AD_BLOCKING = "Ad blocking"

internal const val TOGGLE_LABEL_DESKTOP_SITE = "Desktop site"

internal const val TOGGLE_LABEL_GAME_MODE = "Game mode"

internal const val TOGGLE_LABEL_INCOGNITO_MODE = "Incognito mode"

internal const val TOGGLE_LABEL_NIGHT_MODE = "Night mode"

internal const val TOGGLE_LABEL_READ_ALOUD = "Read aloud"

internal const val TOGGLE_LABEL_SHOW_IMAGES = "Show images"

internal const val MENU_ITEM_SITE_CONFIGURATION = "Site configuration"

internal const val FRAME_DELAY_MS = 16L

internal const val MENU_GRID_COLUMNS = 5

private const val LONG_PRESS_BLOCK_MS = 5000L

private const val LONG_PRESS_FEEDBACK_MS = 180L

internal const val FADE_ALPHA_EPSILON = 0.01f

internal const val DIMMED_ALPHA = 0.38f

internal const val DRAG_SCALE = 1.10f

internal const val DRAGGING_Z_INDEX = 10f

/**
 * Displays the menu screen.
 */
@Composable
public fun MenuScreen(
    settings: NoxSettings,
    isDesktopActive: Boolean,
    isIncognitoNext: Boolean,
    onMenuItemClick: (String) -> Unit = { _ -> },
    onReorderMenuItems: (List<String>) -> Unit = {},
    onCustomizeMenu: (() -> Unit)? = null,
    onClose: () -> Unit = {},
) {
    MenuScreenImpl(
        MenuScreenArgs(
            settings = settings,
            isDesktopActive = isDesktopActive,
            isIncognitoNext = isIncognitoNext,
            onMenuItemClick = onMenuItemClick,
            onReorderMenuItems = onReorderMenuItems,
            onCustomizeMenu = onCustomizeMenu,
            onClose = onClose,
        ),
    )
}

/** Builds the outer modifier of the menu screen. */
internal fun Modifier.menuOuterModifier(): Modifier =
    fillMaxSize()
        .background(NoxPalette.GlassMenu)
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp, vertical = 16.dp)

/** Renders the close button of the menu screen. */
@Composable
internal fun MenuCloseButton(onClose: () -> Unit) {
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
    modifier: Modifier = Modifier,
    onMenuItemClick: (String) -> Unit = { _ -> },
    onReorderMenuItems: (List<String>) -> Unit = {},
    onCustomizeMenu: (() -> Unit)? = null,
    stageKey: Any? = Unit,
) {
    MenuPanelContentImpl(
        MenuPanelContentArgs(
            settings = settings,
            isDesktopActive = isDesktopActive,
            isIncognitoNext = isIncognitoNext,
            onMenuItemClick = onMenuItemClick,
            onReorderMenuItems = onReorderMenuItems,
            onCustomizeMenu = onCustomizeMenu,
            modifier = modifier,
            stageKey = stageKey,
        ),
    )
}

/** Platform dependencies of the menu panel state. */
internal data class MenuPanelDependencies(
    val gridState: LazyGridState,
    val coroutineScope: CoroutineScope,
    val haptics: HapticFeedback,
    val focusManager: FocusManager,
    val touchSlopPx: Float,
)

/** Latest values of the menu panel callbacks and items. */
internal data class MenuPanelLatest(
    val activeMenuItems: State<List<String>>,
    val onReorderMenuItems: State<(List<String>) -> Unit>,
    val onMenuItemClick: State<(String) -> Unit>,
)

/** Grid status flags of the menu panel. */
internal data class MenuGridStatus(
    val settings: NoxSettings,
    val isDesktopActive: Boolean,
    val isIncognitoNext: Boolean,
    val isGameModeActive: Boolean,
    val isReadAloudActive: Boolean,
)

/** Motion specs shared by the menu grid tiles. */
internal data class MenuTileMotion(
    val fastEffects: AnimationSpec<Float>,
    val fastTileSpatial: AnimationSpec<Float>,
    val bottomFadeAlphaState: State<Float>,
)

/** Animation states of a menu grid tile. */
internal data class MenuTileAnimation(
    val tileAlphaState: State<Float>,
    val dragScaleState: State<Float>,
)

/** Visual state of a menu grid tile. */
internal data class MenuTileState(
    val isToggleItem: Boolean,
    val isStatusActive: Boolean,
    val isSearchMatch: Boolean,
    val isDragging: Boolean,
    val animation: MenuTileAnimation,
)

/** Position of a dragged menu item, used to find its swap target. */
internal data class MenuSwapPosition(
    val pointerPos: Offset,
    val itemKey: String,
    val offsetInItem: Offset,
    val itemSize: IntSize,
)

/** Input of one menu drag movement. */
internal data class MenuDragInput(
    val change: PointerInputChange,
    val dragAmount: Offset,
    val viewportHeight: Float,
    val density: Density,
)

/** Mutable state of the menu panel: order, drag, search and tooltip state. */
internal class MenuPanelState(
    val dependencies: MenuPanelDependencies,
    val latest: MenuPanelLatest,
    initialItems: List<String>,
    val menuLabels: Map<String, String>,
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
            allIconsOrdered.count { label ->
                val display = menuLabels[label] ?: label
                label.contains(trimmed, ignoreCase = true) || display.contains(trimmed, ignoreCase = true)
            }
        }
    }
    val displayedItems: List<String> by derivedStateOf {
        val trimmed = searchQuery.trim()
        if (trimmed.isEmpty()) {
            orderedItems
        } else {
            val matches =
                allIconsOrdered.filter { label ->
                    val display = menuLabels[label] ?: label
                    label.contains(trimmed, ignoreCase = true) || display.contains(trimmed, ignoreCase = true)
                }
            val nonMatches =
                allIconsOrdered.filterNot { label ->
                    val display = menuLabels[label] ?: label
                    label.contains(trimmed, ignoreCase = true) || display.contains(trimmed, ignoreCase = true)
                }
            matches + nonMatches
        }
    }

    /** Swaps the dragged item with the item under the pointer, if any. */
    fun trySwapAtPosition(position: MenuSwapPosition) {
        val pointerPos = position.pointerPos
        val itemKey = position.itemKey
        val offsetInItem = position.offsetInItem
        val itemSize = position.itemSize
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
        val bothInRange = fromIdx in currentList.indices && toIdx in currentList.indices
        if (bothInRange && fromIdx != toIdx) {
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
    fun onDrag(input: MenuDragInput) {
        val change = input.change
        val dragAmount = input.dragAmount
        val viewportHeight = input.viewportHeight
        val density = input.density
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
        trySwapAtPosition(MenuSwapPosition(fingerPosition, activeKey, fingerOffsetInItem, draggedItemSize))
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

/**
 * Displays the tools screen.
 */
@Composable
public fun ToolsScreen(
    settings: NoxSettings,
    onBack: () -> Unit,
    onFindInPage: () -> Unit,
    onViewSource: () -> Unit = {},
    onReaderMode: () -> Unit = {},
    onToggleShowImages: () -> Unit = {},
    onOpenUserAgent: () -> Unit = {},
    onOpenSiteConfig: () -> Unit = {},
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    ToolsScreenImpl(
        ToolsScreenArgs(
            settings = settings,
            onBack = onBack,
            onFindInPage = onFindInPage,
            onViewSource = onViewSource,
            onReaderMode = onReaderMode,
            onToggleShowImages = onToggleShowImages,
            onOpenUserAgent = onOpenUserAgent,
            onOpenSiteConfig = onOpenSiteConfig,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        ),
    )
}
