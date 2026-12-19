package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import androidx.annotation.StringRes
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.TabEntity
import com.onlasdan.nox.data.model.HomepageMode
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.i18n.AppLanguage
import com.onlasdan.nox.ui.state.BrowserTab

/**
 * Pure tab construction helpers: initial tabs for each homepage mode and
 * conversion of the current tabs into entities for persistence.
 */
internal class TabInitialHandler(private val application: Application) {
    private fun title(
        @StringRes resId: Int,
        cfg: NoxSettings,
    ): String =
        AppLanguage.localizedString(
            base = application,
            value = cfg.language,
            id = resId,
        )

    /**
     * Creates the initial tab for the webpage homepage mode.
     * @param id the tab id.
     * @param cfg the current settings.
     * @param incognito whether the tab is incognito.
     */
    private fun webpageInitialTab(
        id: Long,
        cfg: NoxSettings,
        incognito: Boolean,
    ): BrowserTab {
        val url = cfg.customHomepageUrl.ifBlank { "https://developer.android.com" }
        val dom = UrlHelper.extractDomain(url)
        return BrowserTab(
            id = id,
            title = dom,
            url = url,
            domain = dom,
            isHomepage = false,
            isIncognito = incognito,
            isDesktopSite = cfg.desktopSiteGlobal,
        )
    }

    /**
     * Creates the initial tab for the blank homepage mode.
     * @param id the tab id.
     * @param cfg the current settings.
     * @param incognito whether the tab is incognito.
     */
    private fun blankInitialTab(
        id: Long,
        cfg: NoxSettings,
        incognito: Boolean,
    ): BrowserTab =
        BrowserTab(
            id = id,
            title = title(R.string.msg_blank_page_title, cfg),
            url = "about:blank",
            domain = "nox.",
            isHomepage = true,
            isIncognito = incognito,
            isDesktopSite = cfg.desktopSiteGlobal,
        )

    /**
     * Creates the initial tab for the default homepage mode.
     * @param id the tab id.
     * @param cfg the current settings.
     * @param incognito whether the tab is incognito.
     */
    private fun defaultInitialTab(
        id: Long,
        cfg: NoxSettings,
        incognito: Boolean,
    ): BrowserTab =
        BrowserTab(
            id = id,
            title =
                if (incognito) {
                    title(R.string.msg_incognito_tab_title, cfg)
                } else {
                    title(R.string.sidebar_new_tab, cfg)
                },
            url = "",
            domain = "nox.",
            isHomepage = true,
            isIncognito = incognito,
            isDesktopSite = cfg.desktopSiteGlobal,
        )

    public fun createInitialTab(
        id: Long,
        cfg: NoxSettings,
        incognito: Boolean = false,
    ): BrowserTab =
        when (cfg.homepageMode) {
            HomepageMode.WEBPAGE -> webpageInitialTab(id, cfg, incognito)
            HomepageMode.BLANK -> blankInitialTab(id, cfg, incognito)
            else -> defaultInitialTab(id, cfg, incognito)
        }

    /**
     * Converts the current tabs into entities for persistence.
     * @param currentList the current tabs.
     * @param activeId the active tab id.
     */
    public fun tabEntitiesForPersist(currentList: List<BrowserTab>, activeId: Long?): List<TabEntity> =
        currentList.filter { !it.isIncognito }.mapIndexed { index, t ->
            TabEntity(
                id = t.id,
                title = t.title,
                url = t.url,
                domain = t.domain,
                isHomepage = t.isHomepage,
                isActive = t.id == activeId,
                isIncognito = false,
                isDesktopSite = t.isDesktopSite,
                position = index,
            )
        }
}
