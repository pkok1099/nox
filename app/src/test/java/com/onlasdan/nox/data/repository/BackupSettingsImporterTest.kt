package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.model.DnsProviderMode
import com.onlasdan.nox.data.model.NoxSettings
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression tests for the security sanitization of imported backup settings:
 * untrusted JSON must not enable TLS bypasses, proxies or per-site permission grants,
 * while ordinary settings still come through.
 */
public class BackupSettingsImporterTest {
    private val json = Json { ignoreUnknownKeys = true }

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
        val stored =
            importSettings(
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
                """.trimIndent(),
            )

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
}
