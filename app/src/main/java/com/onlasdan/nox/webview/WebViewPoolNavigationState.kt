package com.onlasdan.nox.webview

/** Starts a new top-level navigation for [tabId], clearing redirect and once state. */
internal fun WebViewPoolState.beginTopLevelNavigation(tabId: Long, onceOrigin: String? = null) {
    redirectGuards.remove(tabId)
    upgradedTabs.remove(tabId)
    if (onceOrigin == null) {
        onceOrigins.remove(tabId)
    } else {
        onceOrigins[tabId] = mutableSetOf(onceOrigin)
    }
}

/** Records one redirect hop. Returns false when the chain must stop. */
internal fun WebViewPoolState.recordRedirect(tabId: Long, key: String): Boolean {
    val guard = redirectGuards.computeIfAbsent(tabId) { HttpsOnlyRedirectGuard() }
    return synchronized(guard) { guard.accept(key) }
}

/** Records the top-level URL last loaded in [tabId]. */
internal fun WebViewPoolState.setTopLevelUrl(tabId: Long, url: String) {
    topLevelUrls[tabId] = url
}

/** Returns the ephemeral once-only origins of [tabId]. */
internal fun WebViewPoolState.onceOriginsFor(tabId: Long): Set<String> = onceOrigins[tabId]?.toSet().orEmpty()

/** Clears all in-memory HTTPS-only navigation state of a closed tab. */
internal fun WebViewPoolState.clearNavigationState(tabId: Long) {
    onceOrigins.remove(tabId)
    redirectGuards.remove(tabId)
    topLevelUrls.remove(tabId)
    upgradedTabs.remove(tabId)
}
