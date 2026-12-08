package com.onlasdan.nox.data.repository

import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * The generic typed key-value observation operations of [SettingsRepository].
 */
public interface KeyValueReadOperations {
    /**
     * Observes the boolean as a flow.
     * @param key the key.
     * @param defaultValue the default value.
     * @return a flow emitting the boolean.
     */
    public fun observeBoolean(key: Preferences.Key<Boolean>, defaultValue: Boolean = false): Flow<Boolean>

    /**
     * Observes the string as a flow.
     * @param key the key.
     * @param defaultValue the default value.
     * @return a flow emitting the string.
     */
    public fun observeString(key: Preferences.Key<String>, defaultValue: String = ""): Flow<String>

    /**
     * Observes the int as a flow.
     * @param key the key.
     * @param defaultValue the default value.
     * @return a flow emitting the int.
     */
    public fun observeInt(key: Preferences.Key<Int>, defaultValue: Int = 0): Flow<Int>

    /**
     * Observes the long as a flow.
     * @param key the key.
     * @param defaultValue the default value.
     * @return a flow emitting the long.
     */
    public fun observeLong(key: Preferences.Key<Long>, defaultValue: Long = 0L): Flow<Long>

    /**
     * Observes the float as a flow.
     * @param key the key.
     * @param defaultValue the default value.
     * @return a flow emitting the float.
     */
    public fun observeFloat(key: Preferences.Key<Float>, defaultValue: Float = 0f): Flow<Float>
}

/**
 * The generic typed key-value write operations of [SettingsRepository].
 */
public interface KeyValueWriteOperations {
    /**
     * Sets the boolean.
     * @param key the key.
     * @param value the value.
     */
    public suspend fun setBoolean(key: Preferences.Key<Boolean>, value: Boolean)

    /**
     * Sets the string.
     * @param key the key.
     * @param value the value.
     */
    public suspend fun setString(key: Preferences.Key<String>, value: String)

    /**
     * Sets the int.
     * @param key the key.
     * @param value the value.
     */
    public suspend fun setInt(key: Preferences.Key<Int>, value: Int)

    /**
     * Sets the long.
     * @param key the key.
     * @param value the value.
     */
    public suspend fun setLong(key: Preferences.Key<Long>, value: Long)

    /**
     * Sets the float.
     * @param key the key.
     * @param value the value.
     */
    public suspend fun setFloat(key: Preferences.Key<Float>, value: Float)

    /**
     * The remove key of the keys.
     */
    public suspend fun <T> removeKey(key: Preferences.Key<T>)

    /**
     * Clears all rows.
     */
    public suspend fun clearAll()
}

/** Implements [KeyValueReadOperations] over the shared [SettingsState]. */
internal class KeyValueReadStore(private val state: SettingsState) : KeyValueReadOperations {
    override fun observeBoolean(key: Preferences.Key<Boolean>, defaultValue: Boolean): Flow<Boolean> =
        state.safeData.map { it[key] ?: defaultValue }.distinctUntilChanged()

    override fun observeString(key: Preferences.Key<String>, defaultValue: String): Flow<String> =
        state.safeData.map { it[key] ?: defaultValue }.distinctUntilChanged()

    override fun observeInt(key: Preferences.Key<Int>, defaultValue: Int): Flow<Int> =
        state.safeData.map { it[key] ?: defaultValue }.distinctUntilChanged()

    override fun observeLong(key: Preferences.Key<Long>, defaultValue: Long): Flow<Long> =
        state.safeData.map { it[key] ?: defaultValue }.distinctUntilChanged()

    override fun observeFloat(key: Preferences.Key<Float>, defaultValue: Float): Flow<Float> =
        state.safeData.map { it[key] ?: defaultValue }.distinctUntilChanged()
}

/** Implements [KeyValueWriteOperations] over the shared [SettingsState]. */
internal class KeyValueWriteStore(private val state: SettingsState) : KeyValueWriteOperations {
    override suspend fun setBoolean(key: Preferences.Key<Boolean>, value: Boolean) {
        state.editSerialized { it[key] = value }
    }

    override suspend fun setString(key: Preferences.Key<String>, value: String) {
        state.editSerialized { it[key] = value }
    }

    override suspend fun setInt(key: Preferences.Key<Int>, value: Int) {
        state.editSerialized { it[key] = value }
    }

    override suspend fun setLong(key: Preferences.Key<Long>, value: Long) {
        state.editSerialized { it[key] = value }
    }

    override suspend fun setFloat(key: Preferences.Key<Float>, value: Float) {
        state.editSerialized { it[key] = value }
    }

    override suspend fun <T> removeKey(key: Preferences.Key<T>) {
        state.editSerialized { it.remove(key) }
    }

    override suspend fun clearAll() {
        state.editSerialized { it.clear() }
    }
}
