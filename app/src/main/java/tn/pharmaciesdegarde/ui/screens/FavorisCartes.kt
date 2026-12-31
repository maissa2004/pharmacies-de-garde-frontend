@file:android.annotation.SuppressLint("NewApi")
package tn.pharmaciesdegarde.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tn.pharmaciesdegarde.R
import tn.pharmaciesdegarde.data.remote.PharmacieDto
import java.time.LocalTime
import coil.compose.AsyncImage

private val Encre = Color(0xFF17362D)
private val Gris = Color(0xFF64766F)
private val Vert = Color(0xFF1F7A5C)
private val Coeur = Color(0xFF9B405C)

private enum class Look(val libelle: String, val fond: Color, val mur: Color, val fonce: Color) {
    OUVERTE("Ouverte", Color(0xFFDFF0E4), Color(0xFFEFD9A0), Color(0xFF1D5C45)),
    FERMEE("Fermée", Color(0xFFF5E0DC), Color(0xFFC58378), Color(0xFF7D4448)),
    VERIFIER("À vérifier", Color(0xFFF8EDD2), Color(0xFFE5C088), Color(0xFF80612F))
}

private fun look(statut: String) = when (statut) {
    "CONFIRMEE_PHARMACIE", "CONFIRMEE_OUVERTE", "DE_GARDE" -> Look.OUVERTE
    "FERMEE_PHARMACIE", "SIGNALEE_FERMEE", "CONFIRMEE_FERMEE" -> Look.FERMEE
    else -> Look.VERIFIER
}

/** Lit "08:30 - 18:00" ou "8h30–18h". Retourne des minutes, sinon null. */
private fun plage(horaires: String?): Pair<Int, Int>? {
    val m = Regex("""(\d{1,2})[:h](\d{2})?""").findAll(horaires.orEmpty())
        .map { it.groupValues[1].toInt() * 60 + (it.groupValues[2].toIntOrNull() ?: 0) }.toList()
    return if (m.size == 2 && m[0] < m[1] && m[1] <= 1440) m[0] to m[1] else null
}

@Composable
private fun Devanture(look: Look, modifier: Modifier) {
    Canvas(modifier.background(look.fond)) {
        // Dessin sur une grille de 100 x 80, centré en bas
        val u = minOf(size.width / 100f, size.height / 80f)
        val x0 = (size.width - 100 * u) / 2
        val y0 = size.height - 80 * u
        fun bloc(c: Color, x: Float, y: Float, l: Float, h: Float, r: Float = 1f) =
            drawRoundRect(c, Offset(x0 + x * u, y0 + y * u), Size(l * u, h * u), CornerRadius(r * u))

        bloc(look.mur, 18f, 24f, 64f, 52f)
        val toit = Path().apply {
            moveTo(x0 + 12 * u, y0 + 26 * u); lineTo(x0 + 24 * u, y0 + 14 * u)
            lineTo(x0 + 76 * u, y0 + 14 * u); lineTo(x0 + 88 * u, y0 + 26 * u); close()
        }
        drawPath(toit, look.fonce)
        bloc(look.fonce, 27f, 29f, 46f, 11f, 2f)
        bloc(Color.White, 32f, 33.5f, 7f, 2f)
        bloc(Color.White, 34.5f, 31f, 2f, 7f)
        bloc(Color.White.copy(alpha = 0.8f), 43f, 33.5f, 25f, 2f)
        repeat(8) { i -> bloc(if (i % 2 == 0) look.fonce else Color.White, 22f + i * 7f, 43f, 7f, 7f) }
        if (look == Look.FERMEE) {
            bloc(Color(0xFF9A7A78), 27f, 51f, 46f, 25f)
            repeat(6) { i -> bloc(Color(0xFFD9C3C0), 27f, 54f + i * 3.8f, 46f, 0.8f) }
        } else {
            listOf(27f, 57f).forEach { bloc(Color(0xFFFFF3BF), it, 53f, 16f, 17f, 2f) }
            bloc(look.fonce, 45f, 53f, 10f, 23f, 4f)
        }
        listOf(8f, 90f).forEach {
            bloc(Color(0xFF7E9B6B), it - 4, 56f, 10f, 14f, 6f)
            bloc(look.fonce, it - 2, 68f, 6f, 8f)
        }
    }
}

