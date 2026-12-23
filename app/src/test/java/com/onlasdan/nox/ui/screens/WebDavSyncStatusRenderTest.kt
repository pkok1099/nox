package com.onlasdan.nox.ui.screens

import android.content.Context
import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.WebDavSyncSettings
import com.onlasdan.nox.data.repository.BackupImportCounts
import com.onlasdan.nox.i18n.AppLanguage
import com.onlasdan.nox.ui.viewmodel.WebDavCode
import com.onlasdan.nox.ui.viewmodel.toWebDavStatusArgs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val INDONESIAN = "Indonesian"
private const val ENGLISH = "English"
private const val HTTP_CREATED = 201L
private const val UNKNOWN_RAW_STATUS = "Gagal: timeout"
private const val LEGACY_NEVER_SYNCED = "Belum pernah sinkron"
private const val LEGACY_INVALID_BACKUP = "Format backup tidak valid."
private const val LEGACY_IMPORT_CANCELLED = "Impor backup dibatalkan."
private const val LEGACY_TOO_LARGE = "Backup melebihi batas ukuran 32 MB. Unduhan ditolak."
private const val LEGACY_UNKNOWN_ENVELOPE =
    "Versi envelope backup tidak dikenal. Perbarui aplikasi untuk mengimpornya."
private const val LEGACY_PLAINTEXT_REJECTED =
    "Server menyajikan backup tidak terenkripsi padahal enkripsi aktif. " +
        "Unduhan ditolak; periksa server atau matikan enkripsi untuk mengimpor backup polos."
private const val LEGACY_ENCRYPTION_REQUIRED =
    "Backup ini terenkripsi. Aktifkan enkripsi dan isi passphrase untuk mengunduhnya."
private const val LEGACY_PASSPHRASE_MISSING = "Passphrase enkripsi belum diisi."
private const val LEGACY_WRONG_PASSPHRASE = "Passphrase salah. Backup tidak dapat dibuka."
private const val LEGACY_TAMPERED = "Backup rusak atau telah diubah. Unduhan ditolak."
private const val LEGACY_UNKNOWN_SUITE =
    "Parameter enkripsi backup tidak dikenal. Perbarui aplikasi untuk mengimpornya."
private const val LEGACY_DECRYPT_FAILED = "Gagal membuka backup terenkripsi."
private const val IMPORT_SUCCESS_INDONESIAN =
    "Dipulihkan: 2 bookmark, 1 skrip, 0 filter kustom, 0 langganan filter, 0 riwayat, " +
        "0 tab, 0 unduhan, 0 kata sandi, 0 halaman tersimpan, 0 pencarian. Pengaturan diimpor."
private const val IMPORT_SUCCESS_ENGLISH =
    "Restored: 2 bookmarks, 1 script, 0 custom ad filters, 0 ad subscriptions, " +
        "0 history entries, 0 tabs, 0 downloads, 0 saved passwords, 0 saved pages, " +
        "0 search history entries. Settings imported."

private data class LegacyCase(
    val status: String,
    val labelRes: Int,
)

private val LEGACY_CASES =
    listOf(
        LegacyCase(LEGACY_NEVER_SYNCED, R.string.data_webdav_status_never_synced),
        LegacyCase(LEGACY_INVALID_BACKUP, R.string.data_webdav_status_invalid_backup),
        LegacyCase(LEGACY_IMPORT_CANCELLED, R.string.data_webdav_status_import_cancelled),
        LegacyCase(LEGACY_TOO_LARGE, R.string.data_webdav_status_backup_too_large),
        LegacyCase(LEGACY_UNKNOWN_ENVELOPE, R.string.data_webdav_status_unknown_envelope_version),
        LegacyCase(LEGACY_PLAINTEXT_REJECTED, R.string.data_webdav_status_plaintext_rejected),
        LegacyCase(LEGACY_ENCRYPTION_REQUIRED, R.string.data_webdav_status_encryption_required),
        LegacyCase(LEGACY_PASSPHRASE_MISSING, R.string.data_webdav_status_passphrase_missing),
        LegacyCase(LEGACY_WRONG_PASSPHRASE, R.string.data_webdav_status_wrong_passphrase),
        LegacyCase(LEGACY_TAMPERED, R.string.data_webdav_status_tampered_backup),
        LegacyCase(LEGACY_UNKNOWN_SUITE, R.string.data_webdav_status_unknown_encryption_suite),
        LegacyCase(LEGACY_DECRYPT_FAILED, R.string.data_webdav_status_decrypt_failed),
    )

