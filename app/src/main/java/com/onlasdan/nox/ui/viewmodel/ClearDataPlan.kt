package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.model.ClearDataSelection

/**
 * The operations derived from a clear data selection.
 */
internal data class ClearDataPlan(
    /** Whether cache must be cleared. */
    val cache: Boolean,
    /** Whether form data must be cleared. */
    val formData: Boolean,
    /** Whether web storage must be cleared. */
    val webStorage: Boolean,
    /** Whether cookies must be cleared. */
    val cookies: Boolean,
    /** Whether history must be cleared. */
    val history: Boolean,
    /** Whether the last closed tab must be cleared. */
    val closedTabs: Boolean,
)

/**
 * Maps a clear data selection to the operations that must run.
 * @param selection the selection.
 * @return the operations to execute.
 */
internal fun clearDataPlan(selection: ClearDataSelection): ClearDataPlan =
    ClearDataPlan(
        cache = selection.cache || selection.appCache,
        formData = selection.formData,
        webStorage = selection.webStorage,
        cookies = selection.cookies,
        history = selection.history,
        closedTabs = selection.closedTabs,
    )