@Composable
private fun Pastille(p: PharmacieDto, modifier: Modifier = Modifier) {
    val l = look(p.statut)
    val label = when {
        p.statut == "DE_GARDE" -> stringResource(R.string.statut_de_garde)
        l == Look.OUVERTE -> stringResource(R.string.statut_ouverte)
        l == Look.FERMEE -> stringResource(R.string.statut_fermee)
        else -> stringResource(R.string.statut_a_verifier)
    }
    Text(
        label,
        modifier.clip(CircleShape).background(l.fond).padding(horizontal = 12.dp, vertical = 5.dp),
        color = l.fonce, fontSize = 11.sp, fontWeight = FontWeight.Bold
    )
}

@Composable
private fun BarreHoraires(horaires: String?, repere: Boolean = false) {
    val p = plage(horaires)
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val markerColor = MaterialTheme.colorScheme.onSurface
    Canvas(Modifier.fillMaxWidth().height(if (repere) 16.dp else 7.dp)) {
        val h = 7.dp.toPx()
        val y = (size.height - h) / 2
        drawRoundRect(trackColor, Offset(0f, y), Size(size.width, h), CornerRadius(h))
        if (p != null) drawRoundRect(
            Vert, Offset(size.width * p.first / 1440f, y),
            Size(size.width * (p.second - p.first) / 1440f, h), CornerRadius(h)
        )
        if (repere) {
            val x = size.width * LocalTime.now().toSecondOfDay() / 86400f
            drawLine(markerColor, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx())
        }
    }
}

@Composable
private fun Infos(p: PharmacieDto, onFiche: () -> Unit) {
    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(p.nom, color = MaterialTheme.colorScheme.onSurface, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold,
            minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.LocationOn, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(p.ville, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(if (plage(p.horaires) != null) p.horaires!! else stringResource(R.string.horaires_a_confirmer),
            color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        BarreHoraires(p.horaires)
        TextButton(onClick = onFiche, contentPadding = PaddingValues(0.dp)) {
            Text(stringResource(R.string.voir_la_fiche), color = Vert, fontWeight = FontWeight.Bold)
        }
    }
}

/** large = true : carte horizontale pleine largeur (la première). */
@Composable
fun CarteFavori(
    p: PharmacieDto,
    large: Boolean,
    onFiche: () -> Unit,
    onRetirer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val image: @Composable (Modifier) -> Unit = { m ->
        Box(m) {
            Visuel(p, Modifier.matchParentSize())
            IconButton(
                onClick = onRetirer,
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(40.dp)
                    .clip(CircleShape).background(MaterialTheme.colorScheme.surface)
            ) { Icon(Icons.Default.Favorite, "Retirer des favoris", tint = Coeur) }
            Pastille(p, Modifier.align(Alignment.BottomStart).padding(10.dp))
        }
    }
    Card(
        onClick = onFiche, modifier = modifier, shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        if (large) Row(Modifier.height(IntrinsicSize.Min)) {
            image(Modifier.weight(0.43f).fillMaxHeight())
            Box(Modifier.weight(0.57f)) { Infos(p, onFiche) }
        } else Column {
            image(Modifier.fillMaxWidth().height(140.dp))
            Infos(p, onFiche)
        }
    }
}

/** Fiche rapide en bas de l'écran. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FicheFavori(
    p: PharmacieDto,
    onFermer: () -> Unit,
    onFicheComplete: () -> Unit,
    onRetirer: () -> Unit,
    onAppeler: () -> Unit,
    onItineraire: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onFermer, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            Visuel(p, Modifier.fillMaxWidth().height(180.dp))
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Pastille(p)
                Text(p.nom, color = MaterialTheme.colorScheme.onSurface, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                Text("${p.adresse}, ${p.ville}, ${p.gouvernorat}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(stringResource(R.string.horaires_du_jour), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    Text(p.horaires?.ifBlank { null } ?: stringResource(R.string.horaires_a_confirmer), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    BarreHoraires(p.horaires, repere = true)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("00 h", "06 h", "12 h", "18 h", "24 h").forEach {
                            Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onAppeler, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.appeler)) }
                    OutlinedButton(onClick = onItineraire, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.itineraire)) }
                }
                Button(
                    onClick = onFicheComplete, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Vert)
                ) { Text(stringResource(R.string.voir_fiche_complete)) }
                TextButton(onClick = onRetirer) { Text(stringResource(R.string.retirer_favoris), color = Coeur) }
            }
        }
    }

}
private const val SERVEUR = "http://192.168.8.9:8081/" // à adapter à votre serveur

@Composable
private fun Visuel(p: PharmacieDto, modifier: Modifier) {
    Box(modifier) {
        Devanture(look(p.statut), Modifier.fillMaxSize())
        p.photo?.takeIf { it.isNotBlank() }?.let { photo ->
            AsyncImage(
                model = if (photo.startsWith("http")) photo else SERVEUR + photo,
                contentDescription = "Photo de ${p.nom}",
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}