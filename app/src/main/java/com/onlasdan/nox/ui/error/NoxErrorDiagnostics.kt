package com.onlasdan.nox.ui.error

/** One retained technical detail of a mapped user error. */
public data class NoxErrorDiagnosticEntry(
    /** The feature area that produced the error. */
    public val area: NoxErrorArea,
    /** The stable diagnostic category. */
    public val code: String,
    /** The redacted technical detail. */
    public val detail: String,
    /** When the error was recorded, in epoch milliseconds. */
    public val timestamp: Long,
)

/**
 * In-memory, thread-safe ring buffer of technical error details.
 *
 * Only the most recent [MAX_ENTRIES] entries are retained. The buffer is a
 * diagnostic aid, not persistent storage and not part of any backup.
 */
public object NoxErrorDiagnostics {
    /** The maximum number of retained entries. */
    public const val MAX_ENTRIES: Int = 100

    private val entries = ArrayDeque<NoxErrorDiagnosticEntry>()
    private val lock = Any()

    /**
     * Records one error detail, dropping the oldest entry when the buffer is full.
     * @param area the feature area.
     * @param code the stable diagnostic category.
     * @param detail the technical detail; HTTP(S) URLs are redacted.
     * @param timestamp the record time, in epoch milliseconds.
     */
    public fun record(
        area: NoxErrorArea,
        code: String,
        detail: String?,
        timestamp: Long = System.currentTimeMillis(),
    ) {
        synchronized(lock) {
            if (entries.size >= MAX_ENTRIES) {
                entries.removeFirst()
            }
            entries.addLast(
                NoxErrorDiagnosticEntry(
                    area = area,
                    code = code,
                    detail = redactHttpUrlsInText(detail.orEmpty()),
                    timestamp = timestamp,
                ),
            )
        }
    }

    /**
     * Records the mapped error [spec] under [area].
     * @param area the feature area.
     * @param spec the mapped user error.
     * @param timestamp the record time, in epoch milliseconds.
     */
    public fun record(
        area: NoxErrorArea,
        spec: UserErrorSpec,
        timestamp: Long = System.currentTimeMillis(),
    ) {
        record(area = area, code = spec.code, detail = spec.technicalDetail, timestamp = timestamp)
    }

    /** Returns an immutable snapshot of the retained entries, oldest first. */
    public fun snapshot(): List<NoxErrorDiagnosticEntry> = synchronized(lock) { entries.toList() }

    /** Removes every retained entry. */
    public fun clear() {
        synchronized(lock) { entries.clear() }
    }

    /** Returns the number of retained entries. */
    public fun size(): Int = synchronized(lock) { entries.size }
}
