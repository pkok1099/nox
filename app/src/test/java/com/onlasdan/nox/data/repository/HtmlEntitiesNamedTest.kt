package com.onlasdan.nox.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

private const val ALL_NAMED_ENTITIES = "&amp;&lt;&gt;&quot;&apos;&nbsp;"
private const val ALL_NAMED_DECODED = "&<>\"' "
private const val UPPERCASE_ENTITIES = "&AMP;&Lt;&GT;&Quot;&APOS;&Nbsp;"

/** Tests named HTML entity decoding in [decodeHtmlEntities]. */
public class HtmlEntitiesNamedTest {
    /** Verifies input without ampersands is returned unchanged, including empty text. */
    @Test
    public fun `text without ampersands is returned unchanged`() {
        assertEquals("", decodeHtmlEntities(""))
        assertEquals("plain text", decodeHtmlEntities("plain text"))
        assertEquals("café 日本", decodeHtmlEntities("café 日本"))
    }

    /** Verifies every supported named entity decodes to its replacement character. */
    @Test
    public fun `named entities decode to their characters`() {
        assertEquals(ALL_NAMED_DECODED, decodeHtmlEntities(ALL_NAMED_ENTITIES))
        assertEquals("x & y < z > \"q\" 'a'", decodeHtmlEntities("x &amp; y &lt; z &gt; &quot;q&quot; &apos;a&apos;"))
        assertEquals("a b", decodeHtmlEntities("a&nbsp;b"))
    }

    /** Verifies named entity matching ignores letter case. */
    @Test
    public fun `named entity matching is case insensitive`() {
        assertEquals(ALL_NAMED_DECODED, decodeHtmlEntities(UPPERCASE_ENTITIES))
        assertEquals("&", decodeHtmlEntities("&Amp;"))
    }

    /** Verifies unknown names and references missing a semicolon stay verbatim. */
    @Test
    public fun `unknown and unterminated named entities are preserved`() {
        val raw = "&copy; &unknown; &amp &lt &nbsp"

        assertEquals(raw, decodeHtmlEntities(raw))
        assertEquals("&euro;", decodeHtmlEntities("&euro;"))
    }

    /** Verifies stray ampersands and empty entity bodies are kept as literal text. */
    @Test
    public fun `stray ampersands and empty bodies are preserved`() {
        assertEquals("&", decodeHtmlEntities("&"))
        assertEquals("a & b", decodeHtmlEntities("a & b"))
        assertEquals("&;", decodeHtmlEntities("&;"))
        assertEquals("&&", decodeHtmlEntities("&&amp;"))
    }

    /** Verifies scanning resumes after a malformed reference so later entities still decode. */
    @Test
    public fun `malformed reference does not prevent later entities decoding`() {
        assertEquals("&bad &", decodeHtmlEntities("&bad &amp;"))
        assertEquals("a &amp b <", decodeHtmlEntities("a &amp b &lt;"))
    }

    /** Verifies repeated and adjacent named entities are all decoded. */
    @Test
    public fun `repeated named entities are all decoded`() {
        assertEquals("&&<<>>", decodeHtmlEntities("&amp;&amp;&lt;&lt;&gt;&gt;"))
        assertEquals("\"' '\"", decodeHtmlEntities("&quot;&apos;&nbsp;&apos;&quot;"))
    }
}
