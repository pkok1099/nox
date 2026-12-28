package com.onlasdan.nox.network

import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val TEST_SDK = 34
private const val SITE_HOST = "example.com"
private const val TRACKED_PARAM = "utm_source"

/**
 * Tests host, URL-substring and exception filtering of
 * [RemoveParamStripper.matchingRulesForStrip].
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [TEST_SDK])
public class RemoveParamStripperMatchingTest {
    /** Verifies an inactive engine never returns matching remove-param rules. */
    @Test
    public fun `inactive flag never returns matching rules`() {
        val rule = RemoveParamRule(host = SITE_HOST, paramName = TRACKED_PARAM)
        val current = ParsedFilterRules(removeParamRules = listOf(rule))
        val uri = "https://$SITE_HOST/article?$TRACKED_PARAM=x"

        assertTrue(matchingRules(uri = uri, current = current, active = false).isEmpty())
        assertEquals(listOf(rule), matchingRules(uri = uri, current = current))
    }

    /** Verifies missing host, missing query and missing rules all yield no matches. */
    @Test
    public fun `missing host missing query and missing rules return no rules`() {
        val rule = RemoveParamRule(host = SITE_HOST, paramName = TRACKED_PARAM)
        val current = ParsedFilterRules(removeParamRules = listOf(rule))

        assertTrue(matchingRules(uri = "/relative?$TRACKED_PARAM=x", current = current).isEmpty())
        assertTrue(matchingRules(uri = "https://$SITE_HOST/article", current = current).isEmpty())
        assertTrue(matchingRules(uri = "https://$SITE_HOST/article?", current = current).isEmpty())
        assertTrue(
            matchingRules(
                uri = "https://$SITE_HOST/article?$TRACKED_PARAM=x",
                current = ParsedFilterRules(),
            ).isEmpty(),
        )
    }

    /** Verifies the request host is lowercased and stripped of its `www.` prefix. */
    @Test
    public fun `www prefix and uppercase host are normalized before matching`() {
        val rule = RemoveParamRule(host = SITE_HOST, paramName = TRACKED_PARAM)
        val current = ParsedFilterRules(removeParamRules = listOf(rule))

        val matched =
            matchingRules(
                uri = "https://WWW.Example.COM/ARTICLE?$TRACKED_PARAM=x",
                current = current,
            )
        assertEquals(listOf(rule), matched)
    }

    /** Verifies a subdomain matches its parent host rule while lookalikes do not. */
    @Test
    public fun `subdomain matches parent host rule and lookalikes do not`() {
        val rule = RemoveParamRule(host = SITE_HOST, paramName = TRACKED_PARAM)
        val current = ParsedFilterRules(removeParamRules = listOf(rule))

        val subdomainUri = "https://news.$SITE_HOST/article?$TRACKED_PARAM=x"
        val lookalikeUri = "https://not$SITE_HOST/article?$TRACKED_PARAM=x"
        val suffixAttackUri = "https://$SITE_HOST.evil.test/article?$TRACKED_PARAM=x"
        assertEquals(listOf(rule), matchingRules(uri = subdomainUri, current = current))
        assertTrue(matchingRules(uri = lookalikeUri, current = current).isEmpty())
        assertTrue(matchingRules(uri = suffixAttackUri, current = current).isEmpty())
    }

    /** Verifies hostless rules match any host and results keep rule order. */
    @Test
    public fun `hostless rules match any host and results keep rule order`() {
        val hostRule = RemoveParamRule(host = SITE_HOST, paramName = "first")
        val hostlessRule = RemoveParamRule(paramName = "second")
        val otherRule = RemoveParamRule(host = "other.test", paramName = "third")
        val current = ParsedFilterRules(removeParamRules = listOf(hostRule, otherRule, hostlessRule))

        val matched = matchingRules(uri = "https://$SITE_HOST/article?x=1", current = current)
        assertEquals(listOf(hostRule, hostlessRule), matched)
    }

    /** Verifies the URL-substring constraint compares against the lowercased URL. */
    @Test
    public fun `url substring constraint matches the lowercased url`() {
        val rule =
            RemoveParamRule(
                host = SITE_HOST,
                urlSubstring = "/article",
                paramName = TRACKED_PARAM,
            )
        val current = ParsedFilterRules(removeParamRules = listOf(rule))

        val matchingUri = "https://$SITE_HOST/ARTICLE?$TRACKED_PARAM=x"
        val nonMatchingUri = "https://$SITE_HOST/shop?$TRACKED_PARAM=x"
        assertEquals(listOf(rule), matchingRules(uri = matchingUri, current = current))
        assertTrue(matchingRules(uri = nonMatchingUri, current = current).isEmpty())
    }

    /** Verifies exception hosts exempt exact and subdomain request hosts. */
    @Test
    public fun `exception hosts exempt exact and subdomain request hosts`() {
        val rule = RemoveParamRule(paramName = TRACKED_PARAM)
        val current =
            ParsedFilterRules(
                removeParamRules = listOf(rule),
                exceptionHosts = setOf(SITE_HOST),
            )

        val exactUri = "https://www.$SITE_HOST/article?$TRACKED_PARAM=x"
        val subdomainUri = "https://news.$SITE_HOST/article?$TRACKED_PARAM=x"
        val otherUri = "https://other.test/article?$TRACKED_PARAM=x"
        assertTrue(matchingRules(uri = exactUri, current = current).isEmpty())
        assertTrue(matchingRules(uri = subdomainUri, current = current).isEmpty())
        assertEquals(listOf(rule), matchingRules(uri = otherUri, current = current))
    }

    /** Runs the stripper's rule filtering for a URI string. */
    private fun matchingRules(
        uri: String,
        current: ParsedFilterRules,
        active: Boolean = true,
    ): List<RemoveParamRule> =
        RemoveParamStripper.matchingRulesForStrip(
            uri = Uri.parse(uri),
            active = active,
            current = current,
        )
}
