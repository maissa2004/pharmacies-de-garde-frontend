package tn.pharmaciesdegarde.ui.screens

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tn.pharmaciesdegarde.R
import tn.pharmaciesdegarde.data.local.GardeAlertConfig
import tn.pharmaciesdegarde.data.local.GardeAlertStore
import tn.pharmaciesdegarde.data.remote.NotificationDto
import tn.pharmaciesdegarde.data.repository.GardeRepository
import tn.pharmaciesdegarde.data.repository.MedicamentRepository
import tn.pharmaciesdegarde.notifications.GardeAlertScheduler
import tn.pharmaciesdegarde.notifications.GardeNotificationHelper
import tn.pharmaciesdegarde.ui.theme.*

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val repo: MedicamentRepository,
    private val gardeRepo: GardeRepository,
    private val alertStore: GardeAlertStore,
    @ApplicationContext private val context: Context
) : ViewModel() {
    private val remoteItems = MutableStateFlow<List<NotificationDto>>(emptyList())
    val error = MutableStateFlow<String?>(null)
    val loading = MutableStateFlow(true)

    val config = alertStore.configFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        GardeAlertConfig()
    )

    val items = combine(remoteItems, alertStore.localNotificationsFlow) { remote, local ->
        (local + remote).sortedByDescending { it.date }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init { charger() }

    fun charger() {
        viewModelScope.launch {
            loading.value = true
            error.value = null
            repo.notifications()
                .onSuccess { remoteItems.value = it }
                .onFailure {
                    if (items.value.isEmpty()) {
                        error.value = it.message ?: context.getString(R.string.chargement_impossible)
                    }
                }
            loading.value = false
        }
    }

    fun marquerToutesLues() {
        viewModelScope.launch {
            repo.marquerToutesNotificationsLues().onSuccess {
                remoteItems.value = remoteItems.value.map { it.copy(lu = true) }
            }
        }
    }

    fun marquerLue(id: Long) {
        if (id < 0) return // local notification
        viewModelScope.launch {
            repo.marquerNotificationLue(id).onSuccess {
                remoteItems.value = remoteItems.value.map { if (it.id == id) it.copy(lu = true) else it }
            }
        }
    }

    fun saveConfig(newConfig: GardeAlertConfig, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            alertStore.saveConfig(newConfig)
            if (newConfig.enabled) {
                GardeAlertScheduler.schedule(context)
                val regionParam = if (newConfig.userLat != null) null else newConfig.gouvernorat
                gardeRepo.list(regionParam).onSuccess { gardes ->
                    GardeNotificationHelper.checkAndNotify(context, gardes, alertStore)
                }
            } else {
                GardeAlertScheduler.cancel(context)
            }
            onDone()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    onPharmacieClick: (Long) -> Unit,
    showQuartierAlerts: Boolean = true,
    viewModel: NotificationsViewModel = hiltViewModel()
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val config by viewModel.config.collectAsStateWithLifecycle()
    var showQuartierSheet by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.charger()
    }

    val aujourdhui = LocalDate.now().toString()
    val hier = LocalDate.now().minusDays(1).toString()
    val labelAujourdhui = stringResource(R.string.aujourd_hui)
    val labelHier = stringResource(R.string.hier)
    val labelPlusTot = stringResource(R.string.plus_tot)
    // La date du serveur est au format ISO : "2026-12-29T14:30:00"
    val groupes = items.sortedByDescending { it.date }.groupBy {
        when (it.date.take(10)) {
            aujourdhui -> labelAujourdhui
            hier -> labelHier
            else -> labelPlusTot
        }
    }

    val hasUnread = items.any { !it.lu && it.id >= 0 }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.notifications), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.precedent))
                    }
                },
                actions = {
                    if (hasUnread) {
                        TextButton(onClick = viewModel::marquerToutesLues) {
                            Text(stringResource(R.string.tout_marquer_lu), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (showQuartierAlerts) {
                QuartierAlertCard(
                    config = config,
                    onClick = { showQuartierSheet = true },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            PullToRefreshBox(
                isRefreshing = loading,
                onRefresh = viewModel::charger,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                when {
                    loading && items.isEmpty() -> SkeletonCardList(count = 5)
                    error != null && items.isEmpty() -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(error.orEmpty(), color = RedClosed)
                        TextButton(onClick = viewModel::charger) { Text(stringResource(R.string.reessayer)) }
                    }
                    items.isEmpty() -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.NotificationsNone, null, tint = PrimaryBlue, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.aucune_notification), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    }
                    else -> LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)
                    ) {
                        groupes.forEach { (jour, liste) ->
                            stickyHeader(key = jour) {
                                Text(
                                    jour,
                                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(vertical = 10.dp),
                                    color = MaterialTheme.colorScheme.onBackground, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold
                                )
                            }
                            items(liste, key = { it.id }) { n ->
                                LigneNotif(n, dernier = n.id == liste.last().id, ancien = jour == labelPlusTot) {
                                    if (!n.lu) viewModel.marquerLue(n.id)
                                    onPharmacieClick(n.pharmacieId)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQuartierSheet) {
        QuartierAlertSheet(
            initial = config,
            onDismiss = { showQuartierSheet = false },
            onSave = { updated ->
                viewModel.saveConfig(updated) { showQuartierSheet = false }
            }
        )
    }
}

@Composable
private fun QuartierAlertCard(
    config: GardeAlertConfig,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = config.enabled
    val subtitle = if (!active) {
        stringResource(R.string.alerte_quartier_off_desc)
    } else {
        val zone = buildString {
            append(nomRegion(config.gouvernorat))
            if (config.quartier.isNotBlank()) append(" · ${config.quartier}")
            else if (config.userLat != null) append(" · " + stringResource(R.string.pres_de_moi))
        }
        stringResource(R.string.alerte_quartier_on_desc, zone)
    }

    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) GreenSoft else PrimaryBlueSoft)
            .border(
                1.dp,
                if (active) GreenPharmacy.copy(alpha = 0.35f) else PrimaryBlue.copy(alpha = 0.25f),
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(40.dp)
                .background(if (active) GreenPharmacy else PrimaryBlue, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (active) Icons.Default.NotificationsActive else Icons.Default.Notifications,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.alerte_quartier_titre),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
        Icon(Icons.Default.Tune, contentDescription = null, tint = if (active) GreenPharmacy else PrimaryBlue)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuartierAlertSheet(
    initial: GardeAlertConfig,
    onDismiss: () -> Unit,
    onSave: (GardeAlertConfig) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var enabled by remember { mutableStateOf(initial.enabled) }
    var gouvernorat by remember { mutableStateOf(initial.gouvernorat) }
    var quartier by remember { mutableStateOf(initial.quartier) }
    var userLat by remember { mutableStateOf(initial.userLat) }
    var userLng by remember { mutableStateOf(initial.userLng) }
    var locating by remember { mutableStateOf(false) }
    var gpsMsg by remember { mutableStateOf<String?>(null) }
    var showRegions by remember { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        enabled = granted || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
    }

    fun locateNow() {
        scope.launch {
            locating = true
            gpsMsg = null
            val found = fetchLocation(context)
            locating = false
            if (found != null) {
                userLat = found.latitude
                userLng = found.longitude
                gpsMsg = context.getString(R.string.position_gps_enregistree)
            } else {
                gpsMsg = context.getString(R.string.position_introuvable)
            }
        }
    }

    val gpsPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.any { it }) locateNow()
        else gpsMsg = context.getString(R.string.autoriser_position)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                stringResource(R.string.alerte_quartier_titre),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.activer_alertes_quartier),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = enabled,
                    onCheckedChange = { wantOn ->
                        if (wantOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !GardeNotificationHelper.hasNotificationPermission(context)
                        ) {
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            enabled = wantOn
                        }
                    }
                )
            }

            Box {
                OutlinedTextField(
                    value = nomRegion(gouvernorat),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.gouvernorat)) },
                    trailingIcon = { Icon(Icons.Default.KeyboardArrowDown, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth()
                )
                Box(Modifier.matchParentSize().clickable { showRegions = true })
            }

            OutlinedTextField(
                value = quartier,
                onValueChange = { quartier = it },
                label = { Text(stringResource(R.string.quartier_ou_ville)) },
                placeholder = { Text(stringResource(R.string.quartier_placeholder)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(
                onClick = {
                    if (hasLocationPermission(context)) locateNow()
                    else gpsPermLauncher.launch(
                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                    )
                },
                enabled = !locating,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (locating) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    if (userLat != null) stringResource(R.string.gps_actif_rayon)
                    else stringResource(R.string.utiliser_position_gps)
                )
            }

            gpsMsg?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp) }

            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            enabled = enabled,
                            gouvernorat = gouvernorat,
                            quartier = quartier.trim(),
                            userLat = userLat,
                            userLng = userLng
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(stringResource(R.string.enregistrer), fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showRegions) {
        RegionSheet(
            selected = gouvernorat,
            onSelect = { gouvernorat = it; showRegions = false },
            onDismiss = { showRegions = false }
        )
    }
}

