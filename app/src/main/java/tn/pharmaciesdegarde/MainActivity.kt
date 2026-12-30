package tn.pharmaciesdegarde

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import dagger.hilt.android.AndroidEntryPoint
import tn.pharmaciesdegarde.ui.LanguageManager
import tn.pharmaciesdegarde.ui.navigation.AppNavHost
import tn.pharmaciesdegarde.ui.theme.PharmaciesDeGardeTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    // applique la langue choisie avant l'affichage
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LanguageManager.appliquer(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PharmaciesDeGardeTheme {
                AppNavHost()
            }
        }
    }
}