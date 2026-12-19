package com.onlasdan.nox.ui.viewmodel

import android.Manifest
import android.content.pm.PackageManager
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import androidx.core.content.ContextCompat
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import com.onlasdan.nox.ui.state.PendingExternalAppRequest
import com.onlasdan.nox.ui.state.PendingWebPermissionRequest
import com.onlasdan.nox.ui.state.withPageError
import com.onlasdan.nox.webview.WebViewWindowCallbacks
import com.onlasdan.nox.webview.permissionOriginHost
import kotlinx.coroutines.flow.map

/**
 * Handles WebView window and permission callbacks.
 */
internal class WindowCallbacksHandler(
    private val state: BrowserState,
    private val tabLifecycleHandler: TabLifecycleHandler,
    private val webPermissionHandler: WebPermissionHandler,
) : WebViewWindowCallbacks {
    override fun onCreateWindowRequested(
        sourceTabId: Long,
        isIncognito: Boolean,
        url: String,
        isUserGesture: Boolean,
        popupsMode: String,
    ) {
        if (popupsMode == "Blocked") {
            state.showToast(state.localizedString(R.string.msg_popup_blocked))
            return
        }
        val clean = url.trim()
        if (clean.isBlank()) {
            return
        }
        if (popupsMode == "Allowed" || isUserGesture) {
            tabLifecycleHandler.openUrlInNewTab(clean, isIncognito = isIncognito)
        } else {
            webPermissionHandler.deferPopupRequest(sourceTabId, isIncognito, clean)
        }
    }

    override fun onGeolocationPermissionRequested(
        origin: String,
        isIncognito: Boolean,
        callback: GeolocationPermissions.Callback,
    ) {
        // Defense in depth: never auto-grant a missing, malformed, or opaque
        // origin even if the WebView client layer failed to reject it first.
        if (permissionOriginHost(origin) == null) {
            callback.invoke(origin, false, false)
            return
        }
        val ctx = state.application
        val hasFine =
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        val hasCoarse =
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            callback.invoke(origin, true, !isIncognito)
            return
        }
        webPermissionHandler.requestGeolocationPermission(origin, isIncognito, callback)
    }

    override fun onWebPermissionRequested(
        request: PermissionRequest,
        requiredAndroidPermissions: List<String>,
        grantedResources: List<String>,
    ) {
        // Defense in depth: deny requests whose origin has no concrete host.
        if (permissionOriginHost(request.origin?.toString()) == null) {
            request.deny()
            return
        }
        val ctx = state.application
        val missing =
            requiredAndroidPermissions.filter { perm ->
                ContextCompat.checkSelfPermission(ctx, perm) != PackageManager.PERMISSION_GRANTED
            }
        if (missing.isEmpty()) {
            request.grant(grantedResources.toTypedArray())
            return
        }
        state.pendingWebPermissionMutable.value
            ?.onResult
            ?.invoke(emptyMap())
        state.pendingWebPermissionMutable.value =
            PendingWebPermissionRequest(
                id = System.nanoTime(),
                androidPermissions = missing,
                onResult = { _ -> webPermissionHandler.grantWebResources(request, grantedResources, ctx) },
            )
    }

    override fun onOpenExternalAppRequested(tabId: Long, url: String) {
        if (tabId == state.activeTabIdMutable.value) {
            state.pendingExternalAppRequestMutable.value = PendingExternalAppRequest(tabId = tabId, url = url)
        }
    }

    override fun onRenderProcessGone(tabId: Long, didCrash: Boolean) {
        val (msg, code) =
            if (didCrash) {
                state.localizedString(R.string.msg_page_crashed) to "renderer_crashed"
            } else {
                state.localizedString(R.string.msg_page_freed_memory) to "renderer_freed_memory"
            }
        val detail = "Render process gone for tab $tabId (didCrash=$didCrash)"
        NoxErrorDiagnostics.record(area = NoxErrorArea.PAGE_LOAD, code = code, detail = detail)
        state.tabsMutable.value =
            state.tabsMutable.value.map { tab ->
                if (tab.id == tabId) {
                    tab.withPageError(message = msg, detail = detail)
                } else {
                    tab
                }
            }
        if (tabId == state.activeTabIdMutable.value) {
            state.showToast(msg)
        }
    }

    /**
     * Performs the approve pending popup operation.
     */
    public fun approvePendingPopup() {
        val req = state.pendingPopupRequestMutable.value ?: return
        state.pendingPopupRequestMutable.value = null
        tabLifecycleHandler.openUrlInNewTab(req.url, isIncognito = req.isIncognito)
    }

    /**
     * Performs the dismiss pending popup operation.
     */
    public fun dismissPendingPopup() {
        state.pendingPopupRequestMutable.value = null
    }

    /**
     * Performs the complete web permission operation.
     * @param results the results.
     */
    public fun completeWebPermission(results: Map<String, Boolean>) {
        val req = state.pendingWebPermissionMutable.value ?: return
        state.pendingWebPermissionMutable.value = null
        req.onResult(results)
    }

    /**
     * Performs the dismiss pending external app operation.
     */
    public fun dismissPendingExternalApp() {
        state.pendingExternalAppRequestMutable.value = null
    }
}