/** Une étape du fil : pastille reliée à la suivante, puis la bulle. */
@Composable
private fun LigneNotif(n: NotificationDto, dernier: Boolean, ancien: Boolean, onClick: () -> Unit) {
    // Le type est déduit du texte du message
    val texte = n.message.lowercase()
    val (icone, couleur) = when {
        "garde" in texte -> Icons.Default.LocalPharmacy to PrimaryBlue
        "حراسة" in texte -> Icons.Default.LocalPharmacy to PrimaryBlue
        "duty" in texte -> Icons.Default.LocalPharmacy to PrimaryBlue
        "ferm" in texte -> Icons.Default.Close to RedClosed
        "ouvert" in texte -> Icons.Default.Check to GreenPharmacy
        else -> Icons.Default.Notifications to PrimaryBlue
    }
    val date = runCatching { LocalDateTime.parse(n.date) }.getOrNull()
    val moment = when {
        date == null -> n.date.take(16).replace('T', ' ')
        ancien -> "%02d/%02d".format(date.dayOfMonth, date.monthValue)
        else -> "%02d:%02d".format(date.hour, date.minute)
    }

    val lineColor = MaterialTheme.colorScheme.outlineVariant

    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(
            Modifier.width(40.dp).fillMaxHeight().drawBehind {
                if (!dernier) drawLine(
                    lineColor,
                    Offset(size.width / 2, 40.dp.toPx()),
                    Offset(size.width / 2, size.height),
                    2.dp.toPx()
                )
            }
        ) {
            Box(Modifier.size(40.dp).background(couleur, CircleShape), Alignment.Center) {
                Icon(icone, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(
            Modifier
                .weight(1f)
                .padding(bottom = 10.dp)
                .clip(RoundedCornerShape(4.dp, 18.dp, 18.dp, 18.dp))
                .background(if (!n.lu) couleur.copy(alpha = 0.14f) else couleur.copy(alpha = 0.06f))
                .clickable(onClick = onClick)
                .padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!n.lu) {
                    Box(Modifier.size(8.dp).background(couleur, CircleShape))
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    n.message,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = if (!n.lu) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(moment, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
    }
}
