package tn.pharmaciesdegarde.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import tn.pharmaciesdegarde.data.remote.NotificationDto

private val Context.gardeAlertDataStore by preferencesDataStore(name = "garde_alerts")

@Serializable
data class GardeAlertConfig(
    val enabled: Boolean = false,
    val gouvernorat: String = "Tunis",
    val quartier: String = "",
    val userLat: Double? = null,
    val userLng: Double? = null,
    val radiusKm: Double = 5.0
)

@Singleton
class GardeAlertStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json
) {
    private val CONFIG_KEY = stringPreferencesKey("config")
    private val NOTIFIED_KEY = stringPreferencesKey("notified_keys")
    private val LOCAL_NOTIFS_KEY = stringPreferencesKey("local_notifs")

    val configFlow: Flow<GardeAlertConfig> = context.gardeAlertDataStore.data.map { prefs ->
        prefs[CONFIG_KEY]?.let { raw ->
            runCatching { json.decodeFromString<GardeAlertConfig>(raw) }.getOrNull()
        } ?: GardeAlertConfig()
    }

    val localNotificationsFlow: Flow<List<NotificationDto>> = context.gardeAlertDataStore.data.map { prefs ->
        prefs[LOCAL_NOTIFS_KEY]?.let { raw ->
            runCatching { json.decodeFromString<List<NotificationDto>>(raw) }.getOrNull()
        } ?: emptyList()
    }

    suspend fun getConfig(): GardeAlertConfig = configFlow.first()

    suspend fun saveConfig(config: GardeAlertConfig) {
        val raw = json.encodeToString(config)
        context.gardeAlertDataStore.edit { it[CONFIG_KEY] = raw }
    }

    suspend fun getNotifiedKeys(): Set<String> {
        val raw = context.gardeAlertDataStore.data.first()[NOTIFIED_KEY] ?: return emptySet()
        return runCatching { json.decodeFromString<List<String>>(raw).toSet() }.getOrElse { emptySet() }
    }

    suspend fun markNotified(keys: Collection<String>, newNotifications: List<NotificationDto>) {
        if (keys.isEmpty() && newNotifications.isEmpty()) return
        context.gardeAlertDataStore.edit { prefs ->
            val currentKeys = prefs[NOTIFIED_KEY]?.let { raw ->
                runCatching { json.decodeFromString<List<String>>(raw) }.getOrNull()
            } ?: emptyList()
            val mergedKeys = (currentKeys + keys).distinct().takeLast(120)
            prefs[NOTIFIED_KEY] = json.encodeToString(mergedKeys)

            if (newNotifications.isNotEmpty()) {
                val currentNotifs = prefs[LOCAL_NOTIFS_KEY]?.let { raw ->
                    runCatching { json.decodeFromString<List<NotificationDto>>(raw) }.getOrNull()
                } ?: emptyList()
                val mergedNotifs = (newNotifications + currentNotifs)
                    .distinctBy { it.id }
                    .take(50)
                prefs[LOCAL_NOTIFS_KEY] = json.encodeToString(mergedNotifs)
            }
        }
    }
}
