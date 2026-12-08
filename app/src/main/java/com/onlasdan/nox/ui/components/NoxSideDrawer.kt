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
    /**
     * The left of the noxdrawerside.
     */
    Left,

    /**
     * The right of the noxdrawerside.
     */
    Right,
}

/** The side drawer state shared by the scrim, panel, and surface. */
private data class SideDrawerData(
    /** Whether the drawer is visible. */
    val visible: Boolean,
    /** The drawer side. */
    val side: NoxDrawerSide,
    /** The dismiss callback. */
    val onDismiss: () -> Unit,
    /** The drawer test tag. */
    val drawerTestTag: String,
    /** The drawer content. */
    val content: @Composable () -> Unit,
)

/**
 * Unified side drawer container shared by both the left Bookmarks drawer and the
 * right Tabs/History drawer: identical open/close animation, scrim tap-outside-to-close,
 * horizontal swipe-to-close gesture, sizing, and 4dp inner corners.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun BoxScope.NoxSideDrawer(
    visible: Boolean = false,
    side: NoxDrawerSide,
    onDismiss: () -> Unit,
    drawerTestTag: String = "",
    content: @Composable () -> Unit,
) {
    val data =
        SideDrawerData(
            visible = visible,
            side = side,
            onDismiss = onDismiss,
            drawerTestTag = drawerTestTag,
            content = content,
        )
    NoxSideDrawerScrim(data)
    NoxSideDrawerPanel(data)
}

/** Displays the side drawer scrim. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NoxSideDrawerScrim(data: SideDrawerData) {
    val motionScheme = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = data.visible,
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
                        onClick = data.onDismiss,
                    ),
        )
    }
}

/** Displays the side drawer sliding panel. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BoxScope.NoxSideDrawerPanel(data: SideDrawerData) {
    val isLeft = data.side == NoxDrawerSide.Left
    val motionScheme = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = data.visible,
        enter = slideInHorizontally(motionScheme.fastSpatialSpec()) { drawerSlideOffset(isLeft, it) },
        exit = slideOutHorizontally(motionScheme.fastSpatialSpec()) { drawerSlideOffset(isLeft, it) },
        modifier = Modifier.align(drawerAlignment(isLeft)),
    ) {
        Box(modifier = Modifier.drawerDismissDrag(data.side, isLeft, data.onDismiss)) {
            NoxSideDrawerSurface(data, isLeft)
        }
    }
}

/** Returns the horizontal slide offset for the drawer side. */
private fun drawerSlideOffset(isLeft: Boolean, width: Int): Int =
    if (isLeft) {
        -width
    } else {
        width
    }

/** Returns the alignment for the drawer side. */
private fun drawerAlignment(isLeft: Boolean): Alignment =
    if (isLeft) {
        Alignment.CenterStart
    } else {
        Alignment.CenterEnd
    }

/** Adds the swipe-to-dismiss drag gesture for the drawer. */
private fun Modifier.drawerDismissDrag(
    side: NoxDrawerSide,
    isLeft: Boolean,
    onDismiss: () -> Unit,
): Modifier =
    this.pointerInput(side, onDismiss) {
        var totalDrag = 0f
        var dismissed = false
        detectHorizontalDragGestures(
            onDragStart = {
                totalDrag = 0f
                dismissed = false
            },
            onHorizontalDrag = { _, dragAmount ->
                totalDrag += dragAmount
                if (!dismissed && shouldDismissDrawer(isLeft, totalDrag)) {
                    dismissed = true
                    onDismiss()
                }
            },
        )
    }

/** Returns whether the accumulated drag should dismiss the drawer. */
private fun shouldDismissDrawer(isLeft: Boolean, totalDrag: Float): Boolean =
    if (isLeft) {
        totalDrag < -DISMISS_DRAG_THRESHOLD_PX
    } else {
        totalDrag > DISMISS_DRAG_THRESHOLD_PX
    }

/** Displays the drawer surface holding the drawer content. */
@Composable
private fun NoxSideDrawerSurface(data: SideDrawerData, isLeft: Boolean) {
    val colors = LocalNoxColors.current
    Surface(
        color = colors.background,
        contentColor = colors.ink,
        shape = drawerShape(isLeft),
        shadowElevation = 16.dp,
        modifier =
            Modifier
                .widthIn(max = 344.dp)
                .fillMaxWidth(DRAWER_WIDTH_FRACTION)
                .fillMaxHeight()
                .testTag(data.drawerTestTag)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { /* consume taps inside drawer so they don't hit scrim */ },
                ),
    ) {
        data.content()
    }
}

/** Returns the drawer surface shape for the drawer side. */
private fun drawerShape(isLeft: Boolean): RoundedCornerShape =
    if (isLeft) {
        RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)
    } else {
        RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp)
    }
