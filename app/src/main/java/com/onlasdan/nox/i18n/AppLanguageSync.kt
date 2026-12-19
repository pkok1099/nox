package com.onlasdan.nox.i18n

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.flowWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.onlasdan.nox.MainActivity
import com.onlasdan.nox.data.model.NoxSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Synchronizes the activity locale with the language stored in settings.
 *
 * The settings repository is the source of truth; [AppLanguageStore] is only a startup cache read
 * by `attachBaseContext`. This function writes the mirror and recreates [activity] only when the
 * tag derived from [settingsLanguage] differs from the mirrored tag. Calling it again after the
 * recreate compares equal tags and does nothing, so it is idempotent and cannot loop.
 *
 * `recreate()` stops the activity without calling `onUserLeaveHint` and without setting
 * `isFinishing`, so the F4-04 clear-on-exit gate does not clear browsing data.
 * @param activity the browser activity whose locale is synchronized.
 * @param settingsLanguage the language value currently stored in settings.
 */
internal fun syncActivityLanguage(activity: MainActivity, settingsLanguage: String?) {
    val targetTag = AppLanguage.tagFor(value = settingsLanguage)
    if (targetTag == AppLanguageStore.readTag(context = activity)) {
        return
    }
    AppLanguageStore.writeTag(context = activity, value = targetTag)
    activity.recreate()
}

/**
 * Observes the loaded settings and applies the stored language once settings are available.
 *
 * The observer follows the settings flow rather than a picker callback, so changes from the
 * picker, backup restore and WebDAV import take the same synchronization path. The
 * `settingsLoaded` gate prevents reacting to the default Indonesian value before DataStore has
 * loaded the real setting, which would otherwise flip English users back and recreate twice.
 * Collection is limited to the started lifecycle so a backgrounded activity is not recreated.
 * @param activity the browser activity whose locale is synchronized.
 * @param settingsLoaded whether the settings have finished loading.
 * @param settings the current settings flow.
 */
internal fun observeLanguageChanges(
    activity: MainActivity,
    settingsLoaded: Flow<Boolean>,
    settings: Flow<NoxSettings>,
) {
    activity.lifecycleScope.launch {
        combineLanguage(settingsLoaded = settingsLoaded, settings = settings)
            .flowWithLifecycle(activity.lifecycle, Lifecycle.State.STARTED)
            .collect { language -> syncActivityLanguage(activity = activity, settingsLanguage = language) }
    }
}

/** Combines the load flag with the stored language and drops values observed before load. */
private fun combineLanguage(settingsLoaded: Flow<Boolean>, settings: Flow<NoxSettings>): Flow<String> =
    combine(settingsLoaded, settings) { loaded, value ->
        loaded to value.language
    }.filter { (loaded, _) -> loaded }
        .map { (_, language) -> language }
