@file:android.annotation.SuppressLint("NewApi")
package tn.pharmaciesdegarde.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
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

private val RueGreen = Color(0xFF16865A)
private val RueGreenSoft = Color(0xFFE8F6EF)
private val RueAmber = Color(0xFFB7791F)
private val RueAmberSoft = Color(0xFFFFF5E4)
private val RueRed = Color(0xFFC94D55)
private val RueRedSoft = Color(0xFFFFEEEE)
private val RueBorder = Color(0xFFE7EDF1)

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
    private var requestInFlight = false

    fun charger() {
        if (requestInFlight) return
        requestInFlight = true
        viewModelScope.launch {
            val firstLoad = _state.value.items.isEmpty() && _state.value.majA == null
            _state.update { it.copy(loading = firstLoad, refreshing = !firstLoad, error = null) }
            runCatching { api.getFavoris() }
                .onSuccess { pharmacies ->
                    _state.value = FavorisUi(
                        loading = false,
                        refreshing = false,
                        items = pharmacies,
                        majA = LocalTime.now()
                    )
                }
                .onFailure {
                    _state.update {
                        it.copy(
                            loading = false,
                            refreshing = false,
                            error = "Impossible d’actualiser vos favoris. Vérifiez votre connexion."
                        )
                    }
                }
            requestInFlight = false
        }
    }

    fun basculer(id: Long, favori: Boolean) {
        viewModelScope.launch {
            runCatching { if (favori) api.retirerFavori(id) else api.ajouterFavori(id) }
                .onSuccess { charger() }
                .onFailure { _state.update { it.copy(error = "Action impossible. Réessayez.") } }
        }
    }

    /** Le callback n'est appelé qu'après la réponse du serveur. */
    fun retirer(id: Long, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = runCatching { api.retirerFavori(id) }
            result.onSuccess {
                _state.update { current -> current.copy(items = current.items.filterNot { it.id == id }, error = null) }
                onResult(true)
            }.onFailure {
                _state.update { current -> current.copy(error = "Impossible de retirer cette pharmacie. Réessayez.") }
                onResult(false)
            }
        }
    }
}

private enum class EtatRue(val ordre: Int, val couleur: Color, val fond: Color, val rideau: Float, val libelle: String) {
    OUVERTE(0, RueGreen, RueGreenSoft, 0f, "Ouverte"),
    INCERTAINE(1, RueAmber, RueAmberSoft, 0.48f, "À vérifier"),
    FERMEE(2, RueRed, RueRedSoft, 1f, "Fermée")
}

private fun etatRue(statut: String): EtatRue = when (statut) {
    "CONFIRMEE_PHARMACIE", "CONFIRMEE_OUVERTE", "DE_GARDE" -> EtatRue.OUVERTE
    "FERMEE_PHARMACIE", "SIGNALEE_FERMEE", "CONFIRMEE_FERMEE" -> EtatRue.FERMEE
    else -> EtatRue.INCERTAINE
}

private fun descriptionStatut(p: PharmacieDto): String {
    val heure = p.statutJusqua?.let { runCatching { momentCourt(it) }.getOrNull() }
    return when (p.statut) {
        "DE_GARDE" -> "De garde en ce moment"
        "CONFIRMEE_PHARMACIE" -> "Ouverture confirmée" + (heure?.let { " jusqu’à $it" } ?: "")
        "CONFIRMEE_OUVERTE" -> "Ouverte · confirmation officielle"
        "FERMEE_PHARMACIE" -> "Fermée" + (heure?.let { " · retour à $it" } ?: "")
        "SIGNALEE_FERMEE" -> "Plusieurs signalements de fermeture"
        "CONFIRMEE_FERMEE" -> "Fermeture confirmée"
        "A_VERIFIER" -> "Avis contradictoires · appelez avant de vous déplacer"
        else -> "Aucune confirmation récente · appelez avant de vous déplacer"
    }
}

private enum class FiltreRue(val titre: String) { TOUTES("Toutes"), OUVERTES("Ouvertes"), A_VERIFIER("À vérifier"), FERMEES("Fermées") }

