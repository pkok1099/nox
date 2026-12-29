package com.onlasdan.nox.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

private const val MAX_BODY_DECIMAL = "&#00000000065;"
private const val TOO_LONG_BODY_DECIMAL = "&#000000000065;"
private const val EMOJI_ENTITY = "&#x1F600;"
private const val EMOJI_DECIMAL_ENTITY = "&#128512;"

/** Tests numeric character reference decoding in [decodeHtmlEntities]. */
public class HtmlEntitiesNumericTest {
    /** Verifies decimal references decode, including leading zeros. */
    @Test
    public fun `decimal references decode`() {
        assertEquals("ABC", decodeHtmlEntities("&#65;&#66;&#67;"))
        assertEquals("'", decodeHtmlEntities("&#39;"))
        assertEquals("\"", decodeHtmlEntities("&#034;"))
        assertEquals("A", decodeHtmlEntities(MAX_BODY_DECIMAL))
    }

    /** Verifies hexadecimal references decode with either marker and either digit case. */
    @Test
    public fun `hexadecimal references decode with both markers`() {
        assertEquals("ABc", decodeHtmlEntities("&#x41;&#X42;&#x63;"))
        assertEquals("A", decodeHtmlEntities("&#x0041;"))
    }

    /** Verifies code points beyond the BMP are encoded as UTF-16 surrogate pairs. */
    @Test
    public fun `astral code points decode to surrogate pairs`() {
        assertEquals("\uD83D\uDE00", decodeHtmlEntities(EMOJI_ENTITY))
        assertEquals("\uD83D\uDE00", decodeHtmlEntities(EMOJI_DECIMAL_ENTITY))
        assertEquals("\uDBFF\uDFFF", decodeHtmlEntities("&#x10FFFF;"))
    }

    /** Verifies zero, out-of-range and surrogate code points are preserved verbatim. */
    @Test
    public fun `invalid and out of range code points are preserved`() {
        val invalidReferences =
            listOf(
                "&#0;",
                "&#x0;",
                "&#xD800;",
                "&#xDFFF;",
                "&#55296;",
                "&#57343;",
                "&#x110000;",
                "&#1114112;",
                "&#xFFFFFFFF;",
                "&#99999999999;",
            )

        invalidReferences.forEach { raw ->
            assertEquals(raw, decodeHtmlEntities(raw))
        }
    }

    /** Verifies empty, non-numeric and signed numeric bodies are preserved. */
    @Test
    public fun `malformed numeric references are preserved`() {
        val malformedReferences = listOf("&#;", "&#x;", "&#abc;", "&#xZZ;", "&#12a;", "&#-1;", "&#x-1;")

        malformedReferences.forEach { raw ->
            assertEquals(raw, decodeHtmlEntities(raw))
        }
    }

    /** Verifies control characters and non-surrogate boundaries decode as implemented. */
    @Test
    public fun `control and boundary code points decode`() {
        assertEquals("\u0001", decodeHtmlEntities("&#1;"))
        assertEquals("\t", decodeHtmlEntities("&#9;"))
        assertEquals("\u001F", decodeHtmlEntities("&#x1F;"))
        assertEquals("\u007F", decodeHtmlEntities("&#x7F;"))
        assertEquals("\uE000", decodeHtmlEntities("&#xE000;"))
    }

    /** Verifies an entity body of twelve characters decodes while thirteen is preserved. */
    @Test
    public fun `entity body length is bounded to twelve characters`() {
        assertEquals("A", decodeHtmlEntities(MAX_BODY_DECIMAL))
        assertEquals(TOO_LONG_BODY_DECIMAL, decodeHtmlEntities(TOO_LONG_BODY_DECIMAL))
    }

    /** Verifies numeric references decode when surrounded by plain text and entities. */
    @Test
    public fun `numeric references decode around text and named entities`() {
        assertEquals("Price: $5 & €10", decodeHtmlEntities("Price: &#36;5 &amp; &#x20AC;10"))
    }
}
