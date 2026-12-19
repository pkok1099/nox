package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import com.onlasdan.nox.data.local.FaviconCache
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.clearPageError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

internal data class TabPageState(
    val getTabs: () -> List<BrowserTab>,
    val setTabs: (List<BrowserTab>) -> Unit,
    val mergeFavicons: (Map<Long, Bitmap>) -> Unit,
    val getLastHistoryUrl: () -> String,
    val setLastHistoryUrl: (String) -> Unit,
)

/**
 * Parameters for recording a finished page load in history.
 * @param tabIsIncognito whether the tab is incognito.
 * @param url the finished url.
 * @param title the page title.
 * @param dom the url domain.
 */
internal data class PageFinishedHistorySpec(
    val tabIsIncognito: Boolean,
    val url: String,
    val title: String,
    val dom: String,
)

/**
 * Marks tabs as loading, loads their favicons, applies tab transforms and
 * records finished page loads in history.
 */
internal class PageLifecycleHandler(
    private val application: Application,
    private val repository: NoxRepository,
    private val scope: CoroutineScope,
    private val state: TabPageState,
) {
    /**
     * Marks a tab as loading the given page.
     * @param tabId the tab id.
     * @param url the url being loaded.
     * @param dom the url domain.
     */
    public fun markTabPageStarted(
        tabId: Long,
        url: String,
        dom: String,
    ) {
        state.setTabs(
            state.getTabs().map { tab ->
                if (tab.id == tabId) {
                    tab
                        .copy(
                            url = url,
                            domain = dom,
                            isHomepage = false,
                            isLoading = true,
                            progress = 15,
                        ).clearPageError()
                } else {
                    tab
                }
            },
        )
    }

    /**
     * Loads the favicon for a tab from memory or disk cache.
     * @param tabId the tab id.
     * @param dom the page domain.
     */
    public fun loadTabFavicon(tabId: Long, dom: String) {
        if (dom.isBlank()) {
            return
        }
        FaviconCache.getMemory(dom)?.let { cached ->
            state.mergeFavicons(mapOf(tabId to cached))
        } ?: run {
            val app = application
            scope.launch(Dispatchers.IO) {
                FaviconCache.loadOrNull(app, dom)?.let { diskBmp ->
                    state.mergeFavicons(mapOf(tabId to diskBmp))
                }
            }
        }
    }

    /**
     * Applies a transform to one tab in the tab list.
     * @param tabId the tab id.
     * @param transform the tab transform.
     */
    public fun updateTab(tabId: Long, transform: (BrowserTab) -> BrowserTab) {
        state.setTabs(
            state.getTabs().map { tab ->
                if (tab.id == tabId) {
                    transform(tab)
                } else {
                    tab
                }
            },
        )
    }

    /**
     * Records a finished page load in history when it is a new entry.
     * @param spec the finished page parameters.
     */
    public fun recordPageFinishedHistory(spec: PageFinishedHistorySpec) {
        val titleDiffers = spec.title.isNotBlank() && spec.title != spec.dom && spec.title != spec.url
        val isNewHistoryEntry =
            !spec.tabIsIncognito &&
                spec.url.isNotBlank() &&
                (spec.url != state.getLastHistoryUrl() || titleDiffers)
        if (!isNewHistoryEntry) {
            return
        }
        state.setLastHistoryUrl(spec.url)
        scope.launch {
            repository.recordHistory(title = spec.title, url = spec.url, domain = spec.dom)
        }
    }
}
