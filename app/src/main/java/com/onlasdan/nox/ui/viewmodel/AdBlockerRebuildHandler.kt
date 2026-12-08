package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.local.AdFilterSubscriptionEntity
import com.onlasdan.nox.data.repository.NoxSettings
import com.onlasdan.nox.webview.WebViewPool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MutableStateFlow
import kotlinx.coroutines.withContext

/**
 * Rebuilds the ad blocker rules in the web view pool.
 */
internal class AdBlockerRebuildHandler(
    private val getWebViewPool: () -> WebViewPool?,
    private val activeAdRuleCount: MutableStateFlow<Int>,
) {
    /** Rebuilds the ad blocker rules for the given settings and subscriptions. */
    public fun rebuildAdBlocker(cfg: NoxSettings, subs: List<AdFilterSubscriptionEntity>) {
        val pool = getWebViewPool() ?: return
        val enabledSubTexts = subs.filter { it.enabled && it.rulesText.isNotBlank() }.map { it.rulesText }
        pool.updateAdBlocker(
            enabled = cfg.adBlockingEnabled || cfg.siteConfig.adBlocking,
            includeBuiltin = cfg.adBlockBuiltinFilters,
            customFilters = cfg.customAdFilters,
            customCosmeticByDomain = cfg.customCosmeticAdSelectors,
            subscriptionRulesTexts = enabledSubTexts,
        )
        activeAdRuleCount.value = pool.totalAdRules()
    }

    /** Rebuilds the ad blocker rules off the main thread. */
    public suspend fun rebuildAdBlockerAsync(cfg: NoxSettings, subs: List<AdFilterSubscriptionEntity>) {
        val pool = getWebViewPool() ?: return
        val enabledSubTexts = subs.filter { it.enabled && it.rulesText.isNotBlank() }.map { it.rulesText }
        val total =
            withContext(Dispatchers.Default) {
                pool.updateAdBlocker(
                    enabled = cfg.adBlockingEnabled || cfg.siteConfig.adBlocking,
                    includeBuiltin = cfg.adBlockBuiltinFilters,
                    customFilters = cfg.customAdFilters,
                    customCosmeticByDomain = cfg.customCosmeticAdSelectors,
                    subscriptionRulesTexts = enabledSubTexts,
                )
                pool.totalAdRules()
            }
        activeAdRuleCount.value = total
    }
}
