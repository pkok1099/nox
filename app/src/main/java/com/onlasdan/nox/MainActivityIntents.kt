package com.onlasdan.nox

import android.content.Intent
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel

/**
 * Opens an external http(s) ACTION_VIEW URI in a browser tab.
 *
 * Kept as a top-level helper so [MainActivity] only contains its lifecycle overrides and
 * composition.
 * @param intent the incoming intent, if any.
 * @param viewModel the browser view model that owns the open handler.
 */
internal fun handleIncomingIntent(intent: Intent?, viewModel: BrowserViewModel) {
    val uri = intent?.data ?: return
    val scheme = uri.scheme?.lowercase()
    val isViewHttpIntent =
        intent.action == Intent.ACTION_VIEW && (scheme == "http" || scheme == "https")
    if (isViewHttpIntent) {
        viewModel.tabOpenHandler.openOrSwitchToUrl(uri.toString())
    }
}
