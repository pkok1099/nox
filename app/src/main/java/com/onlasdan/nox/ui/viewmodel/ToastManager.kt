package com.onlasdan.nox.ui.viewmodel

import android.os.SystemClock
import com.onlasdan.nox.ui.state.NoxToastState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TOAST_DEBOUNCE_MS = 1000L
private const val MAX_RECENT_TOASTS = 24
private const val TOAST_DURATION_UNDO_MS = 4000L
private const val TOAST_DURATION_MS = 1800L

/**
 * Owns toast state, de-duplication and auto-dismissal for the browser.
 */
internal class ToastManager(private val scope: CoroutineScope) {
    private val _toastState = MutableStateFlow<NoxToastState?>(null)

    /**
     * The current toast state as a flow.
     */
    public val toastState: StateFlow<NoxToastState?> = _toastState.asStateFlow()

    private val recentToastTimestamps = mutableMapOf<String, Long>()
    private var toastJob: Job? = null
    private var toastSequence: Long = 0L

    /**
     * Reports whether the toast is already showing with the same content.
     * @param cleanMessage the trimmed toast message.
     * @param canUndo whether the toast offers undo.
     */
    private fun isDuplicateToast(cleanMessage: String, canUndo: Boolean): Boolean {
        val current = _toastState.value
        val isSameMessage = current != null && current.message == cleanMessage && current.canUndo == canUndo
        return isSameMessage
    }

    /**
     * Reports whether the toast was shown too recently.
     * @param cleanMessage the trimmed toast message.
     * @param now the current elapsed realtime.
     */
    private fun isToastDebounced(cleanMessage: String, now: Long): Boolean {
        val lastShownAt = recentToastTimestamps[cleanMessage]
        return lastShownAt != null && (now - lastShownAt) < TOAST_DEBOUNCE_MS
    }

    /**
     * Reports whether the toast must be suppressed as a duplicate or too recent.
     * @param cleanMessage the trimmed toast message.
     * @param canUndo whether the toast offers undo.
     * @param now the current elapsed realtime.
     */
    private fun shouldSuppressToast(
        cleanMessage: String,
        canUndo: Boolean,
        now: Long,
    ): Boolean = isDuplicateToast(cleanMessage, canUndo) || isToastDebounced(cleanMessage, now)

    /**
     * Drops stale entries from the recent toast timestamps.
     * @param now the current elapsed realtime.
     */
    private fun pruneStaleToasts(now: Long) {
        if (recentToastTimestamps.size > MAX_RECENT_TOASTS) {
            recentToastTimestamps.entries.removeAll { (_, ts) -> (now - ts) >= TOAST_DEBOUNCE_MS }
        }
    }

    /**
     * Publishes a toast and schedules its dismissal.
     * @param cleanMessage the trimmed toast message.
     * @param canUndo whether the toast offers undo.
     */
    private fun publishToast(cleanMessage: String, canUndo: Boolean) {
        toastSequence += 1L
        val durationMs =
            if (canUndo) {
                TOAST_DURATION_UNDO_MS
            } else {
                TOAST_DURATION_MS
            }
        _toastState.value =
            NoxToastState(
                id = toastSequence,
                message = cleanMessage,
                canUndo = canUndo,
            )
        toastJob =
            scope.launch {
                delay(durationMs)
                _toastState.value = null
            }
    }

    /**
     * Shows the toast.
     * @param message the message.
     * @param canUndo the can undo.
     */
    public fun showToast(message: String, canUndo: Boolean = false) {
        val cleanMessage = message.trim()
        if (cleanMessage.isEmpty()) {
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (shouldSuppressToast(cleanMessage, canUndo, now)) {
            return
        }
        pruneStaleToasts(now)
        recentToastTimestamps[cleanMessage] = now
        publishToast(cleanMessage, canUndo)
    }

    /**
     * Performs the dismiss toast operation.
     */
    public fun dismissToast() {
        toastJob?.cancel()
        _toastState.value = null
    }
}
