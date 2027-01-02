package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.biblioticaDataStore by preferencesDataStore(name = "bibliotica_prefs")

class ThemePrefs(private val context: Context) {
    private val keyDarkTheme = booleanPreferencesKey("dark_theme")
    private val keyReducedMotion = booleanPreferencesKey("reduced_motion")

    fun favouriteCreaturesFlow(userId: String): Flow<Set<Int>> {
        val key = stringSetPreferencesKey("favourite_creatures_${userId.hashCode().toUInt().toString(16)}")
        return context.biblioticaDataStore.data.map { preferences ->
            preferences[key]?.mapNotNull(String::toIntOrNull)?.filter { it > 0 }?.toSet() ?: setOf(1, 7, 25)
        }
    }

    suspend fun toggleFavouriteCreature(userId: String, creatureId: Int) {
        if (creatureId <= 0) return
        val key = stringSetPreferencesKey("favourite_creatures_${userId.hashCode().toUInt().toString(16)}")
        context.biblioticaDataStore.edit { preferences ->
            val current = preferences[key] ?: setOf("1", "7", "25")
            preferences[key] = if (creatureId.toString() in current) current - creatureId.toString() else current + creatureId.toString()
        }
    }

    val darkThemeFlow: Flow<Boolean?> = context.biblioticaDataStore.data.map { it[keyDarkTheme] }
    val reducedMotionFlow: Flow<Boolean> = context.biblioticaDataStore.data.map { it[keyReducedMotion] ?: false }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.biblioticaDataStore.edit { it[keyDarkTheme] = enabled }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.biblioticaDataStore.edit { it[keyReducedMotion] = enabled }
    }
}
