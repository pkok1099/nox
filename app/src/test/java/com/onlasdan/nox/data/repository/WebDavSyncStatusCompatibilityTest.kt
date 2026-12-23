package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.WebDavSyncSettings
import kotlinx.serialization.Serializable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val HTTP_CREATED = 201L
private const val EXPORTED_AT = 1_700_000_000_000L
private const val LEGACY_STATUS = "Format backup tidak valid."
private const val UPLOAD_STATUS = "Unggah berhasil (HTTP 201)"

/** The old reader sees only the fields it already knew. */
@Serializable
private data class LegacyReaderWebDavSyncSettings(
    val serverUrl: String = "",
    val username: String = "",
    val lastSyncStatus: String = "Belum pernah sinkron",
)

/**
 * Compatibility tests for the additive structured WebDAV last-sync status:
 * old payloads still decode, new payloads round-trip, and an old reader keeps
 * using the legacy localized field.
 */
public class WebDavSyncStatusCompatibilityTest {
    /** Verifies the new code and argument fields survive a repository JSON round-trip. */
    @Test
    public fun `structured status fields round trip`() {
        val original =
            WebDavSyncSettings(
                serverUrl = "https://example.invalid/dav",
                username = "user",
                lastSyncStatus = UPLOAD_STATUS,
                lastSyncStatusCode = "webdav_upload_success",
                lastSyncStatusArgs = listOf(HTTP_CREATED),
            )

        val encoded = repositoryJson.encodeToString(WebDavSyncSettings.serializer(), original)
        val decoded = repositoryJson.decodeFromString<WebDavSyncSettings>(encoded)

        assertEquals(original, decoded)
        assertTrue(encoded.contains("\"lastSyncStatusCode\""))
        assertTrue(encoded.contains("\"lastSyncStatusArgs\""))
        assertTrue(encoded.contains("webdav_upload_success"))
    }

    /** Verifies settings saved before the additive fields decode with safe defaults. */
    @Test
    public fun `legacy settings without new fields fall back to the legacy status`() {
        val legacyJson =
            """
            {
              "serverUrl": "https://legacy.example/dav",
              "lastSyncStatus": "$LEGACY_STATUS"
            }
            """.trimIndent()

        val decoded = repositoryJson.decodeFromString<WebDavSyncSettings>(legacyJson)

        assertEquals(LEGACY_STATUS, decoded.lastSyncStatus)
        assertEquals("", decoded.lastSyncStatusCode)
        assertEquals(emptyList<Long>(), decoded.lastSyncStatusArgs)
    }

    /** Verifies a v1 backup payload without the new fields still decodes. */
    @Test
    public fun `v1 backup payload without new status fields still decodes`() {
        val legacyBackup =
            """
            {
              "version": 1,
              "exportedAt": 1234567890,
              "settings": {
                "webDavSync": {
                  "serverUrl": "https://legacy.example/dav",
                  "lastSyncStatus": "$LEGACY_STATUS"
                }
              }
            }
            """.trimIndent()

        val payload = repositoryJson.decodeFromString<FullBackupPayload>(legacyBackup)
        val settings = payload.settings?.webDavSync

        assertEquals(1, payload.version)
        assertEquals(LEGACY_STATUS, settings?.lastSyncStatus)
        assertEquals("", settings?.lastSyncStatusCode)
        assertEquals(emptyList<Long>(), settings?.lastSyncStatusArgs)
    }

    /** Verifies v1 and v2 backup payloads keep the structured fields through a round-trip. */
    @Test
    public fun `v1 and v2 backup payloads keep structured status fields`() {
        val webDav =
            WebDavSyncSettings(
                lastSyncStatus = UPLOAD_STATUS,
                lastSyncStatusCode = "webdav_upload_success",
                lastSyncStatusArgs = listOf(HTTP_CREATED),
            )
        listOf(1, 2).forEach { version ->
            val payload =
                FullBackupPayload(
                    version = version,
                    exportedAt = EXPORTED_AT,
                    settings = NoxSettings(webDavSync = webDav),
                )

            val encoded = repositoryJson.encodeToString(FullBackupPayload.serializer(), payload)
            val decoded = repositoryJson.decodeFromString<FullBackupPayload>(encoded)

            assertEquals(version, decoded.version)
            assertEquals(webDav, decoded.settings?.webDavSync)
        }
    }

    /** Verifies an old reader ignores the additive fields and keeps the stale legacy message. */
    @Test
    public fun `old reader keeps using the legacy status from a new payload`() {
        val newJson =
            """
            {
              "serverUrl": "https://new.example/dav",
              "username": "user",
              "lastSyncStatus": "$UPLOAD_STATUS",
              "lastSyncStatusCode": "webdav_upload_success",
              "lastSyncStatusArgs": [201]
            }
            """.trimIndent()

        val legacy = repositoryJson.decodeFromString<LegacyReaderWebDavSyncSettings>(newJson)

        assertEquals("https://new.example/dav", legacy.serverUrl)
        assertEquals("user", legacy.username)
        assertEquals(UPLOAD_STATUS, legacy.lastSyncStatus)
    }
}
