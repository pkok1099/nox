package com.onlasdan.nox.ui.screens

import com.onlasdan.nox.data.local.AdFilterSubscriptionEntity
import com.onlasdan.nox.ui.state.NetworkLogEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

private const val BUILTIN_ID = "builtin"
private const val BUILTIN_NAME = "Built-in"
private const val BUILTIN_RULE_COUNT = 4
private const val FIRST_RULE_COUNT = 12
private const val SECOND_RULE_COUNT = 7
private const val FIRST_ID = 1L
private const val SECOND_ID = 2L
private const val FIRST_TIMESTAMP = 1_000L
private const val SECOND_TIMESTAMP = 2_000L
private const val THIRD_TIMESTAMP = 3_000L
private const val SAFE_DOMAIN = "ads.example.com"
private const val SAFE_URL = "https://ads.example.com/ad.js"
private const val CREDENTIALED_URL = "https://user:pass@ads.example.com/ad.js?token=secret#frag"

/** Verifies the pure ad block diagnostics summary and its safe display formatting. */
public class AdBlockDiagnosticsTest {
    /** Returns the built-in diagnostic source fixture. */
    private fun builtinSource(enabled: Boolean): AdBlockRuleSource =
        AdBlockRuleSource(
            id = BUILTIN_ID,
            name = BUILTIN_NAME,
            ruleCount = BUILTIN_RULE_COUNT,
            enabled = enabled,
        )

    /** Returns one fitted network log entry with the given blocked flag. */
    private fun logEntry(
        blocked: Boolean,
        timestamp: Long,
        url: String = SAFE_URL,
        domain: String = SAFE_DOMAIN,
    ): NetworkLogEntry =
        NetworkLogEntry(
            id = timestamp,
            tabId = FIRST_ID,
            method = "GET",
            url = url,
            domain = domain,
            resourceType = "script",
            blocked = blocked,
            timestamp = timestamp,
        )

    /** Verifies sources keep built-in first, subscription order and disabled status. */
    @Test
    public fun `rule sources keep builtin first and subscription state`() {
        val builtin = builtinSource(enabled = true)
        val enabledSub =
            AdFilterSubscriptionEntity(
                id = FIRST_ID,
                name = "Enabled list",
                url = "https://lists.example/a.txt",
                enabled = true,
                ruleCount = FIRST_RULE_COUNT,
            )
        val disabledSub =
            AdFilterSubscriptionEntity(
                id = SECOND_ID,
                name = "Disabled list",
                url = "https://lists.example/b.txt",
                enabled = false,
                ruleCount = SECOND_RULE_COUNT,
            )

        val sources = buildAdBlockRuleSources(builtin = builtin, subscriptions = listOf(enabledSub, disabledSub))

        assertEquals(listOf(BUILTIN_ID, "subscription_1", "subscription_2"), sources.map { it.id })
        assertEquals(listOf(BUILTIN_NAME, "Enabled list", "Disabled list"), sources.map { it.name })
        assertEquals(listOf(BUILTIN_RULE_COUNT, FIRST_RULE_COUNT, SECOND_RULE_COUNT), sources.map { it.ruleCount })
        assertEquals(listOf(true, true, false), sources.map { it.enabled })
    }

    /** Verifies an empty subscription list still reports the built-in source. */
    @Test
    public fun `rule sources with no subscriptions contain only builtin`() {
        val builtin = builtinSource(enabled = false)

        val sources = buildAdBlockRuleSources(builtin = builtin, subscriptions = emptyList())

        assertEquals(1, sources.size)
        assertFalse(sources.single().enabled)
    }

    /** Verifies the last blocked entry is picked from the end, ignoring trailing allowed entries. */
    @Test
    public fun `last blocked entry comes from the end of the logs`() {
        val logs =
            listOf(
                logEntry(blocked = true, timestamp = FIRST_TIMESTAMP, domain = "first.example.com"),
                logEntry(blocked = true, timestamp = SECOND_TIMESTAMP),
                logEntry(blocked = false, timestamp = THIRD_TIMESTAMP, domain = "allowed.example.com"),
            )

        val hit = lastBlockedAd(logs)

        assertEquals(SAFE_DOMAIN, hit?.target)
        assertEquals(SECOND_TIMESTAMP, hit?.timestamp)
    }

    /** Verifies empty and all-allowed logs report no last block. */
    @Test
    public fun `empty and allowed logs have no last block`() {
        assertNull(lastBlockedAd(emptyList()))
        assertNull(lastBlockedAd(listOf(logEntry(blocked = false, timestamp = FIRST_TIMESTAMP))))
    }

    /** Verifies display targets drop URL credentials, query strings and fragments. */
    @Test
    public fun `blocked targets are safe for display`() {
        assertEquals(SAFE_DOMAIN, safeAdBlockTarget(domain = SAFE_DOMAIN, url = SAFE_URL))
        assertEquals(SAFE_URL, safeAdBlockTarget(domain = "", url = CREDENTIALED_URL))
        assertEquals(SAFE_DOMAIN, safeAdBlockTarget(domain = "user@$SAFE_DOMAIN", url = SAFE_URL))
    }
}
