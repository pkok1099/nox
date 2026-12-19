package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.AdFilterSubscriptionEntity
import com.onlasdan.nox.data.local.UserScriptEntity
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.repository.LocalSyncResult
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.i18n.AppLanguage
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import com.onlasdan.nox.ui.error.NoxTransferErrorMapper
import com.onlasdan.nox.ui.error.localized
import com.onlasdan.nox.ui.state.DnsTestState
import com.onlasdan.nox.ui.state.GlobalLoadingState
import com.onlasdan.nox.webview.WebViewPool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    val repository: NoxRepository,
    val scope: CoroutineScope,
    val application: Application,
)

internal data class LocalDataRefreshFlows(
    val isSyncingWebDav: StateFlow<Boolean>,
    val isUpdatingFilters: StateFlow<Boolean>,
    val isUpdatingScripts: StateFlow<Boolean>,
    val dnsTestState: StateFlow<DnsTestState>,
)

/**
 * Refreshes the local caches after a local data sync and reports the result.
 */
internal class LocalDataRefreshHandler(
    private val state: LocalDataRefreshState,
    private val deps: LocalDataRefreshDeps,
    private val flows: LocalDataRefreshFlows,
) {
    private fun text(
        @StringRes resId: Int,
        vararg args: Any,
    ): String =
        AppLanguage.localizedString(
            base = deps.application,
            value = state.settings.value.language,
            id = resId,
            args = args,
        )

    private fun pluralText(
        @PluralsRes resId: Int,
        quantity: Int,
        vararg args: Any,
    ): String =
        AppLanguage
            .wrap(
                base = deps.application,
                value = state.settings.value.language,
            ).resources
            .getQuantityString(resId, quantity, *args)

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
                val message =
                    if (summary.prunedMissingFiles > 0) {
                        pluralText(
                            R.plurals.msg_local_sync_done_pruned,
                            summary.prunedMissingFiles,
                            scopeLabel,
                            summary.prunedMissingFiles,
                        )
                    } else {
                        text(R.string.msg_local_sync_done, scopeLabel)
                    }
                deps.onToast(message)
            }.onFailure { err ->
                val spec = NoxTransferErrorMapper.mapLocalRefreshFailure(err)
                NoxErrorDiagnostics.record(area = NoxErrorArea.LOCAL_REFRESH, spec = spec)
                val reason = spec.localized(context = deps.application, language = state.settings.value.language)
                deps.onToast(text(R.string.msg_local_sync_failed, scopeLabel, reason))
            }
    }

    internal val manualLoadingMessage = MutableStateFlow<String?>(null)

    private val _isRefreshingLocalData = MutableStateFlow(false)

    /**
     * Whether local data is being refreshed.
     */
    public val isRefreshingLocalData: StateFlow<Boolean> = _isRefreshingLocalData.asStateFlow()

    /**
     * The current global loading state as a flow.
     */
    public val globalLoadingState: StateFlow<GlobalLoadingState> =
        combine(
            manualLoadingMessage,
            flows.isSyncingWebDav,
            flows.isUpdatingFilters,
            flows.isUpdatingScripts,
            _isRefreshingLocalData,
            flows.dnsTestState,
        ) { values ->
            val manual = values[0] as String?
            val syncingWebDav = values[1] as Boolean
            val updatingFilters = values[2] as Boolean
            val updatingScripts = values[UPDATING_SCRIPTS_INDEX] as Boolean
            val refreshingLocal = values[REFRESHING_LOCAL_INDEX] as Boolean
            val dnsTest = values[DNS_TEST_INDEX] as DnsTestState
            when {
                !manual.isNullOrBlank() -> {
                    GlobalLoadingState(
                        isLoading = true,
                        message = manual,
                        blocksInput = true,
                    )
                }

                syncingWebDav -> {
                    GlobalLoadingState(
                        isLoading = true,
                        message = text(R.string.msg_loading_sync_webdav),
                        blocksInput = true,
                    )
                }

                updatingFilters -> {
                    GlobalLoadingState(
                        isLoading = true,
                        message = text(R.string.msg_loading_update_filters),
                        blocksInput = false,
                    )
                }

                updatingScripts -> {
                    GlobalLoadingState(
                        isLoading = true,
                        message = text(R.string.msg_loading_update_scripts),
                        blocksInput = false,
                    )
                }

                refreshingLocal -> {
                    GlobalLoadingState(
                        isLoading = true,
                        message = text(R.string.msg_loading_sync_local),
                        blocksInput = false,
                    )
                }

                dnsTest.isLoading -> {
                    GlobalLoadingState(
                        isLoading = true,
                        message = text(R.string.msg_loading_test_dns),
                        blocksInput = false,
                    )
                }

                else -> {
                    com.onlasdan.nox.ui.state
                        .GlobalLoadingState()
                }
            }
        }.stateIn(
            deps.scope,
            SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS),
            com.onlasdan.nox.ui.state
                .GlobalLoadingState(),
        )

    internal suspend inline fun <T> withGlobalLoading(message: String, block: () -> T): T {
        manualLoadingMessage.value = message
        return try {
            block()
        } finally {
            if (manualLoadingMessage.value == message) {
                manualLoadingMessage.value = null
            }
        }
    }

    /**
     * Performs the refresh local data operation.
     * @param scopeLabel the scope label.
     */
    public fun refreshLocalData(scopeLabel: String = text(R.string.msg_scope_local_data)) {
        if (_isRefreshingLocalData.value) {
            return
        }
        _isRefreshingLocalData.value = true
        deps.scope.launch {
            val startedAt = System.currentTimeMillis()
            val result =
                withContext(Dispatchers.IO) {
                    runCatching { deps.repository.syncLocalEntities() }
                }
            refreshLocalCaches(startedAt)
            _isRefreshingLocalData.value = false
            showLocalDataRefreshResult(scopeLabel, result)
        }
    }
}
