package com.onlasdan.nox.webview

import android.content.Context
import android.webkit.WebView
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import com.onlasdan.nox.ui.error.NoxErrorMapper
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.ReaderContent
import com.onlasdan.nox.ui.viewmodel.isNeverSavePasswordHost
import org.json.JSONObject

/** Largest page source kept for view-source, in characters. */
internal const val MAX_VIEW_SOURCE_CHARS = 2 * 1024 * 1024

/** Marker appended when extracted view-source exceeds [MAX_VIEW_SOURCE_CHARS]. */
internal const val VIEW_SOURCE_TRUNCATED_MARKER = "\n<!-- dipotong -->"

/** Extra character sent from JS so Kotlin can detect that the source was cut. */
private const val VIEW_SOURCE_JS_PROBE_EXTRA_CHARS = 1

/**
 * Builds the JavaScript that returns the page source, sliced in the renderer
 * so a huge DOM is never transferred to the app in full. Sending at most
 * `maxChars + 1` characters lets Kotlin detect truncation with the same
 * UTF-16 length semantics it uses for its own cap.
 */
internal fun buildViewSourceExtractScript(maxChars: Int = MAX_VIEW_SOURCE_CHARS): String {
    require(maxChars >= 0) { "maxChars must not be negative" }
    val probeLength = maxChars + VIEW_SOURCE_JS_PROBE_EXTRA_CHARS
    return "(function(){var s=document.documentElement?" +
        "document.documentElement.outerHTML:'';" +
        "return s.length>$maxChars?s.slice(0,$probeLength):s;})()"
}

/**
 * Caps extracted view-source to [maxChars] and appends
 * [VIEW_SOURCE_TRUNCATED_MARKER] when the source was cut.
 */
internal fun capViewSource(html: String, maxChars: Int = MAX_VIEW_SOURCE_CHARS): String {
    if (html.length > maxChars) {
        return html.take(maxChars) + VIEW_SOURCE_TRUNCATED_MARKER
    }
    return html
}

/** Records a missing WebView and builds the reader fallback content. */
internal fun missingReaderPageContent(
    tabId: Long,
    message: String,
    title: String,
): ReaderContent {
    NoxErrorDiagnostics.record(
        area = NoxErrorArea.READER,
        code = "reader_no_active_page",
        detail = "No WebView for tab $tabId",
    )
    return ReaderContent(
        title = title,
        byline = "",
        paragraphs = listOf(message),
        isArticleExtracted = false,
    )
}

