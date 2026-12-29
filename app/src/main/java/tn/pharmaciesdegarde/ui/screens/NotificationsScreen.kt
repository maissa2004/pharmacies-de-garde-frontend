package tn.pharmaciesdegarde.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import tn.pharmaciesdegarde.data.remote.NotificationDto
import tn.pharmaciesdegarde.data.repository.MedicamentRepository

@HiltViewModel
class NotificationsViewModel @Inject constructor(private val repo: MedicamentRepository) : ViewModel() {
    val items = MutableStateFlow<List<NotificationDto>>(emptyList())
    val error = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            repo.notifications()
                .onSuccess { items.value = it }
                .onFailure { error.value = it.message }
        }
    }
}

@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    onPharmacieClick: (Long) -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel()
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            TextButton(onClick = onBack) { Text("← Retour") }
            Text("Notifications", fontSize = 22.sp)
            Spacer(Modifier.height(12.dp))
            error?.let { Text(it) }
            if (error == null && items.isEmpty()) Text("Aucune notification")
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(items, key = { it.id }) { n ->
                    Card(onClick = { onPharmacieClick(n.pharmacieId) }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Text(n.message)
                            Text(n.date.take(16).replace('T', ' '), fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}