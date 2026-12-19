package com.onlasdan.nox.ui.screens

import androidx.annotation.StringRes
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.DnsProviderMode

/**
 * Resource mappings for stored setting switches, site config modes and customization options.
 *
 * Stored values stay untouched; unknown values return `null` so the UI can show the raw value.
 */
internal object SettingsOptionLabels {
    /**
     * Returns the display label of a stored per-site permission mode.
     * @param value the stored site config mode.
     * @return the string resource of the display label, or `null` when unknown.
     */
    @StringRes
    internal fun siteConfigMode(value: String): Int? =
        when (value) {
            "Allowed" -> R.string.prefs_value_allowed
            "Blocked" -> R.string.prefs_value_blocked
            "Ask first" -> R.string.prefs_value_ask_first
            "Allowed, except third party" -> R.string.prefs_value_allowed_except_third_party
            else -> null
        }

    /**
     * Returns the display name of a stored DNS provider.
     * @param mode the stored DNS provider.
     * @return the string resource of the display name.
     */
    @StringRes
    internal fun dnsProvider(mode: DnsProviderMode): Int =
        when (mode) {
            DnsProviderMode.SYSTEM -> R.string.prefs_value_system_default
            DnsProviderMode.CLOUDFLARE -> R.string.prefs_dns_provider_cloudflare
            DnsProviderMode.GOOGLE -> R.string.prefs_dns_provider_google
            DnsProviderMode.QUAD9 -> R.string.prefs_dns_provider_quad9
            DnsProviderMode.ADGUARD -> R.string.prefs_dns_provider_adguard
            DnsProviderMode.CUSTOM -> R.string.prefs_dns_provider_custom
        }

    /**
     * Returns the description of a stored DNS provider.
     * @param mode the stored DNS provider.
     * @return the string resource of the description.
     */
    @StringRes
    internal fun dnsProviderDescription(mode: DnsProviderMode): Int =
        when (mode) {
            DnsProviderMode.SYSTEM -> R.string.prefs_dns_desc_system
            DnsProviderMode.CLOUDFLARE -> R.string.prefs_dns_desc_cloudflare
            DnsProviderMode.GOOGLE -> R.string.prefs_dns_desc_google
            DnsProviderMode.QUAD9 -> R.string.prefs_dns_desc_quad9
            DnsProviderMode.ADGUARD -> R.string.prefs_dns_desc_adguard
            DnsProviderMode.CUSTOM -> R.string.prefs_dns_desc_custom
        }

    /**
     * Returns the display name for a raw DNS provider label, if it matches a stored provider.
     * @param raw the raw label, for example a test endpoint label.
     * @return the string resource of the display name, or `null` when unknown.
     */
    @StringRes
    internal fun dnsProviderName(raw: String): Int? =
        DnsProviderMode.entries.firstOrNull { mode -> mode.displayName == raw }?.let { mode ->
            dnsProvider(mode = mode)
        }

    /**
     * Returns the display label of a stored toolbar UI mode.
     * @param value the stored toolbar UI mode.
     * @return the string resource of the display label, or `null` when unknown.
     */
    @StringRes
    internal fun toolbarUiMode(value: String): Int? =
        if (value == "Sandwich") {
            R.string.prefs_value_sandwich
        } else {
            null
        }

    /**
     * Returns the display label of a stored customization option.
     * @param value the stored customization option.
     * @return the string resource of the display label, or `null` when unknown.
     */
    @StringRes
    internal fun customizationOption(value: String): Int? = customizationOptionResources[value]

    /**
     * Returns the label of a boolean on/off setting.
     * @param checked whether the setting is enabled.
     * @return the string resource of the label.
     */
    @StringRes
    internal fun onOff(checked: Boolean): Int =
        if (checked) {
            R.string.tabs_active_badge
        } else {
            R.string.prefs_value_off
        }

    /**
     * Returns the label of a boolean allow/block setting.
     * @param allowed whether the permission is allowed.
     * @return the string resource of the label.
     */
    @StringRes
    internal fun allowed(allowed: Boolean): Int =
        if (allowed) {
            R.string.prefs_value_allowed
        } else {
            R.string.prefs_value_blocked
        }

    /**
     * Returns the label of a boolean dark/light setting.
     * @param dark whether dark mode is active.
     * @return the string resource of the label.
     */
    @StringRes
    internal fun themeMode(dark: Boolean): Int =
        if (dark) {
            R.string.prefs_value_dark
        } else {
            R.string.prefs_value_light
        }

    private val customizationOptionResources: Map<String, Int> =
        mapOf(
            "Adaptive" to R.string.prefs_value_adaptive,
            "Fixed" to R.string.prefs_value_fixed,
            "Line" to R.string.prefs_value_line,
            "Filled" to R.string.prefs_value_filled,
            "Light" to R.string.prefs_value_light,
            "Dark" to R.string.prefs_value_dark,
            "Top" to R.string.prefs_value_top,
            "Center" to R.string.prefs_value_center,
            "Blur" to R.string.prefs_value_blur,
            "Solid" to R.string.prefs_value_solid,
            "Transparan" to R.string.prefs_value_transparent,
            "Text" to R.string.prefs_value_text,
            "Transparent" to R.string.prefs_value_transparent,
            "Show" to R.string.prefs_value_show,
            "Hide" to R.string.prefs_value_hide,
            "Custom" to R.string.prefs_value_custom,
            "None" to R.string.prefs_value_none,
        )
}
