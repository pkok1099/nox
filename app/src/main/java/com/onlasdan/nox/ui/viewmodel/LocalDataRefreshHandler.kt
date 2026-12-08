package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.local.AdFilterSubscriptionEntity
import com.onlasdan.nox.data.local.UserScriptEntity
import com.onlasdan.nox.data.repository.LocalSyncResult
import com.onlasdan.nox.data.repository.NoxSettings
import com.onlasdan.nox.webview.WebViewPool
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

private const val MIN_REFRESH_DURATION_MS = 300L

internal data class LocalDataRefreshState(
    val settings: StateFlow<NoxSettings>,
    val adFilterSubscriptions: StateFlow<List<AdFilterSubscriptionEntity>>,
    val userScripts: StateFlow<List<UserScriptEntity>>,
)

internal data class LocalDataRefreshDeps(
    val cacheHandler: CacheHandler,
    val rebuildAdBlocker: (NoxSettings, List<AdFilterSubscriptionEntity>) -> Unit,
    val getWebViewPool: () -> WebViewPool?,
    val onToast: (String) -> Unit,
)

/**
 * Refreshes the local caches after a local data sync and reports the result.
 */
internal class LocalDataRefreshHandler(
    private val state: LocalDataRefreshState,
    private val deps: LocalDataRefreshDeps,
) {
    /**
     * Refreshes the caches after a local data sync and waits out the minimum duration.
     * @param startedAt the sync start timestamp.
     */
    public suspend fun refreshLocalCaches(startedAt: Long) {
        deps.cacheHandler.refreshCacheSize()
        deps.rebuildAdBlocker(state.settings.value, state.adFilterSubscriptions.value)
        deps.getWebViewPool()?.updateUserScripts(state.userScripts.value)
        val elapsed = System.currentTimeMillis() - startedAt
        if (elapsed < MIN_REFRESH_DURATION_MS) {
            delay(MIN_REFRESH_DURATION_MS - elapsed)
        }
    }

    /**
     * Shows the toast for a local data sync result.
     * @param scopeLabel the sync scope label.
     * @param result the local sync result.
     */
    public fun showLocalDataRefreshResult(scopeLabel: String, result: Result<LocalSyncResult>) {
        result
            .onSuccess { summary ->
                val suffix =
                    if (summary.prunedMissingFiles > 0) {
                        " (${summary.prunedMissingFiles} file hilang dibersihkan)"
                    } else {
                        ""
                    }
                deps.onToast("$scopeLabel tersinkron$suffix.")
            }.onFailure { err ->
                deps.onToast("Gagal menyinkronkan $scopeLabel: ${err.message ?: "kesalahan"}")
            }
    }
}
