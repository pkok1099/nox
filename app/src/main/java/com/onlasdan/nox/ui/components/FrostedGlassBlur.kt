package com.onlasdan.nox.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import kotlin.random.Random

private const val NOISE_SIZE_PX = 64

private const val NOISE_SEED = 4207

private const val NOISE_VALUE_MIN = 90

private const val NOISE_VALUE_MAX = 160

private const val NOISE_ALPHA_MAX = 256

private const val ALPHA_SHIFT = 24

private const val RED_SHIFT = 16

private const val GREEN_SHIFT = 8

private const val BLUR_EFFECT_SCALE = 0.25f

private const val DOWNSCALE_FACTOR = 4

internal const val UPSCALE_FACTOR = 4f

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

/** The blurred frosted glass backdrop inputs. */
internal data class FrostedBlurInput(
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

/** Displays the blurred frosted glass backdrop. */
@Composable
internal fun FrostedGlassBlurBox(modifier: Modifier, input: FrostedBlurInput) {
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
