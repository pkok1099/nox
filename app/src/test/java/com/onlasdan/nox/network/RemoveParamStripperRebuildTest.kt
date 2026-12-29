package com.onlasdan.nox.network

import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val TEST_SDK = 34
private const val SITE_HOST = "example.com"
private const val TRACKED_PARAM = "utm_source"
private const val ARTICLE_ID_URL = "https://$SITE_HOST/article?id=1"

/**
 * Tests query rewriting of [RemoveParamStripper.rebuildUriWithoutTrackedParams]:
 * only matched parameters are dropped and the rest of the URI is retained.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [TEST_SDK])
public class RemoveParamStripperRebuildTest {
    /** Verifies null is returned without rules, without a query or without a match. */
    @Test
    public fun `returns null when no rules or no parameter matches`() {
        val trackedUri = "https://$SITE_HOST/article?$TRACKED_PARAM=x"

        assertNull(stripTracked(trackedUri))
        assertNull(stripTracked("https://$SITE_HOST/article", RemoveParamRule(paramName = TRACKED_PARAM)))
        assertNull(stripTracked(ARTICLE_ID_URL, RemoveParamRule(paramName = "fbclid")))
    }

    /** Verifies matching parameters are dropped while other params and multi-values stay. */
    @Test
    public fun `removes matched params and preserves repeated values`() {
        val tracked = RemoveParamRule(paramName = TRACKED_PARAM)
        val multiValueUri = "https://$SITE_HOST/article?id=1&id=2&$TRACKED_PARAM=x&lang=en"

        assertEquals(
            "https://$SITE_HOST/article?id=1&id=2&lang=en",
            stripTracked(multiValueUri, tracked),
        )
        assertEquals(
            "https://$SITE_HOST/article",
            stripTracked("https://$SITE_HOST/article?$TRACKED_PARAM=x", tracked),
        )
    }

    /** Verifies parameter names match case-insensitively while kept names keep their case. */
    @Test
    public fun `matches parameter names case insensitively`() {
        val mixedCaseRule = RemoveParamRule(paramName = "UTM_Source")
        val mixedCaseUri = "https://$SITE_HOST/article?$TRACKED_PARAM=x&KeepCase=Yes"
        assertEquals(
            "https://$SITE_HOST/article?KeepCase=Yes",
            stripTracked(mixedCaseUri, mixedCaseRule),
        )

        val lowerCaseRule = RemoveParamRule(paramName = TRACKED_PARAM)
        val upperCaseUri = "https://$SITE_HOST/article?UTM_SOURCE=x&keep=1"
        assertEquals(
            "https://$SITE_HOST/article?keep=1",
            stripTracked(upperCaseUri, lowerCaseRule),
        )
    }

    /** Verifies regex parameter rules strip every matching parameter name. */
    @Test
    public fun `matches regex parameter rules`() {
        val regexRule = RemoveParamRule(paramRegex = Regex("^utm_.*"))
        val exactRule = RemoveParamRule(paramName = "fbclid")
        val uri = "https://$SITE_HOST/article?utm_source=a&utm_medium=b&id=1"
        val combinedUri = "https://$SITE_HOST/article?fbclid=x&utm_campaign=y&id=2"

        assertEquals(ARTICLE_ID_URL, stripTracked(uri, regexRule))
        assertEquals("https://$SITE_HOST/article?id=2", stripTracked(combinedUri, exactRule, regexRule))
        assertNull(stripTracked(ARTICLE_ID_URL, regexRule))
    }

    /** Verifies fragments, empty values and encoded values survive rewriting. */
    @Test
    public fun `preserves fragment empty values and encoded query values`() {
        val rule = RemoveParamRule(paramName = TRACKED_PARAM)
        val uri = "https://$SITE_HOST/search?q=a%20b&flag=&$TRACKED_PARAM=x#results"

        assertEquals(
            "https://$SITE_HOST/search?q=a%20b&flag=#results",
            stripTracked(uri, rule),
        )
    }

    /** Verifies percent-encoded parameter names are decoded before matching. */
    @Test
    public fun `decodes encoded parameter names before matching`() {
        val rule = RemoveParamRule(paramName = TRACKED_PARAM)
        val uri = "https://$SITE_HOST/search?utm_s%6Furce=tw&q=a%20b"

        assertEquals(
            "https://$SITE_HOST/search?q=a%20b",
            stripTracked(uri, rule),
        )
    }

    /** Verifies duplicate names are merged and kept values are appended in order. */
    @Test
    public fun `duplicate names merge and keep values in order`() {
        val rule = RemoveParamRule(paramName = TRACKED_PARAM)
        val uri = "https://$SITE_HOST/page?$TRACKED_PARAM=a&id=1&$TRACKED_PARAM=b&id=2"

        assertEquals(
            "https://$SITE_HOST/page?id=1&id=2",
            stripTracked(uri, rule),
        )
    }

    /** Verifies opaque URIs gracefully yield null instead of throwing. */
    @Test
    public fun `returns null for opaque uri without query parameter names`() {
        val rule = RemoveParamRule(paramName = TRACKED_PARAM)

        assertNull(stripTracked("mailto:user@example.com?$TRACKED_PARAM=x", rule))
    }

    /** Runs the stripper for a URI string and returns the resulting URI text. */
    private fun stripTracked(uri: String, vararg rules: RemoveParamRule): String? =
        RemoveParamStripper.rebuildUriWithoutTrackedParams(Uri.parse(uri), rules.toList())?.toString()
}
