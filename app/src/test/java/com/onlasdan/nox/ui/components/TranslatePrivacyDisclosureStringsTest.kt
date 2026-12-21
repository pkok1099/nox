package com.onlasdan.nox.ui.components

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.R
import com.onlasdan.nox.i18n.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val ENGLISH_VALUE = "English"

/**
 * Verifies the translate privacy disclosure names Google and the page URL in both locales.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class TranslatePrivacyDisclosureStringsTest {
    /** Returns the Robolectric application context. */
    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    /** Verifies the Indonesian and English disclosures state that Google receives the page URL. */
    @Test
    public fun `disclosure states google receives the page url in both locales`() {
        val context = appContext()
        val indonesian = AppLanguage.localizedString(context, null, R.string.browser_translate_privacy_disclosure)
        val english = AppLanguage.localizedString(context, ENGLISH_VALUE, R.string.browser_translate_privacy_disclosure)

        assertEquals(
            "Halaman aktif akan dibuka melalui translate.google.com. URL halaman dikirim ke Google.",
            indonesian,
        )
        assertEquals(
            "The active page will open through translate.google.com. The page URL is sent to Google.",
            english,
        )
    }
}
