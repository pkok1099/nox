package com.onlasdan.nox.ui.viewmodel

import android.graphics.Bitmap
import com.onlasdan.nox.data.local.FaviconCache
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.state.HttpsOnlyPageBlock
import com.onlasdan.nox.ui.state.withHttpsOnlyBlock
import com.onlasdan.nox.ui.state.withPageError
import com.onlasdan.nox.webview.WebViewPageCallbacks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Handles WebView page lifecycle callbacks.
 */
internal class PageEventsHandler(
    private val state: BrowserState,
    private val pageLifecycleHandler: PageLifecycleHandler,
) : WebViewPageCallbacks {
    override fun onPageStarted(tabId: Long, url: String) {
        resetBlockedCountForTab(tabId, url)
        val dom = UrlHelper.extractDomain(url)
        pageLifecycleHandler.markTabPageStarted(tabId, url, dom)
        pageLifecycleHandler.loadTabFavicon(tabId, dom)
    }

    override fun onPageFinished(
        tabId: Long,
        url: String,
        title: String,
        canGoBack: Boolean,
        canGoForward: Boolean,
    ) {
        val dom = UrlHelper.extractDomain(url)
        val tabIsIncognito =
            state.tabsMutable.value
                .firstOrNull { it.id == tabId }
                ?.isIncognito == true
        pageLifecycleHandler.updateTab(tabId) { tab ->
            tab.copy(
                url = url,
                domain = dom,
                title = title,
                isHomepage = false,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                isLoading = false,
                progress = 100,
            )
        }
        state.persistTabs()
        pageLifecycleHandler.recordPageFinishedHistory(PageFinishedHistorySpec(tabIsIncognito, url, title, dom))
        state.cacheHandler.refreshCacheSize()
    }

    override fun onProgressChanged(tabId: Long, progress: Int) {
        state.tabsMutable.value =
            state.tabsMutable.value.map { tab ->
                if (tab.id == tabId) {
                    tab.copy(progress = progress, isLoading = progress < PROGRESS_COMPLETE)
                } else {
                    tab
                }
            }
    }

    override fun onFaviconReceived(
        tabId: Long,
        domain: String,
        icon: Bitmap,
    ) {
        if (icon.isRecycled || domain.isBlank()) {
            return
        }
        val scaled = FaviconCache.scaleForFavicon(icon)
        state.tabFaviconsMutable.value = state.tabFaviconsMutable.value + (tabId to scaled)
        val isIncognito =
            state.tabsMutable.value
                .firstOrNull { it.id == tabId }
                ?.isIncognito == true
        if (!isIncognito) {
            val app = state.application
            state.scope.launch(Dispatchers.IO) {
                FaviconCache.put(app, domain, scaled, persistToDisk = true)
            }
        }
    }

    override fun onTitleChanged(tabId: Long, title: String) {
        state.tabsMutable.value =
            state.tabsMutable.value.map { tab ->
                if (tab.id == tabId) {
                    tab.copy(title = title)
                } else {
                    tab
                }
            }
    }

    override fun onPageError(
        tabId: Long,
        message: String,
        detail: String?,
    ) {
        state.tabsMutable.value =
            state.tabsMutable.value.map { tab ->
                if (tab.id == tabId) {
                    tab.withPageError(message = message, detail = detail)
                } else {
                    tab
                }
            }
    }

    override fun onHttpsOnlyBlocked(tabId: Long, block: com.onlasdan.nox.webview.HttpsOnlyBlockedInfo) {
        val message = state.localizedString(resId = httpsOnlyBlockMessageRes(block.code))
        state.tabsMutable.value =
            state.tabsMutable.value.map { tab ->
                if (tab.id == tabId) {
                    tab.withHttpsOnlyBlock(
                        message = message,
                        block =
                            HttpsOnlyPageBlock(
                                code = block.code,
                                url = block.url,
                                host = block.host,
                                port = block.port,
                            ),
                    )
                } else {
                    tab
                }
            }
    }

    override fun onHttpsOnlyUpgradeFailed(tabId: Long, originalHttpUrl: String?) {
        state.tabsMutable.value =
            state.tabsMutable.value.map { tab ->
                if (tab.id == tabId) {
                    tab.copy(
                        httpsOnlyUpgradeFailed = true,
                        httpsOnlyUpgradeFailedUrl = originalHttpUrl ?: tab.httpsOnlyUpgradeFailedUrl,
                    )
                } else {
                    tab
                }
            }
    }

    /**
     * Resets the blocked count when a tab starts loading an http page.
     * @param tabId the tab id.
     * @param url the url being loaded.
     */
    private fun resetBlockedCountForTab(tabId: Long, url: String) {
        if (!url.startsWith(HTTP_SCHEME_PREFIX, ignoreCase = true) &&
            !url.startsWith(HTTPS_SCHEME_PREFIX, ignoreCase = true)
        ) {
            return
        }
        synchronized(state.networkBufferHandler.networkLock) {
            val counts = state.networkBufferHandler.tabBlockedCounts
            if (counts.value[tabId] != 0) {
                counts.value = counts.value.toMutableMap().apply { put(tabId, 0) }
            }
        }
    }
}