@Composable
private fun Boutique(p: PharmacieDto, modifier: Modifier = Modifier) {
    val etat = etatRue(p.statut)
    val rideau = remember { Animatable(1f) }
    LaunchedEffect(etat) { rideau.animateTo(etat.rideau, tween(650)) }
    val pulsation = rememberInfiniteTransition(label = "croix-${p.id}")
    val alpha by if (p.statut == "DE_GARDE") {
        pulsation.animateFloat(0.45f, 1f, infiniteRepeatable(tween(850), RepeatMode.Reverse), label = "garde-${p.id}")
    } else remember { mutableFloatStateOf(1f) }

    Canvas(modifier) {
        val u = size.width / 10f
        fun bloc(c: Color, x: Float, y: Float, largeur: Float, hauteur: Float) {
            drawRect(c, Offset(x * u, y * u), Size(largeur * u, hauteur * u))
        }
        val croix = etat.couleur.copy(alpha = alpha)
        bloc(croix, 4.35f, 0.1f, 1.3f, 2.7f)
        bloc(croix, 3.65f, 0.8f, 2.7f, 1.3f)
        bloc(Color(0xFFDCE7E8), 0.25f, 3f, 9.5f, 7f)
        repeat(9) { i -> bloc(if (i % 2 == 0) Color(0xFF16865A) else Color.White, 0.25f + i * 1.06f, 3f, 1.06f, 1.35f) }
        bloc(if (etat == EtatRue.FERMEE) Color(0xFF53616C) else Color(0xFFFFE8A6), 1.45f, 5f, 7.1f, 5f)
        val hauteurRideau = 5f * rideau.value
        bloc(Color(0xFF8D9BA5), 1.45f, 5f, 7.1f, hauteurRideau)
        var y = 5.45f
        while (y < 5f + hauteurRideau) {
            bloc(Color.White.copy(alpha = 0.8f), 1.45f, y, 7.1f, 0.09f)
            y += 0.58f
        }
        // Petite porte pour rendre la devanture plus lisible.
        if (rideau.value < 0.2f) bloc(Color(0xFFB7D8C5), 4.15f, 7.4f, 1.7f, 2.6f)
    }
}

