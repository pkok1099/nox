package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.R
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import kotlinx.coroutines.launch

/** Diagnostic code recorded when a saved password cannot be stored. */
internal const val PASSWORD_SAVE_FAILED_CODE: String = "password_save_failed"

/** Fixed detail used when the failure exposes no exception class name. */
private const val PASSWORD_SAVE_FAILURE_FALLBACK: String = "unknown_failure"

/**
 * Returns the only failure detail stored for a failed password save: the
 * exception class name. Exception messages, URLs, usernames, passwords and
 * saved entity contents are never included.
 */
internal fun passwordSaveFailureDetail(failure: Throwable): String =
    failure::class.java.simpleName.ifBlank { PASSWORD_SAVE_FAILURE_FALLBACK }

/** Records the single safe diagnostic entry for a failed password save. */
internal fun recordPasswordSaveFailure(failure: Throwable) {
    NoxErrorDiagnostics.record(
        area = NoxErrorArea.PASSWORD,
        code = PASSWORD_SAVE_FAILED_CODE,
        detail = passwordSaveFailureDetail(failure),
    )
}

/** Records one safe diagnostic when [result] failed; a success leaves no entry. */
internal fun recordPasswordSaveFailureIfFailed(result: Result<Unit>) {
    result.exceptionOrNull()?.let { failure -> recordPasswordSaveFailure(failure) }
}

/**
 * Saves and deletes passwords and never-save domains.
 */
internal class PasswordHandler(private val state: BrowserState) {
    /**
     * Updates the password entry.
     */
    public fun savePasswordEntry(
        id: Long = 0L,
        title: String,
        url: String,
        username: String = "",
        password: String,
    ) {
        state.scope.launch {
            val res =
                state.repository.savePassword(
                    id = id,
                    title = title,
                    url = url,
                    username = username,
                    plainPassword = password,
                )
            recordPasswordSaveFailureIfFailed(res)
            if (res.isSuccess) {
                state.showToast(state.localizedString(R.string.msg_password_saved))
            } else {
                state.showToast(state.localizedString(TOAST_ENCRYPTION_FAILED))
            }
        }
    }

    /**
     * Deletes the password entry.
     * @param id the id.
     */
    public fun deletePasswordEntry(id: Long) {
        state.scope.launch { state.repository.deletePassword(id) }
    }

    /**
     * Inserts the never save password domain.
     * @param domain the domain.
     */
    public fun addNeverSavePasswordDomain(domain: String) {
        val clean =
            domain
                .trim()
                .lowercase()
                .removePrefix(HTTPS_SCHEME_PREFIX)
                .removePrefix(HTTP_SCHEME_PREFIX)
                .substringBefore("/")
                .trim()
                .trimEnd('.')
                .trimStart('.')
                .removePrefix("www.")
        if (clean.isEmpty()) {
            return
        }
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                cfg.copy(neverSavePasswordDomains = (cfg.neverSavePasswordDomains + clean).distinct())
            }
        }
    }

    /**
     * Deletes the never save password domain.
     * @param domain the domain.
     */
    public fun removeNeverSavePasswordDomain(domain: String) {
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                cfg.copy(neverSavePasswordDomains = cfg.neverSavePasswordDomains.filterNot { it == domain })
            }
        }
    }

    /**
     * Performs the accept pending password save operation.
     */
    public fun acceptPendingPasswordSave() {
        val p = state.pendingPasswordSaveMutable.value ?: return
        state.pendingPasswordSaveMutable.value = null
        savePasswordEntry(0L, p.domain, p.url, p.username, p.password)
    }

    /**
     * Performs the never pending password save operation.
     */
    public fun neverPendingPasswordSave() {
        val p = state.pendingPasswordSaveMutable.value ?: return
        state.pendingPasswordSaveMutable.value = null
        addNeverSavePasswordDomain(p.domain)
        state.showToast(state.localizedString(R.string.msg_domain_added_exclusion, p.domain))
    }

    /**
     * Performs the dismiss pending password save operation.
     */
    public fun dismissPendingPasswordSave() {
        state.pendingPasswordSaveMutable.value = null
    }
}
