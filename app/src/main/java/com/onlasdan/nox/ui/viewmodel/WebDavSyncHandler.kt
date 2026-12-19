package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.local.BackupCrypto
import com.onlasdan.nox.data.local.BackupCryptoError
import com.onlasdan.nox.data.local.BackupCryptoException
import com.onlasdan.nox.data.local.DecryptedBackup
import com.onlasdan.nox.data.local.EnvelopeClass
import com.onlasdan.nox.data.local.PasswordCrypto
import com.onlasdan.nox.data.model.WebDavSyncSettings
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.network.WebDavSyncClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.temporal.ChronoUnit

/** A decrypted backup waiting for the user to confirm its import. */
public data class PendingBackupConfirmation(
    /** What the user is asked to confirm, in Indonesian. */
    public val message: String,
)

private const val INVALID_BACKUP_FORMAT_MESSAGE = "Format backup tidak valid."

private data class PendingImport(
    val payload: String,
    val draft: WebDavSyncSettings,
    val encrypted: String,
)

private data class DownloadOutcome(
    val status: String?,
    val draftToPersist: WebDavSyncSettings,
)

private data class SealedUpload(
    val body: String,
    val deviceId: String,
    val counter: Long,
)

/** The freshness verdict for a decrypted envelope before importing it. */
internal data class BackupFreshness(
    /** The highest counter previously imported for the writer, if any. */
    val stored: Long?,
    /** The highest counter this device already knows for the writer. */
    val baseline: Long,
    /** Whether the envelope's counter is not newer than [baseline]. */
    val isReplay: Boolean,
    /** Whether this is the first import ever recorded for the writer. */
    val isFirstFromWriter: Boolean,
)

/**
 * Decides whether a decrypted envelope is newer than what this device has
 * already uploaded or imported for its writer. Importing silently requires a
 * strictly greater counter, so replayed or reordered snapshots are parked for
 * confirmation. The device's own upload counter seeds the baseline for
 * envelopes written before the per-writer map was populated.
 */
internal fun evaluateBackupFreshness(draft: WebDavSyncSettings, decrypted: DecryptedBackup): BackupFreshness {
    val stored = draft.lastSeenBackupCounters[decrypted.deviceId]
    val localCounter =
        if (decrypted.deviceId.isNotBlank() && decrypted.deviceId == draft.backupDeviceId) {
            draft.backupCounter
        } else {
            0L
        }
    val baseline = maxOf(stored ?: 0L, localCounter)
    return BackupFreshness(
        stored = stored,
        baseline = baseline,
        isReplay = decrypted.counter <= baseline,
        isFirstFromWriter = stored == null && baseline == 0L,
    )
}

/**
 * Returns the draft after a backup import attempt. The freshness baseline is
 * advanced only when the import succeeded; a failed import must not poison the
 * counter map for later downloads.
 */
internal fun draftAfterBackupImport(
    draft: WebDavSyncSettings,
    decrypted: DecryptedBackup,
    imported: Boolean,
): WebDavSyncSettings =
    if (imported) {
        val recorded =
            maxOf(draft.lastSeenBackupCounters[decrypted.deviceId] ?: 0L, decrypted.counter)
        draft.copy(
            lastSeenBackupCounters =
                draft.lastSeenBackupCounters + (decrypted.deviceId to recorded),
        )
    } else {
        draft
    }

/**
 * Returns the draft after a successful upload, recording the uploaded counter
 * as the replay baseline for this device. Plaintext uploads carry no envelope
 * and therefore seed nothing.
 */
internal fun draftAfterBackupUpload(
    draft: WebDavSyncSettings,
    deviceId: String,
    counter: Long,
): WebDavSyncSettings {
    val counters =
        if (draft.encryptBackup && deviceId.isNotBlank()) {
            draft.lastSeenBackupCounters +
                (deviceId to maxOf(draft.lastSeenBackupCounters[deviceId] ?: 0L, counter))
        } else {
            draft.lastSeenBackupCounters
        }
    return draft.copy(
        backupDeviceId = deviceId,
        backupCounter = counter,
        lastSeenBackupCounters = counters,
    )
}

/**
 * Imports a downloaded WebDAV backup, returning the repository status or
 * the failure so callers can distinguish a real import from an error.
 */
internal suspend fun importFullBackup(
    repository: NoxRepository,
    raw: String,
    draft: WebDavSyncSettings,
): Result<String> =
    runCatching {
        repository.importFullBackupJson(
            raw = raw,
            importFavorites = draft.syncFavorites,
            importBookmarks = draft.syncBookmarks,
            importSettings = draft.syncSettings,
            importScripts = draft.syncScripts,
            importAdFilters = draft.syncAdFilters,
            importHistory = draft.syncHistory,
            importTabs = draft.syncTabs,
            importDownloads = draft.syncDownloads,
            importSavedPasswords = draft.syncSavedPasswords,
            importSavedPages = draft.syncSavedPages,
            importSearchHistory = draft.syncSearchHistory,
        )
    }

