package com.example.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class EnWanLocalPrefs(
    val midSetProtectionActive: Boolean = false,
    val activeSetRoutineTitle: String = "",
    val lastCloudSyncMillis: Long = 0L,
    val weightCheckInIntervalDays: Int = 7
)

@Singleton
class EnWanPreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val MID_SET_PROTECTION = booleanPreferencesKey("mid_set_protection")
        val ACTIVE_ROUTINE_TITLE = stringPreferencesKey("active_routine_title")
        val LAST_CLOUD_SYNC_MILLIS = longPreferencesKey("last_cloud_sync_millis")
        val WEIGHT_CHECKIN_INTERVAL_DAYS = intPreferencesKey("weight_checkin_interval_days")
    }

    val preferences: Flow<EnWanLocalPrefs> = dataStore.data.map { prefs ->
        val rawInterval = prefs[Keys.WEIGHT_CHECKIN_INTERVAL_DAYS] ?: 7
        EnWanLocalPrefs(
            midSetProtectionActive = prefs[Keys.MID_SET_PROTECTION] ?: false,
            activeSetRoutineTitle = prefs[Keys.ACTIVE_ROUTINE_TITLE] ?: "",
            lastCloudSyncMillis = prefs[Keys.LAST_CLOUD_SYNC_MILLIS] ?: 0L,
            weightCheckInIntervalDays = if (rawInterval == 14) 14 else 7
        )
    }

    suspend fun setMidSetProtection(active: Boolean, routineTitle: String = "") {
        dataStore.edit { prefs ->
            prefs[Keys.MID_SET_PROTECTION] = active
            prefs[Keys.ACTIVE_ROUTINE_TITLE] = if (active) routineTitle else ""
        }
    }

    suspend fun markCloudSynced(timestampMillis: Long = System.currentTimeMillis()) {
        dataStore.edit { prefs ->
            prefs[Keys.LAST_CLOUD_SYNC_MILLIS] = timestampMillis
        }
    }

    suspend fun setWeightCheckInIntervalDays(days: Int) {
        val safeDays = if (days == 14) 14 else 7
        dataStore.edit { prefs ->
            prefs[Keys.WEIGHT_CHECKIN_INTERVAL_DAYS] = safeDays
        }
    }
}
