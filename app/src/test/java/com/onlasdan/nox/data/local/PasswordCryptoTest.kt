package com.onlasdan.nox.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val CORRUPT_PAYLOAD = "enc_v1:AAAAAAAAAAAAAAAA:AAAAAAAAAAAAAAAA"
private const val INVALID_BASE64_PAYLOAD = "enc_v1:not-base64:not-base64"
private const val LEGACY_PLAIN = "plain-password"

/**
 * Tests the pure input validation paths of [PasswordCrypto].
 *
 * The AndroidKeyStore-backed AES-GCM round trip needs a real device Keystore
 * provider, which Robolectric does not supply; those tests cover the empty
 * short circuit, legacy prefix rejection and malformed payload handling.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class PasswordCryptoTest {
    /** Verifies an empty password encrypts successfully to an empty string. */
    @Test
    public fun `empty plaintext encrypts to success empty string`() {
        val result = PasswordCrypto.encrypt("")

        assertTrue(result.isSuccess)
        assertEquals("", result.getOrThrow())
    }

    /** Verifies empty, legacy plaintext and unknown prefixes decrypt to empty. */
    @Test
    public fun `empty legacy and unknown prefixes decrypt to empty`() {
        assertEquals("", PasswordCrypto.decrypt(""))
        assertEquals("", PasswordCrypto.decrypt(LEGACY_PLAIN))
        assertEquals("", PasswordCrypto.decrypt("enc_v0:AAAA:BBBB"))
        assertEquals("", PasswordCrypto.decrypt("enc_v1"))
        assertEquals("", PasswordCrypto.decrypt(" ${LEGACY_PLAIN}"))
    }

    /** Verifies a prefixed payload without two colon-separated parts is rejected. */
    @Test
    public fun `payload without two parts is rejected`() {
        assertEquals("", PasswordCrypto.decrypt("enc_v1:"))
        assertEquals("", PasswordCrypto.decrypt("enc_v1:onlyiv"))
    }

    /** Verifies corrupt, non-base64 and extra-separator payloads fail closed. */
    @Test
    public fun `corrupt payloads fail closed`() {
        assertEquals("", PasswordCrypto.decrypt(CORRUPT_PAYLOAD))
        assertEquals("", PasswordCrypto.decrypt(INVALID_BASE64_PAYLOAD))
        assertEquals("", PasswordCrypto.decrypt("enc_v1:AAAA:BBBB:CCCC"))
    }
}
