@file:android.annotation.SuppressLint("NewApi")
package tn.pharmaciesdegarde.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import java.util.Locale
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import tn.pharmaciesdegarde.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import tn.pharmaciesdegarde.data.remote.*
import tn.pharmaciesdegarde.ui.theme.*

data class MonEtatUi(val etat: EtatDto? = null, val message: String? = null, val envoi: Boolean = false, val fermeture: LocalTime? = null)

@HiltViewModel
class MonEtatViewModel @Inject constructor(
    private val api: ApiService,
    private val json: Json
) : ViewModel() {
    private val _state = MutableStateFlow(MonEtatUi())
    val state: StateFlow<MonEtatUi> = _state

    private fun erreur(e: Throwable): String =
        (e as? HttpException)?.response()?.errorBody()?.string()
            ?.let { runCatching { json.decodeFromString<ErrorResponse>(it).message }.getOrNull() }
            ?: "Impossible de joindre le serveur"

    // Dernière heure écrite dans les horaires : « Lun-Sam 8:30-19:30 » donne 19:30
    private fun heureFermeture(horaires: String?): LocalTime? =
        Regex("([01]?\\d|2[0-3])[:h]([0-5]\\d)").findAll(horaires.orEmpty()).lastOrNull()
            ?.let { LocalTime.of(it.groupValues[1].toInt(), it.groupValues[2].toInt()) }

    fun charger() {
        viewModelScope.launch {
            runCatching { api.getMaPharmacie() }
                .onSuccess { p -> _state.update { it.copy(fermeture = heureFermeture(p.horaires)) } }
            runCatching { api.getEtat() }
                .onSuccess { e -> _state.update { it.copy(etat = e) } }
                .onFailure { e -> _state.update { it.copy(message = erreur(e)) } }
        }
    }

    private fun envoyer(action: suspend () -> Map<String, String>) {
        viewModelScope.launch {
            _state.update { it.copy(envoi = true) }
            runCatching { action() }
                .onSuccess { r -> _state.update { it.copy(envoi = false, message = r["message"]) } }
                .onFailure { e -> _state.update { it.copy(envoi = false, message = erreur(e)) } }
            charger()
        }
    }

    fun declarer(type: String, fin: LocalDateTime, motif: String? = null, debut: LocalDateTime? = null) {
        val iso = DateTimeFormatter.ISO_LOCAL_DATE_TIME
        envoyer { api.declarerEtat(DeclarationRequest(type, motif, debut?.format(iso), fin.format(iso))) }
    }

    fun annuler(id: Long) = envoyer { api.annulerEtat(id) }

    fun effacerMessage() { _state.update { it.copy(message = null) } }
}

private fun choisirHeure(context: Context, onChoisi: (LocalDateTime) -> Unit) {
    val now = LocalDateTime.now()
    TimePickerDialog(context, { _, h, m ->
        var fin = LocalDate.now().atTime(h, m)
        if (!fin.isAfter(now)) fin = fin.plusDays(1)
        onChoisi(fin)
    }, now.hour, now.minute, true).show()
}

// Choisit la date de début puis la date de fin
private fun choisirPeriode(context: Context, onChoisi: (LocalDateTime, LocalDateTime) -> Unit) {
    fun date(titre: String, depart: LocalDate, suite: (LocalDate) -> Unit) {
        DatePickerDialog(context, { _, y, m, d -> suite(LocalDate.of(y, m + 1, d)) },
            depart.year, depart.monthValue - 1, depart.dayOfMonth
        ).apply { setTitle(titre) }.show()
    }
    date("Début", LocalDate.now()) { debut ->
        date("Fin", debut) { fin -> onChoisi(debut.atStartOfDay(), fin.atTime(23, 59)) }
    }
}

