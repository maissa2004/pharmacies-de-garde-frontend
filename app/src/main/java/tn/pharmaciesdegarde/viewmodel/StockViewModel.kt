package tn.pharmaciesdegarde.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import tn.pharmaciesdegarde.data.remote.MedicamentDto
import tn.pharmaciesdegarde.data.remote.MouvementStockDto
import tn.pharmaciesdegarde.data.remote.StockImportResultDto
import tn.pharmaciesdegarde.data.remote.StockItemDto
import tn.pharmaciesdegarde.data.repository.MedicamentRepository
import tn.pharmaciesdegarde.data.repository.PharmacienStockRepository
import javax.inject.Inject

data class StockUiState(
    val loading: Boolean = true,
    val stock: List<StockItemDto> = emptyList(),
    val mouvements: List<MouvementStockDto> = emptyList(),
    val medicaments: List<MedicamentDto> = emptyList(),
    val saving: Boolean = false,
    val error: String? = null,
    val formError: String? = null,
    val importResult: StockImportResultDto? = null,
    val searchQuery: String = ""
)

@HiltViewModel
class StockViewModel @Inject constructor(
    private val stockRepo: PharmacienStockRepository,
    private val medicamentRepo: MedicamentRepository
) : ViewModel() {
    private val _state = MutableStateFlow(StockUiState())
    val state: StateFlow<StockUiState> = _state

    init { loadStock(); loadMedicaments(); loadMouvements() }

    fun loadMouvements() {
        viewModelScope.launch {
            stockRepo.mouvements().onSuccess { list ->
                _state.update { it.copy(mouvements = list) }
            }
        }
    }

    fun importCsv(bytes: ByteArray) {
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null) }
            val body = bytes.toRequestBody("text/csv".toMediaType())
            val part = MultipartBody.Part.createFormData("file", "stock.csv", body)
            stockRepo.importCsv(part)
                .onSuccess { res ->
                    _state.update { it.copy(saving = false, importResult = res) }
                    loadStock()
                    loadMouvements()
                }
                .onFailure { e -> _state.update { it.copy(saving = false, error = e.message) } }
        }
    }

    fun clearImportResult() { _state.update { it.copy(importResult = null) } }

    fun loadStock() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            stockRepo.monStock()
                .onSuccess { list -> _state.update { it.copy(loading = false, stock = list) } }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.message) } }
        }
    }

    private fun loadMedicaments() {
        viewModelScope.launch {
            medicamentRepo.search(null).onSuccess { list ->
                _state.update { it.copy(medicaments = list) }
            }
        }
    }

    fun searchMedicaments(q: String) {
        _state.update { it.copy(searchQuery = q) }
        viewModelScope.launch {
            medicamentRepo.search(q.ifBlank { null }).onSuccess { list ->
                _state.update { it.copy(medicaments = list) }
            }
        }
    }

    fun entree(medicamentId: Long, quantite: Int, onSuccess: () -> Unit) {
        if (quantite <= 0) {
            _state.update { it.copy(formError = "La quantité doit être positive") }; return
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true, formError = null) }
            stockRepo.entree(medicamentId, quantite)
                .onSuccess {
                    _state.update { it.copy(saving = false) }
                    loadStock()
                    onSuccess()
                }
                .onFailure { e -> _state.update { it.copy(saving = false, formError = e.message) } }
        }
    }

    fun sortie(medicamentId: Long, quantite: Int, onSuccess: () -> Unit) {
        if (quantite <= 0) {
            _state.update { it.copy(formError = "La quantité doit être positive") }; return
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true, formError = null) }
            stockRepo.sortie(medicamentId, quantite)
                .onSuccess {
                    _state.update { it.copy(saving = false) }
                    loadStock()
                    onSuccess()
                }
                .onFailure { e -> _state.update { it.copy(saving = false, formError = e.message) } }
        }
    }

    fun clearFormError() { _state.update { it.copy(formError = null) } }
}