@file:android.annotation.SuppressLint("NewApi")
package tn.pharmaciesdegarde.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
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
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tn.pharmaciesdegarde.R
import tn.pharmaciesdegarde.data.remote.ApiService
import tn.pharmaciesdegarde.data.repository.GardeRepository
import tn.pharmaciesdegarde.data.repository.PharmacieRepository
import tn.pharmaciesdegarde.data.repository.PharmacienRepository
import tn.pharmaciesdegarde.ui.theme.*

data class AdminDashboardUi(
    val loading: Boolean = true,
    val pharmaciesCount: Int = 0,
    val gardesActivesCount: Int = 0,
    val demandesCount: Int = 0,
    val signalementsCount: Int = 0,
    val erreursCount: Int = 0
)

@HiltViewModel
class AdminDashboardViewModel @Inject constructor(
    private val pharmacieRepo: PharmacieRepository,
    private val gardeRepo: GardeRepository,
    private val pharmacienRepo: PharmacienRepository,
    private val api: ApiService
) : ViewModel() {
    private val _state = MutableStateFlow(AdminDashboardUi())
    val state: StateFlow<AdminDashboardUi> = _state

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val now = LocalDateTime.now()

            val pharmacies = pharmacieRepo.list().getOrNull()
                ?: pharmacieRepo.listCached()?.items
                ?: emptyList()

            val gardes = gardeRepo.list(null).getOrNull()
                ?: gardeRepo.listCached(null)?.items
                ?: emptyList()
            val actives = gardes.count { g ->
                val d = runCatching { LocalDateTime.parse(g.dateDebut) }.getOrNull()
                val f = runCatching { LocalDateTime.parse(g.dateFin) }.getOrNull()
                d != null && f != null && !d.isAfter(now) && !f.isBefore(now)
            }

            val demandes = pharmacienRepo.enAttente().getOrNull()?.size ?: 0
            val signalements = runCatching {
                api.getSignalements().count { !it.invalide && !it.confirme }
            }.getOrDefault(0)
            val erreurs = runCatching { api.getErreurs().size }.getOrDefault(0)

            _state.value = AdminDashboardUi(
                loading = false,
                pharmaciesCount = pharmacies.size,
                gardesActivesCount = actives,
                demandesCount = demandes,
                signalementsCount = signalements,
                erreursCount = erreurs
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CentreControleScreen(
    onPharmaciesClick: () -> Unit = {},
    onAddPharmacieClick: () -> Unit = onPharmaciesClick,
    onGardesClick: () -> Unit = {},
    onAddGardeClick: () -> Unit = onGardesClick,
    onDemandesClick: () -> Unit = {},
    onModerationClick: () -> Unit = {},
    onErreursClick: () -> Unit = {},
    onAdministration: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onProfil: () -> Unit = {},
    onLogout: () -> Unit = {},
    viewModel: AdminDashboardViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showAddSheet by remember { mutableStateOf(false) }
    val isDark = LocalIsDarkTheme.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.load()
    }

    val totalPending = state.demandesCount + state.signalementsCount + state.erreursCount

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AdminHeader(title = "Centre de contrôle") {
                IconButton(onClick = onNotificationsClick) {
                    Icon(
                        Icons.Default.Notifications,
                        contentDescription = stringResource(R.string.notifications),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(PrimaryBlue)
                        .clickable { onProfil() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("AD", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(3.dp)
                            .size(9.dp)
                            .background(Color(0xFF22C55E), CircleShape)
                    )
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = PrimaryBlue,
                contentColor = Color.White,
                shape = RoundedCornerShape(18.dp),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Ajouter", fontWeight = FontWeight.Bold) }
            )
        },
        bottomBar = {
            AdminBottomBar(
                selected = AdminTab.ACCUEIL,
                onAdministration = onAdministration,
                onProfil = onProfil
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // KPI Row (3 indicateurs clés, même hauteur)
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard(
                    label = stringResource(R.string.kpi_pharmacies),
                    value = if (state.loading) "—" else "${state.pharmaciesCount}",
                    icon = Icons.Default.LocalPharmacy,
                    accent = PrimaryBlue,
                    onClick = onPharmaciesClick,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                KpiCard(
                    label = stringResource(R.string.kpi_gardes_jour),
                    value = if (state.loading) "—" else "${state.gardesActivesCount}",
                    icon = Icons.Default.EventAvailable,
                    accent = GreenPharmacy,
                    onClick = onGardesClick,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                KpiCard(
                    label = stringResource(R.string.kpi_demandes),
                    value = if (state.loading) "—" else "${state.demandesCount}",
                    icon = Icons.Default.PersonAdd,
                    accent = if (state.demandesCount > 0) Color(0xFFD97706) else TextMuted,
                    onClick = onDemandesClick,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }

            // Section « À traiter »
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    stringResource(R.string.section_a_traiter),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                if (totalPending > 0) {
                    Text(
                        "$totalPending",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .background(RedClosed, CircleShape)
                            .padding(horizontal = 9.dp, vertical = 2.dp)
                    )
                }
            }

            if (!state.loading && totalPending == 0) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isDark) Color(0xFF0E291A) else GreenSoft)
                        .border(1.dp, GreenPharmacy.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(40.dp).background(GreenPharmacy.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = GreenPharmacy)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            stringResource(R.string.tout_est_a_jour),
                            color = GreenPharmacy,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            stringResource(R.string.aucune_tache_attente),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionBadgeCard(
                        icon = Icons.Default.PersonAdd,
                        title = "Demandes pharmaciens",
                        subtitle = "Valider ou refuser les inscriptions",
                        count = state.demandesCount,
                        badgeColor = Color(0xFFD97706),
                        onClick = onDemandesClick
                    )
                    ActionBadgeCard(
                        icon = Icons.Default.Warning,
                        title = "Signalements",
                        subtitle = "Vérifier les signalements suspects",
                        count = state.signalementsCount,
                        badgeColor = RedClosed,
                        onClick = onModerationClick
                    )
                    ActionBadgeCard(
                        icon = Icons.Default.EditNote,
                        title = "Erreurs sur les fiches",
                        subtitle = "Corriger les informations",
                        count = state.erreursCount,
                        badgeColor = Color(0xFFEA580C),
                        onClick = onErreursClick
                    )
                }
            }

            // Section « Gestion rapide »
            Text(
                stringResource(R.string.section_gestion),
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickTile(
                    icon = Icons.Default.LocalPharmacy,
                    label = stringResource(R.string.gerer_pharmacies),
                    accent = PrimaryBlue,
                    onClick = onPharmaciesClick,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                QuickTile(
                    icon = Icons.Default.CalendarMonth,
                    label = stringResource(R.string.gerer_gardes),
                    accent = GreenPharmacy,
                    onClick = onGardesClick,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }

            // Espace pour ne pas masquer la dernière carte sous le FAB
            Spacer(Modifier.height(72.dp))
        }
    }

    if (showAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    stringResource(R.string.actions_rapides),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                ServiceCard(
                    icon = Icons.Default.LocalPharmacy,
                    title = "Ajouter une pharmacie",
                    subtitle = "Créer un nouvel établissement",
                    onClick = { showAddSheet = false; onAddPharmacieClick() }
                )
                ServiceCard(
                    icon = Icons.Default.CalendarToday,
                    title = "Ajouter une garde",
                    subtitle = "Planifier une nouvelle garde",
                    onClick = { showAddSheet = false; onAddGardeClick() }
                )
            }
        }
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            Modifier
                .size(34.dp)
                .background(accent.copy(alpha = 0.14f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Text(
            value,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun ActionBadgeCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    count: Int,
    badgeColor: Color,
    onClick: () -> Unit
) {
    val active = count > 0
    val accent = if (active) badgeColor else PrimaryBlue
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                if (active) badgeColor.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline,
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(44.dp)
                .background(accent.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }
        if (active) {
            Text(
                "$count",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(badgeColor, CircleShape)
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.14f),
                        accent.copy(alpha = 0.05f)
                    )
                )
            )
            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        Text(
            label,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
internal fun ServiceCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).background(PrimaryBlue.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) { Icon(icon, contentDescription = null, tint = PrimaryBlue) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
