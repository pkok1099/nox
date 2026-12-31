package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.data.repository.AppPreferences
import com.onlasdan.nox.data.repository.NEXT_LAUNCH_CLEANUP_INTERVAL_DAYS
import com.onlasdan.nox.data.repository.NEXT_LAUNCH_CLEANUP_INTERVAL_ONE_WEEK
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import com.onlasdan.nox.ui.screens.NextLaunchCleanupUiActions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Milliseconds in one next-launch cleanup interval day. */
internal const val NEXT_LAUNCH_CLEANUP_DAY_MS: Long = 24L * 60L * 60L * 1000L

/** The default next-launch cleanup interval, in days. */
internal const val NEXT_LAUNCH_CLEANUP_DEFAULT_INTERVAL_DAYS: Int = NEXT_LAUNCH_CLEANUP_INTERVAL_ONE_WEEK

/**
 * The only data categories v1 of the next-launch cleanup may clear: the
 * WebView cache and the app cache. Every other category stays false.
 */
internal val NEXT_LAUNCH_CLEANUP_SELECTION: ClearDataSelection =
    ClearDataSelection(
        cache = true,
        formData = false,
        history = false,
        closedTabs = false,
        webStorage = false,
        cookies = false,
        appCache = true,
    )

/** The clear plan the scheduled cleanup must map to; anything else is a bug. */
internal val NEXT_LAUNCH_CLEANUP_PLAN: ClearDataPlan =
    ClearDataPlan(
        cache = true,
        formData = false,
        webStorage = false,
        cookies = false,
        history = false,
        closedTabs = false,
    )

/**
 * Whether [intervalDays] is one of the supported next-launch cleanup intervals.
 * @param intervalDays the stored interval in days.
 * @return true when the interval may run.
 */
internal fun isNextLaunchCleanupIntervalValid(intervalDays: Int): Boolean =
    intervalDays in NEXT_LAUNCH_CLEANUP_INTERVAL_DAYS

/**
 * Returns the length of the next-launch cleanup interval.
 * @param intervalDays the stored interval in days.
 * @return the interval in milliseconds, or null when the interval is invalid.
 */
internal fun nextLaunchCleanupIntervalMs(intervalDays: Int): Long? =
    if (isNextLaunchCleanupIntervalValid(intervalDays)) {
        intervalDays.toLong() * NEXT_LAUNCH_CLEANUP_DAY_MS
    } else {
        null
    }

/**
 * Decides whether a next-launch cleanup is due.
 *
 * Disabled and invalid settings never run. A missing timestamp is a first run,
 * which must seed the timestamp instead of clearing. A clock that moved
 * backwards is skipped without resetting the timestamp. The exact interval
 * boundary is due.
 * @param nowMs the current wall-clock time.
 * @param lastCleanupAtMs the last successful cleanup time, or 0 when unseeded.
 * @param intervalDays the stored interval in days.
 * @param enabled whether the opt-in is enabled; true when omitted.
 * @return true only when the cleanup may run now.
 */
internal fun shouldRunNextLaunchCleanup(
    nowMs: Long,
    lastCleanupAtMs: Long,
    intervalDays: Int,
    enabled: Boolean = true,
): Boolean {
    if (!enabled) {
        return false
    }
    val intervalMs = nextLaunchCleanupIntervalMs(intervalDays) ?: return false
    if (lastCleanupAtMs <= 0L) {
        return false
    }
    if (nowMs < lastCleanupAtMs) {
        return false
    }
    return nowMs - lastCleanupAtMs >= intervalMs
}

/**
 * Returns the earliest time the next cleanup could run after the last success.
 * @param lastCleanupAtMs the last successful cleanup time.
 * @param intervalDays the stored interval in days.
 * @return the epoch time, or null when the state cannot schedule a next run.
 */
internal fun nextNextLaunchCleanupAt(lastCleanupAtMs: Long, intervalDays: Int): Long? {
    val intervalMs = nextLaunchCleanupIntervalMs(intervalDays) ?: return null
    if (lastCleanupAtMs <= 0L) {
        return null
    }
    return if (lastCleanupAtMs > Long.MAX_VALUE - intervalMs) {
        null
    } else {
        lastCleanupAtMs + intervalMs
    }
}

/**
 * The startup conditions that make a scheduled cache cleanup unsafe or
 * redundant.
 */
