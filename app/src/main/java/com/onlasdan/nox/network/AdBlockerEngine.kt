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
     * Accumulates parsed filter rules while a rebuild is in progress.
     */
    private class FilterRuleCollector {
        private val hosts = HashSet<String>(HOSTS_INITIAL_CAPACITY)
        private val thirdPartyHosts = HashSet<String>(THIRD_PARTY_HOSTS_INITIAL_CAPACITY)
        private val exceptions = HashSet<String>(DEFAULT_RULE_CAPACITY)
        private val substrings = ArrayList<String>(DEFAULT_RULE_CAPACITY)
        private val thirdPartySubstrings = ArrayList<String>(DEFAULT_RULE_CAPACITY)
        private val urlRegexes = ArrayList<Regex>(REGEX_INITIAL_CAPACITY)
        private val thirdPartyUrlRegexes = ArrayList<Regex>(REGEX_INITIAL_CAPACITY)
        private val redirectHosts = HashMap<String, String>(REDIRECT_RULE_CAPACITY)
        private val redirectSubstrings = ArrayList<Pair<String, String>>(REDIRECT_RULE_CAPACITY)
        private val removeParamRules = ArrayList<RemoveParamRule>(REDIRECT_RULE_CAPACITY)
        private val globalCosmetic = ArrayList<String>(REDIRECT_RULE_CAPACITY)
        private val domainCosmetic = HashMap<String, MutableList<String>>()
        private var count = 0
        private val plainDomainRegex = Regex("^[a-z0-9.-]+\\.[a-z]{2,}$")

        /** Adds the bundled hosts and URL patterns. */
        fun addBuiltin() {
            hosts.addAll(BUILTIN_AD_HOSTS)
            substrings.addAll(BUILTIN_URL_PATTERNS)
            count += BUILTIN_AD_HOSTS.size + BUILTIN_URL_PATTERNS.size
        }

        /** Compiles a filter regex, rejecting patterns that risk catastrophic backtracking. */
        fun compileSafeRegex(pattern: String): Regex? {
            if (pattern.length !in 2..MAX_PATTERN_LENGTH) {
                return null
            }
            if (hasDangerousRepetition(pattern)) {
                return null
            }
            return runCatching { Regex(pattern, RegexOption.IGNORE_CASE) }.getOrNull()
        }

        /** Returns whether a pattern contains a repetition that risks catastrophic backtracking. */
        private fun hasDangerousRepetition(pattern: String): Boolean =
            pattern.contains("+*") ||
                pattern.contains("*+") ||
                pattern.contains("++") ||
                pattern.contains("(.*)*") ||
                pattern.contains("(.+)+") ||
                pattern.contains("([^/]+)+")

        /** Ingests one filter-list line into the accumulated rules. */
        fun ingestLine(rawLine: String) {
            val line = rawLine.trim()
            if (isSkippedLine(line)) {
                return
            }
            if (ingestCosmetic(line) || ingestException(line)) {
                return
            }
            val options = splitRuleOptions(line) ?: return
            if (!ingestRuleOptions(options)) {
                ingestFallbackRule(options.rulePart, options.isThirdPartyOnly)
            }
        }

        /** Returns whether a line is a comment, a header, or blank. */
        private fun isSkippedLine(line: String): Boolean =
            line.isEmpty() ||
                line.startsWith("!") ||
                line.startsWith("[") ||
                (line.startsWith("#") && !line.startsWith("##"))

        /** Ingests the rule options of a line, returning true when the line was consumed. */
        private fun ingestRuleOptions(options: RuleOptions): Boolean =
            ingestRemoveParam(options) || ingestRegexPattern(options) || ingestDomainRule(options)

        /** Handles a cosmetic `##selector` rule, returning true when the line was consumed. */
        private fun ingestCosmetic(line: String): Boolean {
            val cosmeticIdx = line.indexOf("##")
            if (cosmeticIdx < 0 || line.contains("#@#")) {
                return false
            }
            val domainsPart = line.substring(0, cosmeticIdx).trim()
            val selector = line.substring(cosmeticIdx + 2).trim()
            val isUsableSelector = selector.isNotEmpty() && selector.length <= MAX_SELECTOR_LENGTH
            if (isUsableSelector) {
                addCosmeticSelector(domainsPart, selector)
                count++
            }
            return true
        }

        /** Adds a usable cosmetic selector globally or for its domains. */
        private fun addCosmeticSelector(domainsPart: String, selector: String) {
            if (domainsPart.isEmpty()) {
                if (globalCosmetic.size < MAX_GLOBAL_COSMETIC_RULES) {
                    globalCosmetic.add(selector)
                }
            } else {
                addDomainCosmetic(domainsPart, selector)
            }
        }

        /** Adds a cosmetic selector for its comma-separated domains. */
        private fun addDomainCosmetic(domainsPart: String, selector: String) {
            domainsPart.split(',').forEach { rawDom ->
                val domain = rawDom.trim().lowercase().removePrefix("www.")
                if (domain.isNotEmpty() && !domain.startsWith("~")) {
                    domainCosmetic.getOrPut(domain) { mutableListOf() }.add(selector)
                }
            }
        }

        /** Handles an `@@||host` exception rule, returning true when the line was consumed. */
        private fun ingestException(line: String): Boolean {
            if (!line.startsWith("@@||")) {
                return false
            }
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
            return true
        }

        /** Splits a rule line into its pattern part and `$options`, or null when the line is skipped. */
        private fun splitRuleOptions(line: String): RuleOptions? {
            val (rulePart, rawOptionsPart) = splitRuleAtOptions(line)
            val optionsPart = rawOptionsPart.lowercase()
            if (optionsPart.isEmpty()) {
                return RuleOptions(rulePart, null, null, false)
            }
            val opts = optionsPart.split(',').map { it.trim() }
            if (isSkippedOptions(opts)) {
                return null
            }
            val (redirectTarget, removeParamRaw) = extractRedirectAndRemoveParam(rawOptionsPart)
            val isThirdPartyOnly = opts.any { it == "third-party" }
            return RuleOptions(rulePart, redirectTarget, removeParamRaw, isThirdPartyOnly)
        }

        /** Splits a rule line at its `$options` marker into (pattern, raw options). */
        private fun splitRuleAtOptions(line: String): Pair<String, String> {
            val dollarIdx = line.indexOf('$')
            return if (dollarIdx >= 0) {
                line.substring(0, dollarIdx).trim() to line.substring(dollarIdx + 1)
            } else {
                line to ""
            }
        }

        /** Returns whether parsed `$options` skip a rule (non-subresource or popup-only). */
        private fun isSkippedOptions(opts: List<String>): Boolean {
            val skipsNonSubresource = opts.any { it == "elemhide" || it == "generichide" || it == "document" }
            val isPopupOnly = opts.contains("popup") && opts.size == 1
            return skipsNonSubresource || isPopupOnly
        }

        /** Extracts the `redirect` and `removeparam` targets from raw `$options`. */
        private fun extractRedirectAndRemoveParam(rawOptionsPart: String): Pair<String?, String?> {
            var redirectTarget: String? = null
            var removeParamRaw: String? = null
            rawOptionsPart.split(',').map { it.trim() }.forEach { opt ->
                val lowerOpt = opt.lowercase()
                if (lowerOpt.startsWith("redirect=")) {
                    redirectTarget = opt.substringAfter("=", "").trim()
                } else if (lowerOpt.startsWith("removeparam=")) {
                    removeParamRaw = opt.substringAfter("=", "").trim()
                }
            }
            return redirectTarget to removeParamRaw
        }

        /** Handles a `$removeparam` rule, returning true when the line was consumed. */
        private fun ingestRemoveParam(options: RuleOptions): Boolean {
            val removeParamRaw = options.removeParamRaw
            if (removeParamRaw.isNullOrEmpty() || removeParamRules.size >= MAX_REMOVE_PARAM_RULES) {
                return false
            }
            val (hostScope, subScope) = removeParamScope(options.rulePart)
            addRemoveParamRule(removeParamRaw, hostScope, subScope)
            return true
        }

        /** Computes the host and URL-substring scope of a `$removeparam` rule. */
        private fun removeParamScope(rulePart: String): Pair<String?, String?> {
            val hostScope = extractRemoveParamHostScope(rulePart)
            val needsSubScope =
                hostScope == null && rulePart != "*" && rulePart.length >= MIN_RULE_LENGTH
            val subScope =
                if (needsSubScope) {
                    rulePart
                        .replace("*", "")
                        .replace("^", "")
                        .trim()
                        .lowercase()
                        .takeIf { it.length >= MIN_RULE_LENGTH }
                } else {
                    null
                }
            return hostScope to subScope
        }

        /** Adds a `$removeparam` rule for a single parameter name or regex. */
        private fun addRemoveParamRule(
            removeParamRaw: String,
            hostScope: String?,
            subScope: String?,
        ) {
            val isRegexParam =
                removeParamRaw.startsWith("/") &&
                    removeParamRaw.endsWith("/") &&
                    removeParamRaw.length >= MIN_RULE_LENGTH
            if (isRegexParam) {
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
        }

        /** Extracts the `||host` scope of a `$removeparam` rule, or null when there is none. */
        private fun extractRemoveParamHostScope(rulePart: String): String? {
            if (!rulePart.startsWith("||")) {
                return null
            }
            return rulePart
                .removePrefix("||")
                .substringBefore("^")
                .substringBefore("/")
                .trim()
                .lowercase()
                .removePrefix("www.")
                .takeIf { it.contains('.') && !it.contains('*') }
        }

        /** Handles a `/regex/` URL pattern, returning true when the line was consumed. */
        private fun ingestRegexPattern(options: RuleOptions): Boolean {
            val rulePart = options.rulePart
            val isRegexPattern =
                rulePart.length >= MIN_PATTERN_LENGTH && rulePart.startsWith("/") && rulePart.endsWith("/")
            if (!isRegexPattern) {
                return false
            }
            val inner = rulePart.substring(1, rulePart.length - 1)
            val hasRegexMeta = inner.any { it in ".*+?[]()\\^$|{}" }
            if (!hasRegexMeta) {
                return false
            }
            val rx = compileSafeRegex(inner) ?: return true
            addUrlRegex(rx, options.isThirdPartyOnly)
            return true
        }

        /** Adds a compiled URL regex to the matching list when under the cap. */
        private fun addUrlRegex(rx: Regex, isThirdPartyOnly: Boolean) {
            if (isThirdPartyOnly && thirdPartyUrlRegexes.size < MAX_URL_REGEXES) {
                thirdPartyUrlRegexes.add(rx)
                count++
            } else if (!isThirdPartyOnly && urlRegexes.size < MAX_URL_REGEXES) {
                urlRegexes.add(rx)
                count++
            }
        }

        /** Handles an Adblock Plus `||domain` rule, returning true when the line was consumed. */
        private fun ingestDomainRule(options: RuleOptions): Boolean {
            val rulePart = options.rulePart
            if (!rulePart.startsWith("||")) {
                return false
            }
            val body = rulePart.removePrefix("||")
            val cleanHost =
                body
                    .substringBefore("^")
                    .substringBefore("/")
                    .trim()
                    .lowercase()
                    .removePrefix("www.")
            if (ingestDomainHostRule(body, cleanHost, options)) {
                return true
            }
            addDomainPattern(body, options)
            return true
        }

        /** Handles the plain-host form of a `||domain` rule; returns true when it applied. */
        private fun ingestDomainHostRule(
            body: String,
            cleanHost: String,
            options: RuleOptions,
        ): Boolean {
            if (!isPlainHostRule(body, cleanHost)) {
                return false
            }
            if (!options.redirectTarget.isNullOrEmpty()) {
                redirectHosts[cleanHost] = options.redirectTarget
            }
            addHostAndCount(cleanHost, options.isThirdPartyOnly)
            return true
        }

        /** Returns whether a `||domain` rule is a plain host rule with a simple suffix. */
        private fun isPlainHostRule(body: String, cleanHost: String): Boolean {
            val isPlainHost = cleanHost.isNotEmpty() && cleanHost.contains('.') && !cleanHost.contains('*')
            val hasSimpleSuffix = !body.contains('/') || body.endsWith("^") || body.endsWith("/")
            return isPlainHost && hasSimpleSuffix
        }

        /** Adds the URL-substring form of a `||domain` rule. */
        private fun addDomainPattern(body: String, options: RuleOptions) {
            val pattern =
                body
                    .replace("^", "")
                    .replace("*", "")
                    .trim()
                    .lowercase()
            if (pattern.length >= MIN_PATTERN_LENGTH) {
                if (!options.redirectTarget.isNullOrEmpty() && redirectSubstrings.size < MAX_REDIRECT_RULES) {
                    redirectSubstrings.add(pattern to options.redirectTarget)
                }
                addSubstringAndCount(pattern, options.isThirdPartyOnly)
            }
        }

        /** Handles a hosts-file line or a plain domain/substring rule. */
        private fun ingestFallbackRule(rulePart: String, isThirdPartyOnly: Boolean) {
            if (ingestHostsLine(rulePart)) {
                return
            }
            val clean = rulePart.trim().lowercase()
            if (clean.matches(plainDomainRegex)) {
                addHostAndCount(clean.removePrefix("www."), isThirdPartyOnly)
            } else if (clean.length >= MIN_PATTERN_LENGTH && !clean.startsWith("@@")) {
                val normalized = clean.removePrefix("*").removeSuffix("*")
                addSubstringAndCount(normalized, isThirdPartyOnly)
            }
        }

        /** Handles a hosts-file line, returning true when the line was consumed. */
        private fun ingestHostsLine(rulePart: String): Boolean {
            val isHostsLine = rulePart.startsWith("0.0.0.0 ") || rulePart.startsWith("127.0.0.1 ")
            if (!isHostsLine) {
                return false
            }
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
            return true
        }

        /** Adds a host to the matching set and counts it. */
        private fun addHostAndCount(host: String, isThirdPartyOnly: Boolean) {
            if (isThirdPartyOnly) {
                thirdPartyHosts.add(host)
            } else {
                hosts.add(host)
            }
            count++
        }

        /** Adds a URL substring when under the cap and counts it. */
        private fun addSubstringAndCount(pattern: String, isThirdPartyOnly: Boolean) {
            if (isThirdPartyOnly && thirdPartySubstrings.size < MAX_SUBSTRING_RULES) {
                thirdPartySubstrings.add(pattern)
                count++
            } else if (!isThirdPartyOnly && substrings.size < MAX_SUBSTRING_RULES) {
                substrings.add(pattern)
                count++
            }
        }

        /** Ingests caller-provided cosmetic selectors grouped by domain. */
        fun ingestCustomCosmetic(customCosmeticByDomain: Map<String, List<String>>) {
            customCosmeticByDomain.forEach { (dom, selectors) ->
                val key = dom.lowercase().removePrefix("www.")
                val list = domainCosmetic.getOrPut(key) { mutableListOf() }
                addCosmeticSelectors(list, selectors)
            }
        }

        /** Adds blank-filtered, deduplicated cosmetic selectors to [list]. */
        private fun addCosmeticSelectors(list: MutableList<String>, selectors: List<String>) {
            selectors.forEach { sel ->
                if (sel.isNotBlank() && sel !in list) {
                    list.add(sel)
                    count++
                }
            }
        }

        /** Builds the immutable snapshot from the accumulated rules. */
        fun buildRules(): ParsedFilterRules =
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

        /** The pattern part of a rule line together with its parsed `$options`. */
        private data class RuleOptions(
            val rulePart: String,
            val redirectTarget: String?,
            val removeParamRaw: String?,
            val isThirdPartyOnly: Boolean,
        )
    }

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
        val collector = FilterRuleCollector()
        if (includeBuiltin) {
            collector.addBuiltin()
        }
        customFilters.forEach(collector::ingestLine)
        subscriptionRulesTexts.forEach { text ->
            text.lineSequence().take(MAX_FILTER_LINES).forEach(collector::ingestLine)
        }
        collector.ingestCustomCosmetic(customCosmeticByDomain)
        snapshot = collector.buildRules()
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
        val current = snapshot
        val host = uri.host?.lowercase()?.removePrefix("www.") ?: return false
        val cleanPageDomain = pageDomain.lowercase().removePrefix("www.")
        val rawUrl = uri.toString()
        val cacheKey = "$rulesGeneration|$cleanPageDomain|$rawUrl"
        return if (isBlockingInactive(active, isMainFrame, current)) {
            false
        } else {
            decideBlockedUri(
                RuleMatchInput(host, rawUrl.lowercase(), cleanPageDomain, current),
                cacheKey,
            )
        }
    }

    /** Returns whether blocking is inactive for a request. */
    private fun isBlockingInactive(
        active: Boolean,
        isMainFrame: Boolean,
        current: ParsedFilterRules,
    ): Boolean = !active || isMainFrame || current.totalRuleCount == 0

    /** Returns the cached or freshly evaluated blocking decision for a URI. */
    private fun decideBlockedUri(input: RuleMatchInput, cacheKey: String): Boolean {
        val cached = synchronized(cacheLock) { decisionCache[cacheKey] }
        return cached ?: evaluateRuleMatch(input).also { blocked ->
            synchronized(cacheLock) {
                decisionCache[cacheKey] = blocked
            }
        }
    }

    /** The inputs needed to evaluate one URL against the parsed filter rules. */
    private data class RuleMatchInput(
        val host: String,
        val lowerUrl: String,
        val cleanPageDomain: String,
        val rules: ParsedFilterRules,
    )

    /** Returns whether any of the URL substrings occurs in the lower-cased URL. */
    private fun matchesAnySubstring(lowerUrl: String, patterns: List<String>): Boolean =
        patterns.any { pattern -> pattern.isNotEmpty() && lowerUrl.contains(pattern) }

    /** Returns whether any of the URL regexes matches the lower-cased URL. */
    private fun matchesAnyRegex(lowerUrl: String, regexes: List<Regex>): Boolean =
        regexes.any { rx -> rx.containsMatchIn(lowerUrl) }

    private fun evaluateRuleMatch(input: RuleMatchInput): Boolean {
        val rules = input.rules
        return when {
            matchesHostSet(input.host, rules.exceptionHosts) -> false
            matchesHostSet(input.host, rules.blockedHosts) -> true
            matchesAnySubstring(input.lowerUrl, rules.urlSubstrings) -> true
            matchesAnyRegex(input.lowerUrl, rules.urlRegexes) -> true
            matchesThirdPartyRules(input) -> true
            else -> false
        }
    }

    /** Returns whether any third-party-only rule matches this request. */
    private fun matchesThirdPartyRules(input: RuleMatchInput): Boolean {
        val isThirdParty = input.cleanPageDomain.isNotEmpty() && !isSameSite(input.host, input.cleanPageDomain)
        if (!isThirdParty) {
            return false
        }
        val rules = input.rules
        return matchesHostSet(input.host, rules.thirdPartyBlockedHosts) ||
            matchesAnySubstring(input.lowerUrl, rules.thirdPartyUrlSubstrings) ||
            matchesAnyRegex(input.lowerUrl, rules.thirdPartyUrlRegexes)
    }

    /**
     * Returns the resolve redirect target.
     * @param uri the uri.
     * @param siteOverrideBlocking the site override blocking.
     * @return the redirect target, or null if not found.
     */
    public fun resolveRedirectTarget(uri: Uri, siteOverrideBlocking: Boolean? = null): String? {
        val active = siteOverrideBlocking ?: masterEnabled
        val current = snapshot
        val host = uri.host?.lowercase()?.removePrefix("www.") ?: return null
        val isExempt = matchesHostSet(host, current.exceptionHosts)
        val lowerUrl = uri.toString().lowercase()
        return if (!active || isExempt) {
            null
        } else {
            findRedirectForHost(host, current.redirectHosts)
                ?: current.redirectSubstrings
                    .firstOrNull { (pattern, _) ->
                        lowerUrl.contains(pattern)
                    }?.second
        }
    }

    /** Returns the redirect target for a host or one of its parent domains, or null. */
    private fun findRedirectForHost(host: String, redirectHosts: Map<String, String>): String? {
        var current = host
        while (true) {
            redirectHosts[current]?.let { return it }
            val dotIdx = current.indexOf('.')
            if (dotIdx < 0 || dotIdx >= current.length - 1) {
                return null
            }
            current = current.substring(dotIdx + 1)
        }
    }

    /**
     * Returns the strip tracking params.
     * @param uri the uri.
     * @param siteOverrideBlocking the site override blocking.
     * @return the tracking params, or null if not found.
     */
    public fun stripTrackingParams(uri: Uri, siteOverrideBlocking: Boolean? = null): Uri? {
        val current = snapshot
        val matchingRules = matchingRulesForStrip(uri, siteOverrideBlocking, current)
        return if (matchingRules.isEmpty()) {
            null
        } else {
            rebuildUriWithoutTrackedParams(uri, matchingRules)
        }
    }

    /** Returns the remove-param rules that apply to this URI. */
    private fun matchingRulesForStrip(
        uri: Uri,
        siteOverrideBlocking: Boolean?,
        current: ParsedFilterRules,
    ): List<RemoveParamRule> {
        val active = siteOverrideBlocking ?: masterEnabled
        val host = uri.host?.lowercase()?.removePrefix("www.") ?: return emptyList()
        val skipStrip = !active || !hasRemoveParamWork(uri, current) || isExemptHost(host, current)
        if (skipStrip) {
            return emptyList()
        }
        return matchingRemoveParamRules(host, uri.toString().lowercase(), current.removeParamRules)
    }

    /** Returns whether a URI has remove-param rules and a query to strip. */
    private fun hasRemoveParamWork(uri: Uri, current: ParsedFilterRules): Boolean =
        current.removeParamRules.isNotEmpty() && !uri.query.isNullOrEmpty()

    /** Returns whether a host is exempt from remove-param rules. */
    private fun isExemptHost(host: String?, current: ParsedFilterRules): Boolean =
        host != null && matchesHostSet(host, current.exceptionHosts)

    /** Returns the remove-param rules that apply to this host and URL. */
    private fun matchingRemoveParamRules(
        host: String,
        lowerUrl: String,
        rules: List<RemoveParamRule>,
    ): List<RemoveParamRule> =
        rules.filter { rule ->
            val hostOk = rule.host == null || host == rule.host || host.endsWith("." + rule.host)
            val subOk = rule.urlSubstring == null || lowerUrl.contains(rule.urlSubstring)
            hostOk && subOk
        }

    /** Returns whether a query parameter name is stripped by any matching rule. */
    private fun shouldStripParam(name: String, matchingRules: List<RemoveParamRule>): Boolean =
        matchingRules.any { rule ->
            (rule.paramName != null && rule.paramName.equals(name, ignoreCase = true)) ||
                (rule.paramRegex != null && rule.paramRegex.containsMatchIn(name))
        }

    /** Rebuilds the URI without tracked parameters, or null when nothing was removed. */
    private fun rebuildUriWithoutTrackedParams(uri: Uri, matchingRules: List<RemoveParamRule>): Uri? {
        val paramNames = runCatching { uri.queryParameterNames }.getOrNull().orEmpty()
        var removedAny = false
        val builder = uri.buildUpon().clearQuery()
        for (name in paramNames) {
            if (shouldStripParam(name, matchingRules)) {
                removedAny = true
            } else {
                appendKeptParam(builder, uri, name)
            }
        }
        return if (removedAny) {
            builder.build()
        } else {
            null
        }
    }

    /** Appends one kept query parameter and its values to a URI builder. */
    private fun appendKeptParam(
        builder: Uri.Builder,
        uri: Uri,
        name: String,
    ) {
        val values = uri.getQueryParameters(name)
        if (values.isEmpty()) {
            builder.appendQueryParameter(name, null)
        } else {
            values.forEach { value -> builder.appendQueryParameter(name, value) }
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
                    error("HTTP $code saat mengunduh filter.")
                }
                val text =
                    conn.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                        readFilterLines(reader)
                    }
                val count = text.lineSequence().count { it.isNotBlank() }
                return text to count
            } finally {
                conn.disconnect()
            }
        }

        /** Reads at most [MAX_FILTER_LINES] rule lines from a filter-list response. */
        private fun readFilterLines(reader: java.io.BufferedReader): String {
            val sb = StringBuilder()
            var lines = 0
            while (lines < MAX_FILTER_LINES) {
                val line = reader.readLine() ?: break
                val trimmed = line.trim()
                val isRuleLine = trimmed.isNotEmpty() && !trimmed.startsWith("!") && !trimmed.startsWith("[")
                if (isRuleLine) {
                    sb.appendLine(trimmed)
                    lines++
                }
            }
            return sb.toString()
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
