package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.AdFilterSubscriptionEntity
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.i18n.AppLanguage
import com.onlasdan.nox.network.AdBlockerEngine
import com.onlasdan.nox.runQuietly
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import com.onlasdan.nox.ui.error.NoxTransferErrorMapper
import com.onlasdan.nox.ui.error.localized
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val ONE_DAY_MILLIS = 24L * 60 * 60 * 1000
private const val THREE_DAYS_MILLIS = 3L * 24L * 60 * 60 * 1000
private const val ONE_WEEK_MILLIS = 7L * 24L * 60 * 60 * 1000
private const val ONE_HOUR_MILLIS = 60L * 60 * 1000
private const val FILTER_AUTO_UPDATE_INITIAL_DELAY_MS = 10_000L

internal fun isOnUnmeteredWifi(application: Application): Boolean {
    val cm = application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val network = cm?.activeNetwork
    val caps = network?.let { cm.getNetworkCapabilities(it) }
    val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    val isUnmetered =
        caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true ||
            caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == true
    return hasInternet && isUnmetered
}

/** Records an empty filter list response. */
internal fun recordEmptyFilter(url: String) {
    NoxErrorDiagnostics.record(
        area = NoxErrorArea.AD_FILTER,
        code = "filter_empty",
        detail = "Empty filter list from $url",
    )
}

/**
 * Downloads and refreshes ad filter subscriptions, and owns the updating flag.
 */
