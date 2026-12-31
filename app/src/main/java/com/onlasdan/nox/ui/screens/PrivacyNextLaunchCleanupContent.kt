@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R
import com.onlasdan.nox.data.repository.NEXT_LAUNCH_CLEANUP_INTERVAL_ONE_DAY
import com.onlasdan.nox.data.repository.NEXT_LAUNCH_CLEANUP_INTERVAL_ONE_WEEK
import com.onlasdan.nox.data.repository.NEXT_LAUNCH_CLEANUP_INTERVAL_THREE_DAYS
import com.onlasdan.nox.ui.components.NoxConfirmDialog
import com.onlasdan.nox.ui.components.NoxConfirmDialogArgs
import com.onlasdan.nox.ui.components.NoxRowItem

/** The supported intervals in the order the interval row cycles through. */
private val NEXT_LAUNCH_CLEANUP_INTERVAL_CYCLE: List<Int> =
    listOf(
        NEXT_LAUNCH_CLEANUP_INTERVAL_ONE_DAY,
        NEXT_LAUNCH_CLEANUP_INTERVAL_THREE_DAYS,
        NEXT_LAUNCH_CLEANUP_INTERVAL_ONE_WEEK,
    )

/**
 * The visible state of the opt-in next-launch cache cleanup.
 */
public data class NextLaunchCleanupUiState(
    /** Whether the opt-in is stored as enabled. */
    public val enabled: Boolean = false,
    /** The stored interval in days. */
    public val intervalDays: Int = 7,
    /** The last successful cleanup time, baseline seed time, or 0 when unseeded. */
    public val lastCleanupAt: Long = 0L,
    /** Whether [lastCleanupAt] records a successful cleanup instead of the baseline seed. */
    public val lastRunCleared: Boolean = false,
)

/**
 * Actions of the opt-in next-launch cache cleanup.
 */
public data class NextLaunchCleanupUiActions(
    /** Stores the opt-in after the explicit confirmation. */
    public val onSetEnabled: (Boolean) -> Unit = {},
    /** Stores one supported interval in days. */
    public val onSetIntervalDays: (Int) -> Unit = { _ -> },
)

/** The visible next-cleanup label derived from the local schedule. */
internal sealed interface NextLaunchCleanupNextLabel {
    /** The opt-in is off or its stored interval is unsupported. */
    data object Off : NextLaunchCleanupNextLabel

    /** No baseline exists yet; the first open only starts the interval. */
    data object AfterFirst : NextLaunchCleanupNextLabel

    /** The interval has elapsed, so the next open clears. */
    data object OnOpen : NextLaunchCleanupNextLabel

    /** The next cleanup time after the baseline seed or last successful clear. */
    data class At(val timestampMs: Long) : NextLaunchCleanupNextLabel
}

/**
 * The opt-in next-launch cache cleanup: toggle with an explicit confirmation
 * before enabling, the interval row and the last/next status.
 */
@Composable
internal fun NextLaunchCleanupRows(args: PrivacyScreenArgs) {
    val intervalDays = args.nextLaunchCleanup.intervalDays
    val effectiveEnabled = args.nextLaunchCleanup.isEffectivelyEnabled()
    NextLaunchCleanupToggle(args, effectiveEnabled)
    if (effectiveEnabled) {
        NextLaunchCleanupIntervalRow(args, intervalDays)
    }
    NextLaunchCleanupStatusRows(args, effectiveEnabled)
}

/** The toggle plus the explicit confirmation before enabling. */
@Composable
private fun NextLaunchCleanupToggle(args: PrivacyScreenArgs, effectiveEnabled: Boolean) {
    var confirmEnable by remember { mutableStateOf(false) }
    SettingsToggleRow(
        title = stringResource(R.string.next_launch_cleanup_title),
        checked = effectiveEnabled,
        onToggle = {
            if (effectiveEnabled) {
                args.nextLaunchCleanupActions.onSetEnabled(false)
            } else {
                confirmEnable = true
            }
        },
        subtitle = stringResource(R.string.next_launch_cleanup_subtitle),
        testTag = "next_launch_cleanup_toggle",
    )
    if (confirmEnable) {
        NextLaunchCleanupConfirmDialog(args, onDismiss = { confirmEnable = false })
    }
}

