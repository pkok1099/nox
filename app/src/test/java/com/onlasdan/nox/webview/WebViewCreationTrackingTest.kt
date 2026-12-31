package com.onlasdan.nox.webview

import com.onlasdan.nox.ui.viewmodel.NextLaunchCleanupWebViewGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * Tests that a WebView creation attempt always pairs its start and finish
 * callbacks, including when either the start callback or the creation block
 * throws, so the manual cache-clear gate cannot leak an in-progress start.
 */
public class WebViewCreationTrackingTest {
    /** A throwing start callback still runs finish and releases a later manual clear. */
    @Test
    public fun `start callback failure still finishes and releases manual gate`() {
        val gate = NextLaunchCleanupWebViewGate()
        var finishCalls = 0

        val failure =
            assertThrows(IllegalStateException::class.java) {
                withWebViewCreationTracking(
                    onCreated = {
                        gate.markWebViewStart()
                        error("start callback failed")
                    },
                    onFinished = {
                        finishCalls++
                        gate.markWebViewStartFinished()
                    },
                ) { error("creation block must not run") }
            }

        assertEquals("start callback failed", failure.message)
        assertEquals(1, finishCalls)
        assertEquals(0, gate.startingCount())
        assertNotNull(gate.claimIfNoStartSince(gate.startSequence()) { true })
    }

    /** A successful start and finish run exactly once around the creation block. */
    @Test
    public fun `normal creation runs start and finish once`() {
        var startCalls = 0
        var finishCalls = 0

        val result =
            withWebViewCreationTracking(
                onCreated = { startCalls++ },
                onFinished = { finishCalls++ },
            ) { "created" }

        assertEquals("created", result)
        assertEquals(1, startCalls)
        assertEquals(1, finishCalls)
    }

    /** A creation failure still runs finish and releases a later manual clear. */
    @Test
    public fun `creation failure still finishes and releases manual gate`() {
        val gate = NextLaunchCleanupWebViewGate()
        var finishCalls = 0

        val failure =
            assertThrows(IllegalStateException::class.java) {
                withWebViewCreationTracking(
                    onCreated = { gate.markWebViewStart() },
                    onFinished = {
                        finishCalls++
                        gate.markWebViewStartFinished()
                    },
                ) { error("create failed") }
            }

        assertEquals("create failed", failure.message)
        assertEquals(1, finishCalls)
        assertEquals(0, gate.startingCount())
        assertNotNull(gate.claimIfNoStartSince(gate.startSequence()) { true })
    }
}
