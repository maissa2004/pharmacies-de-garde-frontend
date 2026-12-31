package tn.pharmaciesdegarde.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tn.pharmaciesdegarde.R
import tn.pharmaciesdegarde.data.remote.PharmacieStockDto
import tn.pharmaciesdegarde.ui.theme.*
import tn.pharmaciesdegarde.viewmodel.RechercheMedicamentViewModel

// La gélule : moitié bleue pour chercher, contour qui glisse vers le vert
@Composable
private fun Gelule(modifier: Modifier, contenu: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().height(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface)
            .border(1.5.dp, Brush.horizontalGradient(listOf(PrimaryBlue, GreenPharmacy)), CircleShape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(56.dp).fillMaxHeight().background(PrimaryBlue), Alignment.Center) {
            Icon(Icons.Default.Search, contentDescription = null, tint = Color.White)
        }
        Spacer(Modifier.width(12.dp))
        contenu()
    }
}

// Pour l'accueil : remplace la grande carte
@Composable
fun BarreMedicament(onClick: () -> Unit) {
    Gelule(Modifier.clickable(onClickLabel = "Rechercher un médicament", onClick = onClick)) {
        Text("Rechercher un médicament", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
    }
}

@Composable
fun RechercheMedicamentScreen(
    onBack: () -> Unit,
    viewModel: RechercheMedicamentViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var nearMe by rememberSaveable { mutableStateOf(false) }
    var userLat by remember { mutableStateOf<Double?>(null) }
    var userLng by remember { mutableStateOf<Double?>(null) }
    val choisi = state.selectedMedicament
    val focus = remember { FocusRequester() }

    fun locateUser() {
        scope.launch {
            val found = fetchLocation(context)
            if (found != null) {
                userLat = found.latitude
                userLng = found.longitude
                nearMe = true
            }
        }
    }

    val gpsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.any { it }) locateUser()
    }

    val voicePrompt = stringResource(R.string.recherche_vocale)
    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                query = spoken
            }
        }
    }

    fun startVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, voicePrompt)
        }
        runCatching { voiceLauncher.launch(intent) }
    }

    // résultats pendant la frappe, sans bouton
    LaunchedEffect(query) {
        delay(300)
        viewModel.search(query.trim().ifBlank { null })
    }
    LaunchedEffect(Unit) { if (choisi == null) focus.requestFocus() }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (choisi != null) viewModel.clearSelection() else onBack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour", tint = MaterialTheme.colorScheme.onSurface)
            }
            Text(choisi?.nomCommercial ?: "Médicaments", color = MaterialTheme.colorScheme.onSurface,
                fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }

        if (choisi == null) {
            Gelule(Modifier) {
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier.weight(1f).focusRequester(focus),
                    decorationBox = { champ ->
                        if (query.isEmpty()) Text("Nom ou molécule", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 15.sp)
                        champ()
                    }
                )
                if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                    Icon(Icons.Default.Close, contentDescription = "Effacer", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { startVoiceSearch() }) {
                    Icon(
                        Icons.Default.Mic,
                        contentDescription = stringResource(R.string.recherche_vocale),
                        tint = PrimaryBlue
                    )
                }
            }
            // fine ligne de chargement : la liste ne saute pas à chaque lettre
            Box(Modifier.fillMaxWidth().height(12.dp).padding(horizontal = 24.dp), Alignment.Center) {
                if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp), color = GreenPharmacy)
            }
        } else {
            Text("${choisi.nomGenerique} · ${choisi.dosage.orEmpty()}", color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp, modifier = Modifier.padding(bottom = 12.dp))

            val active = choisi.id in state.alertes
            OutlinedButton(
                onClick = { viewModel.toggleAlerte(choisi.id) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (active) "Désactiver l'alerte" else "🔔 M'alerter")
            }
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (nearMe) GreenPharmacy else Color.White)
                    .border(1.dp, if (nearMe) GreenPharmacy else MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                    .clickable {
                        if (nearMe) {
                            nearMe = false
                        } else if (hasLocationPermission(context)) {
                            locateUser()
                        } else {
                            gpsLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Default.MyLocation,
                    contentDescription = null,
                    tint = if (nearMe) Color.White else PrimaryBlue,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    stringResource(R.string.pres_de_moi),
                    color = if (nearMe) Color.White else PrimaryBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            state.alerteError?.let { Text(it, color = RedClosed, fontSize = 12.sp) }
            Spacer(Modifier.height(8.dp))
        }

        state.error?.let { Text(it, color = RedClosed, fontSize = 13.sp) }

        if (choisi == null) {
            if (state.medicaments.isEmpty() && !state.loading && state.error == null)
                Text("Aucun résultat. Essayez le nom de la molécule.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            LazyColumn {
                items(state.medicaments, key = { it.id }) { m ->
                    Column(Modifier.fillMaxWidth().clickable { viewModel.selectMedicament(m) }.padding(vertical = 12.dp)) {
                        Text(m.nomCommercial, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(listOfNotNull(m.nomGenerique, m.forme, m.dosage).joinToString(", "),
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                }
            }
        } else when {
            state.loadingPharmacies -> LinearProgressIndicator(Modifier.fillMaxWidth(), color = GreenPharmacy)
            state.pharmacies.isEmpty() && state.error == null ->
                Text("Aucune pharmacie n’a ce médicament en stock.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            else -> {
                val sortedPharmacies = remember(state.pharmacies, nearMe, userLat, userLng) {
                    if (nearMe && userLat != null && userLng != null) {
                        state.pharmacies.sortedWith(
                            compareByDescending<PharmacieStockDto> {
                                it.statut in listOf("DE_GARDE", "CONFIRMEE_PHARMACIE", "CONFIRMEE_OUVERTE")
                            }.thenBy { p ->
                                if (p.latitude == 0.0 && p.longitude == 0.0) Double.MAX_VALUE
                                else stockDistanceKm(userLat!!, userLng!!, p.latitude, p.longitude)
                            }
                        )
                    } else state.pharmacies
                }
                LazyColumn {
                    items(sortedPharmacies, key = { it.pharmacieId }) { p ->
                        val distLabel = if (nearMe && userLat != null && userLng != null && (p.latitude != 0.0 || p.longitude != 0.0)) {
                            formatDistance(stockDistanceKm(userLat!!, userLng!!, p.latitude, p.longitude))
                        } else null
                        LignePharmacie(p, distLabel) { type -> viewModel.signaler(choisi.id, p.pharmacieId, type) }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }
    }

    state.signalementMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = viewModel::clearMessage,
            title = { Text("Signalement") },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = viewModel::clearMessage) { Text("OK") } }
        )
    }
}

private fun stockDistanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
    return 2 * r * asin(sqrt(a))
}

@Composable
private fun LignePharmacie(p: PharmacieStockDto, distance: String? = null, onSignaler: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.pharmacieNom, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(
                    buildString {
                        if (distance != null) append("$distance · ")
                        append("${p.ville}, ${p.gouvernorat}")
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }
            Text("${p.quantite} en stock", color = GreenPharmacy, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Row {
            TextButton(onClick = { onSignaler("DISPONIBLE") }) { Text("Confirmer", color = GreenPharmacy) }
            TextButton(onClick = { onSignaler("RUPTURE") }) { Text("Signaler une rupture", color = RedClosed) }
        }
    }
}