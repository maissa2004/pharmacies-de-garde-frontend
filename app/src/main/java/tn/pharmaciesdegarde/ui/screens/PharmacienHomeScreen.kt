package tn.pharmaciesdegarde.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tn.pharmaciesdegarde.ui.theme.*

@Composable
fun PharmacienHomeScreen(
    nom: String,
    onLogout: () -> Unit
) {
    Scaffold(
        containerColor = BackgroundLight,
        topBar = {
            Row(
                Modifier.fillMaxWidth().background(Color.White).statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Espace pharmacien", color = PrimaryBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (nom.isBlank()) "Bienvenue" else "Bienvenue, $nom",
                        color = TextInk, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold
                    )
                }
                IconButton(onClick = onLogout) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Se déconnecter", tint = TextMuted)
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Votre espace", color = TextInk, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "Les fonctionnalités de gestion de stock arrivent dans la prochaine phase.",
                color = TextMuted, fontSize = 12.sp
            )
            CardPlaceholder(Icons.Default.LocalPharmacy, "Ma pharmacie", "Informations de votre pharmacie")
            CardPlaceholder(Icons.Default.Medication, "Médicaments", "Catalogue et recherche (Phase C)")
            CardPlaceholder(Icons.Default.Inventory, "Mon stock", "Entrées / sorties (Phase C)")
        }
    }
}

@Composable
private fun CardPlaceholder(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(40.dp).background(PrimaryBlueSoft, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) { Icon(icon, contentDescription = null, tint = PrimaryBlue) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = TextInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = TextMuted, fontSize = 11.sp)
        }
    }
}