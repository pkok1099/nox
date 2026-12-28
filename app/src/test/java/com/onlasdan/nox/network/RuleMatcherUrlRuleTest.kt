package com.onlasdan.nox.network

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val EXAMPLE_HOST = "example.com"
private const val ADS_HOST = "ads.example.com"
private const val OTHER_HOST = "news.example.org"
private const val ADS_URL = "https://ads.example.com/banner.js"
private const val TRACKER_URL = "https://example.com/ads/tracker.js"
private const val ADS_PATH = "/ads/"

/** Tests URL pattern matching and blocking decisions of [RuleMatcher]. */
public class RuleMatcherUrlRuleTest {
    /** Verifies substring matching ignores empty patterns and accepts any non-empty match. */
    @Test
    public fun `matches substring ignores empty patterns and matches any listed pattern`() {
        assertFalse(RuleMatcher.matchesAnySubstring(TRACKER_URL, emptyList()))
        assertFalse(RuleMatcher.matchesAnySubstring(TRACKER_URL, listOf("")))
        assertTrue(RuleMatcher.matchesAnySubstring(TRACKER_URL, listOf("missing", ADS_PATH)))
        assertFalse(RuleMatcher.matchesAnySubstring(TRACKER_URL, listOf("/promo/", "banner")))
    }

    /** Verifies substring matching compares case-sensitively against its lowercased input. */
    @Test
    public fun `matches substring compares against the lowercased input`() {
        assertTrue(RuleMatcher.matchesAnySubstring(TRACKER_URL, listOf(ADS_PATH)))

        val upperUrl = "https://example.com/ADS/tracker.js"
        assertFalse(RuleMatcher.matchesAnySubstring(upperUrl, listOf(ADS_PATH)))
    }

    /** Verifies regex matching uses partial matches and handles an empty list. */
    @Test
    public fun `matches regex detects partial matches and handles empty list`() {
        assertFalse(RuleMatcher.matchesAnyRegex(TRACKER_URL, emptyList()))

        val regexes = listOf(Regex("^nomatch$"), Regex("/ads/[a-z]+\\.js"))
        assertTrue(RuleMatcher.matchesAnyRegex(TRACKER_URL, regexes))
        assertFalse(RuleMatcher.matchesAnyRegex(TRACKER_URL, listOf(Regex("/promo/"))))
    }

    /** Verifies exception hosts take precedence over blocking host and URL rules. */
    @Test
    public fun `exception hosts take precedence over blocking rules`() {
        val exceptedRules =
            ParsedFilterRules(
                blockedHosts = setOf(EXAMPLE_HOST),
                urlSubstrings = listOf("/banner"),
                exceptionHosts = setOf(EXAMPLE_HOST),
            )
        val blockedRules = ParsedFilterRules(blockedHosts = setOf(EXAMPLE_HOST))
        val exceptedInput = input(host = ADS_HOST, lowerUrl = ADS_URL, rules = exceptedRules)
        val blockedInput = input(host = ADS_HOST, lowerUrl = ADS_URL, rules = blockedRules)

        assertFalse(RuleMatcher.evaluateRuleMatch(exceptedInput))
        assertTrue(RuleMatcher.evaluateRuleMatch(blockedInput))
    }

    /** Verifies blocked host, URL substring and URL regex rules each block a request. */
    @Test
    public fun `matches blocked host substring and regex rules`() {
        val blockedRules = ParsedFilterRules(blockedHosts = setOf(ADS_HOST))
        val substringRules = ParsedFilterRules(urlSubstrings = listOf("/banner"))
        val regexRules = ParsedFilterRules(urlRegexes = listOf(Regex("/banner\\.js$")))
        val blockedInput = input(host = ADS_HOST, lowerUrl = ADS_URL, rules = blockedRules)
        val substringInput = input(host = OTHER_HOST, lowerUrl = ADS_URL, rules = substringRules)
        val regexInput = input(host = OTHER_HOST, lowerUrl = ADS_URL, rules = regexRules)

        assertTrue(RuleMatcher.evaluateRuleMatch(blockedInput))
        assertTrue(RuleMatcher.evaluateRuleMatch(substringInput))
        assertTrue(RuleMatcher.evaluateRuleMatch(regexInput))
    }

    /** Verifies evaluation returns false when no rule collection matches. */
    @Test
    public fun `evaluation returns false when no rule matches`() {
        val rules =
            ParsedFilterRules(
                blockedHosts = setOf(OTHER_HOST),
                urlSubstrings = listOf("/promo"),
                urlRegexes = listOf(Regex("/promo")),
            )
        val noMatchInput = input(host = ADS_HOST, lowerUrl = ADS_URL, rules = rules)
        val emptyInput = input(host = ADS_HOST, lowerUrl = ADS_URL, rules = ParsedFilterRules())

        assertFalse(RuleMatcher.evaluateRuleMatch(noMatchInput))
        assertFalse(RuleMatcher.evaluateRuleMatch(emptyInput))
    }

    /** Builds a rule match input without a page domain. */
    private fun input(
        host: String,
        lowerUrl: String,
        rules: ParsedFilterRules,
    ): RuleMatchInput =
        RuleMatchInput(
            host = host,
            lowerUrl = lowerUrl,
            cleanPageDomain = "",
            rules = rules,
        )
}
