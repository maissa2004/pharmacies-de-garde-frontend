package tn.pharmaciesdegarde.ui.screens

import android.app.Activity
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tn.pharmaciesdegarde.R
import tn.pharmaciesdegarde.ui.LanguageManager
import tn.pharmaciesdegarde.ui.theme.*

@Composable
fun ProfilScreen(
    nom: String,
    email: String,
    onSelect: (UserTab) -> Unit,
    onLogout: () -> Unit,
    onNotificationsClick: () -> Unit = {}
) {
    var choixLangue by remember { mutableStateOf(false) }
    val initiales = nom.split(" ").filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.first().uppercase() }

    Scaffold(
        containerColor = BackgroundLight,
        topBar = {
            Row(
                Modifier.fillMaxWidth().background(Color.White).statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onSelect(UserTab.ACCUEIL) },
                    modifier = Modifier.border(1.dp, BorderLine, RoundedCornerShape(14.dp))
                ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = TextInk) }
                Spacer(Modifier.width(10.dp))
                Image(
                    painterResource(R.drawable.logo_pharmacie), contentDescription = null,
                    modifier = Modifier.size(40.dp).clip(CircleShape)
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.titre_app), color = TextMuted,
                            fontSize = 10.sp, fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(6.dp))
                        Etiquette("MVP", PrimaryBlue)
                    }
                    Text(
                        stringResource(R.string.mon_espace), color = TextInk,
                        fontSize = 18.sp, fontWeight = FontWeight.ExtraBold
                    )
                }
                Box(
                    Modifier.size(42.dp).background(PrimaryBlue, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Outlined.Person, contentDescription = null, tint = Color.White) }
            }
        },
        bottomBar = { UserBottomBar(UserTab.PROFIL, onSelect) }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Carte utilisateur
            Row(
                Modifier.fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(listOf(Color(0xFF1B548A), PrimaryBlue)),
                        RoundedCornerShape(20.dp)
                    )
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(48.dp).background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) { Text(initiales, color = Color.White, fontWeight = FontWeight.Bold) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(nom.ifBlank { "—" }, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(email, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.White)
            }

            Section(R.string.mon_application)
            Bloc {
                Ligne(Icons.Outlined.NearMe, R.string.localisation, R.string.localisation_detail)
                Ligne(
                    Icons.Outlined.Notifications, R.string.notifications, R.string.notifications_detail,
                    "V2", Color(0xFFB7791F), onClick = onNotificationsClick
                )
                Ligne(Icons.Outlined.Schedule, R.string.rappels, R.string.rappels_detail, "V3", Color(0xFF7C3AED))
                Ligne(
                    Icons.Outlined.Palette, R.string.parametres, R.string.parametres_detail,
                    "V3", Color(0xFF7C3AED), onClick = { choixLangue = true }
                )
            }

            Section(R.string.prototype)
            Bloc {
                Ligne(Icons.Outlined.MonitorHeart, R.string.etats, R.string.etats_detail)
                Ligne(Icons.Outlined.Group, R.string.changer_espace, R.string.changer_espace_detail)
            }

            Section(R.string.compte)
            Bloc(Color(0xFFFDECEC)) {
                Ligne(
                    Icons.Default.Close, R.string.deconnexion, R.string.deconnexion_detail,
                    teinte = RedClosed, fondIcone = Color.White, onClick = onLogout
                )
            }
        }
    }

    if (choixLangue) DialogueLangue { choixLangue = false }
}

@Composable
private fun Section(titre: Int) {
    Text(stringResource(titre), color = TextInk, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
}

@Composable
private fun Bloc(fond: Color = Color.White, contenu: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(fond)
            .border(1.dp, BorderLine, RoundedCornerShape(18.dp)),
        content = contenu
    )
}

@Composable
private fun Etiquette(texte: String, couleur: Color) {
    Text(
        texte, color = couleur, fontSize = 9.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.background(couleur.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

@Composable
private fun Ligne(
    icone: ImageVector,
    titre: Int,
    detail: Int,
    etiquette: String? = null,
    couleurEtiquette: Color = PrimaryBlue,
    teinte: Color = PrimaryBlue,
    fondIcone: Color = PrimaryBlueSoft,
    onClick: () -> Unit = {}
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(42.dp).background(fondIcone, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) { Icon(icone, contentDescription = null, tint = teinte) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(titre), color = if (teinte == RedClosed) RedClosed else TextInk,
                fontSize = 13.sp, fontWeight = FontWeight.Bold
            )
            Text(stringResource(detail), color = TextMuted, fontSize = 11.sp)
        }
        etiquette?.let { Etiquette(it, couleurEtiquette) }
        Spacer(Modifier.width(8.dp))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextMuted)
    }
}

@Composable
private fun DialogueLangue(onFermer: () -> Unit) {
    val context = LocalContext.current
    val langue = LocalConfiguration.current.locales[0].language
        .takeIf { it == "ar" || it == "en" } ?: "fr"

    AlertDialog(
        onDismissRequest = onFermer,
        title = { Text(stringResource(R.string.langue)) },
        text = {
            Column {
                listOf("fr" to "Français", "ar" to "العربية", "en" to "English").forEach { (code, label) ->
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable {
                                onFermer()
                                if (code != langue) LanguageManager.changer(context as Activity, code)
                            }
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, Modifier.weight(1f))
                        RadioButton(selected = code == langue, onClick = null)
                    }
                }
            }
        },
        confirmButton = {}
    )
}