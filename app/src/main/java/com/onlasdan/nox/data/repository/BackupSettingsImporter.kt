package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.model.DnsProviderMode
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.SiteConfig

/** Imports the settings and ad filters of a full backup into [SettingsRepository]. */
internal class BackupSettingsImporter(
    private val updateSettings: suspend (transform: (NoxSettings) -> NoxSettings) -> Unit,
) {
    internal constructor(settingsRepository: SettingsRepository) : this(
        updateSettings = { transform -> settingsRepository.updateSettings(transform) },
    )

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
        val sanitized = sanitizeIncomingSettings(incoming)
        updateSettings { current ->
            sanitized.copy(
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
            updateSettings { current ->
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

    /**
     * Neutralizes security-sensitive fields of a restored backup in one place.
     *
     * SECURITY: a backup (or a WebDAV sync payload) supplies the whole settings object. A
     * custom DoH endpoint or proxy decides where every later connection resolves, TLS
     * validation is disabled by [com.onlasdan.nox.data.model.AdvancedSettings.ignoreSslWarnings],
     * and per-site permission overrides can auto-grant location, camera and microphone access.
     * Only an https DoH endpoint with a host is kept; proxy, TLS/debugging switches and
     * per-site permission grants are always reset. The remaining settings are still imported.
     */
    internal fun sanitizeIncomingSettings(incoming: NoxSettings): NoxSettings {
        val dohUrl = incoming.customDohUrl.trim()
        val rejectDoh = dohUrl.isNotBlank() && !isHttpsUrlWithHost(dohUrl)
        val acceptedDohUrl = incoming.customDohUrl.takeUnless { rejectDoh }.orEmpty()
        val acceptedDnsProvider = incoming.dnsProvider.takeUnless { rejectDoh } ?: DnsProviderMode.SYSTEM
        return incoming.copy(
            advanced =
                incoming.advanced.copy(
                    ignoreSslWarnings = false,
                    enableWebpageDebugging = false,
                    disableSafeBrowsing = false,
                ),
            proxyEnabled = false,
            proxyHost = "",
            proxyPort = NoxSettings().proxyPort,
            customDohUrl = acceptedDohUrl,
            dnsProvider = acceptedDnsProvider,
            siteConfig = incoming.siteConfig.withoutPermissionGrants(),
            siteConfigOverrides =
                incoming.siteConfigOverrides.mapValues { (_, config) ->
                    config.withoutPermissionGrants()
                },
        )
    }

    /** Clears per-site device permission grants while preserving the rest of the config. */
    private fun SiteConfig.withoutPermissionGrants(): SiteConfig =
        copy(
            locationAllowed = false,
            cameraAllowed = false,
            microphoneAllowed = false,
            vibrateAllowed = false,
        )
}
