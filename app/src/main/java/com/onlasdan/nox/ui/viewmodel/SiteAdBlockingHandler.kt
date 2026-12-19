package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import androidx.annotation.StringRes
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.effectiveSiteConfigFor
import com.onlasdan.nox.i18n.AppLanguage

/**
 * Toggles the per-site ad blocking override in the settings.
 */
internal class SiteAdBlockingHandler(
    private val application: Application,
    private val language: () -> String,
    private val onToast: (String) -> Unit,
) {
    private fun message(
        @StringRes resId: Int,
        vararg args: Any,
    ): String =
        AppLanguage.localizedString(
            base = application,
            value = language(),
            id = resId,
            args = args,
        )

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
        val resId =
            if (enabledAfter) {
                R.string.msg_site_blocker_enabled
            } else {
                R.string.msg_site_blocker_paused
            }
        onToast(message(resId, clean))
    }
}