@Composable
private fun RueVivante(pharmacies: List<PharmacieDto>, onPharmacieClick: (Long) -> Unit) {
    val heure = LocalTime.now().hour
    val ciel = when (heure) {
        in 7..16 -> listOf(Color(0xFFBDE7F4), Color(0xFFF0FAF8))
        in 17..19 -> listOf(Color(0xFF756A9D), Color(0xFFF2B18C))
        else -> listOf(Color(0xFF142647), Color(0xFF34496E))
    }
    val texte = if (heure in 7..16) TextInk else Color.White
    val ouvertes = pharmacies.count { etatRue(it.statut) == EtatRue.OUVERTE }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
            .background(Brush.verticalGradient(ciel)).padding(top = 16.dp, bottom = 12.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Votre quartier", color = texte.copy(alpha = 0.75f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    when (ouvertes) {
                        0 -> "Aucune ouverture confirmée"
                        1 -> "1 pharmacie est ouverte"
                        else -> "$ouvertes pharmacies sont ouvertes"
                    },
                    color = texte, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold
                )
            }
            Box(Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.18f)).padding(10.dp)) {
                Icon(Icons.Default.LocalPharmacy, contentDescription = null, tint = texte, modifier = Modifier.size(22.dp))
            }
        }
        if (pharmacies.isEmpty()) {
            Text("Ajoutez vos pharmacies préférées pour les retrouver ici.", color = texte, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
        } else {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(start = 10.dp, end = 10.dp, top = 12.dp)) {
                pharmacies.forEach { pharmacie ->
                    val etat = etatRue(pharmacie.statut)
                    Column(
                        Modifier.width(112.dp).clip(RoundedCornerShape(16.dp))
                            .clickable { onPharmacieClick(pharmacie.id) }
                            .padding(horizontal = 5.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Boutique(pharmacie, Modifier.size(88.dp))
                        Text(etat.libelle, color = texte, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(pharmacie.nom, color = texte.copy(alpha = 0.88f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (pharmacie.statut == "DE_GARDE") {
                            Text("✦ DE GARDE", color = texte, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
        Text("Touchez une boutique pour ouvrir sa fiche", color = texte.copy(alpha = 0.75f), fontSize = 10.sp, modifier = Modifier.align(Alignment.End).padding(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp
        ))
    }
}

@Composable
private fun ResumeFavoris(pharmacies: List<PharmacieDto>) {
    val ouvertes = pharmacies.count { etatRue(it.statut) == EtatRue.OUVERTE }
    val incertaines = pharmacies.count { etatRue(it.statut) == EtatRue.INCERTAINE }
    val fermees = pharmacies.count { etatRue(it.statut) == EtatRue.FERMEE }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("En un coup d’œil", color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("L’état de vos pharmacies", color = TextInk, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                }
                Text("${pharmacies.size}", color = RueGreen, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
            }
            Row(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Color(0xFFF0F2F4))) {
                if (ouvertes > 0) Box(Modifier.weight(ouvertes.toFloat()).fillMaxHeight().background(RueGreen))
                if (incertaines > 0) Box(Modifier.weight(incertaines.toFloat()).fillMaxHeight().background(RueAmber))
                if (fermees > 0) Box(Modifier.weight(fermees.toFloat()).fillMaxHeight().background(RueRed))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompteurStatut("Ouvertes", ouvertes, RueGreen, RueGreenSoft, Modifier.weight(1f))
                CompteurStatut("À vérifier", incertaines, RueAmber, RueAmberSoft, Modifier.weight(1f))
                CompteurStatut("Fermées", fermees, RueRed, RueRedSoft, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CompteurStatut(titre: String, nombre: Int, couleur: Color, fond: Color, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(fond).padding(horizontal = 9.dp, vertical = 10.dp)) {
        Text(nombre.toString(), color = couleur, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
        Text(titre, color = couleur, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun FiltreChip(titre: String, nombre: Int, actif: Boolean, couleur: Color, onClick: () -> Unit) {
    val fond = if (actif) couleur else Color.White
    val texte = if (actif) Color.White else TextInk
    Row(
        Modifier.clip(RoundedCornerShape(30.dp)).background(fond)
            .border(1.dp, if (actif) couleur else RueBorder, RoundedCornerShape(30.dp))
            .clickable(onClick = onClick).padding(horizontal = 13.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(titre, color = texte, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(6.dp))
        Text(nombre.toString(), color = texte, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun CartePharmacie(
    pharmacie: PharmacieDto,
    onOuvrir: () -> Unit,
    onAppeler: () -> Unit,
    onItineraire: () -> Unit,
    onRetirer: () -> Unit
) {
    val etat = etatRue(pharmacie.statut)
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOuvrir),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(etat.fond), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.LocalPharmacy, contentDescription = null, tint = etat.couleur, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(pharmacie.nom, color = TextInk, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(listOf(pharmacie.ville, pharmacie.gouvernorat).filter { it.isNotBlank() }.distinct().joinToString(" · "), color = TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Row(
                        Modifier.clip(RoundedCornerShape(30.dp)).background(etat.fond).padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(etat.couleur))
                        Spacer(Modifier.width(5.dp))
                        Text(etat.libelle, color = etat.couleur, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    if (pharmacie.statut == "DE_GARDE") Text("DE GARDE", color = RueGreen, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 4.dp))
                }
            }
            Text(descriptionStatut(pharmacie), color = etat.couleur, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Verified, contentDescription = null, tint = when (pharmacie.confiance) { "ELEVE" -> RueGreen; "MOYEN" -> RueAmber; else -> TextMuted }, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    when (pharmacie.confiance) { "ELEVE" -> "Fiabilité élevée"; "MOYEN" -> "Fiabilité moyenne"; else -> "Fiabilité faible" },
                    color = TextMuted, fontSize = 10.sp
                )
                if (pharmacie.verificationRequise) {
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = RueAmber, modifier = Modifier.size(13.dp))
                    Text("Vérification conseillée", color = RueAmber, fontSize = 10.sp)
                }
            }
            if (!pharmacie.adresse.isNullOrBlank()) {
                Text(pharmacie.adresse, color = TextMuted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            pharmacie.horaires?.takeIf { it.isNotBlank() }?.let {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AccessTime, contentDescription = null, tint = TextMuted, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(it, color = TextMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            HorizontalDivider(color = RueBorder)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onAppeler, contentPadding = PaddingValues(horizontal = 5.dp)) {
                    Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp)); Text("Appeler", fontSize = 11.sp)
                }
                TextButton(onClick = onItineraire, contentPadding = PaddingValues(horizontal = 5.dp)) {
                    Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp)); Text("Itinéraire", fontSize = 11.sp)
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onRetirer, contentPadding = PaddingValues(horizontal = 5.dp)) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = TextMuted, modifier = Modifier.size(15.dp))
                    Text("Retirer", color = TextMuted, fontSize = 11.sp)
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
    val owner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val snackbar = remember { SnackbarHostState() }
    var filtre by remember { mutableStateOf(FiltreRue.TOUTES) }
    var recherche by remember { mutableStateOf("") }

    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.charger()
            while (true) { delay(60_000); viewModel.charger() }
        }
    }

    val pharmaciesTriees = remember(state.items) {
        state.items.sortedWith(compareBy<PharmacieDto> { etatRue(it.statut).ordre }.thenBy { it.nom.lowercase() })
    }
    val ouvertes = pharmaciesTriees.count { etatRue(it.statut) == EtatRue.OUVERTE }
    val incertaines = pharmaciesTriees.count { etatRue(it.statut) == EtatRue.INCERTAINE }
    val fermees = pharmaciesTriees.count { etatRue(it.statut) == EtatRue.FERMEE }
    val pharmaciesFiltrees = remember(pharmaciesTriees, filtre, recherche) {
        pharmaciesTriees.filter { pharmacie ->
            val correspondFiltre = when (filtre) {
                FiltreRue.TOUTES -> true
                FiltreRue.OUVERTES -> etatRue(pharmacie.statut) == EtatRue.OUVERTE
                FiltreRue.A_VERIFIER -> etatRue(pharmacie.statut) == EtatRue.INCERTAINE
                FiltreRue.FERMEES -> etatRue(pharmacie.statut) == EtatRue.FERMEE
            }
            val texte = recherche.trim()
            val correspondRecherche = texte.isEmpty() || listOf(pharmacie.nom, pharmacie.adresse, pharmacie.ville, pharmacie.gouvernorat)
                .any { it.contains(texte, ignoreCase = true) }
            correspondFiltre && correspondRecherche
        }
    }

    Scaffold(
        containerColor = BackgroundLight,
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Retour", tint = TextInk)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("MES FAVORIS", color = RueGreen, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.4.sp)
                        Text("Ma Rue", color = TextInk, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    IconButton(onClick = viewModel::charger, enabled = !state.refreshing) {
                        if (state.refreshing) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.Refresh, contentDescription = "Actualiser", tint = RueGreen)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Vos pharmacies habituelles, au même endroit.", color = TextMuted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    state.majA?.let {
                        Text("MAJ ${it.format(DateTimeFormatter.ofPattern("HH:mm"))}", color = TextMuted, fontSize = 10.sp)
                    }
                }
                AnimatedVisibility(state.error != null) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(RueRedSoft).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(state.error.orEmpty(), color = RueRed, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        TextButton(onClick = viewModel::charger) { Text("Réessayer", color = RueRed, fontSize = 11.sp) }
                    }
                }
            }

            if (state.loading && state.items.isEmpty()) {
                item(key = "loading") {
                    Column(Modifier.fillMaxWidth().padding(vertical = 50.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = RueGreen)
                        Spacer(Modifier.height(12.dp))
                        Text("Nous retrouvons votre quartier…", color = TextMuted, fontSize = 12.sp)
                    }
                }
            } else if (state.items.isEmpty()) {
                item(key = "empty") {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color.White).padding(26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(Modifier.size(76.dp).clip(CircleShape).background(RueGreenSoft), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Favorite, contentDescription = null, tint = RueGreen, modifier = Modifier.size(34.dp))
                        }
                        Spacer(Modifier.height(14.dp))
                        Text("Votre rue vous attend", color = TextInk, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.height(6.dp))
                        Text("Ajoutez vos pharmacies préférées depuis leur fiche. Vous verrez ici leur statut en un seul regard.", color = TextMuted, fontSize = 12.sp)
                        Spacer(Modifier.height(14.dp))
                        Text("Astuce : touchez le cœur sur une fiche pharmacie.", color = RueGreen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                item(key = "summary") { ResumeFavoris(pharmaciesTriees) }
                item(key = "street") { RueVivante(pharmaciesTriees, onPharmacieClick) }
                item(key = "search") {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Color.White)
                            .border(1.dp, RueBorder, RoundedCornerShape(15.dp)).padding(horizontal = 13.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(9.dp))
                        BasicTextField(
                            value = recherche,
                            onValueChange = { recherche = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(color = TextInk, fontSize = 13.sp),
                            decorationBox = { inner ->
                                if (recherche.isEmpty()) Text("Rechercher une pharmacie ou une ville…", color = TextMuted, fontSize = 12.sp)
                                inner()
                            }
                        )
                        if (recherche.isNotEmpty()) {
                            IconButton(onClick = { recherche = "" }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Effacer", tint = TextMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                item(key = "filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.FilterList, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Trier par disponibilité", color = TextInk, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            FiltreChip("Toutes", pharmaciesTriees.size, filtre == FiltreRue.TOUTES, RueGreen) { filtre = FiltreRue.TOUTES }
                            FiltreChip("Ouvertes", ouvertes, filtre == FiltreRue.OUVERTES, RueGreen) { filtre = FiltreRue.OUVERTES }
                            FiltreChip("À vérifier", incertaines, filtre == FiltreRue.A_VERIFIER, RueAmber) { filtre = FiltreRue.A_VERIFIER }
                            FiltreChip("Fermées", fermees, filtre == FiltreRue.FERMEES, RueRed) { filtre = FiltreRue.FERMEES }
                        }
                    }
                }
                item(key = "list_title") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Vos pharmacies", color = TextInk, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                        Text("${pharmaciesFiltrees.size} résultat(s)", color = TextMuted, fontSize = 10.sp)
                    }
                }
                if (pharmaciesFiltrees.isEmpty()) {
                    item(key = "no_result") {
                        Text("Aucune pharmacie ne correspond à votre recherche.", color = TextMuted, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(18.dp))
                    }
                } else {
                    items(pharmaciesFiltrees, key = { it.id }) { pharmacie ->
                        CartePharmacie(
                            pharmacie = pharmacie,
                            onOuvrir = { onPharmacieClick(pharmacie.id) },
                            onAppeler = { dial(context, pharmacie.telephone) },
                            onItineraire = { openInMaps(context, pharmacie) },
                            onRetirer = {
                                viewModel.retirer(pharmacie.id) { success ->
                                    scope.launch {
                                        if (success) {
                                            val resultat = snackbar.showSnackbar(
                                                message = "${pharmacie.nom} retirée de Ma Rue",
                                                actionLabel = "Annuler",
                                                withDismissAction = true,
                                                duration = SnackbarDuration.Long
                                            )
                                            if (resultat == SnackbarResult.ActionPerformed) viewModel.basculer(pharmacie.id, false)
                                        } else {
                                            snackbar.showSnackbar("Le retrait a échoué. Réessayez.")
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BoutonFavori(pharmacieId: Long, viewModel: FavorisViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(pharmacieId) { viewModel.charger() }
    val favori = state.items.any { it.id == pharmacieId }
    FilterChip(
        selected = favori,
        enabled = !state.loading && !state.refreshing,
        onClick = { viewModel.basculer(pharmacieId, favori) },
        label = { Text(if (favori) "Dans ma rue ✓" else "+ Ajouter à ma rue") },
        leadingIcon = if (favori) ({ Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(16.dp)) }) else null
    )
    state.error?.let { Text(it, color = RedClosed, fontSize = 12.sp) }
}
