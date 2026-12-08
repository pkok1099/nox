package com.onlasdan.nox

import com.onlasdan.nox.data.model.AdvancedSettings
import com.onlasdan.nox.data.model.UrlFieldContent
import com.onlasdan.nox.ui.screens.AdBlockingScreenActions
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel

internal fun AdBlockingScreenActions.withFiltersActions(viewModel: BrowserViewModel): AdBlockingScreenActions =
    copy(
        onToggleEnabled = viewModel.adBlockingHandler::toggleAdBlocking,
        onToggleBuiltin = viewModel.adBlockingHandler::toggleBuiltinAdFilters,
        onAddCustomFilter = viewModel.adBlockingHandler::addCustomAdFilter,
        onRemoveCustomFilter = viewModel.adBlockingHandler::removeCustomAdFilter,
        onRemoveCosmeticSelector = viewModel.adBlockingHandler::removeCosmeticAdSelector,
        onAddSubscription = viewModel.adFilterSubscriptionHandler::addAdFilterSubscription,
        onToggleSubscription = viewModel.adBlockingHandler::toggleAdSubscription,
        onDeleteSubscription = viewModel.adBlockingHandler::deleteAdSubscription,
        onUpdateAllSubscriptions = viewModel.adFilterSubscriptionHandler::updateAllAdSubscriptions,
        onStartMarkAsAd = viewModel.adBlockingHandler::startMarkAsAd,
    )

/** Toggles one boolean field in [AdvancedSettings] by its key. */
internal fun toggleAdvancedSetting(advanced: AdvancedSettings, key: String): AdvancedSettings =
    when (key) {
        "saveData" -> advanced.copy(saveData = !advanced.saveData)
        "sniffer" -> advanced.copy(showSnifferButton = !advanced.showSnifferButton)
        "webdebug" -> advanced.copy(enableWebpageDebugging = !advanced.enableWebpageDebugging)
        "predBack" -> advanced.copy(disablePredictiveBackGesture = !advanced.disablePredictiveBackGesture)
        else -> toggleAdvancedSettingMore(advanced, key)
    }

/** Toggles the remaining advanced settings keys. */
internal fun toggleAdvancedSettingMore(advanced: AdvancedSettings, key: String): AdvancedSettings =
    when (key) {
        "customTabs" -> advanced.copy(disableCustomTabs = !advanced.disableCustomTabs)
        "safeBrowsing" -> advanced.copy(disableSafeBrowsing = !advanced.disableSafeBrowsing)
        "sslWarn" -> advanced.copy(ignoreSslWarnings = !advanced.ignoreSslWarnings)
        else -> advanced
    }

/** Cycles the URL field content mode between domain and full URL. */
internal fun cycleUrlFieldContent(current: UrlFieldContent): UrlFieldContent =
    if (current == UrlFieldContent.DOMAIN) {
        UrlFieldContent.FULL_URL
    } else {
        UrlFieldContent.DOMAIN
    }

/** Cycles the backdrop style between Blur and Solid. */
internal fun toggleBackdropStyle(current: String): String =
    if (current == "Blur") {
        "Solid"
    } else {
        "Blur"
    }

/** Coerces a UI font scale percent into the supported range. */
internal fun coerceUiFontScale(percent: Int): Int =
    percent.coerceIn(MIN_UI_FONT_SCALE_PERCENT, MAX_UI_FONT_SCALE_PERCENT)

/** Coerces a web text size percent into the supported range. */
internal fun coerceWebTextSize(percent: Int): Int =
    percent.coerceIn(MIN_WEB_TEXT_SIZE_PERCENT, MAX_WEB_TEXT_SIZE_PERCENT)
