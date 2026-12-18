package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore by preferencesDataStore(name = "yalla_kora_session")

enum class AppThemeMode {
    DARK,
    LIGHT
}

data class NotificationSettings(
    val enabled: Boolean = false,
    val notifyGoals: Boolean = true,
    val notifyCards: Boolean = true,
    val notifyStatusChanges: Boolean = true
)

class SessionPreferences(private val context: Context) {
    private val activeUserIdKey = longPreferencesKey("active_user_id")
    private val appThemeModeKey = stringPreferencesKey("app_theme_mode")
    private val liveNotificationsEnabledKey = booleanPreferencesKey("live_notifications_enabled")
    private val notifyGoalsKey = booleanPreferencesKey("notify_goals")
    private val notifyCardsKey = booleanPreferencesKey("notify_cards")
    private val notifyStatusChangesKey = booleanPreferencesKey("notify_status_changes")

    val activeUserIdFlow: Flow<Long?> = context.sessionDataStore.data.map { prefs ->
        prefs[activeUserIdKey]
    }

    val appThemeModeFlow: Flow<AppThemeMode?> = context.sessionDataStore.data.map { prefs ->
        when (prefs[appThemeModeKey]) {
            AppThemeMode.DARK.name -> AppThemeMode.DARK
            AppThemeMode.LIGHT.name -> AppThemeMode.LIGHT
            else -> null
        }
    }

    val notificationSettingsFlow: Flow<NotificationSettings> = context.sessionDataStore.data.map { prefs ->
        NotificationSettings(
            enabled = prefs[liveNotificationsEnabledKey] ?: false,
            notifyGoals = prefs[notifyGoalsKey] ?: true,
            notifyCards = prefs[notifyCardsKey] ?: true,
            notifyStatusChanges = prefs[notifyStatusChangesKey] ?: true
        )
    }

    suspend fun setActiveUserId(userId: Long?) {
        context.sessionDataStore.edit { prefs ->
            if (userId == null) {
                prefs.remove(activeUserIdKey)
            } else {
                prefs[activeUserIdKey] = userId
            }
        }
    }

    suspend fun setAppThemeMode(mode: AppThemeMode) {
        context.sessionDataStore.edit { prefs ->
            prefs[appThemeModeKey] = mode.name
        }
    }

    suspend fun setLiveNotificationsEnabled(enabled: Boolean) {
        context.sessionDataStore.edit { prefs ->
            prefs[liveNotificationsEnabledKey] = enabled
        }
    }

    suspend fun updateNotificationFilters(
        notifyGoals: Boolean? = null,
        notifyCards: Boolean? = null,
        notifyStatusChanges: Boolean? = null
    ) {
        context.sessionDataStore.edit { prefs ->
            notifyGoals?.let { prefs[notifyGoalsKey] = it }
            notifyCards?.let { prefs[notifyCardsKey] = it }
            notifyStatusChanges?.let { prefs[notifyStatusChangesKey] = it }
        }
    }
}
