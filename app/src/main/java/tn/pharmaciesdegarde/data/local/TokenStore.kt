package tn.pharmaciesdegarde.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.authDataStore by preferencesDataStore(name = "auth")

@Singleton
class TokenStore @Inject constructor(@ApplicationContext private val context: Context) {
    private val TOKEN = stringPreferencesKey("token")
    private val NOM = stringPreferencesKey("nom")

    val token: Flow<String?> = context.authDataStore.data.map { it[TOKEN] }
    val nom: Flow<String?> = context.authDataStore.data.map { it[NOM] }

    private val ROLE = stringPreferencesKey("role")
    val role: Flow<String?> = context.authDataStore.data.map { it[ROLE] }


    private val EMAIL = stringPreferencesKey("email")
    val email: Flow<String?> = context.authDataStore.data.map { it[EMAIL] }

    suspend fun save(token: String, nom: String, role: String, email: String) {
        context.authDataStore.edit { it[TOKEN] = token; it[NOM] = nom; it[ROLE] = role; it[EMAIL] = email }
    }
    suspend fun updateNom(nom: String) {
        context.authDataStore.edit { it[NOM] = nom }
    }
    suspend fun clear() = context.authDataStore.edit { it.clear() }
}