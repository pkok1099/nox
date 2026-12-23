package com.onlasdan.nox.webview

import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.SniffedCategory
import java.io.ByteArrayInputStream

/** Intercepts resource requests for a tab, applying ad blocking and media sniffing. */
internal class WebViewRequestInterceptor(
    private val state: WebViewPoolState,
    private val callbacks: WebViewCallbacks,
) {
    /** Intercepts a resource request, returning a replacement response when it is blocked. */
    internal fun interceptRequest(tab: BrowserTab, request: WebResourceRequest?): WebResourceResponse? {
        val safeRequest = request ?: return null
        val reqUri = safeRequest.url
        val scheme = reqUri.scheme?.lowercase()
        return when {
            !isHttpScheme(scheme) -> {
                null
            }

            state.currentSettings.privacy.httpsOnly &&
                HttpsOnlyRequestGate.shouldBlock(
                    HttpsOnlyRequestArgs(tab = tab, request = safeRequest, uri = reqUri, state = state),
                ) -> {
                HttpsOnlyRequestGate.blockedResponse(
                    HttpsOnlyRequestArgs(tab = tab, request = safeRequest, uri = reqUri, state = state),
                )
            }

            else -> {
                interceptAllowed(tab, safeRequest, reqUri)
            }
        }
    }

    /** Runs ad blocking and media sniffing for a request the HTTPS-only policy allowed. */
    private fun interceptAllowed(
        tab: BrowserTab,
        request: WebResourceRequest,
        reqUri: Uri,
    ): WebResourceResponse? {
        val decision = decideIntercept(tab, request, reqUri)
        callbacks.onNetworkRequest(
            tabId = tab.id,
            method = request.method ?: "GET",
            url = decision.reqUrl,
            resourceType = decision.resourceType,
            blocked = decision.blocked,
        )
        return if (decision.blocked) {
            blockedResponseFor(reqUri, decision.effectiveBlock, decision.resourceType)
        } else {
            sniffInterceptedMedia(tab, decision.reqUrl, decision.accept)
            null
        }
    }

    /** Classifies an intercepted request and evaluates whether it is blocked. */
    private fun decideIntercept(
        tab: BrowserTab,
        request: WebResourceRequest,
        reqUri: Uri,
    ): InterceptDecision {
        val reqUrl = reqUri.toString()
        val accept = request.requestHeaders["Accept"].orEmpty().lowercase()
        val resourceType = ResourceClassifier.classifyResourceType(reqUrl, accept, request.isForMainFrame)
        val pageDomain = state.tabDomains[tab.id] ?: tab.domain
        val effectiveBlock = state.effectiveAdBlocking(pageDomain)
        val blocked = state.adBlocker.shouldBlockUri(reqUri, request.isForMainFrame, pageDomain, effectiveBlock)
        return InterceptDecision(reqUrl, accept, resourceType, pageDomain, effectiveBlock, blocked)
    }

    /** Builds the redirect or blocked response for a blocked request. */
    private fun blockedResponseFor(
        reqUri: Uri,
        effectiveBlock: Boolean,
        resourceType: String,
    ): WebResourceResponse {
        val redirectTarget = state.adBlocker.resolveRedirectTarget(reqUri, effectiveBlock)
        return if (redirectTarget != null) {
            AdBlockResponseFactory.buildRedirectResponse(redirectTarget, resourceType)
        } else {
            AdBlockResponseFactory.buildBlockedResponse(resourceType)
        }
    }

    /** Reports a sniffable media resource found in an intercepted request. */
    private fun sniffInterceptedMedia(
        tab: BrowserTab,
        reqUrl: String,
        accept: String,
    ) {
        MediaSniffer.detectSniffableMedia(reqUrl, accept)?.let { (cat, hint) ->
            val name = reqUrl.substringAfterLast('/').substringBefore('?').ifBlank { cat.label }
            callbacks.onResourceSniffed(tab.id, reqUrl, name, cat, hint)
        }
    }
}

/** The ad-blocking decision for an intercepted request. */
internal data class InterceptDecision(
    val reqUrl: String,
    val accept: String,
    val resourceType: String,
    val pageDomain: String,
    val effectiveBlock: Boolean,
    val blocked: Boolean,
)