internal class AdFilterSubscriptionHandler(
    private val application: Application,
    private val repository: NoxRepository,
    private val scope: CoroutineScope,
    private val onToast: (String) -> Unit,
) {
    private val _isUpdatingFilters = MutableStateFlow(false)

    /**
     * The current is updating filters as a flow.
     */
    public val isUpdatingFilters: StateFlow<Boolean> = _isUpdatingFilters.asStateFlow()

    private fun message(
        resId: Int,
        quantity: Int? = null,
        vararg args: Any,
    ): String =
        if (quantity == null) {
            AppLanguage.localizedString(
                base = application,
                value = repository.settings.value.language,
                id = resId,
                args = args,
            )
        } else {
            AppLanguage
                .wrap(
                    base = application,
                    value = repository.settings.value.language,
                ).resources
                .getQuantityString(resId, quantity, *args)
        }

    private val updateIntervalByLabel =
        mapOf(
            "every day" to ONE_DAY_MILLIS,
            "every 3 days" to THREE_DAYS_MILLIS,
            "every week" to ONE_WEEK_MILLIS,
        )

    private suspend fun downloadAdFilterSubscription(name: String, url: String) {
        val res = withContext(Dispatchers.IO) { runCatching { AdBlockerEngine.downloadFilterList(url) } }
        res
            .onSuccess { (text, count) ->
                repository.saveAdSubscription(
                    AdFilterSubscriptionEntity(
                        name = name,
                        url = url,
                        enabled = true,
                        ruleCount = count,
                        rulesText = text,
                        lastUpdatedAt = System.currentTimeMillis(),
                    ),
                )
                repository.updateSettings { it.copy(adBlockingEnabled = true) }
                onToast(message(R.plurals.msg_ad_filter_loaded, count, name, count))
            }.onFailure { err ->
                val spec = NoxTransferErrorMapper.mapFilterDownloadFailure(err)
                NoxErrorDiagnostics.record(area = NoxErrorArea.AD_FILTER, spec = spec)
                onToast(spec.localized(context = application, language = repository.settings.value.language))
            }
    }

    /**
     * Inserts the ad filter subscription.
     * @param name the name.
     * @param url the url.
     */
    public fun addAdFilterSubscription(name: String, url: String) {
        if (_isUpdatingFilters.value) {
            return
        }
        _isUpdatingFilters.value = true
        scope.launch {
            downloadAdFilterSubscription(name, url)
            _isUpdatingFilters.value = false
        }
    }

    /**
     * Refreshes the ad subscriptions that are due for an update.
     * @param intervalMs the auto update interval in milliseconds.
     */
    private suspend fun refreshDueAdSubscriptions(intervalMs: Long) {
        val prefs = repository.getAppPreferencesSnapshot()
        val now = System.currentTimeMillis()
        val subs = repository.getAdSubscriptionsSnapshot().filter { it.enabled && it.url.isNotBlank() }
        val due = now - prefs.lastFilterUpdateAt >= intervalMs || subs.any { it.rulesText.isBlank() }
        val hasDueSubscription = subs.isNotEmpty() && due
        if (hasDueSubscription && refreshAdSubscriptions(subs)) {
            repository.setLastFilterUpdateAt(System.currentTimeMillis())
        }
    }

    /** Refreshes each due subscription; returns true when any of them was updated. */
    private suspend fun refreshAdSubscriptions(subs: List<AdFilterSubscriptionEntity>): Boolean {
        var updatedAny = false
        subs.forEach { sub ->
            if (refreshAdSubscription(sub)) {
                updatedAny = true
            }
        }
        return updatedAny
    }

    /**
     * Runs one periodic ad filter auto update tick.
     */
    private suspend fun runPeriodicFilterUpdateTick() {
        runQuietly {
            val cfg = repository.getSettingsSnapshot()
            val intervalMs = updateIntervalByLabel[cfg.scriptsUpdateInterval.lowercase()]
            if (intervalMs != null) {
                val shouldAutoUpdate =
                    cfg.adBlockingEnabled && !_isUpdatingFilters.value && isOnUnmeteredWifi(application)
                if (shouldAutoUpdate) {
                    refreshDueAdSubscriptions(intervalMs)
                }
            }
        }
    }

    /**
     * Starts the periodic ad filter auto update loop.
     */
    public fun startPeriodicFilterAutoUpdate() {
        scope.launch(Dispatchers.IO) {
            delay(FILTER_AUTO_UPDATE_INITIAL_DELAY_MS)
            while (isActive) {
                runPeriodicFilterUpdateTick()
                delay(ONE_HOUR_MILLIS)
            }
        }
    }

    /**
     * Refreshes one ad subscription, true when it was updated.
     * @param sub the subscription to refresh.
     */
    private suspend fun refreshAdSubscription(sub: AdFilterSubscriptionEntity): Boolean {
        val result = runCatching { AdBlockerEngine.downloadFilterList(sub.url) }
        result.exceptionOrNull()?.let { failure ->
            val spec = NoxTransferErrorMapper.mapFilterDownloadFailure(failure)
            NoxErrorDiagnostics.record(area = NoxErrorArea.AD_FILTER, spec = spec)
        }
        return result.getOrNull()?.let { (text, count) ->
            // A blank body must not wipe the stored ruleset.
            if (text.isBlank()) {
                recordEmptyFilter(sub.url)
                false
            } else {
                repository.saveAdSubscription(
                    sub.copy(
                        ruleCount = count,
                        rulesText = text,
                        lastUpdatedAt = System.currentTimeMillis(),
                    ),
                )
                true
            }
        } ?: false
    }

    /**
     * Updates the all ad subscriptions.
     */
    public fun updateAllAdSubscriptions() {
        if (_isUpdatingFilters.value) {
            return
        }
        _isUpdatingFilters.value = true
        scope.launch {
            val list = repository.getAdSubscriptionsSnapshot()
            var updatedCount = 0
            withContext(Dispatchers.IO) {
                list.forEach { sub ->
                    if (refreshAdSubscription(sub)) {
                        updatedCount++
                    }
                }
            }
            if (updatedCount > 0) {
                repository.setLastFilterUpdateAt(System.currentTimeMillis())
            }
            _isUpdatingFilters.value = false
            onToast(message(R.plurals.msg_ad_filters_updated, list.size, updatedCount, list.size))
        }
    }
}
