package tn.pharmaciesdegarde.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import tn.pharmaciesdegarde.R
import tn.pharmaciesdegarde.ui.LanguageManager
import tn.pharmaciesdegarde.ui.screens.AdminBottomBar
import tn.pharmaciesdegarde.ui.screens.AdminReportsScreen
import tn.pharmaciesdegarde.ui.screens.AdminTab
import tn.pharmaciesdegarde.ui.screens.CentreControleScreen
import tn.pharmaciesdegarde.ui.screens.DemandesPharmaciensScreen
import tn.pharmaciesdegarde.ui.screens.GardesScreen
import tn.pharmaciesdegarde.ui.screens.GardesUserScreen
import tn.pharmaciesdegarde.ui.screens.GestionServiceScreen
import tn.pharmaciesdegarde.ui.screens.HomeScreen
import tn.pharmaciesdegarde.ui.screens.LoginScreen
import tn.pharmaciesdegarde.ui.screens.MaPharmacieScreen
import tn.pharmaciesdegarde.ui.screens.PharmacieFicheScreen
import tn.pharmaciesdegarde.ui.screens.PharmacienHomeScreen
import tn.pharmaciesdegarde.ui.screens.PharmaciesScreen
import tn.pharmaciesdegarde.ui.screens.RechercheMedicamentScreen
import tn.pharmaciesdegarde.ui.screens.RegisterScreen
import tn.pharmaciesdegarde.ui.screens.StockScreen
import tn.pharmaciesdegarde.ui.screens.WelcomeScreen
import tn.pharmaciesdegarde.viewmodel.SessionViewModel
import tn.pharmaciesdegarde.ui.screens.ModerationScreen
import tn.pharmaciesdegarde.ui.screens.ErreursAdminScreen
import tn.pharmaciesdegarde.ui.screens.MaRueScreen
import tn.pharmaciesdegarde.ui.screens.NotificationsScreen
import tn.pharmaciesdegarde.ui.screens.ProfilScreen
import tn.pharmaciesdegarde.ui.screens.UserTab

