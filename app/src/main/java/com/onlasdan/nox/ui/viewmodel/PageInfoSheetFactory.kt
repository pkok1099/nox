package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.webview.HttpsOnlyAllowlist
import com.onlasdan.nox.webview.HttpsOnlyEnforcement

/** Builds the page info sheet without coupling its HTTPS-only flags to the handler. */
internal fun buildPageInfoSheet(
    tab: BrowserTab,
    cfg: NoxSettings,
    state: BrowserState,
): NoxSheet.PageInfoSheet {
    val isHttps = tab.url.startsWith(HTTPS_SCHEME_PREFIX, ignoreCase = true)
    val tlsBypass = HttpsOnlyEnforcement.allowTlsBypass(cfg)
    return NoxSheet.PageInfoSheet(
        pageTitle = tab.title,
        url = tab.url.ifBlank { "nox://home" },
        domain = tab.domain,
        isHttps = isHttps,
        blockedCount = state.networkBufferHandler.tabBlockedCounts.value[tab.id] ?: 0,
        sessionBlockedCount = state.blockedSessionCountMutable.value,
        isAdBlockActive = effectiveAdBlocking(cfg, tab.domain),
        httpsOnlyEnabled = cfg.privacy.httpsOnly,
        httpAllowlisted = isHttpAllowlisted(cfg, tab),
        sslBypass = isSslBypassShown(cfg, isHttps, tlsBypass),
        sslBypassBlocked = isSslBypassBlocked(cfg, isHttps, tlsBypass),
        blocked = isHttpsOnlyBlocked(cfg, tab),
        upgradeFailed = isHttpsOnlyUpgradeFailed(cfg, tab),
    )
}

private fun effectiveAdBlocking(cfg: NoxSettings, domain: String): Boolean {
    val overrideBlock = cfg.siteConfigOverrides[domain.lowercase()]?.adBlocking
    return overrideBlock ?: (cfg.adBlockingEnabled || cfg.siteConfig.adBlocking)
}

private fun isHttpAllowlisted(cfg: NoxSettings, tab: BrowserTab): Boolean =
    cfg.privacy.httpsOnly && HttpsOnlyAllowlist.contains(tab.url, cfg)

private fun isSslBypassShown(
    cfg: NoxSettings,
    isHttps: Boolean,
    tlsBypass: Boolean,
): Boolean = isHttps && !cfg.privacy.httpsOnly && tlsBypass

private fun isSslBypassBlocked(
    cfg: NoxSettings,
    isHttps: Boolean,
    tlsBypass: Boolean,
): Boolean = isHttps && cfg.privacy.httpsOnly && cfg.advanced.ignoreSslWarnings && !tlsBypass

private fun isHttpsOnlyBlocked(cfg: NoxSettings, tab: BrowserTab): Boolean =
    cfg.privacy.httpsOnly && tab.httpsOnlyBlock != null

private fun isHttpsOnlyUpgradeFailed(cfg: NoxSettings, tab: BrowserTab): Boolean =
    cfg.privacy.httpsOnly && tab.httpsOnlyUpgradeFailed
