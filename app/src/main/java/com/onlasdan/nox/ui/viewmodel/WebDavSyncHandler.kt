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

/**
 * A backup waiting for the user to confirm its import. It carries the safe
 * preview, the localized reason and the current apply state; the payload
 * itself stays in memory and is never part of this UI model.
 */
public data class PendingBackupConfirmation(
    /** What the user is asked to confirm, localized for the current app language. */
    public val message: String,
    /** The safe counts, timestamps and flags of the decoded payload. */
    public val preview: BackupPreview,
    /** The real phase currently running, or null while waiting for the user. */
    public val phase: BackupRestorePhase? = null,
    /** Whether an apply is running; confirm, retry and dismiss stay disabled then. */
    public val isApplying: Boolean = false,
    /** A safe localized failure message left behind for retry, or null. */
    public val errorMessage: String? = null,
) {
    /** Whether the user can retry the retained pending restore. */
    public val canRetry: Boolean
        get() = errorMessage != null
}

internal data class PendingImport(
    val payload: String,
    val draft: WebDavSyncSettings,
    val encrypted: String,
    val confirmation: PendingBackupConfirmation,
    val decrypted: DecryptedBackup? = null,
    val advanceBaseline: Boolean = false,
    val firstFromWriter: Boolean = false,
)

/** Why a WebDAV download is waiting for confirmation. */
internal enum class WebDavConfirmationReason {
    /** Legacy envelope without identity fields. */
    LEGACY,

    /** Replay or older counter than the stored baseline. */
    REPLAY,

    /** Newer backup, still confirmed explicitly instead of auto-importing. */
    READY,
}

/**
 * Decides the confirmation reason for a decrypted backup. Every reason parks
 * the backup for an explicit confirmation; a newer counter no longer imports
 * silently, it only lets the UI use the neutral ready message.
 */
internal fun webDavConfirmationReason(
    decrypted: DecryptedBackup,
    freshness: BackupFreshness?,
): WebDavConfirmationReason =
    when {
        decrypted.isLegacy -> WebDavConfirmationReason.LEGACY
        freshness?.isReplay == true -> WebDavConfirmationReason.REPLAY
        else -> WebDavConfirmationReason.READY
    }

