package tn.pharmaciesdegarde.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tn.pharmaciesdegarde.ui.theme.*

@Composable
fun StatutBadge(statut: String) {
    val (label, color) = when (statut) {
        "DE_GARDE" -> "OFFICIELLEMENT DE GARDE" to PrimaryBlue
        "CONFIRMEE_PHARMACIE" -> "CONFIRMÉ OUVERT (PHARMACIE)" to GreenPharmacy
        "SIGNALEE_FERMEE" -> "SIGNALÉE FERMÉE" to RedClosed

        else -> "NON CONFIRMÉE" to TextMuted
    }
    Text(
        label, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}