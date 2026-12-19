package com.onlasdan.nox.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

private val PLACEHOLDER_REGEX = Regex("%(?:\\d+\\$)?[sd%]")

/**
 * Verifies that the default (Indonesian) and English resource files stay in sync.
 */
public class StringResourceParityTest {
    /** A parsed resource directory with its strings and plurals. */
    private data class ResourceSet(
        /** The string resources keyed by name. */
        val strings: Map<String, String>,
        /** The plural resources keyed by name, then quantity. */
        val plurals: Map<String, Map<String, String>>,
    )

    /** Verifies the same string and plural names exist in default and English resources. */
    @Test
    public fun `string and plural keys match between locales`() {
        val default = loadResources(directory = resDirectory().resolve("values"))
        val english = loadResources(directory = resDirectory().resolve("values-en"))

        assertTrue("expected default string resources", default.strings.isNotEmpty())
        assertTrue("expected English string resources", english.strings.isNotEmpty())
        assertEquals(default.strings.keys, english.strings.keys)
        assertEquals(default.plurals.keys, english.plurals.keys)
    }

    /** Verifies every plural keeps the same quantities in default and English resources. */
    @Test
    public fun `plural quantities match between locales`() {
        val default = loadResources(directory = resDirectory().resolve("values"))
        val english = loadResources(directory = resDirectory().resolve("values-en"))

        default.plurals.forEach { (name, quantities) ->
            assertEquals(
                "quantities of plural $name",
                quantities.keys.toSet(),
                english.plurals[name]?.keys?.toSet(),
            )
        }
    }

    /** Verifies every string keeps the same format placeholders in both locales. */
    @Test
    public fun `string placeholders match between locales`() {
        val default = loadResources(directory = resDirectory().resolve("values"))
        val english = loadResources(directory = resDirectory().resolve("values-en"))

        default.strings.forEach { (name, value) ->
            assertEquals(
                "placeholders of string $name",
                placeholders(value),
                placeholders(english.strings[name].orEmpty()),
            )
        }
    }

    /** Verifies every plural item keeps the same format placeholders in both locales. */
    @Test
    public fun `plural placeholders match between locales`() {
        val default = loadResources(directory = resDirectory().resolve("values"))
        val english = loadResources(directory = resDirectory().resolve("values-en"))

        default.plurals.forEach { (name, quantities) ->
            quantities.forEach { (quantity, value) ->
                assertEquals(
                    "placeholders of plural $name/$quantity",
                    placeholders(value),
                    placeholders(english.plurals[name]?.get(quantity).orEmpty()),
                )
            }
        }
    }

    /** Locates the app resource directory from either the app module or the repository root. */
    private fun resDirectory(): File {
        val candidates =
            listOf(
                File("app/src/main/res"),
                File("src/main/res"),
                File("../app/src/main/res"),
            )
        return candidates.firstOrNull { candidate -> File(candidate, "values/strings.xml").isFile }
            ?: error("Unable to locate app/src/main/res from ${File(".").absolutePath}")
    }

    /** Reads every strings*.xml file in [directory] into string and plural maps. */
    private fun loadResources(directory: File): ResourceSet {
        val strings = linkedMapOf<String, String>()
        val plurals = linkedMapOf<String, Map<String, String>>()
        val files =
            directory
                .listFiles { file -> file.isFile && file.name.startsWith("strings") && file.name.endsWith(".xml") }
                ?.sortedBy { file -> file.name }
                .orEmpty()

        files.forEach { file -> readResourceFile(file = file, strings = strings, plurals = plurals) }
        return ResourceSet(strings = strings, plurals = plurals)
    }

    /** Adds the string and plural entries of one resource file to [strings] and [plurals]. */
    private fun readResourceFile(
        file: File,
        strings: MutableMap<String, String>,
        plurals: MutableMap<String, Map<String, String>>,
    ) {
        val root =
            DocumentBuilderFactory
                .newInstance()
                .newDocumentBuilder()
                .parse(file)
                .documentElement
        val stringNodes = root.getElementsByTagName("string")
        for (index in 0 until stringNodes.length) {
            val element = stringNodes.item(index) as Element
            strings[element.getAttribute("name")] = element.textContent
        }
        val pluralNodes = root.getElementsByTagName("plurals")
        for (index in 0 until pluralNodes.length) {
            val element = pluralNodes.item(index) as Element
            plurals[element.getAttribute("name")] =
                readPluralItems(element = element, name = element.getAttribute("name"))
        }
    }

    /** Reads the quantity to text mapping of one plural element. */
    private fun readPluralItems(element: Element, name: String): Map<String, String> {
        val items = element.getElementsByTagName("item")
        val quantities = linkedMapOf<String, String>()
        for (index in 0 until items.length) {
            val item = items.item(index) as Element
            val quantity = item.getAttribute("quantity")
            quantities[quantity] = item.textContent
        }
        return quantities.also { assertTrue("plural $name has no items", it.isNotEmpty()) }
    }

    /** Returns the sorted format placeholders contained in [text]. */
    private fun placeholders(text: String): List<String> =
        PLACEHOLDER_REGEX
            .findAll(text)
            .map { match -> match.value }
            .sorted()
            .toList()
}
