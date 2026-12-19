package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.local.SearchHistoryEntity
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.SuggestionItem
import com.onlasdan.nox.data.repository.SuggestionQueryTarget
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.network.SearchSuggestionService
import com.onlasdan.nox.ui.state.BrowserTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Builds search suggestions and opens them.
 */
internal class SuggestionHandler(
    private val state: BrowserState,
    private val tabOpenHandler: TabOpenHandler,
    private val tabAddressHandler: TabAddressHandler,
    private val tabLifecycleHandler: TabLifecycleHandler,
) {
    private data class RemoteSuggestionInput(
        val input: String,
        val editing: Boolean,
        val cfg: NoxSettings,
        val isIncognito: Boolean,
    )

    /**
     * The current suggestions as a flow.
     */
    public val suggestions: StateFlow<List<SuggestionItem>> =
        combine(
            state.addressInputMutable,
            state.favorites,
            state.bookmarks,
            state.tabsMutable,
            state.history,
            state.searchHistory,
            state.settings,
            state.remoteSuggestions,
        ) { values ->
            val query = (values[0] as String).trim()

            @Suppress("UNCHECKED_CAST")
            val favs = values[1] as List<BookmarkEntity>

            @Suppress("UNCHECKED_CAST")
            val bkms = values[2] as List<BookmarkEntity>

            @Suppress("UNCHECKED_CAST")
            val openTabs = values[OPEN_TABS_INDEX] as List<BrowserTab>

            @Suppress("UNCHECKED_CAST")
            val hist = values[HISTORY_INDEX] as List<HistoryEntity>

            @Suppress("UNCHECKED_CAST")
            val sHist = values[SEARCH_HISTORY_INDEX] as List<SearchHistoryEntity>
            val cfg = values[SETTINGS_INDEX] as NoxSettings

            @Suppress("UNCHECKED_CAST")
            val remoteCompletions = values[REMOTE_COMPLETIONS_INDEX] as List<String>

            val result = mutableListOf<SuggestionItem>()
            if (cfg.searchSuggestionsEnabled) {
                val seenUrls = mutableSetOf<String>()
                val seenQueries = mutableSetOf<String>()

                fun matches(vararg fields: String): Boolean =
                    query.isEmpty() || fields.any { it.contains(query, ignoreCase = true) }

                openTabs
                    .filter { !it.isHomepage && matches(it.title, it.url, it.domain) }
                    .take(2)
                    .forEach { tab ->
                        if (seenUrls.add(tab.url)) {
                            result.add(
                                SuggestionItem(
                                    id = "tab_${tab.id}",
                                    title = tab.title,
                                    url = tab.url,
                                    domain = tab.domain,
                                    sourceLabel = state.localizedString(R.string.msg_suggestion_source_open_tabs),
                                    existingTabId = tab.id,
                                ),
                            )
                        }
                    }

                favs
                    .filter { matches(it.title, it.url, it.domain) }
                    .take(2)
                    .forEach { fav ->
                        if (seenUrls.add(fav.url)) {
                            result.add(
                                SuggestionItem(
                                    id = "fav_${fav.id}",
                                    title = fav.title,
                                    url = fav.url,
                                    domain = fav.domain,
                                    sourceLabel = state.localizedString(R.string.section_favorites),
                                ),
                            )
                        }
                    }

                bkms
                    .filter { matches(it.title, it.url, it.domain) }
                    .take(2)
                    .forEach { b ->
                        if (seenUrls.add(b.url)) {
                            result.add(
                                SuggestionItem(
                                    id = "bkm_${b.id}",
                                    title = b.title,
                                    url = b.url,
                                    domain = b.domain,
                                    sourceLabel = state.localizedString(R.string.bookmarks_bookmark),
                                ),
                            )
                        }
                    }

                hist
                    .filter { matches(it.title, it.url, it.domain) }
                    .take(2)
                    .forEach { h ->
                        if (seenUrls.add(h.url)) {
                            result.add(
                                SuggestionItem(
                                    id = "hist_${h.id}",
                                    title = h.title,
                                    url = h.url,
                                    domain = h.domain,
                                    sourceLabel = state.localizedString(R.string.history_title),
                                ),
                            )
                        }
                    }

                if (query.isNotEmpty()) {
                    val target = UrlHelper.extractSuggestionQuery(query, cfg)
                    val activeEngine = target?.engine ?: UrlHelper.activeSearchEngine(cfg)
                    val shortcutPrefix = target?.shortcutPrefix.orEmpty()
                    val effectiveQuery = target?.query ?: query

                    sHist
                        .filter { it.query.contains(effectiveQuery, ignoreCase = true) }
                        .take(2)
                        .forEach { sh ->
                            val searchUrl = UrlHelper.buildSearchUrl(activeEngine, sh.query)
                            if (seenUrls.add(searchUrl)) {
                                seenQueries.add(sh.query.lowercase(Locale.ROOT))
                                result.add(
                                    SuggestionItem(
                                        id = "sh_${sh.id}",
                                        title = sh.query,
                                        url = searchUrl,
                                        domain = activeEngine.name,
                                        sourceLabel =
                                            state.localizedString(
                                                R.string.msg_suggestion_source_search_history,
                                            ),
                                        isSearchQuery = true,
                                        queryText = "$shortcutPrefix${sh.query}",
                                    ),
                                )
                            }
                        }

                    remoteCompletions.take(MAX_REMOTE_COMPLETIONS).forEachIndexed { idx, completion ->
                        val normalized = completion.trim()
                        if (normalized.isNotEmpty() && seenQueries.add(normalized.lowercase(Locale.ROOT))) {
                            val searchUrl = UrlHelper.buildSearchUrl(activeEngine, normalized)
                            if (seenUrls.add(searchUrl)) {
                                result.add(
                                    SuggestionItem(
                                        id = "api_${idx}_${normalized.hashCode()}",
                                        title = normalized,
                                        url = searchUrl,
                                        domain = activeEngine.name,
                                        sourceLabel =
                                            state.localizedString(
                                                R.string.msg_suggestion_source_remote,
                                                activeEngine.name,
                                            ),
                                        isSearchQuery = true,
                                        queryText = "$shortcutPrefix$normalized",
                                        isRemoteSuggestion = true,
                                    ),
                                )
                            }
                        }
                    }

                    val directSearchUrl = UrlHelper.buildSearchUrl(activeEngine, effectiveQuery)
                    if (seenUrls.add(directSearchUrl)) {
                        result.add(
                            SuggestionItem(
                                id = "search_now",
                                title =
                                    state.localizedString(
                                        R.string.msg_suggestion_search_title,
                                        effectiveQuery,
                                        activeEngine.name,
                                    ),
                                url = directSearchUrl,
                                domain = activeEngine.name,
                                sourceLabel = state.localizedString(R.string.msg_suggestion_source_search_engine),
                                isSearchQuery = true,
                                queryText = "$shortcutPrefix$effectiveQuery",
                            ),
                        )
                    }
                }
            }
            result.take(MAX_SUGGESTIONS)
        }.stateIn(state.scope, SharingStarted.WhileSubscribed(STATE_IN_TIMEOUT_MS), emptyList())

    /**
     * Updates the history search query.
     * @param query the query.
     */
    public fun updateHistorySearchQuery(query: String) {
        state.historySearchQueryMutable.value = query
    }

    /**
     * Opens the suggestion.
     * @param item the item.
     * @param openInNewTab the open in new tab.
     */
    public fun openSuggestion(item: SuggestionItem, openInNewTab: Boolean) {
        if (item.existingTabId != null && !openInNewTab) {
            tabLifecycleHandler.selectTab(item.existingTabId)
            return
        }
        if (item.isSearchQuery) {
            val queryToRecord = item.queryText?.trim()?.takeIf { it.isNotEmpty() }
            tabAddressHandler.recordSearchQueryIfNeeded(true, queryToRecord)
        }
        tabOpenHandler.openOrSwitchToUrl(
            url = item.url,
            title =
                if (item.isSearchQuery) {
                    (item.queryText ?: item.title)
                } else {
                    item.title
                },
            forceNewTab = openInNewTab,
        )
    }

    /**
     * Starts fetching remote search suggestions while the address bar is edited.
     */
    public fun startRemoteFetch() {
        state.scope.launch {
            remoteSuggestionFlow().collect { list ->
                state.remoteSuggestions.value = list
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun remoteSuggestionFlow(): Flow<List<String>> =
        combine(
            state.addressInputMutable,
            state.isEditingAddressMutable,
            state.settings,
            state.activeTab,
        ) { input, editing, cfg, activeTab ->
            RemoteSuggestionInput(input, editing, cfg, activeTab?.isIncognito == true)
        }.distinctUntilChanged()
            .flatMapLatest { (input, editing, cfg, isIncognito) ->
                suggestionsFor(input, editing, cfg, isIncognito)
            }

    private fun suggestionsFor(
        input: String,
        editing: Boolean,
        cfg: NoxSettings,
        isIncognito: Boolean,
    ): Flow<List<String>> =
        flow {
            val target =
                // Incognito keystrokes must never leave the device to a
                // suggestion provider, matching the history suppression.
                if (editing && !isIncognito && cfg.searchSuggestionsEnabled) {
                    UrlHelper.extractSuggestionQuery(input, cfg)
                } else {
                    null
                }
            if (target == null || target.query.isBlank()) {
                state.isLoadingSuggestionsMutable.value = false
                emit(emptyList())
            } else {
                state.isLoadingSuggestionsMutable.value = true
                delay(SUGGESTION_DEBOUNCE_MS)
                val fetched = fetchRemoteSuggestions(target, cfg)
                state.isLoadingSuggestionsMutable.value = false
                emit(fetched)
            }
        }

    private suspend fun fetchRemoteSuggestions(target: SuggestionQueryTarget, cfg: NoxSettings): List<String> =
        withContext(Dispatchers.IO) {
            SearchSuggestionService.fetchSuggestions(
                query = target.query,
                engine = target.engine,
                settings = cfg,
                limit = 6,
            )
        }
}
