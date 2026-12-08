package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.UserScriptDao
import com.onlasdan.nox.data.local.UserScriptEntity
import kotlinx.coroutines.flow.Flow

/** The user-script operations of [NoxRepository]. */
public interface UserScriptOperations {
    /**
     * The user scripts as a flow.
     */
    public val userScripts: Flow<List<UserScriptEntity>>

    /**
     * Updates the user script.
     * @param script the script.
     * @return the user script.
     */
    public suspend fun saveUserScript(script: UserScriptEntity): Long

    /**
     * Sets the user script enabled.
     * @param id the id.
     * @param enabled the enabled.
     */
    public suspend fun setUserScriptEnabled(id: Long, enabled: Boolean)

    /**
     * Deletes the user script.
     * @param id the id.
     */
    public suspend fun deleteUserScript(id: Long)

    /**
     * Returns a snapshot of the user scripts snapshot.
     * @return the user scripts snapshot.
     */
    public suspend fun getUserScriptsSnapshot(): List<UserScriptEntity>
}

/** Implements [UserScriptOperations] over [UserScriptDao]. */
internal class UserScriptStore(private val userScriptDao: UserScriptDao) : UserScriptOperations {
    override val userScripts: Flow<List<UserScriptEntity>> = userScriptDao.observeAll()

    override suspend fun saveUserScript(script: UserScriptEntity): Long = userScriptDao.upsert(script)

    override suspend fun setUserScriptEnabled(id: Long, enabled: Boolean) {
        userScriptDao.setEnabled(id, enabled)
    }

    override suspend fun deleteUserScript(id: Long) {
        userScriptDao.deleteById(id)
    }

    override suspend fun getUserScriptsSnapshot(): List<UserScriptEntity> = userScriptDao.getAllSnapshot()
}