/** The honest opt-in confirmation shown before enabling the cleanup. */
@Composable
private fun NextLaunchCleanupConfirmDialog(args: PrivacyScreenArgs, onDismiss: () -> Unit) {
    NoxConfirmDialog(
        NoxConfirmDialogArgs(
            title = stringResource(R.string.next_launch_cleanup_confirm_title),
            message = stringResource(R.string.next_launch_cleanup_confirm_message),
            confirmLabel = stringResource(R.string.next_launch_cleanup_confirm_action),
            onConfirm = {
                onDismiss()
                args.nextLaunchCleanupActions.onSetEnabled(true)
            },
            onDismiss = onDismiss,
            confirmTestTag = "next_launch_cleanup_confirm_enable",
            dismissTestTag = "next_launch_cleanup_confirm_cancel",
        ),
    )
}

/** The interval row, shown only while the opt-in is effective. */
@Composable
private fun NextLaunchCleanupIntervalRow(args: PrivacyScreenArgs, intervalDays: Int) {
    NoxRowItem(
        title = stringResource(R.string.next_launch_cleanup_interval_title),
        value = nextLaunchCleanupIntervalLabel(intervalDays),
        onClick = {
            val index = NEXT_LAUNCH_CLEANUP_INTERVAL_CYCLE.indexOf(intervalDays)
            val next = NEXT_LAUNCH_CLEANUP_INTERVAL_CYCLE[(index + 1) % NEXT_LAUNCH_CLEANUP_INTERVAL_CYCLE.size]
            args.nextLaunchCleanupActions.onSetIntervalDays(next)
        },
        modifier = Modifier.testTag("next_launch_cleanup_interval"),
    )
}

/** The last successful cleanup and the next expected cleanup. */
@Composable
private fun NextLaunchCleanupStatusRows(args: PrivacyScreenArgs, effectiveEnabled: Boolean) {
    NextLaunchCleanupLastRow(args.nextLaunchCleanup)
    NoxRowItem(
        title = stringResource(R.string.next_launch_cleanup_status_next),
        value = nextLaunchCleanupNextLabel(args.nextLaunchCleanup, effectiveEnabled),
        showChevron = false,
        modifier = Modifier.testTag("next_launch_cleanup_next"),
    )
}

/** The last cleanup row, or an honest never-cleaned row before the first success. */
@Composable
private fun NextLaunchCleanupLastRow(cleanup: NextLaunchCleanupUiState) {
    val hasSuccessfulCleanup = cleanup.hasSuccessfulCleanup()
    NoxRowItem(
        title =
            if (hasSuccessfulCleanup) {
                stringResource(R.string.next_launch_cleanup_status_last)
            } else {
                stringResource(R.string.next_launch_cleanup_never)
            },
        value =
            if (hasSuccessfulCleanup) {
                formatTimestamp(cleanup.lastCleanupAt)
            } else {
                null
            },
        showChevron = false,
        modifier = Modifier.testTag("next_launch_cleanup_last"),
    )
}

/** The localized label of one supported interval. */
@Composable
private fun nextLaunchCleanupIntervalLabel(intervalDays: Int): String =
    when (intervalDays) {
        NEXT_LAUNCH_CLEANUP_INTERVAL_ONE_DAY -> stringResource(R.string.next_launch_cleanup_interval_daily)
        NEXT_LAUNCH_CLEANUP_INTERVAL_THREE_DAYS -> stringResource(R.string.next_launch_cleanup_interval_3days)
        else -> stringResource(R.string.next_launch_cleanup_interval_weekly)
    }

/** The next expected cleanup time; an upcoming open is labelled as such. */
@Composable
private fun nextLaunchCleanupNextLabel(state: NextLaunchCleanupUiState, effectiveEnabled: Boolean): String {
    val now = remember { System.currentTimeMillis() }
    return when (val label = state.resolveNextLaunchCleanupNextLabel(effectiveEnabled, nowMs = now)) {
        NextLaunchCleanupNextLabel.Off -> stringResource(R.string.next_launch_cleanup_status_off)
        NextLaunchCleanupNextLabel.AfterFirst -> stringResource(R.string.next_launch_cleanup_next_after_first)
        NextLaunchCleanupNextLabel.OnOpen -> stringResource(R.string.next_launch_cleanup_next_on_open)
        is NextLaunchCleanupNextLabel.At -> formatTimestamp(label.timestampMs)
    }
}
