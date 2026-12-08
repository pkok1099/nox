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

@Stable
/**
 * The frosted backdrop state.
 */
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

    /** Backdrop rendering mode: "Blur" (frosted glass), "Solid" (opaque flat), or "Transparan" (flat tint, no blur). */
    public var backdropStyle: String by mutableStateOf("Solid")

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

@Composable
/**
 * Returns the remember frosted backdrop state.
 * @return the frosted backdrop state.
 */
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
    if (!webView.isAttachedToWindow) {
        return
    }
    val w = webView.width
    val h = webView.height
    if (w <= 0 || h <= 0) {
        return
    }
    val window = findActivityWindow(webView.context) ?: return
    val decor = window.decorView
    if (decor.width <= 0 || decor.height <= 0) {
        return
    }

    val loc = IntArray(2)
    webView.getLocationInWindow(loc)
    val left = loc[0].coerceIn(0, decor.width - 1)
    val top = loc[1].coerceIn(0, decor.height - 1)
    val right = (loc[0] + w).coerceIn(left + 1, decor.width)
    val bottom = (loc[1] + h).coerceIn(top + 1, decor.height)
    if (right <= left || bottom <= top) {
        return
    }

    val scale = SNAPSHOT_SCALE
    val bmpW = ((right - left) * scale).roundToInt().coerceAtLeast(MIN_SNAPSHOT_WIDTH_PX)
    val bmpH = ((bottom - top) * scale).roundToInt().coerceAtLeast(MIN_SNAPSHOT_HEIGHT_PX)

    val existing =
        if (state.viewportUseB) {
            state.viewportBmpA
        } else {
            state.viewportBmpB
        }
    val bmp =
        if (existing != null && !existing.isRecycled && existing.width == bmpW && existing.height == bmpH) {
            existing
        } else {
            if (existing != null && !existing.isRecycled) {
                existing.recycle()
            }
            Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888).also { created ->
                if (state.viewportUseB) {
                    state.viewportBmpA = created
                } else {
                    state.viewportBmpB = created
                }
            }
        }
    state.viewportUseB = !state.viewportUseB

    val srcRect = android.graphics.Rect(left, top, right, bottom)
    val captureLeft = left.toFloat()
    val captureTop = top.toFloat() - rootTopY
    val captureWidth = (right - left).toFloat()
    val captureHeight = (bottom - top).toFloat()

    runCatching {
        android.view.PixelCopy.request(
            window,
            srcRect,
            bmp,
            { result ->
                if (result == android.view.PixelCopy.SUCCESS && !bmp.isRecycled) {
                    bmp.prepareToDraw()
                    state.webViewViewportLeftInRoot = captureLeft
                    state.webViewViewportTopInRoot = captureTop
                    state.webViewViewportWidthPx = captureWidth
                    state.webViewViewportHeightPx = captureHeight
                    state.webViewViewportBitmap = bmp.asImageBitmap()
                    state.webViewStripBitmap = null
                }
            },
            pixelCopyMainHandler,
        )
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
    val w = webView.width
    val h = webView.height
    if (w <= 0 || h <= 0) {
        return
    }

    val isStrip = bottomStripOnlyPx != null && bottomStripOnlyPx in 1 until h
    val captureH =
        if (isStrip) {
            bottomStripOnlyPx!!
        } else {
            h
        }
    val topOffsetInWebView = (h - captureH).coerceAtLeast(0)
    val scale = SNAPSHOT_SCALE
    val bmpW = (w * scale).roundToInt().coerceAtLeast(MIN_SNAPSHOT_WIDTH_PX)
    val bmpH = (captureH * scale).roundToInt().coerceAtLeast(MIN_SNAPSHOT_HEIGHT_PX)

    runCatching {
        // Double-buffer ping-pong so we never mutate/erase a Bitmap while Compose RenderThread is drawing it
        val existing =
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
        val bmp =
            if (existing != null && !existing.isRecycled && existing.width == bmpW && existing.height == bmpH) {
                existing.eraseColor(android.graphics.Color.TRANSPARENT)
                existing
            } else {
                if (existing != null && !existing.isRecycled) {
                    existing.recycle()
                }
                Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888).also { created ->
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
            }
        if (isStrip) {
            state.stripUseB = !state.stripUseB
        } else {
            state.viewportUseB = !state.viewportUseB
        }
        val canvas = AndroidCanvas(bmp)
        // Use exact ratio matching dstSize (w x captureH) so 1/8 rounding never shifts/jitters blur
        canvas.scale(bmpW.toFloat() / w.toFloat(), bmpH.toFloat() / captureH.toFloat())
        canvas.translate(
            -webView.scrollX.toFloat(),
            -(webView.scrollY + topOffsetInWebView).toFloat(),
        )
        webView.draw(canvas)

        val loc = IntArray(2)
        webView.getLocationInWindow(loc)
        val left = loc[0].toFloat()
        val top = (loc[1].toFloat() - rootTopY) + topOffsetInWebView.toFloat()
        bmp.prepareToDraw()
        val imageBmp = bmp.asImageBitmap()

        if (isStrip) {
            state.webViewStripLeftInRoot = left
            state.webViewStripTopInRoot = top
            state.webViewStripWidthPx = w.toFloat()
            state.webViewStripHeightPx = captureH.toFloat()
            state.webViewStripBitmap = imageBmp
        } else {
            state.webViewViewportLeftInRoot = left
            state.webViewViewportTopInRoot = top
            state.webViewViewportWidthPx = w.toFloat()
            state.webViewViewportHeightPx = captureH.toFloat()
            state.webViewViewportBitmap = imageBmp
            // Also keep strip in sync with full viewport when scroll settles
            state.webViewStripBitmap = null
        }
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
                return@drawWithContent
            }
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
 */
@Composable
public fun FrostedGlassBackdrop(
    tintColor: Color = Color(COLOR_ARGB),
    modifier: Modifier = Modifier,
    blurRadius: Dp = 26.dp,
    fallbackTintColor: Color = NoxPalette.GlassFrostedSheet,
    noiseAlpha: Float = DEFAULT_NOISE_ALPHA,
    preferFullViewport: Boolean = false,
    // K-01: when false the 30dp/26dp GPU blur stays off and the solid
    // fallbackTintColor is shown instead (e.g. while the hosting panel's size
    // animates every frame during a morph/drag). The blurRadius default is
    // untouched — only the timing of when blur runs changes.
    blurEnabled: Boolean = true,
) {
    val backdrop = LocalFrostedBackdropState.current
    val style = backdrop?.backdropStyle ?: "Solid"
    val opaqueBackingColor =
        remember(tintColor) {
            Color(OPAQUE_BACKING_COLOR_ARGB)
        }

    if (style != "Blur" || !blurEnabled) {
        // Blur disabled: render flat Solid (#20242A opaque) or Transparan (flat translucent tint),
        // or the solid fallbackTintColor while blur is temporarily gated (K-01) —
        // all with zero GPU RenderEffect or offscreen buffer overhead.
        Box(
            modifier =
                modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRect(
                            when {
                                style == "Transparan" -> tintColor
                                style != "Blur" -> opaqueBackingColor
                                else -> fallbackTintColor
                            },
                        )
                    },
        )
        return
    }

    // Stored as a State object read ONLY in draw scope so position updates during
    // sheet expansion/drag never recompose this composable.
    val targetOriginState = remember { mutableStateOf(Offset.Zero) }
    val noiseBrush =
        remember {
            ShaderBrush(ImageShader(cachedFrostNoiseBitmap, TileMode.Repeated, TileMode.Repeated))
        }
    val cachedBlurEffect = rememberHardwareBlurRenderEffect(blurRadius * BLUR_EFFECT_SCALE)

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
                }.drawWithContent {
                    drawContent()
                    val hasBlurSource =
                        backdrop != null &&
                            (
                                backdrop.useGraphicsLayer ||
                                    (backdrop.webViewViewportBitmap != null && backdrop.webViewViewportWidthPx > 0f) ||
                                    (
                                        !preferFullViewport &&
                                            backdrop.webViewStripBitmap != null &&
                                            backdrop.webViewStripWidthPx > 0f
                                    )
                            )
                    drawRect(
                        if (hasBlurSource) {
                            tintColor
                        } else {
                            fallbackTintColor
                        },
                    )
                    if (noiseAlpha > 0f) {
                        drawRect(brush = noiseBrush, alpha = noiseAlpha)
                    }
                },
    ) {
        // Single persistent hardware-accelerated blur layer so the GPU RenderNode and its
        // RenderEffect are never recreated when snapshots update mid-animation.
        Canvas(
            modifier =
                Modifier
                    .fillMaxSize()
                    .layout { measurable, constraints ->
                        val fullW = constraints.maxWidth.coerceAtLeast(1)
                        val fullH = constraints.maxHeight.coerceAtLeast(1)
                        val downW = ((fullW + DOWNSCALE_FACTOR - 1) / DOWNSCALE_FACTOR).coerceAtLeast(1)
                        val downH = ((fullH + DOWNSCALE_FACTOR - 1) / DOWNSCALE_FACTOR).coerceAtLeast(1)
                        val placeable = measurable.measure(Constraints.fixed(downW, downH))
                        layout(fullW, fullH) {
                            placeable.placeRelative(0, 0)
                        }
                    }.graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                        renderEffect = cachedBlurEffect
                        scaleX = UPSCALE_FACTOR
                        scaleY = UPSCALE_FACTOR
                        transformOrigin = TransformOrigin(0f, 0f)
                    },
        ) {
            scale(scaleX = 0.25f, scaleY = 0.25f, pivot = Offset.Zero) {
                // Solid backing prevents transparent top seams when the sheet extends above
                // WebView's top padding during open/expand/close animations.
                drawRect(
                    color = opaqueBackingColor,
                    size =
                        androidx.compose.ui.geometry
                            .Size(size.width * UPSCALE_FACTOR, size.height * UPSCALE_FACTOR),
                )

                if (backdrop == null) {
                    return@scale
                }
                val targetOrigin = targetOriginState.value

                if (backdrop.useGraphicsLayer) {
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
                } else {
                    val useStrip =
                        !preferFullViewport &&
                            backdrop.webViewStripBitmap != null &&
                            backdrop.webViewStripWidthPx > 0f
                    val snapBmp =
                        if (useStrip) {
                            backdrop.webViewStripBitmap
                        } else {
                            backdrop.webViewViewportBitmap
                        }
                    val snapLeft =
                        if (useStrip) {
                            backdrop.webViewStripLeftInRoot
                        } else {
                            backdrop.webViewViewportLeftInRoot
                        }
                    val snapTop =
                        if (useStrip) {
                            backdrop.webViewStripTopInRoot
                        } else {
                            backdrop.webViewViewportTopInRoot
                        }
                    val snapW =
                        if (useStrip) {
                            backdrop.webViewStripWidthPx
                        } else {
                            backdrop.webViewViewportWidthPx
                        }
                    val snapH =
                        if (useStrip) {
                            backdrop.webViewStripHeightPx
                        } else {
                            backdrop.webViewViewportHeightPx
                        }

                    if (snapBmp != null && snapW > 0f && snapH > 0f) {
                        drawImage(
                            image = snapBmp,
                            dstOffset =
                                IntOffset(
                                    x = (snapLeft - targetOrigin.x).roundToInt(),
                                    y = (snapTop - targetOrigin.y).roundToInt(),
                                ),
                            dstSize =
                                IntSize(
                                    width = snapW.roundToInt().coerceAtLeast(1),
                                    height = snapH.roundToInt().coerceAtLeast(1),
                                ),
                            filterQuality = FilterQuality.Medium,
                        )
                    }
                }
            }
        }
    }
}
