package com.onlasdan.nox.data.local

import android.util.Base64
import org.bouncycastle.crypto.AsymmetricCipherKeyPair
import org.bouncycastle.crypto.digests.SHA256Digest
import org.bouncycastle.crypto.generators.HKDFBytesGenerator
import org.bouncycastle.crypto.generators.MLDSAKeyPairGenerator
import org.bouncycastle.crypto.generators.MLKEMKeyPairGenerator
import org.bouncycastle.crypto.kems.MLKEMExtractor
import org.bouncycastle.crypto.kems.MLKEMGenerator
import org.bouncycastle.crypto.params.HKDFParameters
import org.bouncycastle.crypto.params.MLDSAKeyGenerationParameters
import org.bouncycastle.crypto.params.MLDSAParameters
import org.bouncycastle.crypto.params.MLDSAPrivateKeyParameters
import org.bouncycastle.crypto.params.MLDSAPublicKeyParameters
import org.bouncycastle.crypto.params.MLKEMKeyGenerationParameters
import org.bouncycastle.crypto.params.MLKEMParameters
import org.bouncycastle.crypto.params.MLKEMPrivateKeyParameters
import org.bouncycastle.crypto.params.MLKEMPublicKeyParameters
import org.bouncycastle.crypto.signers.MLDSASigner
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

private const val SUITE = "nox-pqe-v1.1:MLKEM768/MLDSA65/HKDF-SHA256/AESKW/AES-256-GCM"
private const val ENVELOPE_VERSION = 3L
private const val METADATA_OUTER_ENVELOPE_VERSION = 2L
private const val LEGACY_ENVELOPE_VERSION = 1L
private const val INNER_PAYLOAD_VERSION = 1L
private const val KDF_ID = "PBKDF2-HMAC-SHA256"
private const val PBKDF2_ITERATIONS = 600_000
private const val LEGACY_PBKDF2_ITERATIONS = 210_000
private const val MAX_PBKDF2_ITERATIONS = 5_000_000
private const val SALT_BYTES = 16
private const val KEK_BYTES = 32
private const val FILE_KEY_BYTES = 32
private const val GCM_NONCE_BYTES = 12
private const val GCM_TAG_BITS = 128
private const val DEVICE_ID_BYTES = 16
private const val MAX_ENVELOPE_CHARS = 32 * 1024 * 1024
private const val MIN_PASSPHRASE_CHARS = 8
private const val MIN_PASSPHRASE_WORDS = 4
private const val FILE_KEY_WRAP_INFO = "nox-backup-v1.1/file-key-wrap"
private const val LEGACY_FILE_KEY_WRAP_INFO = "nox-backup-v1/file-key-wrap"
private const val FIELD_DEVICE_ID = "deviceId"
private const val FIELD_COUNTER = "counter"
private const val FIELD_CREATED_AT = "createdAt"
private const val FIELD_MLDSA_PUB = "mldsaPub"
private const val INVALID_SIGNING_KEY_MESSAGE = "Kunci tanda tangan envelope tidak valid."
private const val INVALID_ENVELOPE_KEY_MESSAGE = "Kunci envelope tidak valid."
private const val PASSPHRASE_REJECTED_MESSAGE = "Passphrase tidak membuka backup."
private val SUPPORTED_ENVELOPE_VERSIONS =
    setOf(ENVELOPE_VERSION, METADATA_OUTER_ENVELOPE_VERSION, LEGACY_ENVELOPE_VERSION)

/** Why opening a backup envelope failed. */
public enum class BackupCryptoError {
    /** The signature verified but the passphrase did not unwrap the private keys. */
    E_WRONG_PASSPHRASE,

    /** The envelope is malformed, its signature does not verify, or its tag fails. */
    E_TAMPERED,

    /** The suite or KDF parameters are unknown or below the accepted floor. */
    E_UNKNOWN_SUITE,

    /** The envelope version is neither the current nor the legacy one. */
    E_UNKNOWN_VERSION,

    /** The body is above the size limit and was rejected before parsing. */
    E_TOO_LARGE,
}

/** A backup envelope failure carrying its [BackupCryptoError] code. */
public class BackupCryptoException(
    /** The error code. */
    public val error: BackupCryptoError,
    message: String,
) : Exception(message)

