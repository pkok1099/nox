package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.repository.FullBackupPayload
import com.onlasdan.nox.data.repository.repositoryJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val EXPORTED_AT = 1_234_567_890L
private const val DEVICE_LABEL = "envelope-device"
private val V1_BACKUP =
    """
    {
      "version": 1,
      "exportedAt": 1234567890,
      "bookmarks": [{"title": "B", "url": "https://example.invalid/b", "domain": "example.invalid"}]
    }
    """.trimIndent()
private const val EMPTY_BACKUP = "{}"
private val UNKNOWN_FIELD_BACKUP =
    """
    {
      "version": 2,
      "futureField": {"nested": true},
      "bookmarks": [{"title": "B", "url": "https://example.invalid/b", "domain": "example.invalid"}]
    }
    """.trimIndent()
private const val FULL_BACKUP =
    """
    {
      "version": 2,
      "exportedAt": 1234567890,
      "bookmarks": [{"title": "B", "url": "https://example.invalid/b", "domain": "example.invalid"}],
      "scripts": [{"name": "S", "code": "console.log(1)"}],
      "customAdFilters": ["||ads.invalid^", "||tracker.invalid^"],
      "customCosmeticAdSelectors": {"example.invalid": ["#ad", "#banner"]},
      "adSubscriptions": [{"name": "F", "url": "https://filters.invalid/list.txt"}],
      "history": [{"title": "H", "url": "https://example.invalid/h", "domain": "example.invalid", "visitedAt": 10}],
      "tabs": [{"id": 1, "title": "T", "url": "https://example.invalid/t", "domain": "example.invalid"}],
      "downloads": [{"fileName": "f.bin", "url": "https://example.invalid/f", "mimeType": "application/octet-stream", "createdAt": 20}],
      "savedPasswords": [{"title": "P", "domain": "example.invalid", "url": "https://example.invalid/p", "username": "u", "encryptedPassword": "enc_v1:fake"}],
      "savedPages": [{"title": "SP", "url": "https://example.invalid/sp", "domain": "example.invalid", "filePath": ""}],
      "searchHistory": [{"query": "q", "searchedAt": 30}],
      "settings": {}
    }
    """.trimIndent()
private const val SECRET_BACKUP =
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

/** Tests the safe, pure preview built from a decoded full backup payload. */
public class BackupPreviewTest {
    private fun decode(raw: String): FullBackupPayload = repositoryJson.decodeFromString<FullBackupPayload>(raw)

    /** Verifies a v1 payload keeps its version/timestamp and defaults the v2 fields. */
    @Test
    public fun `v1 payload preview defaults the newer categories`() {
        val preview = BackupPreview.fromPayload(decode(V1_BACKUP))

        assertEquals(1, preview.version)
        assertEquals(EXPORTED_AT, preview.exportedAt)
        assertEquals(1, preview.bookmarkCount)
        assertEquals(0, preview.historyCount)
        assertEquals(0, preview.scriptCount)
        assertEquals(0, preview.adFilterCount)
        assertEquals(0, preview.adSubscriptionCount)
        assertEquals(0, preview.tabCount)
        assertEquals(0, preview.downloadCount)
        assertEquals(0, preview.savedPasswordCount)
        assertEquals(0, preview.savedPageCount)
        assertEquals(0, preview.searchHistoryCount)
        assertFalse(preview.hasSettings)
        assertTrue(preview.hasSensitiveData)
        assertNull(preview.deviceLabel)
    }

    /** Verifies an empty payload decodes with zero counts and no settings or device. */
    @Test
    public fun `empty payload preview has zero counts and no flags`() {
        val payload = decode(EMPTY_BACKUP)
        val preview = BackupPreview.fromPayload(payload)

        assertEquals(payload.version, preview.version)
        assertEquals(payload.exportedAt, preview.exportedAt)
        assertEquals(0, preview.bookmarkCount + preview.historyCount + preview.scriptCount)
        assertEquals(0, preview.adFilterCount + preview.adSubscriptionCount)
        assertEquals(0, preview.tabCount + preview.downloadCount)
        assertEquals(0, preview.savedPasswordCount + preview.savedPageCount + preview.searchHistoryCount)
        assertFalse(preview.hasSettings)
        assertFalse(preview.hasSensitiveData)
        assertNull(preview.deviceLabel)
    }

    /** Verifies a v2 payload reports every category and the settings flag. */
    @Test
    public fun `v2 payload preview reports all counts and settings`() {
        val preview = BackupPreview.fromPayload(decode(FULL_BACKUP))

        assertEquals(2, preview.version)
        assertEquals(EXPORTED_AT, preview.exportedAt)
        assertEquals(1, preview.bookmarkCount)
        assertEquals(1, preview.historyCount)
        assertEquals(1, preview.scriptCount)
        assertEquals(4, preview.adFilterCount)
        assertEquals(1, preview.adSubscriptionCount)
        assertEquals(1, preview.tabCount)
        assertEquals(1, preview.downloadCount)
        assertEquals(1, preview.savedPasswordCount)
        assertEquals(1, preview.savedPageCount)
        assertEquals(1, preview.searchHistoryCount)
        assertTrue(preview.hasSettings)
        assertTrue(preview.hasSensitiveData)
        assertNull(preview.deviceLabel)
    }

    /** Verifies unknown additive fields are ignored by the shared JSON codec. */
    @Test
    public fun `unknown payload fields are ignored`() {
        val preview = BackupPreview.fromPayload(decode(UNKNOWN_FIELD_BACKUP))

        assertEquals(2, preview.version)
        assertEquals(1, preview.bookmarkCount)
    }

    /** Verifies a supplied envelope device label is kept while the local default stays null. */
    @Test
    public fun `device label is optional and never invented`() {
        val payload = decode(FULL_BACKUP)

        assertNull(BackupPreview.fromPayload(payload).deviceLabel)
        assertEquals(DEVICE_LABEL, BackupPreview.fromPayload(payload, deviceLabel = DEVICE_LABEL).deviceLabel)
    }

    /** Verifies the preview exposes no URL, query, secret, path or saved-page content. */
    @Test
    public fun `preview omits secret payload values`() {
        val preview = BackupPreview.fromPayload(decode(SECRET_BACKUP))
        val rendered = preview.toString()

        assertEquals(1, preview.bookmarkCount)
        assertEquals(1, preview.savedPasswordCount)
        assertEquals(1, preview.savedPageCount)
        assertEquals(1, preview.searchHistoryCount)
        assertFalse(rendered.contains("secret-token"))
        assertFalse(rendered.contains("secret-pass"))
        assertFalse(rendered.contains("secret-title"))
        assertFalse(rendered.contains("secret-user"))
        assertFalse(rendered.contains("secret-query"))
        assertFalse(rendered.contains("/private/secret"))
        assertFalse(rendered.contains("https://"))
    }

    /** Verifies building a preview does not mutate the payload. */
    @Test
    public fun `preview leaves the payload unchanged`() {
        val payload = decode(FULL_BACKUP)
        val before = payload.copy()

        BackupPreview.fromPayload(payload)

        assertEquals(before, payload)
    }
}
