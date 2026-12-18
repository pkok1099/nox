package com.onlasdan.nox.data.repository

/**
 * Parses every CSV record in [rawCsv].
 *
 * Fields may be quoted; quoted fields can contain commas, doubled quotes, CR and LF.
 * Records may end with LF, CRLF or CR. Blank physical lines outside quoted fields are
 * skipped, matching the importer's historical `lines().filter { it.isNotBlank() }` behaviour.
 */
internal fun parseCsvRecords(rawCsv: String): List<List<String>> = CsvRecordParser(rawCsv).parse()

/** Stateful parser for CSV records that may span physical lines inside quoted fields. */
private class CsvRecordParser(private val rawCsv: String) {
    private val records = mutableListOf<List<String>>()
    private val fields = mutableListOf<String>()
    private val field = StringBuilder()
    private val rawRecord = StringBuilder()
    private var inQuotes = false

    /** Parses and returns all non-blank records. */
    fun parse(): List<List<String>> {
        var index = 0
        while (index < rawCsv.length) {
            index =
                if (inQuotes) {
                    consumeQuoted(index)
                } else {
                    consumeUnquoted(index)
                }
        }
        finishRecord()
        return records
    }

    /** Consumes one character inside a quoted field. */
    private fun consumeQuoted(index: Int): Int {
        val ch = rawCsv[index]
        rawRecord.append(ch)
        return when {
            ch != '"' -> {
                field.append(ch)
                index + 1
            }

            index + 1 < rawCsv.length && rawCsv[index + 1] == '"' -> {
                field.append('"')
                rawRecord.append('"')
                index + 2
            }

            else -> {
                inQuotes = false
                index + 1
            }
        }
    }

    /** Consumes one character outside a quoted field. */
    private fun consumeUnquoted(index: Int): Int =
        when (rawCsv[index]) {
            '"' -> {
                inQuotes = true
                rawRecord.append('"')
                index + 1
            }

            ',' -> {
                finishField()
                rawRecord.append(',')
                index + 1
            }

            '\r', '\n' -> {
                finishRecord()
                consumeLineEnding(index, rawCsv[index])
            }

            else -> {
                val ch = rawCsv[index]
                field.append(ch)
                rawRecord.append(ch)
                index + 1
            }
        }

    /** Finishes the current field. */
    private fun finishField() {
        fields.add(field.toString())
        field.clear()
    }

    /** Finishes the current record, skipping records that are physically blank. */
    private fun finishRecord() {
        finishField()
        if (rawRecord.isNotBlank()) {
            records.add(fields.toList())
        }
        fields.clear()
        rawRecord.clear()
    }

    /** Returns the index after a CR or LF, skipping an optional LF after a CR. */
    private fun consumeLineEnding(index: Int, ch: Char): Int {
        val next = index + 1
        val isCrLf = ch == '\r' && next < rawCsv.length && rawCsv[next] == '\n'
        return if (isCrLf) {
            next + 1
        } else {
            next
        }
    }
}
