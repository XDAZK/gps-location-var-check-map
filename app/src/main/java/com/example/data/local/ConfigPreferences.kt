package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.data.model.TrackingConfig
import com.example.domain.MessageTemplateEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.trackingDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "locping_preferences",
)

class ConfigPreferences(private val context: Context) {

    private object Keys {
        val API_URL = stringPreferencesKey("api_url")
        val CHAT_ID = stringPreferencesKey("chat_id")
        val STAFF_NAME = stringPreferencesKey("staff_name")
        val INTERVAL_MINUTES = intPreferencesKey("interval_minutes")
        val HIGH_ACCURACY = booleanPreferencesKey("high_accuracy")
        val MESSAGE_TEMPLATE = stringPreferencesKey("message_template")
    }

    val configFlow: Flow<TrackingConfig> = context.trackingDataStore.data.map { prefs ->
        TrackingConfig(
            apiUrl = prefs[Keys.API_URL] ?: defaultApiUrl(),
            chatId = prefs[Keys.CHAT_ID] ?: defaultChatId(),
            staffName = prefs[Keys.STAFF_NAME] ?: MessageTemplateEngine.DEFAULT_STAFF,
            intervalMinutes = (prefs[Keys.INTERVAL_MINUTES] ?: 10).coerceIn(1, 180),
            highAccuracy = prefs[Keys.HIGH_ACCURACY] ?: true,
            messageTemplate = prefs[Keys.MESSAGE_TEMPLATE] ?: MessageTemplateEngine.DEFAULT_TEMPLATE,
        )
    }

    suspend fun getConfigOnce(): TrackingConfig = configFlow.first()

    suspend fun saveSettings(
        apiUrl: String,
        chatId: String,
        staffName: String,
        intervalMinutes: Int,
        highAccuracy: Boolean,
    ) {
        context.trackingDataStore.edit { prefs ->
            prefs[Keys.API_URL] = apiUrl.trim()
            prefs[Keys.CHAT_ID] = chatId.trim()
            prefs[Keys.STAFF_NAME] = staffName.trim()
            prefs[Keys.INTERVAL_MINUTES] = intervalMinutes.coerceIn(1, 180)
            prefs[Keys.HIGH_ACCURACY] = highAccuracy
        }
    }

    suspend fun saveTemplate(template: String) {
        context.trackingDataStore.edit { prefs ->
            prefs[Keys.MESSAGE_TEMPLATE] = template
        }
    }

    private fun defaultApiUrl(): String {
        return runCatching { BuildConfig.ZALO_BOT_API_URL.trim() }.getOrDefault("")
    }

    private fun defaultChatId(): String {
        return runCatching { BuildConfig.ZALO_CHAT_ID.trim() }.getOrDefault("")
    }
}