// « aujourd'hui à 18:30 », « demain à 18:30 », « lundi 4 janvier à 18:30 »
private fun momentLisible(iso: String): String {
    val d = LocalDateTime.parse(iso)
    val jour = when (d.toLocalDate()) {
        LocalDate.now() -> "aujourd'hui"
        LocalDate.now().plusDays(1) -> "demain"
        else -> d.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH))
    }
    return "$jour à ${d.format(DateTimeFormatter.ofPattern("HH:mm"))}"
}

private data class Choix(
    val emoji: String,
    val titre: String,
    val detail: String,
    val couleur: Color,
    val action: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonEtatCard(viewModel: MonEtatViewModel = hiltViewModel()) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var menu by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { viewModel.charger() }

    val etat = ui.etat
    val ouvert = etat?.statut == "CONFIRMEE_PHARMACIE" || etat?.statut == "CONFIRMEE_OUVERTE"
    val ferme = etat?.statut == "FERMEE_PHARMACIE"
    val maintenant = LocalDateTime.now()
    val (actives, prevues) = etat?.declarations.orEmpty()
        .partition { !LocalDateTime.parse(it.debut).isAfter(maintenant) }
    val active = actives.lastOrNull()

    val (emoji, titre, couleur) = when (etat?.statut) {
        "CONFIRMEE_PHARMACIE", "CONFIRMEE_OUVERTE" -> Triple("🟢", stringResource(R.string.vous_etes_ouvert), GreenPharmacy)
        "FERMEE_PHARMACIE" -> Triple("🌙", stringResource(R.string.vous_etes_ferme), RedClosed)
        "SIGNALEE_FERMEE" -> Triple("⚠️", stringResource(R.string.signale_ferme), RedClosed)
        "DE_GARDE" -> Triple("🏥", stringResource(R.string.vous_etes_de_garde), PrimaryBlue)
        else -> Triple("👋", stringResource(R.string.etes_vous_ouvert), Color(0xFF1E3A5F))
    }
    val fond by animateColorAsState(couleur, label = "fond")

    Column(
        Modifier.fillMaxWidth().background(fond, RoundedCornerShape(24.dp)).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(64.dp).background(Color.White.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center
        ) { Text(emoji, fontSize = 30.sp) }
        Spacer(Modifier.height(10.dp))
        Text(titre, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        Text(
            etat?.jusqua?.let {
                if (ferme) "Retour prévu ${momentLisible(it)}" else "Jusqu'à ${momentLisible(it)}"
            } ?: stringResource(R.string.informez_patients),
            color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp
        )
        Spacer(Modifier.height(16.dp))

        // Une seule action principale, selon l'état
        Button(
            onClick = {
                when {
                    ferme && active != null -> viewModel.annuler(active.id)
                    ouvert -> menu = "FERMER"
                    else -> menu = "OUVRIR"
                }
            },
            enabled = etat != null && !ui.envoi,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = couleur)
        ) {
            Text(
                when {
                    ferme -> "Je suis de retour"
                    ouvert -> "Je dois fermer"
                    else -> stringResource(R.string.je_suis_ouvert)
                },
                fontWeight = FontWeight.Bold, fontSize = 15.sp
            )
        }

        if (etat != null && !ouvert && !ferme) {
            TextButton(onClick = { menu = "FERMER" }) {
                Text(stringResource(R.string.annoncer_fermeture), color = Color.White)
            }
        }

        prevues.filter { it.type == "FERMEE" }.forEach { d ->
            Column(
                Modifier.fillMaxWidth().padding(top = 10.dp)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Text("📅 Fermeture prévue", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Du : ${momentLisible(d.debut)}", color = Color.White, fontSize = 12.sp)
                Text("Au : ${momentLisible(d.fin)}", color = Color.White, fontSize = 12.sp)
                TextButton(onClick = { viewModel.annuler(d.id) }) {
                    Text("Annuler cette fermeture", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    menu?.let { mode ->
        val jour = LocalDate.now()
        // durée d'une pause ou d'une urgence : le pharmacien la choisit
        fun fermerJusqua(fin: LocalDateTime) = viewModel.declarer("FERMEE", fin, mode)
        val retourVersLabel = stringResource(
            R.string.retour_vers,
            "%s"
        )
        fun duree(emoji: String, titre: String, minutes: Long, couleur: Color) =
            Choix(emoji, titre, retourVersLabel.format(LocalDateTime.now().plusMinutes(minutes)
                .format(DateTimeFormatter.ofPattern("HH:mm"))), couleur) {
                fermerJusqua(LocalDateTime.now().plusMinutes(minutes))
            }
        val autre = Choix("🕒", stringResource(R.string.autre_heure), stringResource(R.string.je_choisis), MaterialTheme.colorScheme.onSurface) {
            choisirHeure(context) { fermerJusqua(it) }
        }
        val orange = Color(0xFFB7791F)

        val choix = if (mode == "PAUSE") listOf(
            duree("⚡", stringResource(R.string.quinze_min), 15, orange),
            duree("☕", stringResource(R.string.trente_min), 30, orange),
            duree("🍽️", stringResource(R.string.une_heure), 60, orange),
            autre
        ) else if (mode == "URGENCE") listOf(
            duree("⏱️", stringResource(R.string.une_heure), 60, RedClosed),
            duree("⏳", stringResource(R.string.deux_heures), 120, RedClosed),
            Choix("🌙", stringResource(R.string.jusqua_ce_soir), "23:59", RedClosed) { fermerJusqua(jour.atTime(23, 59)) },
            autre
        ) else if (mode == "OUVRIR") buildList {
            etat?.finGarde?.let { g ->
                add(Choix("🏥", "Fin de ma garde", momentLisible(g), PrimaryBlue) {
                    viewModel.declarer("OUVERTE", LocalDateTime.parse(g))
                })
            }
            ui.fermeture?.let { heure ->
                if (jour.atTime(heure).isAfter(LocalDateTime.now())) {
                    add(Choix("🌙", "Jusqu'à ce soir", "$heure, selon vos horaires", MaterialTheme.colorScheme.onSurface) {
                        viewModel.declarer("OUVERTE", jour.atTime(heure))
                    })
                }
            }
            add(Choix("🕒", "Jusqu'à…", "Je choisis l'heure", GreenPharmacy) {
                choisirHeure(context) { viewModel.declarer("OUVERTE", it) }
            })
        } else listOf(
            Choix("☕", stringResource(R.string.petite_pause), stringResource(R.string.choisir_duree), Color(0xFFB7791F)) { menu = "PAUSE" },
            Choix("🚑", stringResource(R.string.urgence_btn), stringResource(R.string.choisir_retour), RedClosed) { menu = "URGENCE" },
            Choix("🛠️", stringResource(R.string.travaux), stringResource(R.string.choisir_dates), PrimaryBlue) {
                choisirPeriode(context) { d, f -> viewModel.declarer("FERMEE", f, "TRAVAUX", d) }
            }
        )

        ModalBottomSheet(onDismissRequest = { menu = null }, containerColor = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
                Text(
                    when (mode) {
                        "OUVRIR" -> stringResource(R.string.ouvert_jusqua_quand)
                        "PAUSE" -> stringResource(R.string.pause_combien_temps)
                        "URGENCE" -> stringResource(R.string.retour_combien_temps)
                        else -> stringResource(R.string.pourquoi_fermez_vous)
                    },
                    color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(16.dp))
                choix.chunked(2).forEach { ligne ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ligne.forEach { c ->
                            Column(
                                Modifier.weight(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(c.couleur.copy(alpha = 0.1f))
                                    .clickable { menu = null; c.action() }
                                    .padding(vertical = 18.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(c.emoji, fontSize = 32.sp)
                                Spacer(Modifier.height(8.dp))
                                Text(c.titre, color = c.couleur, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(c.detail, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                            }
                        }
                        if (ligne.size == 1) Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }

    ui.message?.let { msg ->
        AlertDialog(
            onDismissRequest = viewModel::effacerMessage,
            title = { Text("Mon état") },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = viewModel::effacerMessage) { Text("OK") } }
        )
    }
}