package com.onlasdan.nox.ui.viewmodel

import android.content.res.Resources
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.DecryptedBackup
import com.onlasdan.nox.data.repository.FullBackupPayload
import com.onlasdan.nox.data.repository.repositoryJson
import java.text.SimpleDateFormat
import java.util.Date

/**
 * A safe, read-only preview of a decoded full backup payload.
 *
 * The preview exposes counts, timestamps and flags only. It never contains a
 * password, passphrase, token, URL, query, file path or saved-page content,
 * because those values are not copied out of the payload.
 *
 * A preview describes what the payload carries ("will be imported"); the
 * counts returned by an import describe what was actually added. Keep the two
 * apart so the UI never reports preview data as imported data.
 */
public data class BackupPreview(
    /** The payload format version. */
    public val version: Int,
    /** The payload export timestamp in epoch milliseconds. */
    public val exportedAt: Long,
    /** The number of bookmark entries in the payload. */
    public val bookmarkCount: Int,
    /** The number of history entries in the payload. */
    public val historyCount: Int,
    /** The number of user scripts in the payload. */
    public val scriptCount: Int,
    /** The custom ad filters and cosmetic selectors in the payload. */
    public val adFilterCount: Int,
    /** The ad-filter subscriptions in the payload. */
    public val adSubscriptionCount: Int,
    /** The number of tabs in the payload. */
    public val tabCount: Int,
    /** The number of download records in the payload. */
    public val downloadCount: Int,
    /** The number of saved passwords in the payload. */
    public val savedPasswordCount: Int,
    /** The number of saved pages in the payload. */
    public val savedPageCount: Int,
    /** The number of search history entries in the payload. */
    public val searchHistoryCount: Int,
    /** Whether the payload carries a settings block. */
    public val hasSettings: Boolean,
    /**
     * Whether the payload carries user data that should be encrypted. When
     * true the UI must show an encryption warning.
     */
    public val hasSensitiveData: Boolean,
    /**
     * The safe device identifier supplied by an envelope, or null when the
     * source has none (for example a local plaintext backup). Never invented.
     */
    public val deviceLabel: String? = null,
    /**
     * The envelope creation timestamp, or null when the source has none. The
     * local plaintext payload only carries [exportedAt].
     */
    public val createdAt: String? = null,
) {
    /** Builds previews from an already decoded payload without mutating it. */
    internal companion object {
        /**
         * Builds a preview from [payload].
         * @param payload the decoded full-backup payload.
         * @param deviceLabel the envelope-provided device identifier, if any.
         * @param createdAt the envelope-provided creation timestamp, if any.
         */
        internal fun fromPayload(
            payload: FullBackupPayload,
            deviceLabel: String? = null,
            createdAt: String? = null,
        ): BackupPreview =
            BackupPreview(
                version = payload.version,
                exportedAt = payload.exportedAt,
                bookmarkCount = payload.bookmarks.size,
                historyCount = payload.history.size,
                scriptCount = payload.scripts.size,
                adFilterCount =
                    payload.customAdFilters.size +
                        payload.customCosmeticAdSelectors.values.sumOf { it.size },
                adSubscriptionCount = payload.adSubscriptions.size,
                tabCount = payload.tabs.size,
                downloadCount = payload.downloads.size,
                savedPasswordCount = payload.savedPasswords.size,
                savedPageCount = payload.savedPages.size,
                searchHistoryCount = payload.searchHistory.size,
                hasSettings = payload.settings != null,
                hasSensitiveData = payload.hasSensitiveContent(),
                deviceLabel = deviceLabel,
                createdAt = createdAt,
            )
    }
}

/** The real phases a restore goes through before it reports a result. */
public enum class BackupRestorePhase {
    /** Reading the selected source into memory. */
    PREPARING,

    /** Decoding and validating the payload and building its preview. */
    VALIDATING,

    /** Applying the selected categories to the local store. */
    APPLYING,

    /** Refreshing the in-memory views after a successful apply. */
    REFRESHING,
}

/** Returns the localized label of a real restore phase, or null when idle. */
internal fun backupPhaseLabelRes(phase: BackupRestorePhase?): Int? =
    when (phase) {
        BackupRestorePhase.PREPARING -> R.string.backup_phase_preparing
        BackupRestorePhase.VALIDATING -> R.string.backup_phase_validating
        BackupRestorePhase.APPLYING -> R.string.backup_phase_applying
        BackupRestorePhase.REFRESHING -> R.string.backup_phase_refreshing
        null -> null
    }

/**
 * Decodes [raw] into a safe [BackupPreview] without applying anything.
 *
 * [deviceLabel] and [createdAt] are only supplied when an envelope carried
 * them; local plaintext backups leave both null. The returned failure keeps
 * the parse exception so callers can record one redacted diagnostic.
 */
internal fun backupPreviewFromJson(
    raw: String,
    deviceLabel: String? = null,
    createdAt: String? = null,
): Result<BackupPreview> =
    runCatching {
        val payload = repositoryJson.decodeFromString<FullBackupPayload>(raw)
        BackupPreview.fromPayload(payload = payload, deviceLabel = deviceLabel, createdAt = createdAt)
    }

