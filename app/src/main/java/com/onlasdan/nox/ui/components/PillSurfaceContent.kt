@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.onlasdan.nox.ui.theme.NoxPalette

/**
 * Content column state of the unified pill surface: content state and free-drag state.
 */
internal data class PillSurfaceColumnState(
    val pillContentState: PillContentState,
    val freeDraggableState: DraggableState,
)

/**
 * Free-drag state of the unified pill surface.
 */
@Composable
private fun rememberPillFreeDraggableState(controller: PillFreeDragController): DraggableState =
    rememberDraggableState { delta ->
        if (controller.isMenuSheet) {
            applyFreeDragDelta(controller, delta)
        }
    }

/**
 * Content column state of the unified pill surface.
 */
@Composable
internal fun rememberPillContentColumnState(
    controller: PillFreeDragController,
    dockBarConfig: PillDockBarConfig,
    showDockBar: Boolean,
): PillSurfaceColumnState {
    val freeDraggableState = rememberPillFreeDraggableState(controller)
    val onCollapsePill = dockBarConfig.actions.onCollapsePill
    val menuNestedScrollConnection =
        rememberMenuNestedScrollConnection(
            dragState = controller.dragState,
            onDragDelta = { delta -> applyFreeDragDelta(controller, delta) },
            onDragRelease = { velocity -> checkFreeDragRelease(controller, velocity, onCollapsePill) },
        )
    val pillContentState =
        PillContentState(
            isMenuSheet = controller.isMenuSheet,
            showDockBar = showDockBar,
            menuNestedScrollConnection = menuNestedScrollConnection,
            dockBar = dockBarConfig,
        )
    return PillSurfaceColumnState(pillContentState = pillContentState, freeDraggableState = freeDraggableState)
}

/**
 * Drag handle state and actions of the unified pill surface.
 */
internal data class PillDragHandleBundle(
    val state: DragHandleState,
    val actions: DragHandleActions,
)

/**
 * Drag handle state and actions of the unified pill surface.
 */
internal fun pillDragHandleBundle(
    controller: PillFreeDragController,
    onDismissStep: () -> Unit,
    onCollapseAll: () -> Unit,
): PillDragHandleBundle {
    val state =
        DragHandleState(
            isMenuSheet = controller.isMenuSheet,
            sheetKey = controller.sheetKey,
            nonMenuDragAnim = controller.nonMenuDragAnim,
            expandSpring = controller.expandSpring,
            dragScope = controller.dragScope,
        )
    val actions =
        DragHandleActions(
            onDragRelease = { velocity -> checkFreeDragRelease(controller, velocity, onCollapseAll) },
            onDraggingChanged = { controller.isActivelyDraggingState.value = it },
            onDismissStep = onDismissStep,
        )
    return PillDragHandleBundle(state = state, actions = actions)
}

/**
 * Everything the unified pill surface needs: layout inputs, visual state, and back state.
 */
internal data class ExpandedPillSurfaceState(
    val layoutInputs: PillSurfaceLayoutInputs,
    val visual: PillSurfaceVisualState,
    val backState: PillBackState,
)

/**
 * Content of the unified pill surface: column state, drag handle, and sheet content.
 */
internal data class PillSurfaceContentState(
    val columnState: PillSurfaceColumnState,
    val dragHandleBundle: PillDragHandleBundle,
    val content: @Composable ColumnScope.() -> Unit,
)

/**
 * Collapsed pill row of the unified surface: the navbar row shown when the
 * container is a pill, crossfading out as sheetProgress grows.
 */
internal data class CollapsedPillRow(
    val tabCount: Int,
    val bottomIsHistory: Boolean,
    val enabled: Boolean,
    val navActions: CollapsedNavActions,
    val tabsActions: TabsButtonActions,
)

/**
 * Backdrop of the unified pill surface: frosted glass when the backdrop style asks for it.
 */
@Composable
private fun BoxScope.MorphUnifiedSurfaceBackdrop(blurEnabled: Boolean) {
    val backdropStyle = LocalFrostedBackdropState.current?.backdropStyle ?: "Solid"
    if (backdropStyle == "Blur" || backdropStyle == BACKDROP_STYLE_TRANSPARENT_LABEL) {
        FrostedGlassBackdrop(
            tintColor = NoxPalette.GlassFrostedSheet,
            blurRadius = 30.dp,
            noiseAlpha = 0.015f,
            preferFullViewport = true,
            // K-01: solid fallback while morphing or dragging/settling.
            blurEnabled = blurEnabled,
            modifier =
                Modifier
                    .matchParentSize()
                    .zIndex(1f),
        )
    }
}

