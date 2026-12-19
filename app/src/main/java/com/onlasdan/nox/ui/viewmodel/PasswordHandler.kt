package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.R
import kotlinx.coroutines.launch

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
