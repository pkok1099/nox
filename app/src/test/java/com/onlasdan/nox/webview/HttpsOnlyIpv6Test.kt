package com.onlasdan.nox.webview

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Regression tests for IPv6 canonicalization of embedded IPv4 addresses,
 * malformed forms and zone identifiers.
 */
public class HttpsOnlyIpv6Test {
    /** IPv4-mapped addresses keep the high 16-bit group unsigned. */
    @Test
    public fun `ipv4 mapped addresses canonicalize without sign extension`() {
        assertEquals("::ffff:c000:201", HttpsOnlyIpv6.canonical("::ffff:192.0.2.1"))
        assertEquals("::ffff:c000:201", HttpsOnlyIpv6.canonical("0:0:0:0:0:ffff:192.0.2.1"))
        assertEquals("::ffff:ffff:ffff", HttpsOnlyIpv6.canonical("::ffff:255.255.255.255"))
        assertEquals("::c000:201", HttpsOnlyIpv6.canonical("::192.0.2.1"))
        assertEquals("::", HttpsOnlyIpv6.canonical("::"))
    }

    /** An embedded IPv4 address before `::` is not a valid IPv6 literal. */
    @Test
    public fun `ipv4 before the zero compression is rejected`() {
        assertNull(HttpsOnlyIpv6.canonical("1.2.3.4::1"))
        assertNull(HttpsOnlyIpv6.canonical("192.0.2.1::"))
        assertNull(HttpsOnlyIpv6.canonical("1.2.3.4::"))
    }

    /** Malformed embedded IPv4 and multiple compression markers are rejected. */
    @Test
    public fun `malformed embedded ipv4 and compression are rejected`() {
        assertNull(HttpsOnlyIpv6.canonical("::ffff:999.1.1.1"))
        assertNull(HttpsOnlyIpv6.canonical("::ffff:1.2.3"))
        assertNull(HttpsOnlyIpv6.canonical("::ffff:01.2.3.4"))
        assertNull(HttpsOnlyIpv6.canonical("::ffff:1.2.3.4:5"))
        assertNull(HttpsOnlyIpv6.canonical("1::2::3"))
    }

    /** Zone identifiers are rejected rather than accepted as a different origin. */
    @Test
    public fun `zone identifiers are rejected`() {
        assertNull(HttpsOnlyIpv6.canonical("fe80::1%eth0"))
        assertNull(HttpsOnlyIpv6.canonical("fe80::1%25eth0"))
    }
}
