package com.onlasdan.nox.ui.screens

import com.onlasdan.nox.data.local.AdFilterSubscriptionEntity
import com.onlasdan.nox.ui.state.NetworkLogEntry

/** One diagnostic rule source shown on the ad blocking screen. */
internal data class AdBlockRuleSource(
    val id: String,
    val name: String,
    val ruleCount: Int,
    val enabled: Boolean,
)

/** The last blocked request of the current session, safe for display. */
public data class AdBlockLastHit(
    /** Safe display target: the domain, or the URL without credentials, query or fragment. */
    public val target: String,
    /** When the block happened, in epoch milliseconds. */
    public val timestamp: Long,
)

/** Builds the diagnostic source list: built-in first, then subscriptions in stored order. */
internal fun buildAdBlockRuleSources(
    builtin: AdBlockRuleSource,
    subscriptions: List<AdFilterSubscriptionEntity>,
): List<AdBlockRuleSource> =
    buildList {
        add(builtin)
        subscriptions.forEach { sub ->
            add(
                AdBlockRuleSource(
                    id = "subscription_${sub.id}",
                    name = sub.name,
                    ruleCount = sub.ruleCount,
                    enabled = sub.enabled,
                ),
            )
        }
    }

/** Returns the last blocked log entry, starting from the end of [logs]. */
internal fun lastBlockedAd(logs: List<NetworkLogEntry>): AdBlockLastHit? =
    logs.lastOrNull { it.blocked }?.let { entry ->
        AdBlockLastHit(
            target = safeAdBlockTarget(domain = entry.domain, url = entry.url),
            timestamp = entry.timestamp,
        )
    }

/** Returns a safe display target for a blocked request; credentials and query strings are dropped. */
internal fun safeAdBlockTarget(domain: String, url: String): String {
    val safeDomain =
        domain
            .trim()
            .substringAfterLast('@')
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
    return safeDomain.ifEmpty { safeUrlTarget(url = url.trim()) }
}

/** Returns a URL without credentials, query string or fragment. */
private fun safeUrlTarget(url: String): String {
    val withoutSensitive = url.substringBefore('#').substringBefore('?')
    val marker = "://"
    val schemeIndex = withoutSensitive.indexOf(marker)
    return if (schemeIndex >= 0) {
        withoutSensitive.substring(0, schemeIndex + marker.length) +
            withoutSensitive.substring(schemeIndex + marker.length).substringAfter('@')
    } else {
        withoutSensitive.substringAfterLast('@')
    }
}
