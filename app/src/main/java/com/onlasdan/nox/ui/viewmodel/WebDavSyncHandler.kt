package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import androidx.annotation.StringRes
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.BackupCrypto
import com.onlasdan.nox.data.local.BackupCryptoException
import com.onlasdan.nox.data.local.DecryptedBackup
import com.onlasdan.nox.data.local.EnvelopeClass
import com.onlasdan.nox.data.local.PasswordCrypto
import com.onlasdan.nox.data.model.WebDavSyncSettings
import com.onlasdan.nox.data.repository.BackupImportCounts
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.i18n.AppLanguage
import com.onlasdan.nox.network.WebDavSyncClient
import com.onlasdan.nox.ui.error.NoxErrorMapper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A decrypted backup waiting for the user to confirm its import. */
public data class PendingBackupConfirmation(
    /** What the user is asked to confirm, localized for the current app language. */
    public val message: String,
)

private data class PendingImport(
    val payload: String,
    val draft: WebDavSyncSettings,
    val encrypted: String,
)

private data class DownloadOutcome(
    val status: String?,
    val draftToPersist: WebDavSyncSettings,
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
): Result<BackupImportCounts> =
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
 * Exports the full backup payload for a WebDAV sync.
 * @param repository the repository that builds the payload.
 * @param draft the WebDAV sync settings draft.
 */
internal suspend fun exportWebDavPayload(repository: NoxRepository, draft: WebDavSyncSettings): String =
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
 * Uploads and downloads full backups over WebDAV and owns the syncing flag.
 */