/** What a downloaded backup body is, before any decryption work. */
public enum class EnvelopeClass {
    /** Not a post-quantum envelope; a plaintext backup or something else. */
    NOT_ENVELOPE,

    /** A current or legacy post-quantum envelope. */
    ENVELOPE,

    /** Envelope-shaped, but with an envelope version this build does not read. */
    UNKNOWN_VERSION,

    /** Envelope-shaped and above the size limit. */
    TOO_LARGE,
}

/**
 * A decrypted backup payload. Legacy envelopes carry no freshness fields:
 * [deviceId] and [createdAt] are empty and [counter] is zero.
 */
public data class DecryptedBackup(
    /** The backup json payload. */
    public val payload: String,
    /** Whether the envelope was a legacy v1 envelope without identity fields. */
    public val isLegacy: Boolean,
    /** The opaque identifier of the device that wrote the backup. */
    public val deviceId: String,
    /** The writer's backup counter. */
    public val counter: Long,
    /** When the backup was written, ISO-8601 UTC. */
    public val createdAt: String,
)

/**
 * Post-quantum end-to-end encryption for backup payloads.
 *
 * Data is sealed with AES-256-GCM under a fresh random key per file, so a nonce
 * is never reused with the same key. The file key is wrapped with AES Key Wrap
 * (SP 800-38F) under a key derived with HKDF (SP 800-56C) from an ML-KEM-768
 * shared secret. A fresh ML-KEM-768 + ML-DSA-65 keypair is made per backup; the
 * private keys are wrapped with a passphrase-derived key (PBKDF2) and travel
 * inside the envelope, so a backup file plus the passphrase is a complete
 * restore and keeping a copy of any backup file offline is the offline
 * private-key backup. Current envelopes (v3) seal the freshness metadata
 * (device id, counter, creation time) inside the AES-256-GCM plaintext, so the
 * server only sees ciphertext and key material. Older v2 envelopes kept that
 * metadata beside the ciphertext; they are still read, and their metadata is
 * bound to the wrapped signing key below. The ML-DSA signature covers the
 * whole envelope in canonical form and the wrapped private key must derive the
 * public key the envelope carries, so a party without the passphrase cannot
 * swap the signing key or forge the freshness fields.
 */
public object BackupCrypto {
    /**
     * Classifies a downloaded body without decrypting it.
     * @param raw the raw text.
     */
    public fun classify(raw: String): EnvelopeClass {
        val trimmed = raw.trim()
        if (trimmed.length > MAX_ENVELOPE_CHARS) {
            return if (trimmed.startsWith("{")) EnvelopeClass.TOO_LARGE else EnvelopeClass.NOT_ENVELOPE
        }
        val fields = parseEnvelopeJson(trimmed)?.fields ?: return EnvelopeClass.NOT_ENVELOPE
        if (!hasEnvelopeShape(fields)) {
            return EnvelopeClass.NOT_ENVELOPE
        }
        val version = (fields["v"] as? EnvelopeJsonNumber)?.value ?: return EnvelopeClass.NOT_ENVELOPE
        return if (version in SUPPORTED_ENVELOPE_VERSIONS) {
            EnvelopeClass.ENVELOPE
        } else {
            EnvelopeClass.UNKNOWN_VERSION
        }
    }

    /**
     * Returns whether the passphrase meets the entropy floor: at least four
     * whitespace-separated words and at least eight characters.
     * @param passphrase the backup passphrase.
     */
    public fun isPassphraseStrongEnough(passphrase: String): Boolean {
        val words = passphrase.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
        return passphrase.length >= MIN_PASSPHRASE_CHARS && words >= MIN_PASSPHRASE_WORDS
    }

    /** Returns a fresh opaque device identifier for the freshness fields. */
    public fun newDeviceId(): String = b64(randomBytes(SecureRandom(), DEVICE_ID_BYTES))