/**
 * Modifier of the content column of the unified pill surface: free drag for menu sheets.
 */
private fun Modifier.morphUnifiedColumnModifier(
    isMenuSheet: Boolean,
    freeDraggableState: DraggableState,
    onDragRelease: (Float) -> Unit,
): Modifier =
    if (isMenuSheet) {
        draggable(
            state = freeDraggableState,
            orientation = Orientation.Vertical,
            onDragStopped = { velocity -> onDragRelease(velocity) },
        )
    } else {
        this
    }

/**
 * Content column of the unified pill surface: sheet area plus bottom row.
 */
@Composable
private fun MorphUnifiedContentColumn(
    surfaceState: ExpandedPillSurfaceState,
    contentState: PillSurfaceContentState,
    collapsedRow: CollapsedPillRow,
) {
    val columnModifier =
        Modifier
            .zIndex(2f)
            .fillMaxSize()
            .morphUnifiedColumnModifier(
                isMenuSheet = contentState.columnState.pillContentState.isMenuSheet,
                freeDraggableState = contentState.columnState.freeDraggableState,
                onDragRelease = contentState.dragHandleBundle.actions.onDragRelease,
            )
    Column(modifier = columnModifier) {
        MorphUnifiedSheetArea(surfaceState.layoutInputs.sheetProgress, contentState)
        MorphUnifiedBottomRow(
            sheetProgress = surfaceState.layoutInputs.sheetProgress,
            pillContentState = contentState.columnState.pillContentState,
            pillHeightPx = surfaceState.layoutInputs.pillHeightPx,
            collapsedRow = collapsedRow,
        )
    }
}

/**
 * Content of the unified pill surface: backdrop, sheet area, and bottom row.
 */
@Composable
private fun MorphUnifiedSurfaceContent(
    surfaceState: ExpandedPillSurfaceState,
    contentState: PillSurfaceContentState,
    collapsedRow: CollapsedPillRow,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        MorphUnifiedSurfaceBackdrop(blurEnabled = surfaceState.visual.blurEnabled)
        MorphUnifiedContentColumn(surfaceState, contentState, collapsedRow)
    }
}

/**
 * Modifier of the unified pill surface: drag offset, graphics layer, size, and click consume.
 */
@Composable
private fun Modifier.morphUnifiedSurfaceModifier(
    surfaceState: ExpandedPillSurfaceState,
    interactionSource: MutableInteractionSource,
): Modifier {
    val visual = surfaceState.visual
    val inputs = surfaceState.layoutInputs
    val backState = surfaceState.backState
    return this
        .then(Modifier.pillSurfaceOffsetModifier(inputs.dragState, inputs.pads))
        .then(Modifier.pillSurfaceGraphicsLayerModifier(inputs.dragState, visual.surfaceFlags, backState))
        .then(Modifier.pillSurfaceLayoutModifier(inputs))
        .testTag("morphing_navbar_pill")
        .clickable(interactionSource = interactionSource, indication = null) { /* consume clicks */ }
}

/**
 * Unified pill surface: ONE container whose size is driven by sheetProgress.
 * The pill really expands into the sheet — there is no separate collapsed
 * branch and no shared element; the same Surface grows from pill to sheet.
 */
@Composable
internal fun MorphUnifiedSurface(
    surfaceState: ExpandedPillSurfaceState,
    contentState: PillSurfaceContentState,
    collapsedRow: CollapsedPillRow,
) {
    val visual = surfaceState.visual
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            modifier = Modifier.morphUnifiedSurfaceModifier(surfaceState, interactionSource),
            shape = RoundedCornerShape(visual.panelCornerRadius.value),
            color = pillSurfaceColor(),
            border = BorderStroke(1.dp, NoxPalette.GlassBorder),
            shadowElevation = pillSurfaceShadowElevation(visual.showShadow),
        ) {
            MorphUnifiedSurfaceContent(surfaceState, contentState, collapsedRow)
        }
    }
}
