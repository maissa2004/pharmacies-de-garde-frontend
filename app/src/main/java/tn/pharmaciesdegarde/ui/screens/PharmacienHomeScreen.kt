package tn.pharmaciesdegarde.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tn.pharmaciesdegarde.R
import tn.pharmaciesdegarde.ui.theme.*

@Composable
fun PharmacienHomeScreen(
    nom: String,
    onLogout: () -> Unit,
    onMaPharmacieClick: () -> Unit = {},
    onMedicamentsClick: () -> Unit = {},
    onStockClick: () -> Unit = {}
) {
    Scaffold(
        containerColor = BackgroundLight,
        topBar = {
            // Header avec dégradé vert léger
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(GreenSoft, Color.White)))
                    .statusBarsPadding()
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Logo avec un anneau vert autour
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(GreenPharmacy.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_pharmacie),
                            contentDescription = "Logo",
                            modifier = Modifier.size(40.dp).clip(CircleShape)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "ESPACE PHARMACIEN",
                            color = GreenPharmacy,
                            fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
                        )
                        Text(
                            if (nom.isBlank()) "Bienvenue" else "Bienvenue, $nom",
                            color = TextInk, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold
                        )
                    }
                    IconButton(onClick = onLogout) {
                        Icon(
                            Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Se déconnecter",
                            tint = TextMuted
                        )
                    }
                }
                HorizontalDivider(color = Color(0xFFE5EAF2))
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Bandeau vert de bienvenue
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(GreenSoft, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(40.dp).background(GreenPharmacy, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.LocalPharmacy,
                        contentDescription = null,
                        tint = Color.White
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        "Gérez votre pharmacie",
                        color = GreenPharmacy, fontSize = 13.sp, fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Informations, médicaments et stock",
                        color = TextMuted, fontSize = 11.sp
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Text(
                "Votre espace",
                color = TextInk, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold
            )

            CardPharmacien(
                icon = Icons.Default.LocalPharmacy,
                title = "Ma pharmacie",
                subtitle = "Voir et modifier ma pharmacie",
                accent = GreenPharmacy,
                onClick = onMaPharmacieClick
            )
            CardPharmacien(
                icon = Icons.Default.Medication,
                title = "Médicaments",
                subtitle = "Catalogue et recherche (à venir)",
                accent = PrimaryBlue,
                onClick = onMedicamentsClick
            )
            CardPharmacien(
                icon = Icons.Default.Inventory,
                title = "Mon stock",
                subtitle = "Entrées / sorties (à venir)",
                accent = Color(0xFFB7791F),
                onClick = onStockClick
            )
        }
    }
}

@Composable
private fun CardPharmacien(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(16.dp))
            .border(1.dp, Color(0xFFE5EAF2), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(44.dp)
                .background(accent.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = TextInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = TextMuted, fontSize = 11.sp)
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = TextMuted
        )
    }
}