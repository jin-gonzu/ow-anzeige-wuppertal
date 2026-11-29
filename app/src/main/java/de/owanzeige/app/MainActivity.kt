package de.owanzeige.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import de.owanzeige.app.ui.navigation.AppNavGraph
import de.owanzeige.app.ui.theme.OWAnzeigeTheme

/**
 * Einstiegspunkt der App. ComponentActivity + setContent heißt:
 * die gesamte Oberfläche wird mit Jetpack Compose gebaut (kein XML-Layout).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // App-Theme (Material 3) um die gesamte App legen.
            OWAnzeigeTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    // NavGraph enthält alle Screens und die Navigation dazwischen.
                    AppNavGraph()
                }
            }
        }
    }
}
