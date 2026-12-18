package com.onlasdan.nox.ui.screens

import androidx.compose.runtime.MutableIntState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs

/**
 * Delay before a measured top-zone height is published to the WebView.
 */
private const val TOP_ZONE_SETTLE_DELAY_MS = 120L

/**
 * Smallest change of the top-zone height that may move the WebView, in pixels.
 */
private const val TOP_ZONE_HEIGHT_DELTA_PX = 8

/**
 * Growth of the top-zone height, in pixels, that publishes without waiting for the settle delay.
 * A jump this size is a real layout change (home vs. page, toolbars coming back), not morph noise.
 */
private const val TOP_ZONE_HEIGHT_JUMP_PX = 24

/**
 * Applies the top-zone height-settle policy to a stream of measured heights:
 * small growth waits for [TOP_ZONE_SETTLE_DELAY_MS], while shrinking and large
 * growth publish immediately. Kept separate from the Compose effect so the
 * timing behaviour can be unit tested with a test dispatcher.
 */
internal suspend fun settleTopZoneHeight(heights: Flow<Int>, published: MutableIntState) {
    heights.collectLatest { height ->
        val delta = height - published.intValue
        if (abs(delta) >= TOP_ZONE_HEIGHT_DELTA_PX) {
            // Only small growth waits for the value to settle; shrink must reach the WebView at
            // once or the page keeps the old, larger clearance and shows a blank band.
            if (delta > 0 && delta < TOP_ZONE_HEIGHT_JUMP_PX) {
                delay(TOP_ZONE_SETTLE_DELAY_MS)
            }
            published.intValue = height
        }
    }
}
