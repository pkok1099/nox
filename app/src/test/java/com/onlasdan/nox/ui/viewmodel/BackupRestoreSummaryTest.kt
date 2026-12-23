package com.onlasdan.nox.ui.viewmodel

import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.i18n.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val INDONESIAN = "Indonesian"
private const val ENGLISH = "English"
private const val DEVICE_LABEL = "device-a"
private const val CREATED_AT = "2026-01-02T03:04:05Z"
private val PREVIEW =
    BackupPreview(
        version = 2,
        exportedAt = 1_234_567_890L,
        bookmarkCount = 2,
        historyCount = 1,
        scriptCount = 1,
        adFilterCount = 2,
        adSubscriptionCount = 1,
        tabCount = 2,
        downloadCount = 1,
        savedPasswordCount = 1,
        savedPageCount = 1,
        searchHistoryCount = 1,
        hasSettings = true,
        hasSensitiveData = true,
        deviceLabel = DEVICE_LABEL,
        createdAt = CREATED_AT,
    )
private val SECRET_PAYLOAD =
    """
    {
      "version": 2,
      "exportedAt": 1234567890,
      "bookmarks": [{"title": "secret-title", "url": "https://user:secret-pass@host.invalid/path?token=secret-token", "domain": "host.invalid"}],
      "savedPasswords": [{"title": "secret-title", "domain": "host.invalid", "url": "https://host.invalid/p", "username": "secret-user", "encryptedPassword": "enc_v1:secret-token"}],
      "savedPages": [{"title": "secret-title", "url": "https://host.invalid/sp", "domain": "host.invalid", "filePath": "/private/secret/page.html"}],
      "searchHistory": [{"query": "secret-query", "searchedAt": 30}],
      "settings": {}
    }
    """.trimIndent()

/** Tests the localized pre-restore summary and its redaction in ID and EN. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class BackupRestoreSummaryTest {
    private fun resources(language: String): Resources =
        AppLanguage.wrap(ApplicationProvider.getApplicationContext(), language).resources

    /** Verifies the Indonesian summary lists metadata, counts, settings and warnings. */
    @Test
    public fun `indonesian summary lists metadata counts settings and warnings`() {
        val summary = formatBackupPreviewSummary(PREVIEW, resources(INDONESIAN))

        assertTrue(summary.contains("Versi 2"))
        assertTrue(summary.contains("Akan diimpor:"))
        assertTrue(summary.contains("2 bookmark"))
        assertTrue(summary.contains("Pengaturan akan diimpor."))
        assertTrue(summary.contains("Perangkat $DEVICE_LABEL"))
        assertTrue(summary.contains("Dibuat $CREATED_AT"))
        assertTrue(summary.contains("data sensitif"))
        assertTrue(summary.contains("WebDAV di perangkat ini tidak diubah"))
    }

    /** Verifies the English summary uses English labels while the preview data stays identical. */
    @Test
    public fun `english summary lists metadata counts settings and warnings`() {
        val summary = formatBackupPreviewSummary(PREVIEW, resources(ENGLISH))

        assertTrue(summary.contains("Version 2"))
        assertTrue(summary.contains("Will be imported:"))
        assertTrue(summary.contains("2 bookmarks"))
        assertTrue(summary.contains("Settings will be imported."))
        assertTrue(summary.contains("Device $DEVICE_LABEL"))
        assertTrue(summary.contains("Created $CREATED_AT"))
        assertTrue(summary.contains("sensitive data"))
        assertTrue(summary.contains("WebDAV settings on this device are not changed"))
    }

    /** Verifies unsafe envelope labels are omitted instead of leaking URLs, queries or paths. */
    @Test
    public fun `summary omits unsafe envelope labels`() {
        val unsafe =
            PREVIEW.copy(
                deviceLabel = "https://user:secret-pass@host.invalid/device?token=secret-token",
                createdAt = "token=secret-token",
            )

        val summary = formatBackupPreviewSummary(unsafe, resources(INDONESIAN))

        assertFalse(summary.contains("https://"))
        assertFalse(summary.contains("secret-pass"))
        assertFalse(summary.contains("secret-token"))
        assertFalse(summary.contains("host.invalid"))
        assertTrue(summary.contains("Akan diimpor:"))
    }

    /** Verifies the summary has different localized text but the same data shape. */
    @Test
    public fun `indonesian and english summaries differ only by localization`() {
        val indonesian = formatBackupPreviewSummary(PREVIEW, resources(INDONESIAN))
        val english = formatBackupPreviewSummary(PREVIEW, resources(ENGLISH))

        assertEquals(indonesian.lines().size, english.lines().size)
        assertTrue(indonesian.contains("Versi 2"))
        assertFalse(indonesian.contains("Version 2"))
        assertTrue(english.contains("Version 2"))
        assertFalse(english.contains("Versi 2"))
    }

    /** Verifies secret payload values never reach the summary in either locale. */
    @Test
    public fun `summary never contains payload secrets urls or paths`() {
        val preview = backupPreviewFromJson(raw = SECRET_PAYLOAD).getOrThrow()

        listOf(INDONESIAN, ENGLISH).forEach { language ->
            val summary = formatBackupPreviewSummary(preview, resources(language))
            assertFalse(summary.contains("secret-token"))
            assertFalse(summary.contains("secret-pass"))
            assertFalse(summary.contains("secret-title"))
            assertFalse(summary.contains("secret-user"))
            assertFalse(summary.contains("secret-query"))
            assertFalse(summary.contains("host.invalid"))
            assertFalse(summary.contains("https://"))
            assertFalse(summary.contains("/private/secret"))
        }
    }
}
