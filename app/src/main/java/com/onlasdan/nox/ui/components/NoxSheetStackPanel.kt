package com.onlasdan.nox.ui.components

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.state.sheetSubtitleRes
import com.onlasdan.nox.ui.state.sheetTitleRes
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Frosted backdrop of the sheet stack.
 */
@Composable
internal fun BoxScope.SheetStackBackdrop(
    isDraggingSheet: Boolean,
    transitionRunning: Boolean,
    colors: NoxColors = LocalNoxColors.current,
) {
    FrostedGlassBackdrop(
        tintColor = sheetBackdropTintColor(colors = colors),
        fallbackTintColor = colors.surface.copy(alpha = 0.94f),
        blurRadius = 28.dp,
        noiseAlpha = sheetBackdropNoiseAlpha(colors = colors),
        preferFullViewport = true,
        blurEnabled = !transitionRunning && !isDraggingSheet,
        modifier = Modifier.matchParentSize().zIndex(1f),
    )
}

/**
 * Drag handle of the sheet stack.
 */
@Composable
internal fun SheetStackDragHandle(
    guardKey: Pair<NoxSheet, Int>,
    dragOffsetY: MutableFloatState,
    onDismissTop: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(
                    Modifier.sheetDragModifier(
                        guardKey = guardKey,
                        dragOffsetY = dragOffsetY,
                        onDismissTop = onDismissTop,
                    ),
                ).padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        SheetDragHandleBar()
    }
}

/**
 * Handle bar of the sheet stack drag handle.
 */
@Composable
private fun SheetDragHandleBar(colors: NoxColors = LocalNoxColors.current) {
    Box(
        modifier =
            Modifier
                .width(44.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.hairline),
    )
}

/**
 * Title and optional subtitle of the sheet stack header.
 */
@Composable
private fun RowScope.SheetStackTitle(
    title: String,
    subtitle: String?,
    colors: NoxColors = LocalNoxColors.current,
) {
    Column(modifier = Modifier.weight(1f)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted,
            )
        }
    }
}

/**
 * Header of the sheet stack content: title with a close button.
 */
@Composable
internal fun SheetStackHeader(activeSheet: NoxSheet, onDismissTop: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val subtitleRes = sheetSubtitleRes(sheet = activeSheet)
        SheetStackTitle(
            title = stringResource(sheetTitleRes(sheet = activeSheet)),
            subtitle = subtitleRes?.let { resource -> stringResource(resource) },
        )
        HeaderCloseButton(onClose = onDismissTop, testTag = "sheet_close_button_stack")
    }
}

/**
 * Forward slide transition between sheet stack contents.
 */
private fun sheetStackForwardTransition(motionScheme: MotionScheme): ContentTransform =
    (
        slideInHorizontally(motionScheme.fastSpatialSpec()) { it / SLIDE_IN_DIVISOR } +
            fadeIn(motionScheme.fastEffectsSpec())
    ) togetherWith
        (
            slideOutHorizontally(motionScheme.fastSpatialSpec()) { -it / SLIDE_OUT_DIVISOR } +
                fadeOut(motionScheme.fastEffectsSpec())
        )

/**
 * Backward slide transition between sheet stack contents.
 */
private fun sheetStackBackwardTransition(motionScheme: MotionScheme): ContentTransform =
    (
        slideInHorizontally(motionScheme.fastSpatialSpec()) { -it / SLIDE_IN_DIVISOR } +
            fadeIn(motionScheme.fastEffectsSpec())
    ) togetherWith
        (
            slideOutHorizontally(motionScheme.fastSpatialSpec()) { it / SLIDE_IN_DIVISOR } +
                fadeOut(motionScheme.fastEffectsSpec())
        )

/**
 * Slide transition between sheet stack contents, following the stack depth direction.
 */
internal fun sheetStackTransitionSpec(
    motionScheme: MotionScheme,
): AnimatedContentTransitionScope<Pair<NoxSheet, Int>>.() -> ContentTransform =
    {
        if (targetState.second >= initialState.second) {
            sheetStackForwardTransition(motionScheme)
        } else {
            sheetStackBackwardTransition(motionScheme)
        }
    }
