package com.onlasdan.nox.data.repository

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val FOUR_ROWS = 4
private const val THREE_ROWS = 3

/** Tests four-column password row validation, trimming, failures and URL handling. */
public class PasswordCsvImporterRowsTest {
    /** Verifies rows shorter than three columns and blank rows are skipped. */
    @Test
    public fun `short and blank rows are skipped`() {
        runTest {
            val store = RecordingPasswordStore()
            val raw =
                "$PASSWORD_TEST_HEADER\n" +
                    "lonely\n" +
                    "one,two\n" +
                    ",,\n" +
                    ",,,\n" +
                    ",,,,\n" +
                    "Valid,https://valid.example,user,pass\n"

            val imported = PasswordCsvImporter(store).importPasswordsCsv(raw)

            assertEquals(1, imported)
            assertEquals("Valid", store.saved.single().title)
        }
    }

    /** Verifies columns beyond the fourth are ignored. */
    @Test
    public fun `rows with extra columns import only their first four fields`() {
        runTest {
            val store = RecordingPasswordStore()
            val raw =
                "$PASSWORD_TEST_HEADER\n" +
                    "Extra,https://extra.example,user,pass,ignored,fifth\n"

            val imported = PasswordCsvImporter(store).importPasswordsCsv(raw)

            assertEquals(1, imported)
            assertEquals(
                SavedPasswordInput(
                    title = "Extra",
                    url = "https://extra.example",
                    username = "user",
                    password = "pass",
                ),
                store.saved.single(),
            )
        }
    }

    /** Verifies a four-column row needs a URL and either a username or password. */
    @Test
    public fun `four column rows require url and one credential`() {
        runTest {
            val store = RecordingPasswordStore()
            val raw =
                "$PASSWORD_TEST_HEADER\n" +
                    "NoUrl,,user,pass\n" +
                    "NoCreds,https://nocreds.example,,\n" +
                    "UserOnly,https://user-only.example,user,\n" +
                    "PassOnly,https://pass-only.example,,pass\n" +
                    ",https://blank-title.example,user,pass\n"

            val imported = PasswordCsvImporter(store).importPasswordsCsv(raw)

            assertEquals(THREE_ROWS, imported)
            assertEquals(listOf("UserOnly", "PassOnly", ""), store.saved.map { it.title })
            assertEquals("", store.saved[0].password)
            assertEquals("", store.saved[1].username)
        }
    }

    /** Verifies the first three columns are trimmed while password whitespace is kept. */
    @Test
    public fun `four column rows trim first three fields and keep password whitespace`() {
        runTest {
            val store = RecordingPasswordStore()
            val raw =
                "$PASSWORD_TEST_HEADER\n" +
                    "  My Title  ,  https://trim.example  ,  alice  ,  secret with spaces  \n"

            val imported = PasswordCsvImporter(store).importPasswordsCsv(raw)

            assertEquals(1, imported)
            assertEquals(
                SavedPasswordInput(
                    title = "My Title",
                    url = "https://trim.example",
                    username = "alice",
                    password = "  secret with spaces  ",
                ),
                store.saved.single(),
            )
        }
    }

    /** Verifies a failed password save is attempted but not counted as imported. */
    @Test
    public fun `failed password save is not counted`() {
        runTest {
            val store = RecordingPasswordStore(saveResult = Result.failure(IllegalStateException("disk full")))
            val raw = "$PASSWORD_TEST_HEADER\nBank,https://bank.example,alice,secret\n"

            val imported = PasswordCsvImporter(store).importPasswordsCsv(raw)

            assertEquals(0, imported)
            assertEquals("Bank", store.saved.single().title)
        }
    }

    /** Verifies dangerous schemes and invalid URLs are forwarded unchanged to the store. */
    @Test
    public fun `dangerous and invalid urls are forwarded unchanged`() {
        runTest {
            val store = RecordingPasswordStore()
            val raw =
                "$PASSWORD_TEST_HEADER\n" +
                    "JavaScript,javascript:alert(1),user,pass\n" +
                    "Data,\"data:text/html;base64,AAAA\",user,pass\n" +
                    "File,file:///etc/passwd,user,pass\n" +
                    "NotAUrl,not a url,user,pass\n"

            val imported = PasswordCsvImporter(store).importPasswordsCsv(raw)

            assertEquals(FOUR_ROWS, imported)
            assertEquals(
                listOf(
                    "javascript:alert(1)",
                    "data:text/html;base64,AAAA",
                    "file:///etc/passwd",
                    "not a url",
                ),
                store.saved.map { it.url },
            )
            assertTrue(store.saved.all { it.password == "pass" })
        }
    }
}
