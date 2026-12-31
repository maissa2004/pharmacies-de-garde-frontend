package tn.pharmaciesdegarde.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val Context.authDataStore by preferencesDataStore(name = "auth")

@Singleton
class TokenStore @Inject constructor(@ApplicationContext private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val TOKEN = stringPreferencesKey("token")
    private val NOM = stringPreferencesKey("nom")
    private val ROLE = stringPreferencesKey("role")
    private val EMAIL = stringPreferencesKey("email")

    private val _cachedToken = MutableStateFlow<String?>(null)
    val cachedToken: String? get() = _cachedToken.value

    val token: Flow<String?> = context.authDataStore.data.map { it[TOKEN] }
    val nom: Flow<String?> = context.authDataStore.data.map { it[NOM] }
    val role: Flow<String?> = context.authDataStore.data.map { it[ROLE] }
    val email: Flow<String?> = context.authDataStore.data.map { it[EMAIL] }

    init {
        scope.launch {
            token.collect { _cachedToken.value = it }
        }
    }

    suspend fun save(token: String, nom: String, role: String, email: String) {
        _cachedToken.value = token
        context.authDataStore.edit { it[TOKEN] = token; it[NOM] = nom; it[ROLE] = role; it[EMAIL] = email }
    }

    suspend fun updateNom(nom: String) {
        context.authDataStore.edit { it[NOM] = nom }
    }

    suspend fun clear() {
        _cachedToken.value = null
        context.authDataStore.edit { it.clear() }
    }

    fun clearAsync() {
        _cachedToken.value = null
        scope.launch {
            context.authDataStore.edit { it.clear() }
        }
    }
}