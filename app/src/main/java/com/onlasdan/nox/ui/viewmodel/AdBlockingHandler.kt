package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.effectiveSiteConfigFor
import com.onlasdan.nox.ui.state.NoxRoute
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Toggles ad blocking, filters and subscriptions, and marks ads.
 */
internal class AdBlockingHandler(
    private val state: BrowserState,
    private val siteAdBlockingHandler: SiteAdBlockingHandler,
) {
    /**
     * Toggles the ad blocking.
     */
    public fun toggleAdBlocking() {
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                val next = !cfg.adBlockingEnabled
                cfg.copy(adBlockingEnabled = next, siteConfig = cfg.siteConfig.copy(adBlocking = next))
            }
        }
    }

    /**
     * Toggles the site ad blocking.
     * @param domain the domain.
     */
    public fun toggleSiteAdBlocking(domain: String) {
        val clean = domain.trim().lowercase()
        if (clean.isEmpty()) {
            return
        }
        state.scope.launch {
            var enabledAfter = true
            state.repository.updateSettings { cfg ->
                enabledAfter = !cfg.effectiveSiteConfigFor(clean).adBlocking
                state.siteAdBlockingHandler.toggleSiteAdBlockingInSettings(cfg, clean, enabledAfter)
            }
            state.siteAdBlockingHandler.showSiteAdBlockingToast(clean, enabledAfter)
            val currentTab = state.activeTab.value
            val shouldReloadTab =
                currentTab != null &&
                    !currentTab.isHomepage &&
                    currentTab.domain.equals(clean, ignoreCase = true)
            if (shouldReloadTab) {
                currentTab.let { state.webViewPool?.reload(it.id) }
            }
        }
    }

    /**
     * Toggles the builtin ad filters.
     */
    public fun toggleBuiltinAdFilters() {
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                val next = !cfg.adBlockBuiltinFilters
                cfg.copy(
                    adBlockBuiltinFilters = next,
                    adBlockingEnabled =
                        if (next) {
                            true
                        } else {
                            cfg.adBlockingEnabled
                        },
                )
            }
        }
    }

    /**
     * Inserts the custom ad filter.
     * @param rule the rule.
     */
    public fun addCustomAdFilter(rule: String) {
        val clean = rule.trim()
        if (clean.isEmpty()) {
            return
        }
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                cfg.copy(
                    adBlockingEnabled = true,
                    customAdFilters = (cfg.customAdFilters + clean).distinct(),
                )
            }
        }
        state.showToast(state.localizedString(R.string.msg_ad_filter_added, clean))
    }

    /**
     * Deletes the custom ad filter.
     * @param rule the rule.
     */
    public fun removeCustomAdFilter(rule: String) {
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                cfg.copy(customAdFilters = cfg.customAdFilters.filterNot { it == rule })
            }
        }
    }

    /**
     * Deletes the cosmetic ad selector.
     * @param domain the domain.
     * @param selector the selector.
     */
    public fun removeCosmeticAdSelector(domain: String, selector: String) {
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                val map = cfg.customCosmeticAdSelectors.toMutableMap()
                val nextList = map[domain].orEmpty().filterNot { it == selector }
                if (nextList.isEmpty()) {
                    map.remove(domain)
                } else {
                    map[domain] = nextList
                }
                cfg.copy(customCosmeticAdSelectors = map)
            }
        }
    }

    /**
     * Starts the mark as ad.
     */
    public fun startMarkAsAd() {
        val tab = state.activeTab.value?.takeIf { !it.isHomepage && it.url.isNotBlank() }
        if (tab == null) {
            state.showToast(state.localizedString(TOAST_OPEN_PAGE_FIRST))
            return
        }
        state.collapsePillPanel()
        state.navigateEventMutable.value = NoxRoute.Browser
        val ok = state.webViewPool?.startMarkAsAdPicker(tab.id) == true
        if (ok) {
            state.showToast(state.localizedString(R.string.msg_mark_ad_prompt))
        }
    }

    // --- Userscripts Actions ---

    /**
     * Toggles the ad subscription.
     * @param id the id.
     * @param enabled the enabled.
     */
    public fun toggleAdSubscription(id: Long, enabled: Boolean) {
        state.scope.launch { state.repository.setAdSubscriptionEnabled(id, enabled) }
    }

    /**
     * Deletes the ad subscription.
     * @param id the id.
     */
    public fun deleteAdSubscription(id: Long) {
        state.scope.launch { state.repository.deleteAdSubscription(id) }
    }
}
