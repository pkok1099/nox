package com.onlasdan.nox.ui.viewmodel

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests [isNeverSavePasswordHost]: never-save entries are normalized
 * (case, whitespace, leading/trailing dots, leading `www.`) while the
 * host comparison keeps the subdomain dot boundary.
 */
public class NeverSavePasswordHostTest {
    /** Asserts that [host] is covered by the single never-save [entry]. */
    private fun assertNeverSaved(entry: String, host: String) {
        assertTrue(
            "expected '$host' to be blocked by '$entry'",
            isNeverSavePasswordHost(host, listOf(entry)),
        )
    }

    /** Asserts that [host] is not covered by the single never-save [entry]. */
    private fun assertNotNeverSaved(entry: String, host: String) {
        assertFalse(
            "expected '$host' not to be blocked by '$entry'",
            isNeverSavePasswordHost(host, listOf(entry)),
        )
    }

    /** Verifies a `www.` entry covers both the apex and its subdomains. */
    @Test
    public fun `www entry matches apex and subdomain hosts`() {
        assertNeverSaved("www.example.com", "example.com")
        assertNeverSaved("www.example.com", "login.example.com")
    }

    /** Verifies a leading-dot entry covers both the apex and its subdomains. */
    @Test
    public fun `leading dot entry matches apex and subdomain hosts`() {
        assertNeverSaved(".example.com", "example.com")
        assertNeverSaved(".example.com", "login.example.com")
    }

    /** Verifies a trailing-dot entry covers both the apex and its subdomains. */
    @Test
    public fun `trailing dot entry matches apex and subdomain hosts`() {
        assertNeverSaved("example.com.", "example.com")
        assertNeverSaved("example.com.", "login.example.com")
    }

    /** Verifies a parent entry does not cover a lookalike host without a dot boundary. */
    @Test
    public fun `entry does not match lookalike host without dot boundary`() {
        assertNotNeverSaved("example.com", "notexample.com")
        assertNotNeverSaved("example.com", "badexample.com")
    }

    /** Verifies entry and host are compared case-insensitively. */
    @Test
    public fun `entry and host matching is case insensitive`() {
        assertNeverSaved("WWW.Example.COM", "LOGIN.EXAMPLE.COM")
        assertNeverSaved("Example.Com", "example.com")
        assertNeverSaved("example.com", "LOGIN.EXAMPLE.COM")
    }

    /** Verifies whitespace around the entry does not prevent matching. */
    @Test
    public fun `entry whitespace is trimmed`() {
        assertNeverSaved("  www.example.com  ", "example.com")
        assertNeverSaved(" .example.com. ", "login.example.com")
    }
}
