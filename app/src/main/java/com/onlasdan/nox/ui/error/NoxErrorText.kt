package com.onlasdan.nox.ui.error

import android.content.Context
import com.onlasdan.nox.i18n.AppLanguage

/**
 * Resolves [UserErrorSpec] through the shared locale-aware string helper.
 * @param context the base context used to read the string resource.
 * @param language the stored language value.
 */
@Suppress("SpreadOperator")
public fun UserErrorSpec.localized(context: Context, language: String?): String =
    if (formatArgs.isEmpty()) {
        AppLanguage.localizedString(base = context, value = language, id = messageRes)
    } else {
        AppLanguage.localizedString(context, language, messageRes, *formatArgs.toTypedArray())
    }
