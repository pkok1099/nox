package com.onlasdan.nox.i18n

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val ENGLISH_VALUE = "English"
private const val INDONESIAN_VALUE = "Indonesian"
private const val ENGLISH_TAG = "en"
private const val INDONESIAN_TAG = "id"
private const val SAMPLE_URL = "https://contoh.com"

/**
 * Tests the locale-wrapped context and the non-Compose string helper in both languages.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class LocalizedResourcesTest {
    /** Returns the Robolectric application context. */
    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    /** Verifies the test device and Settings default resolve to Indonesian resources. */
    @Test
    public fun `default resources and settings locale are indonesian`() {
        val context = appContext()

        assertEquals("Terbuka", context.resources.getString(R.string.a11y_expanded))
        assertEquals("Terbuka", AppLanguage.localizedString(context, null, R.string.a11y_expanded))
        assertEquals("Terbuka", AppLanguage.localizedString(context, INDONESIAN_VALUE, R.string.a11y_expanded))
    }

    /** Verifies wrapping with English resolves English resources while Indonesian still works. */
    @Test
    public fun `english and indonesian wrappers resolve matching resources`() {
        val context = appContext()

        assertEquals("Expanded", AppLanguage.localizedString(context, ENGLISH_VALUE, R.string.a11y_expanded))
        assertEquals("Tertutup", AppLanguage.localizedString(context, INDONESIAN_TAG, R.string.a11y_collapsed))
        assertEquals("Collapsed", AppLanguage.localizedString(context, ENGLISH_TAG, R.string.a11y_collapsed))
    }

    /** Verifies a formatted string uses the locale selected by the stored value. */
    @Test
    public fun `formatted string resolves with the selected locale`() {
        val context = appContext()
        val indonesian = "Ekstrak konten utama dari “$SAMPLE_URL” tanpa iklan dan bilah navigasi."
        val english = "Extract the main content from “$SAMPLE_URL” without ads and navigation bars."

        assertEquals(
            indonesian,
            AppLanguage.localizedString(context, INDONESIAN_VALUE, R.string.reader_confirm_message, SAMPLE_URL),
        )
        assertEquals(
            english,
            AppLanguage.localizedString(context, ENGLISH_VALUE, R.string.reader_confirm_message, SAMPLE_URL),
        )
    }

    /** Verifies plural messages follow the resolved locale for zero, one and many items. */
    @Test
    public fun `plurals resolve per locale for zero one and many`() {
        val context = appContext()

        assertCloseAllTabsPlural(
            context = context,
            value = INDONESIAN_VALUE,
            expected =
                listOf(
                    "0 tab akan ditutup. Tindakan ini tidak dapat dibatalkan.",
                    "1 tab akan ditutup. Tindakan ini tidak dapat dibatalkan.",
                    "3 tab akan ditutup. Tindakan ini tidak dapat dibatalkan.",
                ),
        )
        assertCloseAllTabsPlural(
            context = context,
            value = ENGLISH_VALUE,
            expected =
                listOf(
                    "0 tabs will be closed. This action cannot be undone.",
                    "1 tab will be closed. This action cannot be undone.",
                    "3 tabs will be closed. This action cannot be undone.",
                ),
        )
    }

    /** Verifies the startup mirror stores canonical tags and falls back to Indonesian. */
    @Test
    public fun `language mirror stores canonical tags and falls back to indonesian`() {
        val context = appContext()

        AppLanguageStore.writeTag(context, ENGLISH_VALUE)
        assertEquals(ENGLISH_TAG, AppLanguageStore.readTag(context))
        AppLanguageStore.writeTag(context, "unknown")
        assertEquals(INDONESIAN_TAG, AppLanguageStore.readTag(context))
    }

    /** Asserts the close-all-tabs plural for zero, one and three tabs. */
    private fun assertCloseAllTabsPlural(
        context: Context,
        value: String,
        expected: List<String>,
    ) {
        val resources = AppLanguage.wrap(context, value).resources
        val quantities = listOf(0, 1, 3)

        quantities.forEachIndexed { index, quantity ->
            assertEquals(
                expected[index],
                resources.getQuantityString(R.plurals.close_all_tabs_confirm_message, quantity, quantity),
            )
        }
    }
}
