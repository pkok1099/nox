package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.local.BackupCrypto
import com.onlasdan.nox.data.local.PasswordCrypto
import com.onlasdan.nox.data.model.WebDavSyncSettings
import com.onlasdan.nox.network.WebDavSyncClient
import com.onlasdan.nox.network.WebDavSyncException
import com.onlasdan.nox.network.WebDavSyncReason
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.temporal.ChronoUnit

/** A sealed upload body plus the identity fields written into its envelope. */
internal data class SealedUpload(
    val body: String,
    val deviceId: String,
    val counter: Long,
)

/** Builds and uploads WebDAV backup payloads. */
internal object WebDavSyncPayloads {
    /**
     * Seals the payload for upload, or fails when encryption is on but the
     * passphrase is below the entropy floor.
     * @param draft the WebDAV sync settings draft.
     * @param payload the backup json payload.
     */
    suspend fun sealUploadPayload(draft: WebDavSyncSettings, payload: String): Result<SealedUpload> =
        withContext(Dispatchers.IO) {
            if (draft.encryptBackup) {
                sealEncrypted(draft = draft, payload = payload)
            } else {
                Result.success(SealedUpload(payload, draft.backupDeviceId, draft.backupCounter))
            }
        }

    /**
     * Uploads a backup payload to the WebDAV server.
     * @param draft the WebDAV sync settings draft.
     * @param plainPassword the plain password.
     * @param payload the backup json payload.
     */
    suspend fun uploadBackupToWebDav(
        draft: WebDavSyncSettings,
        plainPassword: String,
        payload: String,
    ): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                WebDavSyncClient.uploadBackup(
                    draft.serverUrl,
                    draft.username,
                    plainPassword,
                    payload,
                )
            }
        }

    /** Seals an encrypted upload, keeping the original failure as the cause. */
    private fun sealEncrypted(draft: WebDavSyncSettings, payload: String): Result<SealedUpload> {
        val passphrase = PasswordCrypto.decrypt(draft.encryptedBackupPassphrase)
        if (!BackupCrypto.isPassphraseStrongEnough(passphrase)) {
            return failure(WebDavSyncReason.WEAK_PASSPHRASE, "Backup passphrase is below the entropy floor.")
        }
        val deviceId = draft.backupDeviceId.ifBlank { BackupCrypto.newDeviceId() }
        val counter = draft.backupCounter + 1
        val createdAt = Instant.now().truncatedTo(ChronoUnit.SECONDS).toString()
        return BackupCrypto.encrypt(payload, passphrase, deviceId, counter, createdAt).fold(
            onSuccess = { Result.success(SealedUpload(it, deviceId, counter)) },
            onFailure = { error ->
                failure(WebDavSyncReason.ENCRYPTION_FAILED, "Backup encryption failed.", error)
            },
        )
    }

    /** Builds a failed upload result with a typed WebDAV exception. */
    private fun failure(
        reason: WebDavSyncReason,
        message: String,
        cause: Throwable? = null,
    ): Result<SealedUpload> =
        Result.failure(
            WebDavSyncException(
                reason = reason,
                message = message,
                cause = cause,
            ),
        )
}
