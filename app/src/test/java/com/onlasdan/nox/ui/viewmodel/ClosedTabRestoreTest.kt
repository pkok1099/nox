package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.ClosedTabSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val LIVE_TAB_ID = 1L
private const val SECOND_TAB_ID = 2L
private const val CLOSED_TAB_ID = 3L
private const val FRESH_TAB_ID = 99L
private const val OUT_OF_RANGE_INDEX = 99
private const val NEGATIVE_INDEX = -1

/** Builds a non-homepage tab for the closed-tab restore tests. */
private fun restoreTab(id: Long, incognito: Boolean = false): BrowserTab =
    BrowserTab(
        id = id,
        title = "Tab $id",
        url = "https://example.com/$id",
        domain = "example.com",
        isHomepage = false,
        isIncognito = incognito,
    )

/** Builds a closed-tab snapshot for [tab] at [index]. */
private fun restoreSnapshot(tab: BrowserTab, index: Int): ClosedTabSnapshot =
    ClosedTabSnapshot(tab = tab, index = index)

/**
 * Tests the pure closed-tab restore: index clamping, id collision and incognito rejection.
 */
public class ClosedTabRestoreTest {
    /** A stale index past the end inserts the restored tab at the end. */
    @Test
    public fun `restoring clamps a too-large index to the list end`() {
        val live = restoreTab(LIVE_TAB_ID)
        val second = restoreTab(SECOND_TAB_ID)
        val closed = restoreTab(CLOSED_TAB_ID)

        val restored =
            restoreClosedTab(
                tabs = listOf(live, second),
                snapshot = restoreSnapshot(closed, OUT_OF_RANGE_INDEX),
                nextId = { FRESH_TAB_ID },
            )

        assertEquals(listOf(live, second, closed), restored?.tabs)
        assertEquals(closed, restored?.tab)
    }

    /** A negative index inserts the restored tab at the start. */
    @Test
    public fun `restoring clamps a negative index to the list start`() {
        val live = restoreTab(LIVE_TAB_ID)
        val second = restoreTab(SECOND_TAB_ID)
        val closed = restoreTab(CLOSED_TAB_ID)

        val restored =
            restoreClosedTab(
                tabs = listOf(live, second),
                snapshot = restoreSnapshot(closed, NEGATIVE_INDEX),
                nextId = { FRESH_TAB_ID },
            )

        assertEquals(listOf(closed, live, second), restored?.tabs)
    }

    /** A snapshot id that is still live gets a fresh id instead of colliding. */
    @Test
    public fun `restoring a snapshot with a live id assigns a fresh id`() {
        val live = restoreTab(LIVE_TAB_ID)
        val closed = restoreTab(LIVE_TAB_ID)

        val restored =
            restoreClosedTab(
                tabs = listOf(live),
                snapshot = restoreSnapshot(closed, 1),
                nextId = { FRESH_TAB_ID },
            )

        assertEquals(FRESH_TAB_ID, restored?.tab?.id)
        assertNotEquals(live.id, restored?.tab?.id)
        assertEquals(listOf(live, closed.copy(id = FRESH_TAB_ID)), restored?.tabs)
        assertEquals(2, restored?.tabs?.size)
    }

    /** Incognito snapshots are rejected and never enter the tab list. */
    @Test
    public fun `restoring an incognito snapshot is rejected`() {
        val closed = restoreTab(CLOSED_TAB_ID, incognito = true)

        val restored =
            restoreClosedTab(
                tabs = emptyList(),
                snapshot = restoreSnapshot(closed, 0),
                nextId = { FRESH_TAB_ID },
            )

        assertNull(restored)
    }
}