internal data class NextLaunchCleanupGuardState(
    /** Clear-on-exit already clears the same data and owns exit races. */
    val clearOnExitEnabled: Boolean = false,
    /** A manual clear is running. */
    val manualClearInFlight: Boolean = false,
    /** A backup or WebDAV restore is pending or applying. */
    val backupRestorePending: Boolean = false,
    /** A WebDAV sync is running. */
    val webDavSyncInFlight: Boolean = false,
    /** A WebView creation or first load already started. */
    val webViewLoadStarted: Boolean = false,
    /** At least one WebView currently exists. */
    val webViewsActive: Boolean = false,
)

/**
 * Whether all startup guards allow the scheduled cleanup to run.
 * @param guard the current guard snapshot.
 * @return true when no guard blocks the cleanup.
 */
internal fun canRunNextLaunchCleanup(guard: NextLaunchCleanupGuardState): Boolean =
    !guard.clearOnExitEnabled &&
        !guard.manualClearInFlight &&
        !guard.backupRestorePending &&
        !guard.webDavSyncInFlight &&
        !guard.webViewLoadStarted &&
        !guard.webViewsActive

/**
 * The result of one next-launch cleanup attempt.
 */
internal enum class NextLaunchCleanupOutcome {
    /** The opt-in is disabled. */
    DISABLED,

    /** The stored interval is not 1, 3 or 7 days. */
    INVALID_INTERVAL,

    /** The timestamp was missing; it was seeded and nothing was cleared. */
    FIRST_RUN_SEEDED,

    /** The clock moved backwards; the timestamp was left untouched. */
    CLOCK_BACK,

    /** The interval has not elapsed yet. */
    NOT_DUE,

    /** Clear-on-exit, a restore, a clear or a WebView blocked the run. */
    SKIPPED_GUARD,

    /** The cache was cleared and the timestamp advanced. */
    CLEARED,

    /** The read, clear or timestamp write failed. */
    FAILED,

    /** This launch already handled the cleanup exactly once. */
    ALREADY_HANDLED,
}

/**
 * Why a next-launch cleanup attempt recorded a safe diagnostic.
 */
internal enum class NextLaunchCleanupFailure {
    /** Reading the local schedule failed. */
    READ,

    /** Clearing the cache failed or returned no safe result. */
    CLEAR,

    /** Writing the local timestamp failed. */
    TIMESTAMP,
}

/**
 * Guard that makes WebView creation and WebView-folder deletion mutually
 * exclusive, so the scheduled cleanup never deletes cache under a WebView that
 * is starting, and never reports success for a run that raced one.
 */
internal class NextLaunchCleanupWebViewGate {
    private val lock = Any()
    private var started = false
    private var starting = 0
    private var startSequence = 0L

    /**
     * Marks that a WebView is being created or first loaded. The marker stays
     * set forever for the scheduled cleanup; [markWebViewStartFinished] only
     * clears the in-progress counter so a manual clear can run again once the
     * WebView exists but is inactive.
     */
    internal fun markWebViewStart() {
        synchronized(lock) {
            started = true
            starting++
            startSequence++
        }
    }

    /**
     * Marks that the WebView creation attempt started by [markWebViewStart]
     * finished, successfully or not.
     */
    internal fun markWebViewStartFinished() {
        synchronized(lock) {
            if (starting > 0) {
                starting--
            }
        }
    }

    /**
     * Returns whether a WebView creation or first load already started.
     * @return the started state.
     */
    internal fun isStarted(): Boolean = synchronized(lock) { started }

    /**
     * Returns how many WebView creation attempts have not finished yet.
     * @return the in-progress start count.
     */
    internal fun startingCount(): Int = synchronized(lock) { starting }

    /**
     * Returns the number of WebView starts observed so far. A manual clear
     * captures this before its active-WebView snapshot so a WebView that
     * starts afterwards makes the cache deletion skip.
     * @return the monotonically increasing start sequence.
     */
    internal fun startSequence(): Long = synchronized(lock) { startSequence }

    /**
     * Claims the WebView cache folder only while no WebView has ever started,
     * atomically with [markWebViewStart]. The [claim] runs under the gate lock
     * and must only detach the folder (rename it), never recursively delete
     * it, so a WebView starting on the main thread never waits for cache IO.
     * @param claim the short claim work to run.
     * @return the claim result, or null when a WebView already started.
     */
    internal fun <T> claimIfNotStarted(claim: () -> T): T? =
        synchronized(lock) {
            if (started) {
                null
            } else {
                claim()
            }
        }

