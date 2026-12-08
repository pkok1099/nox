package com.onlasdan.nox.ui.components

import android.graphics.Bitmap
import android.os.Build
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.theme.NoxPalette
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader as AndroidShader
import androidx.compose.runtime.mutableFloatStateOf

/** Duplicated string literals extracted as constants. */
private const val BACKDROP_STYLE_SOLID_LABEL = "Solid"

internal const val OPAQUE_BACKING_COLOR_ARGB: Long = 0xFF0A0B0D

private const val COLOR_ARGB: Long = 0x800B0C0E

private const val DEFAULT_NOISE_ALPHA = 0.015f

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
    public var webViewViewportLeftInRoot: Float by mutableFloatStateOf(0f)

    /**
     * The web view viewport top in root.
     */
    public var webViewViewportTopInRoot: Float by mutableFloatStateOf(0f)

    /**
     * The web view viewport width px.
     */
    public var webViewViewportWidthPx: Float by mutableFloatStateOf(0f)

    /**
     * The web view viewport height px.
     */
    public var webViewViewportHeightPx: Float by mutableFloatStateOf(0f)

    /**
     * The web view strip bitmap.
     */
    public var webViewStripBitmap: ImageBitmap? by mutableStateOf<ImageBitmap?>(null)

    /**
     * The web view strip left in root.
     */
    public var webViewStripLeftInRoot: Float by mutableFloatStateOf(0f)

    /**
     * The web view strip top in root.
     */
    public var webViewStripTopInRoot: Float by mutableFloatStateOf(0f)

    /**
     * The web view strip width px.
     */
    public var webViewStripWidthPx: Float by mutableFloatStateOf(0f)

    /**
     * The web view strip height px.
     */
    public var webViewStripHeightPx: Float by mutableFloatStateOf(0f)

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
    modifier: Modifier = Modifier,
    tintColor: Color = Color(COLOR_ARGB),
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
