@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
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
 * Returns the inner column modifier for the customization screen.
 */
internal fun ColumnScope.customizationInnerColumnModifier(): Modifier =
    Modifier
        .widthIn(max = 600.dp)
        .align(Alignment.CenterHorizontally)
        .fillMaxSize()

/**
 * Returns the scrollable inner column modifier.
 */
@Composable
internal fun ColumnScope.customizationScrollableColumnModifier(): Modifier =
    Modifier
        .widthIn(max = 600.dp)
        .align(Alignment.CenterHorizontally)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp)

/**
 * Returns the modifier for a customize menu list.
 */
internal fun ColumnScope.customizeMenuListModifier(): Modifier =
    Modifier
        .weight(1f)
        .widthIn(max = 600.dp)
        .align(Alignment.CenterHorizontally)
        .fillMaxWidth()
        .padding(horizontal = 16.dp)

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