/**
 * Tests the UI-side status resolution: the structured code wins, the twelve
 * legacy statuses are remapped when the language changes, and unknown or raw
 * values still fall back safely.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class WebDavSyncStatusRenderTest {
    /** Returns the Robolectric application context. */
    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    /** Returns resources for [language]. */
    private fun resources(language: String): Resources =
        AppLanguage.wrap(base = appContext(), value = language).resources

    /** Verifies all twelve legacy statuses render in English and keep working in Indonesian. */
    @Test
    public fun `legacy statuses remap from indonesian to english`() {
        val indonesian = resources(INDONESIAN)
        val english = resources(ENGLISH)

        LEGACY_CASES.forEach { case ->
            val cfg = WebDavSyncSettings(lastSyncStatus = case.status)
            val englishText = lastSyncStatusText(cfg, english)
            assertEquals("english of ${case.status}", english.getString(case.labelRes), englishText)
            assertNotEquals("legacy value stays stale", case.status, englishText)
            assertEquals(case.status, lastSyncStatusText(cfg, indonesian))
        }
    }

    /** Verifies an unknown legacy status with an empty code falls back to the raw value. */
    @Test
    public fun `unknown raw status falls back to the stored value`() {
        val cfg = WebDavSyncSettings(lastSyncStatus = UNKNOWN_RAW_STATUS)

        assertEquals(UNKNOWN_RAW_STATUS, lastSyncStatusText(cfg, resources(INDONESIAN)))
        assertEquals(UNKNOWN_RAW_STATUS, lastSyncStatusText(cfg, resources(ENGLISH)))
    }

    /** Verifies the structured code wins over the stored legacy message. */
    @Test
    public fun `structured code overrides the legacy message`() {
        val cfg =
            WebDavSyncSettings(
                lastSyncStatus = "Unggah berhasil (HTTP 200)",
                lastSyncStatusCode = WebDavCode.UPLOAD_SUCCESS,
                lastSyncStatusArgs = listOf(HTTP_CREATED),
            )

        assertEquals(
            "Upload succeeded (HTTP 201)",
            lastSyncStatusText(cfg, resources(ENGLISH)),
        )
        assertEquals(
            "Unggah berhasil (HTTP 201)",
            lastSyncStatusText(cfg, resources(INDONESIAN)),
        )
    }

    /** Verifies an unknown code falls back to the legacy label and then raw value. */
    @Test
    public fun `unknown code falls back to the legacy label`() {
        val cfg =
            WebDavSyncSettings(
                lastSyncStatus = LEGACY_WRONG_PASSPHRASE,
                lastSyncStatusCode = "webdav_future_status",
            )
        val english = resources(ENGLISH)

        assertEquals(
            english.getString(R.string.data_webdav_status_wrong_passphrase),
            lastSyncStatusText(cfg, english),
        )
        assertEquals(
            UNKNOWN_RAW_STATUS,
            lastSyncStatusText(
                WebDavSyncSettings(lastSyncStatus = UNKNOWN_RAW_STATUS, lastSyncStatusCode = "webdav_future_status"),
                english,
            ),
        )
    }

    /** Verifies malformed arguments fall back instead of rendering a partial status. */
    @Test
    public fun `malformed arguments fall back to the legacy label`() {
        val english = resources(ENGLISH)
        val cfg =
            WebDavSyncSettings(
                lastSyncStatus = LEGACY_INVALID_BACKUP,
                lastSyncStatusCode = WebDavCode.UPLOAD_SUCCESS,
                lastSyncStatusArgs = emptyList(),
            )

        assertEquals(english.getString(R.string.data_webdav_status_invalid_backup), lastSyncStatusText(cfg, english))
    }

    /** Verifies switching the language remaps the same stored settings without rewriting them. */
    @Test
    public fun `language switch remaps the same stored status`() {
        val counts = BackupImportCounts(bookmarks = 2, scripts = 1, settingsImported = true)
        val args = counts.toWebDavStatusArgs()
        val cfg =
            WebDavSyncSettings(
                lastSyncStatus = "Dipulihkan: 2 bookmark, 1 skrip. Pengaturan diimpor.",
                lastSyncStatusCode = WebDavCode.IMPORT_SUCCESS,
                lastSyncStatusArgs = args,
            )

        assertEquals(IMPORT_SUCCESS_INDONESIAN, lastSyncStatusText(cfg, resources(INDONESIAN)))
        assertEquals(IMPORT_SUCCESS_ENGLISH, lastSyncStatusText(cfg, resources(ENGLISH)))
        assertEquals(WebDavCode.IMPORT_SUCCESS, cfg.lastSyncStatusCode)
        assertEquals(args, cfg.lastSyncStatusArgs)
        assertEquals("Dipulihkan: 2 bookmark, 1 skrip. Pengaturan diimpor.", cfg.lastSyncStatus)
    }
}