/** Applies per-page enhancements when a page load finishes. */
internal class WebViewPageFinishedHandler(
    private val state: WebViewPoolState,
    private val callbacks: WebViewCallbacks,
    private val scriptInjector: UserScriptInjector,
) {
    /** Handles a finished page load for a tab. */
    internal fun handlePageFinished(
        tab: BrowserTab,
        view: WebView?,
        url: String?,
    ) {
        val safeUrl = url ?: view?.url.orEmpty()
        if (safeUrl == ABOUT_BLANK_URL) {
            return
        }
        val (safeTitle, pageDomain) = pageFinishedInfo(view, safeUrl)
        if (pageDomain.isNotBlank()) {
            state.tabDomains[tab.id] = pageDomain
        }
        callbacks.onPageFinished(
            tabId = tab.id,
            url = safeUrl,
            title = safeTitle,
            canGoBack = view?.canGoBack() == true,
            canGoForward = view?.canGoForward() == true,
        )
        applyPageFinishedEnhancements(view, safeUrl, pageDomain)
        runPageFinishedExtras(tab, view, safeUrl)
    }

    /** Returns the title and domain of a finished page load. */
    private fun pageFinishedInfo(view: WebView?, safeUrl: String): Pair<String, String> {
        val safeTitle = view?.title?.takeIf { it.isNotBlank() } ?: UrlHelper.extractDomain(safeUrl)
        val pageDomain = UrlHelper.extractDomain(safeUrl)
        return safeTitle to pageDomain
    }

    /** Runs the post-load extras of a finished page (password hook and media scan). */
    private fun runPageFinishedExtras(
        tab: BrowserTab,
        view: WebView?,
        safeUrl: String,
    ) {
        val pageDomain = UrlHelper.extractDomain(safeUrl)
        if (shouldOfferPasswordSave(tab, safeUrl, pageDomain)) {
            scriptInjector.injectPasswordCaptureHook(tab.id, view)
        }
        if (safeUrl.startsWith("http")) {
            scriptInjector.scanDomMedia(tab.id, view)
        }
    }

    /** Applies the per-page enhancements of a finished load. */
    private fun applyPageFinishedEnhancements(
        view: WebView?,
        safeUrl: String,
        pageDomain: String,
    ) {
        val shouldForceDark = state.currentSettings.nightMode && state.currentSettings.forceDarkWeb
        syncNightModeCss(view, shouldForceDark)
        if (state.currentSettings.privacy.disableWebRtc) {
            view?.evaluateJavascript(
                "try{Object.defineProperty(window,'RTCPeerConnection'," +
                    "{value:undefined});Object.defineProperty(window," +
                    "'webkitRTCPeerConnection',{value:undefined});}catch(e){}",
                null,
            )
        }
        injectCosmeticAdRules(view, pageDomain)
        val siteAdBlock = state.effectiveAdBlocking(pageDomain)
        if (siteAdBlock && isYouTubeDomain(pageDomain)) {
            injectYouTubeAdSkipper(view)
        }
        if (state.currentSettings.scriptsEnabled) {
            scriptInjector.injectMatchingUserScripts(view, safeUrl)
        }
    }

    /** Returns whether the password-save hook should be offered for this page. */
    private fun shouldOfferPasswordSave(
        tab: BrowserTab,
        safeUrl: String,
        pageDomain: String,
    ): Boolean {
        val isSavableDomain =
            !isNeverSavePasswordHost(pageDomain, state.currentSettings.neverSavePasswordDomains)
        return state.currentSettings.offerToSavePasswords &&
            !tab.isIncognito &&
            safeUrl.startsWith("http") &&
            isSavableDomain
    }

    internal fun injectCosmeticAdRules(view: WebView?, domain: String) {
        if (view == null || domain.isBlank()) {
            return
        }
        val selectors = state.adBlocker.cosmeticSelectorsForDomain(domain)
        if (selectors.isEmpty()) {
            return
        }
        val css = selectors.joinToString(", ") + " { display: none !important; visibility: hidden !important; }"
        val escapedCss = JSONObject.quote(css)
        val escapedCombinedSelector = JSONObject.quote(selectors.take(MAX_COSMETIC_SELECTORS).joinToString(", "))
        val js =
            COSMETIC_AD_RULES_JS
                .replace("__NOX_CSS__", escapedCss)
                .replace("__NOX_COMBINED_SELECTOR__", escapedCombinedSelector)
        view.evaluateJavascript(js, null)
    }

    private fun isYouTubeDomain(domain: String): Boolean {
        val d = domain.lowercase().removePrefix("www.")
        return d == "youtube.com" || d.endsWith(".youtube.com") || d == "youtu.be"
    }

    /**
     * Best-effort YouTube video ad skipper.
     * Note: Full YouTube ad blocking is not achievable with request interception alone because
     * video ads are served from the same domains (youtube.com / googlevideo.com) as normal
     * video content. This script only acts when the player marks an active ad (.ad-showing)
     * so normal video playback is unaffected.
     */
    private fun injectYouTubeAdSkipper(view: WebView?) {
        if (view == null) {
            return
        }
        view.evaluateJavascript(YOUTUBE_AD_SKIPPER_JS, null)
    }
}