private data class DownloadOutcome(
    val status: WebDavStatus?,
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
    internal val repository: NoxRepository,
    internal val scope: CoroutineScope,
    private val onToast: (String) -> Unit,
) {
    internal fun text(
        @StringRes resId: Int,
        vararg args: Any,
    ): String =
        AppLanguage.localizedString(
            base = application,
            value = repository.settings.value.language,
            id = resId,
            args = args,
        )

    internal val errorStatus = WebDavErrorStatus(application = application, repository = repository)

    /** Builds a structured status from a message resource that takes no format arguments. */
    internal fun textStatus(
        @StringRes resId: Int,
        code: String,
    ): WebDavStatus =
        WebDavStatus(
            code = code,
            message = text(resId),
        )

    /** Localizes the import counts into the WebDAV sync result message. */
    internal fun backupSummary(counts: BackupImportCounts): String =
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

    internal val pendingConfirmationState = MutableStateFlow<PendingBackupConfirmation?>(null)

    /** The decrypted backup awaiting import confirmation, if any. */
    public val pendingConfirmation: StateFlow<PendingBackupConfirmation?> = pendingConfirmationState.asStateFlow()

    internal val pendingGate = BackupRestoreGate<PendingImport>()

    private val pendingOps = WebDavPendingImportOps(this)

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
     * @param status the structured sync status: stable code, safe numeric
     * arguments and the legacy localized message.
     * @param now the sync timestamp.
     */
    internal suspend fun persistWebDavSyncStatus(
        draft: WebDavSyncSettings,
        encrypted: String,
        status: WebDavStatus,
        now: Long = System.currentTimeMillis(),
    ) {
        repository.updateSettings { cfg ->
            cfg.copy(
                webDavSync =
                    draft.copy(
                        encryptedPassword = encrypted,
                        lastSyncAt = now,
                        lastSyncStatus = status.message,
                        lastSyncStatusCode = status.code,
                        lastSyncStatusArgs = status.args,
                    ),
            )
        }
        _isSyncingWebDav.value = false
        onToast(status.message)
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
            val status = errorStatus.status(redactBackupSpec(NoxErrorMapper.mapWebDavFailure(sealFailure)))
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
                onSuccess = { httpCode ->
                    WebDavStatus(
                        code = WebDavCode.UPLOAD_SUCCESS,
                        args = listOf(httpCode.toLong()),
                        message = text(R.string.msg_upload_success, httpCode),
                    )
                },
                onFailure = { error ->
                    errorStatus.status(redactBackupSpec(NoxErrorMapper.mapWebDavFailure(error)))
                },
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
                    errorStatus.messageStatus(R.string.msg_backup_too_large, WebDavCode.TOO_LARGE)
                }

                EnvelopeClass.UNKNOWN_VERSION -> {
                    errorStatus.messageStatus(R.string.msg_backup_unknown_version, WebDavCode.UNKNOWN_VERSION)
                }

                EnvelopeClass.NOT_ENVELOPE -> {
                    pendingOps.importPlaintextBackup(raw, draft, encrypted)
                }

                EnvelopeClass.ENVELOPE -> {
                    return openEnvelopeBackup(raw, draft, encrypted)
                }
            }
        return DownloadOutcome(status, draft)
    }

    private suspend fun openEnvelopeBackup(
        raw: String,
        draft: WebDavSyncSettings,
        encrypted: String,
    ): DownloadOutcome {
        if (!draft.encryptBackup) {
            val status =
                errorStatus.messageStatus(R.string.msg_backup_encrypted_need_enable, WebDavCode.ENCRYPTION_REQUIRED)
            return DownloadOutcome(status, draft)
        }
        val passphrase = PasswordCrypto.decrypt(draft.encryptedBackupPassphrase)
        if (passphrase.isBlank()) {
            val status =
                errorStatus.messageStatus(R.string.msg_backup_passphrase_missing, WebDavCode.PASSPHRASE_MISSING)
            return DownloadOutcome(status, draft)
        }
        val decrypted =
            withContext(Dispatchers.IO) { BackupCrypto.decrypt(raw, passphrase) }
        return decrypted.fold(
            onSuccess = { pendingOps.handleDecryptedBackup(it, draft, encrypted) },
            onFailure = { error ->
                DownloadOutcome(
                    errorStatus.status(redactBackupSpec(NoxErrorMapper.mapWebDavFailure(error))),
                    draft,
                )
            },
        )
    }

    /**
     * Applies the parked WebDAV backup after explicit confirmation. The
     * pending payload is kept until the import succeeds so a failed attempt
     * can be retried with the same in-memory payload and the importer's dedupe
     * keys; a failure is never reported as success and the pending UI stays.
     */
    public fun confirmPendingImport() {
        pendingOps.applyPendingImport()
    }

    /**
     * Retries the parked WebDAV backup after a failed apply. It uses the same
     * in-flight guard and dedupe-backed importer as confirm, so a retry cannot
     * double-import and never reads the source again.
     */
    public fun retryPendingImport() {
        confirmPendingImport()
    }

    /**
     * Drops the parked WebDAV backup without applying anything and clears the
     * in-memory payload. A dismiss while an apply is running is ignored.
     */
    public fun dismissPendingImport() {
        pendingOps.discardPendingImport()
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
                val status = errorStatus.status(redactBackupSpec(NoxErrorMapper.mapWebDavFailure(error)))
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

/** Pending WebDAV import operations kept out of the sync handler's body. */
private class WebDavPendingImportOps(private val handler: WebDavSyncHandler) {
    /**
     * Parks a plaintext WebDAV backup for explicit confirmation instead of
     * importing it as soon as it was downloaded. The preview is built from the
     * payload only; plaintext has no envelope device or creation timestamp.
     */
    suspend fun importPlaintextBackup(
        raw: String,
        draft: WebDavSyncSettings,
        encrypted: String,
    ): WebDavStatus? {
        if (draft.encryptBackup) {
            return handler.errorStatus.messageStatus(
                R.string.msg_backup_plaintext_mismatch,
                WebDavCode.PLAINTEXT_MISMATCH,
            )
        }
        val preview =
            handler.previewOrNull(backupPreviewFromJson(raw = raw))
                ?: return handler.textStatus(R.string.msg_backup_invalid_format, WebDavCode.INVALID_FORMAT)
        val pending =
            PendingImport(
                payload = raw,
                draft = draft,
                encrypted = encrypted,
                confirmation =
                    PendingBackupConfirmation(
                        message = handler.text(R.string.msg_backup_ready_confirm),
                        preview = preview,
                    ),
            )
        return parkPendingImport(pending)
    }

    /**
     * Parks a decrypted backup for explicit confirmation with a safe preview
     * and the reason chosen by freshness. No downloaded backup imports itself:
     * legacy envelopes, replays and newer counters all wait for the user.
     */
    suspend fun handleDecryptedBackup(
        decrypted: DecryptedBackup,
        draft: WebDavSyncSettings,
        encrypted: String,
    ): DownloadOutcome {
        val pending =
            decryptedPending(decrypted = decrypted, draft = draft, encrypted = encrypted)
                ?: return DownloadOutcome(
                    handler.textStatus(R.string.msg_backup_invalid_format, WebDavCode.INVALID_FORMAT),
                    draft,
                )
        return DownloadOutcome(parkPendingImport(pending), draft)
    }

    /** Builds the parked import for a decrypted envelope, or null for a broken payload. */
    private fun decryptedPending(
        decrypted: DecryptedBackup,
        draft: WebDavSyncSettings,
        encrypted: String,
    ): PendingImport? {
        val freshness = evaluateBackupFreshness(draft, decrypted).takeUnless { decrypted.isLegacy }
        val reason = webDavConfirmationReason(decrypted = decrypted, freshness = freshness)
        val preview = handler.previewOrNull(backupPreviewFromEnvelope(decrypted = decrypted)) ?: return null
        return PendingImport(
            payload = decrypted.payload,
            draft = draft,
            encrypted = encrypted,
            confirmation =
                PendingBackupConfirmation(
                    message = handler.confirmMessage(reason = reason, decrypted = decrypted, freshness = freshness),
                    preview = preview,
                ),
            decrypted = decrypted,
            advanceBaseline = reason == WebDavConfirmationReason.READY,
            firstFromWriter =
                reason == WebDavConfirmationReason.READY && freshness?.isFirstFromWriter == true,
        )
    }

    /**
     * Parks a payload and its confirmation UI, returning null on success or the
     * busy status when another pending import already occupies the single slot.
     */
    private fun parkPendingImport(pending: PendingImport): WebDavStatus? {
        if (!handler.pendingGate.park(pending)) {
            return handler.errorStatus.messageStatus(R.string.msg_backup_invalid_format, WebDavCode.PENDING_BUSY)
        }
        handler.pendingConfirmationState.value = pending.confirmation
        return null
    }

    /** Starts one guarded WebDAV apply and launches its completion. */
    fun applyPendingImport() {
        if (handler.pendingGate.isInFlight()) {
            return
        }
        val pending = handler.pendingGate.beginApply() ?: return
        handler.pendingConfirmationState.value =
            pending.confirmation.copy(
                isApplying = true,
                phase = BackupRestorePhase.APPLYING,
                errorMessage = null,
            )
        handler.scope.launch { finishApply(pending) }
    }

    /** Runs the importer and routes a failed attempt back to the retained pending UI. */
    private suspend fun finishApply(pending: PendingImport) {
        importFullBackup(handler.repository, pending.payload, pending.draft).fold(
            onSuccess = { counts -> finishSuccess(pending = pending, counts = counts) },
            onFailure = { error -> finishFailure(pending = pending, error = error) },
        )
    }

    /** Advances the baseline only for a successful confirmed apply and reports real counts. */
    private suspend fun finishSuccess(pending: PendingImport, counts: BackupImportCounts) {
        val updatedDraft =
            if (pending.advanceBaseline && pending.decrypted != null) {
                draftAfterBackupImport(pending.draft, pending.decrypted, imported = true)
            } else {
                pending.draft
            }
        val summary = handler.backupSummary(counts)
        val message =
            if (pending.firstFromWriter) {
                handler.text(R.string.msg_backup_first_from_writer, summary)
            } else {
                summary
            }
        val status =
            webDavImportStatus(
                counts = counts,
                firstFromWriter = pending.firstFromWriter,
                message = message,
            )
        handler.pendingGate.applySucceeded()
        handler.pendingConfirmationState.value = null
        handler.persistWebDavSyncStatus(updatedDraft, pending.encrypted, status)
    }

    /** Keeps the pending backup for retry and shows one safe localized failure. */
    private fun finishFailure(pending: PendingImport, error: Throwable) {
        handler.errorStatus.record(spec = redactBackupSpec(NoxErrorMapper.mapBackupFailure(error)))
        handler.pendingGate.applyFailed()
        handler.pendingConfirmationState.value =
            pending.confirmation.copy(
                message = "",
                isApplying = false,
                phase = null,
                errorMessage = handler.text(R.string.backup_restore_failed_retry),
            )
    }

    /** Drops the parked WebDAV backup without applying it and clears the in-memory payload. */
    fun discardPendingImport() {
        if (handler.pendingGate.isInFlight()) {
            return
        }
        val pending = handler.pendingGate.dismiss() ?: return
        handler.pendingConfirmationState.value = null
        handler.scope.launch {
            handler.persistWebDavSyncStatus(
                pending.draft,
                pending.encrypted,
                WebDavStatus(
                    code = WebDavCode.IMPORT_CANCELLED,
                    message = handler.text(R.string.msg_backup_import_cancelled),
                ),
            )
        }
    }
}

/** Builds the localized confirmation message chosen by [reason]. */
internal fun WebDavSyncHandler.confirmMessage(
    reason: WebDavConfirmationReason,
    decrypted: DecryptedBackup,
    freshness: BackupFreshness?,
): String =
    when (reason) {
        WebDavConfirmationReason.LEGACY -> {
            text(R.string.msg_backup_legacy_confirm)
        }

        WebDavConfirmationReason.REPLAY -> {
            replayConfirmationMessage(
                decrypted = decrypted,
                freshness = freshness,
            ) { createdAt, counter, baseline ->
                text(
                    R.string.msg_backup_not_newer_confirm,
                    createdAt ?: text(R.string.backup_created_at_unknown),
                    counter,
                    baseline,
                )
            }
        }

        WebDavConfirmationReason.READY -> {
            text(R.string.msg_backup_ready_confirm)
        }
    }

/** Records one redacted failure and returns the preview, or null when decoding failed. */
internal fun WebDavSyncHandler.previewOrNull(result: Result<BackupPreview>): BackupPreview? {
    val preview = result.getOrNull()
    if (preview == null) {
        result.exceptionOrNull()?.let { error ->
            errorStatus.record(spec = redactBackupSpec(NoxErrorMapper.mapBackupFailure(error)))
        }
    }
    return preview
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
