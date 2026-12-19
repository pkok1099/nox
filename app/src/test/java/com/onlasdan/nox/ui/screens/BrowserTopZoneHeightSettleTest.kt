package com.onlasdan.nox.ui.screens

import androidx.compose.runtime.mutableIntStateOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Regression tests for [settleTopZoneHeight]: a shrinking top zone must
 * publish its new height immediately so the WebView offset follows the
 * closing chrome without a blank band, while small growth still waits for
 * the measured height to settle.
 */
@OptIn(ExperimentalCoroutinesApi::class)
public class BrowserTopZoneHeightSettleTest {
    /**
     * Reproduces the B-03 case: published 800 then pending 560 must publish
     * 560 on the next frame, with no extra 120 ms settle delay.
     */
    @Test
    public fun `large shrink publishes immediately without settle delay`(): TestResult =
        runTest {
            val heights = MutableStateFlow(800)
            val published = mutableIntStateOf(800)
            backgroundScope.launch { settleTopZoneHeight(heights, published) }
            runCurrent()

            heights.value = 560
            runCurrent()

            assertEquals(560, published.intValue)
            assertEquals(0L, testScheduler.currentTime)
        }

    /**
     * A shrink step smaller than the jump threshold (as seen on each frame
     * of a closing animation) also publishes immediately instead of being
     * delayed and re-armed by the next frame.
     */
    @Test
    public fun `small shrink publishes immediately`(): TestResult =
        runTest {
            val heights = MutableStateFlow(800)
            val published = mutableIntStateOf(800)
            backgroundScope.launch { settleTopZoneHeight(heights, published) }
            runCurrent()

            heights.value = 790
            runCurrent()

            assertEquals(790, published.intValue)
            assertEquals(0L, testScheduler.currentTime)
        }

    /**
     * Small growth still waits for the settle delay, so a morphing address
     * bar does not rewrite the page clearance every frame.
     */
    @Test
    public fun `small growth waits for settle delay`(): TestResult =
        runTest {
            val heights = MutableStateFlow(800)
            val published = mutableIntStateOf(800)
            backgroundScope.launch { settleTopZoneHeight(heights, published) }
            runCurrent()

            heights.value = 810
            runCurrent()
            advanceTimeBy(119)
            runCurrent()
            assertEquals(800, published.intValue)

            advanceTimeBy(1)
            runCurrent()
            assertEquals(810, published.intValue)
        }
}
