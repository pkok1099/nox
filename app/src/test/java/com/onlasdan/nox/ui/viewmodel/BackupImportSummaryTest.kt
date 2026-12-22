package com.onlasdan.nox.ui.viewmodel

import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.data.repository.BackupImportCounts
import com.onlasdan.nox.i18n.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val INDONESIAN = "Indonesian"
private const val ENGLISH = "English"
private const val ID_SUMMARY =
    "Dipulihkan: 2 bookmark, 1 skrip, 2 filter kustom, 1 langganan filter, 1 riwayat, 2 tab, " +
        "1 unduhan, 1 kata sandi, 2 halaman tersimpan, 1 pencarian."
private const val EN_SUMMARY =
    "Restored: 2 bookmarks, 1 script, 2 custom ad filters, 1 ad subscription, 1 history entry, " +
        "2 tabs, 1 download, 1 saved password, 2 saved pages, 1 search history entry."
private const val ID_SUMMARY_WITH_SETTINGS = "$ID_SUMMARY Pengaturan diimpor."
private const val EN_SUMMARY_WITH_SETTINGS = "$EN_SUMMARY Settings imported."
private const val ID_SUMMARY_ZERO =
    "Dipulihkan: 0 bookmark, 0 skrip, 0 filter kustom, 0 langganan filter, 0 riwayat, 0 tab, " +
        "0 unduhan, 0 kata sandi, 0 halaman tersimpan, 0 pencarian."
private const val EN_SUMMARY_ZERO =
    "Restored: 0 bookmarks, 0 scripts, 0 custom ad filters, 0 ad subscriptions, 0 history entries, " +
        "0 tabs, 0 downloads, 0 saved passwords, 0 saved pages, 0 search history entries."

/** Tests the localized full-backup import summary in Indonesian and English. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class BackupImportSummaryTest {
    private val counts =
        BackupImportCounts(
            bookmarks = 2,
            scripts = 1,
            adFilters = 2,
            adSubscriptions = 1,
            history = 1,
            tabs = 2,
            downloads = 1,
            savedPasswords = 1,
            savedPages = 2,
            searchHistory = 1,
        )

    private fun resources(language: String): Resources =
        AppLanguage.wrap(ApplicationProvider.getApplicationContext(), language).resources

    /** Verifies the Indonesian summary lists each added count with the ID labels. */
    @Test
    public fun `indonesian summary lists each count`() {
        assertEquals(ID_SUMMARY, formatBackupImportSummary(counts, resources(INDONESIAN)))
    }

    /** Verifies the English summary pluralizes each category. */
    @Test
    public fun `english summary pluralizes each count`() {
        assertEquals(EN_SUMMARY, formatBackupImportSummary(counts, resources(ENGLISH)))
    }

    /** Verifies the settings clause appears only when settings were imported. */
    @Test
    public fun `settings imported flag adds the settings clause`() {
        val imported = counts.copy(settingsImported = true)

        assertEquals(ID_SUMMARY_WITH_SETTINGS, formatBackupImportSummary(imported, resources(INDONESIAN)))
        assertEquals(EN_SUMMARY_WITH_SETTINGS, formatBackupImportSummary(imported, resources(ENGLISH)))
    }

    /** Verifies zero counts still use the plural "other" forms in both locales. */
    @Test
    public fun `zero counts use the other plural form`() {
        val zero = BackupImportCounts()

        assertEquals(ID_SUMMARY_ZERO, formatBackupImportSummary(zero, resources(INDONESIAN)))
        assertEquals(EN_SUMMARY_ZERO, formatBackupImportSummary(zero, resources(ENGLISH)))
    }
}
