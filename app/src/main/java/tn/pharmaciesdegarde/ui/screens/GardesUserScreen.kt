@file:SuppressLint("NewApi")
package tn.pharmaciesdegarde.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import tn.pharmaciesdegarde.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import tn.pharmaciesdegarde.data.remote.GardeDto
import tn.pharmaciesdegarde.data.remote.TypeGarde
import tn.pharmaciesdegarde.ui.theme.*
import tn.pharmaciesdegarde.viewmodel.GardesViewModel
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.ui.graphics.vector.ImageVector
import java.util.Locale

private val USER_DAY_HOUR = DateTimeFormatter.ofPattern("dd/MM HH:mm")
private val USER_HOUR = DateTimeFormatter.ofPattern("HH:mm")
private val USER_SHORT_DATE = DateTimeFormatter.ofPattern("EEE d MMM", Locale.FRENCH)

// Non privées : la fiche pharmacie les réutilise
fun GardeDto.debut(): LocalDateTime = LocalDateTime.parse(dateDebut)
fun GardeDto.fin(): LocalDateTime = LocalDateTime.parse(dateFin)
fun GardeDto.isOngoing(now: LocalDateTime) = !debut().isAfter(now) && !fin().isBefore(now)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GardesUserScreen(
    onBack: () -> Unit,
    onPharmacieClick: (Long) -> Unit,
    viewModel: GardesViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showRegions by rememberSaveable { mutableStateOf(false) }
    var onlyOpen by rememberSaveable { mutableStateOf(true) }
    var selectedType by rememberSaveable { mutableStateOf<TypeGarde?>(null) }
    var showTypes by rememberSaveable { mutableStateOf(false) }
    var showDates by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current

    // Par défaut : les gardes d'aujourd'hui (une seule fois, pas à chaque rotation)
    var initialised by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!initialised) { viewModel.selectDate(LocalDate.now()); initialised = true }
    }

    // L'heure est rafraîchie chaque minute : le badge « maintenant » reste juste
    val now by produceState(LocalDateTime.now()) {
        while (true) { delay(60_000); value = LocalDateTime.now() }
    }
    val isToday = state.date == now.toLocalDate()
    val tomorrow = now.toLocalDate().plusDays(1)

    // Gardes qui couvrent la date choisie ; celles en cours d'abord, puis par heure de début
    val visible = remember(state.gardes, state.date, now, selectedType) {
        val d = state.date
        val list = if (d == null) state.gardes else {
            val start = d.atStartOfDay()
            val end = start.plusDays(1)
            state.gardes.filter { it.debut().isBefore(end) && it.fin().isAfter(start) }
        }
        list
            .filter { selectedType == null || TypeGarde.from(it.type) == selectedType }
            .sortedWith(compareByDescending<GardeDto> { it.isOngoing(now) }.thenBy { it.debut() })
    }
    val ongoingCount = visible.count { it.isOngoing(now) }

    // « Ouvertes maintenant » : uniquement les gardes en cours (seulement pour aujourd'hui)
    val shown = remember(visible, isToday, onlyOpen, now) {
        if (isToday && onlyOpen) visible.filter { it.isOngoing(now) } else visible
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour", tint = MaterialTheme.colorScheme.onSurface)
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.pharmacies_de_garde_titre),
                    color = MaterialTheme.colorScheme.onSurface, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(Modifier.height(12.dp))

