package tn.pharmaciesdegarde.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import tn.pharmaciesdegarde.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import retrofit2.HttpException
import tn.pharmaciesdegarde.data.remote.ApiService
import tn.pharmaciesdegarde.data.remote.ImportResultDto
import tn.pharmaciesdegarde.ui.theme.*

data class ImportUi(
    val envoi: Boolean = false,
    val resultat: ImportResultDto? = null,
    val erreur: String? = null
)

@HiltViewModel
class ImportGardesViewModel @Inject constructor(private val api: ApiService) : ViewModel() {
    private val _state = MutableStateFlow(ImportUi())
    val state: StateFlow<ImportUi> = _state

    fun importer(context: Context, uri: Uri, onImporte: () -> Unit) {
        viewModelScope.launch {
            _state.value = ImportUi(envoi = true)
            runCatching {
                val octets = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Fichier illisible")
                }
                val corps = octets.toRequestBody("text/csv".toMediaType())
                api.importerGardes(MultipartBody.Part.createFormData("file", "gardes.csv", corps))
            }.onSuccess { r ->
                _state.value = ImportUi(resultat = r)
                if (r.importees > 0) onImporte()
            }.onFailure { e ->
                val message = (e as? HttpException)?.response()?.errorBody()?.string()
                    ?.let { runCatching { JSONObject(it).getString("message") }.getOrNull() }
                // l'envoi a pu aboutir côté serveur : on recharge la liste
                _state.value = ImportUi(erreur = message ?: "Import impossible. Vérifiez la connexion.")
                onImporte()
            }
        }
    }

    fun fermer() = _state.update { ImportUi() }
}

@Composable
fun ImportGardesButton(onImporte: () -> Unit, viewModel: ImportGardesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current.applicationContext
    var fichier by remember { mutableStateOf<Uri?>(null) }
    val choisir = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { fichier = it }

    OutlinedButton(
        onClick = {
            choisir.launch(arrayOf("text/*", "application/csv", "application/vnd.ms-excel"))
        },
        enabled = !state.envoi,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(if (state.envoi) "Import en cours…" else stringResource(R.string.importer_csv))
    }

    fichier?.let { uri ->
        AlertDialog(
            onDismissRequest = { fichier = null },
            title = { Text("Importer ce planning ?") },
            text = { Text("Les gardes valides seront enregistrées. Les autres lignes vous seront signalées.") },
            confirmButton = {
                Button(onClick = { fichier = null; viewModel.importer(context, uri, onImporte) }) {
                    Text("Lancer l’import")
                }
            },
            dismissButton = { TextButton(onClick = { fichier = null }) { Text("Annuler") } }
        )
    }

    if (state.resultat != null || state.erreur != null) {
        AlertDialog(
            onDismissRequest = viewModel::fermer,
            title = { Text("Résultat de l’import") },
            text = {
                Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    state.erreur?.let { Text(it, color = RedClosed) }
                    state.resultat?.let { r ->
                        Text("Gardes enregistrées : ${r.importees}", color = GreenPharmacy, fontWeight = FontWeight.Bold)
                        Text("Lignes rejetées : ${r.rejets.size}", color = MaterialTheme.colorScheme.onSurface)
                        r.rejets.forEach {
                            Spacer(Modifier.height(8.dp))
                            val titre = when (it.categorie) {
                                "DOUBLON" -> "Doublon"
                                "CHEVAUCHEMENT" -> "Chevauchement"
                                else -> "Erreur"
                            }
                            Text("Ligne ${it.ligne} : $titre", color = RedClosed, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(it.motif, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = viewModel::fermer) { Text("OK") } }
        )
    }
}