    /**
     * Encrypts a backup payload with the passphrase.
     * @param plainJson the backup json.
     * @param passphrase the backup passphrase.
     * @param deviceId the opaque identifier of this device.
     * @param counter this device's backup counter for this envelope.
     * @param createdAt when the backup is written, ISO-8601 UTC.
     */
    public fun encrypt(
        plainJson: String,
        passphrase: String,
        deviceId: String,
        counter: Long,
        createdAt: String,
    ): Result<String> =
        runCatching {
            require(isPassphraseStrongEnough(passphrase)) {
                "Passphrase enkripsi minimal 4 kata dan 8 karakter."
            }
            require(deviceId.isNotBlank()) { "deviceId kosong." }
            val random = SecureRandom()
            val kemPair = generateKemPair(random)
            val dsaPair = generateDsaPair(random)
            val innerPlaintext =
                canonicalEnvelopeJson(
                    mapOf(
                        "v" to EnvelopeJsonNumber(INNER_PAYLOAD_VERSION),
                        FIELD_DEVICE_ID to EnvelopeJsonString(deviceId),
                        FIELD_COUNTER to EnvelopeJsonNumber(counter),
                        FIELD_CREATED_AT to EnvelopeJsonString(createdAt),
                        "payload" to EnvelopeJsonString(plainJson),
                    ),
                )
            val fields = sealedFields(innerPlaintext, passphrase, random, kemPair, dsaPair)
            val unsigned = fields + currentEnvelopeFields()
            val signature = dsaSign(dsaPair.private as MLDSAPrivateKeyParameters, canonicalBytes(unsigned))
            canonicalEnvelopeJson(unsigned + ("signature" to EnvelopeJsonString(b64(signature))))
        }

    /**
     * Decrypts a post-quantum backup envelope with the passphrase. Failures
     * carry a [BackupCryptoError] in a [BackupCryptoException].
     * @param envelopeJsonText the envelope json.
     * @param passphrase the backup passphrase.
     */
    public fun decrypt(envelopeJsonText: String, passphrase: String): Result<DecryptedBackup> =
        runCatching {
            val trimmed = envelopeJsonText.trim()
            if (trimmed.length > MAX_ENVELOPE_CHARS) {
                fail(BackupCryptoError.E_TOO_LARGE, "Backup melebihi batas ukuran.")
            }
            val fields =
                parseEnvelopeJson(trimmed)?.fields
                    ?: fail(BackupCryptoError.E_TAMPERED, "Format envelope tidak valid.")
            decryptByVersion(fields, passphrase)
        }

    private fun decryptByVersion(fields: Map<String, EnvelopeJsonValue>, passphrase: String): DecryptedBackup =
        when ((fields["v"] as? EnvelopeJsonNumber)?.value) {
            ENVELOPE_VERSION -> decryptCurrent(fields, passphrase)
            METADATA_OUTER_ENVELOPE_VERSION -> decryptMetadataOuter(fields, passphrase)
            LEGACY_ENVELOPE_VERSION -> decryptLegacy(fields, passphrase)
            null -> fail(BackupCryptoError.E_TAMPERED, "Format envelope tidak valid.")
            else -> fail(BackupCryptoError.E_UNKNOWN_VERSION, "Versi envelope tidak dikenal.")
        }

    private fun currentEnvelopeFields(): Map<String, EnvelopeJsonValue> =
        mapOf(
            "v" to EnvelopeJsonNumber(ENVELOPE_VERSION),
            "suite" to EnvelopeJsonString(SUITE),
            "kdfParams" to kdfParamsValue(),
        )

