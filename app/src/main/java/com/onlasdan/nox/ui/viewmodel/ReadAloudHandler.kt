package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.NoxRoute
import kotlinx.coroutines.launch

/**
 * Reads the active page aloud.
 */
internal class ReadAloudHandler(private val state: BrowserState) {
    /**
     * Starts the read aloud.
     */
    public fun startReadAloud() {
        val existing = state.readerContentMutable.value
        if (existing != null) {
            state.readAloudEngine.start(existing.title, listOf(existing.title) + existing.paragraphs)
            return
        }
        val tab = state.activeTab.value?.takeIf { !it.isHomepage && it.url.isNotBlank() }
        if (tab == null) {
            state.showToast(state.localizedString(R.string.msg_read_aloud_no_page))
            return
        }
        state.collapsePillPanel()
        state.navigateEventMutable.value = NoxRoute.Browser
        state.webViewPool?.extractReaderContent(tab.id) { content ->
            val list = listOf(content.title) + content.paragraphs
            state.readAloudEngine.start(content.title, list)
        }
    }

    /**
     * Moves read aloud to the previous chunk.
     */
    public fun readAloudPrev(): Unit = state.readAloudEngine.stepChunk(-1)

    /**
     * Toggles read aloud pause.
     */
    public fun readAloudTogglePause(): Unit = state.readAloudEngine.togglePauseResume()

    /**
     * Moves read aloud to the next chunk.
     */
    public fun readAloudNext(): Unit = state.readAloudEngine.stepChunk(1)

    /**
     * Performs the read aloud cycle rate operation.
     */
    public fun readAloudCycleRate() {
        val nextRate = state.readAloudEngine.cycleSpeechRate()
        state.scope.launch { state.repository.setReadAloudSpeechRate(nextRate) }
    }

    /**
     * Stops read aloud.
     */
    public fun readAloudStop(): Unit = state.readAloudEngine.stop()

    // --- Resource Sniffer & Network Log ---
}
