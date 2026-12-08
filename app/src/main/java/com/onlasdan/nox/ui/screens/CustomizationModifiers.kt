@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import com.onlasdan.nox.data.model.CustomizationSettings
import com.onlasdan.nox.ui.state.ExtendedFeaturesBundle
import com.onlasdan.nox.ui.theme.LightNoxColors
import com.onlasdan.nox.ui.theme.NightNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Returns the outer column modifier for a customization screen.
 */
internal fun Modifier.customizationColumnModifier(inSheet: Boolean, colors: NoxColors): Modifier =
    Modifier
        .fillMaxSize()
        .then(
            if (inSheet) {
                Modifier
            } else {
                Modifier
                    .background(colors.background)
                    .navigationBarsPadding()
            },
        )




/**
 * Holds the customization screen state.
 */
internal data class CustomizationScreenState(
    val customization: CustomizationSettings,
    val colors: NoxColors,
    val ext: ExtendedFeaturesBundle,
    val tabs: List<String>,
    val selectedTab: MutableState<Int>,
    val galleryPicker: ActivityResultLauncher<PickVisualMediaRequest>,
    val previewBitmap: ImageBitmap?,
    val previewIsDark: Boolean,
    val onBack: () -> Unit,
    val onUpdateCustomization: ((CustomizationSettings) -> CustomizationSettings) -> Unit,
    val inSheet: Boolean,
    val onCloseSheet: (() -> Unit)?,
) {
    /**
     * Returns the colors for the live homepage preview.
     */
    val previewColors: NoxColors
        get() =
            if (previewIsDark) {
                NightNoxColors
            } else {
                LightNoxColors
            }
}
