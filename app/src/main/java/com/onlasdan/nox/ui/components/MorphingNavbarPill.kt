@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.onlasdan.nox.ui.screens.BrowserScreenActions
import com.onlasdan.nox.ui.screens.BrowserScreenState
import com.onlasdan.nox.ui.state.LocalExtendedFeatures

/** Duplicated string literals extracted as constants. */
internal const val BACKDROP_STYLE_TRANSPARENT_LABEL = "Transparan"

internal const val SCRIM_ALPHA = 0.62f

internal const val SCRIM_ALPHA_EPSILON = 0.001f

internal const val SCRIM_INPUT_DELAY_MS = 140L

internal const val SLIDE_OFFSET_FRACTION = 0.28f

internal const val MIN_UI_FONT_SCALE_PERCENT = 85

internal const val MAX_UI_FONT_SCALE_PERCENT = 130

internal const val MIN_TEXT_SIZE_PERCENT = 90

internal const val MAX_TEXT_SIZE_PERCENT = 125

internal const val TABS_SHEET_HEIGHT_FRACTION = 0.72f

internal const val MENU_SHEET_HEIGHT_FRACTION = 0.68f

internal const val SETTINGS_SHEET_HEIGHT_FRACTION = 0.84f

internal const val TOOLS_SHEET_HEIGHT_FRACTION = 0.80f

internal const val SMALL_SHEET_HEIGHT_FRACTION = 0.66f

internal const val PICKER_SHEET_HEIGHT_FRACTION = 0.64f

internal const val CLEAR_ON_EXIT_SHEET_HEIGHT_FRACTION = 0.72f

internal const val MENU_COLUMNS = 4

internal const val MENU_BASE_HEIGHT_DP = 192

internal const val MENU_ROW_HEIGHT_DP = 82

internal const val MENU_EXTRA_PADDING_DP = 12

internal const val MIN_AVAIL_HEIGHT_PX = 180f

internal const val MIN_HALF_HEIGHT_PX = 60f

internal const val DISMISS_FRACTION = 0.22f

internal const val MIN_DISMISS_THRESHOLD_PX = 48f

internal const val DRAG_NUDGE_PX = 12f

internal const val FLING_DISMISS_VELOCITY = 900f

internal const val FLING_EXPAND_VELOCITY = -600f

internal const val EXPAND_FRACTION = 0.35f

internal const val FLING_COLLAPSE_VELOCITY = 600f

internal const val HALF = 0.5f

internal const val MIN_PANEL_CORNER_RADIUS_DP = 8

internal const val MAX_PANEL_CORNER_RADIUS_DP = 32

internal const val MENU_DISMISS_SCALE_FACTOR = 0.2f

internal const val MENU_MIN_SCALE = 0.8f

internal const val OPAQUE_ALPHA_THRESHOLD = 0.999f

internal const val BACK_SCALE_FACTOR = 0.08f

internal const val BACK_TRANSLATION_FACTOR = 44f

internal const val NON_MENU_DISMISS_THRESHOLD_PX = 110f

internal const val MENU_SCRIM_ALPHA = 0.48f

internal const val NON_MENU_SCRIM_ALPHA = 0.32f

internal const val DOCK_SETTINGS_WEIGHT = 1.25f

/** Whether the morphing navbar pill overlay is visible for the screen state. */
internal fun morphOverlayVisible(state: BrowserScreenState, isPillExpanded: Boolean): Boolean =
    !state.isFullScreen &&
        !state.isEditingAddress &&
        state.viewSourceHtml == null &&
        state.readerContent == null &&
        (!state.toolbarsHidden || isPillExpanded)

/**
 * Displays the morphing navbar pill overlay.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalSharedTransitionApi::class)
@Composable
public fun MorphingNavbarPillOverlay(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    isPillExpanded: Boolean,
    modifier: Modifier = Modifier,
) {
    val visible = morphOverlayVisible(state, isPillExpanded)
    val topState = morphOverlayTopState(state.morphStack, visible)
    MorphOverlayFocusEffect(topState.currentTop)
    val motionScheme = MaterialTheme.motionScheme
    val pillBoundsTransform = morphBoundsTransform(motionScheme)
    val predictiveBackProgressProvider = MorphPredictiveBackHandler(topState.isExpanded, actions.onPopMorph)
    val extActions = LocalExtendedFeatures.current.actions
    // K-07: the sheet's dismiss fraction is exposed by ExpandedPillContainer as a
    // lambda provider (see onDismissProgressProviderChanged), never as a Float state.
    // The scrim reads it inside graphicsLayer (Draw phase), so dragging the sheet
    // redraws the scrim without recomposing this overlay or restarting any effect.
    val scrimState = rememberMorphScrimState(isExpanded = topState.isExpanded)
    val lastSheet = rememberMorphLastSheet(currentTop = topState.currentTop, stackDepth = topState.stackDepth)
    val displayedSheet = morphDisplayedSheet(topState, lastSheet)
    val displayedDepth = morphDisplayedDepth(topState, lastSheet)
    val showSettingsBack = morphShowSettingsBack(displayedSheet, state.morphStack)

    fun layoutState(): MorphPillLayoutState =
        MorphPillLayoutState(
            modifier = modifier,
            topState = topState,
            scrimState = scrimState,
            pillBoundsTransform = pillBoundsTransform,
            motionScheme = motionScheme,
            settings = state.settings,
            tabCount = state.tabs.size,
            bottomIsHistory = state.settings.addressBarButton == "Tab",
        )

    fun layoutContent(): MorphPillLayoutContent =
        MorphPillLayoutContent(
            sheetContentState = buildSheetContentState(state, displayedDepth, showSettingsBack),
            sheetContentActions = buildSheetContentActions(actions, extActions),
            displayedSheet = displayedSheet,
            displayedDepth = displayedDepth,
            showSettingsBack = showSettingsBack,
        )

    fun layoutCallbacks(): MorphPillLayoutCallbacks =
        MorphPillLayoutCallbacks(
            menuLowerToHalfTrigger = state.menuLowerToHalfTrigger,
            menuDismissTrigger = state.menuDismissTrigger,
            onMenuAnchorChanged = actions.onMenuAnchorChanged,
            onSelectMorphRoot = actions.onSelectMorphRoot,
            onPopMorph = actions.onPopMorph,
            onCollapseAll = actions.onCollapseAll,
            onBack = actions.onBack,
            onForward = actions.onForward,
            onHome = actions.onHome,
            onNewTabLongPress = actions.onNewTabLongPress,
            predictiveBackProgressProvider = predictiveBackProgressProvider,
        )

    MorphPillLayout(layoutState(), layoutContent(), layoutCallbacks())
}
