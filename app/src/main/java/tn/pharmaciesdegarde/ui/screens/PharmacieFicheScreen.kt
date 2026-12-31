@file:SuppressLint("NewApi")
package tn.pharmaciesdegarde.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay
import tn.pharmaciesdegarde.R
import tn.pharmaciesdegarde.data.remote.GardeDto
import tn.pharmaciesdegarde.data.remote.MedicamentStockDto
import tn.pharmaciesdegarde.data.remote.PharmacieDto
import tn.pharmaciesdegarde.data.remote.TypeGarde
import tn.pharmaciesdegarde.ui.theme.*
import tn.pharmaciesdegarde.viewmodel.GardesViewModel
import tn.pharmaciesdegarde.viewmodel.PharmacieFicheViewModel

private val FICHE_DAY = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH)
private val FICHE_HOUR = DateTimeFormatter.ofPattern("HH:mm")

private fun friendly(dt: LocalDateTime, today: LocalDate): String {
    val hour = dt.format(FICHE_HOUR)
    return when (dt.toLocalDate()) {
        today -> "Aujourd'hui $hour"
        today.plusDays(1) -> "Demain $hour"
        else -> "${dt.format(FICHE_DAY).replaceFirstChar { it.uppercase() }} $hour"
    }
}

private fun GardeDto.describe(today: LocalDate): String =
    "${friendly(debut(), today)} — ${friendly(fin(), today)} · ${TypeGarde.from(type).label}"

@Composable
fun PharmacieFicheScreen(
    pharmacieId: Long,
    onBack: () -> Unit,
    viewModel: GardesViewModel,
    medicamentViewModel: PharmacieFicheViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val medState by medicamentViewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val now by produceState(LocalDateTime.now()) {
        while (true) { delay(60_000); value = LocalDateTime.now() }
    }

    val mine = remember(state.gardes, pharmacieId) {
        state.gardes.filter { it.pharmacie.id == pharmacieId }.sortedBy { it.debut() }
    }
    val fromGardes = mine.firstOrNull()?.pharmacie

    var fetched by remember { mutableStateOf<PharmacieDto?>(null) }
    var fetchDone by remember { mutableStateOf(false) }
    LaunchedEffect(pharmacieId, fromGardes) {
        if (fromGardes == null) {
            viewModel.fetchPharmacie(pharmacieId) { p ->
                fetched = p
                fetchDone = true
            }
        } else {
            fetchDone = true
        }
    }

    LaunchedEffect(pharmacieId) {
        medicamentViewModel.loadMedicaments(pharmacieId)
    }

    val pharmacie = fromGardes ?: fetched
    val current = mine.firstOrNull { it.isOngoing(now) }
    val upcoming = mine.firstOrNull { it.debut().isAfter(now) }
    val today = now.toLocalDate()
    var signaler by remember { mutableStateOf(false) }
    var champ by remember { mutableStateOf<Erreur?>(null) }
    fun corriger(e: Erreur?) { champ = e; signaler = true }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour", tint = MaterialTheme.colorScheme.onSurface)
                }
                Text("Fiche pharmacie", color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    ) { padding ->
        if (pharmacie == null) {
            Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                if (!fetchDone || state.loading) CircularProgressIndicator()
                else Text("Pharmacie introuvable", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            }
            return@Scaffold
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Photo
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(PrimaryBlueSoft),
                contentAlignment = Alignment.Center
            ) {
                if (pharmacie.photo.isNullOrBlank()) {
                    Icon(
                        Icons.Default.LocalPharmacy, contentDescription = null,
                        tint = PrimaryBlue, modifier = Modifier.size(56.dp)
                    )
                } else {
                    AsyncImage(
                        model = pharmacie.photo,
                        contentDescription = pharmacie.nom,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                CoinCorne({ corriger(null) }, Modifier.align(Alignment.TopEnd))
            }

            Spacer(Modifier.height(12.dp))

            // Infos
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                StatutBadge(pharmacie.statut, pharmacie.statutJusqua)
                ConfianceBadge(pharmacie.confiance, pharmacie.verificationRequise, detail = true)
                val verifText = when {
                    !pharmacie.statutJusqua.isNullOrBlank() ->
                        stringResource(R.string.derniere_verif_jusqua, momentCourt(pharmacie.statutJusqua))
                    pharmacie.statut in listOf("DE_GARDE", "CONFIRMEE_PHARMACIE", "CONFIRMEE_OUVERTE") ->
                        stringResource(R.string.derniere_verif_officielle)
                    else -> stringResource(R.string.derniere_verif_appeler)
                }
                Text(
                    verifText,
                    color = if (pharmacie.statut in listOf("DE_GARDE", "CONFIRMEE_PHARMACIE", "CONFIRMEE_OUVERTE"))
                        GreenPharmacy else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        pharmacie.nom,
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onSurface, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold
                    )
                    BoutonFavori(pharmacieId)
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.LocationOn, contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "${pharmacie.adresse}, ${pharmacie.ville}",
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp
                    )   // le Text se ferme ici
                    MarqueCorrection { corriger(Erreur.ADRESSE) }
                }

                Spacer(Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionButton("Appeler", Icons.Default.Call, Modifier.weight(1f)) {
                        dial(context, pharmacie.telephone)
                    }
                    ActionButton("Itinéraire", Icons.Default.Directions, Modifier.weight(1f)) {
                        openInMaps(context, pharmacie)
                    }
                    val shareText = stringResource(
                        R.string.partager_fiche_texte,
                        pharmacie.nom,
                        pharmacie.adresse,
                        pharmacie.ville,
                        pharmacie.telephone,
                        pharmacie.latitude.toString(),
                        pharmacie.longitude.toString()
                    )
                    ActionButton(stringResource(R.string.partager), Icons.Default.Share, Modifier.weight(1f)) {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, pharmacie.nom))
                    }
                }
                Spacer(Modifier.height(16.dp))
                SignalementCard(pharmacieId) { type, onSuccess ->
                    medicamentViewModel.signalerPharmacie(pharmacieId, type) {
                        onSuccess()
                        viewModel.loadGardes()
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text("Informations", color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(12.dp))

                InfoRow(
                    Icons.Default.Schedule, "Horaires de garde",
                    current?.describe(today) ?: "Aucune garde en ce moment"
                )

                pharmacie.horaires?.takeIf { it.isNotBlank() }?.let { h ->
                    Spacer(Modifier.height(12.dp))
                    InfoRow(Icons.Default.Schedule, "Horaires d'ouverture", h) { corriger(Erreur.HORAIRES) }
                }

                Spacer(Modifier.height(12.dp))
                InfoRow(Icons.Default.Phone, "Téléphone", pharmacie.telephone) { corriger(Erreur.TELEPHONE) }
                Spacer(Modifier.height(12.dp))
                InfoRow(
                    Icons.Default.CalendarToday, "Prochaine garde",
                    upcoming?.describe(today) ?: "Aucune garde planifiée"
                )
            }

            // Section Médicaments disponibles (US17 + US30)
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Médicaments disponibles",
                    color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.width(8.dp))
                if (!medState.loading && medState.medicaments.isNotEmpty()) {
                    Text(
                        "(${medState.medicaments.size})",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            when {
                medState.loading -> Box(Modifier.fillMaxWidth().padding(16.dp), Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(24.dp))
                }
                medState.error != null -> Text(
                    medState.error!!, color = RedClosed, fontSize = 12.sp,
                    modifier = Modifier.padding(8.dp)
                )
                medState.medicaments.isEmpty() -> Column(
                    Modifier.fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.Medication, contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Aucun médicament en stock dans cette pharmacie",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp
                    )
                }
                else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    medState.medicaments.forEach { m ->
                        MedicamentFicheCard(
                            m = m,
                            onSignaler = { type ->
                                medicamentViewModel.signaler(m.medicamentId, pharmacieId, type)
                            }
                        )
                    }
                }
            }
        }
    }
    if (signaler) pharmacie?.let { p ->
        SignalerErreurSheet(p, champ, onClose = { signaler = false })
    }

    medState.signalementMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { medicamentViewModel.clearMessage() },
            title = { Text("Signalement") },
            text = { Text(msg) },
            confirmButton = {
                TextButton(onClick = { medicamentViewModel.clearMessage() }) { Text("OK") }
            }
        )
    }
}

