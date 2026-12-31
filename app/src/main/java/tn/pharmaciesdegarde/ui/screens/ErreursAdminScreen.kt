package tn.pharmaciesdegarde.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import tn.pharmaciesdegarde.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tn.pharmaciesdegarde.data.remote.*
import tn.pharmaciesdegarde.ui.theme.*

data class ErreursUi(
    val loading: Boolean = true,
    val items: List<ErreurAdminDto> = emptyList(),
    val error: String? = null
)

@HiltViewModel
class ErreursViewModel @Inject constructor(private val api: ApiService) : ViewModel() {
    private val _state = MutableStateFlow(ErreursUi())
    val state: StateFlow<ErreursUi> = _state

    init { charger() }

    fun charger() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching { api.getErreurs() }
                .onSuccess { l -> _state.update { it.copy(loading = false, items = l) } }
                .onFailure { _state.update { it.copy(loading = false, error = "Chargement impossible") } }
        }
    }

    fun decider(id: Long, decision: String) {
        viewModelScope.launch {
            runCatching { api.deciderErreur(id, decision) }
                .onSuccess { charger() }
                .onFailure { _state.update { it.copy(error = "Action impossible") } }
        }
    }
}

@Composable
fun ErreursAdminScreen(onBack: () -> Unit, viewModel: ErreursViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AdminHeader(title = stringResource(R.string.erreurs_signalees), onBack = onBack) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            state.error?.let {
                Text(it, color = RedClosed)
                TextButton(onClick = viewModel::charger) { Text("Réessayer") }
            }
            if (state.loading) CircularProgressIndicator()
            else if (state.items.isEmpty() && state.error == null) Text("Aucune erreur à vérifier", color = MaterialTheme.colorScheme.onSurfaceVariant)
            else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.items, key = { it.id }) { s ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            val type = Erreur.entries.firstOrNull { it.name == s.type }
                            Text(s.pharmacieNom, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                            Text(type?.label ?: s.type, color = PrimaryBlue)
                            s.valeurActuelle?.let { Text("Actuel : $it", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp) }
                            s.detail?.let { Text("Proposé : $it", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp) }
                            Text("${s.email} · ${s.date.take(16).replace('T', ' ')}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(onClick = { viewModel.decider(s.id, "TRAITE") }) { Text("Marquer corrigée") }
                                OutlinedButton(onClick = { viewModel.decider(s.id, "REJETE") }) { Text("Rejeter") }
                            }
                        }
                    }
                }
            }
        }
    }
}