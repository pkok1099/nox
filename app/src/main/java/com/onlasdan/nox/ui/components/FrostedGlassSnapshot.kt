package com.onlasdan.nox.ui.components

import android.graphics.Bitmap
import android.webkit.WebView
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import android.graphics.Canvas as AndroidCanvas

/**
 * Performs the capture web view snapshot operation.
 */
public fun captureWebViewSnapshot(
    webView: WebView,
    state: FrostedBackdropState,
    rootTopY: Float = 0f,
    bottomStripOnlyPx: Int? = null,
) {
    val geometry = snapshotGeometry(webView, bottomStripOnlyPx, rootTopY) ?: return
    try {
        val existing = snapshotExistingBitmap(state, geometry.isStrip)
        val pingPong =
            reusePingPongBitmap(existing, IntSize(geometry.bmpW, geometry.bmpH)) { created ->
                storeSnapshotBitmap(state, geometry.isStrip, created)
            }
        if (pingPong.reused) {
            pingPong.bitmap.eraseColor(android.graphics.Color.TRANSPARENT)
        }
        val bmp = pingPong.bitmap
        flipSnapshotBuffer(state, geometry.isStrip)
        drawWebViewOntoBitmap(webView, bmp, geometry)
        val placement = snapshotPlacement(webView, bmp, geometry)
        publishSnapshot(state, placement)
    } catch (_: Throwable) {
    }
}

/** The geometry of a WebView snapshot capture. */
private data class SnapshotGeometry(
    /** Whether only the bottom strip is captured. */
    val isStrip: Boolean,
    /** The captured height in WebView pixels. */
    val captureH: Int,
    /** The top offset inside the WebView. */
    val topOffsetInWebView: Int,
    /** The bitmap width. */
    val bmpW: Int,
    /** The bitmap height. */
    val bmpH: Int,
    /** The WebView width. */
    val webViewWidth: Int,
    /** The root top Y offset. */
    val rootTopY: Float,
)

/** The placement of a snapshot capture result. */
private data class SnapshotPlacement(
    /** Whether the snapshot is a bottom strip. */
    val isStrip: Boolean,
    /** The captured image. */
    val image: ImageBitmap,
    /** The left edge in root coordinates. */
    val left: Float,
    /** The top edge in root coordinates. */
    val top: Float,
    /** The captured width. */
    val width: Float,
    /** The captured height. */
    val height: Float,
)

/** Returns the snapshot geometry, or null when the WebView has no size. */
private fun snapshotGeometry(
    webView: WebView,
    bottomStripOnlyPx: Int?,
    rootTopY: Float,
): SnapshotGeometry? {
    val w = webView.width
    val h = webView.height
    val captureH = bottomStripOnlyPx?.takeIf { it in 1 until h } ?: h
    val isStrip = captureH != h
    val topOffsetInWebView = (h - captureH).coerceAtLeast(0)
    val bmpW = (w * SNAPSHOT_SCALE).roundToInt().coerceAtLeast(MIN_SNAPSHOT_WIDTH_PX)
    val bmpH = (captureH * SNAPSHOT_SCALE).roundToInt().coerceAtLeast(MIN_SNAPSHOT_HEIGHT_PX)
    val valid = w > 0 && h > 0
    return SnapshotGeometry(isStrip, captureH, topOffsetInWebView, bmpW, bmpH, w, rootTopY).takeIf { valid }
}

/** Returns the ping-pong bitmap currently backing a snapshot capture. */
private fun snapshotExistingBitmap(state: FrostedBackdropState, isStrip: Boolean): Bitmap? =
    if (isStrip) {
        if (state.stripUseB) {
            state.stripBmpA
        } else {
            state.stripBmpB
        }
    } else {
        if (state.viewportUseB) {
            state.viewportBmpA
        } else {
            state.viewportBmpB
        }
    }

/** Stores a freshly created snapshot bitmap in the ping-pong slot. */
private fun storeSnapshotBitmap(
    state: FrostedBackdropState,
    isStrip: Boolean,
    created: Bitmap,
) {
    if (isStrip) {
        if (state.stripUseB) {
            state.stripBmpA = created
        } else {
            state.stripBmpB = created
        }
    } else {
        if (state.viewportUseB) {
            state.viewportBmpA = created
        } else {
            state.viewportBmpB = created
        }
    }
}

/** Flips the snapshot ping-pong buffer selector. */
private fun flipSnapshotBuffer(state: FrostedBackdropState, isStrip: Boolean) {
    if (isStrip) {
        state.stripUseB = !state.stripUseB
    } else {
        state.viewportUseB = !state.viewportUseB
    }
}

/** Draws the WebView onto a snapshot bitmap. */
private fun drawWebViewOntoBitmap(
    webView: WebView,
    bmp: Bitmap,
    geometry: SnapshotGeometry,
) {
    val canvas = AndroidCanvas(bmp)
    // Use exact ratio matching dstSize (w x captureH) so 1/8 rounding never shifts/jitters blur
    canvas.scale(
        geometry.bmpW.toFloat() / geometry.webViewWidth.toFloat(),
        geometry.bmpH.toFloat() / geometry.captureH.toFloat(),
    )
    canvas.translate(
        -webView.scrollX.toFloat(),
        -(webView.scrollY + geometry.topOffsetInWebView).toFloat(),
    )
    webView.draw(canvas)
}

/** Builds the snapshot placement after drawing the WebView onto the bitmap. */
private fun snapshotPlacement(
    webView: WebView,
    bmp: Bitmap,
    geometry: SnapshotGeometry,
): SnapshotPlacement {
    val loc = IntArray(2)
    webView.getLocationInWindow(loc)
    val left = loc[0].toFloat()
    val top = (loc[1].toFloat() - geometry.rootTopY) + geometry.topOffsetInWebView.toFloat()
    bmp.prepareToDraw()
    return SnapshotPlacement(
        isStrip = geometry.isStrip,
        image = bmp.asImageBitmap(),
        left = left,
        top = top,
        width = geometry.webViewWidth.toFloat(),
        height = geometry.captureH.toFloat(),
    )
}

/** Publishes a snapshot capture result into the backdrop state. */
private fun publishSnapshot(state: FrostedBackdropState, placement: SnapshotPlacement) {
    if (placement.isStrip) {
        state.webViewStripLeftInRoot = placement.left
        state.webViewStripTopInRoot = placement.top
        state.webViewStripWidthPx = placement.width
        state.webViewStripHeightPx = placement.height
        state.webViewStripBitmap = placement.image
    } else {
        state.webViewViewportLeftInRoot = placement.left
        state.webViewViewportTopInRoot = placement.top
        state.webViewViewportWidthPx = placement.width
        state.webViewViewportHeightPx = placement.height
        state.webViewViewportBitmap = placement.image
        // Also keep strip in sync with full viewport when scroll settles
        state.webViewStripBitmap = null
    }
}
