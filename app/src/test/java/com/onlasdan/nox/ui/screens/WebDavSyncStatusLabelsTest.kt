package com.onlasdan.nox.ui.screens

import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.WebDavSyncSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Tests the display label mapping for stored WebDAV last-sync statuses. */
public class WebDavSyncStatusLabelsTest {
    /** Verifies the stable sync success, cancel and default statuses map to display resources. */
    @Test
    public fun `stable sync statuses map to labels`() {
        val expected =
            mapOf(
                "Belum pernah sinkron" to R.string.data_webdav_status_never_synced,
                "Format backup tidak valid." to R.string.data_webdav_status_invalid_backup,
                "Impor backup dibatalkan." to R.string.data_webdav_status_import_cancelled,
                "Backup melebihi batas ukuran 32 MB. Unduhan ditolak." to
                    R.string.data_webdav_status_backup_too_large,
                "Versi envelope backup tidak dikenal. Perbarui aplikasi untuk mengimpornya." to
                    R.string.data_webdav_status_unknown_envelope_version,
                "Server menyajikan backup tidak terenkripsi padahal enkripsi aktif. " +
                    "Unduhan ditolak; periksa server atau matikan enkripsi untuk mengimpor backup polos." to
                    R.string.data_webdav_status_plaintext_rejected,
            )
        expected.forEach { (status, labelRes) ->
            assertEquals(labelRes, lastSyncStatusLabelRes(status))
        }
    }

    /** Verifies the stable sync encryption and decryption statuses map to display resources. */
    @Test
    public fun `encryption sync statuses map to labels`() {
        val expected =
            mapOf(
                "Backup ini terenkripsi. Aktifkan enkripsi dan isi passphrase untuk mengunduhnya." to
                    R.string.data_webdav_status_encryption_required,
                "Passphrase enkripsi belum diisi." to R.string.data_webdav_status_passphrase_missing,
                "Passphrase salah. Backup tidak dapat dibuka." to
                    R.string.data_webdav_status_wrong_passphrase,
                "Backup rusak atau telah diubah. Unduhan ditolak." to
                    R.string.data_webdav_status_tampered_backup,
                "Parameter enkripsi backup tidak dikenal. Perbarui aplikasi untuk mengimpornya." to
                    R.string.data_webdav_status_unknown_encryption_suite,
                "Gagal membuka backup terenkripsi." to R.string.data_webdav_status_decrypt_failed,
            )
        expected.forEach { (status, labelRes) ->
            assertEquals(labelRes, lastSyncStatusLabelRes(status))
        }
    }

    /** Verifies the stored default status stays unchanged while it maps to a label. */
    @Test
    public fun `stored default status stays unchanged and maps`() {
        val cfg = WebDavSyncSettings()

        assertEquals("Belum pernah sinkron", cfg.lastSyncStatus)
        assertEquals(R.string.data_webdav_status_never_synced, lastSyncStatusLabelRes(cfg.lastSyncStatus))
    }

    /** Verifies dynamic and unknown statuses fall back to the raw stored value. */
    @Test
    public fun `dynamic and unknown statuses fall back`() {
        listOf(
            "",
            "Unggah berhasil (HTTP 201)",
            "Gagal: timeout",
            "2 bookmark, 1 script dipulihkan.",
            "Belum pernah sinkron ",
        ).forEach { status ->
            assertNull(lastSyncStatusLabelRes(status))
        }
    }
}
