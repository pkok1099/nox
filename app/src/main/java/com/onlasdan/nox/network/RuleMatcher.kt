package com.onlasdan.nox.network

/** The inputs needed to evaluate one URL against the parsed filter rules. */
internal data class RuleMatchInput(
    val host: String,
    val lowerUrl: String,
    val cleanPageDomain: String,
    val rules: ParsedFilterRules,
)

/** Matches request URLs against parsed filter rules and resolves redirects. */
internal object RuleMatcher {
    /** Returns whether any of the URL substrings occurs in the lower-cased URL. */
    fun matchesAnySubstring(lowerUrl: String, patterns: List<String>): Boolean =
        patterns.any { pattern -> pattern.isNotEmpty() && lowerUrl.contains(pattern) }

    /** Returns whether any of the URL regexes matches the lower-cased URL. */
    fun matchesAnyRegex(lowerUrl: String, regexes: List<Regex>): Boolean =
        regexes.any { rx -> rx.containsMatchIn(lowerUrl) }

    /** Returns whether the request URL matches any blocking rule. */
    fun evaluateRuleMatch(input: RuleMatchInput): Boolean {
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
    fun matchesThirdPartyRules(input: RuleMatchInput): Boolean {
        val isThirdParty = input.cleanPageDomain.isNotEmpty() && !isSameSite(input.host, input.cleanPageDomain)
        if (!isThirdParty) {
            return false
        }
        val rules = input.rules
        return matchesHostSet(input.host, rules.thirdPartyBlockedHosts) ||
            matchesAnySubstring(input.lowerUrl, rules.thirdPartyUrlSubstrings) ||
            matchesAnyRegex(input.lowerUrl, rules.thirdPartyUrlRegexes)
    }

    /** Returns whether a host or one of its parent domains is in [set]. */
    fun matchesHostSet(host: String, set: Set<String>): Boolean {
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

    /** Returns the redirect target for a host or one of its parent domains, or null. */
    fun findRedirectForHost(host: String, redirectHosts: Map<String, String>): String? {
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
}
