package com.onlasdan.nox.ui.components

import android.content.Context
import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verifies the Indonesian confirmation strings for destructive actions,
 * including the tab-count plurals for zero, one and several tabs.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class DestructiveActionConfirmStringsTest {
    /** Returns the application resources used to resolve the confirmation strings. */
    private fun resources(): Resources = ApplicationProvider.getApplicationContext<Context>().resources

    /** Verifies the close-all-tabs plural message for zero, one and several tabs. */
    @Test
    public fun `close all tabs message includes the tab count`() {
        val resources = resources()
        val zero = resources.getQuantityString(R.plurals.close_all_tabs_confirm_message, 0, 0)
        val one = resources.getQuantityString(R.plurals.close_all_tabs_confirm_message, 1, 1)
        val many = resources.getQuantityString(R.plurals.close_all_tabs_confirm_message, 3, 3)
        assertEquals("0 tab akan ditutup. Tindakan ini tidak dapat dibatalkan.", zero)
        assertEquals("1 tab akan ditutup. Tindakan ini tidak dapat dibatalkan.", one)
        assertEquals("3 tab akan ditutup. Tindakan ini tidak dapat dibatalkan.", many)
    }

    /** Verifies the close-incognito-tabs plural message for zero, one and several tabs. */
    @Test
    public fun `close incognito tabs message includes count and cleanup warning`() {
        val resources = resources()
        val zero = resources.getQuantityString(R.plurals.close_incognito_tabs_confirm_message, 0, 0)
        val one = resources.getQuantityString(R.plurals.close_incognito_tabs_confirm_message, 1, 1)
        val many = resources.getQuantityString(R.plurals.close_incognito_tabs_confirm_message, 3, 3)
        assertEquals("0 tab Incognito akan ditutup. Cache & riwayat Incognito dibersihkan.", zero)
        assertEquals("1 tab Incognito akan ditutup. Cache & riwayat Incognito dibersihkan.", one)
        assertEquals("3 tab Incognito akan ditutup. Cache & riwayat Incognito dibersihkan.", many)
    }

    /** Verifies the clear-history and clear-search-history confirmation copy. */
    @Test
    public fun `clear history confirmation copy is Indonesian`() {
        val resources = resources()
        assertEquals("Hapus semua riwayat?", resources.getString(R.string.clear_history_confirm_title))
        assertEquals(
            "Semua riwayat penjelajahan akan dihapus. Tindakan ini tidak dapat dibatalkan.",
            resources.getString(R.string.clear_history_confirm_message),
        )
        assertEquals("Hapus riwayat pencarian?", resources.getString(R.string.clear_search_history_confirm_title))
        assertEquals(
            "Semua riwayat pencarian akan dihapus. Tindakan ini tidak dapat dibatalkan.",
            resources.getString(R.string.clear_search_history_confirm_message),
        )
    }

    /** Verifies the tab-close titles and the shared cancel label. */
    @Test
    public fun `tab close titles and cancel label are Indonesian`() {
        val resources = resources()
        assertEquals("Tutup semua tab?", resources.getString(R.string.close_all_tabs_confirm_title))
        assertEquals("Tutup semua tab Incognito?", resources.getString(R.string.close_incognito_tabs_confirm_title))
        assertEquals("Batal", resources.getString(R.string.action_cancel))
    }
}