/**
 * Builds a [BackupPreview] from a decrypted envelope, carrying the envelope's
 * device and creation metadata. Legacy envelopes carry no identity, so those
 * labels stay null instead of being invented.
 */
internal fun backupPreviewFromEnvelope(decrypted: DecryptedBackup): Result<BackupPreview> =
    backupPreviewFromJson(
        raw = decrypted.payload,
        deviceLabel = decrypted.deviceId.takeIf { it.isNotBlank() },
        createdAt = decrypted.createdAt.takeIf { it.isNotBlank() },
    )

/**
 * Formats a localized, safe preview summary for the confirmation dialog.
 *
 * The summary lists the payload version, timestamps, optional envelope device,
 * one count per category, the settings flag, the sensitive-data warning and
 * the note that local WebDAV settings stay untouched. It contains counts,
 * timestamps and flags only, never a payload value, URL, path or credential.
 */
internal fun formatBackupPreviewSummary(preview: BackupPreview, resources: Resources): String {
    val lines = previewMetadataLines(preview, resources).toMutableList()
    val parts = previewCategoryParts(preview, resources)
    lines += resources.getString(R.string.backup_preview_counts, parts.joinToString(", "))
    if (preview.hasSettings) {
        lines += resources.getString(R.string.backup_preview_settings)
    }
    if (preview.hasSensitiveData) {
        lines += resources.getString(R.string.backup_preview_sensitive_warning)
    }
    lines += resources.getString(R.string.backup_preview_webdav_local_note)
    return lines.joinToString("\n")
}

/** Builds the version, timestamp and optional envelope labels of a preview summary. */
private fun previewMetadataLines(preview: BackupPreview, resources: Resources): List<String> {
    val lines = mutableListOf<String>()
    lines += resources.getString(R.string.backup_preview_version, preview.version)
    if (preview.exportedAt > 0L) {
        lines +=
            resources.getString(
                R.string.backup_preview_exported_at,
                formatPreviewTimestamp(epochMs = preview.exportedAt, resources = resources),
            )
    }
    preview.createdAt?.safePreviewLabel(pattern = CREATED_AT_LABEL, maxLength = 40)?.let { createdAt ->
        lines += resources.getString(R.string.backup_preview_created_at, createdAt)
    }
    preview.deviceLabel?.safePreviewLabel(pattern = DEVICE_LABEL)?.let { deviceLabel ->
        lines += resources.getString(R.string.backup_preview_device, deviceLabel)
    }
    return lines
}

/** Builds the localization of every preview category count. */
private fun previewCategoryParts(preview: BackupPreview, resources: Resources): List<String> =
    listOf(
        plural(resources, R.plurals.backup_import_bookmarks, preview.bookmarkCount),
        plural(resources, R.plurals.backup_import_scripts, preview.scriptCount),
        plural(resources, R.plurals.backup_import_ad_filters, preview.adFilterCount),
        plural(resources, R.plurals.backup_import_ad_subscriptions, preview.adSubscriptionCount),
        plural(resources, R.plurals.backup_import_history, preview.historyCount),
        plural(resources, R.plurals.backup_import_tabs, preview.tabCount),
        plural(resources, R.plurals.backup_import_downloads, preview.downloadCount),
        plural(resources, R.plurals.backup_import_saved_passwords, preview.savedPasswordCount),
        plural(resources, R.plurals.backup_import_saved_pages, preview.savedPageCount),
        plural(resources, R.plurals.backup_import_search_history, preview.searchHistoryCount),
    )

private val CREATED_AT_LABEL = Regex("[0-9TtZz:.+\\-]{1,40}")
private val DEVICE_LABEL = Regex("[A-Za-z0-9._+/=\\-]{1,64}")

/** Rejects URL, query, path-like, unexpected or oversized envelope labels before display. */
private fun String.safePreviewLabel(pattern: Regex, maxLength: Int = 64): String? {
    if (isBlank() || length > maxLength) {
        return null
    }
    val unsafe = listOf("://", "?", "#", "@", "\\", "\n", "\r")
    return takeIf { label -> pattern.matches(label) && unsafe.none { token -> label.contains(token) } }
}

/** Formats one payload timestamp with the active resource locale. */
private fun formatPreviewTimestamp(epochMs: Long, resources: Resources): String {
    val locale = resources.configuration.locales[0]
    return SimpleDateFormat("dd MMM yyyy HH:mm", locale).format(Date(epochMs))
}

/** Returns whether [this] payload carries any user data worth encrypting. */
private fun FullBackupPayload.hasSensitiveContent(): Boolean =
    listOf(
        settings != null,
        bookmarks.isNotEmpty(),
        customAdFilters.isNotEmpty(),
        customCosmeticAdSelectors.isNotEmpty(),
        scripts.isNotEmpty(),
        adSubscriptions.isNotEmpty(),
        history.isNotEmpty(),
        tabs.isNotEmpty(),
        downloads.isNotEmpty(),
        savedPasswords.isNotEmpty(),
        savedPages.isNotEmpty(),
        searchHistory.isNotEmpty(),
    ).any { it }
