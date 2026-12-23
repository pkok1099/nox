package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.local.DecryptedBackup
import java.time.OffsetDateTime
import java.util.Base64

private val CREATED_AT_LABEL = Regex("[0-9TtZz:.+\\-]{1,40}")
private val DEVICE_LABEL = Regex("[A-Za-z0-9._+/=\\-]{1,64}")
private val PATH_LIKE_LABEL = Regex("(^[/.])|(/$)|(\\.\\.)|(//)|[\\s\\\\]")
private val BASE64_LABEL = Regex("[A-Za-z0-9+/]+={1,2}")
private const val BASE64_LABEL_MAX_LENGTH = 64
private const val BASE64_GROUP_LENGTH = 4
private val UNSAFE_LABEL_TOKENS = listOf("://", "?", "#", "@", "\\", "\n", "\r")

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
 * blank, oversized or looks like a URL, query or path. A canonical standard
 * Base64 identifier is accepted even when it starts with `/` or contains `//`,
 * because those slashes are data encoded from the 16-byte device ID rather
 * than path separators.
 */
internal fun safeDeviceLabel(deviceLabel: String?): String? =
    deviceLabel?.safePreviewLabel(
        pattern = DEVICE_LABEL,
        allowPathLike = deviceLabel.isCanonicalBase64Label(),
    )

/** Rejects URL, query, path-like, unexpected or oversized envelope labels before display. */
private fun String.safePreviewLabel(
    pattern: Regex,
    maxLength: Int = 64,
    allowPathLike: Boolean = false,
): String? {
    val safeShape = !isBlank() && length <= maxLength && pattern.matches(this)
    val safeTokens = UNSAFE_LABEL_TOKENS.none { token -> contains(token) }
    val safePath = allowPathLike || !PATH_LIKE_LABEL.containsMatchIn(this)
    return takeIf { safeShape && safeTokens && safePath }
}

/**
 * Checks for canonical, padded standard Base64. Re-encoding rejects malformed
 * padding and non-zero trailing bits instead of silently accepting them.
 */
private fun String.isCanonicalBase64Label(): Boolean {
    val base64Length =
        length in BASE64_GROUP_LENGTH..BASE64_LABEL_MAX_LENGTH &&
            length % BASE64_GROUP_LENGTH == 0
    if (!base64Length || !BASE64_LABEL.matches(this)) {
        return false
    }
    val decoded = runCatching { Base64.getDecoder().decode(this) }.getOrNull()
    return decoded != null && Base64.getEncoder().encodeToString(decoded) == this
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