internal class WebDavSyncHandler(
    private val application: Application,
    private val repository: NoxRepository,
    private val scope: CoroutineScope,
    private val onToast: (String) -> Unit,
) {
    private fun text(
        @StringRes resId: Int,
        vararg args: Any,
    ): String =
        AppLanguage.localizedString(
            base = application,
            value = repository.settings.value.language,
            id = resId,
            args = args,
        )

    private val errorStatus = WebDavErrorStatus(application = application, repository = repository)

    /** Localizes the import counts into the WebDAV sync result message. */
    private fun backupSummary(counts: BackupImportCounts): String =
        formatBackupImportSummary(
            counts = counts,
            resources =
                AppLanguage
                    .wrap(base = application, value = repository.settings.value.language)
                    .resources,
        )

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
    private fun encryptWebDavPassword(plainPassword: String): String? {
        val result = PasswordCrypto.encrypt(plainPassword)
        result.exceptionOrNull()?.let { failure ->
            errorStatus.record(spec = redactBackupSpec(NoxErrorMapper.mapEncryptionFailure(failure)))
            _isSyncingWebDav.value = false
            onToast(text(TOAST_ENCRYPTION_FAILED))
        }
        return result.getOrNull()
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

    private suspend fun uploadWebDavBackup(
        draft: WebDavSyncSettings,
        plainPassword: String,
        encrypted: String,
    ) {
        val payload = exportWebDavPayload(repository, draft)
        val sealed = WebDavSyncPayloads.sealUploadPayload(draft = draft, payload = payload)
        val now = System.currentTimeMillis()
        val sealFailure = sealed.exceptionOrNull()
        if (sealFailure != null) {
            val status = errorStatus.error(redactBackupSpec(NoxErrorMapper.mapWebDavFailure(sealFailure)))
            persistWebDavSyncStatus(draft, encrypted, status, now)
            return
        }
        val sealedUpload = sealed.getOrThrow()
        val res =
            WebDavSyncPayloads.uploadBackupToWebDav(
                draft = draft,
                plainPassword = plainPassword,
                payload = sealedUpload.body,
            )
        val status =
            res.fold(
                onSuccess = { text(R.string.msg_upload_success, it) },
                onFailure = { error -> errorStatus.error(redactBackupSpec(NoxErrorMapper.mapWebDavFailure(error))) },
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
                    errorStatus.message(R.string.msg_backup_too_large, "webdav_too_large")
                }

                EnvelopeClass.UNKNOWN_VERSION -> {
                    errorStatus.message(R.string.msg_backup_unknown_version, "webdav_unknown_version")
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
            return errorStatus.message(R.string.msg_backup_plaintext_mismatch, "webdav_plaintext_mismatch")
        }
        return importFullBackup(repository, raw, draft).fold(
            onSuccess = { backupSummary(it) },
            onFailure = { error ->
                errorStatus.record(spec = redactBackupSpec(NoxErrorMapper.mapBackupFailure(error)))
                text(R.string.msg_backup_invalid_format)
            },
        )
    }

    private suspend fun openEnvelopeBackup(
        raw: String,
        draft: WebDavSyncSettings,
        encrypted: String,
    ): DownloadOutcome {
        if (!draft.encryptBackup) {
            return DownloadOutcome(
                errorStatus.message(R.string.msg_backup_encrypted_need_enable, "webdav_encryption_required"),
                draft,
            )
        }
        val passphrase = PasswordCrypto.decrypt(draft.encryptedBackupPassphrase)
        if (passphrase.isBlank()) {
            return DownloadOutcome(
                errorStatus.message(R.string.msg_backup_passphrase_missing, "webdav_passphrase_missing"),
                draft,
            )
        }
        val decrypted =
            withContext(Dispatchers.IO) { BackupCrypto.decrypt(raw, passphrase) }
        return decrypted.fold(
            onSuccess = { handleDecryptedBackup(it, draft, encrypted) },
            onFailure = { error ->
                DownloadOutcome(errorStatus.error(redactBackupSpec(NoxErrorMapper.mapWebDavFailure(error))), draft)
            },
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
                text(R.string.msg_backup_legacy_confirm),
            )
            return DownloadOutcome(null, draft)
        }
        val freshness = evaluateBackupFreshness(draft, decrypted)
        if (freshness.isReplay) {
            parkPendingImport(
                decrypted.payload,
                draft,
                encrypted,
                text(
                    R.string.msg_backup_not_newer_confirm,
                    decrypted.createdAt,
                    decrypted.counter,
                    freshness.baseline,
                ),
            )
            return DownloadOutcome(null, draft)
        }
        val importResult = importFullBackup(repository, decrypted.payload, draft)
        return importResult.fold(
            onSuccess = { counts ->
                val status = backupSummary(counts)
                val updatedDraft = draftAfterBackupImport(draft, decrypted, imported = true)
                val notedStatus =
                    if (freshness.isFirstFromWriter) {
                        text(R.string.msg_backup_first_from_writer, status)
                    } else {
                        status
                    }
                DownloadOutcome(notedStatus, updatedDraft)
            },
            onFailure = { error ->
                errorStatus.record(spec = redactBackupSpec(NoxErrorMapper.mapBackupFailure(error)))
                DownloadOutcome(
                    text(R.string.msg_backup_invalid_format),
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
                importFullBackup(repository, pending.payload, pending.draft).fold(
                    onSuccess = { backupSummary(it) },
                    onFailure = { error ->
                        errorStatus.record(spec = redactBackupSpec(NoxErrorMapper.mapBackupFailure(error)))
                        text(R.string.msg_backup_invalid_format)
                    },
                )
            persistWebDavSyncStatus(pending.draft, pending.encrypted, status)
        }
    }

    /** Drops the decrypted backup the user declined to import. */
    public fun dismissPendingImport() {
        val pending = pendingImport ?: return
        pendingImport = null
        _pendingConfirmation.value = null
        scope.launch {
            persistWebDavSyncStatus(pending.draft, pending.encrypted, text(R.string.msg_backup_import_cancelled))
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
                val status = errorStatus.error(redactBackupSpec(NoxErrorMapper.mapWebDavFailure(error)))
                persistWebDavSyncStatus(draft, encrypted, status, now)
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

@StringRes
internal fun decryptFailureMessageRes(error: Throwable): Int {
    val code = (error as? BackupCryptoException)?.error
    return if (code == null) {
        R.string.msg_backup_open_failed
    } else {
        NoxErrorMapper.mapBackupCryptoError(error = code).messageRes
    }
}