    private fun sealedFields(
        plainJson: String,
        passphrase: String,
        random: SecureRandom,
        kemPair: AsymmetricCipherKeyPair,
        dsaPair: AsymmetricCipherKeyPair,
    ): Map<String, EnvelopeJsonValue> {
        val kemPub = kemPair.public as MLKEMPublicKeyParameters
        val kemPriv = kemPair.private as MLKEMPrivateKeyParameters
        val dsaPriv = dsaPair.private as MLDSAPrivateKeyParameters
        val dsaPub = dsaPair.public as MLDSAPublicKeyParameters
        val kdfSalt = randomBytes(random, SALT_BYTES)
        val kekPriv = pbkdf2(passphrase, kdfSalt, PBKDF2_ITERATIONS)
        val fileKey = randomBytes(random, FILE_KEY_BYTES)
        val nonce = randomBytes(random, GCM_NONCE_BYTES)
        val data = aesGcmEncrypt(fileKey, nonce, plainJson.toByteArray(Charsets.UTF_8))
        val encapsulated = MLKEMGenerator(random).generateEncapsulated(kemPub)
        val wrapKey = hkdf(encapsulated.secret, FILE_KEY_WRAP_INFO.toByteArray(Charsets.UTF_8))
        return mapOf(
            "kdfSalt" to EnvelopeJsonString(b64(kdfSalt)),
            "wrappedMlkemPriv" to EnvelopeJsonString(b64(aesWrap(kekPriv, kemPriv.encoded))),
            "wrappedMldsaPriv" to EnvelopeJsonString(b64(aesWrap(kekPriv, dsaPriv.encoded))),
            "mlkemPub" to EnvelopeJsonString(b64(kemPub.encoded)),
            FIELD_MLDSA_PUB to EnvelopeJsonString(b64(dsaPub.encoded)),
            "kemCt" to EnvelopeJsonString(b64(encapsulated.encapsulation)),
            "wrappedFileKey" to EnvelopeJsonString(b64(aesWrap(wrapKey, fileKey))),
            "nonce" to EnvelopeJsonString(b64(nonce)),
            "data" to EnvelopeJsonString(b64(data)),
        )
    }

    private fun decryptCurrent(fields: Map<String, EnvelopeJsonValue>, passphrase: String): DecryptedBackup {
        val payload = openCurrentPayload(fields, passphrase)
        val innerFields =
            parseEnvelopeJson(payload)?.fields
                ?: fail(BackupCryptoError.E_TAMPERED, "Format payload backup tidak valid.")
        if ((innerFields["v"] as? EnvelopeJsonNumber)?.value != INNER_PAYLOAD_VERSION) {
            fail(BackupCryptoError.E_TAMPERED, "Format payload backup tidak valid.")
        }
        return DecryptedBackup(
            payload = stringField(innerFields, "payload"),
            isLegacy = false,
            deviceId = stringField(innerFields, FIELD_DEVICE_ID),
            counter = numberField(innerFields, FIELD_COUNTER),
            createdAt = stringField(innerFields, FIELD_CREATED_AT),
        )
    }

    private fun decryptMetadataOuter(fields: Map<String, EnvelopeJsonValue>, passphrase: String): DecryptedBackup {
        val payload = openCurrentPayload(fields, passphrase)
        return DecryptedBackup(
            payload = payload,
            isLegacy = false,
            deviceId = stringField(fields, FIELD_DEVICE_ID),
            counter = numberField(fields, FIELD_COUNTER),
            createdAt = stringField(fields, FIELD_CREATED_AT),
        )
    }

    private fun openCurrentPayload(fields: Map<String, EnvelopeJsonValue>, passphrase: String): String {
        val iterations = validatedIterations(fields)
        val kdfSalt = decodedField(fields, "kdfSalt")
        if (kdfSalt.size != SALT_BYTES) {
            fail(BackupCryptoError.E_TAMPERED, "Salt envelope tidak valid.")
        }
        verifyEnvelopeSignature(fields)
        val keys = unwrapPrivateKeys(fields, passphrase, kdfSalt, iterations)
        verifyDsaKeyMatchesEnvelope(fields, keys.dsa)
        return openPayload(fields, keys.kem, FILE_KEY_WRAP_INFO)
    }

    private fun decryptLegacy(fields: Map<String, EnvelopeJsonValue>, passphrase: String): DecryptedBackup {
        val kemCt = decodedField(fields, "kemCt")
        val wrappedFileKey = decodedField(fields, "wrappedFileKey")
        val nonce = decodedField(fields, "nonce")
        val data = decodedField(fields, "data")
        val signature = decodedField(fields, "signature")
        val dsaPub = dsaPublicKey(fields)
        val signed = legacySignedBytes(kemCt, wrappedFileKey, nonce, data)
        if (!verifyOrTampered(dsaPub, signed, signature)) {
            fail(BackupCryptoError.E_TAMPERED, "Tanda tangan backup tidak valid.")
        }
        val kdfSalt = decodedField(fields, "kdfSalt")
        val keys = unwrapPrivateKeys(fields, passphrase, kdfSalt, LEGACY_PBKDF2_ITERATIONS)
        verifyDsaKeyMatchesEnvelope(fields, keys.dsa)
        val payload = openPayload(fields, keys.kem, LEGACY_FILE_KEY_WRAP_INFO)
        return DecryptedBackup(payload = payload, isLegacy = true, deviceId = "", counter = 0L, createdAt = "")
    }

