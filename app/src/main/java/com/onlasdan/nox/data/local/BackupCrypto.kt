package com.onlasdan.nox.data.local

import android.util.Base64
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.bouncycastle.crypto.AsymmetricCipherKeyPair
import org.bouncycastle.crypto.digests.SHA256Digest
import org.bouncycastle.crypto.generators.HKDFBytesGenerator
import org.bouncycastle.crypto.generators.MLKEMKeyPairGenerator
import org.bouncycastle.crypto.generators.MLDSAKeyPairGenerator
import org.bouncycastle.crypto.kems.MLKEMExtractor
import org.bouncycastle.crypto.kems.MLKEMGenerator
import org.bouncycastle.crypto.params.HKDFParameters
import org.bouncycastle.crypto.params.MLKEMKeyGenerationParameters
import org.bouncycastle.crypto.params.MLKEMParameters
import org.bouncycastle.crypto.params.MLKEMPrivateKeyParameters
import org.bouncycastle.crypto.params.MLKEMPublicKeyParameters
import org.bouncycastle.crypto.params.MLDSAKeyGenerationParameters
import org.bouncycastle.crypto.params.MLDSAParameters
import org.bouncycastle.crypto.params.MLDSAPrivateKeyParameters
import org.bouncycastle.crypto.params.MLDSAPublicKeyParameters
import org.bouncycastle.crypto.signers.MLDSASigner

private const val PBKDF2_ITERATIONS = 210_000
private const val PBKDF2_KEY_BITS = 256
private const val SALT_BYTES = 16
private const val FILE_KEY_BYTES = 32
private const val GCM_NONCE_BYTES = 12
private const val GCM_TAG_BITS = 128
private const val ENVELOPE_VERSION = 1
private const val FILE_KEY_WRAP_INFO = "nox-backup-v1/file-key-wrap"

/**
 * The post-quantum backup envelope: a fresh ML-KEM-768 + ML-DSA-65 keypair per
 * backup, private keys wrapped with a passphrase-derived key, the file key
 * wrapped through ML-KEM + HKDF + AES Key Wrap, the payload under AES-256-GCM
 * with a fresh key and nonce per file, and an ML-DSA signature over the backup.
 */
@Serializable
public data class PqBackupEnvelope(
    val v: Int = ENVELOPE_VERSION,
    val kdfSalt: String = "",
    val wrappedMlkemPriv: String = "",
    val wrappedMldsaPriv: String = "",
    val mlkemPub: String = "",
    val mldsaPub: String = "",
    val kemCt: String = "",
    val wrappedFileKey: String = "",
    val nonce: String = "",
    val data: String = "",
    val signature: String = "",
)

/**
 * Post-quantum end-to-end encryption for backup payloads.
 *
 * Data is sealed with AES-256-GCM under a fresh random key per file, so a nonce
 * is never reused with the same key. The file key is wrapped with AES Key Wrap
 * (SP 800-38F) under a key derived with HKDF (SP 800-56C) from an ML-KEM-768
 * shared secret. Authenticity comes from an ML-DSA-65 signature, because a KEM
 * alone does not prove who produced the data. The private keys are wrapped with
 * a passphrase-derived key (PBKDF2) and travel inside the envelope, so a backup
 * file plus the passphrase is a complete restore; keeping a copy of any backup
 * file offline is the offline private-key backup.
 */
public object BackupCrypto {
    private val envelopeJson = Json { ignoreUnknownKeys = true }

    /**
     * Returns whether the text is a post-quantum backup envelope.
     * @param raw the raw text.
     */
    public fun isEncryptedEnvelope(raw: String): Boolean =
        runCatching {
            val envelope = envelopeJson.decodeFromString<PqBackupEnvelope>(raw.trim())
            envelope.v == ENVELOPE_VERSION &&
                envelope.kdfSalt.isNotBlank() &&
                envelope.wrappedMlkemPriv.isNotBlank() &&
                envelope.data.isNotBlank()
        }.getOrDefault(false)

