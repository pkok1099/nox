package com.onlasdan.nox.webview

import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.View
import android.webkit.WebView
import android.webkit.WebView.HitTestResult
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.WebContextMenuTarget
import org.json.JSONObject

/** Handles long-press gestures on a tab's WebView, resolving the pressed element. */
internal class LongPressHandler(
    private val tab: BrowserTab,
    private val lastTouch: FloatArray,
    private val state: WebViewPoolState,
    private val callbacks: WebViewCallbacks,
) {
    /** Creates the long-click listener for the tab's WebView. */
    internal fun createListener(): View.OnLongClickListener =
        View.OnLongClickListener { view ->
            val wv = view as? WebView
            if (wv == null) {
                false
            } else if (state.allowNextNativeLongPress) {
                state.allowNextNativeLongPress = false
                false
            } else if (wv.hitTestResult.type == WebView.HitTestResult.EDIT_TEXT_TYPE) {
                false
            } else {
                wv.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                val baseTarget = LongPressTargetResolver.buildLongPressTarget(wv.hitTestResult, wv.url, wv.title)
                if (LongPressTargetResolver.isContactHitType(wv.hitTestResult.type)) {
                    callbacks.onWebLongPress(tab.id, baseTarget)
                    true
                } else {
                    dispatchLongPressInspection(wv, baseTarget, wv.hitTestResult.type)
                    true
                }
            }
        }

    /** Inspects the pressed element with JavaScript, or falls back to the hit-test target. */
    private fun dispatchLongPressInspection(
        wv: WebView,
        baseTarget: WebContextMenuTarget,
        hitType: Int,
    ) {
        val density =
            wv.resources.displayMetrics.density
                .coerceAtLeast(1f)
        val cssX = lastTouch[0] / density
        val cssY = lastTouch[1] / density
        if (wv.settings.javaScriptEnabled) {
            wv.evaluateJavascript(longPressInspectJs(cssX, cssY)) { rawResult ->
                handleLongPressInspectionResult(baseTarget, rawResult)
            }
        } else if (hitType == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) {
            requestFocusNodeHref(wv, baseTarget)
        } else {
            callbacks.onWebLongPress(tab.id, baseTarget)
        }
    }

    /** Returns the element-inspection script for the given CSS point. */
    private fun longPressInspectJs(cssX: Float, cssY: Float): String =
        LONG_PRESS_INSPECT_JS
            .replace("__NOX_CSS_X__", cssX.toString())
            .replace("__NOX_CSS_Y__", cssY.toString())

    /** Resolves the long-press target from the element-inspection result. */
    private fun handleLongPressInspectionResult(baseTarget: WebContextMenuTarget, rawResult: String?) {
        val parsed = parseLongPressJson(rawResult)
        callbacks.onWebLongPress(tab.id, LongPressTargetResolver.resolveLongPressTarget(baseTarget, parsed))
    }

    /** Requests the focused node href for an image link without JavaScript. */
    private fun requestFocusNodeHref(wv: WebView, baseTarget: WebContextMenuTarget) {
        val hrefHandler =
            Handler(Looper.getMainLooper()) { msg ->
                val href = msg.data?.getString("url")?.takeIf { it.isNotBlank() }
                val title = msg.data?.getString("title")?.takeIf { it.isNotBlank() }
                callbacks.onWebLongPress(
                    tab.id,
                    baseTarget.copy(linkUrl = href, extraText = title),
                )
                true
            }
        wv.requestFocusNodeHref(hrefHandler.obtainMessage())
    }
}

/** Builds context-menu targets for long-pressed elements. */
internal object LongPressTargetResolver {
    /** Builds the context-menu target for a long-pressed element. */
    internal fun buildLongPressTarget(
        hit: WebView.HitTestResult,
        pageUrl: String?,
        pageTitle: String?,
    ): WebContextMenuTarget {
        val extra = hit.extra?.takeIf { it.isNotBlank() }
        val cleanPageUrl = pageUrl?.takeIf { it.isNotBlank() }
        val cleanPageTitle = pageTitle?.takeIf { it.isNotBlank() }
        if (isContactHitType(hit.type)) {
            val (link, label) = contactLinkAndLabel(hit.type, extra)
            return contextMenuTarget(label, cleanPageUrl, cleanPageTitle, linkUrl = link, extraText = extra)
        }
        val (label, linkUrl, imageUrl) = simpleLongPressTargetParts(hit.type, extra)
        return contextMenuTarget(label, cleanPageUrl, cleanPageTitle, linkUrl = linkUrl, imageUrl = imageUrl)
    }