@Composable
fun AppNavHost(
    initialPharmacieId: Long? = null,
    session: SessionViewModel = hiltViewModel()
) {
    val destination by session.startDestination.collectAsStateWithLifecycle()
    val nom by session.nom.collectAsStateWithLifecycle()
    val email by session.email.collectAsStateWithLifecycle()

    var start by remember { mutableStateOf<String?>(null) }
    if (start == null) start = destination // attend la lecture du DataStore
    val startDestination = start ?: return

    val navController = rememberNavController()
    val context = LocalContext.current

    var handledNotif by remember { mutableStateOf(false) }
    LaunchedEffect(initialPharmacieId, startDestination) {
        if (initialPharmacieId != null && !handledNotif && startDestination == "home") {
            handledNotif = true
            navController.navigate("pharmacie/$initialPharmacieId")
        }
    }

    val performLogout: () -> Unit = {
        session.logout {
            LanguageManager.reinitialiser(context)
            navController.navigate("welcome") { popUpTo(0) { inclusive = true } }
        }
    }

    val onTab: (UserTab) -> Unit = { tab ->
        if (tab == UserTab.ACCUEIL) navController.popBackStack("home", inclusive = false)
        else navController.navigate(if (tab == UserTab.FAVORIS) "favoris" else "profil") {
            popUpTo("home")
            launchSingleTop = true
        }
    }

    NavHost(navController, startDestination = startDestination) {
        composable("welcome") {
            WelcomeScreen(
                onStart = { navController.navigate("register") },
                onHaveAccount = { navController.navigate("login") }
            )
        }
        composable("login") {
            LoginScreen(
                onSuccess = { role ->
                    val target = when {
                        role.equals("ADMIN", ignoreCase = true) -> "admin"
                        role.equals("PHARMACIEN", ignoreCase = true) -> "pharmacien"
                        else -> "home"
                    }
                    navController.navigate(target) { popUpTo("welcome") { inclusive = true } }
                },
                onGoRegister = {
                    navController.navigate("register") { popUpTo("login") { inclusive = true } }
                }
            )
        }
        composable("register") {
            RegisterScreen(
                onSuccess = { role ->
                    val target = when {
                        role.equals("ADMIN", ignoreCase = true) -> "admin"
                        role.equals("PHARMACIEN", ignoreCase = true) -> "pharmacien"
                        else -> "home"
                    }
                    navController.navigate(target) { popUpTo("welcome") { inclusive = true } }
                },
                onGoLogin = {
                    navController.navigate("login") { popUpTo("register") { inclusive = true } }
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable("home") {
            HomeScreen(
                nom = nom,
                onPharmacieClick = { id -> navController.navigate("pharmacie/$id") },
                onSeeAll = { navController.navigate("gardes-user") },
                onRechercheMedicamentClick = { navController.navigate("recherche-medicament") },
                onTabSelect = onTab,
                onFavorisClick = { navController.navigate("favoris") },
                onNotificationsClick = {
                    navController.navigate("notifications")
                }
            )
        }

        composable("recherche-medicament") {
            RechercheMedicamentScreen(onBack = { navController.popBackStack() })
        }

        composable("gardes-user") { entry ->
            // Même ViewModel que l'accueil : la région choisie est conservée
            val homeEntry = remember(entry) { navController.getBackStackEntry("home") }
            GardesUserScreen(
                onBack = { navController.popBackStack() },
                onPharmacieClick = { id -> navController.navigate("pharmacie/$id") },
                viewModel = hiltViewModel(homeEntry)
            )
        }
        composable(
            route = "pharmacie/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: return@composable
            // Les gardes sont déjà en mémoire dans le ViewModel de l'accueil
            val homeEntry = remember(entry) { navController.getBackStackEntry("home") }
            PharmacieFicheScreen(
                pharmacieId = id,
                onBack = { navController.popBackStack() },
                viewModel = hiltViewModel(homeEntry)
            )
        }

        // Espace pharmacien (US11)
        composable("pharmacien") {
            PharmacienHomeScreen(
                nom = nom,
                onLogout = performLogout,
                onMaPharmacieClick = { navController.navigate("ma-pharmacie") },
                onStockClick = { navController.navigate("stock") },
                onMedicamentsClick = { navController.navigate("recherche-medicament") },
                onNotificationsClick = { navController.navigate("pharmacien-notifications") },
                onProfilClick = { navController.navigate("pharmacien-profil") }
            )
        }

        composable("pharmacien-notifications") {
            NotificationsScreen(
                onBack = { navController.popBackStack() },
                onPharmacieClick = { _ -> navController.navigate("ma-pharmacie") },
                showQuartierAlerts = false
            )
        }

        composable("pharmacien-profil") {
            ProfilScreen(
                nom = nom,
                email = email,
                onLogout = performLogout,
                onBack = { navController.popBackStack() },
                espaceLabelRes = R.string.espace_pharmacien,
                showUserOnlyItems = false,
                bottomBar = {}
            )
        }

        composable("stock") {
            StockScreen(onBack = { navController.popBackStack() })
        }

        composable("recherche-medicament") {
            RechercheMedicamentScreen(onBack = { navController.popBackStack() })
        }

        composable("ma-pharmacie") {
            MaPharmacieScreen(onBack = { navController.popBackStack() })
        }

        composable("admin") {
            CentreControleScreen(
                onPharmaciesClick = { navController.navigate("pharmacies") },
                onAddPharmacieClick = { navController.navigate("pharmacies?add=true") },
                onGardesClick = { navController.navigate("gardes") },
                onAddGardeClick = { navController.navigate("gardes?add=true") },
                onDemandesClick = { navController.navigate("demandes-pharmaciens") },
                onModerationClick = { navController.navigate("moderation") },
                onErreursClick = { navController.navigate("erreurs") },
                onAdministration = { navController.navigate("gestion") { launchSingleTop = true } },
                onNotificationsClick = { navController.navigate("admin-notifications") },
                onProfil = { navController.navigate("admin-profil") { launchSingleTop = true } },
                onLogout = performLogout
            )
        }
        composable("admin-profil") {
            ProfilScreen(
                nom = nom,
                email = email,
                onLogout = performLogout,
                onBack = { navController.popBackStack("admin", inclusive = false) },
                espaceLabelRes = R.string.espace_admin,
                showUserOnlyItems = false,
                bottomBar = {
                    AdminBottomBar(
                        selected = AdminTab.PROFIL,
                        onAccueil = { navController.popBackStack("admin", inclusive = false) },
                        onAdministration = { navController.navigate("gestion") { launchSingleTop = true } }
                    )
                }
            )
        }
        composable("gestion") {
            GestionServiceScreen(
                onBack = { navController.popBackStack() },
                onPharmaciesClick = { navController.navigate("pharmacies") },
                onGardesClick = { navController.navigate("gardes") },
                onAccueil = { navController.popBackStack("admin", inclusive = false) },
                onProfil = { navController.navigate("admin-profil") { launchSingleTop = true } },
                onDemandesClick = { navController.navigate("demandes-pharmaciens") },
                onModerationClick = { navController.navigate("moderation") },
                onErreursClick = { navController.navigate("erreurs") },
                onReportsClick = { navController.navigate("admin-reports") },
            )
        }
        composable("admin-reports") {
            AdminReportsScreen(onBack = { navController.popBackStack() })
        }

        // Modération des demandes pharmaciens (US10, US38)
        composable("demandes-pharmaciens") {
            DemandesPharmaciensScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route = "pharmacies?add={add}",
            arguments = listOf(navArgument("add") { type = NavType.BoolType; defaultValue = false })
        ) { entry ->
            PharmaciesScreen(
                onBack = { navController.popBackStack() },
                openAddInitially = entry.arguments?.getBoolean("add") ?: false
            )
        }
        composable(
            route = "gardes?add={add}",
            arguments = listOf(navArgument("add") { type = NavType.BoolType; defaultValue = false })
        ) { entry ->
            GardesScreen(
                onBack = { navController.popBackStack() },
                onAccueil = { navController.popBackStack("admin", inclusive = false) },
                onAdministration = { navController.popBackStack("gestion", inclusive = false) },
                onProfil = { navController.navigate("admin-profil") { launchSingleTop = true } },
                openAddInitially = entry.arguments?.getBoolean("add") ?: false
            )
        }
        composable("moderation") {
            ModerationScreen(onBack = { navController.popBackStack() })
        }
        composable("erreurs") { ErreursAdminScreen(onBack = { navController.popBackStack() }) }

        composable("favoris") {
            MaRueScreen(
                onBack = { navController.popBackStack() },
                onPharmacieClick = { id -> navController.navigate("pharmacie/$id") }
            )
        }
        composable("notifications") {
            NotificationsScreen(
                onBack = { navController.popBackStack() },
                onPharmacieClick = { id -> navController.navigate("pharmacie/$id") }
            )
        }
        composable("admin-notifications") {
            NotificationsScreen(
                onBack = { navController.popBackStack() },
                onPharmacieClick = { _ -> navController.navigate("gardes") },
                showQuartierAlerts = false
            )
        }
        composable("profil") {
            ProfilScreen(
                nom = nom,
                email = email,
                onSelect = onTab,
                onLogout = performLogout,
                onNotificationsClick = { navController.navigate("notifications") }
            )
        }
    }


}