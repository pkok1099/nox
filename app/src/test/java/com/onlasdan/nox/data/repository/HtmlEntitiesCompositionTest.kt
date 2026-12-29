package com.onlasdan.nox.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

private const val AMP_ENTITY = "&amp;"

/** Tests cross-reference composition and boundaries of [decodeHtmlEntities]. */
public class HtmlEntitiesCompositionTest {
    /** Verifies decoding is a single pass that never expands a second encoded layer. */
    @Test
    public fun `decoding does not recursively expand encoded entities`() {
        assertEquals(AMP_ENTITY, decodeHtmlEntities("&amp;amp;"))
        assertEquals("&lt;", decodeHtmlEntities("&amp;lt;"))
        assertEquals(AMP_ENTITY, decodeHtmlEntities("&#38;amp;"))
        assertEquals("&#38;", decodeHtmlEntities("&amp;#38;"))
    }

    /** Verifies repeated references each decode independently. */
    @Test
    public fun `repeated numeric references decode every occurrence`() {
        assertEquals("&&&", decodeHtmlEntities("&amp;&amp;&amp;"))
        assertEquals("AAA", decodeHtmlEntities("&#x41;&#65;&#x41;"))
        assertEquals("\"' '\"", decodeHtmlEntities("&quot;&apos;&nbsp;&apos;&quot;"))
    }

    /** Verifies named and numeric references mix with plain text in order. */
    @Test
    public fun `named and numeric references decode in mixed text`() {
        assertEquals("A & B < C !", decodeHtmlEntities("A &amp; B &lt; C &#33;"))
    }

    /** Verifies adjacent ampersands bind only the nearest complete reference. */
    @Test
    public fun `adjacent ampersands bind the nearest reference`() {
        assertEquals("&&;", decodeHtmlEntities("&amp;&;"))
        assertEquals("&;", decodeHtmlEntities("&amp;;"))
        assertEquals(" nbsp;", decodeHtmlEntities("&nbsp;nbsp;"))
    }

    /** Verifies references at the start and end of input decode correctly. */
    @Test
    public fun `references at input boundaries decode`() {
        assertEquals("&", decodeHtmlEntities(AMP_ENTITY))
        assertEquals("end >", decodeHtmlEntities("end &gt;"))
        assertEquals("< start", decodeHtmlEntities("&lt; start"))
        assertEquals("&", decodeHtmlEntities("&#38;"))
    }

    /** Verifies missing trailing semicolons at end of input leave the text unchanged. */
    @Test
    public fun `unterminated trailing references are preserved`() {
        assertEquals("text &amp", decodeHtmlEntities("text &amp"))
        assertEquals("text &#65", decodeHtmlEntities("text &#65"))
        assertEquals("text &lt", decodeHtmlEntities("text &lt"))
    }

    /** Verifies non-ASCII text survives unchanged around decoded references. */
    @Test
    public fun `unicode text is preserved around decoded entities`() {
        assertEquals("café & 日本 \uD83D\uDE00", decodeHtmlEntities("café &amp; 日本 &#x1F600;"))
    }
}
