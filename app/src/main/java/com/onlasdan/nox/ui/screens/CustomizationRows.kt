@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxRowItem

/**
 * Displays the logo height row.
 */
@Composable
internal fun CustomizationLogoHeightRow(state: CustomizationScreenState) {
    NoxRowItem(
        title = stringResource(R.string.prefs_title_height),
        value = stringResource(R.string.prefs_value_px, state.customization.logoHeightPx),
        onClick = {
            state.onUpdateCustomization {
                it.copy(logoHeightPx = customizationNextLogoHeight(it.logoHeightPx))
            }
        },
    )
}

/**
 * Displays the logo corner radius row.
 */
@Composable
internal fun CustomizationLogoCornerRadiusRow(state: CustomizationScreenState) {
    NoxRowItem(
        title = stringResource(R.string.prefs_title_corner_radius),
        value = stringResource(R.string.prefs_value_percent, state.customization.logoCornerRadiusPercent),
        onClick = {
            state.onUpdateCustomization {
                it.copy(logoCornerRadiusPercent = customizationNextLogoCornerRadius(it.logoCornerRadiusPercent))
            }
        },
    )
}

/**
 * Displays the search corner radius row.
 */
@Composable
internal fun CustomizationSearchCornerRadiusRow(state: CustomizationScreenState) {
    NoxRowItem(
        title = stringResource(R.string.prefs_title_corner_radius),
        value = stringResource(R.string.prefs_value_percent, state.customization.searchCornerRadiusPercent),
        onClick = {
            state.onUpdateCustomization {
                it.copy(searchCornerRadiusPercent = customizationNextSearchCornerRadius(it.searchCornerRadiusPercent))
            }
        },
    )
}

/**
 * Displays the search opacity row.
 */
@Composable
internal fun CustomizationSearchOpacityRow(state: CustomizationScreenState) {
    NoxRowItem(
        title = stringResource(R.string.prefs_title_opacity),
        value = stringResource(R.string.prefs_value_percent, state.customization.searchOpacityPercent),
        onClick = {
            state.onUpdateCustomization {
                it.copy(searchOpacityPercent = customizationNextSearchOpacity(it.searchOpacityPercent))
            }
        },
    )
}

/**
 * Displays the search border width row.
 */
@Composable
internal fun CustomizationSearchBorderWidthRow(state: CustomizationScreenState) {
    NoxRowItem(
        title = stringResource(R.string.prefs_title_border_width),
        value = stringResource(R.string.prefs_value_px, state.customization.searchBorderWidthPx),
        onClick = {
            state.onUpdateCustomization {
                it.copy(searchBorderWidthPx = customizationNextSearchBorderWidth(it.searchBorderWidthPx))
            }
        },
    )
}

/**
 * Displays the background opacity row.
 */
@Composable
internal fun CustomizationBackgroundOpacityRow(state: CustomizationScreenState) {
    NoxRowItem(
        title = stringResource(R.string.prefs_title_opacity),
        value = stringResource(R.string.prefs_value_percent, state.customization.backgroundOpacityPercent),
        onClick = {
            state.onUpdateCustomization {
                it.copy(backgroundOpacityPercent = customizationNextBackgroundOpacity(it.backgroundOpacityPercent))
            }
        },
    )
}

/**
 * Displays the background gallery row.
 */
@Composable
internal fun CustomizationBackgroundGalleryRow(state: CustomizationScreenState) {
    NoxRowItem(
        title = stringResource(R.string.prefs_title_background_gallery),
        value = customizationBackgroundValue(state.customization.backgroundImagePath.isNotBlank()),
        modifier = Modifier.testTag("customize_background_gallery"),
        onClick = {
            state.galleryPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        },
    )
}

/**
 * Displays the remove background image row when one is set.
 */
@Composable
internal fun CustomizationBackgroundRemoveRow(state: CustomizationScreenState) {
    if (state.customization.backgroundImagePath.isNotBlank()) {
        NoxRowItem(
            title = stringResource(R.string.prefs_title_remove_background),
            showChevron = false,
            modifier = Modifier.testTag("customize_background_remove"),
            onClick = state.ext.actions.onClearHomepageBackground,
        )
    }
}

/**
 * Displays the favorite width row.
 */
@Composable
internal fun CustomizationFavoriteWidthRow(state: CustomizationScreenState) {
    NoxRowItem(
        title = stringResource(R.string.prefs_title_width),
        value = stringResource(R.string.prefs_value_px, state.customization.favoriteWidthPx),
        onClick = {
            state.onUpdateCustomization {
                it.copy(favoriteWidthPx = customizationNextFavoriteWidth(it.favoriteWidthPx))
            }
        },
    )
}
