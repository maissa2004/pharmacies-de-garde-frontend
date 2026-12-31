package tn.pharmaciesdegarde.ui.screens

import android.app.Activity
import androidx.annotation.StringRes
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tn.pharmaciesdegarde.R
import tn.pharmaciesdegarde.ui.LanguageManager
import tn.pharmaciesdegarde.ui.theme.*
import tn.pharmaciesdegarde.viewmodel.SessionViewModel

@Composable
fun ProfilScreen(
    nom: String,
    email: String,
    onSelect: (UserTab) -> Unit = {},
    onLogout: () -> Unit,
    onNotificationsClick: () -> Unit = {},
    onBack: () -> Unit = { onSelect(UserTab.ACCUEIL) },
    @StringRes espaceLabelRes: Int = R.string.mon_espace,
    showUserOnlyItems: Boolean = true,
    bottomBar: @Composable () -> Unit = { UserBottomBar(UserTab.PROFIL, onSelect) },
    sessionViewModel: SessionViewModel = hiltViewModel()
) {
    var choixLangue by remember { mutableStateOf(false) }
    var choixTheme by remember { mutableStateOf(false) }
    var showInfosDialog by remember { mutableStateOf(false) }
    val themeMode by ThemeManager.mode.collectAsStateWithLifecycle()
    val isDark = LocalIsDarkTheme.current

    val initiales = nom.split(" ").filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "U" }

    val themeLabelRes = when (themeMode) {
        ThemeMode.LIGHT -> R.string.theme_clair
        ThemeMode.DARK -> R.string.theme_sombre
        ThemeMode.SYSTEM -> R.string.theme_systeme
    }
    val langueActuelle = LocalConfiguration.current.locales[0].language
        .takeIf { it == "ar" || it == "en" } ?: "fr"
    val langueNom = when (langueActuelle) {
        "ar" -> "العربية"
        "en" -> "English"
        else -> "Français"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.width(10.dp))
                Image(
                    painterResource(R.drawable.logo_pharmacie),
                    contentDescription = null,
                    modifier = Modifier.size(40.dp).clip(CircleShape)
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.titre_app),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        stringResource(espaceLabelRes),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Box(
                    Modifier.size(42.dp).background(PrimaryBlue, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Outlined.Person, contentDescription = null, tint = Color.White) }
            }
        },
        bottomBar = bottomBar
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Carte utilisateur (cliquable pour voir / modifier ses informations)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.horizontalGradient(listOf(Color(0xFF1B548A), PrimaryBlue)),
                        RoundedCornerShape(20.dp)
                    )
                    .clickable { showInfosDialog = true }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(48.dp).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.18f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) { Text(initiales, color = Color.White, fontWeight = FontWeight.Bold) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(nom.ifBlank { "—" }, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(email, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                }
                Icon(Icons.Outlined.Edit, contentDescription = null, tint = Color.White)
            }

            if (showUserOnlyItems) {
                Section(R.string.mon_application)
                Bloc {
                    Ligne(Icons.Outlined.NearMe, R.string.localisation, R.string.localisation_detail)
                    Ligne(
                        Icons.Outlined.Notifications, R.string.notifications, R.string.notifications_detail,
                        onClick = onNotificationsClick
                    )
                }
            }

            Section(R.string.parametres)
            Bloc {
                Ligne(
                    icone = Icons.Outlined.DarkMode,
                    titre = R.string.theme_app,
                    detailText = stringResource(themeLabelRes),
                    onClick = { choixTheme = true }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Ligne(
                    icone = Icons.Outlined.Language,
                    titre = R.string.langue,
                    detailText = langueNom,
                    onClick = { choixLangue = true }
                )
            }

            Section(R.string.compte)
            Bloc {
                Ligne(
                    icone = Icons.Outlined.Person,
                    titre = R.string.mes_informations,
                    detailText = nom.ifBlank { email },
                    onClick = { showInfosDialog = true }
                )
            }

            val logoutBg = if (isDark) Color(0xFF3B181C) else Color(0xFFFDECEC)
            val logoutIconBg = if (isDark) Color(0xFF2B1215) else Color.White
            Bloc(logoutBg) {
                Ligne(
                    Icons.Default.Close, R.string.deconnexion, R.string.deconnexion_detail,
                    teinte = RedClosed, fondIcone = logoutIconBg, onClick = onLogout
                )
            }
        }
    }

    if (showInfosDialog) {
        DialogueInfos(
            nomInitial = nom,
            email = email,
            onDismiss = { showInfosDialog = false },
            onSave = { newNom, oldPwd, newPwd, onDone, onErr ->
                sessionViewModel.updateProfile(
                    newNom = newNom,
                    ancienMotDePasse = oldPwd,
                    nouveauMotDePasse = newPwd,
                    onSuccess = {
                        onDone()
                        showInfosDialog = false
                    },
                    onError = onErr
                )
            }
        )
    }

    if (choixTheme) DialogueTheme(themeMode) { choixTheme = false }
    if (choixLangue) DialogueLangue { choixLangue = false }
}

