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

/** Characters that make spreadsheet applications evaluate a cell as a formula. */
private const val CSV_FORMULA_PREFIX_CHARS = "=+-@\t\r"

/**
 * Escapes [value] before it is written to CSV so spreadsheets treat it as text.
 *
 * A leading formula character gets a guard apostrophe. A literal leading apostrophe is also
 * prefixed with one, so [unescapeCsvFormulaGuard] can distinguish it from the guard and the
 * original value survives a round trip unchanged.
 */
internal fun escapeCsvFormulaGuard(value: String): String {
    val first = value.firstOrNull() ?: return value
    return if (first == '\'' || first in CSV_FORMULA_PREFIX_CHARS) {
        "'$value"
    } else {
        value
    }
}

/**
 * Reverses [escapeCsvFormulaGuard].
 *
 * Only apostrophes the guard can have added are removed: a doubled leading apostrophe (`''`)
 * or one immediately followed by a formula character. Other apostrophes are left untouched.
 *
 * Limitation: a third-party CSV value that literally starts with an apostrophe followed by a
 * formula character (for example `'=abc`) is indistinguishable from a guarded `=abc` and loses
 * that apostrophe. Nox's own export doubles a leading apostrophe, so its export/import round
 * trip remains lossless. Distinguishing third-party data would need an extra format marker.
 */
internal fun unescapeCsvFormulaGuard(value: String): String =
    when {
        value.startsWith("''") -> value.drop(1)
        value.length >= 2 && value[0] == '\'' && value[1] in CSV_FORMULA_PREFIX_CHARS -> value.drop(1)
        else -> value
    }
