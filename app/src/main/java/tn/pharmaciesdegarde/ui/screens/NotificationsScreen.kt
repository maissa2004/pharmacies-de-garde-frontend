package tn.pharmaciesdegarde.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import tn.pharmaciesdegarde.data.remote.NotificationDto
import tn.pharmaciesdegarde.data.repository.MedicamentRepository
import tn.pharmaciesdegarde.ui.theme.*

@HiltViewModel
class NotificationsViewModel @Inject constructor(private val repo: MedicamentRepository) : ViewModel() {
    val items = MutableStateFlow<List<NotificationDto>>(emptyList())
    val error = MutableStateFlow<String?>(null)
    val loading = MutableStateFlow(true)

    init { charger() }

    fun charger() {
        viewModelScope.launch {
            loading.value = true
            error.value = null
            repo.notifications()
                .onSuccess { items.value = it }
                .onFailure { error.value = it.message ?: "Chargement impossible" }
            loading.value = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    onPharmacieClick: (Long) -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel()
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()

    val aujourdhui = LocalDate.now().toString()
    val hier = LocalDate.now().minusDays(1).toString()
    // La date du serveur est au format ISO : "2026-12-29T14:30:00"
    val groupes = items.sortedByDescending { it.date }.groupBy {
        when (it.date.take(10)) {
            aujourdhui -> "Aujourd’hui"
            hier -> "Hier"
            else -> "Plus tôt"
        }
    }

    Scaffold(
        containerColor = Color.White,
        topBar = {
            TopAppBar(
                title = { Text("Notifications", color = TextInk, fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
            when {
                loading -> CircularProgressIndicator()
                error != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error.orEmpty(), color = RedClosed)
                    TextButton(onClick = viewModel::charger) { Text("Réessayer") }
                }
                items.isEmpty() -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.NotificationsNone, null, tint = PrimaryBlue, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Aucune notification", color = TextInk, fontWeight = FontWeight.Bold)
                }
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)
                ) {
                    groupes.forEach { (jour, liste) ->
                        stickyHeader(key = jour) {
                            Text(
                                jour,
                                Modifier.fillMaxWidth().background(Color.White).padding(vertical = 10.dp),
                                color = TextInk, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold
                            )
                        }
                        items(liste, key = { it.id }) { n ->
                            LigneNotif(n, dernier = n.id == liste.last().id, ancien = jour == "Plus tôt") {
                                onPharmacieClick(n.pharmacieId)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Une étape du fil : pastille reliée à la suivante, puis la bulle. */
@Composable
private fun LigneNotif(n: NotificationDto, dernier: Boolean, ancien: Boolean, onClick: () -> Unit) {
    // Le type est déduit du texte du message
    val texte = n.message.lowercase()
    val (icone, couleur) = when {
        "garde" in texte -> Icons.Default.LocalPharmacy to PrimaryBlue
        "ferm" in texte -> Icons.Default.Close to RedClosed
        "ouvert" in texte -> Icons.Default.Check to GreenPharmacy
        else -> Icons.Default.Notifications to PrimaryBlue
    }
    val date = runCatching { LocalDateTime.parse(n.date) }.getOrNull()
    val moment = when {
        date == null -> n.date.take(16).replace('T', ' ')
        ancien -> "%02d/%02d".format(date.dayOfMonth, date.monthValue)
        else -> "%02d:%02d".format(date.hour, date.minute)
    }

    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(
            Modifier.width(40.dp).fillMaxHeight().drawBehind {
                if (!dernier) drawLine(
                    Color(0xFFE5EAF2),
                    Offset(size.width / 2, 40.dp.toPx()),
                    Offset(size.width / 2, size.height),
                    2.dp.toPx()
                )
            }
        ) {
            Box(Modifier.size(40.dp).background(couleur, CircleShape), Alignment.Center) {
                Icon(icone, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(
            Modifier
                .weight(1f)
                .padding(bottom = 10.dp)
                .clip(RoundedCornerShape(4.dp, 18.dp, 18.dp, 18.dp))
                .background(couleur.copy(alpha = 0.08f))
                .clickable(onClick = onClick)
                .padding(12.dp)
        ) {
            Text(n.message, color = TextInk, fontSize = 14.sp, lineHeight = 20.sp)
            Spacer(Modifier.height(4.dp))
            Text(moment, color = TextMuted, fontSize = 11.sp)
        }
    }
}