/** Classifies intercepted resources from URL, extension, or accept header. */
internal object ResourceClassifier {
    internal fun classifyResourceType(
        url: String,
        accept: String,
        isMainFrame: Boolean,
    ): String {
        if (isMainFrame) {
            return "Document"
        }
        val clean = url.substringBefore('?').lowercase()
        return classifyByExtension(clean, accept)
            ?: classifyByAcceptHeader(accept, clean)
            ?: "Other"
    }

    /** Classifies a resource from its URL extension or accept header, or null. */
    private fun classifyByExtension(clean: String, accept: String): String? =
        classifyScriptOrStyle(clean, accept)
            ?: classifyMediaType(clean)
            ?: classifyImageOrFont(clean)

    /** Classifies a script or stylesheet resource, or null. */
    private fun classifyScriptOrStyle(clean: String, accept: String): String? =
        when {
            clean.endsWith(".js") || clean.endsWith(".mjs") || accept.contains("javascript") -> "Script"
            clean.endsWith(".css") || accept.contains(MIME_TYPE_TEXT_CSS) -> "Stylesheet"
            else -> null
        }

    /** Classifies a video or audio resource, or null. */
    private fun classifyMediaType(clean: String): String? =
        when {
            VIDEO_EXTENSIONS.any { clean.endsWith(it) } -> "Video"
            AUDIO_EXTENSIONS.any { clean.endsWith(it) } -> "Audio"
            else -> null
        }

    /** Classifies an image or font resource, or null. */
    private fun classifyImageOrFont(clean: String): String? =
        when {
            IMAGE_EXTENSIONS.any { clean.endsWith(it) } -> RESOURCE_TYPE_IMAGE_LABEL
            FONT_EXTENSIONS.any { clean.endsWith(it) } -> "Font"
            else -> null
        }

    /** Classifies a resource from its accept header, or null. */
    private fun classifyByAcceptHeader(accept: String, clean: String): String? =
        when {
            accept.contains("application/json") || clean.contains("/api/") -> "XHR/API"
            accept.contains("image/") -> RESOURCE_TYPE_IMAGE_LABEL
            accept.contains("video/") -> "Video"
            accept.contains("audio/") -> "Audio"
            else -> null
        }
}

/** Builds synthetic responses for blocked or redirected resources. */
internal object AdBlockResponseFactory {
    internal fun buildRedirectResponse(target: String, resourceType: String): WebResourceResponse {
        val lower = target.lowercase()
        val spec = redirectScriptOrStyleSpec(lower) ?: redirectMediaOrFrameSpec(lower)
        return if (spec != null) {
            responseFromSpec(spec)
        } else {
            buildBlockedResponse(resourceType)
        }
    }

    /** Returns the replacement response for a script or stylesheet redirect, or null. */
    private fun redirectScriptOrStyleSpec(lower: String): ResponseSpec? =
        when {
            lower.contains("js") || lower == "noopjs" -> {
                ResponseSpec(
                    "application/javascript",
                    CHARSET_UTF_8_LOWER,
                    HTTP_OK,
                    "OK",
                    "/* no-op */".toByteArray(Charsets.UTF_8),
                )
            }

            lower.contains("css") || lower == "noopcss" -> {
                ResponseSpec(MIME_TYPE_TEXT_CSS, CHARSET_UTF_8_LOWER, HTTP_OK, "OK", EMPTY_BYTES)
            }

            else -> {
                null
            }
        }

    /** Returns the replacement response for an image or frame redirect, or null. */
    private fun redirectMediaOrFrameSpec(lower: String): ResponseSpec? =
        when {
            lower.contains("gif") || lower.contains("png") || lower.contains("1x1") -> {
                ResponseSpec(MIME_TYPE_IMAGE_GIF, null, HTTP_OK, "OK", TRANSPARENT_GIF_BYTES)
            }

            lower.contains("html") || lower == "noopframe" -> {
                ResponseSpec("text/html", CHARSET_UTF_8_LOWER, HTTP_OK, "OK", EMPTY_BYTES)
            }

            else -> {
                null
            }
        }

    internal fun buildBlockedResponse(resourceType: String): WebResourceResponse =
        responseFromSpec(blockedResponseSpec(resourceType))

