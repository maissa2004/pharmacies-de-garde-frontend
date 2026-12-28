@file:android.annotation.SuppressLint("NewApi")
package tn.pharmaciesdegarde.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import tn.pharmaciesdegarde.data.remote.*
import tn.pharmaciesdegarde.ui.theme.*
import kotlin.collections.orEmpty

@HiltViewModel
class JourneeViewModel @Inject constructor(private val api: ApiService) : ViewModel() {
    private val _jours = MutableStateFlow<Map<Long, List<PeriodeDto>>>(emptyMap())
    val jours: StateFlow<Map<Long, List<PeriodeDto>>> = _jours

    fun charger() {
        viewModelScope.launch {
            // en cas d'échec on garde le dernier planning ; les statuts restent affichés
            runCatching { api.getJourneeFavoris() }
                .onSuccess { l -> _jours.value = l.associate { it.pharmacieId to it.periodes } }
        }
    }
}

private fun minuteDe(iso: String, fin: Boolean): Int {
    val d = LocalDateTime.parse(iso)
    // une fin à 00:00 désigne le minuit de ce soir
    return if (fin && d.toLocalTime() == LocalTime.MIDNIGHT) 1440 else d.hour * 60 + d.minute
}

private fun periodeA(periodes: List<PeriodeDto>?, minute: Int): PeriodeDto? {
    val actives = periodes.orEmpty().filter {
        minute >= minuteDe(it.debut, false) && minute < minuteDe(it.fin, true)
    }
    return actives.filter { it.type != "GARDE" }.maxByOrNull { it.debut } ?: actives.firstOrNull()
}

fun statutPrevu(periodes: List<PeriodeDto>?, minute: Int): String =
    when (periodeA(periodes, minute)?.type) {
        "FERMEE" -> "FERMEE_PHARMACIE"
        "OUVERTE" -> "CONFIRMEE_PHARMACIE"
        "GARDE" -> "DE_GARDE"
        else -> "NON_CONFIRMEE"
    }

fun heureTexte(minute: Int) = "%02d:%02d".format(minute / 60, minute % 60)

fun phrasePrevue(statut: String, minute: Int): String {
    val h = heureTexte(minute)
    return when (statut) {
        "DE_GARDE" -> "De garde à $h"
        "CONFIRMEE_PHARMACIE" -> "Ouverture annoncée à $h"
        "FERMEE_PHARMACIE" -> "Fermeture annoncée à $h"
        else -> "Rien d’annoncé à $h, appelez avant"
    }
}

// La journée de 0 h à 24 h ; le trait noir montre l'heure regardée
@Composable
fun RubanJournee(periodes: List<PeriodeDto>?, minute: Int?) {
    if (periodes == null) return
    val repere = minute ?: LocalTime.now().let { it.hour * 60 + it.minute }
    val description = if (periodes.isEmpty()) "Rien d’annoncé aujourd’hui" else periodes.joinToString {
        val nom = when (it.type) { "GARDE" -> "De garde"; "OUVERTE" -> "Ouverte"; else -> "Fermée" }
        "$nom de ${heureTexte(minuteDe(it.debut, false))} à ${heureTexte(minuteDe(it.fin, true))}"
    }
    Column(Modifier.padding(vertical = 8.dp).semantics { contentDescription = description }) {
        Canvas(Modifier.fillMaxWidth().height(14.dp)) {
            val u = size.width / 1440f
            drawRoundRect(BorderLine, cornerRadius = CornerRadius(7.dp.toPx()))
            periodes.forEach {
                val a = minuteDe(it.debut, false)
                val b = minuteDe(it.fin, true)
                val couleur = when (it.type) { "GARDE" -> PrimaryBlue; "OUVERTE" -> GreenPharmacy; else -> RedClosed }
                drawRect(couleur, Offset(a * u, 0f), Size((b - a) * u, size.height))
            }
            drawRect(TextInk, Offset(repere * u - 1.dp.toPx(), -3.dp.toPx()),
                Size(3.dp.toPx(), size.height + 6.dp.toPx()))
        }
        Text(description, color = TextMuted, fontSize = 11.sp)
    }
}

// null = maintenant (statuts réels) ; sinon aperçu d'une heure plus tard aujourd'hui
@Composable
fun CurseurJournee(minute: Int?, onChange: (Int?) -> Unit) {
    val now = LocalTime.now().let { it.hour * 60 + it.minute }.coerceAtMost(1410)
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(
            minute?.let { "Votre rue à ${heureTexte(it)}, d’après ce qui est annoncé" }
                ?: "Glissez pour voir votre rue plus tard",
            color = TextInk, fontSize = 14.sp, fontWeight = FontWeight.Bold
        )
        Slider(
            value = (minute ?: now).coerceAtLeast(now).toFloat(),
            onValueChange = { v ->
                val m = (v.toInt() / 30) * 30
                onChange(if (m <= now) null else m)
            },
            valueRange = now.toFloat()..1439f
        )
        if (minute != null) TextButton(onClick = { onChange(null) }) { Text("Revenir à maintenant") }
    }
}