package com.onlasdan.nox.ui.viewmodel

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.HomepageMode
import com.onlasdan.nox.i18n.AppLanguage

/**
 * Resolves a string resource using the language stored in [BrowserState.settings].
 *
 * View-model and handler code must use this helper instead of `application.getString` so toast,
 * dialog and status messages follow the in-app language. It wraps the application context with
 * the stored locale, so it does not depend on `Locale.getDefault()`; Compose UI keeps using
 * `stringResource`. Compose screens receive the wrapped activity context from
 * `MainActivity.attachBaseContext`.
 * @param resId the string resource id.
 * @param args the format arguments for the string resource.
 * @return the localized string.
 */
internal fun BrowserState.localizedString(
    @StringRes resId: Int,
    vararg args: Any,
): String =
    AppLanguage.localizedString(
        base = application,
        value = settings.value.language,
        id = resId,
        args = args,
    )

/**
 * Resolves a plural string resource using the language stored in [BrowserState.settings].
 *
 * Uses the same locale-wrapped context as [localizedString] so plural messages follow the
 * in-app language without depending on `Locale.getDefault()`.
 * @param resId the plural resource id.
 * @param quantity the quantity used to select the plural form.
 * @param args the format arguments for the plural item.
 * @return the localized plural string.
 */
internal fun BrowserState.localizedQuantityString(
    @PluralsRes resId: Int,
    quantity: Int,
    vararg args: Any,
): String =
    AppLanguage
        .wrap(
            base = application,
            value = settings.value.language,
        ).resources
        .getQuantityString(resId, quantity, *args)

/**
 * Returns the string resource of the display label for a homepage mode.
 *
 * The enum's own [HomepageMode.label] stays the persisted/compatibility value;
 * pickers and settings display this localized resource instead.
 * @param mode the homepage mode.
 * @return the string resource id for the mode label.
 */
@StringRes
internal fun homepageModeLabelRes(mode: HomepageMode): Int =
    when (mode) {
        HomepageMode.DEFAULT -> R.string.msg_homepage_default
        HomepageMode.BLANK -> R.string.msg_blank_page_title
        HomepageMode.BOOKMARKS -> R.string.bookmarks_title
        HomepageMode.WEBPAGE -> R.string.msg_homepage_webpage
    }
