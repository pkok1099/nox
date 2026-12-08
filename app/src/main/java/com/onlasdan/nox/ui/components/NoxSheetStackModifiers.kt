package com.onlasdan.nox.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.onlasdan.nox.ui.state.NoxSheet

/**
 * Modifier of the sheet stack scrim: dims the background and dismisses on tap.
 */
@Composable
internal fun Modifier.sheetStackScrimModifier(
    guardKey: Pair<NoxSheet, Int>,
    sheetAcceptsInput: Boolean,
    onDismissTop: () -> Unit,
): Modifier =
    Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.45f))
        .imePadding()
        .then(Modifier.sheetInputBlockModifier(sheetGuardKey = guardKey, sheetAcceptsInput = sheetAcceptsInput))
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) {
            if (sheetAcceptsInput) {
                onDismissTop()
            }
        }

/**
 * Modifier that drags the sheet vertically and dismisses it past the threshold.
 */
internal fun Modifier.sheetDragModifier(
    guardKey: Pair<NoxSheet, Int>,
    dragOffsetY: MutableFloatState,
    onDismissTop: () -> Unit,
): Modifier =
    Modifier.pointerInput(guardKey) {
        detectVerticalDragGestures(
            onDragEnd = {
                if (dragOffsetY.floatValue > SHEET_DRAG_DISMISS_THRESHOLD_PX) {
                    onDismissTop()
                }
                dragOffsetY.floatValue = 0f
            },
            onDragCancel = { dragOffsetY.floatValue = 0f },
            onVerticalDrag = { _, dragAmount ->
                dragOffsetY.floatValue = (dragOffsetY.floatValue + dragAmount).coerceAtLeast(0f)
            },
        )
    }


/**
 * Modifier of the sheet stack sheet box, painting its base color behind the content.
 */
internal fun Modifier.sheetStackSheetBoxModifier(sheetBaseColor: Color): Modifier =
    Modifier
        .fillMaxWidth()
        .drawBehind {
            if (sheetBaseColor != Color.Transparent) {
                drawRect(sheetBaseColor)
            }
        }

/**
 * Modifier of the sheet stack content column.
 */
internal fun Modifier.sheetStackContentColumnModifier(): Modifier =
    Modifier
        .zIndex(2f)
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp, vertical = 12.dp)
