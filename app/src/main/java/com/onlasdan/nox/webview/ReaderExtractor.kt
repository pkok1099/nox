package com.onlasdan.nox.webview

import android.content.Context
import com.onlasdan.nox.R
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.i18n.AppLanguage
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import com.onlasdan.nox.ui.error.NoxErrorMapper
import com.onlasdan.nox.ui.error.NoxReaderErrorMapper
import com.onlasdan.nox.ui.error.ReaderFallbackReason
import com.onlasdan.nox.ui.state.ReaderBlock
import com.onlasdan.nox.ui.state.ReaderBlockType
import com.onlasdan.nox.ui.state.ReaderContent
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.roundToInt

private const val WORDS_PER_MINUTE = 210.0

/**
 * Localized messages used when reader extraction falls back. Production
 * callers build them from string resources; [DEFAULT] keeps the fallback
 * defaults for unit tests that parse without a Context.
 */
public data class ReaderFallbackMessages(
    /** Message when extraction returned no usable JSON. */
    public val noContent: String,
    /** Message when the article JSON contained no content blocks. */
    public val noMainContent: String,
    /** Message when parsing the extraction result failed. */
    public val extractFailed: String,
    /** Message when there is no active WebView to extract from. */
    public val noActivePage: String,
    /** Title used when the page has no title; production resolves it from resources. */
    public val defaultTitle: String = "Reader mode",
) {
    /** The fallback defaults used when no Context is available. */
    public companion object {
        /** Default fallback messages. */
        public val DEFAULT: ReaderFallbackMessages =
            ReaderFallbackMessages(
                noContent = "Konten artikel tidak ditemukan pada halaman ini.",
                noMainContent = "Konten artikel utama tidak ditemukan pada halaman ini.",
                extractFailed = "Tidak dapat mengekstrak artikel dari halaman ini.",
                noActivePage = "Tidak ada halaman aktif.",
            )
    }
}

/**
 * Resolves the reader fallback messages from string resources for [language].
 * @param base the context used to read the resources.
 * @param language the stored language value.
 */
internal fun readerFallbackMessages(base: Context?, language: String?): ReaderFallbackMessages {
    if (base == null) {
        return ReaderFallbackMessages.DEFAULT
    }

    fun label(reason: ReaderFallbackReason): String =
        AppLanguage.localizedString(
            base = base,
            value = language,
            id = NoxReaderErrorMapper.mapFallback(reason = reason).messageRes,
        )
    return ReaderFallbackMessages(
        noContent = label(ReaderFallbackReason.NO_CONTENT),
        noMainContent = label(ReaderFallbackReason.NO_MAIN_CONTENT),
        extractFailed = label(ReaderFallbackReason.EXTRACT_FAILED),
        noActivePage = label(ReaderFallbackReason.NO_ACTIVE_PAGE),
        defaultTitle =
            AppLanguage.localizedString(
                base = base,
                value = language,
                id = R.string.reader_mode_title,
            ),
    )
}

/** Records one reader fallback with its original detail. */
internal fun recordReaderFailure(reason: ReaderFallbackReason, detail: String) {
    val spec = NoxReaderErrorMapper.mapFallback(reason = reason, technicalDetail = detail)
    NoxErrorDiagnostics.record(area = NoxErrorArea.READER, spec = spec)
}

/**
 * The reader extractor singleton.
 */
