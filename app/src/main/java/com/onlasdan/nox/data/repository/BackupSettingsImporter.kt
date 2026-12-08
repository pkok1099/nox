package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.model.NoxSettings

/** Imports the settings and ad filters of a full backup into [SettingsRepository]. */
internal class BackupSettingsImporter(private val settingsRepository: SettingsRepository) {
    /** Imports the settings and ad filters of a full backup. */
    suspend fun importBackupSettings(
        payload: FullBackupPayload,
        importSettings: Boolean,
        importAdFilters: Boolean,
    ) {
        val incoming = payload.settings
        if (importSettings && incoming != null) {
            applyBackupSettings(incoming, payload, importAdFilters)
        } else {
            importBackupAdFiltersOnly(payload, importAdFilters)
        }
    }

    /** Applies the settings of a full backup, merging ad filters when requested. */
    private suspend fun applyBackupSettings(
        incoming: NoxSettings,
        payload: FullBackupPayload,
        importAdFilters: Boolean,
    ) {
        settingsRepository.updateSettings { current ->
            incoming.copy(
                webDavSync = current.webDavSync,
                customAdFilters =
                    if (importAdFilters) {
                        (current.customAdFilters + incoming.customAdFilters + payload.customAdFilters).distinct()
                    } else {
                        current.customAdFilters
                    },
                customCosmeticAdSelectors =
                    if (importAdFilters) {
                        mergeCosmeticMaps(current.customCosmeticAdSelectors, payload.customCosmeticAdSelectors)
                    } else {
                        current.customCosmeticAdSelectors
                    },
            )
        }
    }

    /** Imports only the ad filters of a full backup when settings are not imported. */
    private suspend fun importBackupAdFiltersOnly(payload: FullBackupPayload, importAdFilters: Boolean) {
        val hasAdFilterChanges =
            payload.customAdFilters.isNotEmpty() || payload.customCosmeticAdSelectors.isNotEmpty()
        if (importAdFilters && hasAdFilterChanges) {
            settingsRepository.updateSettings { current ->
                current.copy(
                    customAdFilters = (current.customAdFilters + payload.customAdFilters).distinct(),
                    customCosmeticAdSelectors =
                        mergeCosmeticMaps(
                            current.customCosmeticAdSelectors,
                            payload.customCosmeticAdSelectors,
                        ),
                )
            }
        }
    }

    /** Merges two cosmetic-selector maps, deduplicating selectors per domain. */
    private fun mergeCosmeticMaps(
        base: Map<String, List<String>>,
        extra: Map<String, List<String>>,
    ): Map<String, List<String>> {
        val out = base.toMutableMap()
        extra.forEach { (domain, selectors) ->
            out[domain] = (out[domain].orEmpty() + selectors).distinct()
        }
        return out
    }
}
