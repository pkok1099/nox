package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.model.ClearDataSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests the clear data plan shared by the manual and exit clearing paths.
 */
public class ClearDataPlanTest {
    /** The default selection clears cache and web storage only. */
    @Test
    public fun `default selection clears cache and web storage`() {
        val plan = clearDataPlan(ClearDataSelection())

        assertEquals(
            ClearDataPlan(
                cache = true,
                formData = false,
                webStorage = true,
                cookies = false,
                history = false,
                closedTabs = false,
            ),
            plan,
        )
    }

    /** Every selected field maps to its clear operation. */
    @Test
    public fun `full selection maps every clear operation`() {
        val selection =
            ClearDataSelection(
                cache = true,
                formData = true,
                history = true,
                closedTabs = true,
                webStorage = true,
                cookies = true,
                appCache = true,
            )

        assertEquals(
            ClearDataPlan(
                cache = true,
                formData = true,
                webStorage = true,
                cookies = true,
                history = true,
                closedTabs = true,
            ),
            clearDataPlan(selection),
        )
    }

    /** App cache alone still requests cache clearing, and individual fields stay independent. */
    @Test
    public fun `app cache maps to cache and other fields stay independent`() {
        val plan =
            clearDataPlan(
                ClearDataSelection(
                    cache = false,
                    formData = false,
                    history = true,
                    closedTabs = true,
                    webStorage = false,
                    cookies = true,
                    appCache = true,
                ),
            )

        assertTrue(plan.cache)
        assertFalse(plan.formData)
        assertFalse(plan.webStorage)
        assertTrue(plan.cookies)
        assertTrue(plan.history)
        assertTrue(plan.closedTabs)
    }
}
