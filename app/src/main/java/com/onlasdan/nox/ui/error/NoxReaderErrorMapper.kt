package com.onlasdan.nox.ui.error

import com.onlasdan.nox.R

/** Why reader mode fell back or could not extract an article. */
public enum class ReaderFallbackReason {
    /** The extraction script returned no usable JSON. */
    NO_CONTENT,

    /** Parsing the extraction result failed. */
    EXTRACT_FAILED,

    /** The article JSON contained no content blocks. */
    NO_MAIN_CONTENT,

    /** There is no active WebView to extract from. */
    NO_ACTIVE_PAGE,
}

/**
 * Maps reader fallback reasons to message resources. The extraction logic
 * itself stays in `ReaderExtractor`; this mapper only assigns the user text.
 */
public object NoxReaderErrorMapper {
    /**
     * Maps a reader fallback reason to a friendly message.
     * @param reason the fallback reason.
     * @param technicalDetail the original technical detail, if available.
     */
    public fun mapFallback(reason: ReaderFallbackReason, technicalDetail: String? = null): UserErrorSpec {
        val (messageRes, code) =
            when (reason) {
                ReaderFallbackReason.NO_CONTENT -> {
                    R.string.error_reader_no_content to "reader_no_content"
                }

                ReaderFallbackReason.EXTRACT_FAILED -> {
                    R.string.error_reader_extract_failed to "reader_extract_failed"
                }

                ReaderFallbackReason.NO_MAIN_CONTENT -> {
                    R.string.error_reader_no_main_content to "reader_no_main_content"
                }

                ReaderFallbackReason.NO_ACTIVE_PAGE -> {
                    R.string.error_reader_no_active_page to "reader_no_active_page"
                }
            }
        return userErrorSpec(messageRes = messageRes, code = code, technicalDetail = technicalDetail)
    }
}
