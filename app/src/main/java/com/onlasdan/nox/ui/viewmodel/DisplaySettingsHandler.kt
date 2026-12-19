package com.onlasdan.nox.ui.viewmodel

import kotlinx.coroutines.launch

/**
 * Selects text size, orientation, language, font and display toggles.
 */
internal class DisplaySettingsHandler(
    private val state: BrowserState,
    private val sheetHandler: SheetHandler,
) {
    /**
     * Performs the select text size percent operation.
     * @param percent the percent.
     */
    public fun selectTextSizePercent(percent: Int) {
        val clamped = percent.coerceIn(MIN_TEXT_SIZE_PERCENT, MAX_TEXT_SIZE_PERCENT)
        state.scope.launch {
            state.repository.updateSettings {
                it.copy(siteConfig = it.siteConfig.copy(textSizePercent = clamped))
            }
        }
        sheetHandler.popSheet()
    }

    /**
     * Performs the select orientation operation.
     * @param choice the choice.
     */
    public fun selectOrientation(choice: String) {
        state.scope.launch {
            state.repository.updateSettings { it.copy(orientation = choice) }
        }
        sheetHandler.popSheet()
    }

    /**
     * Persists the selected language and closes the picker sheet.
     *
     * The stored value stays the legacy `"Indonesian"`/`"English"` so backups remain compatible;
     * the activity observer applies the locale and recreates exactly once.
     * @param choice the chosen language value.
     */
    public fun selectLanguage(choice: String) {
        state.scope.launch {
            state.repository.updateSettings { it.copy(language = choice) }
        }
        sheetHandler.popSheet()
    }

    /**
     * Performs the select font operation.
     * @param choice the choice.
     */
    public fun selectFont(choice: String) {
        state.scope.launch {
            state.repository.updateSettings { it.copy(fontChoice = choice) }
        }
        sheetHandler.popSheet()
    }

    /**
     * Toggles the show images.
     */
    public fun toggleShowImages() {
        state.scope.launch {
            state.repository.updateSettings { it.copy(showImages = !it.showImages) }
        }
    }

    /**
     * Toggles the show sniffer button.
     */
    public fun toggleShowSnifferButton() {
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                cfg.copy(advanced = cfg.advanced.copy(showSnifferButton = !cfg.advanced.showSnifferButton))
            }
        }
    }

    /**
     * Toggles the go back without reloading.
     */
    public fun toggleGoBackWithoutReloading() {
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                cfg.copy(
                    siteConfig = cfg.siteConfig.copy(goBackWithoutReloading = !cfg.siteConfig.goBackWithoutReloading),
                )
            }
        }
    }

    /**
     * Toggles the desktop site global.
     */
    public fun toggleDesktopSiteGlobal() {
        state.scope.launch {
            state.repository.updateSettings { it.copy(desktopSiteGlobal = !it.desktopSiteGlobal) }
        }
    }
}
