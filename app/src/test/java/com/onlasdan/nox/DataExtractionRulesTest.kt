package com.onlasdan.nox

import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Verifies `data_extraction_rules.xml` excludes every storage domain the
 * platform walks, in both the cloud-backup and device-transfer sections.
 * Excluding only `root` does not cover `file`, `database`, `sharedpref` or
 * `external`, because the platform processes each domain separately.
 *
 * The domain list matches AOSP `FullBackup.getDirectoryForCriteriaDomain`:
 * there is no `device_external` domain, so it must not be added.
 */
public class DataExtractionRulesTest {
    private companion object {
        private const val RULES_FILE_NAME = "data_extraction_rules.xml"
        private const val WHOLE_TREE_PATH = "."

        private val SECTIONS = listOf("cloud-backup", "device-transfer")

        private val SUPPORTED_DOMAINS =
            setOf(
                "root",
                "file",
                "database",
                "sharedpref",
                "external",
                "device_root",
                "device_file",
                "device_database",
                "device_sharedpref",
            )
    }

    /** Parses the production XML resource located from the app module or repository root. */
    private fun parseRules(): Element {
        val factory = DocumentBuilderFactory.newInstance()
        factory.isNamespaceAware = true
        return factory.newDocumentBuilder().parse(resolveRulesFile()).documentElement
    }

    /**
     * Resolves the XML from the current working directory, accepting both the app
     * module layout (`src/main/...`) and the repository-root layout (`app/src/main/...`).
     * Fails with every checked path when the resource is missing.
     */
    private fun resolveRulesFile(): File {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val candidates =
            listOf(
                workingDir.resolve("src/main/res/xml/$RULES_FILE_NAME"),
                workingDir.resolve("app/src/main/res/xml/$RULES_FILE_NAME"),
                workingDir.resolve("res/xml/$RULES_FILE_NAME"),
            )
        return checkNotNull(candidates.firstOrNull { candidate -> candidate.isFile }) {
            "$RULES_FILE_NAME not found. Checked: " +
                candidates.joinToString { candidate -> candidate.absolutePath }
        }
    }

    /** Returns the direct child section element with the given tag name. */
    private fun findSection(root: Element, name: String): Element? =
        (0 until root.childNodes.length)
            .map { index -> root.childNodes.item(index) }
            .filterIsInstance<Element>()
            .firstOrNull { element -> element.tagName == name }

    /** Maps every exclude domain in a section to its path, rejecting duplicates. */
    private fun excludePaths(section: Element): Map<String, String> {
        val excludes = section.getElementsByTagName("exclude")
        val paths = mutableMapOf<String, String>()
        for (index in 0 until excludes.length) {
            val exclude = excludes.item(index) as Element
            val domain = exclude.getAttribute("domain")
            val previous = paths.put(domain, exclude.getAttribute("path"))
            assertEquals("unexpected duplicate exclude domain $domain", null, previous)
        }
        return paths
    }

    /**
     * Both sections must exclude the whole tree for every supported domain,
     * including the device-protected variants used by direct transfers.
     */
    @Test
    public fun `both sections exclude path dot for every supported domain`() {
        val root = parseRules()
        assertEquals("data-extraction-rules", root.tagName)

        for (sectionName in SECTIONS) {
            val section = findSection(root, sectionName) ?: error("missing section $sectionName")
            val paths = excludePaths(section)
            assertEquals(
                "$sectionName must exclude exactly the supported domains",
                SUPPORTED_DOMAINS,
                paths.keys,
            )
            for (domain in SUPPORTED_DOMAINS) {
                assertEquals(
                    "$sectionName domain $domain must exclude the whole tree",
                    WHOLE_TREE_PATH,
                    paths.getValue(domain),
                )
            }
        }
    }
}
