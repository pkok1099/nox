package com.onlasdan.nox.ui.components

import android.graphics.Bitmap
import android.os.Build
import android.webkit.WebView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.theme.NoxPalette
import kotlin.math.roundToInt
import kotlin.random.Random
import android.graphics.Canvas as AndroidCanvas
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader as AndroidShader

/** Duplicated string literals extracted as constants. */
private const val BACKDROP_STYLE_SOLID_LABEL = "Solid"

private const val OPAQUE_BACKING_COLOR_ARGB: Long = 0xFF0A0B0D
private const val COLOR_ARGB: Long = 0x800B0C0E
private const val SNAPSHOT_SCALE = 0.125f
private const val MIN_SNAPSHOT_WIDTH_PX = 16
private const val MIN_SNAPSHOT_HEIGHT_PX = 8
private const val NOISE_SIZE_PX = 64
private const val NOISE_SEED = 4207
private const val NOISE_VALUE_MIN = 90
private const val NOISE_VALUE_MAX = 160
private const val NOISE_ALPHA_MAX = 256
private const val ALPHA_SHIFT = 24
private const val RED_SHIFT = 16
private const val GREEN_SHIFT = 8
private const val DEFAULT_NOISE_ALPHA = 0.015f
private const val BLUR_EFFECT_SCALE = 0.25f
private const val DOWNSCALE_FACTOR = 4
private const val UPSCALE_FACTOR = 4f

/**
 * The frosted backdrop state.
 * @param graphicsLayer The graphics layer.
 */
@Stable
public class FrostedBackdropState(public val graphicsLayer: GraphicsLayer) {
    /**
     * The source origin in root.
     */
    public var sourceOriginInRoot: Offset by mutableStateOf(Offset.Zero)

    /**
     * The capture tick.
     */
    public var captureTick: Long by mutableLongStateOf(0L)

    /** True when capturing pure Compose UI via [GraphicsLayer] (e.g. Homepage). */
    public var useGraphicsLayer: Boolean by mutableStateOf(true)

    /**
     * Backdrop rendering mode: "Blur" (frosted glass),
     * "Solid" (opaque flat), or "Transparan" (flat tint, no blur).
     */
    public var backdropStyle: String by mutableStateOf(BACKDROP_STYLE_SOLID_LABEL)

    /**
     * Whether is blur enabled.
     */
    public val isBlurEnabled: Boolean
        get() = backdropStyle == "Blur"

    /**
     * Separate downscaled software snapshots so scrolling the collapsed navbar pill
     * never overwrites the full-viewport backdrop needed by an expanding bottom sheet.
     */
    public var webViewViewportBitmap: ImageBitmap? by mutableStateOf<ImageBitmap?>(null)

    /**
     * The web view viewport left in root.
     */
    public var webViewViewportLeftInRoot: Float by mutableStateOf(0f)

    /**
     * The web view viewport top in root.
     */
    public var webViewViewportTopInRoot: Float by mutableStateOf(0f)

    /**
     * The web view viewport width px.
     */
    public var webViewViewportWidthPx: Float by mutableStateOf(0f)

    /**
     * The web view viewport height px.
     */
    public var webViewViewportHeightPx: Float by mutableStateOf(0f)

    /**
     * The web view strip bitmap.
     */
    public var webViewStripBitmap: ImageBitmap? by mutableStateOf<ImageBitmap?>(null)

    /**
     * The web view strip left in root.
     */
    public var webViewStripLeftInRoot: Float by mutableStateOf(0f)

    /**
     * The web view strip top in root.
     */
    public var webViewStripTopInRoot: Float by mutableStateOf(0f)

    /**
     * The web view strip width px.
     */
    public var webViewStripWidthPx: Float by mutableStateOf(0f)

    /**
     * The web view strip height px.
     */
    public var webViewStripHeightPx: Float by mutableStateOf(0f)

    internal var viewportBmpA: Bitmap? = null
    internal var viewportBmpB: Bitmap? = null
    internal var viewportUseB: Boolean = false
    internal var stripBmpA: Bitmap? = null
    internal var stripBmpB: Bitmap? = null
    internal var stripUseB: Boolean = false

    /**
     * Performs the invalidate operation.
     */
    public fun invalidate() {
        captureTick++
    }
}

/**
 * Returns the remember frosted backdrop state.
 * @return the frosted backdrop state.
 */
@Composable
public fun rememberFrostedBackdropState(): FrostedBackdropState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { FrostedBackdropState(layer) }
}

/**
 * The local frosted backdrop state.
 */
