package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cooking_baking_prefs"
)

enum class BrowserMode {
    TWA_PREFERRED,
    IN_APP_WEBVIEW,
}

data class UserBrowserSettings(
    val browserMode: BrowserMode = BrowserMode.TWA_PREFERRED,
    val autoOpenOnLaunch: Boolean = true,
    val hasPromptedNotification: Boolean = false,
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val BROWSER_MODE = stringPreferencesKey("browser_mode")
        val AUTO_OPEN_ON_LAUNCH = booleanPreferencesKey("auto_open_on_launch")
        val HAS_PROMPTED_NOTIFICATION = booleanPreferencesKey("has_prompted_notification")
    }

    val settings: Flow<UserBrowserSettings> = context.dataStore.data.map { prefs ->
        val modeName = prefs[Keys.BROWSER_MODE] ?: BrowserMode.TWA_PREFERRED.name
        val mode = runCatching { BrowserMode.valueOf(modeName) }
            .getOrDefault(BrowserMode.TWA_PREFERRED)
        UserBrowserSettings(
            browserMode = mode,
            autoOpenOnLaunch = prefs[Keys.AUTO_OPEN_ON_LAUNCH] ?: true,
            hasPromptedNotification = prefs[Keys.HAS_PROMPTED_NOTIFICATION] ?: false,
        )
    }

    suspend fun setBrowserMode(mode: BrowserMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BROWSER_MODE] = mode.name
        }
    }

    suspend fun setAutoOpenOnLaunch(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_OPEN_ON_LAUNCH] = enabled
        }
    }

    suspend fun markNotificationPrompted() {
        context.dataStore.edit { prefs ->
            prefs[Keys.HAS_PROMPTED_NOTIFICATION] = true
        }
    }
}
