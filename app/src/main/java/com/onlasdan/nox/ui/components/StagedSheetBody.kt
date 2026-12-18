package com.onlasdan.nox.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay

/** Delay before a sheet body mounts, letting the morph spring run unopposed. */
private const val STAGED_BODY_DELAY_MS = 60L

/** Fade-in duration of a staged sheet body once mounted. */
private const val STAGED_BODY_FADE_MS = 120

/**
 * Mounts [content] after the morph spring has run a few frames, then fades it in.
 * The [key] restarts the delay every time the sheet opens. Pass `fade = false`
 * where the parent already fades the surface: the mount is still staged, but two
 * clocks on one opacity would keep the rows dimmer than the surface.
 */
@Composable
internal fun StagedSheetBody(
    key: Any?,
    modifier: Modifier = Modifier,
    fade: Boolean = true,
    content: @Composable () -> Unit,
) {
    var mounted by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key) {
        mounted = false
        delay(STAGED_BODY_DELAY_MS)
        mounted = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (!fade || mounted) 1f else 0f,
        animationSpec = tween(durationMillis = STAGED_BODY_FADE_MS),
        label = "staged_body_alpha",
    )
    Box(modifier = modifier.graphicsLayer { this.alpha = alpha }) {
        if (mounted) {
            content()
        }
    }
}
