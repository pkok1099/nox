@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R

/**
 * Returns the next logo height in the cycle.
 */
internal fun customizationNextLogoHeight(current: Int): Int =
    if (current >= LOGO_HEIGHT_MAX_PX) {
        LOGO_HEIGHT_MIN_PX
    } else {
        current + LOGO_HEIGHT_STEP_PX
    }

/**
 * Returns the next logo corner radius in the cycle.
 */
internal fun customizationNextLogoCornerRadius(current: Int): Int =
    (current + LOGO_CORNER_RADIUS_STEP) % LOGO_CORNER_RADIUS_CYCLE

/**
 * Returns the next search corner radius in the cycle.
 */
internal fun customizationNextSearchCornerRadius(current: Int): Int =
    when (current) {
        SEARCH_CORNER_RADIUS_FULL -> SEARCH_CORNER_RADIUS_HALF
        SEARCH_CORNER_RADIUS_HALF -> SEARCH_CORNER_RADIUS_SMALL
        else -> SEARCH_CORNER_RADIUS_FULL
    }

/**
 * Returns the next search opacity in the cycle.
 */
internal fun customizationNextSearchOpacity(current: Int): Int = (current + SEARCH_OPACITY_STEP) % SEARCH_OPACITY_CYCLE

/**
 * Returns the next search border width in the cycle.
 */
internal fun customizationNextSearchBorderWidth(current: Int): Int = (current % BORDER_WIDTH_CYCLE) + 1

/**
 * Returns the next background opacity in the cycle.
 */
internal fun customizationNextBackgroundOpacity(current: Int): Int =
    (current + BACKGROUND_OPACITY_STEP) % BACKGROUND_OPACITY_CYCLE

/**
 * Returns the next favorite width in the cycle.
 */
internal fun customizationNextFavoriteWidth(current: Int): Int =
    if (current >= FAVORITE_WIDTH_MAX_PX) {
        FAVORITE_WIDTH_MIN_PX
    } else {
        current + FAVORITE_WIDTH_STEP_PX
    }

/**
 * Returns the background gallery value label.
 */
@Composable
internal fun customizationBackgroundValue(hasCustomImage: Boolean): String =
    stringResource(
        if (hasCustomImage) {
            R.string.prefs_value_custom
        } else {
            R.string.prefs_value_none
        },
    )