@Composable
private fun Section(@StringRes titre: Int) {
    Text(
        stringResource(titre),
        color = MaterialTheme.colorScheme.onBackground,
        fontSize = 15.sp,
        fontWeight = FontWeight.ExtraBold
    )
}

@Composable
private fun Bloc(
    fond: Color = MaterialTheme.colorScheme.surface,
    contenu: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(fond)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
        content = contenu
    )
}

@Composable
private fun Ligne(
    icone: ImageVector,
    @StringRes titre: Int,
    @StringRes detail: Int? = null,
    teinte: Color = PrimaryBlue,
    fondIcone: Color = if (LocalIsDarkTheme.current) Color(0xFF1A2B3C) else PrimaryBlueSoft,
    detailText: String? = null,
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
                stringResource(titre),
                color = if (teinte == RedClosed) RedClosed else MaterialTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            val sub = detailText ?: detail?.let { stringResource(it) } ?: ""
            Text(sub, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DialogueInfos(
    nomInitial: String,
    email: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, () -> Unit, (String) -> Unit) -> Unit
) {
    var nom by remember(nomInitial) { mutableStateOf(nomInitial) }
    var ancienMdp by remember { mutableStateOf("") }
    var nouveauMdp by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(stringResource(R.string.mes_informations)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = nom,
                    onValueChange = { nom = it; errorMsg = null },
                    label = { Text(stringResource(R.string.nom)) },
                    singleLine = true,
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = { Text(stringResource(R.string.email)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider()
                Text(
                    stringResource(R.string.changer_mdp_optionnel),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = ancienMdp,
                    onValueChange = { ancienMdp = it; errorMsg = null },
                    label = { Text(stringResource(R.string.ancien_mdp)) },
                    singleLine = true,
                    enabled = !saving,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nouveauMdp,
                    onValueChange = { nouveauMdp = it; errorMsg = null },
                    label = { Text(stringResource(R.string.nouveau_mdp)) },
                    singleLine = true,
                    enabled = !saving,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let {
                    Text(it, color = RedClosed, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    saving = true
                    errorMsg = null
                    onSave(
                        nom,
                        ancienMdp,
                        nouveauMdp,
                        { saving = false },
                        { msg -> saving = false; errorMsg = msg }
                    )
                },
                enabled = !saving && nom.trim().length >= 2
            ) {
                if (saving) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.enregistrer), fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}

@Composable
private fun DialogueTheme(current: ThemeMode, onFermer: () -> Unit) {
    val context = LocalContext.current
    val options = listOf(
        ThemeMode.LIGHT to R.string.theme_clair,
        ThemeMode.DARK to R.string.theme_sombre,
        ThemeMode.SYSTEM to R.string.theme_systeme
    )

    AlertDialog(
        onDismissRequest = onFermer,
        title = { Text(stringResource(R.string.theme_app)) },
        text = {
            Column {
                options.forEach { (mode, labelRes) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                ThemeManager.setMode(context, mode)
                                onFermer()
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(labelRes), Modifier.weight(1f))
                        RadioButton(selected = mode == current, onClick = null)
                    }
                }
            }
        },
        confirmButton = {}
    )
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