    /**
     * Claims the WebView cache folder only while no WebView start is in
     * progress and none started since [sequence]. This lets a manual clear
     * remove the folder of an inactive WebView without racing a WebView that
     * a user opened after the caller's active-WebView snapshot.
     * @param sequence the start sequence captured before the active snapshot.
     * @param claim the short claim work to run.
     * @return the claim result, or null when a WebView is starting or started.
     */
    internal fun <T> claimIfNoStartSince(sequence: Long, claim: () -> T): T? =
        synchronized(lock) {
            if (starting > 0 || startSequence != sequence) {
                null
            } else {
                claim()
            }
        }
}

/**
 * Runs at most one next-launch cleanup per cold start.
 *
 * The runner owns the once-per-launch latch, the due decision, the timestamp
 * write (only after a successful clear) and safe failure reporting. All of its
 * collaborators are injected so the clock, guards and clear result are
 * testable without Android.
 */
internal class NextLaunchCleanupRunner(
    private val clockMs: () -> Long,
    private val readPreferences: suspend () -> AppPreferences,
    private val writeLastCleanupAt: suspend (Long, Boolean) -> Unit,
    private val readGuard: () -> NextLaunchCleanupGuardState,
    private val clearCache: suspend () -> Boolean,
    private val reportFailure: (NextLaunchCleanupFailure, Throwable?) -> Unit = { _, _ -> },
) {
    private val mutex = Mutex()
    private var handledThisLaunch = false

    /**
     * Handles the cleanup once for this launch.
     * @return what happened.
     */
    internal suspend fun runOnce(): NextLaunchCleanupOutcome =
        mutex.withLock {
            if (handledThisLaunch) {
                return NextLaunchCleanupOutcome.ALREADY_HANDLED
            }
            handledThisLaunch = true
            runLocked()
        }

    /** Runs the due, guard, clear and timestamp sequence once. */
    private suspend fun runLocked(): NextLaunchCleanupOutcome {
        val preferences =
            readPreferencesSafely() ?: return NextLaunchCleanupOutcome.FAILED
        return when {
            !preferences.nextLaunchCleanupEnabled -> {
                NextLaunchCleanupOutcome.DISABLED
            }

            !isNextLaunchCleanupIntervalValid(preferences.nextLaunchCleanupIntervalDays) -> {
                NextLaunchCleanupOutcome.INVALID_INTERVAL
            }

            else -> {
                runDue(preferences)
            }
        }
    }

    /** Applies the due rules and guards to one enabled, valid schedule. */
    private suspend fun runDue(preferences: AppPreferences): NextLaunchCleanupOutcome {
        val nowMs = clockMs()
        return when {
            preferences.lastNextLaunchCleanupAt <= 0L -> {
                writeTimestamp(nowMs, cleared = false, success = NextLaunchCleanupOutcome.FIRST_RUN_SEEDED)
            }

            nowMs < preferences.lastNextLaunchCleanupAt -> {
                NextLaunchCleanupOutcome.CLOCK_BACK
            }

            !shouldRunNextLaunchCleanup(
                nowMs = nowMs,
                lastCleanupAtMs = preferences.lastNextLaunchCleanupAt,
                intervalDays = preferences.nextLaunchCleanupIntervalDays,
            ) -> {
                NextLaunchCleanupOutcome.NOT_DUE
            }

            !canRunNextLaunchCleanup(readGuard()) -> {
                NextLaunchCleanupOutcome.SKIPPED_GUARD
            }

            else -> {
                clearAndAdvance(nowMs)
            }
        }
    }

    /** Clears the cache and only then advances the timestamp. */
    private suspend fun clearAndAdvance(nowMs: Long): NextLaunchCleanupOutcome =
        when (clearCacheSafely()) {
            true -> {
                // A restore or a running WebView that appeared while the cache
                // work ran makes the run unproven, so keep the timestamp.
                if (canRunNextLaunchCleanup(readGuard())) {
                    writeTimestamp(nowMs, cleared = true, success = NextLaunchCleanupOutcome.CLEARED)
                } else {
                    NextLaunchCleanupOutcome.SKIPPED_GUARD
                }
            }

            false -> {
                reportFailure(NextLaunchCleanupFailure.CLEAR, null)
                NextLaunchCleanupOutcome.FAILED
            }

            null -> {
                NextLaunchCleanupOutcome.FAILED
            }
        }

    /** Reads the local schedule and reports one safe diagnostic on failure. */
    private suspend fun readPreferencesSafely(): AppPreferences? =
        runCatching { readPreferences() }.getOrElse { failure ->
            if (failure is CancellationException) {
                throw failure
            }
            reportFailure(NextLaunchCleanupFailure.READ, failure)
            null
        }

    /** Clears the cache and reports one safe diagnostic on failure. */
    private suspend fun clearCacheSafely(): Boolean? =
        runCatching { clearCache() }.getOrElse { failure ->
            if (failure is CancellationException) {
                throw failure
            }
            reportFailure(NextLaunchCleanupFailure.CLEAR, failure)
            null
        }

    /** Writes the timestamp and its cleared/baseline meaning, or reports a safe failure. */
    private suspend fun writeTimestamp(
        nowMs: Long,
        cleared: Boolean,
        success: NextLaunchCleanupOutcome,
    ): NextLaunchCleanupOutcome =
        runCatching { writeLastCleanupAt(nowMs, cleared) }.fold(
            onSuccess = { success },
            onFailure = { failure ->
                if (failure is CancellationException) {
                    throw failure
                }
                reportFailure(NextLaunchCleanupFailure.TIMESTAMP, failure)
                NextLaunchCleanupOutcome.FAILED
            },
        )
}

