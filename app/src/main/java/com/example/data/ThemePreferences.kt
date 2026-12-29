package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dropletDataStore by preferencesDataStore(name = "droplet_prefs")

class ThemePreferences(private val context: Context) {
    private val darkModeKey = booleanPreferencesKey("dark_mode_enabled")
    private val activeBranchKey = stringPreferencesKey("active_branch_id")
    private val languageCodeKey = stringPreferencesKey("language_code")

    val isDarkMode: Flow<Boolean> = context.dropletDataStore.data.map { prefs ->
        prefs[darkModeKey] ?: false
    }

    val activeBranchId: Flow<String> = context.dropletDataStore.data.map { prefs ->
        prefs[activeBranchKey] ?: DEFAULT_BRANCH_ID
    }

    val languageCode: Flow<String> = context.dropletDataStore.data.map { prefs ->
        val raw = prefs[languageCodeKey]
        if (raw == "en") "en" else "hi"
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dropletDataStore.edit { prefs ->
            prefs[darkModeKey] = enabled
        }
    }

    suspend fun setActiveBranchId(branchId: String) {
        context.dropletDataStore.edit { prefs ->
            prefs[activeBranchKey] = branchId
        }
    }

    suspend fun setLanguageCode(code: String) {
        val safeCode = if (code == "en") "en" else "hi"
        context.dropletDataStore.edit { prefs ->
            prefs[languageCodeKey] = safeCode
        }
    }

    companion object {
        const val DEFAULT_BRANCH_ID = "dhuma-main"
    }
}
