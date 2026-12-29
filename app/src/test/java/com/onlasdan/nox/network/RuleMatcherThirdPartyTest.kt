package com.onlasdan.nox.network

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val PAGE_DOMAIN = "example.com"
private const val CDN_HOST = "cdn.example.com"
private const val BLOG_HOST = "blog.example.com"
private const val SIBLING_HOST = "a.example.com"
private const val OTHER_SIBLING_HOST = "b.example.com"
private const val OTHER_HOST = "tracker.other.io"
private const val PARTNER_SUFFIX = "other.io"
private const val OTHER_URL = "https://tracker.other.io/track/42.js"
private const val TRACK_PATH = "/track/"

/** Tests third-party rule evaluation of [RuleMatcher]. */
public class RuleMatcherThirdPartyTest {
    /** Verifies third-party rules never apply without a page domain. */
    @Test
    public fun `empty page domain disables third party rules`() {
        val rules = allThirdPartyRules()
        val input = thirdPartyInput(host = OTHER_HOST, pageDomain = "", rules = rules)

        assertFalse(RuleMatcher.matchesThirdPartyRules(input))
        assertFalse(RuleMatcher.evaluateRuleMatch(input))
    }

    /** Verifies same-site request hosts are not treated as third-party requests. */
    @Test
    public fun `same site hosts are not treated as third party`() {
        val rules = allThirdPartyRules()
        val sameSitePairs =
            listOf(
                PAGE_DOMAIN to PAGE_DOMAIN,
                CDN_HOST to PAGE_DOMAIN,
                PAGE_DOMAIN to BLOG_HOST,
                SIBLING_HOST to OTHER_SIBLING_HOST,
                "localhost" to "localhost",
            )

        sameSitePairs.forEach { (host, pageDomain) ->
            val input = thirdPartyInput(host = host, pageDomain = pageDomain, rules = rules)
            assertFalse(RuleMatcher.matchesThirdPartyRules(input))
            assertFalse(RuleMatcher.evaluateRuleMatch(input))
        }
    }

    /** Verifies cross-site requests match third-party blocked host rules. */
    @Test
    public fun `cross site requests match third party blocked host rules`() {
        val rules = ParsedFilterRules(thirdPartyBlockedHosts = setOf(PARTNER_SUFFIX))
        val input = thirdPartyInput(host = OTHER_HOST, pageDomain = PAGE_DOMAIN, rules = rules)
        val singleLabelPageInput =
            thirdPartyInput(host = OTHER_HOST, pageDomain = "intranet", rules = rules)

        assertTrue(RuleMatcher.matchesThirdPartyRules(input))
        assertTrue(RuleMatcher.evaluateRuleMatch(input))
        assertTrue(RuleMatcher.matchesThirdPartyRules(singleLabelPageInput))
    }

    /** Verifies exception hosts override third-party blocking during evaluation. */
    @Test
    public fun `exception hosts override third party host rules`() {
        val rules =
            ParsedFilterRules(
                thirdPartyBlockedHosts = setOf(PARTNER_SUFFIX),
                exceptionHosts = setOf(PARTNER_SUFFIX),
            )
        val input = thirdPartyInput(host = OTHER_HOST, pageDomain = PAGE_DOMAIN, rules = rules)

        assertTrue(RuleMatcher.matchesThirdPartyRules(input))
        assertFalse(RuleMatcher.evaluateRuleMatch(input))
    }

    /** Verifies cross-site requests match third-party substring and regex rules. */
    @Test
    public fun `cross site requests match third party substring and regex rules`() {
        val substringRules = ParsedFilterRules(thirdPartyUrlSubstrings = listOf(TRACK_PATH))
        val regexRules = ParsedFilterRules(thirdPartyUrlRegexes = listOf(Regex("/track/\\d+\\.js$")))
        val substringInput = thirdPartyInput(host = OTHER_HOST, pageDomain = PAGE_DOMAIN, rules = substringRules)
        val regexInput = thirdPartyInput(host = OTHER_HOST, pageDomain = PAGE_DOMAIN, rules = regexRules)
        val emptyInput = thirdPartyInput(host = OTHER_HOST, pageDomain = PAGE_DOMAIN, rules = ParsedFilterRules())

        assertTrue(RuleMatcher.evaluateRuleMatch(substringInput))
        assertTrue(RuleMatcher.evaluateRuleMatch(regexInput))
        assertFalse(RuleMatcher.matchesThirdPartyRules(emptyInput))
    }

    /** Verifies first-party rule collections never trigger third-party matching. */
    @Test
    public fun `matches third party rules ignores first party collections`() {
        val rules =
            ParsedFilterRules(
                blockedHosts = setOf(OTHER_HOST),
                urlSubstrings = listOf(TRACK_PATH),
                urlRegexes = listOf(Regex("/track/\\d+")),
            )
        val input = thirdPartyInput(host = OTHER_HOST, pageDomain = PAGE_DOMAIN, rules = rules)

        assertFalse(RuleMatcher.matchesThirdPartyRules(input))
        assertTrue(RuleMatcher.evaluateRuleMatch(input))
    }

    /** Builds a rule set exercising every third-party rule collection. */
    private fun allThirdPartyRules(): ParsedFilterRules =
        ParsedFilterRules(
            thirdPartyBlockedHosts = setOf(OTHER_HOST),
            thirdPartyUrlSubstrings = listOf(TRACK_PATH),
            thirdPartyUrlRegexes = listOf(Regex("/track/\\d+")),
        )

    /** Builds a rule match input with the tracked request URL. */
    private fun thirdPartyInput(
        host: String,
        pageDomain: String,
        rules: ParsedFilterRules,
    ): RuleMatchInput =
        RuleMatchInput(
            host = host,
            lowerUrl = OTHER_URL,
            cleanPageDomain = pageDomain,
            rules = rules,
        )
}
