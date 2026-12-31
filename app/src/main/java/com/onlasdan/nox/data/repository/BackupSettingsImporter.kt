package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.model.DnsProviderMode
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.PrivacySettings
import com.onlasdan.nox.data.model.SiteConfig

/** Imports the settings and ad filters of a full backup into [SettingsRepository]. */
internal class BackupSettingsImporter(
    private val updateSettings: suspend (transform: (NoxSettings) -> NoxSettings) -> Unit,
) {
    internal constructor(settingsRepository: SettingsRepository) : this(
        updateSettings = { transform -> settingsRepository.updateSettings(transform) },
    )

    /**
     * Imports the settings and ad filters of a full backup and returns how
     * many custom ad filters plus cosmetic selectors were actually added.
     */
    suspend fun importBackupSettings(
        payload: FullBackupPayload,
        importSettings: Boolean,
        importAdFilters: Boolean,
    ): Int {
        val incoming = payload.settings
        return if (importSettings && incoming != null) {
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
    ): Int {
        val requestedFilters =
            if (importAdFilters) {
                (incoming.customAdFilters + payload.customAdFilters).distinct()
            } else {
                null
            }
        var addedFilters = 0
        updateSettings { current ->
            val sanitized = sanitizeIncomingSettings(incoming = incoming, current = current)
            val updated =
                sanitized.copy(
                    webDavSync = current.webDavSync,
                    customAdFilters = mergedCustomAdFilters(current, requestedFilters),
                    customCosmeticAdSelectors = mergedCosmeticSelectors(current, payload, importAdFilters),
                )
            addedFilters = addedAdFilters(before = current, after = updated)
            updated
        }
        return addedFilters
    }

    /** Imports only the ad filters of a full backup when settings are not imported. */
    private suspend fun importBackupAdFiltersOnly(payload: FullBackupPayload, importAdFilters: Boolean): Int {
        val hasAdFilterChanges =
            payload.customAdFilters.isNotEmpty() || payload.customCosmeticAdSelectors.isNotEmpty()
        if (!importAdFilters || !hasAdFilterChanges) {
            return 0
        }
        var addedFilters = 0
        updateSettings { current ->
            val updated =
                current.copy(
                    customAdFilters = (current.customAdFilters + payload.customAdFilters).distinct(),
                    customCosmeticAdSelectors =
                        mergeCosmeticMaps(
                            current.customCosmeticAdSelectors,
                            payload.customCosmeticAdSelectors,
                        ),
                )
            addedFilters = addedAdFilters(before = current, after = updated)
            updated
        }
        return addedFilters
    }

    /** Returns the custom filters after applying the requested backup merge. */
    private fun mergedCustomAdFilters(current: NoxSettings, requestedFilters: List<String>?): List<String> =
        if (requestedFilters != null) {
            (current.customAdFilters + requestedFilters).distinct()
        } else {
            current.customAdFilters
        }

    /** Returns the cosmetic selectors after applying the requested backup merge. */
    private fun mergedCosmeticSelectors(
        current: NoxSettings,
        payload: FullBackupPayload,
        importAdFilters: Boolean,
    ): Map<String, List<String>> =
        if (importAdFilters) {
            mergeCosmeticMaps(current.customCosmeticAdSelectors, payload.customCosmeticAdSelectors)
        } else {
            current.customCosmeticAdSelectors
        }

    /**
     * Counts the custom filters and cosmetic selectors that [after] adds to
     * [before]. Both merged collections are already distinct, so entries
     * missing from the current settings are exactly the newly inserted ones.
     */
    private fun addedAdFilters(before: NoxSettings, after: NoxSettings): Int {
        val addedCustomFilters =
            after.customAdFilters.count { filter -> filter !in before.customAdFilters }
        val addedCosmeticSelectors =
            after.customCosmeticAdSelectors.entries.sumOf { (domain, selectors) ->
                val existing = before.customCosmeticAdSelectors[domain].orEmpty().toSet()
                selectors.count { selector -> selector !in existing }
            }
        return addedCustomFilters + addedCosmeticSelectors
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
     * HTTPS-only and its HTTP allowlist are never changed by a backup or WebDAV payload: the
     * values from [current] are kept, so an untrusted payload cannot disable the protection or
     * add a cleartext origin to it. The destructive cleanup settings are kept the same way:
     * an untrusted payload cannot enable clear-on-exit or choose which data it is allowed to
     * erase when the selection is later applied manually.
     */
    internal fun sanitizeIncomingSettings(incoming: NoxSettings, current: NoxSettings): NoxSettings {
        val rejectDoh = incoming.customDohUrl.trim().let { it.isNotBlank() && !isHttpsUrlWithHost(it) }
        val acceptedDohUrl = incoming.customDohUrl.takeUnless { rejectDoh }.orEmpty()
        val acceptedDnsProvider = incoming.dnsProvider.takeUnless { rejectDoh } ?: DnsProviderMode.SYSTEM
        return incoming.copy(
            clearDataOnExitEnabled = current.clearDataOnExitEnabled,
            clearDataSelection = current.clearDataSelection,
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
            privacy = preserveHttpsOnly(incoming.privacy, current.privacy),
            siteConfig = incoming.siteConfig.withoutPermissionGrants(),
            siteConfigOverrides =
                incoming.siteConfigOverrides.mapValues { (_, config) -> config.withoutPermissionGrants() },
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

/** Keeps the current HTTPS-only opt-in and allowlist regardless of the incoming payload. */
internal fun preserveHttpsOnly(incoming: PrivacySettings, current: PrivacySettings): PrivacySettings =
    incoming.copy(
        httpsOnly = current.httpsOnly,
        httpAllowlist = current.httpAllowlist,
    )
