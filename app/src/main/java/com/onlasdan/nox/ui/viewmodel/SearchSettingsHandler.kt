package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.HomepageMode
import com.onlasdan.nox.data.model.SearchEngine
import com.onlasdan.nox.data.model.UserAgentPreset
import com.onlasdan.nox.network.SearchSuggestionService
import com.onlasdan.nox.ui.state.NoxSheet
import kotlinx.coroutines.launch

/**
 * Selects the user agent, search engine and homepage.
 */
internal class SearchSettingsHandler(
    private val state: BrowserState,
    private val sheetHandler: SheetHandler,
) {
    /**
     * Performs the select user agent operation.
     * @param name the name.
     */
    public fun selectUserAgent(name: String) {
        state.scope.launch {
            state.repository.updateSettings { it.copy(userAgentName = name) }
        }
        sheetHandler.popSheet()
    }

    /**
     * Inserts the custom user agent.
     * @param nameAndUa the name and ua.
     */
    public fun addCustomUserAgent(nameAndUa: String) {
        val trimmed = nameAndUa.trim()
        if (trimmed.isEmpty()) {
            state.showToast(state.localizedString(R.string.msg_custom_user_agent_required))
            return
        }
        val label = userAgentLabel(trimmed)
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                val list =
                    cfg.customUserAgents.filterNot { it.name == label } +
                        UserAgentPreset(label, trimmed, isCustom = true)
                cfg.copy(customUserAgents = list, userAgentName = label)
            }
        }
        sheetHandler.popSheet() // close custom input
        sheetHandler.popSheet() // close picker
    }

    /**
     * Shortens a custom user agent label to the maximum length.
     * @param trimmed the trimmed user agent text.
     */
    private fun userAgentLabel(trimmed: String): String =
        if (trimmed.length > MAX_USER_AGENT_LABEL_LENGTH) {
            trimmed.take(MAX_USER_AGENT_LABEL_LENGTH) + "…"
        } else {
            trimmed
        }

    /**
     * Performs the select search engine operation.
     * @param name the name.
     */
    public fun selectSearchEngine(name: String) {
        state.scope.launch {
            state.repository.updateSettings { it.copy(searchEngineName = name) }
        }
        sheetHandler.popSheet()
    }

    /**
     * Inserts the custom search engine.
     */
    public fun addCustomSearchEngine(
        name: String,
        urlTemplate: String,
        shortcut: String,
    ) {
        val cleanName = name.trim()
        val cleanUrl = urlTemplate.trim()
        if (cleanName.isEmpty()) {
            state.showToast(state.localizedString(R.string.msg_search_engine_name_required))
            return
        }
        val template = cleanUrl.ifEmpty { "https://www.ecosia.org/search?q=%s" }
        val key = shortcut.trim().lowercase().take(SHORTCUT_KEY_LENGTH)
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                val list =
                    cfg.customSearchEngines.filterNot { it.name == cleanName } +
                        SearchEngine(cleanName, key, template, isCustom = true)
                cfg.copy(customSearchEngines = list, searchEngineName = cleanName)
            }
        }
        sheetHandler.popSheet()
        sheetHandler.popSheet()
    }

    /**
     * Toggles the search suggestions.
     */
    public fun toggleSearchSuggestions() {
        val turningOff = state.settings.value.searchSuggestionsEnabled
        if (turningOff) {
            state.remoteSuggestions.value = emptyList()
            state.isLoadingSuggestionsMutable.value = false
            SearchSuggestionService.clearCache()
        }
        state.scope.launch {
            state.repository.updateSettings { it.copy(searchSuggestionsEnabled = !it.searchSuggestionsEnabled) }
        }
    }

    /**
     * Performs the select homepage mode operation.
     * @param label the label.
     */
    public fun selectHomepageMode(label: String) {
        val mode =
            HomepageMode.entries.firstOrNull { it.label == label }
                ?: HomepageMode.entries.firstOrNull {
                    state.localizedString(homepageModeLabelRes(it)) == label
                }
                ?: HomepageMode.DEFAULT
        state.scope.launch {
            state.repository.updateSettings { it.copy(homepageMode = mode) }
        }
        sheetHandler.popSheet()
        if (mode == HomepageMode.WEBPAGE) {
            sheetHandler.pushSheet(NoxSheet.CustomHomepageUrlInput(state.settings.value.customHomepageUrl))
        }
    }

    /**
     * Updates the custom homepage url.
     * @param url the url.
     */
    public fun saveCustomHomepageUrl(url: String) {
        val trimmed = url.trim()
        if (trimmed.isNotEmpty()) {
            val normalized =
                if (trimmed.startsWith("http")) {
                    trimmed
                } else {
                    "https://$trimmed"
                }
            state.scope.launch {
                state.repository.updateSettings { it.copy(customHomepageUrl = normalized) }
            }
        }
        sheetHandler.popSheet()
    }
}
