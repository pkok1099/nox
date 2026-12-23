package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.R
import com.onlasdan.nox.webview.HttpsOnlyCodes

/** Returns the localized user message of a stable HTTPS-only block code. */
internal fun httpsOnlyBlockMessageRes(code: String): Int =
    when (code) {
        HttpsOnlyCodes.USERINFO -> R.string.https_only_blocked_userinfo
        HttpsOnlyCodes.MALFORMED -> R.string.https_only_blocked_malformed
        HttpsOnlyCodes.DANGEROUS_SCHEME -> R.string.https_only_blocked_dangerous
        HttpsOnlyCodes.REDIRECT_LOOP -> R.string.https_only_blocked_redirect_loop
        HttpsOnlyCodes.HTTP_BLOCKED -> R.string.https_only_blocked_http
        else -> R.string.https_only_blocked_generic
    }
