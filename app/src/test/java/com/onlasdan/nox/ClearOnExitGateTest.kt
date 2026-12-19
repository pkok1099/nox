package com.onlasdan.nox

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests the lifecycle gate that decides when clearing on exit must run.
 */
public class ClearOnExitGateTest {
    /** Builds stop inputs with only the named signals turned on. */
    private fun inputs(
        enabled: Boolean = true,
        userLeft: Boolean = false,
        isFinishing: Boolean = false,
        isChangingConfigurations: Boolean = false,
        externalLaunch: Boolean = false,
    ): ClearOnExitInputs =
        ClearOnExitInputs(
            enabled = enabled,
            userLeft = userLeft,
            isFinishing = isFinishing,
            isChangingConfigurations = isChangingConfigurations,
            externalLaunch = externalLaunch,
        )

    /** Disabled setting never clears, even for a user leave or a finishing activity. */
    @Test
    public fun `disabled setting does not clear`() {
        val gate = ClearOnExitGate()

        assertFalse(gate.onStop(inputs(enabled = false, userLeft = true)))
        assertFalse(gate.onStop(inputs(enabled = false, isFinishing = true)))
    }

    /** An enabled setting clears exactly once when the user leaves the app. */
    @Test
    public fun `enabled setting clears once on user leave`() {
        val gate = ClearOnExitGate()

        assertTrue(gate.onStop(inputs(userLeft = true)))
        assertFalse(gate.onStop(inputs(userLeft = true)))
    }

    /** Finishing through back exit clears exactly once even without a leave hint. */
    @Test
    public fun `finishing activity clears once`() {
        val gate = ClearOnExitGate()

        assertTrue(gate.onStop(inputs(isFinishing = true)))
        assertFalse(gate.onStop(inputs(isFinishing = true)))
    }

    /** A configuration change stop is transient and never clears. */
    @Test
    public fun `configuration change does not clear`() {
        val gate = ClearOnExitGate()

        assertFalse(gate.onStop(inputs(userLeft = true, isChangingConfigurations = true)))
        assertFalse(gate.onStop(inputs(isFinishing = true, isChangingConfigurations = true)))
    }

    /** An external launch guard suppresses clearing for the whole external flow. */
    @Test
    public fun `external launch does not clear`() {
        val gate = ClearOnExitGate()

        assertFalse(gate.onStop(inputs(userLeft = true, externalLaunch = true)))
        assertFalse(gate.onStop(inputs(isFinishing = true, externalLaunch = true)))
        gate.onStart()
        assertTrue(gate.onStop(inputs(userLeft = true)))
    }

    /** Repeated stops without a new start still count as the same exit. */
    @Test
    public fun `repeated stop without start clears once`() {
        val gate = ClearOnExitGate()

        assertTrue(gate.onStop(inputs(userLeft = true)))
        assertFalse(gate.onStop(inputs(userLeft = true)))
        assertFalse(gate.onStop(inputs(userLeft = true)))
    }

    /** Starting or resuming after a clear allows the next exit to clear again. */
    @Test
    public fun `start then leave again clears again`() {
        val gate = ClearOnExitGate()

        assertTrue(gate.onStop(inputs(userLeft = true)))
        gate.onStart()
        assertTrue(gate.onStop(inputs(userLeft = true)))
        gate.onResume()
        assertTrue(gate.onStop(inputs(userLeft = true)))
    }

    /** A screen-off or system interruption stop without a leave hint never clears. */
    @Test
    public fun `system interruption without user leave does not clear`() {
        val gate = ClearOnExitGate()

        assertFalse(gate.onStop(inputs()))
        assertFalse(gate.onStop(inputs()))
    }
}
