package com.onlasdan.nox.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val EXAMPLE_HOST = "example.com"
private const val EXACT_REDIRECT = "exact-js"
private const val SUBDOMAIN_HOST = "sub.example.com"
private const val DEEP_SUBDOMAIN_HOST = "a.b.example.com"
private const val WWW_HOST = "www.example.com"
private const val ADS_HOST = "ads.example.com"
private const val LOOKALIKE_HOST = "notexample.com"
private const val WILDCARD_ENTRY = "*.example.com"
private const val LEADING_DOT_ENTRY = ".example.com"

/** Tests host-set matching and redirect host lookup of [RuleMatcher]. */
public class RuleMatcherHostSetTest {
    /** Verifies an empty host set never matches any host. */
    @Test
    public fun `empty host set never matches`() {
        assertFalse(RuleMatcher.matchesHostSet(EXAMPLE_HOST, emptySet()))
        assertFalse(RuleMatcher.matchesHostSet("", emptySet()))
    }

    /** Verifies a host set matches the exact host and subdomains at any depth. */
    @Test
    public fun `matches exact host and subdomains at any depth`() {
        val hosts = setOf(EXAMPLE_HOST)

        assertTrue(RuleMatcher.matchesHostSet(EXAMPLE_HOST, hosts))
        assertTrue(RuleMatcher.matchesHostSet(SUBDOMAIN_HOST, hosts))
        assertTrue(RuleMatcher.matchesHostSet(DEEP_SUBDOMAIN_HOST, hosts))
        assertFalse(RuleMatcher.matchesHostSet(LOOKALIKE_HOST, hosts))
        assertFalse(RuleMatcher.matchesHostSet("$EXAMPLE_HOST.evil.test", hosts))
    }

    /** Verifies `www.` hosts match parent entries while apex hosts do not match `www.` entries. */
    @Test
    public fun `www host matches parent entry and apex does not match www entry`() {
        assertTrue(RuleMatcher.matchesHostSet(WWW_HOST, setOf(EXAMPLE_HOST)))
        val wwwEntries = setOf(WWW_HOST)

        assertTrue(RuleMatcher.matchesHostSet(WWW_HOST, wwwEntries))
        assertTrue(RuleMatcher.matchesHostSet("sub.$WWW_HOST", wwwEntries))
        assertFalse(RuleMatcher.matchesHostSet(EXAMPLE_HOST, wwwEntries))
    }

    /** Verifies wildcard and leading-dot entries are compared as literal hosts. */
    @Test
    public fun `wildcard and leading dot entries match literally`() {
        assertFalse(RuleMatcher.matchesHostSet(ADS_HOST, setOf(WILDCARD_ENTRY)))
        assertTrue(RuleMatcher.matchesHostSet(WILDCARD_ENTRY, setOf(WILDCARD_ENTRY)))
        assertFalse(RuleMatcher.matchesHostSet(ADS_HOST, setOf(LEADING_DOT_ENTRY)))
        assertFalse(RuleMatcher.matchesHostSet(LEADING_DOT_ENTRY, setOf(EXAMPLE_HOST)))
        assertTrue(RuleMatcher.matchesHostSet(LEADING_DOT_ENTRY, setOf(LEADING_DOT_ENTRY)))
    }

    /** Verifies host-set matching does not lowercase its inputs. */
    @Test
    public fun `host matching is case sensitive and expects normalized hosts`() {
        val hosts = setOf(EXAMPLE_HOST)

        assertFalse(RuleMatcher.matchesHostSet("Example.Com", hosts))
        assertFalse(RuleMatcher.matchesHostSet(EXAMPLE_HOST, setOf("Example.Com")))
        assertTrue(RuleMatcher.matchesHostSet(EXAMPLE_HOST, hosts))
    }

    /** Verifies blank and malformed hosts only match identical literal entries. */
    @Test
    public fun `blank and malformed hosts only match literal entries`() {
        assertFalse(RuleMatcher.matchesHostSet("", setOf(EXAMPLE_HOST)))
        assertTrue(RuleMatcher.matchesHostSet("", setOf("")))
        assertFalse(RuleMatcher.matchesHostSet(".", setOf(EXAMPLE_HOST)))
        assertFalse(RuleMatcher.matchesHostSet("$EXAMPLE_HOST.", setOf(EXAMPLE_HOST)))
        assertFalse(RuleMatcher.matchesHostSet(LEADING_DOT_ENTRY, setOf(EXAMPLE_HOST)))
    }

    /** Verifies redirect lookup matches the exact host and nearest parent domain. */
    @Test
    public fun `find redirect resolves exact host and nearest parent`() {
        val redirects =
            mapOf(
                ADS_HOST to EXACT_REDIRECT,
                EXAMPLE_HOST to "parent-js",
            )
        val nested =
            mapOf(
                "a.b.example.com" to "specific",
                "b.example.com" to "broader",
            )

        assertEquals(EXACT_REDIRECT, RuleMatcher.findRedirectForHost(ADS_HOST, redirects))
        assertEquals(EXACT_REDIRECT, RuleMatcher.findRedirectForHost("a.$ADS_HOST", redirects))
        assertEquals("parent-js", RuleMatcher.findRedirectForHost("news.$EXAMPLE_HOST", redirects))
        assertEquals("specific", RuleMatcher.findRedirectForHost("x.a.b.example.com", nested))
    }

    /** Verifies redirect lookup returns null for missing or malformed hosts. */
    @Test
    public fun `find redirect returns null for missing unmapped or malformed hosts`() {
        val redirects = mapOf(ADS_HOST to "noopjs")

        assertNull(RuleMatcher.findRedirectForHost(EXAMPLE_HOST, redirects))
        assertNull(RuleMatcher.findRedirectForHost(EXAMPLE_HOST, emptyMap()))
        assertNull(RuleMatcher.findRedirectForHost("", redirects))
        assertNull(RuleMatcher.findRedirectForHost("localhost", redirects))
        assertNull(RuleMatcher.findRedirectForHost("$EXAMPLE_HOST.", redirects))
    }
}
