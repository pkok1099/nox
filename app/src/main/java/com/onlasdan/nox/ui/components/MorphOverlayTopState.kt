@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.BoundsTransform
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalFocusManager
import com.onlasdan.nox.data.model.UrlFieldContent
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.state.NoxSheet

/**
 * Top of the morph stack of the navbar pill overlay: current sheet, expansion, and depth.
 */
internal data class MorphOverlayTopState(
    val currentTop: MorphSheet?,
    val isExpanded: Boolean,
    val stackDepth: Int,
    val visible: Boolean,
)

/**
 * Top of the morph stack: the PageInfo picker sheet never becomes the current top.
 */
internal fun morphOverlayTopState(morphStack: List<MorphSheet>, visible: Boolean): MorphOverlayTopState {
    val rawTop = morphStack.lastOrNull()
    val currentTop =
        if ((rawTop as? MorphSheet.Picker)?.sheet is NoxSheet.PageInfoSheet) {
            null
        } else {
            rawTop
        }
    val stackDepth = morphStack.size
    val isExpanded = visible && currentTop != null
    return MorphOverlayTopState(
        currentTop = currentTop,
        isExpanded = isExpanded,
        stackDepth = stackDepth,
        visible = visible,
    )
}

/**
 * Focus effect of the navbar pill overlay: clear focus when the top sheet changes.
 */
@Composable
internal fun MorphOverlayFocusEffect(currentTop: MorphSheet?) {
    val focusManager = LocalFocusManager.current
    val lastFocusedStackKey = remember { arrayOf<Any?>(null) }
    SideEffect {
        val key = currentTop?.stackKey
        if (key != null && key != lastFocusedStackKey[0]) {
            focusManager.clearFocus()
        }
        lastFocusedStackKey[0] = key
    }
}

/**
 * Bounds transform of the navbar pill overlay from the theme motion scheme.
 */
@Composable
internal fun morphBoundsTransform(motionScheme: MotionScheme): BoundsTransform =
    remember(motionScheme) {
        BoundsTransform { _, _ -> motionScheme.fastSpatialSpec() }
    }

/**
 * Predictive back handler of the navbar pill overlay: pops the top sheet on back.
 * Returns a provider of the current back progress.
 */
@Composable
internal fun morphPredictiveBackHandler(isExpanded: Boolean, onPopMorph: () -> Unit): () -> Float {
    var predictiveBackProgress by remember { mutableFloatStateOf(0f) }
    PredictiveBackHandler(enabled = isExpanded) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                predictiveBackProgress = backEvent.progress
            }
            predictiveBackProgress = 0f
            onPopMorph()
        } catch (e: kotlinx.coroutines.CancellationException) {
            predictiveBackProgress = 0f
            throw e
        }
    }
    return { predictiveBackProgress }
}

/**
 * Sheet displayed by the navbar pill overlay: the current top, or the last sheet while collapsing.
 */
internal fun morphDisplayedSheet(topState: MorphOverlayTopState, lastSheet: MorphLastSheet): MorphSheet =
    topState.currentTop ?: lastSheet.sheet

/**
 * Depth of the sheet displayed by the navbar pill overlay.
 */
internal fun morphDisplayedDepth(topState: MorphOverlayTopState, lastSheet: MorphLastSheet): Int =
    if (topState.currentTop != null) {
        topState.stackDepth
    } else {
        lastSheet.depth
    }

/**
 * Whether the displayed sheet shows a back button to Settings from the menu.
 */
internal fun morphShowSettingsBack(displayedSheet: MorphSheet, morphStack: List<MorphSheet>): Boolean =
    displayedSheet == MorphSheet.Settings &&
        morphStack.dropLast(1).lastOrNull() == MorphSheet.Menu

/**
 * Next URL field content when cycling between domain and full URL.
 */
internal fun nextUrlFieldContent(current: UrlFieldContent): UrlFieldContent =
    if (current == UrlFieldContent.DOMAIN) {
        UrlFieldContent.FULL_URL
    } else {
        UrlFieldContent.DOMAIN
    }
