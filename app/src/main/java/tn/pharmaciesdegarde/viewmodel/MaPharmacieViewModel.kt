package tn.pharmaciesdegarde.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tn.pharmaciesdegarde.data.remote.GardeDto
import tn.pharmaciesdegarde.data.remote.PharmacieDto
import tn.pharmaciesdegarde.data.repository.PharmacienRepository
import javax.inject.Inject

data class MaPharmacieUiState(
    val loading: Boolean = true,
    val pharmacie: PharmacieDto? = null,
    val gardes: List<GardeDto> = emptyList(),
    val saving: Boolean = false,
    val error: String? = null,
    val notAssociated: Boolean = false,
    val message: String? = null
)

@HiltViewModel
class MaPharmacieViewModel @Inject constructor(
    private val pharmacienRepo: PharmacienRepository
) : ViewModel() {
    private val _state = MutableStateFlow(MaPharmacieUiState())
    val state: StateFlow<MaPharmacieUiState> = _state

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null, notAssociated = false) }
            pharmacienRepo.maPharmacie()
                .onSuccess { p ->
                    _state.update { it.copy(loading = false, pharmacie = p) }
                    loadGardes()
                }
                .onFailure { e ->
                    val notAssoc = e.message?.contains("Aucune pharmacie", ignoreCase = true) == true
                    _state.update {
                        it.copy(
                            loading = false,
                            notAssociated = notAssoc,
                            error = if (notAssoc) null else e.message
                        )
                    }
                }
        }
    }

    fun update(
        nom: String, adresse: String, telephone: String,
        lat: Double?, lng: Double?, horaires: String?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null) }
            pharmacienRepo.updateMaPharmacie(nom, adresse, telephone, lat, lng, horaires)
                .onSuccess { p ->
                    _state.update { it.copy(saving = false, pharmacie = p) }
                    onSuccess()
                }
                .onFailure { e -> _state.update { it.copy(saving = false, error = e.message) } }
        }
    }

    private fun loadGardes() {
        viewModelScope.launch {
            pharmacienRepo.mesGardes().onSuccess { list ->
                _state.update { it.copy(gardes = list) }
            }
        }
    }

    fun clearError() { _state.update { it.copy(error = null) } }


    fun confirmerOuverture() {
        viewModelScope.launch {
            pharmacienRepo.confirmerOuverture()
                .onSuccess {
                    _state.update { s -> s.copy(message = "Ouverture confirmée pour 3 heures") }
                    load()
                }
                .onFailure { e -> _state.update { s -> s.copy(message = e.message) } }
        }
    }

    fun clearMessage() { _state.update { it.copy(message = null) } }
}