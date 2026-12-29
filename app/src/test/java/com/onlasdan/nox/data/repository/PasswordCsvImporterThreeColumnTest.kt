package com.onlasdan.nox.data.repository

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val TEST_USER = "alice"

/** Tests the legacy `url,username,password` password CSV column variant. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class PasswordCsvImporterThreeColumnTest {
    /** Verifies the three-column header is skipped and the URL host becomes the title. */
    @Test
    public fun `three column header is skipped and domain becomes title`() {
        runTest {
            val store = RecordingPasswordStore()
            val raw =
                "$PASSWORD_TEST_THREE_COL_HEADER\n" +
                    "https://www.example.com/path,$TEST_USER,secret\n"

            val imported = PasswordCsvImporter(store).importPasswordsCsv(raw)

            assertEquals(1, imported)
            assertEquals(
                SavedPasswordInput(
                    title = "example.com",
                    url = "https://www.example.com/path",
                    username = TEST_USER,
                    password = "secret",
                ),
                store.saved.single(),
            )
        }
    }

    /** Verifies headerless three-column rows derive titles from the URL host. */
    @Test
    public fun `headerless three column rows derive domain titles`() {
        runTest {
            val store = RecordingPasswordStore()
            val raw = "https://sub.example.org:8443/a,$TEST_USER,secret\n"

            val imported = PasswordCsvImporter(store).importPasswordsCsv(raw)

            assertEquals(1, imported)
            assertEquals("sub.example.org", store.saved.single().title)
        }
    }

    /** Verifies the URL and username are trimmed while password whitespace is kept. */
    @Test
    public fun `three column rows trim url and username but keep password`() {
        runTest {
            val store = RecordingPasswordStore()
            val raw =
                "$PASSWORD_TEST_THREE_COL_HEADER\n" +
                    "  https://trim.example  ,  $TEST_USER  ,  secret with spaces  \n"

            val imported = PasswordCsvImporter(store).importPasswordsCsv(raw)

            assertEquals(1, imported)
            assertEquals(
                SavedPasswordInput(
                    title = "trim.example",
                    url = "https://trim.example",
                    username = TEST_USER,
                    password = "  secret with spaces  ",
                ),
                store.saved.single(),
            )
        }
    }

    /** Verifies only a non-blank URL is required for a three-column row. */
    @Test
    public fun `three column rows need only a non blank url`() {
        runTest {
            val store = RecordingPasswordStore()
            val raw =
                "$PASSWORD_TEST_THREE_COL_HEADER\n" +
                    "https://solo.example,,\n" +
                    ",$TEST_USER,secret\n"

            val imported = PasswordCsvImporter(store).importPasswordsCsv(raw)

            assertEquals(1, imported)
            assertEquals(
                SavedPasswordInput(
                    title = "solo.example",
                    url = "https://solo.example",
                    username = "",
                    password = "",
                ),
                store.saved.single(),
            )
        }
    }

    /** Verifies the three-column path keeps leading apostrophes without guard removal. */
    @Test
    public fun `three column rows keep leading apostrophes untouched`() {
        runTest {
            val store = RecordingPasswordStore()
            val raw =
                "$PASSWORD_TEST_THREE_COL_HEADER\n" +
                    "https://guard.example,'alice,'=secret\n"

            val imported = PasswordCsvImporter(store).importPasswordsCsv(raw)

            assertEquals(1, imported)
            assertEquals("'alice", store.saved.single().username)
            assertEquals("'=secret", store.saved.single().password)
        }
    }

    /** Verifies opaque dangerous-scheme URLs import with their literal text as title. */
    @Test
    public fun `three column opaque urls keep literal title`() {
        runTest {
            val store = RecordingPasswordStore()
            val raw = "$PASSWORD_TEST_THREE_COL_HEADER\njavascript:alert(1),$TEST_USER,secret\n"

            val imported = PasswordCsvImporter(store).importPasswordsCsv(raw)

            assertEquals(1, imported)
            assertEquals(
                SavedPasswordInput(
                    title = "javascript:alert(1)",
                    url = "javascript:alert(1)",
                    username = TEST_USER,
                    password = "secret",
                ),
                store.saved.single(),
            )
        }
    }
}
