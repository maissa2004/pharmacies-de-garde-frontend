package tn.pharmaciesdegarde.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import tn.pharmaciesdegarde.data.remote.ApiService
import tn.pharmaciesdegarde.data.remote.SignalementAdminDto
import tn.pharmaciesdegarde.ui.theme.*

data class ModerationUi(
    val loading: Boolean = true,
    val items: List<SignalementAdminDto> = emptyList(),
    val error: String? = null
)

@HiltViewModel
class ModerationViewModel @Inject constructor(private val api: ApiService) : ViewModel() {
    private val _state = MutableStateFlow(ModerationUi())
    val state: StateFlow<ModerationUi> = _state

    init { charger() }

    fun charger() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching { api.getSignalements() }
                .onSuccess { l -> _state.update { it.copy(loading = false, items = l) } }
                .onFailure { _state.update { it.copy(loading = false, error = "Chargement impossible") } }
        }
    }

    fun confirmer(id: Long) {
        viewModelScope.launch {
            runCatching { api.confirmerSignalement(id) }
                .onSuccess { charger() }
                .onFailure { _state.update { it.copy(error = "Confirmation impossible") } }
        }
    }

    fun invalider(id: Long) {
        viewModelScope.launch {
            runCatching { api.invaliderSignalement(id) }
                .onSuccess { charger() }
                .onFailure { _state.update { it.copy(error = "Invalidation impossible") } }
        }
    }
}

@Composable
fun ModerationScreen(onBack: () -> Unit, viewModel: ModerationViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var cible by remember { mutableStateOf<SignalementAdminDto?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AdminHeader(title = stringResource(R.string.signalements_titre), subtitle = stringResource(R.string.admin_tab_moderation), onBack = onBack) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            state.error?.let {
                Text(it, color = RedClosed, fontSize = 13.sp)
                TextButton(onClick = viewModel::charger) { Text("Réessayer") }
            }
            when {
                state.loading -> Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) {
                    CircularProgressIndicator()
                }
                state.items.isEmpty() -> Text("Aucun signalement actif", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.items, key = { it.id }) { s ->
                        CarteSignalement(s, onConfirmer = { viewModel.confirmer(s.id) }, onInvalider = { cible = s })
                    }
                }
            }
        }
    }

    cible?.let { s ->
        AlertDialog(
            onDismissRequest = { cible = null },
            title = { Text("Invalider ce signalement ?") },
            text = { Text("Il ne sera plus pris en compte pour ${s.pharmacieNom}. Les avis contraires des utilisateurs seront confirmés.") },
            confirmButton = {
                TextButton(onClick = { viewModel.invalider(s.id); cible = null }) {
                    Text("Invalider", color = RedClosed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { cible = null }) { Text("Annuler") } }
        )
    }
}

@Composable
private fun CarteSignalement(s: SignalementAdminDto, onConfirmer: () -> Unit, onInvalider: () -> Unit) {
    val ouverte = s.type == "OUVERTE"
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(s.pharmacieNom, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f))
            if (s.suspect && !s.invalide && !s.confirme) {
                Icon(Icons.Default.Warning, contentDescription = null,
                    tint = Color(0xFFB7791F), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Suspect", color = Color(0xFFB7791F), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Text(
            if (ouverte) "Signalée ouverte" else "Signalée fermée",
            color = if (ouverte) GreenPharmacy else RedClosed, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
        )
        Text("${s.email} · ${s.role.lowercase()}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        Text(s.date.take(16).replace('T', ' '), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        Spacer(Modifier.height(6.dp))
        if (s.invalide) Text("Invalidé", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        else {
            if (s.confirme) Text("Confirmé par l'admin", color = GreenPharmacy, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!s.confirme) Button(onClick = onConfirmer) { Text("Confirmer") }
                OutlinedButton(onClick = onInvalider) { Text("Invalider", color = RedClosed) }
            }
        }
    }
}