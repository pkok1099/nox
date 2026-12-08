package com.onlasdan.nox.ui.viewmodel

import android.app.DownloadManager
import android.content.Context
import android.webkit.URLUtil
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.state.NetworkLogEntry
import com.onlasdan.nox.ui.state.SniffedCategory
import com.onlasdan.nox.ui.state.SniffedResource
import com.onlasdan.nox.webview.WebViewContentCallbacks

/**
 * Handles WebView download, find, scroll and network callbacks.
 */
internal class ContentCallbacksHandler(
    private val state: BrowserState,
    private val systemDownloadHandler: SystemDownloadHandler,
    private val treeDownloadHandler: TreeDownloadHandler,
) : WebViewContentCallbacks {
    override fun onDownloadRequested(
        url: String,
        userAgent: String,
        contentDisposition: String,
        mimeType: String,
    ) {
        val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
        val request = DownloadRequest(url, userAgent, mimeType, fileName)
        val customTreeUriStr = state.settings.value.downloadLocationTreeUri
        if (customTreeUriStr.isNotBlank()) {
            treeDownloadHandler.downloadToCustomFolder(request, customTreeUriStr)
            return
        }
        val app = state.application
        val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val sysId = systemDownloadHandler.enqueueSystemDownload(dm, request)
        systemDownloadHandler.pollSystemDownload(dm, sysId, request)
    }

    override fun onFindResult(
        tabId: Long,
        activeIndex: Int,
        totalMatches: Int,
    ) {
        if (tabId == state.activeTabIdMutable.value) {
            state.findActiveIndexMutable.value = activeIndex
            state.findMatchCountMutable.value = totalMatches
        }
    }

    override fun onScrollDirectionChanged(scrollingDown: Boolean) {
        val shouldAutoHide =
            state.settings.value.autoHideToolbars &&
                !state.isEditingAddressMutable.value &&
                !state.isFindOpenMutable.value &&
                !state.isPillExpanded &&
                !state.isGameModeMutable.value
        if (shouldAutoHide) {
            state.toolbarsHiddenMutable.value = scrollingDown
        } else if (!state.settings.value.autoHideToolbars) {
            state.toolbarsHiddenMutable.value = false
        }
    }

    override fun onNetworkRequest(
        tabId: Long,
        method: String,
        url: String,
        resourceType: String,
        blocked: Boolean,
    ) {
        val dom = UrlHelper.extractDomain(url)
        val entry =
            NetworkLogEntry(
                id = state.logSeq.getAndIncrement(),
                tabId = tabId,
                method = method,
                url = url,
                domain = dom,
                resourceType = resourceType,
                blocked = blocked,
            )
        state.networkBufferHandler.bufferNetworkEntry(entry)
        state.networkBufferHandler.scheduleNetworkFlush()
    }

    override fun onResourceSniffed(
        tabId: Long,
        url: String,
        title: String,
        category: SniffedCategory,
        mimeHint: String,
    ) {
        synchronized(state.networkBufferHandler.networkLock) {
            if (state.networkBufferHandler.sniffedBuffer.any { it.url == url && it.tabId == tabId }) {
                return
            }
            val item =
                SniffedResource(
                    id = "${tabId}_${url.hashCode()}",
                    tabId = tabId,
                    url = url,
                    title = title.ifBlank { category.label },
                    category = category,
                    mimeHint = mimeHint,
                )
            state.networkBufferHandler.bufferSniffedResource(item)
        }
        state.networkBufferHandler.scheduleNetworkFlush()
    }
}
