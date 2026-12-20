package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.ClosedTabSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

private const val CLEAR_TAB_ID = 7L

/** Builds one recently closed snapshot for the clear-data tests. */
private fun clearClosedSnapshot(): ClosedTabSnapshot =
    ClosedTabSnapshot(
        tab =
            BrowserTab(
                id = CLEAR_TAB_ID,
                title = "Tab",
                url = "https://example.com/clear",
                domain = "example.com",
                isHomepage = false,
            ),
        index = 0,
    )

/**
 * Tests how the shared clear-data plan treats the in-memory recently closed list.
 */
public class ClosedTabsClearDataTest {
    /** Selecting closed tabs in manual clear empties the list. */
    @Test
    public fun `closed tabs selection empties the list`() {
        val current = listOf(clearClosedSnapshot())
        val plan = clearDataPlan(ClearDataSelection(closedTabs = true))

        val result = closedTabsAfterClear(current, plan)

        assertTrue(result.isEmpty())
    }

    /** Leaving closed tabs unselected preserves the list. */
    @Test
    public fun `unselected closed tabs are preserved`() {
        val current = listOf(clearClosedSnapshot())
        val plan = clearDataPlan(ClearDataSelection(closedTabs = false))

        val result = closedTabsAfterClear(current, plan)

        assertEquals(current, result)
        assertSame(current, result)
    }

    /** Clear-on-exit reads the stored selection and clears when closed tabs is selected. */
    @Test
    public fun `clear on exit applies the stored closed tabs selection`() {
        val stored = ClearDataSelection(closedTabs = true)
        val current = listOf(clearClosedSnapshot())

        val result = closedTabsAfterClear(current, clearDataPlan(stored))

        assertTrue(result.isEmpty())
    }
}