private val readerExtractionScript: String =

    """
    (function() {
      try {
        if (!document.body) {
          return JSON.stringify({
            title: document.title || location.hostname,
            byline: location.hostname || '',
            siteName: location.hostname || '',
            publishedTime: '',
            strippedCount: 0,
            extracted: false,
            blocks: []
          });
        }

        var host = (location.hostname || '').replace(/^www\./i, '');
        function cleanText(s) {
          return (s || '').replace(/\u00a0/g, ' ').replace(/[ \t]+/g, ' ').replace(/\n{3,}/g, '\n\n').trim();
        }
        function metaContent(selectors) {
          for (var i = 0; i < selectors.length; i++) {
            var el = document.querySelector(selectors[i]);
            if (el) {
              var v = el.getAttribute('content') || el.textContent || '';
              v = cleanText(v);
              if (v) return v;
            }
          }
          return '';
        }

        var siteName = metaContent(['meta[property="og:site_name"]', 'meta[name="application-name"]']) || host;
        var rawTitle = metaContent(['meta[property="og:title"]', 'meta[name="twitter:title"]']) || '';
        var docH1 = document.querySelector('article h1, main h1, [role="main"] h1, h1');
        var h1Text = docH1 ? cleanText(docH1.innerText || docH1.textContent) : '';
        var title = h1Text.length >= 8 ? h1Text : (rawTitle || cleanText(document.title) || host);
        if (!h1Text && siteName && title.length > siteName.length + 5) {
          var seps = [' | ', ' - ', ' — ', ' – ', ' · ', ' :: '];
          for (var s = 0; s < seps.length; s++) {
            var idx = title.lastIndexOf(seps[s]);
            if (idx > 8 && title.slice(idx + seps[s].length).toLowerCase().indexOf(siteName.toLowerCase()) !== -1) {
              title = title.slice(0, idx).trim();
              break;
            }
          }
        }

        var byline = metaContent([
          'meta[name="author"]',
          'meta[property="article:author"]',
          'meta[name="parsely-author"]',
          '[rel="author"]',
          '.byline',
          '.author-name',
          '.article-author',
          '[itemprop="author"]'
        ]);
        if (byline.length > 80) byline = byline.slice(0, 80).trim();
        if (/^https?:\/\//i.test(byline)) byline = '';

        var publishedTime = '';
        var timeEl = document.querySelector('article time, main time, time[datetime], [itemprop="datePublished"]');
        if (timeEl) {
          publishedTime = cleanText(timeEl.innerText || timeEl.getAttribute('datetime') || '');
        } else {
          publishedTime = metaContent(['meta[property="article:published_time"]', 'meta[name="publish-date"]']);
        }
        if (publishedTime.indexOf('T') !== -1 && /^\d{4}-\d{2}-\d{2}T/.test(publishedTime)) {
          publishedTime = publishedTime.slice(0, 10);
        }
        if (publishedTime.length > 36) publishedTime = publishedTime.slice(0, 36).trim();

        var root = document.body.cloneNode(true);
        var strippedCount = 0;

        var hardSelectors = [
          'script', 'style', 'noscript', 'iframe', 'form', 'nav', 'footer', 'aside',
          'button', 'input', 'select', 'textarea', 'svg', 'canvas', 'dialog', 'menu',
          '[role="banner"]', '[role="navigation"]', '[role="complementary"]',
          '[role="contentinfo"]', '[role="search"]', '[aria-hidden="true"]', '[hidden]'
        ].join(',');
        var hardNodes = root.querySelectorAll(hardSelectors);
        for (var i = 0; i < hardNodes.length; i++) {
          var hn = hardNodes[i];
          if (hn && hn.parentNode) {
            hn.parentNode.removeChild(hn);
            strippedCount++;
          }
        }

        var headerNodes = root.querySelectorAll('header');
        for (var i = 0; i < headerNodes.length; i++) {
          var hd = headerNodes[i];
          if (hd && hd.parentNode && !hd.closest('article')) {
            hd.parentNode.removeChild(hd);
            strippedCount++;
          }
        }

        var clutterRe = /\b(ad|ads|advert|advertisement|ad-slot|ad-box|adunit|adsense|banner|sponsor|sponsored|promo|promotion|popup|modal|cookie|consent|gdpr|newsletter|subscribe|subscription|signup|sign-up|sidebar|side-bar|widget|social|share|sharing|comment|comments|disqus|related|recommend|recommended|outbrain|taboola|breadcrumb|breadcrumbs|toc|table-of-contents|pagination|pager|toolbar|navbar|topbar|bottombar|sticky|floating|paywall|nav-menu|site-nav|footer-nav)\b/i;
        var keepRe = /\b(article|story|entry-content|post-content|article-content|article-body|main-content|markdown-body|prose|post-body)\b/i;

        var allEls = Array.from(root.querySelectorAll('*'));
        for (var i = 0; i < allEls.length; i++) {
          var el = allEls[i];
          if (!el || !el.parentNode) continue;
          var tag = (el.tagName || '').toLowerCase();
          if (tag === 'article' || tag === 'main' || tag === 'body' || tag === 'p' || tag === 'h1' || tag === 'h2' || tag === 'h3' || tag === 'h4') continue;
          var sig = ((el.id || '') + ' ' + (typeof el.className === 'string' ? el.className : '') + ' ' + (el.getAttribute('role') || '') + ' ' + (el.getAttribute('data-testid') || '')).trim();
          if (sig && clutterRe.test(sig) && !keepRe.test(sig)) {
            el.parentNode.removeChild(el);
            strippedCount++;
          }
        }

        function linkDensity(node) {
          var total = cleanText(node.textContent || '').length;
          if (total === 0) return 1;
          var links = node.querySelectorAll('a');
          var linkLen = 0;
          for (var k = 0; k < links.length; k++) {
            linkLen += cleanText(links[k].textContent || '').length;
          }
          return linkLen / total;
        }

        function scoreCandidate(node) {
          var tag = (node.tagName || '').toLowerCase();
          var sig = ((node.id || '') + ' ' + (typeof node.className === 'string' ? node.className : '')).trim();
          var ps = node.querySelectorAll('p');
          var score = 0;
          if (tag === 'article') score += 45;
          else if (tag === 'main' || node.getAttribute('role') === 'main' || node.getAttribute('itemprop') === 'articleBody') score += 32;
          else if (tag === 'section') score += 10;
          if (keepRe.test(sig)) score += 28;
          if (clutterRe.test(sig)) score -= 45;

          var textLen = 0;
          for (var j = 0; j < ps.length; j++) {
            var pt = cleanText(ps[j].textContent || '');
            if (pt.length >= 25) {
              score += 4 + Math.min(pt.length / 45, 16);
              score += (pt.split(',').length - 1);
              textLen += pt.length;
            }
          }
          if (ps.length === 0) {
            var fallbackLen = cleanText(node.textContent || '').length;
            if (fallbackLen > 240) score += Math.min(fallbackLen / 80, 24);
          }
          var ld = linkDensity(node);
          if (ld > 0.45) score *= 0.25;
          else if (ld > 0.25) score *= 0.65;
          if (textLen < 120 && tag !== 'article' && tag !== 'main') score -= 15;
          return score;
        }

        var candidates = Array.from(root.querySelectorAll('article, main, [role="main"], [itemprop="articleBody"], section, div'));
        var bestNode = root;
        var bestScore = -1;
        for (var c = 0; c < candidates.length; c++) {
          var cand = candidates[c];
          var sc = scoreCandidate(cand);
          if (sc > bestScore) {
            bestScore = sc;
            bestNode = cand;
          }
        }
        if (bestScore < 10) {
          bestNode = root.querySelector('article') || root.querySelector('main') || root.querySelector('[role="main"]') || root;
        }

        var boilerplateRe = /^(advertisement|sponsored|read more|continue reading|subscribe|sign up|log in|cookie policy|accept cookies|share this|follow us|related articles|recommended for you|all rights reserved|back to top)$/i;
        var blocks = [];
        var seen = {};
        var normTitle = title.toLowerCase();

        var contentEls = bestNode.querySelectorAll('h1, h2, h3, h4, p, blockquote, li, pre');
        for (var i = 0; i < contentEls.length; i++) {
          var el = contentEls[i];
          var tag = (el.tagName || '').toLowerCase();
          if (tag === 'p' && (el.closest('blockquote') || el.closest('li'))) continue;
          if (tag === 'li') {
            var parentList = el.parentElement;
            if (parentList && linkDensity(parentList) > 0.65) continue;
            if (el.querySelector('li')) continue;
          }
          var txt = cleanText(el.innerText || el.textContent || '');
          if (!txt) continue;
          if (txt.toLowerCase() === normTitle) continue;
          if (boilerplateRe.test(txt)) continue;

          var type = 'PARAGRAPH';
          if (tag === 'h1' || tag === 'h2') {
            if (txt.length < 3 || txt.length > 160) continue;
            type = 'HEADING';
          } else if (tag === 'h3' || tag === 'h4') {
            if (txt.length < 3 || txt.length > 160) continue;
            type = 'SUBHEADING';
          } else if (tag === 'blockquote') {
            if (txt.length < 15) continue;
            type = 'QUOTE';
          } else if (tag === 'li') {
            if (txt.length < 12) continue;
            type = 'LIST_ITEM';
          } else if (tag === 'pre') {
            if (txt.length < 6) continue;
            type = 'CODE';
          } else {
            if (txt.length < 22) continue;
            if (linkDensity(el) > 0.72 && txt.length < 90) continue;
          }

          var key = type + ':' + txt;
          if (seen[key]) continue;
          seen[key] = true;
          blocks.push({ type: type, text: txt });
          if (blocks.length >= 160) break;
        }

        if (blocks.length === 0) {
          var rawLines = cleanText(bestNode.innerText || bestNode.textContent || '').split(/\n+/);
          for (var r = 0; r < rawLines.length; r++) {
            var line = cleanText(rawLines[r]);
            if (line.length >= 25 && line.toLowerCase() !== normTitle && !boilerplateRe.test(line)) {
              if (!seen['P:' + line]) {
                seen['P:' + line] = true;
                blocks.push({ type: 'PARAGRAPH', text: line });
                if (blocks.length >= 80) break;
              }
            }
          }
        }

        return JSON.stringify({
          title: title,
          byline: byline || siteName,
          siteName: siteName,
          publishedTime: publishedTime,
          strippedCount: strippedCount,
          extracted: blocks.length > 0,
          blocks: blocks
        });
      } catch (e) {
        return JSON.stringify({
          title: document.title || location.hostname || 'Reader',
          byline: location.hostname || '',
          siteName: location.hostname || '',
          publishedTime: '',
          strippedCount: 0,
          extracted: false,
          blocks: []
        });
      }
    })()
    """.trimIndent()

