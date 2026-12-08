@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.theme.NoxPalette
import com.onlasdan.nox.ui.theme.NoxPillGlassTheme

/**
 * Dock bar configuration of the expanded pill content.
 */
internal data class PillDockBarConfig(
    val state: PillDockBarState,
    val actions: PillDockBarActions,
)

/**
 * State of the expanded pill content column.
 */
internal data class PillContentState(
    val isMenuSheet: Boolean,
    val showDockBar: Boolean,
    val menuNestedScrollConnection: NestedScrollConnection,
    val motionScheme: MotionScheme,
    val dockBar: PillDockBarConfig,
)

/**
 * Enter transition of the expanded pill dock bar.
 */
private fun pillDockBarEnter(motionScheme: MotionScheme): EnterTransition =
    fadeIn(motionScheme.fastEffectsSpec()) +
        expandVertically(animationSpec = motionScheme.fastSpatialSpec(), expandFrom = Alignment.Bottom)

/**
 * Exit transition of the expanded pill dock bar.
 */
private fun pillDockBarExit(motionScheme: MotionScheme): ExitTransition =
    fadeOut(motionScheme.fastEffectsSpec()) +
        shrinkVertically(animationSpec = motionScheme.fastSpatialSpec(), shrinkTowards = Alignment.Bottom)

/**
 * Dock bar section of the expanded pill content: divider plus dock bar, shown when enabled.
 */
@Composable
private fun ExpandedPillDockBarSection(state: PillContentState) {
    AnimatedVisibility(
        visible = state.showDockBar,
        enter = pillDockBarEnter(state.motionScheme),
        exit = pillDockBarExit(state.motionScheme),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = NoxPalette.GlassBorder)

            ExpandedPillDockBar(state = state.dockBar.state, actions = state.dockBar.actions)
        }
    }
}

/**
 * Content column of the expanded pill: sheet content plus the dock bar.
 */
@Composable
internal fun ColumnScope.ExpandedPillContentColumn(
    scope: AnimatedVisibilityScope,
    state: PillContentState,
    content: @Composable ColumnScope.() -> Unit,
) {
    ExpandedPillContentSheet(scope, state, content)

    ExpandedPillDockBarSection(state = state)
}

/** Sheet content of the expanded pill, inside its glass theme. */
@Composable
private fun ColumnScope.ExpandedPillContentSheet(
    scope: AnimatedVisibilityScope,
    state: PillContentState,
    content: @Composable ColumnScope.() -> Unit,
) {
    val enter = fadeIn(state.motionScheme.fastEffectsSpec())
    val exit = fadeOut(state.motionScheme.fastEffectsSpec())
    NoxPillGlassTheme {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .then(
                        if (state.isMenuSheet) {
                            Modifier.nestedScroll(state.menuNestedScrollConnection)
                        } else {
                            Modifier
                        },
                    ).then(
                        with(scope) { Modifier.animateEnterExit(enter = enter, exit = exit) },
                    ),
        ) {
            content()
        }
    }
}
