package com.onlasdan.nox.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import com.onlasdan.nox.ui.state.ExtendedFeaturesBundle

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
