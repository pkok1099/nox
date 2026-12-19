package com.onlasdan.nox

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.SystemClock

/** The maximum delay between starting an external flow and the activity pausing. */
internal const val EXTERNAL_LAUNCH_WINDOW_MS = 5000L

/**
 * The lifecycle inputs that decide whether clearing on exit must run.
 */
internal data class ClearOnExitInputs(
    /** Whether the clear-on-exit setting is enabled. */
    val enabled: Boolean,
    /** Whether the user chose to leave the foreground, such as Home or recents. */
    val userLeft: Boolean,
    /** Whether the activity is finishing because the user exited through back. */
    val isFinishing: Boolean,
    /** Whether the activity is stopping for a configuration change. */
    val isChangingConfigurations: Boolean,
    /** Whether the app started an external activity for the current action. */
    val externalLaunch: Boolean,
)

/**
 * Decides when the clear-on-exit action runs.
 *
 * The gate is reset whenever the activity starts or resumes, so each user exit
 * clears at most once. Transient stops caused by configuration changes or by
 * external activities never consume the exit, and internal stops without a
 * user-leave signal are ignored.
 */
internal class ClearOnExitGate {
    private var cleared = false

    /** Resets the guard when the activity becomes visible again. */
    fun onStart() {
        cleared = false
    }

    /** Resets the guard when the activity is resumed again. */
    fun onResume() {
        cleared = false
    }

    /**
     * Decides whether data must be cleared for this stop.
     *
     * When this returns true the exit is marked as handled, so repeated stops
     * before the next start or resume do not clear again.
     * @param inputs the lifecycle inputs of the stop.
     * @return whether clearing should run.
     */
    fun onStop(inputs: ClearOnExitInputs): Boolean {
        if (!shouldClear(inputs)) {
            return false
        }
        cleared = true
        return true
    }

    /** Returns whether the inputs describe a real user exit that still needs clearing. */
    private fun shouldClear(inputs: ClearOnExitInputs): Boolean =
        !cleared &&
            inputs.enabled &&
            !inputs.isChangingConfigurations &&
            !inputs.externalLaunch &&
            (inputs.userLeft || inputs.isFinishing)
}

/**
 * Tracks external activities that the app starts for a user action.
 *
 * A successful external launch pauses the activity, so the pending marker is
 * captured at pause time and consumed at stop time. This prevents Home-like
 * stops during share, pickers, print, camera or external players from clearing
 * the user's browser data. A marker that is not followed by a pause within
 * [EXTERNAL_LAUNCH_WINDOW_MS] expires so it cannot suppress a later real exit.
 */
internal class ExternalLaunchTracker(private val clock: () -> Long = SystemClock::uptimeMillis) {
    private var pendingAt: Long? = null
    private var externalForStop = false

    /** Marks the start of an external launch for the current user action. */
    fun markExternalLaunch() {
        pendingAt = clock()
    }

    /** Drops a pending marker when an external launch could not be started. */
    fun cancelExternalLaunch() {
        pendingAt = null
    }

    /** Captures a pending external launch when the activity pauses. */
    fun onPause() {
        val markedAt = pendingAt
        externalForStop = markedAt != null && clock() - markedAt <= EXTERNAL_LAUNCH_WINDOW_MS
        pendingAt = null
    }

    /**
     * Consumes the external-launch marker of the current stop.
     * @return whether the current stop belongs to an external launch.
     */
    fun consumeOnStop(): Boolean {
        val result = externalForStop
        externalForStop = false
        return result
    }

    /** Resets both the pending and captured markers after returning to the app. */
    fun onStart() {
        pendingAt = null
        externalForStop = false
    }

    /** Resets both the pending and captured markers after returning to the app. */
    fun onResume() {
        onStart()
    }
}

/**
 * Coordinates the lifecycle signals, external-launch guard, and one-shot exit
 * guard for clearing data when the app leaves the foreground.
 */
internal class ClearOnExitCoordinator {
    private val gate = ClearOnExitGate()
    private val externalLaunchTracker = ExternalLaunchTracker()
    private var userLeft = false

    /** Resets the guards when the activity becomes visible again. */
    fun onStart() {
        userLeft = false
        gate.onStart()
        externalLaunchTracker.onStart()
    }

    /** Resets the guards when the activity is resumed again. */
    fun onResume() {
        userLeft = false
        gate.onResume()
        externalLaunchTracker.onResume()
    }

    /** Records that the user chose to leave the foreground. */
    fun onUserLeaveHint() {
        userLeft = true
    }

    /** Captures a pending external launch when the activity pauses. */
    fun onPause() {
        externalLaunchTracker.onPause()
    }

    /**
     * Decides whether data must be cleared for this stop.
     * @param enabled whether the clear-on-exit setting is enabled.
     * @param isFinishing whether the activity is finishing through back exit.
     * @param isChangingConfigurations whether the stop is a configuration change.
     * @return whether clearing should run.
     */
    fun onStop(
        enabled: Boolean,
        isFinishing: Boolean,
        isChangingConfigurations: Boolean,
    ): Boolean =
        gate.onStop(
            ClearOnExitInputs(
                enabled = enabled,
                userLeft = userLeft,
                isFinishing = isFinishing,
                isChangingConfigurations = isChangingConfigurations,
                externalLaunch = externalLaunchTracker.consumeOnStop(),
            ),
        )

    /** Marks an external activity start that must suppress clearing for this stop. */
    fun onExternalLaunch() {
        externalLaunchTracker.markExternalLaunch()
    }

    /** Drops a pending external launch marker when the launch could not start. */
    fun cancelExternalLaunch() {
        externalLaunchTracker.cancelExternalLaunch()
    }

    /**
     * Marks [intent] as an external launch when it targets another app or the system resolver.
     * @param intent the intent being launched.
     * @param packageName the package name of this app.
     * @param packageManager the package manager used to resolve the intent.
     * @return whether the intent was considered external.
     */
    fun markExternalIntent(
        intent: Intent,
        packageName: String,
        packageManager: PackageManager,
    ): Boolean {
        if (!isExternalIntent(intent = intent, packageName = packageName, packageManager = packageManager)) {
            return false
        }
        externalLaunchTracker.markExternalLaunch()
        return true
    }

    /**
     * Returns whether [intent] targets another app or the system resolver.
     *
     * Package visibility may return null; null is treated as external (fail-safe) so clear never
     * runs for unresolved launches. We deliberately avoid broad `<queries>` declarations.
     */
    @SuppressLint("QueryPermissionsNeeded")
    private fun isExternalIntent(
        intent: Intent,
        packageName: String,
        packageManager: PackageManager,
    ): Boolean =
        intent.component?.packageName != packageName &&
            intent.`package` != packageName &&
            intent.resolveActivity(packageManager)?.packageName != packageName
}

/**
 * Marks that [activity] is starting an external activity for the current user action.
 * @param activity the activity that owns the external launch.
 */
internal fun markExternalLaunch(activity: Activity?) {
    (activity as? MainActivity)?.clearOnExit?.onExternalLaunch()
}
