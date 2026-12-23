package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.local.DecryptedBackup
import java.time.OffsetDateTime

private val CREATED_AT_LABEL = Regex("[0-9TtZz:.+\\-]{1,40}")
private val DEVICE_LABEL = Regex("[A-Za-z0-9._+/=\\-]{1,64}")
private val PATH_LIKE_LABEL = Regex("(^[/.])|(/$)|(\\.\\.)|(//)|[\\s\\\\]")

/**
 * Returns a safe creation timestamp from an envelope, or null when the value
 * is missing, malformed or looks like a URL, query or path.
 */
internal fun safeCreatedAtLabel(createdAt: String?): String? {
    val label = createdAt?.safePreviewLabel(pattern = CREATED_AT_LABEL, maxLength = 40) ?: return null
    return label.takeIf { runCatching { OffsetDateTime.parse(it) }.isSuccess }
}

/**
 * Returns a safe device identifier from an envelope, or null when the value is
 * blank, oversized or looks like a URL, query or path. A slash is allowed
 * inside an opaque identifier (valid base64 may contain one) as long as the
 * label is not path-like.
 */
internal fun safeDeviceLabel(deviceLabel: String?): String? = deviceLabel?.safePreviewLabel(pattern = DEVICE_LABEL)

/** Rejects URL, query, path-like, unexpected or oversized envelope labels before display. */
private fun String.safePreviewLabel(pattern: Regex, maxLength: Int = 64): String? {
    if (isBlank() || length > maxLength) {
        return null
    }
    val unsafe = listOf("://", "?", "#", "@", "\\", "\n", "\r")
    return takeIf { label ->
        pattern.matches(label) &&
            unsafe.none { token -> label.contains(token) } &&
            !PATH_LIKE_LABEL.containsMatchIn(label)
    }
}

/**
 * Builds the replay confirmation message with a safe creation timestamp. The
 * envelope value is never interpolated raw: a missing, malformed or unsafe
 * timestamp is passed to [text] as null so the caller can substitute a
 * localized unknown-time label.
 */
internal fun replayConfirmationMessage(
    decrypted: DecryptedBackup,
    freshness: BackupFreshness?,
    text: (createdAt: String?, counter: Long, baseline: Long) -> String,
): String =
    text(
        safeCreatedAtLabel(decrypted.createdAt),
        decrypted.counter,
        freshness?.baseline ?: 0L,
    )
