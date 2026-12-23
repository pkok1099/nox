package com.onlasdan.nox.webview

import android.webkit.ServiceWorkerClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse

/**
 * Fails closed for service-worker network requests while HTTPS-only is enabled.
 *
 * Service workers are not guaranteed to pass through `shouldInterceptRequest`,
 * so this client blocks plaintext requests that the policy does not allow.
 */
internal class HttpsOnlyServiceWorkerClient(private val state: WebViewPoolState) : ServiceWorkerClient() {
    override fun shouldInterceptRequest(request: WebResourceRequest): WebResourceResponse? {
        val settings = state.currentSettings
        if (!settings.privacy.httpsOnly) {
            return null
        }
        val url = request.url?.toString().orEmpty()
        return if (HttpsOnlyEnforcement.shouldBlockServiceWorkerRequest(url, settings)) {
            blockedResponse(url)
        } else {
            null
        }
    }

    private fun blockedResponse(url: String): WebResourceResponse {
        val resourceType = ResourceClassifier.classifyResourceType(url, accept = "", isMainFrame = false)
        return AdBlockResponseFactory.buildBlockedResponse(resourceType)
    }
}
