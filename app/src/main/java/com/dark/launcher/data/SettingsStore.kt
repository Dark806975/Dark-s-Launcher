package com.dark.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "darks_settings")

private const val MAX_RECENTS = 8
const val MAX_PINNED = 5

data class Prefs(
    val liquidGlass: Boolean,
    val style: String?,
    val pinned: List<String>?,
    val recents: List<String>,
    val notes: String,
)

class SettingsStore(private val context: Context) {

    private val glassKey = booleanPreferencesKey("liquid_glass")
    private val styleKey = stringPreferencesKey("style")
    private val pinnedKey = stringPreferencesKey("pinned")
    private val recentsKey = stringPreferencesKey("recents")
    private val notesKey = stringPreferencesKey("notes")

    val prefs: Flow<Prefs> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { p ->
            Prefs(
                liquidGlass = p[glassKey] ?: true,
                style = p[styleKey],
                pinned = p[pinnedKey]?.toKeys(),
                recents = p[recentsKey]?.toKeys().orEmpty(),
                notes = p[notesKey].orEmpty(),
            )
        }

    suspend fun setLiquidGlass(enabled: Boolean) {
        context.dataStore.edit { it[glassKey] = enabled }
    }

    suspend fun setStyle(style: String) {
        context.dataStore.edit { it[styleKey] = style }
    }

    suspend fun setPinned(keys: List<String>) {
        context.dataStore.edit { it[pinnedKey] = keys.joinToString("\n") }
    }

    suspend fun togglePinned(key: String) {
        context.dataStore.edit { p ->
            val current = p[pinnedKey]?.toKeys().orEmpty()
            val next = if (key in current) current - key else (current + key).takeLast(MAX_PINNED)
            p[pinnedKey] = next.joinToString("\n")
        }
    }

    suspend fun addRecent(key: String) {
        context.dataStore.edit { p ->
            val current = p[recentsKey]?.toKeys().orEmpty()
            p[recentsKey] = (listOf(key) + (current - key)).take(MAX_RECENTS).joinToString("\n")
        }
    }

    suspend fun setNotes(text: String) {
        context.dataStore.edit { it[notesKey] = text }
    }

    private fun String.toKeys() = split("\n").filter { it.isNotBlank() }
}
