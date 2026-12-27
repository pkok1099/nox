package com.onlasdan.nox.data.repository

/**
 * Bounded, incremental RFC 4180 CSV reader. It reads one record at a time so the caller can stop
 * at an entry limit instead of materializing an unbounded row list. Double-quoted fields may
 * contain commas, doubled quotes, CR and LF; records may end with LF, CRLF or CR; physically
 * blank lines outside quotes are skipped. An unterminated quoted field marks [isMalformed].
 */
internal class HistoryImportCsvReader(private val raw: String) {
    private val fields = mutableListOf<String>()
    private val field = StringBuilder()
    private var index = 0
    private var inQuotes = false
    private var recordHasContent = false

    /** Whether the input ended inside an unterminated quoted field. */
    var isMalformed: Boolean = false
        private set

    /** Reads the next non-blank record, or null when the input is exhausted or malformed. */
    fun nextRecord(): List<String>? {
        var record: List<String>? = null
        while (record == null && index < raw.length) {
            if (consumeCharacter()) {
                record = finishedRecord()
            }
        }
        return record ?: finishInput()
    }

    /** Finishes the input at EOF, flagging an open quote as malformed. */
    private fun finishInput(): List<String>? {
        if (inQuotes) {
            isMalformed = true
            resetRecord()
            return null
        }
        return finishedRecord()
    }

    /** Finishes the current record, or resets it when only blank space was read. */
    private fun finishedRecord(): List<String>? {
        if (!recordHasContent) {
            resetRecord()
            return null
        }
        finishField()
        val record = fields.toList()
        resetRecord()
        return record
    }

    /** Consumes one character and returns whether an unquoted record line ended. */
    private fun consumeCharacter(): Boolean {
        val ch = raw[index]
        return if (inQuotes) {
            consumeQuotedCharacter(ch)
            false
        } else {
            consumeUnquotedCharacter(ch)
        }
    }

    /** Consumes one character outside quotes, returning true after a record line ending. */
    private fun consumeUnquotedCharacter(ch: Char): Boolean =
        when (ch) {
            '"' -> {
                inQuotes = true
                recordHasContent = true
                index++
                false
            }

            ',' -> {
                finishField()
                recordHasContent = true
                index++
                false
            }

            '\r', '\n' -> {
                consumeLineEnding(ch)
                true
            }

            else -> {
                consumePlainCharacter(ch)
            }
        }

    /** Appends one ordinary character outside quotes to the current field. */
    private fun consumePlainCharacter(ch: Char): Boolean {
        field.append(ch)
        if (!ch.isWhitespace()) {
            recordHasContent = true
        }
        index++
        return false
    }

    /** Consumes one character inside a quoted field, handling doubled quotes. */
    private fun consumeQuotedCharacter(ch: Char) {
        if (ch != '"') {
            field.append(ch)
            index++
        } else if (index + 1 < raw.length && raw[index + 1] == '"') {
            field.append('"')
            index += 2
        } else {
            inQuotes = false
            index++
        }
    }

    /** Advances past a record line ending, consuming both characters of CRLF. */
    private fun consumeLineEnding(ch: Char) {
        index++
        if (ch == '\r' && index < raw.length) {
            if (raw[index] == '\n') {
                index++
            }
        }
    }

    /** Finishes the current field and appends it to the record. */
    private fun finishField() {
        fields.add(field.toString())
        field.clear()
    }

    /** Clears all per-record state. */
    private fun resetRecord() {
        fields.clear()
        field.clear()
        recordHasContent = false
        inQuotes = false
    }
}
