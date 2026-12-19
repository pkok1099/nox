package com.onlasdan.nox.i18n

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Small SharedPreferences mirror of the chosen language tag for startup locale setup.
 *
 * [com.onlasdan.nox.data.model.NoxSettings.language] remains the source of truth. This mirror is
 * written by [syncActivityLanguage] whenever the loaded setting changes and read by
 * `MainActivity.attachBaseContext` before DataStore finishes loading. Unknown or missing values
 * resolve to Indonesian.
 */
internal object AppLanguageStore {
    private const val PREFS_NAME = "nox_locale"
    private const val KEY_LANGUAGE_TAG = "language_tag"

    /**
     * Returns the persisted canonical language tag, defaulting to Indonesian.
     * @param context the context used to read the private preferences.
     * @return the canonical tag (`"id"` or `"en"`).
     */
    fun readTag(context: Context): String =
        AppLanguage.tagFor(value = preferences(context = context).getString(KEY_LANGUAGE_TAG, null))

    /**
     * Persists the canonical tag of [value] so the next activity start uses it immediately.
     *
     * `apply()` updates the in-memory preferences synchronously, so the activity recreated right
     * after this call reads the new tag; the disk write finishes in the background.
     * @param context the context used to write the private preferences.
     * @param value the language value or tag to mirror.
     */
    fun writeTag(context: Context, value: String) {
        preferences(context = context).edit {
            putString(KEY_LANGUAGE_TAG, AppLanguage.tagFor(value = value))
        }
    }

    /** Returns the private locale preferences for [context]. */
    private fun preferences(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
