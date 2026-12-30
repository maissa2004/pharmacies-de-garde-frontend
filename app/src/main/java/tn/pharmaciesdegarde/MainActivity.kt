package tn.pharmaciesdegarde

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import tn.pharmaciesdegarde.notifications.GardeNotificationHelper
import tn.pharmaciesdegarde.ui.LanguageManager
import tn.pharmaciesdegarde.ui.navigation.AppNavHost
import tn.pharmaciesdegarde.ui.theme.PharmaciesDeGardeTheme
import tn.pharmaciesdegarde.ui.theme.ThemeManager

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    // applique la langue choisie avant l'affichage
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LanguageManager.appliquer(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeManager.init(this)
        val initialPharmacieId = intent
            ?.getLongExtra(GardeNotificationHelper.EXTRA_PHARMACIE_ID, -1L)
            ?.takeIf { it > 0L }
        setContent {
            val themeMode by ThemeManager.mode.collectAsStateWithLifecycle()
            PharmaciesDeGardeTheme(themeMode = themeMode) {
                AppNavHost(initialPharmacieId = initialPharmacieId)
            }
        }
    }
}