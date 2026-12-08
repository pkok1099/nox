@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import com.onlasdan.nox.ui.state.MenuSheetAnchor

/**
 * Nested scroll connection that drags the menu sheet with the inner list.
 */
@Composable
internal fun rememberMenuNestedScrollConnection(
    dragState: MenuSheetDragState,
    onDragDelta: (Float) -> Float,
    onDragRelease: (Float) -> Unit,
): NestedScrollConnection =
    remember(dragState.isMenuSheet, dragState.halfTopOffsetPx, dragState.availHeightPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
                menuSheetOnPreScroll(MenuSheetScrollInput(dragState, onDragDelta), available, source)

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset = menuSheetOnPostScroll(MenuSheetScrollInput(dragState, onDragDelta), available, source)

            override suspend fun onPreFling(available: Velocity): Velocity =
                menuSheetOnPreFling(dragState, onDragRelease, available)

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
                menuSheetOnPostFling(dragState, onDragRelease, available)
        }
    }

/**
 * Effect that lowers a menu sheet to half when its trigger fires.
 */
@Composable
internal fun PillMenuLowerEffect(
    dragState: MenuSheetDragState,
    trigger: Int,
    expandSpring: AnimationSpec<Float>,
) {
    var lastLowerTrigger by remember { mutableIntStateOf(trigger) }
    LaunchedEffect(trigger) {
        if (dragState.isMenuSheet && trigger > lastLowerTrigger) {
            lastLowerTrigger = trigger
            dragState.topOffsetAnim.animateTo(dragState.halfTopOffsetPx, expandSpring)
        } else {
            lastLowerTrigger = trigger
        }
    }
}

/**
 * Effect that dismisses a menu sheet when its trigger fires.
 */
@Composable
internal fun PillMenuDismissEffect(
    isMenuSheet: Boolean,
    trigger: Int,
    onCollapseAll: () -> Unit,
) {
    var lastDismissTrigger by remember { mutableIntStateOf(trigger) }
    LaunchedEffect(trigger) {
        if (isMenuSheet && trigger > lastDismissTrigger) {
            lastDismissTrigger = trigger
            onCollapseAll()
        } else {
            lastDismissTrigger = trigger
        }
    }
}

/**
 * Effect that reports the menu sheet anchor (expanded or half) to the parent.
 */
@Composable
internal fun PillMenuAnchorEffect(
    isMenuSheet: Boolean,
    topOffsetAnim: Animatable<Float, AnimationVector1D>,
    onMenuAnchorChanged: (MenuSheetAnchor) -> Unit,
) {
    val isAtExpandedTop by remember(isMenuSheet) {
        derivedStateOf { isMenuSheet && topOffsetAnim.value <= 2f }
    }
    LaunchedEffect(isMenuSheet, isAtExpandedTop) {
        onMenuAnchorChanged(
            if (isMenuSheet && isAtExpandedTop) {
                MenuSheetAnchor.Expanded
            } else {
                MenuSheetAnchor.Half
            },
        )
    }
}