    private fun validatedIterations(fields: Map<String, EnvelopeJsonValue>): Int {
        if ((fields["suite"] as? EnvelopeJsonString)?.value != SUITE) {
            fail(BackupCryptoError.E_UNKNOWN_SUITE, "Suite enkripsi backup tidak dikenal.")
        }
        val params =
            (fields["kdfParams"] as? EnvelopeJsonObject)?.fields
                ?: fail(BackupCryptoError.E_UNKNOWN_SUITE, "Parameter KDF backup tidak dikenal.")
        val iterations = (params["iterations"] as? EnvelopeJsonNumber)?.value
        val accepted =
            (params["kdf"] as? EnvelopeJsonString)?.value == KDF_ID &&
                (params["saltLen"] as? EnvelopeJsonNumber)?.value == SALT_BYTES.toLong() &&
                (params["keyLen"] as? EnvelopeJsonNumber)?.value == KEK_BYTES.toLong() &&
                iterations != null &&
                iterations >= PBKDF2_ITERATIONS &&
                iterations <= MAX_PBKDF2_ITERATIONS
        if (!accepted) {
            fail(BackupCryptoError.E_UNKNOWN_SUITE, "Parameter KDF backup tidak dikenal.")
        }
        return iterations.toInt()
    }

    private fun verifyEnvelopeSignature(fields: Map<String, EnvelopeJsonValue>) {
        val signature = decodedField(fields, "signature")
        val unsigned = fields - "signature"
        if (!verifyOrTampered(dsaPublicKey(fields), canonicalBytes(unsigned), signature)) {
            fail(BackupCryptoError.E_TAMPERED, "Tanda tangan backup tidak valid.")
        }
    }

    private data class UnwrappedPrivateKeys(
        val kem: MLKEMPrivateKeyParameters,
        val dsa: MLDSAPrivateKeyParameters,
    )

    private fun unwrapPrivateKeys(
        fields: Map<String, EnvelopeJsonValue>,
        passphrase: String,
        kdfSalt: ByteArray,
        iterations: Int,
    ): UnwrappedPrivateKeys {
        val kekPriv = pbkdf2(passphrase, kdfSalt, iterations)
        val kemPrivBytes =
            mapCryptoFailure(BackupCryptoError.E_WRONG_PASSPHRASE, PASSPHRASE_REJECTED_MESSAGE) {
                aesUnwrap(kekPriv, decodedField(fields, "wrappedMlkemPriv"))
            }
        // The passphrase is proven by unwrapping the KEM key; failing to open
        // the ML-DSA key now means the envelope was altered, not a typo.
        val dsaPrivBytes =
            mapCryptoFailure(BackupCryptoError.E_TAMPERED, INVALID_SIGNING_KEY_MESSAGE) {
                aesUnwrap(kekPriv, decodedField(fields, "wrappedMldsaPriv"))
            }
        val kemPriv =
            mapCryptoFailure(BackupCryptoError.E_TAMPERED, INVALID_ENVELOPE_KEY_MESSAGE) {
                MLKEMPrivateKeyParameters(MLKEMParameters.ml_kem_768, kemPrivBytes)
            }
        val dsaPriv =
            mapCryptoFailure(BackupCryptoError.E_TAMPERED, INVALID_SIGNING_KEY_MESSAGE) {
                MLDSAPrivateKeyParameters(MLDSAParameters.ml_dsa_65, dsaPrivBytes)
            }
        return UnwrappedPrivateKeys(kemPriv, dsaPriv)
    }

    private fun <T> mapCryptoFailure(
        error: BackupCryptoError,
        message: String,
        block: () -> T,
    ): T =
        try {
            block()
        } catch (_: GeneralSecurityException) {
            fail(error, message)
        } catch (_: IllegalArgumentException) {
            fail(error, message)
        } catch (_: IllegalStateException) {
            fail(error, message)
        }

