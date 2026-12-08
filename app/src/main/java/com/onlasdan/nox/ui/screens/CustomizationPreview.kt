@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.CustomizationSettings
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.components.NoxWordmark
import com.onlasdan.nox.ui.state.ExtendedFeaturesBundle
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Displays the customization screen content.
 */
@Composable
internal fun CustomizationContent(state: CustomizationScreenState) {
    val colors = state.colors
    if (!state.inSheet) {
        BackHandler { state.onBack() }
    }
    Column(
        modifier = Modifier.customizationColumnModifier(state.inSheet, colors),
    ) {
        NoxAdaptiveHeader(
            inSheet = state.inSheet,
            title = stringResource(R.string.customization_title),
            onBack = state.onBack,
            onCloseSheet = state.onCloseSheet,
        )
        CustomizationBodyColumn(state)
    }
}

/**
 * Displays the scrollable body column of the customization screen.
 */
@Composable
private fun ColumnScope.CustomizationBodyColumn(state: CustomizationScreenState) {
    Column(
        modifier =
            Modifier
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxSize(),
    ) {
        CustomizationPreviewCard(state)
        Spacer(modifier = Modifier.height(12.dp))
        CustomizationTabRow(state)
        CustomizationTabContent(state)
    }
}

/**
 * Remembers the gallery picker for the homepage background image.
 */
@Composable
internal fun rememberCustomizationGalleryPicker(
    ext: ExtendedFeaturesBundle,
): ActivityResultLauncher<PickVisualMediaRequest> =
    rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            ext.actions.onImportHomepageBackground(uri)
        }
    }

/**
 * Remembers the sampled preview bitmap for the background image path.
 */
@Composable
internal fun rememberCustomizationPreviewBitmap(backgroundImagePath: String?): ImageBitmap? {
    val previewBitmap by produceState<ImageBitmap?>(initialValue = null, backgroundImagePath) {
        value =
            backgroundImagePath?.let {
                decodeSampledImageBitmap(
                    path = it,
                    reqWidth = 1080,
                    reqHeight = 720,
                )
            }
    }
    return previewBitmap
}

/**
 * Displays the live homepage preview card.
 */
@Composable
private fun CustomizationPreviewCard(state: CustomizationScreenState) {
    CompositionLocalProvider(LocalNoxColors provides state.previewColors) {
        Surface(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(4.dp),
            color = customizationPreviewSurfaceColor(state.previewIsDark, state.previewColors),
            border = BorderStroke(1.dp, state.previewColors.hairline),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                val bitmap = state.previewBitmap
                if (bitmap != null) {
                    CustomizationPreviewBackgroundImage(bitmap)
                    CustomizationPreviewOverlay(state)
                }
                CustomizationPreviewContent(state)
            }
        }
    }
}

/**
 * Displays the live homepage preview content.
 */
@Composable
private fun CustomizationPreviewContent(state: CustomizationScreenState) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        NoxWordmark(fontSize = 32.sp)
        CustomizationPreviewSearchBar(state)
        CustomizationPreviewFavorites(state)
    }
}

/**
 * Displays the dim overlay over the preview background image.
 */
@Composable
private fun BoxScope.CustomizationPreviewOverlay(state: CustomizationScreenState) {
    val overlayAlpha = customizationPreviewOverlayAlpha(state.customization)
    if (overlayAlpha > 0f) {
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .background(
                        (
                            if (state.previewIsDark) {
                                Color.Black
                            } else {
                                Color.White
                            }
                        ).copy(
                            alpha = overlayAlpha,
                        ),
                    ),
        )
    }
}

/**
 * Returns the dim overlay alpha for the preview background image.
 */
private fun customizationPreviewOverlayAlpha(c: CustomizationSettings): Float =
    (c.backgroundOpacityPercent.coerceIn(0, PERCENT_MAX) / PERCENT_MAX_FLOAT)

/**
 * Returns the preview card surface color.
 */
private fun customizationPreviewSurfaceColor(previewIsDark: Boolean, previewColors: NoxColors): Color =
    if (previewIsDark) {
        previewColors.background
    } else {
        previewColors.softSurface
    }

/**
 * Displays the preview background image.
 */
@Composable
private fun BoxScope.CustomizationPreviewBackgroundImage(bitmap: ImageBitmap) {
    Image(
        bitmap = bitmap,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize(),
    )
}
