package com.onlasdan.nox.ui.error

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

private const val SAMPLE_TIMESTAMP = 1_234L
private const val SAMPLE_EXTRA_TIMESTAMP = 5_678L
private const val OVERFLOW_RECORDS = 150
private const val FIRST_RETAINED_INDEX = 50
private const val LAST_RECORD_INDEX = 149
private const val THREAD_COUNT = 4
private const val RECORDS_PER_THREAD = 50
private const val AWAIT_SECONDS = 5L
private const val SAMPLE_CODE = "sample_code"
private const val SAMPLE_DETAIL = "raw technical detail"

/** Records one batch of diagnostics from [thread] and signals [latch]. */
private fun recordBatch(thread: Int, latch: CountDownLatch) {
    repeat(RECORDS_PER_THREAD) { index ->
        NoxErrorDiagnostics.record(
            area = NoxErrorArea.DNS,
            code = "t$thread-$index",
            detail = SAMPLE_DETAIL,
        )
    }
    latch.countDown()
}

/**
 * Tests the bounded, thread-safe in-memory ring buffer of [NoxErrorDiagnostics].
 */
public class NoxErrorDiagnosticsTest {
    /** Clears the shared buffer before every test. */
    @Before
    public fun clearDiagnostics() {
        NoxErrorDiagnostics.clear()
    }

    /** Verifies area, code, detail and timestamp are retained as recorded. */
    @Test
    public fun `record keeps area code detail and timestamp`() {
        NoxErrorDiagnostics.record(
            area = NoxErrorArea.WEBDAV,
            code = SAMPLE_CODE,
            detail = SAMPLE_DETAIL,
            timestamp = SAMPLE_TIMESTAMP,
        )
        val entry = NoxErrorDiagnostics.snapshot().single()
        assertEquals(NoxErrorArea.WEBDAV, entry.area)
        assertEquals(SAMPLE_CODE, entry.code)
        assertEquals(SAMPLE_DETAIL, entry.detail)
        assertEquals(SAMPLE_TIMESTAMP, entry.timestamp)
    }

    /** Verifies a mapped spec contributes its code and technical detail. */
    @Test
    public fun `record accepts a mapped error spec`() {
        val spec = UserErrorSpec(messageRes = 1, technicalDetail = SAMPLE_DETAIL, code = SAMPLE_CODE)
        NoxErrorDiagnostics.record(area = NoxErrorArea.BACKUP, spec = spec, timestamp = SAMPLE_TIMESTAMP)
        val entry = NoxErrorDiagnostics.snapshot().single()
        assertEquals(NoxErrorArea.BACKUP, entry.area)
        assertEquals(SAMPLE_CODE, entry.code)
        assertEquals(SAMPLE_DETAIL, entry.detail)
    }

    /** Verifies the ring buffer drops the oldest entries once it is full. */
    @Test
    public fun `ring buffer keeps only the newest entries`() {
        repeat(OVERFLOW_RECORDS) { index ->
            NoxErrorDiagnostics.record(
                area = NoxErrorArea.DOWNLOAD,
                code = "error-$index",
                detail = SAMPLE_DETAIL,
                timestamp = index.toLong(),
            )
        }
        val snapshot = NoxErrorDiagnostics.snapshot()
        assertEquals(NoxErrorDiagnostics.MAX_ENTRIES, snapshot.size)
        assertEquals("error-$FIRST_RETAINED_INDEX", snapshot.first().code)
        assertEquals("error-$LAST_RECORD_INDEX", snapshot.last().code)
    }

    /** Verifies a snapshot is a stable copy, not a live view of the buffer. */
    @Test
    public fun `snapshot stays stable after later records`() {
        NoxErrorDiagnostics.record(
            area = NoxErrorArea.DNS,
            code = SAMPLE_CODE,
            detail = SAMPLE_DETAIL,
            timestamp = SAMPLE_TIMESTAMP,
        )
        val snapshot = NoxErrorDiagnostics.snapshot()
        NoxErrorDiagnostics.record(
            area = NoxErrorArea.DNS,
            code = "second",
            detail = SAMPLE_DETAIL,
            timestamp = SAMPLE_EXTRA_TIMESTAMP,
        )
        assertEquals(1, snapshot.size)
        assertEquals(2, NoxErrorDiagnostics.snapshot().size)
        assertEquals(SAMPLE_CODE, snapshot.single().code)
    }

    /** Verifies clearing removes every retained entry. */
    @Test
    public fun `clear empties the buffer`() {
        NoxErrorDiagnostics.record(area = NoxErrorArea.DNS, code = SAMPLE_CODE, detail = SAMPLE_DETAIL)
        NoxErrorDiagnostics.clear()
        assertEquals(0, NoxErrorDiagnostics.size())
        assertTrue(NoxErrorDiagnostics.snapshot().isEmpty())
    }

    /** Verifies concurrent writers never exceed the bound and leave complete entries. */
    @Test
    public fun `concurrent writers stay bounded`() {
        val latch = CountDownLatch(THREAD_COUNT)
        val executor = Executors.newFixedThreadPool(THREAD_COUNT)
        try {
            repeat(THREAD_COUNT) { thread ->
                executor.execute { recordBatch(thread, latch) }
            }
            assertTrue(latch.await(AWAIT_SECONDS, TimeUnit.SECONDS))
        } finally {
            executor.shutdownNow()
        }
        val snapshot = NoxErrorDiagnostics.snapshot()
        assertEquals(NoxErrorDiagnostics.MAX_ENTRIES, snapshot.size)
        assertTrue(snapshot.all { entry -> entry.area == NoxErrorArea.DNS && entry.detail == SAMPLE_DETAIL })
    }
}