/**
 * The reader extractor of the readerextractor.
 */
public object ReaderExtractor {
    /**
     * The extraction script.
     */
    public val extractionScript: String = readerExtractionScript

    /**
     * Parses one reader block, or null when the JSON object is absent
     * or its text is blank.
     */
    private fun parseReaderBlock(bObj: JSONObject?): ReaderBlock? {
        val obj = bObj ?: return null
        val text = obj.optString("text").trim()
        if (text.isEmpty()) {
            return null
        }
        return ReaderBlock(type = readerBlockType(obj.optString("type")), text = text)
    }

    /**
     * Maps a raw block type name from the extractor JSON to a [ReaderBlockType].
     * Unknown names fall back to [ReaderBlockType.PARAGRAPH].
     */
    private fun readerBlockType(typeName: String): ReaderBlockType =
        when (typeName) {
            "HEADING" -> ReaderBlockType.HEADING
            "SUBHEADING" -> ReaderBlockType.SUBHEADING
            "QUOTE" -> ReaderBlockType.QUOTE
            "LIST_ITEM" -> ReaderBlockType.LIST_ITEM
            "CODE" -> ReaderBlockType.CODE
            else -> ReaderBlockType.PARAGRAPH
        }

    /**
     * Parses the reader result JSON into reader content, with fallbacks when absent.
     */
    public fun parseResult(
        rawEvalResult: String?,
        fallbackTitle: String?,
        fallbackUrl: String?,
        fallbackMessages: ReaderFallbackMessages = ReaderFallbackMessages.DEFAULT,
    ): ReaderContent {
        val fallbackDomain = UrlHelper.extractDomain(fallbackUrl.orEmpty())
        val fallbackTitleClean = fallbackTitle?.takeIf { it.isNotBlank() } ?: fallbackMessages.defaultTitle
        if (rawEvalResult.isNullOrBlank() || rawEvalResult == "null") {
            recordReaderFailure(
                reason = ReaderFallbackReason.NO_CONTENT,
                detail = "Reader extraction returned ${rawEvalResult ?: "null"}",
            )
            return fallbackReaderContent(fallbackTitleClean, fallbackDomain, fallbackMessages.noContent)
        }
        return runCatching { parseReaderJson(rawEvalResult, fallbackTitleClean, fallbackDomain) }.fold(
            onSuccess = { content -> handleParsedContent(content, fallbackMessages) },
            onFailure = { failure ->
                recordReaderFailure(
                    reason = ReaderFallbackReason.EXTRACT_FAILED,
                    detail = NoxErrorMapper.throwableDetail(failure),
                )
                fallbackReaderContent(fallbackTitleClean, fallbackDomain, fallbackMessages.extractFailed)
            },
        )
    }

