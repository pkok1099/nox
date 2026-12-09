@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.onlasdan.nox.ui.theme.NoxPillGlassTheme

/**
 * Dock bar configuration of the unified pill content.
 */
internal data class PillDockBarConfig(
    val state: PillDockBarState,
    val actions: PillDockBarActions,
)

/**
 * State of the unified pill sheet content.
 */
internal data class PillContentState(
    val isMenuSheet: Boolean,
    val showDockBar: Boolean,
    val menuNestedScrollConnection: NestedScrollConnection,
    val dockBar: PillDockBarConfig,
)

/** Sheet content of the unified pill, inside its glass theme. */
@Composable
internal fun ColumnScope.ExpandedPillSheetContent(
    state: PillContentState,
    content: @Composable ColumnScope.() -> Unit,
) {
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
                    ),
        ) {
            content()
        }
    }
}