    private fun verifyDsaKeyMatchesEnvelope(
        fields: Map<String, EnvelopeJsonValue>,
        dsaPriv: MLDSAPrivateKeyParameters,
    ) {
        val envelopePublic = decodedField(fields, FIELD_MLDSA_PUB)
        val derivedPublic =
            mapCryptoFailure(BackupCryptoError.E_TAMPERED, INVALID_SIGNING_KEY_MESSAGE) {
                dsaPriv.getPublicKeyParameters()?.encoded
            } ?: fail(BackupCryptoError.E_TAMPERED, INVALID_SIGNING_KEY_MESSAGE)
        if (!MessageDigest.isEqual(derivedPublic, envelopePublic)) {
            fail(BackupCryptoError.E_TAMPERED, "Kunci tanda tangan envelope tidak cocok.")
        }
    }

    private fun openPayload(
        fields: Map<String, EnvelopeJsonValue>,
        kemPriv: MLKEMPrivateKeyParameters,
        wrapInfo: String,
    ): String =
        try {
            val sharedSecret = MLKEMExtractor(kemPriv).extractSecret(decodedField(fields, "kemCt"))
            val wrapKey = hkdf(sharedSecret, wrapInfo.toByteArray(Charsets.UTF_8))
            val fileKey = aesUnwrap(wrapKey, decodedField(fields, "wrappedFileKey"))
            val plain = aesGcmDecrypt(fileKey, decodedField(fields, "nonce"), decodedField(fields, "data"))
            String(plain, Charsets.UTF_8)
        } catch (e: Exception) {
            if (e is BackupCryptoException) {
                throw e
            }
            fail(BackupCryptoError.E_TAMPERED, "Isi backup tidak dapat dibuka.")
        }

    private fun dsaPublicKey(fields: Map<String, EnvelopeJsonValue>): MLDSAPublicKeyParameters =
        try {
            MLDSAPublicKeyParameters(MLDSAParameters.ml_dsa_65, decodedField(fields, FIELD_MLDSA_PUB))
        } catch (e: Exception) {
            if (e is BackupCryptoException) {
                throw e
            }
            fail(BackupCryptoError.E_TAMPERED, INVALID_ENVELOPE_KEY_MESSAGE)
        }

    private fun verifyOrTampered(
        publicKey: MLDSAPublicKeyParameters,
        message: ByteArray,
        signature: ByteArray,
    ): Boolean =
        try {
            dsaVerify(publicKey, message, signature)
        } catch (_: Exception) {
            false
        }

    private fun hasEnvelopeShape(fields: Map<String, EnvelopeJsonValue>): Boolean =
        listOf("kdfSalt", "wrappedMlkemPriv", "data", "signature").all { name ->
            (fields[name] as? EnvelopeJsonString)?.value?.isNotBlank() == true
        }

    private fun kdfParamsValue(): EnvelopeJsonObject =
        EnvelopeJsonObject(
            mapOf(
                "kdf" to EnvelopeJsonString(KDF_ID),
                "iterations" to EnvelopeJsonNumber(PBKDF2_ITERATIONS.toLong()),
                "saltLen" to EnvelopeJsonNumber(SALT_BYTES.toLong()),
                "keyLen" to EnvelopeJsonNumber(KEK_BYTES.toLong()),
            ),
        )

    private fun canonicalBytes(fields: Map<String, EnvelopeJsonValue>): ByteArray =
        canonicalEnvelopeJson(fields).toByteArray(Charsets.UTF_8)

    private fun stringField(fields: Map<String, EnvelopeJsonValue>, name: String): String =
        (fields[name] as? EnvelopeJsonString)?.value
            ?: fail(BackupCryptoError.E_TAMPERED, "Format envelope tidak valid.")

    private fun numberField(fields: Map<String, EnvelopeJsonValue>, name: String): Long =
        (fields[name] as? EnvelopeJsonNumber)?.value
            ?: fail(BackupCryptoError.E_TAMPERED, "Format envelope tidak valid.")

