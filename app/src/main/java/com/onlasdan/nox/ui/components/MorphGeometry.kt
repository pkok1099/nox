@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.Menu
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.state.MorphSheet

/**
 * Layout geometry of the morphing navbar pill overlay.
 */
internal data class MorphGeometry(
    val availHeight: Dp,
    val safePanelAvailHeight: Dp,
    val collapsedWidth: Dp,
    val expandedWidth: Dp,
    val fullScreenWidth: Dp,
)

/**
 * Status bar height in px, 0 when unknown.
 */
@Composable
private fun morphTopInsetPx(): Int =
    with(LocalContext.current.resources) {
        val resId = getIdentifier("status_bar_height", "dimen", "android")
        if (resId > 0) {
            getDimensionPixelSize(resId)
        } else {
            0
        }
    }

/**
 * Layout geometry of the morphing navbar pill overlay.
 */
@Composable
internal fun rememberMorphGeometry(): MorphGeometry {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val containerSize = LocalWindowInfo.current.containerSize
    val bottomInsets = WindowInsets.navigationBars.union(WindowInsets.ime)
    val topInsetPx = morphTopInsetPx()
    val bottomInsetPx = bottomInsets.getBottom(density)
    val leftInsetPx = bottomInsets.getLeft(density, layoutDirection)
    val rightInsetPx = bottomInsets.getRight(density, layoutDirection)
    val availWidth = with(density) { (containerSize.width - leftInsetPx - rightInsetPx).coerceAtLeast(0).toDp() }
    val availHeight = with(density) { (containerSize.height - topInsetPx - bottomInsetPx).coerceAtLeast(0).toDp() }
    val safePanelAvailHeight = (availHeight - 16.dp).coerceAtLeast(180.dp)
    val collapsedWidth = (availWidth - 88.dp).coerceIn(260.dp, 400.dp)
    val expandedWidth = (availWidth - 20.dp).coerceAtMost(600.dp).coerceAtLeast(collapsedWidth)
    val fullScreenWidth = availWidth.coerceAtMost(680.dp).coerceAtLeast(expandedWidth)
    return MorphGeometry(
        availHeight = availHeight,
        safePanelAvailHeight = safePanelAvailHeight,
        collapsedWidth = collapsedWidth,
        expandedWidth = expandedWidth,
        fullScreenWidth = fullScreenWidth,
    )
}

/**
 * Last non-null sheet of the morph stack, for the collapsing animation.
 */
internal data class MorphLastSheet(
    val sheet: MorphSheet,
    val depth: Int,
)

/**
 * Last non-null sheet of the morph stack, for the collapsing animation.
 */
@Composable
internal fun rememberMorphLastSheet(currentTop: MorphSheet?, stackDepth: Int): MorphLastSheet {
    var lastNonNullSheet by remember { mutableStateOf<MorphSheet>(MorphSheet.Menu) }
    var lastNonNullDepth by remember { mutableIntStateOf(1) }
    SideEffect {
        if (currentTop != null) {
            lastNonNullSheet = currentTop
            lastNonNullDepth = stackDepth
        }
    }
    return MorphLastSheet(sheet = lastNonNullSheet, depth = lastNonNullDepth)
}
