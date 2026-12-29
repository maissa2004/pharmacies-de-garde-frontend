package tn.pharmaciesdegarde.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import tn.pharmaciesdegarde.data.remote.PharmacieStockDto
import tn.pharmaciesdegarde.ui.theme.*
import tn.pharmaciesdegarde.viewmodel.RechercheMedicamentViewModel

// La gélule : moitié bleue pour chercher, contour qui glisse vers le vert
@Composable
private fun Gelule(modifier: Modifier, contenu: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().height(48.dp).clip(CircleShape).background(Color.White)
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
        Text("Rechercher un médicament", color = TextMuted, fontSize = 14.sp)
    }
}

@Composable
fun RechercheMedicamentScreen(
    onBack: () -> Unit,
    viewModel: RechercheMedicamentViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val choisi = state.selectedMedicament
    val focus = remember { FocusRequester() }

    // résultats pendant la frappe, sans bouton
    LaunchedEffect(query) {
        delay(300)
        viewModel.search(query.trim().ifBlank { null })
    }
    LaunchedEffect(Unit) { if (choisi == null) focus.requestFocus() }

    Column(Modifier.fillMaxSize().background(BackgroundLight).statusBarsPadding().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (choisi != null) viewModel.clearSelection() else onBack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour", tint = TextInk)
            }
            Text(choisi?.nomCommercial ?: "Médicaments", color = TextInk,
                fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }

        if (choisi == null) {
            Gelule(Modifier) {
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = TextInk, fontSize = 15.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier.weight(1f).focusRequester(focus),
                    decorationBox = { champ ->
                        if (query.isEmpty()) Text("Nom ou molécule", color = TextMuted, fontSize = 15.sp)
                        champ()
                    }
                )
                if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                    Icon(Icons.Default.Close, contentDescription = "Effacer", tint = TextMuted)
                }
            }
            // fine ligne de chargement : la liste ne saute pas à chaque lettre
            Box(Modifier.fillMaxWidth().height(12.dp).padding(horizontal = 24.dp), Alignment.Center) {
                if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp), color = GreenPharmacy)
            }
        } else {
            Text("${choisi.nomGenerique} · ${choisi.dosage.orEmpty()}", color = TextMuted,
                fontSize = 13.sp, modifier = Modifier.padding(bottom = 12.dp))

            val active = choisi.id in state.alertes
            OutlinedButton(
                onClick = { viewModel.toggleAlerte(choisi.id) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (active) "Désactiver l'alerte" else "🔔 M'alerter")
            }
            state.alerteError?.let { Text(it, color = RedClosed, fontSize = 12.sp) }
            Spacer(Modifier.height(8.dp))
        }

        state.error?.let { Text(it, color = RedClosed, fontSize = 13.sp) }

        if (choisi == null) {
            if (state.medicaments.isEmpty() && !state.loading && state.error == null)
                Text("Aucun résultat. Essayez le nom de la molécule.", color = TextMuted, fontSize = 13.sp)
            LazyColumn {
                items(state.medicaments, key = { it.id }) { m ->
                    Column(Modifier.fillMaxWidth().clickable { viewModel.selectMedicament(m) }.padding(vertical = 12.dp)) {
                        Text(m.nomCommercial, color = TextInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(listOfNotNull(m.nomGenerique, m.forme, m.dosage).joinToString(", "),
                            color = TextMuted, fontSize = 12.sp)
                    }
                    HorizontalDivider(color = BorderLine)
                }
            }
        } else when {
            state.loadingPharmacies -> LinearProgressIndicator(Modifier.fillMaxWidth(), color = GreenPharmacy)
            state.pharmacies.isEmpty() && state.error == null ->
                Text("Aucune pharmacie n’a ce médicament en stock.", color = TextMuted, fontSize = 13.sp)
            else -> LazyColumn {
                items(state.pharmacies, key = { it.pharmacieId }) { p ->
                    LignePharmacie(p) { type -> viewModel.signaler(choisi.id, p.pharmacieId, type) }
                    HorizontalDivider(color = BorderLine)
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

@Composable
private fun LignePharmacie(p: PharmacieStockDto, onSignaler: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.pharmacieNom, color = TextInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("${p.ville}, ${p.gouvernorat}", color = TextMuted, fontSize = 12.sp)
            }
            Text("${p.quantite} en stock", color = GreenPharmacy, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Row {
            TextButton(onClick = { onSignaler("DISPONIBLE") }) { Text("Confirmer", color = GreenPharmacy) }
            TextButton(onClick = { onSignaler("RUPTURE") }) { Text("Signaler une rupture", color = RedClosed) }
        }
    }
}