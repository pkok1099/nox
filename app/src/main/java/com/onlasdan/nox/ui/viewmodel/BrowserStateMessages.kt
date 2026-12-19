package com.onlasdan.nox.ui.viewmodel

import androidx.annotation.StringRes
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