/**
 * Wires the next-launch cache cleanup to the browser state, the startup-safe
 * clear path and the in-flight guards.
 */
internal class NextLaunchCleanupHandler(
    private val state: BrowserState,
    private val clearDataHandler: ClearDataHandler,
    private val webDavSyncHandler: WebDavSyncHandler,
    private val backupHandler: BackupHandler,
    private val clockMs: () -> Long = System::currentTimeMillis,
) {
    private val runner =
        NextLaunchCleanupRunner(
            clockMs = clockMs,
            readPreferences = { state.appPreferences.value },
            writeLastCleanupAt = { timestampMs, cleared ->
                state.repository.setNextLaunchCleanupRun(timestampMs, cleared)
            },
            readGuard = ::currentGuard,
            clearCache = { clearDataHandler.clearScheduledCache() },
            reportFailure = ::reportFailure,
        )

    /**
     * Stores the opt-in flag. Enabling with an invalid stored interval first
     * restores the default valid interval so the opt-in cannot silently never
     * run; no data is cleared here.
     * @param enabled the enabled.
     */
    internal fun setEnabled(enabled: Boolean) {
        state.scope.launch {
            if (
                enabled &&
                !isNextLaunchCleanupIntervalValid(state.appPreferences.value.nextLaunchCleanupIntervalDays)
            ) {
                state.repository.setNextLaunchCleanupIntervalDays(NEXT_LAUNCH_CLEANUP_DEFAULT_INTERVAL_DAYS)
            }
            state.repository.setNextLaunchCleanupEnabled(enabled)
        }
    }

    /**
     * Stores one supported interval. Invalid values are ignored.
     * @param days the interval in days.
     */
    internal fun setIntervalDays(days: Int) {
        if (!isNextLaunchCleanupIntervalValid(days)) {
            return
        }
        state.scope.launch {
            state.repository.setNextLaunchCleanupIntervalDays(days)
        }
    }

    /**
     * Handles the cleanup once for this cold start.
     * @return what happened.
     */
    internal suspend fun runOnce(): NextLaunchCleanupOutcome = runner.runOnce()

    /**
     * Builds the privacy-screen callbacks backed by this handler.
     * @return the callbacks.
     */
    internal fun uiActions(): NextLaunchCleanupUiActions =
        NextLaunchCleanupUiActions(
            onSetEnabled = ::setEnabled,
            onSetIntervalDays = ::setIntervalDays,
        )

    /** Builds the guard snapshot from the live runtime state. */
    private fun currentGuard(): NextLaunchCleanupGuardState =
        NextLaunchCleanupGuardState(
            clearOnExitEnabled = state.settings.value.clearDataOnExitEnabled,
            manualClearInFlight = clearDataHandler.clearInFlight,
            backupRestorePending = backupHandler.localPendingConfirmation.value != null,
            webDavSyncInFlight =
                webDavSyncHandler.isSyncingWebDav.value ||
                    webDavSyncHandler.pendingConfirmation.value != null,
            webViewLoadStarted = state.nextLaunchCleanupWebViewGate.isStarted(),
            webViewsActive = state.webViewPool?.hasActiveViews() == true,
        )

    /** Records one safe diagnostic without URLs, tokens or user content. */
    private fun reportFailure(failure: NextLaunchCleanupFailure, throwable: Throwable?) {
        NoxErrorDiagnostics.record(
            area = NoxErrorArea.NEXT_LAUNCH_CLEANUP,
            code = "next_launch_cleanup_${failure.name.lowercase()}",
            detail = throwable?.javaClass?.simpleName,
        )
    }
}
