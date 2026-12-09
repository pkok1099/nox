@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Inner sheet content of the unified surface: drag handle plus sheet content.
 */
@Composable
private fun ColumnScope.MorphUnifiedSheetInner(contentState: PillSurfaceContentState) {
    ExpandedPillDragHandle(
        state = contentState.dragHandleBundle.state,
        actions = contentState.dragHandleBundle.actions,
    )
    ExpandedPillSheetContent(
        state = contentState.columnState.pillContentState,
        content = contentState.content,
    )
}

/**
 * Sheet content area of the unified surface: drag handle plus sheet content,
 * revealed by sheetProgress from the top while the dock row stays pinned.
 */
@Composable
internal fun ColumnScope.MorphUnifiedSheetArea(
    sheetProgress: Animatable<Float, AnimationVector1D>,
    contentState: PillSurfaceContentState,
) {
    Box(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .morphSheetContentReveal(sheetProgress),
        ) {
            MorphUnifiedSheetInner(contentState)
        }
    }
}

/**
 * Fading row of the unified bottom row: full-size, alpha driven by
 * sheetProgress in the Draw phase. Fades in when open, out when collapsed.
 */
@Composable
private fun MorphUnifiedFadingRow(
    sheetProgress: Animatable<Float, AnimationVector1D>,
    fadeIn: Boolean,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val progress = sheetProgress.value.coerceIn(0f, 1f)
                    alpha = if (fadeIn) progress else 1f - progress
                },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * Collapsed navbar row of the unified bottom row.
 */
@Composable
private fun MorphUnifiedCollapsedRow(collapsedRow: CollapsedPillRow) {
    CollapsedNavbarPillRow(
        tabCount = collapsedRow.tabCount,
        navActions = collapsedRow.navActions,
        tabsActions = collapsedRow.tabsActions,
        bottomIsHistory = collapsedRow.bottomIsHistory,
        enabled = collapsedRow.enabled,
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * Expanded dock bar of the unified bottom row.
 */
@Composable
private fun MorphUnifiedDockBarRow(pillContentState: PillContentState) {
    ExpandedPillDockBar(
        state = pillContentState.dockBar.state,
        actions = pillContentState.dockBar.actions,
    )
}

/**
 * Bottom row of the unified surface: the collapsed pill row crossfading out
 * as the expanded dock bar crossfades in. The row shrinks to zero for
 * sub-sheets (no dock bar) so the sheet content takes the freed space.
 */
@Composable
internal fun MorphUnifiedBottomRow(
    sheetProgress: Animatable<Float, AnimationVector1D>,
    pillContentState: PillContentState,
    pillHeightPx: Int,
    collapsedRow: CollapsedPillRow,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .morphBottomRowHeight(sheetProgress, pillContentState.showDockBar, pillHeightPx),
    ) {
        MorphUnifiedFadingRow(sheetProgress, fadeIn = false) {
            MorphUnifiedCollapsedRow(collapsedRow)
        }
        if (pillContentState.showDockBar) {
            MorphUnifiedFadingRow(sheetProgress, fadeIn = true) {
                MorphUnifiedDockBarRow(pillContentState)
            }
        }
    }
}
