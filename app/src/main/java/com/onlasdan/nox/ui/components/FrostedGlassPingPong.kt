package com.onlasdan.nox.ui.components

import android.graphics.Bitmap
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.createBitmap

internal const val SNAPSHOT_SCALE = 0.125f

internal const val MIN_SNAPSHOT_WIDTH_PX = 16

internal const val MIN_SNAPSHOT_HEIGHT_PX = 8

/**
 * Reuses the ping-pong viewport bitmap for the given size, creating a fresh one when needed.
 * @param state the frosted backdrop state holding the ping-pong bitmaps.
 * @param width the bitmap width.
 * @param height the bitmap height.
 * @return the bitmap to capture into.
 */
internal fun acquirePingPongBitmap(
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

/** The result of reusing or creating a ping-pong bitmap. */
internal data class PingPongBitmap(
    /** The bitmap to use. */
    val bitmap: Bitmap,
    /** Whether an existing bitmap was reused. */
    val reused: Boolean,
)

/** Reuses a ping-pong bitmap when its size still matches, otherwise creates a fresh one. */
internal fun reusePingPongBitmap(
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
    val created = createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888).also(onCreated)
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
