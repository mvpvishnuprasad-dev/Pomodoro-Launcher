package com.example.pomodorolauncher.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.pomodorolauncher.PomodoroApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class VaultChunk(
    val id: String = UUID.randomUUID().toString(),
    val addedAt: Long = System.currentTimeMillis(),
    val lastInterestCalculatedAt: Long = System.currentTimeMillis()
)

class AppPreferences(private val context: Context) {

    private val dataStore = (context.applicationContext as PomodoroApp).dataStore

    companion object {
        val IS_ONBOARDING_COMPLETE = booleanPreferencesKey("is_onboarding_complete")
        val WAKE_HOUR = intPreferencesKey("wake_hour")
        val WAKE_MINUTE = intPreferencesKey("wake_minute")
        val SLEEP_HOUR = intPreferencesKey("sleep_hour")
        val SLEEP_MINUTE = intPreferencesKey("sleep_minute")
        val SETUP_DONE = booleanPreferencesKey("setup_done")
        val INSTALLATION_TIME = longPreferencesKey("installation_time")

        // State
        val CURRENT_MODE = stringPreferencesKey("current_mode") // FOCUS, BREAK, SLEEP
        val TIMER_END_TIME = longPreferencesKey("timer_end_time") // Timestamp
        val BANKED_TIME_CASE = intPreferencesKey("banked_time_case") // Minutes
        val VAULT_CHUNKS = stringPreferencesKey("vault_chunks") // Serialized JSON List
        val INTEREST_MINUTES = intPreferencesKey("interest_minutes")
    }

    val isOnboardingComplete: Flow<Boolean> = dataStore.data.map { it[IS_ONBOARDING_COMPLETE] ?: false }
    val wakeHour: Flow<Int> = dataStore.data.map { it[WAKE_HOUR] ?: 6 }
    val wakeMinute: Flow<Int> = dataStore.data.map { it[WAKE_MINUTE] ?: 0 }
    val sleepHour: Flow<Int> = dataStore.data.map { it[SLEEP_HOUR] ?: 22 }
    val sleepMinute: Flow<Int> = dataStore.data.map { it[SLEEP_MINUTE] ?: 0 }
    val isSetupDone: Flow<Boolean> = dataStore.data.map { it[SETUP_DONE] == true }
    val installationTime: Flow<Long> = dataStore.data.map { it[INSTALLATION_TIME] ?: 0L }
    
    val currentMode: Flow<String> = dataStore.data.map { it[CURRENT_MODE] ?: "FOCUS" }
    val timerEndTime: Flow<Long> = dataStore.data.map { it[TIMER_END_TIME] ?: 0L }
    val bankedTimeCase: Flow<Int> = dataStore.data.map { it[BANKED_TIME_CASE] ?: 0 }
    val vaultChunks: Flow<List<VaultChunk>> = dataStore.data.map { preferences ->
        val jsonString = preferences[VAULT_CHUNKS] ?: "[]"
        try {
            val jsonArray = JSONArray(jsonString)
            val list = mutableListOf<VaultChunk>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    VaultChunk(
                        id = obj.getString("id"),
                        addedAt = obj.getLong("addedAt"),
                        lastInterestCalculatedAt = obj.getLong("lastInterestCalculatedAt")
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }
    val interestMinutes: Flow<Int> = dataStore.data.map { it[INTEREST_MINUTES] ?: 0 }

    suspend fun setOnboardingComplete(complete: Boolean) {
        dataStore.edit { it[IS_ONBOARDING_COMPLETE] = complete }
    }

    suspend fun saveWakeTime(hour: Int, minute: Int) {
        dataStore.edit { 
            it[WAKE_HOUR] = hour
            it[WAKE_MINUTE] = minute
        }
    }

    suspend fun saveSleepTime(hour: Int, minute: Int) {
        dataStore.edit { 
            it[SLEEP_HOUR] = hour
            it[SLEEP_MINUTE] = minute
        }
    }

    suspend fun setSetupDone(done: Boolean) {
        dataStore.edit {
            it[SETUP_DONE] = done
            if (done) {
                it[INSTALLATION_TIME] = System.currentTimeMillis()
            }
        }
    }
    
    suspend fun updateState(mode: String, endTime: Long) {
        dataStore.edit {
            it[CURRENT_MODE] = mode
            it[TIMER_END_TIME] = endTime
        }
    }

    suspend fun updateBankedTime(case: Int, newVaultChunks: List<VaultChunk>) {
        dataStore.edit { preferences ->
            preferences[BANKED_TIME_CASE] = case
            
            val jsonArray = JSONArray()
            newVaultChunks.forEach { chunk ->
                val obj = JSONObject()
                obj.put("id", chunk.id)
                obj.put("addedAt", chunk.addedAt)
                obj.put("lastInterestCalculatedAt", chunk.lastInterestCalculatedAt)
                jsonArray.put(obj)
            }
            preferences[VAULT_CHUNKS] = jsonArray.toString()
        }
    }

    suspend fun updateInterest(minutes: Int) {
        dataStore.edit { it[INTEREST_MINUTES] = minutes }
    }
}
