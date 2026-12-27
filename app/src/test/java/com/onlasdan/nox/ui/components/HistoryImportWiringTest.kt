package com.onlasdan.nox.ui.components

import android.net.Uri
import com.onlasdan.nox.ui.screens.BrowserScreenActions
import com.onlasdan.nox.ui.state.ExtendedFeaturesActions
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

/**
 * Tests that history import stays hidden until a call site wires it, and that the sheet and
 * sidebar action builders forward the wired callback unchanged.
 */
public class HistoryImportWiringTest {
    /** A browser screen without wiring offers no history import. */
    @Test
    public fun `browser screen actions keep history import unset by default`() {
        val actions = BrowserScreenActions()

        assertNull(actions.onImportHistoryUri)
        assertNull(actions.onExportHistoryJsonUri)
        assertNull(actions.onExportHistoryCsvUri)
    }

    /** A morph sheet without wiring offers no history import. */
    @Test
    public fun `morph sheet actions keep history import unset by default`() {
        val actions = MorphSheetContentActions()

        assertNull(actions.onImportHistoryUri)
    }

    /** A drawer without wiring offers no history import. */
    @Test
    public fun `drawer callbacks keep history import unset by default`() {
        val callbacks =
            DrawerSheetCallbacks(
                onSelectTab = {},
                onCloseTab = {},
                onNewTab = {},
                onToggleIncognitoMode = {},
                onOpenHistoryUrl = { _, _ -> },
                onDeleteHistoryItem = {},
                onClearAllHistory = {},
                onCloseDrawer = {},
            )

        assertNull(callbacks.onImportHistoryUri)
    }

    /** The full sheet action builder carries the history import callback unchanged. */
    @Test
    public fun `sheet action builder forwards history import callback`() {
        val callback: (Uri) -> Unit = {}
        val actions = BrowserScreenActions(onImportHistoryUri = callback)

        val built = buildSheetContentActions(actions, ExtendedFeaturesActions())

        assertSame(callback, built.onImportHistoryUri)
    }

    /** The data action group forwards the history import callback on its own. */
    @Test
    public fun `data action group forwards history import callback`() {
        val callback: (Uri) -> Unit = {}
        val actions = BrowserScreenActions(onImportHistoryUri = callback)

        val built = withDataActions1(MorphSheetContentActions(), actions)

        assertSame(callback, built.onImportHistoryUri)
    }
}