public val LocalFrostedBackdropState: ProvidableCompositionLocal<FrostedBackdropState?> =
    staticCompositionLocalOf<FrostedBackdropState?> { null }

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
 * Reuses the ping-pong viewport bitmap for the given size, creating a fresh one when needed.
 * @param state the frosted backdrop state holding the ping-pong bitmaps.
 * @param width the bitmap width.
 * @param height the bitmap height.
 * @return the bitmap to capture into.
 */
private fun acquirePingPongBitmap(
    state: FrostedBackdropState,
    width: Int,
    height: Int,
): Bitmap {
    val existing =
        if (state.viewportUseB) {
            state.viewportBmpA
        } else {
            state.viewportBmpB
        }
    return reusePingPongBitmap(existing, IntSize(width, height)) { created ->
        storeViewportBitmap(state, created)
    }.bitmap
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
) {
    /**
     * Whether these bounds describe a real on-screen area for [webView] inside a decor
     * view of the given size.
     */
    fun isValidFor(
        webView: WebView,
        decorWidth: Int,
        decorHeight: Int,
    ): Boolean {
        // View sizes are never negative, so a positive area means both dimensions are positive.
        val sized = webView.width * webView.height > 0 && decorWidth * decorHeight > 0
        val placed = right > left && bottom > top
        return webView.isAttachedToWindow && sized && placed
    }
}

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

/** The result of reusing or creating a ping-pong bitmap. */
private data class PingPongBitmap(
    /** The bitmap to use. */
    val bitmap: Bitmap,
    /** Whether an existing bitmap was reused. */
    val reused: Boolean,
)

/** Reuses a ping-pong bitmap when its size still matches, otherwise creates a fresh one. */
private fun reusePingPongBitmap(
    existing: Bitmap?,
    size: IntSize,
    onCreated: (Bitmap) -> Unit,
): PingPongBitmap {
    val reused = existing?.takeIf { !it.isRecycled && it.width == size.width && it.height == size.height }
    if (reused != null) {
        return PingPongBitmap(reused, true)
    }
    if (existing != null && !existing.isRecycled) {
        existing.recycle()
    }
    val created = Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888).also(onCreated)
    return PingPongBitmap(created, false)
}

/** Stores a freshly created viewport bitmap in the ping-pong slot. */
private fun storeViewportBitmap(state: FrostedBackdropState, created: Bitmap) {
    if (state.viewportUseB) {
        state.viewportBmpA = created
    } else {
        state.viewportBmpB = created
    }
}

