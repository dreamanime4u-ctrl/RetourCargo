package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.retourCargoDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "retour_cargo_ui_prefs"
)

class UserPreferencesDataStore(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val SHOW_DEMO_LISTINGS = booleanPreferencesKey("show_demo_listings_pref")
    }

    val languageFlow: Flow<AppLanguage> = context.retourCargoDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.LANGUAGE])
    }

    val showDemoListingsFlow: Flow<Boolean> = context.retourCargoDataStore.data.map { prefs ->
        prefs[Keys.SHOW_DEMO_LISTINGS] ?: false
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.retourCargoDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun setShowDemoListings(enabled: Boolean) {
        context.retourCargoDataStore.edit { prefs ->
            prefs[Keys.SHOW_DEMO_LISTINGS] = enabled
        }
    }

    suspend fun clearAll() {
        context.retourCargoDataStore.edit { prefs -> prefs.clear() }
    }
}
