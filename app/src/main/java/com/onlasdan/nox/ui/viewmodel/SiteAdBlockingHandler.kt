package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.effectiveSiteConfigFor

/**
 * Toggles the per-site ad blocking override in the settings.
 */
internal class SiteAdBlockingHandler(private val onToast: (String) -> Unit) {
    /**
     * Toggles the ad blocking override of one site in the settings.
     * @param cfg the current settings.
     * @param clean the normalized domain.
     * @param enabledAfter whether ad blocking is enabled after the toggle.
     */
    public fun toggleSiteAdBlockingInSettings(
        cfg: NoxSettings,
        clean: String,
        enabledAfter: Boolean,
    ): NoxSettings {
        val currentSite = cfg.effectiveSiteConfigFor(clean)
        val nextMap = cfg.siteConfigOverrides.toMutableMap()
        nextMap[clean] = currentSite.copy(adBlocking = enabledAfter)
        return cfg.copy(siteConfigOverrides = nextMap)
    }

    /**
     * Shows the toast for toggling site ad blocking.
     * @param clean the normalized domain.
     * @param enabledAfter whether ad blocking is enabled after the toggle.
     */
    public fun showSiteAdBlockingToast(clean: String, enabledAfter: Boolean) {
        onToast(
            if (enabledAfter) {
                "Pemblokir konten aktif untuk $clean."
            } else {
                "Pemblokir konten dijeda untuk $clean."
            },
        )
    }
}