    /** Returns the response specification for a blocked resource type. */
    private fun blockedResponseSpec(resourceType: String): ResponseSpec =
        when (resourceType) {
            "Script" -> ResponseSpec("application/javascript", CHARSET_UTF_8_LOWER, HTTP_OK, "OK", BLOCKED_JS_BYTES)
            "Stylesheet" -> ResponseSpec(MIME_TYPE_TEXT_CSS, CHARSET_UTF_8_LOWER, HTTP_OK, "OK", EMPTY_BYTES)
            "XHR/API" -> ResponseSpec("application/json", CHARSET_UTF_8_LOWER, HTTP_OK, "OK", BLOCKED_JSON_BYTES)
            RESOURCE_TYPE_IMAGE_LABEL -> ResponseSpec(MIME_TYPE_IMAGE_GIF, null, HTTP_OK, "OK", TRANSPARENT_GIF_BYTES)
            else -> ResponseSpec("text/plain", CHARSET_UTF_8_LOWER, HTTP_NO_CONTENT, "Blocked by Nox", EMPTY_BYTES)
        }

    /** Builds a WebResourceResponse from a response specification. */
    private fun responseFromSpec(spec: ResponseSpec): WebResourceResponse =
        WebResourceResponse(
            spec.mimeType,
            spec.encoding,
            spec.statusCode,
            spec.reasonPhrase,
            BLOCKED_RESPONSE_HEADERS,
            ByteArrayInputStream(spec.body),
        )
}

/** The specification of a synthetic WebResourceResponse. */
internal data class ResponseSpec(
    val mimeType: String,
    val encoding: String?,
    val statusCode: Int,
    val reasonPhrase: String,
    val body: ByteArray,
)

/** Detects sniffable media in intercepted resource URLs. */
internal object MediaSniffer {
    internal fun detectSniffableMedia(url: String, accept: String): Pair<SniffedCategory, String>? {
        val clean = url.substringBefore('?').lowercase()
        return detectVideoMedia(clean)
            ?: detectAudioMedia(clean)
            ?: detectDocumentMedia(clean)
            ?: detectImageMedia(clean)
            ?: detectMediaByAccept(accept)
    }

    /** Detects a sniffable video from a URL, or null. */
    private fun detectVideoMedia(clean: String): Pair<SniffedCategory, String>? =
        when {
            clean.endsWith(".mp4") -> SniffedCategory.VIDEO to "video/mp4"
            clean.endsWith(".m3u8") -> SniffedCategory.VIDEO to "application/x-mpegURL"
            clean.endsWith(".webm") -> SniffedCategory.VIDEO to "video/webm"
            clean.endsWith(".mpd") -> SniffedCategory.VIDEO to "application/dash+xml"
            clean.endsWith(".mkv") -> SniffedCategory.VIDEO to "video/x-matroska"
            else -> null
        }

    /** Detects a sniffable audio file from a URL, or null. */
    private fun detectAudioMedia(clean: String): Pair<SniffedCategory, String>? =
        when {
            clean.endsWith(".mp3") -> SniffedCategory.AUDIO to "audio/mpeg"
            clean.endsWith(".m4a") -> SniffedCategory.AUDIO to "audio/mp4"
            clean.endsWith(".ogg") -> SniffedCategory.AUDIO to "audio/ogg"
            clean.endsWith(".wav") -> SniffedCategory.AUDIO to "audio/wav"
            clean.endsWith(".flac") -> SniffedCategory.AUDIO to "audio/flac"
            else -> null
        }

    /** Detects a sniffable document or archive from a URL, or null. */
    private fun detectDocumentMedia(clean: String): Pair<SniffedCategory, String>? =
        when {
            clean.endsWith(".pdf") -> SniffedCategory.OTHER to "application/pdf"
            clean.endsWith(".zip") || clean.endsWith(".apk") -> SniffedCategory.OTHER to "application/octet-stream"
            else -> null
        }

    /** Detects a sniffable image from a URL, or null. */
    private fun detectImageMedia(clean: String): Pair<SniffedCategory, String>? =
        when {
            clean.endsWith(".jpg") || clean.endsWith(".jpeg") -> SniffedCategory.IMAGE to "image/jpeg"
            clean.endsWith(".png") -> SniffedCategory.IMAGE to "image/png"
            clean.endsWith(".webp") -> SniffedCategory.IMAGE to "image/webp"
            clean.endsWith(".gif") -> SniffedCategory.IMAGE to MIME_TYPE_IMAGE_GIF
            else -> null
        }

    /** Detects a sniffable media type from an accept header, or null. */
    private fun detectMediaByAccept(accept: String): Pair<SniffedCategory, String>? =
        when {
            accept.startsWith("video/") -> SniffedCategory.VIDEO to "video/*"
            accept.startsWith("audio/") -> SniffedCategory.AUDIO to "audio/*"
            else -> null
        }
}
