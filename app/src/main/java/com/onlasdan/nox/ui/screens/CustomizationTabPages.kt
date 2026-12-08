@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.runtime.Composable
import com.onlasdan.nox.ui.components.NoxRowItem

/**
 * Displays the logo customization tab.
 */
@Composable
internal fun CustomizationLogoTab(state: CustomizationScreenState) {
    NoxConnectedOptionGroup(
        NoxConnectedOptionGroupArgs(
            label = "Logo width",
            options = listOf("Adaptive", "Fixed"),
            selected = state.customization.logoWidthMode,
            onSelect = { mode -> state.onUpdateCustomization { it.copy(logoWidthMode = mode) } },
        ),
    )
    CustomizationLogoHeightRow(state)
    CustomizationLogoCornerRadiusRow(state)
}

/**
 * Displays the search bar customization tab.
 */
@Composable
internal fun CustomizationSearchBarTab(state: CustomizationScreenState) {
    NoxConnectedOptionGroup(
        NoxConnectedOptionGroupArgs(
            label = "Bar style",
            options = listOf("Line", "Filled"),
            selected = state.customization.searchBarStyle,
            onSelect = { style -> state.onUpdateCustomization { it.copy(searchBarStyle = style) } },
        ),
    )
    CustomizationSearchCornerRadiusRow(state)
    CustomizationSearchOpacityRow(state)
    CustomizationSearchBorderWidthRow(state)
}

/**
 * Displays the background customization tab.
 */
@Composable
internal fun CustomizationBackgroundTab(state: CustomizationScreenState) {
    NoxConnectedOptionGroup(
        NoxConnectedOptionGroupArgs(
            label = "Theme color",
            options = listOf("Light", "Dark"),
            selected = state.customization.backgroundThemeColor,
            onSelect = { theme -> state.onUpdateCustomization { it.copy(backgroundThemeColor = theme) } },
        ),
    )
    CustomizationBackgroundOpacityRow(state)
    CustomizationBackgroundGalleryRow(state)
    CustomizationBackgroundRemoveRow(state)
}

/**
 * Displays the favorites customization tab.
 */
@Composable
internal fun CustomizationFavoritesTab(state: CustomizationScreenState) {
    CustomizationFavoriteWidthRow(state)
    NoxRowItem(title = "Height", value = state.customization.favoriteHeightMode, showChevron = false)
    NoxRowItem(title = "Icon style", value = state.customization.favoriteIconStyle, showChevron = false)
    NoxRowItem(title = "Icon color", value = state.customization.favoriteIconColor, showChevron = false)
    CustomizationFavoriteCornerRadiusRow(state)
    CustomizationFavoriteCornerRadiusSlider(state)
}

/**
 * Displays the advanced customization tab.
 */
@Composable
internal fun CustomizationAdvancedTab(state: CustomizationScreenState) {
    NoxConnectedOptionGroup(
        NoxConnectedOptionGroupArgs(
            label = "Search location",
            options = listOf("Top", "Center"),
            selected = state.customization.searchLocation,
            onSelect = { loc -> state.onUpdateCustomization { it.copy(searchLocation = loc) } },
        ),
    )
    NoxConnectedOptionGroup(
        NoxConnectedOptionGroupArgs(
            label = "Efek blur (navbar & sheet)",
            options = listOf("Blur", "Solid", "Transparan"),
            selected = state.customization.backdropStyle,
            onSelect = { style -> state.onUpdateCustomization { it.copy(backdropStyle = style) } },
        ),
    )
    CustomizationSearchPartRow(state)
}
