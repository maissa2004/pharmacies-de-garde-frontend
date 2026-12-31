package tn.pharmaciesdegarde.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import tn.pharmaciesdegarde.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tn.pharmaciesdegarde.data.remote.MedicamentDto
import tn.pharmaciesdegarde.data.remote.MouvementStockDto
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
    val context = LocalContext.current
    var showEntree by remember { mutableStateOf(false) }
    var sortieTarget by remember { mutableStateOf<StockItemDto?>(null) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Stock, 1 = Historique

    val csvPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()?.let { bytes -> viewModel.importCsv(bytes) }
        }
    }
    val lowCount = remember(state.stock) { state.stock.count { it.quantite <= 5 } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                Modifier.fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f), MaterialTheme.colorScheme.surface)))
                    .statusBarsPadding()
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("ESPACE PHARMACIEN", color = GreenPharmacy, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Text(stringResource(R.string.mon_stock), color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    IconButton(onClick = { csvPicker.launch(arrayOf("text/*", "application/csv", "application/vnd.ms-excel")) }) {
                        Icon(Icons.Default.UploadFile, contentDescription = "Importer CSV", tint = PrimaryBlue)
                    }
                }
                TabRow(selectedTabIndex = selectedTab, containerColor = Color.Transparent) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(stringResource(R.string.stock_tab, state.stock.size)) })
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1; viewModel.loadMouvements() },
                        text = { Text(stringResource(R.string.historique_tab_count, state.mouvements.size)) }
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { viewModel.clearFormError(); showEntree = true },
                containerColor = PrimaryBlue,
                contentColor = Color.White,
                shape = RoundedCornerShape(18.dp),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.stock_entree), fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            if (selectedTab == 0 && lowCount > 0) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFDECEC), RoundedCornerShape(12.dp))
                        .border(1.dp, RedClosed.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = RedClosed, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.stock_faible_alerte, lowCount),
                        color = RedClosed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
            PullToRefreshBox(
                isRefreshing = state.loading,
                onRefresh = { if (selectedTab == 1) viewModel.loadMouvements() else viewModel.loadStock() },
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                if (selectedTab == 1) {
                    if (state.mouvements.isEmpty()) {
                        Text("Aucun mouvement enregistré", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 88.dp)
                        ) {
                            items(state.mouvements, key = { it.id }) { mv ->
                                MouvementCard(mv)
                            }
                        }
                    }
                } else when {
                    state.loading && state.stock.isEmpty() -> Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) { CircularProgressIndicator() }
                    state.error != null -> Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.error!!, color = RedClosed, fontSize = 13.sp)
                        TextButton(onClick = viewModel::loadStock) { Text("Réessayer") }
                    }
                    state.stock.isEmpty() -> Column(
                        Modifier.fillMaxWidth().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(Modifier.size(72.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Inventory, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(36.dp))
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("Stock vide", color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.height(8.dp))
                        Text("Ajoutez votre premier médicament via « Entrée ».", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    }
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        items(state.stock, key = { it.stockId }) { s ->
                            StockCard(s, onSortie = { sortieTarget = s })
                        }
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

    state.importResult?.let { res ->
        AlertDialog(
            onDismissRequest = viewModel::clearImportResult,
            title = { Text("Import CSV terminé") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text("${res.importes} médicament(s) mis à jour", color = GreenPharmacy, fontWeight = FontWeight.Bold)
                    res.erreurs.forEach { err ->
                        Spacer(Modifier.height(4.dp))
                        Text(err, color = RedClosed, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = { TextButton(onClick = viewModel::clearImportResult) { Text("OK") } }
        )
    }
}

@Composable
private fun MouvementCard(mv: MouvementStockDto) {
    val isEntree = mv.type == "ENTREE"
    val color = if (isEntree) GreenPharmacy else RedClosed
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(38.dp).background(color.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (isEntree) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(mv.nomCommercial, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(mv.date.take(16).replace('T', ' '), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
        Text(
            if (isEntree) "+${mv.quantite}" else "-${mv.quantite}",
            color = color,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun StockCard(s: StockItemDto, onSortie: () -> Unit) {
    val low = s.quantite <= 5
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
            .border(1.dp, if (low) RedClosed.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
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
            Text(s.nomCommercial, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text("${s.nomGenerique} · ${s.dosage ?: ""}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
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
        containerColor = MaterialTheme.colorScheme.surface,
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
                                    .border(1.dp, if (selected) PrimaryBlue else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                                    .clickable { selectedMed = m }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = selected, onClick = { selectedMed = m })
                                Column(Modifier.weight(1f)) {
                                    Text(m.nomCommercial, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("${m.nomGenerique} · ${m.dosage ?: ""}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                } else {
                    val m = selectedMed
                    if (m != null) {
                        Text("Médicament : ${m.nomCommercial}", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("${m.nomGenerique} · ${m.dosage ?: ""}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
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
                    Text("Stock disponible : $maxQuantite", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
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