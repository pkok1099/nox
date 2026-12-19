package com.onlasdan.nox.i18n

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import androidx.annotation.StringRes
import java.util.Locale

/**
 * Resolves the in-app language, builds locale-aware contexts and localizes non-Compose strings.
 *
 * The persisted source of truth is the `language` field of
 * [com.onlasdan.nox.data.model.NoxSettings], whose legacy values are `"Indonesian"` and
 * `"English"`. Bare language codes are accepted so callers can pass a value or a tag. Null, blank,
 * unknown and mixed-case values resolve to a canonical value; anything that is not English falls
 * back to Indonesian.
 *
 * Compose UI resolves resources through `stringResource` with the activity context that
 * `MainActivity.attachBaseContext` wraps via [wrap]. Non-Compose code (view models, handlers and
 * root helpers) must use [localizedString] with the stored language value instead of
 * `application.getString` so the result does not depend on `Locale.getDefault()`.
 *
 * `MainActivity.attachBaseContext` also calls `Locale.setDefault` with the resolved locale so
 * date and number formatting follows the app language. That effect is process-wide by design.
 */
public object AppLanguage {
    private const val TAG_INDONESIAN = "id"
    private const val TAG_ENGLISH = "en"
    private const val ENGLISH_VALUE = "english"
    private const val ENGLISH_TAG = "en"
    private val indonesianLocale: Locale = Locale.forLanguageTag(TAG_INDONESIAN)
    private val englishLocale: Locale = Locale.ENGLISH

    /**
     * Returns the canonical language tag (`"id"` or `"en"`) for a stored value or tag.
     *
     * Accepts `"Indonesian"`, `"English"`, `"id"`, `"in"` and `"en"` case-insensitively, trimming
     * whitespace. Null, blank and unknown values fall back to Indonesian (`"id"`).
     * @param value the stored settings value or language tag.
     * @return the canonical language tag.
     */
    public fun tagFor(value: String?): String {
        val normalized = value?.trim()?.lowercase(Locale.ROOT)
        return if (normalized == ENGLISH_VALUE || normalized == ENGLISH_TAG) {
            TAG_ENGLISH
        } else {
            TAG_INDONESIAN
        }
    }

    /**
     * Returns the locale for a stored language value or tag.
     *
     * The result always matches [tagFor], so `"English"`, `"en"` and any unknown value resolve to
     * the same locale they would produce as a tag.
     * @param value the stored settings value or language tag.
     * @return the locale for [value].
     */
    public fun localeFor(value: String?): Locale = localeForTag(tagFor(value = value))

    /**
     * Returns the locale for a canonical language tag.
     *
     * English resolves to `Locale.ENGLISH`; Indonesian and any unrecognized tag resolve to the
     * Indonesian locale.
     * @param tag the canonical language tag.
     * @return the locale for [tag].
     */
    public fun localeForTag(tag: String?): Locale =
        if (tagFor(value = tag) == TAG_ENGLISH) {
            englishLocale
        } else {
            indonesianLocale
        }

    /**
     * Returns whether the activity must be recreated to apply a settings language.
     *
     * The check is symmetric and idempotent: once the settings value and the applied tag resolve
     * to the same tag, following calls return `false`, so an observer that compares against the
     * mirrored tag cannot trigger a recreate loop.
     * @param settingsValue the language value currently stored in settings.
     * @param appliedTag the language tag currently applied (or mirrored for startup).
     * @return whether the applied locale differs from the stored setting.
     */
    public fun needsRecreate(settingsValue: String?, appliedTag: String?): Boolean =
        tagFor(value = settingsValue) != tagFor(value = appliedTag)

    /**
     * Wraps [base] with a configuration whose locale is resolved from [value].
     *
     * The wrapper only affects resource resolution for the returned context (including layout
     * direction); it does not change the process default locale. The default locale is set once in
     * `MainActivity.attachBaseContext` so date/number formatting follows the app too.
     * @param base the context whose configuration is copied.
     * @param value the stored settings value or language tag.
     * @return a context that resolves resources in the resolved locale.
     */
    public fun wrap(base: Context, value: String?): Context {
        val locale = localeFor(value = value)
        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(locale)
        configuration.setLayoutDirection(locale)
        return ContextWrapper(base.createConfigurationContext(configuration))
    }

    /**
     * Resolves a string resource in the locale of [value], independent of the process locale.
     *
     * Use this helper for user-facing messages produced outside Compose (view models, handlers and
     * root helpers). Compose code keeps using `stringResource`/`pluralStringResource` with the
     * wrapped activity context; plural resources can be read from `wrap(base, value).resources`.
     * @param base the context used to read the resource.
     * @param value the stored settings value or language tag.
     * @param id the string resource id.
     * @param args the format arguments for the string resource.
     * @return the localized string.
     */
    public fun localizedString(
        base: Context,
        value: String? = null,
        @StringRes id: Int,
        vararg args: Any,
    ): String {
        val localized = wrap(base = base, value = value)
        return if (args.isEmpty()) {
            localized.getString(id)
        } else {
            localized.getString(id, *args)
        }
    }
}
