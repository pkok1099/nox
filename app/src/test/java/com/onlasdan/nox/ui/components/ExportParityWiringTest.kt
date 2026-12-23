package com.onlasdan.nox.ui.components

import android.net.Uri
import com.onlasdan.nox.ui.screens.BrowserScreenActions
import com.onlasdan.nox.ui.state.ExtendedFeaturesActions
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

/**
 * Tests that history and bookmark export stay hidden until a call site wires them, and that the
 * sheet action builder forwards the wired callbacks without replacing them.
 */
public class ExportParityWiringTest {
    /** A browser screen without wiring offers no history or bookmark export. */
    @Test
    public fun `browser screen actions keep export callbacks unset by default`() {
        val actions = BrowserScreenActions()

        assertNull(actions.onExportHistoryJsonUri)
        assertNull(actions.onExportHistoryCsvUri)
        assertNull(actions.onExportBookmarksHtmlUri)
    }

    /** A morph sheet without wiring offers no history or bookmark export. */
    @Test
    public fun `morph sheet actions keep export callbacks unset by default`() {
        val actions = MorphSheetContentActions()

        assertNull(actions.onExportHistoryJsonUri)
        assertNull(actions.onExportHistoryCsvUri)
        assertNull(actions.onExportBookmarksHtmlUri)
    }

    /** A drawer without wiring offers no history export. */
    @Test
    public fun `drawer callbacks keep history export unset by default`() {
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

        assertNull(callbacks.onExportHistoryJsonUri)
        assertNull(callbacks.onExportHistoryCsvUri)
    }

    /** The full sheet action builder carries history and bookmark export callbacks unchanged. */
    @Test
    public fun `sheet action builder forwards export callbacks`() {
        val json: (Uri) -> Unit = {}
        val csv: (Uri) -> Unit = {}
        val html: (Uri) -> Unit = {}
        val actions =
            BrowserScreenActions(
                onExportHistoryJsonUri = json,
                onExportHistoryCsvUri = csv,
                onExportBookmarksHtmlUri = html,
            )

        val built = buildSheetContentActions(actions, ExtendedFeaturesActions())

        assertSame(json, built.onExportHistoryJsonUri)
        assertSame(csv, built.onExportHistoryCsvUri)
        assertSame(html, built.onExportBookmarksHtmlUri)
    }

    /** The data action group forwards the export callbacks on its own. */
    @Test
    public fun `data action group forwards export callbacks`() {
        val json: (Uri) -> Unit = {}
        val csv: (Uri) -> Unit = {}
        val html: (Uri) -> Unit = {}
        val actions =
            BrowserScreenActions(
                onExportHistoryJsonUri = json,
                onExportHistoryCsvUri = csv,
                onExportBookmarksHtmlUri = html,
            )

        val built = withDataActions1(MorphSheetContentActions(), actions)

        assertSame(json, built.onExportHistoryJsonUri)
        assertSame(csv, built.onExportHistoryCsvUri)
        assertSame(html, built.onExportBookmarksHtmlUri)
    }
}
