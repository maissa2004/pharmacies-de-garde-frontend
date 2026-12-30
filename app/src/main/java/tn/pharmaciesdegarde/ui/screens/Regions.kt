package tn.pharmaciesdegarde.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import tn.pharmaciesdegarde.R
import tn.pharmaciesdegarde.viewmodel.ALL_REGIONS

// Traduit seulement l'affichage : la valeur envoyée au serveur reste en français
@Composable
fun nomRegion(g: String): String {
    if (g == ALL_REGIONS) return stringResource(R.string.toutes_regions)
    return stringArrayResource(R.array.gouvernorats).getOrNull(GOUVERNORATS.indexOf(g)) ?: g
}