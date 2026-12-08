package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.ui.state.NoxRoute

/**
 * Finds text in the active page.
 */
internal class FindHandler(private val state: BrowserState) {
    /**
     * Opens the find in page.
     */
    public fun openFindInPage() {
        state.isFindOpenMutable.value = true
        state.findQueryMutable.value = ""
        state.findMatchCountMutable.value = 0
        state.findActiveIndexMutable.value = 0
        state.collapsePillPanel()
        state.navigateEventMutable.value = NoxRoute.Browser
    }

    /**
     * Updates the find query.
     * @param query the query.
     */
    public fun updateFindQuery(query: String) {
        state.findQueryMutable.value = query
        val tabId = state.activeTabIdMutable.value ?: return
        state.webViewPool?.findInPage(tabId, query)
    }

    /**
     * Returns the step.
     * @param forward the forward.
     */
    public fun findStep(forward: Boolean) {
        val tabId = state.activeTabIdMutable.value ?: return
        state.webViewPool?.findNext(tabId, forward)
    }

    /**
     * Closes the find in page.
     */
    public fun closeFindInPage() {
        state.isFindOpenMutable.value = false
        state.findQueryMutable.value = ""
        state.findMatchCountMutable.value = 0
        state.findActiveIndexMutable.value = 0
        state.activeTabIdMutable.value?.let { state.webViewPool?.clearFind(it) }
    }
}
