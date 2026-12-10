package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.PasswordCrypto
import com.onlasdan.nox.data.local.SavedPasswordDao
import com.onlasdan.nox.data.local.SavedPasswordEntity
import kotlinx.coroutines.flow.Flow

/** The saved-password operations of [NoxRepository], except CSV import. */
public interface PasswordOperations {
    /**
     * The saved passwords as a flow.
     */
    public val savedPasswords: Flow<List<SavedPasswordEntity>>

    /**
     * Updates the password.
     */
    public suspend fun savePassword(
        id: Long = 0,
        title: String,
        url: String,
        username: String = "",
        plainPassword: String,
    ): Result<Unit>

    /**
     * Deletes the password.
     * @param id the id.
     */
    public suspend fun deletePassword(id: Long)

    /**
     * Returns the export passwords csv.
     * @return the passwords csv.
     */
    public suspend fun exportPasswordsCsv(): String
}

/** Implements [PasswordOperations] over [SavedPasswordDao]. */
internal class PasswordStore(private val savedPasswordDao: SavedPasswordDao) : PasswordOperations {
    override val savedPasswords: Flow<List<SavedPasswordEntity>> = savedPasswordDao.observeAll()

    override suspend fun savePassword(
        id: Long,
        title: String,
        url: String,
        username: String,
        plainPassword: String,
    ): Result<Unit> {
        val encrypted = PasswordCrypto.encrypt(plainPassword).getOrElse { return Result.failure(it) }
        val normalizedUrl = normalizePasswordUrl(url)
        val domain = UrlHelper.extractDomain(normalizedUrl).lowercase()
        val existing = findExistingPassword(id, domain, username)
        upsertPasswordEntity(
            PasswordUpsertInput(
                id = id,
                title = title,
                normalizedUrl = normalizedUrl,
                username = username,
                encrypted = encrypted,
                existing = existing,
            ),
        )
        return Result.success(Unit)
    }

    /** Returns the existing password entry for an update, or null for a new one. */
    private suspend fun findExistingPassword(
        id: Long,
        domain: String,
        username: String,
    ): SavedPasswordEntity? =
        if (id > 0) {
            null
        } else {
            savedPasswordDao.findByDomainAndUsername(domain, username)
        }

    /** The inputs needed to insert or update a saved password entry. */
    private data class PasswordUpsertInput(
        val id: Long,
        val title: String,
        val normalizedUrl: String,
        val username: String,
        val encrypted: String,
        val existing: SavedPasswordEntity?,
    )

    /** Inserts or updates a saved password entry, preserving the original creation time. */
    private suspend fun upsertPasswordEntity(input: PasswordUpsertInput) {
        val now = System.currentTimeMillis()
        val domain = UrlHelper.extractDomain(input.normalizedUrl).lowercase()
        savedPasswordDao.upsert(
            SavedPasswordEntity(
                id = input.existing?.id ?: input.id,
                title = input.title.ifBlank { domain },
                domain = domain,
                url = input.normalizedUrl,
                username = input.username.trim(),
                encryptedPassword = input.encrypted,
                createdAt = input.existing?.createdAt ?: now,
                updatedAt = now,
            ),
        )
    }

    override suspend fun deletePassword(id: Long) {
        savedPasswordDao.deleteById(id)
    }

    override suspend fun exportPasswordsCsv(): String {
        val list = savedPasswordDao.getAllSnapshot()
        val sb = StringBuilder()
        sb.appendLine("name,url,username,password")
        list.forEach { item ->
            val plain = PasswordCrypto.decrypt(item.encryptedPassword)
            sb.append(csvEscape(item.title)).append(',')
            sb.append(csvEscape(item.url)).append(',')
            sb.append(csvEscape(item.username)).append(',')
            sb.appendLine(csvEscape(plain))
        }
        return sb.toString()
    }
}

/** Prepends `https://` to a password URL that has no scheme. */
internal fun normalizePasswordUrl(url: String): String =
    if (url.startsWith("http://") || url.startsWith("https://")) {
        url
    } else {
        "https://$url"
    }

/** Escapes one CSV field, quoting it when it contains a separator, quote or newline. */
internal fun csvEscape(value: String): String {
    // A field starting with a formula character must read as text in a
    // spreadsheet, or an imported row could exfiltrate neighbouring cells.
    val safe =
        if (value.firstOrNull() in setOf('=', '+', '-', '@', '\t', '\r')) {
            "'$value"
        } else {
            value
        }
    val needsQuotes = safe.contains(',') || safe.contains('"') || safe.contains('\n') || safe.contains('\r')
    return if (needsQuotes) {
        "\"${safe.replace("\"", "\"\"")}\""
    } else {
        safe
    }
}
