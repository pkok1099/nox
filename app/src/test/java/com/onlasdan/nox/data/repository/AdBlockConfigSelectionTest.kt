package com.onlasdan.nox.data.repository

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val FILTER_RULE = "||ads.example^"
private const val COSMETIC_DOMAIN = "example.com"
private const val COSMETIC_SELECTOR = ".ad"
private const val SUBSCRIPTION_URL = "https://lists.example/filters.txt"
private const val SCRIPT_CODE = "// ==UserScript==\nconsole.log('ok')\n"

/** Verifies the narrow config backup selection and the serializer payload shape it produces. */
public class AdBlockConfigSelectionTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    /** Verifies only scripts and ad filters are selected by the config transfer. */
    @Test
    public fun `config selection includes only scripts and ad filters`() {
        assertTrue(AD_BLOCK_CONFIG_SELECTION.scripts)
        assertTrue(AD_BLOCK_CONFIG_SELECTION.adFilters)
        assertFalse(AD_BLOCK_CONFIG_SELECTION.favorites)
        assertFalse(AD_BLOCK_CONFIG_SELECTION.bookmarks)
        assertFalse(AD_BLOCK_CONFIG_SELECTION.settings)
        assertFalse(AD_BLOCK_CONFIG_SELECTION.history)
        assertFalse(AD_BLOCK_CONFIG_SELECTION.tabs)
        assertFalse(AD_BLOCK_CONFIG_SELECTION.downloads)
        assertFalse(AD_BLOCK_CONFIG_SELECTION.savedPasswords)
        assertFalse(AD_BLOCK_CONFIG_SELECTION.savedPages)
        assertFalse(AD_BLOCK_CONFIG_SELECTION.searchHistory)
    }

    /** Verifies only the exact narrow selection takes the dedicated config transfer path. */
    @Test
    public fun `only the exact config selection is recognized`() {
        assertTrue(AD_BLOCK_CONFIG_SELECTION.isAdBlockConfigOnly())
        assertFalse(FullBackupSelection().isAdBlockConfigOnly())
        assertFalse(AD_BLOCK_CONFIG_SELECTION.copy(settings = true).isAdBlockConfigOnly())
        assertFalse(AD_BLOCK_CONFIG_SELECTION.copy(scripts = false).isAdBlockConfigOnly())
        assertFalse(AD_BLOCK_CONFIG_SELECTION.copy(adFilters = false).isAdBlockConfigOnly())
    }

    /** Verifies a config-only payload round trips scripts, filters and subscriptions, and nothing else. */
    @Test
    public fun `config payload round trips only filters scripts and subscriptions`() {
        val payload =
            FullBackupPayload(
                settings = null,
                scripts =
                    listOf(
                        ExportedUserScript(name = "Reader helper", code = SCRIPT_CODE, enabled = false),
                    ),
                customAdFilters = listOf(FILTER_RULE),
                customCosmeticAdSelectors = mapOf(COSMETIC_DOMAIN to listOf(COSMETIC_SELECTOR)),
                adSubscriptions =
                    listOf(ExportedAdSubscription(name = "List", url = SUBSCRIPTION_URL, enabled = true)),
            )

        val decoded =
            json.decodeFromString<FullBackupPayload>(
                json.encodeToString(FullBackupPayload.serializer(), payload),
            )

        assertOnlyConfigPayload(decoded = decoded)
    }

    /** Asserts the payload only carries the config fields and keeps every other type empty. */
    private fun assertOnlyConfigPayload(decoded: FullBackupPayload) {
        assertNull(decoded.settings)
        assertEquals(1, decoded.scripts.size)
        assertEquals(SCRIPT_CODE, decoded.scripts.single().code)
        assertEquals(listOf(FILTER_RULE), decoded.customAdFilters)
        assertEquals(listOf(COSMETIC_SELECTOR), decoded.customCosmeticAdSelectors.getValue(COSMETIC_DOMAIN))
        assertEquals(SUBSCRIPTION_URL, decoded.adSubscriptions.single().url)
        assertTrue(decoded.bookmarks.isEmpty())
        assertTrue(decoded.history.isEmpty())
        assertTrue(decoded.tabs.isEmpty())
        assertTrue(decoded.downloads.isEmpty())
        assertTrue(decoded.savedPasswords.isEmpty())
        assertTrue(decoded.savedPages.isEmpty())
        assertTrue(decoded.searchHistory.isEmpty())
    }
}
