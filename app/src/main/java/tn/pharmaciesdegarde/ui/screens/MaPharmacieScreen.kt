package tn.pharmaciesdegarde.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tn.pharmaciesdegarde.data.remote.GardeDto
import tn.pharmaciesdegarde.data.remote.PharmacieDto
import tn.pharmaciesdegarde.data.remote.TypeGarde
import tn.pharmaciesdegarde.ui.theme.*
import tn.pharmaciesdegarde.viewmodel.MaPharmacieViewModel
import java.time.LocalDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaPharmacieScreen(
    onBack: () -> Unit,
    viewModel: MaPharmacieViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showEdit by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = BackgroundLight,
        topBar = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(GreenSoft, Color.White)))
                    .statusBarsPadding()
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Retour", tint = TextInk
                        )
                    }
                    Column {
                        Text(
                            "ESPACE PHARMACIEN",
                            color = GreenPharmacy,
                            fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
                        )
                        Text(
                            "Ma pharmacie", color = TextInk,
                            fontSize = 18.sp, fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                HorizontalDivider(color = Color(0xFFE5EAF2))
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState())
        ) {
            when {
                state.loading -> Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) {
                    CircularProgressIndicator()
                }

                state.notAssociated -> Column(
                    Modifier.fillMaxWidth().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier
                            .size(72.dp)
                            .background(Color(0xFFF1F5F9), RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "Aucune pharmacie associée",
                        color = TextInk, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Contactez l'administrateur pour associer une pharmacie à votre compte.",
                        color = TextMuted, fontSize = 13.sp
                    )
                }

                state.pharmacie != null -> {
                    StatutBadge(state.pharmacie!!.statut)
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = viewModel::confirmerOuverture,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GreenPharmacy)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Je suis ouvert maintenant", fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(12.dp))
                    PharmacieDetail(
                        p = state.pharmacie!!,
                        gardes = state.gardes,
                        onEdit = { showEdit = true }
                    )
                }

                state.error != null -> Column(
                    Modifier.fillMaxWidth().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(state.error!!, color = RedClosed, fontSize = 13.sp)
                    TextButton(onClick = viewModel::load) { Text("Réessayer") }
                }
            }
        }
    }

    if (showEdit && state.pharmacie != null) {
        ModalBottomSheet(
            onDismissRequest = { showEdit = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White
        ) {
            EditForm(
                p = state.pharmacie!!,
                saving = state.saving,
                error = state.error,
                onClose = { showEdit = false },
                onSubmit = { nom, adresse, tel, horaires ->
                    viewModel.update(nom, adresse, tel, null, null, horaires) { showEdit = false }
                },
                onTyping = viewModel::clearError
            )
        }
    }

    state.message?.let { msg ->
        AlertDialog(
            onDismissRequest = viewModel::clearMessage,
            title = { Text("Ma pharmacie") },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = viewModel::clearMessage) { Text("OK") } }
        )
    }
}

