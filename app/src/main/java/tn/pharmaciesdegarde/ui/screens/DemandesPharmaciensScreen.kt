package tn.pharmaciesdegarde.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tn.pharmaciesdegarde.data.remote.PharmacieDto
import tn.pharmaciesdegarde.data.remote.PharmacienDto
import tn.pharmaciesdegarde.data.repository.PharmacieRepository
import tn.pharmaciesdegarde.data.repository.PharmacienRepository
import tn.pharmaciesdegarde.ui.theme.*
import javax.inject.Inject

data class DemandesUiState(
    val loading: Boolean = true,
    val items: List<PharmacienDto> = emptyList(),
    val pharmacies: List<PharmacieDto> = emptyList(),
    val error: String? = null,
    val saving: Boolean = false
)

@HiltViewModel
class DemandesViewModel @Inject constructor(
    private val repo: PharmacienRepository,
    private val pharmacieRepo: PharmacieRepository
) : ViewModel() {
    private val _state = MutableStateFlow(DemandesUiState())
    val state: StateFlow<DemandesUiState> = _state
    init { load(); loadPharmacies() }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            repo.enAttente()
                .onSuccess { _state.update { s -> s.copy(loading = false, items = it) } }
                .onFailure { _state.update { s -> s.copy(loading = false, error = it.message) } }
        }
    }

    private fun loadPharmacies() {
        viewModelScope.launch {
            pharmacieRepo.list().onSuccess { list ->
                _state.update { it.copy(pharmacies = list) }
            }
        }
    }

    fun valider(id: Long, pharmacieId: Long?, onDone: () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null) }
            repo.valider(id, pharmacieId)
                .onSuccess {
                    _state.update { s ->
                        s.copy(
                            saving = false,
                            items = s.items.filterNot { x -> x.id == id },
                            pharmacies = s.pharmacies.filterNot { p -> p.id == pharmacieId }
                        )
                    }
                    onDone()
                }
                .onFailure { e -> _state.update { s -> s.copy(saving = false, error = e.message) } }
        }
    }

    fun refuser(id: Long, motif: String) {
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            repo.refuser(id, motif)
                .onSuccess { _state.update { s -> s.copy(saving = false, items = s.items.filterNot { x -> x.id == id }) } }
                .onFailure { e -> _state.update { s -> s.copy(saving = false, error = e.message) } }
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
    var validerTarget by remember { mutableStateOf<PharmacienDto?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AdminHeader(title = stringResource(R.string.demandes_pharmaciens), subtitle = stringResource(R.string.admin_tab_moderation), onBack = onBack) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            when {
                state.loading -> Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) { CircularProgressIndicator() }
                state.error != null -> Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(state.error!!, color = RedClosed, fontSize = 13.sp)
                    TextButton(onClick = viewModel::load) { Text("Réessayer") }
                }
                state.items.isEmpty() -> Text("Aucune demande en attente", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.items, key = { it.id }) { p ->
                        DemandeCard(
                            p = p,
                            saving = state.saving,
                            onValider = { validerTarget = p },
                            onRefuser = { refusTarget = p }
                        )
                    }
                }
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // DIALOG : Valider + assigner une pharmacie
    // ─────────────────────────────────────────────────────────────
    validerTarget?.let { target ->
        var selectedPharmacieId by remember(target.id) { mutableStateOf<Long?>(null) }

        AlertDialog(
            onDismissRequest = { validerTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(36.dp)
                            .background(PrimaryBlueSoft, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.LocalPharmacy, contentDescription = null, tint = PrimaryBlue)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            "Valider le pharmacien",
                            color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "Étape 1 sur 2 : affecter une pharmacie",
                            color = PrimaryBlue, fontSize = 10.sp, fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            text = {
                Column {
                    // Récap du pharmacien
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF5F8FC), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            target.nom,
                            color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold
                        )
                        Text(target.email, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        Text(
                            "N° autorisation : ${target.numeroAutorisation ?: "—"}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Astuce : explication de l'assignation
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(PrimaryBlueSoft, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = PrimaryBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "En validant ce pharmacien, vous allez lui affecter définitivement la pharmacie sélectionnée. " +
                                    "Il pourra ensuite la gérer depuis son espace.",
                            color = PrimaryBlue, fontSize = 11.sp, lineHeight = 15.sp
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        "Choisissez la pharmacie à affecter :",
                        color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(8.dp))

                    if (state.pharmacies.isEmpty()) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFFDECEC), RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                "Aucune pharmacie disponible",
                                color = RedClosed, fontSize = 13.sp, fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Créez d'abord une pharmacie dans l'onglet Pharmacies.",
                                color = RedClosed, fontSize = 11.sp
                            )
                        }
                    } else {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            state.pharmacies.forEach { p ->
                                val isSelected = selectedPharmacieId == p.id
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isSelected) PrimaryBlueSoft else Color(0xFFF5F8FC)
                                        )
                                        .border(
                                            1.dp,
                                            if (isSelected) PrimaryBlue else MaterialTheme.colorScheme.outlineVariant,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { selectedPharmacieId = p.id }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { selectedPharmacieId = p.id },
                                        colors = RadioButtonDefaults.colors(
                                            selectedColor = PrimaryBlue
                                        )
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            p.nom,
                                            color = if (isSelected) PrimaryBlue else MaterialTheme.colorScheme.onSurface,
                                            fontSize = 13.sp, fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "${p.ville} · ${p.gouvernorat}",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            tint = PrimaryBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Récap de l'action à venir
                    if (selectedPharmacieId != null) {
                        val p = state.pharmacies.find { it.id == selectedPharmacieId }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(GreenSoft, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = GreenPharmacy,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Le compte de ${target.nom} sera activé et lié à « ${p?.nom ?: ""} ».",
                                color = GreenPharmacy, fontSize = 11.sp, fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.valider(target.id, selectedPharmacieId) { validerTarget = null }
                    },
                    enabled = selectedPharmacieId != null && !state.saving,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryBlue
                    )
                ) {
                    if (state.saving) {
                        CircularProgressIndicator(
                            Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Valider et affecter", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { validerTarget = null }) { Text("Annuler") }
            }
        )
    }

    // ─────────────────────────────────────────────────────────────
    // DIALOG : Refuser
    // ─────────────────────────────────────────────────────────────
    refusTarget?.let { target ->
        var motif by remember(target.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { refusTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Refuser la demande", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column {
                    Text("${target.nom} — ${target.email}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = motif, onValueChange = { motif = it },
                        label = { Text("Motif du refus") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { if (motif.isNotBlank()) { viewModel.refuser(target.id, motif); refusTarget = null } },
                    enabled = motif.isNotBlank()
                ) { Text("Refuser", color = RedClosed, fontWeight = FontWeight.Bold) }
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
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Text(p.nom, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(p.email, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        Text("N° autorisation : ${p.numeroAutorisation ?: "—"}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)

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