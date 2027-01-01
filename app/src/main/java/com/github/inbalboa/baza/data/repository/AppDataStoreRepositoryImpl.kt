package com.github.inbalboa.baza.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.github.inbalboa.baza.domain.repository.AppDataStoreRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking

internal val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings_preferences")

class AppDataStoreRepositoryImpl(private val store: DataStore<Preferences>) : AppDataStoreRepository {

    private suspend fun <T> put(key: Preferences.Key<T>, value: T) {
        store.edit { it[key] = value }
    }

    private fun <T> flow(key: Preferences.Key<T>, default: T): Flow<T> = store.data.map { it[key] ?: default }

    override suspend fun putString(key: String, value: String) = put(stringPreferencesKey(key), value)
    override suspend fun putInt(key: String, value: Int) = put(intPreferencesKey(key), value)
    override suspend fun putFloat(key: String, value: Float) = put(floatPreferencesKey(key), value)
    override suspend fun putBoolean(key: String, value: Boolean) = put(booleanPreferencesKey(key), value)
    override suspend fun putStringSet(key: String, value: Set<String>) = put(stringSetPreferencesKey(key), value)

    override fun stringSetFlow(key: String) = flow(stringSetPreferencesKey(key), emptySet())

    override fun <T> valuesFlow(read: AppDataStoreRepository.Values.() -> T): Flow<T> = store.data.map { preferences ->
        object : AppDataStoreRepository.Values {
            override fun int(key: String) = preferences[intPreferencesKey(key)] ?: 0
            override fun float(key: String) = preferences[floatPreferencesKey(key)] ?: 1f
            override fun string(key: String) = preferences[stringPreferencesKey(key)] ?: ""
            override fun boolean(key: String) = preferences[booleanPreferencesKey(key)] ?: false
        }.read()
    }

    override fun getStringValue(key: String, defaultValue: String): String =
        runBlocking { flow(stringPreferencesKey(key), defaultValue).first() }
}