@Composable
private fun PharmacieDetail(p: PharmacieDto, gardes: List<GardeDto>, onEdit: () -> Unit) {
    val now = remember { LocalDateTime.now() }
    val current = gardes.firstOrNull {
        val d = LocalDateTime.parse(it.dateDebut)
        val f = LocalDateTime.parse(it.dateFin)
        !d.isAfter(now) && !f.isBefore(now)
    }

    Column(
        Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(20.dp))
            .border(1.dp, GreenPharmacy.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(44.dp)
                    .background(GreenSoft, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = GreenPharmacy
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    p.nom, color = TextInk, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "${p.adresse}, ${p.ville}",
                    color = TextMuted, fontSize = 12.sp
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Modifier", tint = PrimaryBlue)
            }
        }

        Spacer(Modifier.height(12.dp))

        val open = current != null
        Row(
            Modifier
                .background(
                    if (open) GreenSoft else Color(0xFFF1F5F9),
                    RoundedCornerShape(10.dp)
                )
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .background(
                        if (open) GreenPharmacy else TextMuted,
                        RoundedCornerShape(4.dp)
                    )
            )
            Spacer(Modifier.width(8.dp))
            Text(
                if (open) "DE GARDE MAINTENANT" else "PAS DE GARDE EN CE MOMENT",
                color = if (open) GreenPharmacy else TextMuted,
                fontSize = 10.sp, fontWeight = FontWeight.Bold
            )
        }
    }

    Spacer(Modifier.height(12.dp))

    Column(
        Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(20.dp))
            .border(1.dp, Color(0xFFE5EAF2), RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Text(
            "Informations",
            color = TextInk, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(12.dp))

        InfoRow(Icons.Default.Phone, "Téléphone", p.telephone, PrimaryBlue)
        p.horaires?.takeIf { it.isNotBlank() }?.let {
            Spacer(Modifier.height(12.dp))
            InfoRow(Icons.Default.Schedule, "Horaires d'ouverture", it, PrimaryBlue)
        }
        Spacer(Modifier.height(12.dp))
        InfoRow(
            Icons.Default.CalendarToday, "Garde en cours",
            current?.let { "${TypeGarde.from(it.type).label} · ${it.dateDebut.take(16).replace('T', ' ')}" }
                ?: "Aucune garde en cours",
            PrimaryBlue
        )
    }

    if (gardes.isNotEmpty()) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Mes gardes",
                color = TextInk, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "(${gardes.size})",
                color = TextMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            gardes.forEach { g ->
                val type = TypeGarde.from(g.type)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(Color.White, RoundedCornerShape(14.dp))
                        .border(1.dp, Color(0xFFE5EAF2), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .background(PrimaryBlueSoft, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = PrimaryBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            type.label,
                            color = PrimaryBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${g.dateDebut.take(16).replace('T', ' ')} → ${g.dateFin.take(16).replace('T', ' ')}",
                            color = TextMuted, fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(
    icon: ImageVector,
    title: String,
    value: String,
    tint: Color
) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .size(36.dp)
                .background(tint.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = TextMuted, fontSize = 11.sp)
            Spacer(Modifier.height(2.dp))
            Text(value, color = TextInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun EditForm(
    p: PharmacieDto,
    saving: Boolean,
    error: String?,
    onClose: () -> Unit,
    onSubmit: (String, String, String, String?) -> Unit,
    onTyping: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    var nom by remember { mutableStateOf(p.nom) }
    var adresse by remember { mutableStateOf(p.adresse) }
    var telephone by remember { mutableStateOf(p.telephone) }
    var horaires by remember { mutableStateOf(p.horaires ?: "") }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 24.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Modifier ma pharmacie",
                    color = TextInk, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Mettez à jour les informations de votre établissement",
                    color = TextMuted, fontSize = 12.sp
                )
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "Fermer", tint = TextMuted)
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            "Informations générales",
            color = TextInk, fontSize = 13.sp, fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = nom,
            onValueChange = { nom = it; onTyping() },
            label = { Text("Nom de la pharmacie") },
            leadingIcon = {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = PrimaryBlue)
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = PrimaryBlue,
                unfocusedBorderColor = BorderLine
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = adresse,
            onValueChange = { adresse = it; onTyping() },
            label = { Text("Adresse") },
            leadingIcon = {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = PrimaryBlue)
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = PrimaryBlue,
                unfocusedBorderColor = BorderLine
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = telephone,
            onValueChange = { telephone = it; onTyping() },
            label = { Text("Téléphone") },
            placeholder = { Text("+216 XX XXX XXX") },
            leadingIcon = {
                Icon(Icons.Default.Phone, contentDescription = null, tint = PrimaryBlue)
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = PrimaryBlue,
                unfocusedBorderColor = BorderLine
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(20.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(28.dp)
                    .background(GreenSoft, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Schedule,
                    contentDescription = null,
                    tint = GreenPharmacy,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                "Horaires d'ouverture",
                color = TextInk, fontSize = 13.sp, fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = horaires,
            onValueChange = { horaires = it; onTyping() },
            label = { Text("Horaires") },
            placeholder = { Text("Ex. Lun–Sam 08:00–20:00") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = PrimaryBlue,
                unfocusedBorderColor = BorderLine
            ),
            modifier = Modifier.fillMaxWidth()
        )

        error?.let {
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFDECEC), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = RedClosed,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(it, color = RedClosed, fontSize = 12.sp)
            }
        }

        Spacer(Modifier.height(20.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onClose,
                enabled = !saving,
                modifier = Modifier.weight(1f).height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Annuler", fontWeight = FontWeight.SemiBold)
            }
            Button(
                onClick = {
                    focusManager.clearFocus()
                    onSubmit(nom, adresse, telephone, horaires.ifBlank { null })
                },
                enabled = !saving && nom.isNotBlank() && adresse.isNotBlank() && telephone.isNotBlank(),
                modifier = Modifier.weight(1f).height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (saving) {
                    CircularProgressIndicator(
                        Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Enregistrer", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}