/** Requests a pixel copy capture into the placement bitmap. */
private fun requestPixelCopy(
    geometry: PixelCopyGeometry,
    state: FrostedBackdropState,
    placement: PixelCopyPlacement,
) {
    val srcRect = android.graphics.Rect(geometry.left, geometry.top, geometry.right, geometry.bottom)
    runCatching {
        android.view.PixelCopy.request(
            geometry.window,
            srcRect,
            placement.bitmap,
            { result -> applyPixelCopyResult(result, state, placement) },
            pixelCopyMainHandler,
        )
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
 * Performs the capture web view snapshot operation.
 */
public fun captureWebViewSnapshot(
    webView: WebView,
    state: FrostedBackdropState,
    rootTopY: Float = 0f,
    bottomStripOnlyPx: Int? = null,
) {
    val geometry = snapshotGeometry(webView, bottomStripOnlyPx, rootTopY) ?: return
    runCatching {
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

/**
 * Records pure Compose UI into a shared [GraphicsLayer] so floating frosted-glass surfaces
 * can sample and GPU-blur the real pixels directly beneath them (strictly clipped to each surface).
 */
public fun Modifier.frostedBackdropSource(state: FrostedBackdropState): Modifier =
    this
        .onPlaced { coords ->
            state.sourceOriginInRoot = coords.positionInRoot()
        }.drawWithContent {
            if (!state.isBlurEnabled) {
                drawContent()
            } else {
                state.captureTick
                if (size.width > 0f && size.height > 0f) {
                    state.graphicsLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(state.graphicsLayer)
                } else {
                    drawContent()
                }
            }
        }

private val cachedFrostNoiseBitmap: ImageBitmap by lazy {
    val size = NOISE_SIZE_PX
    val pixels = IntArray(size * size)
    val rng = Random(NOISE_SEED)
    for (i in pixels.indices) {
        val v = rng.nextInt(NOISE_VALUE_MIN, NOISE_VALUE_MAX)
        val a = rng.nextInt(0, NOISE_ALPHA_MAX)
        pixels[i] = (a shl ALPHA_SHIFT) or (v shl RED_SHIFT) or (v shl GREEN_SHIFT) or v
    }
    Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
}

/**
 * Creates and caches a hardware-accelerated GPU blur [RenderEffect] backed by Android's
 * native `RenderEffect.createBlurEffect` (API 31+), avoiding per-frame allocations during
 * bottom sheet expansion, drag, and morph animations.
 */
@Composable
public fun rememberHardwareBlurRenderEffect(blurRadius: Dp): RenderEffect? {
    val density = LocalDensity.current
    val blurPx =
        remember(blurRadius, density) {
            with(density) { blurRadius.toPx().coerceAtLeast(0f) }
        }
    return remember(blurPx) {
        if (blurPx > 0f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AndroidRenderEffect
                .createBlurEffect(
                    blurPx,
                    blurPx,
                    AndroidShader.TileMode.CLAMP,
                ).asComposeRenderEffect()
        } else {
            null
        }
    }
}

/**
 * Flat `#20242A` real-time frosted glass backdrop (no gradients) driven by a hardware-accelerated
 * `renderEffect` blur filter on a single persistent [Canvas] layer:
 * 1. Strictly clipped to this container's bounds (never blurs the rest of the screen).
 * 2. Reads origin coordinates only inside the draw phase so expansion/drag animations never
 *    trigger recomposition.
 * 3. Uses one persistent GPU blur node (avoiding layer teardown/recreation or triple-nested
 *    offscreen FBO allocations during morph animations).
 *
 * K-01: when [blurEnabled] is false the 30dp/26dp GPU blur stays off and the solid
 * [fallbackTintColor] is shown instead (e.g. while the hosting panel's size animates
 * every frame during a morph/drag). The [blurRadius] default is untouched — only the
 * timing of when blur runs changes.
 */
@Composable
public fun FrostedGlassBackdrop(
    tintColor: Color = Color(COLOR_ARGB),
    modifier: Modifier = Modifier,
    blurRadius: Dp = 26.dp,
    fallbackTintColor: Color = NoxPalette.GlassFrostedSheet,
    noiseAlpha: Float = DEFAULT_NOISE_ALPHA,
    preferFullViewport: Boolean = false,
    blurEnabled: Boolean = true,
) {
    val backdrop = LocalFrostedBackdropState.current
    val style = backdrop?.backdropStyle ?: BACKDROP_STYLE_SOLID_LABEL
    if (style != "Blur" || !blurEnabled) {
        FrostedGlassSolidBackdrop(modifier, tintColor, fallbackTintColor)
        return
    }
    val input =
        FrostedBlurInput(
            backdrop = backdrop,
            preferFullViewport = preferFullViewport,
            tintColor = tintColor,
            fallbackTintColor = fallbackTintColor,
            noiseAlpha = noiseAlpha,
            blurRadius = blurRadius,
        )
    FrostedGlassBlurBox(modifier, input)
}

/** The blurred frosted glass backdrop inputs. */
private data class FrostedBlurInput(
    /** The backdrop state. */
    val backdrop: FrostedBackdropState?,
    /** Whether the full viewport is preferred. */
    val preferFullViewport: Boolean,
    /** The tint color. */
    val tintColor: Color,
    /** The fallback tint color. */
    val fallbackTintColor: Color,
    /** The noise alpha. */
    val noiseAlpha: Float,
    /** The blur radius. */
    val blurRadius: Dp,
)

/** The frosted glass overlay tint. */
private data class FrostedOverlayTint(
    /** The tint color. */
    val tintColor: Color,
    /** The fallback tint color. */
    val fallbackTintColor: Color,
    /** The noise brush. */
    val noiseBrush: ShaderBrush,
    /** The noise alpha. */
    val noiseAlpha: Float,
)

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

/** Displays the solid frosted glass backdrop shown while blur is disabled. */
@Composable
private fun FrostedGlassSolidBackdrop(
    modifier: Modifier,
    tintColor: Color,
    fallbackTintColor: Color,
) {
    val style = LocalFrostedBackdropState.current?.backdropStyle ?: BACKDROP_STYLE_SOLID_LABEL
    val color = solidBackdropColor(style, tintColor, fallbackTintColor)
    // Blur disabled: render flat Solid (#20242A opaque) or Transparan (flat translucent tint),
    // or the solid fallbackTintColor while blur is temporarily gated (K-01) —
    // all with zero GPU RenderEffect or offscreen buffer overhead.
    Box(modifier = modifier.fillMaxSize().drawBehind { drawRect(color) })
}

/** Returns the solid backdrop color for a backdrop style. */
private fun solidBackdropColor(
    style: String,
    tintColor: Color,
    fallbackTintColor: Color,
): Color =
    when {
        style == "Transparan" -> tintColor
        style != "Blur" -> Color(OPAQUE_BACKING_COLOR_ARGB)
        else -> fallbackTintColor
    }

/** Displays the blurred frosted glass backdrop. */
@Composable
private fun FrostedGlassBlurBox(modifier: Modifier, input: FrostedBlurInput) {
    val targetOriginState = remember { mutableStateOf(Offset.Zero) }
    val noiseBrush = remember { ShaderBrush(ImageShader(cachedFrostNoiseBitmap, TileMode.Repeated, TileMode.Repeated)) }
    val cachedBlurEffect = rememberHardwareBlurRenderEffect(input.blurRadius * BLUR_EFFECT_SCALE)
    val hasBlurSource = hasFrostBlurSource(input.backdrop, input.preferFullViewport)
    val tint = FrostedOverlayTint(input.tintColor, input.fallbackTintColor, noiseBrush, input.noiseAlpha)
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .clipToBounds()
                .onPlaced { coords ->
                    val next = coords.positionInRoot()
                    if (targetOriginState.value != next) {
                        targetOriginState.value = next
                    }
                }.frostedGlassOverlay(tint, hasBlurSource),
    ) {
        FrostedBlurCanvas(input, targetOriginState, cachedBlurEffect)
    }
}

/** Returns whether a blur source is available for the frosted backdrop. */
private fun hasFrostBlurSource(backdrop: FrostedBackdropState?, preferFullViewport: Boolean): Boolean {
    val hasViewport = backdrop?.webViewViewportBitmap != null && backdrop.webViewViewportWidthPx > 0f
    val hasStrip = !preferFullViewport && backdrop?.webViewStripBitmap != null && backdrop.webViewStripWidthPx > 0f
    return backdrop != null && (backdrop.useGraphicsLayer || hasViewport || hasStrip)
}

/** Adds the frosted glass tint and noise overlay. */
private fun Modifier.frostedGlassOverlay(tint: FrostedOverlayTint, hasBlurSource: Boolean): Modifier =
    this.drawWithContent {
        drawContent()
        drawRect(
            if (hasBlurSource) {
                tint.tintColor
            } else {
                tint.fallbackTintColor
            },
        )
        if (tint.noiseAlpha > 0f) {
            drawRect(brush = tint.noiseBrush, alpha = tint.noiseAlpha)
        }
    }

/** Displays the downscaled hardware blurred frosted glass canvas. */
@Composable
private fun FrostedBlurCanvas(
    input: FrostedBlurInput,
    targetOriginState: State<Offset>,
    cachedBlurEffect: RenderEffect?,
) {
    Canvas(
        modifier =
            Modifier
                .fillMaxSize()
                .frostBlurDownscaleLayout()
                .frostBlurEffect(cachedBlurEffect),
    ) {
        scale(scaleX = 0.25f, scaleY = 0.25f, pivot = Offset.Zero) {
            drawFrostBlurContent(input, targetOriginState)
        }
    }
}

/** Lays out the frosted blur canvas at quarter size. */
private fun Modifier.frostBlurDownscaleLayout(): Modifier =
    this.layout { measurable, constraints ->
        val fullW = constraints.maxWidth.coerceAtLeast(1)
        val fullH = constraints.maxHeight.coerceAtLeast(1)
        val downW = ((fullW + DOWNSCALE_FACTOR - 1) / DOWNSCALE_FACTOR).coerceAtLeast(1)
        val downH = ((fullH + DOWNSCALE_FACTOR - 1) / DOWNSCALE_FACTOR).coerceAtLeast(1)
        val placeable = measurable.measure(Constraints.fixed(downW, downH))
        layout(fullW, fullH) {
            placeable.placeRelative(0, 0)
        }
    }

/** Applies the frosted blur render effect. */
private fun Modifier.frostBlurEffect(cachedBlurEffect: RenderEffect?): Modifier =
    this.graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
        renderEffect = cachedBlurEffect
        scaleX = UPSCALE_FACTOR
        scaleY = UPSCALE_FACTOR
        transformOrigin = TransformOrigin(0f, 0f)
    }

/** Draws the frosted blur content into the downscaled canvas. */
private fun DrawScope.drawFrostBlurContent(input: FrostedBlurInput, targetOriginState: State<Offset>) {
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
