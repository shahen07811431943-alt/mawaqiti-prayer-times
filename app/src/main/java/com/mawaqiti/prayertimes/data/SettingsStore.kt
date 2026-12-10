package com.mawaqiti.prayertimes.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "mawaqiti_settings")

class SettingsStore(private val context: Context) {
    private object Keys {
        val language = stringPreferencesKey("language")
        val adhanEnabled = booleanPreferencesKey("adhan_enabled")
        val useAutomaticLocation = booleanPreferencesKey("automatic_location")
    }

    val language: Flow<String> =
        context.settingsDataStore.data.map { it[Keys.language] ?: "system" }

    val adhanEnabled: Flow<Boolean> =
        context.settingsDataStore.data.map { it[Keys.adhanEnabled] ?: true }

    val useAutomaticLocation: Flow<Boolean> =
        context.settingsDataStore.data.map { it[Keys.useAutomaticLocation] ?: true }

    suspend fun setLanguage(value: String) {
        context.settingsDataStore.edit { it[Keys.language] = value }
    }

    suspend fun setAdhanEnabled(value: Boolean) {
        context.settingsDataStore.edit { it[Keys.adhanEnabled] = value }
    }

    suspend fun setAutomaticLocation(value: Boolean) {
        context.settingsDataStore.edit { it[Keys.useAutomaticLocation] = value }
    }
}
