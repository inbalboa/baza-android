package com.github.inbalboa.baza.domain.repository

import kotlinx.coroutines.flow.Flow

interface AppDataStoreRepository {

    suspend fun putString(key: String, value: String)
    suspend fun putInt(key: String, value: Int)
    suspend fun putFloat(key: String, value: Float)
    suspend fun putBoolean(key: String, value: Boolean)
    suspend fun putStringSet(key: String, value: Set<String>)

    fun stringSetFlow(key: String): Flow<Set<String>>

    /** What [read] builds from one snapshot of the store, read by key; a missing key reads as its default. */
    fun <T> valuesFlow(read: Values.() -> T): Flow<T>

    interface Values {
        fun int(key: String): Int
        fun float(key: String): Float
        fun string(key: String): String
        fun boolean(key: String): Boolean
    }

    fun getStringValue(key: String, defaultValue: String): String
}