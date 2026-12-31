package tn.pharmaciesdegarde.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tn.pharmaciesdegarde.ui.theme.*

@Composable
fun SignalementCard(
    pharmacieId: Long,
    onSignaler: (type: String, onSuccess: () -> Unit) -> Unit
) {
    // Le choix n'est coloré qu'après une réponse positive du serveur
    var choix by rememberSaveable(pharmacieId) { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(listOf(GreenSoft, PrimaryBlueSoft)),
                RoundedCornerShape(20.dp)
            )
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).background(MaterialTheme.colorScheme.surface, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Campaign, contentDescription = null, tint = PrimaryBlue)
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    "Vous êtes sur place ?",
                    color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold
                )
                Text(
                    if (choix == null) "Aidez les autres en un seul geste"
                    else "Merci pour votre contribution !",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TuileSignalement(
                titre = "Ouverte", detail = "J'ai pu entrer",
                icon = Icons.Default.Check, couleur = GreenPharmacy,
                selected = choix == "OUVERTE", modifier = Modifier.weight(1f)
            ) { onSignaler("OUVERTE") { choix = "OUVERTE" } }

            TuileSignalement(
                titre = "Fermée", detail = "Porte close",
                icon = Icons.Default.Close, couleur = RedClosed,
                selected = choix == "FERMEE", modifier = Modifier.weight(1f)
            ) { onSignaler("FERMEE") { choix = "FERMEE" } }
        }
    }
}

@Composable
private fun TuileSignalement(
    titre: String,
    detail: String,
    icon: ImageVector,
    couleur: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    // Petit effet de rebond à l'appui
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "scale"
    )
    val fond by animateColorAsState(if (selected) couleur else Color.White, label = "fond")
    val texte by animateColorAsState(if (selected) Color.White else MaterialTheme.colorScheme.onSurface, label = "texte")

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        color = fond,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, couleur.copy(alpha = 0.4f)),
        shadowElevation = 3.dp,
        modifier = modifier.graphicsLayer { scaleX = scale; scaleY = scale }
    ) {
        Column(
            Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .size(46.dp)
                    .background(
                        if (selected) Color.White else couleur.copy(alpha = 0.12f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = couleur, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(titre, color = texte, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(detail, color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        }
    }
}