@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxRowItem

/**
 * Displays the logo customization tab.
 */
@Composable
internal fun CustomizationLogoTab(state: CustomizationScreenState) {
    CustomizationOptionGroup(
        CustomizationOptionGroupArgs(
            label = stringResource(R.string.prefs_title_logo_width),
            testTagKey = "logo_width",
            options = CUSTOMIZATION_LOGO_WIDTH_OPTIONS,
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
    CustomizationOptionGroup(
        CustomizationOptionGroupArgs(
            label = stringResource(R.string.prefs_title_bar_style),
            testTagKey = "bar_style",
            options = CUSTOMIZATION_BAR_STYLE_OPTIONS,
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
    CustomizationOptionGroup(
        CustomizationOptionGroupArgs(
            label = stringResource(R.string.prefs_title_theme_color),
            testTagKey = "theme_color",
            options = CUSTOMIZATION_THEME_COLOR_OPTIONS,
            selected = state.customization.backgroundThemeColor,
            onSelect = { theme -> state.onUpdateCustomization { it.copy(backgroundThemeColor = theme) } },
        ),
    )
    CustomizationBackgroundOpacityRow(state)
    CustomizationBackgroundGalleryRow(state)
    CustomizationBackgroundRemoveRow(state)
}

/**
 * Displays one customization option row with a localized value.
 */
@Composable
private fun CustomizationOptionValueRow(
    @StringRes titleRes: Int,
    storedValue: String,
) {
    NoxRowItem(
        title = stringResource(titleRes),
        value = localizedValue(storedValue, SettingsOptionLabels.customizationOption(storedValue)),
        showChevron = false,
    )
}

/**
 * Displays the favorites customization tab.
 */
@Composable
internal fun CustomizationFavoritesTab(state: CustomizationScreenState) {
    CustomizationFavoriteWidthRow(state)
    CustomizationOptionValueRow(
        titleRes = R.string.prefs_title_height,
        storedValue = state.customization.favoriteHeightMode,
    )
    CustomizationOptionValueRow(
        titleRes = R.string.prefs_title_icon_style,
        storedValue = state.customization.favoriteIconStyle,
    )
    CustomizationOptionValueRow(
        titleRes = R.string.prefs_title_icon_color,
        storedValue = state.customization.favoriteIconColor,
    )
    CustomizationFavoriteCornerRadiusRow(state)
    CustomizationFavoriteCornerRadiusSlider(state)
}

/**
 * Displays the advanced customization tab.
 */
@Composable
internal fun CustomizationAdvancedTab(state: CustomizationScreenState) {
    CustomizationOptionGroup(
        CustomizationOptionGroupArgs(
            label = stringResource(R.string.prefs_title_search_location),
            testTagKey = "search_location",
            options = CUSTOMIZATION_SEARCH_LOCATION_OPTIONS,
            selected = state.customization.searchLocation,
            onSelect = { loc -> state.onUpdateCustomization { it.copy(searchLocation = loc) } },
        ),
    )
    CustomizationOptionGroup(
        CustomizationOptionGroupArgs(
            label = stringResource(R.string.prefs_title_backdrop_blur),
            testTagKey = "efek_blur_(navbar_&_sheet)",
            options = CUSTOMIZATION_BACKDROP_OPTIONS,
            selected = state.customization.backdropStyle,
            onSelect = { style -> state.onUpdateCustomization { it.copy(backdropStyle = style) } },
        ),
    )
    CustomizationSearchPartRow(state)
}