@Composable
private fun MedicamentFicheCard(
    m: MedicamentStockDto,
    onSignaler: (String) -> Unit
) {
    var signale by remember { mutableStateOf<String?>(null) }
    val low = m.quantite <= 5

    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp))
            .border(
                1.dp,
                if (low) RedClosed.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(14.dp)
            )
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(36.dp).background(
                    if (low) Color(0xFFFDECEC) else PrimaryBlueSoft,
                    RoundedCornerShape(10.dp)
                ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Medication,
                    contentDescription = null,
                    tint = if (low) RedClosed else PrimaryBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    m.nomCommercial,
                    color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold
                )
                Text(
                    "${m.nomGenerique} · ${m.dosage ?: ""}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp
                )
            }
            Text(
                "${m.quantite} dispo",
                color = if (low) RedClosed else GreenPharmacy,
                fontSize = 12.sp, fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
                onClick = {
                    signale = "DISPONIBLE"
                    onSignaler("DISPONIBLE")
                },
                enabled = signale == null,
                modifier = Modifier.weight(1f).height(32.dp),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 6.dp)
            ) {
                Text(
                    if (signale == "DISPONIBLE") "✓ Signalé" else "✓ Disponible",
                    fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                    color = if (signale == "DISPONIBLE") MaterialTheme.colorScheme.onSurfaceVariant else GreenPharmacy
                )
            }
            OutlinedButton(
                onClick = {
                    signale = "RUPTURE"
                    onSignaler("RUPTURE")
                },
                enabled = signale == null,
                modifier = Modifier.weight(1f).height(32.dp),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 6.dp)
            ) {
                Text(
                    if (signale == "RUPTURE") "✗ Signalé" else "✗ Rupture",
                    fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                    color = if (signale == "RUPTURE") MaterialTheme.colorScheme.onSurfaceVariant else RedClosed
                )
            }
        }
    }
}

@Composable
private fun ActionButton(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = null, tint = PrimaryBlue)
        Spacer(Modifier.height(6.dp))
        Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun InfoRow(icon: ImageVector, title: String, value: String, onCorriger: (() -> Unit)? = null) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(value, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
        onCorriger?.let { MarqueCorrection(it) }
    }
}