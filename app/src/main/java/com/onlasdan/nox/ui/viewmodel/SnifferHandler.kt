package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.NetworkLogEntry
import com.onlasdan.nox.ui.state.SniffedResource

/**
 * Rescans, clears and downloads sniffed resources and network logs.
 */
internal class SnifferHandler(
    private val state: BrowserState,
    private val contentCallbacksHandler: ContentCallbacksHandler,
) {
    /**
     * Performs the rescan sniffer for active tab operation.
     */
    public fun rescanSnifferForActiveTab() {
        val tabId = state.activeTabIdMutable.value ?: return
        state.webViewPool?.scanDomMediaForTab(tabId)
        state.showToast(state.localizedString(R.string.msg_scanning_media))
    }

    /**
     * Deletes the sniffed resources.
     */
    public fun clearSniffedResources() {
        synchronized(state.networkBufferHandler.networkLock) {
            state.networkBufferHandler.sniffedBuffer.clear()
            state.networkBufferHandler.sniffedDirty = false
        }
        state.networkBufferHandler.sniffedResourcesState.value = emptyList<SniffedResource>()
    }

    /**
     * Deletes the network logs.
     */
    public fun clearNetworkLogs() {
        synchronized(state.networkBufferHandler.networkLock) {
            state.networkBufferHandler.networkLogBuffer.clear()
            state.networkBufferHandler.networkDirty = false
        }
        state.networkBufferHandler.networkLogsState.value = emptyList<NetworkLogEntry>()
    }

    /**
     * Performs the download sniffed resource operation.
     * @param item the item.
     */
    public fun downloadSniffedResource(item: SniffedResource) {
        contentCallbacksHandler.onDownloadRequested(item.url, "", "", item.mimeHint.ifBlank { "*/*" })
    }
}
