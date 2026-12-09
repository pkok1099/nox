@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import com.onlasdan.nox.ui.state.MenuSheetAnchor
import com.onlasdan.nox.ui.state.MorphSheet

/**
 * Sheet of the unified pill container: sizes, dock tab, and settle state.
 */
internal data class PillContainerSheet(
    val sheetKey: String,
    val availHeight: Dp,
    val panelWidth: Dp,
    val collapsedWidth: Dp,
    val fullScreenWidth: Dp,
    val targetHeight: Dp,
    val showDockBar: Boolean,
    val morphSettled: Boolean,
)

/**
 * Callbacks of the unified pill container: menu triggers, dismiss, and sheet content.
 */
internal data class PillContainerCallbacks(
    val menuLowerToHalfTrigger: Int,
    val menuDismissTrigger: Int,
    val onMenuAnchorChanged: (MenuSheetAnchor) -> Unit,
    val onDismissProgressProviderChanged: (() -> Float) -> Unit,
    val predictiveBackProgressProvider: () -> Float,
    val onSelectMorphRoot: (MorphSheet) -> Unit,
    val onDismissStep: () -> Unit,
    val onCollapseAll: () -> Unit,
    val content: @Composable ColumnScope.() -> Unit,
)

/**
 * Menu drag effects of the unified pill container: anchor, lower, and dismiss.
 */
@Composable
private fun PillMenuDragEffects(
    controller: PillFreeDragController,
    callbacks: PillContainerCallbacks,
) {
    PillMenuAnchorEffect(controller.isMenuSheet, controller.dragState.topOffsetAnim, callbacks.onMenuAnchorChanged)
    PillMenuLowerEffect(controller.dragState, callbacks.menuLowerToHalfTrigger, controller.expandSpring)
    PillMenuDismissEffect(controller.isMenuSheet, callbacks.menuDismissTrigger, callbacks.onCollapseAll)
}

/**
 * Unified pill container: ONE Surface driven by sheetProgress. The pill
 * really expands into the sheet; the collapsed navbar row and the sheet
 * content live in the same container and crossfade by progress.
 */
@Composable
internal fun ExpandedPillContainer(
    sheetProgress: Animatable<Float, AnimationVector1D>,
    sheet: PillContainerSheet,
    callbacks: PillContainerCallbacks,
    collapsedRow: CollapsedPillRow,
) {
    val isMenuSheet = sheet.showDockBar
    val geometry = pillDragGeometry(sheet.availHeight, sheet.targetHeight)
    val controller = rememberPillFreeDragController(geometry, isMenuSheet, sheet.sheetKey)
    val isImeOpen = pillImeEffects(controller, sheet.sheetKey)
    PillMenuDragEffects(controller, callbacks)
    val widths = pillPanelWidths(sheet.panelWidth, sheet.collapsedWidth, sheet.fullScreenWidth)
    val animatedSize = rememberPillAnimatedSize(widths, sheet.targetHeight, sheetProgress)
    PillDismissProviderEffect(controller.dragState, callbacks.onDismissProgressProviderChanged)
    val visualFlags = pillSurfaceVisualFlags(animatedSize.isCollapsing, sheet.morphSettled, isImeOpen)
    val visual = rememberPillSurfaceVisualState(controller, animatedSize, visualFlags)
    val backState = pillBackState(controller, callbacks.predictiveBackProgressProvider)
    val columnState = rememberPillContentColumnState(controller, callbacks.onCollapseAll, sheet.showDockBar)
    val dragHandleBundle = pillDragHandleBundle(controller, callbacks.onDismissStep, callbacks.onCollapseAll)
    val surfaceState = ExpandedPillSurfaceState(visual.layoutInputs, visual, backState)
    val contentState = PillSurfaceContentState(columnState, dragHandleBundle, callbacks.content)
    MorphUnifiedSurface(surfaceState, contentState, collapsedRow)
}
