package com.onlasdan.nox.data.local

import org.bouncycastle.crypto.generators.MLDSAKeyPairGenerator
import org.bouncycastle.crypto.params.MLDSAKeyGenerationParameters
import org.bouncycastle.crypto.params.MLDSAParameters
import org.bouncycastle.crypto.params.MLDSAPrivateKeyParameters
import org.bouncycastle.crypto.params.MLDSAPublicKeyParameters
import org.bouncycastle.crypto.signers.MLDSASigner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.security.SecureRandom
import java.util.Base64

/**
 * Regression tests for the PQE envelope: current envelopes hide their
 * freshness metadata inside the GCM ciphertext, legacy v1 and v2 envelopes
 * still decrypt, and a swapped ML-DSA keypair cannot be used to re-sign metadata.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class BackupCryptoTest {
    private companion object {
        private const val PASSPHRASE = "correct horse battery staple"
        private const val DEVICE_A = "device-a"
        private const val ATTACKER_DEVICE = "attacker-device"
        private const val ENVELOPE_COUNTER = 9L
        private const val CREATED_AT = "2026-01-03T04:05:06Z"
        private const val PAYLOAD = "{\"app\":\"Nox\",\"version\":1}"
        private const val PARSE_ERROR = "envelope must parse"
    }

    /**
     * Verifies current envelopes no longer expose device id, counter or
     * creation time outside the authenticated ciphertext and still round-trip.
     */
    @Test
    public fun `current envelope seals freshness metadata inside ciphertext`() {
        val encrypted =
            BackupCrypto.encrypt(
                plainJson = PAYLOAD,
                passphrase = PASSPHRASE,
                deviceId = DEVICE_A,
                counter = ENVELOPE_COUNTER,
                createdAt = CREATED_AT,
            )
        val raw = encrypted.getOrThrow()
        val fields = parseEnvelopeJson(raw.trim())?.fields ?: error(PARSE_ERROR)
        assertNull(fields["deviceId"])
        assertNull(fields["counter"])
        assertNull(fields["createdAt"])
        assertFalse(raw.contains(DEVICE_A))
        assertFalse(raw.contains(CREATED_AT))

        val decrypted = BackupCrypto.decrypt(raw, PASSPHRASE).getOrThrow()
        assertEquals(PAYLOAD, decrypted.payload)
        assertFalse(decrypted.isLegacy)
        assertEquals(DEVICE_A, decrypted.deviceId)
        assertEquals(ENVELOPE_COUNTER, decrypted.counter)
        assertEquals(CREATED_AT, decrypted.createdAt)
    }

    /**
     * Verifies a v2 envelope written before this change still decrypts and
     * keeps exposing its outer freshness metadata.
     */
    @Test
    public fun `legacy v2 envelope still decrypts with its metadata`() {
        val encrypted =
            BackupCrypto.decrypt(
                LegacyBackupFixture.envelope,
                LegacyBackupFixture.passphrase,
            )
        val decrypted = encrypted.getOrThrow()
        assertEquals(LegacyBackupFixture.payload, decrypted.payload)
        assertFalse(decrypted.isLegacy)
        assertEquals(LegacyBackupFixture.deviceId, decrypted.deviceId)
        assertEquals(LegacyBackupFixture.counter, decrypted.counter)
        assertEquals(LegacyBackupFixture.createdAt, decrypted.createdAt)
    }

    /**
     * Verifies a v1 envelope written before the metadata fields still
     * classifies as an envelope, decrypts, and reports no freshness metadata.
     */
    @Test
    public fun `legacy v1 envelope is classified and decrypts as legacy`() {
        val classified = BackupCrypto.classify(LegacyBackupFixture.legacyV1Envelope)
        assertEquals(EnvelopeClass.ENVELOPE, classified)
        val decrypted =
            BackupCrypto
                .decrypt(
                    LegacyBackupFixture.legacyV1Envelope,
                    LegacyBackupFixture.passphrase,
                ).getOrThrow()
        assertEquals(LegacyBackupFixture.legacyV1Payload, decrypted.payload)
        assertTrue(decrypted.isLegacy)
        assertEquals("", decrypted.deviceId)
        assertEquals(0L, decrypted.counter)
        assertEquals("", decrypted.createdAt)
    }

    /**
     * Verifies changing ciphertext inside a v1 envelope still breaks the
     * legacy signature and is reported as tampering.
     */
    @Test
    public fun `rewriting a legacy v1 envelope is rejected`() {
        val original = LegacyBackupFixture.legacyV1Envelope
        val fields = parseEnvelopeJson(original)?.fields ?: error(PARSE_ERROR)
        val data = (fields["data"] as EnvelopeJsonString).value
        val tampered =
            original.replace(
                "\"data\":\"$data\"",
                "\"data\":\"${flipFirstCharacter(data)}\"",
            )
        assertTrue("fixture must contain the data field", tampered != original)
        assertDecryptFailsWith(BackupCryptoError.E_TAMPERED, tampered, LegacyBackupFixture.passphrase)
    }

    /** Verifies a v1 envelope with the wrong passphrase reports E_WRONG_PASSPHRASE. */
    @Test
    public fun `legacy v1 wrong passphrase is rejected as wrong passphrase`() {
        assertDecryptFailsWith(
            BackupCryptoError.E_WRONG_PASSPHRASE,
            LegacyBackupFixture.legacyV1Envelope,
            "wrong horse battery staple",
        )
    }

    /**
     * Verifies changing v2 metadata without the wrapped signing key breaks
     * the signature and is reported as tampering.
     */
    @Test
    public fun `rewriting metadata of a legacy v2 envelope is rejected`() {
        val original = LegacyBackupFixture.envelope
        val tampered =
            original.replace(
                "\"deviceId\":\"${LegacyBackupFixture.deviceId}\"",
                "\"deviceId\":\"$ATTACKER_DEVICE\"",
            )
        assertTrue("fixture must contain the device id", tampered != original)
        assertDecryptFailsWith(BackupCryptoError.E_TAMPERED, tampered, PASSPHRASE)
    }

    /**
     * Reproduces the P1 attack: replace the envelope mldsaPub with a fresh
     * ML-DSA-65 keypair and re-sign the altered v2 metadata. The wrapped
     * private key still derives the original public key, so decryption must
     * reject the envelope instead of trusting the attacker's signature.
     */
    @Test
    public fun `swapping the ML-DSA keypair and re-signing is rejected`() {
        val attacked =
            resignWithAttackerKey(LegacyBackupFixture.envelope) { fields ->
                fields["deviceId"] = EnvelopeJsonString(ATTACKER_DEVICE)
                fields["counter"] = EnvelopeJsonNumber(1L)
            }
        assertDecryptFailsWith(BackupCryptoError.E_TAMPERED, attacked, PASSPHRASE)
    }

    /**
     * Verifies the same key-substitution attack is rejected for a current v3
     * envelope too.
     */
    @Test
    public fun `swapping the ML-DSA keypair on a current envelope is rejected`() {
        val encrypted =
            BackupCrypto.encrypt(
                plainJson = "{}",
                passphrase = PASSPHRASE,
                deviceId = DEVICE_A,
                counter = 1L,
                createdAt = CREATED_AT,
            )
        val valid = encrypted.getOrThrow()
        val attacked = resignWithAttackerKey(valid) { }
        assertDecryptFailsWith(BackupCryptoError.E_TAMPERED, attacked, PASSPHRASE)
    }

    /** Verifies a wrong passphrase still reports E_WRONG_PASSPHRASE. */
    @Test
    public fun `wrong passphrase is still reported as such`() {
        val encrypted =
            BackupCrypto.encrypt(
                plainJson = "{}",
                passphrase = PASSPHRASE,
                deviceId = DEVICE_A,
                counter = 1L,
                createdAt = CREATED_AT,
            )
        val valid = encrypted.getOrThrow()
        assertDecryptFailsWith(
            BackupCryptoError.E_WRONG_PASSPHRASE,
            valid,
            "wrong horse battery staple",
        )
    }

    /** Flips the first base64 character while keeping the value decodable. */
    private fun flipFirstCharacter(value: String): String {
        val replacement =
            if (value.first() == 'A') {
                "B"
            } else {
                "A"
            }
        return replacement + value.drop(1)
    }

    /**
     * Replaces mldsaPub with an attacker keypair, applies [mutate] and signs
     * the canonical envelope with the attacker key. The returned signature is
     * verified in the test setup so the rejection really exercises the
     * private/public consistency check.
     */
    private fun resignWithAttackerKey(
        envelope: String,
        mutate: (MutableMap<String, EnvelopeJsonValue>) -> Unit,
    ): String {
        val fields = parseEnvelopeJson(envelope)?.fields ?: error(PARSE_ERROR)
        val unsigned = fields.toMutableMap()
        unsigned.remove("signature")
        mutate(unsigned)
        val random = SecureRandom()
        val generator = MLDSAKeyPairGenerator()
        generator.init(MLDSAKeyGenerationParameters(random, MLDSAParameters.ml_dsa_65))
        val attackerPair = generator.generateKeyPair()
        val attackerPrivate = attackerPair.private as MLDSAPrivateKeyParameters
        val attackerPublic = attackerPair.public as MLDSAPublicKeyParameters
        unsigned["mldsaPub"] =
            EnvelopeJsonString(Base64.getEncoder().encodeToString(attackerPublic.encoded))
        val message = canonicalEnvelopeJson(unsigned).toByteArray(Charsets.UTF_8)
        val signer = MLDSASigner()
        signer.init(true, attackerPrivate)
        signer.update(message, 0, message.size)
        val signature = Base64.getEncoder().encodeToString(signer.generateSignature())
        val attacked =
            canonicalEnvelopeJson(unsigned + ("signature" to EnvelopeJsonString(signature)))
        assertAttackerSignatureVerifies(attacked)
        return attacked
    }

    /** Fails the test setup if the attacker signature it built is not valid. */
    private fun assertAttackerSignatureVerifies(envelope: String) {
        val fields = parseEnvelopeJson(envelope)?.fields ?: error("attacked envelope must parse")
        val publicKey =
            MLDSAPublicKeyParameters(
                MLDSAParameters.ml_dsa_65,
                Base64.getDecoder().decode((fields["mldsaPub"] as EnvelopeJsonString).value),
            )
        val signature = Base64.getDecoder().decode((fields["signature"] as EnvelopeJsonString).value)
        val message = canonicalEnvelopeJson(fields - "signature").toByteArray(Charsets.UTF_8)
        val verifier = MLDSASigner()
        verifier.init(false, publicKey)
        verifier.update(message, 0, message.size)
        assertTrue(verifier.verifySignature(signature))
    }

    /** Asserts that decrypting the envelope fails with [expected]. */
    private fun assertDecryptFailsWith(
        expected: BackupCryptoError,
        envelope: String,
        passphrase: String,
    ) {
        val result = BackupCrypto.decrypt(envelope, passphrase)
        assertTrue("decrypt must fail", result.isFailure)
        val failure = result.exceptionOrNull()
        val cryptoFailure = failure as? BackupCryptoException
        assertTrue("expected BackupCryptoException, got $failure", cryptoFailure != null)
        assertEquals(expected, cryptoFailure?.error)
    }
}
