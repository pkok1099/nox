package com.onlasdan.nox.data.repository

/** Parses one CSV line, honouring double-quoted fields. */
internal class CsvLineParser(private val line: String) {
    private val result = mutableListOf<String>()
    private val current = StringBuilder()
    private var inQuotes = false

    /** Parses the line into its fields. */
    fun parse(): List<String> {
        var i = 0
        while (i < line.length) {
            i = consumeChar(i)
        }
        result.add(current.toString())
        return result
    }

    /** Consumes the character at [index] and returns the next index. */
    private fun consumeChar(index: Int): Int {
        val ch = line[index]
        return if (inQuotes) {
            consumeQuotedChar(index, ch)
        } else {
            consumeUnquotedChar(index, ch)
        }
    }

    /** Consumes a character inside a quoted field. */
    private fun consumeQuotedChar(index: Int, ch: Char): Int {
        if (ch == '"') {
            return consumeClosingQuote(index)
        }
        current.append(ch)
        return index + 1
    }

    /** Consumes a character outside a quoted field. */
    private fun consumeUnquotedChar(index: Int, ch: Char): Int =
        when (ch) {
            '"' -> {
                inQuotes = true
                index + 1
            }

            ',' -> {
                result.add(current.toString())
                current.clear()
                index + 1
            }

            else -> {
                current.append(ch)
                index + 1
            }
        }

    /** Consumes a quote inside a quoted field, handling an escaped double quote. */
    private fun consumeClosingQuote(index: Int): Int {
        if (index + 1 < line.length && line[index + 1] == '"') {
            current.append('"')
            return index + 2
        }
        inQuotes = false
        return index + 1
    }
}

/** Parses one CSV line into its fields. */
internal fun parseCsvLine(line: String): List<String> = CsvLineParser(line).parse()
