@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.FloatingActionButtonMenuScope
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.expandedStateLabelRes
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Renders the floating new-tab menu of the tab switcher list. */
@Composable
internal fun BoxScope.TabsFabMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onNewTab: () -> Unit,
) {
    FloatingActionButtonMenu(
        modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 8.dp),
        expanded = expanded,
        button = {
            TabsFabToggleButton(expanded = expanded, onExpandedChange = onExpandedChange)
        },
    ) {
        TabsFabMenuItems(onCollapse = { onExpandedChange(false) }, onNewTab = onNewTab)
    }
}

/** Renders the toggle button of the floating new-tab menu. */
@Composable
private fun TabsFabToggleButton(expanded: Boolean, onExpandedChange: (Boolean) -> Unit) {
    val colors = LocalNoxColors.current
    val stateLabel = stringResource(expandedStateLabelRes(expanded = expanded))
    val newTabMenuLabel = stringResource(R.string.browser_new_tab_menu)
    ToggleFloatingActionButton(
        checked = expanded,
        onCheckedChange = { onExpandedChange(!expanded) },
        containerColor = { colors.accentDeep },
        modifier =
            Modifier
                .semantics {
                    traversalIndex = -1f
                    stateDescription = stateLabel
                    contentDescription = newTabMenuLabel
                }.testTag("tabs_fab_menu_toggle"),
    ) {
        FabMenuToggleIcon(checkedProgress = checkedProgress)
    }
}

/** Renders the animated add/close icon of the floating new-tab menu toggle. */
@Composable
private fun FabMenuToggleIcon(checkedProgress: Float) {
    val iconVector by remember {
        derivedStateOf {
            if (checkedProgress > CHECKED_PROGRESS_HALF) {
                Icons.Default.Close
            } else {
                Icons.Default.Add
            }
        }
    }
    Icon(
        imageVector = iconVector,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.animateIcon({ checkedProgress }),
    )
}

/** Renders the new-tab entries of the floating new-tab menu. */
@Composable
private fun FloatingActionButtonMenuScope.TabsFabMenuItems(onCollapse: () -> Unit, onNewTab: () -> Unit) {
    val ext = LocalExtendedFeatures.current
    FloatingActionButtonMenuItem(
        onClick = {
            onCollapse()
            onNewTab()
        },
        icon = { Icon(Icons.Outlined.AddCircleOutline, contentDescription = null) },
        text = { Text(stringResource(R.string.sidebar_new_tab)) },
        modifier = Modifier.testTag("tabs_fab_new_normal"),
    )
    FloatingActionButtonMenuItem(
        onClick = {
            onCollapse()
            ext.actions.onOpenIncognitoTab()
        },
        icon = { Icon(Icons.Outlined.VisibilityOff, contentDescription = null) },
        text = { Text(stringResource(R.string.browser_incognito_tab)) },
        modifier = Modifier.testTag("tabs_fab_new_incognito"),
    )
}
