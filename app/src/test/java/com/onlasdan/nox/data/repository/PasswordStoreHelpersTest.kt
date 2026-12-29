package com.onlasdan.nox.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

private const val NORMALIZED_URL = "https://example.com/path"

/** Tests password URL normalization and CSV field escaping helpers. */
public class PasswordStoreHelpersTest {
    /** Verifies existing http and https URLs are left unchanged. */
    @Test
    public fun `existing http and https urls stay unchanged`() {
        assertEquals(NORMALIZED_URL, normalizePasswordUrl(NORMALIZED_URL))
        assertEquals("http://example.com", normalizePasswordUrl("http://example.com"))
    }

    /** Verifies schemeless and non-http schemes receive an https prefix. */
    @Test
    public fun `schemeless and other schemes receive https prefix`() {
        assertEquals(NORMALIZED_URL, normalizePasswordUrl("example.com/path"))
        assertEquals("https://javascript:alert(1)", normalizePasswordUrl("javascript:alert(1)"))
        assertEquals("https://HTTPS://example.com", normalizePasswordUrl("HTTPS://example.com"))
    }

    /** Verifies CSV escaping quotes separators, quotes and newlines. */
    @Test
    public fun `csv escape quotes separators and newlines`() {
        assertEquals("plain", csvEscape("plain"))
        assertEquals("", csvEscape(""))
        assertEquals("\"a,b\"", csvEscape("a,b"))
        assertEquals("\"a\"\"b\"", csvEscape("a\"b"))
        assertEquals("\"a\nb\"", csvEscape("a\nb"))
        assertEquals("\"a\r\nb\"", csvEscape("a\r\nb"))
    }

    /** Verifies formula-like cells receive the guard apostrophe before quoting. */
    @Test
    public fun `csv escape guards formula characters`() {
        assertEquals("'=SUM(A1)", csvEscape("=SUM(A1)"))
        assertEquals("\"'=1,2\"", csvEscape("=1,2"))
        assertEquals("''=literal", csvEscape("'=literal"))
    }
}
