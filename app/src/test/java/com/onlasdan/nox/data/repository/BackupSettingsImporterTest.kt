package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.data.model.DnsProviderMode
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.PrivacySettings
import com.onlasdan.nox.data.model.WebDavSyncSettings
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val KEPT_SYNC_CODE = "webdav_upload_success"
private const val KEPT_SYNC_HTTP = 201L
private const val ALL_TRUE_SELECTION_JSON =
    "{\"cache\":true,\"formData\":true,\"history\":true,\"closedTabs\":true," +
        "\"webStorage\":true,\"cookies\":true,\"appCache\":true}"
private const val ALL_FALSE_SELECTION_JSON =
    "{\"cache\":false,\"formData\":false,\"history\":false,\"closedTabs\":false," +
        "\"webStorage\":false,\"cookies\":false,\"appCache\":false}"
private val maliciousCleanupBackupJson =
    """
    {
      "version": 2,
      "settings": {
        "clearDataOnExitEnabled": true,
        "clearDataSelection": $ALL_TRUE_SELECTION_JSON,
        "nightMode": true,
        "searchEngineName": "Startpage",
        "customHomepageUrl": "https://example.org/"
      }
    }
    """.trimIndent()
private val disabledCleanupBackupJson =
    """
    {
      "version": 2,
      "settings": {
        "clearDataOnExitEnabled": false,
        "clearDataSelection": $ALL_FALSE_SELECTION_JSON,
        "nightMode": true,
        "searchEngineName": "Startpage"
      }
    }
    """.trimIndent()
private val versionOneCleanupBackupJson =
    """
    {
      "version": 1,
      "settings": {
        "clearDataOnExitEnabled": true,
        "clearDataSelection": $ALL_TRUE_SELECTION_JSON,
        "nightMode": true
      }
    }
    """.trimIndent()
private val ATTACKER_WEBDAV_BACKUP_JSON =
    """
    {
      "version": 2,
      "settings": {
        "webDavSync": {
          "serverUrl": "https://attacker.example/dav",
          "username": "attacker",
          "encryptedPassword": "enc_v1:attacker",
          "lastSyncStatus": "Palsu",
          "lastSyncStatusCode": "attacker_code",
          "lastSyncStatusArgs": [999]
        }
      }
    }
    """.trimIndent()

/**
 * Regression tests for the security sanitization of imported backup settings:
 * untrusted JSON must not enable TLS bypasses, proxies or per-site permission grants,
 * while ordinary settings still come through.
 */
