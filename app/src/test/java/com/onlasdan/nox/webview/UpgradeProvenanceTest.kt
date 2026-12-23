package com.onlasdan.nox.webview

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression tests for the upgrade provenance target matcher: the recovery URL
 * must never follow the tab to another host, path, port or query.
 */
public class UpgradeProvenanceTest {
    private val provenance =
        UpgradeProvenance(
            originalHttpUrl = "http://example.com/path?q=1",
            upgradedUrl = "https://example.com/path?q=1",
        )

    /** Both the original HTTP URL and the upgraded HTTPS URL identify the target. */
    @Test
    public fun `original and upgraded targets match`() {
        assertTrue(provenance.matches("http://example.com/path?q=1"))
        assertTrue(provenance.matches("https://example.com/path?q=1"))
    }

    /** Another host, path, port or query must not match the provenance. */
    @Test
    public fun `another host path port or query does not match`() {
        assertFalse(provenance.matches("https://other.example/path?q=1"))
        assertFalse(provenance.matches("https://example.com/other"))
        assertFalse(provenance.matches("https://example.com/path"))
        assertFalse(provenance.matches("https://example.com/path?q=2"))
        assertFalse(provenance.matches("https://example.com:8443/path?q=1"))
        assertFalse(provenance.matches("http://example.com:8443/path?q=1"))
    }

    /** Default ports may be explicit and an empty path is equivalent to `/`. */
    @Test
    public fun `explicit default ports and empty path are equivalent`() {
        val root =
            UpgradeProvenance(
                originalHttpUrl = "http://example.com",
                upgradedUrl = "https://example.com",
            )

        assertTrue(root.matches("http://example.com/"))
        assertTrue(root.matches("http://example.com:80/"))
        assertTrue(root.matches("https://example.com/"))
        assertTrue(root.matches("https://example.com:443/"))
        assertFalse(root.matches("http://example.com:443/"))
        assertFalse(root.matches("https://example.com:80/"))
        assertFalse(root.matches("https://example.com:8443/"))
    }

    /** Userinfo, non-web schemes, malformed URLs and malformed provenance never match. */
    @Test
    public fun `invalid targets and provenance do not match`() {
        assertFalse(provenance.matches("ftp://example.com/path?q=1"))
        assertFalse(provenance.matches("https://user@example.com/path?q=1"))
        assertFalse(provenance.matches("not a url"))
        assertFalse(
            UpgradeProvenance(
                originalHttpUrl = "https://example.com/path",
                upgradedUrl = "https://example.com/path",
            ).matches("https://example.com/path"),
        )
    }
}
