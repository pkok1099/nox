package com.onlasdan.nox.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.util.packFloats
import androidx.compose.ui.util.unpackFloat1
import androidx.compose.ui.util.unpackFloat2
import com.onlasdan.nox.ui.state.BrowserTab
import kotlin.math.abs

internal const val DRAG_ACTIVATION_THRESHOLD_PX = 12f

private const val CENTER_HALF = 0.5f

private const val DROP_AS_GROUP_RANGE_START = 0.22f

private const val DROP_AS_GROUP_RANGE_END = 0.78f

/** Drag-and-drop state for the slim tab list, with its shift math and gesture callbacks. */
internal class DrawerDragState(private val rowSpacingPx: Float) {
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
