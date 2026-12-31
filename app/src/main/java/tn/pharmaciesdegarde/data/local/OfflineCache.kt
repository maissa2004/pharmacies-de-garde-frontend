package tn.pharmaciesdegarde.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import tn.pharmaciesdegarde.data.remote.GardeDto
import tn.pharmaciesdegarde.data.remote.PharmacieDto

private val Context.offlineDataStore by preferencesDataStore(name = "offline_cache")

@Serializable
data class CachedGardes(
    val savedAt: Long,
    val items: List<GardeDto>
)

@Serializable
data class CachedPharmacies(
    val savedAt: Long,
    val items: List<PharmacieDto>
)

@Singleton
class OfflineCache @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json
) {
    private fun gardesKey(gouvernorat: String?) =
        stringPreferencesKey("gardes_${gouvernorat?.trim()?.lowercase() ?: "all"}")

    private val pharmaciesKey = stringPreferencesKey("pharmacies_list")
    private fun pharmacieKey(id: Long) = stringPreferencesKey("pharmacie_$id")

    companion object {
        private const val CACHE_TTL_MS = 24 * 60 * 60 * 1000L // 24 heures
    }

    private fun isExpired(savedAt: Long): Boolean =
        System.currentTimeMillis() - savedAt > CACHE_TTL_MS

    suspend fun clear() {
        context.offlineDataStore.edit { it.clear() }
    }

    suspend fun saveGardes(gouvernorat: String?, items: List<GardeDto>): Long {
        val now = System.currentTimeMillis()
        val payload = json.encodeToString(CachedGardes(now, items))
        context.offlineDataStore.edit { it[gardesKey(gouvernorat)] = payload }
        return now
    }

    suspend fun loadGardes(gouvernorat: String?): CachedGardes? {
        val raw = context.offlineDataStore.data.first()[gardesKey(gouvernorat)] ?: return null
        val cached = runCatching { json.decodeFromString<CachedGardes>(raw) }.getOrNull() ?: return null
        return if (isExpired(cached.savedAt)) null else cached
    }

    suspend fun savePharmacies(items: List<PharmacieDto>): Long {
        val now = System.currentTimeMillis()
        val payload = json.encodeToString(CachedPharmacies(now, items))
        context.offlineDataStore.edit { it[pharmaciesKey] = payload }
        return now
    }

    suspend fun loadPharmacies(): CachedPharmacies? {
        val raw = context.offlineDataStore.data.first()[pharmaciesKey] ?: return null
        val cached = runCatching { json.decodeFromString<CachedPharmacies>(raw) }.getOrNull() ?: return null
        return if (isExpired(cached.savedAt)) null else cached
    }

    suspend fun savePharmacie(p: PharmacieDto) {
        val payload = json.encodeToString(p)
        context.offlineDataStore.edit { it[pharmacieKey(p.id)] = payload }
    }

    suspend fun findPharmacie(id: Long): PharmacieDto? {
        val prefs = context.offlineDataStore.data.first()
        prefs[pharmacieKey(id)]?.let { raw ->
            runCatching { json.decodeFromString<PharmacieDto>(raw) }.getOrNull()?.let { return it }
        }
        prefs[pharmaciesKey]?.let { raw ->
            runCatching { json.decodeFromString<CachedPharmacies>(raw) }.getOrNull()
                ?.items?.firstOrNull { it.id == id }?.let { return it }
        }
        prefs.asMap().forEach { (key, value) ->
            if (key.name.startsWith("gardes_") && value is String) {
                runCatching { json.decodeFromString<CachedGardes>(value) }.getOrNull()
                    ?.items?.firstOrNull { it.pharmacie.id == id }?.pharmacie?.let { return it }
            }
        }
        return null
    }
}
