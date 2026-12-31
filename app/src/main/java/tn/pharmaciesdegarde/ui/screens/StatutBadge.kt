@file:android.annotation.SuppressLint("NewApi")
package tn.pharmaciesdegarde.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import tn.pharmaciesdegarde.R
import tn.pharmaciesdegarde.data.remote.TypeGarde
import tn.pharmaciesdegarde.ui.theme.*

@Composable
fun momentCourt(iso: String): String {
    val d = LocalDateTime.parse(iso)
    val heure = d.format(DateTimeFormatter.ofPattern("HH:mm"))
    return if (d.toLocalDate() == LocalDate.now()) heure
    else stringResource(R.string.date_heure, d.format(DateTimeFormatter.ofPattern("dd/MM")), heure)
}

@Composable
fun TypeGarde.libelle(): String = stringResource(
    when (this) {
        TypeGarde.JOUR -> R.string.garde_jour
        TypeGarde.NUIT -> R.string.garde_nuit
        TypeGarde.VINGT_QUATRE_H -> R.string.garde_24h
        TypeGarde.WEEK_END -> R.string.garde_weekend
        TypeGarde.JOUR_FERIE -> R.string.garde_ferie
    }
)

@Composable
fun StatutBadge(statut: String, jusqua: String? = null) {
    val fin = jusqua?.let { momentCourt(it) }
    val (label, color) = when (statut) {
        "DE_GARDE" -> stringResource(R.string.statut_de_garde) to PrimaryBlue
        "CONFIRMEE_PHARMACIE" -> (stringResource(R.string.statut_confirme_pharmacie) +
                (fin?.let { " · " + stringResource(R.string.jusqua, it) } ?: "")) to GreenPharmacy
        "FERMEE_PHARMACIE" -> (stringResource(R.string.statut_fermee) +
                (fin?.let { " · " + stringResource(R.string.retour, it) } ?: "")) to RedClosed
        "CONFIRMEE_OUVERTE" -> stringResource(R.string.statut_confirmee_ouverte) to GreenPharmacy
        "SIGNALEE_FERMEE" -> stringResource(R.string.statut_signalee_fermee) to RedClosed
        "CONFIRMEE_FERMEE" -> stringResource(R.string.statut_confirmee_fermee) to RedClosed
        "A_VERIFIER" -> stringResource(R.string.statut_a_verifier) to Color(0xFFB7791F)
        else -> stringResource(R.string.statut_non_confirmee) to MaterialTheme.colorScheme.onSurfaceVariant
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