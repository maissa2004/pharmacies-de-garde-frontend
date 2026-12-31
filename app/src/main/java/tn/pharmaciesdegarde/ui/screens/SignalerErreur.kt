package tn.pharmaciesdegarde.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import tn.pharmaciesdegarde.data.remote.*
import tn.pharmaciesdegarde.ui.theme.*

enum class Erreur(val label: String, val question: String) {
    TELEPHONE("Téléphone", "Quel est le bon numéro ?"),
    ADRESSE("Adresse", "Quelle est la bonne adresse ?"),
    HORAIRES("Horaires", "Quels sont les bons horaires ?"),
    POSITION("Position", "Où se trouve-t-elle vraiment ?"),
    NOM("Nom", "Quel est le bon nom ?"),
    N_EXISTE_PLUS("N'existe plus", "Que s'est-il passé ?"),
    AUTRE("Autre chose", "Décrivez l'erreur")
}

data class EnvoiUi(val envoi: Boolean = false, val ok: Boolean = false, val erreur: String? = null)

@HiltViewModel
class SignalerErreurViewModel @Inject constructor(
    private val api: ApiService,
    private val json: Json
) : ViewModel() {
    private val _state = MutableStateFlow(EnvoiUi())
    val state: StateFlow<EnvoiUi> = _state

    fun envoyer(pharmacieId: Long, type: Erreur, detail: String) {
        _state.value = EnvoiUi(envoi = true)
        viewModelScope.launch {
            runCatching { api.signalerErreur(pharmacieId, ErreurRequest(type.name, detail.trim().ifBlank { null })) }
                .onSuccess { _state.value = EnvoiUi(ok = true) }
                .onFailure { e ->
                    val http = e as? HttpException
                    val msg = http?.response()?.errorBody()?.string()
                        ?.let { runCatching { json.decodeFromString<ErrorResponse>(it).message }.getOrNull() }
                        ?: when {
                            http?.code() == 401 -> "Reconnectez-vous pour envoyer"
                            http != null -> "Erreur serveur (${http.code()})"
                            else -> "Impossible de joindre le serveur. Réessayez."
                        }
                    _state.value = EnvoiUi(erreur = msg)
                }
        }
    }

    fun reinitialiser() { _state.value = EnvoiUi() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignalerErreurSheet(
    p: PharmacieDto,
    initial: Erreur?,
    onClose: () -> Unit,
    viewModel: SignalerErreurViewModel = hiltViewModel()
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    var type by remember { mutableStateOf(initial) }
    var detail by remember { mutableStateOf("") }
    fun fermer() { viewModel.reinitialiser(); onClose() }

    ModalBottomSheet(
        onDismissRequest = { fermer() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding()
                .padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (ui.ok) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    CocheAnimee()
                    Text("Merci pour votre aide !", color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Un administrateur va vérifier cette information.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { fermer() }, Modifier.fillMaxWidth()) { Text("Fermer") }
                }
                return@Column
            }

            Text("Qu'est-ce qui ne va pas ?", color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Text(p.nom, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)

            Erreur.entries.chunked(2).forEach { ligne ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ligne.forEach { e ->
                        val choisi = type == e
                        val forme = RoundedCornerShape(14.dp)
                        Text(
                            e.label,
                            color = if (choisi) PrimaryBlue else MaterialTheme.colorScheme.onSurface,
                            fontSize = 13.sp,
                            fontWeight = if (choisi) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.weight(1f).clip(forme)
                                .background(if (choisi) PrimaryBlueSoft else MaterialTheme.colorScheme.background)
                                .border(1.dp, if (choisi) PrimaryBlue else MaterialTheme.colorScheme.outline, forme)
                                .clickable(enabled = !ui.envoi) { type = e; viewModel.reinitialiser() }
                                .padding(14.dp)
                        )
                    }
                    if (ligne.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            type?.let { t ->
                val actuelle = when (t) {
                    Erreur.TELEPHONE -> p.telephone
                    Erreur.ADRESSE -> "${p.adresse}, ${p.ville}"
                    Erreur.HORAIRES -> p.horaires ?: "Non renseignés"
                    Erreur.NOM -> p.nom
                    else -> null
                }
                actuelle?.let { Text("Affiché actuellement : $it", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp) }
                OutlinedTextField(
                    value = detail,
                    onValueChange = { if (it.length <= 300) detail = it },
                    label = { Text(t.question) },
                    supportingText = {
                        Text((if (t == Erreur.AUTRE) "Obligatoire" else "Facultatif") + " · ${detail.length}/300")
                    },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            ui.erreur?.let { Text(it, color = RedClosed, fontSize = 13.sp) }

            Button(
                onClick = { type?.let { viewModel.envoyer(p.id, it, detail) } },
                enabled = !ui.envoi && type != null && (type != Erreur.AUTRE || detail.isNotBlank()),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) { Text(if (ui.envoi) "Envoi…" else "Envoyer le signalement", fontWeight = FontWeight.Bold) }
        }
    }
}

// Le coin corné de la photo : « quelque chose cloche sur cette fiche »
@Composable
fun CoinCorne(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val bgColor = MaterialTheme.colorScheme.background
    Row(modifier.clickable(onClickLabel = "Signaler une erreur", onClick = onClick)) {
        Text(
            "Une info a changé ?",
            color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 10.dp, end = 6.dp)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )
        Canvas(Modifier.size(56.dp)) {
            val w = size.width
            val vide = Path().apply { moveTo(0f, 0f); lineTo(w, 0f); lineTo(w, w); close() }
            val pli = Path().apply { moveTo(0f, 0f); lineTo(0f, w); lineTo(w, w); close() }
            drawPath(vide, bgColor)
            drawPath(pli, Color.White)
            gribouillis(w * 0.14f, w * 0.72f, w * 0.4f)
        }
    }
}

// Marque de correcteur, placée à côté d'une information précise
@Composable
fun MarqueCorrection(onClick: () -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(10.dp))
            .clickable(onClickLabel = "Corriger cette information", onClick = onClick)
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Faux ?", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        Canvas(Modifier.size(width = 34.dp, height = 8.dp)) { gribouillis(0f, size.height / 2, size.width) }
    }
}

private fun DrawScope.gribouillis(x: Float, y: Float, largeur: Float) {
    val pas = largeur / 4
    val chemin = Path().apply {
        moveTo(x, y)
        repeat(4) { i ->
            val haut = if (i % 2 == 0) -pas / 2 else pas / 2
            quadraticTo(x + pas * i + pas / 2, y + haut, x + pas * (i + 1), y)
        }
    }
    drawPath(chemin, RedClosed, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
}

// La coche se dessine quand l'envoi réussit
@Composable
private fun CocheAnimee() {
    val trait = remember { Animatable(0f) }
    LaunchedEffect(Unit) { trait.animateTo(1f, tween(600)) }
    Canvas(Modifier.size(72.dp)) {
        val w = size.width
        val style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
        drawArc(GreenPharmacy, -90f, 360f * trait.value, false, style = style)
        val t = trait.value
        val a = Offset(w * .28f, w * .52f); val b = Offset(w * .44f, w * .68f); val c = Offset(w * .74f, w * .36f)
        drawLine(GreenPharmacy, a, lerp(a, b, (t * 2).coerceAtMost(1f)), style.width, StrokeCap.Round)
        if (t > .5f) drawLine(GreenPharmacy, b, lerp(b, c, (t - .5f) * 2), style.width, StrokeCap.Round)
    }
}