package com.onlasdan.nox.ui.viewmodel

import android.net.Uri
import android.view.View
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.CustomVideoViewState
import com.onlasdan.nox.ui.state.PendingFileChooserRequest
import com.onlasdan.nox.ui.state.PendingPasswordSave
import com.onlasdan.nox.ui.state.WebContextMenuTarget
import com.onlasdan.nox.webview.WebViewInteractionCallbacks
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Handles WebView ad, password, long-press, file chooser and custom view callbacks.
 */
internal class InteractionCallbacksHandler(private val state: BrowserState) : WebViewInteractionCallbacks {
    override fun onAdElementMarked(domain: String, cssSelector: String) {
        val cleanDom = domain.lowercase().removePrefix("www.")
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                val map = cfg.customCosmeticAdSelectors.toMutableMap()
                val list = (map[cleanDom].orEmpty() + cssSelector).distinct()
                map[cleanDom] = list
                cfg.copy(adBlockingEnabled = true, customCosmeticAdSelectors = map)
            }
        }
        state.showToast(state.localizedString(R.string.msg_ad_element_hidden, cssSelector))
    }

    override fun onPasswordFormSubmitted(
        domain: String,
        url: String,
        username: String,
        password: String,
    ) {
        val cfg = state.settings.value
        val shouldIgnorePassword =
            state.activeTab.value?.isIncognito == true ||
                !cfg.offerToSavePasswords ||
                isNeverSavePasswordHost(domain, cfg.neverSavePasswordDomains)
        if (shouldIgnorePassword) {
            return
        }
        state.pendingPasswordSaveMutable.value = PendingPasswordSave(domain, url, username, password)
    }

    override fun onWebLongPress(tabId: Long, target: WebContextMenuTarget) {
        if (tabId == state.activeTabIdMutable.value) {
            state.contextMenuTargetMutable.value = target
        }
    }

    override fun onShowFileChooser(
        filePathCallback: ValueCallback<Array<Uri>>,
        fileChooserParams: WebChromeClient.FileChooserParams?,
    ): Boolean {
        try {
            state.pendingFilePathCallback?.onReceiveValue(null)
        } catch (_: Throwable) {
        }
        state.pendingFilePathCallback = filePathCallback
        state.pendingFileChooserMutable.value =
            PendingFileChooserRequest(
                id = System.nanoTime(),
                params = fileChooserParams,
            )
        return true
    }

    override fun onShowCustomView(
        tabId: Long,
        view: View,
        callback: WebChromeClient.CustomViewCallback,
    ) {
        val prev = state.customVideoViewMutable.value
        if (prev != null && prev.view !== view) {
            try {
                prev.callback.onCustomViewHidden()
            } catch (_: Throwable) {
            }
        }
        state.customVideoViewMutable.value = CustomVideoViewState(tabId = tabId, view = view, callback = callback)
    }

    override fun onHideCustomView(tabId: Long) {
        if (state.customVideoViewMutable.value?.tabId == tabId) {
            state.customVideoViewMutable.value = null
        }
    }

    /**
     * Performs the complete file chooser operation.
     * @param uris the uris.
     */
    public fun completeFileChooser(uris: Array<Uri>?) {
        val cb = state.pendingFilePathCallback
        state.pendingFilePathCallback = null
        state.pendingFileChooserMutable.value = null
        try {
            cb?.onReceiveValue(uris)
        } catch (_: Throwable) {
        }
    }

    /**
     * Performs the exit custom video full screen operation.
     */
    public fun exitCustomVideoFullScreen() {
        val current = state.customVideoViewMutable.value ?: return
        state.customVideoViewMutable.value = null
        try {
            current.callback.onCustomViewHidden()
        } catch (_: Throwable) {
        }
    }

    /**
     * Performs the dismiss context menu operation.
     */
    public fun dismissContextMenu() {
        state.contextMenuTargetMutable.value = null
    }
}

/**
 * Returns whether [host] is on the never-save list, or is a subdomain of one of its entries.
 *
 * The list used to be compared by exact hostname, so `login.example.com` still captured a
 * password for a user who had excluded `example.com`.
 */
internal fun isNeverSavePasswordHost(host: String, entries: List<String>): Boolean {
    val target = host.lowercase().trimEnd('.')
    if (target.isEmpty()) {
        return false
    }
    return entries.any { entry ->
        val blocked =
            entry
                .lowercase()
                .trim()
                .trimEnd('.')
                .trimStart('.')
                .removePrefix("www.")
        blocked.isNotEmpty() && (target == blocked || target.endsWith(".$blocked"))
    }
}
