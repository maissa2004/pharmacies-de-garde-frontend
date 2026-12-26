package tn.pharmaciesdegarde.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tn.pharmaciesdegarde.data.remote.MedicamentDto
import tn.pharmaciesdegarde.data.remote.StockItemDto
import tn.pharmaciesdegarde.ui.theme.*
import tn.pharmaciesdegarde.viewmodel.StockViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockScreen(
    onBack: () -> Unit,
    viewModel: StockViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showEntree by remember { mutableStateOf(false) }
    var showSortie by remember { mutableStateOf(false) }
    var sortieTarget by remember { mutableStateOf<StockItemDto?>(null) }

    Scaffold(
        containerColor = BackgroundLight,
        topBar = {
            Column(
                Modifier.fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(GreenSoft, Color.White)))
                    .statusBarsPadding()
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour", tint = TextInk)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("ESPACE PHARMACIEN", color = GreenPharmacy, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Text("Mon stock", color = TextInk, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Button(
                        onClick = { viewModel.clearFormError(); showEntree = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Entrée", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                HorizontalDivider(color = Color(0xFFE5EAF2))
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            when {
                state.loading -> Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) { CircularProgressIndicator() }
                state.error != null -> Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(state.error!!, color = RedClosed, fontSize = 13.sp)
                    TextButton(onClick = viewModel::loadStock) { Text("Réessayer") }
                }
                state.stock.isEmpty() -> Column(
                    Modifier.fillMaxWidth().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.size(72.dp).background(Color(0xFFF1F5F9), RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Inventory, contentDescription = null, tint = TextMuted, modifier = Modifier.size(36.dp))
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("Stock vide", color = TextInk, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(8.dp))
                    Text("Ajoutez votre premier médicament via « Entrée ».", color = TextMuted, fontSize = 13.sp)
                }
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.stock, key = { it.stockId }) { s ->
                        StockCard(s, onSortie = { sortieTarget = s })
                    }
                }
            }
        }
    }

    // Dialog Entrée
    if (showEntree) {
        StockForm(
            title = "Nouvelle entrée",
            medicaments = state.medicaments,
            saving = state.saving,
            error = state.formError,
            onDismiss = { showEntree = false },
            onSubmit = { medId, qte ->
                viewModel.entree(medId, qte) { showEntree = false }
            }
        )
    }

    // Dialog Sortie (médicament déjà sélectionné)
    sortieTarget?.let { s ->
        StockForm(
            title = "Sortie de stock",
            medicaments = state.medicaments,
            initialMedicamentId = s.medicamentId,
            maxQuantite = s.quantite,
            saving = state.saving,
            error = state.formError,
            onDismiss = { sortieTarget = null },
            onSubmit = { medId, qte ->
                viewModel.sortie(medId, qte) { sortieTarget = null }
            }
        )
    }
}

@Composable
private fun StockCard(s: StockItemDto, onSortie: () -> Unit) {
    val low = s.quantite <= 5
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(16.dp))
            .border(1.dp, if (low) RedClosed.copy(alpha = 0.3f) else Color(0xFFE5EAF2), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).background(
                if (low) Color(0xFFFDECEC) else PrimaryBlueSoft, RoundedCornerShape(12.dp)
            ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Inventory, contentDescription = null,
                tint = if (low) RedClosed else PrimaryBlue
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(s.nomCommercial, color = TextInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text("${s.nomGenerique} · ${s.dosage ?: ""}", color = TextMuted, fontSize = 11.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                "Quantité : ${s.quantite}",
                color = if (low) RedClosed else GreenPharmacy,
                fontSize = 12.sp, fontWeight = FontWeight.Bold
            )
        }
        OutlinedButton(
            onClick = onSortie,
            modifier = Modifier.height(36.dp),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp)
        ) {
            Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("Sortie", fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StockForm(
    title: String,
    medicaments: List<MedicamentDto>,
    initialMedicamentId: Long? = null,
    maxQuantite: Int? = null,
    saving: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSubmit: (Long, Int) -> Unit
) {
    var selectedMed by remember { mutableStateOf<MedicamentDto?>(medicaments.find { it.id == initialMedicamentId }) }
    var quantiteText by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(medicaments, searchQuery) {
        if (searchQuery.isBlank()) medicaments
        else medicaments.filter {
            it.nomCommercial.contains(searchQuery, true) || it.nomGenerique.contains(searchQuery, true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(20.dp),
        title = { Text(title, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (initialMedicamentId == null) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Rechercher un médicament") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Column(
                        Modifier.fillMaxWidth().heightIn(max = 180.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        filtered.forEach { m ->
                            val selected = selectedMed?.id == m.id
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .background(if (selected) PrimaryBlueSoft else Color(0xFFF5F8FC), RoundedCornerShape(10.dp))
                                    .border(1.dp, if (selected) PrimaryBlue else Color(0xFFE5EAF2), RoundedCornerShape(10.dp))
                                    .clickable { selectedMed = m }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = selected, onClick = { selectedMed = m })
                                Column(Modifier.weight(1f)) {
                                    Text(m.nomCommercial, color = TextInk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("${m.nomGenerique} · ${m.dosage ?: ""}", color = TextMuted, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                } else {
                    val m = selectedMed
                    if (m != null) {
                        Text("Médicament : ${m.nomCommercial}", color = TextInk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("${m.nomGenerique} · ${m.dosage ?: ""}", color = TextMuted, fontSize = 11.sp)
                    }
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = quantiteText,
                    onValueChange = { quantiteText = it.filter { c -> c.isDigit() } },
                    label = { Text("Quantité") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (maxQuantite != null) {
                    Text("Stock disponible : $maxQuantite", color = TextMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                }
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = RedClosed, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val q = quantiteText.toIntOrNull()
                    val m = selectedMed
                    if (m != null && q != null) onSubmit(m.id, q)
                },
                enabled = selectedMed != null && quantiteText.toIntOrNull() != null && !saving,
                shape = RoundedCornerShape(12.dp)
            ) {
                if (saving) CircularProgressIndicator(Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                else Text("Valider", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}