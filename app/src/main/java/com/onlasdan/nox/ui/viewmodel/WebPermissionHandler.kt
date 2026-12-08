package com.onlasdan.nox.ui.viewmodel

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import androidx.core.content.ContextCompat
import com.onlasdan.nox.ui.state.PendingPopupRequest
import com.onlasdan.nox.ui.state.PendingWebPermissionRequest

/**
 * Defers popup requests and resolves web permission requests (geolocation,
 * camera and microphone) against the granted Android permissions.
 */
internal class WebPermissionHandler(
    private val setPendingPopupRequest: (PendingPopupRequest?) -> Unit,
    private val getPendingWebPermission: () -> PendingWebPermissionRequest?,
    private val setPendingWebPermission: (PendingWebPermissionRequest?) -> Unit,
) {
    /**
     * Defers a popup request until the user approves it.
     * @param sourceTabId the source tab id.
     * @param isIncognito whether the popup tab is incognito.
     * @param url the popup url.
     */
    public fun deferPopupRequest(
        sourceTabId: Long,
        isIncognito: Boolean,
        url: String,
    ) {
        setPendingPopupRequest(
            PendingPopupRequest(
                sourceTabId = sourceTabId,
                isIncognito = isIncognito,
                url = url,
            ),
        )
    }

    /**
     * Asks the user for the location permission of a web page.
     * @param origin the requesting origin.
     * @param isIncognito whether the tab is incognito.
     * @param callback the geolocation callback.
     */
    public fun requestGeolocationPermission(
        origin: String,
        isIncognito: Boolean,
        callback: GeolocationPermissions.Callback,
    ) {
        getPendingWebPermission()?.onResult?.invoke(emptyMap())
        setPendingWebPermission(
            PendingWebPermissionRequest(
                id = System.nanoTime(),
                androidPermissions =
                    listOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ),
                onResult = { results ->
                    val granted =
                        results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
                    callback.invoke(origin, granted, granted && !isIncognito)
                },
            ),
        )
    }

    /**
     * Reports whether a web resource permission is already granted.
     * @param ctx the context for the permission check.
     * @param res the web resource name.
     */
    private fun isWebResourceGranted(ctx: Context, res: String): Boolean =
        when (res) {
            PermissionRequest.RESOURCE_VIDEO_CAPTURE -> {
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
            }

            PermissionRequest.RESOURCE_AUDIO_CAPTURE -> {
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
            }

            else -> {
                true
            }
        }

    /**
     * Grants the web resources that are already permitted, or denies the request.
     * @param request the web permission request.
     * @param grantedResources the requested web resources.
     * @param ctx the context for the permission check.
     */
    public fun grantWebResources(
        request: PermissionRequest,
        grantedResources: List<String>,
        ctx: Context,
    ) {
        val finalGranted = grantedResources.filter { res -> isWebResourceGranted(ctx, res) }
        if (finalGranted.isNotEmpty()) {
            try {
                request.grant(finalGranted.toTypedArray())
            } catch (_: Throwable) {
            }
        } else {
            try {
                request.deny()
            } catch (_: Throwable) {
            }
        }
    }
}
