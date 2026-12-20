package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.model.NoxSettings
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

private const val EXISTING_FILTER = "||existing.example^"
private const val IMPORTED_FILTER = "||imported.example^"
private const val COSMETIC_DOMAIN = "example.com"
private const val EXISTING_SELECTOR = ".existing"
private const val IMPORTED_SELECTOR = ".imported"
private const val MANUAL_INTERVAL = "Manual"
private const val IMPORTED_INTERVAL = "Every week"

/** Verifies a config-scoped import merges ad filters without importing any other setting. */
public class AdBlockConfigImportTest {
    /** Imports only ad filters from [payload] into [initial] and returns the stored settings. */
    private fun importFiltersOnly(payload: FullBackupPayload, initial: NoxSettings): NoxSettings {
        var stored = initial
        val importer = BackupSettingsImporter { transform -> stored = transform(stored) }
        runBlocking {
            importer.importBackupSettings(payload = payload, importSettings = false, importAdFilters = true)
        }
        return stored
    }

    /** Verifies filters merge while night mode and the filter interval stay untouched. */
    @Test
    public fun `ad filter only import merges filters and leaves settings alone`() {
        val initial =
            NoxSettings(
                nightMode = false,
                customAdFilters = listOf(EXISTING_FILTER),
                customCosmeticAdSelectors = mapOf(COSMETIC_DOMAIN to listOf(EXISTING_SELECTOR)),
                adFilterUpdateInterval = MANUAL_INTERVAL,
            )
        val payload =
            FullBackupPayload(
                settings = NoxSettings(nightMode = true, adFilterUpdateInterval = IMPORTED_INTERVAL),
                customAdFilters = listOf(IMPORTED_FILTER),
                customCosmeticAdSelectors =
                    mapOf(COSMETIC_DOMAIN to listOf(EXISTING_SELECTOR, IMPORTED_SELECTOR)),
            )

        val stored = importFiltersOnly(payload = payload, initial = initial)

        assertEquals(listOf(EXISTING_FILTER, IMPORTED_FILTER), stored.customAdFilters)
        assertEquals(
            listOf(EXISTING_SELECTOR, IMPORTED_SELECTOR),
            stored.customCosmeticAdSelectors.getValue(COSMETIC_DOMAIN),
        )
        assertFalse(stored.nightMode)
        assertEquals(MANUAL_INTERVAL, stored.adFilterUpdateInterval)
    }

    /** Verifies no ad filter changes are applied when ad filter import is disabled. */
    @Test
    public fun `disabled ad filter import leaves filters alone`() {
        val initial = NoxSettings(customAdFilters = listOf(EXISTING_FILTER))
        var stored = initial
        val importer = BackupSettingsImporter { transform -> stored = transform(stored) }
        runBlocking {
            importer.importBackupSettings(
                payload =
                    FullBackupPayload(
                        customAdFilters = listOf(IMPORTED_FILTER),
                        adSubscriptions =
                            listOf(
                                ExportedAdSubscription(name = "List", url = "https://lists.example/a.txt"),
                            ),
                    ),
                importSettings = false,
                importAdFilters = false,
            )
        }
        assertEquals(listOf(EXISTING_FILTER), stored.customAdFilters)
    }
}
