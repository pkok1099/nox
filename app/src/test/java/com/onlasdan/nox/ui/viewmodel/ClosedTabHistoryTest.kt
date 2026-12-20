package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.ClosedTabSnapshot
import org.junit.Assert.assertEquals
import org.junit.Test

private const val CAP_EXPECTED = 10
private const val OLDER_TAB_ID = 1L
private const val CLOSING_TAB_ID = 2L
private const val FIRST_TAB_ID = 3L
private const val SECOND_TAB_ID = 4L

/** Builds a non-homepage tab for the closed-tab history tests. */
private fun closedTab(id: Long, incognito: Boolean = false): BrowserTab =
    BrowserTab(
        id = id,
        title = "Tab $id",
        url = "https://example.com/$id",
        domain = "example.com",
        isHomepage = false,
        isIncognito = incognito,
    )

/** Builds a closed-tab snapshot for [tab] at [index]. */
private fun closedSnapshot(tab: BrowserTab, index: Int): ClosedTabSnapshot = ClosedTabSnapshot(tab = tab, index = index)

/**
 * Tests the pure recently closed tab list: recording, ordering, cap and taking.
 */
public class ClosedTabHistoryTest {
    /** A single close prepends the newest snapshot. */
    @Test
    public fun `closing a normal tab prepends the newest snapshot`() {
        val older = closedSnapshot(closedTab(OLDER_TAB_ID), index = 0)
        val closing = closedTab(CLOSING_TAB_ID)

        val result = addClosedTab(current = listOf(older), target = closing, index = 1)

        assertEquals(listOf(closedSnapshot(closing, 1), older), result)
    }

    /** Close-all keeps every normal tab in original order ahead of older snapshots. */
    @Test
    public fun `closing all tabs records them in original order ahead of older entries`() {
        val older = closedSnapshot(closedTab(OLDER_TAB_ID), index = 0)
        val first = closedTab(FIRST_TAB_ID)
        val second = closedTab(SECOND_TAB_ID)

        val result = addClosedTabs(current = listOf(older), tabs = listOf(first, second))

        assertEquals(
            listOf(closedSnapshot(first, 0), closedSnapshot(second, 1), older),
            result,
        )
    }

    /** The list never grows past the ten-snapshot cap, keeping the newest entries. */
    @Test
    public fun `recently closed list keeps at most ten newest snapshots`() {
        var result = emptyList<ClosedTabSnapshot>()

        repeat(CAP_EXPECTED + 2) { index ->
            val id = index + 1L
            result = addClosedTab(result, closedTab(id), index)
        }

        assertEquals(CAP_EXPECTED, MAX_RECENTLY_CLOSED_TABS)
        assertEquals(CAP_EXPECTED, result.size)
        assertEquals(CAP_EXPECTED + 2L, result.first().tab.id)
        assertEquals(3L, result.last().tab.id)
    }

    /** Closing an incognito tab never adds it and removes stray incognito snapshots. */
    @Test
    public fun `closing an incognito tab is ignored and purges incognito snapshots`() {
        val normal = closedSnapshot(closedTab(OLDER_TAB_ID), index = 0)
        val stray = closedSnapshot(closedTab(CLOSING_TAB_ID, incognito = true), index = 1)

        val result =
            addClosedTab(
                current = listOf(normal, stray),
                target = closedTab(FIRST_TAB_ID, incognito = true),
                index = 2,
            )

        assertEquals(listOf(normal), result)
    }

    /** Close-all records normal tabs only and skips incognito members. */
    @Test
    public fun `closing all tabs skips incognito tabs`() {
        val older = closedSnapshot(closedTab(OLDER_TAB_ID), index = 0)
        val normal = closedTab(FIRST_TAB_ID)
        val incognito = closedTab(SECOND_TAB_ID, incognito = true)

        val result = addClosedTabs(listOf(older), listOf(normal, incognito))

        assertEquals(listOf(closedSnapshot(normal, 0), older), result)
    }

    /** Taking the newest snapshot removes it from the list. */
    @Test
    public fun `taking the newest closed tab removes it from the list`() {
        val newest = closedSnapshot(closedTab(OLDER_TAB_ID), index = 0)
        val older = closedSnapshot(closedTab(CLOSING_TAB_ID), index = 1)

        val selection = takeNewestClosedTab(listOf(newest, older))

        assertEquals(newest, selection?.snapshot)
        assertEquals(listOf(older), selection?.remaining)
    }

    /** Taking by id removes only that snapshot and preserves the remaining order. */
    @Test
    public fun `taking a closed tab by id removes only that item`() {
        val first = closedSnapshot(closedTab(OLDER_TAB_ID), index = 0)
        val second = closedSnapshot(closedTab(CLOSING_TAB_ID), index = 1)
        val third = closedSnapshot(closedTab(FIRST_TAB_ID), index = 2)

        val selection = takeClosedTab(listOf(first, second, third), second.tab.id)

        assertEquals(second, selection?.snapshot)
        assertEquals(listOf(first, third), selection?.remaining)
    }

    /** Taking from an empty list returns null so restore paths can exit safely. */
    @Test
    public fun `taking from an empty list returns null`() {
        assertEquals(null, takeNewestClosedTab(emptyList()))
        assertEquals(null, takeClosedTab(emptyList(), OLDER_TAB_ID))
    }
}
