@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.launch

/**
 * Whether a free-drag release should expand the menu sheet fully.
 */
private fun shouldExpandFreeDragFull(
    controller: PillFreeDragController,
    current: Float,
    velocityY: Float,
): Boolean =
    (velocityY < FLING_EXPAND_VELOCITY && current < controller.dragState.halfTopOffsetPx) ||
        current < (controller.dragState.halfTopOffsetPx * EXPAND_FRACTION)

/**
 * Snaps a free-dragged menu sheet back to half height.
 */
private fun snapFreeDragToHalf(controller: PillFreeDragController) {
    controller.dragScope.launch {
        controller.dragState.topOffsetAnim.animateTo(controller.dragState.halfTopOffsetPx, controller.expandSpring)
    }
}

/**
 * Expands a free-dragged menu sheet fully to the top.
 */
private fun expandFreeDragFull(controller: PillFreeDragController) {
    controller.dragScope.launch {
        controller.dragState.topOffsetAnim.animateTo(0f, controller.expandSpring)
    }
}

/**
 * Settles a free-dragged menu sheet on release: dismiss, snap to half, or expand fully.
 */
internal fun checkFreeDragRelease(
    controller: PillFreeDragController,
    velocityY: Float = 0f,
    onCollapseAll: () -> Unit,
) {
    controller.isActivelyDraggingState.value = false
    if (!controller.isMenuSheet || controller.slideDismissedFiredState.value) {
        return
    }
    val current = controller.dragState.topOffsetAnim.value
    if (shouldDismissFreeDrag(controller, current, velocityY)) {
        controller.slideDismissedFiredState.value = true
        onCollapseAll()
    } else if (shouldSnapFreeDragToHalf(controller, current, velocityY)) {
        snapFreeDragToHalf(controller)
    } else if (shouldExpandFreeDragFull(controller, current, velocityY) && current > HALF) {
        expandFreeDragFull(controller)
    }
    // Otherwise: no snap-back on slow drag — keep the sheet where the user placed it.
}

/**
 * Whether the IME should expand a menu sheet to the top of the available space.
 */
private fun shouldExpandForIme(controller: PillFreeDragController, isImeOpen: Boolean): Boolean =
    controller.isMenuSheet && isImeOpen && !controller.slideDismissedFiredState.value

/**
 * Whether the IME closing should snap a menu sheet back to half height.
 */
private fun shouldSnapToHalfForIme(controller: PillFreeDragController, isImeOpen: Boolean): Boolean =
    controller.isMenuSheet &&
        !isImeOpen &&
        !controller.slideDismissedFiredState.value &&
        controller.dragState.topOffsetAnim.value > 2f &&
        !controller.dragState.topOffsetAnim.isRunning

/**
 * IME effects of an expanded pill sheet: expand for the keyboard, snap back when it closes.
 * Returns whether the IME is open.
 */
@Composable
internal fun PillImeEffects(controller: PillFreeDragController, sheetKey: String): Boolean {
    val isImeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    // When IME opens inside Menu/Settings (e.g. searching), expand sheet to top of available
    // above-keyboard space so the keyboard never covers the search bar or results.
    LaunchedEffect(controller.isMenuSheet, isImeOpen) {
        if (shouldExpandForIme(controller, isImeOpen)) {
            controller.dragState.topOffsetAnim.animateTo(0f, controller.expandSpring)
        }
    }
    LaunchedEffect(sheetKey, controller.dragState.halfTopOffsetPx, controller.isMenuSheet, isImeOpen) {
        if (shouldSnapToHalfForIme(controller, isImeOpen)) {
            controller.dragState.topOffsetAnim.animateTo(controller.dragState.halfTopOffsetPx, controller.expandSpring)
        }
    }
    return isImeOpen
}
