package com.onlasdan.nox.ui.components

import android.graphics.Bitmap
import android.webkit.WebView
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.roundToInt

/**
 * Captures a lightweight downscaled (1/8) software snapshot of the visible [webView] viewport
 * or bottom strip. Using a software bitmap avoids touching HWUI's active `drawWebViewFunctor`,
 * preventing half-screen flicker while strictly scoping frosted blur inside the sheet/pill
 * container only (leaving the rest of the screen unblurred and sharp).
 */
private tailrec fun findActivityWindow(context: android.content.Context?): android.view.Window? =
    when (context) {
        is android.app.Activity -> context.window
        is android.content.ContextWrapper -> findActivityWindow(context.baseContext)
        else -> null
    }

private val pixelCopyMainHandler by lazy {
    android.os.Handler(android.os.Looper.getMainLooper())
}

/**
 * Captures the visible [webView] region via [android.view.PixelCopy] into a 1/8 downscaled
 * ping-pong bitmap so hardware-accelerated `<video>`, WebGL, and animated layers render with
 * real colors instead of solid black. Only call when no full-screen sheet/overlay covers WebView.
 */
public fun captureWebViewPixelCopy(
    webView: WebView,
    state: FrostedBackdropState,
    rootTopY: Float = 0f,
) {
    val geometry = pixelCopyGeometry(webView) ?: return
    val scale = SNAPSHOT_SCALE
    val bmpW = ((geometry.right - geometry.left) * scale).roundToInt().coerceAtLeast(MIN_SNAPSHOT_WIDTH_PX)
    val bmpH = ((geometry.bottom - geometry.top) * scale).roundToInt().coerceAtLeast(MIN_SNAPSHOT_HEIGHT_PX)
    val bmp = acquirePingPongBitmap(state, bmpW, bmpH)
    state.viewportUseB = !state.viewportUseB
    requestPixelCopy(geometry, state, pixelCopyPlacement(bmp, geometry, rootTopY))
}

/**
 * Builds the capture placement for a bitmap of the visible WebView geometry.
 * @param bitmap the bitmap to capture into.
 * @param geometry the visible WebView geometry.
 * @param rootTopY the root top offset to subtract.
 * @return the placement.
 */
private fun pixelCopyPlacement(
    bitmap: Bitmap,
    geometry: PixelCopyGeometry,
    rootTopY: Float,
): PixelCopyPlacement =
    PixelCopyPlacement(
        bitmap = bitmap,
        left = geometry.left.toFloat(),
        top = geometry.top.toFloat() - rootTopY,
        width = (geometry.right - geometry.left).toFloat(),
        height = (geometry.bottom - geometry.top).toFloat(),
    )

/** The geometry of the visible WebView region for a pixel copy capture. */
private data class PixelCopyGeometry(
    /** The activity window hosting the WebView. */
    val window: android.view.Window,
    /** The left edge in window coordinates. */
    val left: Int,
    /** The top edge in window coordinates. */
    val top: Int,
    /** The right edge in window coordinates. */
    val right: Int,
    /** The bottom edge in window coordinates. */
    val bottom: Int,
)

/** The placement of a pixel copy capture result. */
private data class PixelCopyPlacement(
    /** The captured bitmap. */
    val bitmap: Bitmap,
    /** The left edge in root coordinates. */
    val left: Float,
    /** The top edge in root coordinates. */
    val top: Float,
    /** The captured width. */
    val width: Float,
    /** The captured height. */
    val height: Float,
)

/** Returns the visible WebView geometry for a pixel copy, or null when nothing can be captured. */
private fun pixelCopyGeometry(webView: WebView): PixelCopyGeometry? {
    val window = findActivityWindow(webView.context)
    val decor = window?.decorView
    val decorWidth = decor?.width ?: 0
    val decorHeight = decor?.height ?: 0
    val bounds = clampedCaptureBounds(webView, decorWidth, decorHeight)
    val valid = bounds.isValidFor(webView, decorWidth, decorHeight)
    return window?.takeIf { valid }?.let { PixelCopyGeometry(it, bounds.left, bounds.top, bounds.right, bounds.bottom) }
}

/** The clamped visible bounds of the WebView inside its decor view. */
private data class ClampedCaptureBounds(
    /** The left edge in window coordinates. */
    val left: Int,
    /** The top edge in window coordinates. */
    val top: Int,
    /** The right edge in window coordinates. */
    val right: Int,
    /** The bottom edge in window coordinates. */
    val bottom: Int,
)

/**
 * Clamps the WebView bounds into its decor view.
 * @param webView the WebView to capture.
 * @param decorWidth the decor view width.
 * @param decorHeight the decor view height.
 * @return the clamped bounds.
 */
private fun clampedCaptureBounds(
    webView: WebView,
    decorWidth: Int,
    decorHeight: Int,
): ClampedCaptureBounds {
    val loc = IntArray(2)
    webView.getLocationInWindow(loc)
    val left = loc[0].coerceIn(0, (decorWidth - 1).coerceAtLeast(0))
    val top = loc[1].coerceIn(0, (decorHeight - 1).coerceAtLeast(0))
    val right = (loc[0] + webView.width).coerceIn(left + 1, decorWidth.coerceAtLeast(left + 1))
    val bottom = (loc[1] + webView.height).coerceIn(top + 1, decorHeight.coerceAtLeast(top + 1))
    return ClampedCaptureBounds(left, top, right, bottom)
}

/** Requests a pixel copy capture into the placement bitmap. */
private fun requestPixelCopy(
    geometry: PixelCopyGeometry,
    state: FrostedBackdropState,
    placement: PixelCopyPlacement,
) {
    val srcRect = android.graphics.Rect(geometry.left, geometry.top, geometry.right, geometry.bottom)
    try {
        android.view.PixelCopy.request(
            geometry.window,
            srcRect,
            placement.bitmap,
            { result -> applyPixelCopyResult(result, state, placement) },
            pixelCopyMainHandler,
        )
    } catch (_: Throwable) {
    }
}

/** Applies a pixel copy capture result into the backdrop state. */
private fun applyPixelCopyResult(
    result: Int,
    state: FrostedBackdropState,
    placement: PixelCopyPlacement,
) {
    if (result == android.view.PixelCopy.SUCCESS && !placement.bitmap.isRecycled) {
        placement.bitmap.prepareToDraw()
        state.webViewViewportLeftInRoot = placement.left
        state.webViewViewportTopInRoot = placement.top
        state.webViewViewportWidthPx = placement.width
        state.webViewViewportHeightPx = placement.height
        state.webViewViewportBitmap = placement.bitmap.asImageBitmap()
        state.webViewStripBitmap = null
    }
}

/**
 * Whether these bounds describe a real on-screen area for [webView] inside a decor
 * view of the given size.
 */
private fun ClampedCaptureBounds.isValidFor(
    webView: WebView,
    decorWidth: Int,
    decorHeight: Int,
): Boolean {
    // View sizes are never negative, so a positive area means both dimensions are positive.
    val sized = webView.width * webView.height > 0 && decorWidth * decorHeight > 0
    val placed = right > left && bottom > top
    return webView.isAttachedToWindow && sized && placed
}
