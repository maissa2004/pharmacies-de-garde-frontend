package tn.pharmaciesdegarde.ui.screens

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import tn.pharmaciesdegarde.R

enum class AdminTab(@StringRes val label: Int, val icon: ImageVector) {
    ACCUEIL(R.string.accueil, Icons.Default.Home),
    ADMINISTRATION(R.string.admin_tab_administration, Icons.Default.AdminPanelSettings),
    PROFIL(R.string.profil, Icons.Default.Person),
}

@Composable
fun AdminBottomBar(
    selected: AdminTab,
    onAccueil: () -> Unit = {},
    onAdministration: () -> Unit = {},
    onProfil: () -> Unit = {}
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        AdminTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab == selected,
                onClick = {
                    if (tab != selected) when (tab) {
                        AdminTab.ACCUEIL -> onAccueil()
                        AdminTab.ADMINISTRATION -> onAdministration()
                        AdminTab.PROFIL -> onProfil()
                    }
                },
                icon = { Icon(tab.icon, contentDescription = stringResource(tab.label)) },
                label = { Text(stringResource(tab.label), fontSize = 10.sp) }
            )
        }
    }
}
