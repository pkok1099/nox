package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.SavedPasswordEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** UTF-8 byte-order mark used by BOM fixtures. */
internal const val PASSWORD_TEST_BOM = "\uFEFF"

/** Four-column password CSV header. */
internal const val PASSWORD_TEST_HEADER = "name,url,username,password"

/** Three-column legacy password CSV header. */
internal const val PASSWORD_TEST_THREE_COL_HEADER = "url,username,password"

/** One password row captured by [RecordingPasswordStore]. */
internal data class SavedPasswordInput(
    /** The saved title. */
    val title: String,
    /** The saved URL. */
    val url: String,
    /** The saved username. */
    val username: String,
    /** The saved plaintext password. */
    val password: String,
)

/** In-memory [PasswordOperations] fake that records saves and returns [saveResult]. */
internal class RecordingPasswordStore(
    private val saveResult: Result<Unit> = Result.success(Unit),
) : PasswordOperations {
    /** Rows passed to [savePassword], in call order. */
    val saved: MutableList<SavedPasswordInput> = mutableListOf()

    override val savedPasswords: Flow<List<SavedPasswordEntity>> = flowOf(emptyList())

    override suspend fun savePassword(
        id: Long,
        title: String,
        url: String,
        username: String,
        plainPassword: String,
    ): Result<Unit> {
        saved.add(
            SavedPasswordInput(
                title = title,
                url = url,
                username = username,
                password = plainPassword,
            ),
        )
        return saveResult
    }

    override suspend fun deletePassword(id: Long) = Unit

    override suspend fun exportPasswordsCsv(): String = ""
}
