package com.onlasdan.nox.network

import android.net.Uri

/** Strips tracking query parameters from URIs using parsed remove-param rules. */
internal object RemoveParamStripper {
    /** Returns the remove-param rules that apply to this URI. */
    fun matchingRulesForStrip(
        uri: Uri,
        active: Boolean,
        current: ParsedFilterRules,
    ): List<RemoveParamRule> {
        val host = uri.host?.lowercase()?.removePrefix("www.")
        val rules =
            if (host == null || !active) {
                emptyList()
            } else if (!hasRemoveParamWork(uri, current) || isExemptHost(host, current)) {
                emptyList()
            } else {
                matchingRemoveParamRules(host, uri.toString().lowercase(), current.removeParamRules)
            }
        return rules
    }

    /** Returns whether a URI has remove-param rules and a query to strip. */
    private fun hasRemoveParamWork(uri: Uri, current: ParsedFilterRules): Boolean =
        current.removeParamRules.isNotEmpty() && !uri.query.isNullOrEmpty()

    /** Returns whether a host is exempt from remove-param rules. */
    private fun isExemptHost(host: String?, current: ParsedFilterRules): Boolean =
        host != null && RuleMatcher.matchesHostSet(host, current.exceptionHosts)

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
    fun rebuildUriWithoutTrackedParams(uri: Uri, matchingRules: List<RemoveParamRule>): Uri? {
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
}