/**
 * Uploads and downloads full backups over WebDAV and owns the syncing flag.
 */
internal class WebDavSyncHandler(
    private val repository: NoxRepository,
    private val scope: CoroutineScope,
    private val onToast: (String) -> Unit,
) {
    private val _isSyncingWebDav = MutableStateFlow(false)

    /**
     * Whether a WebDAV sync is running, as a flow.
     */
    public val isSyncingWebDav: StateFlow<Boolean> = _isSyncingWebDav.asStateFlow()

    private val _pendingConfirmation = MutableStateFlow<PendingBackupConfirmation?>(null)

    /** The decrypted backup awaiting import confirmation, if any. */
    public val pendingConfirmation: StateFlow<PendingBackupConfirmation?> = _pendingConfirmation.asStateFlow()

    private var pendingImport: PendingImport? = null

    /**
     * Encrypts a WebDAV password, or null when encryption failed.
     * @param plainPassword the plain password.
     */
    private fun encryptWebDavPassword(plainPassword: String): String? =
        PasswordCrypto.encrypt(plainPassword).getOrElse {
            _isSyncingWebDav.value = false
            onToast(TOAST_ENCRYPTION_FAILED)
            null
        }

    /**
     * Persists a WebDAV sync status and clears the syncing flag.
     * @param draft the WebDAV sync settings to persist, already merged with
     * any freshness or counter update the sync produced.
     * @param encrypted the encrypted password.
     * @param status the sync status message.
     * @param now the sync timestamp.
     */
    private suspend fun persistWebDavSyncStatus(
        draft: WebDavSyncSettings,
        encrypted: String,
        status: String,
        now: Long = System.currentTimeMillis(),
    ) {
        repository.updateSettings { cfg ->
            cfg.copy(
                webDavSync =
                    draft.copy(
                        encryptedPassword = encrypted,
                        lastSyncAt = now,
                        lastSyncStatus = status,
                    ),
            )
        }
        _isSyncingWebDav.value = false
        onToast(status)
    }

    /**
     * Exports the full backup payload for a WebDAV sync.
     * @param draft the WebDAV sync settings draft.
     */
    private suspend fun exportWebDavPayload(draft: WebDavSyncSettings): String =
        repository.exportFullBackupJson(
            includeFavorites = draft.syncFavorites,
            includeBookmarks = draft.syncBookmarks,
            includeSettings = draft.syncSettings,
            includeScripts = draft.syncScripts,
            includeAdFilters = draft.syncAdFilters,
            includeHistory = draft.syncHistory,
            includeTabs = draft.syncTabs,
            includeDownloads = draft.syncDownloads,
            includeSavedPasswords = draft.syncSavedPasswords,
            includeSavedPages = draft.syncSavedPages,
            includeSearchHistory = draft.syncSearchHistory,
        )

    /**
     * Seals the payload for upload, or a failure when encryption is on but the
     * passphrase is below the entropy floor. The counter in the envelope is
     * one past the stored counter; the caller persists it only after the
     * upload succeeds, so a failed upload burns no counter value.
     * @param draft the WebDAV sync settings draft.
     * @param payload the backup json payload.
     */
    private suspend fun sealUploadPayload(draft: WebDavSyncSettings, payload: String): Result<SealedUpload> =
        withContext(Dispatchers.IO) {
            if (!draft.encryptBackup) {
                return@withContext Result.success(SealedUpload(payload, draft.backupDeviceId, draft.backupCounter))
            }
            val passphrase = PasswordCrypto.decrypt(draft.encryptedBackupPassphrase)
            if (!BackupCrypto.isPassphraseStrongEnough(passphrase)) {
                return@withContext Result.failure(
                    IllegalArgumentException("Passphrase enkripsi minimal 4 kata dan 8 karakter."),
                )
            }
            val deviceId = draft.backupDeviceId.ifBlank { BackupCrypto.newDeviceId() }
            val counter = draft.backupCounter + 1
            val createdAt = Instant.now().truncatedTo(ChronoUnit.SECONDS).toString()
            BackupCrypto
                .encrypt(payload, passphrase, deviceId, counter, createdAt)
                .map { SealedUpload(it, deviceId, counter) }
        }

    /**
     * Uploads a backup payload to the WebDAV server.
     * @param draft the WebDAV sync settings draft.
     * @param plainPassword the plain password.
     * @param payload the backup json payload.
     */
    private suspend fun uploadBackupToWebDav(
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

    private suspend fun uploadWebDavBackup(
        draft: WebDavSyncSettings,
        plainPassword: String,
        encrypted: String,
    ) {
        val payload = exportWebDavPayload(draft)
        val sealed = sealUploadPayload(draft, payload)
        val now = System.currentTimeMillis()
        if (sealed.isFailure) {
            persistWebDavSyncStatus(
                draft,
                encrypted,
                "Gagal: ${sealed.exceptionOrNull()?.message ?: "enkripsi gagal."}",
                now,
            )
            return
        }
        val sealedUpload = sealed.getOrThrow()
        val res = uploadBackupToWebDav(draft, plainPassword, sealedUpload.body)
        val status =
            res.fold(
                onSuccess = { "Unggah berhasil (HTTP $it)" },
                onFailure = { "Gagal: ${it.message ?: "error"}" },
            )
        val persistedDraft =
            if (res.isSuccess) {
                draftAfterBackupUpload(draft, sealedUpload.deviceId, sealedUpload.counter)
            } else {
                draft
            }
        persistWebDavSyncStatus(persistedDraft, encrypted, status, now)
    }

    /**
     * Performs the upload web dav sync operation.
     * @param draft the draft.
     * @param plainPassword the plain password.
     */
    public fun uploadWebDavSync(draft: WebDavSyncSettings, plainPassword: String) {
        if (_isSyncingWebDav.value) {
            return
        }
        _isSyncingWebDav.value = true
        scope.launch {
            val encrypted = encryptWebDavPassword(plainPassword)
            if (encrypted != null) {
                uploadWebDavBackup(draft, plainPassword, encrypted)
            }
        }
    }

    private suspend fun importWebDavBackup(raw: String, draft: WebDavSyncSettings): Result<String> =
        importFullBackup(repository, raw, draft)

    /**
     * Opens a downloaded backup and imports it. The outcome status is null
     * when the decrypted backup needs the user's confirmation first; the
     * pending import then owns persisting the final status.
     * @param raw the downloaded backup body.
     * @param draft the WebDAV sync settings draft.
     * @param encrypted the encrypted password.
     */
    private suspend fun importDownloadedBackup(
        raw: String,
        draft: WebDavSyncSettings,
        encrypted: String,
    ): DownloadOutcome {
        val envelopeClass = withContext(Dispatchers.IO) { BackupCrypto.classify(raw) }
        val status =
            when (envelopeClass) {
                EnvelopeClass.TOO_LARGE -> {
                    "Backup melebihi batas ukuran 32 MB. Unduhan ditolak."
                }

                EnvelopeClass.UNKNOWN_VERSION -> {
                    "Versi envelope backup tidak dikenal. Perbarui aplikasi untuk mengimpornya."
                }

                EnvelopeClass.NOT_ENVELOPE -> {
                    importPlaintextBackup(raw, draft)
                }

                EnvelopeClass.ENVELOPE -> {
                    return openEnvelopeBackup(raw, draft, encrypted)
                }
            }
        return DownloadOutcome(status, draft)
    }

    private suspend fun importPlaintextBackup(raw: String, draft: WebDavSyncSettings): String {
        if (draft.encryptBackup) {
            return "Server menyajikan backup tidak terenkripsi padahal enkripsi aktif. " +
                "Unduhan ditolak; periksa server atau matikan enkripsi untuk mengimpor backup polos."
        }
        return importWebDavBackup(raw, draft).getOrElse { INVALID_BACKUP_FORMAT_MESSAGE }
    }

    private suspend fun openEnvelopeBackup(
        raw: String,
        draft: WebDavSyncSettings,
        encrypted: String,
    ): DownloadOutcome {
        if (!draft.encryptBackup) {
            return DownloadOutcome(
                "Backup ini terenkripsi. Aktifkan enkripsi dan isi passphrase untuk mengunduhnya.",
                draft,
            )
        }
        val passphrase = PasswordCrypto.decrypt(draft.encryptedBackupPassphrase)
        if (passphrase.isBlank()) {
            return DownloadOutcome("Passphrase enkripsi belum diisi.", draft)
        }
        val decrypted =
            withContext(Dispatchers.IO) { BackupCrypto.decrypt(raw, passphrase) }
        return decrypted.fold(
            onSuccess = { handleDecryptedBackup(it, draft, encrypted) },
            onFailure = { DownloadOutcome(decryptFailureMessage(it), draft) },
        )
    }

    /**
     * Imports a decrypted backup, or parks it for confirmation when it is a
     * legacy envelope or not newer than the last restore/upload from its
     * writer. The freshness record is advanced only after the import actually
     * succeeds, so a broken payload cannot poison the baseline.
     */
    private suspend fun handleDecryptedBackup(
        decrypted: DecryptedBackup,
        draft: WebDavSyncSettings,
        encrypted: String,
    ): DownloadOutcome {
        if (decrypted.isLegacy) {
            parkPendingImport(
                decrypted.payload,
                draft,
                encrypted,
                "Backup ini format lama tanpa identitas (v1), jadi keasliannya tidak dapat " +
                    "dipastikan. Tetap impor?",
            )
            return DownloadOutcome(null, draft)
        }
        val freshness = evaluateBackupFreshness(draft, decrypted)
        if (freshness.isReplay) {
            parkPendingImport(
                decrypted.payload,
                draft,
                encrypted,
                "Backup ini tidak lebih baru dari yang terakhir dipulihkan " +
                    "(dibuat ${decrypted.createdAt}, counter ${decrypted.counter} dari ${freshness.baseline}). " +
                    "Tetap impor?",
            )
            return DownloadOutcome(null, draft)
        }
        val importResult = importWebDavBackup(decrypted.payload, draft)
        return importResult.fold(
            onSuccess = { status ->
                val updatedDraft = draftAfterBackupImport(draft, decrypted, imported = true)
                val notedStatus =
                    if (freshness.isFirstFromWriter) {
                        "$status (backup pertama dari perangkat penulis ini)"
                    } else {
                        status
                    }
                DownloadOutcome(notedStatus, updatedDraft)
            },
            onFailure = {
                DownloadOutcome(
                    INVALID_BACKUP_FORMAT_MESSAGE,
                    draftAfterBackupImport(draft, decrypted, imported = false),
                )
            },
        )
    }

    private fun parkPendingImport(
        payload: String,
        draft: WebDavSyncSettings,
        encrypted: String,
        message: String,
    ) {
        pendingImport = PendingImport(payload, draft, encrypted)
        _pendingConfirmation.value = PendingBackupConfirmation(message)
    }

    /** Imports the decrypted backup the user just confirmed. */
    public fun confirmPendingImport() {
        val pending = pendingImport ?: return
        pendingImport = null
        _pendingConfirmation.value = null
        scope.launch {
            val status =
                importWebDavBackup(pending.payload, pending.draft).getOrElse { INVALID_BACKUP_FORMAT_MESSAGE }
            persistWebDavSyncStatus(pending.draft, pending.encrypted, status)
        }
    }

    /** Drops the decrypted backup the user declined to import. */
    public fun dismissPendingImport() {
        val pending = pendingImport ?: return
        pendingImport = null
        _pendingConfirmation.value = null
        scope.launch {
            persistWebDavSyncStatus(pending.draft, pending.encrypted, "Impor backup dibatalkan.")
        }
    }

    private suspend fun downloadWebDavBackup(
        draft: WebDavSyncSettings,
        plainPassword: String,
        encrypted: String,
    ) {
        val res =
            withContext(Dispatchers.IO) {
                runCatching { WebDavSyncClient.downloadBackup(draft.serverUrl, draft.username, plainPassword) }
            }
        val now = System.currentTimeMillis()
        res.fold(
            onSuccess = { raw ->
                // A null status means a confirmation is pending; that flow
                // persists the final status and clears the syncing flag.
                val outcome = importDownloadedBackup(raw, draft, encrypted)
                val status = outcome.status
                if (status != null) {
                    persistWebDavSyncStatus(outcome.draftToPersist, encrypted, status, now)
                }
            },
            onFailure = { error ->
                persistWebDavSyncStatus(draft, encrypted, "Gagal: ${error.message ?: "error"}", now)
            },
        )
    }

    /**
     * Performs the download web dav sync operation.
     * @param draft the draft.
     * @param plainPassword the plain password.
     */
    public fun downloadWebDavSync(draft: WebDavSyncSettings, plainPassword: String) {
        if (_isSyncingWebDav.value) {
            return
        }
        _isSyncingWebDav.value = true
        scope.launch {
            val encrypted = encryptWebDavPassword(plainPassword)
            if (encrypted != null) {
                downloadWebDavBackup(draft, plainPassword, encrypted)
            }
        }
    }
}

internal fun decryptFailureMessage(error: Throwable): String =
    when ((error as? BackupCryptoException)?.error) {
        BackupCryptoError.E_WRONG_PASSPHRASE -> {
            "Passphrase salah. Backup tidak dapat dibuka."
        }

        BackupCryptoError.E_TAMPERED -> {
            "Backup rusak atau telah diubah. Unduhan ditolak."
        }

        BackupCryptoError.E_UNKNOWN_SUITE -> {
            "Parameter enkripsi backup tidak dikenal. Perbarui aplikasi untuk mengimpornya."
        }

        BackupCryptoError.E_UNKNOWN_VERSION -> {
            "Versi envelope backup tidak dikenal. Perbarui aplikasi untuk mengimpornya."
        }

        BackupCryptoError.E_TOO_LARGE -> {
            "Backup melebihi batas ukuran 32 MB. Unduhan ditolak."
        }

        null -> {
            "Gagal membuka backup terenkripsi."
        }
    }
