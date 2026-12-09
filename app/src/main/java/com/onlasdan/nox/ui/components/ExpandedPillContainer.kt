@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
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
    val activeRootTab: MorphSheet?,
    val tabCount: Int,
    val bottomDockIsHistory: Boolean,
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
 * Dock bar configuration of the unified pill container.
 */
private fun pillDockBarConfig(sheet: PillContainerSheet, callbacks: PillContainerCallbacks): PillDockBarConfig {
    val dockBarState = PillDockBarState(sheet.activeRootTab, sheet.tabCount, sheet.bottomDockIsHistory)
    val dockBarActions = PillDockBarActions(callbacks.onSelectMorphRoot, callbacks.onCollapseAll)
    return PillDockBarConfig(dockBarState, dockBarActions)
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
    val dockBarConfig = pillDockBarConfig(sheet, callbacks)
    val columnState = rememberPillContentColumnState(controller, dockBarConfig, sheet.showDockBar)
    val dragHandleBundle = pillDragHandleBundle(controller, callbacks.onDismissStep, callbacks.onCollapseAll)
    val surfaceState = ExpandedPillSurfaceState(visual.layoutInputs, visual, backState)
    val contentState = PillSurfaceContentState(columnState, dragHandleBundle, callbacks.content)
    MorphUnifiedSurface(surfaceState, contentState, collapsedRow)
}

/**
 * Tabs chip of the unified pill dock bar: selects the sheet assigned to the
 * dock by the address-bar-button setting (Tabs, or History when the sidebar
 * holds Tabs), like the Menu and Settings chips.
 */
@Composable
private fun RowScope.ExpandedPillDockTabsChip(
    state: PillDockBarState,
    actions: PillDockBarActions,
    enabled: Boolean,
) {
    val dockSheet = if (state.bottomDockIsHistory) MorphSheet.History else MorphSheet.Tabs
    PillDockTabChip(
        config =
            PillDockTabChipConfig(
                pillDockTabsLabel(state.tabCount, state.bottomDockIsHistory),
                pillDockTabsIcon(state.bottomDockIsHistory),
            ),
        selected = state.activeRootTab == dockSheet,
        enabled = enabled,
        onClick = { selectDockRootTab(state.activeRootTab, dockSheet, actions.onSelectMorphRoot) },
        modifier = Modifier.weight(1f).testTag("pill_dock_tabs"),
    )
}

/**
 * Menu chip of the unified pill dock bar.
 */
@Composable
private fun RowScope.ExpandedPillDockMenuChip(
    state: PillDockBarState,
    actions: PillDockBarActions,
    enabled: Boolean,
) {
    PillDockTabChip(
        config = PillDockTabChipConfig(stringResource(R.string.menu_title), Icons.Default.Menu),
        selected = state.activeRootTab == MorphSheet.Menu,
        enabled = enabled,
        onClick = { selectDockRootTab(state.activeRootTab, MorphSheet.Menu, actions.onSelectMorphRoot) },
        modifier = Modifier.weight(1f).testTag("pill_dock_menu"),
    )
}

/**
 * Settings chip of the unified pill dock bar.
 */
@Composable
private fun RowScope.ExpandedPillDockSettingsChip(
    state: PillDockBarState,
    actions: PillDockBarActions,
    enabled: Boolean,
) {
    PillDockTabChip(
        config =
            PillDockTabChipConfig(stringResource(R.string.action_settings), Icons.Outlined.Settings),
        selected = state.activeRootTab == MorphSheet.Settings,
        enabled = enabled,
        onClick = { selectDockRootTab(state.activeRootTab, MorphSheet.Settings, actions.onSelectMorphRoot) },
        modifier = Modifier.weight(DOCK_SETTINGS_WEIGHT).testTag("pill_dock_settings"),
    )
}

@Composable
internal fun ExpandedPillDockBar(
    state: PillDockBarState,
    actions: PillDockBarActions,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier.fillMaxWidth().height(64.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ExpandedPillDockTabsChip(state = state, actions = actions, enabled = enabled)
        ExpandedPillDockMenuChip(state = state, actions = actions, enabled = enabled)
        ExpandedPillDockSettingsChip(state = state, actions = actions, enabled = enabled)
        PillDockCollapseButton(onCollapsePill = actions.onCollapsePill, enabled = enabled)
    }
}

@Composable
private fun PillDockTabChip(
    config: PillDockTabChipConfig,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chipContentColor = pillDockTabChipColor(selected = selected)
    Box(
        modifier =
            modifier
                .minimumInteractiveComponentSize()
                .height(48.dp)
                .clip(RoundedCornerShape(4.dp))
                .clickable(enabled = enabled && !selected, onClick = onClick)
                .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        PillDockTabChipContent(config = config, chipContentColor = chipContentColor, selected = selected)
    }
}
