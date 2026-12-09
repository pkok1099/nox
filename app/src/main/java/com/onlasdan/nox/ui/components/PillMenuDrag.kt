@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity

/**
 * Drag geometry of an expanded pill sheet: animatable plus the half/avail offsets.
 */
internal data class MenuSheetDragState(
    val topOffsetAnim: Animatable<Float, AnimationVector1D>,
    val isMenuSheet: Boolean,
    val halfTopOffsetPx: Float,
    val availHeightPx: Float,
)

/**
 * Bottom padding and half height of an expanded pill sheet.
 */
internal data class PillSheetPads(
    val defaultBottomPadPx: Float,
    val halfHeightPx: Float,
)

// K-02/K-03/K-07: drag-derived geometry. These are plain functions — NOT Composition
// reads. They are only ever called from a Layout/Draw lambda, from a derivedStateOf
// calculation, or from the dismiss provider, so the drag offset is evaluated in the
// Layout/Draw phase and never recomposes the calling scope. Never call them to
// compute a Modifier argument in a composable body.

/**
 * Current top offset of the sheet in px.
 */
internal fun dragTopOffsetPx(dragState: MenuSheetDragState): Float =
    if (dragState.isMenuSheet) {
        dragState.topOffsetAnim.value.coerceIn(0f, dragState.availHeightPx)
    } else {
        dragState.halfTopOffsetPx
    }

/**
 * Expand fraction of the sheet: 0 at half, 1 at the top. Non-menu sheets have
 * no half anchor, they are always fully expanded when open, so they report 1:
 * the bottom padding shrinks to zero and the sheet sits flush with the bottom
 * edge instead of floating above it.
 */
internal fun dragExpandFraction(dragState: MenuSheetDragState): Float {
    if (!dragState.isMenuSheet) {
        return 1f
    }
    if (dragState.halfTopOffsetPx <= 0f) {
        return 0f
    }
    return ((dragState.halfTopOffsetPx - dragTopOffsetPx(dragState)) / dragState.halfTopOffsetPx).coerceIn(0f, 1f)
}

/**
 * Dismiss fraction of the sheet: 0 at half, 1 at the bottom.
 */
internal fun dragDismissFraction(dragState: MenuSheetDragState): Float {
    if (!dragState.isMenuSheet || dragState.availHeightPx <= dragState.halfTopOffsetPx) {
        return 0f
    }
    return (
        (dragTopOffsetPx(dragState) - dragState.halfTopOffsetPx) /
            (dragState.availHeightPx - dragState.halfTopOffsetPx)
    ).coerceIn(0f, 1f)
}

/** The menu sheet scroll input: drag state plus the drag-delta handler. */
internal data class MenuSheetScrollInput(
    /** The menu sheet drag state. */
    val dragState: MenuSheetDragState,
    /** The drag-delta handler. */
    val onDragDelta: (Float) -> Float,
)

/**
 * Pre-scroll handling of the menu sheet nested scroll connection.
 */
internal fun menuSheetOnPreScroll(
    input: MenuSheetScrollInput,
    available: Offset,
    source: NestedScrollSource,
): Offset {
    if (!input.dragState.isMenuSheet || source != NestedScrollSource.UserInput) {
        return Offset.Zero
    }
    val current = input.dragState.topOffsetAnim.value
    // Only intercept upward drag (expand) or dragging back up from below half;
    // let inner list scroll back to top first on downward drag before onPostScroll pulls the sheet.
    val shouldInterceptScroll =
        (available.y < 0f && current > HALF) ||
            (available.y > 0f && current > input.dragState.halfTopOffsetPx + HALF)
    return if (shouldInterceptScroll) {
        val consumedY = input.onDragDelta(available.y)
        Offset(0f, consumedY)
    } else {
        Offset.Zero
    }
}

/**
 * Post-scroll handling of the menu sheet nested scroll connection.
 */
internal fun menuSheetOnPostScroll(
    input: MenuSheetScrollInput,
    available: Offset,
    source: NestedScrollSource,
): Offset {
    if (!input.dragState.isMenuSheet || source != NestedScrollSource.UserInput) {
        return Offset.Zero
    }
    return if (available.y > 0f) {
        val consumedY = input.onDragDelta(available.y)
        Offset(0f, consumedY)
    } else {
        Offset.Zero
    }
}

/**
 * Pre-fling handling of the menu sheet nested scroll connection.
 */
internal fun menuSheetOnPreFling(
    dragState: MenuSheetDragState,
    onDragRelease: (Float) -> Unit,
    available: Velocity,
): Velocity {
    if (!dragState.isMenuSheet) {
        return Velocity.Zero
    }
    val current = dragState.topOffsetAnim.value
    val shouldInterceptFling =
        (available.y < 0f && current > HALF) || current > dragState.halfTopOffsetPx + HALF
    return if (shouldInterceptFling) {
        onDragRelease(available.y)
        Velocity(0f, available.y)
    } else {
        Velocity.Zero
    }
}

/**
 * Post-fling handling of the menu sheet nested scroll connection.
 */
internal fun menuSheetOnPostFling(
    dragState: MenuSheetDragState,
    onDragRelease: (Float) -> Unit,
    available: Velocity,
): Velocity {
    if (!dragState.isMenuSheet) {
        return Velocity.Zero
    }
    onDragRelease(available.y)
    return Velocity.Zero
}
