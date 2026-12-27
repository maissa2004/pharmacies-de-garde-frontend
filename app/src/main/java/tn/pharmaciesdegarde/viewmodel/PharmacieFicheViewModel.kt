package tn.pharmaciesdegarde.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tn.pharmaciesdegarde.data.remote.MedicamentStockDto
import tn.pharmaciesdegarde.data.repository.MedicamentRepository
import tn.pharmaciesdegarde.data.repository.PharmacieRepository
import javax.inject.Inject

data class PharmacieFicheUiState(
    val loading: Boolean = true,
    val medicaments: List<MedicamentStockDto> = emptyList(),
    val error: String? = null,
    val signalementMessage: String? = null
)

@HiltViewModel
class PharmacieFicheViewModel @Inject constructor(
    private val repo: MedicamentRepository,
    private val pharmacieRepo: PharmacieRepository
) : ViewModel() {
    private val _state = MutableStateFlow(PharmacieFicheUiState())
    val state: StateFlow<PharmacieFicheUiState> = _state

    fun loadMedicaments(pharmacieId: Long) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            repo.medicamentsParPharmacie(pharmacieId)
                .onSuccess { list -> _state.update { it.copy(loading = false, medicaments = list) } }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.message) } }
        }
    }

    fun signaler(medicamentId: Long, pharmacieId: Long, type: String) {
        viewModelScope.launch {
            repo.signaler(medicamentId, pharmacieId, type)
                .onSuccess { _state.update { it.copy(signalementMessage = "Signalement enregistré") } }
                .onFailure { e -> _state.update { it.copy(signalementMessage = e.message) } }
        }
    }

    fun clearMessage() { _state.update { it.copy(signalementMessage = null) } }

    fun signalerPharmacie(pharmacieId: Long, type: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            pharmacieRepo.signaler(pharmacieId, type)
                .onSuccess {
                    _state.update { s -> s.copy(signalementMessage = "Merci, votre signalement est enregistré") }
                    onSuccess()
                }
                .onFailure { e -> _state.update { s -> s.copy(signalementMessage = e.message) } }
        }
    }

}