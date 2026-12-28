@file:android.annotation.SuppressLint("NewApi")
package tn.pharmaciesdegarde.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import tn.pharmaciesdegarde.ui.theme.*

// « 14:30 » aujourd'hui, « 03/01 à 23:59 » un autre jour
fun momentCourt(iso: String): String {
    val d = LocalDateTime.parse(iso)
    val heure = d.format(DateTimeFormatter.ofPattern("HH:mm"))
    return if (d.toLocalDate() == LocalDate.now()) heure
    else "${d.format(DateTimeFormatter.ofPattern("dd/MM"))} à $heure"
}

@Composable
fun StatutBadge(statut: String, jusqua: String? = null) {
    val (label, color) = when (statut) {
        "DE_GARDE" -> "OFFICIELLEMENT DE GARDE" to PrimaryBlue
        "CONFIRMEE_PHARMACIE" ->
            ("CONFIRMÉ OUVERT (PHARMACIE)" + (jusqua?.let { " · JUSQU'À ${momentCourt(it)}" } ?: "")) to GreenPharmacy
        "FERMEE_PHARMACIE" ->
            ("FERMÉE" + (jusqua?.let { " · RETOUR ${momentCourt(it)}" } ?: "")) to RedClosed
        "CONFIRMEE_OUVERTE" -> "CONFIRMÉE OUVERTE" to GreenPharmacy
        "SIGNALEE_FERMEE" -> "SIGNALÉE FERMÉE" to RedClosed
        "CONFIRMEE_FERMEE" -> "CONFIRMÉE FERMÉE" to RedClosed
        "A_VERIFIER" -> "À VÉRIFIER" to Color(0xFFB7791F)
        else -> "NON CONFIRMÉE" to TextMuted
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        if (statut == "A_VERIFIER") {
            Icon(Icons.Default.Warning, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(label, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}