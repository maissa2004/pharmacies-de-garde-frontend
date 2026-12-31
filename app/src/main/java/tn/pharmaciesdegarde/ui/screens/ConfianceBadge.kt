package tn.pharmaciesdegarde.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tn.pharmaciesdegarde.ui.theme.*

private val ORANGE = Color(0xFFB7791F)

// Affiché sur la fiche (detail = true)
@Composable
fun ConfianceBadge(confiance: String, aVerifier: Boolean, detail: Boolean = false) {
    if (!detail) return

    val (niveau, icone, couleur) = when (confiance) {
        "ELEVE" -> Triple("Info vérifiée", Icons.Default.CheckCircle, GreenPharmacy)
        "MOYEN" -> Triple("Probable", Icons.Default.ThumbUp, PrimaryBlue)
        else -> Triple("Appelez avant", Icons.Default.Call, ORANGE)
    }
    val points = when (confiance) { "ELEVE" -> 3; "MOYEN" -> 2; else -> 1 }

    Column(Modifier.padding(top = 8.dp)) {
        if (aVerifier) {
            Text(
                "Les signalements se contredisent.",
                color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp
            )
            Spacer(Modifier.height(6.dp))
        }
        Text("Niveau de confiance", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        Spacer(Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icone, contentDescription = null, tint = couleur, modifier = Modifier.size(18.dp))
            Text(niveau, color = couleur, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(6.dp))
            repeat(3) { i ->
                Box(
                    Modifier.size(width = 18.dp, height = 6.dp)
                        .background(if (i < points) couleur else MaterialTheme.colorScheme.outline, CircleShape)
                )
            }
        }
    }
}