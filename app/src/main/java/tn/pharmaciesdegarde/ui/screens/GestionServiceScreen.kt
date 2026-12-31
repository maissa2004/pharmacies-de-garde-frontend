package tn.pharmaciesdegarde.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import tn.pharmaciesdegarde.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tn.pharmaciesdegarde.ui.theme.*

@Composable
fun GestionServiceScreen(
    onBack: () -> Unit,
    onPharmaciesClick: () -> Unit,
    onGardesClick: () -> Unit,
    onAccueil: () -> Unit,
    onProfil: () -> Unit = {},
    onDemandesClick: () -> Unit,
    onModerationClick: () -> Unit,
    onErreursClick: () -> Unit,
    onReportsClick: () -> Unit = {}
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AdminHeader(title = stringResource(R.string.gestion_du_service), onBack = onBack) },
        bottomBar = { AdminBottomBar(AdminTab.ADMINISTRATION, onAccueil = onAccueil, onProfil = onProfil) }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Bandeau d'information
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(if (LocalIsDarkTheme.current) Color(0xFF102A3D) else PrimaryBlueSoft, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = PrimaryBlue)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(stringResource(R.string.admin_mobile_titre), color = PrimaryBlue, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(
                        stringResource(R.string.admin_mobile_desc),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ServiceCard(
                    Icons.Default.LocalPharmacy, stringResource(R.string.pharmacies_titre),
                    stringResource(R.string.service_pharmacies_desc), onPharmaciesClick
                )
                ServiceCard(
                    Icons.Default.CalendarToday, stringResource(R.string.planning_gardes),
                    stringResource(R.string.service_gardes_desc), onGardesClick
                )
                ServiceCard(
                    Icons.Default.PersonAdd, stringResource(R.string.demandes_pharmaciens),
                    stringResource(R.string.service_demandes_desc), onDemandesClick
                )
                ServiceCard(
                    Icons.Default.PersonAdd, stringResource(R.string.signalements_titre),
                    stringResource(R.string.service_signalements_desc), onModerationClick
                )
                ServiceCard(
                    Icons.Default.PersonAdd, stringResource(R.string.erreurs_signalees),
                    stringResource(R.string.service_erreurs_desc), onErreursClick
                )
                ServiceCard(
                    Icons.Default.CalendarToday, stringResource(R.string.rapports_audit),
                    stringResource(R.string.service_rapports_desc), onReportsClick
                )
            }
        }
    }
}