package com.onlasdan.nox.network

import android.net.Uri
import java.net.HttpURLConnection
import java.net.URL

/**
 * The remove param rule.
 */
public data class RemoveParamRule(
    /**
     * The host of the remove param rule.
     */
    val host: String? = null,
    /**
     * The url substring of the remove param rule.
     */
    val urlSubstring: String? = null,
    /**
     * The param name of the remove param rule.
     */
    val paramName: String? = null,
    /**
     * The param regex of the remove param rule.
     */
    val paramRegex: Regex? = null,
)

/**
 * The parsed filter rules.
 */
public data class ParsedFilterRules(
    /**
     * The blocked hosts of the parsed filter rules.
     */
    val blockedHosts: Set<String> = emptySet(),
    /**
     * The third party blocked hosts of the parsed filter rules.
     */
    val thirdPartyBlockedHosts: Set<String> = emptySet(),
    /**
     * The list of url substrings.
     */
    val urlSubstrings: List<String> = emptyList(),
    /**
     * The list of third party url substrings.
     */
    val thirdPartyUrlSubstrings: List<String> = emptyList(),
    /**
     * The list of url regexes.
     */
    val urlRegexes: List<Regex> = emptyList(),
    /**
     * The list of third party url regexes.
     */
    val thirdPartyUrlRegexes: List<Regex> = emptyList(),
    /**
     * The redirect hosts of the parsed filter rules.
     */
    val redirectHosts: Map<String, String> = emptyMap(),
    /**
     * The list of redirect substrings.
     */
    val redirectSubstrings: List<Pair<String, String>> = emptyList(),
    /**
     * The list of remove param rules.
     */
    val removeParamRules: List<RemoveParamRule> = emptyList(),
    /**
     * The exception hosts of the parsed filter rules.
     */
    val exceptionHosts: Set<String> = emptySet(),
    /**
     * The list of global cosmetic selectors.
     */
    val globalCosmeticSelectors: List<String> = emptyList(),
    /**
     * The domain cosmetic selectors of the parsed filter rules.
     */
    val domainCosmeticSelectors: Map<String, List<String>> = emptyMap(),
    /**
     * The total rule count of the parsed filter rules.
     */
    val totalRuleCount: Int = 0,
)

/**
 * The ad blocker engine.
 */
public class AdBlockerEngine {
    @Volatile
    private var snapshot = ParsedFilterRules()

    @Volatile
    private var masterEnabled: Boolean = true

    @Volatile
    private var rulesGeneration: Long = 0L

