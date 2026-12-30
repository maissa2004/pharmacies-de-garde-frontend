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
import tn.pharmaciesdegarde.data.remote.TypeGarde
import tn.pharmaciesdegarde.data.repository.PharmacienRepository
import java.io.File
import java.time.LocalDateTime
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

    fun addGarde(
        debut: LocalDateTime?,
        fin: LocalDateTime?,
        type: TypeGarde?,
        onSuccess: () -> Unit
    ) {
        if (debut == null || fin == null || type == null) {
            _state.update { it.copy(error = "Remplissez tous les champs") }
            return
        }
        if (!fin.isAfter(debut)) {
            _state.update { it.copy(error = "La date de fin doit être postérieure à la date de début") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null) }
            pharmacienRepo.addMaGarde(debut, fin, type)
                .onSuccess { created ->
                    _state.update { s ->
                        s.copy(
                            saving = false,
                            gardes = (s.gardes + created).sortedBy { it.dateDebut },
                            message = "Garde ajoutée. L'administrateur a été notifié."
                        )
                    }
                    onSuccess()
                }
                .onFailure { e -> _state.update { it.copy(saving = false, error = e.message) } }
        }
    }

    fun updateGarde(
        id: Long,
        debut: LocalDateTime?,
        fin: LocalDateTime?,
        type: TypeGarde?,
        onSuccess: () -> Unit
    ) {
        if (debut == null || fin == null || type == null) {
            _state.update { it.copy(error = "Remplissez tous les champs") }
            return
        }
        if (!fin.isAfter(debut)) {
            _state.update { it.copy(error = "La date de fin doit être postérieure à la date de début") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null) }
            pharmacienRepo.updateMaGarde(id, debut, fin, type)
                .onSuccess { updated ->
                    _state.update { s ->
                        s.copy(
                            saving = false,
                            gardes = s.gardes.map { if (it.id == updated.id) updated else it }
                                .sortedBy { it.dateDebut },
                            message = "Garde modifiée. L'administrateur a été notifié."
                        )
                    }
                    onSuccess()
                }
                .onFailure { e -> _state.update { it.copy(saving = false, error = e.message) } }
        }
    }

    fun updatePhoto(file: File) {
        val p = _state.value.pharmacie ?: return
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null) }
            pharmacienRepo.uploadPhoto(file)
                .onSuccess { url ->
                    pharmacienRepo.updateMaPharmacie(
                        nom = p.nom,
                        adresse = p.adresse,
                        telephone = p.telephone,
                        lat = p.latitude,
                        lng = p.longitude,
                        horaires = p.horaires,
                        photo = url
                    ).onSuccess { updated ->
                        _state.update { it.copy(saving = false, pharmacie = updated, message = "Photo mise à jour") }
                    }.onFailure { e ->
                        _state.update { it.copy(saving = false, error = e.message) }
                    }
                }
                .onFailure { e -> _state.update { it.copy(saving = false, error = e.message) } }
        }
    }

    fun deleteGarde(id: Long, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null) }
            pharmacienRepo.deleteMaGarde(id)
                .onSuccess {
                    _state.update { s ->
                        s.copy(
                            saving = false,
                            gardes = s.gardes.filterNot { it.id == id },
                            message = "Garde supprimée. L'administrateur a été notifié."
                        )
                    }
                    onSuccess()
                }
                .onFailure { e -> _state.update { it.copy(saving = false, error = e.message) } }
        }
    }
}