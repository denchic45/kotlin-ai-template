package com.denchic45.template.data.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isOnboardingCompleted: Boolean = false,
    val notificationsEnabled: Boolean = true
)

class AppSettingsStorage(
    private val dataStore: DataStore<Preferences>
) {
    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val IS_ONBOARDING_COMPLETED = booleanPreferencesKey("is_onboarding_completed")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }

    val settings: Flow<AppSettings> = dataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[THEME_MODE]?.let { name ->
                ThemeMode.valueOf(name)
            } ?: ThemeMode.SYSTEM,
            isOnboardingCompleted = prefs[IS_ONBOARDING_COMPLETED] ?: false,
            notificationsEnabled = prefs[NOTIFICATIONS_ENABLED] ?: true
        )
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        dataStore.edit { prefs ->
            val current = AppSettings(
                themeMode = prefs[THEME_MODE]?.let { name ->
                    runCatching { ThemeMode.valueOf(name) }.getOrDefault(ThemeMode.SYSTEM)
                } ?: ThemeMode.SYSTEM,
                isOnboardingCompleted = prefs[IS_ONBOARDING_COMPLETED] ?: false,
                notificationsEnabled = prefs[NOTIFICATIONS_ENABLED] ?: true
            )
            val updated = transform(current)

            prefs[THEME_MODE] = updated.themeMode.name
            prefs[IS_ONBOARDING_COMPLETED] = updated.isOnboardingCompleted
            prefs[NOTIFICATIONS_ENABLED] = updated.notificationsEnabled
        }
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }
}