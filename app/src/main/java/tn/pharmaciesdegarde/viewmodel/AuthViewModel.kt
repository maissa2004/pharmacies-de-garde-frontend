package tn.pharmaciesdegarde.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tn.pharmaciesdegarde.data.local.OfflineCache
import tn.pharmaciesdegarde.data.local.TokenStore
import tn.pharmaciesdegarde.data.repository.AuthRepository
import java.io.File

data class AuthUiState(val loading: Boolean = false, val error: String? = null)

@HiltViewModel
class AuthViewModel @Inject constructor(private val repo: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state

    private val _uploading = MutableStateFlow(false)
    val uploading: StateFlow<Boolean> = _uploading

    fun login(email: String, password: String, onSuccess: (String) -> Unit) {
        if (email.isBlank() || password.isBlank()) {
            _state.value = AuthUiState(error = "Remplissez tous les champs"); return
        }
        viewModelScope.launch {
            _state.value = AuthUiState(loading = true)
            repo.login(email, password)
                .onSuccess { role -> _state.value = AuthUiState(); onSuccess(role) }
                .onFailure { _state.value = AuthUiState(error = it.message) }
        }
    }

    fun register(nom: String, email: String, password: String, onSuccess: (String) -> Unit) {
        if (nom.isBlank() || email.isBlank() || password.isBlank()) {
            _state.value = AuthUiState(error = "Remplissez tous les champs"); return
        }
        viewModelScope.launch {
            _state.value = AuthUiState(loading = true)
            repo.register(nom, email, password)
                .onSuccess { role -> _state.value = AuthUiState(); onSuccess(role) }
                .onFailure { _state.value = AuthUiState(error = it.message) }
        }
    }

    fun registerPharmacien(
        nom: String, email: String, password: String,
        numeroAutorisation: String, justificatif: String?,
        onSuccess: () -> Unit
    ) {
        if (nom.isBlank() || email.isBlank() || password.isBlank() || numeroAutorisation.isBlank()) {
            _state.value = AuthUiState(error = "Remplissez tous les champs obligatoires"); return
        }
        viewModelScope.launch {
            _state.value = AuthUiState(loading = true)
            repo.registerPharmacien(nom, email, password, numeroAutorisation, justificatif)
                .onSuccess { _state.value = AuthUiState(); onSuccess() }
                .onFailure { _state.value = AuthUiState(error = it.message) }
        }
    }

    fun uploadJustificatif(file: File, onSuccess: (String) -> Unit) {
        viewModelScope.launch {
            _uploading.value = true
            repo.uploadJustificatif(file)
                .onSuccess { url -> _uploading.value = false; onSuccess(url) }
                .onFailure { _uploading.value = false; _state.value = AuthUiState(error = it.message) }
        }
    }

    fun clearError() { _state.value = _state.value.copy(error = null) }
}

@HiltViewModel
class SessionViewModel @Inject constructor(
    private val tokenStore: TokenStore,
    private val authRepository: AuthRepository,
    private val offlineCache: OfflineCache
) : ViewModel() {

    val startDestination: StateFlow<String?> =
        combine(tokenStore.token, tokenStore.role) { token, role ->
            when {
                token == null -> "welcome"
                role.equals("ADMIN", ignoreCase = true) -> "admin"
                role.equals("PHARMACIEN", ignoreCase = true) -> "pharmacien"
                else -> "home"
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val nom: StateFlow<String> = tokenStore.nom.map { it ?: "" }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val email: StateFlow<String> = tokenStore.email.map { it ?: "" }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    fun updateNom(newNom: String) = viewModelScope.launch {
        val trimmed = newNom.trim()
        if (trimmed.isNotEmpty()) tokenStore.updateNom(trimmed)
    }

    fun updateProfile(
        newNom: String,
        ancienMotDePasse: String,
        nouveauMotDePasse: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) = viewModelScope.launch {
        val trimmed = newNom.trim()
        if (trimmed.length < 2) {
            onError("Le nom doit contenir au moins 2 caractères")
            return@launch
        }
        if (nouveauMotDePasse.isNotEmpty() && nouveauMotDePasse.length < 8) {
            onError("Le nouveau mot de passe doit contenir 8 caractères minimum")
            return@launch
        }
        if (nouveauMotDePasse.isNotEmpty() && ancienMotDePasse.isEmpty()) {
            onError("Veuillez saisir votre ancien mot de passe")
            return@launch
        }
        authRepository.updateProfile(
            nom = trimmed,
            ancienMotDePasse = ancienMotDePasse.ifEmpty { null },
            nouveauMotDePasse = nouveauMotDePasse.ifEmpty { null }
        ).onSuccess {
            onSuccess()
        }.onFailure {
            onError(it.message ?: "Erreur lors de la mise à jour du profil")
        }
    }

    fun logout(onDone: () -> Unit = {}) = viewModelScope.launch {
        offlineCache.clear()
        tokenStore.clear()
        onDone()
    }
}