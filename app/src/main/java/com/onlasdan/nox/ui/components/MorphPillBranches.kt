@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Menu
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.state.MorphSheet

/**
 * Back, forward, and home actions of the collapsed morph pill.
 */
private fun collapsedNavActions(all: MorphPillBranchInput): CollapsedNavActions =
    CollapsedNavActions(
        onBack = all.callbacks.onBack,
        onForward = all.callbacks.onForward,
        onHome = all.callbacks.onHome,
        onMenuClick = { all.callbacks.onSelectMorphRoot(MorphSheet.Menu) },
    )

/**
 * Tabs actions of the collapsed morph pill: sidebar, or history when the bottom button is history.
 */
@Composable
private fun collapsedTabsActions(all: MorphPillBranchInput): TabsButtonActions {
    val extActions = LocalExtendedFeatures.current.actions
    val bottomIsHistory = all.state.bottomIsHistory
    return TabsButtonActions(
        onTabsClick = {
            if (bottomIsHistory) {
                extActions.onOpenRightSidebarHistory()
            } else {
                extActions.onOpenRightSidebar(true)
            }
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
 * State of the collapsed morph pill.
 */
private fun morphCollapsedPillState(all: MorphPillBranchInput): CollapsedMorphPillState =
    CollapsedMorphPillState(
        collapsedWidth = all.geometry.collapsedWidth,
        morphRunning = all.morphRunning,
        tabCount = all.state.tabCount,
        bottomIsHistory = all.state.bottomIsHistory,
        enabled = !all.state.topState.isExpanded,
    )

/**
 * Collapsed morph pill: the navbar pill shown when no sheet is open.
 *
 * K-01: while the morph transition runs, both branches are composed at once —
 * keep both blurs off and show the solid backing; blur returns once the
 * transition settles. `isRunning` is a boolean State: Composition only
 * invalidates when it flips, never per animation frame.
 */
@Composable
internal fun MorphCollapsedBranch(all: MorphPillBranchInput) {
    val navActions = collapsedNavActions(all)
    val tabsActions = collapsedTabsActions(all)
    CollapsedMorphPill(
        scopes = all.scopes,
        state = morphCollapsedPillState(all),
        actions = CollapsedMorphPillActions(navActions = navActions, tabsActions = tabsActions),
    )
}

/**
 * Submenu content of an expanded morph pill sheet.
 */
@Composable
private fun MorphSubmenuContent(all: MorphPillBranchInput, submenuTransition: Transition<Pair<MorphSheet, Int>>) {
    submenuTransition.AnimatedContent(
        contentKey = { "${it.first.stackKey}_${it.second}" },
        transitionSpec = morphSubmenuTransitionSpec(all.state.motionScheme),
        modifier = Modifier.fillMaxSize(),
    ) { (targetSheet, _) ->
        MorphSheetContent(
            targetSheet = targetSheet,
            state = all.content.sheetContentState,
            actions = all.content.sheetContentActions,
        )
    }
}

/**
 * Expanded morph pill: the sheet container of the displayed sheet.
 *
 * K-01: same morph gate as the collapsed pill (see above).
 */
@Composable
internal fun MorphExpandedBranch(all: MorphPillBranchInput) {
    val displayedSheet = all.content.displayedSheet
    val displayedDepth = all.content.displayedDepth
    val targetHeight =
        computeMorphSheetHeight(
            sheet = displayedSheet,
            availHeight = all.geometry.safePanelAvailHeight,
            activeMenuCount = all.state.settings.activeMenuItems.size,
        )
    val showDockBar = displayedSheet.isRootDockTab
    val submenuTransition =
        updateTransition(
            targetState = displayedSheet to displayedDepth,
            label = "morph_submenu_content",
        )

    fun containerSheet(): PillContainerSheet =
        PillContainerSheet(
            isCollapsing = all.state.topState.currentTop == null,
            sheetKey = displayedSheet.stackKey,
            availHeight = all.geometry.availHeight,
            panelWidth = all.geometry.expandedWidth,
            collapsedWidth = all.geometry.collapsedWidth,
            fullScreenWidth = all.geometry.fullScreenWidth,
            targetHeight = targetHeight,
            showDockBar = showDockBar,
            activeRootTab = displayedSheet.takeIf { it.isRootDockTab },
            tabCount = all.state.tabCount,
            bottomDockIsHistory = all.state.bottomIsHistory,
            morphSettled = !all.morphRunning && !submenuTransition.isRunning,
        )

    fun containerCallbacks(): PillContainerCallbacks =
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

    ExpandedPillContainer(scopes = all.scopes, sheet = containerSheet(), callbacks = containerCallbacks())
}
