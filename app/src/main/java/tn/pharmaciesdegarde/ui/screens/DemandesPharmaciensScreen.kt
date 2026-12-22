package tn.pharmaciesdegarde.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tn.pharmaciesdegarde.data.remote.PharmacienDto
import tn.pharmaciesdegarde.data.repository.PharmacienRepository
import tn.pharmaciesdegarde.ui.theme.*
import javax.inject.Inject

data class DemandesUiState(
    val loading: Boolean = true,
    val items: List<PharmacienDto> = emptyList(),
    val error: String? = null,
    val saving: Boolean = false
)

@HiltViewModel
class DemandesViewModel @Inject constructor(private val repo: PharmacienRepository) : ViewModel() {
    private val _state = MutableStateFlow(DemandesUiState())
    val state: StateFlow<DemandesUiState> = _state
    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            repo.enAttente()
                .onSuccess { _state.update { s -> s.copy(loading = false, items = it) } }
                .onFailure { _state.update { s -> s.copy(loading = false, error = it.message) } }
        }
    }

    fun valider(id: Long) {
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            repo.valider(id)
                .onSuccess { _state.update { s -> s.copy(saving = false, items = s.items.filterNot { x -> x.id == id }) } }
                .onFailure { _state.update { s -> s.copy(saving = false, error = it.message) } }
        }
    }

    fun refuser(id: Long, motif: String) {
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            repo.refuser(id, motif)
                .onSuccess { _state.update { s -> s.copy(saving = false, items = s.items.filterNot { x -> x.id == id }) } }
                .onFailure { _state.update { s -> s.copy(saving = false, error = it.message) } }
        }
    }
}

@Composable
fun DemandesPharmaciensScreen(
    onBack: () -> Unit,
    viewModel: DemandesViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var refusTarget by remember { mutableStateOf<PharmacienDto?>(null) }

    Scaffold(
        containerColor = BackgroundLight,
        topBar = { AdminHeader(title = "Demandes pharmaciens", subtitle = "Modération", onBack = onBack) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            when {
                state.loading -> Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) { CircularProgressIndicator() }
                state.error != null -> Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(state.error!!, color = RedClosed, fontSize = 13.sp)
                    TextButton(onClick = viewModel::load) { Text("Réessayer") }
                }
                state.items.isEmpty() -> Text("Aucune demande en attente", color = TextMuted, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.items, key = { it.id }) { p ->
                        DemandeCard(p, saving = state.saving, onValider = { viewModel.valider(p.id) }, onRefuser = { refusTarget = p })
                    }
                }
            }
        }
    }

    refusTarget?.let { target ->
        var motif by remember(target.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { refusTarget = null },
            title = { Text("Refuser la demande") },
            text = {
                Column {
                    Text("${target.nom} — ${target.email}", color = TextMuted, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = motif, onValueChange = { motif = it },
                        label = { Text("Motif du refus") }, modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { if (motif.isNotBlank()) { viewModel.refuser(target.id, motif); refusTarget = null } },
                    enabled = motif.isNotBlank()
                ) { Text("Refuser", color = RedClosed) }
            },
            dismissButton = { TextButton(onClick = { refusTarget = null }) { Text("Annuler") } }
        )
    }
}

@Composable
private fun DemandeCard(p: PharmacienDto, saving: Boolean, onValider: () -> Unit, onRefuser: () -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(16.dp))
            .border(1.dp, Color(0xFFE5EAF2), RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Text(p.nom, color = TextInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(p.email, color = TextMuted, fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        Text("N° autorisation : ${p.numeroAutorisation ?: "—"}", color = TextMuted, fontSize = 12.sp)

        p.justificatif?.let { path ->
            Spacer(Modifier.height(4.dp))
            Row(
                Modifier
                    .clickable {
                        val url = "http://10.0.2.2:8081$path"
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.AttachFile, contentDescription = null,
                    tint = PrimaryBlue, modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Voir le justificatif", color = PrimaryBlue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onValider, enabled = !saving,
                modifier = Modifier.weight(1f).height(42.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp)); Text("Valider", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onRefuser, enabled = !saving,
                modifier = Modifier.weight(1f).height(42.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp)); Text("Refuser", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RedClosed)
            }
        }
    }
}