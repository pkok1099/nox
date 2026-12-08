package com.onlasdan.nox.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.theme.LocalNoxColors

private const val DISMISS_DRAG_THRESHOLD_PX = 48f
private const val DRAWER_WIDTH_FRACTION = 0.86f

/**
 * The class options.
 */
public enum class NoxDrawerSide {
    Left,
    Right,
}

/**
 * Unified side drawer container shared by both the left Bookmarks drawer and the
 * right Tabs/History drawer: identical open/close animation, scrim tap-outside-to-close,
 * horizontal swipe-to-close gesture, sizing, and 4dp inner corners.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun BoxScope.NoxSideDrawer(
    visible: Boolean,
    side: NoxDrawerSide,
    onDismiss: () -> Unit,
    drawerTestTag: String,
    content: @Composable () -> Unit,
) {
    val colors = LocalNoxColors.current
    val isLeft = side == NoxDrawerSide.Left

    val motionScheme = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(motionScheme.fastEffectsSpec()),
        exit = fadeOut(motionScheme.fastEffectsSpec()),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter =
            slideInHorizontally(motionScheme.fastSpatialSpec()) {
                if (isLeft) {
                    -it
                } else {
                    it
                }
            },
        exit =
            slideOutHorizontally(motionScheme.fastSpatialSpec()) {
                if (isLeft) {
                    -it
                } else {
                    it
                }
            },
        modifier =
            Modifier.align(
                if (isLeft) {
                    Alignment.CenterStart
                } else {
                    Alignment.CenterEnd
                },
            ),
    ) {
        Box(
            modifier =
                Modifier.pointerInput(side, onDismiss) {
                    var totalDrag = 0f
                    var dismissed = false
                    detectHorizontalDragGestures(
                        onDragStart = {
                            totalDrag = 0f
                            dismissed = false
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            totalDrag += dragAmount
                            val shouldDismiss =
                                if (isLeft) {
                                    totalDrag < -DISMISS_DRAG_THRESHOLD_PX
                                } else {
                                    totalDrag >
                                        DISMISS_DRAG_THRESHOLD_PX
                                }
                            if (!dismissed && shouldDismiss) {
                                dismissed = true
                                onDismiss()
                            }
                        },
                    )
                },
        ) {
            Surface(
                color = colors.background,
                contentColor = colors.ink,
                shape =
                    if (isLeft) {
                        RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)
                    } else {
                        RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp)
                    },
                shadowElevation = 16.dp,
                modifier =
                    Modifier
                        .widthIn(max = 344.dp)
                        .fillMaxWidth(DRAWER_WIDTH_FRACTION)
                        .fillMaxHeight()
                        .testTag(drawerTestTag)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { /* consume taps inside drawer so they don't hit scrim */ },
                        ),
            ) {
                content()
            }
        }
    }
}
