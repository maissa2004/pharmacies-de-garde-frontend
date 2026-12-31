package tn.pharmaciesdegarde.ui.screens

import android.util.Patterns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tn.pharmaciesdegarde.R
import tn.pharmaciesdegarde.ui.theme.*
import tn.pharmaciesdegarde.viewmodel.AuthViewModel
import java.io.File

@Composable
fun RegisterScreen(
    onSuccess: (String) -> Unit,
    onGoLogin: () -> Unit,
    onBack: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uploading by viewModel.uploading.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current

    var role by rememberSaveable { mutableStateOf(AuthRole.UTILISATEUR) }
    var nom by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var numeroAutorisation by rememberSaveable { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var pharmacienSent by remember { mutableStateOf(false) }

    var justificatifFile by remember { mutableStateOf<File?>(null) }
    var justificatifUrl by remember { mutableStateOf<String?>(null) }

    val nomError = if (nom.trim().length < 2) "Entrez votre nom complet" else null
    val emailError = if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) "Adresse e-mail invalide" else null
    val passwordError = if (password.length < 8) "8 caractères minimum" else null
    val confirmError = when {
        confirm.isEmpty() -> "Confirmez votre mot de passe"
        confirm != password -> "Les mots de passe ne correspondent pas"
        else -> null
    }
    val numError = if (role == AuthRole.PHARMACIEN && numeroAutorisation.trim().isBlank())
        "Le numéro d'autorisation est obligatoire" else null
    val justificatifError = if (role == AuthRole.PHARMACIEN && justificatifUrl == null)
        "Le justificatif est obligatoire" else null

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val input = context.contentResolver.openInputStream(uri)
            if (input == null) {
                justificatifUrl = null
                return@rememberLauncherForActivityResult
            }

            // Récupérer l'extension depuis le MIME de l'URI (sinon le backend refuse)
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            val ext = when {
                mime.contains("pdf") -> "pdf"
                mime.contains("png") -> "png"
                mime.contains("jpeg") || mime.contains("jpg") -> "jpg"
                mime.contains("webp") -> "webp"
                else -> "bin"
            }

            val temp = File(context.cacheDir, "justificatif_${System.currentTimeMillis()}.$ext")
            temp.outputStream().use { out -> input.copyTo(out) }
            input.close()

            // Vérifier que le fichier n'est pas vide avant d'envoyer
            if (temp.length() == 0L) {
                justificatifUrl = null
                return@rememberLauncherForActivityResult
            }

            justificatifFile = temp
            justificatifUrl = null
            viewModel.uploadJustificatif(temp) { url -> justificatifUrl = url }
        }
    }

    fun submit() {
        submitted = true
        if (role == AuthRole.PHARMACIEN) {
            if (nomError == null && emailError == null && passwordError == null &&
                confirmError == null && numError == null && justificatifUrl != null
            ) {
                viewModel.registerPharmacien(
                    nom.trim(), email.trim(), password,
                    numeroAutorisation.trim(),
                    justificatifUrl
                ) { pharmacienSent = true }
            }
        } else {
            if (nomError == null && emailError == null && passwordError == null && confirmError == null) {
                viewModel.register(nom.trim(), email.trim(), password, onSuccess)
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFE3F1F8), Color.White, GreenSoft)))
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour", tint = MaterialTheme.colorScheme.onSurface)
            }

            Spacer(Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.logo_pharmacie),
                    contentDescription = "Logo",
                    modifier = Modifier.size(56.dp).clip(CircleShape)
                )
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        "PHARMACIES DE GARDE", color = GreenPharmacy,
                        fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
                    )
                    Text("Créer votre compte", color = MaterialTheme.colorScheme.onSurface, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("Quelques informations suffisent pour commencer.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)

            Spacer(Modifier.height(18.dp))

            AuthTabs(selected = AuthTab.REGISTER, onLogin = onGoLogin, onRegister = {})

            Spacer(Modifier.height(12.dp))

            RoleSelector(selected = role, onSelect = {
                role = it
                viewModel.clearError()
                submitted = false
            })

            Spacer(Modifier.height(16.dp))

            if (pharmacienSent) {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Demande envoyée",
                        color = GreenPharmacy, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Votre demande d'inscription pharmacien est en attente de validation par l'administrateur. " +
                                "Vous pourrez vous connecter une fois votre compte validé.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, lineHeight = 19.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(24.dp))
                    Button(
                        onClick = onGoLogin,
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("Aller à la connexion", fontWeight = FontWeight.Bold) }
                }
            } else {
                AuthField(
                    value = nom,
                    onValueChange = { nom = it; viewModel.clearError() },
                    label = "Nom complet",
                    icon = Icons.Default.Person,
                    error = if (submitted) nomError else null
                )
                Spacer(Modifier.height(10.dp))
                AuthField(
                    value = email,
                    onValueChange = { email = it; viewModel.clearError() },
                    label = "Adresse e-mail",
                    icon = Icons.Default.Email,
                    error = if (submitted) emailError else null,
                    keyboardType = KeyboardType.Email
                )
                Spacer(Modifier.height(10.dp))
                AuthField(
                    value = password,
                    onValueChange = { password = it; viewModel.clearError() },
                    label = "Mot de passe",
                    icon = Icons.Default.Lock,
                    error = if (submitted) passwordError else null,
                    keyboardType = KeyboardType.Password,
                    isPassword = true,
                    showPassword = showPassword,
                    onTogglePassword = { showPassword = !showPassword }
                )
                Spacer(Modifier.height(6.dp))
                PasswordStrength(password)

                Spacer(Modifier.height(10.dp))
                AuthField(
                    value = confirm,
                    onValueChange = { confirm = it; viewModel.clearError() },
                    label = "Confirmer le mot de passe",
                    icon = Icons.Default.Lock,
                    error = if (confirmError != null && (submitted || confirm.isNotEmpty())) confirmError else null,
                    keyboardType = KeyboardType.Password,
                    imeAction = if (role == AuthRole.PHARMACIEN) ImeAction.Next else ImeAction.Done,
                    onDone = { if (role != AuthRole.PHARMACIEN) { focusManager.clearFocus(); submit() } },
                    isPassword = true,
                    showPassword = showPassword,
                    onTogglePassword = { showPassword = !showPassword }
                )

                if (role == AuthRole.PHARMACIEN) {
                    Spacer(Modifier.height(10.dp))
                    AuthField(
                        value = numeroAutorisation,
                        onValueChange = { numeroAutorisation = it; viewModel.clearError() },
                        label = "Numéro d'autorisation",
                        icon = Icons.Default.Person,
                        error = if (submitted) numError else null
                    )

                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { picker.launch("*/*") },
                        enabled = !uploading,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (uploading) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            when {
                                uploading -> "Envoi en cours…"
                                justificatifFile != null -> "Fichier : ${justificatifFile!!.name.take(24)}"
                                else -> "Choisir le justificatif (PDF / image)"
                            },
                            fontSize = 13.sp, fontWeight = FontWeight.Bold
                        )
                    }
                    justificatifUrl?.let {
                        Spacer(Modifier.height(4.dp))
                        Text("✅ Fichier envoyé", color = GreenPharmacy, fontSize = 11.sp)
                    }
                    if (submitted && justificatifError != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(justificatifError, color = RedClosed, fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Votre demande sera examinée par un administrateur avant activation du compte.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, lineHeight = 16.sp
                    )
                }

                state.error?.let {
                    Spacer(Modifier.height(10.dp))
                    Text(it, color = RedClosed, fontSize = 12.sp)
                }

                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = { submit() },
                    enabled = !state.loading && !uploading,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (state.loading) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text(
                            if (role == AuthRole.PHARMACIEN) "Envoyer ma demande" else "Créer mon compte",
                            fontSize = 14.sp, fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    "En continuant, vous acceptez les conditions d'utilisation et la politique de confidentialité.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun AuthField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    icon: ImageVector,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onDone: () -> Unit = {},
    isPassword: Boolean = false,
    showPassword: Boolean = false,
    onTogglePassword: () -> Unit = {}
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = PrimaryBlue) },
        trailingIcon = if (isPassword) {
            {
                IconButton(onClick = onTogglePassword) {
                    Icon(
                        if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Afficher ou masquer le mot de passe",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else null,
        visualTransformation = if (isPassword && !showPassword) PasswordVisualTransformation() else VisualTransformation.None,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedBorderColor = PrimaryBlue,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

private fun strengthLevel(p: String): Int {
    if (p.length < 8) return 1
    var s = 1
    if (p.any { it.isDigit() } && p.any { it.isLetter() }) s++
    if (p.length >= 12 || p.any { !it.isLetterOrDigit() }) s++
    return s
}

@Composable
private fun PasswordStrength(password: String) {
    if (password.isEmpty()) return
    val level = strengthLevel(password)
    val (label, color) = when {
        password.length < 8 -> "Trop court" to RedClosed
        level == 1 -> "Faible" to RedClosed
        level == 2 -> "Moyen" to Color(0xFFF59E0B)
        else -> "Fort" to GreenPharmacy
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(3) { i ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (i < level) color else MaterialTheme.colorScheme.outline)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(label, color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}