    /**
     * Encrypts a backup payload with the passphrase.
     * @param plainJson the backup json.
     * @param passphrase the backup passphrase.
     */
    public fun encrypt(plainJson: String, passphrase: String): Result<String> =
        runCatching {
            require(passphrase.length >= 8) { "Passphrase minimal 8 karakter." }
            val random = SecureRandom()
            val kemPair = generateKemPair(random)
            val dsaPair = generateDsaPair(random)
            val kemPub = kemPair.public as MLKEMPublicKeyParameters
            val kemPriv = kemPair.private as MLKEMPrivateKeyParameters
            val dsaPriv = dsaPair.private as MLDSAPrivateKeyParameters
            val dsaPub = dsaPair.public as MLDSAPublicKeyParameters

            val kdfSalt = randomBytes(random, SALT_BYTES)
            val kekPriv = pbkdf2(passphrase, kdfSalt)
            val wrappedKemPriv = aesWrap(kekPriv, kemPriv.encoded)
            val wrappedDsaPriv = aesWrap(kekPriv, dsaPriv.encoded)

            val fileKey = randomBytes(random, FILE_KEY_BYTES)
            val nonce = randomBytes(random, GCM_NONCE_BYTES)
            val data = aesGcmEncrypt(fileKey, nonce, plainJson.toByteArray(Charsets.UTF_8))

            val encapsulated = MLKEMGenerator(random).generateEncapsulated(kemPub)
            val wrapKey = hkdf(encapsulated.secret, FILE_KEY_WRAP_INFO.toByteArray(Charsets.UTF_8))
            val wrappedFileKey = aesWrap(wrapKey, fileKey)

            val signed = signedBytes(encapsulated.encapsulation, wrappedFileKey, nonce, data)
            val signature = dsaSign(dsaPriv, signed)

            val envelope =
                PqBackupEnvelope(
                    kdfSalt = b64(kdfSalt),
                    wrappedMlkemPriv = b64(wrappedKemPriv),
                    wrappedMldsaPriv = b64(wrappedDsaPriv),
                    mlkemPub = b64(kemPub.encoded),
                    mldsaPub = b64(dsaPub.encoded),
                    kemCt = b64(encapsulated.encapsulation),
                    wrappedFileKey = b64(wrappedFileKey),
                    nonce = b64(nonce),
                    data = b64(data),
                    signature = b64(signature),
                )
            envelopeJson.encodeToString(envelope)
        }

    /**
     * Decrypts a post-quantum backup envelope with the passphrase.
     * @param envelopeJsonText the envelope json.
     * @param passphrase the backup passphrase.
     */
    public fun decrypt(envelopeJsonText: String, passphrase: String): Result<String> =
        runCatching {
            val envelope = envelopeJson.decodeFromString<PqBackupEnvelope>(envelopeJsonText.trim())
            require(envelope.v == ENVELOPE_VERSION) { "Versi envelope tidak dikenal." }
            val kdfSalt = unb64(envelope.kdfSalt)
            val kekPriv = pbkdf2(passphrase, kdfSalt)
            val kemPriv =
                MLKEMPrivateKeyParameters(
                    MLKEMParameters.ml_kem_768,
                    aesUnwrap(kekPriv, unb64(envelope.wrappedMlkemPriv)),
                )
            val dsaPriv =
                MLDSAPrivateKeyParameters(
                    MLDSAParameters.ml_dsa_65,
                    aesUnwrap(kekPriv, unb64(envelope.wrappedMldsaPriv)),
                )
            val dsaPub =
                MLDSAPublicKeyParameters(
                    MLDSAParameters.ml_dsa_65,
                    unb64(envelope.mldsaPub),
                )
            val kemCt = unb64(envelope.kemCt)
            val wrappedFileKey = unb64(envelope.wrappedFileKey)
            val nonce = unb64(envelope.nonce)
            val data = unb64(envelope.data)
            val signature = unb64(envelope.signature)
            val signed = signedBytes(kemCt, wrappedFileKey, nonce, data)
            require(dsaVerify(dsaPub, signed, signature)) { "Tanda tangan backup tidak valid." }
            val sharedSecret = MLKEMExtractor(kemPriv).extractSecret(kemCt)
            val wrapKey = hkdf(sharedSecret, FILE_KEY_WRAP_INFO.toByteArray(Charsets.UTF_8))
            val fileKey = aesUnwrap(wrapKey, wrappedFileKey)
            val plain = aesGcmDecrypt(fileKey, nonce, data)
            String(plain, Charsets.UTF_8)
        }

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

    private fun pbkdf2(passphrase: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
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

    private fun aesGcmEncrypt(key: ByteArray, nonce: ByteArray, plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, nonce))
        return cipher.doFinal(plain)
    }

    private fun aesGcmDecrypt(key: ByteArray, nonce: ByteArray, ciphertext: ByteArray): ByteArray {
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

    private fun dsaVerify(publicKey: MLDSAPublicKeyParameters, message: ByteArray, signature: ByteArray): Boolean {
        val signer = MLDSASigner()
        signer.init(false, publicKey)
        signer.update(message, 0, message.size)
        return signer.verifySignature(signature)
    }

    private fun signedBytes(kemCt: ByteArray, wrappedFileKey: ByteArray, nonce: ByteArray, data: ByteArray): ByteArray {
        val buffer =
            ByteBuffer.allocate(
                Int.SIZE_BYTES + kemCt.size +
                    Int.SIZE_BYTES + wrappedFileKey.size +
                    Int.SIZE_BYTES + nonce.size +
                    Int.SIZE_BYTES + data.size,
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
