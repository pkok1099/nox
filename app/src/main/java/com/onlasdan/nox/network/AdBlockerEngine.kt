package com.onlasdan.nox.network

import android.net.Uri
import androidx.core.net.toUri
import com.onlasdan.nox.data.repository.isHttpsUrlWithHost
import com.onlasdan.nox.data.repository.readTextLimited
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

    /** The pattern part of a rule line together with its parsed `$options`. */
    private data class RuleOptions(
        val rulePart: String,
        val redirectTarget: String?,
        val removeParamRaw: String?,
        val isThirdPartyOnly: Boolean,
    )

    /** The mutable rule sets accumulated while a rebuild is in progress. */
    private class FilterRuleState {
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
        val plainDomainRegex = Regex("^[a-z0-9.-]+\\.[a-z]{2,}$")

        /** Adds a host to the matching set and counts it. */
        fun addHostAndCount(host: String, isThirdPartyOnly: Boolean) {
            if (isThirdPartyOnly) {
                thirdPartyHosts.add(host)
            } else {
                hosts.add(host)
            }
            count++
        }

        /** Adds a URL substring when under the cap and counts it. */
        fun addSubstringAndCount(pattern: String, isThirdPartyOnly: Boolean) {
            if (isThirdPartyOnly && thirdPartySubstrings.size < MAX_SUBSTRING_RULES) {
                thirdPartySubstrings.add(pattern)
                count++
            } else if (!isThirdPartyOnly && substrings.size < MAX_SUBSTRING_RULES) {
                substrings.add(pattern)
                count++
            }
        }

        /** Adds a compiled URL regex to the matching list when under the cap. */
        fun addUrlRegex(rx: Regex, isThirdPartyOnly: Boolean) {
            if (isThirdPartyOnly && thirdPartyUrlRegexes.size < MAX_URL_REGEXES) {
                thirdPartyUrlRegexes.add(rx)
                count++
            } else if (!isThirdPartyOnly && urlRegexes.size < MAX_URL_REGEXES) {
                urlRegexes.add(rx)
                count++
            }
        }
    }

    /** Compiles filter regexes, rejecting patterns that risk catastrophic backtracking. */
    private object RuleRegexCompiler {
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
            NESTED_QUANTIFIER.containsMatchIn(pattern) ||
                pattern.contains("+*") ||
                pattern.contains("*+") ||
                pattern.contains("++") ||
                pattern.contains("(.*)*") ||
                pattern.contains("(.+)+") ||
                pattern.contains("([^/]+)+")
    }

    /** Splits rule lines into their pattern part and parsed `$options`. */
    private object RuleOptionsParser {
        /** Splits a rule line into its pattern part and `$options`, or null when the line is skipped. */
        fun splitRuleOptions(line: String): RuleOptions? {
            val (rulePart, rawOptionsPart) = splitRuleAtOptions(line)
            val optionsPart = rawOptionsPart.lowercase()
            val opts = optionsPart.split(',').map { it.trim() }
            val result =
                if (optionsPart.isEmpty()) {
                    RuleOptions(rulePart, null, null, false)
                } else if (isSkippedOptions(opts)) {
                    null
                } else {
                    val (redirectTarget, removeParamRaw) = extractRedirectAndRemoveParam(rawOptionsPart)
                    val isThirdPartyOnly = opts.any { it == "third-party" }
                    RuleOptions(rulePart, redirectTarget, removeParamRaw, isThirdPartyOnly)
                }
            return result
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
    }

    /** Ingests cosmetic `##selector` rules into the accumulated rules. */
    private class CosmeticRuleCollector(private val state: FilterRuleState) {
        /** Handles a cosmetic `##selector` rule, returning true when the line was consumed. */
        fun ingestCosmetic(line: String): Boolean {
            val cosmeticIdx = line.indexOf("##")
            if (cosmeticIdx < 0 || line.contains("#@#")) {
                return false
            }
            val domainsPart = line.substring(0, cosmeticIdx).trim()
            val selector = line.substring(cosmeticIdx + 2).trim()
            val isUsableSelector = selector.isNotEmpty() && selector.length <= MAX_SELECTOR_LENGTH
            if (isUsableSelector) {
                addCosmeticSelector(domainsPart, selector)
                state.count++
            }
            return true
        }

        /** Adds a usable cosmetic selector globally or for its domains. */
        private fun addCosmeticSelector(domainsPart: String, selector: String) {
            if (domainsPart.isEmpty()) {
                if (state.globalCosmetic.size < MAX_GLOBAL_COSMETIC_RULES) {
                    state.globalCosmetic.add(selector)
                }
            } else {
                addDomainCosmetic(domainsPart, selector)
            }
        }

        /** Adds a cosmetic selector for its comma-separated domains. */
        private fun addDomainCosmetic(domainsPart: String, selector: String) {
            domainsPart.split(',').forEach { rawDom ->
                val domain = rawDom.trim().lowercase().removePrefix("www.")
                if (domain.isEmpty() || domain.startsWith("~")) {
                    return@forEach
                }
                val list = state.domainCosmetic.getOrPut(domain) { mutableListOf() }
                // SECURITY: a subscription could otherwise pin an unbounded selector list on one
                // domain, which is replayed for every page of that domain.
                if (list.size < MAX_COSMETIC_SELECTORS_PER_DOMAIN && selector !in list) {
                    list.add(selector)
                }
            }
        }

        /** Ingests caller-provided cosmetic selectors grouped by domain. */
        fun ingestCustomCosmetic(customCosmeticByDomain: Map<String, List<String>>) {
            customCosmeticByDomain.forEach { (dom, selectors) ->
                val key = dom.lowercase().removePrefix("www.")
                val list = state.domainCosmetic.getOrPut(key) { mutableListOf() }
                addCosmeticSelectors(list, selectors.take(MAX_COSMETIC_SELECTORS_PER_DOMAIN))
            }
        }

        /** Adds blank-filtered, deduplicated cosmetic selectors to [list]. */
        private fun addCosmeticSelectors(list: MutableList<String>, selectors: List<String>) {
            selectors.forEach { sel ->
                if (sel.isNotBlank() && sel !in list) {
                    list.add(sel)
                    state.count++
                }
            }
        }
    }

    /** Ingests `$removeparam` rules into the accumulated rules. */
    private class RemoveParamRuleCollector(private val state: FilterRuleState) {
        /** Handles a `$removeparam` rule, returning true when the line was consumed. */
        fun ingestRemoveParam(options: RuleOptions): Boolean {
            val removeParamRaw = options.removeParamRaw
            if (removeParamRaw.isNullOrEmpty() || state.removeParamRules.size >= MAX_REMOVE_PARAM_RULES) {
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
                val rx = RuleRegexCompiler.compileSafeRegex(removeParamRaw.substring(1, removeParamRaw.length - 1))
                if (rx != null) {
                    state.removeParamRules.add(
                        RemoveParamRule(host = hostScope, urlSubstring = subScope, paramRegex = rx),
                    )
                    state.count++
                }
            } else {
                removeParamRaw.split('|').map { it.trim() }.filter { it.isNotEmpty() }.forEach { param ->
                    state.removeParamRules.add(
                        RemoveParamRule(host = hostScope, urlSubstring = subScope, paramName = param),
                    )
                    state.count++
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
    }

    /** Ingests URL pattern rules (`/regex/`, `||domain`, hosts lines) into the accumulated rules. */
    private class PatternRuleCollector(private val state: FilterRuleState) {
        /** Handles a `/regex/` URL pattern, returning true when the line was consumed. */
        fun ingestRegexPattern(options: RuleOptions): Boolean {
            val (consumed, compiled) = compileRegexPattern(options.rulePart)
            if (compiled != null) {
                state.addUrlRegex(compiled, options.isThirdPartyOnly)
            }
            return consumed
        }

        /** Compiles a `/regex/` rule part into (consumed, compiled regex). */
        private fun compileRegexPattern(rulePart: String): Pair<Boolean, Regex?> {
            val isPattern =
                rulePart.length >= MIN_PATTERN_LENGTH && rulePart.startsWith("/") && rulePart.endsWith("/")
            val inner =
                if (isPattern) {
                    rulePart.substring(1, rulePart.length - 1)
                } else {
                    ""
                }
            val hasMeta = inner.any { it in ".*+?[]()\\^$|{}" }
            val compiled =
                if (hasMeta) {
                    RuleRegexCompiler.compileSafeRegex(inner)
                } else {
                    null
                }
            return (isPattern && hasMeta) to compiled
        }

        /** Handles an Adblock Plus `||domain` rule, returning true when the line was consumed. */
        fun ingestDomainRule(options: RuleOptions): Boolean {
            val rulePart = options.rulePart
            return if (!rulePart.startsWith("||")) {
                false
            } else {
                val body = rulePart.removePrefix("||")
                val cleanHost =
                    body
                        .substringBefore("^")
                        .substringBefore("/")
                        .trim()
                        .lowercase()
                        .removePrefix("www.")
                if (!ingestDomainHostRule(body, cleanHost, options)) {
                    addDomainPattern(body, options)
                }
                true
            }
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
                state.redirectHosts[cleanHost] = options.redirectTarget
            }
            state.addHostAndCount(cleanHost, options.isThirdPartyOnly)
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
                if (!options.redirectTarget.isNullOrEmpty() && state.redirectSubstrings.size < MAX_REDIRECT_RULES) {
                    state.redirectSubstrings.add(pattern to options.redirectTarget)
                }
                state.addSubstringAndCount(pattern, options.isThirdPartyOnly)
            }
        }

        /** Handles a hosts-file line or a plain domain/substring rule. */
        fun ingestFallbackRule(rulePart: String, isThirdPartyOnly: Boolean) {
            if (ingestHostsLine(rulePart)) {
                return
            }
            val clean = rulePart.trim().lowercase()
            if (clean.matches(state.plainDomainRegex)) {
                state.addHostAndCount(clean.removePrefix("www."), isThirdPartyOnly)
            } else if (clean.length >= MIN_PATTERN_LENGTH && !clean.startsWith("@@")) {
                val normalized = clean.removePrefix("*").removeSuffix("*")
                state.addSubstringAndCount(normalized, isThirdPartyOnly)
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
                state.hosts.add(host)
                state.count++
            }
            return true
        }
    }

    /**
     * Accumulates parsed filter rules while a rebuild is in progress.
     */
    private class FilterRuleCollector {
        private val state = FilterRuleState()
        private val cosmetic = CosmeticRuleCollector(state)
        private val removeParam = RemoveParamRuleCollector(state)
        private val pattern = PatternRuleCollector(state)

        /** Adds the bundled hosts and URL patterns. */
        fun addBuiltin() {
            state.hosts.addAll(BUILTIN_AD_HOSTS)
            state.substrings.addAll(BUILTIN_URL_PATTERNS)
            state.count += BUILTIN_AD_HOSTS.size + BUILTIN_URL_PATTERNS.size
        }

        /** Ingests one filter-list line into the accumulated rules. */
        fun ingestLine(rawLine: String) {
            val line = rawLine.trim()
            val isRuleLine = !isSkippedLine(line) && !cosmetic.ingestCosmetic(line)
            if (isRuleLine && !ingestException(line)) {
                val options = RuleOptionsParser.splitRuleOptions(line)
                if (options != null && !ingestRuleOptions(options)) {
                    pattern.ingestFallbackRule(options.rulePart, options.isThirdPartyOnly)
                }
            }
        }

        /** Ingests the rule options of a line, returning true when the line was consumed. */
        private fun ingestRuleOptions(options: RuleOptions): Boolean =
            removeParam.ingestRemoveParam(options) ||
                pattern.ingestRegexPattern(options) ||
                pattern.ingestDomainRule(options)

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
                state.exceptions.add(host)
                state.count++
            }
            return true
        }

        /** Ingests caller-provided cosmetic selectors grouped by domain. */
        fun ingestCustomCosmetic(customCosmeticByDomain: Map<String, List<String>>) {
            cosmetic.ingestCustomCosmetic(customCosmeticByDomain)
        }

        /** Builds the immutable snapshot from the accumulated rules. */
        fun buildRules(): ParsedFilterRules =
            ParsedFilterRules(
                blockedHosts = state.hosts,
                thirdPartyBlockedHosts = state.thirdPartyHosts,
                urlSubstrings = state.substrings.distinct(),
                thirdPartyUrlSubstrings = state.thirdPartySubstrings.distinct(),
                urlRegexes = state.urlRegexes,
                thirdPartyUrlRegexes = state.thirdPartyUrlRegexes,
                redirectHosts = state.redirectHosts,
                redirectSubstrings = state.redirectSubstrings,
                removeParamRules = state.removeParamRules,
                exceptionHosts = state.exceptions,
                globalCosmeticSelectors = state.globalCosmetic,
                domainCosmeticSelectors = state.domainCosmetic,
                totalRuleCount = state.count,
            )
    }

    /**
     * Performs the rebuild operation.
     */
    public fun rebuild(
        enabled: Boolean,
        includeBuiltin: Boolean,
        customFilters: List<String> = emptyList(),
        customCosmeticByDomain: Map<String, List<String>> = emptyMap(),
        subscriptionRulesTexts: List<String> = emptyList(),
    ) {
        masterEnabled = enabled
        val collector = FilterRuleCollector()
        if (includeBuiltin) {
            collector.addBuiltin()
        }
        customFilters.forEach(collector::ingestLine)
        subscriptionRulesTexts.forEach { text ->
            ruleLines(text).forEach(collector::ingestLine)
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
        val uri = runCatching { requestUrl.toUri() }.getOrNull() ?: return false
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
        val isInactive = !active || isMainFrame
        val hasNoRules = current.totalRuleCount == 0
        return if (isInactive || hasNoRules) {
            false
        } else {
            decideBlockedUri(
                RuleMatchInput(host, rawUrl.lowercase(), cleanPageDomain, current),
                cacheKey,
            )
        }
    }

    /** Returns the cached or freshly evaluated blocking decision for a URI. */
    private fun decideBlockedUri(input: RuleMatchInput, cacheKey: String): Boolean {
        val cached = synchronized(cacheLock) { decisionCache[cacheKey] }
        return cached ?: RuleMatcher.evaluateRuleMatch(input).also { blocked ->
            synchronized(cacheLock) {
                decisionCache[cacheKey] = blocked
            }
        }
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
        val isExempt = RuleMatcher.matchesHostSet(host, current.exceptionHosts)
        val lowerUrl = uri.toString().lowercase()
        return if (!active || isExempt) {
            null
        } else {
            RuleMatcher.findRedirectForHost(host, current.redirectHosts)
                ?: current.redirectSubstrings
                    .firstOrNull { (pattern, _) ->
                        lowerUrl.contains(pattern)
                    }?.second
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
        val active = siteOverrideBlocking ?: masterEnabled
        val matchingRules = RemoveParamStripper.matchingRulesForStrip(uri, active, current)
        return if (matchingRules.isEmpty()) {
            null
        } else {
            RemoveParamStripper.rebuildUriWithoutTrackedParams(uri, matchingRules)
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

        /** A quantified group that itself ends in a quantifier, e.g. `(a+)+` or `(a|a)*`. */
        private val NESTED_QUANTIFIER = Regex("\\([^()]*[*+][^()]*\\)\\s*[*+{]")

        /** Upper bound of cosmetic selectors kept for one domain. */
        private const val MAX_COSMETIC_SELECTORS_PER_DOMAIN = 500
        private const val MAX_GLOBAL_COSMETIC_RULES = 1000
        private const val MAX_REMOVE_PARAM_RULES = 300
        private const val MAX_REDIRECT_RULES = 300
        private const val MIN_RULE_LENGTH = 3
        private const val MIN_PATTERN_LENGTH = 4
        private const val MAX_PATTERN_LENGTH = 160
        private const val MAX_URL_REGEXES = 250
        private const val MAX_SUBSTRING_RULES = 2000
        private const val MAX_FILTER_LINES = 50_000

        /** Largest filter-list body accepted, in characters. */
        private const val MAX_FILTER_CHARS = 8 * 1024 * 1024

        /** Returns whether a trimmed filter-list line is a comment, a header, or blank. */
        internal fun isSkippedLine(line: String): Boolean =
            line.isEmpty() ||
                line.startsWith("!") ||
                line.startsWith("[") ||
                (line.startsWith("#") && !line.startsWith("##"))

        /**
         * Returns the trimmed rule lines of a filter-list body, excluding comments, headers and
         * blank lines, capped at [MAX_FILTER_LINES].
         */
        internal fun ruleLines(text: String): Sequence<String> =
            text
                .lineSequence()
                .map { it.trim() }
                .filterNot(::isSkippedLine)
                .take(MAX_FILTER_LINES)

        /**
         * Counts the rule lines of a filter-list body with the same predicate and cap as
         * [ruleLines].
         */
        internal fun countFilterRules(text: String): Int = ruleLines(text).count()

        private const val DOWNLOAD_CONNECT_TIMEOUT_MS = 10_000
        private const val DOWNLOAD_READ_TIMEOUT_MS = 15_000
        private const val HTTP_SUCCESS_MIN = 200
        private const val HTTP_SUCCESS_MAX = 299

        /** Rejects a subscription source that is not an absolute https URL. */
        private fun requireHttpsFilterUrl(url: String) {
            if (!isHttpsUrlWithHost(url)) {
                throw FilterDownloadException(
                    reason = FilterDownloadReason.INSECURE_URL,
                    message = "Langganan filter harus berupa URL https://",
                )
            }
        }

        /**
         * Returns the download filter list.
         * @param url the url.
         * @return the filter list.
         */
        public fun downloadFilterList(url: String): Pair<String, Int> {
            // SECURITY: the fetched text becomes the rule set applied to every page, so only an
            // absolute https URL is accepted. A plain http:// subscription let an on-path
            // attacker (or an imported backup that supplies the URL) choose the rules.
            requireHttpsFilterUrl(url)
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
                    throw FilterDownloadException(
                        reason = FilterDownloadReason.HTTP_ERROR,
                        httpCode = code,
                        message = "HTTP $code saat mengunduh filter.",
                    )
                }
                // SECURITY: bounded read (bytes and lines). A hostile list could otherwise push
                // an arbitrarily large body into the rule set and the database.
                val text =
                    conn.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                        readTextLimited(reader, MAX_FILTER_CHARS, "Daftar filter")
                    }
                // Count rules with the same trimmed, comment-skipping predicate and cap used by
                // rebuild(), so the displayed count matches the lines actually applied.
                val count = countFilterRules(text)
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