/** Injects user scripts and bridge hooks into loaded pages. */
internal class UserScriptInjector(
    private val state: WebViewPoolState,
    private val context: Context? = null,
) : WebViewPoolPageTools {
    internal fun injectMatchingUserScripts(view: WebView?, url: String) {
        if (view == null || !url.startsWith("http")) {
            return
        }
        val list = state.activeScripts
        if (list.isEmpty()) {
            return
        }
        list.forEach { script ->
            if (matchesPattern(url, script.matchPattern) && script.code.isNotBlank()) {
                val wrapped =
                    "try { (function(){\n${script.code}\n})(); } " +
                        "catch(e) { console.warn('Nox script error:', e); }"
                view.evaluateJavascript(wrapped, null)
            }
        }
    }

    private fun matchesPattern(url: String, pattern: String): Boolean {
        val clean = pattern.trim()
        val isMatchAllPattern =
            clean.isEmpty() || clean == "*" || clean == "*://*/*" || clean == "<all_urls>"
        if (isMatchAllPattern) {
            return true
        }
        return clean.split(',', '\n').map { it.trim() }.filter { it.isNotEmpty() }.any { p ->
            runCatching { Regex(patternToRegexStr(p), RegexOption.IGNORE_CASE).containsMatchIn(url) }
                .getOrElse { url.contains(p.replace("*", ""), ignoreCase = true) }
        }
    }

    /** Converts a match-pattern glob into an anchored regex string. */
    private fun patternToRegexStr(pattern: String): String =
        buildString {
            append("^")
            pattern.forEach { ch ->
                when (ch) {
                    '*' -> append(".*")
                    '.', '?', '+', '(', ')', '[', ']', '{', '}', '^', '$', '|', '\\' -> append("\\$ch")
                    else -> append(ch)
                }
            }
            append("$")
        }

    internal fun injectPasswordCaptureHook(tabId: Long, view: WebView?) {
        if (view == null) {
            return
        }
        val token = state.getOrCreatePageBridgeToken(tabId)
        val js = PASSWORD_CAPTURE_HOOK_JS.replace(NOX_TOKEN_PLACEHOLDER, token)
        view.evaluateJavascript(js, null)
    }

    internal fun scanDomMedia(tabId: Long, view: WebView?) {
        if (view == null) {
            return
        }
        val token = state.getOrCreatePageBridgeToken(tabId)
        val js = DOM_MEDIA_SCAN_JS.replace(NOX_TOKEN_PLACEHOLDER, token)
        view.evaluateJavascript(js, null)
    }

    /**
     * Performs the scan dom media for tab operation.
     * @param tabId the tab id.
     */
    override fun scanDomMediaForTab(tabId: Long) {
        scanDomMedia(tabId, state.views[tabId])
    }

    /**
     * Starts the mark as ad picker.
     * @param tabId the tab id.
     * @return the mark as ad picker.
     */
    override fun startMarkAsAdPicker(tabId: Long): Boolean {
        val wv = state.views[tabId] ?: return false
        val token = state.getOrCreatePageBridgeToken(tabId)
        val js = MARK_AS_AD_PICKER_JS.replace(NOX_TOKEN_PLACEHOLDER, token)
        wv.evaluateJavascript(js, null)
        return true
    }

    /**
     * Performs the extract source operation.
     * @param tabId the tab id.
     * @param onResult the on result.
     */
    override fun extractSource(tabId: Long, onResult: (String) -> Unit) {
        val wv = state.views[tabId]
        if (wv == null) {
            onResult("<!-- Tidak ada halaman aktif -->")
            return
        }
        wv.evaluateJavascript(buildViewSourceExtractScript()) { raw ->
            val unescapedResult =
                runCatching {
                    JSONObject("{\"v\":$raw}").getString("v")
                }
            unescapedResult.exceptionOrNull()?.let { failure ->
                NoxErrorDiagnostics.record(
                    area = NoxErrorArea.UI_ACTION,
                    code = "view_source_parse_failed",
                    detail = NoxErrorMapper.throwableDetail(failure),
                )
            }
            val unescaped = unescapedResult.getOrElse { raw ?: "<!-- Sumber kosong -->" }
            // Cap the extracted HTML: a page with a huge DOM used to be laid out in a
            // single Compose Text and copied whole to the clipboard. The JS side
            // already slices before transfer; this cap stays as the second line of defense.
            onResult(capViewSource(unescaped))
        }
    }

    /**
     * Performs the extract reader content operation.
     * @param tabId the tab id.
     * @param onResult the on result.
     */
    override fun extractReaderContent(tabId: Long, onResult: (ReaderContent) -> Unit) {
        val fallbackMessages = readerFallbackMessages(base = context, language = state.currentSettings.language)
        val wv = state.views[tabId]
        if (wv == null) {
            onResult(
                missingReaderPageContent(
                    tabId = tabId,
                    message = fallbackMessages.noActivePage,
                    title = fallbackMessages.defaultTitle,
                ),
            )
            return
        }
        wv.evaluateJavascript(ReaderExtractor.extractionScript) { raw ->
            onResult(
                ReaderExtractor.parseResult(
                    rawEvalResult = raw,
                    fallbackTitle = wv.title,
                    fallbackUrl = wv.url,
                    fallbackMessages = fallbackMessages,
                ),
            )
        }
    }
}
