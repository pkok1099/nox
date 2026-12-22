package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private const val SECRET_TOKEN = "s3cr3t-token-9f3a"
private const val SECRET_PASSWORD = "hunter2-fake-pass"
private const val SECRET_PASSPHRASE = "correct horse fake staple"
private const val SECRET_USER = "alice"
private const val SERVER_URL = "https://$SECRET_USER:$SECRET_PASSWORD@dav.invalid/backup.json?token=$SECRET_TOKEN"
private const val AUTH_HEADER = "Basic YWxpY2U6aHVudGVyMg=="
private const val SECRET_PATH = "/data/user/0/com.onlasdan.nox/files/backups/full.json"
private const val RAW_BODY =
    """{"savedPasswords":[{"encryptedPassword":"enc_v1:$SECRET_TOKEN","password":"$SECRET_PASSWORD"}]}"""
private const val RAW_INPUT = """{"bookmarks":[{"url":"$SERVER_URL"}],"savedPasswords":[]}"""
private const val REDACTED = "[redacted]"
private const val FAILURE_DETAIL =
    "failed $SERVER_URL Authorization: $AUTH_HEADER password=$SECRET_PASSWORD " +
        "passphrase=$SECRET_PASSPHRASE file=$SECRET_PATH JSON input: $RAW_BODY"
private const val JSON_SNIPPET =
    "Unexpected JSON token at offset 0: bad value. JSON input: $RAW_BODY"

/** Tests secret redaction on the backup and WebDAV diagnostic paths. */
public class BackupRedactionTest {
    /** Clears the shared diagnostics buffer before every test. */
    @Before
    public fun clearDiagnostics() {
        NoxErrorDiagnostics.clear()
    }

    /** Verifies URLs, credentials, headers, secrets and paths are replaced. */
    @Test
    public fun `detail redacts url auth secrets and file paths`() {
        val detail = redactBackupDetail(FAILURE_DETAIL)

        assertNotNull(detail)
        assertFalse(detail.orEmpty().contains(SECRET_TOKEN))
        assertFalse(detail.orEmpty().contains(SECRET_PASSWORD))
        assertFalse(detail.orEmpty().contains(SECRET_PASSPHRASE))
        assertFalse(detail.orEmpty().contains(SECRET_USER))
        assertFalse(detail.orEmpty().contains(SERVER_URL))
        assertFalse(detail.orEmpty().contains(AUTH_HEADER))
        assertFalse(detail.orEmpty().contains(SECRET_PATH))
        assertFalse(detail.orEmpty().contains(RAW_BODY))
        assertTrue(detail.orEmpty().contains(REDACTED))
        assertTrue(detail.orEmpty().isNotEmpty())
    }

    /** Verifies the serialization "JSON input" snippet never reaches the detail. */
    @Test
    public fun `serialization input snippet is removed`() {
        val detail = redactBackupDetail(JSON_SNIPPET)

        assertNotNull(detail)
        assertFalse(detail.orEmpty().contains(SECRET_TOKEN))
        assertFalse(detail.orEmpty().contains(RAW_BODY))
        assertFalse(detail.orEmpty().contains("enc_v1:"))
        assertTrue(detail.orEmpty().contains("JSON input"))
    }

    /** Verifies a mapped backup failure keeps its code but stores no secret. */
    @Test
    public fun `backup failure diagnostic stores redacted detail`() {
        recordBackupFailure(IllegalStateException(FAILURE_DETAIL))

        val entry = NoxErrorDiagnostics.snapshot().single()

        assertEquals("unknown", entry.code)
        assertFalse(entry.detail.contains(SECRET_TOKEN))
        assertFalse(entry.detail.contains(SECRET_PASSWORD))
        assertFalse(entry.detail.contains(SERVER_URL))
        assertFalse(entry.detail.contains(AUTH_HEADER))
        assertFalse(entry.detail.contains(SECRET_PATH))
        assertTrue(entry.detail.contains("IllegalStateException"))
    }

    /** Verifies prefixed and camelCase credential keys never leave their value. */
    @Test
    public fun `prefixed and camelcase secret keys are redacted`() {
        val assignments =
            listOf(
                "access_token" to "v1-access",
                "refresh_token" to "v2-refresh",
                "id_token" to "v3-id",
                "client_secret" to "v4-client-secret",
                "clientSecret" to "v5-clientSecret",
                "apiKey" to "v6-apiKey",
                "api_key" to "v7-api_key",
                "api-key" to "v8-api-key",
                "authToken" to "v9-authToken",
                "sessionToken" to "v10-sessionToken",
                "secretKey" to "v11-secretKey",
                "privateKey" to "v12-privateKey",
            )
        val detail = assignments.joinToString(separator = "\n") { (key, value) -> "$key=$value" }

        val redacted = redactBackupDetail(detail).orEmpty()

        assignments.forEach { (key, value) ->
            assertFalse("$key value survived", redacted.contains(value))
            assertTrue("$key assignment was not redacted", redacted.contains("$key=$REDACTED"))
        }
    }

    /** Verifies short and long Basic/Bearer credentials are both redacted. */
    @Test
    public fun `short and long basic bearer values are redacted`() {
        val shortBasic = "q1w"
        val shortBearer = "z9x"
        val detail = "failed Basic $shortBasic Bearer $shortBearer Bearer $SECRET_TOKEN"

        val redacted = redactBackupDetail(detail).orEmpty()

        assertFalse(redacted.contains(shortBasic))
        assertFalse(redacted.contains(shortBearer))
        assertFalse(redacted.contains(SECRET_TOKEN))
        assertTrue(redacted.contains("Basic $REDACTED"))
        assertTrue(redacted.contains("Bearer $REDACTED"))
    }

    /** Verifies ordinary prose mentioning a secret word is not redacted. */
    @Test
    public fun `ordinary token words without assignment are kept`() {
        val detail = "The token parser saw a secret without an assignment"

        assertEquals(detail, redactBackupDetail(detail))
    }

    /** Verifies prefixed secrets never reach a stored backup diagnostic. */
    @Test
    public fun `prefixed secret diagnostic stores redacted detail`() {
        val detail = "access_token=v1-access\nclientSecret=v5-clientSecret\nBearer z9x"

        recordBackupFailure(IllegalStateException(detail))

        val entry = NoxErrorDiagnostics.snapshot().single()
        assertFalse(entry.detail.contains("v1-access"))
        assertFalse(entry.detail.contains("v5-clientSecret"))
        assertFalse(entry.detail.contains("z9x"))
        assertTrue(entry.detail.contains("access_token=$REDACTED"))
        assertTrue(entry.detail.contains("clientSecret=$REDACTED"))
    }

    /** Verifies a parse failure over secret input records a safe diagnostic. */
    @Test
    public fun `import failure over secret input records no secret`(): Unit =
        runTest {
            val result =
                importFullBackupText(
                    readRaw = { RAW_INPUT },
                    importJson = { throw IllegalArgumentException("bad $SERVER_URL\nJSON input: $RAW_INPUT") },
                )

            assertEquals(FullBackupImportResult.Invalid, result)
            val entry = NoxErrorDiagnostics.snapshot().single()
            assertFalse(entry.detail.contains(SECRET_TOKEN))
            assertFalse(entry.detail.contains(SECRET_PASSWORD))
            assertFalse(entry.detail.contains(SERVER_URL))
            assertFalse(entry.detail.contains("https://"))
            assertTrue(entry.detail.contains("IllegalArgumentException"))
        }
}
