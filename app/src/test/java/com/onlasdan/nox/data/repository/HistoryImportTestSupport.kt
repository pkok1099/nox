package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.HistoryEntity
import org.junit.Assert.assertEquals

/** UTF-8 byte-order mark used by BOM import fixtures. */
internal const val HISTORY_TEST_BOM = "\uFEFF"

/** History CSV header shared by import fixtures. */
internal const val HISTORY_CSV_HEADER = "title,url,domain,visitedAt"

/** Export timestamp used by JSON fixtures. */
internal const val HISTORY_TEST_EXPORTED_AT = 1_700_000_000_000L

/** Default valid history timestamp used by fixtures. */
internal const val HISTORY_TEST_VALID_TIME = 1_000L

/** Standalone apostrophe used by formula guard fixtures. */
internal const val HISTORY_TEST_APOSTROPHE = "'"

/** Parses [raw] and requires a success result. */
internal fun parseSuccess(raw: String): HistoryImportResult.Success =
    when (val result = HistoryImportParser.parse(raw)) {
        is HistoryImportResult.Success -> result
        is HistoryImportResult.Failure -> throw AssertionError("expected success but was $result")
    }

/** Parses [raw] and requires a failure result. */
internal fun parseFailure(raw: String): HistoryImportResult.Failure =
    when (val result = HistoryImportParser.parse(raw)) {
        is HistoryImportResult.Success -> throw AssertionError("expected failure but was $result")
        is HistoryImportResult.Failure -> result
    }

/** Asserts that parsing [raw] fails with [reason]. */
internal fun assertFailure(raw: String, reason: HistoryImportFailureReason) {
    assertEquals(reason, parseFailure(raw).reason)
}

/** Builds a history fixture row; [domain] defaults to an ignored export value. */
internal fun historyEntity(
    title: String,
    url: String,
    domain: String = "ignored.example",
    visitedAt: Long,
): HistoryEntity =
    HistoryEntity(
        title = title,
        url = url,
        domain = domain,
        visitedAt = visitedAt,
    )
