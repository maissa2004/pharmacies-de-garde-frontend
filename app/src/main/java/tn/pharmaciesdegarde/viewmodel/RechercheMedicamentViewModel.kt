package tn.pharmaciesdegarde.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tn.pharmaciesdegarde.data.remote.MedicamentDto
import tn.pharmaciesdegarde.data.remote.PharmacieStockDto
import tn.pharmaciesdegarde.data.repository.MedicamentRepository
import javax.inject.Inject

data class RechercheUiState(
    val loading: Boolean = false,
    val medicaments: List<MedicamentDto> = emptyList(),
    val query: String = "",
    val selectedMedicament: MedicamentDto? = null,
    val pharmacies: List<PharmacieStockDto> = emptyList(),
    val loadingPharmacies: Boolean = false,
    val error: String? = null,
    val signalementMessage: String? = null
)

@HiltViewModel
class RechercheMedicamentViewModel @Inject constructor(
    private val repo: MedicamentRepository
) : ViewModel() {
    private val _state = MutableStateFlow(RechercheUiState())
    val state: StateFlow<RechercheUiState> = _state

    init { search(null) }

    fun search(q: String?) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, query = q ?: "", error = null) }
            repo.search(q)
                .onSuccess { list -> _state.update { it.copy(loading = false, medicaments = list) } }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.message) } }
        }
    }

    fun selectMedicament(m: MedicamentDto) {
        _state.update { it.copy(selectedMedicament = m, loadingPharmacies = true, pharmacies = emptyList()) }
        viewModelScope.launch {
            repo.pharmacies(m.id)
                .onSuccess { list -> _state.update { it.copy(loadingPharmacies = false, pharmacies = list) } }
                .onFailure { e -> _state.update { it.copy(loadingPharmacies = false, error = e.message) } }
        }
    }

    fun clearSelection() {
        _state.update { it.copy(selectedMedicament = null, pharmacies = emptyList()) }
    }

    fun signaler(medId: Long, pharmacieId: Long, type: String) {
        viewModelScope.launch {
            repo.signaler(medId, pharmacieId, type)
                .onSuccess { _state.update { it.copy(signalementMessage = "Signalement enregistré") } }
                .onFailure { e -> _state.update { it.copy(signalementMessage = e.message) } }
        }
    }

    fun clearMessage() { _state.update { it.copy(signalementMessage = null) } }
}