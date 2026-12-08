package com.onlasdan.nox.ui.components

import androidx.compose.runtime.State
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/** The WebView snapshot used as a frosted blur source. */
private data class FrostSnapshot(
    /** The snapshot bitmap. */
    val bitmap: ImageBitmap?,
    /** The left edge in root coordinates. */
    val left: Float,
    /** The top edge in root coordinates. */
    val top: Float,
    /** The snapshot width. */
    val width: Float,
    /** The snapshot height. */
    val height: Float,
)

/** Draws the frosted blur content into the downscaled canvas. */
internal fun DrawScope.drawFrostBlurContent(input: FrostedBlurInput, targetOriginState: State<Offset>) {
    // Solid backing prevents transparent top seams when the sheet extends above
    // WebView's top padding during open/expand/close animations.
    drawRect(
        color = Color(OPAQUE_BACKING_COLOR_ARGB),
        size = Size(size.width * UPSCALE_FACTOR, size.height * UPSCALE_FACTOR),
    )
    val backdrop = input.backdrop ?: return
    val targetOrigin = targetOriginState.value
    if (backdrop.useGraphicsLayer) {
        drawFrostGraphicsLayer(backdrop, targetOrigin)
    } else {
        drawFrostSnapshot(backdrop, targetOrigin, input.preferFullViewport)
    }
}

/** Draws the graphics layer blur source. */
private fun DrawScope.drawFrostGraphicsLayer(backdrop: FrostedBackdropState, targetOrigin: Offset) {
    backdrop.captureTick
    val layer = backdrop.graphicsLayer
    if (layer.size.width > 0 && layer.size.height > 0) {
        translate(
            left = backdrop.sourceOriginInRoot.x - targetOrigin.x,
            top = backdrop.sourceOriginInRoot.y - targetOrigin.y,
        ) {
            drawLayer(layer)
        }
    }
}

/** Draws the WebView snapshot blur source. */
private fun DrawScope.drawFrostSnapshot(
    backdrop: FrostedBackdropState,
    targetOrigin: Offset,
    preferFullViewport: Boolean,
) {
    val snapshot = frostSnapshotSource(backdrop, preferFullViewport) ?: return
    val bitmap = snapshot.bitmap ?: return
    if (snapshot.width > 0f && snapshot.height > 0f) {
        drawImage(
            image = bitmap,
            dstOffset =
                IntOffset(
                    x = (snapshot.left - targetOrigin.x).roundToInt(),
                    y = (snapshot.top - targetOrigin.y).roundToInt(),
                ),
            dstSize =
                IntSize(
                    width = snapshot.width.roundToInt().coerceAtLeast(1),
                    height = snapshot.height.roundToInt().coerceAtLeast(1),
                ),
            filterQuality = FilterQuality.Medium,
        )
    }
}

/** Returns the strip snapshot when it should be used, or the viewport snapshot otherwise. */
private fun frostSnapshotSource(backdrop: FrostedBackdropState, preferFullViewport: Boolean): FrostSnapshot? =
    if (useStripSnapshot(backdrop, preferFullViewport)) {
        FrostSnapshot(
            bitmap = backdrop.webViewStripBitmap,
            left = backdrop.webViewStripLeftInRoot,
            top = backdrop.webViewStripTopInRoot,
            width = backdrop.webViewStripWidthPx,
            height = backdrop.webViewStripHeightPx,
        )
    } else {
        FrostSnapshot(
            bitmap = backdrop.webViewViewportBitmap,
            left = backdrop.webViewViewportLeftInRoot,
            top = backdrop.webViewViewportTopInRoot,
            width = backdrop.webViewViewportWidthPx,
            height = backdrop.webViewViewportHeightPx,
        )
    }

/** Returns whether the strip snapshot should be used as the frosted blur source. */
private fun useStripSnapshot(backdrop: FrostedBackdropState, preferFullViewport: Boolean): Boolean =
    !preferFullViewport && backdrop.webViewStripBitmap != null && backdrop.webViewStripWidthPx > 0f