// Barre de filtres compacte
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterButton(
                    label = state.gouvernorat,
                    icon = Icons.Default.LocationOn,
                    active = false,
                    onClick = { showRegions = true }
                )
                FilterButton(
                    label = when (state.date) {
                        null -> stringResource(R.string.toutes_dates)
                        now.toLocalDate() -> stringResource(R.string.aujourd_hui)
                        tomorrow -> stringResource(R.string.demain)
                        else -> state.date!!.format(USER_SHORT_DATE)
                    },
                    icon = Icons.Default.Event,
                    active = false,
                    onClick = { showDates = true }
                )
                FilterButton(
                    label = selectedType?.label ?: stringResource(R.string.tous_types),
                    icon = Icons.Default.FilterList,
                    active = selectedType != null,
                    onClick = { showTypes = true }
                )
                if (isToday) {
                    Text(
                        stringResource(R.string.ouvertes_maintenant),
                        color = if (onlyOpen) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (onlyOpen) GreenPharmacy else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onlyOpen = !onlyOpen }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            if (state.isOffline) {
                OfflineBanner(
                    cachedAt = state.cachedAt,
                    onRetry = viewModel::loadGardes
                )
                Spacer(Modifier.height(12.dp))
            }

            if (isToday && !state.loading && state.error == null) {
                val isDark = LocalIsDarkTheme.current
                Text(
                    if (ongoingCount > 0) stringResource(R.string.gardes_en_ce_moment, ongoingCount)
                    else stringResource(R.string.aucune_garde_en_ce_moment),
                    color = if (ongoingCount > 0) GreenPharmacy else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (ongoingCount > 0) {
                                if (isDark) GreenPharmacy.copy(alpha = 0.16f) else GreenSoft
                            } else MaterialTheme.colorScheme.surfaceVariant,
                            RoundedCornerShape(12.dp)
                        )
                        .padding(10.dp)
                )
                Spacer(Modifier.height(12.dp))
            }

            PullToRefreshBox(
                isRefreshing = state.loading,
                onRefresh = viewModel::loadGardes,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                when {
                    state.loading && shown.isEmpty() -> SkeletonCardList(count = 5)
                    state.error != null -> Column(
                        Modifier.fillMaxWidth().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(state.error!!, color = RedClosed, fontSize = 13.sp)
                        TextButton(onClick = viewModel::loadGardes) { Text("Réessayer") }
                    }
                    shown.isEmpty() -> Text(
                        buildString {
                            if (isToday && onlyOpen) append("Aucune pharmacie ouverte en ce moment")
                            else append("Aucune pharmacie de garde pour cette date")
                            append(" à ${state.gouvernorat}")
                            selectedType?.let { append(" (${it.label.lowercase()})") }
                            append(".")
                            if (isToday && onlyOpen) append(" Désactivez « Ouvertes maintenant » pour voir toutes les gardes du jour.")
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.padding(16.dp)
                    )
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(shown, key = { it.id }) { g ->
                            GardeUserCard(
                                g = g,
                                now = now,
                                onClick = { onPharmacieClick(g.pharmacie.id) },
                                onCall = { dial(context, g.pharmacie.telephone) },
                                onDirections = { openInMaps(context, g.pharmacie) }
                            )
                        }
                    }
                }
            }
        }
    }
    if (showTypes) {
        PickerSheet(
            title = "Type de garde",
            items = listOf<TypeGarde?>(null) + TypeGarde.entries,
            label = { it?.label ?: "Tous types" },
            isSelected = { it == selectedType },
            onSelect = {
                selectedType = it
                if (it != null) onlyOpen = false   // évite une liste vide (ex. « nuit » en pleine journée)
                showTypes = false
            },
            onDismiss = { showTypes = false }
        )
    }

    if (showDates) {
        val today = now.toLocalDate()
        PickerSheet(
            title = "Date",
            items = listOf("Toutes dates", "Aujourd'hui", "Demain", "Choisir une date…"),
            label = { it },
            isSelected = {
                when (it) {
                    "Toutes dates" -> state.date == null
                    "Aujourd'hui" -> state.date == today
                    "Demain" -> state.date == tomorrow
                    else -> state.date != null && state.date != today && state.date != tomorrow
                }
            },
            onSelect = {
                when (it) {
                    "Toutes dates" -> viewModel.selectDate(null)
                    "Aujourd'hui" -> viewModel.selectDate(today)
                    "Demain" -> viewModel.selectDate(tomorrow)
                    else -> {
                        val base = state.date ?: today
                        DatePickerDialog(
                            context,
                            { _, y, m, d -> viewModel.selectDate(LocalDate.of(y, m + 1, d)) },
                            base.year, base.monthValue - 1, base.dayOfMonth
                        ).show()
                    }
                }
                showDates = false
            },
            onDismiss = { showDates = false }
        )
    }
    if (showRegions) {
        RegionSheet(
            selected = state.gouvernorat,
            onSelect = { viewModel.selectRegion(it); showRegions = false },
            onDismiss = { showRegions = false }
        )
    }
}

@Composable
private fun GardeUserCard(
    g: GardeDto,
    now: LocalDateTime,
    onClick: () -> Unit,
    onCall: () -> Unit,
    onDirections: () -> Unit
) {
    val ongoing = g.isOngoing(now)
    val type = TypeGarde.from(g.type)

    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
            .border(
                1.dp,
                if (ongoing) GreenPharmacy else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(16.dp)
            )
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)          // ← ouvre la fiche
            .padding(14.dp)
    ) {
        // Badge d'état + flèche
        val badgeText = when {
            ongoing -> "DE GARDE MAINTENANT"
            g.debut().isAfter(now) -> "À PARTIR DE ${g.debut().format(USER_HOUR)}"
            else -> "GARDE TERMINÉE"
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if( ongoing || g.pharmacie.statut in listOf("SIGNALEE_FERMEE", "CONFIRMEE_PHARMACIE", "CONFIRMEE_OUVERTE","CONFIRMEE_FERMEE")) {
                StatutBadge(g.pharmacie.statut)
            } else {
                Text(badgeText, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.weight(1f))
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Voir la fiche", tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(g.pharmacie.nom, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(
            "${g.pharmacie.adresse} · ${g.pharmacie.ville}",
            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp
        )
        Spacer(Modifier.height(2.dp))
        Text(
            "${type.label} · ${g.debut().format(USER_DAY_HOUR)} — ${g.fin().format(USER_DAY_HOUR)}",
            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp
        )

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onCall,
                modifier = Modifier.weight(1f).height(42.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.appeler), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onDirections,
                modifier = Modifier.weight(1f).height(42.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.itineraire), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// Ouvre le composeur téléphonique : aucune permission nécessaire, l'utilisateur appuie lui-même sur « appeler »
fun dial(context: Context, phone: String) {
    val number = phone.filter { it.isDigit() || it == '+' }
    runCatching {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)))
    }
}

@Composable
private fun FilterButton(label: String, icon: ImageVector, active: Boolean, onClick: () -> Unit) {
    val fg = if (active) Color.White else MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier
            .clip(shape)
            .background(if (active) PrimaryBlue else MaterialTheme.colorScheme.surface, shape)
            .border(1.dp, if (active) PrimaryBlue else MaterialTheme.colorScheme.outline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = if (active) Color.White else PrimaryBlue)
        Spacer(Modifier.width(6.dp))
        Text(label, color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(2.dp))
        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(16.dp), tint = fg)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> PickerSheet(
    title: String,
    items: List<T>,
    label: (T) -> String,
    isSelected: (T) -> Boolean,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Text(
            title,
            color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )
        items.forEach { item ->
            val selected = isSelected(item)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(item) }
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    label(item), fontSize = 14.sp,
                    color = if (selected) PrimaryBlue else MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                )
                if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = PrimaryBlue)
            }
        }
        Spacer(Modifier.navigationBarsPadding())
    }
}