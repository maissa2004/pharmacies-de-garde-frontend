@file:android.annotation.SuppressLint("NewApi")
package tn.pharmaciesdegarde.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import tn.pharmaciesdegarde.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tn.pharmaciesdegarde.data.remote.ApiService
import tn.pharmaciesdegarde.data.remote.PharmacieDto
import tn.pharmaciesdegarde.ui.theme.*

data class FavorisUi(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val items: List<PharmacieDto> = emptyList(),
    val error: String? = null,
    val majA: LocalTime? = null
)

@HiltViewModel
class FavorisViewModel @Inject constructor(private val api: ApiService) : ViewModel() {
    private val _state = MutableStateFlow(FavorisUi())
    val state: StateFlow<FavorisUi> = _state
    private var enCours = false

    fun charger() {
        if (enCours) return
        enCours = true
        viewModelScope.launch {
            _state.update { it.copy(loading = it.majA == null, refreshing = it.majA != null, error = null) }
            runCatching { api.getFavoris() }
                .onSuccess { _state.value = FavorisUi(loading = false, items = it, majA = LocalTime.now()) }
                .onFailure {
                    _state.update {
                        it.copy(loading = false, refreshing = false,
                            error = "Actualisation impossible. Vérifiez votre connexion.")
                    }
                }
            enCours = false
        }
    }

    fun basculer(id: Long, favori: Boolean) {
        viewModelScope.launch {
            runCatching { if (favori) api.retirerFavori(id) else api.ajouterFavori(id) }
                .onSuccess { charger() }
                .onFailure { _state.update { it.copy(error = "Action impossible. Réessayez.") } }
        }
    }
}

private enum class EtatRue(val libelle: String, val couleur: Color, val fond: Color) {
    OUVERTE("Ouvertes", Color(0xFF13704C), Color(0xFFE3F4EC)),
    INCERTAINE("À vérifier", Color(0xFF8F5B00), Color(0xFFFFF1D6)),
    FERMEE("Fermées", Color(0xFFB23A43), Color(0xFFFCE8E9))
}

private fun etatRue(statut: String) = when (statut) {
    "CONFIRMEE_PHARMACIE", "CONFIRMEE_OUVERTE", "DE_GARDE" -> EtatRue.OUVERTE
    "FERMEE_PHARMACIE", "SIGNALEE_FERMEE", "CONFIRMEE_FERMEE" -> EtatRue.FERMEE
    else -> EtatRue.INCERTAINE
}

@Composable
fun MaRueScreen(
    onBack: () -> Unit,
    onPharmacieClick: (Long) -> Unit,
    viewModel: FavorisViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var filtre by rememberSaveable { mutableStateOf<EtatRue?>(null) }
    var aRetirer by remember { mutableStateOf<PharmacieDto?>(null) }
    var ficheId by rememberSaveable { mutableStateOf<Long?>(null) }
    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) { viewModel.charger(); delay(60_000) }
        }
    }

    val triees = remember(state.items) {
        state.items.sortedWith(compareBy<PharmacieDto> { etatRue(it.statut) }.thenBy { it.nom.lowercase() })
    }
    val visibles = triees.filter { filtre == null || etatRue(it.statut) == filtre }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour", tint = MaterialTheme.colorScheme.onSurface)
                }
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(stringResource(R.string.mes_pharmacies), color = MaterialTheme.colorScheme.onSurface, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    state.majA?.let {
                        Text("Mis à jour à ${it.format(DateTimeFormatter.ofPattern("HH:mm"))}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                }
                IconButton(onClick = viewModel::charger, enabled = !state.refreshing) {
                    Icon(Icons.Default.Refresh, "Actualiser", tint = MaterialTheme.colorScheme.onSurface)
                }
            }

            state.error?.let {
                Text(it, color = RedClosed, fontSize = 14.sp)
                TextButton(onClick = viewModel::charger) { Text("Réessayer") }
            }

            when {
                state.loading -> Box(Modifier.fillMaxWidth().padding(48.dp), Alignment.Center) {
                    CircularProgressIndicator()
                }
                triees.isEmpty() -> if (state.error == null) Text(
                    "Aucun favori. Ouvrez la fiche d’une pharmacie puis touchez « Ajouter à ma rue ».",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 16.sp
                )
                else -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EtatRue.entries.forEach { e ->
                            val nombre = triees.count { etatRue(it.statut) == e }
                            val actif = filtre == e
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(e.fond)
                                    .border(2.dp, if (actif) e.couleur else e.fond, RoundedCornerShape(16.dp))
                                    .selectable(selected = actif, enabled = nombre > 0 || actif) {
                                        filtre = if (actif) null else e
                                    }
                                    .padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                val label = when (e) {
                                    EtatRue.OUVERTE -> stringResource(R.string.statut_ouvertes_pluriel)
                                    EtatRue.INCERTAINE -> stringResource(R.string.statut_a_verifier)
                                    EtatRue.FERMEE -> stringResource(R.string.statut_fermees_pluriel)
                                }
                                Text("$nombre", color = e.couleur, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Text(label, color = e.couleur, fontSize = 12.sp)
                            }
                        }
                    }

                    if (visibles.isEmpty()) Text("Aucune pharmacie dans ce filtre.", color = MaterialTheme.colorScheme.onSurfaceVariant)

                    // Nombre impair : la première est large. Ensuite, deux par ligne.
                    val impair = visibles.size % 2 == 1
                    if (impair) visibles.first().let { p ->
                        CarteFavori(p, large = true, onFiche = { ficheId = p.id },
                            onRetirer = { aRetirer = p })
                    }
                    visibles.drop(if (impair) 1 else 0).chunked(2).forEach { duo ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            duo.forEach { p ->
                                CarteFavori(p, large = false, onFiche = { ficheId = p.id },
                                    onRetirer = { aRetirer = p }, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    triees.find { it.id == ficheId }?.let { p ->
        FicheFavori(
            p,
            onFermer = { ficheId = null },
            onFicheComplete = { ficheId = null; onPharmacieClick(p.id) },
            onRetirer = { ficheId = null; aRetirer = p },
            onAppeler = { dial(context, p.telephone) },
            onItineraire = { openInMaps(context, p) }
        )
    }

    aRetirer?.let { p ->
        AlertDialog(
            onDismissRequest = { aRetirer = null },
            title = { Text("Retirer de ma rue ?") },
            text = { Text(p.nom) },
            confirmButton = {
                TextButton(onClick = { viewModel.basculer(p.id, true); aRetirer = null }) { Text("Retirer") }
            },
            dismissButton = { TextButton(onClick = { aRetirer = null }) { Text("Annuler") } }
        )
    }
}

// Utilisé par la fiche pharmacie
// Utilisé par la fiche pharmacie
@Composable
fun BoutonFavori(pharmacieId: Long, viewModel: FavorisViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(pharmacieId) { viewModel.charger() }
    val favori = state.items.any { it.id == pharmacieId }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = { viewModel.basculer(pharmacieId, favori) },
            enabled = !state.loading && !state.refreshing
        ) {
            Icon(
                imageVector = if (favori) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = if (favori) "Retirer des favoris" else "Ajouter aux favoris",
                tint = Color(0xFF9B405C),
                modifier = Modifier.size(28.dp)
            )
        }
        state.error?.let { Text(it, color = RedClosed, fontSize = 12.sp) }
    }
}