package tn.pharmaciesdegarde.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tn.pharmaciesdegarde.data.remote.MedicamentDto
import tn.pharmaciesdegarde.data.remote.PharmacieStockDto
import tn.pharmaciesdegarde.ui.theme.*
import tn.pharmaciesdegarde.viewmodel.RechercheMedicamentViewModel

@Composable
fun RechercheMedicamentScreen(
    onBack: () -> Unit,
    viewModel: RechercheMedicamentViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }

    Scaffold(
        containerColor = BackgroundLight,
        topBar = {
            // ✅ Header avec dégradé vert (comme PharmacienHomeScreen)
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(GreenSoft, Color.White)))
                    .statusBarsPadding()
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        if (state.selectedMedicament != null) viewModel.clearSelection()
                        else onBack()
                    }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Retour",
                            tint = GreenPharmacy
                        )
                    }
                    Column {
                        Text(
                            "ESPACE PHARMACIEN",
                            color = GreenPharmacy,
                            fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
                        )
                        Text(
                            state.selectedMedicament?.nomCommercial ?: "Médicament",
                            color = TextInk, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                HorizontalDivider(color = Color(0xFFE5EAF2))
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            if (state.selectedMedicament == null) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Nom commercial ou générique") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Effacer")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.search(query.ifBlank { null }) },
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Rechercher", fontWeight = FontWeight.Bold) }

                Spacer(Modifier.height(12.dp))

                when {
                    state.loading -> Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) { CircularProgressIndicator() }
                    state.error != null -> Text(state.error!!, color = RedClosed, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
                    state.medicaments.isEmpty() -> Text("Aucun médicament trouvé", color = TextMuted, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
                    else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.medicaments, key = { it.id }) { m ->
                            MedicamentCard(m, onClick = { viewModel.selectMedicament(m) })
                        }
                    }
                }
            } else {
                val m = state.selectedMedicament!!
                Column(
                    Modifier.fillMaxWidth()
                        .background(Color.White, RoundedCornerShape(20.dp))
                        .border(1.dp, GreenPharmacy.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Text(m.nomCommercial, color = TextInk, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text("${m.nomGenerique} · ${m.forme ?: ""} · ${m.dosage ?: ""}", color = TextMuted, fontSize = 12.sp)
                }
                Spacer(Modifier.height(12.dp))
                Text("Pharmacies disponibles", color = TextInk, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(8.dp))

                when {
                    state.loadingPharmacies -> Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) { CircularProgressIndicator() }
                    state.pharmacies.isEmpty() -> Text("Aucune pharmacie n'a ce médicament en stock", color = TextMuted, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
                    else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.pharmacies, key = { it.pharmacieId }) { p ->
                            PharmacieStockCard(p, onSignaler = { type ->
                                viewModel.signaler(m.id, p.pharmacieId, type)
                            })
                        }
                    }
                }
            }
        }
    }

    state.signalementMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { viewModel.clearMessage() },
            title = { Text("Signalement") },
            text = { Text(msg) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearMessage() }) { Text("OK") }
            }
        )
    }
}

@Composable
private fun MedicamentCard(m: MedicamentDto, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .background(Color.White, RoundedCornerShape(14.dp))
            .border(1.dp, Color(0xFFE5EAF2), RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(40.dp).background(PrimaryBlueSoft, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Medication, contentDescription = null, tint = PrimaryBlue)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(m.nomCommercial, color = TextInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text("${m.nomGenerique} · ${m.dosage ?: ""}", color = TextMuted, fontSize = 11.sp)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextMuted)
    }
}

@Composable
private fun PharmacieStockCard(p: PharmacieStockDto, onSignaler: (String) -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .background(Color.White, RoundedCornerShape(14.dp))
            .border(1.dp, Color(0xFFE5EAF2), RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).background(GreenSoft, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.LocalPharmacy, contentDescription = null, tint = GreenPharmacy)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(p.pharmacieNom, color = TextInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("${p.ville} · ${p.gouvernorat}", color = TextMuted, fontSize = 11.sp)
            }
            Text(
                "${p.quantite} dispo",
                color = GreenPharmacy, fontSize = 12.sp, fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onSignaler("DISPONIBLE") },
                modifier = Modifier.weight(1f).height(36.dp),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Text("✓ Disponible", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = GreenPharmacy)
            }
            OutlinedButton(
                onClick = { onSignaler("RUPTURE") },
                modifier = Modifier.weight(1f).height(36.dp),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Text("✗ Rupture", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = RedClosed)
            }
        }
    }
}