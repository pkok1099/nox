package com.onlasdan.nox.webview

/**
 * The HTTP origin that was upgraded to HTTPS for one tab navigation.
 *
 * The original URL is kept only in memory for an explicit user recovery
 * action. It never enters settings, backup or diagnostics.
 */
internal data class UpgradeProvenance(
    /** The original plain HTTP URL that triggered the upgrade. */
    val originalHttpUrl: String,
    /** The HTTPS URL that was actually loaded. */
    val upgradedUrl: String,
)

/** Returns whether [url] belongs to the same upgraded navigation chain. */
internal fun UpgradeProvenance.matches(url: String): Boolean {
    if (url == originalHttpUrl || url == upgradedUrl) {
        return true
    }
    val targetHost = HttpsOnlyUrlParser.parse(url)?.host ?: return false
    val originalHost = HttpsOnlyUrlParser.parse(originalHttpUrl)?.host ?: return false
    return targetHost == originalHost
}
