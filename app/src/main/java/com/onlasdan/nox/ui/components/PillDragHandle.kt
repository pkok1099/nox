@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.snapTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * State of the expanded pill drag handle.
 */
internal data class DragHandleState(
    val isMenuSheet: Boolean,
    val sheetKey: String,
    val nonMenuDragAnim: Animatable<Float, AnimationVector1D>,
    val expandSpring: AnimationSpec<Float>,
    val dragScope: CoroutineScope,
)

/**
 * Actions of the expanded pill drag handle.
 */
internal data class DragHandleActions(
    val onDragRelease: (Float) -> Unit,
    val onDraggingChanged: (Boolean) -> Unit,
    val onDismissStep: () -> Unit,
)

/**
 * Alpha of the drag handle bar.
 */
private fun pillDragHandleBarAlpha(isMenuSheet: Boolean): Float =
    if (isMenuSheet) {
        MENU_SCRIM_ALPHA
    } else {
        NON_MENU_SCRIM_ALPHA
    }

/**
 * Pointer input of the drag handle for non-menu sheets.
 */
private fun Modifier.dragHandlePointerInput(state: DragHandleState, actions: DragHandleActions): Modifier =
    pointerInput(state.sheetKey) {
        detectVerticalDragGestures(
            onDragEnd = {
                actions.onDraggingChanged(false)
                if (state.nonMenuDragAnim.value > NON_MENU_DISMISS_THRESHOLD_PX) {
                    actions.onDismissStep()
                } else {
                    state.dragScope.launch { state.nonMenuDragAnim.animateTo(0f, state.expandSpring) }
                }
            },
            onDragCancel = {
                actions.onDraggingChanged(false)
                state.dragScope.launch { state.nonMenuDragAnim.animateTo(0f, state.expandSpring) }
            },
            onVerticalDrag = { _, dragAmount ->
                actions.onDraggingChanged(true)
                val next = (state.nonMenuDragAnim.value + dragAmount).coerceAtLeast(0f)
                state.dragScope.launch { state.nonMenuDragAnim.snapTo(next) }
            },
        )
    }

/**
 * Bar of the expanded pill drag handle.
 */
@Composable
private fun ExpandedPillDragHandleBar(isMenuSheet: Boolean) {
    Box(
        modifier =
            Modifier
                .width(44.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = pillDragHandleBarAlpha(isMenuSheet))),
    )
}

/**
 * Top drag handle of the expanded pill.
 */
@Composable
internal fun ExpandedPillDragHandle(state: DragHandleState, actions: DragHandleActions) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("sheet_drag_handle")
                .then(
                    if (!state.isMenuSheet) {
                        Modifier.dragHandlePointerInput(state, actions)
                    } else {
                        Modifier
                    },
                ).padding(top = 8.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        ExpandedPillDragHandleBar(isMenuSheet = state.isMenuSheet)
    }
}
