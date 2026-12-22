package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.repository.FullBackupPayload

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
internal data class BackupPreview(
    /** The payload format version. */
    val version: Int,
    /** The payload export timestamp in epoch milliseconds. */
    val exportedAt: Long,
    /** The number of bookmark entries in the payload. */
    val bookmarkCount: Int,
    /** The number of history entries in the payload. */
    val historyCount: Int,
    /** The number of user scripts in the payload. */
    val scriptCount: Int,
    /** The custom ad filters and cosmetic selectors in the payload. */
    val adFilterCount: Int,
    /** The ad-filter subscriptions in the payload. */
    val adSubscriptionCount: Int,
    /** The number of tabs in the payload. */
    val tabCount: Int,
    /** The number of download records in the payload. */
    val downloadCount: Int,
    /** The number of saved passwords in the payload. */
    val savedPasswordCount: Int,
    /** The number of saved pages in the payload. */
    val savedPageCount: Int,
    /** The number of search history entries in the payload. */
    val searchHistoryCount: Int,
    /** Whether the payload carries a settings block. */
    val hasSettings: Boolean,
    /**
     * Whether the payload carries user data that should be encrypted. When
     * true the UI must show an encryption warning.
     */
    val hasSensitiveData: Boolean,
    /**
     * The safe device identifier supplied by an envelope, or null when the
     * source has none (for example a local plaintext backup). Never invented.
     */
    val deviceLabel: String? = null,
) {
    /** Builds previews from an already decoded payload without mutating it. */
    internal companion object {
        /**
         * Builds a preview from [payload].
         * @param payload the decoded full-backup payload.
         * @param deviceLabel the envelope-provided device identifier, if any.
         */
        internal fun fromPayload(payload: FullBackupPayload, deviceLabel: String? = null): BackupPreview =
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
            )
    }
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
