package tn.pharmaciesdegarde.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import tn.pharmaciesdegarde.data.remote.ApiService
import tn.pharmaciesdegarde.ui.theme.*

@Serializable
data class RegionCountDto(val region: String, val count: Int)

@Serializable
data class AdminStatsDto(
    val totalPharmacies: Int = 0,
    val totalGardes: Int = 0,
    val pharmaciensActifs: Int = 0,
    val signalementsTotal: Int = 0,
    val signalementsConfirmes: Int = 0,
    val signalementsInvalides: Int = 0,
    val gardesParRegion: List<RegionCountDto> = emptyList()
)

@Serializable
data class AuditLogDto(
    val id: Long,
    val acteurEmail: String,
    val action: String,
    val details: String,
    val date: String
)

data class AdminReportsUi(
    val loading: Boolean = true,
    val stats: AdminStatsDto? = null,
    val audit: List<AuditLogDto> = emptyList(),
    val error: String? = null
)

@HiltViewModel
class AdminReportsViewModel @Inject constructor(private val api: ApiService) : ViewModel() {
    private val _state = MutableStateFlow(AdminReportsUi())
    val state: StateFlow<AdminReportsUi> = _state

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val stats = runCatching { api.getAdminStats() }.getOrNull()
            val audit = runCatching { api.getAdminAudit() }.getOrDefault(emptyList())
            _state.value = AdminReportsUi(
                loading = false,
                stats = stats,
                audit = audit,
                error = if (stats == null) "Impossible de charger les rapports" else null
            )
        }
    }

    fun exportCsv(type: String, onReady: (String, String) -> Unit) {
        viewModelScope.launch {
            runCatching {
                val body = if (type == "gardes") api.exportGardesCsv() else api.exportPharmaciesCsv()
                body.string()
            }.onSuccess { csv ->
                val title = if (type == "gardes") "gardes.csv" else "pharmacies.csv"
                onReady(title, csv)
            }
        }
    }
}

@Composable
fun AdminReportsScreen(
    onBack: () -> Unit,
    viewModel: AdminReportsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) } // 0 = Statistiques, 1 = Journal d'audit

    fun shareCsv(title: String, csv: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        context.startActivity(Intent.createChooser(intent, "Exporter $title"))
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AdminHeader(title = stringResource(R.string.rapports_audit), onBack = onBack) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.surface) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.statistiques)) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("${stringResource(R.string.historique_tab)} (${state.audit.size})") })
            }

            if (state.loading) {
                Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            } else if (tab == 0) {
                val s = state.stats
                if (s == null) {
                    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.error ?: "Erreur", color = RedClosed)
                        TextButton(onClick = viewModel::load) { Text("Réessayer") }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatBox(stringResource(R.string.pharmacies_titre), "${s.totalPharmacies}", PrimaryBlue, Modifier.weight(1f))
                                StatBox(stringResource(R.string.gardes_stat), "${s.totalGardes}", GreenPharmacy, Modifier.weight(1f))
                                StatBox(stringResource(R.string.pharmaciens_stat), "${s.pharmaciensActifs}", Color(0xFF7C3AED), Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatBox(stringResource(R.string.signalements_titre), "${s.signalementsTotal}", Color(0xFFD97706), Modifier.weight(1f))
                                StatBox(stringResource(R.string.confirmes_stat), "${s.signalementsConfirmes}", GreenPharmacy, Modifier.weight(1f))
                                StatBox(stringResource(R.string.invalides_stat), "${s.signalementsInvalides}", RedClosed, Modifier.weight(1f))
                            }
                        }
                        item {
                            Text(
                                stringResource(R.string.repartition_gouvernorat),
                                color = MaterialTheme.colorScheme.onBackground,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        val maxCount = (s.gardesParRegion.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
                        items(s.gardesParRegion) { r ->
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(r.region, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("${r.count}", color = PrimaryBlue, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                }
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { r.count.toFloat() / maxCount.toFloat() },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                    color = PrimaryBlue,
                                    trackColor = PrimaryBlueSoft
                                )
                            }
                        }
                        item {
                            Text(
                                stringResource(R.string.export_csv),
                                color = MaterialTheme.colorScheme.onBackground,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { viewModel.exportCsv("gardes", ::shareCsv) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.gardes_csv), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.exportCsv("pharmacies", ::shareCsv) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.pharmacies_csv), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            } else {
                if (state.audit.isEmpty()) {
                    Box(Modifier.fillMaxSize(), Alignment.Center) {
                        Text("Aucune action enregistrée", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.audit, key = { it.id }) { log ->
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                                    .padding(12.dp)
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(log.action, color = PrimaryBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text(log.date.take(16).replace('T', ' '), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(log.details, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                                Text(log.acteurEmail, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = color, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, maxLines = 1)
    }
}
