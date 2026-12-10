package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.SavedPasswordDao

private const val MIN_CSV_COLUMNS_WITH_PASSWORD = 4
private const val CSV_PASSWORD_COLUMN_INDEX = 3
private const val CSV_COLUMNS_WITHOUT_PASSWORD = 3

/** The saved-password CSV import operations of [NoxRepository]. */
public interface PasswordCsvOperations {
    /**
     * Returns the import passwords csv.
     * @param rawCsv the raw csv.
     * @return the passwords csv.
     */
    public suspend fun importPasswordsCsv(rawCsv: String): Int
}

/** Implements [PasswordCsvOperations] by saving rows through [PasswordOperations]. */
internal class PasswordCsvImporter(savedPasswordDao: SavedPasswordDao) : PasswordCsvOperations {
    private val passwordStore: PasswordOperations = PasswordStore(savedPasswordDao)

    override suspend fun importPasswordsCsv(rawCsv: String): Int {
        val lines = rawCsv.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) {
            return 0
        }
        val startIdx = csvImportStartIndex(lines)
        var count = 0
        for (i in startIdx until lines.size) {
            if (importCsvRow(parseCsvLine(lines[i]))) {
                count++
            }
        }
        return count
    }

    /** Returns the first data row index, skipping a header row when present. */
    private fun csvImportStartIndex(lines: List<String>): Int {
        val header = lines.first().lowercase()
        val isPasswordHeader =
            header.contains("url") && header.contains("username") && header.contains("password")
        return if (isPasswordHeader) {
            1
        } else {
            0
        }
    }

    /** Imports one parsed CSV row; returns true when a password was saved. */
    private suspend fun importCsvRow(cols: List<String>): Boolean =
        when {
            cols.size >= MIN_CSV_COLUMNS_WITH_PASSWORD -> importFourColumnPasswordRow(cols)
            cols.size == CSV_COLUMNS_WITHOUT_PASSWORD -> importThreeColumnPasswordRow(cols)
            else -> false
        }

    /** Imports a `name,url,username,password` CSV row; returns true when saved. */
    private suspend fun importFourColumnPasswordRow(cols: List<String>): Boolean {
        val name = unescapeCsvFormulaGuard(cols[0].trim())
        val url = unescapeCsvFormulaGuard(cols[1].trim())
        val user = unescapeCsvFormulaGuard(cols[2].trim())
        val pass = unescapeCsvFormulaGuard(cols[CSV_PASSWORD_COLUMN_INDEX])
        val hasCredentials = url.isNotBlank() && (user.isNotBlank() || pass.isNotBlank())
        if (!hasCredentials) {
            return false
        }
        return passwordStore
            .savePassword(title = name, url = url, username = user, plainPassword = pass)
            .isSuccess
    }

    /** Imports a `url,username,password` CSV row; returns true when saved. */
    private suspend fun importThreeColumnPasswordRow(cols: List<String>): Boolean {
        val url = cols[0].trim()
        val user = cols[1].trim()
        val pass = cols[2]
        if (url.isBlank()) {
            return false
        }
        return passwordStore
            .savePassword(
                title = UrlHelper.extractDomain(url),
                url = url,
                username = user,
                plainPassword = pass,
            ).isSuccess
    }

    /**
     * Removes the apostrophe that [csvEscape] adds in front of a formula-like value.
     *
     * Without this an exported vault re-imported into this app would keep the escape character in
     * the stored password.
     */
    private fun unescapeCsvFormulaGuard(value: String): String =
        if (isFormulaEscaped(value)) {
            value.drop(1)
        } else {
            value
        }

    /** Returns whether [value] carries the leading apostrophe added by [csvEscape]. */
    private fun isFormulaEscaped(value: String): Boolean {
        if (value.length < 2) {
            return false
        }
        if (value[0] != '\'') {
            return false
        }
        return value[1] in "=+-@\t\r"
    }
}
