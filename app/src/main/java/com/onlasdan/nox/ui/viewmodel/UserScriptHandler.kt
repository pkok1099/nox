package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import androidx.annotation.StringRes
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.UserScriptEntity
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.i18n.AppLanguage
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import com.onlasdan.nox.ui.error.NoxTransferErrorMapper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private const val FILTER_LIST_CONNECT_TIMEOUT_MS = 10_000
private const val FILTER_LIST_READ_TIMEOUT_MS = 12_000
private const val MAX_USER_SCRIPT_BYTES = 5 * 1024 * 1024

/**
 * Returns whether a fetched userscript body may be persisted.
 *
 * A missing or blank HTTP response is rejected so a failed or empty download can neither
 * create an empty script nor wipe a stored one. Manually entered scripts with code never
 * take this path.
 */
internal fun shouldPersistUserScriptFetchedBody(fetched: String?): Boolean = !fetched.isNullOrBlank()

/** Records one empty userscript response for diagnostics. */
internal fun recordEmptyUserscript(sourceUrl: String) {
    NoxErrorDiagnostics.record(
        area = NoxErrorArea.USER_SCRIPT,
        code = "script_empty",
        detail = "Empty userscript response from $sourceUrl",
    )
}

/**
 * Saves, refreshes and deletes user scripts, and owns the updating flag.
 */
internal class UserScriptHandler(
    private val application: Application,
    private val repository: NoxRepository,
    private val scope: CoroutineScope,
    private val onToast: (String) -> Unit,
) {
    private fun message(
        @StringRes resId: Int,
        vararg args: Any,
    ): String =
        AppLanguage.localizedString(
            base = application,
            value = repository.settings.value.language,
            id = resId,
            args = args,
        )

    private val _isUpdatingScripts = MutableStateFlow(false)

    /**
     * The current is updating scripts as a flow.
     */
    public val isUpdatingScripts: StateFlow<Boolean> = _isUpdatingScripts.asStateFlow()

    /**
     * Updates the user script.
     * @param script the script.
     */
    public fun saveUserScript(script: UserScriptEntity) {
        scope.launch {
            if (script.code.isBlank() && script.sourceUrl.startsWith("https://")) {
                saveFetchedUserScript(script = script)
            } else {
                repository.saveUserScript(script)
                onToast(message(R.string.msg_script_saved, script.name))
            }
        }
    }

    /** Fetches and saves [script], rejecting a missing or blank response before persisting it. */
    private suspend fun saveFetchedUserScript(script: UserScriptEntity) {
        _isUpdatingScripts.value = true
        val fetched = withContext(Dispatchers.IO) { fetchPlainText(script.sourceUrl) }
        _isUpdatingScripts.value = false
        when {
            shouldPersistUserScriptFetchedBody(fetched) -> {
                repository.saveUserScript(
                    script.copy(code = fetched.orEmpty(), updatedAt = System.currentTimeMillis()),
                )
                onToast(message(R.string.msg_script_downloaded_and_saved, script.name))
            }

            fetched != null -> {
                recordEmptyUserscript(script.sourceUrl)
                onToast(message(R.string.adblock_msg_script_empty))
            }

            else -> {
                onToast(message(R.string.msg_script_download_failed))
            }
        }
    }

    /**
     * Toggles the user script.
     * @param id the id.
     * @param enabled the enabled.
     */
    public fun toggleUserScript(id: Long, enabled: Boolean) {
        scope.launch { repository.setUserScriptEnabled(id, enabled) }
    }

    /**
     * Deletes the user script.
     * @param id the id.
     */
    public fun deleteUserScript(id: Long) {
        scope.launch { repository.deleteUserScript(id) }
    }

    /**
     * Refreshes one user script from its source url, true when it was updated.
     * @param s the user script to refresh.
     */
    private suspend fun refreshUserScript(s: UserScriptEntity): Boolean {
        val fetched = fetchPlainText(s.sourceUrl)
        if (!shouldPersistUserScriptFetchedBody(fetched)) {
            if (fetched != null) {
                recordEmptyUserscript(s.sourceUrl)
            }
            return false
        }
        repository.saveUserScript(s.copy(code = fetched.orEmpty(), updatedAt = System.currentTimeMillis()))
        return true
    }

    /**
     * Updates the all user scripts.
     */
    public fun updateAllUserScripts() {
        if (_isUpdatingScripts.value) {
            return
        }
        _isUpdatingScripts.value = true
        scope.launch {
            val all = repository.getUserScriptsSnapshot().filter { it.sourceUrl.startsWith("https://") }
            val ok = withContext(Dispatchers.IO) { refreshUserScripts(all) }
            if (ok > 0) {
                repository.setLastScriptUpdateAt(System.currentTimeMillis())
            }
            _isUpdatingScripts.value = false
            onToast(
                if (all.isEmpty()) {
                    message(R.string.msg_no_script_with_source)
                } else {
                    message(R.string.msg_scripts_updated, ok, all.size)
                },
            )
        }
    }

    /** Refreshes each script from its source URL; returns how many were updated. */
    private suspend fun refreshUserScripts(all: List<UserScriptEntity>): Int {
        var ok = 0
        all.forEach { s ->
            if (refreshUserScript(s)) {
                ok++
            }
        }
        return ok
    }

    private fun fetchPlainText(urlStr: String): String? {
        val fetched =
            runCatching {
                val conn =
                    (URL(urlStr).openConnection() as HttpURLConnection).apply {
                        connectTimeout = FILTER_LIST_CONNECT_TIMEOUT_MS
                        readTimeout = FILTER_LIST_READ_TIMEOUT_MS
                        setRequestProperty(HTTP_HEADER_USER_AGENT, "NoxBrowser/1.0")
                    }
                try {
                    val code = conn.responseCode
                    if (code in HTTP_SUCCESS_MIN..HTTP_SUCCESS_MAX) {
                        // Bound the read so a huge response cannot exhaust memory.
                        val buffer = ByteArray(8192)
                        val out = java.io.ByteArrayOutputStream()
                        conn.inputStream.use { input ->
                            while (true) {
                                val read = input.read(buffer)
                                if (read < 0) {
                                    break
                                }
                                if (out.size() + read > MAX_USER_SCRIPT_BYTES) {
                                    NoxErrorDiagnostics.record(
                                        area = NoxErrorArea.USER_SCRIPT,
                                        code = "script_download_too_large",
                                        detail = "Userscript exceeds the 5 MB size limit: $urlStr",
                                    )
                                    return@runCatching null
                                }
                                out.write(buffer, 0, read)
                            }
                        }
                        out.toString(Charsets.UTF_8.name())
                    } else {
                        NoxErrorDiagnostics.record(
                            area = NoxErrorArea.USER_SCRIPT,
                            code = "script_download_http",
                            detail = "HTTP $code for $urlStr",
                        )
                        null
                    }
                } finally {
                    conn.disconnect()
                }
            }
        fetched.exceptionOrNull()?.let { failure ->
            NoxErrorDiagnostics.record(
                area = NoxErrorArea.USER_SCRIPT,
                spec = NoxTransferErrorMapper.mapDownloadFailure(failure),
            )
        }
        return fetched.getOrNull()
    }
}
