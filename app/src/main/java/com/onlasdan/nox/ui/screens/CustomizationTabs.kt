@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Displays the customization tab row.
 */
@Composable
internal fun CustomizationTabRow(state: CustomizationScreenState) {
    SecondaryScrollableTabRow(
        selectedTabIndex = state.selectedTab.value,
        containerColor = customizationTabRowContainerColor(state.inSheet, state.colors),
        contentColor = state.colors.accentLabel,
        edgePadding = customizationTabRowEdgePadding(state.inSheet),
        indicator = {
            if (state.selectedTab.value < state.tabs.size) {
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(state.selectedTab.value),
                    color = state.colors.accentLabel,
                )
            }
        },
        divider = { HorizontalDivider(color = state.colors.divider) },
    ) {
        for ((index, title) in state.tabs.withIndex()) {
            CustomizationTab(index, title, state)
        }
    }
}

/**
 * Displays one customization tab.
 */
@Composable
private fun CustomizationTab(
    index: Int,
    title: String,
    state: CustomizationScreenState,
) {
    Tab(
        selected = state.selectedTab.value == index,
        onClick = { state.selectedTab.value = index },
        text = {
            Text(
                text = title,
                fontWeight =
                    if (state.selectedTab.value == index) {
                        FontWeight.Bold
                    } else {
                        FontWeight.Normal
                    },
                color =
                    if (state.selectedTab.value == index) {
                        state.colors.accentLabel
                    } else {
                        state.colors.muted
                    },
            )
        },
    )
}

/**
 * Returns the customization tab row container color.
 */
private fun customizationTabRowContainerColor(inSheet: Boolean, colors: NoxColors): Color =
    if (inSheet) {
        Color.Transparent
    } else {
        colors.background
    }

/**
 * Returns the customization tab row edge padding.
 */
private fun customizationTabRowEdgePadding(inSheet: Boolean): Dp =
    if (inSheet) {
        12.dp
    } else {
        16.dp
    }

/**
 * Displays the selected customization tab content.
 */
@Composable
internal fun ColumnScope.CustomizationTabContent(state: CustomizationScreenState) {
    Column(
        modifier = customizationTabContentModifier(),
    ) {
        when (state.selectedTab.value) {
            0 -> CustomizationLogoTab(state)
            1 -> CustomizationSearchBarTab(state)
            2 -> CustomizationBackgroundTab(state)
            TAB_FAVORITES_INDEX -> CustomizationFavoritesTab(state)
            TAB_ADVANCED_INDEX -> CustomizationAdvancedTab(state)
        }
    }
}

/**
 * Returns the modifier for the customization tab content column.
 */
@Composable
private fun ColumnScope.customizationTabContentModifier(): Modifier =
    Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 12.dp)
