@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.state.MenuSheetAnchor
import com.onlasdan.nox.ui.state.MorphSheet

/**
 * Layout state of the navbar pill overlay: visibility, scrim, transform, and dock tab.
 */
internal data class MorphPillLayoutState(
    val modifier: Modifier,
    val topState: MorphOverlayTopState,
    val scrimState: MorphScrimState,
    val pillBoundsTransform: BoundsTransform,
    val motionScheme: MotionScheme,
    val settings: NoxSettings,
    val tabCount: Int,
    val bottomIsHistory: Boolean,
)

/**
 * Layout content of the navbar pill overlay: sheet state, actions, and displayed sheet.
 */
internal data class MorphPillLayoutContent(
    val sheetContentState: MorphSheetContentState,
    val sheetContentActions: MorphSheetContentActions,
    val displayedSheet: MorphSheet,
    val displayedDepth: Int,
    val showSettingsBack: Boolean,
)

/**
 * Layout callbacks of the navbar pill overlay: menu triggers, navigation, and back progress.
 */
internal data class MorphPillLayoutCallbacks(
    val menuLowerToHalfTrigger: Int,
    val menuDismissTrigger: Int,
    val onMenuAnchorChanged: (MenuSheetAnchor) -> Unit,
    val onSelectMorphRoot: (MorphSheet) -> Unit,
    val onPopMorph: () -> Unit,
    val onCollapseAll: () -> Unit,
    val onBack: () -> Unit,
    val onForward: () -> Unit,
    val onHome: () -> Unit,
    val onNewTabLongPress: () -> Unit,
    val predictiveBackProgressProvider: () -> Float,
)

/**
 * Input of a morph pill branch: scopes, running state, layout state, content, and callbacks.
 */
internal data class MorphPillBranchInput(
    val scopes: MorphTransitionScopes,
    val morphRunning: Boolean,
    val state: MorphPillLayoutState,
    val content: MorphPillLayoutContent,
    val callbacks: MorphPillLayoutCallbacks,
    val geometry: MorphGeometry,
)

/**
 * Layout of the navbar pill overlay: scrim behind the morphing pill stack.
 */
@Composable
internal fun MorphPillLayout(
    state: MorphPillLayoutState,
    content: MorphPillLayoutContent,
    callbacks: MorphPillLayoutCallbacks,
) {
    Box(modifier = state.modifier.fillMaxSize()) {
        MorphPillScrim(state, callbacks)
        MorphPillAnimatedVisibility(state, content, callbacks)
    }
}

/**
 * Scrim of the navbar pill overlay.
 *
 * K-04: always composed as one opaque black Box; alpha is evaluated in the
 * Draw phase (the graphicsLayer lambda reads scrimAlpha and the dismiss
 * provider), so neither the fade nor a sheet drag recomposes this scope.
 * No `if (alpha > 0.01f)` gate: an alpha-0 Box with no clickable consumes
 * no input, exactly like the absent Box did.
 */
@Composable
private fun MorphPillScrim(state: MorphPillLayoutState, callbacks: MorphPillLayoutCallbacks) {
    MorphScrimBox(
        state =
            MorphScrimBoxState(
                scrimState = state.scrimState,
                isExpanded = state.topState.isExpanded,
                currentTop = state.topState.currentTop,
            ),
        actions = MorphScrimBoxActions(onCollapseAll = callbacks.onCollapseAll, onPopMorph = callbacks.onPopMorph),
    )
}

/**
 * Animated visibility of the navbar pill overlay: the pill slides in from the bottom.
 */
@Composable
private fun MorphPillAnimatedVisibility(
    state: MorphPillLayoutState,
    content: MorphPillLayoutContent,
    callbacks: MorphPillLayoutCallbacks,
) {
    AnimatedVisibility(
        visible = state.topState.visible,
        enter = slideInVertically { it },
        exit = slideOutVertically { it },
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .clipToBounds(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            MorphPillTransitionLayout(state, content, callbacks)
        }
    }
}

/**
 * Transition scopes of the navbar pill overlay from the shared transition layout.
 */
private fun morphTransitionScopes(
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    boundsTransform: BoundsTransform,
): MorphTransitionScopes =
    MorphTransitionScopes(
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
        boundsTransform = boundsTransform,
    )

/**
 * Shared transition of the navbar pill overlay: collapsed pill or expanded sheet.
 */
@Composable
private fun MorphPillTransitionLayout(
    state: MorphPillLayoutState,
    content: MorphPillLayoutContent,
    callbacks: MorphPillLayoutCallbacks,
) {
    val geometry = rememberMorphGeometry()
    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = state.topState.currentTop != null,
            transitionSpec = morphExpandCollapseTransitionSpec(state.motionScheme),
            modifier = Modifier.fillMaxSize(),
            label = "morph_pill_expand_collapse",
        ) { expanded ->
            val sharedScope = this@SharedTransitionLayout
            val visibilityScope = this@AnimatedContent
            val scopes = morphTransitionScopes(sharedScope, visibilityScope, state.pillBoundsTransform)
            val morphRunning = this@AnimatedContent.transition.isRunning
            val all = MorphPillBranchInput(scopes, morphRunning, state, content, callbacks, geometry)
            if (!expanded) {
                MorphCollapsedBranch(all)
            } else {
                MorphExpandedBranch(all)
            }
        }
    }
}
