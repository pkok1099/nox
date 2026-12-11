package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.local.BackupCrypto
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
     * @param draft the WebDAV sync settings draft.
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
     * passphrase is missing or too short.
     * @param draft the WebDAV sync settings draft.
     * @param payload the backup json payload.
     */
    private suspend fun sealUploadPayload(draft: WebDavSyncSettings, payload: String): Result<String> =
        withContext(Dispatchers.IO) {
            if (!draft.encryptBackup) {
                return@withContext Result.success(payload)
            }
            val passphrase = PasswordCrypto.decrypt(draft.encryptedBackupPassphrase)
            if (passphrase.length < 8) {
                return@withContext Result.failure(
                    IllegalArgumentException("Passphrase enkripsi minimal 8 karakter."),
                )
            }
            BackupCrypto.encrypt(payload, passphrase)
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
        val res = uploadBackupToWebDav(draft, plainPassword, sealed.getOrThrow())
        val status =
            res.fold(
                onSuccess = { "Unggah berhasil (HTTP $it)" },
                onFailure = { "Gagal: ${it.message ?: "error"}" },
            )
        persistWebDavSyncStatus(draft, encrypted, status, now)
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
     * Imports a downloaded WebDAV backup, or an error message when invalid.
     * @param raw the downloaded backup json.
     * @param draft the WebDAV sync settings draft.
     */
    private suspend fun importWebDavBackup(raw: String, draft: WebDavSyncSettings): String =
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
        }.getOrElse { "Format backup tidak valid." }

    /**
     * Opens a downloaded backup, decrypting it first when it is a post-quantum
     * envelope, or an error message when it cannot be opened.
     * @param raw the downloaded backup body.
     * @param draft the WebDAV sync settings draft.
     */
    private suspend fun importDownloadedBackup(raw: String, draft: WebDavSyncSettings): String {
        if (!BackupCrypto.isEncryptedEnvelope(raw)) {
            if (draft.encryptBackup) {
                return "Server menyajikan backup tidak terenkripsi padahal enkripsi aktif. " +
                    "Unduhan ditolak; periksa server atau matikan enkripsi untuk mengimpor backup polos."
            }
            return importWebDavBackup(raw, draft)
        }
        if (!draft.encryptBackup) {
            return "Backup ini terenkripsi. Aktifkan enkripsi dan isi passphrase untuk mengunduhnya."
        }
        val plain =
            withContext(Dispatchers.IO) {
                val passphrase = PasswordCrypto.decrypt(draft.encryptedBackupPassphrase)
                if (passphrase.isBlank()) {
                    null
                } else {
                    BackupCrypto.decrypt(raw, passphrase).getOrNull()
                }
            }
        if (plain == null) {
            return "Gagal membuka backup terenkripsi. Periksa passphrase."
        }
        return importWebDavBackup(plain, draft)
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
        val status =
            res.fold(
                onSuccess = { raw -> importDownloadedBackup(raw, draft) },
                onFailure = { "Gagal: ${it.message ?: "error"}" },
            )
        persistWebDavSyncStatus(draft, encrypted, status, now)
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
