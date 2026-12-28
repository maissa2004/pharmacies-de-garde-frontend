@file:android.annotation.SuppressLint("NewApi")
package tn.pharmaciesdegarde.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tn.pharmaciesdegarde.data.remote.ApiService
import tn.pharmaciesdegarde.data.remote.PharmacieDto
import tn.pharmaciesdegarde.ui.theme.*

data class FavorisUi(
    val loading: Boolean = true,
    val items: List<PharmacieDto> = emptyList(),
    val error: String? = null
)

@HiltViewModel
class FavorisViewModel @Inject constructor(private val api: ApiService) : ViewModel() {
    private val _state = MutableStateFlow(FavorisUi())
    val state: StateFlow<FavorisUi> = _state

    fun charger() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching { api.getFavoris() }
                .onSuccess { l -> _state.value = FavorisUi(loading = false, items = l) }
                .onFailure { _state.update { it.copy(loading = false, error = "Impossible de charger vos favoris") } }
        }
    }

    fun basculer(id: Long, favori: Boolean) {
        viewModelScope.launch {
            runCatching { if (favori) api.retirerFavori(id) else api.ajouterFavori(id) }
                .onSuccess { charger() }
                .onFailure { _state.update { it.copy(error = "Action impossible, réessayez") } }
        }
    }
}

private enum class Devanture(val ordre: Int, val couleur: Color, val rideau: Float) {
    OUVERTE(0, GreenPharmacy, 0f),
    INCERTAINE(1, Color(0xFFB7791F), 0.5f),
    FERMEE(2, RedClosed, 1f)
}

private fun devanture(statut: String) = when (statut) {
    "CONFIRMEE_PHARMACIE", "CONFIRMEE_OUVERTE", "DE_GARDE" -> Devanture.OUVERTE
    "FERMEE_PHARMACIE", "SIGNALEE_FERMEE", "CONFIRMEE_FERMEE" -> Devanture.FERMEE
    else -> Devanture.INCERTAINE
}

private fun phrase(p: PharmacieDto): String {
    val heure = p.statutJusqua?.let { momentCourt(it) }
    return when (p.statut) {
        "DE_GARDE" -> "De garde en ce moment"
        "CONFIRMEE_PHARMACIE" -> "Ouverte" + (heure?.let { " jusqu'à $it" } ?: "")
        "CONFIRMEE_OUVERTE" -> "Ouverte, confirmé"
        "FERMEE_PHARMACIE" -> "Fermée" + (heure?.let { ", retour $it" } ?: "")
        "SIGNALEE_FERMEE" -> "Signalée fermée"
        "CONFIRMEE_FERMEE" -> "Fermée, confirmé"
        "A_VERIFIER" -> "Avis contradictoires, appelez avant"
        else -> "Pas de nouvelle aujourd'hui, appelez avant"
    }
}

// La boutique : lumière allumée, rideau à moitié ou baissé
@Composable
private fun Boutique(d: Devanture) {
    val rideau = remember { Animatable(1f) }
    LaunchedEffect(d) { rideau.animateTo(d.rideau, tween(700)) }
    Canvas(Modifier.size(88.dp)) {
        val u = size.width / 10
        fun bloc(c: Color, x: Float, y: Float, l: Float, h: Float) =
            drawRect(c, Offset(x * u, y * u), Size(l * u, h * u))

        // croix de pharmacie
        bloc(d.couleur, 4.4f, 0f, 1.2f, 2.8f)
        bloc(d.couleur, 3.6f, 0.8f, 2.8f, 1.2f)
        // façade et auvent rayé
        bloc(Color(0xFFDCE5EE), 0.5f, 3f, 9f, 7f)
        repeat(9) { i -> bloc(if (i % 2 == 0) GreenPharmacy else Color.White, 0.5f + i, 3f, 1f, 1.4f) }
        // vitrine
        bloc(if (d == Devanture.FERMEE) TextInk else Color(0xFFFFE08A), 1.5f, 5f, 7f, 4.5f)
        val bas = 4.5f * rideau.value
        bloc(Color(0xFF9AAABA), 1.5f, 5f, 7f, bas)
        var y = 5.5f
        while (y < 5f + bas) { bloc(Color.White, 1.5f, y, 7f, 0.08f); y += 0.6f }
    }
}

@Composable
fun MaRueScreen(
    onBack: () -> Unit,
    onPharmacieClick: (Long) -> Unit,
    viewModel: FavorisViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.charger() }
    val rue = state.items.sortedWith(compareBy<PharmacieDto> { devanture(it.statut).ordre }.thenBy { it.nom })
    val ouvertes = rue.count { devanture(it.statut) == Devanture.OUVERTE }

    Scaffold(containerColor = BackgroundLight) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            TextButton(onClick = onBack) { Text("Retour") }
            Text("Ma rue", color = TextInk, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            if (rue.isNotEmpty()) Text(
                "Ouvertes en ce moment : $ouvertes sur ${rue.size}",
                color = TextMuted, fontSize = 13.sp
            )
            Spacer(Modifier.height(12.dp))
            state.error?.let {
                Text(it, color = RedClosed, fontSize = 13.sp)
                TextButton(onClick = viewModel::charger) { Text("Réessayer") }
            }
            if (state.loading && rue.isEmpty()) CircularProgressIndicator()
            else if (rue.isEmpty() && state.error == null) Text(
                "Votre rue est vide. Ouvrez la fiche d'une pharmacie et touchez « Ajouter à ma rue ».",
                color = TextMuted
            )
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(rue, key = { it.id }) { p ->
                    val d = devanture(p.statut)
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                            .background(Color.White).clickable { onPharmacieClick(p.id) }.padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Boutique(d)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(p.nom, color = TextInk, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text(phrase(p), color = d.couleur, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                p.horaires?.let { Text(it, color = TextMuted, fontSize = 11.sp) }
                            }
                        }
                        Row {
                            TextButton(onClick = { dial(context, p.telephone) }) { Text("Appeler") }
                            TextButton(onClick = { openInMaps(context, p) }) { Text("Y aller") }
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { viewModel.basculer(p.id, true) }) {
                                Text("Retirer", color = TextMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}

// Bouton de la fiche
@Composable
fun BoutonFavori(pharmacieId: Long, viewModel: FavorisViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(pharmacieId) { viewModel.charger() }
    val favori = state.items.any { it.id == pharmacieId }
    FilterChip(
        selected = favori,
        enabled = !state.loading,
        onClick = { viewModel.basculer(pharmacieId, favori) },
        label = { Text(if (favori) "Dans ma rue ✓" else "+ Ajouter à ma rue") }
    )
    state.error?.let { Text(it, color = RedClosed, fontSize = 12.sp) }
}