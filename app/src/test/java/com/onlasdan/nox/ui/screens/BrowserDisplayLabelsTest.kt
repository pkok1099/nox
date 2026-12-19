package com.onlasdan.nox.ui.screens

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.i18n.AppLanguage
import com.onlasdan.nox.ui.components.contextMenuLabelRes
import com.onlasdan.nox.ui.components.hitTypeLabelRes
import com.onlasdan.nox.ui.components.sheetOptionLabelRes
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.state.sheetTitleRes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Robolectric SDK used to read the localized resources. */
private const val TEST_SDK = 34

/**
 * Verifies menu, context-menu, picker-option, and sheet labels resolve in Indonesian and English.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [TEST_SDK])
public class BrowserDisplayLabelsTest {
    /** Returns the application context used to read localized resources. */
    private fun context(): Context = ApplicationProvider.getApplicationContext<Context>()

    /** Verifies stored menu keys resolve to the Indonesian default and English labels. */
    @Test
    public fun `menu labels resolve in both languages`() {
        val base = context()
        val nightMode = menuLabelRes(key = "Night mode")
        assertNotNull(nightMode)
        assertEquals("Mode malam", AppLanguage.localizedString(base = base, value = "Indonesian", id = nightMode ?: 0))
        assertEquals("Night mode", AppLanguage.localizedString(base = base, value = "English", id = nightMode ?: 0))
        assertEquals("Mode malam", localizedMenuLabel(base = base, language = "Indonesian", key = "Night mode"))
        assertEquals("Night mode", localizedMenuLabel(base = base, language = "English", key = "Night mode"))
    }

    /** Verifies unknown menu keys keep their raw stored value. */
    @Test
    public fun `unknown menu label falls back to stored key`() {
        val base = context()
        assertEquals("Unknown", localizedMenuLabel(base = base, language = "Indonesian", key = "Unknown"))
        assertEquals("Unknown", localizedMenuLabel(base = base, language = "English", key = "Unknown"))
    }

    /** Verifies context-menu labels resolve from their stable ids in both locales. */
    @Test
    public fun `context menu labels resolve from ids`() {
        val base = context()
        val openBackground = contextMenuLabelRes(id = "open_bg")
        assertNotNull(openBackground)
        assertEquals(
            "Buka di latar belakang",
            AppLanguage.localizedString(base = base, value = "Indonesian", id = openBackground ?: 0),
        )
        assertEquals(
            "Open in background",
            AppLanguage.localizedString(base = base, value = "English", id = openBackground ?: 0),
        )
        val hitType = hitTypeLabelRes(hitTypeLabel = "Halaman")
        assertNotNull(hitType)
        assertEquals("Halaman", AppLanguage.localizedString(base = base, value = "Indonesian", id = hitType ?: 0))
        assertEquals("Page", AppLanguage.localizedString(base = base, value = "English", id = hitType ?: 0))
    }

    /** Verifies picker option labels resolve without changing the stored option value. */
    @Test
    public fun `picker option labels resolve in both languages`() {
        val base = context()
        val disabled = sheetOptionLabelRes(value = "Disabled")
        assertNotNull(disabled)
        assertEquals("Nonaktif", AppLanguage.localizedString(base = base, value = "Indonesian", id = disabled ?: 0))
        assertEquals("Disabled", AppLanguage.localizedString(base = base, value = "English", id = disabled ?: 0))
        val language = sheetOptionLabelRes(value = "Indonesian")
        assertNotNull(language)
        assertEquals(
            "Bahasa Indonesia",
            AppLanguage.localizedString(
                base = base,
                value = "Indonesian",
                id =
                    language ?: 0,
            ),
        )
        assertEquals(
            "Bahasa Indonesia",
            AppLanguage.localizedString(base = base, value = "English", id = language ?: 0),
        )
    }

    /** Verifies sheet titles resolve in both locales. */
    @Test
    public fun `sheet titles resolve in both languages`() {
        val base = context()
        val title = sheetTitleRes(NoxSheet.PadamConfirm(tabCount = 1))
        assertEquals("Padam sesi?", AppLanguage.localizedString(base = base, value = "Indonesian", id = title))
        assertEquals("End session?", AppLanguage.localizedString(base = base, value = "English", id = title))
        val pageInfo =
            sheetTitleRes(
                NoxSheet.PageInfoSheet(
                    pageTitle = "x",
                    url = "https://x",
                    domain = "x",
                    isHttps = true,
                    blockedCount = 0,
                ),
            )
        assertEquals("Info halaman", AppLanguage.localizedString(base = base, value = "Indonesian", id = pageInfo))
        assertEquals("Page info", AppLanguage.localizedString(base = base, value = "English", id = pageInfo))
    }
}
