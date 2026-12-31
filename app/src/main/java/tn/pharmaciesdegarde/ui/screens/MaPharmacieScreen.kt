package tn.pharmaciesdegarde.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import tn.pharmaciesdegarde.R
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import java.io.File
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
    val context = LocalContext.current
    var showEdit by remember { mutableStateOf(false) }
    var showAddGarde by remember { mutableStateOf(false) }
    var editingGarde by remember { mutableStateOf<GardeDto?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
            val ext = when {
                mime.contains("png") -> "png"
                mime.contains("webp") -> "webp"
                else -> "jpg"
            }
            runCatching {
                val tmp = File(context.cacheDir, "photo_ph_${System.currentTimeMillis()}.$ext")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tmp.outputStream().use { out -> input.copyTo(out) }
                }
                if (tmp.length() > 0L) tmp else null
            }.getOrNull()?.let { viewModel.updatePhoto(it) }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f), MaterialTheme.colorScheme.surface)))
                    .statusBarsPadding()
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Retour", tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column {
                        Text(
                            "ESPACE PHARMACIEN",
                            color = GreenPharmacy,
                            fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
                        )
                        Text(
                            stringResource(R.string.ma_pharmacie), color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 18.sp, fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        floatingActionButton = {
            if (state.pharmacie != null) {
                ExtendedFloatingActionButton(
                    onClick = { viewModel.clearError(); showAddGarde = true },
                    containerColor = GreenPharmacy,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.ajouter_garde_titre), fontWeight = FontWeight.Bold) }
                )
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
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "Aucune pharmacie associée",
                        color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Contactez l'administrateur pour associer une pharmacie à votre compte.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp
                    )
                }

                state.pharmacie != null -> {
                    StatutBadge(state.pharmacie!!.statut)
                    Spacer(Modifier.height(10.dp))

                    val photoPath = state.pharmacie!!.photo
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(PrimaryBlueSoft)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                            .clickable(enabled = !state.saving) { photoPicker.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        if (!photoPath.isNullOrBlank()) {
                            val modelUrl = if (photoPath.startsWith("http")) photoPath
                            else "http://192.168.8.9:8081$photoPath"
                            AsyncImage(
                                model = modelUrl,
                                contentDescription = state.pharmacie!!.nom,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(34.dp))
                                Spacer(Modifier.height(6.dp))
                                Text("Ajouter une photo", color = PrimaryBlue, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (!photoPath.isNullOrBlank()) {
                            Row(
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black.copy(alpha = 0.6f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.changer_photo), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    PharmacieDetail(
                        p = state.pharmacie!!,
                        gardes = state.gardes,
                        onEdit = { showEdit = true },
                        onGardeClick = { g -> viewModel.clearError(); editingGarde = g }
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
            containerColor = MaterialTheme.colorScheme.surface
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

    if (showAddGarde && state.pharmacie != null) {
        ModalBottomSheet(
            onDismissRequest = { showAddGarde = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            AddGardeForm(
                initial = null,
                saving = state.saving,
                error = state.error,
                onClose = { showAddGarde = false },
                onTyping = viewModel::clearError,
                onSubmit = { debut, fin, type ->
                    viewModel.addGarde(debut, fin, type) { showAddGarde = false }
                }
            )
        }
    }

    editingGarde?.let { target ->
        ModalBottomSheet(
            onDismissRequest = { editingGarde = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            AddGardeForm(
                initial = target,
                saving = state.saving,
                error = state.error,
                onClose = { editingGarde = null },
                onTyping = viewModel::clearError,
                onSubmit = { debut, fin, type ->
                    viewModel.updateGarde(target.id, debut, fin, type) { editingGarde = null }
                },
                onDelete = {
                    viewModel.deleteGarde(target.id) { editingGarde = null }
                }
            )
        }
    }

    state.message?.let { msg ->
        AlertDialog(
            onDismissRequest = viewModel::clearMessage,
            title = { Text(stringResource(R.string.ma_pharmacie)) },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = viewModel::clearMessage) { Text("OK") } }
        )
    }
}

@Composable
private fun PharmacieDetail(
    p: PharmacieDto,
    gardes: List<GardeDto>,
    onEdit: () -> Unit,
    onGardeClick: (GardeDto) -> Unit = {}
) {
    val now = remember { LocalDateTime.now() }
    val current = gardes.firstOrNull {
        val d = LocalDateTime.parse(it.dateDebut)
        val f = LocalDateTime.parse(it.dateFin)
        !d.isAfter(now) && !f.isBefore(now)
    }

    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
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
                    p.nom, color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "${p.adresse}, ${p.ville}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp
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
                    if (open) GreenSoft else MaterialTheme.colorScheme.surfaceVariant,
                    RoundedCornerShape(10.dp)
                )
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .background(
                        if (open) GreenPharmacy else MaterialTheme.colorScheme.onSurfaceVariant,
                        RoundedCornerShape(4.dp)
                    )
            )
            Spacer(Modifier.width(8.dp))
            Text(
                if (open) "DE GARDE MAINTENANT" else stringResource(R.string.pas_de_garde_moment),
                color = if (open) GreenPharmacy else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp, fontWeight = FontWeight.Bold
            )
        }
    }

    Spacer(Modifier.height(12.dp))

    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Text(
            stringResource(R.string.informations_titre),
            color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(12.dp))

        InfoRow(Icons.Default.Phone, stringResource(R.string.telephone_label), p.telephone, PrimaryBlue)
        p.horaires?.takeIf { it.isNotBlank() }?.let {
            Spacer(Modifier.height(12.dp))
            InfoRow(Icons.Default.Schedule, stringResource(R.string.horaires_label), it, PrimaryBlue)
        }
        Spacer(Modifier.height(12.dp))
        InfoRow(
            Icons.Default.CalendarToday, stringResource(R.string.garde_en_cours),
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
                color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "(${gardes.size})",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            gardes.forEach { g ->
                val type = TypeGarde.from(g.type)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                        .clickable { onGardeClick(g) }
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp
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
            Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            Spacer(Modifier.height(2.dp))
            Text(value, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
                    color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Mettez à jour les informations de votre établissement",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp
                )
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "Fermer", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            "Informations générales",
            color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold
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
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = PrimaryBlue,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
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
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = PrimaryBlue,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = telephone,
            onValueChange = { telephone = it; onTyping() },
            label = { Text(stringResource(R.string.telephone_label)) },
            placeholder = { Text("+216 XX XXX XXX") },
            leadingIcon = {
                Icon(Icons.Default.Phone, contentDescription = null, tint = PrimaryBlue)
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = PrimaryBlue,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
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
                stringResource(R.string.horaires_label),
                color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold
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
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = PrimaryBlue,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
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
                    Text(stringResource(R.string.enregistrer), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddGardeForm(
    initial: GardeDto? = null,
    saving: Boolean,
    error: String?,
    onClose: () -> Unit,
    onTyping: () -> Unit,
    onSubmit: (LocalDateTime?, LocalDateTime?, TypeGarde?) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var debut by remember(initial?.id) {
        mutableStateOf(initial?.let { runCatching { LocalDateTime.parse(it.dateDebut) }.getOrNull() })
    }
    var fin by remember(initial?.id) {
        mutableStateOf(initial?.let { runCatching { LocalDateTime.parse(it.dateFin) }.getOrNull() })
    }
    var type by remember(initial?.id) {
        mutableStateOf<TypeGarde?>(initial?.let { TypeGarde.from(it.type) } ?: TypeGarde.JOUR)
    }
    var typeExpanded by remember { mutableStateOf(false) }

    fun pickDateTime(current: LocalDateTime?, onPicked: (LocalDateTime) -> Unit) {
        val base = current ?: LocalDateTime.now()
        DatePickerDialog(
            context,
            { _, y, m, d ->
                TimePickerDialog(
                    context,
                    { _, h, min -> onPicked(LocalDateTime.of(y, m + 1, d, h, min)) },
                    base.hour, base.minute, true
                ).show()
            },
            base.year, base.monthValue - 1, base.dayOfMonth
        ).show()
    }

    val fmt = remember { java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm") }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (initial == null) stringResource(R.string.ajouter_garde_titre) else stringResource(R.string.modifier_garde_titre),
                color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "Fermer", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Box {
            OutlinedTextField(
                value = debut?.format(fmt) ?: "",
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.debut_garde)) },
                placeholder = { Text("Choisir date et heure") },
                trailingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null) },
                modifier = Modifier.fillMaxWidth()
            )
            Box(Modifier.matchParentSize().clickable { pickDateTime(debut) { debut = it; onTyping() } })
        }

        Box {
            OutlinedTextField(
                value = fin?.format(fmt) ?: "",
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.fin_garde)) },
                placeholder = { Text("Choisir date et heure") },
                trailingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null) },
                modifier = Modifier.fillMaxWidth()
            )
            Box(Modifier.matchParentSize().clickable { pickDateTime(fin) { fin = it; onTyping() } })
        }

        ExposedDropdownMenuBox(
            expanded = typeExpanded,
            onExpandedChange = { typeExpanded = it }
        ) {
            OutlinedTextField(
                value = type?.label ?: "",
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.type_de_garde)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(typeExpanded) },
                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = typeExpanded,
                onDismissRequest = { typeExpanded = false }
            ) {
                TypeGarde.entries.forEach { t ->
                    DropdownMenuItem(
                        text = { Text(t.label) },
                        onClick = { type = t; typeExpanded = false; onTyping() }
                    )
                }
            }
        }

        error?.let { Text(it, color = RedClosed, fontSize = 12.sp) }

        if (onDelete != null) {
            TextButton(
                onClick = onDelete,
                enabled = !saving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Supprimer cette garde", color = RedClosed, fontWeight = FontWeight.Bold)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onClose,
                enabled = !saving,
                modifier = Modifier.weight(1f).height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Annuler", fontWeight = FontWeight.SemiBold) }
            Button(
                onClick = { onSubmit(debut, fin, type) },
                enabled = !saving && debut != null && fin != null && type != null,
                modifier = Modifier.weight(1f).height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GreenPharmacy)
            ) {
                if (saving) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                else Text(stringResource(R.string.enregistrer), fontWeight = FontWeight.Bold)
            }
        }
    }
}