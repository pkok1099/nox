@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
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
import androidx.compose.material3.MaterialTheme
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
 * Content column state of an expanded pill sheet: content state and free-drag state.
 */
internal data class PillSurfaceColumnState(
    val pillContentState: PillContentState,
    val freeDraggableState: DraggableState,
)

/**
 * Content column state of an expanded pill sheet.
 */
@Composable
internal fun rememberPillContentColumnState(
    controller: PillFreeDragController,
    dockBarConfig: PillDockBarConfig,
    showDockBar: Boolean,
): PillSurfaceColumnState {
    val freeDraggableState =
        rememberDraggableState { delta ->
            if (controller.isMenuSheet) {
                applyFreeDragDelta(controller, delta)
            }
        }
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
            motionScheme = MaterialTheme.motionScheme,
            dockBar = dockBarConfig,
        )
    return PillSurfaceColumnState(pillContentState = pillContentState, freeDraggableState = freeDraggableState)
}

/**
 * Drag handle state and actions of an expanded pill sheet.
 */
internal data class PillDragHandleBundle(
    val state: DragHandleState,
    val actions: DragHandleActions,
)

/**
 * Drag handle state and actions of an expanded pill sheet.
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
 * Everything an expanded pill surface needs: layout inputs, visual state, and back state.
 */
internal data class ExpandedPillSurfaceState(
    val layoutInputs: PillSurfaceLayoutInputs,
    val visual: PillSurfaceVisualState,
    val backState: PillBackState,
)

/**
 * Content of an expanded pill surface: column state, drag handle, and sheet content.
 */
internal data class PillSurfaceContentState(
    val columnState: PillSurfaceColumnState,
    val dragHandleBundle: PillDragHandleBundle,
    val content: @Composable ColumnScope.() -> Unit,
)

/**
 * Backdrop of an expanded pill surface: frosted glass when the backdrop style asks for it.
 */
@Composable
private fun BoxScope.ExpandedPillSurfaceBackdrop(blurEnabled: Boolean) {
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
 * Modifier of the content column of an expanded pill surface: free drag for menu sheets.
 */
private fun Modifier.pillSurfaceColumnModifier(
    isMenuSheet: Boolean,
    freeDraggableState: DraggableState,
    onDragRelease: (Float) -> Unit,
): Modifier =
    if (isMenuSheet) {
        Modifier.draggable(
            state = freeDraggableState,
            orientation = Orientation.Vertical,
            onDragStopped = { velocity -> onDragRelease(velocity) },
        )
    } else {
        Modifier
    }

/**
 * Modifier of the content column of an expanded pill surface: glass stack and free drag.
 */
private fun Modifier.pillSurfaceContentColumnModifier(contentState: PillSurfaceContentState): Modifier =
    Modifier
        .zIndex(2f)
        .fillMaxSize()
        .then(
            Modifier.pillSurfaceColumnModifier(
                isMenuSheet = contentState.columnState.pillContentState.isMenuSheet,
                freeDraggableState = contentState.columnState.freeDraggableState,
                onDragRelease = contentState.dragHandleBundle.actions.onDragRelease,
            ),
        )

/**
 * Content of an expanded pill surface: backdrop, drag handle, and sheet content.
 */
@Composable
private fun ExpandedPillSurfaceContent(
    scopes: MorphTransitionScopes,
    surfaceState: ExpandedPillSurfaceState,
    contentState: PillSurfaceContentState,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        ExpandedPillSurfaceBackdrop(blurEnabled = surfaceState.visual.blurEnabled)
        Column(
            modifier = Modifier.pillSurfaceContentColumnModifier(contentState),
        ) {
            ExpandedPillDragHandle(
                state = contentState.dragHandleBundle.state,
                actions = contentState.dragHandleBundle.actions,
            )
            ExpandedPillContentColumn(
                scope = scopes.animatedVisibilityScope,
                state = contentState.columnState.pillContentState,
                content = contentState.content,
            )
        }
    }
}

/**
 * Expanded pill container: the sheet panel with its drag, size, and surface state.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun SharedTransitionScope.ExpandedPillSurface(
    scopes: MorphTransitionScopes,
    surfaceState: ExpandedPillSurfaceState,
    contentState: PillSurfaceContentState,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        ExpandedPillSurfacePanel(ExpandedPillSurfacePanelArgs(scopes, surfaceState, contentState, interactionSource))
    }
}

/** Arguments of [ExpandedPillSurfacePanel]. */
private data class ExpandedPillSurfacePanelArgs(
    val scopes: MorphTransitionScopes,
    val surfaceState: ExpandedPillSurfaceState,
    val contentState: PillSurfaceContentState,
    val interactionSource: MutableInteractionSource,
)

/**
 * Sheet panel of an expanded pill surface: shared element, drag, size, and surface state.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SharedTransitionScope.ExpandedPillSurfacePanel(args: ExpandedPillSurfacePanelArgs) {
    val visual = args.surfaceState.visual
    Surface(
        modifier = Modifier.expandedPillSurfacePanelModifier(this, args),
        shape = RoundedCornerShape(visual.panelCornerRadius.value),
        color = pillSurfaceColor(),
        border = BorderStroke(1.dp, NoxPalette.GlassBorder),
        shadowElevation = pillSurfaceShadowElevation(visual.showShadow),
    ) {
        ExpandedPillSurfaceContent(
            args.scopes,
            args.surfaceState,
            args.contentState,
        )
    }
}

/** Modifier of the expanded pill surface panel: shared element, drag, size, click consume. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun Modifier.expandedPillSurfacePanelModifier(
    scope: SharedTransitionScope,
    args: ExpandedPillSurfacePanelArgs,
): Modifier {
    val inputs = args.surfaceState.layoutInputs
    val visual = args.surfaceState.visual
    val backState = args.surfaceState.backState
    return with(scope) {
        sharedElement(
            sharedContentState = rememberSharedContentState(key = PillSharedElementKey.Container),
            animatedVisibilityScope = args.scopes.animatedVisibilityScope,
            boundsTransform = args.scopes.boundsTransform,
        )
            .then(Modifier.pillSurfaceOffsetModifier(inputs.dragState, inputs.pads))
            .then(Modifier.pillSurfaceGraphicsLayerModifier(inputs.dragState, visual.surfaceFlags, backState))
            .then(Modifier.pillSurfaceLayoutModifier(inputs))
            .testTag("morphing_navbar_pill")
            .clickable(interactionSource = args.interactionSource, indication = null) { /* consume clicks on panel */ }
    }
}
