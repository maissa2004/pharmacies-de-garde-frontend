@file:SuppressLint("NewApi")
package tn.pharmaciesdegarde.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tn.pharmaciesdegarde.R
import tn.pharmaciesdegarde.data.remote.GardeDto
import tn.pharmaciesdegarde.data.remote.TypeGarde
import tn.pharmaciesdegarde.ui.theme.*
import tn.pharmaciesdegarde.viewmodel.ALL_REGIONS
import tn.pharmaciesdegarde.viewmodel.DEFAULT_REGION
import tn.pharmaciesdegarde.viewmodel.GardesViewModel
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.ui.res.stringResource

private val HOME_HOUR = DateTimeFormatter.ofPattern("HH:mm")
private val HOME_DAY_HOUR = DateTimeFormatter.ofPattern("dd/MM HH:mm")
private enum class GardeFilter { ONGOING, LATER, ALL }

@Composable
private fun StatusChip(label: String, selected: Boolean, color: Color, onClick: () -> Unit) {
    Text(
        label,
        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
        fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) color else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
private fun untilText(fin: LocalDateTime, today: LocalDate): String = when (fin.toLocalDate()) {
    today -> stringResource(R.string.jusqu_a, fin.format(HOME_HOUR))
    today.plusDays(1) -> stringResource(R.string.jusqu_demain, fin.format(HOME_HOUR))
    else -> stringResource(R.string.jusqu_a, fin.format(HOME_DAY_HOUR))
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    nom: String,
    onPharmacieClick: (Long) -> Unit,
    onSeeAll: () -> Unit,
    onRechercheMedicamentClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onTabSelect: (UserTab) -> Unit,
    onFavorisClick: () -> Unit = {},
    viewModel: GardesViewModel = hiltViewModel(),

) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // recharge les gardes quand l'utilisateur revient sur l'accueil
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.loadGardes() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showRegions by rememberSaveable { mutableStateOf(false) }
    var showUrgence by remember { mutableStateOf(false) }
    var filter by rememberSaveable { mutableStateOf(GardeFilter.ONGOING) }
    var locating by remember { mutableStateOf(false) }
    var locationMessage by remember { mutableStateOf<String?>(null) }

    val loc = state.userLocation
    val nearMe = loc != null && state.gouvernorat == ALL_REGIONS
    val regionLabel = if (state.gouvernorat == ALL_REGIONS) stringResource(R.string.pres_de_moi) else nomRegion(state.gouvernorat)
    val msgIntrouvable = stringResource(R.string.position_introuvable)
    val msgAutoriser = stringResource(R.string.autoriser_position)
    fun locate() {
        scope.launch {
            locating = true
            locationMessage = null
            val found = fetchLocation(context)
            locating = false
            if (found == null) {
                locationMessage = msgIntrouvable
            } else {
                viewModel.setUserLocation(found.latitude, found.longitude)
                viewModel.selectRegion(ALL_REGIONS)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.any { it }) locate()
        else locationMessage = msgAutoriser
    }

    fun onNearMeClick() {
        when {
            nearMe -> {
                viewModel.clearUserLocation()
                viewModel.selectRegion(DEFAULT_REGION)
            }
            hasLocationPermission(context) -> locate()
            else -> permissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    val now by produceState(LocalDateTime.now()) {
        while (true) { delay(60_000); value = LocalDateTime.now() }
    }

    val open = remember(state.gardes, now, loc) {
        val list = state.gardes.filter { it.isOngoing(now) }
        if (loc != null) list.sortedBy { it.distanceKm(loc) } else list.sortedBy { it.pharmacie.nom }
    }
    val todayGardes = remember(state.gardes, now) {
        val endOfDay = now.toLocalDate().plusDays(1).atStartOfDay()
        state.gardes.filter { it.debut().isBefore(endOfDay) && it.fin().isAfter(now) }
    }
    val later = remember(todayGardes, now, loc) {
        val list = todayGardes.filter { !it.isOngoing(now) }
        if (loc != null) list.sortedBy { it.distanceKm(loc) } else list.sortedBy { it.debut() }
    }
    val filtered = when (filter) {
        GardeFilter.ONGOING -> open
        GardeFilter.LATER -> later
        GardeFilter.ALL -> if (loc != null) (open + later).sortedBy { it.distanceKm(loc) } else open + later
    }
    val mapGardes = remember(open, later) { open + later }
    val focusIds = remember(filtered) { filtered.map { it.pharmacie.id }.toSet() }

    val isDark = LocalIsDarkTheme.current
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                Modifier.fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                if (isDark) Color(0xFF0E291A) else GreenSoft,
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
                    .statusBarsPadding()
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_pharmacie),
                        contentDescription = "Logo",
                        modifier = Modifier.size(40.dp).clip(CircleShape)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        if (nom.isBlank()) stringResource(R.string.bonsoir) else stringResource(R.string.bonsoir_nom, nom),
                                color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(RedClosed)
                            .clickable { showUrgence = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Call,
                            contentDescription = stringResource(R.string.urgence_btn),
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            stringResource(R.string.urgence_btn),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    NotificationBellButton(onClick = onNotificationsClick)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = { UserBottomBar(UserTab.ACCUEIL, onTabSelect) }

    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.loading,
            onRefresh = { viewModel.loadGardes() },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

            // Carte Rechercher un médicament
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(PrimaryBlueSoft, RoundedCornerShape(16.dp))
                        .clickable(onClick = onRechercheMedicamentClick)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(40.dp).background(PrimaryBlue, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Medication, contentDescription = null, tint = Color.White)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.rechercher_medicament), color = PrimaryBlue, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.trouver_proche), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = PrimaryBlue)
                }
            }

            // Contrôles : région + près de moi
            item {
                Column {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(PrimaryBlueSoft)
                                .clickable { showRegions = true }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null,
                                tint = PrimaryBlue, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                regionLabel, color = PrimaryBlue, fontSize = 12.sp,
                                fontWeight = FontWeight.Bold, maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Changer de région",
                                tint = PrimaryBlue, modifier = Modifier.size(18.dp))
                        }

                        Row(
                            Modifier
                                .height(40.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (nearMe) GreenPharmacy else Color.White)
                                .border(1.dp, if (nearMe) GreenPharmacy else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                                .clickable(enabled = !locating) { onNearMeClick() }
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (locating) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.MyLocation, contentDescription = null,
                                    tint = if (nearMe) Color.White else PrimaryBlue,
                                    modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(if (nearMe) R.string.actif else R.string.pres_de_moi),
                                color = if (nearMe) Color.White else PrimaryBlue,
                                fontSize = 12.sp, fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    locationMessage?.let {
                        Text(it, color = RedClosed, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusChip(stringResource(R.string.en_cours, open.size), filter == GardeFilter.ONGOING, GreenPharmacy) {
                        filter = GardeFilter.ONGOING
                    }
                    StatusChip(stringResource(R.string.plus_tard, later.size), filter == GardeFilter.LATER, Color(0xFFF59E0B)) {
                        filter = GardeFilter.LATER
                    }
                    StatusChip(stringResource(R.string.toutes), filter == GardeFilter.ALL, PrimaryBlue) {
                        filter = GardeFilter.ALL
                    }
                }
            }

            item {
                GardesMap(
                    gardes = mapGardes,
                    focusIds = focusIds,                    now = now,
                    userLocation = loc,
                    onPharmacieClick = onPharmacieClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                )
            }

            when {
                state.loading -> item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                state.error != null -> item {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(state.error!!, color = RedClosed, fontSize = 13.sp)
                        TextButton(onClick = viewModel::loadGardes) { Text(stringResource(R.string.reessayer)) }
                    }
                }   // ← cette accolade manquait
                else -> {
                    if (state.isOffline) {
                        item {
                            OfflineBanner(
                                cachedAt = state.cachedAt,
                                onRetry = viewModel::loadGardes
                            )
                        }
                    }
                    if (filtered.isEmpty()) item {
                        Text(
                            stringResource(when (filter) {
                                GardeFilter.ONGOING -> R.string.vide_en_cours
                                GardeFilter.LATER -> R.string.vide_plus_tard
                                GardeFilter.ALL -> R.string.vide_toutes
                            }),
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else items(filtered, key = { it.id }) { g ->
                        OpenGardeCard(
                            g = g,
                            today = now.toLocalDate(),
                            ongoing = g.isOngoing(now),
                            distance = loc?.let { formatDistance(g.distanceKm(it)) },
                            onClick = { onPharmacieClick(g.pharmacie.id) },
                            onDirections = { openInMaps(context, g.pharmacie) }
                        )
                    }
                }
            }

            item {
                TextButton(onClick = onSeeAll, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(R.string.voir_toutes),
                        color = PrimaryBlue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        }
    }

    if (showRegions) {
        RegionSheet(
            selected = state.gouvernorat,
            onSelect = { viewModel.selectRegion(it); showRegions = false },
            onDismiss = { showRegions = false }
        )
    }

    if (showUrgence) {
        val nearestOpen = open.firstOrNull()
        ModalBottomSheet(
            onDismissRequest = { showUrgence = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .background(RedClosed.copy(alpha = 0.14f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.LocalHospital, contentDescription = null, tint = RedClosed)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        stringResource(R.string.urgence_titre),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Text(
                    stringResource(R.string.urgence_pharmacie_proche),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                if (nearestOpen != null) {
                    val dist = loc?.let { formatDistance(nearestOpen.distanceKm(it)) }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(GreenSoft)
                            .border(1.dp, GreenPharmacy.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                            .clickable {
                                showUrgence = false
                                dial(context, nearestOpen.pharmacie.telephone)
                            }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                nearestOpen.pharmacie.nom,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                buildString {
                                    if (dist != null) append("$dist · ")
                                    append(nearestOpen.pharmacie.telephone)
                                },
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                        Box(
                            Modifier
                                .size(40.dp)
                                .background(GreenPharmacy, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                } else {
                    Text(
                        stringResource(R.string.urgence_aucune_pharmacie),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                }

                Text(
                    stringResource(R.string.urgence_numeros_tunisie),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                listOf(
                    Triple("190", stringResource(R.string.urgence_samu), RedClosed),
                    Triple("197", stringResource(R.string.urgence_police), PrimaryBlue),
                    Triple("198", stringResource(R.string.urgence_protection), Color(0xFFD97706))
                ).forEach { (num, label, color) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(color.copy(alpha = 0.1f))
                            .border(1.dp, color.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                            .clickable { dial(context, num) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(num, color = color, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.width(12.dp))
                        Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Icon(Icons.Default.Call, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun OpenGardeCard(
    g: GardeDto,
    today: LocalDate,
    ongoing: Boolean,
    distance: String?,
    onClick: () -> Unit,
    onDirections: () -> Unit
) {
    val type = TypeGarde.from(g.type)
    val shape = RoundedCornerShape(18.dp)

    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, shape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).background(PrimaryBlueSoft, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Default.LocalPharmacy, contentDescription = null, tint = PrimaryBlue) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                if (ongoing || g.pharmacie.statut in listOf("SIGNALEE_FERMEE", "CONFIRMEE_PHARMACIE", "CONFIRMEE_OUVERTE","CONFIRMEE_FERMEE")) {
                    StatutBadge(g.pharmacie.statut)
                } else {
                    Text(
                        stringResource(R.string.a_partir_de, g.debut().format(HOME_HOUR)),
                        color = Color(0xFFB7791F), fontSize = 9.sp, fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(g.pharmacie.nom, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.LocationOn, contentDescription = null,
                        tint = if (distance != null) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        buildString {
                            if (distance != null) append("$distance · ")
                            append("${g.pharmacie.adresse} · ${g.pharmacie.ville}")
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp
                    )
                }
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Voir la fiche", tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Schedule, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "${type.libelle()} · ${untilText(g.fin(), today)}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp
                )
            }
            Row(
                Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onDirections).padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.itineraire), color = PrimaryBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
                    tint = PrimaryBlue, modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}