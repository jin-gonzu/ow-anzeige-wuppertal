package de.owanzeige.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import de.owanzeige.app.ui.screens.CategoryDetailScreen
import de.owanzeige.app.ui.screens.DraftsScreen
import de.owanzeige.app.ui.screens.HomeScreen
import de.owanzeige.app.ui.screens.PortalScreen
import de.owanzeige.app.ui.screens.SettingsScreen
import de.owanzeige.app.ui.screens.WitnessScreen
import de.owanzeige.app.update.UpdateManager

/**
 * Navigation der App (Compose Navigation).
 * Routen:
 *  - "home"                StartScreen mit Kategorie-Grid
 *  - "detail/{categoryId}" Detail-Screen einer Kategorie (Checkliste, Notizen, Standort)
 *  - "drafts"              Verlauf der lokal gespeicherten Entwürfe
 *  - "witness"             Zeugendaten (Einzelfelder, lokal gespeichert)
 *  - "portal/{categoryId}" WebView mit dem offiziellen Online-Portal (inkl. Notizen- und Zeugendaten-Karte)
 *  - "settings"            Einstellungen (App-Info + manueller Update-Check)
 *
 * Die Top-Level-Routen (home, drafts, witness, settings) sind zusätzlich als
 * Tabs in der BottomBar erreichbar; auf Detail-/Portal-Screens wird die
 * BottomBar ausgeblendet.
 */
@Composable
fun AppNavGraph(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    updateManager: UpdateManager
) {
    // Aktueller BackStack-Eintrag, um den selektierten Tab zu markieren.
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Nur auf den Top-Level-Screens die BottomBar zeigen (nicht auf Detail/Portal).
    val topLevelRoutes = listOf("home", "drafts", "witness", "settings")
    val showBottomBar = currentRoute in topLevelRoutes

    Scaffold(
        modifier = modifier,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == "home",
                        onClick = { navigateTopLevel(navController, "home") },
                        icon = { Icon(Icons.Filled.Home, contentDescription = "Start") },
                        label = { Text("Start") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "drafts",
                        onClick = { navigateTopLevel(navController, "drafts") },
                        icon = { Icon(Icons.Filled.History, contentDescription = "Verlauf") },
                        label = { Text("Verlauf") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "witness",
                        onClick = { navigateTopLevel(navController, "witness") },
                        icon = { Icon(Icons.Filled.Person, contentDescription = "Zeugendaten") },
                        label = { Text("Zeugen") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "settings",
                        onClick = { navigateTopLevel(navController, "settings") },
                        icon = { Icon(Icons.Filled.Settings, contentDescription = "Einstellungen") },
                        label = { Text("Einstellungen") }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("home") {
                HomeScreen(
                    onCategoryClick = { categoryId -> navController.navigate("detail/$categoryId") },
                    onDraftClick = { categoryId -> navController.navigate("detail/$categoryId") },
                    onDraftsClick = { navController.navigate("drafts") },
                    onWitnessClick = { navController.navigate("witness") }
                )
            }

            composable(
                route = "detail/{categoryId}",
                arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
            ) {
                CategoryDetailScreen(
                    onBack = { navController.popBackStack() },
                    // Kategorie-ID mitgeben, damit der Portal-Screen die Notizen anzeigen kann.
                    onOpenPortal = { categoryId -> navController.navigate("portal/$categoryId") }
                )
            }

            composable("drafts") {
                DraftsScreen(
                    onBack = { navController.popBackStack() },
                    onDraftClick = { categoryId -> navController.navigate("detail/$categoryId") }
                )
            }

            composable("witness") {
                WitnessScreen(onBack = { navController.popBackStack() })
            }

            composable("settings") {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    updateManager = updateManager
                )
            }

            composable(
                route = "portal/{categoryId}",
                arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
            ) {
                PortalScreen(
                    onBack = { navController.popBackStack() },
                    // Von hier aus können die Zeugendaten direkt bearbeitet werden.
                    onEditWitness = { navController.navigate("witness") }
                )
            }
        }
    }
}

/**
 * Navigiert zu einer Top-Level-Route, ohne den BackStack aufzublasen:
 * popUpTo zum Start-Ziel (State wird gespeichert), launchSingleTop, damit
 * derselbe Tab nicht mehrfach im Stack landet.
 */
private fun navigateTopLevel(navController: NavHostController, route: String) {
    navController.navigate(route) {
        popUpTo(navController.graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