    /** Returns the label, link, and image of a simple (non-contact) long-press target. */
    internal fun simpleLongPressTargetParts(hitType: Int, extra: String?): Triple<String, String?, String?> =
        when (hitType) {
            HitTestResult.SRC_ANCHOR_TYPE -> Triple("Tautan", extra, null)
            HitTestResult.IMAGE_TYPE -> Triple("Gambar", null, extra)
            HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> Triple("Gambar & Tautan", null, extra)
            else -> Triple("Halaman", null, null)
        }

    /** Builds a long-press context-menu target from its parts. */
    internal fun contextMenuTarget(
        hitTypeLabel: String,
        pageUrl: String?,
        pageTitle: String?,
        linkUrl: String? = null,
        imageUrl: String? = null,
        extraText: String? = null,
    ): WebContextMenuTarget =
        WebContextMenuTarget(
            linkUrl = linkUrl,
            imageUrl = imageUrl,
            extraText = extraText,
            hitTypeLabel = hitTypeLabel,
            pageUrl = pageUrl,
            pageTitle = pageTitle,
        )

    /** Returns the link and label of a contact long-press target. */
    internal fun contactLinkAndLabel(hitType: Int, extra: String?): Pair<String?, String> =
        when (hitType) {
            WebView.HitTestResult.EMAIL_TYPE -> prefixedLink(extra, "mailto") to "Email"
            WebView.HitTestResult.PHONE_TYPE -> prefixedLink(extra, "tel") to "Telepon"
            else -> geoLink(extra) to "Lokasi"
        }

    /** Prepends a URI scheme to a link target that lacks it. */
    internal fun prefixedLink(extra: String?, scheme: String): String? =
        extra?.let {
            if (it.startsWith("$scheme:", ignoreCase = true)) {
                it
            } else {
                "$scheme:$it"
            }
        }

    /** Builds a geo URI for a long-pressed location target. */
    internal fun geoLink(extra: String?): String? =
        extra?.let {
            if (it.startsWith("geo:", ignoreCase = true)) {
                it
            } else {
                "geo:0,0?q=${Uri.encode(it)}"
            }
        }

    /** Returns whether a hit-test type is a contact target (email, phone, or location). */
    internal fun isContactHitType(hitType: Int): Boolean =
        hitType == WebView.HitTestResult.EMAIL_TYPE ||
            hitType == WebView.HitTestResult.PHONE_TYPE ||
            hitType == WebView.HitTestResult.GEO_TYPE

    /** Resolves a long-press target from its base target and parsed inspection JSON. */
    internal fun resolveLongPressTarget(baseTarget: WebContextMenuTarget, parsed: JSONObject?): WebContextMenuTarget {
        val resolvedLink =
            baseTarget.linkUrl
                ?: parsed?.optString("href")?.takeIf { it.isNotBlank() }
                ?: parsed?.optString("media")?.takeIf { it.isNotBlank() }
        val resolvedImg = baseTarget.imageUrl ?: parsed?.optString("img")?.takeIf { it.isNotBlank() }
        val resolvedText = parsed?.optString("text")?.takeIf { it.isNotBlank() } ?: baseTarget.extraText
        val hasMedia =
            !parsed?.optString("media").isNullOrBlank() &&
                baseTarget.linkUrl == null &&
                parsed?.optString("href").isNullOrBlank()
        val label = longPressLabel(resolvedLink, resolvedImg, hasMedia)
        return baseTarget.copy(
            linkUrl = resolvedLink,
            imageUrl = resolvedImg,
            extraText = resolvedText,
            hitTypeLabel = label,
        )
    }

    /** Resolves the label of a long-press target from its resolved link and image. */
    internal fun longPressLabel(
        resolvedLink: String?,
        resolvedImg: String?,
        hasMedia: Boolean,
    ): String =
        when {
            !resolvedLink.isNullOrBlank() && !resolvedImg.isNullOrBlank() -> "Gambar & Tautan"
            hasMedia -> "Media"
            !resolvedImg.isNullOrBlank() -> "Gambar"
            !resolvedLink.isNullOrBlank() -> "Tautan"
            else -> "Halaman"
        }
}

internal fun parseLongPressJson(rawResult: String?): JSONObject? {
    val trimmed = rawResult?.trim() ?: return null
    if (trimmed.isEmpty() || trimmed == "null") {
        return null
    }
    return runCatching { unwrapLongPressJsonValue(trimmed) }.getOrNull()
}

/** Unwraps a long-press inspection result, which may be double-encoded JSON. */
internal fun unwrapLongPressJsonValue(trimmed: String): JSONObject? =
    when (val unwrapped = org.json.JSONTokener(trimmed).nextValue()) {
        is JSONObject -> {
            unwrapped
        }

        is String -> {
            if (unwrapped.isBlank() || unwrapped == "null") {
                null
            } else {
                JSONObject(unwrapped)
            }
        }

        else -> {
            null
        }
    }