    private val decisionCache =
        object : LinkedHashMap<String, Boolean>(DECISION_CACHE_INITIAL_CAPACITY, DECISION_CACHE_LOAD_FACTOR, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?): Boolean =
                size > DECISION_CACHE_INITIAL_CAPACITY
        }
    private val cacheLock = Any()

    /**
     * Performs the rebuild operation.
     */
    public fun rebuild(
        enabled: Boolean,
        includeBuiltin: Boolean,
        customFilters: List<String>,
        customCosmeticByDomain: Map<String, List<String>>,
        subscriptionRulesTexts: List<String>,
    ) {
        masterEnabled = enabled
        val hosts = HashSet<String>(HOSTS_INITIAL_CAPACITY)
        val thirdPartyHosts = HashSet<String>(THIRD_PARTY_HOSTS_INITIAL_CAPACITY)
        val exceptions = HashSet<String>(DEFAULT_RULE_CAPACITY)
        val substrings = ArrayList<String>(DEFAULT_RULE_CAPACITY)
        val thirdPartySubstrings = ArrayList<String>(DEFAULT_RULE_CAPACITY)
        val urlRegexes = ArrayList<Regex>(REGEX_INITIAL_CAPACITY)
        val thirdPartyUrlRegexes = ArrayList<Regex>(REGEX_INITIAL_CAPACITY)
        val redirectHosts = HashMap<String, String>(REDIRECT_RULE_CAPACITY)
        val redirectSubstrings = ArrayList<Pair<String, String>>(REDIRECT_RULE_CAPACITY)
        val removeParamRules = ArrayList<RemoveParamRule>(REDIRECT_RULE_CAPACITY)
        val globalCosmetic = ArrayList<String>(REDIRECT_RULE_CAPACITY)
        val domainCosmetic = HashMap<String, MutableList<String>>()
        var count = 0

        fun compileSafeRegex(pattern: String): Regex? {
            if (pattern.length !in 2..MAX_PATTERN_LENGTH) {
                return null
            }
            if (pattern.contains("+*") ||
                pattern.contains("*+") ||
                pattern.contains("++") ||
                pattern.contains("(.*)*") ||
                pattern.contains("(.+)+") ||
                pattern.contains("([^/]+)+")
            ) {
                return null
            }
            return runCatching { Regex(pattern, RegexOption.IGNORE_CASE) }.getOrNull()
        }

        if (includeBuiltin) {
            hosts.addAll(BUILTIN_AD_HOSTS)
            substrings.addAll(BUILTIN_URL_PATTERNS)
            count += BUILTIN_AD_HOSTS.size + BUILTIN_URL_PATTERNS.size
        }

        fun ingestLine(rawLine: String) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("!") || line.startsWith("[")) {
                return
            }
            if (line.startsWith("#") && !line.startsWith("##")) {
                return
            }

            // Cosmetic rule: example.com##.ad-banner or ##.ad-banner
            val cosmeticIdx = line.indexOf("##")
            if (cosmeticIdx >= 0 && !line.contains("#@#")) {
                val domainsPart = line.substring(0, cosmeticIdx).trim()
                val selector = line.substring(cosmeticIdx + 2).trim()
                if (selector.isNotEmpty() && selector.length <= MAX_SELECTOR_LENGTH) {
                    if (domainsPart.isEmpty()) {
                        if (globalCosmetic.size < MAX_GLOBAL_COSMETIC_RULES) {
                            globalCosmetic.add(selector)
                        }
                    } else {
                        domainsPart.split(',').forEach { rawDom ->
                            val d = rawDom.trim().lowercase().removePrefix("www.")
                            if (d.isNotEmpty() && !d.startsWith("~")) {
                                domainCosmetic.getOrPut(d) { mutableListOf() }.add(selector)
                            }
                        }
                    }
                    count++
                }
                return
            }

            // Exception rule: @@||example.com^
            if (line.startsWith("@@||")) {
                val host =
                    line
                        .removePrefix("@@||")
                        .substringBefore("^")
                        .substringBefore("/")
                        .substringBefore("$")
                        .trim()
                        .lowercase()
                        .removePrefix("www.")
                if (host.contains('.')) {
                    exceptions.add(host)
                    count++
                }
                return
            }

            val dollarIdx = line.indexOf('$')
            val rulePart =
                if (dollarIdx >= 0) {
                    line.substring(0, dollarIdx).trim()
                } else {
                    line
                }
            val rawOptionsPart =
                if (dollarIdx >= 0) {
                    line.substring(dollarIdx + 1)
                } else {
                    ""
                }
            val optionsPart = rawOptionsPart.lowercase()
            /**
             * The redirect target of the ad blocker engine.
             */
            var redirectTarget: String? = null
            /**
             * The remove param raw of the ad blocker engine.
             */
            var removeParamRaw: String? = null
            if (optionsPart.isNotEmpty()) {
                val opts = optionsPart.split(',').map { it.trim() }
                // Skip non-subresource / cosmetic exception / popup-only options to avoid false positives
                if (opts.any { it == "elemhide" || it == "generichide" || it == "document" } ||
                    (opts.contains("popup") && opts.size == 1)
                ) {
                    return
                }
                val rawOpts = rawOptionsPart.split(',').map { it.trim() }
                for (opt in rawOpts) {
                    val lowerOpt = opt.lowercase()
                    if (lowerOpt.startsWith("redirect=")) {
                        redirectTarget = opt.substringAfter("=", "").trim()
                    } else if (lowerOpt.startsWith("removeparam=")) {
                        removeParamRaw = opt.substringAfter("=", "").trim()
                    }
                }
            }
            val isThirdPartyOnly = optionsPart.split(',').any { it.trim() == "third-party" }

            // Handle $removeparam=... rules (strip tracking query parameters)
            if (!removeParamRaw.isNullOrEmpty() && removeParamRules.size < MAX_REMOVE_PARAM_RULES) {
                val hostScope =
                    if (rulePart.startsWith("||")) {
                        rulePart
                            .removePrefix(
                                "||",
                            ).substringBefore("^")
                            .substringBefore("/")
                            .trim()
                            .lowercase()
                            .removePrefix("www.")
                            .takeIf { it.contains('.') && !it.contains('*') }
                    } else {
                        null
                    }
                val subScope =
                    if (hostScope == null && rulePart != "*" && rulePart.length >= MIN_RULE_LENGTH) {
                        rulePart
                            .replace("*", "")
                            .replace("^", "")
                            .trim()
                            .lowercase()
                            .takeIf { it.length >= MIN_RULE_LENGTH }
                    } else {
                        null
                    }

                if (removeParamRaw.startsWith("/") &&
                    removeParamRaw.endsWith("/") &&
                    removeParamRaw.length >= MIN_RULE_LENGTH
                ) {
                    val rx = compileSafeRegex(removeParamRaw.substring(1, removeParamRaw.length - 1))
                    if (rx != null) {
                        removeParamRules.add(
                            RemoveParamRule(host = hostScope, urlSubstring = subScope, paramRegex = rx),
                        )
                        count++
                    }
                } else {
                    removeParamRaw.split('|').map { it.trim() }.filter { it.isNotEmpty() }.forEach { param ->
                        removeParamRules.add(
                            RemoveParamRule(host = hostScope, urlSubstring = subScope, paramName = param),
                        )
                        count++
                    }
                }
                return
            }

            // Regex-based URL pattern: /pattern/
            if (rulePart.length >= MIN_PATTERN_LENGTH && rulePart.startsWith("/") && rulePart.endsWith("/")) {
                val inner = rulePart.substring(1, rulePart.length - 1)
                val hasRegexMeta = inner.any { it in ".*+?[]()\\^\$|{}" }
                if (hasRegexMeta) {
                    val rx = compileSafeRegex(inner)
                    if (rx != null) {
                        if (isThirdPartyOnly && thirdPartyUrlRegexes.size < MAX_URL_REGEXES) {
                            thirdPartyUrlRegexes.add(rx)
                            count++
                        } else if (!isThirdPartyOnly && urlRegexes.size < MAX_URL_REGEXES) {
                            urlRegexes.add(rx)
                            count++
                        }
                    }
                    return
                }
            }

            // Adblock Plus domain rule: ||ads.example.com^
            if (rulePart.startsWith("||")) {
                val body = rulePart.removePrefix("||")
                val cleanHost =
                    body
                        .substringBefore("^")
                        .substringBefore("/")
                        .trim()
                        .lowercase()
                        .removePrefix("www.")
                if (cleanHost.isNotEmpty() && cleanHost.contains('.') && !cleanHost.contains('*')) {
                    if (!body.contains('/') || body.endsWith("^") || body.endsWith("/")) {
                        if (!redirectTarget.isNullOrEmpty()) {
                            redirectHosts[cleanHost] = redirectTarget
                        }
                        if (isThirdPartyOnly) {
                            thirdPartyHosts.add(cleanHost)
                        } else {
                            hosts.add(cleanHost)
                        }
                        count++
                        return
                    }
                }
                val pattern =
                    body
                        .replace("^", "")
                        .replace("*", "")
                        .trim()
                        .lowercase()
                if (pattern.length >= MIN_PATTERN_LENGTH) {
                    if (!redirectTarget.isNullOrEmpty() && redirectSubstrings.size < MAX_REDIRECT_RULES) {
                        redirectSubstrings.add(pattern to redirectTarget)
                    }
                    if (isThirdPartyOnly && thirdPartySubstrings.size < MAX_SUBSTRING_RULES) {
                        thirdPartySubstrings.add(pattern)
                        count++
                    } else if (!isThirdPartyOnly && substrings.size < MAX_SUBSTRING_RULES) {
                        substrings.add(pattern)
                        count++
                    }
                }
                return
            }

            // Hosts file format: 0.0.0.0 ads.example.com or 127.0.0.1 tracker.net
            if (rulePart.startsWith("0.0.0.0 ") || rulePart.startsWith("127.0.0.1 ")) {
                val host =
                    rulePart
                        .substringAfter(' ')
                        .substringBefore('#')
                        .trim()
                        .lowercase()
                        .removePrefix("www.")
                if (host.contains('.') && host != "localhost") {
                    hosts.add(host)
                    count++
                }
                return
            }

            // Plain domain or URL substring rule
            val clean = rulePart.trim().lowercase()
            if (clean.matches(Regex("^[a-z0-9.-]+\\.[a-z]{2,}$"))) {
                val cleanHost = clean.removePrefix("www.")
                if (isThirdPartyOnly) {
                    thirdPartyHosts.add(cleanHost)
                } else {
                    hosts.add(cleanHost)
                }
                count++
            } else if (clean.length >= MIN_PATTERN_LENGTH && !clean.startsWith("@@")) {
                val normalized = clean.removePrefix("*").removeSuffix("*")
                if (isThirdPartyOnly && thirdPartySubstrings.size < MAX_SUBSTRING_RULES) {
                    thirdPartySubstrings.add(normalized)
                    count++
                } else if (!isThirdPartyOnly && substrings.size < MAX_SUBSTRING_RULES) {
                    substrings.add(normalized)
                    count++
                }
            }
        }

        customFilters.forEach(::ingestLine)
        subscriptionRulesTexts.forEach { text ->
            text.lineSequence().take(MAX_FILTER_LINES).forEach(::ingestLine)
        }

        customCosmeticByDomain.forEach { (dom, selectors) ->
            val key = dom.lowercase().removePrefix("www.")
            val list = domainCosmetic.getOrPut(key) { mutableListOf() }
            selectors.forEach { sel ->
                if (sel.isNotBlank() && sel !in list) {
                    list.add(sel)
                    count++
                }
            }
        }

        snapshot =
            ParsedFilterRules(
                blockedHosts = hosts,
                thirdPartyBlockedHosts = thirdPartyHosts,
                urlSubstrings = substrings.distinct(),
                thirdPartyUrlSubstrings = thirdPartySubstrings.distinct(),
                urlRegexes = urlRegexes,
                thirdPartyUrlRegexes = thirdPartyUrlRegexes,
                redirectHosts = redirectHosts,
                redirectSubstrings = redirectSubstrings,
                removeParamRules = removeParamRules,
                exceptionHosts = exceptions,
                globalCosmeticSelectors = globalCosmetic,
                domainCosmeticSelectors = domainCosmetic,
                totalRuleCount = count,
            )
        rulesGeneration += 1L
        synchronized(cacheLock) {
            decisionCache.clear()
        }
    }

    /**
     * Returns whether is enabled.
     * @return the enabled.
     */
    public fun isEnabled(): Boolean = masterEnabled

    /**
     * Returns the total active rules.
     * @return the active rules.
     */
    public fun totalActiveRules(): Int = snapshot.totalRuleCount

    /**
     * Returns whether should block.
     */
    public fun shouldBlock(
        requestUrl: String,
        isMainFrame: Boolean,
        siteOverrideBlocking: Boolean? = null,
    ): Boolean {
        val uri = runCatching { Uri.parse(requestUrl) }.getOrNull() ?: return false
        return shouldBlockUri(
            uri = uri,
            isMainFrame = isMainFrame,
            pageDomain = "",
            siteOverrideBlocking = siteOverrideBlocking,
        )
    }

    /**
     * Returns whether should block uri.
     */
    public fun shouldBlockUri(
        uri: Uri,
        isMainFrame: Boolean,
        pageDomain: String = "",
        siteOverrideBlocking: Boolean? = null,
    ): Boolean {
        val active = siteOverrideBlocking ?: masterEnabled
        if (!active || isMainFrame) {
            return false
        }
        val current = snapshot
        if (current.totalRuleCount == 0) {
            return false
        }

        val host = uri.host?.lowercase()?.removePrefix("www.") ?: return false
        val cleanPageDomain = pageDomain.lowercase().removePrefix("www.")
        val rawUrl = uri.toString()
        val cacheKey = "$rulesGeneration|$cleanPageDomain|$rawUrl"
        synchronized(cacheLock) {
            decisionCache[cacheKey]?.let { return it }
        }

        val blocked =
            evaluateRuleMatch(
                host = host,
                lowerUrl = rawUrl.lowercase(),
                cleanPageDomain = cleanPageDomain,
                rules = current,
            )

        synchronized(cacheLock) {
            decisionCache[cacheKey] = blocked
        }
        return blocked
    }

    private fun evaluateRuleMatch(
        host: String,
        lowerUrl: String,
        cleanPageDomain: String,
        rules: ParsedFilterRules,
    ): Boolean {
        if (matchesHostSet(host, rules.exceptionHosts)) {
            return false
        }
        if (matchesHostSet(host, rules.blockedHosts)) {
            return true
        }

        val isThirdParty = cleanPageDomain.isNotEmpty() && !isSameSite(host, cleanPageDomain)
        if (isThirdParty && matchesHostSet(host, rules.thirdPartyBlockedHosts)) {
            return true
        }

        for (pattern in rules.urlSubstrings) {
            if (pattern.isNotEmpty() && lowerUrl.contains(pattern)) {
                return true
            }
        }
        if (isThirdParty) {
            for (pattern in rules.thirdPartyUrlSubstrings) {
                if (pattern.isNotEmpty() && lowerUrl.contains(pattern)) {
                    return true
                }
            }
        }
        for (rx in rules.urlRegexes) {
            if (rx.containsMatchIn(lowerUrl)) {
                return true
            }
        }
        if (isThirdParty) {
            for (rx in rules.thirdPartyUrlRegexes) {
                if (rx.containsMatchIn(lowerUrl)) {
                    return true
                }
            }
        }
        return false
    }

    /**
     * Returns the resolve redirect target.
     * @param uri the uri.
     * @param siteOverrideBlocking the site override blocking.
     * @return the redirect target, or null if not found.
     */
    public fun resolveRedirectTarget(uri: Uri, siteOverrideBlocking: Boolean? = null): String? {
        val active = siteOverrideBlocking ?: masterEnabled
        if (!active) {
            return null
        }
        val current = snapshot
        val host = uri.host?.lowercase()?.removePrefix("www.") ?: return null
        if (matchesHostSet(host, current.exceptionHosts)) {
            return null
        }

        // Check host map (including parent domain)
        current.redirectHosts[host]?.let { return it }
        var idx = host.indexOf('.')
        while (idx > 0 && idx < host.length - 1) {
            val parent = host.substring(idx + 1)
            current.redirectHosts[parent]?.let { return it }
            idx = host.indexOf('.', idx + 1)
        }
        val lowerUrl = uri.toString().lowercase()
        for ((pattern, target) in current.redirectSubstrings) {
            if (lowerUrl.contains(pattern)) {
                return target
            }
        }
        return null
    }

    /**
     * Returns the strip tracking params.
     * @param uri the uri.
     * @param siteOverrideBlocking the site override blocking.
     * @return the tracking params, or null if not found.
     */
    public fun stripTrackingParams(uri: Uri, siteOverrideBlocking: Boolean? = null): Uri? {
        val active = siteOverrideBlocking ?: masterEnabled
        if (!active) {
            return null
        }
        val current = snapshot
        if (current.removeParamRules.isEmpty() || uri.query.isNullOrEmpty()) {
            return null
        }
        val host = uri.host?.lowercase()?.removePrefix("www.") ?: return null
        if (matchesHostSet(host, current.exceptionHosts)) {
            return null
        }

        val lowerUrl = uri.toString().lowercase()
        val matchingRules =
            current.removeParamRules.filter { rule ->
                val hostOk = rule.host == null || host == rule.host || host.endsWith("." + rule.host)
                val subOk = rule.urlSubstring == null || lowerUrl.contains(rule.urlSubstring)
                hostOk && subOk
            }
        if (matchingRules.isEmpty()) {
            return null
        }

        val paramNames = runCatching { uri.queryParameterNames }.getOrNull() ?: return null
        if (paramNames.isEmpty()) {
            return null
        }

        var removedAny = false
        val builder = uri.buildUpon().clearQuery()
        for (name in paramNames) {
            val shouldStrip =
                matchingRules.any { rule ->
                    (rule.paramName != null && rule.paramName.equals(name, ignoreCase = true)) ||
                        (rule.paramRegex != null && rule.paramRegex.containsMatchIn(name))
                }
            if (shouldStrip) {
                removedAny = true
            } else {
                val values = uri.getQueryParameters(name)
                if (values.isEmpty()) {
                    builder.appendQueryParameter(name, null)
                } else {
                    values.forEach { v -> builder.appendQueryParameter(name, v) }
                }
            }
        }
        return if (removedAny) {
            builder.build()
        } else {
            null
        }
    }

    /**
     * Returns the cosmetic selectors for domain.
     * @param domain the domain.
     * @return the selectors for domain.
     */
    public fun cosmeticSelectorsForDomain(domain: String): List<String> {
        if (!masterEnabled) {
            return emptyList()
        }
        val current = snapshot
        val cleanDom = domain.lowercase().removePrefix("www.")
        val result = mutableListOf<String>()
        result.addAll(current.globalCosmeticSelectors)
        current.domainCosmeticSelectors[cleanDom]?.let { result.addAll(it) }
        val parts = cleanDom.split('.')
        if (parts.size > 2) {
            val root = parts.takeLast(2).joinToString(".")
            current.domainCosmeticSelectors[root]?.let { result.addAll(it) }
        }
        return result.distinct()
    }

    private fun isSameSite(requestHost: String, pageDomain: String): Boolean {
        if (requestHost == pageDomain) {
            return true
        }
        if (requestHost.endsWith(".$pageDomain") || pageDomain.endsWith(".$requestHost")) {
            return true
        }
        val reqParts = requestHost.split('.')
        val pageParts = pageDomain.split('.')
        if (reqParts.size >= 2 && pageParts.size >= 2) {
            val reqRoot = reqParts.takeLast(2).joinToString(".")
            val pageRoot = pageParts.takeLast(2).joinToString(".")
            return reqRoot == pageRoot
        }
        return false
    }

    private fun matchesHostSet(host: String, set: Set<String>): Boolean {
        if (set.isEmpty()) {
            return false
        }
        if (host in set) {
            return true
        }
        var idx = host.indexOf('.')
        while (idx > 0 && idx < host.length - 1) {
            val parent = host.substring(idx + 1)
            if (parent in set) {
                return true
            }
            idx = host.indexOf('.', idx + 1)
        }
        return false
    }

    /**
     * The companion object.
     */
    public companion object {
        private const val DECISION_CACHE_INITIAL_CAPACITY = 512
        private const val DECISION_CACHE_LOAD_FACTOR = 0.75f
        private const val HOSTS_INITIAL_CAPACITY = 4096
        private const val THIRD_PARTY_HOSTS_INITIAL_CAPACITY = 128
        private const val DEFAULT_RULE_CAPACITY = 64
        private const val REGEX_INITIAL_CAPACITY = 16
        private const val REDIRECT_RULE_CAPACITY = 32
        private const val MAX_SELECTOR_LENGTH = 200
        private const val MAX_GLOBAL_COSMETIC_RULES = 1000
        private const val MAX_REMOVE_PARAM_RULES = 300
        private const val MAX_REDIRECT_RULES = 300
        private const val MIN_RULE_LENGTH = 3
        private const val MIN_PATTERN_LENGTH = 4
        private const val MAX_PATTERN_LENGTH = 160
        private const val MAX_URL_REGEXES = 250
        private const val MAX_SUBSTRING_RULES = 2000
        private const val MAX_FILTER_LINES = 50_000
        private const val DOWNLOAD_CONNECT_TIMEOUT_MS = 10_000
        private const val DOWNLOAD_READ_TIMEOUT_MS = 15_000
        private const val HTTP_SUCCESS_MIN = 200
        private const val HTTP_SUCCESS_MAX = 299

        /**
         * Returns the download filter list.
         * @param url the url.
         * @return the filter list.
         */
        public fun downloadFilterList(url: String): Pair<String, Int> {
            val conn =
                (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = DOWNLOAD_CONNECT_TIMEOUT_MS
                    readTimeout = DOWNLOAD_READ_TIMEOUT_MS
                    setRequestProperty("User-Agent", "NoxBrowser/1.0")
                }
            try {
                val code = conn.responseCode
                if (code !in HTTP_SUCCESS_MIN..HTTP_SUCCESS_MAX) {
                    throw IllegalStateException("HTTP $code saat mengunduh filter.")
                }
                val text =
                    conn.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                        val sb = StringBuilder()
                        var lines = 0
                        while (lines < MAX_FILTER_LINES) {
                            val line = reader.readLine() ?: break
                            val trimmed = line.trim()
                            if (trimmed.isNotEmpty() && !trimmed.startsWith("!") && !trimmed.startsWith("[")) {
                                sb.appendLine(trimmed)
                                lines++
                            }
                        }
                        sb.toString()
                    }
                val count = text.lineSequence().count { it.isNotBlank() }
                return text to count
            } finally {
                conn.disconnect()
            }
        }

        /**
         * The list of preset subscriptions.
         */
        public val PRESET_SUBSCRIPTIONS: List<Pair<String, String>> =
            listOf(
                "EasyList (Adblock Plus)" to "https://easylist.to/easylist/easylist.txt",
                "EasyPrivacy (Trackers)" to "https://easylist.to/easylist/easyprivacy.txt",
                "Peter Lowe's Ad & Tracker List" to
                    "https://pgl.yoyo.org/adservers/serverlist.php?hostformat=adblockplus" +
                    "&showintro=0&mimetype=plaintext",
                "ABPindo (Indonesia)" to
                    "https://raw.githubusercontent.com/ABPindo/indonesianadblockrules/master/subscriptions/abpindo.txt",
            )

        /**
         * The builtin ad hosts.
         */
        public val BUILTIN_AD_HOSTS: Set<String> =
            setOf(
                // Google Ads, Tag Manager, Analytics & Funding
                "doubleclick.net",
                "googlesyndication.com",
                "googleadservices.com",
                "adservice.google.com",
                "pagead2.googlesyndication.com",
                "tpc.googlesyndication.com",
                "googletagservices.com",
                "google-analytics.com",
                "ssl.google-analytics.com",
                "www.google-analytics.com",
                "googletagmanager.com",
                "fundingchoicesmessages.google.com",
                // Social Ad Trackers & Pixels
                "connect.facebook.net",
                "pixel.facebook.com",
                "an.facebook.com",
                "analytics.tiktok.com",
                "ads.tiktok.com",
                "business-api.tiktok.com",
                "ads-twitter.com",
                "analytics.twitter.com",
                "static.ads-twitter.com",
                "snap.licdn.com",
                "px.ads.linkedin.com",
                "sc-static.net",
                "tr.snapchat.com",
                "ct.pinterest.com",
                "trk.pinterest.com",
                "events.reddit.com",
                "alb.reddit.com",
                "ads.yahoo.com",
                // Programmatic Ad Exchanges, SSPs & Native Ad Networks
                "adnxs.com",
                "adsrvr.org",
                "amazon-adsystem.com",
                "taboola.com",
                "outbrain.com",
                "criteo.com",
                "criteo.net",
                "pubmatic.com",
                "rubiconproject.com",
                "openx.net",
                "casalemedia.com",
                "mgid.com",
                "revcontent.com",
                "advertising.com",
                "bidswitch.net",
                "smartadserver.com",
                "teads.tv",
                "sharethrough.com",
                "media.net",
                "yieldmo.com",
                "33across.com",
                "triplelift.com",
                "adroll.com",
                "zedo.com",
                "undertone.com",
                "adform.net",
                "serving-sys.com",
                "sizmek.com",
                "flashtalking.com",
                "innovid.com",
                "adsafeprotected.com",
                "doubleverify.com",
                "moatads.com",
                "zemanta.com",
                "indexww.com",
                "lijit.com",
                "sovrn.com",
                "sonobi.com",
                "gumgum.com",
                "kargo.com",
                "spotxchange.com",
                "springserve.com",
                "mediavine.com",
                "adthrive.com",
                "ezoic.net",
                "setupad.com",
                "freestar.com",
                // Popunders & Mobile Ad SDK Domains
                "popads.net",
                "popcash.net",
                "propellerads.com",
                "adsterra.com",
                "exoclick.com",
                "juicyads.com",
                "hilltopads.net",
                "clickadu.com",
                "admaven.com",
                "onclasrv.com",
                "trafficjunky.net",
                "trafficstars.com",
                "unityads.unity3d.com",
                "applovin.com",
                "inmobi.com",
                "vungle.com",
                "adcolony.com",
                "ironsrc.com",
                "chartboost.com",
                "tapjoy.com",
                "startappservice.com",
                // Analytics, Telemetry, Session Replay & Fingerprinting
                "scorecardresearch.com",
                "quantserve.com",
                "chartbeat.net",
                "hotjar.com",
                "clarity.ms",
                "mixpanel.com",
                "segment.io",
                "segment.com",
                "amplitude.com",
                "heapanalytics.com",
                "fullstory.com",
                "logrocket.io",
                "mouseflow.com",
                "crazyegg.com",
                "luckyorange.com",
                "kissmetrics.com",
                "optimizely.com",
                "pendo.io",
                "braze.com",
                "onesignal.com",
                "appsflyer.com",
                "adjust.com",
                "branch.io",
                "kochava.com",
                "singular.net",
                "bat.bing.com",
                "mc.yandex.ru",
                "hm.baidu.com",
                "omtrdc.net",
                "demdex.net",
                "2o7.net",
                "everesttech.net",
                "krxd.net",
                "bluekai.com",
                "rlcdn.com",
                "adsymptotic.com",
                "mathtag.com",
                "eyeota.net",
                "tapad.com",
                "id5-sync.com",
                "crwdcntrl.net",
                "sentry.io",
                "bugsnag.com",
                "newrelic.com",
                "nr-data.net",
                "fpjs.io",
                "fingerprintjs.com",
            )

        /**
         * The list of builtin url patterns.
         */
        public val BUILTIN_URL_PATTERNS: List<String> =
            listOf(
                "/pagead/js/adsbygoogle",
                "/pagead/conversion",
                "/gtag/js",
                "/gtm.js",
                "/fbevents.js",
                "/analytics.js",
                "/ads/banner",
                "/adserver/",
                "/adservice/",
                "/popunder",
                "prebid.js",
                "pubads_impl",
                "googlesyndication.com/pagead",
                "doubleclick.net/gampad",
                "doubleclick.net/pagead",
                "/tracker.js",
                "/pixel.gif",
                "/collect?v=",
            )
    }
}
