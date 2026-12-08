package com.onlasdan.nox.webview

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.onlasdan.nox.ui.state.ReadAloudState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

private const val MIN_SPEECH_RATE = 0.5f
private const val MAX_SPEECH_RATE = 2.5f
private const val SPEECH_RATE_SLOW = 0.75f
private const val SPEECH_RATE_NORMAL = 1.0f
private const val SPEECH_RATE_FAST = 1.25f
private const val SPEECH_RATE_FASTER = 1.5f
private const val SPEECH_RATE_FASTEST = 1.75f
private const val MAX_SPEECH_CHUNK_LENGTH = 360
private const val MIN_SPEECH_CHUNK_SPLIT = 120

/**
 * The read aloud engine.
 */
public class ReadAloudEngine(private val context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var isReady = false
    private var chunks: List<String> = emptyList()
    private var currentIndex = 0
    private var speechRate = 1.0f
    private var pendingStart: Pair<String, List<String>>? = null

    private val _state = MutableStateFlow(ReadAloudState())

    /**
     * The current state as a flow.
     */
    public val state: StateFlow<ReadAloudState> = _state.asStateFlow()

    private fun ensureInitialized() {
        if (tts != null) {
            return
        }
        tts =
            TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    isReady = true
                    val engine = tts
                    val preferred = Locale.getDefault()
                    val res = engine?.setLanguage(preferred)
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine?.setLanguage(Locale.US)
                    }
                    engine?.setOnUtteranceProgressListener(
                        object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                mainHandler.post {
                                    _state.value =
                                        _state.value.copy(
                                            isActive = true,
                                            isSpeaking = true,
                                            isPaused = false,
                                            currentChunk = (currentIndex + 1).coerceAtMost(chunks.size),
                                        )
                                }
                            }

                            override fun onDone(utteranceId: String?) {
                                mainHandler.post {
                                    if (!_state.value.isActive || _state.value.isPaused) {
                                        return@post
                                    }
                                    if (currentIndex + 1 < chunks.size) {
                                        currentIndex++
                                        speakCurrentChunk()
                                    } else {
                                        stop()
                                    }
                                }
                            }

                            // False positive (OVERRIDE_DEPRECATION): the rule claims
                            // this override "is not marked as deprecated itself",
                            // but it IS marked with @Deprecated directly below.
                            // The compiler does not recognize the annotation here
                            // (verified: warning persists with the annotation
                            // present, with or without the 2-arg overload), and
                            // the 1-arg onError is abstract in
                            // UtteranceProgressListener so it must be overridden.
                            @Suppress("OVERRIDE_DEPRECATION")
                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                mainHandler.post { stop() }
                            }
                        },
                    )
                    pendingStart?.let { (title, list) ->
                        pendingStart = null
                        start(title, list)
                    }
                }
            }
    }

    /**
     * Starts.
     * @param title the title.
     * @param paragraphs the paragraphs.
     */
    public fun start(title: String, paragraphs: List<String>) {
        val cleaned = paragraphs.flatMap { splitIntoChunks(it) }.filter { it.isNotBlank() }
        if (cleaned.isEmpty()) {
            return
        }
        ensureInitialized()
        if (!isReady) {
            pendingStart = title to cleaned
            _state.value =
                ReadAloudState(
                    isActive = true,
                    isSpeaking = false,
                    isPaused = false,
                    title = title,
                    currentChunk = 0,
                    totalChunks = cleaned.size,
                    speechRate = speechRate,
                )
            return
        }
        chunks = cleaned
        currentIndex = 0
        _state.value =
            ReadAloudState(
                isActive = true,
                isSpeaking = true,
                isPaused = false,
                title = title,
                currentChunk = 1,
                totalChunks = cleaned.size,
                speechRate = speechRate,
            )
        speakCurrentChunk()
    }

    private fun speakCurrentChunk() {
        val engine = tts ?: return
        val text = chunks.getOrNull(currentIndex) ?: return
        engine.setSpeechRate(speechRate)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "nox_tts_$currentIndex")
    }

    /**
     * Toggles the pause resume.
     */
    public fun togglePauseResume() {
        val s = _state.value
        if (!s.isActive) {
            return
        }
        if (s.isPaused) {
            _state.value = s.copy(isPaused = false, isSpeaking = true)
            speakCurrentChunk()
        } else {
            tts?.stop()
            _state.value = s.copy(isPaused = true, isSpeaking = false)
        }
    }

    /**
     * Performs the step chunk operation.
     * @param delta the delta.
     */
    public fun stepChunk(delta: Int) {
        if (!_state.value.isActive || chunks.isEmpty()) {
            return
        }
        val next = (currentIndex + delta).coerceIn(0, chunks.lastIndex)
        currentIndex = next
        _state.value =
            _state.value.copy(
                currentChunk = next + 1,
                isPaused = false,
                isSpeaking = true,
            )
        speakCurrentChunk()
    }

    /**
     * Sets the speech rate.
     * @param rate the rate.
     */
    public fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(MIN_SPEECH_RATE, MAX_SPEECH_RATE)
        speechRate = clamped
        _state.value = _state.value.copy(speechRate = clamped)
        if (_state.value.isActive && !_state.value.isPaused) {
            speakCurrentChunk()
        }
    }

    /**
     * Returns the cycle speech rate.
     * @return the speech rate.
     */
    public fun cycleSpeechRate(): Float {
        val rates =
            listOf(SPEECH_RATE_SLOW, SPEECH_RATE_NORMAL, SPEECH_RATE_FAST, SPEECH_RATE_FASTER, SPEECH_RATE_FASTEST)
        val idx = rates.indexOfFirst { it == speechRate }.takeIf { it >= 0 } ?: 1
        speechRate = rates[(idx + 1) % rates.size]
        _state.value = _state.value.copy(speechRate = speechRate)
        if (_state.value.isActive && !_state.value.isPaused) {
            speakCurrentChunk()
        }
        return speechRate
    }

    /**
     * Stops.
     */
    public fun stop() {
        pendingStart = null
        tts?.stop()
        chunks = emptyList()
        currentIndex = 0
        _state.value = ReadAloudState(speechRate = speechRate)
    }

    /**
     * Shutdowns.
     */
    public fun shutdown() {
        stop()
        tts?.shutdown()
        tts = null
        isReady = false
    }

    private fun splitIntoChunks(text: String): List<String> {
        val trimmed = text.trim()
        if (trimmed.length <= MAX_SPEECH_CHUNK_LENGTH) {
            return listOf(trimmed)
        }
        val out = mutableListOf<String>()
        var remaining = trimmed
        while (remaining.length > MAX_SPEECH_CHUNK_LENGTH) {
            val cut =
                remaining
                    .lastIndexOfAny(charArrayOf('.', '!', '?', ';', ','), MAX_SPEECH_CHUNK_LENGTH)
                    .takeIf { it > MIN_SPEECH_CHUNK_SPLIT } ?: MAX_SPEECH_CHUNK_LENGTH
            out.add(remaining.substring(0, cut + 1).trim())
            remaining = remaining.substring(cut + 1).trim()
        }
        if (remaining.isNotEmpty()) {
            out.add(remaining)
        }
        return out
    }
}
