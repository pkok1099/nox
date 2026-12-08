@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.onlasdan.nox.ui.theme.NoxPalette

/**
 * Transition scopes of the morphing navbar pill.
 */
internal data class MorphTransitionScopes(
    val sharedTransitionScope: SharedTransitionScope,
    val animatedVisibilityScope: AnimatedVisibilityScope,
    val boundsTransform: BoundsTransform,
)

/**
 * State of the collapsed morph pill.
 */
internal data class CollapsedMorphPillState(
    val collapsedWidth: Dp,
    val morphRunning: Boolean,
    val tabCount: Int,
    val bottomIsHistory: Boolean,
    val enabled: Boolean,
)

/**
 * Actions of the collapsed morph pill.
 */
internal data class CollapsedMorphPillActions(
    val navActions: CollapsedNavActions,
    val tabsActions: TabsButtonActions,
)

/**
 * Surface modifier of the collapsed morph pill.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun Modifier.collapsedPillSurfaceModifier(
    scopes: MorphTransitionScopes,
    state: CollapsedMorphPillState,
): Modifier =
    with(scopes.sharedTransitionScope) {
        this@collapsedPillSurfaceModifier
            .sharedElement(
                sharedContentState = rememberSharedContentState(key = PillSharedElementKey.Container),
                animatedVisibilityScope = scopes.animatedVisibilityScope,
                boundsTransform = scopes.boundsTransform,
            )
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Auto
            }
            .width(state.collapsedWidth)
            .height(64.dp)
            .clip(RoundedCornerShape(999.dp))
            .testTag("morphing_navbar_pill")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { /* consume clicks on pill */ }
    }

/**
 * Background color of the collapsed morph pill.
 */
@Composable
private fun collapsedPillSurfaceColor(): Color =
    if (LocalFrostedBackdropState.current?.backdropStyle == BACKDROP_STYLE_TRANSPARENT_LABEL) {
        Color.Transparent
    } else {
        NoxPalette.GlassMenu
    }

/**
 * Frosted backdrop of the collapsed morph pill.
 */
@Composable
private fun BoxScope.CollapsedPillBackdrop(morphRunning: Boolean) {
    FrostedGlassBackdrop(
        tintColor = NoxPalette.GlassMenu.copy(alpha = 0.55f),
        blurRadius = 26.dp,
        noiseAlpha = 0.015f,
        blurEnabled = !morphRunning,
        modifier = Modifier.matchParentSize().zIndex(1f),
    )
}

/**
 * Surface content of the collapsed morph pill: backdrop plus the navbar row.
 */
@Composable
private fun CollapsedMorphPillSurfaceContent(state: CollapsedMorphPillState, actions: CollapsedMorphPillActions) {
    Box(contentAlignment = Alignment.Center) {
        CollapsedPillBackdrop(morphRunning = state.morphRunning)
        CollapsedNavbarPillRow(
            tabCount = state.tabCount,
            navActions = actions.navActions,
            tabsActions = actions.tabsActions,
            bottomIsHistory = state.bottomIsHistory,
            enabled = state.enabled,
            modifier = Modifier.zIndex(2f).fillMaxWidth(),
        )
    }
}

/**
 * Collapsed morph pill: the navbar pill shown when no sheet is open.
 */
@Composable
internal fun CollapsedMorphPill(
    scopes: MorphTransitionScopes,
    state: CollapsedMorphPillState,
    actions: CollapsedMorphPillActions,
) {
    Box(modifier = Modifier.fillMaxSize().padding(bottom = 16.dp), contentAlignment = Alignment.BottomCenter) {
        with(scopes.sharedTransitionScope) {
            Surface(
                modifier = Modifier.collapsedPillSurfaceModifier(scopes = scopes, state = state),
                shape = RoundedCornerShape(999.dp),
                color = collapsedPillSurfaceColor(),
                border = BorderStroke(1.dp, NoxPalette.GlassBorder),
                shadowElevation = 10.dp,
            ) {
                CollapsedMorphPillSurfaceContent(state = state, actions = actions)
            }
        }
    }
}
