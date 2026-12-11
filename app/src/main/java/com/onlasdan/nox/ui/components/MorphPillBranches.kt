@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.updateTransition
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import com.onlasdan.nox.ui.state.MorphSheet

/**
 * Back, forward, and home actions of the collapsed pill row.
 */
private fun collapsedNavActions(all: MorphPillBranchInput): CollapsedNavActions =
    CollapsedNavActions(
        onBack = all.callbacks.onBack,
        onForward = all.callbacks.onForward,
        onHome = all.callbacks.onHome,
        onMenuClick = { all.callbacks.onSelectMorphRoot(MorphSheet.Menu) },
    )

/**
 * Tabs actions of the collapsed pill row: the dock button opens the sheet
 * assigned to the dock by the address-bar-button setting (Tabs, or History
 * when the sidebar holds Tabs) as a morph sheet, never the sidebar.
 */
private fun collapsedTabsActions(all: MorphPillBranchInput): TabsButtonActions {
    val bottomIsHistory = all.state.bottomIsHistory
    return TabsButtonActions(
        onTabsClick = {
            all.callbacks.onSelectMorphRoot(
                if (bottomIsHistory) MorphSheet.History else MorphSheet.Tabs,
            )
        },
        onTabsLongClick =
            if (bottomIsHistory) {
                ({})
            } else {
                all.callbacks.onNewTabLongPress
            },
    )
}

/**
 * Collapsed pill row of the unified container: the navbar row shown when the
 * container is a pill.
 */
private fun collapsedPillRow(all: MorphPillBranchInput): CollapsedPillRow =
    CollapsedPillRow(
        tabCount = all.state.tabCount,
        bottomIsHistory = all.state.bottomIsHistory,
        navActions = collapsedNavActions(all),
        tabsActions = collapsedTabsActions(all),
    )

/**
 * Target height of the unified morph sheet. A stacked sub-sheet adds the
 * reveal on top of the base height, so the card inset cancels the panel
 * growth and the content keeps a constant measured height.
 */
private fun morphUnifiedTargetHeight(all: MorphPillBranchInput, displayedSheet: MorphSheet): Dp {
    val base =
        computeMorphSheetHeight(
            sheet = displayedSheet,
            availHeight = all.geometry.safePanelAvailHeight,
            activeMenuCount = all.state.settings.activeMenuItems.size,
        )
    if (morphStackedParentSheet(all.content) == null) {
        return base
    }
    return (base + STACK_REVEAL_HEIGHT).coerceAtMost(all.geometry.safePanelAvailHeight)
}

/**
 * Container sheet of the unified morph pill.
 */
private fun morphUnifiedSheet(
    all: MorphPillBranchInput,
    displayedSheet: MorphSheet,
    submenuTransition: Transition<Pair<MorphSheet, Int>>,
    sheetProgress: Animatable<Float, AnimationVector1D>,
): PillContainerSheet {
    return PillContainerSheet(
        sheetKey = displayedSheet.stackKey,
        availHeight = all.geometry.availHeight,
        panelWidth = all.geometry.expandedWidth,
        collapsedWidth = all.geometry.collapsedWidth,
        fullScreenWidth = all.geometry.fullScreenWidth,
        targetHeight = morphUnifiedTargetHeight(all, displayedSheet),
        showDockBar = displayedSheet.isRootDockTab,
        morphSettled = !sheetProgress.isRunning && !submenuTransition.isRunning,
    )
}

/**
 * Container callbacks of the unified morph pill.
 */
private fun morphUnifiedCallbacks(
    all: MorphPillBranchInput,
    submenuTransition: Transition<Pair<MorphSheet, Int>>,
): PillContainerCallbacks =
    PillContainerCallbacks(
        menuLowerToHalfTrigger = all.callbacks.menuLowerToHalfTrigger,
        menuDismissTrigger = all.callbacks.menuDismissTrigger,
        onMenuAnchorChanged = all.callbacks.onMenuAnchorChanged,
        onDismissProgressProviderChanged = all.state.scrimState.onDismissProgressProviderChanged,
        predictiveBackProgressProvider = all.callbacks.predictiveBackProgressProvider,
        onSelectMorphRoot = all.callbacks.onSelectMorphRoot,
        onDismissStep = all.callbacks.onPopMorph,
        onCollapseAll = all.callbacks.onCollapseAll,
        content = { MorphSubmenuContent(all, submenuTransition) },
    )

/**
 * Unified morph pill: ONE container driven by sheetProgress. The pill really
 * expands into the sheet — there is no separate collapsed branch and no
 * shared element. The sheet content, the dock bar, and the collapsed navbar
 * row all live in the same growing container.
 */
@Composable
internal fun MorphUnifiedBranch(
    all: MorphPillBranchInput,
    sheetProgress: Animatable<Float, AnimationVector1D>,
) {
    val displayedSheet = all.content.displayedSheet
    val displayedDepth = all.content.displayedDepth
    val submenuTransition =
        updateTransition(
            targetState = displayedSheet to displayedDepth,
            label = "morph_submenu_content",
        )
    ExpandedPillContainer(
        sheetProgress = sheetProgress,
        sheet = morphUnifiedSheet(all, displayedSheet, submenuTransition, sheetProgress),
        callbacks = morphUnifiedCallbacks(all, submenuTransition),
        collapsedRow = collapsedPillRow(all),
    )
}
