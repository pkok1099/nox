@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.onlasdan.nox.ui.components.NoxRowItem

/**
 * Displays the logo height row.
 */
@Composable
internal fun CustomizationLogoHeightRow(state: CustomizationScreenState) {
    NoxRowItem(
        title = "Height",
        value = "${state.customization.logoHeightPx}px",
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
        title = LOGO_CORNER_RADIUS_LABEL,
        value = "${state.customization.logoCornerRadiusPercent}%",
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
        title = LOGO_CORNER_RADIUS_LABEL,
        value = "${state.customization.searchCornerRadiusPercent}%",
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
        title = "Opacity",
        value = "${state.customization.searchOpacityPercent}%",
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
        title = "Border width",
        value = "${state.customization.searchBorderWidthPx}px",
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
        title = "Opacity",
        value = "${state.customization.backgroundOpacityPercent}%",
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
        title = "Background from gallery",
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
            title = "Remove background image",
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
        title = "Width",
        value = "${state.customization.favoriteWidthPx}px",
        onClick = {
            state.onUpdateCustomization {
                it.copy(favoriteWidthPx = customizationNextFavoriteWidth(it.favoriteWidthPx))
            }
        },
    )
}