    private fun decodedField(fields: Map<String, EnvelopeJsonValue>, name: String): ByteArray =
        try {
            unb64(stringField(fields, name))
        } catch (e: Exception) {
            if (e is BackupCryptoException) {
                throw e
            }
            fail(BackupCryptoError.E_TAMPERED, "Format envelope tidak valid.")
        }

    private fun fail(error: BackupCryptoError, message: String): Nothing = throw BackupCryptoException(error, message)

    private fun generateKemPair(random: SecureRandom): AsymmetricCipherKeyPair {
        val generator = MLKEMKeyPairGenerator()
        generator.init(MLKEMKeyGenerationParameters(random, MLKEMParameters.ml_kem_768))
        return generator.generateKeyPair()
    }

    private fun generateDsaPair(random: SecureRandom): AsymmetricCipherKeyPair {
        val generator = MLDSAKeyPairGenerator()
        generator.init(MLDSAKeyGenerationParameters(random, MLDSAParameters.ml_dsa_65))
        return generator.generateKeyPair()
    }

    private fun randomBytes(random: SecureRandom, count: Int): ByteArray =
        ByteArray(count).also { random.nextBytes(it) }

    private fun pbkdf2(
        passphrase: String,
        salt: ByteArray,
        iterations: Int,
    ): ByteArray {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, KEK_BYTES * Byte.SIZE_BITS)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private fun hkdf(sharedSecret: ByteArray, info: ByteArray): ByteArray {
        val generator = HKDFBytesGenerator(SHA256Digest())
        generator.init(HKDFParameters(sharedSecret, null, info))
        return ByteArray(FILE_KEY_BYTES).also { generator.generateBytes(it, 0, it.size) }
    }

    private fun aesWrap(kek: ByteArray, keyToWrap: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AESWrap")
        cipher.init(Cipher.WRAP_MODE, SecretKeySpec(kek, "AES"))
        return cipher.wrap(SecretKeySpec(keyToWrap, "AES"))
    }

    private fun aesUnwrap(kek: ByteArray, wrapped: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AESWrap")
        cipher.init(Cipher.UNWRAP_MODE, SecretKeySpec(kek, "AES"))
        return cipher.unwrap(wrapped, "AES", Cipher.SECRET_KEY).encoded
    }

    private fun aesGcmEncrypt(
        key: ByteArray,
        nonce: ByteArray,
        plain: ByteArray,
    ): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, nonce))
        return cipher.doFinal(plain)
    }

    private fun aesGcmDecrypt(
        key: ByteArray,
        nonce: ByteArray,
        ciphertext: ByteArray,
    ): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, nonce))
        return cipher.doFinal(ciphertext)
    }

    private fun dsaSign(privateKey: MLDSAPrivateKeyParameters, message: ByteArray): ByteArray {
        val signer = MLDSASigner()
        signer.init(true, privateKey)
        signer.update(message, 0, message.size)
        return signer.generateSignature()
    }

    private fun dsaVerify(
        publicKey: MLDSAPublicKeyParameters,
        message: ByteArray,
        signature: ByteArray,
    ): Boolean {
        val signer = MLDSASigner()
        signer.init(false, publicKey)
        signer.update(message, 0, message.size)
        return signer.verifySignature(signature)
    }

    private fun legacySignedBytes(
        kemCt: ByteArray,
        wrappedFileKey: ByteArray,
        nonce: ByteArray,
        data: ByteArray,
    ): ByteArray {
        val buffer =
            ByteBuffer.allocate(
                Int.SIZE_BYTES +
                    kemCt.size +
                    Int.SIZE_BYTES +
                    wrappedFileKey.size +
                    Int.SIZE_BYTES +
                    nonce.size +
                    Int.SIZE_BYTES +
                    data.size,
            )
        buffer.putInt(kemCt.size).put(kemCt)
        buffer.putInt(wrappedFileKey.size).put(wrappedFileKey)
        buffer.putInt(nonce.size).put(nonce)
        buffer.putInt(data.size).put(data)
        return buffer.array()
    }

    private fun b64(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)

    private fun unb64(text: String): ByteArray = Base64.decode(text, Base64.NO_WRAP)
}
