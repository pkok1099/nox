package com.onlasdan.nox.data.repository

/**
 * Narrow full-backup selection for the ad filter and userscript configuration transfer.
 *
 * Only custom ad filters, cosmetic selectors, ad subscriptions and user scripts are
 * included; settings, bookmarks, history, tabs, downloads, passwords, saved pages and
 * search history stay out of the config file in both directions.
 */
internal val AD_BLOCK_CONFIG_SELECTION: FullBackupSelection =
    FullBackupSelection(
        favorites = false,
        bookmarks = false,
        settings = false,
        scripts = true,
        adFilters = true,
        history = false,
        tabs = false,
        downloads = false,
        savedPasswords = false,
        savedPages = false,
        searchHistory = false,
    )

/** Returns whether this selection transfers only ad filters and user scripts. */
internal fun FullBackupSelection.isAdBlockConfigOnly(): Boolean = this == AD_BLOCK_CONFIG_SELECTION
