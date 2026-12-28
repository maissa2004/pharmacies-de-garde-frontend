@file:android.annotation.SuppressLint("NewApi")
package tn.pharmaciesdegarde.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
    val items: List<PharmacieDto> = emptyList(),
    val error: String? = null,
    val majA: LocalTime? = null   // heure des statuts affichés
)

@HiltViewModel
class FavorisViewModel @Inject constructor(private val api: ApiService) : ViewModel() {
    private val _state = MutableStateFlow(FavorisUi())
    val state: StateFlow<FavorisUi> = _state

    fun charger() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching { api.getFavoris() }
                .onSuccess { l -> _state.value = FavorisUi(false, l, majA = LocalTime.now()) }
                .onFailure { _state.update { it.copy(loading = false, error = "Impossible d’actualiser vos favoris") } }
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

private enum class Devanture(val ordre: Int, val couleur: Color, val rideau: Float, val mot: String) {
    OUVERTE(0, GreenPharmacy, 0f, "Ouverte"),
    INCERTAINE(1, Color(0xFFB7791F), 0.5f, "À vérifier"),
    FERMEE(2, RedClosed, 1f, "Fermée")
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
        "CONFIRMEE_PHARMACIE" -> "Ouverte" + (heure?.let { " jusqu’à $it" } ?: "")
        "CONFIRMEE_OUVERTE" -> "Ouverte, confirmé"
        "FERMEE_PHARMACIE" -> "Fermée" + (heure?.let { ", retour $it" } ?: "")
        "SIGNALEE_FERMEE" -> "Signalée fermée"
        "CONFIRMEE_FERMEE" -> "Fermée, confirmé"
        "A_VERIFIER" -> "Avis contradictoires, appelez avant"
        else -> "Pas de nouvelle récente, appelez avant"
    }
}

// Une boutique : vitrine allumée, rideau à moitié ou baissé. La croix clignote si de garde.
@Composable
private fun Boutique(p: PharmacieDto, modifier: Modifier) {
    val d = devanture(p.statut)
    val rideau = remember { Animatable(1f) }
    LaunchedEffect(d) { rideau.animateTo(d.rideau, tween(800)) }
    val eclat = if (p.statut == "DE_GARDE") {
        rememberInfiniteTransition(label = "garde").animateFloat(
            1f, 0.25f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "croix"
        ).value
    } else 1f

    Canvas(modifier) {
        val u = size.width / 10
        fun bloc(c: Color, x: Float, y: Float, l: Float, h: Float) =
            drawRect(c, Offset(x * u, y * u), Size(l * u, h * u))

        val croix = d.couleur.copy(alpha = eclat)
        bloc(croix, 4.4f, 0f, 1.2f, 2.8f)
        bloc(croix, 3.6f, 0.8f, 2.8f, 1.2f)
        bloc(Color(0xFFDCE5EE), 0.3f, 3f, 9.4f, 7f)
        repeat(9) { i -> bloc(if (i % 2 == 0) GreenPharmacy else Color.White, 0.3f + i * 1.044f, 3f, 1.05f, 1.4f) }
        bloc(if (d == Devanture.FERMEE) TextInk else Color(0xFFFFE08A), 1.5f, 5f, 7f, 5f)
        val bas = 5f * rideau.value
        bloc(Color(0xFF9AAABA), 1.5f, 5f, 7f, bas)
        var y = 5.5f
        while (y < 5f + bas) { bloc(Color.White, 1.5f, y, 7f, 0.08f); y += 0.6f }
    }
}

// La rue : le ciel suit l’heure, les boutiques ouvertes passent devant
@Composable
private fun Rue(rue: List<PharmacieDto>, onToucher: (Int) -> Unit) {
    val heure = LocalTime.now().hour
    val (haut, bas, encre) = when (heure) {
        in 7..16 -> Triple(Color(0xFFBFE4F7), Color(0xFFF2FAFF), TextInk)
        in 17..19 -> Triple(Color(0xFF6B5B95), Color(0xFFF4A77A), Color.White)
        else -> Triple(Color(0xFF0E1B3D), Color(0xFF2C4270), Color.White)
    }
    val ouvertes = rue.count { devanture(it.statut) == Devanture.OUVERTE }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(haut, bas)))
    ) {
        Text(
            when (ouvertes) {
                0 -> "Aucune ouverture confirmée dans votre rue"
                1 -> "1 lumière allumée sur ${rue.size}"
                else -> "$ouvertes lumières allumées sur ${rue.size}"
            },
            color = encre, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(16.dp)
        )
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
            rue.forEachIndexed { i, p ->
                Column(
                    Modifier.width(104.dp)
                        .clickable(onClickLabel = "Voir ${p.nom}") { onToucher(i) }
                        .padding(horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Boutique(p, Modifier.size(96.dp))
                    // le trottoir porte le statut en toutes lettres, pas seulement en couleur
                    Column(
                        Modifier.fillMaxWidth().background(Color.White).padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val d = devanture(p.statut)
                        Text(d.mot, color = d.couleur, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            p.nom, color = TextInk, fontSize = 10.sp, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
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
    val scope = rememberCoroutineScope()
    val liste = rememberLazyListState()
    val snackbar = remember { SnackbarHostState() }
    val owner = LocalLifecycleOwner.current

    // Statuts rechargés à l’ouverture puis chaque minute tant que l’écran est visible
    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) { viewModel.charger(); delay(60_000) }
        }
    }
    val rue = state.items.sortedWith(compareBy<PharmacieDto> { devanture(it.statut).ordre }.thenBy { it.nom })

    Scaffold(containerColor = BackgroundLight, snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        LazyColumn(
            state = liste,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                TextButton(onClick = onBack) { Text("Retour") }
                Text("Mes favoris", color = TextInk, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                state.majA?.let {
                    Text(
                        "Statuts à ${it.format(DateTimeFormatter.ofPattern("HH:mm"))}",
                        color = TextMuted, fontSize = 12.sp
                    )
                }
                state.error?.let {
                    Text(it, color = RedClosed, fontSize = 13.sp)
                    TextButton(onClick = viewModel::charger) { Text("Réessayer") }
                }
            }
            if (rue.isEmpty()) item {
                if (state.loading) CircularProgressIndicator()
                else if (state.error == null) Text(
                    "Votre rue est vide. Ouvrez la fiche d’une pharmacie et touchez « Ajouter à ma rue ».",
                    color = TextMuted
                )
            } else {
                // élément 1 de la liste ; les fiches commencent à l’index 2
                item { Rue(rue) { i -> scope.launch { liste.animateScrollToItem(i + 2) } } }
                itemsIndexed(rue, key = { _, p -> p.id }) { _, p ->
                    val d = devanture(p.statut)
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                            .background(Color.White)
                            .clickable { onPharmacieClick(p.id) }
                            .padding(14.dp)
                    ) {
                        Text(p.nom, color = TextInk, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(phrase(p), color = d.couleur, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        p.horaires?.let { Text(it, color = TextMuted, fontSize = 12.sp) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { dial(context, p.telephone) }) { Text("Appeler") }
                            TextButton(onClick = { openInMaps(context, p) }) { Text("Y aller") }
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = {
                                viewModel.basculer(p.id, true)
                                scope.launch {
                                    val r = snackbar.showSnackbar(
                                        "${p.nom} retirée", "Annuler",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (r == SnackbarResult.ActionPerformed) viewModel.basculer(p.id, false)
                                }
                            }) { Text("Retirer", color = TextMuted) }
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