package com.onlasdan.nox.webview

import android.webkit.ServiceWorkerController
import com.onlasdan.nox.runQuietly

/** Installs the fail-closed service-worker client that checks HTTPS-only. */
internal fun applyHttpsOnlyServiceWorkerClient(state: WebViewPoolState) {
    runQuietly {
        ServiceWorkerController.getInstance().setServiceWorkerClient(HttpsOnlyServiceWorkerClient(state))
    }
}