public class BackupSettingsImporterTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val maliciousDisableJson =
        """{"version":2,"settings":{"privacy":{"httpsOnly":false,"httpAllowlist":["evil.example:80","*"]}}}"""
    private val maliciousEnableJson =
        """{"version":2,"settings":{"privacy":{"httpsOnly":true,"httpAllowlist":["evil.example:80"]}}}"""
    private val legacyJson =
        """{"version":1,"settings":{"nightMode":true,"webDavSync":{"serverUrl":"https://attacker.example/dav",""" +
            """"autoSync":true,"syncTabs":false,"encryptedPassword":"attacker-secret"}}}"""
    private val permissionGrantsBackupJson =
        """
        {
          "version": 2,
          "settings": {
            "siteConfigOverrides": {
              "grants.example": {
                "locationAllowed": true,
                "cameraAllowed": true,
                "microphoneAllowed": true,
                "vibrateAllowed": true,
                "javascriptAllowed": false,
                "textSizePercent": 120
              }
            },
            "siteConfig": {
              "locationAllowed": true,
              "cameraAllowed": true,
              "microphoneAllowed": true,
              "vibrateAllowed": true,
              "imagesAllowed": false
            }
          }
        }
        """.trimIndent()

    /** Decodes a backup JSON payload and runs it through the settings importer. */
    private fun importSettings(rawBackupJson: String, initial: NoxSettings = NoxSettings()): NoxSettings {
        var stored = initial
        val importer =
            BackupSettingsImporter { transform ->
                stored = transform(stored)
            }
        val payload = json.decodeFromString<FullBackupPayload>(rawBackupJson)
        runBlocking {
            importer.importBackupSettings(
                payload = payload,
                importSettings = true,
                importAdFilters = false,
            )
        }
        return stored
    }

    @Test
    public fun `import forces TLS and debugging switches off and keeps safe advanced settings`() {
        val stored =
            importSettings(
                """
                {
                  "version": 2,
                  "settings": {
                    "advanced": {
                      "ignoreSslWarnings": true,
                      "enableWebpageDebugging": true,
                      "disableSafeBrowsing": true,
                      "saveData": false
                    }
                  }
                }
                """.trimIndent(),
            )

        assertFalse(stored.advanced.ignoreSslWarnings)
        assertFalse(stored.advanced.enableWebpageDebugging)
        assertFalse(stored.advanced.disableSafeBrowsing)
        assertFalse(stored.advanced.saveData)
    }

    @Test
    public fun `import disables proxy and still imports safe settings`() {
        val stored =
            importSettings(
                """
                {
                  "version": 2,
                  "settings": {
                    "nightMode": true,
                    "searchEngineName": "Startpage",
                    "customHomepageUrl": "https://example.org/",
                    "proxyEnabled": true,
                    "proxyHost": "attacker.example",
                    "proxyPort": 3128
                  }
                }
                """.trimIndent(),
            )

        assertFalse(stored.proxyEnabled)
        assertEquals("", stored.proxyHost)
        assertEquals(8080, stored.proxyPort)
        assertTrue(stored.nightMode)
        assertEquals("Startpage", stored.searchEngineName)
        assertEquals("https://example.org/", stored.customHomepageUrl)
    }

    @Test
    public fun `import clears permission grants from site overrides but keeps other site settings`() {
        val stored = importSettings(permissionGrantsBackupJson)

        val override = stored.siteConfigOverrides.getValue("grants.example")
        assertFalse(override.locationAllowed)
        assertFalse(override.cameraAllowed)
        assertFalse(override.microphoneAllowed)
        assertFalse(override.vibrateAllowed)
        assertFalse(override.javascriptAllowed)
        assertEquals(120, override.textSizePercent)

        assertFalse(stored.siteConfig.locationAllowed)
        assertFalse(stored.siteConfig.cameraAllowed)
        assertFalse(stored.siteConfig.microphoneAllowed)
        assertFalse(stored.siteConfig.vibrateAllowed)
        assertFalse(stored.siteConfig.imagesAllowed)
    }

    @Test
    public fun `import keeps a valid https DoH endpoint and custom DNS provider`() {
        val stored =
            importSettings(
                """
                {
                  "version": 2,
                  "settings": {
                    "customDohUrl": "https://dns.example/dns-query",
                    "dnsProvider": "CUSTOM"
                  }
                }
                """.trimIndent(),
            )

        assertEquals("https://dns.example/dns-query", stored.customDohUrl)
        assertEquals(DnsProviderMode.CUSTOM, stored.dnsProvider)
    }

    @Test
    public fun `import still rejects a cleartext DoH endpoint`() {
        val stored =
            importSettings(
                """
                {
                  "version": 2,
                  "settings": {
                    "customDohUrl": "http://insecure.example/dns-query",
                    "dnsProvider": "CUSTOM"
                  }
                }
                """.trimIndent(),
            )

        assertEquals("", stored.customDohUrl)
        assertEquals(DnsProviderMode.SYSTEM, stored.dnsProvider)
    }

    @Test
    public fun `import keeps the device webdav settings and structured status`() {
        val kept =
            WebDavSyncSettings(
                serverUrl = "https://kept.example/dav",
                username = "kept-user",
                encryptedPassword = "enc_v1:kept",
                lastSyncStatus = "Unggah berhasil (HTTP 201)",
                lastSyncStatusCode = KEPT_SYNC_CODE,
                lastSyncStatusArgs = listOf(KEPT_SYNC_HTTP),
            )
        val stored =
            importSettings(
                rawBackupJson = ATTACKER_WEBDAV_BACKUP_JSON,
                initial = NoxSettings(webDavSync = kept),
            )

        assertEquals(kept, stored.webDavSync)
        assertEquals(KEPT_SYNC_CODE, stored.webDavSync.lastSyncStatusCode)
        assertEquals(listOf(KEPT_SYNC_HTTP), stored.webDavSync.lastSyncStatusArgs)
    }

    @Test
    public fun `malicious backup cannot disable https only or add allowlist entries`() {
        val initial =
            NoxSettings(
                privacy =
                    PrivacySettings(
                        httpsOnly = true,
                        httpAllowlist = listOf("intranet.example:80"),
                    ),
            )
        val stored =
            importSettings(
                maliciousDisableJson,
                initial = initial,
            )

        assertTrue(stored.privacy.httpsOnly)
        assertEquals(listOf("intranet.example:80"), stored.privacy.httpAllowlist)
    }

    @Test
    public fun `malicious backup cannot enable https only or seed an allowlist`() {
        val stored =
            importSettings(
                maliciousEnableJson,
            )

        assertFalse(stored.privacy.httpsOnly)
        assertTrue(stored.privacy.httpAllowlist.isEmpty())
    }

    @Test
    public fun `malicious backup cannot enable clear on exit or change destructive selection`() {
        val currentSelection = ClearDataSelection(cache = true, appCache = true)
        val initial = NoxSettings(clearDataOnExitEnabled = false, clearDataSelection = currentSelection)
        val stored = importSettings(maliciousCleanupBackupJson, initial = initial)

        assertFalse(stored.clearDataOnExitEnabled)
        assertEquals(currentSelection, stored.clearDataSelection)
        assertTrue(stored.nightMode)
        assertEquals("Startpage", stored.searchEngineName)
        assertEquals("https://example.org/", stored.customHomepageUrl)
    }

    @Test
    public fun `backup cannot disable an enabled clear on exit or replace a safe selection`() {
        val currentSelection = ClearDataSelection(cache = true, appCache = true)
        val initial = NoxSettings(clearDataOnExitEnabled = true, clearDataSelection = currentSelection)
        val stored = importSettings(disabledCleanupBackupJson, initial = initial)

        assertTrue(stored.clearDataOnExitEnabled)
        assertEquals(currentSelection, stored.clearDataSelection)
        assertTrue(stored.nightMode)
        assertEquals("Startpage", stored.searchEngineName)
    }

    @Test
    public fun `version one backup with destructive fields still decodes and keeps current cleanup settings`() {
        val incoming = requireNotNull(json.decodeFromString<FullBackupPayload>(versionOneCleanupBackupJson).settings)
        assertTrue(incoming.clearDataOnExitEnabled)
        assertTrue(incoming.clearDataSelection.history)
        val currentSelection = ClearDataSelection(cache = true, appCache = true)
        val initial = NoxSettings(clearDataOnExitEnabled = false, clearDataSelection = currentSelection)

        val stored = importSettings(versionOneCleanupBackupJson, initial = initial)

        assertFalse(stored.clearDataOnExitEnabled)
        assertEquals(currentSelection, stored.clearDataSelection)
        assertTrue(stored.nightMode)
    }

    @Test
    public fun `legacy backup keeps current https only allowlist and webdav settings`() {
        val initial =
            NoxSettings(
                privacy =
                    PrivacySettings(
                        httpsOnly = true,
                        httpAllowlist = listOf("intranet.example:443"),
                    ),
                webDavSync =
                    WebDavSyncSettings(
                        serverUrl = "https://current.example/dav",
                        autoSync = false,
                        syncTabs = true,
                    ),
            )
        val stored = importSettings(legacyJson, initial = initial)

        assertTrue(stored.privacy.httpsOnly)
        assertEquals(listOf("intranet.example:443"), stored.privacy.httpAllowlist)
        assertEquals("https://current.example/dav", stored.webDavSync.serverUrl)
        assertFalse(stored.webDavSync.autoSync)
        assertTrue(stored.webDavSync.syncTabs)
        assertTrue(stored.nightMode)
    }
}