    /** Parses the wrapped JSON result returned by WebView. */
    private fun parseReaderJson(
        rawEvalResult: String,
        fallbackTitle: String,
        fallbackDomain: String,
    ): ReaderContent {
        val obj = JSONObject(JSONObject("{\"v\":$rawEvalResult}").getString("v"))
        return readerContentFromJson(obj, fallbackTitle, fallbackDomain)
    }

    /** Replaces an empty parsed article with the localized no-content placeholder. */
    private fun handleParsedContent(content: ReaderContent, fallbackMessages: ReaderFallbackMessages): ReaderContent {
        if (content.blocks.isNotEmpty()) {
            return content
        }
        recordReaderFailure(
            reason = ReaderFallbackReason.NO_MAIN_CONTENT,
            detail = "Reader extraction returned no content blocks",
        )
        return content.copy(
            paragraphs = listOf(fallbackMessages.noMainContent),
            blocks = listOf(ReaderBlock(ReaderBlockType.PARAGRAPH, fallbackMessages.noMainContent)),
            isArticleExtracted = false,
        )
    }

    /**
     * Parses the reader blocks of the extracted JSON object.
     */
    private fun parseReaderBlocks(obj: JSONObject): List<ReaderBlock> {
        val arr = obj.optJSONArray("blocks") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { parseReaderBlock(arr.optJSONObject(it)) }
    }

