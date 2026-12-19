package com.onlasdan.nox

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests the tracker that protects external activities from clearing on exit.
 */
public class ExternalLaunchTrackerTest {
    /** A marked external launch is captured at pause and consumed once at stop. */
    @Test
    public fun `marked external launch is captured at pause and consumed once`() {
        val tracker = ExternalLaunchTracker(clock = { 0L })

        tracker.markExternalLaunch()
        tracker.onPause()

        assertTrue(tracker.consumeOnStop())
        assertFalse(tracker.consumeOnStop())
    }

    /** A stop without any external launch is not treated as external. */
    @Test
    public fun `stop without a launch is not external`() {
        val tracker = ExternalLaunchTracker(clock = { 0L })

        tracker.onPause()

        assertFalse(tracker.consumeOnStop())
    }

    /** A marker that is not followed by a pause within the window expires. */
    @Test
    public fun `stale marker expires before pause`() {
        var now = 0L
        val tracker = ExternalLaunchTracker(clock = { now })

        tracker.markExternalLaunch()
        now = EXTERNAL_LAUNCH_WINDOW_MS + 1L
        tracker.onPause()

        assertFalse(tracker.consumeOnStop())
    }

    /** Starting or resuming clears both pending and captured markers. */
    @Test
    public fun `start and resume reset markers`() {
        val tracker = ExternalLaunchTracker(clock = { 0L })

        tracker.markExternalLaunch()
        tracker.onPause()
        tracker.onStart()
        assertFalse(tracker.consumeOnStop())

        tracker.markExternalLaunch()
        tracker.onPause()
        tracker.onResume()
        assertFalse(tracker.consumeOnStop())

        tracker.markExternalLaunch()
        tracker.cancelExternalLaunch()
        tracker.onPause()
        assertFalse(tracker.consumeOnStop())
    }
}
