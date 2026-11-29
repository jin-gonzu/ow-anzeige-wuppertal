package de.owanzeige.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import de.owanzeige.app.ui.screens.CategoryDetailScreen
import de.owanzeige.app.ui.screens.DraftsScreen
import de.owanzeige.app.ui.screens.HomeScreen
import de.owanzeige.app.ui.screens.PortalScreen
import de.owanzeige.app.ui.screens.WitnessScreen

/**
 * Navigation der App (Compose Navigation).
 * Routen:
 *  - "home"                StartScreen mit Kategorie-Grid
 *  - "detail/{categoryId}" Detail-Screen einer Kategorie (Checkliste, Notizen, Standort)
 *  - "drafts"              Verlauf der lokal gespeicherten Entwürfe
 *  - "witness"             Zeugendaten (Einzelfelder, lokal gespeichert)
 *  - "portal/{categoryId}" WebView mit dem offiziellen Online-Portal (inkl. Notizen- und Zeugendaten-Karte)
 */
@Composable
fun AppNavGraph(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = "home",
        modifier = modifier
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