    /**
     * Counts the words in the final reader blocks.
     */
    private fun readerWordCount(blocks: List<ReaderBlock>): Int =
        blocks.sumOf { block ->
            block.text.split(Regex("\\s+")).count { it.isNotBlank() }
        }

    /**
     * Builds reader content from the extracted JSON object.
     */
    private fun readerContentFromJson(
        obj: JSONObject,
        fallbackTitle: String,
        fallbackDomain: String,
    ): ReaderContent {
        val blocks = parseReaderBlocks(obj)
        val paragraphs = blocks.map { it.text }
        val wordCount = readerWordCount(blocks)
        val siteName = obj.optString("siteName").ifBlank { fallbackDomain }
        val byline = obj.optString("byline").ifBlank { siteName }
        return ReaderContent(
            title = obj.optString("title").ifBlank { fallbackTitle },
            byline = byline,
            paragraphs = paragraphs,
            blocks = blocks,
            siteName = siteName,
            publishedTime = obj.optString("publishedTime"),
            wordCount = wordCount,
            estimatedReadMinutes = max(1, (wordCount / WORDS_PER_MINUTE).roundToInt()),
            strippedClutterCount = obj.optInt("strippedCount", 0).coerceAtLeast(0),
            isArticleExtracted = obj.optBoolean("extracted", blocks.isNotEmpty()) && blocks.isNotEmpty(),
        )
    }

    /**
     * Builds fallback reader content with the given message as its only paragraph.
     */
    private fun fallbackReaderContent(
        title: String,
        domain: String,
        message: String,
    ): ReaderContent =
        ReaderContent(
            title = title,
            byline = domain,
            paragraphs = listOf(message),
            siteName = domain,
            isArticleExtracted = false,
        )
}
